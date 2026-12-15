package com.kotoba.app.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Distinct per-theme visual & tactile craft tokens so all 5 themes feel like 5 genuinely
 * different aesthetic worlds rather than simple color swaps:
 * - WASHI_BAMBOO : Warm Kyoto rice paper + Serif + deep emerald ink + delicate hairlines
 * - SAKURA_WASHI : Blush-to-ivory gradient + pillowy 28dp elevated frosted-white cards + drifting sakura
 * - AIZOME_INDIGO: Sharp 6dp Edo woodblock print cards + bold 1.4dp indigo outlines + rectangular CTA + Seigaiha
 * - MOMIJI_CLAY  : Dark Maki-e lacquer Hero with Champagne-Gold CTA & ring + toasted parchment + Serif + gold flecks
 * - DYNAMIC      : Vibrant multi-point Monet wallpaper aurora mesh + borderless elevated Pixel glass cards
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
    val cardBorderWidth: Dp,
    val cardBorderAlpha: Float,
    val titleFontFamily: FontFamily,
    val titleLetterSpacingSp: Float,
    val heroStart: Color,
    val heroEnd: Color,
    val heroAccent: Color,
    val heroCtaBg: Color,
    val heroCtaFg: Color,
    val bgGradientTop: Color,
    val bgGradientBottom: Color,
    val ambientWashTop: Color,
    val ambientWashAccent: Color,
    val navBarBg: Color,
    val navBarDividerColor: Color,
    val navBarDividerWidth: Dp,
    val watermarkKanji: String,
    val vibeTagline: String,
    val sectionOrnament: String
) {
    val heroShape: RoundedCornerShape get() = RoundedCornerShape(heroCorner)
    val cardShape: RoundedCornerShape get() = RoundedCornerShape(cardCorner)
    val tileShape: RoundedCornerShape get() = RoundedCornerShape(tileCorner)
    val badgeShape: RoundedCornerShape get() = RoundedCornerShape(badgeCorner)
    val ctaShape: RoundedCornerShape get() = RoundedCornerShape(ctaCorner)

    fun cardSurface(scheme: ColorScheme): Color = when (seed) {
        KotobaThemeSeed.WASHI_BAMBOO ->
            if (isDark) scheme.surfaceContainerLow else Color(0xFFFFFDF7)
        KotobaThemeSeed.SAKURA_WASHI ->
            if (isDark) Color(0xFF24191D) else Color(0xFFFFFFFF)
        KotobaThemeSeed.AIZOME_INDIGO ->
            if (isDark) Color(0xFF161B26) else Color(0xFFFAFBFD)
        KotobaThemeSeed.MOMIJI_CLAY ->
            if (isDark) Color(0xFF221813) else Color(0xFFFFFAF2)
        KotobaThemeSeed.DYNAMIC ->
            if (isDark) scheme.surfaceContainerHigh.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f)
    }

    fun cardBorder(scheme: ColorScheme): BorderStroke? {
        if (cardBorderWidth <= 0.dp || cardBorderAlpha <= 0f) return null
        val tint = when (seed) {
            KotobaThemeSeed.AIZOME_INDIGO -> scheme.primary.copy(alpha = cardBorderAlpha)
            KotobaThemeSeed.MOMIJI_CLAY -> Color(0xFFB56A3B).copy(alpha = cardBorderAlpha)
            KotobaThemeSeed.WASHI_BAMBOO -> scheme.primary.copy(alpha = cardBorderAlpha)
            KotobaThemeSeed.SAKURA_WASHI -> Color(0xFFD97B98).copy(alpha = cardBorderAlpha)
            KotobaThemeSeed.DYNAMIC -> scheme.primary.copy(alpha = cardBorderAlpha)
        }
        return BorderStroke(cardBorderWidth, tint)
    }
}

val LocalKotobaAtmosphere = compositionLocalOf {
    buildAtmosphere(KotobaThemeSeed.WASHI_BAMBOO, false, WashiBambooLightScheme)
}

