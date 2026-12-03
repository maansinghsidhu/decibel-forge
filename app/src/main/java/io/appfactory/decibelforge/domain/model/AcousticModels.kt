package io.appfactory.decibelforge.domain.model

import androidx.annotation.StringRes
import io.appfactory.decibelforge.R
import kotlinx.serialization.Serializable

@Serializable
enum class FrequencyWeighting(val unitLabel: String, val shortCode: String, val description: String) {
    A(
        unitLabel = "dBA",
        shortCode = "A-Wt",
        description = "IEC 61672 A-Weighting (Human Ear Sensitivity)",
    ),
    C(
        unitLabel = "dBC",
        shortCode = "C-Wt",
        description = "IEC 61672 C-Weighting (Peak & Low-Frequency Bass)",
    ),
    Z(
        unitLabel = "dBZ",
        shortCode = "Z-Wt",
        description = "Zero-Weighted Flat Acoustic Response",
    ),
    ;

    @get:StringRes
    val descriptionRes: Int
        get() =
            when (this) {
                A -> R.string.weighting_a_desc
                C -> R.string.weighting_c_desc
                Z -> R.string.weighting_z_desc
            }
}

@Serializable
enum class TimeWeighting(val label: String, val riseTimeConstantsSec: Float, val decayTimeConstantsSec: Float) {
    FAST(label = "Fast (125ms)", riseTimeConstantsSec = 0.125f, decayTimeConstantsSec = 0.125f),
    SLOW(label = "Slow (1.0s)", riseTimeConstantsSec = 1.0f, decayTimeConstantsSec = 1.0f),
    IMPULSE(label = "Impulse (35ms)", riseTimeConstantsSec = 0.035f, decayTimeConstantsSec = 1.5f),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                FAST -> R.string.time_weighting_fast
                SLOW -> R.string.time_weighting_slow
                IMPULSE -> R.string.time_weighting_impulse
            }

    @get:StringRes
    val shortNameRes: Int
        get() =
            when (this) {
                FAST -> R.string.time_weighting_fast_short
                SLOW -> R.string.time_weighting_slow_short
                IMPULSE -> R.string.time_weighting_impulse_short
            }
}

@Serializable
enum class SignalSourceMode(val label: String) {
    MICROPHONE("Live Mic"),
    SIMULATED("Lab Signal Gen"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                MICROPHONE -> R.string.source_mode_mic
                SIMULATED -> R.string.source_mode_sim
            }

    @get:StringRes
    val shortChipRes: Int
        get() =
            when (this) {
                MICROPHONE -> R.string.source_chip_mic
                SIMULATED -> R.string.source_chip_lab
            }
}

@Serializable
enum class SimulationProfile(val displayName: String, val nominalDbA: Float) {
    QUIET_STUDIO("Studio Floor (~36 dBA)", 36f),
    OFFICE_CONVERSATION("Office Speech (~62 dBA)", 62f),
    TRAFFIC_STREET("Urban Traffic (~79 dBA)", 79f),
    CONCERT_PEAK("Live Venue (~98 dBA)", 98f),
    CALIBRATION_TONE_1KHZ("1 kHz Ref Tone (94 dB)", 94f),
    IMPULSE_CLAP_DECAY("Room Clap Impulse", 88f),
    ;

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                QUIET_STUDIO -> R.string.sim_profile_quiet_studio
                OFFICE_CONVERSATION -> R.string.sim_profile_office
                TRAFFIC_STREET -> R.string.sim_profile_traffic
                CONCERT_PEAK -> R.string.sim_profile_concert
                CALIBRATION_TONE_1KHZ -> R.string.sim_profile_1khz_tone
                IMPULSE_CLAP_DECAY -> R.string.sim_profile_clap_decay
            }
}

@Serializable
enum class AppThemeMode(val label: String) {
    DARK("Darkroom"),
    LIGHT("Drafting Paper"),
    SYSTEM("System"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                DARK -> R.string.theme_dark
                LIGHT -> R.string.theme_light
                SYSTEM -> R.string.theme_system
            }
}

enum class ExposureRiskLevel(val label: String) {
    SAFE("Safe Continuous"),
    CAUTION("Monitor Duration"),
    HAZARDOUS("Hearing Protection Advised"),
    CRITICAL("Immediate Damage Risk"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SAFE -> R.string.risk_safe
                CAUTION -> R.string.risk_caution
                HAZARDOUS -> R.string.risk_hazardous
                CRITICAL -> R.string.risk_critical
            }
}

@Serializable
data class RtaBandLevel(val centerFreqHz: Float, val label: String, val levelDb: Float, val peakHoldDb: Float)

data class SafeExposureAssessment(
    val currentDbA: Float,
    val nioshMaxMinutes: Double,
    val oshaMaxMinutes: Double,
    val nioshDosePercentPerHour: Float,
    val riskLevel: ExposureRiskLevel,
    val guidanceSummary: String,
)

data class AcousticSnapshot(
    val timestampMs: Long,
    val weightedDb: Float,
    val unweightedZDb: Float,
    val aWeightedDb: Float,
    val cWeightedDb: Float,
    val leqDb: Float,
    val lMaxDb: Float,
    val lMinDb: Float,
    val l90Db: Float,
    val l50Db: Float,
    val l10Db: Float,
    val peakFrequencyHz: Float,
    val rtaBands: List<RtaBandLevel>,
    val waveformSamples: List<Float>,
    val safeExposure: SafeExposureAssessment,
    val sourceMode: SignalSourceMode,
    val exceedanceCount: Int = 0,
    val isThresholdExceeded: Boolean = false,
)

