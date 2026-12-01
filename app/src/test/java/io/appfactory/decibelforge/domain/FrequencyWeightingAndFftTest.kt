package io.appfactory.decibelforge.domain

import io.appfactory.decibelforge.domain.engine.FftProcessor
import io.appfactory.decibelforge.domain.engine.FrequencyWeightingCalculator
import io.appfactory.decibelforge.domain.engine.ThirdOctaveRtaAnalyzer
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin

class FrequencyWeightingAndFftTest {
    @Test
    fun `iec 61672 weighting curves match standard reference values`() {
        assertEquals(0.0, FrequencyWeightingCalculator.weightingDb(1000.0, FrequencyWeighting.A), 0.05)
        assertEquals(0.0, FrequencyWeightingCalculator.weightingDb(1000.0, FrequencyWeighting.C), 0.05)
        assertEquals(0.0, FrequencyWeightingCalculator.weightingDb(1000.0, FrequencyWeighting.Z), 0.0001)

        assertEquals(-19.1, FrequencyWeightingCalculator.weightingDb(100.0, FrequencyWeighting.A), 0.25)
        assertEquals(-0.3, FrequencyWeightingCalculator.weightingDb(100.0, FrequencyWeighting.C), 0.2)

        assertEquals(-39.4, FrequencyWeightingCalculator.weightingDb(31.5, FrequencyWeighting.A), 0.35)
        assertEquals(-3.0, FrequencyWeightingCalculator.weightingDb(31.5, FrequencyWeighting.C), 0.25)

        assertEquals(1.0, FrequencyWeightingCalculator.weightingDb(4000.0, FrequencyWeighting.A), 0.2)
        assertEquals(-6.6, FrequencyWeightingCalculator.weightingDb(16000.0, FrequencyWeighting.A), 0.3)
    }

    @Test
    fun `radix2 fft locates 1khz sine peak and preserves parseval rms power`() {
        val sampleRate = 44100
        val fftSize = 4096
        val targetFreq = 1000.0
        val amplitude = 0.5f
        val samples =
            FloatArray(fftSize) { i ->
                (amplitude * sin(2.0 * PI * targetFreq * i / sampleRate)).toFloat()
            }

        val processor = FftProcessor(fftSize)
        val spectrum = processor.computeOneSidedPowerSpectrum(samples, sampleRate)

        var peakBin = 0
        var maxPower = -1.0
        for (i in spectrum.binPowers.indices) {
            if (spectrum.binPowers[i] > maxPower) {
                maxPower = spectrum.binPowers[i]
                peakBin = i
            }
        }

        val detectedFreq = peakBin * spectrum.binResolutionHz
        assertTrue("Expected peak near 1000Hz, got $detectedFreq", abs(detectedFreq - targetFreq) < 15.0)

        val totalPower = spectrum.binPowers.sum()
        val expectedPower = (amplitude * amplitude) / 2.0
        val totalDbfs = 10.0 * log10(totalPower)
        val expectedDbfs = 10.0 * log10(expectedPower)
        assertEquals(expectedDbfs, totalDbfs, 0.25)
    }

    @Test
    fun `rta analyzer exposes 28 bands and peak hold latches and resets`() {
        val sampleRate = 44100
        val fftSize = 4096
        val processor = FftProcessor(fftSize)
        val rta = ThirdOctaveRtaAnalyzer()

        val loud1k =
            FloatArray(fftSize) { i ->
                (0.4f * sin(2.0 * PI * 1000.0 * i / sampleRate)).toFloat()
            }
        val quiet1k =
            FloatArray(fftSize) { i ->
                (0.02f * sin(2.0 * PI * 1000.0 * i / sampleRate)).toFloat()
            }

        val loudBands =
            rta.analyze(
                processor.computeOneSidedPowerSpectrum(loud1k, sampleRate),
                104f,
                FrequencyWeighting.Z,
            )
        assertEquals(28, loudBands.size)
        assertEquals(31.5f, loudBands.first().centerFreqHz, 0.01f)
        assertEquals(16000f, loudBands.last().centerFreqHz, 0.01f)

        val band1kLoud = loudBands.first { it.centerFreqHz == 1000f }
        val quietBands =
            rta.analyze(
                processor.computeOneSidedPowerSpectrum(quiet1k, sampleRate),
                104f,
                FrequencyWeighting.Z,
            )
        val band1kQuiet = quietBands.first { it.centerFreqHz == 1000f }

        assertTrue(band1kQuiet.peakHoldDb >= band1kLoud.levelDb - 0.1f)
        assertTrue(band1kQuiet.peakHoldDb > band1kQuiet.levelDb + 15f)

        rta.resetPeakHold()
        val postResetBands =
            rta.analyze(
                processor.computeOneSidedPowerSpectrum(quiet1k, sampleRate),
                104f,
                FrequencyWeighting.Z,
            )
        val band1kPostReset = postResetBands.first { it.centerFreqHz == 1000f }
        assertEquals(band1kPostReset.levelDb, band1kPostReset.peakHoldDb, 0.5f)
    }
}
