package io.appfactory.decibelforge.domain.engine

import io.appfactory.decibelforge.domain.model.SimulationProfile
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Deterministic acoustic signal synthesizer for emulator/CI verification and offline calibration testing.
 */
class SimulatedAcousticEngine(private val sampleRateHz: Int = FftProcessor.DEFAULT_SAMPLE_RATE_HZ) {
    fun generateFrame(
        profile: SimulationProfile,
        frameIndex: Int,
        sampleCount: Int = FftProcessor.DEFAULT_FFT_SIZE,
    ): FloatArray {
        val output = FloatArray(sampleCount)
        val mod = 1.0 + 0.08 * sin(frameIndex * 0.35)
        var rngState = (frameIndex.toLong() + 1L) * 6364136223846793005L + 1442695040888963407L

        for (i in 0 until sampleCount) {
            val t = (frameIndex.toLong() * sampleCount + i).toDouble() / sampleRateHz.toDouble()
            rngState = rngState * 6364136223846793005L + 1442695040888963407L
            val noise = (((rngState ushr 33) and 0xFFFFL).toDouble() / 32768.0) - 1.0

            val sample =
                when (profile) {
                    SimulationProfile.CALIBRATION_TONE_1KHZ -> {
                        // -14.01 dBFS RMS -> 94.0 dB SPL at 108 dB full-scale reference
                        0.281838 * sin(2.0 * PI * 1000.0 * t)
                    }
                    SimulationProfile.QUIET_STUDIO -> {
                        0.00070 * sin(2.0 * PI * 60.0 * t) +
                            0.00024 * sin(2.0 * PI * 315.0 * t) +
                            0.00018 * sin(2.0 * PI * 800.0 * t) +
                            0.00010 * sin(2.0 * PI * 2000.0 * t) +
                            0.00022 * noise
                    }
                    SimulationProfile.OFFICE_CONVERSATION -> {
                        mod * (
                            0.0034 * sin(2.0 * PI * 260.0 * t) +
                                0.0046 * sin(2.0 * PI * 650.0 * t) +
                                0.0036 * sin(2.0 * PI * 1280.0 * t) +
                                0.0018 * sin(2.0 * PI * 2500.0 * t) +
                                0.0012 * noise
                            )
                    }
                    SimulationProfile.TRAFFIC_STREET -> {
                        val surge = 1.0 + 0.14 * sin(frameIndex * 0.25)
                        surge * (
                            0.055 * sin(2.0 * PI * 80.0 * t) +
                                0.032 * sin(2.0 * PI * 200.0 * t) +
                                0.034 * sin(2.0 * PI * 630.0 * t) +
                                0.022 * sin(2.0 * PI * 1600.0 * t) +
                                0.012 * noise
                            )
                    }
                    SimulationProfile.CONCERT_PEAK -> {
                        val beat = 1.0 + 0.10 * sin(frameIndex * 0.6)
                        beat * (
                            0.24 * sin(2.0 * PI * 63.0 * t) +
                                0.18 * sin(2.0 * PI * 160.0 * t) +
                                0.28 * sin(2.0 * PI * 800.0 * t) +
                                0.22 * sin(2.0 * PI * 2200.0 * t) +
                                0.06 * sin(2.0 * PI * 6300.0 * t) +
                                0.05 * noise
                            )
                    }
                    SimulationProfile.IMPULSE_CLAP_DECAY -> {
                        val cycleFrame = frameIndex % 16
                        val elapsedSec = (cycleFrame * sampleCount + i).toDouble() / sampleRateHz.toDouble()
                        // Exponential decay corresponding to ~0.48s RT60 (-60 dB in 0.48s -> exp(-6.908*t/0.48))
                        val env = exp(-14.39 * elapsedSec)
                        val body =
                            0.42 * sin(2.0 * PI * 140.0 * t) +
                                0.35 * sin(2.0 * PI * 640.0 * t) +
                                0.28 * sin(2.0 * PI * 1600.0 * t) +
                                0.20 * noise
                        (env * body) + 0.0005 * noise
                    }
                }

            output[i] = sample.toFloat().coerceIn(-1f, 1f)
        }
        return output
    }
}
