package com.expressiveisland.app.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.expressiveisland.app.model.AllPermissionStatuses
import com.expressiveisland.app.model.ShizukuStatus
import com.expressiveisland.app.ui.components.IconBadge
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandDivider
import com.expressiveisland.app.ui.components.IslandTopBar
import com.expressiveisland.app.ui.components.SectionHeader
import com.expressiveisland.app.ui.components.StatusBadgeIcon
import com.expressiveisland.app.ui.theme.IslandTheme
import com.expressiveisland.app.util.PermissionChecker
import rikka.shizuku.Shizuku

@Composable
fun PermissionsScreen(
    statuses: AllPermissionStatuses,
    onRefreshStatuses: () -> Unit,
    onBack: () -> Unit
) {
    val palette = IslandTheme.palette
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshStatuses()
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Toast.makeText(
                context,
                "Grant Nearby devices in app settings to enable Bluetooth Capsule Events.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshStatuses()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { _, _ ->
            onRefreshStatuses()
        }
        val shizukuBinderReceivedListener = Shizuku.OnBinderReceivedListener {
            onRefreshStatuses()
        }
        val shizukuBinderDeadListener = Shizuku.OnBinderDeadListener {
            onRefreshStatuses()
        }
        runCatching {
            Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
            Shizuku.addBinderReceivedListenerSticky(shizukuBinderReceivedListener)
            Shizuku.addBinderDeadListener(shizukuBinderDeadListener)
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
                Shizuku.removeBinderReceivedListener(shizukuBinderReceivedListener)
                Shizuku.removeBinderDeadListener(shizukuBinderDeadListener)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Permissions", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader(title = "REQUIRED", modifier = Modifier.padding(horizontal = 4.dp))
                IslandCard {
                    val accGranted = statuses.accessibilityEnabled
                    val accStatusText = when {
                        accGranted && statuses.accessibilityConnected -> "Granted • Connected"
                        accGranted -> "Granted • Connecting"
                        else -> "Not granted"
                    }
                    val accStatusColor = when {
                        accGranted && statuses.accessibilityConnected -> palette.statusGreen
                        accGranted -> palette.statusAmber
                        else -> palette.statusRed
                    }
                    PermissionRow(
                        icon = Icons.Rounded.AccessibilityNew,
                        title = "Accessibility",
                        description = "Displays Expressive Island and detects supported app and window changes.",
                        statusText = accStatusText,
                        statusColor = accStatusColor,
                        badgeGranted = accGranted,
                        actionLabel = "Manage",
                        onAction = { PermissionChecker.openAccessibilitySettings(context) }
                    )

                    IslandDivider(startIndent = 78.dp, endIndent = 18.dp)

                    val notifGranted = statuses.notificationAccessEnabled
                    val notifStatusText = when {
                        notifGranted && statuses.notificationAccessConnected -> "Granted • Connected"
                        notifGranted -> "Granted • Connecting"
                        else -> "Not granted"
                    }
                    val notifStatusColor = when {
                        notifGranted && statuses.notificationAccessConnected -> palette.statusGreen
                        notifGranted -> palette.statusAmber
                        else -> palette.statusRed
                    }
                    PermissionRow(
                        icon = Icons.Rounded.Notifications,
                        title = "Notification access",
                        description = "Reads supported notifications so Expressive Island can display activities.",
                        statusText = notifStatusText,
                        statusColor = notifStatusColor,
                        badgeGranted = notifGranted,
                        actionLabel = "Manage",
                        onAction = { PermissionChecker.openNotificationListenerSettings(context) }
                    )
                }
            }

            item {
                SectionHeader(title = "FEATURE ACCESS", modifier = Modifier.padding(horizontal = 4.dp))
                IslandCard {
                    PermissionRow(
                        icon = Icons.Rounded.Settings,
                        title = "Modify system settings",
                        description = "Optional. Allows direct screen brightness and Adaptive Brightness changes.",
                        statusText = if (statuses.writeSettingsGranted) "Granted" else "Not granted",
                        statusColor = if (statuses.writeSettingsGranted) palette.statusGreen else palette.statusRed,
                        badgeGranted = statuses.writeSettingsGranted,
                        actionLabel = "Manage access",
                        onAction = { PermissionChecker.openWriteSettings(context) }
                    )

                    IslandDivider(startIndent = 78.dp, endIndent = 18.dp)

                    PermissionRow(
                        icon = Icons.Rounded.NotificationsOff,
                        title = "Do Not Disturb access",
                        description = "Lets supported ring-mode gestures change Silent or Do Not Disturb.",
                        statusText = if (statuses.dndAccessGranted) "Granted" else "Not granted",
                        statusColor = if (statuses.dndAccessGranted) palette.statusGreen else palette.statusRed,
                        badgeGranted = statuses.dndAccessGranted,
                        actionLabel = "Manage",
                        onAction = { PermissionChecker.openDndAccessSettings(context) }
                    )

                    IslandDivider(startIndent = 78.dp, endIndent = 18.dp)

                    PermissionRow(
                        icon = Icons.Rounded.Bluetooth,
                        title = "Nearby devices",
                        description = "Detects Bluetooth connections and disconnections for Capsule Events.",
                        statusText = if (statuses.nearbyDevicesGranted) "Granted" else "Not granted",
                        statusColor = if (statuses.nearbyDevicesGranted) palette.statusGreen else palette.statusRed,
                        badgeGranted = statuses.nearbyDevicesGranted,
                        actionLabel = if (statuses.nearbyDevicesGranted) "Manage" else "Enable",
                        onAction = {
                            if (statuses.nearbyDevicesGranted) {
                                PermissionChecker.openAppDetailsSettings(context)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                            } else {
                                onRefreshStatuses()
                            }
                        }
                    )
                }
            }

            item {
                SectionHeader(title = "ADVANCED", modifier = Modifier.padding(horizontal = 4.dp))
                IslandCard {
                    val shizukuGranted = statuses.shizukuStatus == ShizukuStatus.CONNECTED_AUTHORISED
                    val shizukuStatusText = when (statuses.shizukuStatus) {
                        ShizukuStatus.CONNECTED_AUTHORISED -> "Connected • Authorised"
                        ShizukuStatus.RUNNING_UNAUTHORISED -> "Running • Not authorised"
                        ShizukuStatus.NOT_RUNNING -> "Not running"
                    }
                    val shizukuColor = when (statuses.shizukuStatus) {
                        ShizukuStatus.CONNECTED_AUTHORISED -> palette.statusGreen
                        ShizukuStatus.RUNNING_UNAUTHORISED -> palette.statusAmber
                        ShizukuStatus.NOT_RUNNING -> palette.statusRed
                    }
                    PermissionRow(
                        icon = Icons.Rounded.Settings,
                        title = "Shizuku",
                        description = "Optional. Enables enhanced system controls on supported devices.",
                        statusText = shizukuStatusText,
                        statusColor = shizukuColor,
                        badgeGranted = shizukuGranted,
                        actionLabel = "Manage",
                        onAction = {
                            val handled = PermissionChecker.requestShizukuPermissionOrOpen(context)
                            if (!handled) {
                                Toast.makeText(
                                    context,
                                    "Shizuku is not installed on this device.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    statusText: String,
    statusColor: Color,
    badgeGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val palette = IslandTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalAlignment = Alignment.Top
    ) {
        IconBadge(icon = icon)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                StatusBadgeIcon(granted = badgeGranted)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.padding(end = 28.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                ),
                color = statusColor
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.accentSoft,
                modifier = Modifier
                    .clickable(onClick = onAction)
                    .padding(vertical = 2.dp)
            )
        }
    }
}
