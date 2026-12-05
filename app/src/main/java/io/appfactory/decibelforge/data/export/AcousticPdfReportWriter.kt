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
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2f)
    private const val FOOTER_Y = PAGE_HEIGHT - 36f
    private const val MAX_NOTES_Y = FOOTER_Y - 22f
    private const val MAX_FALLBACK_LINE_CHARS = 78

    fun writePdf(detail: AcousticSessionDetail, outputStream: OutputStream): String {
        val document = PdfDocument()
        try {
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
            return signature
        } finally {
            document.close()
        }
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
        canvas.drawText(
            ellipsizeLine("DECIBELFORGE — SIGNED ACOUSTIC REPORT", titlePaint, CONTENT_WIDTH),
            MARGIN,
            y,
            titlePaint,
        )
        y += 20f
        val headerMeta = "${s.title}  •  ${s.locationLabel}  •  ${dateFmt.format(Date(s.startedAtEpochMs))}"
        canvas.drawText(ellipsizeLine(headerMeta, subtitlePaint, CONTENT_WIDTH), MARGIN, y, subtitlePaint)
        y += 18f
        val configLine =
            String.format(
                Locale.US,
                "Weighting: %s / %s   |   Calibration: %+.1f dB   |   Limit: %.1f dB",
                s.weighting.unitLabel,
                s.timeWeighting.label,
                finiteOrZero(s.calibrationOffsetDb),
                finiteOrZero(s.thresholdDb),
            )
        canvas.drawText(ellipsizeLine(configLine, bodyPaint, CONTENT_WIDTH), MARGIN, y, bodyPaint)
        y += 22f
        val metricsLine =
            String.format(
                Locale.US,
                "Leq: %.1f %s    LMax: %.1f    LMin: %.1f    L90: %.1f    Exceedances: %d",
                finiteOrZero(s.leqDb),
                s.weighting.unitLabel,
                finiteOrZero(s.lMaxDb),
                finiteOrZero(s.lMinDb),
                finiteOrZero(s.l90Db),
                s.exceedanceCount,
            )
        canvas.drawText(ellipsizeLine(metricsLine, accentPaint, CONTENT_WIDTH), MARGIN, y, accentPaint)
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
                val safeDb = if (sample.instantDb.isFinite()) sample.instantDb else minDb
                val norm = ((safeDb - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)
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
                val line =
                    String.format(
                        Locale.US,
                        "+%ds  |  %.1f dB (Limit %.1f)  |  %.0f Hz  |  %s",
                        inc.offsetSeconds,
                        finiteOrZero(inc.peakDb),
                        finiteOrZero(inc.thresholdDb),
                        finiteOrZero(inc.dominantFrequencyHz),
                        inc.label,
                    )
                canvas.drawText(ellipsizeLine(line, bodyPaint, CONTENT_WIDTH), MARGIN, y, bodyPaint)
                y += 16f
            }
        }
        if (detail.session.notes.isNotBlank() && y + 10f <= MAX_NOTES_Y) {
            y += 10f
            drawWrappedLines(
                canvas = canvas,
                text = "Notes: ${detail.session.notes}",
                box =
                TextBoxSpec(
                    x = MARGIN,
                    startY = y,
                    maxWidth = CONTENT_WIDTH,
                    lineHeight = 14f,
                    maxY = MAX_NOTES_Y,
                ),
                paint = subtitlePaint,
            )
        }
        canvas.drawText(
            ellipsizeLine("SHA-256 Digest: $signature", subtitlePaint, CONTENT_WIDTH),
            MARGIN,
            FOOTER_Y,
            subtitlePaint,
        )
    }

    private fun drawWrappedLines(canvas: Canvas, text: String, box: TextBoxSpec, paint: Paint) {
        var remaining = text.replace('\r', ' ').replace('\n', ' ').trim()
        var y = box.startY
        var lineIndex = 0
        while (remaining.isNotEmpty() && y <= box.maxY && lineIndex < 4) {
            val isLastAllowed = (y + box.lineHeight > box.maxY) || lineIndex == 3
            val count = if (isLastAllowed) remaining.length else measureBreakCount(remaining, paint, box.maxWidth)
            if (isLastAllowed) {
                canvas.drawText(ellipsizeLine(remaining, paint, box.maxWidth), box.x, y, paint)
                remaining = ""
            } else if (count >= remaining.length) {
                canvas.drawText(remaining, box.x, y, paint)
                remaining = ""
            } else {
                val breakAt = remaining.lastIndexOf(' ', count).takeIf { it > 0 } ?: count
                canvas.drawText(remaining.substring(0, breakAt).trimEnd(), box.x, y, paint)
                remaining = remaining.substring(breakAt).trimStart()
                y += box.lineHeight
                lineIndex++
            }
        }
    }

    private fun ellipsizeLine(text: String, paint: Paint, maxWidth: Float): String {
        val clean = text.replace('\r', ' ').replace('\n', ' ').trim()
        val measured = if (clean.isEmpty()) 0f else paint.measureText(clean)
        return when {
            clean.isEmpty() -> ""
            measured <= 0f ->
                if (clean.length <= MAX_FALLBACK_LINE_CHARS) {
                    clean
                } else {
                    clean.take(MAX_FALLBACK_LINE_CHARS - 3) + "..."
                }
            measured <= maxWidth -> clean
            else -> {
                val ellipsis = "..."
                val targetWidth = (maxWidth - paint.measureText(ellipsis)).coerceAtLeast(0f)
                val count = paint.breakText(clean, true, targetWidth, null)
                if (count <= 0) {
                    clean.take((MAX_FALLBACK_LINE_CHARS - 3).coerceAtLeast(1)) + ellipsis
                } else {
                    clean.take(count).trimEnd() + ellipsis
                }
            }
        }
    }

    private fun measureBreakCount(text: String, paint: Paint, maxWidth: Float): Int {
        val measured = paint.measureText(text)
        if (measured <= 0f) return minOf(text.length, MAX_FALLBACK_LINE_CHARS)
        val count = paint.breakText(text, true, maxWidth, null)
        return if (count > 0) count else minOf(text.length, MAX_FALLBACK_LINE_CHARS)
    }

    private fun finiteOrZero(value: Float): Float = if (value.isFinite()) value else 0f

    private data class TextBoxSpec(
        val x: Float,
        val startY: Float,
        val maxWidth: Float,
        val lineHeight: Float,
        val maxY: Float,
    )
}
