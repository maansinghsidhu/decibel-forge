package io.appfactory.decibelforge.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.appfactory.decibelforge.domain.model.RtaBandLevel

private const val RTA_MIN_DB = 20f
private const val RTA_MAX_DB = 115f

@Composable
fun RtaSpectrumCanvas(
    bands: List<RtaBandLevel>,
    showPeakHold: Boolean,
    selectedBandIndex: Int?,
    onSelectBand: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val barColor = MaterialTheme.colorScheme.secondary
    val peakColor = MaterialTheme.colorScheme.primary
    val latestBands by rememberUpdatedState(bands)
    val latestOnSelect by rememberUpdatedState(onSelectBand)

    // Frequency spectrum bars and axis labels must always run low-to-high (left-to-right), even in RTL locales.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier.fillMaxWidth()) {
            Canvas(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            if (latestBands.isNotEmpty() && size.width > 0) {
                                val idx =
                                    ((offset.x / size.width) * latestBands.size)
                                        .toInt()
                                        .coerceIn(0, latestBands.lastIndex)
                                latestOnSelect(idx)
                            }
                        }
                    },
            ) {
                drawRtaGrid(gridColor)
                if (bands.isNotEmpty()) {
                    drawRtaBarsAndPeaks(
                        bands = bands,
                        showPeakHold = showPeakHold,
                        selectedBandIndex = selectedBandIndex,
                        barColor = barColor,
                        peakColor = peakColor,
                    )
                }
            }
            RtaFrequencyAxis()
        }
    }
}

private fun DrawScope.drawRtaGrid(gridColor: Color) {
    listOf(30f, 50f, 70f, 90f, 110f).forEach { refDb ->
        val norm = (refDb - RTA_MIN_DB) / (RTA_MAX_DB - RTA_MIN_DB)
        val y = size.height - norm * size.height
        drawLine(
            color = gridColor.copy(alpha = 0.7f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

private fun DrawScope.drawRtaBarsAndPeaks(
    bands: List<RtaBandLevel>,
    showPeakHold: Boolean,
    selectedBandIndex: Int?,
    barColor: Color,
    peakColor: Color,
) {
    val slotWidth = size.width / bands.size
    val gap = (slotWidth * 0.22f).coerceAtLeast(1.5.dp.toPx())
    val barWidth = (slotWidth - gap).coerceAtLeast(2.dp.toPx())

    bands.forEachIndexed { idx, band ->
        val x = idx * slotWidth + gap / 2f
        val safeLevel = if (band.levelDb.isFinite()) band.levelDb else RTA_MIN_DB
        val levelNorm = ((safeLevel - RTA_MIN_DB) / (RTA_MAX_DB - RTA_MIN_DB)).coerceIn(0.02f, 1f)
        val barHeight = levelNorm * size.height
        val topY = size.height - barHeight
        val isSelected = selectedBandIndex == idx

        drawRoundRect(
            color = if (isSelected) peakColor else barColor,
            topLeft = Offset(x, topY),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )

        if (showPeakHold) {
            val safePeak = if (band.peakHoldDb.isFinite()) band.peakHoldDb else RTA_MIN_DB
            val peakNorm = ((safePeak - RTA_MIN_DB) / (RTA_MAX_DB - RTA_MIN_DB)).coerceIn(0.02f, 1f)
            val peakY = (size.height - peakNorm * size.height).coerceIn(2f, size.height - 2f)
            drawLine(
                color = peakColor,
                start = Offset(x, peakY),
                end = Offset(x + barWidth, peakY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun RtaFrequencyAxis() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        listOf("31.5", "125", "500", "1k", "4k", "16k").forEach { freqLabel ->
            Text(
                text = freqLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
