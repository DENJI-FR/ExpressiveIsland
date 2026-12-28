package com.expressiveisland.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.expressiveisland.app.gestures.GestureAction
import com.expressiveisland.app.model.AppThemeMode
import com.expressiveisland.app.model.BounceIntensity
import com.expressiveisland.app.model.BurnInLevel
import com.expressiveisland.app.model.DisplayProfileConfig
import com.expressiveisland.app.model.IslandSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "expressive_island_prefs"
)

class PreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val ISLAND_PAUSED = booleanPreferencesKey("island_paused")
        val PAUSED_FOR_SHORTCUT_PKG = stringPreferencesKey("paused_for_shortcut_pkg")
        val APP_THEME = stringPreferencesKey("app_theme")
        val PURE_BLACK = booleanPreferencesKey("pure_black")
        val BURN_IN_ENABLED = booleanPreferencesKey("burn_in_enabled")
        val BURN_IN_LEVEL = stringPreferencesKey("burn_in_level")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val HIDE_ACTIVITY_IN_OWN_APP = booleanPreferencesKey("hide_activity_in_own_app")
        val HIDE_IN_STREAMING_APPS = booleanPreferencesKey("hide_in_streaming_apps")
        val SHOW_ON_LOCK_SCREEN = booleanPreferencesKey("show_on_lock_screen")
        val ALWAYS_ON_CAPSULE = booleanPreferencesKey("always_on_capsule")
        val CAPSULE_WIDTH_DP = intPreferencesKey("capsule_width_dp")
        val OUTLINE_ENABLED = booleanPreferencesKey("outline_enabled")
        val OUTLINE_THICKNESS_DP = intPreferencesKey("outline_thickness_dp")
        val OUTLINE_COLOR_HEX = stringPreferencesKey("outline_color_hex")
        val ANIMATED_HIGHLIGHT = booleanPreferencesKey("animated_highlight")
        val HIGHLIGHT_COLOR_HEX = stringPreferencesKey("highlight_color_hex")
        val EXPANDED_CORNER_RADIUS_DP = intPreferencesKey("expanded_corner_radius_dp")
        val BOUNCE_INTENSITY = stringPreferencesKey("bounce_intensity")
        val PORTRAIT_CONFIG_JSON = stringPreferencesKey("portrait_config_json")
        val LANDSCAPE_CONFIG_JSON = stringPreferencesKey("landscape_config_json")
        val SHORTCUT_PACKAGES = stringSetPreferencesKey("compatibility_shortcut_packages")
        val ENABLED_INTEGRATIONS = stringSetPreferencesKey("enabled_integrations")
        val SINGLE_TAP_ACTION = stringPreferencesKey("gesture_single_tap_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("gesture_double_tap_action")
        val LONG_PRESS_ACTION = stringPreferencesKey("gesture_long_press_action")
        val SWIPE_UP_TO_DISMISS = booleanPreferencesKey("gesture_swipe_up_to_dismiss")
        val SWIPE_HORIZONTAL_SWITCH = booleanPreferencesKey("gesture_swipe_horizontal_switch")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("gesture_haptic_feedback_enabled")
    }

    val settingsFlow: Flow<IslandSettings> = context.islandDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val portrait = prefs[Keys.PORTRAIT_CONFIG_JSON]
                ?.let { runCatching { json.decodeFromString<DisplayProfileConfig>(it) }.getOrNull() }
                ?: DisplayProfileConfig(enabled = true)
            val landscape = prefs[Keys.LANDSCAPE_CONFIG_JSON]
                ?.let { runCatching { json.decodeFromString<DisplayProfileConfig>(it) }.getOrNull() }
                ?: DisplayProfileConfig(enabled = false)

            IslandSettings(
                masterEnabled = prefs[Keys.MASTER_ENABLED] ?: true,
                islandPaused = prefs[Keys.ISLAND_PAUSED] ?: false,
                pausedForShortcutPackage = prefs[Keys.PAUSED_FOR_SHORTCUT_PKG]?.takeIf { it.isNotBlank() },
                appTheme = AppThemeMode.fromName(prefs[Keys.APP_THEME]),
                pureBlack = prefs[Keys.PURE_BLACK] ?: true,
                burnInEnabled = prefs[Keys.BURN_IN_ENABLED] ?: true,
                burnInLevel = BurnInLevel.fromName(prefs[Keys.BURN_IN_LEVEL]),
                hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
                hideActivityInOwnApp = prefs[Keys.HIDE_ACTIVITY_IN_OWN_APP] ?: true,
                hideInStreamingApps = prefs[Keys.HIDE_IN_STREAMING_APPS] ?: true,
                showOnLockScreen = prefs[Keys.SHOW_ON_LOCK_SCREEN] ?: true,
                alwaysOnCapsule = prefs[Keys.ALWAYS_ON_CAPSULE] ?: true,
                capsuleWidthDp = prefs[Keys.CAPSULE_WIDTH_DP] ?: 44,
                outlineEnabled = prefs[Keys.OUTLINE_ENABLED] ?: false,
                outlineThicknessDp = prefs[Keys.OUTLINE_THICKNESS_DP] ?: 1,
                outlineColorHex = prefs[Keys.OUTLINE_COLOR_HEX] ?: "#4285FF",
                animatedHighlight = prefs[Keys.ANIMATED_HIGHLIGHT] ?: false,
                highlightColorHex = prefs[Keys.HIGHLIGHT_COLOR_HEX] ?: "#4285FF",
                expandedCardCornerRadiusDp = (prefs[Keys.EXPANDED_CORNER_RADIUS_DP] ?: 32).coerceIn(16, 36),
                bounceIntensity = BounceIntensity.fromName(prefs[Keys.BOUNCE_INTENSITY]),
                portraitConfig = portrait,
                landscapeConfig = landscape,
                compatibilityShortcutPackages = prefs[Keys.SHORTCUT_PACKAGES] ?: emptySet(),
                enabledIntegrations = prefs[Keys.ENABLED_INTEGRATIONS]
                    ?: setOf("Media", "Calls", "Timers", "Charging", "Bluetooth"),
                singleTapAction = GestureAction.fromName(
                    prefs[Keys.SINGLE_TAP_ACTION],
                    GestureAction.EXPAND_COLLAPSE
                ),
                doubleTapAction = GestureAction.fromName(
                    prefs[Keys.DOUBLE_TAP_ACTION],
                    GestureAction.OPEN_SOURCE_APP
                ),
                longPressAction = GestureAction.fromName(
                    prefs[Keys.LONG_PRESS_ACTION],
                    GestureAction.TAKE_SCREENSHOT
                ),
                swipeUpToDismiss = prefs[Keys.SWIPE_UP_TO_DISMISS] ?: true,
                swipeHorizontalSwitch = prefs[Keys.SWIPE_HORIZONTAL_SWITCH] ?: true,
                hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true
            )
        }

    suspend fun setMasterEnabled(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.MASTER_ENABLED] = enabled }
    }

    suspend fun setIslandPaused(paused: Boolean, shortcutPackage: String? = null) {
        context.islandDataStore.edit { prefs ->
            prefs[Keys.ISLAND_PAUSED] = paused
            if (paused && !shortcutPackage.isNullOrBlank()) {
                prefs[Keys.PAUSED_FOR_SHORTCUT_PKG] = shortcutPackage
            } else {
                prefs.remove(Keys.PAUSED_FOR_SHORTCUT_PKG)
            }
        }
    }

    suspend fun setAppTheme(theme: AppThemeMode) {
        context.islandDataStore.edit { it[Keys.APP_THEME] = theme.name }
    }

    suspend fun setPureBlack(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.PURE_BLACK] = enabled }
    }

    suspend fun setBurnInEnabled(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.BURN_IN_ENABLED] = enabled }
    }

    suspend fun setBurnInLevel(level: BurnInLevel) {
        context.islandDataStore.edit { it[Keys.BURN_IN_LEVEL] = level.name }
    }

    suspend fun setHiddenPackage(packageName: String, hidden: Boolean) {
        context.islandDataStore.edit { prefs ->
            val current = (prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()).toMutableSet()
            if (hidden) current.add(packageName) else current.remove(packageName)
            prefs[Keys.HIDDEN_PACKAGES] = current
        }
    }

    suspend fun setHiddenPackages(packages: Set<String>) {
        context.islandDataStore.edit { it[Keys.HIDDEN_PACKAGES] = packages }
    }

    suspend fun setHideActivityInOwnApp(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.HIDE_ACTIVITY_IN_OWN_APP] = enabled }
    }

    suspend fun setHideInStreamingApps(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.HIDE_IN_STREAMING_APPS] = enabled }
    }

    suspend fun setShowOnLockScreen(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.SHOW_ON_LOCK_SCREEN] = enabled }
    }

    suspend fun setAlwaysOnCapsule(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.ALWAYS_ON_CAPSULE] = enabled }
    }

    suspend fun setCapsuleWidthDp(widthDp: Int) {
        context.islandDataStore.edit { it[Keys.CAPSULE_WIDTH_DP] = widthDp.coerceIn(36, 160) }
    }

    suspend fun setOutlineEnabled(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.OUTLINE_ENABLED] = enabled }
    }

    suspend fun setOutlineThicknessDp(thicknessDp: Int) {
        context.islandDataStore.edit { it[Keys.OUTLINE_THICKNESS_DP] = thicknessDp.coerceIn(1, 6) }
    }

    suspend fun setOutlineColorHex(hex: String) {
        context.islandDataStore.edit { it[Keys.OUTLINE_COLOR_HEX] = hex }
    }

    suspend fun setAnimatedHighlight(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.ANIMATED_HIGHLIGHT] = enabled }
    }

    suspend fun setHighlightColorHex(hex: String) {
        context.islandDataStore.edit { it[Keys.HIGHLIGHT_COLOR_HEX] = hex }
    }

    suspend fun setExpandedCardCornerRadiusDp(radiusDp: Int) {
        context.islandDataStore.edit { it[Keys.EXPANDED_CORNER_RADIUS_DP] = radiusDp.coerceIn(16, 36) }
    }

    suspend fun setPortraitConfig(config: DisplayProfileConfig) {
        context.islandDataStore.edit {
            it[Keys.PORTRAIT_CONFIG_JSON] = json.encodeToString(config)
        }
    }

    suspend fun setLandscapeConfig(config: DisplayProfileConfig) {
        context.islandDataStore.edit {
            it[Keys.LANDSCAPE_CONFIG_JSON] = json.encodeToString(config)
        }
    }

    suspend fun addShortcutPackage(packageName: String) {
        context.islandDataStore.edit { prefs ->
            val current = (prefs[Keys.SHORTCUT_PACKAGES] ?: emptySet()).toMutableSet()
            current.add(packageName)
            prefs[Keys.SHORTCUT_PACKAGES] = current
        }
    }

    suspend fun removeShortcutPackage(packageName: String) {
        context.islandDataStore.edit { prefs ->
            val current = (prefs[Keys.SHORTCUT_PACKAGES] ?: emptySet()).toMutableSet()
            current.remove(packageName)
            prefs[Keys.SHORTCUT_PACKAGES] = current
        }
    }

    suspend fun toggleIntegration(name: String, enabled: Boolean) {
        context.islandDataStore.edit { prefs ->
            val current = (prefs[Keys.ENABLED_INTEGRATIONS]
                ?: setOf("Media", "Calls", "Timers", "Charging", "Bluetooth")).toMutableSet()
            if (enabled) current.add(name) else current.remove(name)
            prefs[Keys.ENABLED_INTEGRATIONS] = current
        }
    }

    suspend fun setSingleTapAction(action: GestureAction) {
        context.islandDataStore.edit { it[Keys.SINGLE_TAP_ACTION] = action.name }
    }

    suspend fun setDoubleTapAction(action: GestureAction) {
        context.islandDataStore.edit { it[Keys.DOUBLE_TAP_ACTION] = action.name }
    }

    suspend fun setLongPressAction(action: GestureAction) {
        context.islandDataStore.edit { it[Keys.LONG_PRESS_ACTION] = action.name }
    }

    suspend fun setSwipeUpToDismiss(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.SWIPE_UP_TO_DISMISS] = enabled }
    }

    suspend fun setSwipeHorizontalSwitch(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.SWIPE_HORIZONTAL_SWITCH] = enabled }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun setBounceIntensity(intensity: BounceIntensity) {
        context.islandDataStore.edit { it[Keys.BOUNCE_INTENSITY] = intensity.name }
    }
}
