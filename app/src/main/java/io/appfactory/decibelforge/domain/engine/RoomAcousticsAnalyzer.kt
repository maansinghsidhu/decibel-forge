package io.appfactory.decibelforge.domain.engine

import io.appfactory.decibelforge.domain.model.RoomDimensionsMeters
import io.appfactory.decibelforge.domain.model.Rt60DecayResult
import io.appfactory.decibelforge.domain.model.RtaBandLevel
import io.appfactory.decibelforge.domain.model.StandingWaveMode
import kotlin.math.abs
import kotlin.math.exp

/**
 * Pure-Kotlin room acoustics calculator for RT60 T20/T30 clap decay regression
 * and theoretical vs measured axial standing-wave resonance matching.
 */
object RoomAcousticsAnalyzer {
    private const val SPEED_OF_SOUND_M_S = 343.0f
    private const val RESONANCE_PROMINENCE_DB = 5.5f

    fun analyzeDecayEnvelope(
        framesDb: List<Float>,
        frameIntervalMs: Float,
        rtaBands: List<RtaBandLevel>,
        roomDimensions: RoomDimensionsMeters,
    ): Rt60DecayResult {
        val cleanFrames = framesDb.filter { it.isFinite() }
        val safeIntervalMs = if (frameIntervalMs.isFinite() && frameIntervalMs > 0f) frameIntervalMs else 20f
        val cleanBands =
            rtaBands.map { band ->
                band.copy(
                    centerFreqHz = if (band.centerFreqHz.isFinite()) band.centerFreqHz else 0f,
                    levelDb = if (band.levelDb.isFinite()) band.levelDb else 0f,
                    peakHoldDb = if (band.peakHoldDb.isFinite()) band.peakHoldDb else 0f,
                )
            }
        val modes = computeAxialModes(roomDimensions)
        val peaks = detectResonancePeaks(cleanBands)
        val matchedModes = matchModesToPeaks(modes, cleanBands, peaks)

        if (cleanFrames.size < 4) {
            return Rt60DecayResult(
                rt60Seconds = 0f,
                t20Seconds = 0f,
                t30Seconds = 0f,
                peakClapDb = cleanFrames.maxOrNull() ?: 0f,
                noiseFloorDb = cleanFrames.minOrNull() ?: 0f,
                regressionR2 = 0f,
                roomCharacter = "Insufficient Decay Samples",
                decayCurvePointsDb = cleanFrames,
                standingWaveModes = matchedModes,
                detectedResonancePeaksHz = peaks,
            )
        }

        val peakIndex = cleanFrames.indices.maxByOrNull { cleanFrames[it] } ?: 0
        val tail = cleanFrames.subList(peakIndex, cleanFrames.size)
        val peakDb = tail.first()
        val noiseFloorDb = tail.takeLast(minOf(5, tail.size)).average().toFloat()

        val t20Result = regressSlope(tail, safeIntervalMs, peakDb, startDropDb = 5f, endDropDb = 25f)
        val t30Result = regressSlope(tail, safeIntervalMs, peakDb, startDropDb = 5f, endDropDb = 35f)
        val t20Sec = t20Result.first
        val t30Sec = t30Result.first
        val rt60 = resolveRt60(t20Sec, t30Sec)

        return Rt60DecayResult(
            rt60Seconds = rt60,
            t20Seconds = if (t20Sec > 0f) t20Sec else rt60,
            t30Seconds = if (t30Sec > 0f) t30Sec else rt60,
            peakClapDb = peakDb,
            noiseFloorDb = noiseFloorDb,
            regressionR2 = maxOf(t20Result.second, t30Result.second),
            roomCharacter = classifyRoomCharacter(rt60),
            decayCurvePointsDb = tail,
            standingWaveModes = matchedModes,
            detectedResonancePeaksHz = peaks,
        )
    }

    private fun resolveRt60(t20Sec: Float, t30Sec: Float): Float = when {
        t30Sec > 0.05f -> t30Sec
        t20Sec > 0.05f -> t20Sec
        else -> 0f
    }

    private fun classifyRoomCharacter(rt60: Float): String = when {
        rt60 <= 0f -> "Insufficient Decay Samples"
        rt60 < 0.25f -> "Dry / Dead Vocal Booth"
        rt60 < 0.45f -> "Controlled Studio / Desk"
        rt60 < 0.70f -> "Balanced Living / Listening Room"
        rt60 < 1.10f -> "Live / Reflective Space"
        else -> "Reverberant Hall / Untreated"
    }

