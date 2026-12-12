package com.kotoba.app.ui.theme

import android.content.Context
import android.view.ViewConfiguration
import android.widget.OverScroller
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Crisp, critically-damped Material 3 motion tokens calibrated for 120Hz displays.
 * Tuned for immediate finger response with zero sluggish asymptotic tail.
 */
object KotobaMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    // Crisp critically-damped spring for pager snaps & tab glides (~220ms settle, zero wobble)
    fun pagerSnapSpring() = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 850f
    )

    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.92f,
        stiffness = 620f
    )

    /**
     * Snappy Material 3 Shared-Axis X transition for hierarchical push/pop (zero fade delay).
     */
    fun sharedAxisX(forward: Boolean): ContentTransform {
        val dir = if (forward) 1 else -1
        val enter = slideInHorizontally(
            animationSpec = tween(durationMillis = 230, easing = EmphasizedDecelerate),
            initialOffsetX = { fullWidth -> (fullWidth * 0.10f * dir).toInt() }
        ) + fadeIn(
            animationSpec = tween(durationMillis = 180, easing = StandardEasing)
        )
        val exit = slideOutHorizontally(
            animationSpec = tween(durationMillis = 160, easing = EmphasizedAccelerate),
            targetOffsetX = { fullWidth -> (-fullWidth * 0.06f * dir).toInt() }
        ) + fadeOut(
            animationSpec = tween(durationMillis = 110, easing = EmphasizedAccelerate)
        )
        return enter togetherWith exit
    }

    /**
     * Crisp Material 3 modal rise-up transition for Active Recall Session.
     */
    val sessionEnter: EnterTransition =
        slideInVertically(
            animationSpec = tween(durationMillis = 270, easing = EmphasizedDecelerate),
            initialOffsetY = { (it * 0.08f).toInt() }
        ) + scaleIn(
            initialScale = 0.97f,
            animationSpec = tween(durationMillis = 270, easing = EmphasizedDecelerate)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 180, easing = StandardEasing)
        )

    val sessionExit: ExitTransition =
        slideOutVertically(
            animationSpec = tween(durationMillis = 190, easing = EmphasizedAccelerate),
            targetOffsetY = { (it * 0.08f).toInt() }
        ) + scaleOut(
            targetScale = 0.97f,
            animationSpec = tween(durationMillis = 190, easing = EmphasizedAccelerate)
        ) + fadeOut(
            animationSpec = tween(durationMillis = 140, easing = EmphasizedAccelerate)
        )
}

/**
 * Native Android scroll physics powered directly by `android.widget.OverScroller`
 * (the exact platform engine behind RecyclerView, inheriting OEM ROM tuning such as
 * ColorOS / OxygenOS / HyperOS / One UI fluid friction & deceleration curves)
 * driven 1:1 on Choreographer VSync frames.
 */
@Composable
fun rememberNativeAndroidFlingBehavior(): FlingBehavior {
    val context = LocalContext.current
    return remember(context) { NativeAndroidFlingBehavior(context.applicationContext) }
}

private class NativeAndroidFlingBehavior(
    private val context: Context
) : FlingBehavior {

    private val viewConfig by lazy { ViewConfiguration.get(context) }

    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val minVel = viewConfig.scaledMinimumFlingVelocity.toFloat()
        if (abs(initialVelocity) < minVel) {
            return 0f
        }

        val maxVel = viewConfig.scaledMaximumFlingVelocity
        val clampedVel = (initialVelocity * 1.10f).roundToInt().coerceIn(-maxVel, maxVel)

        val scroller = OverScroller(context)
        scroller.setFriction(ViewConfiguration.getScrollFriction())
        scroller.fling(
            /* startX = */ 0,
            /* startY = */ 0,
            /* velocityX = */ 0,
            /* velocityY = */ clampedVel,
            /* minX = */ 0,
            /* maxX = */ 0,
            /* minY = */ -500_000_000,
            /* maxY = */ 500_000_000
        )

        var lastY = 0
        var remainingVelocity = 0f

        try {
            while (scroller.computeScrollOffset()) {
                val currY = scroller.currY
                val delta = currY - lastY
                if (delta != 0) {
                    val consumed = scrollBy(delta.toFloat())
                    lastY = currY
                    if (abs(delta - consumed) > 0.5f) {
                        val speed = scroller.currVelocity.takeIf { it.isFinite() } ?: 0f
                        remainingVelocity = sign(initialVelocity) * speed
                        scroller.forceFinished(true)
                        break
                    }
                }
                if (scroller.isFinished) break
                withFrameNanos { /* Lock strictly to display VSync */ }
            }
        } finally {
            scroller.forceFinished(true)
        }
        return remainingVelocity
    }
}
