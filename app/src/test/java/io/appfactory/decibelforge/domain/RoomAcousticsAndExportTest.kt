package io.appfactory.decibelforge.domain

import io.appfactory.decibelforge.domain.engine.AcousticReferenceCatalog
import io.appfactory.decibelforge.domain.engine.AcousticReportExporter
import io.appfactory.decibelforge.domain.engine.RoomAcousticsAnalyzer
import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.IncidentMarker
import io.appfactory.decibelforge.domain.model.RoomDimensionsMeters
import io.appfactory.decibelforge.domain.model.RtaBandLevel
import io.appfactory.decibelforge.domain.model.SessionSample
import io.appfactory.decibelforge.domain.model.TimeWeighting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomAcousticsAndExportTest {
    @Test
    fun `rt60 decay analyzer estimates 0_60s reverberation from synthetic exponential decay`() {
        // -60 dB drop over 600ms => slope -100 dB/s, sampled every 20ms for 700ms
        val frameIntervalMs = 20f
        val noiseFloor = 34f
        val peak = 96f
        val decayFrames =
            (0..35).map { idx ->
                val tSec = idx * frameIntervalMs / 1000f
                val decayed = peak - (100f * tSec)
                maxOf(noiseFloor, decayed)
            }

        val bands =
            listOf(
                RtaBandLevel(31.5f, "31.5", 55f, 55f),
                RtaBandLevel(40f, "40", 54f, 54f),
                RtaBandLevel(50f, "50", 55f, 55f),
                RtaBandLevel(63f, "63", 71f, 71f), // Prominent standing-wave resonance peak
                RtaBandLevel(80f, "80", 56f, 56f),
                RtaBandLevel(100f, "100", 55f, 55f),
            )
        val room = RoomDimensionsMeters(lengthM = 5.0f, widthM = 4.0f, heightM = 2.7f)

        val result = RoomAcousticsAnalyzer.analyzeDecayEnvelope(decayFrames, frameIntervalMs, bands, room)

        assertEquals(0.60f, result.rt60Seconds, 0.08f)
        assertTrue(result.regressionR2 > 0.95f)
        assertTrue(result.detectedResonancePeaksHz.contains(63f))

        // Axial height mode 1 = 343 / (2 * 2.7) = 63.52 Hz should match the 63Hz peak
        val heightMode1 = result.standingWaveModes.first { it.axis == "Height" && it.order == 1 }
        assertEquals(63.52f, heightMode1.frequencyHz, 0.5f)
        assertEquals(63f, heightMode1.matchedMeasuredPeakHz ?: -1f, 0.1f)
    }

    @Test
    fun `rt60 analyzer reports insufficient decay samples on flat ambient noise`() {
        val flatAmbient = List(25) { 42.0f }
        val room = RoomDimensionsMeters(lengthM = 5.0f, widthM = 4.0f, heightM = 2.7f)

        val result = RoomAcousticsAnalyzer.analyzeDecayEnvelope(flatAmbient, 40f, emptyList(), room)

        assertEquals(0f, result.rt60Seconds, 0.001f)
        assertEquals("Insufficient Decay Samples", result.roomCharacter)
    }

    @Test
    fun `report exporter generates signed csv and json with tamper-evident sha256`() {
        val session =
            AcousticSession(
                id = "sess-001",
                title = "Studio Calibration Run",
                locationLabel = "Room A",
                startedAtEpochMs = 1_700_000_000_000L,
                endedAtEpochMs = 1_700_000_060_000L,
                durationSeconds = 60,
                weighting = FrequencyWeighting.A,
                timeWeighting = TimeWeighting.FAST,
                calibrationOffsetDb = 1.5f,
                leqDb = 68.4f,
                lMaxDb = 87.2f,
                lMinDb = 41.0f,
                l90Db = 44.3f,
                peakFrequencyHz = 1000f,
                thresholdDb = 85f,
                exceedanceCount = 1,
                notes = "Verified mic offset",
                isStarterSample = false,
            )
        val detail =
            AcousticSessionDetail(
                session = session,
                samples =
                listOf(
                    SessionSample(1L, session.id, 0, 42.0f, 42.0f, 250f, false),
                    SessionSample(2L, session.id, 30, 87.2f, 68.4f, 1000f, true),
                ),
                incidents =
                listOf(
                    IncidentMarker(
                        id = "inc-1",
                        sessionId = session.id,
                        timestampEpochMs = 1_700_000_030_000L,
                        offsetSeconds = 30,
                        peakDb = 87.2f,
                        thresholdDb = 85f,
                        durationMs = 1200,
                        dominantFrequencyHz = 1000f,
                        label = "Threshold Exceedance",
                    ),
                ),
            )

        val csv = AcousticReportExporter.toCsvReport(detail)
        assertTrue(csv.contains("DecibelForge Signed Acoustic Report"))
        assertTrue(csv.contains("+1.5 dB"))
        assertTrue(csv.contains("SHA256:"))
        assertTrue(csv.contains("87.2"))

        val json = AcousticReportExporter.toJsonReport(detail)
        val parsed = AcousticReportExporter.fromJsonReport(json)
        assertEquals(detail.session.id, parsed.session.id)
        assertEquals(64, parsed.sha256Signature.length)

        val hash1 = AcousticReportExporter.computeSha256Hex("sample-body")
        val hash2 = AcousticReportExporter.computeSha256Hex("sample-body-modified")
        assertNotEquals(hash1, hash2)
        assertTrue(AcousticReferenceCatalog.splReferenceScale.isNotEmpty())
        assertTrue(AcousticReferenceCatalog.roomTargetBenchmarks.isNotEmpty())
    }
}