@Serializable
data class AcousticSession(
    val id: String,
    val title: String,
    val locationLabel: String,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val durationSeconds: Int,
    val weighting: FrequencyWeighting,
    val timeWeighting: TimeWeighting,
    val calibrationOffsetDb: Float,
    val leqDb: Float,
    val lMaxDb: Float,
    val lMinDb: Float,
    val l90Db: Float,
    val peakFrequencyHz: Float,
    val thresholdDb: Float,
    val exceedanceCount: Int,
    val notes: String,
    val isStarterSample: Boolean,
)

@Serializable
data class SessionSample(
    val id: Long = 0L,
    val sessionId: String,
    val offsetSeconds: Int,
    val instantDb: Float,
    val leqSoFarDb: Float,
    val peakBandHz: Float,
    val isExceedance: Boolean,
)

@Serializable
data class IncidentMarker(
    val id: String,
    val sessionId: String,
    val timestampEpochMs: Long,
    val offsetSeconds: Int,
    val peakDb: Float,
    val thresholdDb: Float,
    val durationMs: Int,
    val dominantFrequencyHz: Float,
    val label: String,
)

@Serializable
data class AcousticSessionDetail(
    val session: AcousticSession,
    val samples: List<SessionSample>,
    val incidents: List<IncidentMarker>,
)

@Serializable
data class RoomDimensionsMeters(val lengthM: Float = 5.0f, val widthM: Float = 4.0f, val heightM: Float = 2.7f)

@Serializable
data class StandingWaveMode(
    val axis: String,
    val order: Int,
    val frequencyHz: Float,
    val matchedMeasuredPeakHz: Float? = null,
    val prominenceDb: Float? = null,
)

@Serializable
data class Rt60DecayResult(
    val rt60Seconds: Float,
    val t20Seconds: Float,
    val t30Seconds: Float,
    val peakClapDb: Float,
    val noiseFloorDb: Float,
    val regressionR2: Float,
    val roomCharacter: String,
    val decayCurvePointsDb: List<Float>,
    val standingWaveModes: List<StandingWaveMode>,
    val detectedResonancePeaksHz: List<Float>,
)

data class SplReferenceAnchor(val dbA: Int, val title: String, val example: String, val exposureNote: String)

data class RoomTargetBenchmark(val roomType: String, val minRt60Sec: Float, val maxRt60Sec: Float, val advice: String)

data class UserPreferences(
    val weighting: FrequencyWeighting = FrequencyWeighting.A,
    val timeWeighting: TimeWeighting = TimeWeighting.FAST,
    val calibrationOffsetDb: Float = 0.0f,
    val referenceFullScaleSplDb: Float = DEFAULT_FULL_SCALE_SPL_DB,
    val signalSourceMode: SignalSourceMode = SignalSourceMode.MICROPHONE,
    val simulationProfile: SimulationProfile = SimulationProfile.OFFICE_CONVERSATION,
    val thresholdAlertDb: Float = 85.0f,
    val thresholdHapticsEnabled: Boolean = true,
    val peakHoldEnabled: Boolean = true,
    val dynamicColorEnabled: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
) {
    companion object {
        const val DEFAULT_FULL_SCALE_SPL_DB = 108.0f
        const val MIN_CALIBRATION_OFFSET_DB = -15.0f
        const val MAX_CALIBRATION_OFFSET_DB = 15.0f
        const val MIN_THRESHOLD_DB = 40.0f
        const val MAX_THRESHOLD_DB = 125.0f
    }
}

enum class ProFeatureGate(val title: String, val summary: String) {
    SESSION_LOGGING(
        title = "Long-Duration Session & Incident Logger",
        summary = "Record timestamped LAeq/LMax timelines & exceedance markers without storing raw audio.",
    ),
    RT60_ACOUSTICS(
        title = "Room RT60 Clap-Decay & Standing-Wave Finder",
        summary = "Measure reverberation time (T20/T30 -> RT60) and match axial room resonance modes.",
    ),
    CUSTOM_THRESHOLD_ALERTS(
        title = "Custom dB Threshold Alert Triggers",
        summary = "Set calibrated exceedance thresholds with tactile haptics & event counters.",
    ),
    SIGNED_REPORT_EXPORT(
        title = "Signed Acoustic Report Export (PDF / CSV / JSON)",
        summary = "Generate SHA-256 checksummed reports with calibration & weighting metadata.",
    ),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                SESSION_LOGGING -> R.string.pro_gate_session_logging_title
                RT60_ACOUSTICS -> R.string.pro_gate_rt60_title
                CUSTOM_THRESHOLD_ALERTS -> R.string.pro_gate_threshold_title
                SIGNED_REPORT_EXPORT -> R.string.pro_gate_export_title
            }

    @get:StringRes
    val summaryRes: Int
        get() =
            when (this) {
                SESSION_LOGGING -> R.string.pro_gate_session_logging_summary
                RT60_ACOUSTICS -> R.string.pro_gate_rt60_summary
                CUSTOM_THRESHOLD_ALERTS -> R.string.pro_gate_threshold_summary
                SIGNED_REPORT_EXPORT -> R.string.pro_gate_export_summary
            }
}
