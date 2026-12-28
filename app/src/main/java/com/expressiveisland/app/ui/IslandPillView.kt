package com.expressiveisland.app.ui

import android.os.SystemClock
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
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
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveisland.app.service.IslandEvent
import com.expressiveisland.app.service.IslandEventBus
import com.expressiveisland.app.service.IslandState
import com.expressiveisland.app.ui.theme.IslandMotion
import com.expressiveisland.app.ui.theme.IslandTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToLong
import kotlin.math.sin

private val IslandBouncyDpSpring = spring<Dp>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMediumLow
)

private val IslandBouncySizeSpring = spring<androidx.compose.ui.unit.IntSize>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMediumLow
)

/**
 * 3-state spring-animated Expanding Island morphing engine (IDLE, COMPACT, EXPANDED)
 * designed to run directly inside WindowManager (TYPE_ACCESSIBILITY_OVERLAY) over the
 * punch-hole camera cutout.
 */
@Composable
fun IslandPillView(
    islandState: IslandState,
    event: IslandEvent,
    idleWidthDp: Int,
    idleHeightDp: Int,
    expandedCornerRadiusDp: Int,
    expandedWidthDp: Dp,
    outlineEnabled: Boolean,
    outlineThicknessDp: Int,
    outlineColorHex: String,
    animatedHighlight: Boolean,
    highlightColorHex: String,
    contentAlpha: Float,
    effectAlpha: Float,
    onStateChange: (IslandState) -> Unit,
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
    var showInlineReply by remember(event, islandState) { mutableStateOf(false) }

    LaunchedEffect(showInlineReply, islandState) {
        onReplyFocusChange(islandState == IslandState.EXPANDED && showInlineReply)
    }

    val targetWidth = when (islandState) {
        IslandState.IDLE -> idleWidthDp.dp
        IslandState.COMPACT -> when (event) {
            is IslandEvent.MediaPlayback -> 196.dp
            is IslandEvent.Notification -> 182.dp
            is IslandEvent.OngoingTimer -> 168.dp
            is IslandEvent.Download -> 170.dp
            is IslandEvent.Charging -> 168.dp
            is IslandEvent.Bluetooth -> 186.dp
            is IslandEvent.Call -> 190.dp
            is IslandEvent.Unlocked -> 148.dp
            IslandEvent.Idle -> idleWidthDp.dp
        }
        IslandState.EXPANDED -> expandedWidthDp
    }

    val targetCornerRadius = when (islandState) {
        IslandState.IDLE, IslandState.COMPACT -> (idleHeightDp / 2f).coerceAtLeast(18f).dp
        IslandState.EXPANDED -> expandedCornerRadiusDp.coerceIn(16, 48).dp
    }

    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = IslandBouncyDpSpring,
        label = "islandWidth"
    )
    val animatedCorner by animateDpAsState(
        targetValue = targetCornerRadius,
        animationSpec = IslandBouncyDpSpring,
        label = "islandCorner"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "islandEffects")
    val highlightAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "islandHighlightAngle"
    )
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = IslandMotion.EmphasizedStandard),
            repeatMode = RepeatMode.Reverse
        ),
        label = "islandBreathe"
    )

    val strokeColor = parseColorSafe(if (animatedHighlight) highlightColorHex else outlineColorHex)
    val showStroke = outlineEnabled || animatedHighlight || islandState == IslandState.EXPANDED
    val strokeDp = if (islandState == IslandState.EXPANDED && !outlineEnabled && !animatedHighlight) {
        1.dp
    } else {
        outlineThicknessDp.coerceAtLeast(1).dp
    }
    val surfaceColor = if (islandState == IslandState.EXPANDED) {
        Color(0xF40B0E14) // Sleek frosted pure-black card
    } else {
        Color.Black
    }

    val shape = RoundedCornerShape(animatedCorner)
    var cumulativeDrag by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .width(animatedWidth)
            .animateContentSize(animationSpec = IslandBouncySizeSpring)
            .clip(shape)
            .background(surfaceColor)
            .drawWithContent {
                drawContent()
                if (showStroke) {
                    val strokePx = strokeDp.toPx()
                    val half = strokePx / 2f
                    val radiusPx = animatedCorner.toPx()
                    val corner = CornerRadius(radiusPx, radiusPx)
                    if (animatedHighlight && islandState != IslandState.EXPANDED) {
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
            .pointerInput(islandState, event) {
                detectVerticalDragGestures(
                    onDragStart = { cumulativeDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        cumulativeDrag += dragAmount
                    },
                    onDragEnd = {
                        if (cumulativeDrag > 42f && islandState == IslandState.COMPACT && event != IslandEvent.Idle) {
                            onStateChange(IslandState.EXPANDED)
                        } else if (cumulativeDrag < -42f && islandState == IslandState.EXPANDED) {
                            showInlineReply = false
                            onStateChange(IslandState.COMPACT)
                        }
                    }
                )
            }
            .then(
                if (islandState != IslandState.EXPANDED && event != IslandEvent.Idle) {
                    Modifier.clickable {
                        onStateChange(IslandState.EXPANDED)
                    }
                } else {
                    Modifier
                }
            )
    ) {
        AnimatedContent(
            targetState = Pair(islandState, event),
            transitionSpec = {
                (fadeIn(tween(200, easing = IslandMotion.EmphasizedDecelerate)) +
                    scaleIn(initialScale = 0.90f, animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )))
                    .togetherWith(
                        fadeOut(tween(120, easing = IslandMotion.EmphasizedAccelerate)) +
                            scaleOut(targetScale = 0.92f, animationSpec = tween(120))
                    )
            },
            label = "islandStateContent"
        ) { (state, activeEvent) ->
            when (state) {
                IslandState.IDLE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(idleHeightDp.dp)
                            .alpha(contentAlpha),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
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
                        heightDp = idleHeightDp.coerceAtLeast(36).dp,
                        contentAlpha = contentAlpha
                    )
                }

                IslandState.EXPANDED -> {
                    ExpandedIslandCard(
                        event = activeEvent,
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
                            onStateChange(IslandState.COMPACT)
                        },
                        onOpenApp = {
                            showInlineReply = false
                            onOpenEventApp(activeEvent)
                        },
                        onDismiss = {
                            showInlineReply = false
                            onDismissEvent(activeEvent)
                        },
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onMediaPrevious = onMediaPrevious,
                        onMediaSeekTo = onMediaSeekTo
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactSplitPill(
    event: IslandEvent,
    heightDp: Dp,
    contentAlpha: Float
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp)
            .alpha(contentAlpha)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        when (event) {
            is IslandEvent.MediaPlayback -> {
                // Left: mini album art; Right: live animated equalizer waveform bars
                val art = event.albumArt
                if (art != null && !art.isRecycled) {
                    Image(
                        bitmap = art.asImageBitmap(),
                        contentDescription = event.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.linearGradient(listOf(IslandTokens.ProIconStart, IslandTokens.ProIconEnd)))
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                LiveEqualizerBars(isPlaying = event.isPlaying, color = IslandTokens.AccentBluePrimary)
            }

            is IslandEvent.Notification -> {
                // Left: app icon; Right: unread dot + sender initial
                val iconBmp = event.icon
                if (iconBmp != null && !iconBmp.isRecycled) {
                    Image(
                        bitmap = iconBmp.asImageBitmap(),
                        contentDescription = event.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(IslandTokens.IconBadgeDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = IslandTokens.AccentBluePrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(IslandTokens.AccentBluePrimary)
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1F2A3A)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = event.senderInitial,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            is IslandEvent.OngoingTimer -> {
                // Left: tiny progress ring; Right: live countdown
                var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(event.key) {
                    while (true) {
                        nowMs = System.currentTimeMillis()
                        delay(500L)
                    }
                }
                val sec = if (event.countDown) {
                    ((event.baseEpochMs - nowMs) / 1000L).coerceAtLeast(0L)
                } else {
                    ((nowMs - event.baseEpochMs) / 1000L).coerceAtLeast(0L)
                }
                MiniProgressRing(
                    progress = (sec % 60L) / 60f,
                    color = IslandTokens.StatusAmber,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "%02d:%02d".format(sec / 60L, sec % 60L),
                    color = IslandTokens.StatusAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            is IslandEvent.Download -> {
                // Left: tiny progress ring; Right: %
                val pct = event.percent
                MiniProgressRing(
                    progress = if (event.indeterminate) 0.35f else pct / 100f,
                    color = IslandTokens.AccentBluePrimary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (event.indeterminate) "•••" else "$pct%",
                    color = IslandTokens.AccentBluePrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            is IslandEvent.Charging -> {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = IslandTokens.StatusGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${event.batteryPercent}%",
                    color = IslandTokens.StatusGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            is IslandEvent.Bluetooth -> {
                val color = if (event.connected) IslandTokens.AccentBluePrimary else IslandTokens.StatusRed
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }

            is IslandEvent.Call -> {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = IslandTokens.StatusGreen,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                LiveEqualizerBars(isPlaying = true, color = IslandTokens.StatusGreen)
            }

            is IslandEvent.Unlocked -> {
                CompactUnlockContent()
            }

            IslandEvent.Idle -> Unit
        }
    }
}

@Composable
private fun ExpandedIslandCard(
    event: IslandEvent,
    showInlineReply: Boolean,
    onToggleInlineReply: () -> Unit,
    onSendReply: (com.expressiveisland.app.service.RemoteInputReplyAction, String) -> Unit,
    onCollapse: () -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onMediaSeekTo: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        when (event) {
            is IslandEvent.MediaPlayback -> {
                ExpandedMediaCard(
                    media = event,
                    onOpenApp = onOpenApp,
                    onCollapse = onCollapse,
                    onPlayPause = onMediaPlayPause,
                    onNext = onMediaNext,
                    onPrevious = onMediaPrevious,
                    onSeekTo = onMediaSeekTo
                )
            }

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
                LaunchedEffect(event.key) {
                    while (true) {
                        nowMs = System.currentTimeMillis()
                        delay(500L)
                    }
                }
                val sec = if (event.countDown) {
                    ((event.baseEpochMs - nowMs) / 1000L).coerceAtLeast(0L)
                } else {
                    ((nowMs - event.baseEpochMs) / 1000L).coerceAtLeast(0L)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2B2210)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Alarm, null, tint = IslandTokens.StatusAmber)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "%02d:%02d".format(sec / 60L, sec % 60L),
                            color = IslandTokens.StatusAmber,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    CloseIconButton(onCollapse)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill("Open App", Icons.AutoMirrored.Rounded.OpenInNew, IslandTokens.AccentBluePrimary, onOpenApp, Modifier.weight(1f))
                    ActionPill("Dismiss", Icons.Rounded.DeleteOutline, IslandTokens.StatusRed, onDismiss, Modifier.weight(1f))
                }
            }

            is IslandEvent.Download -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(IslandTokens.IconBadgeDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = IslandTokens.AccentBluePrimary)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (event.indeterminate) event.text.ifBlank { "In progress..." } else "${event.percent}% complete",
                            color = IslandTokens.AccentBluePrimary,
                            fontSize = 13.sp
                        )
                    }
                    CloseIconButton(onCollapse)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF283040))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (event.indeterminate) 0.45f else (event.percent / 100f).coerceIn(0.02f, 1f))
                            .height(6.dp)
                            .background(IslandTokens.AccentBluePrimary)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill("Open App", Icons.AutoMirrored.Rounded.OpenInNew, IslandTokens.AccentBluePrimary, onOpenApp, Modifier.weight(1f))
                    ActionPill("Dismiss", Icons.Rounded.DeleteOutline, IslandTokens.StatusRed, onDismiss, Modifier.weight(1f))
                }
            }

            is IslandEvent.Call -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bmp = event.icon
                    if (bmp != null && !bmp.isRecycled) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = event.callerName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(IslandTokens.StatusGreenBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Call, null, tint = IslandTokens.StatusGreen)
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.callerName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(event.statusText, color = IslandTokens.StatusGreen, fontSize = 13.sp)
                    }
                    CloseIconButton(onCollapse)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill("Open Call", Icons.AutoMirrored.Rounded.OpenInNew, IslandTokens.StatusGreen, onOpenApp, Modifier.weight(1f))
                    ActionPill("Dismiss", Icons.Rounded.Close, IslandTokens.StatusRed, onDismiss, Modifier.weight(1f))
                }
            }

            is IslandEvent.Charging -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MiniProgressRing(event.batteryPercent / 100f, IslandTokens.StatusGreen, Modifier.size(42.dp))
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Charging • ${event.batteryPercent}%", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("Power connected", color = IslandTokens.StatusGreen, fontSize = 13.sp)
                    }
                    CloseIconButton(onCollapse)
                }
            }

            is IslandEvent.Bluetooth -> {
                val accent = if (event.connected) IslandTokens.AccentBluePrimary else IslandTokens.StatusRed
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(42.dp).clip(CircleShape).background(IslandTokens.IconBadgeDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Bluetooth, null, tint = accent)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.deviceName, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (event.connected) "Bluetooth connected" else "Bluetooth disconnected", color = accent, fontSize = 13.sp)
                    }
                    CloseIconButton(onCollapse)
                }
            }

            else -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Expressive Island", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    CloseIconButton(onCollapse)
                }
            }
        }
    }
}

