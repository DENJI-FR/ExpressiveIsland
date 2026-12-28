package com.expressiveisland.app.gestures

import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import com.expressiveisland.app.service.IslandEvent
import com.expressiveisland.app.service.IslandEventBus
import com.expressiveisland.app.util.PermissionChecker

enum class GestureAction(
    val displayName: String,
    val description: String
) {
    EXPAND_COLLAPSE(
        displayName = "Expand / Collapse",
        description = "Toggle between the compact pill and expanded card."
    ),
    OPEN_SOURCE_APP(
        displayName = "Open active app",
        description = "Launch the app behind the current activity."
    ),
    PLAY_PAUSE_MEDIA(
        displayName = "Play / Pause media",
        description = "Toggle playback on the active media session."
    ),
    NEXT_TRACK(
        displayName = "Next track",
        description = "Skip forward to the next track."
    ),
    TOGGLE_FLASHLIGHT(
        displayName = "Toggle flashlight",
        description = "Turn the rear camera torch on or off."
    ),
    TAKE_SCREENSHOT(
        displayName = "Take screenshot",
        description = "Capture the screen via Accessibility."
    ),
    LOCK_SCREEN(
        displayName = "Lock screen",
        description = "Lock the device immediately."
    ),
    OPEN_NOTIFICATIONS(
        displayName = "Open notifications",
        description = "Pull down the notification shade."
    ),
    TOGGLE_DND(
        displayName = "Toggle Do Not Disturb",
        description = "Switch Silent / DND mode (requires DND access)."
    ),
    NONE(
        displayName = "None",
        description = "Disable this gesture."
    );

    companion object {
        fun fromName(name: String?, default: GestureAction): GestureAction =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default
    }
}

object GestureActionExecutor {
    @Volatile
    private var torchEnabled: Boolean = false

    fun execute(
        action: GestureAction,
        context: Context,
        accessibilityService: AccessibilityService?,
        activeEvent: IslandEvent,
        onToggleExpandCollapse: () -> Unit
    ) {
        when (action) {
            GestureAction.EXPAND_COLLAPSE -> {
                onToggleExpandCollapse()
            }

            GestureAction.OPEN_SOURCE_APP -> {
                openSourceApp(context, activeEvent)
            }

            GestureAction.PLAY_PAUSE_MEDIA -> {
                IslandEventBus.toggleMediaPlayPause()
            }

            GestureAction.NEXT_TRACK -> {
                IslandEventBus.skipToNext()
            }

            GestureAction.TOGGLE_FLASHLIGHT -> {
                toggleFlashlight(context)
            }

            GestureAction.TAKE_SCREENSHOT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val ok = accessibilityService?.performGlobalAction(
                        AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
                    ) == true
                    if (!ok) {
                        Toast.makeText(context, "Enable Accessibility to take screenshots.", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Screenshots require Android 9+.", Toast.LENGTH_SHORT).show()
                }
            }

            GestureAction.LOCK_SCREEN -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val ok = accessibilityService?.performGlobalAction(
                        AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
                    ) == true
                    if (!ok) {
                        Toast.makeText(context, "Enable Accessibility to lock the screen.", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Lock screen requires Android 9+.", Toast.LENGTH_SHORT).show()
                }
            }

            GestureAction.OPEN_NOTIFICATIONS -> {
                val ok = accessibilityService?.performGlobalAction(
                    AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
                ) == true
                if (!ok) {
                    Toast.makeText(context, "Enable Accessibility to open notifications.", Toast.LENGTH_SHORT).show()
                }
            }

            GestureAction.TOGGLE_DND -> {
                toggleDnd(context)
            }

            GestureAction.NONE -> Unit
        }
    }

    fun openSourceApp(context: Context, event: IslandEvent) {
        when (event) {
            is IslandEvent.MediaPlayback -> {
                val sent = runCatching { IslandEventBus.openActiveMediaApp() }.isSuccess
                if (!sent) launchPackage(context, event.packageName)
            }
            is IslandEvent.Notification -> {
                val sent = event.contentIntent?.let { pi -> runCatching { pi.send() }.isSuccess } ?: false
                if (!sent) launchPackage(context, event.packageName)
            }
            is IslandEvent.OngoingTimer -> {
                val sent = event.contentIntent?.let { pi -> runCatching { pi.send() }.isSuccess } ?: false
                if (!sent) launchPackage(context, event.packageName)
            }
            is IslandEvent.Download -> {
                val sent = event.contentIntent?.let { pi -> runCatching { pi.send() }.isSuccess } ?: false
                if (!sent) launchPackage(context, event.packageName)
            }
            is IslandEvent.Call -> {
                val sent = event.contentIntent?.let { pi -> runCatching { pi.send() }.isSuccess } ?: false
                if (!sent) launchPackage(context, event.packageName)
            }
            else -> {
                // Fall back to opening the Expressive Island app itself if no active source app
                launchPackage(context, context.packageName)
            }
        }
    }

    private fun launchPackage(context: Context, packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun toggleFlashlight(context: Context) {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        runCatching {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }

            if (cameraId == null) {
                Toast.makeText(context, "No flashlight available on this device.", Toast.LENGTH_SHORT).show()
                return
            }
            val next = !torchEnabled
            cameraManager.setTorchMode(cameraId, next)
            torchEnabled = next
        }.onFailure {
            Toast.makeText(context, "Unable to toggle flashlight.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleDnd(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!nm.isNotificationPolicyAccessGranted) {
            Toast.makeText(context, "Grant Do Not Disturb access first.", Toast.LENGTH_SHORT).show()
            PermissionChecker.openDndAccessSettings(context)
            return
        }
        runCatching {
            val nextFilter = if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            nm.setInterruptionFilter(nextFilter)
        }
    }

    enum class HapticKind {
        CLICK,
        DOUBLE_CLICK,
        LONG_PRESS
    }

    fun triggerHaptic(context: Context, isLongPress: Boolean = false) {
        triggerHaptic(context, if (isLongPress) HapticKind.LONG_PRESS else HapticKind.CLICK)
    }

    fun triggerHaptic(context: Context, kind: HapticKind) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (!vibrator.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effectId = when (kind) {
                    HapticKind.CLICK -> VibrationEffect.EFFECT_CLICK
                    HapticKind.DOUBLE_CLICK -> VibrationEffect.EFFECT_DOUBLE_CLICK
                    HapticKind.LONG_PRESS -> VibrationEffect.EFFECT_HEAVY_CLICK
                }
                vibrator.vibrate(VibrationEffect.createPredefined(effectId))
            } else {
                when (kind) {
                    HapticKind.CLICK -> vibrator.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                    HapticKind.DOUBLE_CLICK -> vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 18L, 55L, 18L), -1))
                    HapticKind.LONG_PRESS -> vibrator.vibrate(VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        }
    }

    fun syncTorchState(on: Boolean) {
        torchEnabled = on
    }
}
