package com.expressiveisland.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveisland.app.ui.theme.IslandMotion
import com.expressiveisland.app.ui.theme.IslandTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

enum class CapsulePreviewState(val label: String) {
    IDLE("Idle"),
    UNLOCK("Unlock"),
    MEDIA("Media"),
    CHARGING("Charging"),
    BLUETOOTH("Bluetooth"),
    CALL("Call"),
    TIMER("Timer"),
    RECORDING("Recording")
}

@Composable
fun ExpressiveCapsulePreview(
    state: CapsulePreviewState,
    baseWidthDp: Int,
    outlineEnabled: Boolean,
    outlineThicknessDp: Int,
    outlineColor: Color,
    animatedHighlight: Boolean,
    highlightColor: Color,
    contentAlpha: Float = 1f,
    effectAlpha: Float = 1f,
    capsuleHeightDp: Dp = 36.dp,
    bounceIntensity: com.expressiveisland.app.model.BounceIntensity = com.expressiveisland.app.model.BounceIntensity.EXTRA_BOUNCY,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val targetWidth = when (state) {
        CapsulePreviewState.IDLE -> baseWidthDp.dp
        CapsulePreviewState.UNLOCK -> 134.dp
        CapsulePreviewState.MEDIA -> 178.dp
        CapsulePreviewState.CHARGING -> 154.dp
        CapsulePreviewState.BLUETOOTH -> 162.dp
        CapsulePreviewState.CALL -> 170.dp
        CapsulePreviewState.TIMER -> 148.dp
        CapsulePreviewState.RECORDING -> 108.dp
    }
    val targetHeight = when (state) {
        CapsulePreviewState.IDLE -> capsuleHeightDp
        CapsulePreviewState.UNLOCK -> 40.dp
        CapsulePreviewState.RECORDING -> 38.dp
        else -> 40.dp
    }

    val isExpanding = state != CapsulePreviewState.IDLE
    val capsuleSpring = androidx.compose.animation.core.spring<Dp>(
        dampingRatio = if (isExpanding) bounceIntensity.openDampingRatio else bounceIntensity.closeDampingRatio,
        stiffness = if (isExpanding) androidx.compose.animation.core.Spring.StiffnessMediumLow else androidx.compose.animation.core.Spring.StiffnessMedium
    )
    val popSpring = androidx.compose.animation.core.spring<Float>(
        dampingRatio = bounceIntensity.contentDampingRatio,
        stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
    )

    val width by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = capsuleSpring,
        label = "capsuleWidth"
    )
    val height by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = capsuleSpring,
        label = "capsuleHeight"
    )

    val popScale = remember { Animatable(1f) }
    LaunchedEffect(state, bounceIntensity) {
        popScale.snapTo(0.88f)
        popScale.animateTo(1f, animationSpec = popSpring)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "capsuleHighlight")
    val highlightAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "highlightAngle"
    )
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = IslandMotion.EmphasizedStandard),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breatheScale"
    )

    val strokeWidthPx = outlineThicknessDp.coerceAtLeast(1).dp
    val showStroke = outlineEnabled || animatedHighlight

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color.Black)
            .drawWithContent {
                drawContent()
                if (showStroke) {
                    val strokePx = strokeWidthPx.toPx()
                    val half = strokePx / 2f
                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                    if (animatedHighlight) {
                        rotate(degrees = highlightAngle, pivot = center) {
                            drawRoundRect(
                                brush = Brush.sweepGradient(
                                    0.0f to highlightColor.copy(alpha = 0.14f * effectAlpha),
                                    0.22f to highlightColor.copy(alpha = effectAlpha),
                                    0.35f to Color.White.copy(alpha = 0.9f * effectAlpha),
                                    0.48f to highlightColor.copy(alpha = 0.25f * effectAlpha),
                                    1.0f to highlightColor.copy(alpha = 0.14f * effectAlpha),
                                    center = center
                                ),
                                topLeft = Offset(half, half),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                cornerRadius = radius,
                                style = Stroke(width = strokePx)
                            )
                        }
                    } else {
                        drawRoundRect(
                            color = outlineColor.copy(alpha = effectAlpha),
                            topLeft = Offset(half, half),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = radius,
                            style = Stroke(width = strokePx)
                        )
                    }
                }
            }
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = state,
            transitionSpec = {
                (fadeIn(tween(220, easing = IslandMotion.EmphasizedDecelerate)) +
                    scaleIn(initialScale = 0.78f, animationSpec = IslandMotion.bouncyCapsuleSpring()))
                    .togetherWith(
                        fadeOut(tween(130, easing = IslandMotion.EmphasizedAccelerate)) +
                            scaleOut(targetScale = 0.85f, animationSpec = tween(130))
                    )
            },
            label = "capsuleContent"
        ) { target ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(contentAlpha)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                when (target) {
                    CapsulePreviewState.IDLE -> {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .graphicsLayer {
                                    scaleX = breatheScale
                                    scaleY = breatheScale
                                }
                                .clip(CircleShape)
                                .background(Color(0xFF4B5563))
                        )
                    }

                    CapsulePreviewState.UNLOCK -> {
                        UnlockCapsuleContent()
                    }

                    CapsulePreviewState.MEDIA -> {
                        MediaCapsuleContent()
                    }

                    CapsulePreviewState.CHARGING -> {
                        ChargingCapsuleContent()
                    }

                    CapsulePreviewState.BLUETOOTH -> {
                        BluetoothCapsuleContent()
                    }

                    CapsulePreviewState.CALL -> {
                        CallCapsuleContent()
                    }

                    CapsulePreviewState.TIMER -> {
                        TimerCapsuleContent()
                    }

                    CapsulePreviewState.RECORDING -> {
                        RecordingCapsuleContent(breatheScale = breatheScale)
                    }
                }
            }
        }
    }
}

