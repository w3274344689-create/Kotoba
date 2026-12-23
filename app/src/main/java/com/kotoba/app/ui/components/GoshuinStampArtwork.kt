package com.kotoba.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kotoba.app.domain.goshuin.GoshuinSeal
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Authentic Kyoto Goshuin & Japanese Kamon (京都古朱砂御朱印 / 家纹落款) vector renderer.
 *
 * Visual principles:
 * 1. Material Color Harmonization vermilion ink (古朱砂 #B83B32 harmonized 10% toward theme primary)
 *    instead of 12 clashing neon gradients or fake metallic game-coin bezels.
 * 2. Three traditional seal silhouettes grouped by chapter:
 *    - 丸印 (Double-ring circular seal): Origin & Kana
 *    - 角印 (Soft-rounded square seal): Continuity & Dojo
 *    - 花菱 / 木瓜印 (8-lobe soft petal seal): Vocabulary & Mastery
 * 3. Balanced 白文 (Intaglio vermilion ground + paper cutout) and 朱文 (Relief vermilion ink on washi).
 * 4. Deterministic procedural carving kasure (篆刻飞白 via DST_OUT) + hand-stamped micro-tilt,
 *    baked once into LruCache for 120Hz zero-allocation scrolling.
 * 5. Locked seals render as airy washi ink-wash rubbings (淡墨白描拓印) with live vector progress rims.
 */
object GoshuinStampArtwork {

    enum class SealForm {
        MARU_IN,      // 丸印（双线圆印）
        KAKU_IN,      // 角印（圆角方印）
        HANABISHI_IN  // 花菱 / 木瓜印（八瓣和纹廓）
    }

    fun formFor(sealId: String): SealForm = when (sealId) {
        "kotoba_origin", "first_sound", "kana_complete" -> SealForm.MARU_IN
        "streak_3", "streak_7", "streak_30", "dojo_master" -> SealForm.KAKU_IN
        else -> SealForm.HANABISHI_IN
    }

    /**
     * 白文 (阴刻: solid vermilion ground + cutout Kamon) vs 朱文 (阳刻: translucent washi + vermilion lines).
     * Balanced so even early learners with 2 seals (言叶初心 + 三日不辍) enjoy both styles side by side.
     */
    fun isIntaglioWhiteCarving(sealId: String): Boolean = when (sealId) {
        "kotoba_origin", "kana_complete", "streak_30", "vocab_1000", "n5_conquer" -> true
        else -> false
    }

    /**
     * Harmonized ancient Kyoto vermilion ink that subtly echoes the active 6-theme Wa-shoku primary.
     */
    fun harmonizedVermilionArgb(primaryArgb: Int, isDark: Boolean): Int {
        val base = if (isDark) AndroidColor.parseColor("#E07A6E") else AndroidColor.parseColor("#B83B32")
        val ratio = if (isDark) 0.12f else 0.10f
        return blendArgb(base, primaryArgb, ratio)
    }

    /**
     * Backward-compatible vermilion pigment helper.
     */
    fun pigmentColor(sealId: String): Int = AndroidColor.parseColor("#B83B32")

    fun clearMemoryCache() {
        GoshuinBadgeBitmapCache.evictAll()
    }

    /**
     * Builds the perimeter path starting strictly at 12 o'clock and tracing clockwise,
     * used for both carved seal borders and live locked progress perimeters.
     */
    fun buildSealOutlinePath(
        form: SealForm,
        cx: Float,
        cy: Float,
        radius: Float
    ): AndroidPath {
        val path = AndroidPath()
        when (form) {
            SealForm.MARU_IN -> {
                val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
                path.arcTo(rect, -90f, 359.95f, true)
                path.close()
            }
            SealForm.KAKU_IN -> {
                val half = radius * 0.90f
                val corner = radius * 0.24f
                val left = cx - half
                val top = cy - half
                val right = cx + half
                val bottom = cy + half
                // Start at top-center (12 o'clock) clockwise
                path.moveTo(cx, top)
                path.lineTo(right - corner, top)
                path.quadTo(right, top, right, top + corner)
                path.lineTo(right, bottom - corner)
                path.quadTo(right, bottom, right - corner, bottom)
                path.lineTo(left + corner, bottom)
                path.quadTo(left, bottom, left, bottom - corner)
                path.lineTo(left, top + corner)
                path.quadTo(left, top, left + corner, top)
                path.close()
            }
            SealForm.HANABISHI_IN -> {
                val lobes = 8
                val amp = 0.068f
                val samples = 72
                for (i in 0..samples) {
                    val theta = -PI / 2.0 + (2.0 * PI * i / samples)
                    val wave = cos(lobes * (theta + PI / 2.0))
                    val rr = radius * (1f - amp * 0.5f + amp * wave.toFloat())
                    val x = cx + (rr * cos(theta)).toFloat()
                    val y = cy + (rr * sin(theta)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
        }
        return path
    }

    /**
     * Draws an authentic Kyoto vermilion carved Goshuin seal (unlocked) or airy washi ink-wash rubbing (locked).
     */
    fun drawMedallionOnCanvas(
        canvas: AndroidCanvas,
        sealId: String,
        cx: Float,
        cy: Float,
        size: Float,
        unlocked: Boolean,
        vermilionArgb: Int,
        paperArgb: Int,
        lockedInkArgb: Int,
        primaryArgb: Int,
        allowTiltAndKasure: Boolean = true
    ) {
        val form = formFor(sealId)
        val intaglio = isIntaglioWhiteCarving(sealId)
        val r = size * 0.44f
        val rng = Random(sealId.hashCode() * 31 + 17)
        val tiltDeg = if (allowTiltAndKasure && size >= 44f) {
            if (unlocked) (rng.nextFloat() * 3.8f - 2.0f) else 0f
        } else {
            0f
        }

        canvas.save()
        if (tiltDeg != 0f) {
            canvas.rotate(tiltDeg, cx, cy)
        }

        val outerPath = buildSealOutlinePath(form, cx, cy, r)
        val innerPath = buildSealOutlinePath(form, cx, cy, r * 0.875f)

        val motifPrimaryColor: Int
        val motifSecondaryColor: Int
        val cutoutBgColor: Int

        if (unlocked) {
            if (intaglio) {
                // 白文 (阴刻): rich vermilion body + crisp paper-cutout inner hairline & motif
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = vermilionArgb
                    style = Paint.Style.FILL
                }
                canvas.drawPath(outerPath, bodyPaint)

                val innerCutFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = withAlpha(paperArgb, 0.86f)
                    style = Paint.Style.STROKE
                    strokeWidth = (size * 0.020f).coerceAtLeast(1.0f)
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawPath(innerPath, innerCutFrame)

                motifPrimaryColor = paperArgb
                motifSecondaryColor = withAlpha(paperArgb, 0.84f)
                cutoutBgColor = vermilionArgb
            } else {
                // 朱文 (阳刻): airy paper ground + double carved vermilion seal frame + vermilion Kamon
                val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = withAlpha(vermilionArgb, 0.045f)
                    style = Paint.Style.FILL
                }
                canvas.drawPath(outerPath, washPaint)

                val outerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = vermilionArgb
                    style = Paint.Style.STROKE
                    strokeWidth = (size * 0.042f).coerceAtLeast(1.8f)
                    strokeJoin = Paint.Join.ROUND
                }
                val innerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = withAlpha(vermilionArgb, 0.72f)
                    style = Paint.Style.STROKE
                    strokeWidth = (size * 0.016f).coerceAtLeast(0.9f)
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawPath(outerPath, outerStroke)
                canvas.drawPath(innerPath, innerStroke)

                motifPrimaryColor = vermilionArgb
                motifSecondaryColor = withAlpha(vermilionArgb, 0.78f)
                cutoutBgColor = paperArgb
            }
        } else {
            // 未解锁：和纸淡墨白描印拓（透明透气、虚线印格、淡墨水印）
            val inkTint = blendArgb(lockedInkArgb, primaryArgb, 0.22f)
            val dashedOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(inkTint, 0.28f)
                style = Paint.Style.STROKE
                strokeWidth = (size * 0.024f).coerceAtLeast(1.1f)
                strokeCap = Paint.Cap.ROUND
                pathEffect = DashPathEffect(
                    floatArrayOf((size * 0.075f).coerceAtLeast(3f), (size * 0.055f).coerceAtLeast(2.5f)),
                    0f
                )
            }
            canvas.drawPath(outerPath, dashedOutline)

            val faintInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(inkTint, 0.11f)
                style = Paint.Style.STROKE
                strokeWidth = (size * 0.013f).coerceAtLeast(0.8f)
            }
            canvas.drawPath(innerPath, faintInner)

            motifPrimaryColor = withAlpha(inkTint, 0.24f)
            motifSecondaryColor = withAlpha(inkTint, 0.18f)
            cutoutBgColor = paperArgb
        }

        // Draw crisp authentic Japanese Kamon safely clipped inside inner seal frame
        canvas.save()
        val motifClip = buildSealOutlinePath(form, cx, cy, r * 0.83f)
        canvas.clipPath(motifClip)
        drawKamonMotif(
            canvas = canvas,
            sealId = sealId,
            cx = cx,
            cy = cy,
            m = r * 0.65f,
            size = size,
            primaryColor = motifPrimaryColor,
            secondaryColor = motifSecondaryColor,
            cutoutColor = cutoutBgColor
        )
        canvas.restore()

        // Procedural Japanese seal kasure (篆刻飞白): crisp micro paper fibers carved via DST_OUT
        if (unlocked && allowTiltAndKasure && size >= 56f) {
            val kasurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                color = AndroidColor.argb(145, 0, 0, 0)
            }
            val speckCount = 16
            for (i in 0 until speckCount) {
                val angle = rng.nextDouble() * 2.0 * PI
                val dist = r * (0.28f + rng.nextFloat() * 0.72f)
                val sx = cx + (dist * cos(angle)).toFloat()
                val sy = cy + (dist * sin(angle)).toFloat()
                val rx = size * (0.006f + rng.nextFloat() * 0.008f)
                val ry = size * (0.004f + rng.nextFloat() * 0.006f)
                canvas.save()
                canvas.rotate(rng.nextFloat() * 180f, sx, sy)
                canvas.drawOval(RectF(sx - rx, sy - ry, sx + rx, sy + ry), kasurePaint)
                canvas.restore()
            }
            // Two hairline vintage rim nicks (< 1.5% edge)
            val rimNick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                color = AndroidColor.argb(120, 0, 0, 0)
            }
            for (i in 0 until 2) {
                val angle = rng.nextDouble() * 2.0 * PI
                val nx = cx + (r * 0.96f * cos(angle)).toFloat()
                val ny = cy + (r * 0.96f * sin(angle)).toFloat()
                canvas.drawCircle(nx, ny, size * 0.014f, rimNick)
            }
        }

        canvas.restore()
    }

    private fun drawKamonMotif(
        canvas: AndroidCanvas,
        sealId: String,
        cx: Float,
        cy: Float,
        m: Float,
        size: Float,
        primaryColor: Int,
        secondaryColor: Int,
        cutoutColor: Int
    ) {
        val fillPrimary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.FILL
        }
        val fillSecondary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            style = Paint.Style.FILL
        }
        val fillCutout = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cutoutColor
            style = Paint.Style.FILL
        }
        val strokePrimary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.032f).coerceAtLeast(1.5f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val strokeSecondary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.022f).coerceAtLeast(1.1f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val strokeCutout = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cutoutColor
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.022f).coerceAtLeast(1.1f)
            strokeCap = Paint.Cap.ROUND
        }

        when (sealId) {
            // 1. 言叶初心 · 篆书「言」+ 青海波
            "kotoba_origin" -> {
                val serif = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primaryColor
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    textSize = m * 0.96f
                    textAlign = Paint.Align.CENTER
                }
                val fm = serif.fontMetrics
                val baseOff = (fm.descent - fm.ascent) * 0.5f - fm.descent
                canvas.drawText("言", cx, cy - m * 0.14f + baseOff, serif)
                val wy = cy + m * 0.62f
                val wr = m * 0.36f
                for (dx in listOf(-wr * 1.05f, 0f, wr * 1.05f)) {
                    canvas.drawArc(
                        RectF(cx + dx - wr, wy - wr * 0.65f, cx + dx + wr, wy + wr * 0.65f),
                        196f, 148f, false, strokeSecondary
                    )
                }
            }

            // 2. 清音初通 · 山樱五瓣家纹
            "first_sound" -> {
                for (i in 0 until 5) {
                    canvas.save()
                    canvas.rotate(i * 72f, cx, cy)
                    val petal = AndroidPath().apply {
                        moveTo(cx, cy - m * 0.16f)
                        cubicTo(cx - m * 0.35f, cy - m * 0.36f, cx - m * 0.33f, cy - m * 0.86f, cx - m * 0.08f, cy - m * 0.94f)
                        lineTo(cx, cy - m * 0.78f)
                        lineTo(cx + m * 0.08f, cy - m * 0.94f)
                        cubicTo(cx + m * 0.33f, cy - m * 0.86f, cx + m * 0.35f, cy - m * 0.36f, cx, cy - m * 0.16f)
                        close()
                    }
                    canvas.drawPath(petal, fillPrimary)
                    canvas.restore()
                }
                canvas.drawCircle(cx, cy, m * 0.21f, fillCutout)
                canvas.drawCircle(cx, cy, m * 0.12f, fillPrimary)
            }

            // 3. 百音圆融 · 丸に三枚笹 (Classic Japanese 3-leaf bamboo kamon!)
            "kana_complete" -> {
                // Graceful curved bamboo stem arc at bottom
                val stemY = cy + m * 0.54f
                drawBambooKamonLeaf(canvas, cx, stemY, -90f, m * 1.18f, m * 0.26f, fillPrimary)
                drawBambooKamonLeaf(canvas, cx - m * 0.05f, stemY + m * 0.04f, -138f, m * 0.98f, m * 0.23f, fillPrimary)
                drawBambooKamonLeaf(canvas, cx + m * 0.05f, stemY + m * 0.04f, -42f, m * 0.98f, m * 0.23f, fillPrimary)
                // Crisp carved midrib cuts on leaves
                canvas.drawLine(cx, stemY - m * 0.08f, cx, stemY - m * 0.76f, strokeCutout)
                canvas.drawLine(cx - m * 0.10f, stemY - m * 0.02f, cx - m * 0.54f, stemY - m * 0.42f, strokeCutout)
                canvas.drawLine(cx + m * 0.10f, stemY - m * 0.02f, cx + m * 0.54f, stemY - m * 0.42f, strokeCutout)
                // Base node dot
                canvas.drawCircle(cx, stemY + m * 0.14f, m * 0.09f, fillSecondary)
            }

            // 4. 三日不辍 · 三日月与三星
            "streak_3" -> {
                val moon = AndroidPath().apply {
                    moveTo(cx + m * 0.22f, cy - m * 0.74f)
                    cubicTo(cx - m * 0.62f, cy - m * 0.66f, cx - m * 0.64f, cy + m * 0.56f, cx + m * 0.24f, cy + m * 0.70f)
                    cubicTo(cx - m * 0.18f, cy + m * 0.42f, cx - m * 0.20f, cy - m * 0.40f, cx + m * 0.22f, cy - m * 0.74f)
                    close()
                }
                canvas.drawPath(moon, fillPrimary)
                drawFourPointStar(canvas, cx + m * 0.44f, cy - m * 0.30f, m * 0.19f, fillPrimary)
                drawFourPointStar(canvas, cx + m * 0.52f, cy + m * 0.16f, m * 0.13f, fillSecondary)
                drawFourPointStar(canvas, cx + m * 0.20f, cy - m * 0.02f, m * 0.11f, fillSecondary)
            }

            // 5. 七曜成习 · 正宗「七曜纹」家纹 (Central sun orb + 6 orbiting celestial orbs)
            "streak_7" -> {
                val orbitR = m * 0.62f
                val outerDotR = m * 0.21f
                // Subtle celestial orbit ring
                canvas.drawCircle(cx, cy, orbitR, Paint(strokeSecondary).apply {
                    strokeWidth = (size * 0.015f).coerceAtLeast(0.85f)
                    color = withAlpha(secondaryColor, 0.48f)
                })
                // Center sun orb
                canvas.drawCircle(cx, cy, m * 0.26f, fillPrimary)
                // 6 evenly spaced surrounding orbs (1 + 6 = 七曜)
                for (i in 0 until 6) {
                    val rad = (-90.0 + i * 60.0) * PI / 180.0
                    canvas.drawCircle(
                        cx + (orbitR * cos(rad)).toFloat(),
                        cy + (orbitR * sin(rad)).toFloat(),
                        outerDotR,
                        fillPrimary
                    )
                }
            }

            // 6. 月华常明 · 「霞月纹」(Full moon + traditional suyari-gasumi mist bands — zero generic mountains!)
            "streak_30" -> {
                // Luminous full moon
                canvas.drawCircle(cx, cy - m * 0.06f, m * 0.58f, fillPrimary)
                // Two staggered horizontal suyari-gasumi (すやり霞) mist cutouts
                val bandH = m * 0.17f
                val upperBand = RectF(cx - m * 0.86f, cy - m * 0.16f, cx + m * 0.24f, cy - m * 0.16f + bandH)
                val lowerBand = RectF(cx - m * 0.24f, cy + m * 0.16f, cx + m * 0.88f, cy + m * 0.16f + bandH)
                canvas.drawRoundRect(upperBand, bandH * 0.5f, bandH * 0.5f, fillCutout)
                canvas.drawRoundRect(lowerBand, bandH * 0.5f, bandH * 0.5f, fillCutout)
                // Delicate mist trailing bars in motif ink
                canvas.drawLine(cx - m * 0.72f, cy - m * 0.16f + bandH * 0.5f, cx + m * 0.10f, cy - m * 0.16f + bandH * 0.5f, strokeSecondary)
                canvas.drawLine(cx - m * 0.10f, cy + m * 0.16f + bandH * 0.5f, cx + m * 0.74f, cy + m * 0.16f + bandH * 0.5f, strokeSecondary)
            }

            // 7. 百词初绽 · 梅鉢五瓣家纹
            "vocab_100" -> {
                val petalR = m * 0.31f
                val orbit = m * 0.45f
                for (i in 0 until 5) {
                    val rad = (-90.0 + i * 72.0) * PI / 180.0
                    canvas.drawCircle(
                        cx + (orbit * cos(rad)).toFloat(),
                        cy + (orbit * sin(rad)).toFloat(),
                        petalR,
                        fillPrimary
                    )
                }
                canvas.drawCircle(cx, cy, m * 0.24f, fillCutout)
                canvas.drawCircle(cx, cy, m * 0.14f, fillPrimary)
            }

            // 8. 五百词境 · 地纸折扇 (Sensu Kamon)
            "vocab_500" -> {
                canvas.drawCircle(cx, cy - m * 0.48f, m * 0.19f, fillSecondary)
                val pivotY = cy + m * 0.58f
                val outerR = m * 0.88f
                val innerR = m * 0.22f
                val fan = AndroidPath().apply {
                    arcTo(RectF(cx - outerR, pivotY - outerR, cx + outerR, pivotY + outerR), -145f, 110f, true)
                    arcTo(RectF(cx - innerR, pivotY - innerR, cx + innerR, pivotY + innerR), -35f, -110f, false)
                    close()
                }
                canvas.drawPath(fan, fillPrimary)
                for (deg in listOf(-124.0, -102.0, -78.0, -56.0)) {
                    val rad = deg * PI / 180.0
                    canvas.drawLine(
                        cx + (innerR * 1.15f * cos(rad)).toFloat(),
                        pivotY + (innerR * 1.15f * sin(rad)).toFloat(),
                        cx + (outerR * 0.88f * cos(rad)).toFloat(),
                        pivotY + (outerR * 0.88f * sin(rad)).toFloat(),
                        strokeCutout
                    )
                }
            }

            // 9. 千词大成 · 十二瓣御菊家纹
            "vocab_1000" -> {
                for (i in 0 until 12) {
                    canvas.save()
                    canvas.rotate(i * 30f, cx, cy)
                    canvas.drawRoundRect(
                        RectF(cx - m * 0.115f, cy - m * 0.84f, cx + m * 0.115f, cy - m * 0.24f),
                        m * 0.115f, m * 0.115f, fillPrimary
                    )
                    canvas.restore()
                }
                canvas.drawCircle(cx, cy, m * 0.31f, fillCutout)
                canvas.drawCircle(cx, cy, m * 0.21f, fillPrimary)
            }

            // 10. 道场修行 · 「違い矢」(Authentic Japanese Crossed Feathered Arrows Kamon!)
            "dojo_master" -> {
                for (sign in listOf(-1f, 1f)) {
                    canvas.save()
                    canvas.rotate(sign * 42f, cx, cy)
                    // Crisp arrow shaft
                    canvas.drawLine(cx, cy - m * 0.62f, cx, cy + m * 0.74f, strokePrimary)
                    // Sculpted Japanese triangular arrowhead (yajiri)
                    val head = AndroidPath().apply {
                        moveTo(cx, cy - m * 0.88f)
                        lineTo(cx + m * 0.18f, cy - m * 0.48f)
                        lineTo(cx, cy - m * 0.56f)
                        lineTo(cx - m * 0.18f, cy - m * 0.48f)
                        close()
                    }
                    canvas.drawPath(head, fillPrimary)
                    // Traditional split arrow fletching feathers (yahane) at tail
                    val leftFeather = AndroidPath().apply {
                        moveTo(cx - m * 0.03f, cy + m * 0.34f)
                        lineTo(cx - m * 0.20f, cy + m * 0.52f)
                        lineTo(cx - m * 0.20f, cy + m * 0.84f)
                        lineTo(cx - m * 0.03f, cy + m * 0.68f)
                        close()
                    }
                    val rightFeather = AndroidPath().apply {
                        moveTo(cx + m * 0.03f, cy + m * 0.34f)
                        lineTo(cx + m * 0.20f, cy + m * 0.52f)
                        lineTo(cx + m * 0.20f, cy + m * 0.84f)
                        lineTo(cx + m * 0.03f, cy + m * 0.68f)
                        close()
                    }
                    canvas.drawPath(leftFeather, fillSecondary)
                    canvas.drawPath(rightFeather, fillSecondary)
                    canvas.restore()
                }
            }

            // 11. 以歌入道 · 「观世水韵纹」(Flowing Japanese Kanze-mizu Harmonic Ripple Kamon!)
            "lyrics_poet" -> {
                // Three rhythmic layered Japanese water/sound wave ripples
                val rippleStroke = Paint(strokePrimary).apply {
                    strokeWidth = (size * 0.038f).coerceAtLeast(1.7f)
                }
                val fineStroke = Paint(strokeSecondary).apply {
                    strokeWidth = (size * 0.024f).coerceAtLeast(1.1f)
                }
                val yOffsets = listOf(-m * 0.34f, 0f, m * 0.34f)
                yOffsets.forEachIndexed { idx, dy ->
                    val wave = AndroidPath().apply {
                        val y0 = cy + dy
                        val amp = if (idx == 1) m * 0.24f else m * 0.18f
                        moveTo(cx - m * 0.82f, y0 + amp * 0.35f)
                        cubicTo(
                            cx - m * 0.42f, y0 - amp,
                            cx - m * 0.12f, y0 - amp,
                            cx, y0
                        )
                        cubicTo(
                            cx + m * 0.12f, y0 + amp,
                            cx + m * 0.42f, y0 + amp,
                            cx + m * 0.82f, y0 - amp * 0.35f
                        )
                    }
                    canvas.drawPath(wave, if (idx == 1) rippleStroke else fineStroke)
                }
                // Central rhythmic whorl dot
                canvas.drawCircle(cx, cy - m * 0.62f, m * 0.10f, fillPrimary)
                canvas.drawCircle(cx, cy + m * 0.62f, m * 0.08f, fillSecondary)
            }

            // 12. N5 登堂 · 赤富士与朝日家纹
            "n5_conquer" -> {
                // Rising sun disc upper-right
                canvas.drawCircle(cx + m * 0.44f, cy - m * 0.42f, m * 0.20f, fillPrimary)
                // Iconic Mt. Fuji silhouette
                val fujiBody = AndroidPath().apply {
                    moveTo(cx - m * 0.96f, cy + m * 0.68f)
                    quadTo(cx - m * 0.38f, cy + m * 0.18f, cx - m * 0.20f, cy - m * 0.26f)
                    lineTo(cx + m * 0.20f, cy - m * 0.26f)
                    quadTo(cx + m * 0.38f, cy + m * 0.18f, cx + m * 0.96f, cy + m * 0.68f)
                    close()
                }
                canvas.drawPath(fujiBody, fillPrimary)
                // Carved snow cap notch in negative space
                val snowCap = AndroidPath().apply {
                    moveTo(cx - m * 0.18f, cy - m * 0.20f)
                    lineTo(cx + m * 0.18f, cy - m * 0.20f)
                    lineTo(cx + m * 0.31f, cy + m * 0.10f)
                    lineTo(cx + m * 0.14f, cy + m * 0.02f)
                    lineTo(cx, cy + m * 0.13f)
                    lineTo(cx - m * 0.14f, cy + m * 0.02f)
                    lineTo(cx - m * 0.31f, cy + m * 0.10f)
                    close()
                }
                canvas.drawPath(snowCap, fillCutout)
            }
        }
    }

    /**
     * Draws a crisp, traditional 2-character carved vermilion Hanko seal for the Share Poster & Appreciation Sheet.
     * Clean unobstructed double frame so the 2 calligraphy chars are ALWAYS crystal clear.
     */
    fun drawOnCanvas(
        canvas: AndroidCanvas,
        sealId: String,
        sealChars: String,
        cx: Float,
        cy: Float,
        size: Float,
        sealColor: Int,
        cutoutColor: Int,
        unlocked: Boolean = true,
        applyHandTilt: Boolean = true
    ) {
        val r = size * 0.44f
        val safeChars = sealChars.trim().ifEmpty { "言叶" }
        val topChar = safeChars.first().toString()
        val bottomChar = if (safeChars.length >= 2) safeChars[1].toString() else "印"

        canvas.save()
        if (applyHandTilt) canvas.rotate(-2.6f, cx, cy)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (unlocked) sealColor else withAlpha(sealColor, 0.20f)
        }
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(cutoutColor, 0.86f)
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.026f).coerceAtLeast(1.4f)
        }
        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        canvas.drawRoundRect(rect, size * 0.14f, size * 0.14f, fillPaint)
        canvas.drawRoundRect(
            RectF(rect.left + size * 0.075f, rect.top + size * 0.075f, rect.right - size * 0.075f, rect.bottom - size * 0.075f),
            size * 0.09f, size * 0.09f, framePaint
        )

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cutoutColor
            textSize = size * 0.31f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val fm = textPaint.fontMetrics
        val halfH = (fm.descent - fm.ascent) * 0.5f - fm.descent
        canvas.drawText(topChar, cx, cy - size * 0.17f + halfH, textPaint)
        canvas.drawText(bottomChar, cx, cy + size * 0.18f + halfH, textPaint)
        canvas.restore()
    }

    private fun drawBambooKamonLeaf(
        canvas: AndroidCanvas,
        baseX: Float,
        baseY: Float,
        angleDeg: Float,
        length: Float,
        halfWidth: Float,
        paint: Paint
    ) {
        canvas.save()
        canvas.translate(baseX, baseY)
        canvas.rotate(angleDeg)
        val leaf = AndroidPath().apply {
            moveTo(0f, 0f)
            cubicTo(length * 0.28f, -halfWidth, length * 0.70f, -halfWidth * 0.72f, length, 0f)
            cubicTo(length * 0.70f, halfWidth * 0.72f, length * 0.28f, halfWidth, 0f, 0f)
            close()
        }
        canvas.drawPath(leaf, paint)
        canvas.restore()
    }

    private fun drawFourPointStar(canvas: AndroidCanvas, cx: Float, cy: Float, radius: Float, paint: Paint) {
        val inner = radius * 0.28f
        val star = AndroidPath().apply {
            moveTo(cx, cy - radius)
            quadTo(cx + inner * 0.5f, cy - inner * 0.5f, cx + radius, cy)
            quadTo(cx + inner * 0.5f, cy + inner * 0.5f, cx, cy + radius)
            quadTo(cx - inner * 0.5f, cy + inner * 0.5f, cx - radius, cy)
            quadTo(cx - inner * 0.5f, cy - inner * 0.5f, cx, cy - radius)
            close()
        }
        canvas.drawPath(star, paint)
    }

    private fun blendArgb(from: Int, to: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        val a = (AndroidColor.alpha(from) * inv + AndroidColor.alpha(to) * t).roundToInt()
        val r = (AndroidColor.red(from) * inv + AndroidColor.red(to) * t).roundToInt()
        val g = (AndroidColor.green(from) * inv + AndroidColor.green(to) * t).roundToInt()
        val b = (AndroidColor.blue(from) * inv + AndroidColor.blue(to) * t).roundToInt()
        return AndroidColor.argb(a, r, g, b)
    }

    private fun withAlpha(color: Int, factor: Float): Int {
        val alpha = (255 * factor).roundToInt().coerceIn(0, 255)
        return AndroidColor.argb(alpha, AndroidColor.red(color), AndroidColor.green(color), AndroidColor.blue(color))
    }
}

