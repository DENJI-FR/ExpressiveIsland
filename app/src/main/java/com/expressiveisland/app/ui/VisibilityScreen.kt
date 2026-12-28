package com.expressiveisland.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.expressiveisland.app.model.IslandSettings
import com.expressiveisland.app.ui.components.IconBadge
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandChevronRow
import com.expressiveisland.app.ui.components.IslandDivider
import com.expressiveisland.app.ui.components.IslandToggleRow
import com.expressiveisland.app.ui.components.IslandTopBar
import com.expressiveisland.app.ui.components.SectionHeader
import com.expressiveisland.app.ui.theme.IslandTheme

@Composable
fun VisibilityScreen(
    settings: IslandSettings,
    onBack: () -> Unit,
    onOpenHideInApps: () -> Unit,
    onToggleHideActivityInOwnApp: (Boolean) -> Unit,
    onToggleHideInStreamingApps: (Boolean) -> Unit,
    onToggleShowOnLockScreen: (Boolean) -> Unit
) {
    val palette = IslandTheme.palette
    val hiddenCount = settings.hiddenPackages.size
    val selectionSummary = when (hiddenCount) {
        0 -> "No apps selected"
        1 -> "1 app selected"
        else -> "$hiddenCount apps selected"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Visibility", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(title = "IN APPS", modifier = Modifier.padding(horizontal = 0.dp))
                IslandCard {
                    IslandChevronRow(
                        title = "Hide in selected apps",
                        subtitle = "Choose apps where the Island stays hidden",
                        onClick = onOpenHideInApps,
                        leading = { IconBadge(icon = Icons.Rounded.VisibilityOff) },
                        extraBottomContent = {
                            Text(
                                text = selectionSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hiddenCount > 0) palette.accentSoft else palette.textSecondary
                            )
                        }
                    )
                    IslandDivider()
                    IslandToggleRow(
                        title = "Hide activity in its own app",
                        subtitle = "Hide music controls while your music app is open. Other activities can still appear.",
                        checked = settings.hideActivityInOwnApp,
                        onCheckedChange = onToggleHideActivityInOwnApp,
                        leading = { IconBadge(icon = Icons.Rounded.VisibilityOff) }
                    )
                    IslandDivider()
                    IslandToggleRow(
                        title = "Hide in streaming apps",
                        subtitle = "Hide the Island in supported video streaming apps.",
                        checked = settings.hideInStreamingApps,
                        onCheckedChange = onToggleHideInStreamingApps,
                        leading = { IconBadge(icon = Icons.Rounded.VisibilityOff) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(title = "LOCK SCREEN", modifier = Modifier.padding(horizontal = 0.dp))
                IslandCard {
                    IslandToggleRow(
                        title = "Show on lock screen",
                        subtitle = "Allow the Island to appear while your phone is locked.",
                        checked = settings.showOnLockScreen,
                        onCheckedChange = onToggleShowOnLockScreen,
                        leading = { IconBadge(icon = Icons.Rounded.Smartphone) }
                    )
                }
            }
        }
    }
}
