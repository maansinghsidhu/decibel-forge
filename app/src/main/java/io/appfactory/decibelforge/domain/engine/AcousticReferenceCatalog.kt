package io.appfactory.decibelforge.domain.engine

import androidx.annotation.StringRes
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.domain.model.RoomTargetBenchmark
import io.appfactory.decibelforge.domain.model.SplReferenceAnchor

/**
 * Bundled offline acoustic reference anchors and room RT60 calibration benchmarks.
 */
object AcousticReferenceCatalog {
    @StringRes
    fun anchorTitleRes(dbA: Int): Int = when (dbA) {
        20 -> R.string.ref_scale_20_title
        35 -> R.string.ref_scale_35_title
        55 -> R.string.ref_scale_55_title
        65 -> R.string.ref_scale_65_title
        78 -> R.string.ref_scale_78_title
        85 -> R.string.ref_scale_85_title
        95 -> R.string.ref_scale_95_title
        105 -> R.string.ref_scale_105_title
        else -> R.string.ref_scale_120_title
    }

    @StringRes
    fun anchorExposureNoteRes(dbA: Int): Int = when (dbA) {
        20 -> R.string.ref_scale_20_note
        35 -> R.string.ref_scale_35_note
        55 -> R.string.ref_scale_55_note
        65 -> R.string.ref_scale_65_note
        78 -> R.string.ref_scale_78_note
        85 -> R.string.ref_scale_85_note
        95 -> R.string.ref_scale_95_note
        105 -> R.string.ref_scale_105_note
        else -> R.string.ref_scale_120_note
    }

    @StringRes
    fun benchmarkRoomTypeRes(roomType: String): Int = when (roomType) {
        "Vocal / Podcast Booth" -> R.string.benchmark_booth_type
        "Mixing / Mastering Studio" -> R.string.benchmark_studio_type
        "Home Cinema / Hi-Fi" -> R.string.benchmark_cinema_type
        else -> R.string.benchmark_living_type
    }

    @StringRes
    fun benchmarkAdviceRes(roomType: String): Int = when (roomType) {
        "Vocal / Podcast Booth" -> R.string.benchmark_booth_advice
        "Mixing / Mastering Studio" -> R.string.benchmark_studio_advice
        "Home Cinema / Hi-Fi" -> R.string.benchmark_cinema_advice
        else -> R.string.benchmark_living_advice
    }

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
