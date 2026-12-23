package com.kotoba.app.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Material 3 Expressive (Android 16 / Google Pixel) design tokens & signature organic primitives:
 * - Clean 5-tier tonal surface hierarchy:
 *   Light: backdrop (`surfaceContainerLow`) -> card (`surfaceContainerLowest`) -> nested (`surfaceContainerLow`)
 *   Dark:  backdrop (`surface`) -> card (`surfaceContainerLow`) -> nested (`surfaceContainer`)
 * - Adaptive elevated icon badge surface (prevents dark-mode black-hole collapse inside tonal cards)
 * - Signature M3 Expressive Scalloped Flower / Cookie shape ([M3CookieShape])
 * - 3-State Power-Aware Animated Wavy Progress Indicator ([M3WavyProgressIndicator])
 * - Morphing & Connected Segmented Shapes ([m3SegmentedShape], [m3HorizontalSegmentedShape])
 */
@Immutable
data class KotobaAtmosphere(
    val seed: KotobaThemeSeed,
    val isDark: Boolean,
    val heroCorner: Dp,
    val cardCorner: Dp,
    val tileCorner: Dp,
    val badgeCorner: Dp,
    val ctaCorner: Dp,
    val cardElevation: Dp,
    val titleFontFamily: FontFamily,
    val titleLetterSpacingSp: Float,
    val navBarBg: Color,
    val primarySeed: Color
) {
    val heroShape: RoundedCornerShape get() = RoundedCornerShape(heroCorner)
    val cardShape: RoundedCornerShape get() = RoundedCornerShape(cardCorner)
    val tileShape: RoundedCornerShape get() = RoundedCornerShape(tileCorner)
    val badgeShape: RoundedCornerShape get() = RoundedCornerShape(badgeCorner)
    val ctaShape: RoundedCornerShape get() = RoundedCornerShape(ctaCorner)

    /**
     * Exact M3 Expressive 4-tier surface hierarchy:
     * Page backdrop = `surface`, Washi card foreground = `surfaceContainerLowest`.
     */
    fun backdropSurface(scheme: ColorScheme): Color = scheme.surface

    fun cardSurface(scheme: ColorScheme): Color =
        if (isDark) scheme.surfaceContainerLow else scheme.surfaceContainerLowest

    /**
     * Nested item surface inside a card (prevents white-on-white collapse in Light Mode).
     */
    fun nestedSurface(scheme: ColorScheme): Color =
        if (isDark) scheme.surfaceContainer else scheme.surfaceContainerLow

    /**
     * Adaptive icon badge well inside tinted containers (white in Light, `surfaceContainerHigh` in Dark).
     */
    fun elevatedIconSurface(scheme: ColorScheme): Color =
        if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest

    fun cardBorder(scheme: ColorScheme): BorderStroke? = null

    /**
     * Semantic right/wrong colors harmonized ~8–10% toward the active theme's [primarySeed]
     * (Material Color Harmonization) so check/error states feel native inside Sakura, Indigo, Clay, etc.
     */
    val feedbackCorrectBg: Color
        get() = lerp(if (isDark) Color(0xFF15382E) else Color(0xFFD8F3E5), primarySeed, 0.08f)

    val feedbackCorrectAccent: Color
        get() = lerp(if (isDark) Color(0xFF7FD9B8) else Color(0xFF1B6B4F), primarySeed, 0.10f)

    val feedbackCorrectOnBg: Color
        get() = lerp(if (isDark) Color(0xFFD4F7E8) else Color(0xFF0A3828), primarySeed, 0.06f)

    val feedbackWrongBg: Color
        get() = lerp(if (isDark) Color(0xFF471E20) else Color(0xFFFCE3E1), primarySeed, 0.08f)

    val feedbackWrongAccent: Color
        get() = lerp(if (isDark) Color(0xFFF29692) else Color(0xFFB83B38), primarySeed, 0.10f)

    val feedbackWrongOnBg: Color
        get() = lerp(if (isDark) Color(0xFFFFDEDC) else Color(0xFF661A18), primarySeed, 0.06f)
}

