package com.expressiveisland.app.ui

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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.expressiveisland.app.model.BurnInLevel
import com.expressiveisland.app.ui.components.HalfCircleContrastBadge
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandDivider
import com.expressiveisland.app.ui.components.IslandRadioIndicator
import com.expressiveisland.app.ui.components.IslandSwitch
import com.expressiveisland.app.ui.components.IslandTopBar
import com.expressiveisland.app.ui.components.SectionHeader
import com.expressiveisland.app.ui.theme.IslandTheme

@Composable
fun BurnInProtectionScreen(
    enabled: Boolean,
    selectedLevel: BurnInLevel,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectLevel: (BurnInLevel) -> Unit
) {
    val palette = IslandTheme.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Burn-in protection", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                IslandCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleEnabled(!enabled) }
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HalfCircleContrastBadge()
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Adaptive burn-in protection",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Gradually dims persistent Expressive Island content to help reduce OLED pixel wear.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        IslandSwitch(
                            checked = enabled,
                            onCheckedChange = onToggleEnabled
                        )
                    }
                }
            }

            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "PROTECTION LEVEL",
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                    IslandCard(
                        modifier = Modifier
                            .alpha(if (enabled) 1f else 0.5f)
                            .selectableGroup()
                    ) {
                        BurnInLevel.entries.forEachIndexed { index, level ->
                            val isSelected = selectedLevel == level
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = isSelected,
                                        enabled = enabled,
                                        role = Role.RadioButton,
                                        onClick = { onSelectLevel(level) }
                                    )
                                    .padding(horizontal = 20.dp, vertical = 20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IslandRadioIndicator(selected = isSelected)
                                Spacer(modifier = Modifier.width(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = level.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = level.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            if (index < BurnInLevel.entries.lastIndex) {
                                IslandDivider(startIndent = 64.dp, endIndent = 20.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
