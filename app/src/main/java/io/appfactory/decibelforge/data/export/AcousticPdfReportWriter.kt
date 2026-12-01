package io.appfactory.decibelforge.data.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import io.appfactory.decibelforge.domain.engine.AcousticReportExporter
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates an offline vector PDF acoustic incident report containing calibration metadata,
 * statistical summary, dB timeline plot, exceedance log, and SHA-256 verification digest.
 */
object AcousticPdfReportWriter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f

    fun writePdf(detail: AcousticSessionDetail, outputStream: OutputStream): String {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val s = detail.session
        val signature =
            AcousticReportExporter.computeSha256Hex(
                "${s.id}|${s.startedAtEpochMs}|${s.leqDb}|${s.lMaxDb}|${detail.samples.size}",
            )

        val headerBottom = drawHeaderAndStats(canvas, detail)
        val chartBottom = drawTimelineChart(canvas, detail, startY = headerBottom + 18f)
        drawIncidentsAndFooter(canvas, detail, startY = chartBottom + 24f, signature = signature)

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
        return signature
    }

    private fun drawHeaderAndStats(canvas: Canvas, detail: AcousticSessionDetail): Float {
        val s = detail.session
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val titlePaint =
            Paint().apply {
                color = Color.rgb(18, 20, 23)
                textSize = 19f
                isFakeBoldText = true
            }
        val subtitlePaint =
            Paint().apply {
                color = Color.rgb(90, 98, 108)
                textSize = 11f
            }
        val bodyPaint =
            Paint().apply {
                color = Color.rgb(25, 28, 32)
                textSize = 11.5f
            }
        val accentPaint =
            Paint().apply {
                color = Color.rgb(255, 85, 0)
                textSize = 12f
                isFakeBoldText = true
            }

        var y = 52f
        canvas.drawText("DECIBELFORGE — SIGNED ACOUSTIC REPORT", MARGIN, y, titlePaint)
        y += 20f
        canvas.drawText(
            "${s.title}  •  ${s.locationLabel}  •  ${dateFmt.format(Date(s.startedAtEpochMs))}",
            MARGIN,
            y,
            subtitlePaint,
        )
        y += 18f
        canvas.drawText(
            String.format(
                Locale.US,
                "Weighting: %s / %s   |   Calibration: %+.1f dB   |   Limit: %.1f dB",
                s.weighting.unitLabel,
                s.timeWeighting.label,
                s.calibrationOffsetDb,
                s.thresholdDb,
            ),
            MARGIN,
            y,
            bodyPaint,
        )
        y += 22f
        canvas.drawText(
            String.format(
                Locale.US,
                "Leq: %.1f %s    LMax: %.1f    LMin: %.1f    L90: %.1f    Exceedances: %d",
                s.leqDb,
                s.weighting.unitLabel,
                s.lMaxDb,
                s.lMinDb,
                s.l90Db,
                s.exceedanceCount,
            ),
            MARGIN,
            y,
            accentPaint,
        )
        return y
    }

    private fun drawTimelineChart(canvas: Canvas, detail: AcousticSessionDetail, startY: Float): Float {
        val chartLeft = MARGIN
        val chartRight = PAGE_WIDTH - MARGIN
        val chartHeight = 160f
        val chartBottom = startY + chartHeight

        val borderPaint =
            Paint().apply {
                color = Color.rgb(200, 204, 210)
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
        canvas.drawRect(chartLeft, startY, chartRight, chartBottom, borderPaint)

        val samples = detail.samples
        if (samples.size >= 2) {
            val minDb = 20f
            val maxDb = 115f
            val linePaint =
                Paint().apply {
                    color = Color.rgb(255, 85, 0)
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                    isAntiAlias = true
                }
            val path = Path()
            val width = chartRight - chartLeft
            samples.forEachIndexed { idx, sample ->
                val x = chartLeft + (idx.toFloat() / (samples.size - 1)) * width
                val norm = ((sample.instantDb - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)
                val y = chartBottom - (norm * chartHeight)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, linePaint)
        }

        return chartBottom
    }

    private fun drawIncidentsAndFooter(
        canvas: Canvas,
        detail: AcousticSessionDetail,
        startY: Float,
        signature: String,
    ) {
        val accentPaint =
            Paint().apply {
                color = Color.rgb(255, 85, 0)
                textSize = 12f
                isFakeBoldText = true
            }
        val bodyPaint =
            Paint().apply {
                color = Color.rgb(25, 28, 32)
                textSize = 11.5f
            }
        val subtitlePaint =
            Paint().apply {
                color = Color.rgb(90, 98, 108)
                textSize = 10.5f
            }

        var y = startY
        canvas.drawText("Exceedance Incidents (${detail.incidents.size})", MARGIN, y, accentPaint)
        y += 18f
        if (detail.incidents.isEmpty()) {
            canvas.drawText("No threshold exceedances recorded during this session.", MARGIN, y, subtitlePaint)
            y += 16f
        } else {
            detail.incidents.take(8).forEach { inc ->
                canvas.drawText(
                    String.format(
                        Locale.US,
                        "+%ds  |  %.1f dB (Limit %.1f)  |  %.0f Hz  |  %s",
                        inc.offsetSeconds,
                        inc.peakDb,
                        inc.thresholdDb,
                        inc.dominantFrequencyHz,
                        inc.label,
                    ),
                    MARGIN,
                    y,
                    bodyPaint,
                )
                y += 16f
            }
        }
        if (detail.session.notes.isNotBlank()) {
            y += 10f
            canvas.drawText("Notes: ${detail.session.notes}", MARGIN, y, subtitlePaint)
        }
        canvas.drawText("SHA-256 Digest: $signature", MARGIN, PAGE_HEIGHT - 36f, subtitlePaint)
    }
}
