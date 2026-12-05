package io.appfactory.decibelforge.platform

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import io.appfactory.decibelforge.MainActivity
import io.appfactory.decibelforge.R
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground notification service showing live LAeq, Peak, and exceedance count
 * during long acoustic logging sessions when RECORD_AUDIO permission is active.
 */
class AcousticLoggingService : Service() {
    private val serviceExceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val serviceScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + serviceExceptionHandler)
    private var updateJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_LOGGING) {
            LoggingNotificationBridge.notifyStopRequested()
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            stopSelf()
            return START_NOT_STICKY
        }

        ensureChannel()
        val hasMic =
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            stopSelf()
        } else {
            startForegroundLiveObserver()
        }
        return START_NOT_STICKY
    }

    private fun startForegroundLiveObserver() {
        val initial = buildNotification(leqDb = 0f, peakDb = 0f, unit = "dBA", exceedances = 0)
        val started =
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    startForeground(NOTIFICATION_ID, initial, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
                } else {
                    startForeground(NOTIFICATION_ID, initial)
                }
            }.onFailure {
                stopSelf()
            }.isSuccess
        if (!started) return

        updateJob?.cancel()
        updateJob =
            serviceScope.launch {
                val manager = getSystemService(NotificationManager::class.java)
                LoggingNotificationBridge.liveSummary.collectLatest { status ->
                    if (!status.active) {
                        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
                        stopSelf()
                    } else if (manager != null) {
                        val notif =
                            buildNotification(
                                leqDb = status.leqDb,
                                peakDb = status.peakDb,
                                unit = status.unitLabel,
                                exceedances = status.exceedances,
                            )
                        runCatching { manager.notify(NOTIFICATION_ID, notif) }
                    }
                }
            }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.logging_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.logging_channel_desc)
                    setShowBadge(false)
                }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(leqDb: Float, peakDb: Float, unit: String, exceedances: Int): Notification {
        val openIntent =
            PendingIntent.getActivity(
                this,
                OPEN_REQ_CODE,
                Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val stopIntent =
            PendingIntent.getService(
                this,
                STOP_REQ_CODE,
                Intent(this, AcousticLoggingService::class.java).apply {
                    action = ACTION_STOP_LOGGING
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val safeLeq = if (leqDb.isFinite()) leqDb else 0f
        val safePeak = if (peakDb.isFinite()) peakDb else 0f
        val text =
            if (safeLeq > 0f) {
                getString(
                    R.string.logging_notif_text,
                    safeLeq,
                    unit,
                    safePeak,
                    exceedances,
                )
            } else {
                getString(R.string.logging_notif_starting)
            }
        return NotificationCompat
            .Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_decibel)
            .setContentTitle(getString(R.string.logging_notif_title))
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.logging_notif_stop), stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "decibelforge_logging"
        private const val NOTIFICATION_ID = 7020
        private const val OPEN_REQ_CODE = 7021
        private const val STOP_REQ_CODE = 7022
        const val ACTION_STOP_LOGGING = "io.appfactory.decibelforge.ACTION_STOP_LOGGING"

        fun startIfPermitted(context: Context) {
            val hasMic =
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
            if (hasMic) {
                val intent = Intent(context, AcousticLoggingService::class.java)
                runCatching {
                    ContextCompat.startForegroundService(context, intent)
                }
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AcousticLoggingService::class.java))
        }
    }
}

data class LiveLoggingNotificationState(
    val active: Boolean = false,
    val leqDb: Float = 0f,
    val peakDb: Float = 0f,
    val unitLabel: String = "dBA",
    val exceedances: Int = 0,
)

object LoggingNotificationBridge {
    val liveSummary = kotlinx.coroutines.flow.MutableStateFlow(LiveLoggingNotificationState())
    val stopRequests = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    fun update(state: LiveLoggingNotificationState) {
        liveSummary.value = state
    }

    fun notifyStopRequested() {
        stopRequests.tryEmit(Unit)
    }
}
