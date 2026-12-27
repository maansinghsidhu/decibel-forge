package io.appfactory.decibelforge.domain.engine

import io.appfactory.decibelforge.domain.model.ExposureRiskLevel
import io.appfactory.decibelforge.domain.model.SafeExposureAssessment
import java.util.Locale
import kotlin.math.pow

/**
 * Computes OSHA (90 dBA / 5 dB exchange) and NIOSH (85 dBA / 3 dB exchange) safe listening limits.
 */
object SafeExposureCalculator {
    private const val NIOSH_REFERENCE_MINUTES = 480.0
    private const val NIOSH_CRITERION_DBA = 85.0
    private const val NIOSH_EXCHANGE_DB = 3.0

    private const val OSHA_REFERENCE_MINUTES = 480.0
    private const val OSHA_CRITERION_DBA = 90.0
    private const val OSHA_EXCHANGE_DB = 5.0

    fun assess(dbA: Float): SafeExposureAssessment {
        val safeDbA = if (dbA.isFinite()) dbA.coerceIn(0f, 200f) else 0f
        val level = safeDbA.toDouble()
        val nioshMinutes =
            if (level < 80.0) {
                Double.POSITIVE_INFINITY
            } else {
                NIOSH_REFERENCE_MINUTES * 2.0.pow((NIOSH_CRITERION_DBA - level) / NIOSH_EXCHANGE_DB)
            }

        val oshaMinutes =
            if (level < 80.0) {
                Double.POSITIVE_INFINITY
            } else {
                OSHA_REFERENCE_MINUTES * 2.0.pow((OSHA_CRITERION_DBA - level) / OSHA_EXCHANGE_DB)
            }

        val dosePerHour =
            if (nioshMinutes.isInfinite() || nioshMinutes <= 0.0) {
                0f
            } else {
                ((60.0 / nioshMinutes) * 100.0).toFloat().coerceAtMost(9999f)
            }

        val risk =
            when {
                level < 75.0 -> ExposureRiskLevel.SAFE
                level < 85.0 -> ExposureRiskLevel.CAUTION
                level < 100.0 -> ExposureRiskLevel.HAZARDOUS
                else -> ExposureRiskLevel.CRITICAL
            }

        val guidance =
            when {
                nioshMinutes.isInfinite() -> "Safe for continuous 8h+ exposure (below 80 dBA)"
                nioshMinutes >= 60.0 -> {
                    val hrs = nioshMinutes / 60.0
                    String.format(Locale.US, "NIOSH limit: %.1f hr before hearing fatigue", hrs)
                }
                nioshMinutes >= 1.0 -> {
                    String.format(Locale.US, "NIOSH limit: %.0f min — ear protection advised", nioshMinutes)
                }
                else -> {
                    val secs = (nioshMinutes * 60.0).coerceAtLeast(1.0)
                    String.format(Locale.US, "NIOSH limit: %.0f sec — hazardous SPL!", secs)
                }
            }

        return SafeExposureAssessment(
            currentDbA = safeDbA,
            nioshMaxMinutes = nioshMinutes,
            oshaMaxMinutes = oshaMinutes,
            nioshDosePercentPerHour = dosePerHour,
            riskLevel = risk,
            guidanceSummary = guidance,
        )
    }
}
