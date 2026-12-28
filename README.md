# Expressive Island

Pure-black OLED Dynamic Island overlay app for Android built with **Kotlin**, **Jetpack Compose**, **Material 3 Expressive spring physics**, **DataStore Preferences**, **Quick Settings `TileService`**, and **Shizuku** integration.

## Download
- **Latest APK (`v1.4.0` Debug):** [Download `ExpressiveIsland-v1.4.0-debug.apk`](https://github.com/DENJI-FR/ExpressiveIsland/raw/main/ExpressiveIsland-v1.4.0-debug.apk)
- **Previous Builds:** [`apk` branch](https://github.com/DENJI-FR/ExpressiveIsland/tree/apk)

## Design System
- Pure-black OLED canvas: `#000000`
- Rounded cards: `#14161B` (`24.dp` radius)
- Circular icon badges: `#1D2939`
- Primary blue accents: `#64B5F6` / `#5CA9FF`
- Status indicators: `#22C55E` (granted / active), `#EF4444` (missing / off), `#F59E0B` (paused / connecting)
- App Compatibility navy highlight card: `#111C2E` with `#1D2939` border and `#000000` inner warning box

## Key Screens
- **Home (`HomeScreen.kt`)**: Live service status indicator with breathing pulse, animated glowing Master Switch with radial ripple wave, Supported Apps, Notifications, and Shortcuts & Gestures.
- **Settings (`SettingsScreen.kt`)**: Pro banner, App theme (`System` / `Dark` / `Light`), Pure black OLED toggle, Position & size, Appearance, Visibility, Burn-in protection (live level subtitle), Permissions, App compatibility, and Diagnostics & support.
- **Hide in Selected Apps (`ui/HideInAppsScreen.kt`)**: Master toggle (`Hide in all apps`), dark rounded search bar, live blue `N hidden` counter, virtualized grouped card of all launchable apps loaded via `PackageManager` on `Dispatchers.IO`, persisted in DataStore so `IslandAccessibilityService` hides the overlay immediately.
- **Burn-in Protection (`ui/BurnInProtectionScreen.kt`)**: Adaptive burn-in protection toggle + `Subtle` / `Balanced` / `Enhanced` (default) radio group wired to `BurnInController`, slowly dimming idle Always On Capsule content and decorative effects.
- **Permissions (`ui/PermissionsScreen.kt`)**: Live `Lifecycle.Event.ON_RESUME` status checks for Accessibility, Notification access, Modify system settings, Do Not Disturb access, Nearby devices (`BLUETOOTH_CONNECT` runtime launcher), and Shizuku (`Shizuku.requestPermission()`).
- **App Compatibility (`ui/AppCompatibilityScreen.kt`)**: Modify system settings navy card, Pause Accessibility with native `IslandTileService` (`StatusBarManager.requestAddTileService` on API 33+), App shortcuts picker that pauses the Island on launch and auto-resumes on returning Home, Shizuku status card, and Status notifications permission with ongoing `"Restore Expressive Island"` action.
- **Appearance (`ui/AppearanceScreen.kt`)**: Spring-sliding `Always On Capsule` / `Expanded cards` tabs, interactive animation preview chips (`Idle`, `Unlock`, `Media`, `Charging`, `Bluetooth`, `Call`, `Timer`), rotating `SweepGradient` highlight border, dotted Material 3 Expressive sliders, and interactive `"Midnight Drive"` expanded card preview.
- **Position & Portrait/Landscape Calibration (`PositionCalibrationScreen.kt`, `PortraitCalibrationScreen.kt`)**: Live floating capsule preview with recording ring indicator, spring-aligned horizontal/vertical offsets, capsule width/height deltas, and expanded card cut-out behavior.

## Pixel-Style Expressive Animations
- `ui/theme/IslandMotion.kt`: Emphasized cubic-bezier screen transitions, organic spatial/bouncy spring specs, tactile press scales, and staggered card entrances.
- `ui/components/ExpressiveCapsule.kt`: Interactive Compose capsule preview featuring the animated unlocked padlock + stroke-drawn blue checkmark, rotating `SweepGradient` highlight, equalizer bars, charging arc, Bluetooth ripples, call waveform, and timer ring.
- `ui/IslandPillView.kt` + `service/IslandAccessibilityService.kt`: Compose floating overlay hosted via `TYPE_ACCESSIBILITY_OVERLAY` with `SizeTransform` spring morphing, `contentKey`-stabilized transitions, cached `WindowManager.LayoutParams` updates, `LruCache` palette extraction, `drawWithCache` wavy seekbar, `graphicsLayer` equalizer bars, and screen-off animation/lifecycle pausing.

## Build
```bash
gradle assembleDebug
```
Requires Android SDK 35 and JDK 17+ (`local.properties` pointing to your `sdk.dir`).