fun buildAtmosphere(
    seed: KotobaThemeSeed,
    isDark: Boolean,
    scheme: ColorScheme
): KotobaAtmosphere = when (seed) {
    KotobaThemeSeed.WASHI_BAMBOO -> KotobaAtmosphere(
        seed = seed,
        isDark = isDark,
        heroCorner = 22.dp,
        cardCorner = 18.dp,
        tileCorner = 12.dp,
        badgeCorner = 12.dp,
        ctaCorner = 26.dp,
        cardElevation = 0.dp,
        cardBorderWidth = 0.9.dp,
        cardBorderAlpha = if (isDark) 0.28f else 0.18f,
        titleFontFamily = FontFamily.Serif,
        titleLetterSpacingSp = 0.3f,
        heroStart = if (isDark) Color(0xFF123A2F) else Color(0xFF143E33),
        heroEnd = if (isDark) Color(0xFF215546) else Color(0xFF275F4F),
        heroAccent = Color.White,
        heroCtaBg = Color(0xFFFFFDF7),
        heroCtaFg = Color(0xFF143E33),
        bgGradientTop = if (isDark) Color(0xFF111512) else Color(0xFFF3EFE2),
        bgGradientBottom = if (isDark) Color(0xFF141815) else Color(0xFFECE6D6),
        ambientWashTop = scheme.primary.copy(alpha = if (isDark) 0.18f else 0.11f),
        ambientWashAccent = scheme.tertiary.copy(alpha = if (isDark) 0.08f else 0.06f),
        navBarBg = if (isDark) Color(0xFF171B17) else Color(0xFFECE6D6),
        navBarDividerColor = scheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f),
        navBarDividerWidth = 0.8.dp,
        watermarkKanji = "竹",
        vibeTagline = "京都书院 · 墨竹宣纸",
        sectionOrnament = "┃"
    )

    KotobaThemeSeed.SAKURA_WASHI -> KotobaAtmosphere(
        seed = seed,
        isDark = isDark,
        heroCorner = 32.dp,
        cardCorner = 28.dp,
        tileCorner = 22.dp,
        badgeCorner = 50.dp,
        ctaCorner = 50.dp,
        cardElevation = 0.dp,
        cardBorderWidth = 0.85.dp,
        cardBorderAlpha = if (isDark) 0.24f else 0.22f,
        titleFontFamily = FontFamily.SansSerif,
        titleLetterSpacingSp = 0.4f,
        heroStart = if (isDark) Color(0xFF832A48) else Color(0xFFBC4768),
        heroEnd = if (isDark) Color(0xFFB85474) else Color(0xFFE98FA9),
        heroAccent = Color(0xFFFFF4F7),
        heroCtaBg = Color(0xFFFFF7FA),
        heroCtaFg = Color(0xFFA63657),
        bgGradientTop = if (isDark) Color(0xFF1C1216) else Color(0xFFFCE2EB),
        bgGradientBottom = if (isDark) Color(0xFF150F12) else Color(0xFFFFF6F9),
        ambientWashTop = Color(0xFFE86A92).copy(alpha = if (isDark) 0.22f else 0.18f),
        ambientWashAccent = Color(0xFFF6B48F).copy(alpha = if (isDark) 0.14f else 0.14f),
        navBarBg = if (isDark) Color(0xFF21161A) else Color(0xFFFCEBF1),
        navBarDividerColor = Color.Transparent,
        navBarDividerWidth = 0.dp,
        watermarkKanji = "桜",
        vibeTagline = "春日落樱 · 粉雾琉璃",
        sectionOrnament = "✿"
    )

    KotobaThemeSeed.AIZOME_INDIGO -> KotobaAtmosphere(
        seed = seed,
        isDark = isDark,
        heroCorner = 6.dp,
        cardCorner = 6.dp,
        tileCorner = 4.dp,
        badgeCorner = 4.dp,
        ctaCorner = 6.dp,
        cardElevation = 0.dp,
        cardBorderWidth = 1.4.dp,
        cardBorderAlpha = if (isDark) 0.42f else 0.34f,
        titleFontFamily = FontFamily.SansSerif,
        titleLetterSpacingSp = -0.15f,
        heroStart = if (isDark) Color(0xFF10224C) else Color(0xFF132856),
        heroEnd = if (isDark) Color(0xFF1F3C7A) else Color(0xFF24438A),
        heroAccent = Color(0xFFE8F0FF),
        heroCtaBg = Color(0xFFFAFBFD),
        heroCtaFg = Color(0xFF132856),
        bgGradientTop = if (isDark) Color(0xFF0E121B) else Color(0xFFE6ECF6),
        bgGradientBottom = if (isDark) Color(0xFF111622) else Color(0xFFEFF3FA),
        ambientWashTop = scheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f),
        ambientWashAccent = scheme.secondary.copy(alpha = if (isDark) 0.10f else 0.08f),
        navBarBg = if (isDark) Color(0xFF131823) else Color(0xFFFAFBFD),
        navBarDividerColor = scheme.primary.copy(alpha = if (isDark) 0.40f else 0.34f),
        navBarDividerWidth = 1.4.dp,
        watermarkKanji = "藍",
        vibeTagline = "江户染坊 · 青海波印",
        sectionOrnament = "▪"
    )

    KotobaThemeSeed.MOMIJI_CLAY -> KotobaAtmosphere(
        seed = seed,
        isDark = isDark,
        heroCorner = 14.dp,
        cardCorner = 14.dp,
        tileCorner = 10.dp,
        badgeCorner = 8.dp,
        ctaCorner = 12.dp,
        cardElevation = 0.dp,
        cardBorderWidth = 1.15.dp,
        cardBorderAlpha = if (isDark) 0.38f else 0.30f,
        titleFontFamily = FontFamily.Serif,
        titleLetterSpacingSp = 0.2f,
        // Dramatic Japanese Maki-e Lacquer (黑金漆器红叶) with Champagne Gold CTA & ring!
        heroStart = Color(0xFF341309),
        heroEnd = Color(0xFF832D12),
        heroAccent = Color(0xFFF4CA74),
        heroCtaBg = Color(0xFFF4CA74),
        heroCtaFg = Color(0xFF341309),
        bgGradientTop = if (isDark) Color(0xFF1B120E) else Color(0xFFF6E4D2),
        bgGradientBottom = if (isDark) Color(0xFF140D0A) else Color(0xFFFBEEE2),
        ambientWashTop = Color(0xFFD66A2B).copy(alpha = if (isDark) 0.22f else 0.18f),
        ambientWashAccent = Color(0xFFE6AD46).copy(alpha = if (isDark) 0.15f else 0.14f),
        navBarBg = if (isDark) Color(0xFF1E140F) else Color(0xFFF2DFCC),
        navBarDividerColor = Color(0xFFB56A3B).copy(alpha = if (isDark) 0.36f else 0.28f),
        navBarDividerWidth = 1.dp,
        watermarkKanji = "楓",
        vibeTagline = "岚山漆金 · 暮秋红叶",
        sectionOrnament = "◆"
    )

    KotobaThemeSeed.DYNAMIC -> KotobaAtmosphere(
        seed = seed,
        isDark = isDark,
        heroCorner = 28.dp,
        cardCorner = 24.dp,
        tileCorner = 16.dp,
        badgeCorner = 16.dp,
        ctaCorner = 50.dp,
        cardElevation = 0.dp,
        cardBorderWidth = 0.8.dp,
        cardBorderAlpha = if (isDark) 0.24f else 0.16f,
        titleFontFamily = FontFamily.SansSerif,
        titleLetterSpacingSp = 0f,
        heroStart = scheme.primary,
        heroEnd = scheme.tertiary,
        heroAccent = Color.White,
        heroCtaBg = Color.White,
        heroCtaFg = scheme.primary,
        bgGradientTop = scheme.background,
        bgGradientBottom = scheme.surfaceContainerLow,
        ambientWashTop = scheme.primary.copy(alpha = if (isDark) 0.30f else 0.24f),
        ambientWashAccent = scheme.tertiary.copy(alpha = if (isDark) 0.26f else 0.22f),
        navBarBg = scheme.surfaceContainerHigh.copy(alpha = 0.94f),
        navBarDividerColor = Color.Transparent,
        navBarDividerWidth = 0.dp,
        watermarkKanji = "彩",
        vibeTagline = "流体极光 · 莫奈动态",
        sectionOrnament = "✦"
    )
}

