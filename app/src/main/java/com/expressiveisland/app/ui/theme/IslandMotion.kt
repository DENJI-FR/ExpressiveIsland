package com.expressiveisland.app.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay

/**
 * Pixel / Material 3 Expressive motion language tokens:
 * - Emphasized decelerate/accelerate cubic-bezier curves for crisp screen transitions
 * - Expressive spatial springs (subtle organic overshoot) for capsule morphs and controls
 * - Effects springs (no overshoot) for opacity, color, and glow transitions
 */
object IslandMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val EmphasizedStandard = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = 380f
    )

    fun <T> bouncyCapsuleSpring() = spring<T>(
        dampingRatio = 0.64f,
        stiffness = 340f
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = 520f
    )

    fun <T> effectsSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 420f
    )

    val ScreenEnter: EnterTransition =
        slideInHorizontally(
            initialOffsetX = { fullWidth -> (fullWidth * 0.14f).toInt() },
            animationSpec = tween(durationMillis = 360, easing = EmphasizedDecelerate)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 220, delayMillis = 40, easing = EmphasizedDecelerate)
        ) + scaleIn(
            initialScale = 0.96f,
            animationSpec = tween(durationMillis = 360, easing = EmphasizedDecelerate)
        )

    val ScreenExit: ExitTransition =
        slideOutHorizontally(
            targetOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() },
            animationSpec = tween(durationMillis = 260, easing = EmphasizedAccelerate)
        ) + fadeOut(
            animationSpec = tween(durationMillis = 160, easing = EmphasizedAccelerate)
        ) + scaleOut(
            targetScale = 0.97f,
            animationSpec = tween(durationMillis = 260, easing = EmphasizedAccelerate)
        )

    val ScreenPopEnter: EnterTransition =
        slideInHorizontally(
            initialOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() },
            animationSpec = tween(durationMillis = 320, easing = EmphasizedDecelerate)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 220, easing = EmphasizedDecelerate)
        ) + scaleIn(
            initialScale = 0.97f,
            animationSpec = tween(durationMillis = 320, easing = EmphasizedDecelerate)
        )

    val ScreenPopExit: ExitTransition =
        slideOutHorizontally(
            targetOffsetX = { fullWidth -> (fullWidth * 0.16f).toInt() },
            animationSpec = tween(durationMillis = 260, easing = EmphasizedAccelerate)
        ) + fadeOut(
            animationSpec = tween(durationMillis = 160, easing = EmphasizedAccelerate)
        ) + scaleOut(
            targetScale = 0.96f,
            animationSpec = tween(durationMillis = 260, easing = EmphasizedAccelerate)
        )
}

/**
 * Adds Pixel-style tactile spring press scale without swallowing child clicks.
 */
fun Modifier.expressivePressScale(
    pressedScale: Float = 0.97f,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = IslandMotion.snappySpring(),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
        }
}

/**
 * Staggered Pixel card reveal on first composition for ultra-smooth page arrivals.
 */
fun Modifier.expressiveStaggeredEntry(
    index: Int,
    stepDelayMs: Int = 32
): Modifier = composed {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index > 0) delay((index.coerceAtMost(8) * stepDelayMs).toLong())
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = IslandMotion.EmphasizedDecelerate),
        label = "staggerAlpha"
    )
    val translationY by animateFloatAsState(
        targetValue = if (visible) 0f else 24f,
        animationSpec = IslandMotion.spatialSpring(),
        label = "staggerY"
    )
    this.graphicsLayer {
        this.alpha = alpha
        this.translationY = translationY
    }
}
