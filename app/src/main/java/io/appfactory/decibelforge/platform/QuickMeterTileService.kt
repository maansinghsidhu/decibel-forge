package io.appfactory.decibelforge.platform

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.appfactory.decibelforge.MainActivity

class QuickMeterTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val summary = AcousticWidgetStateStore.read(this)
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            label = "Instant dB"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = AcousticWidgetStateStore.formatTileSubtitle(summary)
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending =
                PendingIntent.getActivity(
                    this,
                    QUICK_TILE_REQUEST_CODE,
                    launchIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launchIntent)
        }
    }

    companion object {
        private const val QUICK_TILE_REQUEST_CODE = 2041
    }
}
