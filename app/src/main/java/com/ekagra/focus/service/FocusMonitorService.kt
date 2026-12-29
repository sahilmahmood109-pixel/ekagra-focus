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
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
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
import java.util.Locale

class FocusMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var monitorJob: Job? = null

    @Volatile
    private var lastKnownForegroundPkg: String? = null
    @Volatile
    private var lastEventTimestampMs: Long = 0L
    @Volatile
    private var lastBlockedPackage: String? = null
    @Volatile
    private var lastBlockedTimestampMs: Long = 0L

    private var cachedDefaultLauncherPkg: String? = null
    private var lastLauncherCheckMs: Long = 0L

    private var windowManager: WindowManager? = null
    private var overlayRootView: View? = null
    private var overlayAppPkg: String? = null
    private var overlayCountdownView: TextView? = null
    private var overlayTitleView: TextView? = null

    private val countdownTickRunnable = object : Runnable {
        override fun run() {
            if (overlayRootView == null) return
            val repo = FocusRepository.getInstance(this@FocusMonitorService)
            if (!repo.state.value.shieldActive) {
                dismissOverlay()
                return
            }
            overlayCountdownView?.text = formatCountdown(repo.state.value.remainingSecondsSnapshot)
            mainHandler.postDelayed(this, COUNTDOWN_TICK_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundSafely()

        val repo = FocusRepository.getInstance(this)
        if (!repo.state.value.shieldActive) {
            dismissOverlay()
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
        dismissOverlay()
        super.onDestroy()
    }

    private suspend fun monitorLoop() {
        val repo = FocusRepository.getInstance(this)
        val usageStatsManager =
            getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

        while (serviceScope.isActive) {
            if (!repo.state.value.shieldActive) {
                dismissOverlay()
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
        if (!repo.state.value.shieldActive) {
            dismissOverlay()
            return
        }

        val defaultLauncher = getCachedDefaultLauncherPackage()
        val isNeutral = pkg == packageName ||
            pkg in IGNORED_PACKAGES ||
            (defaultLauncher != null && pkg == defaultLauncher)

        if (isNeutral) {
            lastBlockedPackage = null
            if (overlayRootView != null) {
                dismissOverlay()
            }
            return
        }

        if (!repo.isPackageBlocked(pkg)) {
            lastBlockedPackage = null
            if (overlayRootView != null) {
                dismissOverlay()
            }
            return
        }

        if (overlayRootView != null && overlayAppPkg == pkg) {
            return
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        if (pkg == lastBlockedPackage && (nowElapsed - lastBlockedTimestampMs) < DEBOUNCE_WINDOW_MS) {
            return
        }
        lastBlockedPackage = pkg
        lastBlockedTimestampMs = nowElapsed

        repo.incrementDistractions()

        val appLabel = AppCatalog.getAppLabel(this, pkg)
        if (PermissionHelper.canDrawOverlays(this)) {
            showSystemOverlay(pkg, appLabel, repo.state.value.remainingSecondsSnapshot)
        } else {
            launchFallbackOverlayActivity(pkg, appLabel)
        }
    }

    private fun queryCurrentForegroundPackage(usageStatsManager: UsageStatsManager): String? {
        val now = System.currentTimeMillis()
        val windowStart = now - LOOKBACK_WINDOW_MS

        var latestPackage: String? = null
        var latestTimestamp = 0L

        val events = try {
            usageStatsManager.queryEvents(windowStart, now)
        } catch (_: Exception) {
            null
        }

        if (events != null) {
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isForegroundEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    @Suppress("DEPRECATION")
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
                if (isForegroundEvent && event.timeStamp >= latestTimestamp) {
                    val candidate = event.packageName?.trim()
                    if (!candidate.isNullOrBlank()) {
                        latestTimestamp = event.timeStamp
                        latestPackage = candidate
                    }
                }
            }
        }

        if (latestPackage == null) {
            val stats = try {
                usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    windowStart,
                    now
                )
            } catch (_: Exception) {
                null
            }
            if (!stats.isNullOrEmpty()) {
                val recent = stats
                    .filter { !it.packageName.isNullOrBlank() && it.lastTimeUsed >= windowStart }
                    .maxByOrNull { it.lastTimeUsed }
                if (recent != null && recent.lastTimeUsed >= lastEventTimestampMs) {
                    latestPackage = recent.packageName.trim()
                    latestTimestamp = recent.lastTimeUsed
                }
            }
        }

        if (latestPackage != null && latestTimestamp >= lastEventTimestampMs) {
            lastKnownForegroundPkg = latestPackage
            lastEventTimestampMs = latestTimestamp
        }

        return lastKnownForegroundPkg
    }

    private fun getCachedDefaultLauncherPackage(): String? {
        val nowElapsed = SystemClock.elapsedRealtime()
        if (lastLauncherCheckMs == 0L || (nowElapsed - lastLauncherCheckMs) >= LAUNCHER_CACHE_MS) {
            cachedDefaultLauncherPkg = resolveDefaultLauncherPackage()
            lastLauncherCheckMs = nowElapsed
        }
        return cachedDefaultLauncherPkg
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

    private fun showSystemOverlay(pkg: String, appLabel: String, remainingSeconds: Int) {
        mainHandler.post {
            val wm = windowManager ?: return@post
            if (!PermissionHelper.canDrawOverlays(this)) {
                launchFallbackOverlayActivity(pkg, appLabel)
                return@post
            }

            if (overlayRootView != null) {
                overlayAppPkg = pkg
                overlayTitleView?.text = "$appLabel is paused"
                overlayCountdownView?.text = formatCountdown(remainingSeconds)
                return@post
            }

            val root = buildOverlayView(appLabel, remainingSeconds)
            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

            try {
                wm.addView(root, params)
                overlayRootView = root
                overlayAppPkg = pkg
                mainHandler.removeCallbacks(countdownTickRunnable)
                mainHandler.postDelayed(countdownTickRunnable, COUNTDOWN_TICK_MS)
            } catch (_: Exception) {
                overlayRootView = null
                overlayAppPkg = null
                launchFallbackOverlayActivity(pkg, appLabel)
            }
        }
    }

    private fun dismissOverlay() {
        mainHandler.post {
            mainHandler.removeCallbacks(countdownTickRunnable)
            val view = overlayRootView
            overlayRootView = null
            overlayAppPkg = null
            overlayCountdownView = null
            overlayTitleView = null
            if (view != null) {
                try {
                    windowManager?.removeViewImmediate(view)
                } catch (_: Exception) {
                    try {
                        windowManager?.removeView(view)
                    } catch (_: Exception) {
                        // Already detached
                    }
                }
            }
        }
    }

    private fun buildOverlayView(appLabel: String, remainingSeconds: Int): View {
        val density = resources.displayMetrics.density
        fun Int.dp(): Int = (this * density + 0.5f).toInt()

        val scrim = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#F20B0C0E"))
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(24.dp(), 32.dp(), 24.dp(), 32.dp())
        }

        val cardBackground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 24.dp().toFloat()
            setColor(Color.parseColor("#FF0D0F12"))
            setStroke(1.dp(), Color.parseColor("#FF23262B"))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = cardBackground
            setPadding(28.dp(), 36.dp(), 28.dp(), 28.dp())
        }

        // Subtle emerald/sage radial halo behind thin-stroke shield circle
        val haloContainer = FrameLayout(this)
        val haloDrawable = GradientDrawable().apply {
            gradientType = GradientDrawable.RADIAL_GRADIENT
            gradientRadius = 64.dp().toFloat()
            colors = intArrayOf(
                Color.parseColor("#387CB99E"),
                Color.parseColor("#127CB99E"),
                Color.TRANSPARENT
            )
        }
        val haloView = View(this).apply { background = haloDrawable }
        haloContainer.addView(
            haloView,
            FrameLayout.LayoutParams(128.dp(), 128.dp(), Gravity.CENTER)
        )

        val circleBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#FF141619"))
            setStroke(1.dp(), Color.parseColor("#FF23262B"))
        }
        val shieldCircle = FrameLayout(this).apply { background = circleBg }
        shieldCircle.addView(
            ThinShieldIconView(this, Color.parseColor("#FF7CB99E")),
            FrameLayout.LayoutParams(28.dp(), 28.dp(), Gravity.CENTER)
        )
        haloContainer.addView(
            shieldCircle,
            FrameLayout.LayoutParams(68.dp(), 68.dp(), Gravity.CENTER)
        )
        card.addView(
            haloContainer,
            LinearLayout.LayoutParams(128.dp(), 128.dp())
        )

        val eyebrow = TextView(this).apply {
            text = "FOCUS SHIELD"
            setTextColor(Color.parseColor("#FF8A8D94"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            letterSpacing = 0.16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        card.addView(
            eyebrow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 8.dp() }
        )

        val title = TextView(this).apply {
            text = "$appLabel is paused"
            setTextColor(Color.parseColor("#FFF4F4F1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        overlayTitleView = title
        card.addView(
            title,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 14.dp() }
        )

        val subtitle = TextView(this).apply {
            text = "Take a quiet breath and return when you're ready."
            setTextColor(Color.parseColor("#FF8A8D94"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setLineSpacing(3.dp().toFloat(), 1f)
            gravity = Gravity.CENTER
        }
        card.addView(
            subtitle,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 10.dp() }
        )

        // Countdown pill
        val pillBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999.dp().toFloat()
            setColor(Color.parseColor("#FF141619"))
            setStroke(1.dp(), Color.parseColor("#FF23262B"))
        }
        val pillContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = pillBg
            setPadding(28.dp(), 14.dp(), 28.dp(), 14.dp())
        }
        val countdown = TextView(this).apply {
            text = formatCountdown(remainingSeconds)
            setTextColor(Color.parseColor("#FFF4F4F1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 36f)
            fontFeatureSettings = "tnum"
            letterSpacing = -0.03f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        overlayCountdownView = countdown
        pillContainer.addView(countdown)

        val remainingCaption = TextView(this).apply {
            text = "remaining"
            setTextColor(Color.parseColor("#FF8A8D94"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            gravity = Gravity.CENTER
        }
        pillContainer.addView(
            remainingCaption,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 2.dp() }
        )

        card.addView(
            pillContainer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 28.dp() }
        )

        // Primary capsule button: Return to Ekagra
        val primaryBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999.dp().toFloat()
            setColor(Color.parseColor("#FF7CB99E"))
        }
        val primaryButton = TextView(this).apply {
            text = "Return to Ekagra"
            setTextColor(Color.parseColor("#FF0B1F17"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            background = primaryBg
            isClickable = true
            isFocusable = true
            setOnClickListener {
                lastBlockedPackage = null
                lastKnownForegroundPkg = null
                dismissOverlay()
                val intent = Intent(this@FocusMonitorService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                try {
                    startActivity(intent)
                } catch (_: Exception) {
                    // Ignore
                }
            }
        }
        card.addView(
            primaryButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                50.dp()
            ).apply { topMargin = 32.dp() }
        )

        // Secondary quiet button: Go home
        val homeButton = TextView(this).apply {
            text = "Go home"
            setTextColor(Color.parseColor("#FF8A8D94"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setOnClickListener {
                lastBlockedPackage = null
                lastKnownForegroundPkg = null
                dismissOverlay()
                val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                try {
                    startActivity(homeIntent)
                } catch (_: Exception) {
                    // Ignore
                }
            }
        }
        card.addView(
            homeButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                44.dp()
            ).apply { topMargin = 8.dp() }
        )

        val maxCardWidth = minOf(
            resources.displayMetrics.widthPixels - 48.dp(),
            360.dp()
        )
        scrim.addView(
            card,
            FrameLayout.LayoutParams(
                maxCardWidth,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

        return scrim
    }

    private fun launchFallbackOverlayActivity(pkg: String, appLabel: String) {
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
            // Avoid crashing the monitor service if activity launch is restricted
        }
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

    private fun formatCountdown(totalSeconds: Int): String {
        val safeSeconds = totalSeconds.coerceAtLeast(0)
        val minutes = safeSeconds / 60
        val seconds = safeSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    private class ThinShieldIconView(
        context: Context,
        strokeColor: Int
    ) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = strokeColor
            strokeWidth = 1.8f * context.resources.displayMetrics.density
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        private val path = Path()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val pad = paint.strokeWidth
            path.reset()
            path.moveTo(w * 0.5f, pad)
            path.lineTo(w - pad, h * 0.22f)
            path.lineTo(w - pad, h * 0.48f)
            path.cubicTo(
                w - pad, h * 0.72f,
                w * 0.74f, h * 0.88f,
                w * 0.5f, h - pad
            )
            path.cubicTo(
                w * 0.26f, h * 0.88f,
                pad, h * 0.72f,
                pad, h * 0.48f
            )
            path.lineTo(pad, h * 0.22f)
            path.close()
            canvas.drawPath(path, paint)
        }
    }

    companion object {
        private const val CHANNEL_ID = "ekagra_shield_channel"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 350L
        private const val LOOKBACK_WINDOW_MS = 60_000L
        private const val LAUNCHER_CACHE_MS = 30_000L
        private const val COUNTDOWN_TICK_MS = 1000L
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