/**
 * Full-screen GPU-cached atmospheric backdrop drawn once behind the app shell (0 per-frame allocation).
 * Each theme has a distinctly visible background gradient and signature motif.
 */
@Composable
fun KotobaAtmosphericBackdrop(
    modifier: Modifier = Modifier
) {
    val atmosphere = LocalKotobaAtmosphere.current
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val baseGrad = Brush.verticalGradient(
                    colors = listOf(atmosphere.bgGradientTop, atmosphere.bgGradientBottom)
                )
                val topWash = Brush.radialGradient(
                    colors = listOf(atmosphere.ambientWashTop, Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.04f),
                    radius = w * 1.15f
                )
                val secondWash = Brush.radialGradient(
                    colors = listOf(atmosphere.ambientWashAccent, Color.Transparent),
                    center = Offset(w * 0.08f, h * 0.30f),
                    radius = w * 1.05f
                )
                val thirdWash = if (atmosphere.seed == KotobaThemeSeed.DYNAMIC) {
                    Brush.radialGradient(
                        colors = listOf(atmosphere.ambientWashTop.copy(alpha = atmosphere.ambientWashTop.alpha * 0.7f), Color.Transparent),
                        center = Offset(w * 0.92f, h * 0.72f),
                        radius = w * 0.95f
                    )
                } else null

                val motifColor = primary.copy(alpha = if (atmosphere.isDark) 0.13f else 0.11f)
                val motifAccent = tertiary.copy(alpha = if (atmosphere.isDark) 0.11f else 0.09f)

                onDrawBehind {
                    drawRect(baseGrad)
                    drawRect(topWash)
                    drawRect(secondWash)
                    if (thirdWash != null) drawRect(thirdWash)

                    when (atmosphere.seed) {
                        KotobaThemeSeed.WASHI_BAMBOO -> {
                            val x1 = w * 0.91f
                            val x2 = w * 0.96f
                            drawBambooStalk(x1, 0f, h * 0.42f, 5.dp.toPx(), motifColor)
                            drawBambooStalk(x2, h * 0.04f, h * 0.30f, 3.2.dp.toPx(), motifColor.copy(alpha = motifColor.alpha * 0.7f))
                            drawBambooLeaf(Offset(x1, h * 0.10f), -138f, 38.dp.toPx(), motifColor)
                            drawBambooLeaf(Offset(x1, h * 0.18f), -155f, 30.dp.toPx(), motifColor)
                            drawBambooLeaf(Offset(x2, h * 0.14f), -122f, 26.dp.toPx(), motifAccent)
                            // Subtle horizontal rice-paper fiber wisps
                            val fiber = primary.copy(alpha = if (atmosphere.isDark) 0.04f else 0.035f)
                            for (i in 1..6) {
                                val fy = h * (i * 0.15f)
                                drawLine(fiber, Offset(w * 0.05f, fy), Offset(w * 0.38f, fy + 4.dp.toPx()), strokeWidth = 1.dp.toPx())
                            }
                        }

                        KotobaThemeSeed.SAKURA_WASHI -> {
                            drawSakuraBlossom(Offset(w * 0.88f, h * 0.06f), 26.dp.toPx(), 18f, motifColor)
                            drawSakuraPetal(Offset(w * 0.68f, h * 0.12f), 10.dp.toPx(), -38f, motifColor)
                            drawSakuraPetal(Offset(w * 0.93f, h * 0.24f), 11.dp.toPx(), 55f, motifAccent)
                            drawSakuraPetal(Offset(w * 0.12f, h * 0.10f), 9.dp.toPx(), -18f, motifColor)
                            drawSakuraPetal(Offset(w * 0.06f, h * 0.48f), 10.dp.toPx(), 32f, motifColor)
                            drawSakuraPetal(Offset(w * 0.92f, h * 0.62f), 9.dp.toPx(), -24f, motifAccent)
                        }

                        KotobaThemeSeed.AIZOME_INDIGO -> {
                            drawSeigaihaPattern(
                                startY = 0f,
                                maxY = h * 0.24f,
                                radius = 22.dp.toPx(),
                                color = motifColor
                            )
                        }

                        KotobaThemeSeed.MOMIJI_CLAY -> {
                            val rayStroke = 32.dp.toPx()
                            drawLine(
                                color = motifAccent,
                                start = Offset(w * 0.52f, -20f),
                                end = Offset(w * 1.08f, h * 0.26f),
                                strokeWidth = rayStroke
                            )
                            drawLine(
                                color = motifColor,
                                start = Offset(w * 0.74f, -20f),
                                end = Offset(w * 1.14f, h * 0.18f),
                                strokeWidth = rayStroke * 0.65f
                            )
                            drawMapleStar(Offset(w * 0.86f, h * 0.10f), 22.dp.toPx(), 18f, motifColor)
                            drawMapleStar(Offset(w * 0.08f, h * 0.36f), 16.dp.toPx(), -22f, motifAccent)
                            val goldDust = Color(0xFFD99B29).copy(alpha = if (atmosphere.isDark) 0.22f else 0.18f)
                            drawCircle(goldDust, 2.5.dp.toPx(), Offset(w * 0.76f, h * 0.05f))
                            drawCircle(goldDust, 2.dp.toPx(), Offset(w * 0.92f, h * 0.20f))
                            drawCircle(goldDust, 2.2.dp.toPx(), Offset(w * 0.14f, h * 0.28f))
                        }

                        KotobaThemeSeed.DYNAMIC -> {
                            drawCircle(
                                color = motifColor,
                                radius = w * 0.40f,
                                center = Offset(w * 0.94f, h * 0.06f),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            drawFourPointStar(Offset(w * 0.86f, h * 0.09f), 14.dp.toPx(), motifColor)
                            drawFourPointStar(Offset(w * 0.10f, h * 0.24f), 10.dp.toPx(), motifAccent)
                        }
                    }
                }
            }
    )
}

