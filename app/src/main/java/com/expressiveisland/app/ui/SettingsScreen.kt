package com.expressiveisland.app.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveisland.app.model.AppThemeMode
import com.expressiveisland.app.model.IslandSettings
import com.expressiveisland.app.ui.components.HalfCircleContrastBadge
import com.expressiveisland.app.ui.components.IconBadge
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandChevronRow
import com.expressiveisland.app.ui.components.IslandDivider
import com.expressiveisland.app.ui.components.IslandRadioIndicator
import com.expressiveisland.app.ui.components.IslandToggleRow
import com.expressiveisland.app.ui.components.IslandTopBar
import com.expressiveisland.app.ui.components.SectionHeader
import com.expressiveisland.app.ui.theme.IslandTheme
import com.expressiveisland.app.ui.theme.IslandTokens

@Composable
fun SettingsScreen(
    settings: IslandSettings,
    onBack: () -> Unit,
    onSelectAppTheme: (AppThemeMode) -> Unit,
    onTogglePureBlack: (Boolean) -> Unit,
    onOpenPro: () -> Unit,
    onOpenPositionSize: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenVisibility: () -> Unit,
    onOpenBurnInProtection: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenAppCompatibility: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    val palette = IslandTheme.palette
    var showThemeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Settings", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val proShape = RoundedCornerShape(24.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(proShape)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    IslandTokens.ProGradientStart,
                                    IslandTokens.ProGradientEnd
                                )
                            )
                        )
                        .clickable(onClick = onOpenPro)
                        .padding(1.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = proShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, Color(0xFF5D8BF4).copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                IslandTokens.ProIconStart,
                                                IslandTokens.ProIconEnd
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Expressive Island Pro",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Unlimited integrations and more",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD1D5DB)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = Color(0xFFD1D5DB),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(title = "APP APPEARANCE", modifier = Modifier.padding(horizontal = 0.dp))
                IslandCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showThemeDialog = true }
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconBadge(icon = Icons.Rounded.Smartphone)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App theme",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Choose light or dark appearance",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.iconBadge
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = settings.appTheme.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = palette.accent
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    IslandDivider()
                    IslandToggleRow(
                        title = "Pure black",
                        subtitle = "Use true black in dark mode",
                        checked = settings.pureBlack,
                        onCheckedChange = onTogglePureBlack,
                        leading = { HalfCircleContrastBadge() }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(title = "CUSTOMISATION", modifier = Modifier.padding(horizontal = 0.dp))
                IslandCard {
                    IslandChevronRow(
                        title = "Position & size",
                        subtitle = "Align the Island with your camera",
                        onClick = onOpenPositionSize,
                        leading = { IconBadge(icon = Icons.Rounded.Tune) }
                    )
                    IslandDivider()
                    IslandChevronRow(
                        title = "Appearance",
                        subtitle = "Style the Always On Capsule and expanded cards",
                        onClick = onOpenAppearance,
                        leading = { IconBadge(icon = Icons.Rounded.Palette) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "VISIBILITY & BEHAVIOUR",
                    modifier = Modifier.padding(horizontal = 0.dp)
                )
                IslandCard {
                    IslandChevronRow(
                        title = "Visibility",
                        subtitle = "Choose when the Island appears",
                        onClick = onOpenVisibility,
                        leading = { IconBadge(icon = Icons.Rounded.VisibilityOff) }
                    )
                    IslandDivider()
                    IslandChevronRow(
                        title = "Burn-in protection",
                        subtitle = settings.activeBurnInSubtitle,
                        onClick = onOpenBurnInProtection,
                        leading = { HalfCircleContrastBadge() }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "PERMISSIONS & COMPATIBILITY",
                    modifier = Modifier.padding(horizontal = 0.dp)
                )
                IslandCard {
                    IslandChevronRow(
                        title = "Permissions",
                        subtitle = "Review and manage access",
                        onClick = onOpenPermissions,
                        leading = { IconBadge(icon = Icons.Rounded.AccessibilityNew) }
                    )
                    IslandDivider()
                    IslandChevronRow(
                        title = "App compatibility",
                        subtitle = "Pause the Island for selected apps",
                        onClick = onOpenAppCompatibility,
                        leading = { IconBadge(icon = Icons.Rounded.Shield) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(title = "SUPPORT", modifier = Modifier.padding(horizontal = 0.dp))
                IslandCard {
                    IslandChevronRow(
                        title = "Diagnostics & support",
                        subtitle = "Service status and reports",
                        onClick = onOpenDiagnostics,
                        leading = { IconBadge(icon = Icons.Outlined.Info) }
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = palette.card,
            titleContentColor = palette.textPrimary,
            title = { Text("App theme", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectAppTheme(mode)
                                    showThemeDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IslandRadioIndicator(selected = settings.appTheme == mode)
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = palette.accent)
                }
            }
        )
    }
}
