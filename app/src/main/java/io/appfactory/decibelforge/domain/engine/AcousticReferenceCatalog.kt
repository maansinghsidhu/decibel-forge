package io.appfactory.decibelforge.domain.engine

import io.appfactory.decibelforge.domain.model.RoomTargetBenchmark
import io.appfactory.decibelforge.domain.model.SplReferenceAnchor

/**
 * Bundled offline acoustic reference anchors and room RT60 calibration benchmarks.
 */
object AcousticReferenceCatalog {
    val splReferenceScale: List<SplReferenceAnchor> =
        listOf(
            SplReferenceAnchor(
                dbA = 20,
                title = "Whisper / Leaves",
                example = "Quiet recording booth, rustling foliage",
                exposureNote = "Safe indefinitely",
            ),
            SplReferenceAnchor(
                dbA = 35,
                title = "Studio Floor",
                example = "Quiet library or treated control room idle",
                exposureNote = "Safe indefinitely",
            ),
            SplReferenceAnchor(
                dbA = 55,
                title = "Quiet Office",
                example = "Ambient indoor HVAC & distant typing",
                exposureNote = "Safe indefinitely",
            ),
            SplReferenceAnchor(
                dbA = 65,
                title = "Normal Speech",
                example = "Face-to-face conversation at 1 meter",
                exposureNote = "Safe indefinitely",
            ),
            SplReferenceAnchor(
                dbA = 78,
                title = "City Traffic",
                example = "Busy street curb or vacuum cleaner",
                exposureNote = "Fatigue over prolonged shifts",
            ),
            SplReferenceAnchor(
                dbA = 85,
                title = "NIOSH Limit",
                example = "Power tools, heavy workshop machinery",
                exposureNote = "8 hr max daily safe dose",
            ),
            SplReferenceAnchor(
                dbA = 95,
                title = "Subway / Mower",
                example = "Underground rail platform, gas mower",
                exposureNote = "~47 min NIOSH limit",
            ),
            SplReferenceAnchor(
                dbA = 105,
                title = "Live Concert",
                example = "Club PA system or motorcycle at speed",
                exposureNote = "~4.7 min NIOSH limit",
            ),
            SplReferenceAnchor(
                dbA = 120,
                title = "Danger Peak",
                example = "Emergency siren at close range",
                exposureNote = "Immediate hearing protection required",
            ),
        )

    val roomTargetBenchmarks: List<RoomTargetBenchmark> =
        listOf(
            RoomTargetBenchmark(
                roomType = "Vocal / Podcast Booth",
                minRt60Sec = 0.18f,
                maxRt60Sec = 0.32f,
                advice = "Broadband absorption on side walls + ceiling cloud prevents boxy comb filtering.",
            ),
            RoomTargetBenchmark(
                roomType = "Mixing / Mastering Studio",
                minRt60Sec = 0.25f,
                maxRt60Sec = 0.45f,
                advice = "Target flat decay across 125 Hz–4 kHz with corner bass traps for axial modes.",
            ),
            RoomTargetBenchmark(
                roomType = "Home Cinema / Hi-Fi",
                minRt60Sec = 0.35f,
                maxRt60Sec = 0.60f,
                advice = "Tame first reflections while keeping lively rear diffusion.",
            ),
            RoomTargetBenchmark(
                roomType = "Living / Meeting Room",
                minRt60Sec = 0.45f,
                maxRt60Sec = 0.75f,
                advice = "Rugs, curtains, and bookshelves cut high-mid slap echo above 0.8s.",
            ),
        )
}
