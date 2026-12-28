package com.expressiveisland.app.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.SystemClock
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.expressiveisland.app.ExpressiveIslandApp
import com.expressiveisland.app.model.HorizontalAlignment
import com.expressiveisland.app.model.IslandSettings
import com.expressiveisland.app.util.BurnInController
import com.expressiveisland.app.util.InstalledAppsLoader
import com.expressiveisland.app.util.PauseNotificationManager
import com.expressiveisland.app.util.PermissionChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class IslandAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var keyguardManager: KeyguardManager? = null
    private var overlayView: IslandOverlayCapsuleView? = null

    private var currentSettings = IslandSettings()
    private var currentForegroundPackage: String? = null
    private var launcherPackages: Set<String> = emptySet()
    private var isDeviceLocked = false
    private var lastActivityElapsedMs = SystemClock.elapsedRealtime()
    private var burnInJob: Job? = null
    private var transientModeJob: Job? = null

    private val systemEventsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isDeviceLocked = true
                    updateOverlayVisibilityAndStyle()
                }
                Intent.ACTION_SCREEN_ON -> {
                    isDeviceLocked = keyguardManager?.isKeyguardLocked == true
                    lastActivityElapsedMs = SystemClock.elapsedRealtime()
                    updateOverlayVisibilityAndStyle()
                }
                Intent.ACTION_USER_PRESENT -> {
                    isDeviceLocked = false
                    lastActivityElapsedMs = SystemClock.elapsedRealtime()
                    updateOverlayVisibilityAndStyle()
                    triggerTransientMode(OverlayCapsuleMode.UNLOCKED, durationMs = 2_100L)
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    if (currentSettings.enabledIntegrations.contains("Charging")) {
                        lastActivityElapsedMs = SystemClock.elapsedRealtime()
                        triggerTransientMode(OverlayCapsuleMode.CHARGING, durationMs = 2_600L)
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    if (currentSettings.enabledIntegrations.contains("Bluetooth") &&
                        PermissionChecker.isNearbyDevicesGranted(this@IslandAccessibilityService)
                    ) {
                        lastActivityElapsedMs = SystemClock.elapsedRealtime()
                        triggerTransientMode(OverlayCapsuleMode.BLUETOOTH, durationMs = 2_400L)
                    }
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isConnected.value = true
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        isDeviceLocked = keyguardManager?.isKeyguardLocked == true
        launcherPackages = InstalledAppsLoader.getDefaultLauncherPackages(this)
        lastActivityElapsedMs = SystemClock.elapsedRealtime()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(systemEventsReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(systemEventsReceiver, filter)
        }

        ensureOverlayAttached()

        val repo = (application as ExpressiveIslandApp).preferencesRepository
        serviceScope.launch {
            repo.settingsFlow.collectLatest { settings ->
                currentSettings = settings
                updateOverlayLayout()
                updateOverlayVisibilityAndStyle()
            }
        }

        serviceScope.launch {
            IslandNotificationListenerService.latestActivity.collectLatest { activity ->
                val pkg = currentForegroundPackage
                if (activity != null) {
                    val suppressOwn = currentSettings.hideActivityInOwnApp && activity.packageName == pkg
                    if (!suppressOwn) {
                        lastActivityElapsedMs = SystemClock.elapsedRealtime()
                        triggerTransientMode(OverlayCapsuleMode.NOTIFICATION, durationMs = 3_200L)
                    }
                }
                updateOverlayVisibilityAndStyle()
            }
        }

        startBurnInLoop()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        if (pkg == "android" || pkg == "com.android.systemui") return

        val changed = pkg != currentForegroundPackage
        currentForegroundPackage = pkg
        if (changed) {
            lastActivityElapsedMs = SystemClock.elapsedRealtime()
        }

        // Auto-resume when returning Home after launching an App Compatibility shortcut
        if (currentSettings.islandPaused &&
            !currentSettings.pausedForShortcutPackage.isNullOrBlank() &&
            launcherPackages.contains(pkg)
        ) {
            val repo = (application as ExpressiveIslandApp).preferencesRepository
            serviceScope.launch {
                repo.setIslandPaused(paused = false, shortcutPackage = null)
                PauseNotificationManager.cancelPausedNotification(this@IslandAccessibilityService)
                requestTileRefresh(this@IslandAccessibilityService)
            }
        }

        updateOverlayVisibilityAndStyle()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateOverlayLayout()
        updateOverlayVisibilityAndStyle()
    }

    override fun onInterrupt() {
        // No continuous feedback to cancel
    }

    override fun onDestroy() {
        burnInJob?.cancel()
        transientModeJob?.cancel()
        runCatching { unregisterReceiver(systemEventsReceiver) }
        removeOverlay()
        _isConnected.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun triggerTransientMode(mode: OverlayCapsuleMode, durationMs: Long) {
        val view = overlayView ?: return
        if (view.visibility != View.VISIBLE) return
        transientModeJob?.cancel()
        view.setMode(mode)
        transientModeJob = serviceScope.launch {
            delay(durationMs)
            overlayView?.setMode(OverlayCapsuleMode.IDLE)
        }
    }

    private fun startBurnInLoop() {
        burnInJob?.cancel()
        burnInJob = serviceScope.launch {
            while (isActive) {
                if (overlayView?.visibility == View.VISIBLE) {
                    applyBurnInAlpha()
                }
                delay(1_000L)
            }
        }
    }

    private fun ensureOverlayAttached() {
        if (overlayView != null) return
        val wm = windowManager ?: return
        val capsule = IslandOverlayCapsuleView(this)
        overlayView = capsule
        runCatching {
            wm.addView(capsule, buildLayoutParams())
        }
    }

    private fun removeOverlay() {
        val view = overlayView ?: return
        runCatching { windowManager?.removeViewImmediate(view) }
        overlayView = null
    }

    private fun updateOverlayLayout() {
        val view = overlayView ?: return
        val wm = windowManager ?: return
        runCatching {
            wm.updateViewLayout(view, buildLayoutParams())
        }
    }

    private fun buildLayoutParams(): WindowManager.LayoutParams {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val profile = if (isLandscape && currentSettings.landscapeConfig.enabled) {
            currentSettings.landscapeConfig
        } else {
            currentSettings.portraitConfig
        }

        // Allocate wider canvas window so Pixel spring morphs & overshoot never clip!
        val baseWidthDp = (currentSettings.capsuleWidthDp + profile.capsuleWidthDeltaDp).coerceIn(64, 190)
        val baseHeightDp = (34 + profile.capsuleHeightDeltaDp).coerceIn(22, 54)
        val windowWidthDp = (baseWidthDp + 96).coerceAtLeast(220)
        val windowHeightDp = (baseHeightDp + 24).coerceAtLeast(62)

        val gravityHorizontal = when (HorizontalAlignment.fromName(profile.horizontalAlignment)) {
            HorizontalAlignment.LEFT -> Gravity.START
            HorizontalAlignment.CENTRE -> Gravity.CENTER_HORIZONTAL
            HorizontalAlignment.RIGHT -> Gravity.END
        }

        return WindowManager.LayoutParams(
            dp(windowWidthDp.toFloat()),
            dp(windowHeightDp.toFloat()),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or gravityHorizontal
            x = dp(profile.horizontalOffsetDp.toFloat())
            y = dp((4 + profile.verticalOffsetDp).coerceAtLeast(0).toFloat())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun updateOverlayVisibilityAndStyle() {
        val view = overlayView ?: return
        val settings = currentSettings
        val pkg = currentForegroundPackage

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val profile = if (isLandscape && settings.landscapeConfig.enabled) {
            settings.landscapeConfig
        } else {
            settings.portraitConfig
        }
        val orientationDisabled = isLandscape && !settings.landscapeConfig.enabled
        val hiddenBySelectedApp = pkg != null && settings.hiddenPackages.contains(pkg)
        val hiddenByStreaming = settings.hideInStreamingApps && pkg != null && STREAMING_PACKAGES.contains(pkg)
        val hiddenByLockScreen = isDeviceLocked && !settings.showOnLockScreen

        val shouldShow = settings.masterEnabled &&
            !settings.islandPaused &&
            settings.alwaysOnCapsule &&
            !orientationDisabled &&
            !hiddenBySelectedApp &&
            !hiddenByStreaming &&
            !hiddenByLockScreen

        view.visibility = if (shouldShow) View.VISIBLE else View.GONE
        if (!shouldShow) return

        val strokeHex = if (settings.animatedHighlight) {
            settings.highlightColorHex
        } else {
            settings.outlineColorHex
        }
        view.configure(
            baseWidthDp = (settings.capsuleWidthDp + profile.capsuleWidthDeltaDp).coerceIn(64, 190),
            baseHeightDp = (34 + profile.capsuleHeightDeltaDp).coerceIn(22, 54),
            strokeEnabled = settings.outlineEnabled,
            animatedHighlight = settings.animatedHighlight,
            strokeThicknessDp = settings.outlineThicknessDp,
            strokeColorHex = strokeHex
        )
        applyBurnInAlpha()
    }

    private fun applyBurnInAlpha() {
        val settings = currentSettings
        val view = overlayView ?: return
        val isActiveAnimation = view.getCurrentMode() != OverlayCapsuleMode.IDLE
        if (isActiveAnimation) {
            view.setBurnInAlpha(1f, 1f)
            return
        }
        val idleMillis = (SystemClock.elapsedRealtime() - lastActivityElapsedMs).coerceAtLeast(0L)
        val burnInAlpha = BurnInController.computeAlpha(
            enabled = settings.burnInEnabled,
            level = settings.burnInLevel,
            idleMillis = idleMillis
        )
        view.setBurnInAlpha(burnInAlpha.contentAlpha, burnInAlpha.effectAlpha)
    }

    private fun dp(value: Float): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val STREAMING_PACKAGES = setOf(
            "com.google.android.youtube",
            "com.netflix.mediaclient",
            "com.amazon.avod.thirdpartyclient",
            "in.startv.hotstar",
            "com.disney.disneyplus",
            "com.jio.media.ondemand",
            "com.vimeo.android.videoapp",
            "tv.twitch.android.app"
        )

        fun requestTileRefresh(context: Context) {
            runCatching {
                TileService.requestListeningState(
                    context,
                    ComponentName(context, IslandTileService::class.java)
                )
            }
        }
    }
}
