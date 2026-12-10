package com.kotoba.app.ui.theme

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
