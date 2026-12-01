package io.appfactory.decibelforge.domain.engine

import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Exact IEC 61672-1 analytical frequency-weighting transfer curves for A, C, and Z weighting.
 */
object FrequencyWeightingCalculator {
    private const val F1 = 20.598997
    private const val F2 = 107.65265
    private const val F3 = 737.86223
    private const val F4 = 12194.217

    private val aRef1kHz = rawAWeightingRatio(1000.0)
    private val cRef1kHz = rawCWeightingRatio(1000.0)

    fun weightingDb(frequencyHz: Double, weighting: FrequencyWeighting): Double {
        if (frequencyHz <= 0.0) return -120.0
        return when (weighting) {
            FrequencyWeighting.Z -> 0.0
            FrequencyWeighting.A -> {
                val ratio = rawAWeightingRatio(frequencyHz) / aRef1kHz
                if (ratio <= 1e-12) -120.0 else 20.0 * log10(ratio)
            }
            FrequencyWeighting.C -> {
                val ratio = rawCWeightingRatio(frequencyHz) / cRef1kHz
                if (ratio <= 1e-12) -120.0 else 20.0 * log10(ratio)
            }
        }
    }

    fun linearPowerGain(frequencyHz: Double, weighting: FrequencyWeighting): Double {
        if (weighting == FrequencyWeighting.Z) return 1.0
        val db = weightingDb(frequencyHz, weighting)
        return 10.0.pow(db / 10.0)
    }

    private fun rawAWeightingRatio(f: Double): Double {
        val f2 = f * f
        val f4 = f2 * f2
        val num = F4 * F4 * f4
        val den =
            (f2 + F1 * F1) *
                sqrt((f2 + F2 * F2) * (f2 + F3 * F3)) *
                (f2 + F4 * F4)
        return if (den <= 0.0) 0.0 else num / den
    }

    private fun rawCWeightingRatio(f: Double): Double {
        val f2 = f * f
        val num = F4 * F4 * f2
        val den = (f2 + F1 * F1) * (f2 + F4 * F4)
        return if (den <= 0.0) 0.0 else num / den
    }
}