val LocalKotobaAtmosphere = compositionLocalOf {
    buildAtmosphere(KotobaThemeSeed.DYNAMIC, false, SageMaterialYouLightScheme)
}

fun buildAtmosphere(
    seed: KotobaThemeSeed,
    isDark: Boolean,
    scheme: ColorScheme
): KotobaAtmosphere = KotobaAtmosphere(
    seed = seed,
    isDark = isDark,
    heroCorner = 28.dp,
    cardCorner = 24.dp,
    tileCorner = 16.dp,
    badgeCorner = 14.dp,
    ctaCorner = 50.dp,
    cardElevation = 0.dp,
    titleFontFamily = FontFamily.SansSerif,
    titleLetterSpacingSp = 0f,
    navBarBg = scheme.surface,
    primarySeed = scheme.primary
)

/**
 * Google Material 3 Expressive Signature "Cookie / Scalloped Flower" Shape:
 * Smooth multi-lobed organic silhouette used in Android 16 Pixel Weather, Clock & Digital Wellbeing.
 */
class M3CookieShape(
    private val lobes: Int = 10,
    private val amplitudeFraction: Float = 0.075f
) : Shape {
    private var cachedSize: Size = Size.Unspecified
    private var cachedOutline: Outline? = null

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        if (size == cachedSize) {
            cachedOutline?.let { return it }
        }
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = min(cx, cy) * (1f - amplitudeFraction)
        val amp = min(cx, cy) * amplitudeFraction
        val steps = lobes * 12
        val path = Path()
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseR + amp * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path).also {
            cachedSize = size
            cachedOutline = it
        }
    }
}

/**
 * 3-State Power-Aware Material 3 Expressive Wavy Progress Indicator (Android 16 style):
 * - 0%: Calm flat track + end stop dot (zero animation frames).
 * - 1%–99% (when [isActive] is true): Smooth 1dp-sampled animated sine wave + smoothstep ends + stop gap + end dot.
 * - 100%: Serene static gentle wave (stops infinite loop to eliminate distraction & 120Hz background battery burn).
 */
