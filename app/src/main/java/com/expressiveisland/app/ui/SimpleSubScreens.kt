package com.expressiveisland.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expressiveisland.app.BuildConfig
import com.expressiveisland.app.model.AllPermissionStatuses
import com.expressiveisland.app.model.IslandSettings
import com.expressiveisland.app.service.IslandEventBus
import com.expressiveisland.app.service.IslandNotificationListenerService
import com.expressiveisland.app.ui.components.IconBadge
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandDivider
import com.expressiveisland.app.ui.components.IslandStatusDot
import com.expressiveisland.app.ui.components.IslandToggleRow
import com.expressiveisland.app.ui.components.IslandTopBar
import com.expressiveisland.app.ui.components.PrimaryPillButton
import com.expressiveisland.app.ui.components.SectionHeader
import com.expressiveisland.app.ui.theme.IslandTheme
import com.expressiveisland.app.util.PermissionChecker

private data class IntegrationItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private val AllIntegrations = listOf(
    IntegrationItem("Media", "Media playback", "Album art, progress bar, and playback controls.", Icons.Rounded.MusicNote),
    IntegrationItem("Calls", "Phone calls", "Incoming and active call timer pill.", Icons.Rounded.Call),
    IntegrationItem("Timers", "Timers & stopwatch", "Live countdown inside the capsule.", Icons.Rounded.Timer),
    IntegrationItem("Charging", "Charging events", "Plug-in animation and battery level.", Icons.Rounded.BatteryChargingFull),
    IntegrationItem("Bluetooth", "Nearby devices", "Headphones and accessory connection alerts.", Icons.Rounded.Bluetooth)
)

