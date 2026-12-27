package io.appfactory.decibelforge.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class BackupPreferencesSnapshot(
    val weighting: FrequencyWeighting = FrequencyWeighting.A,
    val timeWeighting: TimeWeighting = TimeWeighting.FAST,
    val calibrationOffsetDb: Float = 0.0f,
    val thresholdAlertDb: Float = 85.0f,
    val thresholdHapticsEnabled: Boolean = true,
    val peakHoldEnabled: Boolean = true,
    val dynamicColorEnabled: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
) {
    fun toUserPreferences(base: UserPreferences = UserPreferences()): UserPreferences {
        val safeOffset =
            if (calibrationOffsetDb.isFinite()) calibrationOffsetDb.coerceIn(-15f, 15f) else 0f
        val safeThreshold =
            if (thresholdAlertDb.isFinite()) thresholdAlertDb.coerceIn(40f, 130f) else 85f
        return base.copy(
            weighting = weighting,
            timeWeighting = timeWeighting,
            calibrationOffsetDb = safeOffset,
            thresholdAlertDb = safeThreshold,
            thresholdHapticsEnabled = thresholdHapticsEnabled,
            peakHoldEnabled = peakHoldEnabled,
            dynamicColorEnabled = dynamicColorEnabled,
            themeMode = themeMode,
        )
    }

    companion object {
        fun from(prefs: UserPreferences): BackupPreferencesSnapshot = BackupPreferencesSnapshot(
            weighting = prefs.weighting,
            timeWeighting = prefs.timeWeighting,
            calibrationOffsetDb = prefs.calibrationOffsetDb,
            thresholdAlertDb = prefs.thresholdAlertDb,
            thresholdHapticsEnabled = prefs.thresholdHapticsEnabled,
            peakHoldEnabled = prefs.peakHoldEnabled,
            dynamicColorEnabled = prefs.dynamicColorEnabled,
            themeMode = prefs.themeMode,
        )
    }
}

@Serializable
data class AcousticBackupBundle(
    val schemaVersion: Int = AcousticBackupValidator.CURRENT_SCHEMA_VERSION,
    val appId: String = "io.appfactory.decibelforge",
    val exportedAtEpochMs: Long,
    val preferences: BackupPreferencesSnapshot,
    val sessions: List<AcousticSessionDetail>,
)

object AcousticBackupValidator {
    const val CURRENT_SCHEMA_VERSION = 1
    const val MAX_RESTORE_SESSIONS = 500
    const val MAX_SAMPLES_PER_SESSION = 5_000
    const val MAX_INCIDENTS_PER_SESSION = 500

    fun filterValidSessions(bundle: AcousticBackupBundle): List<AcousticSessionDetail> {
        if (bundle.schemaVersion != CURRENT_SCHEMA_VERSION) return emptyList()
        return bundle.sessions
            .take(MAX_RESTORE_SESSIONS)
            .filter { isValidSessionDetail(it) }
    }

    fun isValidSessionDetail(detail: AcousticSessionDetail): Boolean = isValidSessionHeader(detail) &&
        isValidSamples(detail.samples) &&
        isValidIncidents(detail.incidents)

    private fun isValidSessionHeader(detail: AcousticSessionDetail): Boolean {
        val s = detail.session
        val countsValid =
            s.id.isNotBlank() &&
                s.durationSeconds >= 0 &&
                s.exceedanceCount >= 0 &&
                detail.samples.size <= MAX_SAMPLES_PER_SESSION &&
                detail.incidents.size <= MAX_INCIDENTS_PER_SESSION
        val sessionFloatsValid =
            listOf(
                s.calibrationOffsetDb,
                s.leqDb,
                s.lMaxDb,
                s.lMinDb,
                s.l90Db,
                s.peakFrequencyHz,
                s.thresholdDb,
            ).all { it.isFinite() }
        return countsValid && sessionFloatsValid
    }

    private fun isValidSamples(samples: List<SessionSample>): Boolean = samples.all { sample ->
        sample.offsetSeconds >= 0 &&
            sample.instantDb.isFinite() &&
            sample.leqSoFarDb.isFinite() &&
            sample.peakBandHz.isFinite()
    }

    private fun isValidIncidents(incidents: List<IncidentMarker>): Boolean = incidents.all { inc ->
        inc.id.isNotBlank() &&
            inc.offsetSeconds >= 0 &&
            inc.durationMs >= 0 &&
            inc.peakDb.isFinite() &&
            inc.thresholdDb.isFinite() &&
            inc.dominantFrequencyHz.isFinite()
    }
}
