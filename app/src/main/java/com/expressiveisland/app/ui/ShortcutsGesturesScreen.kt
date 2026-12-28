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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.expressiveisland.app.gestures.GestureAction
import com.expressiveisland.app.gestures.GestureActionExecutor
import com.expressiveisland.app.model.IslandSettings
import com.expressiveisland.app.ui.components.IconBadge
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandDivider
import com.expressiveisland.app.ui.components.IslandRadioIndicator
import com.expressiveisland.app.ui.components.IslandToggleRow
import com.expressiveisland.app.ui.components.IslandTopBar
import com.expressiveisland.app.ui.components.SectionHeader
import com.expressiveisland.app.ui.theme.IslandTheme

private enum class GestureSlot(val title: String) {
    SINGLE_TAP("Single tap"),
    DOUBLE_TAP("Double tap"),
    LONG_PRESS("Press & hold")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortcutsGesturesScreen(
    settings: IslandSettings,
    onBack: () -> Unit,
    onSelectSingleTap: (GestureAction) -> Unit,
    onSelectDoubleTap: (GestureAction) -> Unit,
    onSelectLongPress: (GestureAction) -> Unit,
    onToggleSwipeUpToDismiss: (Boolean) -> Unit,
    onToggleSwipeHorizontalSwitch: (Boolean) -> Unit,
    onToggleHapticFeedback: (Boolean) -> Unit,
    onOpenAppCompatibility: () -> Unit
) {
    val palette = IslandTheme.palette
    val context = LocalContext.current
    var activePickerSlot by remember { mutableStateOf<GestureSlot?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Shortcuts & Gestures", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Customise how the floating Expressive Island capsule responds to taps and swipes.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item {
                SectionHeader(title = "CAPSULE GESTURES", modifier = Modifier.padding(horizontal = 4.dp))
                IslandCard {
                    GesturePickerRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "Single tap",
                        selectedAction = settings.singleTapAction,
                        onClick = { activePickerSlot = GestureSlot.SINGLE_TAP }
                    )
                    IslandDivider(startIndent = 78.dp, endIndent = 18.dp)
                    GesturePickerRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "Double tap",
                        selectedAction = settings.doubleTapAction,
                        onClick = { activePickerSlot = GestureSlot.DOUBLE_TAP }
                    )
                    IslandDivider(startIndent = 78.dp, endIndent = 18.dp)
                    GesturePickerRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "Press & hold",
                        selectedAction = settings.longPressAction,
                        onClick = { activePickerSlot = GestureSlot.LONG_PRESS }
                    )
                }
            }

            item {
                SectionHeader(title = "SWIPE GESTURES", modifier = Modifier.padding(horizontal = 4.dp))
                IslandCard {
                    IslandToggleRow(
                        title = "Swipe up to dismiss",
                        subtitle = "Collapse expanded cards or dismiss the active notification.",
                        checked = settings.swipeUpToDismiss,
                        onCheckedChange = {
                            if (settings.hapticFeedbackEnabled) GestureActionExecutor.triggerHaptic(context)
                            onToggleSwipeUpToDismiss(it)
                        },
                        leading = { IconBadge(icon = Icons.Rounded.SwipeUp) }
                    )
                    IslandDivider(startIndent = 78.dp, endIndent = 18.dp)
                    IslandToggleRow(
                        title = "Swipe left/right to switch activities",
                        subtitle = "Cycle between active music, timers, calls, and notifications.",
                        checked = settings.swipeHorizontalSwitch,
                        onCheckedChange = {
                            if (settings.hapticFeedbackEnabled) GestureActionExecutor.triggerHaptic(context)
                            onToggleSwipeHorizontalSwitch(it)
                        },
                        leading = { IconBadge(icon = Icons.Rounded.SwipeLeft) }
                    )
                }
            }

            item {
                SectionHeader(title = "FEEDBACK", modifier = Modifier.padding(horizontal = 4.dp))
                IslandCard {
                    IslandToggleRow(
                        title = "Haptic feedback",
                        subtitle = "Subtle click or buzz when triggering capsule gestures.",
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) GestureActionExecutor.triggerHaptic(context)
                            onToggleHapticFeedback(enabled)
                        },
                        leading = { IconBadge(icon = Icons.Rounded.Vibration) }
                    )
                }
            }

            item {
                IslandCard(onClick = onOpenAppCompatibility) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconBadge(icon = Icons.Rounded.Shield)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App compatibility shortcuts",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Open saved apps with Expressive Island paused.",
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
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    activePickerSlot?.let { slot ->
        val currentSelection = when (slot) {
            GestureSlot.SINGLE_TAP -> settings.singleTapAction
            GestureSlot.DOUBLE_TAP -> settings.doubleTapAction
            GestureSlot.LONG_PRESS -> settings.longPressAction
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { activePickerSlot = null },
            sheetState = sheetState,
            containerColor = palette.card,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = "${slot.title} action",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    items(GestureAction.entries) { action ->
                        val isSelected = action == currentSelection
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (settings.hapticFeedbackEnabled) {
                                        GestureActionExecutor.triggerHaptic(context)
                                    }
                                    when (slot) {
                                        GestureSlot.SINGLE_TAP -> onSelectSingleTap(action)
                                        GestureSlot.DOUBLE_TAP -> onSelectDoubleTap(action)
                                        GestureSlot.LONG_PRESS -> onSelectLongPress(action)
                                    }
                                    activePickerSlot = null
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconBadge(
                                icon = actionIcon(action),
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = action.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = action.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            IslandRadioIndicator(selected = isSelected, size = 22.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GesturePickerRow(
    icon: ImageVector,
    title: String,
    selectedAction: GestureAction,
    onClick: () -> Unit
) {
    val palette = IslandTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = selectedAction.displayName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.accent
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

private fun actionIcon(action: GestureAction): ImageVector = when (action) {
    GestureAction.EXPAND_COLLAPSE -> Icons.Rounded.UnfoldMore
    GestureAction.OPEN_SOURCE_APP -> Icons.AutoMirrored.Rounded.OpenInNew
    GestureAction.PLAY_PAUSE_MEDIA -> Icons.Rounded.PlayArrow
    GestureAction.NEXT_TRACK -> Icons.Rounded.SkipNext
    GestureAction.TOGGLE_FLASHLIGHT -> Icons.Rounded.FlashlightOn
    GestureAction.TAKE_SCREENSHOT -> Icons.Rounded.Screenshot
    GestureAction.LOCK_SCREEN -> Icons.Rounded.Lock
    GestureAction.OPEN_NOTIFICATIONS -> Icons.Rounded.NotificationsActive
    GestureAction.TOGGLE_DND -> Icons.Rounded.DoNotDisturbOn
    GestureAction.NONE -> Icons.Rounded.Block
}
