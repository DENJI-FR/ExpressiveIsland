package com.expressiveisland.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveisland.app.model.AllPermissionStatuses
import com.expressiveisland.app.model.IslandSettings
import com.expressiveisland.app.ui.components.IconBadge
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandChevronRow
import com.expressiveisland.app.ui.components.IslandStatusDot
import com.expressiveisland.app.ui.theme.IslandMotion
import com.expressiveisland.app.ui.theme.IslandTheme
import com.expressiveisland.app.ui.theme.expressivePressScale
import com.expressiveisland.app.ui.theme.expressiveStaggeredEntry

@Composable
fun HomeScreen(
    settings: IslandSettings,
    permissions: AllPermissionStatuses,
    onToggleMaster: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSupportedApps: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenShortcuts: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    val palette = IslandTheme.palette
    val isActive = settings.masterEnabled && !settings.islandPaused
    val statusColor = when {
        !permissions.isReady -> palette.statusRed
        settings.islandPaused -> palette.statusAmber
        !settings.masterEnabled -> palette.textSecondary
        else -> palette.statusGreen
    }
    val statusLabel = when {
        !permissions.isReady -> "Setup required"
        settings.islandPaused -> "Paused"
        !settings.masterEnabled -> "Disabled"
        else -> "Ready"
    }
    val statusDetail = when {
        !permissions.isReady -> "Tap to review Accessibility & Notification access."
        settings.islandPaused -> "Temporarily paused. Tap Master Switch or Quick Settings tile to resume."
        !settings.masterEnabled -> "Expressive Island is turned off."
        else -> "Listening for supported apps..."
    }

    val powerButtonColor by animateColorAsState(
        targetValue = if (isActive) palette.statusGreen else Color(0xFF2B303A),
        animationSpec = IslandMotion.effectsSpring(),
        label = "masterPowerColor"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "homePulse")
    val dotPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = IslandMotion.EmphasizedStandard),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotPulse"
    )

    val rippleProgress = remember { Animatable(1f) }
    val switchBounce = remember { Animatable(1f) }
    LaunchedEffect(isActive) {
        rippleProgress.snapTo(0f)
        switchBounce.snapTo(0.88f)
        switchBounce.animateTo(1f, animationSpec = IslandMotion.bouncyCapsuleSpring())
        rippleProgress.animateTo(1f, animationSpec = tween(680, easing = IslandMotion.EmphasizedDecelerate))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .expressiveStaggeredEntry(0)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Expressive\nIsland",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary,
                    lineHeight = 38.sp
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.expressivePressScale(pressedScale = 0.88f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        item {
            IslandCard(
                modifier = Modifier.expressiveStaggeredEntry(1),
                onClick = if (!permissions.isReady) onOpenPermissions else null
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (permissions.isReady && isActive) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .graphicsLayer {
                                            scaleX = dotPulse * 1.45f
                                            scaleY = dotPulse * 1.45f
                                            alpha = (1.35f - dotPulse).coerceIn(0f, 0.45f)
                                        }
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                            }
                            IslandStatusDot(color = statusColor, size = 10.dp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                            color = statusColor
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusDetail,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary
                    )
                }
            }
        }

        item {
            IslandCard(modifier = Modifier.expressiveStaggeredEntry(2)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Master Switch:",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Box(
                        modifier = Modifier.size(174.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (isActive) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.statusGreen.copy(alpha = 0.28f * (0.9f + 0.1f * dotPulse)),
                                            palette.statusGreen.copy(alpha = 0.08f),
                                            Color.Transparent
                                        )
                                    )
                                )
                            }
                            val p = rippleProgress.value
                            if (p < 0.99f) {
                                val ringColor = if (isActive) palette.statusGreen else palette.textSecondary
                                drawCircle(
                                    color = ringColor.copy(alpha = (1f - p) * 0.5f),
                                    radius = size.minDimension * (0.28f + 0.22f * p),
                                    style = Stroke(width = (3.5f * (1f - p) + 0.5f).dp.toPx())
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .graphicsLayer {
                                    scaleX = switchBounce.value
                                    scaleY = switchBounce.value
                                }
                                .expressivePressScale(pressedScale = 0.90f)
                                .clip(CircleShape)
                                .background(powerButtonColor)
                                .clickable(
                                    role = Role.Switch,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    onToggleMaster(!settings.masterEnabled || settings.islandPaused)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = "Toggle Expressive Island",
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Enable/Disable Expressive Island",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary
                    )
                }
            }
        }

        item {
            IslandCard(modifier = Modifier.expressiveStaggeredEntry(3)) {
                IslandChevronRow(
                    title = "Supported Apps",
                    subtitle = "Manage integrations and customise their order.",
                    onClick = onOpenSupportedApps,
                    leading = { IconBadge(icon = Icons.Rounded.Apps) }
                )
            }
        }

        item {
            IslandCard(modifier = Modifier.expressiveStaggeredEntry(4)) {
                IslandChevronRow(
                    title = "Notifications",
                    subtitle = "Incoming app notifications",
                    onClick = onOpenNotifications,
                    leading = { IconBadge(icon = Icons.Rounded.Notifications) }
                )
            }
        }

        item {
            IslandCard(modifier = Modifier.expressiveStaggeredEntry(5)) {
                IslandChevronRow(
                    title = "Shortcuts & Gestures",
                    subtitle = "Open apps and controls with capsule gestures",
                    onClick = onOpenShortcuts,
                    leading = { IconBadge(icon = Icons.Rounded.AccessibilityNew) }
                )
            }
        }
    }
}