/**
 * Exact recreation of the Pixel-inspired unlocked padlock + blue verified checkmark capsule.
 * Animates the padlock shackle swinging open and the checkmark stroke drawing smoothly.
 */
@Composable
private fun UnlockCapsuleContent() {
    val shackleOpen = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    val ringScale = remember { Animatable(0.5f) }

    LaunchedEffect(Unit) {
        shackleOpen.snapTo(0f)
        checkProgress.snapTo(0f)
        ringScale.snapTo(0.5f)
        shackleOpen.animateTo(1f, animationSpec = IslandMotion.bouncyCapsuleSpring())
    }
    LaunchedEffect(Unit) {
        delay(80L)
        ringScale.animateTo(1f, animationSpec = IslandMotion.bouncyCapsuleSpring())
        delay(60L)
        checkProgress.animateTo(1f, animationSpec = tween(360, easing = IslandMotion.EmphasizedDecelerate))
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // White unlocked padlock icon with animated shackle
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val shackleOffset = -w * 0.14f * shackleOpen.value
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)

            // Shackle (shifted right/up to show unlocked state)
            val shacklePath = Path().apply {
                moveTo(w * 0.28f + shackleOffset, h * 0.48f)
                lineTo(w * 0.28f + shackleOffset, h * 0.30f)
                cubicTo(
                    w * 0.28f + shackleOffset, h * 0.08f,
                    w * 0.72f + shackleOffset, h * 0.08f,
                    w * 0.72f + shackleOffset, h * 0.30f
                )
            }
            drawPath(shacklePath, color = Color.White, style = stroke)

            // Solid white padlock body
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.20f, h * 0.46f),
                size = Size(w * 0.60f, h * 0.44f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
            )
        }

        // Animated blue ring + stroke-drawn checkmark
        Canvas(
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = ringScale.value
                    scaleY = ringScale.value
                }
        ) {
            val w = size.width
            val h = size.height
            val ringStroke = 1.9.dp.toPx()
            drawCircle(
                color = IslandTokens.AccentBluePrimary,
                radius = (w - ringStroke) / 2f,
                style = Stroke(width = ringStroke)
            )

            val p = checkProgress.value
            if (p > 0f) {
                val firstLeg = (p / 0.42f).coerceIn(0f, 1f)
                val secondLeg = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                val start = Offset(w * 0.28f, h * 0.52f)
                val mid = Offset(w * 0.44f, h * 0.68f)
                val end = Offset(w * 0.73f, h * 0.34f)
                val path = Path().apply {
                    moveTo(start.x, start.y)
                    lineTo(
                        start.x + (mid.x - start.x) * firstLeg,
                        start.y + (mid.y - start.y) * firstLeg
                    )
                    if (secondLeg > 0f) {
                        lineTo(
                            mid.x + (end.x - mid.x) * secondLeg,
                            mid.y + (end.y - mid.y) * secondLeg
                        )
                    }
                }
                drawPath(
                    path = path,
                    color = IslandTokens.AccentBluePrimary,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

@Composable
private fun MediaCapsuleContent() {
    val infiniteTransition = rememberInfiniteTransition(label = "eq")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eqPhase"
    )

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(IslandTokens.ProIconStart, IslandTokens.ProIconEnd)
                        )
                    )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Midnight",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(0f, 1.3f, 2.6f, 3.8f).forEach { offset ->
                val norm = (sin(phase + offset) * 0.5f + 0.5f)
                val barHeight = 5.dp + 12.dp * norm
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(barHeight)
                        .clip(RoundedCornerShape(50))
                        .background(IslandTokens.AccentBluePrimary)
                )
            }
        }
    }
}

