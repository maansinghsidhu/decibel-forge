package io.appfactory.decibelforge.platform

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.appfactory.decibelforge.MainActivity
import io.appfactory.decibelforge.R
import java.util.Locale

class DecibelGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = AcousticWidgetStateStore.read(context)
        provideContent {
            GlanceTheme {
                WidgetBody(context, summary)
            }
        }
    }

    @Composable
    private fun WidgetBody(context: Context, summary: WidgetSummaryState) {
        val bg = ColorProvider(Color(0xFF121417))
        val orange = ColorProvider(Color(0xFFFF5500))
        val muted = ColorProvider(Color(0xFFA5AEBA))

        Column(
            modifier =
            GlanceModifier
                .fillMaxSize()
                .background(bg)
                .padding(12.dp)
                .clickable(actionStartActivity<MainActivity>()),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Horizontal.Start,
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                Text(
                    text =
                    context.getString(
                        if (summary.isLiveLogging) R.string.widget_header_logging else R.string.widget_header_brand,
                    ),
                    style =
                    TextStyle(
                        color = orange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())
            WidgetSummaryCard(context = context, summary = summary, muted = muted)
            Spacer(modifier = GlanceModifier.defaultWeight())

            Text(
                text =
                context.getString(
                    R.string.widget_footer_cal,
                    String.format(Locale.US, "%+.1f", summary.calibrationOffsetDb),
                ),
                style = TextStyle(color = muted, fontSize = 10.sp),
            )
        }
    }

    @Composable
    private fun WidgetSummaryCard(context: Context, summary: WidgetSummaryState, muted: ColorProvider) {
        val card = ColorProvider(Color(0xFF1B1F24))
        val amber = ColorProvider(Color(0xFFF59E0B))
        val ink = ColorProvider(Color(0xFFF1F3F5))
        Column(
            modifier =
            GlanceModifier
                .fillMaxWidth()
                .background(card)
                .cornerRadius(10.dp)
                .padding(10.dp),
        ) {
            Text(
                text = summary.sessionTitle,
                style = TextStyle(color = muted, fontSize = 11.sp),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f %s", summary.leqDb, summary.weightingUnit),
                    style = TextStyle(color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = context.getString(R.string.widget_peak_format, summary.peakDb),
                    style = TextStyle(color = amber, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

class DecibelGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DecibelGlanceWidget()
}
