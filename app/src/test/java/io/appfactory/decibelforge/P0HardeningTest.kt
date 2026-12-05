package io.appfactory.decibelforge

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.decibelforge.data.audio.AudioCaptureSource
import io.appfactory.decibelforge.data.audio.AudioFrame
import io.appfactory.decibelforge.data.audio.LiveAcousticMonitor
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.data.local.db.DecibelForgeDatabase
import io.appfactory.decibelforge.data.repository.RoomAcousticSessionRepository
import io.appfactory.decibelforge.domain.engine.AcousticMeterEngine
import io.appfactory.decibelforge.domain.engine.AcousticReportExporter
import io.appfactory.decibelforge.domain.engine.FftProcessor
import io.appfactory.decibelforge.domain.engine.RoomAcousticsAnalyzer
import io.appfactory.decibelforge.domain.model.AcousticBackupBundle
import io.appfactory.decibelforge.domain.model.AcousticBackupValidator
import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.domain.model.BackupPreferencesSnapshot
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.IncidentMarker
import io.appfactory.decibelforge.domain.model.RoomDimensionsMeters
import io.appfactory.decibelforge.domain.model.SessionSample
import io.appfactory.decibelforge.domain.model.SignalSourceMode
import io.appfactory.decibelforge.domain.model.SimulationProfile
import io.appfactory.decibelforge.domain.model.TimeWeighting
import io.appfactory.decibelforge.domain.model.UserPreferences
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.LiveLoggingNotificationState
import io.appfactory.decibelforge.platform.LocalPreviewEntitlementRepository
import io.appfactory.decibelforge.platform.LoggingNotificationBridge
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class P0HardeningTest {
    private lateinit var context: Context
    private lateinit var database: DecibelForgeDatabase
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database =
            Room
                .inMemoryDatabaseBuilder(context, DecibelForgeDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        tempDir = Files.createTempDirectory("decibel_p0_test").toFile()
        LoggingNotificationBridge.update(LiveLoggingNotificationState(active = false))
    }

    @After
    fun tearDown() {
        LoggingNotificationBridge.update(LiveLoggingNotificationState(active = false))
        database.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `fftProcessor and acousticMeterEngine sanitize NaN and Infinity samples and preferences`() {
        val fft = FftProcessor(4096)
        val corruptedSamples =
            FloatArray(4096) { idx ->
                when (idx % 5) {
                    0 -> Float.NaN
                    1 -> Float.POSITIVE_INFINITY
                    2 -> Float.NEGATIVE_INFINITY
                    else -> 0.25f
                }
            }

        val spectrum = fft.computeOneSidedPowerSpectrum(corruptedSamples, sampleRateHz = 0)
        assertTrue(spectrum.binPowers.all { it.isFinite() && it >= 0.0 })

        val engine = AcousticMeterEngine(fftProcessor = fft)
        val badPrefs =
            UserPreferences(
                calibrationOffsetDb = Float.NaN,
                referenceFullScaleSplDb = Float.POSITIVE_INFINITY,
                thresholdAlertDb = Float.NEGATIVE_INFINITY,
            )
        val snapshot =
            engine.processFrame(
                samples = corruptedSamples,
                preferences = badPrefs,
                frameDurationMs = Float.NaN,
                timestampMs = 1_000L,
            )

        assertTrue(snapshot.weightedDb.isFinite())
        assertTrue(snapshot.leqDb.isFinite())
        assertTrue(snapshot.lMaxDb.isFinite())
        assertTrue(snapshot.lMinDb.isFinite())
        assertTrue(snapshot.l90Db.isFinite())
        assertTrue(snapshot.peakFrequencyHz.isFinite())
        assertTrue(snapshot.rtaBands.all { it.levelDb.isFinite() && it.peakHoldDb.isFinite() })
        assertTrue(snapshot.waveformSamples.all { it.isFinite() })
    }

    @Test
    fun `roomAcousticsAnalyzer filters non-finite decay frames and dimensions`() {
        val result =
            RoomAcousticsAnalyzer.analyzeDecayEnvelope(
                framesDb = listOf(Float.NaN, 92f, 84f, Float.POSITIVE_INFINITY, 74f, 62f, 50f),
                frameIntervalMs = Float.NaN,
                rtaBands = emptyList(),
                roomDimensions =
                RoomDimensionsMeters(
                    lengthM = Float.NaN,
                    widthM = Float.POSITIVE_INFINITY,
                    heightM = Float.NEGATIVE_INFINITY,
                ),
            )

        assertTrue(result.rt60Seconds.isFinite())
        assertTrue(result.peakClapDb.isFinite())
        assertTrue(result.noiseFloorDb.isFinite())
        assertTrue(result.decayCurvePointsDb.all { it.isFinite() })
        assertTrue(result.standingWaveModes.all { it.frequencyHz.isFinite() && it.frequencyHz > 0f })
    }

    @Test
    fun `reportExporter neutralizes CSV formula injection and non-finite metrics`() {
        val session =
            AcousticSession(
                id = "=CMD|'/C calc'!A0",
                title = "=SUM(A1:A5)",
                locationLabel = "+1234",
                startedAtEpochMs = 1_700_000_000_000L,
                endedAtEpochMs = 1_700_000_010_000L,
                durationSeconds = 10,
                weighting = FrequencyWeighting.A,
                timeWeighting = TimeWeighting.FAST,
                calibrationOffsetDb = Float.NaN,
                leqDb = Float.POSITIVE_INFINITY,
                lMaxDb = 88.5f,
                lMinDb = Float.NEGATIVE_INFINITY,
                l90Db = 44.0f,
                peakFrequencyHz = 1000f,
                thresholdDb = 85f,
                exceedanceCount = 1,
                notes = "Audit",
                isStarterSample = false,
            )
        val detail =
            AcousticSessionDetail(
                session = session,
                samples =
                listOf(
                    SessionSample(1L, session.id, 0, Float.NaN, Float.POSITIVE_INFINITY, 500f, false),
                ),
                incidents =
                listOf(
                    IncidentMarker(
                        id = "-inc-1",
                        sessionId = session.id,
                        timestampEpochMs = 1_700_000_005_000L,
                        offsetSeconds = 5,
                        peakDb = Float.NaN,
                        thresholdDb = 85f,
                        durationMs = 500,
                        dominantFrequencyHz = 1000f,
                        label = "@evil,formula\n-2+3",
                    ),
                ),
            )

        val csv = AcousticReportExporter.toCsvReport(detail)
        assertTrue(csv.contains("# SessionId,'=CMD|'/C calc'!A0"))
        assertTrue(csv.contains("# Title,'=SUM(A1:A5)"))
        assertTrue(csv.contains("# Location,'+1234"))
        assertTrue(csv.contains("'-inc-1,"))
        assertTrue(csv.contains("'@evil;formula -2+3"))
        assertFalse(csv.contains("NaN"))
        assertFalse(csv.contains("Infinity"))

        val json = AcousticReportExporter.toJsonReport(detail)
        val decoded = AcousticReportExporter.fromJsonReport(json)
        assertTrue(decoded.session.leqDb.isFinite())
        assertTrue(decoded.samples.all { it.instantDb.isFinite() && it.leqSoFarDb.isFinite() })
    }

    @Test
    fun `liveAcousticMonitor sets notification bridge active synchronously on startLoggingSession`() = runTest {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val entDs = PreferenceDataStoreFactory.create(scope = dsScope) { File(tempDir, "ent.preferences_pb") }
        val prefsDs = PreferenceDataStoreFactory.create(scope = dsScope) { File(tempDir, "prefs.preferences_pb") }
        val entitlements = LocalPreviewEntitlementRepository(entDs, dsScope)
        entitlements.setPreviewTier(AppTier.PRO)
        val prefsRepo = UserPreferencesRepository(prefsDs)
        val sessionRepo = RoomAcousticSessionRepository(database.acousticSessionDao(), entitlements)
        val fakeAudio =
            object : AudioCaptureSource {
                override fun hasMicrophonePermission(): Boolean = false

                override fun observeFrames(
                    requestedMode: SignalSourceMode,
                    simulationProfile: SimulationProfile,
                ): Flow<AudioFrame> = emptyFlow()
            }
        val monitor =
            LiveAcousticMonitor(
                appContext = context,
                preferencesRepository = prefsRepo,
                sessionRepository = sessionRepo,
                entitlementRepository = entitlements,
                audioCaptureSource = fakeAudio,
            )

        assertFalse(LoggingNotificationBridge.liveSummary.value.active)
        val startResult = monitor.startLoggingSession("Studio Check", "Booth A")
        assertTrue(startResult.isSuccess)
        assertTrue(LoggingNotificationBridge.liveSummary.value.active)
        assertTrue(monitor.state.value.isLogging)

        val stopResult = monitor.stopAndSaveSession()
        assertTrue(stopResult.isSuccess)
        assertFalse(LoggingNotificationBridge.liveSummary.value.active)
        assertFalse(monitor.state.value.isLogging)
    }

    @Test
    fun `backupValidator rejects invalid schema and restore resets sample primary keys`() = runTest {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val entDs = PreferenceDataStoreFactory.create(scope = dsScope) { File(tempDir, "ent2.preferences_pb") }
        val entitlements = LocalPreviewEntitlementRepository(entDs, dsScope)
        entitlements.setPreviewTier(AppTier.PRO)
        val sessionRepo = RoomAcousticSessionRepository(database.acousticSessionDao(), entitlements)

        val validSession =
            AcousticSession(
                id = "remote-1",
                title = "Remote Session",
                locationLabel = "Room B",
                startedAtEpochMs = 1_700_000_000_000L,
                endedAtEpochMs = 1_700_000_030_000L,
                durationSeconds = 30,
                weighting = FrequencyWeighting.A,
                timeWeighting = TimeWeighting.FAST,
                calibrationOffsetDb = 0f,
                leqDb = 65f,
                lMaxDb = 72f,
                lMinDb = 52f,
                l90Db = 55f,
                peakFrequencyHz = 500f,
                thresholdDb = 85f,
                exceedanceCount = 0,
                notes = "Synced",
                isStarterSample = false,
            )
        val localSession = validSession.copy(id = "local-1", title = "Local Session")
        sessionRepo.saveSessionWithDetails(
            session = localSession,
            samples = listOf(SessionSample(10L, "local-1", 0, 60f, 60f, 500f, false)),
            incidents = emptyList(),
        )

        val badVersionBundle =
            AcousticBackupBundle(
                schemaVersion = 99,
                exportedAtEpochMs = 1_700_000_050_000L,
                preferences = BackupPreferencesSnapshot(),
                sessions = listOf(AcousticSessionDetail(validSession, emptyList(), emptyList())),
            )
        assertTrue(AcousticBackupValidator.filterValidSessions(badVersionBundle).isEmpty())

        val badFloatDetail =
            AcousticSessionDetail(
                session = validSession.copy(id = "bad-float", leqDb = Float.NaN),
                samples = emptyList(),
                incidents = emptyList(),
            )
        val validDetail =
            AcousticSessionDetail(
                session = validSession,
                samples = listOf(SessionSample(10L, "remote-1", 0, 65f, 65f, 500f, false)),
                incidents = emptyList(),
            )
        val mixedBundle =
            AcousticBackupBundle(
                schemaVersion = AcousticBackupValidator.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMs = 1_700_000_050_000L,
                preferences = BackupPreferencesSnapshot(),
                sessions = listOf(badFloatDetail, validDetail),
            )
        val filtered = AcousticBackupValidator.filterValidSessions(mixedBundle)
        assertEquals(1, filtered.size)

        val restored = sessionRepo.restoreMissingSessions(filtered)
        assertEquals(1, restored)
        val localAfter = sessionRepo.getSessionDetail("local-1")
        val remoteAfter = sessionRepo.getSessionDetail("remote-1")
        assertEquals(1, localAfter?.samples?.size)
        assertEquals(1, remoteAfter?.samples?.size)
    }
}
