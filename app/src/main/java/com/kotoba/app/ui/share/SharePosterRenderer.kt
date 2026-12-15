package com.kotoba.app.ui.share

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import com.kotoba.app.R
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.ui.screens.JlptStageProgress
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

enum class ShareTemplate(val label: String, val verticalMotto: String, val englishEyebrow: String) {
    DAILY("今日战报", "日々是好日", "DAILY RECALL · 今日主动回忆"),
    STREAK("连续打卡", "継続は力なり", "DAILY STREAK · 持续记忆轨迹"),
    MILESTONE("进阶里程", "千里の道も一歩", "JLPT MASTERY · 离线词库里程")
}

enum class SharePosterStyle(
    val label: String,
    val bgTop: Int,
    val bgBottom: Int,
    val haloColor: Int,
    val surfaceColor: Int,
    val surfaceStroke: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val accentColor: Int,
    val accentSoft: Int,
    val sealColor: Int,
    val isDark: Boolean
) {
    WASHI(
        label = "和纸墨竹",
        bgTop = Color.parseColor("#FAF7F0"),
        bgBottom = Color.parseColor("#ECE6D5"),
        haloColor = Color.parseColor("#1C6A64"),
        surfaceColor = Color.parseColor("#FFFDF8"),
        surfaceStroke = Color.parseColor("#D6CEBC"),
        primaryText = Color.parseColor("#162321"),
        secondaryText = Color.parseColor("#576662"),
        accentColor = Color.parseColor("#1B665F"),
        accentSoft = Color.parseColor("#DCECE8"),
        sealColor = Color.parseColor("#BC3E35"),
        isDark = false
    ),
    KINTSUGI_NOIR(
        label = "金箔墨黑",
        bgTop = Color.parseColor("#181A1D"),
        bgBottom = Color.parseColor("#0D0E10"),
        haloColor = Color.parseColor("#D9B878"),
        surfaceColor = Color.parseColor("#212428"),
        surfaceStroke = Color.parseColor("#3B352A"),
        primaryText = Color.parseColor("#F5EFE2"),
        secondaryText = Color.parseColor("#ADA595"),
        accentColor = Color.parseColor("#DFC084"),
        accentSoft = Color.parseColor("#332E24"),
        sealColor = Color.parseColor("#C9473D"),
        isDark = true
    ),
    BAMBOO_NIGHT(
        label = "深竹墨韵",
        bgTop = Color.parseColor("#18504A"),
        bgBottom = Color.parseColor("#0B2623"),
        haloColor = Color.parseColor("#7FE0D0"),
        surfaceColor = Color.parseColor("#164640"),
        surfaceStroke = Color.parseColor("#2C6B63"),
        primaryText = Color.parseColor("#F6F4EC"),
        secondaryText = Color.parseColor("#B2D5CE"),
        accentColor = Color.parseColor("#8FE5D6"),
        accentSoft = Color.parseColor("#215C55"),
        sealColor = Color.parseColor("#D95348"),
        isDark = true
    ),
    SAKURA(
        label = "绯樱和纸",
        bgTop = Color.parseColor("#FDF6F7"),
        bgBottom = Color.parseColor("#F3E1E6"),
        haloColor = Color.parseColor("#B8506B"),
        surfaceColor = Color.parseColor("#FFFBFB"),
        surfaceStroke = Color.parseColor("#E3CCD2"),
        primaryText = Color.parseColor("#2A181E"),
        secondaryText = Color.parseColor("#735660"),
        accentColor = Color.parseColor("#9C3A55"),
        accentSoft = Color.parseColor("#F5E2E7"),
        sealColor = Color.parseColor("#C74252"),
        isDark = false
    ),
    INDIGO(
        label = "蓝染夜色",
        bgTop = Color.parseColor("#20385B"),
        bgBottom = Color.parseColor("#0F1C31"),
        haloColor = Color.parseColor("#8DB8F5"),
        surfaceColor = Color.parseColor("#1B3252"),
        surfaceStroke = Color.parseColor("#35527A"),
        primaryText = Color.parseColor("#F3F7FD"),
        secondaryText = Color.parseColor("#B0C4E0"),
        accentColor = Color.parseColor("#9DC3FA"),
        accentSoft = Color.parseColor("#294670"),
        sealColor = Color.parseColor("#D95348"),
        isDark = true
    ),
    MOMIJI_LACQUER(
        label = "漆金秋枫",
        bgTop = Color.parseColor("#341309"),
        bgBottom = Color.parseColor("#6E240E"),
        haloColor = Color.parseColor("#F4CA74"),
        surfaceColor = Color.parseColor("#3C180D"),
        surfaceStroke = Color.parseColor("#7E4326"),
        primaryText = Color.parseColor("#FDF5E8"),
        secondaryText = Color.parseColor("#DFC1A3"),
        accentColor = Color.parseColor("#F4CA74"),
        accentSoft = Color.parseColor("#542213"),
        sealColor = Color.parseColor("#D64234"),
        isDark = true
    )
}

