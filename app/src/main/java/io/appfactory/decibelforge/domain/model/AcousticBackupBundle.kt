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
    fun toUserPreferences(base: UserPreferences = UserPreferences()): UserPreferences = base.copy(
        weighting = weighting,
        timeWeighting = timeWeighting,
        calibrationOffsetDb = calibrationOffsetDb,
        thresholdAlertDb = thresholdAlertDb,
        thresholdHapticsEnabled = thresholdHapticsEnabled,
        peakHoldEnabled = peakHoldEnabled,
        dynamicColorEnabled = dynamicColorEnabled,
        themeMode = themeMode,
    )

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
    val schemaVersion: Int = 1,
    val appId: String = "io.appfactory.decibelforge",
    val exportedAtEpochMs: Long,
    val preferences: BackupPreferencesSnapshot,
    val sessions: List<AcousticSessionDetail>,
)
