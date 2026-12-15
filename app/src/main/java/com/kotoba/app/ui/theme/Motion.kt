package com.kotoba.app.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.math.abs

/**
 * Crisp, critically-damped Material 3 motion tokens calibrated for 120Hz/144Hz displays.
 */
object KotobaMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    // Crisp critically-damped spring for pager snaps & tab glides (~210ms settle, zero wobble)
    fun pagerSnapSpring() = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 880f
    )

    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.92f,
        stiffness = 620f
    )

    /**
     * Snappy Material 3 Shared-Axis X transition for hierarchical push/pop.
     */
    fun sharedAxisX(forward: Boolean): ContentTransform {
        val dir = if (forward) 1 else -1
        val enter = slideInHorizontally(
            animationSpec = tween(durationMillis = 220, easing = EmphasizedDecelerate),
            initialOffsetX = { fullWidth -> (fullWidth * 0.08f * dir).toInt() }
        ) + fadeIn(
            animationSpec = tween(durationMillis = 160, easing = StandardEasing)
        )
        val exit = slideOutHorizontally(
            animationSpec = tween(durationMillis = 150, easing = EmphasizedAccelerate),
            targetOffsetX = { fullWidth -> (-fullWidth * 0.05f * dir).toInt() }
        ) + fadeOut(
            animationSpec = tween(durationMillis = 110, easing = EmphasizedAccelerate)
        )
        return enter togetherWith exit
    }

    val sessionEnter: EnterTransition =
        slideInVertically(
            animationSpec = tween(durationMillis = 260, easing = EmphasizedDecelerate),
            initialOffsetY = { (it * 0.07f).toInt() }
        ) + scaleIn(
            initialScale = 0.97f,
            animationSpec = tween(durationMillis = 260, easing = EmphasizedDecelerate)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 170, easing = StandardEasing)
        )

    val sessionExit: ExitTransition =
        slideOutVertically(
            animationSpec = tween(durationMillis = 180, easing = EmphasizedAccelerate),
            targetOffsetY = { (it * 0.07f).toInt() }
        ) + scaleOut(
            targetScale = 0.97f,
            animationSpec = tween(durationMillis = 180, easing = EmphasizedAccelerate)
        ) + fadeOut(
            animationSpec = tween(durationMillis = 130, easing = EmphasizedAccelerate)
        )
}

/**
 * Pure sub-pixel Float VSync-locked spline fling behavior calibrated for 120Hz/144Hz displays.
 *
 * Uses Compose's exact `frameTimeNanos` choreographer timestamps and Float deltas (eliminating
 * the 1ms `uptimeMillis` drift and integer pixel stepping of `OverScroller.currY`), while gently
 * boosting initial flick responsiveness to feel effortless and glued to the finger.
 */
@Composable
fun rememberNativeAndroidFlingBehavior(): FlingBehavior {
    val flingSpec = rememberSplineBasedDecay<Float>()
    return remember(flingSpec) { FluidSplineFlingBehavior(flingSpec) }
}

private class FluidSplineFlingBehavior(
    private val flingDecay: DecayAnimationSpec<Float>
) : FlingBehavior {

    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        if (abs(initialVelocity) <= 1f) return initialVelocity

        // Gentle boost so short thumb flicks feel light & responsive without losing precision
        val boostedVelocity = initialVelocity * 1.14f
        var velocityLeft = boostedVelocity
        var lastValue = 0f

        AnimationState(
            initialValue = 0f,
            initialVelocity = boostedVelocity
        ).animateDecay(flingDecay) {
            val delta = value - lastValue
            val consumed = scrollBy(delta)
            lastValue = value
            velocityLeft = this.velocity
            if (abs(delta - consumed) > 0.5f) {
                cancelAnimation()
            }
        }
        return velocityLeft
    }
}
