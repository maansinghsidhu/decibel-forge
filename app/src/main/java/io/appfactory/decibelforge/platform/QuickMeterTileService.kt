package io.appfactory.decibelforge.platform

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import io.appfactory.decibelforge.MainActivity
import io.appfactory.decibelforge.R

class QuickMeterTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val summary = AcousticWidgetStateStore.read(this)
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            label = getString(R.string.qs_tile_short_label)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = AcousticWidgetStateStore.formatTileSubtitle(this@QuickMeterTileService, summary)
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val launchIntent =
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_ROUTE, "meter")
                putExtra(MainActivity.EXTRA_QUICK_CHECK, true)
            }
        val wrapper =
            PendingIntentActivityWrapper(
                this,
                QUICK_TILE_REQUEST_CODE,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT,
                false,
            )
        TileServiceCompat.startActivityAndCollapse(this, wrapper)
    }

    companion object {
        private const val QUICK_TILE_REQUEST_CODE = 2041
    }
}