@Composable
fun GoshuinStampBadge(
    seal: GoshuinSeal,
    modifier: Modifier = Modifier,
    size: Dp = 66.dp,
    cutoutArgb: Int? = null,
    showProgressArc: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalKotobaAtmosphere.current.isDark
    val primaryArgb = scheme.primary.toArgb()
    val vermilionArgb = GoshuinStampArtwork.harmonizedVermilionArgb(primaryArgb, isDark)
    val paperArgb = cutoutArgb ?: scheme.surfaceContainerLowest.toArgb()
    val lockedInkArgb = scheme.onSurfaceVariant.toArgb()
    val progressRimColor = scheme.primary.copy(alpha = 0.84f)
    val sizePx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(16) }
    val progressStrokePx = with(LocalDensity.current) { 2.0.dp.toPx() }
    val progressFraction = if (!seal.unlocked && showProgressArc) seal.progressFraction.coerceIn(0f, 1f) else 0f
    val progressBucket = if (progressFraction > 0.005f) (progressFraction * 100f).roundToInt().coerceIn(1, 100) else 0
    val progressRimArgb = progressRimColor.toArgb()

    // Bake BOTH the carved seal AND any locked progress rim into the cached ImageBitmap once.
    // Scrolling executes ZERO GPU drawPath tessellation — strictly 1 hardware drawImage blit per seal!
    val cacheKey = "${seal.id}|${seal.unlocked}|$progressBucket|$sizePx|$vermilionArgb|$paperArgb|$lockedInkArgb|$primaryArgb"
    val bitmap = remember(cacheKey) {
        GoshuinBadgeBitmapCache.getOrCreate(cacheKey, sizePx) { bmp ->
            val c = AndroidCanvas(bmp)
            GoshuinStampArtwork.drawMedallionOnCanvas(
                canvas = c,
                sealId = seal.id,
                cx = sizePx * 0.5f,
                cy = sizePx * 0.5f,
                size = sizePx.toFloat(),
                unlocked = seal.unlocked,
                vermilionArgb = vermilionArgb,
                paperArgb = paperArgb,
                lockedInkArgb = lockedInkArgb,
                primaryArgb = primaryArgb
            )
            if (!seal.unlocked && progressBucket > 0) {
                val form = GoshuinStampArtwork.formFor(seal.id)
                val fullPath = GoshuinStampArtwork.buildSealOutlinePath(
                    form = form,
                    cx = sizePx * 0.5f,
                    cy = sizePx * 0.5f,
                    radius = sizePx * 0.44f
                )
                val measure = PathMeasure(fullPath, false)
                val seg = AndroidPath()
                val targetLen = (measure.length * (progressBucket / 100f)).coerceAtLeast(sizePx * 0.09f)
                measure.getSegment(0f, targetLen.coerceAtMost(measure.length), seg, true)
                val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = progressRimArgb
                    style = Paint.Style.STROKE
                    strokeWidth = progressStrokePx
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                c.drawPath(seg, rimPaint)
            }
        }
    }

    Canvas(modifier = modifier.size(size)) {
        drawImage(
            image = bitmap,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())
        )
    }
}