@Immutable
data class ShareStatsData(
    val todayReviews: Int,
    val streakDays: Int,
    val total30dReviews: Int,
    val dailyBuckets30d: List<Int>,
    val masteredVocab: Int,
    val totalVocab: Int,
    val masteredKana: Int,
    val totalKana: Int,
    val studyGoalLabel: String,
    val targetRetention: Double,
    val jlptStages: List<JlptStageProgress>,
    val wordOfTheDay: VocabEntity?
)

object SharePosterRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1440

    fun renderPosterBitmap(
        context: Context,
        data: ShareStatsData,
        template: ShareTemplate,
        style: SharePosterStyle,
        showWordOfDay: Boolean = true
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Multi-stop Editorial Washi / Deep Lacquer Base
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH * 0.65f, HEIGHT.toFloat(),
                style.bgTop, style.bgBottom,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // 2. Ambient Watercolor Halo Orbs (warm atmospheric depth)
        val haloTop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                WIDTH * 0.84f, HEIGHT * 0.16f, 520f,
                intArrayOf(
                    adjustAlpha(style.haloColor, if (style.isDark) 0.22f else 0.12f),
                    adjustAlpha(style.haloColor, 0f)
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(WIDTH * 0.84f, HEIGHT * 0.16f, 520f, haloTop)

        val haloBottom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                WIDTH * 0.14f, HEIGHT * 0.86f, 460f,
                intArrayOf(
                    adjustAlpha(style.haloColor, if (style.isDark) 0.16f else 0.09f),
                    adjustAlpha(style.haloColor, 0f)
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(WIDTH * 0.14f, HEIGHT * 0.86f, 460f, haloBottom)

        // 3. Organic Japanese Washi Paper Fiber & Micro-Grain Texture (deterministic seed)
        drawWashiTexture(canvas, style)

        // 4. Layered Flowing Wave-Cloud Landscape Motif at Lower Backdrop (echoing Kotoba emblem)
        drawBottomWaveLandscape(canvas, style)

        // 5. Delicate Architectural Bookplate Outer Frame + Corner Registration Marks
        drawBookplateFrame(canvas, style)

        // 6. Sculptural Top-Right Concentric Ripple + Translucent Wave Emblem Backdrop
        val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 2.2f
            color = adjustAlpha(style.accentColor, if (style.isDark) 0.16f else 0.10f)
        }
        canvas.drawCircle(WIDTH * 0.86f, HEIGHT * 0.17f, 320f, ripplePaint)
        canvas.drawCircle(WIDTH * 0.86f, HEIGHT * 0.17f, 225f, ripplePaint)
        canvas.drawCircle(WIDTH * 0.86f, HEIGHT * 0.17f, 138f, ripplePaint)

        // 7. Editorial Masthead (Kotoba Wave Logo + Serif Title + Traditional Date + Tilted Vermilion Hanko)
        val pad = 86f
        val logoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_foreground)
        }.getOrNull()

        if (logoBitmap != null) {
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(style.accentColor, PorterDuff.Mode.SRC_IN)
            }
            // Crop central 64% of adaptive foreground so the wave circle fills cleanly
            val srcPad = (logoBitmap.width * 0.18f).toInt()
            val srcRect = Rect(srcPad, srcPad, logoBitmap.width - srcPad, logoBitmap.height - srcPad)
            val dstRect = RectF(pad - 6f, 88f, pad + 66f, 160f)
            canvas.drawBitmap(logoBitmap, srcRect, dstRect, logoPaint)
        }

        val brandX = if (logoBitmap != null) pad + 82f else pad
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 48f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.22f
        }
        val dateStr = SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date())
        val wafuMonth = currentWafuMonth()
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 24f
            letterSpacing = 0.05f
        }

        canvas.drawText("言叶", brandX, 134f, brandPaint)
        canvas.drawText("KOTOBA", brandX + 114f, 130f, subBrandPaint)
        canvas.drawText("$dateStr  ·  $wafuMonth  ·  ${data.studyGoalLabel}", brandX, 168f, metaPaint)

        // Authentic Solid-Vermilion Artisan Hanko Seal (slightly rotated -3.5° for authentic print feel)
        drawArtisanHankoSeal(canvas, WIDTH - pad - 88f, 82f, 86f, style.sealColor, style.bgTop)

        // Double Editorial Rule below Masthead
        val ruleStrong = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(style.accentColor, if (style.isDark) 0.42f else 0.30f)
            strokeWidth = 2.5f
        }
        val ruleLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(style.secondaryText, 0.22f)
            strokeWidth = 1.2f
        }
        canvas.drawLine(pad, 204f, WIDTH - pad, 204f, ruleStrong)
        canvas.drawLine(pad, 211f, WIDTH - pad, 211f, ruleLight)

        // 8. Vertical Japanese Tategaki Calligraphy Column on Right Side of Hero Stage
        drawVerticalTategakiColumn(canvas, template.verticalMotto, style, WIDTH - pad - 44f, 268f)

        // 9. Template Body
        when (template) {
            ShareTemplate.DAILY -> drawDailyBody(canvas, data, style, pad, showWordOfDay)
            ShareTemplate.STREAK -> drawStreakBody(canvas, data, style, pad, showWordOfDay)
            ShareTemplate.MILESTONE -> drawMilestoneBody(canvas, data, style, pad)
        }

        // 10. Editorial Colophon Footer
        canvas.drawLine(pad, HEIGHT - 156f, WIDTH - pad, HEIGHT - 156f, ruleLight)
        canvas.drawLine(pad, HEIGHT - 150f, WIDTH - pad, HEIGHT - 150f, ruleStrong)

        val footerTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 28f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.05f
        }
        val footerSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 22f
        }
        canvas.drawText("言叶 · 离线日语记忆书票", pad, HEIGHT - 102f, footerTitle)
        canvas.drawText("FSRS-5 间隔重复 · 104 假名 · N5–N1 全量 8,154 词", pad, HEIGHT - 66f, footerSub)

        // Refined Japanese Stamp Pill on bottom-right
        val stampRect = RectF(WIDTH - pad - 214f, HEIGHT - 122f, WIDTH - pad, HEIGHT - 68f)
        val stampFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(style.accentColor, if (style.isDark) 0.20f else 0.10f)
        }
        val stampStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(style.accentColor, 0.55f)
            this.style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(stampRect, 27f, 27f, stampFill)
        canvas.drawRoundRect(stampRect, 27f, 27f, stampStroke)

        val stampText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            textSize = 23f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("和风书票 · 打卡印", stampRect.centerX(), stampRect.centerY() + 8f, stampText)

        logoBitmap?.recycle()
        return bitmap
    }

    private fun drawWashiTexture(canvas: Canvas, style: SharePosterStyle) {
        val rng = Random(20261210)
        // Subtle organic paper speckles
        val speckPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 650) {
            val x = rng.nextFloat() * WIDTH
            val y = rng.nextFloat() * HEIGHT
            val r = 0.8f + rng.nextFloat() * 1.9f
            val darkSpeck = rng.nextBoolean()
            speckPaint.color = if (darkSpeck) {
                adjustAlpha(if (style.isDark) Color.WHITE else style.primaryText, if (style.isDark) 0.035f else 0.03f)
            } else {
                adjustAlpha(style.accentColor, 0.035f)
            }
            canvas.drawCircle(x, y, r, speckPaint)
        }
        // Delicate silk washi fibers
        val fiberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = adjustAlpha(if (style.isDark) Color.WHITE else style.accentColor, 0.045f)
        }
        for (i in 0 until 45) {
            val sx = rng.nextFloat() * WIDTH
            val sy = rng.nextFloat() * HEIGHT
            val len = 36f + rng.nextFloat() * 95f
            val dy = (rng.nextFloat() - 0.5f) * 26f
            canvas.drawLine(sx, sy, sx + len, sy + dy, fiberPaint)
        }
    }

    private fun drawBottomWaveLandscape(canvas: Canvas, style: SharePosterStyle) {
        val waveBack = Path().apply {
            moveTo(0f, HEIGHT * 0.86f)
            cubicTo(WIDTH * 0.25f, HEIGHT * 0.80f, WIDTH * 0.52f, HEIGHT * 0.92f, WIDTH * 0.80f, HEIGHT * 0.84f)
            cubicTo(WIDTH * 0.92f, HEIGHT * 0.81f, WIDTH * 0.97f, HEIGHT * 0.82f, WIDTH.toFloat(), HEIGHT * 0.83f)
            lineTo(WIDTH.toFloat(), HEIGHT.toFloat())
            lineTo(0f, HEIGHT.toFloat())
            close()
        }
        val wavePaintBack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(style.accentColor, if (style.isDark) 0.14f else 0.07f)
        }
        canvas.drawPath(waveBack, wavePaintBack)

        val waveFront = Path().apply {
            moveTo(0f, HEIGHT * 0.92f)
            cubicTo(WIDTH * 0.30f, HEIGHT * 0.87f, WIDTH * 0.62f, HEIGHT * 0.97f, WIDTH.toFloat(), HEIGHT * 0.89f)
            lineTo(WIDTH.toFloat(), HEIGHT.toFloat())
            lineTo(0f, HEIGHT.toFloat())
            close()
        }
        val wavePaintFront = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(style.accentColor, if (style.isDark) 0.18f else 0.09f)
        }
        canvas.drawPath(waveFront, wavePaintFront)
    }

    private fun drawBookplateFrame(canvas: Canvas, style: SharePosterStyle) {
        val outer = 34f
        val inner = 44f
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = adjustAlpha(style.accentColor, if (style.isDark) 0.30f else 0.22f)
        }
        canvas.drawRoundRect(
            RectF(outer, outer, WIDTH - outer, HEIGHT - outer),
            24f, 24f, framePaint
        )
        // Subtle corner ticks
        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 3f
            color = adjustAlpha(style.accentColor, if (style.isDark) 0.55f else 0.42f)
        }
        val tick = 24f
        // Top-left
        canvas.drawLine(inner, inner, inner + tick, inner, cornerPaint)
        canvas.drawLine(inner, inner, inner, inner + tick, cornerPaint)
        // Top-right
        canvas.drawLine(WIDTH - inner, inner, WIDTH - inner - tick, inner, cornerPaint)
        canvas.drawLine(WIDTH - inner, inner, WIDTH - inner, inner + tick, cornerPaint)
        // Bottom-left
        canvas.drawLine(inner, HEIGHT - inner, inner + tick, HEIGHT - inner, cornerPaint)
        canvas.drawLine(inner, HEIGHT - inner, inner, HEIGHT - inner - tick, cornerPaint)
        // Bottom-right
        canvas.drawLine(WIDTH - inner, HEIGHT - inner, WIDTH - inner - tick, HEIGHT - inner, cornerPaint)
        canvas.drawLine(WIDTH - inner, HEIGHT - inner, WIDTH - inner, HEIGHT - inner - tick, cornerPaint)
    }

    private fun drawVerticalTategakiColumn(
        canvas: Canvas,
        motto: String,
        style: SharePosterStyle,
        centerX: Float,
        startY: Float
    ) {
        // Subtle vertical divider line to the left of the calligraphy strip
        val sepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(style.accentColor, if (style.isDark) 0.30f else 0.22f)
            strokeWidth = 1.6f
        }
        val colHeight = motto.length * 46f + 26f
        canvas.drawLine(centerX - 38f, startY - 16f, centerX - 38f, startY + colHeight, sepPaint)

        val charPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(style.accentColor, if (style.isDark) 0.85f else 0.78f)
            textSize = 36f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        motto.forEachIndexed { idx, ch ->
            canvas.drawText(ch.toString(), centerX, startY + 26f + idx * 46f, charPaint)
        }
    }

    private fun drawDailyBody(
        canvas: Canvas,
        data: ShareStatsData,
        style: SharePosterStyle,
        pad: Float,
        showWordOfDay: Boolean
    ) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText(ShareTemplate.DAILY.englishEyebrow, pad, 286f, labelPaint)

        // Sculptural Serif Hero Number
        val bigNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 236f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val numText = "${data.todayReviews}"
        canvas.drawText(numText, pad - 8f, 500f, bigNumPaint)
        val numWidth = bigNumPaint.measureText(numText)

        // Accent bar under hero number
        val underPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
        }
        canvas.drawRoundRect(
            RectF(pad, 520f, pad + numWidth.coerceAtLeast(110f), 529f),
            4.5f, 4.5f, underPaint
        )

        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 40f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("次主动提取", pad + numWidth + 24f, 488f, unitPaint)

        val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 30f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val encouragement = when {
            data.todayReviews >= 40 -> "「今日记忆密度拉满，长时留存曲线稳步爬升」"
            data.todayReviews >= 12 -> "「已完成今日主动回忆，距离流利日语又近一步」"
            data.todayReviews > 0 -> "「积跬步以至千里，每次主动提取都在重塑记忆」"
            else -> "「新的日语旅程已就绪，从第一张卡片开始」"
        }
        canvas.drawText(ellipsize(encouragement, quotePaint, WIDTH - pad * 2 - 96f), pad, 586f, quotePaint)

        // 3 Sculpted Metric Cards
        val cardTop = 636f
        val cardH = 198f
        val gap = 22f
        val cardW = (WIDTH - pad * 2 - gap * 2) / 3f
        val metrics = listOf(
            Triple("连续打卡", "${data.streakDays}", "DAYS"),
            Triple("累计掌握", "${data.masteredVocab}", "WORDS"),
            Triple("五十音筑基", "${data.masteredKana}/${data.totalKana}", "KANA")
        )
        metrics.forEachIndexed { i, (title, value, suffix) ->
            val left = pad + i * (cardW + gap)
            drawSculptedMetricCard(canvas, RectF(left, cardTop, left + cardW, cardTop + cardH), title, value, suffix, style)
        }

        // Bottom Feature Card
        val bottomRect = RectF(pad, 874f, WIDTH - pad, 1236f)
        if (showWordOfDay && data.wordOfTheDay != null) {
            drawWordOfDayCard(canvas, data.wordOfTheDay, style, bottomRect)
        } else {
            drawHeatmapCard(canvas, data, style, bottomRect)
        }
    }

    private fun drawStreakBody(
        canvas: Canvas,
        data: ShareStatsData,
        style: SharePosterStyle,
        pad: Float,
        showWordOfDay: Boolean
    ) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText(ShareTemplate.STREAK.englishEyebrow, pad, 286f, labelPaint)

        val bigNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 236f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val numText = "${data.streakDays}"
        canvas.drawText(numText, pad - 8f, 500f, bigNumPaint)
        val numWidth = bigNumPaint.measureText(numText)

        val underPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accentColor }
        canvas.drawRoundRect(
            RectF(pad, 520f, pad + numWidth.coerceAtLeast(110f), 529f),
            4.5f, 4.5f, underPaint
        )

        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 40f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("天连续打卡", pad + numWidth + 24f, 488f, unitPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 29f
        }
        canvas.drawText(
            "近 30 天累计提取 ${data.total30dReviews} 次  ·  今日已提取 ${data.todayReviews} 次",
            pad, 584f, subPaint
        )

        val heatBottom = if (showWordOfDay && data.wordOfTheDay != null) 972f else 1214f
        drawHeatmapCard(canvas, data, style, RectF(pad, 634f, WIDTH - pad, heatBottom))

        if (showWordOfDay && data.wordOfTheDay != null) {
            drawCompactWordStrip(canvas, data.wordOfTheDay, style, RectF(pad, 1006f, WIDTH - pad, 1236f))
        }
    }

    private fun drawMilestoneBody(
        canvas: Canvas,
        data: ShareStatsData,
        style: SharePosterStyle,
        pad: Float
    ) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText(ShareTemplate.MILESTONE.englishEyebrow, pad, 286f, labelPaint)

        val bigNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 200f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val numText = "${data.masteredVocab}"
        canvas.drawText(numText, pad - 6f, 482f, bigNumPaint)
        val numWidth = bigNumPaint.measureText(numText)

        val underPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accentColor }
        canvas.drawRoundRect(
            RectF(pad, 502f, pad + numWidth.coerceAtLeast(110f), 511f),
            4.5f, 4.5f, underPaint
        )

        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 36f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("/ ${data.totalVocab} 词", pad + numWidth + 20f, 470f, unitPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 27f
        }
        canvas.drawText(
            "五十音 ${data.masteredKana}/${data.totalKana}  ·  留存 ${(data.targetRetention * 100).roundToInt()}%  ·  连续 ${data.streakDays} 天",
            pad, 562f, subPaint
        )

        val cardRect = RectF(pad, 606f, WIDTH - pad, 1236f)
        drawSculptedCardBase(canvas, cardRect, 36f, style)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 32f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 26f
            textAlign = Paint.Align.RIGHT
        }
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentSoft
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
        }

        val innerPad = 48f
        val barLeft = cardRect.left + innerPad
        val barRight = cardRect.right - innerPad
        val barW = barRight - barLeft
        var y = cardRect.top + 88f
        val step = 110f

        data.jlptStages.forEach { st ->
            canvas.drawText("JLPT N${st.level}  ·  ${st.title}", barLeft, y, titlePaint)
            val pct = if (st.total > 0) (st.mastered * 100f / st.total).roundToInt() else 0
            canvas.drawText("${st.mastered} / ${st.total}  ($pct%)", barRight, y, countPaint)
            val barTop = y + 20f
            val barH = 16f
            canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + barH), 8f, 8f, trackPaint)
            val frac = if (st.total > 0) (st.mastered.toFloat() / st.total).coerceIn(0f, 1f) else 0f
            val fillW = (barW * frac).coerceAtLeast(if (st.mastered > 0) 24f else 0f)
            if (fillW > 0f) {
                canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + fillW, barTop + barH), 8f, 8f, fillPaint)
            }
            y += step
        }
    }

    private fun drawSculptedCardBase(canvas: Canvas, rect: RectF, radius: Float, style: SharePosterStyle) {
        // Soft paper elevation shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(if (style.isDark) 58 else 22, 16, 24, 22)
        }
        canvas.drawRoundRect(
            RectF(rect.left, rect.top + 8f, rect.right, rect.bottom + 12f),
            radius, radius, shadowPaint
        )
        // Main card surface
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(style.surfaceColor, if (style.isDark) 0.88f else 0.94f)
        }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)
        // Crisp hairline border
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 1.8f
            color = adjustAlpha(style.surfaceStroke, if (style.isDark) 0.85f else 0.75f)
        }
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
    }

    private fun drawSculptedMetricCard(
        canvas: Canvas,
        rect: RectF,
        title: String,
        value: String,
        suffix: String,
        style: SharePosterStyle
    ) {
        drawSculptedCardBase(canvas, rect, 28f, style)

        // Small decorative top accent bar
        val accentBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accentColor }
        canvas.drawRoundRect(RectF(rect.left + 30f, rect.top + 26f, rect.left + 64f, rect.top + 32f), 3f, 3f, accentBar)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 24f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 52f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sufPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
        }

        val x = rect.left + 30f
        canvas.drawText(title, x, rect.top + 68f, titlePaint)
        canvas.drawText(value, x, rect.top + 136f, valPaint)
        canvas.drawText(suffix, x, rect.top + 172f, sufPaint)
    }

    private fun drawHeatmapCard(
        canvas: Canvas,
        data: ShareStatsData,
        style: SharePosterStyle,
        rect: RectF
    ) {
        drawSculptedCardBase(canvas, rect, 34f, style)

        val innerPad = 42f
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 30f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("近 30 天记忆热力图", rect.left + innerPad, rect.top + 60f, headPaint)

        // Legend (少 □ ■ ■ ■ 多) on top-right
        val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 21f
        }
        val legendRight = rect.right - innerPad
        val legendY = rect.top + 56f
        canvas.drawText("多", legendRight - 22f, legendY, legendPaint)
        val legendAlphas = floatArrayOf(0.14f, 0.40f, 0.72f, 1.0f)
        val sqPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 4) {
            val lx = legendRight - 36f - (4 - i) * 24f
            sqPaint.color = adjustAlpha(style.accentColor, legendAlphas[i])
            canvas.drawRoundRect(RectF(lx, legendY - 17f, lx + 17f, legendY), 4f, 4f, sqPaint)
        }
        canvas.drawText("少", legendRight - 164f, legendY, legendPaint)

        val buckets = if (data.dailyBuckets30d.size == 30) data.dailyBuckets30d else List(30) { 0 }
        val cols = 10
        val rows = 3
        val gridLeft = rect.left + innerPad
        val gridTop = rect.top + 92f
        val gridW = rect.width() - innerPad * 2
        val gridH = rect.height() - 128f
        val gap = 14f
        val cellW = (gridW - gap * (cols - 1)) / cols
        val cellH = ((gridH - gap * (rows - 1)) / rows).coerceAtMost(cellW * 0.84f)

        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val todayRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 3f
            color = style.sealColor
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                val count = buckets[idx]
                val alpha = when {
                    count == 0 -> if (style.isDark) 0.15f else 0.10f
                    count < 8 -> 0.42f
                    count < 20 -> 0.74f
                    else -> 1.0f
                }
                cellPaint.color = adjustAlpha(style.accentColor, alpha)
                val cx = gridLeft + c * (cellW + gap)
                val cy = gridTop + r * (cellH + gap)
                val cellRect = RectF(cx, cy, cx + cellW, cy + cellH)
                canvas.drawRoundRect(cellRect, 13f, 13f, cellPaint)
                // Highlight "Today" (last cell) with subtle vermilion accent ring
                if (idx == 29) {
                    canvas.drawRoundRect(
                        RectF(cx - 2f, cy - 2f, cx + cellW + 2f, cy + cellH + 2f),
                        14f, 14f, todayRing
                    )
                }
            }
        }
    }

    private fun drawWordOfDayCard(
        canvas: Canvas,
        word: VocabEntity,
        style: SharePosterStyle,
        rect: RectF
    ) {
        drawSculptedCardBase(canvas, rect, 34f, style)

        val x = rect.left + 44f
        val accentBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accentColor }
        canvas.drawRoundRect(RectF(x, rect.top + 42f, x + 7f, rect.top + 74f), 3.5f, 3.5f, accentBar)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.05f
        }
        canvas.drawText("今日拾遗  ·  JLPT N${word.jlptLevel}  ·  ${word.posLabel}", x + 20f, rect.top + 68f, tagPaint)

        val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 62f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val mainWord = word.kanji.ifBlank { word.reading }
        canvas.drawText(mainWord, x, rect.top + 154f, wordPaint)

        // Draw Tokyo Pitch Accent line right over the reading (and avoid duplicating when kanji == reading!)
        val showReadingBeside = word.kanji.isNotBlank() && word.kanji != word.reading
        val readX = if (showReadingBeside) (x + wordPaint.measureText(mainWord) + 26f).coerceAtMost(rect.right - 260f) else x
        val readY = if (showReadingBeside) rect.top + 148f else rect.top + 196f
        val readPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 30f
        }
        if (showReadingBeside || word.pitchAccent != null) {
            drawPitchAccentReading(canvas, word.reading, word.pitchAccent, readX, readY, readPaint, style.accentColor)
        }

        val meaningTop = if (showReadingBeside || word.pitchAccent == null) rect.top + 218f else rect.top + 244f
        val meaningPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(ellipsize(word.displayMeaning, meaningPaint, rect.width() - 88f), x, meaningTop, meaningPaint)

        if (word.exampleJa.isNotBlank()) {
            val exPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = style.secondaryText
                textSize = 26f
            }
            val exQuoted = "「${word.exampleJa}」"
            canvas.drawText(ellipsize(exQuoted, exPaint, rect.width() - 88f), x, meaningTop + 52f, exPaint)
        }
        if (word.exampleZh.isNotBlank()) {
            val zhPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = adjustAlpha(style.secondaryText, 0.85f)
                textSize = 24f
            }
            canvas.drawText(ellipsize(word.exampleZh, zhPaint, rect.width() - 88f), x + 12f, meaningTop + 88f, zhPaint)
        }
    }

    private fun drawCompactWordStrip(
        canvas: Canvas,
        word: VocabEntity,
        style: SharePosterStyle,
        rect: RectF
    ) {
        drawSculptedCardBase(canvas, rect, 32f, style)

        val x = rect.left + 44f
        val accentBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accentColor }
        canvas.drawRoundRect(RectF(x, rect.top + 34f, x + 7f, rect.top + 62f), 3.5f, 3.5f, accentBar)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("今日拾遗  ·  JLPT N${word.jlptLevel}  ·  ${word.posLabel}", x + 18f, rect.top + 57f, tagPaint)

        val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.primaryText
            textSize = 48f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val mainWord = word.kanji.ifBlank { word.reading }
        canvas.drawText(mainWord, x, rect.top + 124f, mainPaint)

        val readPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 28f
        }
        val nextX = (x + mainPaint.measureText(mainWord) + 22f).coerceAtMost(rect.right - 240f)
        if (word.kanji.isNotBlank() && word.kanji != word.reading) {
            drawPitchAccentReading(canvas, word.reading, word.pitchAccent, nextX, rect.top + 120f, readPaint, style.accentColor)
        } else if (word.pitchAccent != null) {
            val pitchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = style.accentColor
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("[${word.pitchAccent}型]", nextX, rect.top + 118f, pitchPaint)
        }

        val meanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryText
            textSize = 28f
        }
        canvas.drawText(ellipsize(word.displayMeaning, meanPaint, rect.width() - 88f), x, rect.top + 178f, meanPaint)
    }

    private fun drawPitchAccentReading(
        canvas: Canvas,
        reading: String,
        pitchAccent: Int?,
        x: Float,
        baselineY: Float,
        textPaint: Paint,
        lineColor: Int
    ) {
        canvas.drawText(reading, x, baselineY, textPaint)
        if (pitchAccent == null || reading.isEmpty()) return

        val len = reading.length
        val startIdx: Int
        val endIdx: Int
        val hasDrop: Boolean
        when {
            pitchAccent == 0 -> {
                if (len <= 1) return
                startIdx = 1; endIdx = len - 1; hasDrop = false
            }
            pitchAccent == 1 -> {
                startIdx = 0; endIdx = 0; hasDrop = true
            }
            else -> {
                if (len <= 1) return
                startIdx = 1; endIdx = (pitchAccent - 1).coerceAtMost(len - 1); hasDrop = pitchAccent <= len
            }
        }
        val startX = x + textPaint.measureText(reading, 0, startIdx)
        val endX = x + textPaint.measureText(reading, 0, endIdx + 1)
        val topY = baselineY - textPaint.textSize * 0.98f

        val pitchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            strokeWidth = 3.2f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(startX, topY, endX, topY, pitchPaint)
        if (hasDrop) {
            canvas.drawLine(endX, topY, endX, topY + textPaint.textSize * 0.52f, pitchPaint)
        }
    }

    private fun drawArtisanHankoSeal(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        sealColor: Int,
        inkCutoutColor: Int
    ) {
        canvas.save()
        canvas.rotate(-3.5f, left + size / 2f, top + size / 2f)

        val outerRect = RectF(left, top, left + size, top + size)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sealColor }
        canvas.drawRoundRect(outerRect, 14f, 14f, fillPaint)

        // Inner fine carved frame
        val innerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(inkCutoutColor, 0.85f)
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        }
        canvas.drawRoundRect(
            RectF(left + 7f, top + 7f, left + size - 7f, top + size - 7f),
            9f, 9f, innerFrame
        )

        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkCutoutColor
            textSize = size * 0.34f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("言", outerRect.centerX(), outerRect.top + size * 0.44f, txtPaint)
        canvas.drawText("叶", outerRect.centerX(), outerRect.top + size * 0.82f, txtPaint)
        canvas.restore()
    }

    private fun currentWafuMonth(): String {
        val names = arrayOf(
            "睦月", "如月", "弥生", "卯月", "皐月", "水無月",
            "文月", "葉月", "長月", "神無月", "霜月", "師走"
        )
        val monthIdx = Calendar.getInstance().get(Calendar.MONTH).coerceIn(0, 11)
        return names[monthIdx]
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (255 * factor).roundToInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun buildShareText(data: ShareStatsData, template: ShareTemplate): String {
        val wotdLine = data.wordOfTheDay?.let {
            val head = if (it.kanji.isNotBlank() && it.kanji != it.reading) "${it.kanji}（${it.reading}）" else it.reading
            "\n今日拾遗：$head — ${it.displayMeaning}"
        }.orEmpty()
        return when (template) {
            ShareTemplate.DAILY ->
                "【言叶 · 日语打卡】今天完成 ${data.todayReviews} 次主动回忆提取，已连续打卡 ${data.streakDays} 天，累计掌握 ${data.masteredVocab} 词！$wotdLine"
            ShareTemplate.STREAK ->
                "【言叶 · 连续打卡】已在言叶连续学习日语 ${data.streakDays} 天，近 30 天累计主动提取 ${data.total30dReviews} 次！$wotdLine"
            ShareTemplate.MILESTONE ->
                "【言叶 · 进阶里程】已掌握 ${data.masteredVocab}/${data.totalVocab} 个 JLPT 离线词条、${data.masteredKana}/${data.totalKana} 个假名，目标留存 ${(data.targetRetention * 100).roundToInt()}%！"
        }
    }

    fun sharePosterViaSystem(context: Context, bitmap: Bitmap, caption: String) {
        val dir = File(context.cacheDir, "shared_posters").apply { mkdirs() }
        val outFile = File(dir, "kotoba_share_${System.currentTimeMillis()}.png")
        dir.listFiles()?.forEach { if (it != outFile) it.delete() }
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享我的言叶学习战报"))
    }

    fun savePosterToGalleryQPlus(context: Context, bitmap: Bitmap): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val name = "Kotoba_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Kotoba")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        return runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("Cannot open output stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        }.getOrElse {
            resolver.delete(uri, null, null)
            false
        }
    }
}
