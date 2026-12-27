package io.appfactory.decibelforge.data.audio

import android.content.Context
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.data.repository.AcousticSessionRepository
import io.appfactory.decibelforge.data.repository.ProFeatureRequiredException
import io.appfactory.decibelforge.domain.engine.AcousticMeterEngine
import io.appfactory.decibelforge.domain.engine.SimulatedAcousticEngine
import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.domain.model.AcousticSnapshot
import io.appfactory.decibelforge.domain.model.IncidentMarker
import io.appfactory.decibelforge.domain.model.ProFeatureGate
import io.appfactory.decibelforge.domain.model.SessionSample
import io.appfactory.decibelforge.domain.model.SignalSourceMode
import io.appfactory.decibelforge.domain.model.SimulationProfile
import io.appfactory.decibelforge.domain.model.UserPreferences
import io.appfactory.decibelforge.platform.AcousticLoggingService
import io.appfactory.decibelforge.platform.AcousticWidgetStateStore
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.EntitlementRepository
import io.appfactory.decibelforge.platform.LiveLoggingNotificationState
import io.appfactory.decibelforge.platform.LoggingNotificationBridge
import io.appfactory.decibelforge.platform.WidgetSummaryState
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class LiveMonitorState(
    val snapshot: AcousticSnapshot,
    val hasMicPermission: Boolean = false,
    val isLogging: Boolean = false,
    val loggingTitle: String = "",
    val loggingLocation: String = "",
    val loggingElapsedSec: Int = 0,
    val loggingExceedanceCount: Int = 0,
    val statusNotice: String? = null,
)

private data class StreamKey(val mode: SignalSourceMode, val profile: SimulationProfile, val micPermVersion: Int)