@Composable
private fun ExpandedMediaCard(
    media: IslandEvent.MediaPlayback,
    onOpenApp: () -> Unit,
    onCollapse: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit
) {
    var tickerMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(media.isPlaying, media.updatedAtElapsedMs) {
        while (media.isPlaying) {
            tickerMs = SystemClock.elapsedRealtime()
            delay(250L)
        }
    }

    val durationMs = media.durationMs.coerceAtLeast(0L)
    val livePosMs = media.estimatedPositionMs(tickerMs)
    val currentFraction = if (isScrubbing) {
        scrubFraction
    } else if (durationMs > 0L) {
        (livePosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedPosMs = if (isScrubbing) (durationMs * scrubFraction).roundToLong() else livePosMs
    val remainingMs = (durationMs - displayedPosMs).coerceAtLeast(0L)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenApp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val art = media.albumArt
        if (art != null && !art.isRecycled) {
            Image(
                bitmap = art.asImageBitmap(),
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF3E4C6E), Color(0xFF232A3C)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Image, null, tint = Color(0xFF9FB0D4), modifier = Modifier.size(28.dp))
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = media.title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = media.artist.ifBlank { media.packageName },
                color = Color(0xFF9CA3AF),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        CloseIconButton(onCollapse)
    }

    Spacer(modifier = Modifier.height(10.dp))
    Slider(
        value = currentFraction,
        onValueChange = {
            isScrubbing = true
            scrubFraction = it
        },
        onValueChangeFinished = {
            if (durationMs > 0L) {
                onSeekTo((durationMs * scrubFraction).roundToLong())
            }
            isScrubbing = false
        },
        enabled = durationMs > 0L,
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color(0xFFB5CCE8),
            inactiveTrackColor = Color(0xFF343D4E)
        ),
        modifier = Modifier.height(26.dp)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = formatDurationMs(displayedPosMs),
            color = Color(0xFFD1D5DB),
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = if (durationMs > 0L) "-${formatDurationMs(remainingMs)}" else "",
            color = Color(0xFFD1D5DB),
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace
        )
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFF252E3F))
                .clickable(onClick = onPrevious),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (media.isPlaying) "Pause" else "Play",
                tint = Color.Black,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFF252E3F))
                .clickable(onClick = onNext),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White)
        }
    }
}

