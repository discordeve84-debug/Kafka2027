package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.network.NineRouterApiClient
import com.example.data.settings.SettingsRepository
import com.example.termux.TermuxController
import com.example.termux.TermuxLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed class BackgroundRouterStatus {
    data object Checking : BackgroundRouterStatus()
    data object Starting : BackgroundRouterStatus()
    data class Connected(val modelCount: Int) : BackgroundRouterStatus()
    data class Disconnected(val reason: String) : BackgroundRouterStatus()
}

object TermuxServiceState {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _isAppInForeground = MutableStateFlow(true)
    val isAppInForeground: StateFlow<Boolean> = _isAppInForeground.asStateFlow()

    private val _backgroundStatus = MutableStateFlow<BackgroundRouterStatus>(BackgroundRouterStatus.Checking)
    val backgroundStatus: StateFlow<BackgroundRouterStatus> = _backgroundStatus.asStateFlow()

    private val _stopEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val stopEvents: SharedFlow<Unit> = _stopEvents.asSharedFlow()

    fun setAppInForeground(inForeground: Boolean) {
        _isAppInForeground.value = inForeground
    }

    fun updateBackgroundStatus(status: BackgroundRouterStatus) {
        _backgroundStatus.value = status
    }

    fun markStarted() {
        _isRunning.value = true
    }

    fun markStopped() {
        _isRunning.value = false
        _stopEvents.tryEmit(Unit)
    }
}