/**
 * Miniature authentic 2-character square vermilion Hanko seal preview (matches SharePosterRenderer).
 */
@Composable
fun GoshuinSquareHankoPreview(
    seal: GoshuinSeal,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    unlockedOverride: Boolean = seal.unlocked
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalKotobaAtmosphere.current.isDark
    val vermilionArgb = GoshuinStampArtwork.harmonizedVermilionArgb(scheme.primary.toArgb(), isDark)
    val paperArgb = scheme.surfaceContainerLowest.toArgb()
    val sizePx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(20) }

    val cacheKey = "hanko|${seal.id}|${seal.stampChars}|$unlockedOverride|$sizePx|$vermilionArgb|$paperArgb"
    val bitmap = remember(cacheKey) {
        GoshuinBadgeBitmapCache.getOrCreate(cacheKey, sizePx) { bmp ->
            val c = AndroidCanvas(bmp)
            GoshuinStampArtwork.drawOnCanvas(
                canvas = c,
                sealId = seal.id,
                sealChars = seal.stampChars,
                cx = sizePx * 0.5f,
                cy = sizePx * 0.5f,
                size = sizePx.toFloat(),
                sealColor = vermilionArgb,
                cutoutColor = paperArgb,
                unlocked = unlockedOverride,
                applyHandTilt = true
            )
        }
    }

    Canvas(modifier = modifier.size(size)) {
        drawImage(
            image = bitmap,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())
        )
    }
}

private object GoshuinBadgeBitmapCache {
    private val cache = LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(36)

    fun getOrCreate(
        key: String,
        sizePx: Int,
        render: (Bitmap) -> Unit
    ): androidx.compose.ui.graphics.ImageBitmap {
        cache.get(key)?.let { return it }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        render(bmp)
        return bmp.asImageBitmap().also { cache.put(key, it) }
    }

    fun evictAll() {
        cache.evictAll()
    }
}
