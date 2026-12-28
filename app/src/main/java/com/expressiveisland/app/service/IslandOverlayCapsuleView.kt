package com.expressiveisland.app.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.SweepGradient
import android.os.SystemClock
import android.view.Choreographer
import android.view.View
import kotlin.math.abs
import kotlin.math.sin

enum class OverlayCapsuleMode {
    IDLE,
    UNLOCKED,
    NOTIFICATION,
    CHARGING,
    BLUETOOTH
}

/**
 * Hardware-accelerated Dynamic Island overlay view using a damped harmonic oscillator spring
 * stepper (Choreographer-synced at 60/120Hz) for Pixel Material 3 Expressive capsule morphing.
 *
 * Includes the signature unlocked padlock + animated blue checkmark morph, notification pulse,
 * charging arc, Bluetooth concentric wave, rotating SweepGradient highlight, and OLED burn-in alpha.
 */
class IslandOverlayCapsuleView(context: Context) : View(context), Choreographer.FrameCallback {

    private var mode: OverlayCapsuleMode = OverlayCapsuleMode.IDLE
    private var baseWidthPx: Float = dp(112f)
    private var baseHeightPx: Float = dp(34f)
    private var contentAlphaFactor: Float = 1f
    private var effectAlphaFactor: Float = 1f
    private var strokeEnabled: Boolean = false
    private var animatedHighlightEnabled: Boolean = false
    private var strokeWidthPx: Float = dp(1.5f)
    private var strokeColor: Int = Color.parseColor("#4285FF")

    // Spring-animated dimensions (pixels) for zero-jank organic overshoot
    private var currentWidthPx: Float = baseWidthPx
    private var widthVelocity: Float = 0f
    private var targetWidthPx: Float = baseWidthPx

    private var currentHeightPx: Float = baseHeightPx
    private var heightVelocity: Float = 0f
    private var targetHeightPx: Float = baseHeightPx

    private var currentPopScale: Float = 1f
    private var popVelocity: Float = 0f

    private var modeStartElapsedMs: Long = SystemClock.elapsedRealtime()
    private var lastFrameNanos: Long = 0L
    private var highlightAngleDeg: Float = 0f
    private var choreographerRunning = false

    private val rect = RectF()
    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val matrix = Matrix()
    private val tempPath = Path()
    private var sweepShader: SweepGradient? = null
    private var cachedShaderColor: Int = Color.TRANSPARENT

    fun configure(
        baseWidthDp: Int,
        baseHeightDp: Int,
        strokeEnabled: Boolean,
        animatedHighlight: Boolean,
        strokeThicknessDp: Int,
        strokeColorHex: String
    ) {
        this.baseWidthPx = dp(baseWidthDp.toFloat())
        this.baseHeightPx = dp(baseHeightDp.toFloat())
        this.strokeEnabled = strokeEnabled || animatedHighlight
        this.animatedHighlightEnabled = animatedHighlight
        this.strokeWidthPx = dp(strokeThicknessDp.coerceAtLeast(1).toFloat())
        this.strokeColor = runCatching { Color.parseColor(strokeColorHex) }
            .getOrDefault(Color.parseColor("#4285FF"))
        if (cachedShaderColor != this.strokeColor) {
            cachedShaderColor = this.strokeColor
            sweepShader = null
        }
        updateTargetsForMode()
        ensureAnimating()
        invalidate()
    }

    fun setBurnInAlpha(contentAlpha: Float, effectAlpha: Float) {
        if (abs(contentAlphaFactor - contentAlpha) > 0.005f ||
            abs(effectAlphaFactor - effectAlpha) > 0.005f
        ) {
            contentAlphaFactor = contentAlpha.coerceIn(0f, 1f)
            effectAlphaFactor = effectAlpha.coerceIn(0f, 1f)
            invalidate()
        }
    }

    fun setMode(newMode: OverlayCapsuleMode) {
        if (mode != newMode || newMode != OverlayCapsuleMode.IDLE) {
            mode = newMode
            modeStartElapsedMs = SystemClock.elapsedRealtime()
            // Tactile Pixel spring impulse on state change
            popVelocity = 4.2f
            currentPopScale = 0.94f
            updateTargetsForMode()
            ensureAnimating()
        }
    }

    fun getCurrentMode(): OverlayCapsuleMode = mode

