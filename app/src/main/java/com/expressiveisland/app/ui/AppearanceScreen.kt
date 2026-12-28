package com.expressiveisland.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expressiveisland.app.model.BounceIntensity
import com.expressiveisland.app.model.IslandSettings
import com.expressiveisland.app.service.IslandEventBus
import com.expressiveisland.app.ui.components.CapsuleOutlineBadge
import com.expressiveisland.app.ui.components.CapsulePreviewState
import com.expressiveisland.app.ui.components.ExpandedMediaPlayerCard
import com.expressiveisland.app.ui.components.ExpressiveCapsulePreview
import com.expressiveisland.app.ui.components.IconBadge
import com.expressiveisland.app.ui.components.IslandCard
import com.expressiveisland.app.ui.components.IslandDivider
import com.expressiveisland.app.ui.components.IslandDottedSlider
import com.expressiveisland.app.ui.components.IslandToggleRow
import com.expressiveisland.app.ui.components.IslandTopBar
import com.expressiveisland.app.ui.components.SectionHeader
import com.expressiveisland.app.ui.components.SegmentedPillSelector
import com.expressiveisland.app.ui.components.openAudioOutputSwitcher
import com.expressiveisland.app.ui.theme.IslandMotion
import com.expressiveisland.app.ui.theme.IslandTheme
import com.expressiveisland.app.ui.theme.expressivePressScale
import com.expressiveisland.app.util.BurnInController
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val SwatchHexColors = listOf("#4285FF", "#64B5F6", "#22C55E", "#A855F7", "#F59E0B", "#EF4444")

