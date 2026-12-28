package com.expressiveisland.app.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOff
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveisland.app.gestures.GestureAction
import com.expressiveisland.app.gestures.GestureActionExecutor
import com.expressiveisland.app.gestures.GestureActionExecutor.HapticKind
import com.expressiveisland.app.model.BounceIntensity
import com.expressiveisland.app.service.IslandEvent
import com.expressiveisland.app.service.IslandEventBus
import com.expressiveisland.app.service.IslandState
import com.expressiveisland.app.service.NavDirection
import com.expressiveisland.app.service.RemoteInputReplyAction
import com.expressiveisland.app.service.SystemFeedbackKind
import com.expressiveisland.app.ui.components.ExpandedMediaPlayerCard
import com.expressiveisland.app.ui.components.openAudioOutputSwitcher
import com.expressiveisland.app.ui.theme.IslandMotion
import com.expressiveisland.app.ui.theme.IslandTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 3-state ultra-bouncy spring morphing engine (IDLE, COMPACT, EXPANDED):
 * - Single SizeTransform source of truth so width/height/corner never fight or clip vertically
 * - Stable contentKey prevents AnimatedContent crossfading/ghosting on live progress/metadata updates
 * - Realistic centered dimensions: IDLE 36-48dp x 28-32dp, COMPACT 160-260dp x 36dp, EXPANDED 92% (max 380dp) x wrapContentHeight
 * - Infinite animations and clock coroutines pause completely when idle, collapsed, or screen off
 * - Full gesture detection with EFFECT_CLICK / EFFECT_DOUBLE_CLICK / EFFECT_HEAVY_CLICK haptics
 */
