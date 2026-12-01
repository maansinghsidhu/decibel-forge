package io.appfactory.decibelforge.data.local

import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.IncidentMarker
import io.appfactory.decibelforge.domain.model.SessionSample
import io.appfactory.decibelforge.domain.model.TimeWeighting
import kotlin.math.sin

/**
 * Rich bundled offline starter acoustic sessions so History, Analytics, and Signed Reports
 * provide immediate realistic value on cold start without requiring a microphone recording first.
 */
object StarterAcousticData {
    fun buildStarterDetails(nowEpochMs: Long = 1_735_000_000_000L): List<AcousticSessionDetail> = listOf(
        buildStudioFloorSession(nowEpochMs - 3_600_000L * 18L),
        buildCommuteDosimetrySession(nowEpochMs - 3_600_000L * 6L),
        buildWorkshopComplianceSession(nowEpochMs - 3_600_000L * 2L),
    )

    private fun buildStudioFloorSession(startMs: Long): AcousticSessionDetail {
        val id = "starter-studio-floor"
        val samples =
            (0 until 30).map { sec ->
                val instant = 34.8f + 1.6f * sin(sec * 0.45f) + if (sec == 18) 11.2f else 0f
                SessionSample(
                    sessionId = id,
                    offsetSeconds = sec * 10,
                    instantDb = instant,
                    leqSoFarDb = 36.2f + (sec * 0.03f),
                    peakBandHz = if (sec == 18) 630f else 63f,
                    isExceedance = false,
                )
            }
        val session =
            AcousticSession(
                id = id,
                title = "Home Studio Noise Floor Audit",
                locationLabel = "Desk — Treated Corner",
                startedAtEpochMs = startMs,
                endedAtEpochMs = startMs + 300_000L,
                durationSeconds = 300,
                weighting = FrequencyWeighting.A,
                timeWeighting = TimeWeighting.SLOW,
                calibrationOffsetDb = 0.0f,
                leqDb = 36.9f,
                lMaxDb = 46.8f,
                lMinDb = 33.4f,
                l90Db = 34.6f,
                peakFrequencyHz = 63f,
                thresholdDb = 65f,
                exceedanceCount = 0,
                notes = "HVAC idle hum isolated around 63 Hz band; well below NC-25 threshold.",
                isStarterSample = true,
            )
        return AcousticSessionDetail(session = session, samples = samples, incidents = emptyList())
    }

    private fun buildCommuteDosimetrySession(startMs: Long): AcousticSessionDetail {
        val id = "starter-transit-dosimetry"
        val samples =
            (0 until 36).map { idx ->
                val spike = if (idx in listOf(10, 11, 24)) 14.5f else 0f
                val instant = 75.5f + 4.2f * sin(idx * 0.6f) + spike
                SessionSample(
                    sessionId = id,
                    offsetSeconds = idx * 15,
                    instantDb = instant,
                    leqSoFarDb = 79.8f + (idx * 0.04f),
                    peakBandHz = if (spike > 0f) 1250f else 125f,
                    isExceedance = instant >= 85.0f,
                )
            }
        val incidents =
            listOf(
                IncidentMarker(
                    id = "$id-inc-1",
                    sessionId = id,
                    timestampEpochMs = startMs + 150_000L,
                    offsetSeconds = 150,
                    peakDb = 91.4f,
                    thresholdDb = 85.0f,
                    durationMs = 4200,
                    dominantFrequencyHz = 1250f,
                    label = "Rail Brake Screech",
                ),
                IncidentMarker(
                    id = "$id-inc-2",
                    sessionId = id,
                    timestampEpochMs = startMs + 360_000L,
                    offsetSeconds = 360,
                    peakDb = 89.8f,
                    thresholdDb = 85.0f,
                    durationMs = 2800,
                    dominantFrequencyHz = 1000f,
                    label = "Tunnel Crossover Peak",
                ),
            )
        val session =
            AcousticSession(
                id = id,
                title = "Downtown Rail Commute Check",
                locationLabel = "Platform & Cabin",
                startedAtEpochMs = startMs,
                endedAtEpochMs = startMs + 540_000L,
                durationSeconds = 540,
                weighting = FrequencyWeighting.A,
                timeWeighting = TimeWeighting.FAST,
                calibrationOffsetDb = 0.5f,
                leqDb = 81.2f,
                lMaxDb = 91.4f,
                lMinDb = 68.7f,
                l90Db = 72.5f,
                peakFrequencyHz = 1250f,
                thresholdDb = 85.0f,
                exceedanceCount = 2,
                notes = "Two brief rail-screech exceedances above 85 dBA NIOSH criterion.",
                isStarterSample = true,
            )
        return AcousticSessionDetail(session = session, samples = samples, incidents = incidents)
    }

    private fun buildWorkshopComplianceSession(startMs: Long): AcousticSessionDetail {
        val id = "starter-workshop-safety"
        val samples =
            (0 until 32).map { idx ->
                val burst = if (idx in listOf(7, 19, 20, 27)) 12.0f else 0f
                val instant = 78.2f + 3.8f * sin(idx * 0.5f) + burst
                SessionSample(
                    sessionId = id,
                    offsetSeconds = idx * 10,
                    instantDb = instant,
                    leqSoFarDb = 83.4f,
                    peakBandHz = if (burst > 0f) 2500f else 400f,
                    isExceedance = instant >= 85.0f,
                )
            }
        val incidents =
            listOf(
                IncidentMarker(
                    id = "$id-inc-1",
                    sessionId = id,
                    timestampEpochMs = startMs + 70_000L,
                    offsetSeconds = 70,
                    peakDb = 92.6f,
                    thresholdDb = 85.0f,
                    durationMs = 3100,
                    dominantFrequencyHz = 2500f,
                    label = "Miter Saw Cut Peak",
                ),
                IncidentMarker(
                    id = "$id-inc-2",
                    sessionId = id,
                    timestampEpochMs = startMs + 190_000L,
                    offsetSeconds = 190,
                    peakDb = 94.1f,
                    thresholdDb = 85.0f,
                    durationMs = 6400,
                    dominantFrequencyHz = 2500f,
                    label = "Router Pass Exceedance",
                ),
                IncidentMarker(
                    id = "$id-inc-3",
                    sessionId = id,
                    timestampEpochMs = startMs + 270_000L,
                    offsetSeconds = 270,
                    peakDb = 90.8f,
                    thresholdDb = 85.0f,
                    durationMs = 2200,
                    dominantFrequencyHz = 2000f,
                    label = "Air Compressor Exhaust",
                ),
            )
        val session =
            AcousticSession(
                id = id,
                title = "Woodshop Hearing Safety Check",
                locationLabel = "Garage Workbench",
                startedAtEpochMs = startMs,
                endedAtEpochMs = startMs + 320_000L,
                durationSeconds = 320,
                weighting = FrequencyWeighting.A,
                timeWeighting = TimeWeighting.FAST,
                calibrationOffsetDb = -1.0f,
                leqDb = 83.4f,
                lMaxDb = 94.1f,
                lMinDb = 71.2f,
                l90Db = 75.0f,
                peakFrequencyHz = 2500f,
                thresholdDb = 85.0f,
                exceedanceCount = 3,
                notes = "NRR-26 ear protection worn during active cutting intervals.",
                isStarterSample = true,
            )
        return AcousticSessionDetail(session = session, samples = samples, incidents = incidents)
    }
}
