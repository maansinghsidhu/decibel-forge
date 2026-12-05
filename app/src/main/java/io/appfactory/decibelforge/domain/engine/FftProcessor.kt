package io.appfactory.decibelforge.domain.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class PowerSpectrum(
    val sampleRateHz: Int,
    val fftSize: Int,
    val binResolutionHz: Double,
    val binPowers: DoubleArray,
)

/**
 * Pure-Kotlin Radix-2 Cooley-Tukey FFT with Hann window and Parseval-normalized one-sided power bins.
 */
class FftProcessor(val fftSize: Int = DEFAULT_FFT_SIZE) {
    init {
        require(fftSize >= 64 && (fftSize and (fftSize - 1)) == 0) {
            "FFT size must be a power of 2 >= 64, got $fftSize"
        }
    }

    private val hannWindow =
        DoubleArray(fftSize) { i ->
            0.5 * (1.0 - cos((2.0 * PI * i) / (fftSize - 1)))
        }

    private val windowMeanSquarePower: Double =
        hannWindow.sumOf { it * it } / fftSize.toDouble()

    private val bitReversedIndices = IntArray(fftSize).also { table ->
        val bits = Integer.numberOfTrailingZeros(fftSize)
        for (i in 0 until fftSize) {
            table[i] = Integer.reverse(i) ushr (32 - bits)
        }
    }

    fun computeOneSidedPowerSpectrum(samples: FloatArray, sampleRateHz: Int = DEFAULT_SAMPLE_RATE_HZ): PowerSpectrum {
        val safeSampleRateHz = if (sampleRateHz > 0) sampleRateHz else DEFAULT_SAMPLE_RATE_HZ
        val real = DoubleArray(fftSize)
        val imag = DoubleArray(fftSize)
        val copyLen = minOf(samples.size, fftSize)
        for (i in 0 until copyLen) {
            val sample = samples[i]
            val finiteSample = if (sample.isFinite()) sample.toDouble() else 0.0
            real[i] = finiteSample * hannWindow[i]
        }

        fftInPlace(real, imag)

        val half = fftSize / 2
        val powers = DoubleArray(half + 1)
        val scale = fftSize.toDouble() * fftSize.toDouble() * windowMeanSquarePower
        for (k in 0..half) {
            val magSq = real[k] * real[k] + imag[k] * imag[k]
            val factor = if (k == 0 || k == half) 1.0 else 2.0
            val power = (magSq * factor) / scale
            powers[k] = if (power.isFinite() && power >= 0.0) power else 0.0
        }

        return PowerSpectrum(
            sampleRateHz = safeSampleRateHz,
            fftSize = fftSize,
            binResolutionHz = safeSampleRateHz.toDouble() / fftSize.toDouble(),
            binPowers = powers,
        )
    }

    private fun fftInPlace(real: DoubleArray, imag: DoubleArray) {
        for (i in 0 until fftSize) {
            val j = bitReversedIndices[i]
            if (j > i) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
            }
        }

        var stageSize = 2
        while (stageSize <= fftSize) {
            val halfStage = stageSize / 2
            val angleStep = -2.0 * PI / stageSize
            for (start in 0 until fftSize step stageSize) {
                for (k in 0 until halfStage) {
                    val angle = angleStep * k
                    val wr = cos(angle)
                    val wi = sin(angle)
                    val evenIdx = start + k
                    val oddIdx = evenIdx + halfStage
                    val oddReal = wr * real[oddIdx] - wi * imag[oddIdx]
                    val oddImag = wr * imag[oddIdx] + wi * real[oddIdx]
                    real[oddIdx] = real[evenIdx] - oddReal
                    imag[oddIdx] = imag[evenIdx] - oddImag
                    real[evenIdx] += oddReal
                    imag[evenIdx] += oddImag
                }
            }
            stageSize = stageSize shl 1
        }
    }

    companion object {
        const val DEFAULT_FFT_SIZE = 4096
        const val DEFAULT_SAMPLE_RATE_HZ = 44100
    }
}
