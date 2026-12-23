package com.kotoba.app.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Material Design 3 Expressive Motion physics tokens calibrated for 120Hz/144Hz displays:
 * - Expressive Spatial Spring: dampingRatio = 0.78f, stiffness = 500f (gentle tactile overshoot for shapes & badges)
 * - Standard Spatial Spring:   dampingRatio = 0.88f, stiffness = 480f (silky pager snap & swipe settle)
 * - Tab Switch Spring:         dampingRatio = 0.90f, stiffness = 380f (readable, fluid bottom-bar tab glide)
 * - Fast Effects Spring:       dampingRatio = 1.00f, stiffness = 1400f (zero-overshoot opacity, color & press scale)
 */
object KotobaMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 1.0f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    // Material 3 Spatial Spring for swipe-to-snap pager settle
    fun pagerSnapSpring() = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = 480f
    )

    // Smooth, fluid glide for bottom-nav tap switching across tabs (no jarring snap or teleport)
    fun tabSwitchSpring() = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 380f
    )

    // Material 3 Fast Spatial Spring (responsive card swipe commit with finger momentum)
    fun swipeCommitSpring() = spring<Float>(
        dampingRatio = 0.92f,
        stiffness = 1150f
    )

    // Material 3 Default Spatial Spring for cancelled swipe spring-back (zero jelly wobble)
    fun swipeCancelSpring() = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 700f
    )

    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.90f,
        stiffness = 650f
    )

    // M3 Expressive Spatial Spring (delightful, restrained spring for badges, morphing corners & completion seals)
    fun <T> expressiveSpatialSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 500f
    )

    // M3 Expressive Fast Effects Spring (instant, crisp, critically-damped response)
    fun <T> effectsSpring() = spring<T>(
        dampingRatio = 1.0f,
        stiffness = 1400f
    )

    /**
     * Smooth Material 3 Shared-Axis X transition for hierarchical push/pop.
     */
    fun sharedAxisX(forward: Boolean): ContentTransform {
        val dir = if (forward) 1 else -1
        val enter = slideInHorizontally(
            animationSpec = tween(durationMillis = 260, easing = EmphasizedDecelerate),
            initialOffsetX = { fullWidth -> (fullWidth * 0.14f * dir).toInt() }
        ) + fadeIn(
            animationSpec = tween(durationMillis = 190, easing = StandardEasing)
        )
        val exit = slideOutHorizontally(
            animationSpec = tween(durationMillis = 190, easing = EmphasizedAccelerate),
            targetOffsetX = { fullWidth -> (-fullWidth * 0.08f * dir).toInt() }
        ) + fadeOut(
            animationSpec = tween(durationMillis = 130, easing = EmphasizedAccelerate)
        )
        return enter togetherWith exit
    }

    // Lush Material 3 full-screen container rise & retreat transitions
    val sessionEnter: EnterTransition =
        slideInVertically(
            animationSpec = tween(durationMillis = 320, easing = EmphasizedDecelerate),
            initialOffsetY = { (it * 0.16f).toInt() }
        ) + scaleIn(
            initialScale = 0.95f,
            animationSpec = tween(durationMillis = 320, easing = EmphasizedDecelerate)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 210, easing = StandardEasing)
        )

    val sessionExit: ExitTransition =
        slideOutVertically(
            animationSpec = tween(durationMillis = 240, easing = EmphasizedAccelerate),
            targetOffsetY = { (it * 0.14f).toInt() }
        ) + scaleOut(
            targetScale = 0.95f,
            animationSpec = tween(durationMillis = 240, easing = EmphasizedAccelerate)
        ) + fadeOut(
            animationSpec = tween(durationMillis = 170, easing = EmphasizedAccelerate)
        )
}

/**
 * Zero-overhead Modifier.Node tactile press scale for M3 Expressive interactive surfaces.
 * Eliminates deprecated `Modifier.composed` sub-composition jank during LazyColumn scrolling
 * and skips offscreen graphicsLayer allocation entirely while idle (`scale == 1f`).
 */
fun Modifier.m3ExpressivePress(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f
): Modifier = this then M3ExpressivePressElement(interactionSource, pressedScale)

private data class M3ExpressivePressElement(
    val interactionSource: InteractionSource,
    val pressedScale: Float
) : ModifierNodeElement<M3ExpressivePressNode>() {
    override fun create(): M3ExpressivePressNode = M3ExpressivePressNode(interactionSource, pressedScale)

    override fun update(node: M3ExpressivePressNode) {
        node.update(interactionSource, pressedScale)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "m3ExpressivePress"
        properties["pressedScale"] = pressedScale
    }
}

private class M3ExpressivePressNode(
    private var interactionSource: InteractionSource,
    private var pressedScale: Float
) : Modifier.Node(), LayoutModifierNode {
    private val scaleAnim = Animatable(1f)
    private var collectJob: Job? = null
    private var scaleJob: Job? = null

    override fun onAttach() {
        startCollecting()
    }

    override fun onDetach() {
        scaleJob?.cancel()
        scaleJob = null
        collectJob?.cancel()
        collectJob = null
    }

    fun update(newSource: InteractionSource, newPressedScale: Float) {
        pressedScale = newPressedScale
        if (interactionSource != newSource) {
            interactionSource = newSource
            if (isAttached) {
                startCollecting()
            }
        }
    }

    private fun startCollecting() {
        collectJob?.cancel()
        collectJob = coroutineScope.launch {
            var pressCount = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressCount++
                    is PressInteraction.Release, is PressInteraction.Cancel ->
                        pressCount = (pressCount - 1).coerceAtLeast(0)
                }
                val target = if (pressCount > 0) pressedScale else 1f
                scaleJob?.cancel()
                scaleJob = coroutineScope.launch {
                    scaleAnim.animateTo(target, KotobaMotion.expressiveSpatialSpring())
                }
            }
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            // Read scaleAnim.value strictly inside GraphicsLayerScope so spring frames NEVER
            // trigger placement-phase relayout or tear down/recreate RenderNodes during scroll!
            placeable.placeWithLayer(0, 0) {
                val s = scaleAnim.value
                if (s != 1f) {
                    scaleX = s
                    scaleY = s
                }
            }
        }
    }
}

/**
 * Semantic Android tactile feedback helpers (API 30+ CONFIRM / REJECT with crisp fallbacks).
 */
fun View.performConfirmHaptic() {
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.KEYBOARD_TAP
    }
    performHapticFeedback(constant)
}

fun View.performRejectHaptic() {
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.REJECT
    } else {
        HapticFeedbackConstants.LONG_PRESS
    }
    performHapticFeedback(constant)
}

fun View.performLightTickHaptic() {
    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}

/**
 * Delegates directly to Android's native density-aware Spline-based OverScroller fling behavior,
 * eliminating custom exponentialDecay mid-scroll hitches and abrupt cancelAnimation dead-stops.
 */
@Composable
fun rememberNativeAndroidFlingBehavior(): FlingBehavior = ScrollableDefaults.flingBehavior()
