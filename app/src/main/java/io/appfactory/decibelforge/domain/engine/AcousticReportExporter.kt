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
        val offsetFormatted = String.format(Locale.US, "%+.1f dB", s.calibrationOffsetDb)
        val bodyBuilder = StringBuilder()
        bodyBuilder.appendLine("# DecibelForge Signed Acoustic Report")
        bodyBuilder.appendLine("# SessionId,${s.id}")
        bodyBuilder.appendLine("# Title,${sanitizeCsv(s.title)}")
        bodyBuilder.appendLine("# Location,${sanitizeCsv(s.locationLabel)}")
        bodyBuilder.appendLine("# Weighting,${s.weighting.unitLabel} / ${s.timeWeighting.label}")
        bodyBuilder.appendLine("# CalibrationOffset,$offsetFormatted")
        bodyBuilder.appendLine(
            String.format(
                Locale.US,
                "# Summary,Leq=%.1f,LMax=%.1f,LMin=%.1f,L90=%.1f,Exceedances=%d,Threshold=%.1f",
                s.leqDb,
                s.lMaxDb,
                s.lMinDb,
                s.l90Db,
                s.exceedanceCount,
                s.thresholdDb,
            ),
        )
        bodyBuilder.appendLine("offset_sec,instant_db,leq_so_far_db,peak_band_hz,is_exceedance")
        detail.samples.forEach { sample ->
            bodyBuilder.appendLine(
                String.format(
                    Locale.US,
                    "%d,%.1f,%.1f,%.1f,%s",
                    sample.offsetSeconds,
                    sample.instantDb,
                    sample.leqSoFarDb,
                    sample.peakBandHz,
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
                        inc.id,
                        inc.offsetSeconds,
                        inc.peakDb,
                        inc.thresholdDb,
                        inc.durationMs,
                        inc.dominantFrequencyHz,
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
        val canonicalPayload =
            "${detail.session.id}|${detail.session.startedAtEpochMs}|" +
                "${detail.session.leqDb}|${detail.session.lMaxDb}|" +
                "${detail.samples.size}|${detail.incidents.size}"
        val signature = computeSha256Hex(canonicalPayload)
        val payload =
            SignedAcousticJsonReport(
                session = detail.session,
                samples = detail.samples,
                incidents = detail.incidents,
                sha256Signature = signature,
            )
        return jsonCodec.encodeToString(payload)
    }

    fun fromJsonReport(rawJson: String): SignedAcousticJsonReport = jsonCodec.decodeFromString(rawJson)

    fun computeSha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString(separator = "") { "%02x".format(it) }
    }

    private fun sanitizeCsv(value: String): String = value
        .replace("\r", " ")
        .replace("\n", " ")
        .replace(",", ";")
        .trim()
}
