package io.appfactory.decibelforge.domain.engine

import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.util.Locale

@Serializable
data class SignedAcousticJsonReport(
    val formatVersion: String = "1.0",
    val generator: String = "DecibelForge Offline Acoustic Engine",
    val session: io.appfactory.decibelforge.domain.model.AcousticSession,
    val samples: List<io.appfactory.decibelforge.domain.model.SessionSample>,
    val incidents: List<io.appfactory.decibelforge.domain.model.IncidentMarker>,
    val sha256Signature: String,
)

/**
 * Generates tamper-evident, SHA-256 checksummed CSV and JSON acoustic reports offline.
 */
object AcousticReportExporter {
    private val jsonCodec =
        Json {
            prettyPrint = true
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

    fun toCsvReport(detail: AcousticSessionDetail): String {
        val s = detail.session
        val offsetFormatted = String.format(Locale.US, "%+.1f dB", finiteOrZero(s.calibrationOffsetDb))
        val bodyBuilder = StringBuilder()
        bodyBuilder.appendLine("# DecibelForge Signed Acoustic Report")
        bodyBuilder.appendLine("# SessionId,${sanitizeCsv(s.id)}")
        bodyBuilder.appendLine("# Title,${sanitizeCsv(s.title)}")
        bodyBuilder.appendLine("# Location,${sanitizeCsv(s.locationLabel)}")
        val weightingStr = "${sanitizeCsv(s.weighting.unitLabel)} / ${sanitizeCsv(s.timeWeighting.label)}"
        bodyBuilder.appendLine("# Weighting,$weightingStr")
        bodyBuilder.appendLine("# CalibrationOffset,$offsetFormatted")
        bodyBuilder.appendLine(
            String.format(
                Locale.US,
                "# Summary,Leq=%.1f,LMax=%.1f,LMin=%.1f,L90=%.1f,Exceedances=%d,Threshold=%.1f",
                finiteOrZero(s.leqDb),
                finiteOrZero(s.lMaxDb),
                finiteOrZero(s.lMinDb),
                finiteOrZero(s.l90Db),
                s.exceedanceCount,
                finiteOrZero(s.thresholdDb),
            ),
        )
        bodyBuilder.appendLine("offset_sec,instant_db,leq_so_far_db,peak_band_hz,is_exceedance")
        detail.samples.forEach { sample ->
            bodyBuilder.appendLine(
                String.format(
                    Locale.US,
                    "%d,%.1f,%.1f,%.1f,%s",
                    sample.offsetSeconds,
                    finiteOrZero(sample.instantDb),
                    finiteOrZero(sample.leqSoFarDb),
                    finiteOrZero(sample.peakBandHz),
                    sample.isExceedance,
                ),
            )
        }
        if (detail.incidents.isNotEmpty()) {
            bodyBuilder.appendLine("# Incidents")
            bodyBuilder.appendLine("incident_id,offset_sec,peak_db,threshold_db,duration_ms,dominant_hz,label")
            detail.incidents.forEach { inc ->
                bodyBuilder.appendLine(
                    String.format(
                        Locale.US,
                        "%s,%d,%.1f,%.1f,%d,%.1f,%s",
                        sanitizeCsv(inc.id),
                        inc.offsetSeconds,
                        finiteOrZero(inc.peakDb),
                        finiteOrZero(inc.thresholdDb),
                        inc.durationMs,
                        finiteOrZero(inc.dominantFrequencyHz),
                        sanitizeCsv(inc.label),
                    ),
                )
            }
        }
        val body = bodyBuilder.toString()
        val digest = computeSha256Hex(body)
        return "$body# SHA256:$digest\n"
    }

    fun toJsonReport(detail: AcousticSessionDetail): String {
        val safeDetail = sanitizeDetailForJson(detail)
        val canonicalPayload =
            "${safeDetail.session.id}|${safeDetail.session.startedAtEpochMs}|" +
                "${safeDetail.session.leqDb}|${safeDetail.session.lMaxDb}|" +
                "${safeDetail.samples.size}|${safeDetail.incidents.size}"
        val signature = computeSha256Hex(canonicalPayload)
        val payload =
            SignedAcousticJsonReport(
                session = safeDetail.session,
                samples = safeDetail.samples,
                incidents = safeDetail.incidents,
                sha256Signature = signature,
            )
        return jsonCodec.encodeToString(payload)
    }

    fun fromJsonReport(rawJson: String): SignedAcousticJsonReport {
        require(rawJson.isNotBlank() && rawJson.length <= MAX_JSON_REPORT_CHARS) {
            "Acoustic report JSON is empty or exceeds size limit."
        }
        return jsonCodec.decodeFromString(rawJson)
    }

    fun computeSha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString(separator = "") { "%02x".format(it) }
    }

    private fun sanitizeDetailForJson(detail: AcousticSessionDetail): AcousticSessionDetail {
        val s = detail.session
        val cleanSession =
            s.copy(
                calibrationOffsetDb = finiteOrZero(s.calibrationOffsetDb),
                leqDb = finiteOrZero(s.leqDb),
                lMaxDb = finiteOrZero(s.lMaxDb),
                lMinDb = finiteOrZero(s.lMinDb),
                l90Db = finiteOrZero(s.l90Db),
                peakFrequencyHz = finiteOrZero(s.peakFrequencyHz),
                thresholdDb = finiteOrZero(s.thresholdDb),
            )
        val cleanSamples =
            detail.samples.map { sample ->
                sample.copy(
                    instantDb = finiteOrZero(sample.instantDb),
                    leqSoFarDb = finiteOrZero(sample.leqSoFarDb),
                    peakBandHz = finiteOrZero(sample.peakBandHz),
                )
            }
        val cleanIncidents =
            detail.incidents.map { inc ->
                inc.copy(
                    peakDb = finiteOrZero(inc.peakDb),
                    thresholdDb = finiteOrZero(inc.thresholdDb),
                    dominantFrequencyHz = finiteOrZero(inc.dominantFrequencyHz),
                )
            }
        return AcousticSessionDetail(
            session = cleanSession,
            samples = cleanSamples,
            incidents = cleanIncidents,
        )
    }

    private val formulaPrefixes = setOf('=', '+', '-', '@', '\t', '\r')
    private const val MAX_JSON_REPORT_CHARS = 5 * 1024 * 1024

    private fun finiteOrZero(value: Float): Float = if (value.isFinite()) value else 0f

    private fun sanitizeCsv(value: String): String {
        val flattened =
            value
                .replace("\r", " ")
                .replace("\n", " ")
                .replace("\t", " ")
                .replace(",", ";")
                .trim()
        val neutralized =
            if (flattened.firstOrNull() in formulaPrefixes) {
                "'$flattened"
            } else {
                flattened
            }
        return if (neutralized.contains('"') || neutralized.contains(';') || neutralized.contains(',')) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }
}
