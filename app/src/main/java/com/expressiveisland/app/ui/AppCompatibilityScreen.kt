package com.expressiveisland.app.ui

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ToggleOff
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.expressiveisland.app.R
import com.expressiveisland.app.model.AllPermissionStatuses
import com.expressiveisland.app.model.InstalledAppInfo
import com.expressiveisland.app.model.IslandSettings
import com.expressiveisland.app.model.ShizukuStatus
import com.expressiveisland.app.service.IslandTileService
import com.expressiveisland.app.ui.components.IconBadge
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandDivider
import com.expressiveisland.app.ui.components.IslandStatusDot
import com.expressiveisland.app.ui.components.IslandTopBar
import com.expressiveisland.app.ui.components.OutlinedPillActionButton
import com.expressiveisland.app.ui.components.PrimaryPillButton
import com.expressiveisland.app.ui.components.ShizukuLogoBadge
import com.expressiveisland.app.ui.theme.IslandTheme
import com.expressiveisland.app.util.InstalledAppsLoader
import com.expressiveisland.app.util.PauseNotificationManager
import com.expressiveisland.app.util.PermissionChecker
import rikka.shizuku.Shizuku

@Composable
fun AppCompatibilityScreen(
    settings: IslandSettings,
    statuses: AllPermissionStatuses,
    onRefreshStatuses: () -> Unit,
    onBack: () -> Unit,
    onTogglePaused: (paused: Boolean, shortcutPackage: String?) -> Unit,
    onAddShortcutPackage: (String) -> Unit,
    onRemoveShortcutPackage: (String) -> Unit
) {
    val palette = IslandTheme.palette
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showAddAppDialog by remember { mutableStateOf(false) }
    var showTileDialog by remember { mutableStateOf(false) }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var appsLoaded by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshStatuses()
    }

    LaunchedEffect(Unit) {
        installedApps = InstalledAppsLoader.loadLaunchableApps(context, excludeSelf = true)
        appsLoaded = true
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshStatuses()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val permListener = Shizuku.OnRequestPermissionResultListener { _, _ -> onRefreshStatuses() }
        val receivedListener = Shizuku.OnBinderReceivedListener { onRefreshStatuses() }
        val deadListener = Shizuku.OnBinderDeadListener { onRefreshStatuses() }
        runCatching {
            Shizuku.addRequestPermissionResultListener(permListener)
            Shizuku.addBinderReceivedListenerSticky(receivedListener)
            Shizuku.addBinderDeadListener(deadListener)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                Shizuku.removeRequestPermissionResultListener(permListener)
                Shizuku.removeBinderReceivedListener(receivedListener)
                Shizuku.removeBinderDeadListener(deadListener)
            }
        }
    }

    val savedShortcuts = remember(installedApps, settings.compatibilityShortcutPackages) {
        settings.compatibilityShortcutPackages.mapNotNull { pkg ->
            installedApps.firstOrNull { it.packageName == pkg }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "App compatibility", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    text = "Options for apps that show a compatibility warning.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Modify system settings dark navy-tinted card
            item {
                IslandCard(
                    backgroundColor = palette.navyCard,
                    border = BorderStroke(1.dp, palette.navyCardBorder),
                    cornerRadius = 24.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconBadge(
                                icon = Icons.Rounded.Settings,
                                size = 44.dp,
                                iconSize = 22.dp,
                                backgroundColor = palette.navyIconBadge,
                                iconTint = palette.accent,
                                cornerRadius = 14.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Modify system settings",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp
                                    ),
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Optional",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (statuses.writeSettingsGranted) {
                                    palette.statusGreenBg
                                } else {
                                    palette.statusRedBg
                                }
                            ) {
                                Text(
                                    text = if (statuses.writeSettingsGranted) "Granted" else "Off",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (statuses.writeSettingsGranted) {
                                        palette.statusGreen
                                    } else {
                                        palette.statusRed
                                    },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Turning this off may help with some banking warnings. The Island stays active.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary.copy(alpha = 0.92f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = palette.innerWarningBox
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WbSunny,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = "Some brightness controls may be unavailable when access is off.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        PrimaryPillButton(
                            text = "Manage access",
                            trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = { PermissionChecker.openWriteSettings(context) }
                        )
                    }
                }
            }

            // Pause Accessibility section
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Pause Accessibility",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Temporarily pause the Island when needed.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    IslandCard(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val manager = context.getSystemService(StatusBarManager::class.java)
                                val component = ComponentName(context, IslandTileService::class.java)
                                val icon = Icon.createWithResource(context, R.drawable.ic_qs_island)
                                manager?.requestAddTileService(
                                    component,
                                    context.getString(R.string.qs_tile_label),
                                    icon,
                                    ContextCompat.getMainExecutor(context)
                                ) { result ->
                                    if (result != StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED &&
                                        result != StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                                    ) {
                                        showTileDialog = true
                                    } else {
                                        Toast.makeText(
                                            context,
                                            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                                                "Quick Settings tile is already added."
                                            } else {
                                                "Quick Settings tile added."
                                            },
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            } else {
                                showTileDialog = true
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconBadge(
                                icon = if (settings.islandPaused) {
                                    Icons.Rounded.ToggleOff
                                } else {
                                    Icons.Rounded.ToggleOn
                                }
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Quick Settings tile",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Pause or resume from Quick Settings.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // App shortcuts section
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "App shortcuts",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                            color = palette.textPrimary
                        )
                        OutlinedPillActionButton(
                            text = "Add app",
                            leadingIcon = Icons.Rounded.Add,
                            onClick = { showAddAppDialog = true }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Open a saved app with Expressive Island paused. It resumes when you return Home.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Allow status notifications before opening an app.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    if (savedShortcuts.isEmpty()) {
                        IslandCard {
                            Text(
                                text = "Add an app to open it with Expressive Island paused.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)
                            )
                        }
                    } else {
                        IslandCard {
                            savedShortcuts.forEachIndexed { index, app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (!statuses.postNotificationsGranted &&
                                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                            ) {
                                                Toast.makeText(
                                                    context,
                                                    "Allow status notifications first to restore Expressive Island.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                notificationPermissionLauncher.launch(
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                )
                                                return@clickable
                                            }
                                            val launchIntent = context.packageManager
                                                .getLaunchIntentForPackage(app.packageName)
                                            if (launchIntent != null) {
                                                onTogglePaused(true, app.packageName)
                                                PauseNotificationManager.showPausedNotification(
                                                    context,
                                                    app.label
                                                )
                                                context.startActivity(launchIntent)
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    "Unable to launch ${app.label}.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(palette.iconBadge),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = app.label.take(1).uppercase(),
                                                color = palette.accent,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Tap to open paused",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textSecondary
                                        )
                                    }
                                    IconButton(onClick = { onRemoveShortcutPackage(app.packageName) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove shortcut",
                                            tint = palette.textSecondary
                                        )
                                    }
                                }
                                if (index < savedShortcuts.lastIndex) {
                                    IslandDivider(startIndent = 72.dp, endIndent = 18.dp)
                                }
                            }
                        }
                    }
                }
            }

            // Shizuku card
            item {
                val (shizukuText, shizukuDotColor) = when (statuses.shizukuStatus) {
                    ShizukuStatus.CONNECTED_AUTHORISED -> "Connected and authorised" to palette.statusGreen
                    ShizukuStatus.RUNNING_UNAUTHORISED -> "Running • Not authorised" to palette.statusAmber
                    ShizukuStatus.NOT_RUNNING -> "Not running" to palette.statusRed
                }
                IslandCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShizukuLogoBadge()
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Shizuku",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = shizukuText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IslandStatusDot(color = shizukuDotColor, size = 8.dp)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.accentSoft,
                            modifier = Modifier
                                .clickable {
                                    if (!PermissionChecker.openShizukuApp(context)) {
                                        Toast.makeText(
                                            context,
                                            "Shizuku app is not installed.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Status notifications card
            item {
                IslandCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = "Status notifications",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Show the pause status and Restore Expressive Island action.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (statuses.postNotificationsGranted) {
                                "Manage notifications"
                            } else {
                                "Allow notifications"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.accentSoft,
                            modifier = Modifier
                                .clickable {
                                    if (statuses.postNotificationsGranted) {
                                        PermissionChecker.openAppNotificationSettings(context)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    } else {
                                        PermissionChecker.openAppNotificationSettings(context)
                                    }
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }

            // Footer note
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Compatibility varies by app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showTileDialog) {
        AlertDialog(
            onDismissRequest = { showTileDialog = false },
            containerColor = palette.card,
            titleContentColor = palette.textPrimary,
            title = { Text("Quick Settings tile") },
            text = {
                Text(
                    text = "Swipe down twice, tap Edit, and drag the Expressive Island tile into your Quick Settings panel. You can also pause or resume right now below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val nextPaused = !settings.islandPaused
                        onTogglePaused(nextPaused, null)
                        if (nextPaused) {
                            PauseNotificationManager.showPausedNotification(context)
                        } else {
                            PauseNotificationManager.cancelPausedNotification(context)
                        }
                        showTileDialog = false
                    }
                ) {
                    Text(
                        text = if (settings.islandPaused) "Resume now" else "Pause now",
                        color = palette.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showTileDialog = false }) {
                    Text("Close", color = palette.textSecondary)
                }
            }
        )
    }

    if (showAddAppDialog) {
        val availableApps = remember(installedApps, settings.compatibilityShortcutPackages) {
            installedApps.filterNot { settings.compatibilityShortcutPackages.contains(it.packageName) }
        }
        AlertDialog(
            onDismissRequest = { showAddAppDialog = false },
            containerColor = palette.card,
            titleContentColor = palette.textPrimary,
            title = { Text("Add app shortcut") },
            text = {
                if (!appsLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = palette.accent)
                    }
                } else if (availableApps.isEmpty()) {
                    Text(
                        text = "All installed apps have already been added.",
                        color = palette.textSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                    ) {
                        items(availableApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onAddShortcutPackage(app.packageName)
                                        showAddAppDialog = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(palette.iconBadge),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(app.label.take(1).uppercase(), color = palette.accent)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddAppDialog = false }) {
                    Text("Close", color = palette.accent)
                }
            }
        )
    }
}
