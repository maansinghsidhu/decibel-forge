package io.appfactory.decibelforge.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.decibelforge.domain.model.AppThemeMode
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.SignalSourceMode
import io.appfactory.decibelforge.domain.model.SimulationProfile
import io.appfactory.decibelforge.domain.model.TimeWeighting
import io.appfactory.decibelforge.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPrefsDataStore by preferencesDataStore(
    name = "decibel_forge_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.userPrefsDataStore)

    private object Keys {
        val weighting = stringPreferencesKey("weighting")
        val timeWeighting = stringPreferencesKey("time_weighting")
        val calibrationOffsetDb = floatPreferencesKey("calibration_offset_db")
        val referenceFullScaleSplDb = floatPreferencesKey("ref_full_scale_spl_db")
        val signalSourceMode = stringPreferencesKey("signal_source_mode")
        val simulationProfile = stringPreferencesKey("simulation_profile")
        val thresholdAlertDb = floatPreferencesKey("threshold_alert_db")
        val thresholdHapticsEnabled = booleanPreferencesKey("threshold_haptics_enabled")
        val peakHoldEnabled = booleanPreferencesKey("peak_hold_enabled")
        val dynamicColorEnabled = booleanPreferencesKey("dynamic_color_enabled")
        val themeMode = stringPreferencesKey("theme_mode")
    }

    val preferences: Flow<UserPreferences> =
        dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }.map { prefs ->
                val rawCal = prefs[Keys.calibrationOffsetDb]?.takeIf { it.isFinite() } ?: 0.0f
                val rawFullScale =
                    prefs[Keys.referenceFullScaleSplDb]?.takeIf { it.isFinite() }
                        ?: UserPreferences.DEFAULT_FULL_SCALE_SPL_DB
                val rawThreshold = prefs[Keys.thresholdAlertDb]?.takeIf { it.isFinite() } ?: 85.0f
                UserPreferences(
                    weighting = parseEnum(prefs[Keys.weighting], FrequencyWeighting.A),
                    timeWeighting = parseEnum(prefs[Keys.timeWeighting], TimeWeighting.FAST),
                    calibrationOffsetDb =
                    rawCal.coerceIn(
                        UserPreferences.MIN_CALIBRATION_OFFSET_DB,
                        UserPreferences.MAX_CALIBRATION_OFFSET_DB,
                    ),
                    referenceFullScaleSplDb = rawFullScale.coerceIn(80.0f, 130.0f),
                    signalSourceMode = parseEnum(prefs[Keys.signalSourceMode], SignalSourceMode.MICROPHONE),
                    simulationProfile = parseEnum(prefs[Keys.simulationProfile], SimulationProfile.OFFICE_CONVERSATION),
                    thresholdAlertDb =
                    rawThreshold.coerceIn(
                        UserPreferences.MIN_THRESHOLD_DB,
                        UserPreferences.MAX_THRESHOLD_DB,
                    ),
                    thresholdHapticsEnabled = prefs[Keys.thresholdHapticsEnabled] ?: true,
                    peakHoldEnabled = prefs[Keys.peakHoldEnabled] ?: true,
                    dynamicColorEnabled = prefs[Keys.dynamicColorEnabled] ?: false,
                    themeMode = parseEnum(prefs[Keys.themeMode], AppThemeMode.DARK),
                )
            }

    suspend fun setWeighting(weighting: FrequencyWeighting) {
        dataStore.edit { it[Keys.weighting] = weighting.name }
    }

    suspend fun setTimeWeighting(timeWeighting: TimeWeighting) {
        dataStore.edit { it[Keys.timeWeighting] = timeWeighting.name }
    }

    suspend fun setCalibrationOffsetDb(offsetDb: Float) {
        val finiteOffset = if (offsetDb.isFinite()) offsetDb else 0.0f
        val clamped =
            finiteOffset.coerceIn(
                UserPreferences.MIN_CALIBRATION_OFFSET_DB,
                UserPreferences.MAX_CALIBRATION_OFFSET_DB,
            )
        dataStore.edit { it[Keys.calibrationOffsetDb] = clamped }
    }

    suspend fun setSignalSourceMode(mode: SignalSourceMode) {
        dataStore.edit { it[Keys.signalSourceMode] = mode.name }
    }

    suspend fun setSimulationProfile(profile: SimulationProfile) {
        dataStore.edit { it[Keys.simulationProfile] = profile.name }
    }

    suspend fun setThresholdAlertDb(thresholdDb: Float) {
        val finiteThreshold = if (thresholdDb.isFinite()) thresholdDb else 85.0f
        val clamped =
            finiteThreshold.coerceIn(
                UserPreferences.MIN_THRESHOLD_DB,
                UserPreferences.MAX_THRESHOLD_DB,
            )
        dataStore.edit { it[Keys.thresholdAlertDb] = clamped }
    }

    suspend fun updateDisplaySettings(
        themeMode: AppThemeMode? = null,
        dynamicColorEnabled: Boolean? = null,
        peakHoldEnabled: Boolean? = null,
        thresholdHapticsEnabled: Boolean? = null,
    ) {
        dataStore.edit { prefs ->
            themeMode?.let { prefs[Keys.themeMode] = it.name }
            dynamicColorEnabled?.let { prefs[Keys.dynamicColorEnabled] = it }
            peakHoldEnabled?.let { prefs[Keys.peakHoldEnabled] = it }
            thresholdHapticsEnabled?.let { prefs[Keys.thresholdHapticsEnabled] = it }
        }
    }
}

private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T = if (raw == null) {
    fallback
} else {
    runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
}