class TermuxAiService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var settingsRepository: SettingsRepository
    private val apiClient = NineRouterApiClient()
    private var monitorJob: Job? = null
    private var lastRenderedStatusKey: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(applicationContext)
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_AI -> {
                TermuxLogger.info("Service", "Menghentikan layanan AI & mengirim perintah berhenti (3) ke Termux.")
                stopTermuxAndService()
                return START_NOT_STICKY
            }
            ACTION_SYNC_NOTIFICATION -> {
                if (TermuxServiceState.isRunning.value) {
                    updateNotificationIfChanged(TermuxServiceState.backgroundStatus.value)
                }
                return START_NOT_STICKY
            }
        }

        try {
            val initialStatus = TermuxServiceState.backgroundStatus.value
            lastRenderedStatusKey = statusKey(initialStatus)
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(initialStatus),
                foregroundServiceTypeCompat(),
            )
            TermuxServiceState.markStarted()
            startBackgroundMonitor()
            TermuxLogger.success(
                "Service",
                "Foreground service aktif (notifikasi '${getString(R.string.notification_title_active)}').",
            )
        } catch (t: Throwable) {
            TermuxLogger.error("Service", "Gagal memulai foreground service: ${t.localizedMessage ?: "Error"}")
        }
        return START_NOT_STICKY
    }

    private fun startBackgroundMonitor() {
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            while (isActive && TermuxServiceState.isRunning.value) {
                if (TermuxServiceState.isAppInForeground.value) {
                    // Foreground ViewModel already handles polling; just mirror status updates
                    updateNotificationIfChanged(TermuxServiceState.backgroundStatus.value)
                    delay(4_000L)
                } else {
                    val currentSettings = try {
                        settingsRepository.settingsFlow.first()
                    } catch (_: Throwable) {
                        null
                    }
                    if (currentSettings != null) {
                        val previous = TermuxServiceState.backgroundStatus.value
                        val result = apiClient.fetchModels(currentSettings.serverUrl, currentSettings.apiKey)
                        val nextStatus = result.fold(
                            onSuccess = { models ->
                                if (previous !is BackgroundRouterStatus.Connected) {
                                    TermuxLogger.success(
                                        "Notifikasi",
                                        "Latar belakang: 9Router terhubung (${models.size} model).",
                                    )
                                }
                                BackgroundRouterStatus.Connected(models.size)
                            },
                            onFailure = { err ->
                                val msg = err.message ?: "Tidak dapat terhubung ke 9Router"
                                if (previous is BackgroundRouterStatus.Connected) {
                                    TermuxLogger.warn(
                                        "Notifikasi",
                                        "Latar belakang: koneksi 9Router terputus ($msg).",
                                    )
                                }
                                BackgroundRouterStatus.Disconnected(msg)
                            },
                        )
                        TermuxServiceState.updateBackgroundStatus(nextStatus)
                        updateNotificationIfChanged(nextStatus)
                        delay(if (nextStatus is BackgroundRouterStatus.Connected) 20_000L else 10_000L)
                    } else {
                        delay(10_000L)
                    }
                }
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        TermuxLogger.info("Service", "Aplikasi digeser dari recent (onTaskRemoved); mengirim perintah berhenti (3).")
        stopTermuxAndService()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        monitorJob = null
        serviceScope.cancel()
        TermuxServiceState.markStopped()
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Throwable) {
            // Ignore
        }
        TermuxLogger.info("Service", "TermuxAiService dihentikan.")
        super.onDestroy()
    }

    private fun stopTermuxAndService() {
        monitorJob?.cancel()
        monitorJob = null
        TermuxController.sendStopCommand(applicationContext)
        TermuxServiceState.markStopped()
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Throwable) {
            // Ignore
        }
        stopSelf()
    }

    private fun updateNotificationIfChanged(status: BackgroundRouterStatus) {
        val key = statusKey(status)
        if (key == lastRenderedStatusKey) return
        lastRenderedStatusKey = key
        try {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            manager.notify(NOTIFICATION_ID, buildNotification(status))
        } catch (_: Throwable) {
            // Ignore notification update errors
        }
    }

    private fun statusKey(status: BackgroundRouterStatus): String {
        return when (status) {
            BackgroundRouterStatus.Checking -> "checking"
            BackgroundRouterStatus.Starting -> "starting"
            is BackgroundRouterStatus.Connected -> "connected:${status.modelCount}"
            is BackgroundRouterStatus.Disconnected -> "disconnected"
        }
    }

    private fun foregroundServiceTypeCompat(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.notification_channel_desc)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(status: BackgroundRouterStatus): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, TermuxAiService::class.java).apply {
            action = ACTION_STOP_AI
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val (statusText, subText) = formatNotificationStatusText(status)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notification_title_active))
            .setContentText(statusText)
            .setSubText(subText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(statusText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPendingIntent)
            .addAction(
                0,
                getString(R.string.notification_action_stop),
                stopPendingIntent,
            )
            .build()
    }

    companion object {
        const val CHANNEL_ID = "ai_saya_termux_channel"
        const val NOTIFICATION_ID = 20128
        const val ACTION_START_AI = "com.example.action.START_AI"
        const val ACTION_STOP_AI = "com.example.action.STOP_AI"
        const val ACTION_SYNC_NOTIFICATION = "com.example.action.SYNC_NOTIFICATION"

        fun formatNotificationStatusText(status: BackgroundRouterStatus): Pair<String, String> {
            return when (status) {
                is BackgroundRouterStatus.Connected -> {
                    "9Router terhubung • ${status.modelCount} model tersedia" to "Terhubung"
                }
                BackgroundRouterStatus.Starting -> {
                    "Menyalakan 9Router… menunggu koneksi" to "Menyalakan"
                }
                BackgroundRouterStatus.Checking -> {
                    "Memeriksa koneksi server 9Router…" to "Memeriksa"
                }
                is BackgroundRouterStatus.Disconnected -> {
                    "9Router tidak terhubung • mencoba ulang" to "Terputus"
                }
            }
        }

        fun start(context: Context) {
            val intent = Intent(context, TermuxAiService::class.java).apply {
                action = ACTION_START_AI
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Throwable) {
                // Ignore safely if blocked by system background restrictions
            }
        }

        fun stop(context: Context) {
            if (!TermuxServiceState.isRunning.value) return
            val intent = Intent(context, TermuxAiService::class.java).apply {
                action = ACTION_STOP_AI
            }
            try {
                context.startService(intent)
            } catch (_: Throwable) {
                // Ignore if already stopped
            }
        }

        fun stopServiceForAppExit(context: Context) {
            if (!TermuxServiceState.isRunning.value) return
            try {
                context.stopService(Intent(context, TermuxAiService::class.java))
            } catch (_: Throwable) {
                // Ignore if already stopped
            }
        }

        fun syncNotificationStatus(context: Context, status: BackgroundRouterStatus) {
            TermuxServiceState.updateBackgroundStatus(status)
            if (!TermuxServiceState.isRunning.value) return
            val intent = Intent(context, TermuxAiService::class.java).apply {
                action = ACTION_SYNC_NOTIFICATION
            }
            try {
                context.startService(intent)
            } catch (_: Throwable) {
                // Ignore safely
            }
        }
    }
}