/**
 * Bespoke high-contrast vector artwork rendered inside Hero Cards (Today Hero & Insights Streak Hero).
 */
@Composable
fun ThemeHeroArtwork(
    inkColor: Color,
    modifier: Modifier = Modifier
) {
    val seed = LocalKotobaAtmosphere.current.seed
    Box(
        modifier = modifier
            .graphicsLayer()
            .drawWithCache {
            val w = size.width
            val h = size.height
            val boldInk = inkColor.copy(alpha = 0.18f)
            val softInk = inkColor.copy(alpha = 0.10f)

            onDrawBehind {
                when (seed) {
                    KotobaThemeSeed.WASHI_BAMBOO -> {
                        drawCircle(softInk, radius = h * 0.74f, center = Offset(w * 0.90f, h * 0.18f), style = Stroke(1.6.dp.toPx()))
                        drawCircle(softInk, radius = h * 0.50f, center = Offset(w * 0.90f, h * 0.18f), style = Stroke(1.3.dp.toPx()))
                        val bx = w * 0.83f
                        drawBambooStalk(bx, -8f, h + 8f, 4.5.dp.toPx(), boldInk)
                        drawBambooStalk(w * 0.92f, h * 0.10f, h + 8f, 3.dp.toPx(), softInk)
                        drawBambooLeaf(Offset(bx, h * 0.25f), -145f, 38.dp.toPx(), boldInk)
                        drawBambooLeaf(Offset(bx, h * 0.34f), -120f, 30.dp.toPx(), boldInk)
                        drawBambooLeaf(Offset(bx, h * 0.56f), -32f, 32.dp.toPx(), softInk)
                    }

                    KotobaThemeSeed.SAKURA_WASHI -> {
                        drawCircle(softInk, radius = h * 0.60f, center = Offset(w * 0.88f, h * 0.20f))
                        drawCircle(softInk, radius = h * 0.34f, center = Offset(w * 0.14f, h * 0.88f))
                        drawSakuraBlossom(Offset(w * 0.85f, h * 0.26f), 30.dp.toPx(), 12f, boldInk)
                        drawSakuraBlossom(Offset(w * 0.70f, h * 0.64f), 19.dp.toPx(), -24f, softInk)
                        drawSakuraPetal(Offset(w * 0.60f, h * 0.18f), 10.dp.toPx(), 35f, boldInk)
                        drawSakuraPetal(Offset(w * 0.93f, h * 0.72f), 9.dp.toPx(), -42f, boldInk)
                        drawSakuraPetal(Offset(w * 0.48f, h * 0.42f), 7.dp.toPx(), 15f, softInk)
                    }

                    KotobaThemeSeed.AIZOME_INDIGO -> {
                        // Full-width crisp Edo Seigaiha textile print across the card
                        drawSeigaihaPattern(
                            startY = 0f,
                            maxY = h,
                            radius = 20.dp.toPx(),
                            color = boldInk,
                            startXFraction = 0.32f
                        )
                    }

                    KotobaThemeSeed.MOMIJI_CLAY -> {
                        val goldInk = Color(0xFFF4CA74)
                        drawLine(
                            color = goldInk.copy(alpha = 0.09f),
                            start = Offset(w * 0.50f, -10f),
                            end = Offset(w * 0.95f, h + 10f),
                            strokeWidth = 40.dp.toPx()
                        )
                        drawLine(
                            color = goldInk.copy(alpha = 0.06f),
                            start = Offset(w * 0.74f, -10f),
                            end = Offset(w * 1.12f, h * 0.85f),
                            strokeWidth = 24.dp.toPx()
                        )
                        drawMapleStar(Offset(w * 0.84f, h * 0.28f), 32.dp.toPx(), 16f, goldInk.copy(alpha = 0.22f))
                        drawMapleStar(Offset(w * 0.66f, h * 0.68f), 18.dp.toPx(), -28f, goldInk.copy(alpha = 0.14f))
                        // Sparkling Maki-e gold-leaf flecks
                        val dust = goldInk.copy(alpha = 0.42f)
                        drawCircle(dust, 2.5.dp.toPx(), Offset(w * 0.72f, h * 0.18f))
                        drawCircle(dust, 1.8.dp.toPx(), Offset(w * 0.92f, h * 0.52f))
                        drawCircle(dust, 2.2.dp.toPx(), Offset(w * 0.58f, h * 0.44f))
                        drawCircle(dust, 1.6.dp.toPx(), Offset(w * 0.79f, h * 0.76f))
                        drawCircle(dust, 1.4.dp.toPx(), Offset(w * 0.44f, h * 0.22f))
                    }

                    KotobaThemeSeed.DYNAMIC -> {
                        drawCircle(boldInk, radius = h * 0.72f, center = Offset(w * 0.94f, h * 0.10f))
                        drawCircle(softInk, radius = h * 0.52f, center = Offset(w * 0.66f, h * 0.94f))
                        drawCircle(boldInk, radius = h * 0.46f, center = Offset(w * 0.90f, h * 0.20f), style = Stroke(1.8.dp.toPx()))
                        drawFourPointStar(Offset(w * 0.78f, h * 0.24f), 16.dp.toPx(), boldInk)
                        drawFourPointStar(Offset(w * 0.64f, h * 0.58f), 10.dp.toPx(), softInk)
                    }
                }
            }
        }
    )
}

