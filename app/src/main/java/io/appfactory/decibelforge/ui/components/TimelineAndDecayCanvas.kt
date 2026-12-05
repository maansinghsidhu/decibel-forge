package io.appfactory.decibelforge.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.appfactory.decibelforge.domain.model.SessionSample

@Composable
fun SessionTimelineChart(samples: List<SessionSample>, thresholdDb: Float, modifier: Modifier = Modifier) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val lineColor = MaterialTheme.colorScheme.primary
    val leqColor = MaterialTheme.colorScheme.secondary
    val alertColor = MaterialTheme.colorScheme.error

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(140.dp),
    ) {
        val minDb = 25f
        val maxDb = 110f

        listOf(40f, 60f, 80f, 100f).forEach { ref ->
            val y = size.height - ((ref - minDb) / (maxDb - minDb)).coerceIn(0f, 1f) * size.height
            drawLine(
                color = gridColor.copy(alpha = 0.6f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val safeThresholdDb = if (thresholdDb.isFinite()) thresholdDb else 85f
        val threshY = size.height - ((safeThresholdDb - minDb) / (maxDb - minDb)).coerceIn(0f, 1f) * size.height
        drawLine(
            color = alertColor.copy(alpha = 0.75f),
            start = Offset(0f, threshY),
            end = Offset(size.width, threshY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
        )

        if (samples.size < 2) return@Canvas

        val instantPath = Path()
        val leqPath = Path()
        val stepX = size.width / (samples.size - 1)
        samples.forEachIndexed { idx, sample ->
            val x = idx * stepX
            val safeInstantDb = if (sample.instantDb.isFinite()) sample.instantDb else minDb
            val safeLeqDb = if (sample.leqSoFarDb.isFinite()) sample.leqSoFarDb else minDb
            val instantY =
                size.height - ((safeInstantDb - minDb) / (maxDb - minDb)).coerceIn(0f, 1f) * size.height
            val leqY =
                size.height - ((safeLeqDb - minDb) / (maxDb - minDb)).coerceIn(0f, 1f) * size.height
            if (idx == 0) {
                instantPath.moveTo(x, instantY)
                leqPath.moveTo(x, leqY)
            } else {
                instantPath.lineTo(x, instantY)
                leqPath.lineTo(x, leqY)
            }
            if (sample.isExceedance) {
                drawCircle(color = alertColor, radius = 3.5.dp.toPx(), center = Offset(x, instantY))
            }
        }

        drawPath(
            path = leqPath,
            color = leqColor.copy(alpha = 0.8f),
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
        )
        drawPath(
            path = instantPath,
            color = lineColor,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun Rt60DecayChart(decayPointsDb: List<Float>, modifier: Modifier = Modifier) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val lineColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.tertiary

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(145.dp),
    ) {
        val cleanPoints = decayPointsDb.filter { it.isFinite() }
        if (cleanPoints.size < 2) return@Canvas
        val minDb = (cleanPoints.minOrNull() ?: 30f) - 4f
        val maxDb = (cleanPoints.maxOrNull() ?: 100f) + 4f
        val span = (maxDb - minDb).coerceAtLeast(10f)

        for (step in 1..3) {
            val y = size.height * (step / 4f)
            drawLine(
                color = gridColor.copy(alpha = 0.6f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val path = Path()
        val stepX = size.width / (cleanPoints.size - 1)
        cleanPoints.forEachIndexed { idx, db ->
            val x = idx * stepX
            val y = size.height - ((db - minDb) / span).coerceIn(0f, 1f) * size.height
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        val t30DropY = size.height - (((maxDb - 34f) - minDb) / span).coerceIn(0f, 1f) * size.height
        drawLine(
            color = accentColor.copy(alpha = 0.7f),
            start = Offset(0f, t30DropY),
            end = Offset(size.width, t30DropY),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
        )
    }
}
