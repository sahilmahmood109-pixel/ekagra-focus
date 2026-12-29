package com.ekagra.focus.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.ekagra.focus.MainActivity
import com.ekagra.focus.R
import com.ekagra.focus.data.AppCatalog
import com.ekagra.focus.data.FocusRepository
import com.ekagra.focus.ui.BlockedOverlayActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private var lastBlockedPackage: String? = null
    private var lastBlockedTimestampMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundSafely()

        val repo = FocusRepository.getInstance(this)
        if (!repo.state.value.shieldActive) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (monitorJob?.isActive != true) {
            monitorJob = serviceScope.launch {
                monitorLoop()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun monitorLoop() {
        val repo = FocusRepository.getInstance(this)
        val usageStatsManager =
            getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

        while (serviceScope.isActive) {
            if (!repo.state.value.shieldActive) {
                stopSelf()
                return
            }

            if (usageStatsManager != null && PermissionHelper.isUsageStatsGranted(this)) {
                val foregroundPkg = queryCurrentForegroundPackage(usageStatsManager)
                if (!foregroundPkg.isNullOrBlank()) {
                    handleForegroundPackage(repo, foregroundPkg)
                }
            }

            delay(POLL_INTERVAL_MS)
        }
    }

    private fun handleForegroundPackage(repo: FocusRepository, pkg: String) {
        if (pkg == packageName || pkg in IGNORED_PACKAGES) return

        val defaultLauncher = resolveDefaultLauncherPackage()
        if (defaultLauncher != null && pkg == defaultLauncher) return

        if (!repo.isPackageBlocked(pkg)) return

        val now = SystemClock.elapsedRealtime()
        if (pkg == lastBlockedPackage && (now - lastBlockedTimestampMs) < DEBOUNCE_WINDOW_MS) {
            return
        }
        lastBlockedPackage = pkg
        lastBlockedTimestampMs = now

        repo.incrementDistractions()

        val appLabel = AppCatalog.getAppLabel(this, pkg)
        val overlayIntent = Intent(this, BlockedOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(BlockedOverlayActivity.EXTRA_PACKAGE_NAME, pkg)
            putExtra(BlockedOverlayActivity.EXTRA_APP_LABEL, appLabel)
        }
        try {
            startActivity(overlayIntent)
        } catch (_: Exception) {
            // Avoid crashing the monitor service if activity launch is temporarily restricted
        }
    }

    private fun queryCurrentForegroundPackage(usageStatsManager: UsageStatsManager): String? {
        val now = System.currentTimeMillis()
        val events = try {
            usageStatsManager.queryEvents(now - LOOKBACK_WINDOW_MS, now)
        } catch (_: Exception) {
            return null
        } ?: return null

        val event = UsageEvents.Event()
        var latestPackage: String? = null
        var latestTimestamp = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isForegroundEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isForegroundEvent && event.timeStamp >= latestTimestamp) {
                latestTimestamp = event.timeStamp
                latestPackage = event.packageName?.trim()
            }
        }
        return latestPackage
    }

    private fun resolveDefaultLauncherPackage(): String? {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.resolveActivity(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        } catch (_: Exception) {
            null
        }
        return resolveInfo?.activityInfo?.packageName
    }

    private fun startForegroundSafely() {
        val notification = buildNotification()
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, foregroundType)
        } catch (_: Exception) {
            // Fallback in case specialUse type throws on unexpected device configurations
            try {
                startForeground(NOTIFICATION_ID, notification)
            } catch (_: Exception) {
                stopSelf()
            }
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Ekagra Focus Shield is active")
            .setContentText("Monitoring distracting apps to help you stay focused.")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(contentIntent)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus Shield",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows when Ekagra Focus Shield is actively monitoring apps."
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "ekagra_shield_channel"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 800L
        private const val LOOKBACK_WINDOW_MS = 6000L
        private const val DEBOUNCE_WINDOW_MS = 1500L

        private val IGNORED_PACKAGES = setOf(
            "com.ekagra.focus",
            "com.android.systemui",
            "com.android.settings",
            "android"
        )

        fun start(context: Context) {
            val intent = Intent(context.applicationContext, FocusMonitorService::class.java)
            try {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            } catch (_: Exception) {
                // Ignore foreground service start restrictions when triggered from background
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context.applicationContext, FocusMonitorService::class.java)
            try {
                context.applicationContext.stopService(intent)
            } catch (_: Exception) {
                // Ignore if service is not currently running
            }
        }
    }
}