private fun DrawScope.drawBambooStalk(
    x: Float,
    topY: Float,
    bottomY: Float,
    widthPx: Float,
    color: Color
) {
    val segCount = 4
    val step = (bottomY - topY) / segCount
    val gap = 3.dp.toPx()
    for (i in 0 until segCount) {
        val y0 = topY + i * step + gap
        val y1 = topY + (i + 1) * step - gap
        if (y1 > y0) {
            drawLine(color, Offset(x, y0), Offset(x, y1), strokeWidth = widthPx, cap = StrokeCap.Round)
            drawLine(
                color = color.copy(alpha = (color.alpha * 1.45f).coerceAtMost(1f)),
                start = Offset(x - widthPx * 0.95f, y1 + gap * 0.5f),
                end = Offset(x + widthPx * 0.95f, y1 + gap * 0.5f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawBambooLeaf(
    anchor: Offset,
    angleDeg: Float,
    lengthPx: Float,
    color: Color
) {
    rotate(degrees = angleDeg, pivot = anchor) {
        val p = Path().apply {
            moveTo(anchor.x, anchor.y)
            quadraticTo(
                anchor.x + lengthPx * 0.48f,
                anchor.y - lengthPx * 0.16f,
                anchor.x + lengthPx,
                anchor.y
            )
            quadraticTo(
                anchor.x + lengthPx * 0.48f,
                anchor.y + lengthPx * 0.16f,
                anchor.x,
                anchor.y
            )
            close()
        }
        drawPath(p, color)
    }
}

private fun DrawScope.drawSakuraPetal(
    center: Offset,
    sizePx: Float,
    angleDeg: Float,
    color: Color
) {
    rotate(degrees = angleDeg, pivot = center) {
        val p = Path().apply {
            moveTo(center.x, center.y + sizePx * 0.7f)
            cubicTo(
                center.x - sizePx * 0.75f, center.y + sizePx * 0.15f,
                center.x - sizePx * 0.60f, center.y - sizePx * 0.85f,
                center.x - sizePx * 0.14f, center.y - sizePx * 0.85f
            )
            lineTo(center.x, center.y - sizePx * 0.56f)
            lineTo(center.x + sizePx * 0.14f, center.y - sizePx * 0.85f)
            cubicTo(
                center.x + sizePx * 0.60f, center.y - sizePx * 0.85f,
                center.x + sizePx * 0.75f, center.y + sizePx * 0.15f,
                center.x, center.y + sizePx * 0.7f
            )
            close()
        }
        drawPath(p, color)
    }
}

private fun DrawScope.drawSakuraBlossom(
    center: Offset,
    radiusPx: Float,
    rotationDeg: Float,
    color: Color
) {
    for (i in 0 until 5) {
        val deg = rotationDeg + i * 72f
        val rad = deg * PI / 180.0
        val petalCenter = Offset(
            center.x + (cos(rad) * radiusPx * 0.56f).toFloat(),
            center.y + (sin(rad) * radiusPx * 0.56f).toFloat()
        )
        drawSakuraPetal(petalCenter, radiusPx * 0.46f, deg + 90f, color)
    }
    drawCircle(color.copy(alpha = (color.alpha * 1.4f).coerceAtMost(1f)), radiusPx * 0.14f, center)
}

private fun DrawScope.drawSeigaihaPattern(
    startY: Float,
    maxY: Float,
    radius: Float,
    color: Color,
    startXFraction: Float = 0f
) {
    val stroke = Stroke(width = 1.2.dp.toPx())
    val stepX = radius * 2f
    val stepY = radius * 0.62f
    val startX = size.width * startXFraction
    var row = 0
    var y = startY + radius * 0.5f
    while (y - radius <= maxY) {
        val offsetX = if (row % 2 == 1) radius else 0f
        var x = startX - radius + offsetX
        while (x - radius <= size.width + radius) {
            for (ring in 1..3) {
                val r = radius * (ring / 3f)
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(x - r, y - r),
                    size = Size(r * 2f, r * 2f),
                    style = stroke
                )
            }
            x += stepX
        }
        y += stepY
        row++
    }
}

private fun DrawScope.drawMapleStar(
    center: Offset,
    radiusPx: Float,
    rotationDeg: Float,
    color: Color
) {
    val lobeAngles = floatArrayOf(-90f, -52f, -14f, 24f, 156f, 194f, 232f)
    val lobeLengths = floatArrayOf(1.0f, 0.88f, 0.72f, 0.46f, 0.46f, 0.72f, 0.88f)
    rotate(degrees = rotationDeg, pivot = center) {
        val p = Path()
        for (i in lobeAngles.indices) {
            val angle = lobeAngles[i] * PI / 180.0
            val tipR = radiusPx * lobeLengths[i]
            val tip = Offset(
                center.x + (cos(angle) * tipR).toFloat(),
                center.y + (sin(angle) * tipR).toFloat()
            )
            val prevAngle = (lobeAngles[i] - 18f) * PI / 180.0
            val nextAngle = (lobeAngles[i] + 18f) * PI / 180.0
            val valleyR = radiusPx * 0.34f
            val v1 = Offset(
                center.x + (cos(prevAngle) * valleyR).toFloat(),
                center.y + (sin(prevAngle) * valleyR).toFloat()
            )
            val v2 = Offset(
                center.x + (cos(nextAngle) * valleyR).toFloat(),
                center.y + (sin(nextAngle) * valleyR).toFloat()
            )
            if (i == 0) p.moveTo(v1.x, v1.y) else p.lineTo(v1.x, v1.y)
            p.lineTo(tip.x, tip.y)
            p.lineTo(v2.x, v2.y)
        }
        p.close()
        drawPath(p, color)
        drawLine(
            color = color,
            start = Offset(center.x, center.y + radiusPx * 0.25f),
            end = Offset(center.x, center.y + radiusPx * 0.95f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    radiusPx: Float,
    color: Color
) {
    val p = Path().apply {
        moveTo(center.x, center.y - radiusPx)
        quadraticTo(center.x, center.y, center.x + radiusPx, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radiusPx)
        quadraticTo(center.x, center.y, center.x - radiusPx, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radiusPx)
        close()
    }
    drawPath(p, color)
}

/**
 * 120Hz GPU-accelerated Japanese Ink-Wash Curtain (`和纸墨晕转场`) for theme switching.
 *
 * All animation reads occur strictly inside draw-phase (`drawBehind` + `graphicsLayer`) so the
 * underlying UI tree recomposes ONLY ONCE at the midpoint behind the ink veil — zero multi-frame
 * stutter, zero half-morphed corners/fonts, silky 120fps bloom & dissolve.
 */
@Composable
fun ThemeTransitionCurtain(
    targetSeed: KotobaThemeSeed,
    displayedSeed: KotobaThemeSeed,
    onCommitSeed: (KotobaThemeSeed) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTransitionSeed by remember { mutableStateOf<KotobaThemeSeed?>(null) }
    val bloomProgress = remember { Animatable(0f) }
    val curtainAlpha = remember { Animatable(0f) }
    val badgeScale = remember { Animatable(0.92f) }

    LaunchedEffect(targetSeed) {
        if (targetSeed == displayedSeed) {
            activeTransitionSeed = null
            return@LaunchedEffect
        }
        activeTransitionSeed = targetSeed
        bloomProgress.snapTo(0.08f)
        curtainAlpha.snapTo(0f)
        badgeScale.snapTo(0.92f)

        // Phase 1: Radial ink-wash bloom sweeps smoothly across screen (~180ms)
        val bloomJob = launch {
            bloomProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            )
        }
        val alphaInJob = launch {
            curtainAlpha.animateTo(
                targetValue = 0.96f,
                animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)
            )
        }
        val scaleInJob = launch {
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
            )
        }
        bloomJob.join()
        alphaInJob.join()
        scaleInJob.join()

        // Single-frame atomic theme swap behind the veil (zero visible layout jump!)
        onCommitSeed(targetSeed)
        delay(65)

        // Phase 2: Gentle dissolve unveiling the transformed theme world (~260ms)
        val alphaOutJob = launch {
            curtainAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 270, easing = FastOutSlowInEasing)
            )
        }
        val scaleOutJob = launch {
            badgeScale.animateTo(
                targetValue = 1.05f,
                animationSpec = tween(durationMillis = 270, easing = FastOutSlowInEasing)
            )
        }
        alphaOutJob.join()
        scaleOutJob.join()
        activeTransitionSeed = null
    }

    val seed = activeTransitionSeed ?: return
    val primaryColor = Color(seed.previewHex)
    val secondaryColor = Color(seed.secondaryPreviewHex)
    val emblemFont = if (seed == KotobaThemeSeed.WASHI_BAMBOO || seed == KotobaThemeSeed.MOMIJI_CLAY) {
        FontFamily.Serif
    } else {
        FontFamily.SansSerif
    }
    val accentTint = if (seed == KotobaThemeSeed.MOMIJI_CLAY) Color(0xFFF4CA74) else Color.White

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val a = curtainAlpha.value
                if (a <= 0.005f) return@drawBehind
                val p = bloomProgress.value
                val origin = Offset(size.width * 0.82f, size.height * 0.08f)
                val maxRadius = hypot(size.width.toDouble(), size.height.toDouble()).toFloat() * 1.15f
                val currentRadius = (maxRadius * p).coerceAtLeast(1f)
                val brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = a),
                        secondaryColor.copy(alpha = a * 0.96f)
                    ),
                    center = origin,
                    radius = currentRadius
                )
                drawCircle(
                    brush = brush,
                    radius = currentRadius,
                    center = origin
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.graphicsLayer {
                val a = curtainAlpha.value
                alpha = ((a - 0.15f) / 0.81f).coerceIn(0f, 1f)
                val s = badgeScale.value
                scaleX = s
                scaleY = s
            }
        ) {
            Surface(
                shape = RoundedCornerShape(
                    when (seed) {
                        KotobaThemeSeed.AIZOME_INDIGO -> 8.dp
                        KotobaThemeSeed.MOMIJI_CLAY -> 16.dp
                        KotobaThemeSeed.SAKURA_WASHI -> 36.dp
                        else -> 24.dp
                    }
                ),
                color = accentTint.copy(alpha = 0.14f),
                border = BorderStroke(1.2.dp, accentTint.copy(alpha = 0.42f)),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = seed.watermarkKanji,
                        fontFamily = emblemFont,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentTint
                    )
                }
            }
            Text(
                text = seed.displayName.removeSuffix("（默认）"),
                fontFamily = emblemFont,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = seed.vibeSubtitle,
                style = MaterialTheme.typography.labelLarge,
                color = accentTint.copy(alpha = 0.88f)
            )
        }
    }
}
