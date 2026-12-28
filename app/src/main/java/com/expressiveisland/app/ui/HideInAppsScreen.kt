package com.expressiveisland.app.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveisland.app.model.InstalledAppInfo
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandDivider
import com.expressiveisland.app.ui.components.IslandSwitch
import com.expressiveisland.app.ui.components.IslandTopBar
import com.expressiveisland.app.ui.components.SectionHeader
import com.expressiveisland.app.ui.theme.IslandTheme
import com.expressiveisland.app.util.InstalledAppsLoader

@Composable
fun HideInAppsScreen(
    hiddenPackages: Set<String>,
    onBack: () -> Unit,
    onToggleAppHidden: (packageName: String, hidden: Boolean) -> Unit,
    onSetAllHidden: (packages: Set<String>) -> Unit
) {
    val palette = IslandTheme.palette
    val context = LocalContext.current
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        isLoading = true
        installedApps = InstalledAppsLoader.loadLaunchableApps(context, excludeSelf = true)
        isLoading = false
    }

    val filteredApps = remember(installedApps, searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            installedApps
        } else {
            installedApps.filter { app ->
                app.label.contains(trimmed, ignoreCase = true) ||
                    app.packageName.contains(trimmed, ignoreCase = true)
            }
        }
    }

    val allInstalledPackageNames = remember(installedApps) {
        installedApps.map { it.packageName }.toSet()
    }
    val allHidden = allInstalledPackageNames.isNotEmpty() &&
        allInstalledPackageNames.all { hiddenPackages.contains(it) }
    val hiddenCount = remember(installedApps, hiddenPackages) {
        if (installedApps.isEmpty()) {
            hiddenPackages.size
        } else {
            installedApps.count { hiddenPackages.contains(it.packageName) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Hide in selected apps", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        ) {
            item(key = "subtitle") {
                Text(
                    text = "Expressive Island stays hidden while these apps are in use.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            item(key = "master_toggle") {
                IslandCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLoading && allInstalledPackageNames.isNotEmpty()) {
                                if (allHidden) {
                                    onSetAllHidden(emptySet())
                                } else {
                                    onSetAllHidden(allInstalledPackageNames)
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hide in all apps",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Select or clear all apps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        IslandSwitch(
                            checked = allHidden,
                            enabled = !isLoading && allInstalledPackageNames.isNotEmpty(),
                            onCheckedChange = { hideAll ->
                                if (hideAll) {
                                    onSetAllHidden(allInstalledPackageNames)
                                } else {
                                    onSetAllHidden(emptySet())
                                }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            item(key = "search_bar") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = palette.card
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search applications...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textSecondary
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = palette.textPrimary
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            item(key = "section_header") {
                SectionHeader(
                    title = "APPLICATIONS",
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    trailing = {
                        Text(
                            text = "$hiddenCount hidden",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.accentSoft
                        )
                    }
                )
            }

            if (isLoading) {
                item(key = "loading") {
                    IslandCard {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            } else if (filteredApps.isEmpty()) {
                item(key = "empty") {
                    IslandCard {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "No launchable apps found."
                                } else {
                                    "No applications match \"$searchQuery\"."
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else {
                // Virtualized items styled seamlessly as a single rounded grouped card
                itemsIndexed(
                    items = filteredApps,
                    key = { _, app -> app.packageName }
                ) { index, app ->
                    val isFirst = index == 0
                    val isLast = index == filteredApps.lastIndex
                    val topRadius = if (isFirst) 24.dp else 0.dp
                    val bottomRadius = if (isLast) 24.dp else 0.dp
                    val isHidden = hiddenPackages.contains(app.packageName)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(
                            topStart = topRadius,
                            topEnd = topRadius,
                            bottomStart = bottomRadius,
                            bottomEnd = bottomRadius
                        ),
                        color = palette.card
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleAppHidden(app.packageName, !isHidden) }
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
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.accent
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isHidden) "Hidden" else "Allowed",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                IslandSwitch(
                                    checked = isHidden,
                                    onCheckedChange = { checked ->
                                        onToggleAppHidden(app.packageName, checked)
                                    }
                                )
                            }
                            if (!isLast) {
                                IslandDivider(startIndent = 74.dp, endIndent = 18.dp)
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