@Composable
fun SupportedAppsScreen(
    settings: IslandSettings,
    onBack: () -> Unit,
    onToggleIntegration: (String, Boolean) -> Unit
) {
    val palette = IslandTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Supported Apps", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Choose which live activities can appear inside Expressive Island.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            item {
                IslandCard {
                    AllIntegrations.forEachIndexed { index, item ->
                        IslandToggleRow(
                            title = item.title,
                            subtitle = item.subtitle,
                            checked = settings.enabledIntegrations.contains(item.key),
                            onCheckedChange = { onToggleIntegration(item.key, it) },
                            leading = { IconBadge(icon = item.icon) }
                        )
                        if (index < AllIntegrations.lastIndex) IslandDivider()
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    permissions: AllPermissionStatuses,
    onBack: () -> Unit
) {
    val palette = IslandTheme.palette
    val context = LocalContext.current
    val latest by IslandNotificationListenerService.latestActivity.collectAsStateWithLifecycle()
    val liveCall by IslandEventBus.activeCall.collectAsStateWithLifecycle()
    val liveTimer by IslandEventBus.activeTimer.collectAsStateWithLifecycle()
    val liveMedia by IslandEventBus.activeMedia.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Notifications", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                IslandCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(icon = Icons.Rounded.Notifications)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (permissions.notificationAccessEnabled) {
                                        "Notification access active"
                                    } else {
                                        "Notification access required"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (permissions.notificationAccessConnected) {
                                        "Connected to Android Notification Listener"
                                    } else {
                                        "Enable access to display incoming notifications."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        if (!permissions.notificationAccessEnabled) {
                            Spacer(modifier = Modifier.height(14.dp))
                            PrimaryPillButton(
                                text = "Open Notification Access",
                                onClick = { PermissionChecker.openNotificationListenerSettings(context) }
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "LIVE ISLAND EVENTS", modifier = Modifier.padding(horizontal = 0.dp))
                IslandCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Call: ${liveCall?.let { "${it.callerName} (${it.statusText})" } ?: "None"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (liveCall != null) palette.statusGreen else palette.textSecondary
                        )
                        Text(
                            text = "Timer: ${liveTimer?.title ?: "None"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (liveTimer != null) palette.statusAmber else palette.textSecondary
                        )
                        Text(
                            text = "Media: ${liveMedia?.let { "${it.title} — ${it.artist}" } ?: "None"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (liveMedia != null) palette.accentSoft else palette.textSecondary
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "LATEST CAPTURED ACTIVITY", modifier = Modifier.padding(horizontal = 0.dp))
                IslandCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        val active = latest
                        if (active == null) {
                            Text(
                                text = "No recent notification activity captured in this session.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        } else {
                            Text(
                                text = active.title.ifBlank { active.packageName },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = active.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = active.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSoft
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShortcutsGesturesScreen(
    onBack: () -> Unit,
    onOpenAppCompatibility: () -> Unit
) {
    val palette = IslandTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Shortcuts & Gestures", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                IslandCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(icon = Icons.Rounded.TouchApp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Capsule gestures",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Tap to expand active media or alerts; long-press for quick pause controls.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }
            item {
                IslandCard(onClick = onOpenAppCompatibility) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "App compatibility shortcuts",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Configure apps that automatically pause Expressive Island when launched.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticsScreen(
    settings: IslandSettings,
    permissions: AllPermissionStatuses,
    onBack: () -> Unit
) {
    val palette = IslandTheme.palette
    val context = LocalContext.current
    val report = rememberReportText(settings, permissions)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Diagnostics & support", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(title = "SERVICE STATUS", modifier = Modifier.padding(horizontal = 0.dp))
                IslandCard {
                    DiagnosticRow("Accessibility service", permissions.accessibilityConnected, "Connected", "Disconnected")
                    IslandDivider()
                    DiagnosticRow("Notification listener", permissions.notificationAccessConnected, "Connected", "Disconnected")
                    IslandDivider()
                    DiagnosticRow("Hidden apps configured", settings.hiddenPackages.isNotEmpty(), "${settings.hiddenPackages.size} hidden", "0 hidden")
                    IslandDivider()
                    DiagnosticRow("Burn-in protection", settings.burnInEnabled, settings.burnInLevel.displayName, "Off")
                    IslandDivider()
                    DiagnosticRow("Island state", !settings.islandPaused && settings.masterEnabled, "Active", if (settings.islandPaused) "Paused" else "Disabled")
                }
            }
            item {
                SectionHeader(title = "DEVICE", modifier = Modifier.padding(horizontal = 0.dp))
                IslandCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("App version: ${BuildConfig.VERSION_NAME}", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                        Text("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                        Text("Model: ${Build.MANUFACTURER} ${Build.MODEL}", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item {
                PrimaryPillButton(
                    text = "Copy diagnostic report",
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cb?.setPrimaryClip(ClipData.newPlainText("Expressive Island Diagnostics", report))
                        Toast.makeText(context, "Diagnostic report copied", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    ok: Boolean,
    okText: String,
    fallbackText: String
) {
    val palette = IslandTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IslandStatusDot(color = if (ok) palette.statusGreen else palette.textSecondary, size = 8.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (ok) okText else fallbackText,
                color = if (ok) palette.statusGreen else palette.textSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private fun rememberReportText(settings: IslandSettings, permissions: AllPermissionStatuses): String =
    buildString {
        appendLine("Expressive Island ${BuildConfig.VERSION_NAME}")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})")
        appendLine("Accessibility: enabled=${permissions.accessibilityEnabled}, connected=${permissions.accessibilityConnected}")
        appendLine("Notifications: enabled=${permissions.notificationAccessEnabled}, connected=${permissions.notificationAccessConnected}")
        appendLine("Write settings: ${permissions.writeSettingsGranted}")
        appendLine("DND access: ${permissions.dndAccessGranted}")
        appendLine("Nearby devices: ${permissions.nearbyDevicesGranted}")
        appendLine("Shizuku: ${permissions.shizukuStatus}")
        appendLine("Burn-in protection: enabled=${settings.burnInEnabled}, level=${settings.burnInLevel}")
        appendLine("Hidden packages: ${settings.hiddenPackages.size}")
        appendLine("Paused: ${settings.islandPaused}")
    }

@Composable
fun ProScreen(onBack: () -> Unit) {
    val palette = IslandTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Expressive Island Pro", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                IslandCard {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconBadge(icon = Icons.Rounded.Bolt)
                        Text(
                            text = "All Pro features are unlocked in this open-source build",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Enjoy unlimited app integrations, adaptive OLED burn-in protection, Shizuku-enhanced controls, and custom capsule calibration without restrictions.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textSecondary
                        )
                    }
                }
            }
            item {
                PrimaryPillButton(text = "Back to Settings", onClick = onBack)
            }
        }
    }
}