@Composable
fun IslandPillView(
    islandState: IslandState,
    event: IslandEvent,
    idleWidthDp: Int,
    idleHeightDp: Int,
    expandedCornerRadiusDp: Int,
    bounceIntensity: BounceIntensity,
    outlineEnabled: Boolean,
    outlineThicknessDp: Int,
    outlineColorHex: String,
    animatedHighlight: Boolean,
    highlightColorHex: String,
    contentAlpha: Float,
    effectAlpha: Float,
    activeActivityCount: Int,
    activeActivityIndex: Int,
    singleTapAction: GestureAction,
    doubleTapAction: GestureAction,
    longPressAction: GestureAction,
    swipeUpToDismiss: Boolean,
    swipeHorizontalSwitch: Boolean,
    hapticFeedbackEnabled: Boolean,
    isScreenOn: Boolean = true,
    isOverlayVisible: Boolean = true,
    onExecuteAction: (GestureAction) -> Unit,
    onStateChange: (IslandState) -> Unit,
    onCycleActivity: (Int) -> Unit,
    onReplyFocusChange: (Boolean) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onMediaSeekTo: (Long) -> Unit,
    onOpenEventApp: (IslandEvent) -> Unit,
    onDismissEvent: (IslandEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isActive = isScreenOn && isOverlayVisible
    val eventKey = event.contentIdentity()

    val currentEvent by rememberUpdatedState(event)
    val currentSingleTap by rememberUpdatedState(singleTapAction)
    val currentDoubleTap by rememberUpdatedState(doubleTapAction)
    val currentLongPress by rememberUpdatedState(longPressAction)
    val currentSwipeUp by rememberUpdatedState(swipeUpToDismiss)
    val currentSwipeHorizontal by rememberUpdatedState(swipeHorizontalSwitch)
    val currentHapticsEnabled by rememberUpdatedState(hapticFeedbackEnabled)

    var showInlineReply by remember(eventKey, islandState) { mutableStateOf(false) }

    LaunchedEffect(showInlineReply, islandState) {
        onReplyFocusChange(islandState == IslandState.EXPANDED && showInlineReply)
    }

    val isOpening = islandState == IslandState.EXPANDED
    val dpSpringSpec = remember(isOpening, bounceIntensity) {
        if (isOpening) {
            spring<Dp>(
                dampingRatio = bounceIntensity.openDampingRatio,
                stiffness = Spring.StiffnessMediumLow
            )
        } else {
            spring<Dp>(
                dampingRatio = bounceIntensity.closeDampingRatio,
                stiffness = Spring.StiffnessMedium
            )
        }
    }
    val sizeSpringSpec = remember(isOpening, bounceIntensity) {
        if (isOpening) {
            spring<IntSize>(
                dampingRatio = bounceIntensity.openDampingRatio,
                stiffness = Spring.StiffnessMediumLow
            )
        } else {
            spring<IntSize>(
                dampingRatio = bounceIntensity.closeDampingRatio,
                stiffness = Spring.StiffnessMedium
            )
        }
    }
    val contentPopSpring = remember(bounceIntensity) {
        spring<Float>(
            dampingRatio = bounceIntensity.contentDampingRatio,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    val compactHeightDp = maxOf(idleHeightDp, 36).dp
    val clampedExpandedCorner = expandedCornerRadiusDp.coerceIn(16, 36).dp
    val targetCornerRadius = when (islandState) {
        IslandState.IDLE -> (idleHeightDp / 2f).coerceIn(14f, 24f).dp
        IslandState.COMPACT -> (compactHeightDp / 2f)
        IslandState.EXPANDED -> clampedExpandedCorner
    }
    val targetOffsetY = when (islandState) {
        IslandState.IDLE -> 0.dp
        IslandState.COMPACT -> 1.dp
        IslandState.EXPANDED -> 2.dp
    }

    val animatedCornerState = animateDpAsState(targetValue = targetCornerRadius, animationSpec = dpSpringSpec, label = "islandCorner")
    val animatedOffsetYState = animateDpAsState(targetValue = targetOffsetY, animationSpec = dpSpringSpec, label = "islandOffsetY")

    // Only run infinite highlight/breathe animations when the overlay is visible on a live screen
    val shouldRunHighlight = isActive && animatedHighlight && islandState != IslandState.EXPANDED
    val highlightAngle = if (shouldRunHighlight) {
        val infiniteTransition = rememberInfiniteTransition(label = "islandHighlight")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(animation = tween(durationMillis = 2800, easing = LinearEasing), repeatMode = RepeatMode.Restart),
            label = "islandHighlightAngle"
        )
        angle
    } else {
        0f
    }

    val shouldRunBreathe = isActive && (
        (islandState == IslandState.IDLE && event == IslandEvent.Idle) ||
            (islandState == IslandState.COMPACT && event is IslandEvent.ScreenRecording)
        )
    val breatheScale = if (shouldRunBreathe) {
        val infiniteTransition = rememberInfiniteTransition(label = "islandBreathe")
        val scale by infiniteTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(animation = tween(durationMillis = 1900, easing = IslandMotion.EmphasizedStandard), repeatMode = RepeatMode.Reverse),
            label = "islandBreatheScale"
        )
        scale
    } else {
        1f
    }

    val isExpandedMedia = islandState == IslandState.EXPANDED && event is IslandEvent.MediaPlayback
    val strokeColor = remember(animatedHighlight, highlightColorHex, outlineColorHex) {
        parseColorSafe(if (animatedHighlight) highlightColorHex else outlineColorHex)
    }
    val showStroke = !isExpandedMedia && (outlineEnabled || animatedHighlight || islandState == IslandState.EXPANDED)
    val strokeDp = if (islandState == IslandState.EXPANDED && !outlineEnabled && !animatedHighlight) 1.dp else outlineThicknessDp.coerceAtLeast(1).dp
    val surfaceColor = when {
        isExpandedMedia -> Color.Black.copy(alpha = 0.55f)
        islandState == IslandState.EXPANDED -> Color(0xF40B0E14)
        else -> Color.Black
    }

    val triggerHapticFeedback: (HapticKind) -> Unit = { kind ->
        if (currentHapticsEnabled) {
            if (kind == HapticKind.LONG_PRESS) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            GestureActionExecutor.triggerHaptic(context, kind)
        }
    }

    // Key gestures on state + stable contentIdentity (NOT raw event) so progress ticks never cancel gestures
    val capsuleTapModifier = if (islandState != IslandState.EXPANDED) {
        Modifier.pointerInput(islandState, eventKey) {
            detectTapGestures(
                onTap = {
                    triggerHapticFeedback(HapticKind.CLICK)
                    onExecuteAction(currentSingleTap)
                },
                onDoubleTap = {
                    triggerHapticFeedback(HapticKind.DOUBLE_CLICK)
                    onExecuteAction(currentDoubleTap)
                },
                onLongPress = {
                    triggerHapticFeedback(HapticKind.LONG_PRESS)
                    onExecuteAction(currentLongPress)
                }
            )
        }
    } else {
        Modifier
    }

    var cumulativeDx by remember { mutableFloatStateOf(0f) }
    var cumulativeDy by remember { mutableFloatStateOf(0f) }

    val swipeModifier = Modifier.pointerInput(islandState, eventKey) {
        detectDragGestures(
            onDragStart = {
                cumulativeDx = 0f
                cumulativeDy = 0f
            },
            onDrag = { _, dragAmount ->
                cumulativeDx += dragAmount.x
                cumulativeDy += dragAmount.y
            },
            onDragEnd = {
                val activeEvent = currentEvent
                val absX = abs(cumulativeDx)
                val absY = abs(cumulativeDy)
                if (absY >= absX) {
                    if (cumulativeDy < -40f) {
                        if (islandState == IslandState.EXPANDED) {
                            triggerHapticFeedback(HapticKind.CLICK)
                            showInlineReply = false
                            onStateChange(if (activeEvent != IslandEvent.Idle) IslandState.COMPACT else IslandState.IDLE)
                        } else if (currentSwipeUp && activeEvent != IslandEvent.Idle) {
                            triggerHapticFeedback(HapticKind.CLICK)
                            onDismissEvent(activeEvent)
                        }
                    } else if (cumulativeDy > 40f && islandState == IslandState.COMPACT && activeEvent != IslandEvent.Idle) {
                        triggerHapticFeedback(HapticKind.CLICK)
                        onStateChange(IslandState.EXPANDED)
                    }
                } else if (currentSwipeHorizontal && absX > 48f && islandState != IslandState.EXPANDED) {
                    triggerHapticFeedback(HapticKind.CLICK)
                    onCycleActivity(if (cumulativeDx < 0f) +1 else -1)
                }
            }
        )
    }

    Box(
        modifier = modifier
            .offset { IntOffset(0, animatedOffsetYState.value.roundToPx()) }
            .graphicsLayer {
                shape = RoundedCornerShape(animatedCornerState.value)
                clip = true
            }
            .background(surfaceColor)
            .drawWithContent {
                drawContent()
                if (showStroke) {
                    val strokePx = strokeDp.toPx()
                    val half = strokePx / 2f
                    val radiusPx = animatedCornerState.value.toPx()
                    val corner = CornerRadius(radiusPx, radiusPx)
                    if (shouldRunHighlight) {
                        rotate(degrees = highlightAngle, pivot = center) {
                            drawRoundRect(
                                brush = Brush.sweepGradient(
                                    0.0f to strokeColor.copy(alpha = 0.14f * effectAlpha),
                                    0.22f to strokeColor.copy(alpha = effectAlpha),
                                    0.35f to Color.White.copy(alpha = 0.90f * effectAlpha),
                                    0.48f to strokeColor.copy(alpha = 0.25f * effectAlpha),
                                    1.0f to strokeColor.copy(alpha = 0.14f * effectAlpha),
                                    center = center
                                ),
                                topLeft = Offset(half, half),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                cornerRadius = corner,
                                style = Stroke(width = strokePx)
                            )
                        }
                    } else {
                        val borderColor = if (islandState == IslandState.EXPANDED && !outlineEnabled) {
                            Color(0xFF283142)
                        } else {
                            strokeColor.copy(alpha = effectAlpha)
                        }
                        drawRoundRect(
                            color = borderColor,
                            topLeft = Offset(half, half),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = corner,
                            style = Stroke(width = strokePx)
                        )
                    }
                }
            }
            .then(swipeModifier)
            .then(capsuleTapModifier),
        contentAlignment = Alignment.TopCenter
    ) {
        // Stable contentKey prevents crossfade/ghosting during live progress, timer, or track updates
        AnimatedContent(
            targetState = islandState to event,
            contentKey = { (state, ev) -> "${state.name}:${ev.contentIdentity()}" },
            contentAlignment = Alignment.TopCenter,
            transitionSpec = {
                (scaleIn(initialScale = 0.90f, animationSpec = contentPopSpring) +
                    fadeIn(tween(durationMillis = 130, delayMillis = 55, easing = IslandMotion.EmphasizedDecelerate)))
                    .togetherWith(
                        fadeOut(tween(durationMillis = 55, easing = IslandMotion.EmphasizedAccelerate))
                    ) using SizeTransform(
                    clip = false,
                    sizeAnimationSpec = { _, _ -> sizeSpringSpec }
                )
            },
            label = "islandStateContent"
        ) { (state, activeEvent) ->
            when (state) {
                IslandState.IDLE -> {
                    Box(
                        modifier = Modifier
                            .size(width = idleWidthDp.dp, height = idleHeightDp.dp)
                            .alpha(contentAlpha),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .graphicsLayer {
                                    scaleX = breatheScale
                                    scaleY = breatheScale
                                }
                                .clip(CircleShape)
                                .background(Color(0xFF4B5563))
                        )
                    }
                }

                IslandState.COMPACT -> {
                    CompactSplitPill(
                        event = activeEvent,
                        heightDp = compactHeightDp,
                        contentAlpha = contentAlpha,
                        activeActivityCount = activeActivityCount,
                        activeActivityIndex = activeActivityIndex,
                        breatheScale = breatheScale,
                        isActive = isActive
                    )
                }

                IslandState.EXPANDED -> {
                    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
                    val expandedWidthDp = (screenWidthDp * 0.92f).coerceAtMost(380.dp)
                    Box(
                        modifier = Modifier
                            .width(expandedWidthDp)
                            .wrapContentHeight()
                    ) {
                        if (activeEvent is IslandEvent.MediaPlayback) {
                            ExpandedMediaPlayerCard(
                                title = activeEvent.title,
                                artist = activeEvent.artist.ifBlank { activeEvent.packageName },
                                albumArt = activeEvent.albumArt,
                                isPlaying = activeEvent.isPlaying,
                                positionMs = activeEvent.positionMs,
                                durationMs = activeEvent.durationMs,
                                updatedAtElapsedMs = activeEvent.updatedAtElapsedMs,
                                playbackSpeed = activeEvent.playbackSpeed,
                                cornerRadiusDp = clampedExpandedCorner,
                                isScreenOn = isActive,
                                onPlayPause = {
                                    triggerHapticFeedback(HapticKind.CLICK)
                                    onMediaPlayPause()
                                },
                                onPrevious = {
                                    triggerHapticFeedback(HapticKind.CLICK)
                                    onMediaPrevious()
                                },
                                onNext = {
                                    triggerHapticFeedback(HapticKind.CLICK)
                                    onMediaNext()
                                },
                                onSeekTo = onMediaSeekTo,
                                onOpenSourceOrOutput = {
                                    triggerHapticFeedback(HapticKind.CLICK)
                                    if (!openAudioOutputSwitcher(context)) {
                                        onOpenEventApp(activeEvent)
                                    }
                                },
                                onHeaderClick = {
                                    triggerHapticFeedback(HapticKind.CLICK)
                                    onOpenEventApp(activeEvent)
                                }
                            )
                        } else {
                            ExpandedOtherEventCard(
                                event = activeEvent,
                                isActive = isActive,
                                showInlineReply = showInlineReply,
                                onToggleInlineReply = { showInlineReply = !showInlineReply },
                                onSendReply = { replyAction, text ->
                                    val sent = IslandEventBus.sendInlineReply(context, replyAction, text)
                                    Toast.makeText(
                                        context,
                                        if (sent) "Reply sent" else "Unable to send reply",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    if (sent) {
                                        showInlineReply = false
                                        onStateChange(IslandState.COMPACT)
                                    }
                                },
                                onCollapse = {
                                    showInlineReply = false
                                    onStateChange(if (activeEvent != IslandEvent.Idle) IslandState.COMPACT else IslandState.IDLE)
                                },
                                onOpenApp = {
                                    showInlineReply = false
                                    onOpenEventApp(activeEvent)
                                },
                                onDismiss = {
                                    showInlineReply = false
                                    onDismissEvent(activeEvent)
                                },
                                onHapticClick = { triggerHapticFeedback(HapticKind.CLICK) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun IslandEvent.contentIdentity(): String = when (this) {
    IslandEvent.Idle -> "idle"
    is IslandEvent.MediaPlayback -> "media:$packageName"
    is IslandEvent.Notification -> "notif:$key"
    is IslandEvent.OngoingTimer -> "timer:$key"
    is IslandEvent.Download -> "download:$key"
    is IslandEvent.Charging -> "charging"
    is IslandEvent.Bluetooth -> "bt:$connected:$deviceName"
    is IslandEvent.Call -> "call:$key"
    is IslandEvent.ScreenRecording -> "rec:$key"
    is IslandEvent.Hotspot -> "hotspot:$key"
    is IslandEvent.Navigation -> "nav:$key"
    is IslandEvent.SystemFeedback -> "feedback:${kind.name}"
    is IslandEvent.Unlocked -> "unlocked"
}

@Composable
private fun CompactSplitPill(
    event: IslandEvent,
    heightDp: Dp,
    contentAlpha: Float,
    activeActivityCount: Int,
    activeActivityIndex: Int,
    breatheScale: Float,
    isActive: Boolean
) {
    val compactMinWidth = when (event) {
        is IslandEvent.MediaPlayback -> 172.dp
        is IslandEvent.Notification -> 168.dp
        is IslandEvent.OngoingTimer -> 164.dp
        is IslandEvent.Download -> 164.dp
        is IslandEvent.Charging -> 164.dp
        is IslandEvent.Bluetooth -> 168.dp
        is IslandEvent.Call -> 176.dp
        is IslandEvent.ScreenRecording -> 160.dp
        is IslandEvent.Hotspot -> 160.dp
        is IslandEvent.Navigation -> 172.dp
        is IslandEvent.SystemFeedback -> 176.dp
        is IslandEvent.Unlocked -> 160.dp
        IslandEvent.Idle -> 44.dp
    }

    Box(
        modifier = Modifier
            .wrapContentWidth(unbounded = false)
            .widthIn(min = compactMinWidth, max = 260.dp)
            .height(heightDp)
            .alpha(contentAlpha),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = compactMinWidth, max = 260.dp)
                .height(heightDp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            when (event) {
                is IslandEvent.MediaPlayback -> {
                    val art = event.albumArt
                    if (art != null && !art.isRecycled) {
                        Image(
                            bitmap = art.asImageBitmap(),
                            contentDescription = event.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Brush.linearGradient(listOf(IslandTokens.ProIconStart, IslandTokens.ProIconEnd)))
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    LiveEqualizerBars(animate = isActive && event.isPlaying, color = IslandTokens.AccentBluePrimary)
                }

                is IslandEvent.Notification -> {
                    val iconBmp = event.icon
                    if (iconBmp != null && !iconBmp.isRecycled) {
                        Image(
                            bitmap = iconBmp.asImageBitmap(),
                            contentDescription = event.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(22.dp).clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(22.dp).clip(CircleShape).background(IslandTokens.IconBadgeDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Notifications, null, tint = IslandTokens.AccentBluePrimary, modifier = Modifier.size(13.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(IslandTokens.AccentBluePrimary))
                        Box(
                            modifier = Modifier.size(20.dp).clip(CircleShape).background(Color(0xFF1F2A3A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(event.senderInitial, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                is IslandEvent.OngoingTimer -> {
                    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(event.key, event.isPaused, isActive) {
                        while (!event.isPaused && isActive) {
                            nowMs = System.currentTimeMillis()
                            delay(500L)
                        }
                    }
                    val sec = if (event.countDown) {
                        ((event.baseEpochMs - nowMs) / 1000L).coerceAtLeast(0L)
                    } else {
                        ((nowMs - event.baseEpochMs) / 1000L).coerceAtLeast(0L)
                    }
                    val formatted = remember(sec) { formatTimerCompact(sec) }
                    MiniProgressRing(
                        progress = (sec % 60L) / 60f,
                        color = IslandTokens.StatusAmber,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = formatted,
                        color = IslandTokens.StatusAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }

                is IslandEvent.Download -> {
                    val pct = event.percent
                    MiniProgressRing(
                        progress = if (event.indeterminate) 0.35f else pct / 100f,
                        color = IslandTokens.AccentBluePrimary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (event.indeterminate) "•••" else "$pct%",
                        color = IslandTokens.AccentBluePrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }

                is IslandEvent.Charging -> {
                    val accent = if (event.isFastCharge) Color(0xFF60A5FA) else IslandTokens.StatusGreen
                    Icon(Icons.Rounded.Bolt, null, tint = accent, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "${event.batteryPercent}%",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }

                is IslandEvent.Bluetooth -> {
                    val color = if (event.connected) IslandTokens.AccentBluePrimary else IslandTokens.StatusRed
                    Icon(Icons.Rounded.Bluetooth, null, tint = color, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    if (event.batteryPercent != null && event.connected) {
                        Text(
                            text = "${event.batteryPercent}%",
                            color = color,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    } else {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                    }
                }

                is IslandEvent.Call -> {
                    Icon(Icons.Rounded.Call, null, tint = IslandTokens.StatusGreen, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    LiveEqualizerBars(animate = isActive, color = IslandTokens.StatusGreen)
                }

                is IslandEvent.ScreenRecording -> {
                    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(event.key, isActive) {
                        while (isActive) {
                            nowMs = System.currentTimeMillis()
                            delay(500L)
                        }
                    }
                    val elapsedSec = ((nowMs - event.startEpochMs) / 1000L).coerceAtLeast(0L)
                    val formatted = remember(elapsedSec) { formatTimerCompact(elapsedSec) }
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .graphicsLayer {
                                scaleX = breatheScale
                                scaleY = breatheScale
                            }
                            .clip(CircleShape)
                            .background(IslandTokens.StatusRed)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = formatted,
                        color = IslandTokens.StatusRed,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }

                is IslandEvent.Hotspot -> {
                    Icon(Icons.Rounded.WifiTethering, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("On", color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                is IslandEvent.Navigation -> {
                    Icon(navIcon(event.direction), null, tint = IslandTokens.StatusGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = event.distanceText,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 120.dp)
                    )
                }

                is IslandEvent.SystemFeedback -> {
                    val (icon, tint) = feedbackIconAndColor(event.kind)
                    Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    if (event.levelPercent != null) {
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.22f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((event.levelPercent / 100f).coerceIn(0f, 1f))
                                    .height(5.dp)
                                    .background(tint)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${event.levelPercent}%",
                            color = tint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = event.label,
                            color = tint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                is IslandEvent.Unlocked -> {
                    CompactUnlockContent()
                }

                IslandEvent.Idle -> Unit
            }
        }

        if (activeActivityCount > 1 && event !is IslandEvent.SystemFeedback && event !is IslandEvent.Unlocked) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                repeat(activeActivityCount.coerceAtMost(5)) { idx ->
                    Box(
                        modifier = Modifier
                            .size(if (idx == activeActivityIndex) 4.dp else 3.dp)
                            .clip(CircleShape)
                            .background(if (idx == activeActivityIndex) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.30f))
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedOtherEventCard(
    event: IslandEvent,
    isActive: Boolean,
    showInlineReply: Boolean,
    onToggleInlineReply: () -> Unit,
    onSendReply: (RemoteInputReplyAction, String) -> Unit,
    onCollapse: () -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
    onHapticClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(18.dp)
    ) {
        when (event) {
            is IslandEvent.Notification -> {
                ExpandedNotificationCard(
                    notification = event,
                    showInlineReply = showInlineReply,
                    onToggleInlineReply = onToggleInlineReply,
                    onSendReply = onSendReply,
                    onOpenApp = onOpenApp,
                    onDismiss = onDismiss,
                    onCollapse = onCollapse
                )
            }

            is IslandEvent.OngoingTimer -> {
                var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(event.key, event.isPaused, isActive) {
                    while (!event.isPaused && isActive) {
                        nowMs = System.currentTimeMillis()
                        delay(500L)
                    }
                }
                val sec = if (event.countDown) {
                    ((event.baseEpochMs - nowMs) / 1000L).coerceAtLeast(0L)
                } else {
                    ((nowMs - event.baseEpochMs) / 1000L).coerceAtLeast(0L)
                }
                val formatted = remember(sec) { formatTimerCompact(sec) }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF2B2210)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Alarm, null, tint = IslandTokens.StatusAmber)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = formatted,
                            color = IslandTokens.StatusAmber,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                    CloseIconButton(onCollapse)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val prAction = event.pauseResumeAction
                    if (prAction != null) {
                        ActionPill(
                            label = prAction.title,
                            icon = if (event.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            tint = IslandTokens.StatusAmber,
                            onClick = {
                                onHapticClick()
                                runCatching { prAction.pendingIntent.send() }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        ActionPill("Open App", Icons.AutoMirrored.Rounded.OpenInNew, IslandTokens.AccentBluePrimary, onOpenApp, Modifier.weight(1f))
                    }
                    val stopAction = event.stopAction
                    ActionPill(
                        label = stopAction?.title ?: "Stop",
                        icon = Icons.Rounded.Stop,
                        tint = IslandTokens.StatusRed,
                        onClick = {
                            onHapticClick()
                            if (stopAction != null) {
                                runCatching { stopAction.pendingIntent.send() }
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            is IslandEvent.Download -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(IslandTokens.IconBadgeDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = IslandTokens.AccentBluePrimary)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (event.indeterminate) event.text.ifBlank { "Transferring..." } else "${event.percent}% complete" + (if (event.text.isNotBlank()) " • ${event.text}" else ""),
                            color = IslandTokens.AccentBluePrimary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CloseIconButton(onCollapse)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)).background(Color(0xFF283040))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (event.indeterminate) 0.45f else (event.percent / 100f).coerceIn(0.02f, 1f))
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(IslandTokens.AccentBluePrimary)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill("Open", Icons.AutoMirrored.Rounded.OpenInNew, IslandTokens.AccentBluePrimary, onOpenApp, Modifier.weight(1f))
                    ActionPill("Dismiss", Icons.Rounded.DeleteOutline, IslandTokens.StatusRed, onDismiss, Modifier.weight(1f))
                }
            }

            is IslandEvent.Call -> {
                val shouldPulse = isActive && event.isIncoming && event.answerAction != null
                val pulse = if (shouldPulse) {
                    val infiniteTransition = rememberInfiniteTransition(label = "callPulse")
                    val animatedPulse by infiniteTransition.animateFloat(
                        initialValue = 0.94f,
                        targetValue = 1.06f,
                        animationSpec = infiniteRepeatable(animation = tween(750), repeatMode = RepeatMode.Reverse),
                        label = "callBtnPulse"
                    )
                    animatedPulse
                } else {
                    1f
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val bmp = event.icon
                    if (bmp != null && !bmp.isRecycled) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = event.callerName, contentScale = ContentScale.Crop, modifier = Modifier.size(50.dp).clip(CircleShape))
                    } else {
                        Box(modifier = Modifier.size(50.dp).clip(CircleShape).background(IslandTokens.StatusGreenBg), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Call, null, tint = IslandTokens.StatusGreen)
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.callerName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(event.statusText, color = IslandTokens.StatusGreen, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    CloseIconButton(onCollapse)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val declineAction = event.declineAction
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                onHapticClick()
                                if (declineAction != null) {
                                    runCatching { declineAction.pendingIntent.send() }
                                } else {
                                    onDismiss()
                                }
                            },
                        color = IslandTokens.StatusRed,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(declineAction?.title ?: "Decline", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                        }
                    }
                    val answerAction = event.answerAction
                    if (event.isIncoming && answerAction != null) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .graphicsLayer { scaleX = pulse; scaleY = pulse }
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onHapticClick()
                                    runCatching { answerAction.pendingIntent.send() }
                                },
                            color = IslandTokens.StatusGreen,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Icon(Icons.Rounded.Call, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(answerAction.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                            }
                        }
                    } else {
                        ActionPill("Open Call", Icons.AutoMirrored.Rounded.OpenInNew, IslandTokens.StatusGreen, onOpenApp, Modifier.weight(1f).height(44.dp))
                    }
                }
            }

            is IslandEvent.Charging -> {
                val accent = if (event.isFastCharge) Color(0xFF60A5FA) else IslandTokens.StatusGreen
                val subtitleParts = remember(event.isFastCharge, event.wattageWatts, event.timeRemainingMinutes) {
                    val wattageStr = event.wattageWatts?.let { w -> if (w >= 1f) "%.0fW".format(w) else null }
                    buildList {
                        if (event.isFastCharge) add("Fast charging") else add("Charging")
                        if (wattageStr != null) add(wattageStr)
                        event.timeRemainingMinutes?.let { mins ->
                            if (mins > 0) add(if (mins >= 60) "${mins / 60}h ${mins % 60}m left" else "${mins}m left")
                        }
                    }.joinToString(" • ")
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Bolt, null, tint = accent, modifier = Modifier.size(26.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${event.batteryPercent}%", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Text(subtitleParts, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    CloseIconButton(onCollapse)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)).background(Color(0xFF283040))) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((event.batteryPercent / 100f).coerceIn(0.02f, 1f))
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                    )
                }
            }

            is IslandEvent.Bluetooth -> {
                val accent = if (event.connected) IslandTokens.AccentBluePrimary else IslandTokens.StatusRed
                val detail = remember(event.connected, event.batteryPercent) {
                    buildString {
                        append(if (event.connected) "Connected" else "Disconnected")
                        if (event.batteryPercent != null && event.connected) {
                            append(" • Battery ${event.batteryPercent}%")
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(46.dp).clip(CircleShape).background(IslandTokens.IconBadgeDark), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Bluetooth, null, tint = accent)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.deviceName, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(detail, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    CloseIconButton(onCollapse)
                }
            }

            is IslandEvent.ScreenRecording -> {
                var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(event.key, isActive) {
                    while (isActive) {
                        nowMs = System.currentTimeMillis()
                        delay(500L)
                    }
                }
                val sec = ((nowMs - event.startEpochMs) / 1000L).coerceAtLeast(0L)
                val formatted = remember(sec) { formatTimerCompact(sec) }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(46.dp).clip(CircleShape).background(IslandTokens.StatusRedBg), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(IslandTokens.StatusRed))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatted, color = IslandTokens.StatusRed, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, maxLines = 1)
                    }
                    CloseIconButton(onCollapse)
                }
                Spacer(modifier = Modifier.height(14.dp))
                val stopAction = event.stopAction
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill("Open", Icons.AutoMirrored.Rounded.OpenInNew, IslandTokens.AccentBluePrimary, onOpenApp, Modifier.weight(1f))
                    ActionPill(
                        label = stopAction?.title ?: "Stop",
                        icon = Icons.Rounded.Stop,
                        tint = IslandTokens.StatusRed,
                        onClick = {
                            onHapticClick()
                            if (stopAction != null) runCatching { stopAction.pendingIntent.send() } else onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            is IslandEvent.Hotspot -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF0E293A)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.WifiTethering, null, tint = Color(0xFF38BDF8))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(event.detailText, color = Color(0xFF38BDF8), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    CloseIconButton(onCollapse)
                }
                Spacer(modifier = Modifier.height(14.dp))
                ActionPill(
                    label = "Manage Hotspot",
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    tint = Color(0xFF38BDF8),
                    onClick = onOpenApp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            is IslandEvent.Navigation -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(IslandTokens.StatusGreenBg), contentAlignment = Alignment.Center) {
                        Icon(navIcon(event.direction), null, tint = IslandTokens.StatusGreen, modifier = Modifier.size(28.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.distanceText, color = IslandTokens.StatusGreen, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Text(event.instruction, color = Color.White, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (event.etaText.isNotBlank() && event.etaText != event.instruction) {
                            Text(event.etaText, color = Color(0xFF9CA3AF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    CloseIconButton(onCollapse)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill("Open Maps", Icons.AutoMirrored.Rounded.OpenInNew, IslandTokens.StatusGreen, onOpenApp, Modifier.weight(1f))
                    val exitAction = event.exitAction
                    ActionPill(
                        label = exitAction?.title ?: "Exit",
                        icon = Icons.Rounded.Close,
                        tint = IslandTokens.StatusRed,
                        onClick = {
                            onHapticClick()
                            if (exitAction != null) runCatching { exitAction.pendingIntent.send() } else onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            is IslandEvent.SystemFeedback -> {
                val (icon, tint) = feedbackIconAndColor(event.kind)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = tint)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(event.label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    CloseIconButton(onCollapse)
                }
            }

            else -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Expressive Island", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
                    CloseIconButton(onCollapse)
                }
            }
        }
    }
}

@Composable
private fun ExpandedNotificationCard(
    notification: IslandEvent.Notification,
    showInlineReply: Boolean,
    onToggleInlineReply: () -> Unit,
    onSendReply: (RemoteInputReplyAction, String) -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
    onCollapse: () -> Unit
) {
    var replyText by remember(notification.key) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(showInlineReply) {
        if (showInlineReply) {
            delay(80L)
            runCatching { focusRequester.requestFocus() }
        }
    }

    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenApp), verticalAlignment = Alignment.Top) {
        val iconBmp = notification.icon
        if (iconBmp != null && !iconBmp.isRecycled) {
            Image(bitmap = iconBmp.asImageBitmap(), contentDescription = notification.appName, contentScale = ContentScale.Crop, modifier = Modifier.size(46.dp).clip(CircleShape))
        } else {
            Box(modifier = Modifier.size(46.dp).clip(CircleShape).background(IslandTokens.IconBadgeDark), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Notifications, null, tint = IslandTokens.AccentBluePrimary)
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(notification.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (notification.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(notification.text, color = Color(0xFFD1D5DB), fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        CloseIconButton(onCollapse)
    }

    Spacer(modifier = Modifier.height(14.dp))

    if (showInlineReply && notification.replyAction != null) {
        val action = notification.replyAction
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF1A202B))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (replyText.isEmpty()) Text("${action.label}...", color = Color(0xFF9CA3AF), fontSize = 14.sp)
                BasicTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(IslandTokens.AccentBluePrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (replyText.isNotBlank()) onSendReply(action, replyText) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(IslandTokens.AccentBluePrimary)
                    .clickable(enabled = replyText.isNotBlank()) { onSendReply(action, replyText) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Send reply", tint = IslandTokens.AccentBlueDarkText, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionPill("Open App", Icons.AutoMirrored.Rounded.OpenInNew, IslandTokens.AccentBluePrimary, onOpenApp, Modifier.weight(1f))
        if (notification.replyAction != null) {
            ActionPill(notification.replyAction.label, Icons.AutoMirrored.Rounded.Reply, IslandTokens.StatusGreen, onToggleInlineReply, Modifier.weight(1f))
        }
        ActionPill("Dismiss", Icons.Rounded.DeleteOutline, IslandTokens.StatusRed, onDismiss, Modifier.weight(1f))
    }
}

@Composable
private fun ActionPill(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick),
        color = Color(0xFF19202B),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CloseIconButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFF202632)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.Close, "Collapse", tint = Color(0xFF9CA3AF), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun LiveEqualizerBars(animate: Boolean, color: Color) {
    val phase = if (animate) {
        val infiniteTransition = rememberInfiniteTransition(label = "eqBars")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(animation = tween(1200, easing = LinearEasing), repeatMode = RepeatMode.Restart),
            label = "eqPhase"
        )
        animatedPhase
    } else {
        0f
    }
    val offsets = remember { listOf(0f, 1.3f, 2.6f, 3.9f) }
    val barShape = remember { RoundedCornerShape(50) }

    // Fixed height + graphicsLayer scaleY prevents measure/layout thrash every frame
    Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.CenterVertically) {
        offsets.forEach { offset ->
            Box(
                modifier = Modifier
                    .width(2.8.dp)
                    .height(16.dp)
                    .graphicsLayer {
                        scaleY = if (animate) {
                            (0.28f + 0.72f * (sin(phase + offset) * 0.5f + 0.5f)).coerceIn(0.25f, 1f)
                        } else {
                            0.28f
                        }
                    }
                    .clip(barShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun MiniProgressRing(progress: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokePx = 2.2.dp.toPx()
        drawCircle(color = color.copy(alpha = 0.25f), style = Stroke(width = strokePx))
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun CompactUnlockContent() {
    val shackleOpen = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    val shacklePath = remember { Path() }
    val checkPath = remember { Path() }

    LaunchedEffect(Unit) {
        shackleOpen.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
        checkProgress.animateTo(1f, tween(340, easing = IslandMotion.EmphasizedDecelerate))
    }
    Row(
        modifier = Modifier.width(120.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val w = size.width; val h = size.height
            val shift = -w * 0.14f * shackleOpen.value
            shacklePath.reset()
            shacklePath.moveTo(w * 0.28f + shift, h * 0.48f)
            shacklePath.lineTo(w * 0.28f + shift, h * 0.30f)
            shacklePath.cubicTo(w * 0.28f + shift, h * 0.08f, w * 0.72f + shift, h * 0.08f, w * 0.72f + shift, h * 0.30f)
            drawPath(shacklePath, color = Color.White, style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round))
            drawRoundRect(Color.White, Offset(w * 0.20f, h * 0.46f), Size(w * 0.60f, h * 0.44f), CornerRadius(w * 0.12f, w * 0.12f))
        }
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width; val h = size.height
            drawCircle(color = IslandTokens.AccentBluePrimary, style = Stroke(width = 1.8.dp.toPx()))
            val p = checkProgress.value
            if (p > 0f) {
                val f = (p / 0.42f).coerceIn(0f, 1f)
                val s = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                val sx = w * 0.28f; val sy = h * 0.52f
                val mx = w * 0.44f; val my = h * 0.68f
                val ex = w * 0.73f; val ey = h * 0.34f
                checkPath.reset()
                checkPath.moveTo(sx, sy)
                checkPath.lineTo(sx + (mx - sx) * f, sy + (my - sy) * f)
                if (s > 0f) checkPath.lineTo(mx + (ex - mx) * s, my + (ey - my) * s)
                drawPath(checkPath, IslandTokens.AccentBluePrimary, style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

private fun navIcon(direction: NavDirection): ImageVector = when (direction) {
    NavDirection.LEFT -> Icons.Rounded.TurnLeft
    NavDirection.RIGHT -> Icons.Rounded.TurnRight
    NavDirection.UTURN -> Icons.Rounded.UTurnLeft
    NavDirection.STRAIGHT -> Icons.Rounded.ArrowUpward
}

private fun feedbackIconAndColor(kind: SystemFeedbackKind): Pair<ImageVector, Color> = when (kind) {
    SystemFeedbackKind.SILENT -> Icons.Rounded.NotificationsOff to IslandTokens.StatusRed
    SystemFeedbackKind.VIBRATE -> Icons.Rounded.Vibration to IslandTokens.StatusAmber
    SystemFeedbackKind.RING -> Icons.Rounded.NotificationsActive to IslandTokens.StatusGreen
    SystemFeedbackKind.DND_ON -> Icons.Rounded.DoNotDisturbOn to Color(0xFFA855F7)
    SystemFeedbackKind.DND_OFF -> Icons.Rounded.DoNotDisturbOff to IslandTokens.AccentBluePrimary
    SystemFeedbackKind.VOLUME -> Icons.AutoMirrored.Rounded.VolumeUp to IslandTokens.AccentBluePrimary
}

private fun formatTimerCompact(totalSeconds: Long): String {
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L
    return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

private fun parseColorSafe(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }
        .getOrDefault(Color(0xFF4285FF))