/**
 * Shared live acoustic telemetry coordinator connecting [AudioCaptureSource], [AcousticMeterEngine],
 * active Pro session logging, foreground notification telemetry, and the Glance widget store.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveAcousticMonitor(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val sessionRepository: AcousticSessionRepository,
    private val entitlementRepository: EntitlementRepository,
    private val audioCaptureSource: AudioCaptureSource,
) {
    private val meterEngine: AcousticMeterEngine = AcousticMeterEngine()
    private val exceptionHandler =
        CoroutineExceptionHandler { _, throwable ->
            _state.update { it.copy(statusNotice = throwable.message) }
        }
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + exceptionHandler)
    private val micPermissionVersion = MutableStateFlow(0)
    private val latestPreferences = MutableStateFlow(UserPreferences())
    private val bufferLock = Any()
    private var activeLogBuffer: ActiveSessionBuffer? = null
    private var monitorJob: Job? = null
    private var cachedMicPermission: Boolean = audioCaptureSource.hasMicrophonePermission()

    private val _state =
        MutableStateFlow(
            LiveMonitorState(
                snapshot =
                meterEngine.processFrame(
                    samples =
                    SimulatedAcousticEngine().generateFrame(
                        SimulationProfile.OFFICE_CONVERSATION,
                        frameIndex = 0,
                    ),
                    preferences = UserPreferences(),
                    frameDurationMs = 93f,
                    timestampMs = System.currentTimeMillis(),
                ),
                hasMicPermission = cachedMicPermission,
            ),
        )
    val state: StateFlow<LiveMonitorState> = _state.asStateFlow()

    fun start() {
        if (monitorJob?.isActive == true) return
        cachedMicPermission = audioCaptureSource.hasMicrophonePermission()
        _state.update { it.copy(hasMicPermission = cachedMicPermission) }

        monitorJob =
            scope.launch {
                launch {
                    runCatching {
                        sessionRepository.ensureSeeded()
                        sessionRepository.getLatestSession()?.let { latest ->
                            AcousticWidgetStateStore.saveAndRefresh(
                                appContext,
                                WidgetSummaryState(
                                    sessionTitle = latest.title,
                                    leqDb = latest.leqDb,
                                    peakDb = latest.lMaxDb,
                                    weightingUnit = latest.weighting.unitLabel,
                                    calibrationOffsetDb = latest.calibrationOffsetDb,
                                    isLiveLogging = false,
                                ),
                            )
                        }
                    }
                }
                launch {
                    preferencesRepository.preferences.collect { prefs ->
                        latestPreferences.value = prefs
                    }
                }
                launch {
                    combine(
                        preferencesRepository.preferences,
                        micPermissionVersion,
                    ) { prefs, permVer ->
                        StreamKey(prefs.signalSourceMode, prefs.simulationProfile, permVer)
                    }.distinctUntilChanged()
                        .flatMapLatest { key ->
                            audioCaptureSource.observeFrames(key.mode, key.profile)
                        }.catch { err ->
                            _state.update { it.copy(statusNotice = err.message) }
                        }.collect { frame ->
                            processIncomingFrame(frame)
                        }
                }
                launch {
                    LoggingNotificationBridge.stopRequests.collect {
                        stopAndSaveSession()
                    }
                }
                launch {
                    entitlementRepository.tier.collect { currentTier ->
                        val stoppedActiveLog =
                            synchronized(bufferLock) {
                                if (currentTier != AppTier.PRO && activeLogBuffer != null) {
                                    activeLogBuffer = null
                                    true
                                } else {
                                    false
                                }
                            }
                        if (stoppedActiveLog) {
                            LoggingNotificationBridge.update(LiveLoggingNotificationState(active = false))
                            AcousticLoggingService.stop(appContext)
                            _state.update {
                                it.copy(
                                    isLogging = false,
                                    loggingElapsedSec = 0,
                                    loggingExceedanceCount = 0,
                                    statusNotice = appContext.getString(R.string.monitor_pro_disabled_notice),
                                )
                            }
                        }
                    }
                }
            }
    }

    fun stop() {
        monitorJob?.cancel()
        monitorJob = null
    }

    private fun processIncomingFrame(frame: AudioFrame) {
        val prefs = latestPreferences.value
        val snapshot =
            meterEngine.processFrame(
                samples = frame.samples,
                preferences = prefs,
                frameDurationMs = frame.frameDurationMs,
                timestampMs = frame.timestampMs,
            )

        var isLoggingNow = false
        var elapsedSec = 0
        var exceedanceCount = 0
        var notifState: LiveLoggingNotificationState? = null
        synchronized(bufferLock) {
            val buffer = activeLogBuffer
            if (buffer != null) {
                buffer.recordFrame(snapshot, prefs)
                isLoggingNow = true
                elapsedSec = buffer.elapsedSeconds(frame.timestampMs)
                exceedanceCount = buffer.incidents.size
                notifState =
                    LiveLoggingNotificationState(
                        active = true,
                        leqDb = snapshot.leqDb,
                        peakDb = snapshot.lMaxDb,
                        unitLabel = prefs.weighting.unitLabel,
                        exceedances = exceedanceCount,
                    )
            }
        }
        notifState?.let { LoggingNotificationBridge.update(it) }

        _state.update { current ->
            current.copy(
                snapshot = snapshot,
                hasMicPermission = cachedMicPermission,
                isLogging = isLoggingNow,
                loggingElapsedSec = elapsedSec,
                loggingExceedanceCount = exceedanceCount,
            )
        }
    }

    fun refreshMicPermission() {
        cachedMicPermission = audioCaptureSource.hasMicrophonePermission()
        micPermissionVersion.update { it + 1 }
        _state.update { it.copy(hasMicPermission = cachedMicPermission) }
    }

    fun resetMeterStats() {
        meterEngine.resetSessionStats()
    }

    fun resetPeakHold() {
        meterEngine.resetPeakHold()
    }

    fun startLoggingSession(title: String, location: String): Result<Unit> {
        var shouldStartService = false
        val result: Result<Unit> =
            synchronized(bufferLock) {
                when {
                    entitlementRepository.tier.value != AppTier.PRO ->
                        Result.failure(ProFeatureRequiredException(ProFeatureGate.SESSION_LOGGING))
                    activeLogBuffer != null -> Result.success(Unit)
                    else -> {
                        meterEngine.resetSessionStats()
                        val prefs = latestPreferences.value
                        val cleanTitle = title.trim().ifEmpty { appContext.getString(R.string.default_log_title) }
                        val cleanLocation =
                            location.trim().ifEmpty { appContext.getString(R.string.default_log_location) }
                        activeLogBuffer =
                            ActiveSessionBuffer(
                                sessionId = "sess-${UUID.randomUUID().toString().take(8)}",
                                title = cleanTitle,
                                location = cleanLocation,
                                startedAtMs = System.currentTimeMillis(),
                                prefs = prefs,
                            )
                        val latestSnapshot = _state.value.snapshot
                        LoggingNotificationBridge.update(
                            LiveLoggingNotificationState(
                                active = true,
                                leqDb = latestSnapshot.leqDb,
                                peakDb = latestSnapshot.lMaxDb,
                                unitLabel = prefs.weighting.unitLabel,
                                exceedances = 0,
                            ),
                        )
                        shouldStartService = true
                        _state.update {
                            it.copy(
                                isLogging = true,
                                loggingTitle = cleanTitle,
                                loggingLocation = cleanLocation,
                                loggingElapsedSec = 0,
                                loggingExceedanceCount = 0,
                                statusNotice = appContext.getString(R.string.monitor_recording_notice, cleanTitle),
                            )
                        }
                        Result.success(Unit)
                    }
                }
            }
        if (shouldStartService) {
            AcousticLoggingService.startIfPermitted(appContext)
        }
        return result
    }

    suspend fun stopAndSaveSession(): Result<String> {
        val detail =
            synchronized(bufferLock) {
                val buffer = activeLogBuffer ?: return@synchronized null
                activeLogBuffer = null
                buffer.finalizeSession(_state.value.snapshot)
            }
        val outcome: Result<String>
        if (detail == null) {
            outcome = Result.failure(IllegalStateException("No active logging session."))
        } else {
            LoggingNotificationBridge.update(LiveLoggingNotificationState(active = false))
            AcousticLoggingService.stop(appContext)

            val saveResult =
                sessionRepository.saveSessionWithDetails(
                    session = detail.session,
                    samples = detail.samples,
                    incidents = detail.incidents,
                )
            if (saveResult.isSuccess) {
                AcousticWidgetStateStore.saveAndRefresh(
                    appContext,
                    WidgetSummaryState(
                        sessionTitle = detail.session.title,
                        leqDb = detail.session.leqDb,
                        peakDb = detail.session.lMaxDb,
                        weightingUnit = detail.session.weighting.unitLabel,
                        calibrationOffsetDb = detail.session.calibrationOffsetDb,
                        isLiveLogging = false,
                    ),
                )
                _state.update {
                    it.copy(
                        isLogging = false,
                        loggingElapsedSec = 0,
                        loggingExceedanceCount = 0,
                        statusNotice = appContext.getString(R.string.monitor_saved_notice, detail.session.title),
                    )
                }
                outcome = Result.success(detail.session.id)
            } else {
                _state.update { it.copy(isLogging = false, statusNotice = saveResult.exceptionOrNull()?.message) }
                outcome = Result.failure(saveResult.exceptionOrNull() ?: IllegalStateException("Save failed"))
            }
        }
        return outcome
    }
}

private class ActiveSessionBuffer(
    private val sessionId: String,
    private val title: String,
    private val location: String,
    private val startedAtMs: Long,
    private val prefs: UserPreferences,
) {
    val samples = mutableListOf<SessionSample>()
    val incidents = mutableListOf<IncidentMarker>()
    private var lastSampledSecond = -1
    private var incidentActive = false
    private var incidentStartMs = 0L
    private var incidentPeakDb = 0f
    private var incidentDomFreq = 1000f
    private var lMaxDb = Float.NEGATIVE_INFINITY
    private var lMinDb = Float.POSITIVE_INFINITY
    private var lastSnapshot: AcousticSnapshot? = null

    fun elapsedSeconds(nowMs: Long): Int = ((nowMs - startedAtMs) / 1000L).toInt().coerceAtLeast(0)

    fun recordFrame(snapshot: AcousticSnapshot, currentPrefs: UserPreferences) {
        lastSnapshot = snapshot
        if (snapshot.weightedDb > lMaxDb) lMaxDb = snapshot.weightedDb
        if (snapshot.weightedDb < lMinDb) lMinDb = snapshot.weightedDb
        val offsetSec = elapsedSeconds(snapshot.timestampMs)

        if (offsetSec > lastSampledSecond && samples.size < MAX_STORED_SAMPLES) {
            lastSampledSecond = offsetSec
            samples.add(
                SessionSample(
                    sessionId = sessionId,
                    offsetSeconds = offsetSec,
                    instantDb = snapshot.weightedDb,
                    leqSoFarDb = snapshot.leqDb,
                    peakBandHz = snapshot.peakFrequencyHz,
                    isExceedance = snapshot.weightedDb >= currentPrefs.thresholdAlertDb,
                ),
            )
        }

        trackIncident(snapshot, currentPrefs.thresholdAlertDb, offsetSec)
    }

    private fun trackIncident(snapshot: AcousticSnapshot, thresholdDb: Float, offsetSec: Int) {
        if (!incidentActive && snapshot.weightedDb >= thresholdDb) {
            incidentActive = true
            incidentStartMs = snapshot.timestampMs
            incidentPeakDb = snapshot.weightedDb
            incidentDomFreq = snapshot.peakFrequencyHz
        } else if (incidentActive) {
            if (snapshot.weightedDb > incidentPeakDb) {
                incidentPeakDb = snapshot.weightedDb
                incidentDomFreq = snapshot.peakFrequencyHz
            }
            if (snapshot.weightedDb < thresholdDb - 1.5f) {
                closeIncident(snapshot.timestampMs, thresholdDb, offsetSec)
            }
        }
    }

    private fun closeIncident(endMs: Long, thresholdDb: Float, offsetSec: Int) {
        incidentActive = false
        incidents.add(
            IncidentMarker(
                id = "$sessionId-inc-${incidents.size + 1}",
                sessionId = sessionId,
                timestampEpochMs = incidentStartMs,
                offsetSeconds = offsetSec,
                peakDb = incidentPeakDb,
                thresholdDb = thresholdDb,
                durationMs = (endMs - incidentStartMs).toInt().coerceAtLeast(250),
                dominantFrequencyHz = incidentDomFreq,
                label = "Exceedance #${incidents.size + 1}",
            ),
        )
    }

    fun finalizeSession(latest: AcousticSnapshot): AcousticSessionDetail {
        val snap = lastSnapshot ?: latest
        val endMs = System.currentTimeMillis().coerceAtLeast(startedAtMs + 1000L)
        val totalSec = ((endMs - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
        if (incidentActive) {
            closeIncident(endMs, prefs.thresholdAlertDb, totalSec)
        }
        if (samples.isEmpty()) {
            samples.add(
                SessionSample(
                    sessionId = sessionId,
                    offsetSeconds = 0,
                    instantDb = snap.weightedDb,
                    leqSoFarDb = snap.leqDb,
                    peakBandHz = snap.peakFrequencyHz,
                    isExceedance = snap.weightedDb >= prefs.thresholdAlertDb,
                ),
            )
        }
        val session =
            AcousticSession(
                id = sessionId,
                title = title,
                locationLabel = location,
                startedAtEpochMs = startedAtMs,
                endedAtEpochMs = endMs,
                durationSeconds = totalSec,
                weighting = prefs.weighting,
                timeWeighting = prefs.timeWeighting,
                calibrationOffsetDb = prefs.calibrationOffsetDb,
                leqDb = snap.leqDb,
                lMaxDb = if (lMaxDb.isFinite()) maxOf(lMaxDb, snap.lMaxDb) else snap.lMaxDb,
                lMinDb = if (lMinDb.isFinite()) minOf(lMinDb, snap.lMinDb) else snap.lMinDb,
                l90Db = snap.l90Db,
                peakFrequencyHz = snap.peakFrequencyHz,
                thresholdDb = prefs.thresholdAlertDb,
                exceedanceCount = incidents.size,
                notes = "Logged locally with ${prefs.signalSourceMode.label} (${prefs.weighting.unitLabel}).",
                isStarterSample = false,
            )
        return AcousticSessionDetail(
            session = session,
            samples = samples.toList(),
            incidents = incidents.toList(),
        )
    }

    companion object {
        private const val MAX_STORED_SAMPLES = 3600
    }
}