@Composable
private fun ChargingCapsuleContent() {
    val arcSweep = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        arcSweep.snapTo(0f)
        arcSweep.animateTo(270f, animationSpec = tween(750, easing = IslandMotion.EmphasizedDecelerate))
    }
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = IslandTokens.StatusGreen,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "82%",
                color = IslandTokens.StatusGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Canvas(modifier = Modifier.size(20.dp)) {
            val s = 2.4.dp.toPx()
            drawCircle(
                color = IslandTokens.StatusGreen.copy(alpha = 0.25f),
                style = Stroke(width = s)
            )
            drawArc(
                color = IslandTokens.StatusGreen,
                startAngle = -90f,
                sweepAngle = arcSweep.value,
                useCenter = false,
                style = Stroke(width = s, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun BluetoothCapsuleContent() {
    val infiniteTransition = rememberInfiniteTransition(label = "btPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = IslandMotion.EmphasizedDecelerate),
            repeatMode = RepeatMode.Restart
        ),
        label = "btWave"
    )
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(22.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = IslandTokens.AccentBluePrimary.copy(alpha = (1f - pulse) * 0.65f),
                    radius = (size.minDimension / 2f) * (0.55f + 0.45f * pulse),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
            Icon(
                imageVector = Icons.Rounded.Bluetooth,
                contentDescription = null,
                tint = IslandTokens.AccentBluePrimary,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = "Buds Pro",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CallCapsuleContent() {
    val infiniteTransition = rememberInfiniteTransition(label = "call")
    val wave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "callWave"
    )
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = null,
                tint = IslandTokens.StatusGreen,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "01:42",
                color = IslandTokens.StatusGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(0f, 1.8f, 3.4f).forEach { offset ->
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(4.dp + 10.dp * (sin(wave + offset) * 0.5f + 0.5f))
                        .clip(RoundedCornerShape(50))
                        .background(IslandTokens.StatusGreen)
                )
            }
        }
    }
}

@Composable
private fun TimerCapsuleContent() {
    val infiniteTransition = rememberInfiniteTransition(label = "timer")
    val sweep by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "timerSweep"
    )
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val s = 2.2.dp.toPx()
            drawCircle(
                color = IslandTokens.StatusAmber.copy(alpha = 0.25f),
                style = Stroke(width = s)
            )
            drawArc(
                color = IslandTokens.StatusAmber,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = s, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "04:58",
            color = IslandTokens.StatusAmber,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun RecordingCapsuleContent(breatheScale: Float) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val ringStroke = 1.6.dp.toPx()
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = (size.minDimension - ringStroke) / 2f,
            style = Stroke(width = ringStroke)
        )
        drawCircle(
            color = IslandTokens.StatusRed,
            radius = size.minDimension * 0.34f * (0.94f + 0.06f * breatheScale)
        )
    }
}