@Composable
fun AppearanceScreen(
    settings: IslandSettings,
    onBack: () -> Unit,
    onToggleAlwaysOnCapsule: (Boolean) -> Unit,
    onCapsuleWidthChange: (Int) -> Unit,
    onBounceIntensityChange: (BounceIntensity) -> Unit,
    onToggleOutline: (Boolean) -> Unit,
    onOutlineThicknessChange: (Int) -> Unit,
    onOutlineColorChange: (String) -> Unit,
    onToggleAnimatedHighlight: (Boolean) -> Unit,
    onHighlightColorChange: (String) -> Unit,
    onCornerRadiusChange: (Int) -> Unit
) {
    val palette = IslandTheme.palette
    val liveMedia by IslandEventBus.activeMedia.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var colorDialogTarget by remember { mutableStateOf<String?>(null) }
    var previewState by remember { mutableStateOf(CapsulePreviewState.IDLE) }

    var isPlayingSample by remember { mutableStateOf(false) }
    var sampleProgress by remember { mutableFloatStateOf(0.50f) }

    LaunchedEffect(liveMedia, isPlayingSample) {
        if (liveMedia == null) {
            while (isPlayingSample) {
                delay(100L)
                sampleProgress = (sampleProgress + 0.004f).let { if (it > 1f) 0f else it }
            }
        }
    }

    // Live idle timer so users can observe adaptive burn-in dimming on the capsule preview
    var elapsedIdleMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(settings.burnInEnabled, settings.burnInLevel, previewState) {
        elapsedIdleMs = 0L
        while (previewState == CapsulePreviewState.IDLE) {
            delay(1_000L)
            elapsedIdleMs += 1_000L
        }
    }
    val previewAlpha = BurnInController.computeAlpha(
        enabled = settings.burnInEnabled && previewState == CapsulePreviewState.IDLE,
        level = settings.burnInLevel,
        idleMillis = elapsedIdleMs
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IslandTopBar(title = "Appearance", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            SegmentedPillSelector(
                options = listOf("Always On Capsule", "Expanded cards"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )
            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(
                        initialOffsetX = { if (forward) it / 5 else -it / 5 },
                        animationSpec = tween(280, easing = IslandMotion.EmphasizedDecelerate)
                    ) + fadeIn(tween(200)))
                        .togetherWith(
                            slideOutHorizontally(
                                targetOffsetX = { if (forward) -it / 6 else it / 6 },
                                animationSpec = tween(220, easing = IslandMotion.EmphasizedAccelerate)
                            ) + fadeOut(tween(140))
                        )
                },
                label = "appearanceTabSwitch"
            ) { tab ->
                if (tab == 0) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            IslandCard {
                                IslandToggleRow(
                                    title = "Always On Capsule",
                                    subtitle = "Keep the Island visible between activities",
                                    checked = settings.alwaysOnCapsule,
                                    onCheckedChange = onToggleAlwaysOnCapsule,
                                    leading = { CapsuleOutlineBadge() }
                                )
                            }
                        }

                        item {
                            IslandCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 18.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "PREVIEW",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.sectionLabel
                                        )
                                        Text(
                                            text = if (settings.burnInEnabled && previewAlpha.isDimmed) {
                                                "Dimming (${settings.burnInLevel.displayName})"
                                            } else {
                                                "Tap pill to preview unlock"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentSoft
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(22.dp))
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val strokeColor = parseHexColor(settings.outlineColorHex)
                                        val highlightColor = parseHexColor(settings.highlightColorHex)
                                        ExpressiveCapsulePreview(
                                            state = previewState,
                                            baseWidthDp = settings.capsuleWidthDp,
                                            outlineEnabled = settings.outlineEnabled,
                                            outlineThicknessDp = settings.outlineThicknessDp,
                                            outlineColor = strokeColor,
                                            animatedHighlight = settings.animatedHighlight,
                                            highlightColor = highlightColor,
                                            contentAlpha = previewAlpha.contentAlpha,
                                            effectAlpha = previewAlpha.effectAlpha,
                                            bounceIntensity = settings.bounceIntensity,
                                            onClick = {
                                                elapsedIdleMs = 0L
                                                previewState = if (previewState == CapsulePreviewState.UNLOCK) {
                                                    CapsulePreviewState.IDLE
                                                } else {
                                                    CapsulePreviewState.UNLOCK
                                                }
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            CapsulePreviewState.IDLE,
                                            CapsulePreviewState.UNLOCK,
                                            CapsulePreviewState.MEDIA,
                                            CapsulePreviewState.CHARGING,
                                            CapsulePreviewState.BLUETOOTH,
                                            CapsulePreviewState.CALL,
                                            CapsulePreviewState.TIMER
                                        ).forEach { chipState ->
                                            val active = previewState == chipState
                                            Surface(
                                                modifier = Modifier
                                                    .expressivePressScale(0.92f)
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { previewState = chipState },
                                                shape = RoundedCornerShape(50),
                                                color = if (active) palette.accent else palette.iconBadge
                                            ) {
                                                Text(
                                                    text = chipState.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp
                                                    ),
                                                    color = if (active) palette.onAccent else palette.textPrimary,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            IslandCard {
                                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Capsule width",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${settings.capsuleWidthDp} dp",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    IslandDottedSlider(
                                        value = settings.capsuleWidthDp.toFloat(),
                                        valueRange = 72f..160f,
                                        steps = 7,
                                        onValueChange = { onCapsuleWidthChange(it.roundToInt()) }
                                    )
                                }
                            }
                        }

                        item {
                            BounceIntensityCard(
                                selected = settings.bounceIntensity,
                                onSelect = onBounceIntensityChange
                            )
                        }

                        item {
                            SectionHeader(title = "OUTLINE", modifier = Modifier.padding(horizontal = 0.dp))
                            IslandCard {
                                IslandToggleRow(
                                    title = "Outline",
                                    subtitle = "Show a subtle ring around the capsule",
                                    checked = settings.outlineEnabled,
                                    onCheckedChange = onToggleOutline,
                                    leading = { CapsuleOutlineBadge() }
                                )
                                IslandDivider()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (settings.outlineEnabled) 1f else 0.55f)
                                        .padding(horizontal = 20.dp, vertical = 16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Thickness",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${settings.outlineThicknessDp} dp",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    IslandDottedSlider(
                                        value = settings.outlineThicknessDp.toFloat(),
                                        valueRange = 1f..6f,
                                        steps = 4,
                                        enabled = settings.outlineEnabled,
                                        onValueChange = { onOutlineThicknessChange(it.roundToInt()) }
                                    )
                                }
                                IslandDivider()
                                ColorSwatchRow(
                                    title = "Colour",
                                    hex = settings.outlineColorHex,
                                    enabled = settings.outlineEnabled,
                                    onClick = { colorDialogTarget = "outline" }
                                )
                            }
                        }

                        item {
                            SectionHeader(title = "HIGHLIGHT", modifier = Modifier.padding(horizontal = 0.dp))
                            IslandCard {
                                IslandToggleRow(
                                    title = "Animated highlight",
                                    subtitle = "Move a highlight around the outline",
                                    checked = settings.animatedHighlight,
                                    onCheckedChange = onToggleAnimatedHighlight,
                                    leading = { IconBadge(icon = Icons.Rounded.AutoAwesome) }
                                )
                                IslandDivider()
                                ColorSwatchRow(
                                    title = "Highlight colour",
                                    hex = settings.highlightColorHex,
                                    enabled = settings.animatedHighlight,
                                    onClick = { colorDialogTarget = "highlight" }
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "These settings apply to the Always On Capsule.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                } else {
                    val context = LocalContext.current
                    val smoothRadius by animateDpAsState(
                        targetValue = settings.expandedCardCornerRadiusDp.dp,
                        animationSpec = IslandMotion.spatialSpring(),
                        label = "expandedCornerRadius"
                    )
                    val media = liveMedia
                    val previewDurationMs = 154_000L // 2:34 sample track -> 1:17 / -1:17 at 50%

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Text(
                                text = if (media != null) "LIVE MEDIA SESSION" else "PREVIEW",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (media != null) palette.statusGreen else palette.sectionLabel,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            ExpandedMediaPlayerCard(
                                title = media?.title ?: "Midnight Drive",
                                artist = media?.artist?.ifBlank { media.packageName } ?: "Sample artist",
                                albumArt = media?.albumArt,
                                isPlaying = media?.isPlaying ?: isPlayingSample,
                                positionMs = media?.positionMs ?: (previewDurationMs * sampleProgress).toLong(),
                                durationMs = media?.durationMs ?: previewDurationMs,
                                updatedAtElapsedMs = media?.updatedAtElapsedMs ?: android.os.SystemClock.elapsedRealtime(),
                                playbackSpeed = media?.playbackSpeed ?: 1f,
                                cornerRadiusDp = smoothRadius,
                                onPlayPause = {
                                    if (media != null) {
                                        IslandEventBus.toggleMediaPlayPause()
                                    } else {
                                        isPlayingSample = !isPlayingSample
                                    }
                                },
                                onPrevious = {
                                    if (media != null) {
                                        IslandEventBus.skipToPrevious()
                                    } else {
                                        sampleProgress = (sampleProgress - 0.15f).coerceAtLeast(0f)
                                    }
                                },
                                onNext = {
                                    if (media != null) {
                                        IslandEventBus.skipToNext()
                                    } else {
                                        sampleProgress = (sampleProgress + 0.15f).coerceAtMost(1f)
                                    }
                                },
                                onSeekTo = { targetMs ->
                                    if (media != null) {
                                        IslandEventBus.seekTo(targetMs)
                                    } else {
                                        sampleProgress = (targetMs.toFloat() / previewDurationMs.toFloat()).coerceIn(0f, 1f)
                                    }
                                },
                                onOpenSourceOrOutput = {
                                    if (media != null) {
                                        IslandEventBus.openActiveMediaApp()
                                    } else {
                                        openAudioOutputSwitcher(context)
                                    }
                                },
                                onHeaderClick = {
                                    if (media != null) IslandEventBus.openActiveMediaApp()
                                }
                            )
                        }

                        item {
                            IslandCard {
                                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Corner radius",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${settings.expandedCardCornerRadiusDp} dp",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    IslandDottedSlider(
                                        value = settings.expandedCardCornerRadiusDp.toFloat(),
                                        valueRange = 16f..48f,
                                        onValueChange = { onCornerRadiusChange(it.roundToInt()) }
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Applies to all expanded cards.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Reset to default",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accentSoft,
                                        modifier = Modifier
                                            .clickable { onCornerRadiusChange(48) }
                                            .padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        item {
                            BounceIntensityCard(
                                selected = settings.bounceIntensity,
                                onSelect = onBounceIntensityChange
                            )
                        }
                    }
                }
            }
        }
    }

    colorDialogTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { colorDialogTarget = null },
            containerColor = palette.card,
            titleContentColor = palette.textPrimary,
            title = { Text(if (target == "outline") "Outline colour" else "Highlight colour") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SwatchHexColors.forEach { hex ->
                        val color = parseHexColor(hex)
                        val selectedHex = if (target == "outline") {
                            settings.outlineColorHex
                        } else {
                            settings.highlightColorHex
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .expressivePressScale(0.88f)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selectedHex.equals(hex, ignoreCase = true)) 3.dp else 0.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                )
                                .clickable {
                                    if (target == "outline") {
                                        onOutlineColorChange(hex)
                                    } else {
                                        onHighlightColorChange(hex)
                                    }
                                    colorDialogTarget = null
                                }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { colorDialogTarget = null }) {
                    Text("Close", color = palette.accent)
                }
            }
        )
    }
}

@Composable
private fun ColorSwatchRow(
    title: String,
    hex: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = IslandTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = Icons.Rounded.Palette)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = hex.uppercase(),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(parseHexColor(hex))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun formatSeconds(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "$m:${s.toString().padStart(2, '0')}"
}

@Composable
private fun BounceIntensityCard(
    selected: BounceIntensity,
    onSelect: (BounceIntensity) -> Unit
) {
    val palette = IslandTheme.palette
    val entries = BounceIntensity.entries
    val selectedIndex = entries.indexOf(selected).coerceIn(0, entries.lastIndex)

    IslandCard {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bounce Intensity",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = selected.displayName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.accentSoft
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = selected.description,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            IslandDottedSlider(
                value = selectedIndex.toFloat(),
                valueRange = 0f..entries.lastIndex.toFloat(),
                steps = 1,
                onValueChange = { raw ->
                    val idx = raw.roundToInt().coerceIn(0, entries.lastIndex)
                    onSelect(entries[idx])
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                entries.forEach { level ->
                    val active = level == selected
                    Text(
                        text = level.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        ),
                        color = if (active) palette.accent else palette.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelect(level) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

private fun parseHexColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }
        .getOrDefault(Color(0xFF4285FF))
