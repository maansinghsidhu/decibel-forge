package io.appfactory.decibelforge.domain.engine

import io.appfactory.decibelforge.domain.model.AcousticSnapshot
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.UserPreferences
import kotlin.math.log10

/**
 * Pure-Kotlin acoustic DSP pipeline combining Radix-2 FFT, IEC 61672 A/C/Z frequency weighting,
 * 28-band 1/3-octave RTA, time-weighted statistics, and NIOSH/OSHA safe exposure analysis.
 */
class AcousticMeterEngine(
    private val sampleRateHz: Int = FftProcessor.DEFAULT_SAMPLE_RATE_HZ,
    private val fftProcessor: FftProcessor = FftProcessor(FftProcessor.DEFAULT_FFT_SIZE),
    private val rtaAnalyzer: ThirdOctaveRtaAnalyzer = ThirdOctaveRtaAnalyzer(),
    private val statsAccumulator: AcousticStatisticsAccumulator = AcousticStatisticsAccumulator(),
) {
    fun processFrame(
        samples: FloatArray,
        preferences: UserPreferences,
        frameDurationMs: Float = DEFAULT_FRAME_DURATION_MS,
        timestampMs: Long = System.currentTimeMillis(),
    ): AcousticSnapshot {
        val config = sanitizeConfig(preferences, frameDurationMs)
        val spectrum = fftProcessor.computeOneSidedPowerSpectrum(samples, sampleRateHz)
        val powerSummary = accumulateWeightedPowers(spectrum, preferences.weighting)

        val zDb = toSplDb(powerSummary.zPower, config.splOffsetDb)
        val aDb = toSplDb(powerSummary.aPower, config.splOffsetDb)
        val cDb = toSplDb(powerSummary.cPower, config.splOffsetDb)

        val activeInstantDb =
            when (preferences.weighting) {
                FrequencyWeighting.A -> aDb
                FrequencyWeighting.C -> cDb
                FrequencyWeighting.Z -> zDb
            }

        val stats =
            statsAccumulator.record(
                instantDb = activeInstantDb,
                frameDurationMs = config.frameDurationMs,
                timeWeighting = preferences.timeWeighting,
                thresholdDb = config.thresholdDb,
            )

        val rtaBands = rtaAnalyzer.analyze(spectrum, config.splOffsetDb, preferences.weighting)
        val waveform = downsampleWaveform(samples, WAVEFORM_PREVIEW_POINTS)
        val safeExposure = SafeExposureCalculator.assess(aDb)
        val peakFreqHz = (powerSummary.peakBin * spectrum.binResolutionHz).toFloat()

        return AcousticSnapshot(
            timestampMs = timestampMs,
            weightedDb = stats.smoothedDb,
            unweightedZDb = zDb,
            aWeightedDb = aDb,
            cWeightedDb = cDb,
            leqDb = stats.leqDb,
            lMaxDb = stats.lMaxDb,
            lMinDb = stats.lMinDb,
            l90Db = stats.l90Db,
            l50Db = stats.l50Db,
            l10Db = stats.l10Db,
            peakFrequencyHz = peakFreqHz,
            rtaBands = rtaBands,
            waveformSamples = waveform,
            safeExposure = safeExposure,
            sourceMode = preferences.signalSourceMode,
            exceedanceCount = stats.exceedanceCount,
            isThresholdExceeded = stats.isThresholdExceeded,
        )
    }

    private fun sanitizeConfig(preferences: UserPreferences, frameDurationMs: Float): SanitizedFrameConfig {
        val rawCalOffset = if (preferences.calibrationOffsetDb.isFinite()) preferences.calibrationOffsetDb else 0.0f
        val clampedOffset =
            rawCalOffset.coerceIn(
                UserPreferences.MIN_CALIBRATION_OFFSET_DB,
                UserPreferences.MAX_CALIBRATION_OFFSET_DB,
            )
        val safeFullScale =
            if (preferences.referenceFullScaleSplDb.isFinite()) {
                preferences.referenceFullScaleSplDb.coerceIn(80.0f, 130.0f)
            } else {
                UserPreferences.DEFAULT_FULL_SCALE_SPL_DB
            }
        val safeFrameDurationMs = if (frameDurationMs.isFinite()) frameDurationMs else DEFAULT_FRAME_DURATION_MS
        val safeThresholdDb = if (preferences.thresholdAlertDb.isFinite()) preferences.thresholdAlertDb else 85.0f
        return SanitizedFrameConfig(
            splOffsetDb = safeFullScale + clampedOffset,
            frameDurationMs = safeFrameDurationMs,
            thresholdDb = safeThresholdDb,
        )
    }

    private fun accumulateWeightedPowers(
        spectrum: PowerSpectrum,
        weighting: FrequencyWeighting,
    ): BandPowerSummary {
        var zPowerSum = 0.0
        var aPowerSum = 0.0
        var cPowerSum = 0.0
        var peakBin = 1
        var peakBinPower = -1.0

        for (bin in 1 until spectrum.binPowers.size) {
            val freq = bin * spectrum.binResolutionHz
            val rawP = spectrum.binPowers[bin]
            val p = if (rawP.isFinite() && rawP >= 0.0) rawP else 0.0
            zPowerSum += p
            val aWeightedBin = p * FrequencyWeightingCalculator.linearPowerGain(freq, FrequencyWeighting.A)
            val cWeightedBin = p * FrequencyWeightingCalculator.linearPowerGain(freq, FrequencyWeighting.C)
            aPowerSum += aWeightedBin
            cPowerSum += cWeightedBin

            val activeBinPower =
                when (weighting) {
                    FrequencyWeighting.A -> aWeightedBin
                    FrequencyWeighting.C -> cWeightedBin
                    FrequencyWeighting.Z -> p
                }
            if (activeBinPower > peakBinPower) {
                peakBinPower = activeBinPower
                peakBin = bin
            }
        }
        return BandPowerSummary(
            zPower = zPowerSum,
            aPower = aPowerSum,
            cPower = cPowerSum,
            peakBin = peakBin,
        )
    }

    fun resetSessionStats() {
        statsAccumulator.reset()
        rtaAnalyzer.resetPeakHold()
    }

    fun resetPeakHold() {
        rtaAnalyzer.resetPeakHold()
    }

    private fun toSplDb(power: Double, splOffsetDb: Float): Float {
        val safePower = if (power.isFinite()) power.coerceAtLeast(MIN_POWER) else MIN_POWER
        val safeOffset = if (splOffsetDb.isFinite()) splOffsetDb else UserPreferences.DEFAULT_FULL_SCALE_SPL_DB
        val db = (10.0 * log10(safePower) + safeOffset).toFloat()
        return if (db.isFinite()) db.coerceIn(FLOOR_DB, CEILING_DB) else FLOOR_DB
    }

    private fun downsampleWaveform(samples: FloatArray, targetPoints: Int): List<Float> {
        if (samples.isEmpty()) return List(targetPoints) { 0f }
        val step = maxOf(1, samples.size / targetPoints)
        return List(targetPoints) { idx ->
            val start = (idx * step).coerceAtMost(samples.lastIndex)
            val end = ((idx + 1) * step).coerceAtMost(samples.size)
            var peak = 0f
            for (i in start until end) {
                val v = samples[i]
                if (v.isFinite() && kotlin.math.abs(v) > kotlin.math.abs(peak)) {
                    peak = v
                }
            }
            (if (peak.isFinite()) peak else 0f).coerceIn(-1f, 1f)
        }
    }

    companion object {
        private const val MIN_POWER = 1e-13
        private const val FLOOR_DB = 15f
        private const val CEILING_DB = 140f
        private const val DEFAULT_FRAME_DURATION_MS = 93f
        private const val WAVEFORM_PREVIEW_POINTS = 64
    }
}

private data class SanitizedFrameConfig(val splOffsetDb: Float, val frameDurationMs: Float, val thresholdDb: Float)

private data class BandPowerSummary(val zPower: Double, val aPower: Double, val cPower: Double, val peakBin: Int)
