package com.expressiveisland.app.model

import androidx.compose.ui.graphics.ImageBitmap
import com.expressiveisland.app.gestures.GestureAction
import kotlinx.serialization.Serializable

enum class BurnInLevel(
    val displayName: String,
    val description: String,
    val idleDelayMs: Long,
    val targetContentAlpha: Float,
    val targetEffectAlpha: Float,
    val fadeDurationMs: Int
) {
    SUBTLE(
        displayName = "Subtle",
        description = "Minimal dimming of persistent content.",
        idleDelayMs = 45_000L,
        targetContentAlpha = 0.80f,
        targetEffectAlpha = 0.85f,
        fadeDurationMs = 6_000
    ),
    BALANCED(
        displayName = "Balanced",
        description = "Gradual dimming of content and decorative effects.",
        idleDelayMs = 25_000L,
        targetContentAlpha = 0.56f,
        targetEffectAlpha = 0.40f,
        fadeDurationMs = 5_000
    ),
    ENHANCED(
        displayName = "Enhanced",
        description = "Earlier and more noticeable dimming.",
        idleDelayMs = 12_000L,
        targetContentAlpha = 0.34f,
        targetEffectAlpha = 0.18f,
        fadeDurationMs = 4_000
    );

    companion object {
        fun fromName(name: String?): BurnInLevel =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ENHANCED
    }
}

enum class AppThemeMode(val displayName: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light");

    companion object {
        fun fromName(name: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SYSTEM
    }
}

enum class HorizontalAlignment(val displayName: String) {
    LEFT("Left"),
    CENTRE("Centre"),
    RIGHT("Right");

    companion object {
        fun fromName(name: String?): HorizontalAlignment =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CENTRE
    }
}

enum class ExpandedCardPosition(val displayName: String) {
    BELOW_STATUS_BAR("Below status bar"),
    OVERLAP_CUTOUT("Overlap camera cut-out");

    companion object {
        fun fromName(name: String?): ExpandedCardPosition =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: BELOW_STATUS_BAR
    }
}

enum class BounceIntensity(
    val displayName: String,
    val openDampingRatio: Float,
    val closeDampingRatio: Float,
    val contentDampingRatio: Float,
    val description: String
) {
    SUBTLE(
        displayName = "Subtle",
        openDampingRatio = 0.80f,
        closeDampingRatio = 0.85f,
        contentDampingRatio = 0.78f,
        description = "Gentle, restrained motion with minimal overshoot."
    ),
    SNAPPY(
        displayName = "Snappy",
        openDampingRatio = 0.64f,
        closeDampingRatio = 0.74f,
        contentDampingRatio = 0.66f,
        description = "Crisp elastic bounce inspired by Pixel springs."
    ),
    EXTRA_BOUNCY(
        displayName = "Extra Bouncy",
        openDampingRatio = 0.52f,
        closeDampingRatio = 0.65f,
        contentDampingRatio = 0.55f,
        description = "Lively oversized overshoot with tight recoil."
    );

    companion object {
        fun fromName(name: String?): BounceIntensity =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: EXTRA_BOUNCY
    }
}

@Serializable
data class DisplayProfileConfig(
    val enabled: Boolean = true,
    val horizontalAlignment: String = HorizontalAlignment.CENTRE.name,
    val horizontalOffsetDp: Int = 0,
    val verticalOffsetDp: Int = 0,
    val capsuleWidthDeltaDp: Int = 0,
    val capsuleHeightDeltaDp: Int = 0,
    val expandedCardPosition: String = ExpandedCardPosition.BELOW_STATUS_BAR.name
)

data class IslandSettings(
    val masterEnabled: Boolean = true,
    val islandPaused: Boolean = false,
    val pausedForShortcutPackage: String? = null,
    val appTheme: AppThemeMode = AppThemeMode.SYSTEM,
    val pureBlack: Boolean = true,
    val burnInEnabled: Boolean = true,
    val burnInLevel: BurnInLevel = BurnInLevel.ENHANCED,
    val hiddenPackages: Set<String> = emptySet(),
    val hideActivityInOwnApp: Boolean = true,
    val hideInStreamingApps: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val alwaysOnCapsule: Boolean = true,
    val capsuleWidthDp: Int = 112,
    val outlineEnabled: Boolean = false,
    val outlineThicknessDp: Int = 1,
    val outlineColorHex: String = "#4285FF",
    val animatedHighlight: Boolean = false,
    val highlightColorHex: String = "#4285FF",
    val expandedCardCornerRadiusDp: Int = 48,
    val bounceIntensity: BounceIntensity = BounceIntensity.EXTRA_BOUNCY,
    val portraitConfig: DisplayProfileConfig = DisplayProfileConfig(enabled = true),
    val landscapeConfig: DisplayProfileConfig = DisplayProfileConfig(enabled = false),
    val compatibilityShortcutPackages: Set<String> = emptySet(),
    val enabledIntegrations: Set<String> = setOf("Media", "Calls", "Timers", "Charging", "Bluetooth"),
    val singleTapAction: GestureAction = GestureAction.EXPAND_COLLAPSE,
    val doubleTapAction: GestureAction = GestureAction.OPEN_SOURCE_APP,
    val longPressAction: GestureAction = GestureAction.TAKE_SCREENSHOT,
    val swipeUpToDismiss: Boolean = true,
    val swipeHorizontalSwitch: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true
) {
    val activeBurnInSubtitle: String
        get() = if (burnInEnabled) burnInLevel.displayName else "Off"
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?
)

enum class ShizukuStatus {
    CONNECTED_AUTHORISED,
    RUNNING_UNAUTHORISED,
    NOT_RUNNING
}

data class AllPermissionStatuses(
    val accessibilityEnabled: Boolean = false,
    val accessibilityConnected: Boolean = false,
    val notificationAccessEnabled: Boolean = false,
    val notificationAccessConnected: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val dndAccessGranted: Boolean = false,
    val nearbyDevicesGranted: Boolean = false,
    val postNotificationsGranted: Boolean = true,
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_RUNNING
) {
    val isReady: Boolean
        get() = accessibilityEnabled && notificationAccessEnabled
}

object IslandRoutes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val VISIBILITY = "visibility"
    const val HIDE_IN_APPS = "hide_in_apps"
    const val BURN_IN_PROTECTION = "burn_in_protection"
    const val PERMISSIONS = "permissions"
    const val APP_COMPATIBILITY = "app_compatibility"
    const val APPEARANCE = "appearance"
    const val POSITION_CALIBRATION = "position_calibration"
    const val PORTRAIT_CALIBRATION = "portrait_calibration"
    const val LANDSCAPE_CALIBRATION = "landscape_calibration"
    const val SUPPORTED_APPS = "supported_apps"
    const val NOTIFICATIONS = "notifications"
    const val SHORTCUTS_GESTURES = "shortcuts_gestures"
    const val DIAGNOSTICS = "diagnostics"
    const val PRO = "pro"
}
