package com.expressiveisland.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.expressiveisland.app.model.IslandRoutes
import com.expressiveisland.app.model.IslandSettings
import com.expressiveisland.app.service.IslandAccessibilityService
import com.expressiveisland.app.service.IslandEventBus
import com.expressiveisland.app.ui.AppCompatibilityScreen
import com.expressiveisland.app.ui.AppearanceScreen
import com.expressiveisland.app.ui.BurnInProtectionScreen
import com.expressiveisland.app.ui.DiagnosticsScreen
import com.expressiveisland.app.ui.HideInAppsScreen
import com.expressiveisland.app.ui.HomeScreen
import com.expressiveisland.app.ui.NotificationsScreen
import com.expressiveisland.app.ui.PermissionsScreen
import com.expressiveisland.app.ui.PositionCalibrationScreen
import com.expressiveisland.app.ui.ProScreen
import com.expressiveisland.app.ui.ProfileCalibrationScreen
import com.expressiveisland.app.ui.SettingsScreen
import com.expressiveisland.app.ui.ShortcutsGesturesScreen
import com.expressiveisland.app.ui.SupportedAppsScreen
import com.expressiveisland.app.ui.VisibilityScreen
import com.expressiveisland.app.ui.theme.ExpressiveIslandTheme
import com.expressiveisland.app.ui.theme.IslandMotion
import com.expressiveisland.app.util.PauseNotificationManager
import com.expressiveisland.app.util.PermissionChecker
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repo = (application as ExpressiveIslandApp).preferencesRepository

        setContent {
            val settings by repo.settingsFlow.collectAsStateWithLifecycle(initialValue = IslandSettings())
            val scope = rememberCoroutineScope()
            val navController = rememberNavController()
            val lifecycleOwner = LocalLifecycleOwner.current

            var permissionStatuses by remember {
                mutableStateOf(PermissionChecker.checkAll(this@MainActivity))
            }
            val refreshPermissions: () -> Unit = {
                permissionStatuses = PermissionChecker.checkAll(this@MainActivity)
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        refreshPermissions()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            ExpressiveIslandTheme(
                appTheme = settings.appTheme,
                pureBlack = settings.pureBlack
            ) {
                NavHost(
                    navController = navController,
                    startDestination = IslandRoutes.HOME,
                    enterTransition = { IslandMotion.ScreenEnter },
                    exitTransition = { IslandMotion.ScreenExit },
                    popEnterTransition = { IslandMotion.ScreenPopEnter },
                    popExitTransition = { IslandMotion.ScreenPopExit }
                ) {
                    composable(IslandRoutes.HOME) {
                        HomeScreen(
                            settings = settings,
                            permissions = permissionStatuses,
                            onToggleMaster = { enable ->
                                IslandEventBus.setMasterEnabledImmediate(enable)
                                scope.launch {
                                    repo.setMasterEnabled(enable)
                                    if (enable && settings.islandPaused) {
                                        repo.setIslandPaused(false, null)
                                        PauseNotificationManager.cancelPausedNotification(this@MainActivity)
                                    }
                                    IslandAccessibilityService.requestTileRefresh(this@MainActivity)
                                }
                            },
                            onOpenSettings = { navController.navigate(IslandRoutes.SETTINGS) },
                            onOpenSupportedApps = { navController.navigate(IslandRoutes.SUPPORTED_APPS) },
                            onOpenNotifications = { navController.navigate(IslandRoutes.NOTIFICATIONS) },
                            onOpenShortcuts = { navController.navigate(IslandRoutes.SHORTCUTS_GESTURES) },
                            onOpenPermissions = { navController.navigate(IslandRoutes.PERMISSIONS) }
                        )
                    }

                    composable(IslandRoutes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onSelectAppTheme = { theme -> scope.launch { repo.setAppTheme(theme) } },
                            onTogglePureBlack = { pure -> scope.launch { repo.setPureBlack(pure) } },
                            onOpenPro = { navController.navigate(IslandRoutes.PRO) },
                            onOpenPositionSize = { navController.navigate(IslandRoutes.POSITION_CALIBRATION) },
                            onOpenAppearance = { navController.navigate(IslandRoutes.APPEARANCE) },
                            onOpenVisibility = { navController.navigate(IslandRoutes.VISIBILITY) },
                            onOpenBurnInProtection = { navController.navigate(IslandRoutes.BURN_IN_PROTECTION) },
                            onOpenPermissions = { navController.navigate(IslandRoutes.PERMISSIONS) },
                            onOpenAppCompatibility = { navController.navigate(IslandRoutes.APP_COMPATIBILITY) },
                            onOpenDiagnostics = { navController.navigate(IslandRoutes.DIAGNOSTICS) }
                        )
                    }

                    composable(IslandRoutes.VISIBILITY) {
                        VisibilityScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onOpenHideInApps = { navController.navigate(IslandRoutes.HIDE_IN_APPS) },
                            onToggleHideActivityInOwnApp = {
                                scope.launch { repo.setHideActivityInOwnApp(it) }
                            },
                            onToggleHideInStreamingApps = {
                                scope.launch { repo.setHideInStreamingApps(it) }
                            },
                            onToggleShowOnLockScreen = {
                                scope.launch { repo.setShowOnLockScreen(it) }
                            }
                        )
                    }

                    composable(IslandRoutes.HIDE_IN_APPS) {
                        HideInAppsScreen(
                            hiddenPackages = settings.hiddenPackages,
                            onBack = { navController.popBackStack() },
                            onToggleAppHidden = { pkg, hidden ->
                                scope.launch { repo.setHiddenPackage(pkg, hidden) }
                            },
                            onSetAllHidden = { packages ->
                                scope.launch { repo.setHiddenPackages(packages) }
                            }
                        )
                    }

                    composable(IslandRoutes.BURN_IN_PROTECTION) {
                        BurnInProtectionScreen(
                            enabled = settings.burnInEnabled,
                            selectedLevel = settings.burnInLevel,
                            onBack = { navController.popBackStack() },
                            onToggleEnabled = { enabled ->
                                scope.launch { repo.setBurnInEnabled(enabled) }
                            },
                            onSelectLevel = { level ->
                                scope.launch { repo.setBurnInLevel(level) }
                            }
                        )
                    }

                    composable(IslandRoutes.PERMISSIONS) {
                        PermissionsScreen(
                            statuses = permissionStatuses,
                            onRefreshStatuses = refreshPermissions,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(IslandRoutes.APP_COMPATIBILITY) {
                        AppCompatibilityScreen(
                            settings = settings,
                            statuses = permissionStatuses,
                            onRefreshStatuses = refreshPermissions,
                            onBack = { navController.popBackStack() },
                            onTogglePaused = { paused, shortcutPkg ->
                                scope.launch {
                                    repo.setIslandPaused(paused, shortcutPkg)
                                    IslandAccessibilityService.requestTileRefresh(this@MainActivity)
                                }
                            },
                            onAddShortcutPackage = { pkg ->
                                scope.launch { repo.addShortcutPackage(pkg) }
                            },
                            onRemoveShortcutPackage = { pkg ->
                                scope.launch { repo.removeShortcutPackage(pkg) }
                            }
                        )
                    }

                    composable(IslandRoutes.APPEARANCE) {
                        AppearanceScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onToggleAlwaysOnCapsule = { scope.launch { repo.setAlwaysOnCapsule(it) } },
                            onCapsuleWidthChange = { scope.launch { repo.setCapsuleWidthDp(it) } },
                            onBounceIntensityChange = { scope.launch { repo.setBounceIntensity(it) } },
                            onToggleOutline = { scope.launch { repo.setOutlineEnabled(it) } },
                            onOutlineThicknessChange = { scope.launch { repo.setOutlineThicknessDp(it) } },
                            onOutlineColorChange = { scope.launch { repo.setOutlineColorHex(it) } },
                            onToggleAnimatedHighlight = { scope.launch { repo.setAnimatedHighlight(it) } },
                            onHighlightColorChange = { scope.launch { repo.setHighlightColorHex(it) } },
                            onCornerRadiusChange = { scope.launch { repo.setExpandedCardCornerRadiusDp(it) } }
                        )
                    }

                    composable(IslandRoutes.POSITION_CALIBRATION) {
                        PositionCalibrationScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onTogglePortrait = { enabled ->
                                scope.launch {
                                    repo.setPortraitConfig(settings.portraitConfig.copy(enabled = enabled))
                                }
                            },
                            onToggleLandscape = { enabled ->
                                scope.launch {
                                    repo.setLandscapeConfig(settings.landscapeConfig.copy(enabled = enabled))
                                }
                            },
                            onOpenPortrait = { navController.navigate(IslandRoutes.PORTRAIT_CALIBRATION) },
                            onOpenLandscape = { navController.navigate(IslandRoutes.LANDSCAPE_CALIBRATION) }
                        )
                    }

                    composable(IslandRoutes.PORTRAIT_CALIBRATION) {
                        ProfileCalibrationScreen(
                            title = "Portrait Calibration",
                            subtitle = "Adjust position and dimensions for portrait display mode.",
                            sectionTitle = "PORTRAIT CONTROLS",
                            isLandscapeProfile = false,
                            initialConfig = settings.portraitConfig,
                            onBack = { navController.popBackStack() },
                            onSave = { config -> scope.launch { repo.setPortraitConfig(config) } }
                        )
                    }

                    composable(IslandRoutes.LANDSCAPE_CALIBRATION) {
                        ProfileCalibrationScreen(
                            title = "Landscape Calibration",
                            subtitle = "Adjust position and dimensions for landscape display mode.",
                            sectionTitle = "LANDSCAPE CONTROLS",
                            isLandscapeProfile = true,
                            initialConfig = settings.landscapeConfig,
                            onBack = { navController.popBackStack() },
                            onSave = { config -> scope.launch { repo.setLandscapeConfig(config) } }
                        )
                    }

                    composable(IslandRoutes.SUPPORTED_APPS) {
                        SupportedAppsScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onToggleIntegration = { key, enabled ->
                                scope.launch { repo.toggleIntegration(key, enabled) }
                            }
                        )
                    }

                    composable(IslandRoutes.NOTIFICATIONS) {
                        NotificationsScreen(
                            permissions = permissionStatuses,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(IslandRoutes.SHORTCUTS_GESTURES) {
                        ShortcutsGesturesScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onSelectSingleTap = { action -> scope.launch { repo.setSingleTapAction(action) } },
                            onSelectDoubleTap = { action -> scope.launch { repo.setDoubleTapAction(action) } },
                            onSelectLongPress = { action -> scope.launch { repo.setLongPressAction(action) } },
                            onToggleSwipeUpToDismiss = { enabled -> scope.launch { repo.setSwipeUpToDismiss(enabled) } },
                            onToggleSwipeHorizontalSwitch = { enabled -> scope.launch { repo.setSwipeHorizontalSwitch(enabled) } },
                            onToggleHapticFeedback = { enabled -> scope.launch { repo.setHapticFeedbackEnabled(enabled) } },
                            onOpenAppCompatibility = { navController.navigate(IslandRoutes.APP_COMPATIBILITY) }
                        )
                    }

                    composable(IslandRoutes.DIAGNOSTICS) {
                        DiagnosticsScreen(
                            settings = settings,
                            permissions = permissionStatuses,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(IslandRoutes.PRO) {
                        ProScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
