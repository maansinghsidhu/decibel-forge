package io.appfactory.decibelforge.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun OscilloscopeWaveformCanvas(samples: List<Float>, isAlerting: Boolean, modifier: Modifier = Modifier) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val waveColor =
        if (isAlerting) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(64.dp),
    ) {
        val midY = size.height / 2f
        drawLine(
            color = gridColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx(),
        )
        for (i in 1..3) {
            val x = size.width * (i / 4f)
            drawLine(
                color = gridColor.copy(alpha = 0.55f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1.dp.toPx(),
            )
        }

        if (samples.size < 2) return@Canvas

        val strokePath = Path()
        val fillPath = Path()
        val maxAmp = (size.height * 0.44f)
        val stepX = size.width / (samples.size - 1)

        samples.forEachIndexed { idx, sample ->
            val x = idx * stepX
            val safeSample = if (sample.isFinite()) sample else 0f
            val scaled = (safeSample * 2.2f).coerceIn(-1f, 1f)
            val y = midY - (scaled * maxAmp)
            if (idx == 0) {
                strokePath.moveTo(x, y)
                fillPath.moveTo(x, midY)
                fillPath.lineTo(x, y)
            } else {
                strokePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, midY)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush =
            Brush.verticalGradient(
                colors = listOf(waveColor.copy(alpha = 0.25f), waveColor.copy(alpha = 0.02f)),
            ),
        )
        drawPath(
            path = strokePath,
            color = waveColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