    private fun updateTargetsForMode() {
        when (mode) {
            OverlayCapsuleMode.IDLE -> {
                targetWidthPx = baseWidthPx
                targetHeightPx = baseHeightPx
            }
            OverlayCapsuleMode.UNLOCKED -> {
                targetWidthPx = maxOf(baseWidthPx, dp(132f))
                targetHeightPx = dp(38f)
            }
            OverlayCapsuleMode.NOTIFICATION -> {
                targetWidthPx = maxOf(baseWidthPx, dp(164f))
                targetHeightPx = dp(38f)
            }
            OverlayCapsuleMode.CHARGING -> {
                targetWidthPx = maxOf(baseWidthPx, dp(148f))
                targetHeightPx = dp(38f)
            }
            OverlayCapsuleMode.BLUETOOTH -> {
                targetWidthPx = maxOf(baseWidthPx, dp(152f))
                targetHeightPx = dp(38f)
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ensureAnimating()
    }

    override fun onDetachedFromWindow() {
        Choreographer.getInstance().removeFrameCallback(this)
        choreographerRunning = false
        super.onDetachedFromWindow()
    }

    private fun ensureAnimating() {
        if (!choreographerRunning && isAttachedToWindow && visibility == VISIBLE) {
            choreographerRunning = true
            lastFrameNanos = 0L
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        if (visibility == VISIBLE) {
            ensureAnimating()
        } else if (choreographerRunning) {
            Choreographer.getInstance().removeFrameCallback(this)
            choreographerRunning = false
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isAttachedToWindow || visibility != VISIBLE) {
            choreographerRunning = false
            return
        }

        val dt = if (lastFrameNanos == 0L) {
            1f / 60f
        } else {
            ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
        }
        lastFrameNanos = frameTimeNanos

        // Damped harmonic spring (dampingRatio ~ 0.64, stiffness ~ 300)
        val stiffness = 310f
        val damping = 22.5f

        val wForce = stiffness * (targetWidthPx - currentWidthPx) - damping * widthVelocity
        widthVelocity += wForce * dt
        currentWidthPx += widthVelocity * dt

        val hForce = stiffness * (targetHeightPx - currentHeightPx) - damping * heightVelocity
        heightVelocity += hForce * dt
        currentHeightPx += heightVelocity * dt

        val pForce = 460f * (1f - currentPopScale) - 24f * popVelocity
        popVelocity += pForce * dt
        currentPopScale += popVelocity * dt

        if (animatedHighlightEnabled) {
            highlightAngleDeg = (highlightAngleDeg + dt * 128f) % 360f
        }

        invalidate()

        val settling = abs(targetWidthPx - currentWidthPx) > 0.35f ||
            abs(widthVelocity) > 0.5f ||
            abs(targetHeightPx - currentHeightPx) > 0.35f ||
            abs(heightVelocity) > 0.5f ||
            abs(1f - currentPopScale) > 0.002f ||
            abs(popVelocity) > 0.02f

        val continuouslyAnimated = animatedHighlightEnabled || mode != OverlayCapsuleMode.IDLE

        if (settling || continuouslyAnimated) {
            Choreographer.getInstance().postFrameCallback(this)
        } else {
            currentWidthPx = targetWidthPx
            currentHeightPx = targetHeightPx
            currentPopScale = 1f
            choreographerRunning = false
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val w = currentWidthPx.coerceIn(dp(48f), width.toFloat())
        val h = currentHeightPx.coerceIn(dp(22f), height.toFloat())
        val radius = h / 2f

        canvas.save()
        canvas.scale(currentPopScale, currentPopScale, cx, cy)

        rect.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        canvas.drawRoundRect(rect, radius, radius, pillPaint)

        if (strokeEnabled) {
            val half = strokeWidthPx / 2f
            strokePaint.strokeWidth = strokeWidthPx
            if (animatedHighlightEnabled) {
                val shader = sweepShader ?: SweepGradient(
                    cx,
                    cy,
                    intArrayOf(
                        withAlpha(strokeColor, 0.14f * effectAlphaFactor),
                        withAlpha(strokeColor, effectAlphaFactor),
                        withAlpha(Color.WHITE, 0.90f * effectAlphaFactor),
                        withAlpha(strokeColor, 0.25f * effectAlphaFactor),
                        withAlpha(strokeColor, 0.14f * effectAlphaFactor)
                    ),
                    floatArrayOf(0f, 0.22f, 0.35f, 0.48f, 1f)
                ).also { sweepShader = it }
                matrix.setRotate(highlightAngleDeg, cx, cy)
                shader.setLocalMatrix(matrix)
                strokePaint.shader = shader
            } else {
                strokePaint.shader = null
                strokePaint.color = withAlpha(strokeColor, effectAlphaFactor)
            }
            rect.inset(half, half)
            canvas.drawRoundRect(rect, radius - half, radius - half, strokePaint)
            rect.inset(-half, -half)
        }

        val elapsedMs = (SystemClock.elapsedRealtime() - modeStartElapsedMs).coerceAtLeast(0L)
        val contentAlphaByte = (255 * contentAlphaFactor).toInt().coerceIn(0, 255)

        when (mode) {
            OverlayCapsuleMode.IDLE -> {
                iconPaint.color = Color.argb((contentAlphaByte * 0.65f).toInt(), 75, 85, 99)
                canvas.drawCircle(cx, cy, dp(4f), iconPaint)
            }

            OverlayCapsuleMode.UNLOCKED -> {
                drawUnlockedState(canvas, rect, elapsedMs, contentAlphaByte)
            }

            OverlayCapsuleMode.NOTIFICATION -> {
                drawNotificationState(canvas, rect, elapsedMs, contentAlphaByte)
            }

            OverlayCapsuleMode.CHARGING -> {
                drawChargingState(canvas, rect, elapsedMs, contentAlphaByte)
            }

            OverlayCapsuleMode.BLUETOOTH -> {
                drawBluetoothState(canvas, rect, elapsedMs, contentAlphaByte)
            }
        }

        canvas.restore()
    }

    private fun drawUnlockedState(canvas: Canvas, bounds: RectF, elapsedMs: Long, alpha: Int) {
        val shackleProgress = (elapsedMs / 260f).coerceIn(0f, 1f)
        val checkProgress = ((elapsedMs - 140f) / 340f).coerceIn(0f, 1f)
        val blue = Color.argb(alpha, 92, 169, 255)

        // Left: White unlocked padlock icon
        val lockSize = dp(18f)
        val lockLeft = bounds.left + dp(16f)
        val lockTop = bounds.centerY() - lockSize / 2f
        val shackleShift = -lockSize * 0.14f * shackleProgress

        iconStrokePaint.color = Color.argb(alpha, 255, 255, 255)
        iconStrokePaint.strokeWidth = dp(2f)
        tempPath.reset()
        tempPath.moveTo(lockLeft + lockSize * 0.28f + shackleShift, lockTop + lockSize * 0.48f)
        tempPath.lineTo(lockLeft + lockSize * 0.28f + shackleShift, lockTop + lockSize * 0.28f)
        tempPath.cubicTo(
            lockLeft + lockSize * 0.28f + shackleShift, lockTop + lockSize * 0.06f,
            lockLeft + lockSize * 0.72f + shackleShift, lockTop + lockSize * 0.06f,
            lockLeft + lockSize * 0.72f + shackleShift, lockTop + lockSize * 0.28f
        )
        canvas.drawPath(tempPath, iconStrokePaint)

        iconPaint.color = Color.argb(alpha, 255, 255, 255)
        val bodyRect = RectF(
            lockLeft + lockSize * 0.18f,
            lockTop + lockSize * 0.46f,
            lockLeft + lockSize * 0.82f,
            lockTop + lockSize * 0.90f
        )
        canvas.drawRoundRect(bodyRect, dp(2.4f), dp(2.4f), iconPaint)

        // Right: Blue circle ring + drawn checkmark
        val circleRadius = dp(11f)
        val circleCx = bounds.right - dp(24f)
        val circleCy = bounds.centerY()
        iconStrokePaint.color = blue
        iconStrokePaint.strokeWidth = dp(1.8f)
        canvas.drawCircle(circleCx, circleCy, circleRadius, iconStrokePaint)

        if (checkProgress > 0f) {
            val firstLeg = (checkProgress / 0.42f).coerceIn(0f, 1f)
            val secondLeg = ((checkProgress - 0.42f) / 0.58f).coerceIn(0f, 1f)
            val sX = circleCx - dp(4.8f)
            val sY = circleCy + dp(0.3f)
            val mX = circleCx - dp(1.2f)
            val mY = circleCy + dp(4.0f)
            val eX = circleCx + dp(5.2f)
            val eY = circleCy - dp(3.8f)

            tempPath.reset()
            tempPath.moveTo(sX, sY)
            tempPath.lineTo(sX + (mX - sX) * firstLeg, sY + (mY - sY) * firstLeg)
            if (secondLeg > 0f) {
                tempPath.lineTo(mX + (eX - mX) * secondLeg, mY + (eY - mY) * secondLeg)
            }
            iconStrokePaint.strokeWidth = dp(2f)
            canvas.drawPath(tempPath, iconStrokePaint)
        }
    }

    private fun drawNotificationState(canvas: Canvas, bounds: RectF, elapsedMs: Long, alpha: Int) {
        val phase = elapsedMs / 240f
        iconPaint.color = Color.argb(alpha, 92, 169, 255)
        canvas.drawCircle(bounds.left + dp(20f), bounds.centerY(), dp(6f), iconPaint)

        // Animated mini equalizer bars on the right
        val barRight = bounds.right - dp(18f)
        for (i in 0..3) {
            val barX = barRight - i * dp(5.2f)
            val barH = dp(5f + 10f * (0.5f + 0.5f * sin(phase + i * 1.15f)))
            val barRect = RectF(barX - dp(1.5f), bounds.centerY() - barH / 2f, barX + dp(1.5f), bounds.centerY() + barH / 2f)
            canvas.drawRoundRect(barRect, dp(2f), dp(2f), iconPaint)
        }
    }

    private fun drawChargingState(canvas: Canvas, bounds: RectF, elapsedMs: Long, alpha: Int) {
        val green = Color.argb(alpha, 34, 197, 94)
        val sweep = ((elapsedMs / 650f).coerceIn(0f, 1f)) * 290f

        iconPaint.color = green
        val bx = bounds.left + dp(22f)
        val by = bounds.centerY()
        tempPath.reset()
        tempPath.moveTo(bx + dp(1f), by - dp(8f))
        tempPath.lineTo(bx - dp(5f), by + dp(1f))
        tempPath.lineTo(bx, by + dp(1f))
        tempPath.lineTo(bx - dp(1.5f), by + dp(8f))
        tempPath.lineTo(bx + dp(5f), by - dp(1f))
        tempPath.lineTo(bx, by - dp(1f))
        tempPath.close()
        canvas.drawPath(tempPath, iconPaint)

        val arcRect = RectF(bounds.right - dp(32f), bounds.centerY() - dp(9f), bounds.right - dp(14f), bounds.centerY() + dp(9f))
        iconStrokePaint.color = Color.argb((alpha * 0.25f).toInt(), 34, 197, 94)
        iconStrokePaint.strokeWidth = dp(2.2f)
        canvas.drawCircle(arcRect.centerX(), arcRect.centerY(), dp(9f), iconStrokePaint)
        iconStrokePaint.color = green
        canvas.drawArc(arcRect, -90f, sweep, false, iconStrokePaint)
    }

    private fun drawBluetoothState(canvas: Canvas, bounds: RectF, elapsedMs: Long, alpha: Int) {
        val pulse = (elapsedMs % 1100L) / 1100f
        val blueCx = bounds.left + dp(22f)
        val blueCy = bounds.centerY()

        iconStrokePaint.color = Color.argb((alpha * (1f - pulse) * 0.7f).toInt(), 92, 169, 255)
        iconStrokePaint.strokeWidth = dp(1.6f)
        canvas.drawCircle(blueCx, blueCy, dp(5f + 7f * pulse), iconStrokePaint)

        iconPaint.color = Color.argb(alpha, 92, 169, 255)
        canvas.drawCircle(blueCx, blueCy, dp(4.5f), iconPaint)

        // Two subtle connected dots on the right
        iconPaint.color = Color.argb(alpha, 255, 255, 255)
        canvas.drawCircle(bounds.right - dp(26f), blueCy, dp(3f), iconPaint)
        canvas.drawCircle(bounds.right - dp(17f), blueCy, dp(3f), iconPaint)
    }

    private fun withAlpha(color: Int, factor: Float): Int {
        val a = (Color.alpha(color) * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
