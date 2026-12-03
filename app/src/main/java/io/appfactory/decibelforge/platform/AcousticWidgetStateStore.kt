package io.appfactory.decibelforge.platform

import android.content.Context
import androidx.glance.appwidget.updateAll
import io.appfactory.decibelforge.R

data class WidgetSummaryState(
    val sessionTitle: String,
    val leqDb: Float,
    val peakDb: Float,
    val weightingUnit: String,
    val calibrationOffsetDb: Float,
    val isLiveLogging: Boolean,
)

object AcousticWidgetStateStore {
    private const val PREFS_NAME = "decibel_widget_summary"
    private const val KEY_TITLE = "title"
    private const val KEY_LEQ = "leq"
    private const val KEY_PEAK = "peak"
    private const val KEY_UNIT = "unit"
    private const val KEY_OFFSET = "offset"
    private const val KEY_LOGGING = "logging"

    fun read(context: Context): WidgetSummaryState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val defaultTitle = context.getString(R.string.widget_default_session_title)
        return WidgetSummaryState(
            sessionTitle = prefs.getString(KEY_TITLE, defaultTitle) ?: defaultTitle,
            leqDb = prefs.getFloat(KEY_LEQ, 36.9f),
            peakDb = prefs.getFloat(KEY_PEAK, 46.8f),
            weightingUnit = prefs.getString(KEY_UNIT, "dBA") ?: "dBA",
            calibrationOffsetDb = prefs.getFloat(KEY_OFFSET, 0.0f),
            isLiveLogging = prefs.getBoolean(KEY_LOGGING, false),
        )
    }

    suspend fun saveAndRefresh(context: Context, state: WidgetSummaryState) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
            putString(KEY_TITLE, state.sessionTitle)
            putFloat(KEY_LEQ, state.leqDb)
            putFloat(KEY_PEAK, state.peakDb)
            putString(KEY_UNIT, state.weightingUnit)
            putFloat(KEY_OFFSET, state.calibrationOffsetDb)
            putBoolean(KEY_LOGGING, state.isLiveLogging)
            apply()
        }
        runCatching { DecibelGlanceWidget().updateAll(appContext) }
    }

    fun formatTileSubtitle(context: Context, state: WidgetSummaryState): String = context.getString(
        R.string.tile_subtitle_format,
        state.leqDb,
        state.weightingUnit,
        state.peakDb,
    )
}
