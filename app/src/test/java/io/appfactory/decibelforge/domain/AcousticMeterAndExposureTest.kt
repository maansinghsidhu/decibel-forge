package io.appfactory.decibelforge.domain

import io.appfactory.decibelforge.domain.engine.AcousticMeterEngine
import io.appfactory.decibelforge.domain.engine.SafeExposureCalculator
import io.appfactory.decibelforge.domain.engine.SimulatedAcousticEngine
import io.appfactory.decibelforge.domain.model.ExposureRiskLevel
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.SignalSourceMode
import io.appfactory.decibelforge.domain.model.SimulationProfile
import io.appfactory.decibelforge.domain.model.TimeWeighting
import io.appfactory.decibelforge.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AcousticMeterAndExposureTest {
    @Test
    fun `1khz calibration tone gives consistent A C Z readings and applies mic offset`() {
        val simulator = SimulatedAcousticEngine()
        val engine = AcousticMeterEngine()
        val frame = simulator.generateFrame(SimulationProfile.CALIBRATION_TONE_1KHZ, frameIndex = 0, sampleCount = 4096)

        val basePrefs =
            UserPreferences(
                weighting = FrequencyWeighting.A,
                timeWeighting = TimeWeighting.FAST,
                calibrationOffsetDb = 0f,
                signalSourceMode = SignalSourceMode.SIMULATED,
                simulationProfile = SimulationProfile.CALIBRATION_TONE_1KHZ,
            )

        val baseSnap = engine.processFrame(frame, basePrefs, frameDurationMs = 93f, timestampMs = 1000L)
        assertTrue(abs(baseSnap.aWeightedDb - baseSnap.cWeightedDb) < 0.5f)
        assertTrue(abs(baseSnap.aWeightedDb - baseSnap.unweightedZDb) < 0.5f)
        assertEquals(94.0f, baseSnap.aWeightedDb, 1.5f)

        val offsetEngine = AcousticMeterEngine()
        val boostedSnap =
            offsetEngine.processFrame(
                frame,
                basePrefs.copy(calibrationOffsetDb = 6.5f),
                frameDurationMs = 93f,
                timestampMs = 1000L,
            )
        assertEquals(baseSnap.aWeightedDb + 6.5f, boostedSnap.aWeightedDb, 0.1f)
    }

    @Test
    fun `simulation profiles follow realistic acoustic ordering and statistical invariants`() {
        val simulator = SimulatedAcousticEngine()

        fun measureProfile(profile: SimulationProfile): Double {
            val engine = AcousticMeterEngine()
            val prefs =
                UserPreferences(
                    weighting = FrequencyWeighting.A,
                    timeWeighting = TimeWeighting.FAST,
                    signalSourceMode = SignalSourceMode.SIMULATED,
                    simulationProfile = profile,
                )
            var lastSnapshot =
                engine.processFrame(
                    simulator.generateFrame(profile, 0, 4096),
                    prefs,
                    frameDurationMs = 93f,
                    timestampMs = 100L,
                )
            for (idx in 1..24) {
                lastSnapshot =
                    engine.processFrame(
                        simulator.generateFrame(profile, idx, 4096),
                        prefs,
                        frameDurationMs = 93f,
                        timestampMs = 100L + idx * 93L,
                    )
            }
            assertTrue(lastSnapshot.lMinDb <= lastSnapshot.l90Db + 0.15f)
            assertTrue(lastSnapshot.l90Db <= lastSnapshot.l50Db + 0.15f)
            assertTrue(lastSnapshot.l50Db <= lastSnapshot.l10Db + 0.15f)
            assertTrue(lastSnapshot.l10Db <= lastSnapshot.lMaxDb + 0.15f)
            assertTrue(lastSnapshot.leqDb in (lastSnapshot.lMinDb - 0.1f)..(lastSnapshot.lMaxDb + 0.1f))
            return lastSnapshot.leqDb.toDouble()
        }

        val studio = measureProfile(SimulationProfile.QUIET_STUDIO)
        val office = measureProfile(SimulationProfile.OFFICE_CONVERSATION)
        val traffic = measureProfile(SimulationProfile.TRAFFIC_STREET)
        val concert = measureProfile(SimulationProfile.CONCERT_PEAK)

        assertTrue("Expected studio ($studio) < office ($office)", studio < office - 10.0)
        assertTrue("Expected office ($office) < traffic ($traffic)", office < traffic - 8.0)
        assertTrue("Expected traffic ($traffic) < concert ($concert)", traffic < concert - 8.0)
    }

    @Test
    fun `niosh and osha exposure calculations match 3db and 5db exchange rules`() {
        val quiet = SafeExposureCalculator.assess(62f)
        assertEquals(ExposureRiskLevel.SAFE, quiet.riskLevel)
        assertTrue(quiet.nioshMaxMinutes.isInfinite())

        val niosh85 = SafeExposureCalculator.assess(85f)
        assertEquals(480.0, niosh85.nioshMaxMinutes, 1.0)
        assertEquals(960.0, niosh85.oshaMaxMinutes, 1.0)
        assertEquals(ExposureRiskLevel.HAZARDOUS, niosh85.riskLevel)

        val niosh88 = SafeExposureCalculator.assess(88f)
        assertEquals(240.0, niosh88.nioshMaxMinutes, 1.0)

        val osha95 = SafeExposureCalculator.assess(95f)
        assertEquals(240.0, osha95.oshaMaxMinutes, 1.0)

        val critical = SafeExposureCalculator.assess(102f)
        assertEquals(ExposureRiskLevel.CRITICAL, critical.riskLevel)
    }
}
