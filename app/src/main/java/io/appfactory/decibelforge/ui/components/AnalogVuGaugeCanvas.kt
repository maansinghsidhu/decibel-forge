package io.appfactory.decibelforge.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.appfactory.decibelforge.R
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val MIN_VU_DB = 20f
private const val MAX_VU_DB = 120f
private const val START_ANGLE_DEG = 160f
private const val SWEEP_ANGLE_DEG = 220f

private data class VuPalette(
    val track: Color,
    val tick: Color,
    val orange: Color,
    val amber: Color,
    val green: Color,
    val red: Color,
    val hub: Color,
)

@Composable
fun AnalogVuGauge(
    currentDb: Float,
    lMaxDb: Float,
    thresholdDb: Float,
    unitLabel: String,
    timeWeightingLabel: String,
    isThresholdExceeded: Boolean,
    modifier: Modifier = Modifier,
) {
    val safeCurrentDb = if (currentDb.isFinite()) currentDb else MIN_VU_DB
    val safeThresholdDb = if (thresholdDb.isFinite()) thresholdDb else 85f
    val animatedDb by animateFloatAsState(
        targetValue = safeCurrentDb.coerceIn(MIN_VU_DB, MAX_VU_DB),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 240f),
        label = "vu_needle_db",
    )

    val palette =
        VuPalette(
            track = MaterialTheme.colorScheme.outlineVariant,
            tick = MaterialTheme.colorScheme.onSurfaceVariant,
            orange = MaterialTheme.colorScheme.primary,
            amber = MaterialTheme.colorScheme.secondary,
            green = MaterialTheme.colorScheme.tertiary,
            red = MaterialTheme.colorScheme.error,
            hub = MaterialTheme.colorScheme.onSurface,
        )

    val formattedDb = String.format(Locale.US, "%.1f", safeCurrentDb)
    val gaugeCd = stringResource(R.string.cd_analog_vu_gauge, formattedDb, unitLabel, timeWeightingLabel)
    Box(
        modifier = modifier.fillMaxWidth().heightIn(min = 252.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(
            modifier =
            Modifier
                .fillMaxWidth()
                .height(252.dp)
                .semantics { contentDescription = gaugeCd },
        ) {
            val radius = minOf(size.width, size.height * 1.35f) * 0.41f
            val center = Offset(size.width / 2f, size.height * 0.54f)
            drawArcZones(center, radius, palette)
            drawGraduatedTicks(center, radius, safeThresholdDb, lMaxDb, palette)
            drawNeedle(
                center = center,
                radius = radius,
                dbValue = animatedDb,
                needleColor = if (isThresholdExceeded) palette.red else palette.orange,
                hubColor = palette.hub,
            )
        }
        VuReadoutOverlay(
            formattedDb = formattedDb,
            unitLabel = unitLabel,
            timeWeightingLabel = timeWeightingLabel,
            isThresholdExceeded = isThresholdExceeded,
        )
    }
}

@Composable
private fun VuReadoutOverlay(
    formattedDb: String,
    unitLabel: String,
    timeWeightingLabel: String,
    isThresholdExceeded: Boolean,
) {
    Column(
        modifier = Modifier.padding(bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formattedDb,
                    style = MaterialTheme.typography.displayLarge,
                    color =
                    if (isThresholdExceeded) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.testTag("meter_db_readout"),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 8.dp).testTag("meter_unit_label"),
                )
            }
        }
        Text(
            text = timeWeightingLabel.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun DrawScope.drawArcZones(center: Offset, radius: Float, palette: VuPalette) {
    val arcTopLeft = Offset(center.x - radius, center.y - radius)
    val arcSize = Size(radius * 2f, radius * 2f)

    drawArc(
        color = palette.track,
        startAngle = START_ANGLE_DEG,
        sweepAngle = SWEEP_ANGLE_DEG,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
    )

    val safeSweep = dbToFraction(75f) * SWEEP_ANGLE_DEG
    drawArc(
        color = palette.green.copy(alpha = 0.8f),
        startAngle = START_ANGLE_DEG,
        sweepAngle = safeSweep,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
    )

    val cautionStart = START_ANGLE_DEG + safeSweep
    val cautionSweep = (dbToFraction(85f) - dbToFraction(75f)) * SWEEP_ANGLE_DEG
    drawArc(
        color = palette.amber.copy(alpha = 0.9f),
        startAngle = cautionStart,
        sweepAngle = cautionSweep,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Butt),
    )

    val hazardStart = cautionStart + cautionSweep
    val hazardSweep = (1f - dbToFraction(85f)) * SWEEP_ANGLE_DEG
    drawArc(
        color = palette.red.copy(alpha = 0.9f),
        startAngle = hazardStart,
        sweepAngle = hazardSweep,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawGraduatedTicks(
    center: Offset,
    radius: Float,
    thresholdDb: Float,
    lMaxDb: Float,
    palette: VuPalette,
) {
    for (db in 20..120 step 2) {
        val isMajor = db % 10 == 0
        val angleRad = dbToAngleRad(db.toFloat())
        val outerR = radius - 11.dp.toPx()
        val innerR = outerR - (if (isMajor) 12.dp.toPx() else 6.dp.toPx())
        drawLine(
            color = if (isMajor) palette.tick else palette.tick.copy(alpha = 0.45f),
            start = pointOnCircle(center, innerR, angleRad),
            end = pointOnCircle(center, outerR, angleRad),
            strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    val threshAngle = dbToAngleRad(thresholdDb)
    drawLine(
        color = palette.red,
        start = pointOnCircle(center, radius - 22.dp.toPx(), threshAngle),
        end = pointOnCircle(center, radius + 6.dp.toPx(), threshAngle),
        strokeWidth = 2.5.dp.toPx(),
        cap = StrokeCap.Round,
    )

    if (lMaxDb.isFinite() && lMaxDb >= MIN_VU_DB) {
        val maxAngle = dbToAngleRad(lMaxDb)
        drawCircle(
            color = palette.amber,
            radius = 4.dp.toPx(),
            center = pointOnCircle(center, radius, maxAngle),
        )
    }
}

private fun DrawScope.drawNeedle(center: Offset, radius: Float, dbValue: Float, needleColor: Color, hubColor: Color) {
    val angleRad = dbToAngleRad(dbValue)
    val tip = pointOnCircle(center, radius - 16.dp.toPx(), angleRad)
    val tail = pointOnCircle(center, 14.dp.toPx(), angleRad + PI)
    drawLine(
        color = needleColor,
        start = tail,
        end = tip,
        strokeWidth = 3.2.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(color = hubColor, radius = 7.dp.toPx(), center = center)
    drawCircle(color = needleColor, radius = 3.5.dp.toPx(), center = center)
}

private fun dbToFraction(db: Float): Float {
    val safeDb = if (db.isFinite()) db else MIN_VU_DB
    return (safeDb.coerceIn(MIN_VU_DB, MAX_VU_DB) - MIN_VU_DB) / (MAX_VU_DB - MIN_VU_DB)
}

private fun dbToAngleRad(db: Float): Double {
    val deg = START_ANGLE_DEG + dbToFraction(db) * SWEEP_ANGLE_DEG
    return deg * PI / 180.0
}

private fun pointOnCircle(center: Offset, radius: Float, angleRad: Double): Offset = Offset(
    x = center.x + (radius * cos(angleRad)).toFloat(),
    y = center.y + (radius * sin(angleRad)).toFloat(),
)
