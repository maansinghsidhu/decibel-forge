package io.appfactory.decibelforge.domain.engine

import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.RtaBandLevel
import kotlin.math.log10
import kotlin.math.pow

/**
 * 28-band IEC 61260 1/3-octave Real-Time Analyzer (31.5 Hz to 16 kHz) with resettable peak hold.
 */
class ThirdOctaveRtaAnalyzer {
    private val peakHoldLevels = FloatArray(CENTER_FREQUENCIES_HZ.size) { FLOOR_DB }

    fun analyze(spectrum: PowerSpectrum, splOffsetDb: Float, weighting: FrequencyWeighting): List<RtaBandLevel> {
        val safeOffset = if (splOffsetDb.isFinite()) splOffsetDb else 94.0f
        val halfRatio = 2.0.pow(1.0 / 6.0)
        val bandPowers = DoubleArray(CENTER_FREQUENCIES_HZ.size)
        val binRes = spectrum.binResolutionHz

        for (bin in 1 until spectrum.binPowers.size) {
            val freq = bin * binRes
            val gain = FrequencyWeightingCalculator.linearPowerGain(freq, weighting)
            val rawPower = spectrum.binPowers[bin]
            val safeBinPower = if (rawPower.isFinite() && rawPower >= 0.0) rawPower else 0.0
            val weightedPower = safeBinPower * gain

            for (bandIdx in CENTER_FREQUENCIES_HZ.indices) {
                val fc = CENTER_FREQUENCIES_HZ[bandIdx].toDouble()
                val lowEdge = fc / halfRatio
                val highEdge = fc * halfRatio
                if (freq >= lowEdge && freq < highEdge) {
                    bandPowers[bandIdx] += weightedPower
                    break
                }
            }
        }

        return CENTER_FREQUENCIES_HZ.mapIndexed { idx, fc ->
            val p = bandPowers[idx].coerceAtLeast(MIN_POWER)
            val rawDb = (10.0 * log10(p) + safeOffset).toFloat()
            val levelDb = if (rawDb.isFinite()) rawDb.coerceIn(FLOOR_DB, CEILING_DB) else FLOOR_DB
            if (levelDb > peakHoldLevels[idx]) {
                peakHoldLevels[idx] = levelDb
            }
            RtaBandLevel(
                centerFreqHz = fc,
                label = BAND_LABELS[idx],
                levelDb = levelDb,
                peakHoldDb = peakHoldLevels[idx],
            )
        }
    }

    fun resetPeakHold() {
        for (i in peakHoldLevels.indices) {
            peakHoldLevels[i] = FLOOR_DB
        }
    }

    companion object {
        private const val MIN_POWER = 1e-13
        private const val FLOOR_DB = 10f
        private const val CEILING_DB = 140f

        val CENTER_FREQUENCIES_HZ =
            floatArrayOf(
                31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f, 200f, 250f,
                315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f, 2000f, 2500f,
                3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f,
            )

        val BAND_LABELS =
            listOf(
                "31.5", "40", "50", "63", "80", "100", "125", "160", "200", "250",
                "315", "400", "500", "630", "800", "1k", "1.25k", "1.6k", "2k", "2.5k",
                "3.15k", "4k", "5k", "6.3k", "8k", "10k", "12.5k", "16k",
            )
    }
}
