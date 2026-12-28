package com.expressiveisland.app.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.NotificationManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.expressiveisland.app.ExpressiveIslandApp
import com.expressiveisland.app.gestures.GestureActionExecutor
import com.expressiveisland.app.model.DisplayProfileConfig
import com.expressiveisland.app.model.ExpandedCardPosition
import com.expressiveisland.app.model.HorizontalAlignment
import com.expressiveisland.app.model.IslandSettings
import com.expressiveisland.app.ui.IslandPillView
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
import kotlin.math.abs

private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    private var created = false
    private var destroyed = false

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    fun start(active: Boolean) {
        if (destroyed || created) return
        created = true
        savedStateController.performRestore(Bundle())
        lifecycleRegistry.currentState = if (active) Lifecycle.State.RESUMED else Lifecycle.State.CREATED
    }

    fun setActive(active: Boolean) {
        if (!created || destroyed) return
        val target = if (active) Lifecycle.State.RESUMED else Lifecycle.State.CREATED
        if (lifecycleRegistry.currentState != target) {
            lifecycleRegistry.currentState = target
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        if (created) {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
        store.clear()
    }
}

private data class AppliedLayoutParams(
    val width: Int,
    val height: Int,
    val x: Int,
    val y: Int,
    val flags: Int,
    val windowType: Int,
    val gravity: Int
)

class IslandAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var keyguardManager: KeyguardManager? = null
    private var powerManager: PowerManager? = null
    private var batteryManager: BatteryManager? = null
    private var audioManager: AudioManager? = null
    private var notificationManager: NotificationManager? = null

    private var composeOverlay: ComposeView? = null
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var currentWindowType: Int = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
    private var lastAppliedLayout: AppliedLayoutParams? = null
    private var receiverRegistered = false

    // Observable Compose state driving IslandPillView directly
    private var uiSettings by mutableStateOf(IslandSettings())
    private var uiEvent by mutableStateOf<IslandEvent>(IslandEvent.Idle)
    private var uiIslandState by mutableStateOf(IslandState.IDLE)
    private var uiContentAlpha by mutableStateOf(1f)
    private var uiEffectAlpha by mutableStateOf(1f)
    private var uiProfile by mutableStateOf(DisplayProfileConfig(enabled = true))
    private var uiReplyFocused by mutableStateOf(false)
    private var uiActivityCount by mutableIntStateOf(0)
    private var uiActivityIndex by mutableIntStateOf(0)
    private var uiScreenOn by mutableStateOf(true)
    private var uiOverlayVisible by mutableStateOf(true)

    private var liveCalibration: LiveCalibrationOverride? = null
    private var masterOverride: Boolean? = null
    private var currentForegroundPackage: String? = null
    private var launcherPackages: Set<String> = emptySet()
    private var isDeviceLocked = false
    private var lastActivityElapsedMs = SystemClock.elapsedRealtime()
    private var lastBatteryPlugged = false
    private var lastRingerMode = AudioManager.RINGER_MODE_NORMAL
    private var lastDndFilter = NotificationManager.INTERRUPTION_FILTER_ALL
    private var lastMusicVolume = -1
    private var receiversWarmedUp = false

    private var burnInJob: Job? = null
    private var transientClearJob: Job? = null
    private var shrinkWindowJob: Job? = null

    private val systemEventsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isDeviceLocked = true
                    uiScreenOn = false
                    burnInJob?.cancel()
                    transientClearJob?.cancel()
                    setIslandStateInternal(IslandState.IDLE, immediateShrink = true)
                    updateOverlayVisibilityAndLayout()
                }
                Intent.ACTION_SCREEN_ON -> {
                    uiScreenOn = true
                    isDeviceLocked = keyguardManager?.isKeyguardLocked == true
                    lastActivityElapsedMs = SystemClock.elapsedRealtime()
                    updateOverlayVisibilityAndLayout()
                    startBurnInLoop()
                }
                Intent.ACTION_USER_PRESENT -> {
                    uiScreenOn = true
                    isDeviceLocked = false
                    lastActivityElapsedMs = SystemClock.elapsedRealtime()
                    updateOverlayVisibilityAndLayout()
                    startBurnInLoop()
                    emitTimedTransient(IslandEvent.Unlocked(), durationMs = 2_200L)
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    handleBatteryBroadcast(intent)
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    lastBatteryPlugged = true
                    val event = buildChargingEvent(readBatteryPercentFallback(), true, voltageMv = 0)
                    IslandEventBus.updateBattery(event.batteryPercent, true)
                    if (uiSettings.enabledIntegrations.contains("Charging")) {
                        lastActivityElapsedMs = SystemClock.elapsedRealtime()
                        emitTimedTransient(event, durationMs = 3_500L)
                    }
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    lastBatteryPlugged = false
                    IslandEventBus.updateBattery(readBatteryPercentFallback(), false)
                }
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    if (uiSettings.enabledIntegrations.contains("Bluetooth") &&
                        PermissionChecker.isNearbyDevicesGranted(this@IslandAccessibilityService)
                    ) {
                        val device = getBluetoothDeviceExtra(intent)
                        @SuppressLint("MissingPermission")
                        val name = runCatching { device?.name }.getOrNull().orEmpty().ifBlank { "Bluetooth device" }
                        val connected = intent.action == BluetoothDevice.ACTION_ACL_CONNECTED
                        val btBattery = if (connected) readBluetoothBatteryLevel(device) else null
                        lastActivityElapsedMs = SystemClock.elapsedRealtime()
                        emitTimedTransient(
                            IslandEvent.Bluetooth(deviceName = name, connected = connected, batteryPercent = btBattery),
                            durationMs = 3_200L
                        )
                    }
                }
                ACTION_BT_BATTERY_LEVEL_CHANGED -> {
                    if (uiSettings.enabledIntegrations.contains("Bluetooth") &&
                        PermissionChecker.isNearbyDevicesGranted(this@IslandAccessibilityService)
                    ) {
                        val device = getBluetoothDeviceExtra(intent)
                        val level = intent.getIntExtra(EXTRA_BT_BATTERY_LEVEL, -1)
                        if (device != null && level in 0..100) {
                            @SuppressLint("MissingPermission")
                            val name = runCatching { device.name }.getOrNull().orEmpty().ifBlank { "Bluetooth device" }
                            emitTimedTransient(
                                IslandEvent.Bluetooth(deviceName = name, connected = true, batteryPercent = level),
                                durationMs = 2_800L
                            )
                        }
                    }
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    if (!receiversWarmedUp) return
                    val mode = audioManager?.ringerMode ?: return
                    if (mode == lastRingerMode) return
                    lastRingerMode = mode
                    val (kind, label) = when (mode) {
                        AudioManager.RINGER_MODE_SILENT -> SystemFeedbackKind.SILENT to "Silent"
                        AudioManager.RINGER_MODE_VIBRATE -> SystemFeedbackKind.VIBRATE to "Vibrate"
                        else -> SystemFeedbackKind.RING to "Ring"
                    }
                    emitTimedTransient(IslandEvent.SystemFeedback(kind = kind, label = label), durationMs = 2_000L)
                }
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                    if (!receiversWarmedUp) return
                    val filter = notificationManager?.currentInterruptionFilter ?: return
                    if (filter == lastDndFilter) return
                    lastDndFilter = filter
                    val dndOn = filter != NotificationManager.INTERRUPTION_FILTER_ALL
                    emitTimedTransient(
                        IslandEvent.SystemFeedback(
                            kind = if (dndOn) SystemFeedbackKind.DND_ON else SystemFeedbackKind.DND_OFF,
                            label = if (dndOn) "DND On" else "DND Off"
                        ),
                        durationMs = 2_000L
                    )
                }
                ACTION_VOLUME_CHANGED -> {
                    if (!receiversWarmedUp) return
                    val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
                    if (streamType != AudioManager.STREAM_MUSIC) return
                    val am = audioManager ?: return
                    val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val curVol = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, am.getStreamVolume(AudioManager.STREAM_MUSIC))
                    if (curVol == lastMusicVolume) return
                    lastMusicVolume = curVol
                    val pct = ((curVol.toFloat() / maxVol.toFloat()) * 100f).toInt().coerceIn(0, 100)
                    emitTimedTransient(
                        IslandEvent.SystemFeedback(
                            kind = SystemFeedbackKind.VOLUME,
                            label = "Volume",
                            levelPercent = pct
                        ),
                        durationMs = 2_000L
                    )
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isConnected.value = true
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        batteryManager = getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        isDeviceLocked = keyguardManager?.isKeyguardLocked == true
        uiScreenOn = powerManager?.isInteractive != false
        lastRingerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        lastDndFilter = notificationManager?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
        lastMusicVolume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: -1
        launcherPackages = InstalledAppsLoader.getDefaultLauncherPackages(this)
        lastActivityElapsedMs = SystemClock.elapsedRealtime()

        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(ACTION_BT_BATTERY_LEVEL_CHANGED)
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
                addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
                addAction(ACTION_VOLUME_CHANGED)
            }
            val stickyBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(systemEventsReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(systemEventsReceiver, filter)
            }
            receiverRegistered = true
            if (stickyBattery != null) {
                val level = stickyBattery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = stickyBattery.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val pct = if (level >= 0) ((level * 100f) / scale).toInt() else 0
                lastBatteryPlugged = stickyBattery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                IslandEventBus.updateBattery(pct, lastBatteryPlugged)
            }
        }

        // Ignore initial sticky broadcasts for ringer/DND/volume feedback pills
        serviceScope.launch {
            delay(500L)
            receiversWarmedUp = true
        }

        ensureOverlayAttached()

        val repo = (application as ExpressiveIslandApp).preferencesRepository
        serviceScope.launch {
            repo.settingsFlow.collectLatest { settings ->
                uiSettings = settings
                if (masterOverride == settings.masterEnabled) {
                    IslandEventBus.clearMasterEnabledOverride()
                }
                uiProfile = resolveActiveProfile()
                updateOverlayVisibilityAndLayout()
            }
        }

        serviceScope.launch {
            IslandEventBus.liveCalibrationOverride.collectLatest { override ->
                liveCalibration = override
                uiProfile = resolveActiveProfile()
                updateOverlayVisibilityAndLayout()
            }
        }

        serviceScope.launch {
            IslandEventBus.masterEnabledOverride.collectLatest { override ->
                masterOverride = override
                if (override == false) {
                    uiReplyFocused = false
                    setIslandStateInternal(IslandState.IDLE, immediateShrink = true)
                }
                updateOverlayVisibilityAndLayout()
            }
        }

        serviceScope.launch {
            IslandEventBus.currentEvent.collectLatest { event ->
                val suppressed = shouldSuppressActivityInOwnApp(event)
                val renderEvent = if (suppressed) IslandEvent.Idle else event
                uiEvent = renderEvent

                if (renderEvent is IslandEvent.Idle) {
                    uiReplyFocused = false
                    setIslandStateInternal(IslandState.IDLE)
                } else {
                    lastActivityElapsedMs = SystemClock.elapsedRealtime()
                    if (uiIslandState == IslandState.IDLE && uiScreenOn) {
                        setIslandStateInternal(IslandState.COMPACT)
                    }
                    if (renderEvent is IslandEvent.Notification && uiIslandState != IslandState.EXPANDED) {
                        scheduleTransientClear(renderEvent, 4_200L)
                    }
                }
                updateOverlayVisibilityAndLayout()
            }
        }

        serviceScope.launch {
            IslandEventBus.activeActivityCount.collectLatest { uiActivityCount = it }
        }
        serviceScope.launch {
            IslandEventBus.activeActivityIndex.collectLatest { uiActivityIndex = it }
        }

        if (uiScreenOn) {
            startBurnInLoop()
        }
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
            if (uiIslandState == IslandState.EXPANDED && !uiReplyFocused && pkg != packageName) {
                setIslandStateInternal(if (uiEvent != IslandEvent.Idle) IslandState.COMPACT else IslandState.IDLE)
            }
        }

        // Auto-resume when returning Home after launching an App Compatibility shortcut
        if (uiSettings.islandPaused &&
            !uiSettings.pausedForShortcutPackage.isNullOrBlank() &&
            launcherPackages.contains(pkg)
        ) {
            val repo = (application as ExpressiveIslandApp).preferencesRepository
            serviceScope.launch {
                repo.setIslandPaused(paused = false, shortcutPackage = null)
                PauseNotificationManager.cancelPausedNotification(this@IslandAccessibilityService)
                requestTileRefresh(this@IslandAccessibilityService)
            }
        }

        updateOverlayVisibilityAndLayout()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        uiProfile = resolveActiveProfile()
        updateOverlayVisibilityAndLayout()
    }

    override fun onInterrupt() {
        // No continuous feedback to cancel
    }

    override fun onDestroy() {
        burnInJob?.cancel()
        transientClearJob?.cancel()
        shrinkWindowJob?.cancel()
        if (receiverRegistered) {
            runCatching { unregisterReceiver(systemEventsReceiver) }
            receiverRegistered = false
        }
        removeOverlay()
        IslandEventBus.setOverlayAttached(false)
        _isConnected.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleBatteryBroadcast(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale).toInt() else IslandEventBus.batteryPercent.value
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val justPluggedIn = plugged && !lastBatteryPlugged
        lastBatteryPlugged = plugged
        IslandEventBus.updateBattery(pct, plugged)

        if (justPluggedIn && uiSettings.enabledIntegrations.contains("Charging")) {
            lastActivityElapsedMs = SystemClock.elapsedRealtime()
            emitTimedTransient(buildChargingEvent(pct, true, voltageMv), durationMs = 3_500L)
        }
    }

    private fun buildChargingEvent(percent: Int, charging: Boolean, voltageMv: Int): IslandEvent.Charging {
        val bm = batteryManager
        var wattage: Float? = null
        if (charging && bm != null) {
            val rawCurrent = runCatching { bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) }.getOrDefault(0)
            val currentMa = if (abs(rawCurrent) > 10_000) abs(rawCurrent) / 1000f else abs(rawCurrent).toFloat()
            val effVoltageV = if (voltageMv > 0) voltageMv / 1000f else 4.2f
            val watts = (currentMa / 1000f) * effVoltageV
            if (watts in 1f..200f) {
                wattage = watts
            }
        }
        val etaMinutes = if (charging && bm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val ms = runCatching { bm.computeChargeTimeRemaining() }.getOrDefault(-1L)
            if (ms > 0L) (ms / 60_000L).toInt().coerceAtLeast(1) else null
        } else {
            null
        }
        val isFast = (wattage != null && wattage >= 15f) || voltageMv >= 5_500
        return IslandEvent.Charging(
            batteryPercent = percent.coerceIn(0, 100),
            isCharging = charging,
            wattageWatts = wattage,
            isFastCharge = isFast,
            timeRemainingMinutes = etaMinutes
        )
    }

    private fun readBluetoothBatteryLevel(device: BluetoothDevice?): Int? {
        if (device == null) return null
        return runCatching {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val level = method.invoke(device) as? Int ?: -1
            level.takeIf { it in 0..100 }
        }.getOrNull()
    }

    private fun emitTimedTransient(event: IslandEvent, durationMs: Long) {
        if (!uiScreenOn && event !is IslandEvent.Charging) return
        IslandEventBus.emitTransient(event)
        scheduleTransientClear(event, durationMs)
    }

    private fun scheduleTransientClear(event: IslandEvent, durationMs: Long) {
        transientClearJob?.cancel()
        transientClearJob = serviceScope.launch {
            delay(durationMs)
            if (uiIslandState != IslandState.EXPANDED && !uiReplyFocused) {
                IslandEventBus.clearTransientIfMatches(event)
            }
        }
    }

    private fun startBurnInLoop() {
        burnInJob?.cancel()
        if (!uiScreenOn) return
        burnInJob = serviceScope.launch {
            while (isActive && uiScreenOn) {
                val isIdle = uiEvent == IslandEvent.Idle && uiIslandState == IslandState.IDLE && liveCalibration == null
                if (isIdle) {
                    val idleMillis = (SystemClock.elapsedRealtime() - lastActivityElapsedMs).coerceAtLeast(0L)
                    val alpha = BurnInController.computeAlpha(
                        enabled = uiSettings.burnInEnabled,
                        level = uiSettings.burnInLevel,
                        idleMillis = idleMillis
                    )
                    if (uiContentAlpha != alpha.contentAlpha) uiContentAlpha = alpha.contentAlpha
                    if (uiEffectAlpha != alpha.effectAlpha) uiEffectAlpha = alpha.effectAlpha
                } else {
                    if (uiContentAlpha != 1f) uiContentAlpha = 1f
                    if (uiEffectAlpha != 1f) uiEffectAlpha = 1f
                }
                delay(1_000L)
            }
        }
    }

    private fun setIslandStateInternal(newState: IslandState, immediateShrink: Boolean = false) {
        if (newState == uiIslandState && !immediateShrink) return

        val wasExpanded = uiIslandState == IslandState.EXPANDED
        shrinkWindowJob?.cancel()

        if (newState == IslandState.EXPANDED) {
            uiIslandState = IslandState.EXPANDED
            updateOverlayLayout(forceExpandedBounds = true)
        } else {
            uiReplyFocused = false
            uiIslandState = newState
            if (immediateShrink) {
                updateOverlayLayout(forceExpandedBounds = false)
            } else if (wasExpanded) {
                // Resize window back to compact bounds ONLY after the collapse spring finishes
                shrinkWindowJob = serviceScope.launch {
                    delay(COLLAPSE_RESIZE_DELAY_MS)
                    if (uiIslandState != IslandState.EXPANDED) {
                        updateOverlayLayout(forceExpandedBounds = false)
                    }
                }
            }
        }
    }

    private fun ensureOverlayAttached() {
        if (composeOverlay != null) return
        val wm = windowManager ?: return

        val lifecycleOwner = OverlayLifecycleOwner()
        lifecycleOwner.start(active = uiScreenOn)

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setContent {
                val settings = uiSettings
                val profile = uiProfile
                val idleWidth = (settings.capsuleWidthDp + profile.capsuleWidthDeltaDp).coerceIn(36, 180)
                val idleHeight = (30 + profile.capsuleHeightDeltaDp).coerceIn(22, 48)
                val isExp = uiIslandState == IslandState.EXPANDED

                // Strictly centered at top; generous transparent bottom padding keeps bounce overshoot unclipped
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = OVERLAY_TOP_PADDING_DP.dp,
                            bottom = if (isExp) OVERLAY_EXPANDED_BOTTOM_PADDING_DP.dp else OVERLAY_COMPACT_BOTTOM_PADDING_DP.dp
                        ),
                    contentAlignment = Alignment.TopCenter
                ) {
                    IslandPillView(
                        islandState = uiIslandState,
                        event = uiEvent,
                        idleWidthDp = idleWidth,
                        idleHeightDp = idleHeight,
                        expandedCornerRadiusDp = settings.expandedCardCornerRadiusDp,
                        bounceIntensity = settings.bounceIntensity,
                        outlineEnabled = settings.outlineEnabled,
                        outlineThicknessDp = settings.outlineThicknessDp,
                        outlineColorHex = settings.outlineColorHex,
                        animatedHighlight = settings.animatedHighlight,
                        highlightColorHex = settings.highlightColorHex,
                        contentAlpha = uiContentAlpha,
                        effectAlpha = uiEffectAlpha,
                        activeActivityCount = uiActivityCount,
                        activeActivityIndex = uiActivityIndex,
                        singleTapAction = settings.singleTapAction,
                        doubleTapAction = settings.doubleTapAction,
                        longPressAction = settings.longPressAction,
                        swipeUpToDismiss = settings.swipeUpToDismiss,
                        swipeHorizontalSwitch = settings.swipeHorizontalSwitch,
                        hapticFeedbackEnabled = settings.hapticFeedbackEnabled,
                        isScreenOn = uiScreenOn,
                        isOverlayVisible = uiOverlayVisible,
                        onExecuteAction = { action ->
                            GestureActionExecutor.execute(
                                action = action,
                                context = this@IslandAccessibilityService,
                                accessibilityService = this@IslandAccessibilityService,
                                activeEvent = uiEvent,
                                onToggleExpandCollapse = {
                                    if (uiEvent != IslandEvent.Idle) {
                                        val next = if (uiIslandState == IslandState.EXPANDED) {
                                            IslandState.COMPACT
                                        } else {
                                            transientClearJob?.cancel()
                                            IslandState.EXPANDED
                                        }
                                        setIslandStateInternal(next)
                                    }
                                }
                            )
                        },
                        onStateChange = { target ->
                            if (target == IslandState.EXPANDED) {
                                transientClearJob?.cancel()
                            }
                            setIslandStateInternal(target)
                        },
                        onCycleActivity = { delta ->
                            IslandEventBus.cycleActivity(delta)
                        },
                        onReplyFocusChange = { focused ->
                            if (uiReplyFocused != focused) {
                                uiReplyFocused = focused
                                updateOverlayLayout(forceExpandedBounds = uiIslandState == IslandState.EXPANDED)
                            }
                        },
                        onMediaPlayPause = { IslandEventBus.toggleMediaPlayPause() },
                        onMediaNext = { IslandEventBus.skipToNext() },
                        onMediaPrevious = { IslandEventBus.skipToPrevious() },
                        onMediaSeekTo = { IslandEventBus.seekTo(it) },
                        onOpenEventApp = { ev ->
                            openEventApp(ev)
                            setIslandStateInternal(if (uiEvent != IslandEvent.Idle) IslandState.COMPACT else IslandState.IDLE)
                        },
                        onDismissEvent = { ev ->
                            dismissEvent(ev)
                            setIslandStateInternal(IslandState.IDLE)
                        }
                    )
                }
            }
        }

        overlayLifecycleOwner = lifecycleOwner
        composeOverlay = view

        val primaryParams = buildLayoutParams(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, expandedBounds = false)
        val attachedPrimary = runCatching {
            wm.addView(view, primaryParams)
            currentWindowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            lastAppliedLayout = primaryParams.toAppliedSnapshot()
        }.isSuccess

        if (!attachedPrimary && Settings.canDrawOverlays(this)) {
            val fallbackType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val fallbackParams = buildLayoutParams(fallbackType, expandedBounds = false)
            val attachedFallback = runCatching {
                wm.addView(view, fallbackParams)
                currentWindowType = fallbackType
                lastAppliedLayout = fallbackParams.toAppliedSnapshot()
            }.isSuccess
            IslandEventBus.setOverlayAttached(attachedFallback)
        } else {
            IslandEventBus.setOverlayAttached(attachedPrimary)
        }
    }

    private fun openEventApp(event: IslandEvent) {
        when (event) {
            is IslandEvent.MediaPlayback -> IslandEventBus.openActiveMediaApp()
            is IslandEvent.Notification -> runCatching { event.contentIntent?.send() }
            is IslandEvent.OngoingTimer -> runCatching { event.contentIntent?.send() }
            is IslandEvent.Download -> runCatching { event.contentIntent?.send() }
            is IslandEvent.Call -> runCatching { event.contentIntent?.send() }
            is IslandEvent.ScreenRecording -> runCatching { event.contentIntent?.send() }
            is IslandEvent.Hotspot -> {
                val sent = event.contentIntent?.let { runCatching { it.send() }.isSuccess } ?: false
                if (!sent) {
                    runCatching {
                        startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
            is IslandEvent.Navigation -> runCatching { event.contentIntent?.send() }
            else -> Unit
        }
    }

    private fun dismissEvent(event: IslandEvent) {
        when (event) {
            is IslandEvent.Notification -> IslandEventBus.dismissNotificationByKey(event.key)
            is IslandEvent.OngoingTimer -> IslandEventBus.dismissNotificationByKey(event.key)
            is IslandEvent.Download -> IslandEventBus.dismissNotificationByKey(event.key)
            is IslandEvent.Call -> IslandEventBus.dismissNotificationByKey(event.key)
            is IslandEvent.ScreenRecording -> IslandEventBus.dismissNotificationByKey(event.key)
            is IslandEvent.Navigation -> IslandEventBus.dismissNotificationByKey(event.key)
            else -> IslandEventBus.clearTransientIfMatches(event)
        }
    }

    private fun removeOverlay() {
        val view = composeOverlay
        if (view != null) {
            runCatching { windowManager?.removeViewImmediate(view) }
        }
        overlayLifecycleOwner?.destroy()
        overlayLifecycleOwner = null
        composeOverlay = null
        lastAppliedLayout = null
    }

    private fun resolveActiveProfile(): DisplayProfileConfig {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val live = liveCalibration
        if (live != null && live.isLandscape == isLandscape) return live.config
        return if (isLandscape && uiSettings.landscapeConfig.enabled) {
            uiSettings.landscapeConfig
        } else {
            uiSettings.portraitConfig
        }
    }

    private fun updateOverlayLayout(forceExpandedBounds: Boolean = uiIslandState == IslandState.EXPANDED) {
        val view = composeOverlay ?: return
        val wm = windowManager ?: return
        val params = buildLayoutParams(currentWindowType, forceExpandedBounds)
        val snapshot = params.toAppliedSnapshot()
        // Eliminate redundant IPC calls when dimensions, offsets, gravity, and flags are unchanged
        if (snapshot == lastAppliedLayout) return
        val updated = runCatching { wm.updateViewLayout(view, params) }.isSuccess
        if (updated) {
            lastAppliedLayout = snapshot
        }
    }

    private fun buildLayoutParams(windowType: Int, expandedBounds: Boolean): WindowManager.LayoutParams {
        val profile = resolveActiveProfile()
        val displayWidthPx = resources.displayMetrics.widthPixels

        val alignment = HorizontalAlignment.fromName(profile.horizontalAlignment)
        val horizontalOffsetPx = dp(profile.horizontalOffsetDp.toFloat())
        val verticalOffsetPx = dp(profile.verticalOffsetDp.toFloat())
        val topPaddingPx = dp(OVERLAY_TOP_PADDING_DP.toFloat())

        val windowWidthPx: Int
        val windowHeightPx: Int
        val xPx: Int
        val yPx: Int

        if (expandedBounds) {
            // Single resize to full width + WRAP_CONTENT height at expand start so bounce overshoot never clips
            windowWidthPx = WindowManager.LayoutParams.MATCH_PARENT
            windowHeightPx = WindowManager.LayoutParams.WRAP_CONTENT
            xPx = 0
            val cardPos = ExpandedCardPosition.fromName(profile.expandedCardPosition)
            yPx = if (cardPos == ExpandedCardPosition.BELOW_STATUS_BAR) {
                getStatusBarHeightPx() + dp(8f) - topPaddingPx
            } else {
                verticalOffsetPx - topPaddingPx
            }
        } else {
            // Tight window covering idle/compact pills (compact max 260dp + horizontal overshoot margin)
            val baseWidthDp = (uiSettings.capsuleWidthDp + profile.capsuleWidthDeltaDp).coerceIn(36, 180)
            val baseHeightDp = (30 + profile.capsuleHeightDeltaDp).coerceIn(22, 48)
            windowWidthPx = dp(maxOf(baseWidthDp + 48, 284).toFloat()).coerceAtMost(displayWidthPx)
            windowHeightPx = dp((maxOf(baseHeightDp, 36) + OVERLAY_TOP_PADDING_DP + OVERLAY_COMPACT_BOTTOM_PADDING_DP).toFloat())
            val alignOffset = when (alignment) {
                HorizontalAlignment.LEFT -> -((displayWidthPx - windowWidthPx) / 2) + dp(8f)
                HorizontalAlignment.CENTRE -> 0
                HorizontalAlignment.RIGHT -> ((displayWidthPx - windowWidthPx) / 2) - dp(8f)
            }
            xPx = alignOffset + horizontalOffsetPx
            yPx = verticalOffsetPx - topPaddingPx
        }

        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        val flags = if (uiReplyFocused && expandedBounds) {
            baseFlags
        } else {
            baseFlags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }

        return WindowManager.LayoutParams(
            windowWidthPx,
            windowHeightPx,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = xPx
            y = yPx
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        }
    }

    private fun WindowManager.LayoutParams.toAppliedSnapshot(): AppliedLayoutParams =
        AppliedLayoutParams(
            width = width,
            height = height,
            x = x,
            y = y,
            flags = flags,
            windowType = type,
            gravity = gravity
        )

    private fun updateOverlayVisibilityAndLayout() {
        val view = composeOverlay ?: return
        val settings = uiSettings
        val pkg = currentForegroundPackage
        val effectiveMaster = masterOverride ?: settings.masterEnabled
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val profile = resolveActiveProfile()
        val isCalibrating = liveCalibration != null

        val orientationDisabled = isLandscape && !profile.enabled && !isCalibrating
        val hiddenBySelectedApp = !isCalibrating && pkg != null && settings.hiddenPackages.contains(pkg)
        val hiddenByStreaming = !isCalibrating && settings.hideInStreamingApps &&
            pkg != null && STREAMING_PACKAGES.contains(pkg)
        val hiddenByLockScreen = isDeviceLocked && !settings.showOnLockScreen

        val hasActiveEvent = uiEvent != IslandEvent.Idle && !shouldSuppressActivityInOwnApp(uiEvent)
        val shouldShow = uiScreenOn &&
            effectiveMaster &&
            !settings.islandPaused &&
            (isCalibrating || settings.alwaysOnCapsule || hasActiveEvent) &&
            !orientationDisabled &&
            !hiddenBySelectedApp &&
            !hiddenByStreaming &&
            !hiddenByLockScreen

        val targetVisibility = if (shouldShow) View.VISIBLE else View.GONE
        if (view.visibility != targetVisibility) {
            view.visibility = targetVisibility
        }
        if (uiOverlayVisible != shouldShow) {
            uiOverlayVisible = shouldShow
        }
        overlayLifecycleOwner?.setActive(shouldShow)

        if (shouldShow) {
            // Keep expanded bounds alive until collapse shrink timer finishes
            val keepExpandedBounds = uiIslandState == IslandState.EXPANDED || shrinkWindowJob?.isActive == true
            updateOverlayLayout(forceExpandedBounds = keepExpandedBounds)
        }
    }

    private fun shouldSuppressActivityInOwnApp(event: IslandEvent): Boolean {
        if (!uiSettings.hideActivityInOwnApp) return false
        val fg = currentForegroundPackage ?: return false
        return when (event) {
            is IslandEvent.MediaPlayback -> event.packageName == fg
            is IslandEvent.Notification -> event.packageName == fg
            else -> false
        }
    }

    private fun getStatusBarHeightPx(): Int {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dp(28f)
    }

    private fun readBatteryPercentFallback(): Int {
        val pct = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        return if (pct in 0..100) pct else IslandEventBus.batteryPercent.value
    }

    private fun getBluetoothDeviceExtra(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val OVERLAY_TOP_PADDING_DP = 6
        private const val OVERLAY_COMPACT_BOTTOM_PADDING_DP = 18
        private const val OVERLAY_EXPANDED_BOTTOM_PADDING_DP = 32
        private const val COLLAPSE_RESIZE_DELAY_MS = 520L

        private const val ACTION_BT_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BT_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"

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
