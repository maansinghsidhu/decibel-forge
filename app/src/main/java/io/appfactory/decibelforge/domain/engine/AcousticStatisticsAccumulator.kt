package io.appfactory.decibelforge.domain.engine

import io.appfactory.decibelforge.domain.model.TimeWeighting
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class StatisticsSnapshot(
    val smoothedDb: Float,
    val leqDb: Float,
    val lMaxDb: Float,
    val lMinDb: Float,
    val l90Db: Float,
    val l50Db: Float,
    val l10Db: Float,
    val exceedanceCount: Int,
    val isThresholdExceeded: Boolean,
)

/**
 * Maintains exponential time weighting (Fast/Slow/Impulse), running energy-mean Leq,
 * LMax/LMin, O(1)-memory histogram percentiles (L90/L50/L10), and threshold exceedance counts.
 */
class AcousticStatisticsAccumulator {
    private var smoothedEnergy = 0.0
    private var hasInitialized = false
    private var totalLinearEnergy = 0.0
    private var sampleCount = 0L
    private var lMaxDb = Float.NEGATIVE_INFINITY
    private var lMinDb = Float.POSITIVE_INFINITY
    private val histogram = IntArray(HISTOGRAM_BUCKETS)
    private var exceedanceCount = 0
    private var currentlyExceeding = false

    fun record(
        instantDb: Float,
        frameDurationMs: Float,
        timeWeighting: TimeWeighting,
        thresholdDb: Float,
    ): StatisticsSnapshot {
        val safeInstantDb = if (instantDb.isFinite()) instantDb else MIN_DB
        val safeFrameDurationMs = if (frameDurationMs.isFinite()) frameDurationMs else 93f
        val safeThresholdDb = if (thresholdDb.isFinite()) thresholdDb else 85f
        val clampedDb = safeInstantDb.coerceIn(MIN_DB, MAX_DB)
        val instantEnergy = 10.0.pow(clampedDb / 10.0)
        val dtSec = (safeFrameDurationMs / 1000.0).coerceIn(0.01, 2.0)

        smoothedEnergy =
            if (!hasInitialized) {
                hasInitialized = true
                instantEnergy
            } else {
                val tau =
                    if (instantEnergy >= smoothedEnergy) {
                        timeWeighting.riseTimeConstantsSec.toDouble()
                    } else {
                        timeWeighting.decayTimeConstantsSec.toDouble()
                    }
                val alpha = 1.0 - exp(-dtSec / tau)
                smoothedEnergy + alpha * (instantEnergy - smoothedEnergy)
            }

        val smoothedDb = (10.0 * log10(smoothedEnergy.coerceAtLeast(1e-12))).toFloat()

        sampleCount += 1L
        totalLinearEnergy += instantEnergy
        val leqDb = (10.0 * log10((totalLinearEnergy / sampleCount).coerceAtLeast(1e-12))).toFloat()

        lMaxDb = max(lMaxDb, smoothedDb)
        lMinDb = min(lMinDb, smoothedDb)

        val bucket = ((smoothedDb - MIN_DB) * BUCKETS_PER_DB).toInt().coerceIn(0, HISTOGRAM_BUCKETS - 1)
        histogram[bucket] += 1

        if (!currentlyExceeding && smoothedDb >= safeThresholdDb) {
            currentlyExceeding = true
            exceedanceCount += 1
        } else if (currentlyExceeding && smoothedDb < safeThresholdDb - HYSTERESIS_DB) {
            currentlyExceeding = false
        }

        return StatisticsSnapshot(
            smoothedDb = smoothedDb,
            leqDb = leqDb,
            lMaxDb = lMaxDb,
            lMinDb = lMinDb,
            l90Db = percentileExceeded(0.90),
            l50Db = percentileExceeded(0.50),
            l10Db = percentileExceeded(0.10),
            exceedanceCount = exceedanceCount,
            isThresholdExceeded = currentlyExceeding,
        )
    }

    /**
     * L_n is the level exceeded n% of the measurement duration,
     * which corresponds to the (100 - n)th percentile from the bottom of the distribution.
     */
    private fun percentileExceeded(fractionExceeded: Double): Float {
        var resolved = MAX_DB
        if (sampleCount <= 0L) {
            resolved = MIN_DB
        } else {
            val targetRank = ((1.0 - fractionExceeded) * sampleCount).toLong().coerceIn(1L, sampleCount)
            var cumulative = 0L
            for (i in histogram.indices) {
                cumulative += histogram[i]
                if (cumulative >= targetRank) {
                    resolved = MIN_DB + (i.toFloat() / BUCKETS_PER_DB)
                    break
                }
            }
        }
        return resolved
    }

    fun reset() {
        smoothedEnergy = 0.0
        hasInitialized = false
        totalLinearEnergy = 0.0
        sampleCount = 0L
        lMaxDb = Float.NEGATIVE_INFINITY
        lMinDb = Float.POSITIVE_INFINITY
        histogram.fill(0)
        exceedanceCount = 0
        currentlyExceeding = false
    }

    companion object {
        private const val MIN_DB = 0f
        private const val MAX_DB = 140f
        private const val BUCKETS_PER_DB = 10
        private const val HISTOGRAM_BUCKETS = 1401
        private const val HYSTERESIS_DB = 1.5f
    }
}