@Composable
private fun ExpandedNotificationCard(
    notification: IslandEvent.Notification,
    showInlineReply: Boolean,
    onToggleInlineReply: () -> Unit,
    onSendReply: (com.expressiveisland.app.service.RemoteInputReplyAction, String) -> Unit,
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenApp),
        verticalAlignment = Alignment.Top
    ) {
        val iconBmp = notification.icon
        if (iconBmp != null && !iconBmp.isRecycled) {
            Image(
                bitmap = iconBmp.asImageBitmap(),
                contentDescription = notification.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(IslandTokens.IconBadgeDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Notifications, null, tint = IslandTokens.AccentBluePrimary)
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = notification.title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (notification.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = notification.text,
                    color = Color(0xFFD1D5DB),
                    fontSize = 14.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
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
                if (replyText.isEmpty()) {
                    Text(
                        text = "${action.label}...",
                        color = Color(0xFF9CA3AF),
                        fontSize = 14.sp
                    )
                }
                BasicTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(IslandTokens.AccentBluePrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (replyText.isNotBlank()) onSendReply(action, replyText)
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(IslandTokens.AccentBluePrimary)
                    .clickable(enabled = replyText.isNotBlank()) {
                        onSendReply(action, replyText)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send reply",
                    tint = IslandTokens.AccentBlueDarkText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionPill(
            label = "Open App",
            icon = Icons.AutoMirrored.Rounded.OpenInNew,
            tint = IslandTokens.AccentBluePrimary,
            onClick = onOpenApp,
            modifier = Modifier.weight(1f)
        )
        if (notification.replyAction != null) {
            ActionPill(
                label = notification.replyAction.label,
                icon = Icons.AutoMirrored.Rounded.Reply,
                tint = IslandTokens.StatusGreen,
                onClick = onToggleInlineReply,
                modifier = Modifier.weight(1f)
            )
        }
        ActionPill(
            label = "Dismiss",
            icon = Icons.Rounded.DeleteOutline,
            tint = IslandTokens.StatusRed,
            onClick = onDismiss,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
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
            Text(
                text = label,
                color = tint,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CloseIconButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color(0xFF202632))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.Close, "Collapse", tint = Color(0xFF9CA3AF), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun LiveEqualizerBars(isPlaying: Boolean, color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "eqBars")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eqPhase"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(0f, 1.3f, 2.6f, 3.9f).forEach { offset ->
            val h = if (isPlaying) {
                5.dp + 12.dp * (sin(phase + offset) * 0.5f + 0.5f)
            } else {
                4.dp
            }
            Box(
                modifier = Modifier
                    .width(2.8.dp)
                    .height(h)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
private fun MiniProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokePx = 2.2.dp.toPx()
        drawCircle(
            color = color.copy(alpha = 0.25f),
            style = Stroke(width = strokePx)
        )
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
    LaunchedEffect(Unit) {
        shackleOpen.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        checkProgress.animateTo(1f, tween(340, easing = IslandMotion.EmphasizedDecelerate))
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            val shift = -w * 0.14f * shackleOpen.value
            val p = Path().apply {
                moveTo(w * 0.28f + shift, h * 0.48f)
                lineTo(w * 0.28f + shift, h * 0.30f)
                cubicTo(w * 0.28f + shift, h * 0.08f, w * 0.72f + shift, h * 0.08f, w * 0.72f + shift, h * 0.30f)
            }
            drawPath(p, color = Color.White, style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round))
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.20f, h * 0.46f),
                size = Size(w * 0.60f, h * 0.44f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
            )
        }
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            drawCircle(color = IslandTokens.AccentBluePrimary, style = Stroke(width = 1.8.dp.toPx()))
            val p = checkProgress.value
            if (p > 0f) {
                val f = (p / 0.42f).coerceIn(0f, 1f)
                val s = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                val sx = w * 0.28f; val sy = h * 0.52f
                val mx = w * 0.44f; val my = h * 0.68f
                val ex = w * 0.73f; val ey = h * 0.34f
                val path = Path().apply {
                    moveTo(sx, sy)
                    lineTo(sx + (mx - sx) * f, sy + (my - sy) * f)
                    if (s > 0f) lineTo(mx + (ex - mx) * s, my + (ey - my) * s)
                }
                drawPath(path, IslandTokens.AccentBluePrimary, style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

private fun formatDurationMs(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(total / 60L, total % 60L)
}

private fun parseColorSafe(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }
        .getOrDefault(Color(0xFF4285FF))