    fun generateSimulatedClapDecay(
        targetRt60Sec: Float = 0.52f,
        peakDb: Float = 96f,
        noiseFloorDb: Float = 36f,
        frameIntervalMs: Float = 20f,
    ): List<Float> {
        val slopeDbPerSec = 60f / targetRt60Sec.coerceIn(0.15f, 3.0f)
        val totalFrames = 48
        return List(totalFrames) { i ->
            if (i < 2) {
                noiseFloorDb
            } else {
                val tSec = (i - 2) * frameIntervalMs / 1000f
                val ripple = (0.35f * kotlin.math.sin(i * 1.1)).toFloat()
                val level = peakDb - slopeDbPerSec * tSec + ripple * exp(-tSec * 2f)
                maxOf(noiseFloorDb, level)
            }
        }
    }

    private fun regressSlope(
        tailDb: List<Float>,
        frameIntervalMs: Float,
        peakDb: Float,
        startDropDb: Float,
        endDropDb: Float,
    ): Pair<Float, Float> {
        val upperBound = peakDb - startDropDb
        val lowerBound = peakDb - endDropDb
        val points =
            tailDb.mapIndexedNotNull { idx, db ->
                if (db <= upperBound && db >= lowerBound) {
                    (idx * frameIntervalMs / 1000.0) to db.toDouble()
                } else {
                    null
                }
            }

        var result = 0f to 0f
        if (points.size >= 3) {
            val meanX = points.sumOf { it.first } / points.size
            val meanY = points.sumOf { it.second } / points.size
            var num = 0.0
            var denX = 0.0
            var denY = 0.0
            for ((x, y) in points) {
                val dx = x - meanX
                val dy = y - meanY
                num += dx * dy
                denX += dx * dx
                denY += dy * dy
            }
            if (denX > 1e-9 && num < 0.0) {
                val slopeDbPerSec = num / denX
                val rt60 = (-60.0 / slopeDbPerSec).toFloat().coerceIn(0.05f, 6.0f)
                val r2 = if (denY > 1e-9) ((num * num) / (denX * denY)).toFloat().coerceIn(0f, 1f) else 0f
                result = rt60 to r2
            }
        }
        return result
    }

    fun computeAxialModes(dimensions: RoomDimensionsMeters): List<StandingWaveMode> {
        val safeLength = (if (dimensions.lengthM.isFinite()) dimensions.lengthM else 5.0f).coerceIn(1.0f, 30.0f)
        val safeWidth = (if (dimensions.widthM.isFinite()) dimensions.widthM else 4.0f).coerceIn(1.0f, 30.0f)
        val safeHeight = (if (dimensions.heightM.isFinite()) dimensions.heightM else 2.7f).coerceIn(1.0f, 15.0f)
        val axes =
            listOf(
                "Length" to safeLength,
                "Width" to safeWidth,
                "Height" to safeHeight,
            )
        val modes = mutableListOf<StandingWaveMode>()
        for ((name, len) in axes) {
            for (order in 1..3) {
                val freq = (SPEED_OF_SOUND_M_S / (2.0f * len)) * order
                modes.add(StandingWaveMode(axis = name, order = order, frequencyHz = freq))
            }
        }
        return modes.sortedBy { it.frequencyHz }
    }

    private fun detectResonancePeaks(rtaBands: List<RtaBandLevel>): List<Float> {
        if (rtaBands.size < 3) return emptyList()
        val peaks = mutableListOf<Float>()
        for (i in 1 until rtaBands.lastIndex) {
            val curr = rtaBands[i].levelDb
            val neighborAvg = (rtaBands[i - 1].levelDb + rtaBands[i + 1].levelDb) / 2f
            if (curr - neighborAvg >= RESONANCE_PROMINENCE_DB) {
                peaks.add(rtaBands[i].centerFreqHz)
            }
        }
        return peaks
    }

    private fun matchModesToPeaks(
        modes: List<StandingWaveMode>,
        rtaBands: List<RtaBandLevel>,
        peaks: List<Float>,
    ): List<StandingWaveMode> = modes.map { mode ->
        val nearestPeak = peaks.minByOrNull { abs(it - mode.frequencyHz) }
        val matched =
            if (nearestPeak != null && abs(nearestPeak - mode.frequencyHz) <= mode.frequencyHz * 0.14f) {
                nearestPeak
            } else {
                null
            }
        val prominence =
            matched?.let { peakFreq ->
                val idx = rtaBands.indexOfFirst { it.centerFreqHz == peakFreq }
                if (idx in 1 until rtaBands.lastIndex) {
                    rtaBands[idx].levelDb - (rtaBands[idx - 1].levelDb + rtaBands[idx + 1].levelDb) / 2f
                } else {
                    null
                }
            }
        mode.copy(matchedMeasuredPeakHz = matched, prominenceDb = prominence)
    }
}