@Composable
fun M3WavyProgressIndicator(
    progress: Float,
    isActive: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeWidth: Dp = 4.2.dp,
    waveAmplitude: Dp = 2.6.dp,
    wavelength: Dp = 24.dp,
    alwaysWaveTrack: Boolean = true,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(14.dp)
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = KotobaMotion.expressiveSpatialSpring(),
        label = "m3WavyProgressValue"
    )
    val isInProgress = clamped > 0.01f && clamped < 0.995f
    val shouldAnimatePhase = isActive && isInProgress

    val phaseState = if (shouldAnimatePhase) {
        val infiniteTransition = rememberInfiniteTransition(label = "m3WavyProgress")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "m3WavePhase"
        )
    } else {
        null
    }

    // Completed wave scale: 0% -> gentle track wave stays visible, 1%..99% -> full wave, 100% -> calm static wave (0.85x)
    val targetAmpScale = when {
        clamped <= 0.01f -> 0.55f
        clamped >= 0.995f -> 0.85f
        else -> 1f
    }
    val ampScaleState = animateFloatAsState(
        targetValue = targetAmpScale,
        animationSpec = KotobaMotion.spatialSpring(),
        label = "m3WavyAmpScale"
    )

    val wavePath = remember { Path() }
    val trackWavePath = remember { Path() }
    // Cache static uncompleted wave track geometry so we NEVER rerun sin() on it while idle/scrolling
    val trackCache = remember { FloatArray(4) { -1f } } // [width, height, trackStart, strokePx]

    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val cy = size.height / 2f
        val pad = strokePx / 2f
        val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
        val drawnProgress = animatedProgress.coerceIn(0f, 1f)
        val activeEnd = pad + usableW * drawnProgress
        val gap = 6.dp.toPx()
        val wavelengthPx = wavelength.toPx().coerceAtLeast(12f)
        val taperZone = 10.dp.toPx()
        val stepPx = 3.dp.toPx().coerceAtLeast(2f)
        // Read animation states ONLY in the draw phase -> ZERO recompositions per frame!
        val wavePhase = phaseState?.value ?: 0f
        val ampScale = ampScaleState.value

        // 1. Uncompleted track: retains expressive wavy rhythm even at 0% (cached until geometry changes)
        if (drawnProgress < 0.99f) {
            val trackStart = if (drawnProgress > 0.01f) {
                (activeEnd + gap).coerceAtMost(size.width - pad)
            } else {
                pad + strokePx * 1.6f
            }
            if (trackStart < size.width - pad) {
                if (alwaysWaveTrack) {
                    val needsRebuild =
                        trackCache[0] != size.width ||
                            trackCache[1] != size.height ||
                            kotlin.math.abs(trackCache[2] - trackStart) > 0.5f ||
                            trackCache[3] != strokePx
                    if (needsRebuild) {
                        val trackAmpPx = waveAmplitude.toPx() * 0.52f
                        trackWavePath.rewind()
                        var x = trackStart
                        var first = true
                        while (x <= size.width - pad) {
                            val edgeLinear = min(
                                ((x - trackStart) / taperZone).coerceIn(0f, 1f),
                                ((size.width - pad - x) / taperZone).coerceIn(0f, 1f)
                            )
                            val smoothTaper = edgeLinear * edgeLinear * (3f - 2f * edgeLinear)
                            val y = cy + sin(((x - pad) / wavelengthPx) * 2.0 * PI).toFloat() *
                                trackAmpPx * smoothTaper
                            if (first) {
                                trackWavePath.moveTo(x, y)
                                first = false
                            } else {
                                trackWavePath.lineTo(x, y)
                            }
                            x += stepPx
                        }
                        trackWavePath.lineTo(size.width - pad, cy)
                        trackCache[0] = size.width
                        trackCache[1] = size.height
                        trackCache[2] = trackStart
                        trackCache[3] = strokePx
                    }
                    drawPath(
                        path = trackWavePath,
                        color = trackColor,
                        style = Stroke(width = strokePx * 0.85f, cap = StrokeCap.Round)
                    )
                } else {
                    drawLine(
                        color = trackColor,
                        start = Offset(trackStart, cy),
                        end = Offset(size.width - pad, cy),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
            }
            // Start-origin poise dot at 0% so progress feels ready to bloom!
            if (drawnProgress <= 0.01f) {
                drawCircle(
                    color = color,
                    radius = strokePx * 0.62f,
                    center = Offset(pad + strokePx * 0.15f, cy)
                )
            }
            // End stop dot
            drawCircle(
                color = color.copy(alpha = 0.45f),
                radius = strokePx * 0.42f,
                center = Offset(size.width - pad, cy)
            )
        }

        // 2. Zero-allocation 3dp-sampled Expressive Sine Wave along completed segment
        if (drawnProgress > 0.01f) {
            val amplitudePx = waveAmplitude.toPx() * ampScale
            wavePath.rewind()
            var x = pad
            var first = true
            while (x <= activeEnd) {
                val edgeLinear = min(
                    ((x - pad) / taperZone).coerceIn(0f, 1f),
                    ((activeEnd - x) / taperZone).coerceIn(0f, 1f)
                )
                val smoothTaper = edgeLinear * edgeLinear * (3f - 2f * edgeLinear)
                val y = cy + sin(((x - pad) / wavelengthPx) * 2.0 * PI - wavePhase).toFloat() *
                    amplitudePx * smoothTaper
                if (first) {
                    wavePath.moveTo(x, y)
                    first = false
                } else {
                    wavePath.lineTo(x, y)
                }
                x += stepPx
            }
            wavePath.lineTo(activeEnd, cy)
            drawPath(
                path = wavePath,
                color = color,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * M3 Expressive corner morphing shape: gently squares off corners on press like Pixel Android 16 buttons.
 */
@Composable
fun rememberM3MorphingShape(
    interactionSource: InteractionSource,
    baseCorner: Dp = 24.dp,
    pressedCorner: Dp = 14.dp
): RoundedCornerShape {
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed) pressedCorner else baseCorner,
        animationSpec = KotobaMotion.expressiveSpatialSpring(),
        label = "m3MorphCorner"
    )
    return RoundedCornerShape(corner)
}

/**
 * M3 Expressive morphing horizontal connected pill shape: inner/outer corners softly morph on press.
 */
@Composable
fun rememberM3HorizontalMorphingShape(
    index: Int,
    count: Int,
    interactionSource: InteractionSource,
    outerCorner: Dp = 22.dp,
    innerCorner: Dp = 6.dp,
    pressedOuterCorner: Dp = 14.dp,
    pressedInnerCorner: Dp = 12.dp
): RoundedCornerShape {
    val isPressed by interactionSource.collectIsPressedAsState()
    val outer by animateDpAsState(
        targetValue = if (isPressed) pressedOuterCorner else outerCorner,
        animationSpec = KotobaMotion.expressiveSpatialSpring(),
        label = "m3HorizOuter"
    )
    val inner by animateDpAsState(
        targetValue = if (isPressed) pressedInnerCorner else innerCorner,
        animationSpec = KotobaMotion.expressiveSpatialSpring(),
        label = "m3HorizInner"
    )
    return m3HorizontalSegmentedShape(index = index, count = count, outerCorner = outer, innerCorner = inner)
}

/**
 * Vertical Material 3 Expressive Segmented Connected Card Shape (outer 22dp, inner seam 4dp).
 */
fun m3SegmentedShape(
    index: Int,
    count: Int,
    outerCorner: Dp = 22.dp,
    innerCorner: Dp = 4.dp
): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(outerCorner)
    index == 0 -> RoundedCornerShape(
        topStart = outerCorner,
        topEnd = outerCorner,
        bottomStart = innerCorner,
        bottomEnd = innerCorner
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = innerCorner,
        topEnd = innerCorner,
        bottomStart = outerCorner,
        bottomEnd = outerCorner
    )
    else -> RoundedCornerShape(innerCorner)
}

/**
 * Horizontal Material 3 Expressive Connected Pill Strip Shape (outer 22dp, inner seam 6dp).
 */
fun m3HorizontalSegmentedShape(
    index: Int,
    count: Int,
    outerCorner: Dp = 22.dp,
    innerCorner: Dp = 6.dp
): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(outerCorner)
    index == 0 -> RoundedCornerShape(
        topStart = outerCorner,
        bottomStart = outerCorner,
        topEnd = innerCorner,
        bottomEnd = innerCorner
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = innerCorner,
        bottomStart = innerCorner,
        topEnd = outerCorner,
        bottomEnd = outerCorner
    )
    else -> RoundedCornerShape(innerCorner)
}

/**
 * Pure Material 3 Expressive tonal surface backdrop (elevates white cards cleanly in Light Mode).
 */
@Composable
fun KotobaAtmosphericBackdrop(
    modifier: Modifier = Modifier
) {
    val atmosphere = LocalKotobaAtmosphere.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(atmosphere.backdropSurface(MaterialTheme.colorScheme))
    )
}

@Composable
fun ThemeTransitionCurtain(
    targetSeed: KotobaThemeSeed,
    displayedSeed: KotobaThemeSeed,
    onCommitSeed: (KotobaThemeSeed) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(targetSeed) {
        if (targetSeed != displayedSeed) {
            onCommitSeed(targetSeed)
        }
    }
}
