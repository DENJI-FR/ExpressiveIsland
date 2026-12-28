package com.expressiveisland.app.util

import com.expressiveisland.app.model.BurnInLevel

data class BurnInAlpha(
    val contentAlpha: Float,
    val effectAlpha: Float,
    val isDimmed: Boolean
)

object BurnInController {
    /**
     * Computes progressive OLED burn-in protection alpha for persistent Always On Capsule
     * content and decorative effects (outline/highlight) based on inactivity elapsed time.
     */
    fun computeAlpha(
        enabled: Boolean,
        level: BurnInLevel,
        idleMillis: Long
    ): BurnInAlpha {
        if (!enabled || idleMillis <= level.idleDelayMs) {
            return BurnInAlpha(
                contentAlpha = 1f,
                effectAlpha = 1f,
                isDimmed = false
            )
        }

        val elapsedPastDelay = (idleMillis - level.idleDelayMs).toFloat()
        val progress = (elapsedPastDelay / level.fadeDurationMs.coerceAtLeast(1)).coerceIn(0f, 1f)
        val contentAlpha = 1f - (1f - level.targetContentAlpha) * progress
        val effectAlpha = 1f - (1f - level.targetEffectAlpha) * progress

        return BurnInAlpha(
            contentAlpha = contentAlpha,
            effectAlpha = effectAlpha,
            isDimmed = progress > 0f
        )
    }
}
