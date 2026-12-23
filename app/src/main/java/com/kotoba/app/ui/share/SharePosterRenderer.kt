package com.kotoba.app.ui.share

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.kotoba.app.R
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.ui.screens.JlptStageProgress
import com.kotoba.app.ui.theme.KotobaThemeSeed
import com.kotoba.app.ui.theme.resolveKotobaColorScheme
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

enum class ShareTemplate(val label: String, val motto: String, val edition: String, val figCode: String) {
    DAILY("今日战报", "日々是好日", "DAILY", "FIG. 01"),
    STREAK("连续打卡", "継続は力なり", "CONTINUITY", "FIG. 02"),
    MILESTONE("进阶里程", "千里の道も一歩", "ARCHIVE", "FIG. 03")
}

@Immutable
data class SharePosterPalette(
    val seed: KotobaThemeSeed,
    val isDark: Boolean,
    val label: String,
    val themeDisplayName: String,
    val artTitle: String,
    val artAssetPath: String,
    val coverFocusY: Float,
    val bannerFocusY: Float,
    val poemJa: String,
    val bgTop: Int,
    val bgBottom: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val mutedText: Int,
    val accentColor: Int,
    val hairlineColor: Int,
    val vermilionColor: Int,
    val dynamicTintColor: Int?
)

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
    val wordOfTheDay: VocabEntity?,
    val sealId: String = "kotoba_origin",
    val sealChars: String = "言叶",
    val sealTitle: String = "言叶初心"
)

/**
 * Kyoto National Museum · Unified Nihonga / Shin-Hanga 9:16 (1080×1920) Art-Postcard Engine.
 *
 * - All 6 themes share one cohesive Kyoto mineral-pigment Washi painting aesthetic (`assets/poster_art/art_*.webp`):
 *   1. 随光 (`朝靄山湖`): Pearlescent misty Japanese mountains & morning sunbeams (tinted subtly with live Monet wallpaper hue)
 *   2. 青岚 (`竹寺晨霧`): Emerald Arashiyama bamboo framing a misty Kyoto temple pagoda & stone lantern
 *   3. 蓝染 (`藍海鳥居`): Moonlit Aizome-indigo Miyajima shrine Torii gate framed by coastal pine
 *   4. 藤暮 (`藤塔夕映`): Cascading Uji wisteria framing a twilight five-story pagoda & arched bridge
 *   5. 暮樱 (`暮山桜枝`): Blush cherry branch framing snow-capped Mount Fuji in dusk rose alpenglow
 *   6. 金继 (`金閣金継`): Rinpa obsidian-and-24K-gold Golden Pavilion with ginkgo leaves, gold clouds & Kintsugi veins
 * - All 3 templates use dramatic full-bleed upper artwork covers with seamless feathered scrims (zero hard seams!)
 *   paired with crisp warm archival lower cards and authentic carved monochrome cinnabar Hanko seals (`落款印`).
 */
object SharePosterRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1920
    private const val PAD = 64f
    private const val INNER_R = WIDTH - PAD

    @Volatile
    private var cachedSerifDisplay: Typeface? = null

    private val artBitmapCache = object : LruCache<String, Bitmap>(3) {}

    fun clearMemoryCache() {
        synchronized(artBitmapCache) {
            artBitmapCache.evictAll()
        }
    }

    /**
     * Deletes temporary poster PNGs in cacheDir/shared_posters older than [maxAgeMs]
     * so shared images never accumulate across launches.
     */
    fun pruneStaleSharedPosters(context: Context, maxAgeMs: Long = 10L * 60_000L) {
        val dir = File(context.applicationContext.cacheDir, "shared_posters")
        if (!dir.exists()) return
        val now = System.currentTimeMillis()
        dir.listFiles()?.forEach { f ->
            if (f.isFile && (now - f.lastModified()) > maxAgeMs) {
                f.delete()
            }
        }
    }

    private fun serifDisplayTypeface(context: Context): Typeface {
        cachedSerifDisplay?.let { return it }
        return runCatching {
            ResourcesCompat.getFont(context, R.font.kotoba_serif_display)
        }.getOrNull()?.also { cachedSerifDisplay = it }
            ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }

    private fun loadArtBitmap(context: Context, assetPath: String): Bitmap? {
        synchronized(artBitmapCache) {
            artBitmapCache.get(assetPath)?.takeIf { !it.isRecycled }?.let { return it }
        }
        return runCatching {
            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()?.also { bmp ->
            synchronized(artBitmapCache) {
                artBitmapCache.put(assetPath, bmp)
            }
        }
    }

    fun resolvePosterPalette(
        context: Context,
        seed: KotobaThemeSeed,
        isDark: Boolean
    ): SharePosterPalette {
        val scheme = resolveKotobaColorScheme(context = context, seed = seed, darkTheme = isDark)
        val lightScheme = if (isDark) resolveKotobaColorScheme(context, seed, darkTheme = false) else scheme

        val artTitle: String
        val artAssetPath: String
        val coverFocusY: Float
        val bannerFocusY: Float
        when (seed) {
            KotobaThemeSeed.DYNAMIC -> {
                artTitle = "朝靄山湖"
                artAssetPath = "poster_art/art_dynamic.webp"
                coverFocusY = 0.44f
                bannerFocusY = 0.40f
            }
            KotobaThemeSeed.WASHI_BAMBOO -> {
                artTitle = "竹寺晨霧"
                artAssetPath = "poster_art/art_bamboo.webp"
                coverFocusY = 0.44f
                bannerFocusY = 0.40f
            }
            KotobaThemeSeed.AIZOME_INDIGO -> {
                artTitle = "藍海鳥居"
                artAssetPath = "poster_art/art_indigo.webp"
                coverFocusY = 0.36f
                bannerFocusY = 0.56f
            }
            KotobaThemeSeed.MATCHA_WHITE_TEA -> {
                artTitle = "藤塔夕映"
                artAssetPath = "poster_art/art_wisteria.webp"
                coverFocusY = 0.46f
                bannerFocusY = 0.66f
            }
            KotobaThemeSeed.SAKURA_WASHI -> {
                artTitle = "暮山桜枝"
                artAssetPath = "poster_art/art_sakura.webp"
                coverFocusY = 0.44f
                bannerFocusY = 0.42f
            }
            KotobaThemeSeed.MOMIJI_CLAY -> {
                artTitle = "金閣金継"
                artAssetPath = "poster_art/art_kintsugi.webp"
                coverFocusY = 0.52f
                bannerFocusY = 0.72f
            }
        }

        val bgTop: Int
        val bgBottom: Int
        val primaryText: Int
        val secondaryText: Int
        val mutedText: Int
        val accentColor: Int
        val vermilionBase: Int
        var dynamicTint: Int? = null

        when (seed) {
            KotobaThemeSeed.DYNAMIC -> {
                dynamicTint = lightScheme.primary.toArgb()
                if (!isDark) {
                    bgTop = blendArgb(Color.parseColor("#FAF9F5"), scheme.primaryContainer.toArgb(), 0.08f)
                    bgBottom = blendArgb(Color.parseColor("#F4F2EC"), scheme.primaryContainer.toArgb(), 0.14f)
                    primaryText = Color.parseColor("#181816")
                    secondaryText = Color.parseColor("#575652")
                    mutedText = Color.parseColor("#85827C")
                    accentColor = scheme.primary.toArgb()
                    vermilionBase = Color.parseColor("#C24136")
                } else {
                    bgTop = Color.parseColor("#121316")
                    bgBottom = Color.parseColor("#0C0D10")
                    primaryText = Color.parseColor("#F3F1EB")
                    secondaryText = Color.parseColor("#ABA8A1")
                    mutedText = Color.parseColor("#7D7A74")
                    accentColor = scheme.primary.toArgb()
                    vermilionBase = Color.parseColor("#DC6154")
                }
            }
            KotobaThemeSeed.WASHI_BAMBOO -> {
                if (!isDark) {
                    bgTop = Color.parseColor("#FAF8F2")
                    bgBottom = Color.parseColor("#F3F0E6")
                    primaryText = Color.parseColor("#181D19")
                    secondaryText = Color.parseColor("#525B54")
                    mutedText = Color.parseColor("#828A83")
                    accentColor = Color.parseColor("#1F663E")
                    vermilionBase = Color.parseColor("#BE3F34")
                } else {
                    bgTop = Color.parseColor("#101512")
                    bgBottom = Color.parseColor("#0B0F0C")
                    primaryText = Color.parseColor("#F2F0EA")
                    secondaryText = Color.parseColor("#A0ACA3")
                    mutedText = Color.parseColor("#727F76")
                    accentColor = Color.parseColor("#8CD9A8")
                    vermilionBase = Color.parseColor("#DA6054")
                }
            }
            KotobaThemeSeed.AIZOME_INDIGO -> {
                if (!isDark) {
                    bgTop = Color.parseColor("#F8F9FB")
                    bgBottom = Color.parseColor("#EFF3F8")
                    primaryText = Color.parseColor("#151C26")
                    secondaryText = Color.parseColor("#505D70")
                    mutedText = Color.parseColor("#7F8C9E")
                    accentColor = Color.parseColor("#1E548C")
                    vermilionBase = Color.parseColor("#C04038")
                } else {
                    bgTop = Color.parseColor("#0D131D")
                    bgBottom = Color.parseColor("#080D15")
                    primaryText = Color.parseColor("#F1F3F7")
                    secondaryText = Color.parseColor("#9BA9BD")
                    mutedText = Color.parseColor("#6E7D94")
                    accentColor = Color.parseColor("#9CC6F8")
                    vermilionBase = Color.parseColor("#DE6356")
                }
            }
            KotobaThemeSeed.MATCHA_WHITE_TEA -> {
                if (!isDark) {
                    bgTop = Color.parseColor("#FAF7FB")
                    bgBottom = Color.parseColor("#F2ECF6")
                    primaryText = Color.parseColor("#1E1824")
                    secondaryText = Color.parseColor("#5E5369")
                    mutedText = Color.parseColor("#8A7F94")
                    accentColor = Color.parseColor("#684388")
                    vermilionBase = Color.parseColor("#BA4145")
                } else {
                    bgTop = Color.parseColor("#15101B")
                    bgBottom = Color.parseColor("#0E0A13")
                    primaryText = Color.parseColor("#F3EFF6")
                    secondaryText = Color.parseColor("#AA9DB8")
                    mutedText = Color.parseColor("#7C6F8A")
                    accentColor = Color.parseColor("#D9B6F7")
                    vermilionBase = Color.parseColor("#DC6466")
                }
            }
            KotobaThemeSeed.SAKURA_WASHI -> {
                if (!isDark) {
                    bgTop = Color.parseColor("#FBF7F6")
                    bgBottom = Color.parseColor("#F5ECEB")
                    primaryText = Color.parseColor("#24181C")
                    secondaryText = Color.parseColor("#68545A")
                    mutedText = Color.parseColor("#947F86")
                    accentColor = Color.parseColor("#9A3F5C")
                    vermilionBase = Color.parseColor("#BC423D")
                } else {
                    bgTop = Color.parseColor("#171013")
                    bgBottom = Color.parseColor("#100A0C")
                    primaryText = Color.parseColor("#F6EFF1")
                    secondaryText = Color.parseColor("#B49BA3")
                    mutedText = Color.parseColor("#856D75")
                    accentColor = Color.parseColor("#FBB0C4")
                    vermilionBase = Color.parseColor("#DF665E")
                }
            }
            KotobaThemeSeed.MOMIJI_CLAY -> {
                if (!isDark) {
                    bgTop = Color.parseColor("#FAF6EE")
                    bgBottom = Color.parseColor("#F2EBD9")
                    primaryText = Color.parseColor("#1E1912")
                    secondaryText = Color.parseColor("#605542")
                    mutedText = Color.parseColor("#8C806B")
                    accentColor = Color.parseColor("#8C6214")
                    vermilionBase = Color.parseColor("#BD4636")
                } else {
                    bgTop = Color.parseColor("#100E0A")
                    bgBottom = Color.parseColor("#0A0806")
                    primaryText = Color.parseColor("#F4EFE3")
                    secondaryText = Color.parseColor("#ADA38D")
                    mutedText = Color.parseColor("#7D7461")
                    accentColor = Color.parseColor("#EBC46A")
                    vermilionBase = Color.parseColor("#DA6C52")
                }
            }
        }

        val vermilion = blendArgb(vermilionBase, accentColor, 0.06f)

        return SharePosterPalette(
            seed = seed,
            isDark = isDark,
            label = "${seed.shortName} · ${if (isDark) "墨夜" else "浅纸"}",
            themeDisplayName = seed.displayName,
            artTitle = artTitle,
            artAssetPath = artAssetPath,
            coverFocusY = coverFocusY,
            bannerFocusY = bannerFocusY,
            poemJa = seed.poemJa,
            bgTop = bgTop,
            bgBottom = bgBottom,
            primaryText = primaryText,
            secondaryText = secondaryText,
            mutedText = mutedText,
            accentColor = accentColor,
            hairlineColor = adjustAlpha(primaryText, if (isDark) 0.16f else 0.14f),
            vermilionColor = vermilion,
            dynamicTintColor = dynamicTint
        )
    }

    fun renderPosterBitmap(
        context: Context,
        data: ShareStatsData,
        template: ShareTemplate,
        seed: KotobaThemeSeed,
        isDark: Boolean,
        showWordOfDay: Boolean = true,
        hideNumbers: Boolean = false
    ): Bitmap {
        val style = resolvePosterPalette(context = context, seed = seed, isDark = isDark)
        val displaySerif = serifDisplayTypeface(context)
        val artBmp = loadArtBitmap(context, style.artAssetPath)

        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Warm Archival Paper / Velvety Obsidian Lacquer Sheet
        canvas.drawRect(
            0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, WIDTH * 0.25f, HEIGHT.toFloat(),
                    style.bgTop, style.bgBottom, Shader.TileMode.CLAMP
                )
            }
        )
        drawSubtlePaperGrain(canvas, style)

        // 2. Dispatch 3 Cohesive Full-Bleed Exhibition Postcard Templates
        when (template) {
            ShareTemplate.DAILY -> renderDailyTemplate(canvas, artBmp, data, style, displaySerif, showWordOfDay, hideNumbers)
            ShareTemplate.STREAK -> renderStreakTemplate(canvas, artBmp, data, style, displaySerif, showWordOfDay, hideNumbers)
            ShareTemplate.MILESTONE -> renderMilestoneTemplate(canvas, artBmp, data, style, displaySerif, showWordOfDay, hideNumbers)
        }

        // 3. Crisp Gallery Colophon Footer
        drawGalleryFooter(canvas, style, displaySerif)

        return bitmap
    }

    // =============================================================================================
    // TEMPLATE 1: 今日战报 — Full-Bleed Pure Art Cover + Bold Sculptural Word Card
    // =============================================================================================
    private fun renderDailyTemplate(
        canvas: Canvas,
        artBmp: Bitmap?,
        data: ShareStatsData,
        style: SharePosterPalette,
        displaySerif: Typeface,
        showWordOfDay: Boolean,
        hideNumbers: Boolean
    ) {
        val coverBottom = 1048f

        // Full-Bleed Unobstructed Nihonga Painting Cover (0..1080 × 0..1048)
        drawCuratedArtwork(
            canvas = canvas,
            artBmp = artBmp,
            rect = RectF(0f, 0f, WIDTH.toFloat(), coverBottom),
            focusY = style.coverFocusY,
            style = style
        )
        drawTopHeaderScrim(canvas, height = 220f)
        drawGalleryHeader(canvas, "KOTOBA  ·  DAILY", style, displaySerif)

        // Right Margin Vertical Motto + Carved Monochrome Hanko Stamp on Lower Archival Paper
        val rightColX = INNER_R - 34f
        val mottoEndY = drawVerticalJapanese(
            canvas = canvas,
            text = ShareTemplate.DAILY.motto,
            centerX = rightColX,
            startY = 1138f,
            step = 54f,
            textSize = 35f,
            color = adjustAlpha(style.secondaryText, 0.88f)
        )
        drawArtisanHanko(
            canvas = canvas,
            chars = data.sealChars,
            cx = rightColX,
            cy = mottoEndY + 56f,
            size = 74f,
            style = style,
            onPhoto = false
        )

        // Left Bold Word / Daily Calendar Panel
        val contentMaxW = rightColX - PAD - 88f
        val wotd = data.wordOfTheDay
        if (showWordOfDay && wotd != null) {
            canvas.drawLine(
                PAD, 1136f, PAD + 36f, 1136f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = style.accentColor
                    strokeWidth = 3f
                    strokeCap = Paint.Cap.ROUND
                }
            )
            val tagText = "今日拾遺 · N${wotd.jlptLevel} · ${wotd.posLabel}"
            val tagP = cjkSansPaint(style.accentColor, 26f, bold = true)
            canvas.drawText(ellipsize(tagText, tagP, contentMaxW - 50f), PAD + 50f, 1145f, tagP)

            val mainWord = wotd.kanji.ifBlank { wotd.reading }
            val wordSize = when {
                mainWord.length <= 2 -> 122f
                mainWord.length == 3 -> 104f
                mainWord.length == 4 -> 88f
                mainWord.length <= 6 -> 72f
                else -> 60f
            }
            val wordP = cjkSerifPaint(style.primaryText, wordSize, bold = true)
            val wordEndY = drawWrappedText(
                canvas = canvas,
                text = mainWord,
                x = PAD - 4f,
                startY = 1276f,
                maxWidth = contentMaxW,
                lineHeight = wordSize * 1.12f,
                maxLines = 2,
                paint = wordP
            )

            val pitchTag = wotd.pitchAccent?.let { "   [$it]" } ?: ""
            val readY = wordEndY + 54f
            val readP = cjkSerifPaint(style.secondaryText, 33f)
            canvas.drawText(ellipsize("${wotd.reading}$pitchTag", readP, contentMaxW), PAD + 2f, readY, readP)

            val meanP = cjkSansPaint(style.primaryText, 39f, bold = true)
            val meanY = readY + 62f
            canvas.drawText(ellipsize(wotd.displayMeaning, meanP, contentMaxW), PAD, meanY, meanP)

            if (wotd.exampleJa.isNotBlank()) {
                val exP = cjkSerifPaint(style.secondaryText, 27f)
                drawWrappedText(
                    canvas = canvas,
                    text = "「${wotd.exampleJa}」",
                    x = PAD - 8f,
                    startY = meanY + 56f,
                    maxWidth = contentMaxW,
                    lineHeight = 38f,
                    maxLines = 2,
                    paint = exP
                )
            }
        } else {
            val cal = Calendar.getInstance()
            val monthEn = SimpleDateFormat("MMMM  ·  yyyy", Locale.US).format(cal.time).uppercase(Locale.US)
            val dayNum = SimpleDateFormat("dd", Locale.US).format(cal.time)
            canvas.drawText(monthEn, PAD, 1148f, displayPaint(displaySerif, style.accentColor, 24f, letterSpacing = 0.16f))
            canvas.drawText(dayNum, PAD - 10f, 1356f, displayPaint(displaySerif, style.primaryText, 212f))
            val poemP = cjkSerifPaint(style.primaryText, 40f)
            drawWrappedText(canvas, style.poemJa, PAD, 1446f, contentMaxW, 54f, 2, poemP)
            canvas.drawText("静かに重ねる、今日のひと言。", PAD, 1520f, cjkSerifPaint(style.secondaryText, 26f))
        }

        // Crisp Single-Line Bottom Ledger
        drawHairline(canvas, PAD, INNER_R, 1618f, style.hairlineColor)
        if (!hideNumbers) {
            val thirdLabel = if (data.masteredVocab > 0) "MASTERED" else "KANA"
            val thirdVal = if (data.masteredVocab > 0) "${data.masteredVocab}" else "${data.masteredKana}"
            val thirdUnit = if (data.masteredVocab > 0) "词掌握" else "/${data.totalKana} 音"
            val cols = listOf(
                Triple("TODAY", data.todayReviews.toString().padStart(2, '0'), "次巩固"),
                Triple("STREAK", data.streakDays.toString().padStart(2, '0'), "天连续"),
                Triple(thirdLabel, thirdVal, thirdUnit)
            )
            val colW = (INNER_R - PAD) / 3f
            val capP = displayPaint(displaySerif, style.mutedText, 20f, letterSpacing = 0.14f)
            val valP = displayPaint(displaySerif, style.primaryText, 62f)
            val unitP = cjkSansPaint(style.secondaryText, 24f)

            cols.forEachIndexed { idx, (cap, num, unit) ->
                val cx = PAD + idx * colW
                canvas.drawText(cap, cx, 1666f, capP)
                canvas.drawText(num, cx - 2f, 1736f, valP)
                val nw = valP.measureText(num)
                canvas.drawText(unit, cx + nw + 10f, 1732f, unitP)
            }
        } else {
            canvas.drawText(style.poemJa, PAD, 1710f, cjkSerifPaint(style.primaryText, 34f))
        }
    }

    // =============================================================================================
    // TEMPLATE 2: 连续打卡 — Full-Bleed Dramatic Gallery Cover + Seamless Feathered Vignette
    // =============================================================================================
    private fun renderStreakTemplate(
        canvas: Canvas,
        artBmp: Bitmap?,
        data: ShareStatsData,
        style: SharePosterPalette,
        displaySerif: Typeface,
        showWordOfDay: Boolean,
        hideNumbers: Boolean
    ) {
        val coverBottom = 1148f

        // 1. Full-Bleed Museum Artwork Cover (0..1080 × 0..1148)
        drawCuratedArtwork(
            canvas = canvas,
            artBmp = artBmp,
            rect = RectF(0f, 0f, WIDTH.toFloat(), coverBottom),
            focusY = style.coverFocusY,
            style = style
        )

        // 2. Seamless Feathered Scrims (ZERO hard rectangular edge cuts in the sky!)
        drawTopHeaderScrim(canvas, height = 230f)
        drawBottomCoverScrim(canvas, startY = 580f, endY = coverBottom, bottomAlpha = 196)
        // Soft elliptical feather strictly behind right vertical motto (clipped cleanly inside coverBottom)
        canvas.save()
        canvas.clipRect(0f, 0f, WIDTH.toFloat(), coverBottom)
        drawFeatheredDarkRadial(canvas, cx = WIDTH - 44f, cy = 770f, rx = 220f, ry = 380f, maxAlpha = 0.30f)
        canvas.restore()

        val ivory = Color.argb(248, 252, 249, 242)
        val ivorySoft = Color.argb(208, 252, 249, 242)
        val shadowCol = Color.argb(115, 0, 0, 0)

        val leftTag = if (hideNumbers) {
            "KOTOBA  ·  SHIORI"
        } else {
            "NO. ${data.streakDays.toString().padStart(3, '0')}  ·  CONTINUITY"
        }
        drawGalleryHeader(canvas, leftTag, style, displaySerif)

        // Hero Luminous Typography floating gracefully over the dark lower cover vignette
        if (!hideNumbers) {
            val numStr = if (data.streakDays < 10) "0${data.streakDays}" else "${data.streakDays}"
            val numSize = if (numStr.length <= 2) 244f else 192f
            val numP = displayPaint(displaySerif, ivory, numSize).apply {
                setShadowLayer(16f, 0f, 4f, shadowCol)
            }
            canvas.drawText(numStr, PAD - 10f, 976f, numP)
            val nw = numP.measureText(numStr)
            canvas.drawText(
                "天连续打卡",
                PAD + nw + 18f,
                964f,
                cjkSerifPaint(ivory, 38f).apply { setShadowLayer(12f, 0f, 3f, shadowCol) }
            )
            canvas.drawText(
                "DAYS OF STILLNESS",
                PAD + 4f,
                1056f,
                displayPaint(displaySerif, ivorySoft, 24f, letterSpacing = 0.20f).apply {
                    setShadowLayer(10f, 0f, 2f, shadowCol)
                }
            )
        } else {
            canvas.drawText(
                ShareTemplate.STREAK.motto,
                PAD,
                942f,
                cjkSerifPaint(ivory, 74f, bold = true).apply { setShadowLayer(14f, 0f, 4f, shadowCol) }
            )
            canvas.drawText(
                style.poemJa,
                PAD,
                1024f,
                cjkSerifPaint(ivorySoft, 34f).apply { setShadowLayer(10f, 0f, 2f, shadowCol) }
            )
        }

        // Right-edge Vertical Motto + Solid Cinnabar Carved Hanko Stamp
        val rightColX = INNER_R - 36f
        val mottoEndY = drawVerticalJapanese(
            canvas = canvas,
            text = ShareTemplate.STREAK.motto,
            centerX = rightColX,
            startY = 584f,
            step = 56f,
            textSize = 36f,
            color = ivory,
            shadowColor = shadowCol
        )
        drawArtisanHanko(
            canvas = canvas,
            chars = data.sealChars,
            cx = rightColX,
            cy = mottoEndY + 58f,
            size = 74f,
            style = style,
            onPhoto = true
        )

        // 3. Clean Warm Archival Lower Panel (y = 1148..1920)
        if (!hideNumbers) {
            drawLowerRhythmPanel(canvas, data, style, displaySerif)
        } else {
            canvas.drawText("日を重ねて、言葉は静かに根づく。", PAD, 1308f, cjkSerifPaint(style.primaryText, 40f))
            canvas.drawText("循序渐进 · 静心留白 · ${data.studyGoalLabel}", PAD, 1376f, cjkSansPaint(style.secondaryText, 26f))
        }

        drawHairline(canvas, PAD, INNER_R, 1492f, style.hairlineColor)
        drawLowerWordNote(canvas, data, style, showWordOfDay, topY = 1528f)
    }

    // =============================================================================================
    // TEMPLATE 3: 进阶里程 — Full-Bleed Panoramic Cover + Hero Archive Count + Crisp JLPT Directory
    // =============================================================================================
    private fun renderMilestoneTemplate(
        canvas: Canvas,
        artBmp: Bitmap?,
        data: ShareStatsData,
        style: SharePosterPalette,
        displaySerif: Typeface,
        showWordOfDay: Boolean,
        hideNumbers: Boolean
    ) {
        val coverBottom = 736f

        // 1. Full-Bleed Panoramic Nihonga Painting Cover (0..1080 × 0..736)
        drawCuratedArtwork(
            canvas = canvas,
            artBmp = artBmp,
            rect = RectF(0f, 0f, WIDTH.toFloat(), coverBottom),
            focusY = style.bannerFocusY,
            style = style
        )
        drawTopHeaderScrim(canvas, height = 210f)
        drawBottomCoverScrim(canvas, startY = 250f, endY = coverBottom, bottomAlpha = 210)

        val ivory = Color.argb(248, 252, 249, 242)
        val ivorySoft = Color.argb(212, 252, 249, 242)
        val shadowCol = Color.argb(120, 0, 0, 0)

        drawGalleryHeader(canvas, "KOTOBA  ·  ARCHIVE", style, displaySerif)

        // Hero Luminous Mastery Headline floating cleanly inside the dramatic lower cover vignette
        val enPrefix = "VOCABULARY ARCHIVE  ·  "
        val enP = displayPaint(displaySerif, ivorySoft, 22f, letterSpacing = 0.14f).apply {
            setShadowLayer(8f, 0f, 2f, shadowCol)
        }
        canvas.drawText(enPrefix, PAD, 458f, enP)
        val enW = enP.measureText(enPrefix)
        canvas.drawText(
            data.studyGoalLabel,
            PAD + enW + 4f,
            458f,
            cjkSansPaint(ivory, 22f, bold = true).apply { setShadowLayer(8f, 0f, 2f, shadowCol) }
        )

        if (!hideNumbers) {
            val numStr = "${data.masteredVocab}"
            val numSize = if (numStr.length <= 3) 174f else 144f
            val numP = displayPaint(displaySerif, ivory, numSize).apply {
                setShadowLayer(16f, 0f, 4f, shadowCol)
            }
            canvas.drawText(numStr, PAD - 8f, 616f, numP)
            val nw = numP.measureText(numStr)
            canvas.drawText(
                "词长时掌握",
                PAD + nw + 18f,
                604f,
                cjkSerifPaint(ivory, 36f).apply { setShadowLayer(12f, 0f, 3f, shadowCol) }
            )
            canvas.drawText(
                "五十音 ${data.masteredKana} / ${data.totalKana}   ·   目标记忆留存 ${(data.targetRetention * 100).roundToInt()}%",
                PAD,
                682f,
                cjkSansPaint(ivorySoft, 25f).apply { setShadowLayer(8f, 0f, 2f, shadowCol) }
            )
        } else {
            canvas.drawText(
                "千里の道も一歩から",
                PAD,
                586f,
                cjkSerifPaint(ivory, 62f, bold = true).apply { setShadowLayer(14f, 0f, 4f, shadowCol) }
            )
            canvas.drawText(
                style.poemJa,
                PAD,
                666f,
                cjkSerifPaint(ivorySoft, 30f).apply { setShadowLayer(10f, 0f, 2f, shadowCol) }
            )
        }

        // Solid Cinnabar Carved Hanko Stamp anchored cleanly in lower-right of cover
        drawArtisanHanko(
            canvas = canvas,
            chars = data.sealChars,
            cx = INNER_R - 40f,
            cy = 588f,
            size = 78f,
            style = style,
            onPhoto = true
        )
        canvas.drawText(
            data.sealTitle,
            INNER_R - 40f,
            664f,
            cjkSansPaint(ivorySoft, 21f).apply {
                textAlign = Paint.Align.CENTER
                setShadowLayer(8f, 0f, 2f, shadowCol)
            }
        )

        // 2. High-Contrast Architectural JLPT N5–N1 Directory (generous breathing rows!)
        val dirTop = 796f
        val rowH = 132f
        val barL = PAD + 178f
        val barR = INNER_R - 188f
        val barW = (barR - barL).coerceAtLeast(220f)
        val stageCaptions = mapOf(5 to "启蒙", 4 to "进阶", 3 to "日常", 2 to "高阶", 1 to "精深")

        val trackCol = blendArgb(style.bgTop, style.accentColor, if (style.isDark) 0.22f else 0.14f)
        val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackCol }
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accentColor }
        val lvlP = displayPaint(displaySerif, style.primaryText, 48f)
        val capP = cjkSansPaint(style.mutedText, 22f)
        val cntP = displayPaint(displaySerif, style.secondaryText, 29f).apply { textAlign = Paint.Align.RIGHT }

        val stages = data.jlptStages.take(5)
        stages.forEachIndexed { idx, st ->
            val ry = dirTop + idx * rowH
            val cy = ry + rowH * 0.52f
            if (idx > 0) drawHairline(canvas, PAD, INNER_R, ry, style.hairlineColor)

            canvas.drawText("N${st.level}", PAD, cy + 16f, lvlP)
            canvas.drawText(stageCaptions[st.level].orEmpty(), PAD + 80f, cy + 8f, capP)

            canvas.drawRoundRect(RectF(barL, cy - 5.5f, barR, cy + 5.5f), 5.5f, 5.5f, trackP)
            val pct = if (st.total > 0) (st.mastered.toFloat() / st.total).coerceIn(0f, 1f) else 0f
            if (pct > 0f) {
                val fillEnd = (barL + (barW * pct).coerceAtLeast(16f)).coerceAtMost(barR)
                canvas.drawRoundRect(RectF(barL, cy - 5.5f, fillEnd, cy + 5.5f), 5.5f, 5.5f, fillP)
            }

            val cntText = if (hideNumbers) "${(pct * 100).roundToInt()}%" else "${st.mastered} / ${st.total}"
            canvas.drawText(cntText, INNER_R, cy + 10f, cntP)
        }
        drawHairline(canvas, PAD, INNER_R, dirTop + stages.size * rowH, style.hairlineColor)

        // 3. Quiet Epilogue Word or Poetic Verse
        drawLowerWordNote(canvas, data, style, showWordOfDay, topY = 1510f)
    }

    // =============================================================================================
    // SHARED CURATED ARTWORK, FEATHERED SCRIMS & EDITORIAL CHROME
    // =============================================================================================
    private fun drawCuratedArtwork(
        canvas: Canvas,
        artBmp: Bitmap?,
        rect: RectF,
        focusY: Float,
        style: SharePosterPalette
    ) {
        canvas.save()
        canvas.clipRect(rect)

        if (artBmp != null && !artBmp.isRecycled) {
            val srcRect = computeCenterCropRect(
                srcW = artBmp.width,
                srcH = artBmp.height,
                dstW = rect.width(),
                dstH = rect.height(),
                focusY = focusY
            )
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(artBmp, srcRect, rect, bmpPaint)

            // For DYNAMIC (Monet) theme, gently glaze the pearlescent mountain mist painting with live wallpaper color!
            style.dynamicTintColor?.let { tint ->
                canvas.drawRect(
                    rect,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = adjustAlpha(tint, if (style.isDark) 0.22f else 0.14f)
                    }
                )
            }
        } else {
            canvas.drawRect(
                rect,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        rect.left, rect.top, rect.right, rect.bottom,
                        blendArgb(style.bgTop, style.accentColor, 0.25f),
                        blendArgb(style.bgBottom, style.accentColor, 0.45f),
                        Shader.TileMode.CLAMP
                    )
                }
            )
        }

        canvas.restore()
    }

    private fun drawTopHeaderScrim(canvas: Canvas, height: Float) {
        canvas.drawRect(
            0f, 0f, WIDTH.toFloat(), height,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height,
                    Color.argb(122, 10, 10, 12),
                    Color.argb(0, 10, 10, 12),
                    Shader.TileMode.CLAMP
                )
            }
        )
    }

    private fun drawBottomCoverScrim(canvas: Canvas, startY: Float, endY: Float, bottomAlpha: Int) {
        canvas.drawRect(
            0f, startY, WIDTH.toFloat(), endY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, startY, 0f, endY,
                    intArrayOf(
                        Color.argb(0, 10, 10, 12),
                        Color.argb((bottomAlpha * 0.44f).roundToInt(), 10, 10, 12),
                        Color.argb(bottomAlpha, 10, 10, 12)
                    ),
                    floatArrayOf(0f, 0.50f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
    }

    private fun drawFeatheredDarkRadial(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        maxAlpha: Float
    ) {
        val m = Matrix().apply {
            postScale(rx.coerceAtLeast(1f), ry.coerceAtLeast(1f))
            postTranslate(cx, cy)
        }
        val grad = RadialGradient(
            0f, 0f, 1f,
            intArrayOf(
                Color.argb((255 * maxAlpha).roundToInt(), 10, 10, 12),
                Color.argb((255 * maxAlpha * 0.42f).roundToInt(), 10, 10, 12),
                Color.argb(0, 10, 10, 12)
            ),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        ).apply { setLocalMatrix(m) }
        val bound = maxOf(rx, ry) * 1.15f
        canvas.drawRect(cx - bound, cy - bound, cx + bound, cy + bound, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })
    }

    private fun computeCenterCropRect(
        srcW: Int,
        srcH: Int,
        dstW: Float,
        dstH: Float,
        focusY: Float
    ): Rect {
        val srcRatio = srcW.toFloat() / srcH.coerceAtLeast(1)
        val dstRatio = dstW / dstH.coerceAtLeast(1f)
        return if (srcRatio > dstRatio) {
            val cropW = (srcH * dstRatio).roundToInt().coerceIn(1, srcW)
            val left = ((srcW - cropW) * 0.5f).roundToInt()
            Rect(left, 0, left + cropW, srcH)
        } else {
            val cropH = (srcW / dstRatio).roundToInt().coerceIn(1, srcH)
            val top = ((srcH - cropH) * focusY.coerceIn(0f, 1f)).roundToInt().coerceIn(0, srcH - cropH)
            Rect(0, top, srcW, top + cropH)
        }
    }

    private fun drawGalleryHeader(
        canvas: Canvas,
        leftTag: String,
        style: SharePosterPalette,
        displaySerif: Typeface
    ) {
        val y = 90f
        val leftCol = Color.argb(236, 252, 249, 242)
        val rightCol = Color.argb(230, 252, 249, 242)
        val shadow = Color.argb(105, 0, 0, 0)

        val leftP = displayPaint(displaySerif, leftCol, 24f, letterSpacing = 0.16f).apply {
            setShadowLayer(8f, 0f, 2f, shadow)
        }
        canvas.drawText(leftTag, PAD, y, leftP)

        val monthStr = currentWafuMonth()
        val monthP = cjkSerifPaint(rightCol, 23f).apply {
            textAlign = Paint.Align.RIGHT
            setShadowLayer(8f, 0f, 2f, shadow)
        }
        canvas.drawText(monthStr, INNER_R, y, monthP)
        val monthW = monthP.measureText(monthStr)

        val dateStr = "${SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date())}  ·  "
        val dateP = displayPaint(displaySerif, rightCol, 24f, letterSpacing = 0.08f).apply {
            textAlign = Paint.Align.RIGHT
            setShadowLayer(8f, 0f, 2f, shadow)
        }
        canvas.drawText(dateStr, INNER_R - monthW - 6f, y, dateP)
    }

    private fun drawGalleryFooter(
        canvas: Canvas,
        style: SharePosterPalette,
        displaySerif: Typeface
    ) {
        val fy = 1844f
        val markSize = 32f
        val mx = PAD
        val my = fy - markSize * 0.68f
        canvas.drawRoundRect(
            RectF(mx, my, mx + markSize, my + markSize),
            5f, 5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(style.vermilionColor, 0.92f) }
        )
        val markCharP = cjkSerifPaint(Color.parseColor("#FCF8F0"), 19f, bold = true).apply {
            textAlign = Paint.Align.CENTER
        }
        val fm = markCharP.fontMetrics
        val markBase = my + markSize * 0.5f + (fm.descent - fm.ascent) * 0.5f - fm.descent
        canvas.drawText("言", mx + markSize * 0.5f, markBase, markCharP)

        canvas.drawText("言叶", PAD + 46f, fy, cjkSerifPaint(adjustAlpha(style.primaryText, 0.90f), 24f, bold = true))
        canvas.drawText(
            "KOTOBA",
            PAD + 112f,
            fy,
            displayPaint(displaySerif, adjustAlpha(style.secondaryText, 0.84f), 22f, letterSpacing = 0.14f)
        )

        val rightSig = "${style.themeDisplayName} · ${style.artTitle}"
        canvas.drawText(
            rightSig,
            INNER_R,
            fy,
            cjkSansPaint(style.mutedText, 23f).apply { textAlign = Paint.Align.RIGHT }
        )
    }

    private fun drawLowerRhythmPanel(
        canvas: Canvas,
        data: ShareStatsData,
        style: SharePosterPalette,
        displaySerif: Typeface
    ) {
        val buckets = if (data.dailyBuckets30d.size == 30) data.dailyBuckets30d else List(30) { 0 }
        if (data.streakDays < 7) {
            val last7 = buckets.takeLast(7)
            val lit = last7.count { it > 0 }
            canvas.drawText("本周七日印迹 · 已点亮 $lit / 7", PAD, 1236f, cjkSansPaint(style.primaryText, 28f, bold = true))
            canvas.drawText(
                "7-DAY SEALS",
                INNER_R,
                1236f,
                displayPaint(displaySerif, style.mutedText, 22f, letterSpacing = 0.14f).apply {
                    textAlign = Paint.Align.RIGHT
                }
            )

            val cy = 1326f
            drawHairline(canvas, PAD + 32f, INNER_R - 32f, cy, style.hairlineColor)
            val labels = listOf("一", "二", "三", "四", "五", "六", "今")
            val step = (INNER_R - PAD - 64f) / 6f

            val bgFillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.bgTop }
            val emptyRingP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 2.4f
                color = adjustAlpha(style.primaryText, 0.24f)
            }
            val innerRingP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 2.0f
                color = adjustAlpha(style.bgTop, 0.78f)
            }

            last7.forEachIndexed { idx, count ->
                val cx = PAD + 32f + idx * step
                val isToday = idx == 6
                if (count > 0) {
                    val col = if (isToday) style.vermilionColor else style.accentColor
                    canvas.drawCircle(cx, cy, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
                    canvas.drawCircle(cx, cy, 18f, innerRingP)
                } else {
                    canvas.drawCircle(cx, cy, 24f, bgFillP)
                    canvas.drawCircle(cx, cy, 24f, emptyRingP)
                }
                val lblP = cjkSansPaint(
                    color = if (isToday) style.vermilionColor else style.mutedText,
                    textSize = 22f,
                    bold = isToday
                ).apply { textAlign = Paint.Align.CENTER }
                canvas.drawText(labels[idx], cx, cy + 56f, lblP)
            }
        } else {
            val is30 = data.streakDays >= 30
            val slice = if (is30) buckets else buckets.takeLast(14)
            canvas.drawText(
                if (is30) "近 30 日记忆律动" else "近 14 日记忆律动",
                PAD,
                1236f,
                cjkSansPaint(style.primaryText, 28f, bold = true)
            )
            canvas.drawText(
                if (is30) "30-DAY RHYTHM" else "14-DAY RHYTHM",
                INNER_R,
                1236f,
                displayPaint(displaySerif, style.mutedText, 22f, letterSpacing = 0.14f).apply {
                    textAlign = Paint.Align.RIGHT
                }
            )

            val baseY = 1388f
            drawHairline(canvas, PAD, INNER_R, baseY, style.hairlineColor)

            val peak = (slice.maxOrNull() ?: 1).coerceAtLeast(10).toFloat()
            val barW = if (is30) 11f else 18f
            val span = (INNER_R - PAD - barW).coerceAtLeast(1f)
            val step = span / (slice.size - 1).coerceAtLeast(1)
            val emptyBarCol = blendArgb(style.bgTop, style.primaryText, if (style.isDark) 0.18f else 0.14f)
            val barP = Paint(Paint.ANTI_ALIAS_FLAG)

            slice.forEachIndexed { idx, count ->
                val bx = PAD + idx * step
                val isToday = idx == slice.lastIndex
                val bh = if (count <= 0) 10f else (22f + (count / peak).coerceIn(0f, 1f) * 98f)
                barP.color = when {
                    isToday && count > 0 -> style.vermilionColor
                    count > 0 -> style.accentColor
                    else -> emptyBarCol
                }
                val r = barW * 0.45f
                canvas.drawRoundRect(RectF(bx, baseY - bh, bx + barW, baseY), r, r, barP)
            }
        }

        canvas.drawText(
            "今日巩固 ${data.todayReviews} 次   ·   近 30 日累计 ${data.total30dReviews} 次",
            PAD,
            1444f,
            cjkSansPaint(style.secondaryText, 26f)
        )
    }

    private fun drawLowerWordNote(
        canvas: Canvas,
        data: ShareStatsData,
        style: SharePosterPalette,
        showWordOfDay: Boolean,
        topY: Float
    ) {
        val maxW = INNER_R - PAD
        val wotd = data.wordOfTheDay
        if (showWordOfDay && wotd != null) {
            canvas.drawText(
                "今日拾遺 · N${wotd.jlptLevel}",
                PAD,
                topY + 28f,
                cjkSansPaint(style.accentColor, 24f, bold = true)
            )
            val mainWord = wotd.kanji.ifBlank { wotd.reading }
            val wordSize = if (mainWord.length <= 5) 66f else 52f
            val wordP = cjkSerifPaint(style.primaryText, wordSize, bold = true)
            val fitted = ellipsize(mainWord, wordP, maxW * 0.56f)
            val wordY = topY + 108f
            canvas.drawText(fitted, PAD - 2f, wordY, wordP)

            val pitchTag = wotd.pitchAccent?.let { "  [$it]" } ?: ""
            val readX = PAD + wordP.measureText(fitted) + 24f
            val readAvail = (INNER_R - readX).coerceAtLeast(80f)
            if (readAvail > 100f && (wotd.kanji != wotd.reading || pitchTag.isNotEmpty())) {
                val readP = cjkSerifPaint(style.secondaryText, 30f)
                canvas.drawText(ellipsize("${wotd.reading}$pitchTag", readP, readAvail), readX, wordY - 4f, readP)
            }

            val meanP = cjkSansPaint(style.primaryText, 31f, bold = false)
            canvas.drawText(ellipsize(wotd.displayMeaning, meanP, maxW), PAD, wordY + 58f, meanP)
        } else {
            canvas.drawText(style.poemJa, PAD, topY + 68f, cjkSerifPaint(style.primaryText, 38f))
            canvas.drawText("循序渐进 · 静心留白", PAD, topY + 124f, cjkSansPaint(style.mutedText, 24f))
        }
    }

    private fun drawVerticalJapanese(
        canvas: Canvas,
        text: String,
        centerX: Float,
        startY: Float,
        step: Float,
        textSize: Float,
        color: Int,
        shadowColor: Int? = null
    ): Float {
        val paint = cjkSerifPaint(color, textSize).apply {
            textAlign = Paint.Align.CENTER
            if (shadowColor != null) setShadowLayer(12f, 0f, 3f, shadowColor)
        }
        var y = startY
        for (ch in text) {
            if (ch == '、' || ch == '。' || ch == '，' || ch == '．') {
                canvas.drawText(ch.toString(), centerX + textSize * 0.42f, y - step * 0.30f, paint)
                y += step * 0.56f
            } else {
                canvas.drawText(ch.toString(), centerX, y, paint)
                y += step
            }
        }
        return y
    }

    private fun drawArtisanHanko(
        canvas: Canvas,
        chars: String,
        cx: Float,
        cy: Float,
        size: Float,
        style: SharePosterPalette,
        onPhoto: Boolean
    ) {
        val safe = chars.trim().ifEmpty { "言叶" }
        val c1 = safe.first().toString()
        val c2 = if (safe.length >= 2) safe[1].toString() else "印"
        val r = size * 0.48f
        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        val innerRect = RectF(rect.left + 4.5f, rect.top + 4.5f, rect.right - 4.5f, rect.bottom - 4.5f)
        val corner = size * 0.12f

        canvas.save()
        canvas.rotate(-1.6f, cx, cy)

        val charColor: Int
        if (!style.isDark || onPhoto) {
            val ivoryPaper = Color.parseColor("#FCF8F0")
            canvas.drawRoundRect(
                rect, corner, corner,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(style.vermilionColor, 0.92f) }
            )
            canvas.drawRoundRect(
                innerRect, corner * 0.72f, corner * 0.72f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 1.3f
                    color = adjustAlpha(ivoryPaper, 0.56f)
                }
            )
            charColor = adjustAlpha(ivoryPaper, 0.96f)
        } else {
            canvas.drawRoundRect(
                rect, corner, corner,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(style.vermilionColor, 0.14f) }
            )
            canvas.drawRoundRect(
                rect, corner, corner,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2.0f
                    color = adjustAlpha(style.vermilionColor, 0.90f)
                }
            )
            canvas.drawRoundRect(
                innerRect, corner * 0.65f, corner * 0.65f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 1.0f
                    color = adjustAlpha(style.vermilionColor, 0.44f)
                }
            )
            charColor = adjustAlpha(style.vermilionColor, 0.96f)
        }

        val charP = cjkSerifPaint(charColor, size * 0.34f, bold = true).apply { textAlign = Paint.Align.CENTER }
        val fm = charP.fontMetrics
        val halfH = (fm.descent - fm.ascent) * 0.5f - fm.descent
        canvas.drawText(c1, cx, cy - size * 0.19f + halfH, charP)
        canvas.drawText(c2, cx, cy + size * 0.19f + halfH, charP)

        if (!style.isDark || onPhoto) {
            val rng = Random(safe.hashCode())
            val speckP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = adjustAlpha(Color.parseColor("#FCF8F0"), 0.28f)
            }
            for (i in 0 until 8) {
                val px = rect.left + 3f + rng.nextFloat() * (rect.width() - 6f)
                val py = rect.top + 3f + rng.nextFloat() * (rect.height() - 6f)
                canvas.drawCircle(px, py, 0.6f + rng.nextFloat() * 0.6f, speckP)
            }
        }

        canvas.restore()
    }

    private fun drawSubtlePaperGrain(canvas: Canvas, style: SharePosterPalette) {
        val rng = Random(20261219)
        val c = if (style.isDark) Color.WHITE else style.primaryText
        val speckP = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 360) {
            speckP.color = adjustAlpha(c, if (style.isDark) 0.012f else 0.014f)
            canvas.drawCircle(rng.nextFloat() * WIDTH, rng.nextFloat() * HEIGHT, 0.7f + rng.nextFloat() * 0.8f, speckP)
        }
    }

    private fun drawHairline(canvas: Canvas, left: Float, right: Float, y: Float, color: Int) {
        canvas.drawLine(
            left, y, right, y,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                strokeWidth = 1.4f
            }
        )
    }

    private fun displayPaint(
        displaySerif: Typeface,
        color: Int,
        textSize: Float,
        letterSpacing: Float = 0f
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        this.typeface = displaySerif
        this.letterSpacing = letterSpacing
    }

    private fun cjkSerifPaint(
        color: Int,
        textSize: Float,
        bold: Boolean = false
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        this.typeface = Typeface.create(Typeface.SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun cjkSansPaint(
        color: Int,
        textSize: Float,
        bold: Boolean = false
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        this.typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        maxLines: Int,
        paint: Paint
    ): Float {
        if (text.isEmpty()) return startY
        var idx = 0
        var line = 0
        var lastY = startY
        while (idx < text.length && line < maxLines) {
            val count = paint.breakText(text, idx, text.length, true, maxWidth, null).coerceAtLeast(1)
            val isLastLine = line == maxLines - 1 && idx + count < text.length
            val chunk = if (isLastLine) {
                ellipsize(text.substring(idx), paint, maxWidth)
            } else {
                text.substring(idx, (idx + count).coerceAtMost(text.length))
            }
            lastY = startY + line * lineHeight
            canvas.drawText(chunk, x, lastY, paint)
            idx += count
            line++
        }
        return lastY
    }

    private fun currentWafuMonth(): String {
        val names = arrayOf("睦月", "如月", "弥生", "卯月", "皐月", "水無月", "文月", "葉月", "長月", "神無月", "霜月", "師走")
        return names[Calendar.getInstance().get(Calendar.MONTH).coerceIn(0, 11)]
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) end--
        return text.substring(0, end) + "…"
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (255 * factor).roundToInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun blendArgb(c1: Int, c2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        return Color.rgb(
            (Color.red(c1) * inv + Color.red(c2) * t).roundToInt().coerceIn(0, 255),
            (Color.green(c1) * inv + Color.green(c2) * t).roundToInt().coerceIn(0, 255),
            (Color.blue(c1) * inv + Color.blue(c2) * t).roundToInt().coerceIn(0, 255)
        )
    }

    fun buildShareText(data: ShareStatsData, template: ShareTemplate): String {
        val wotdLine = data.wordOfTheDay?.let {
            val head = if (it.kanji.isNotBlank() && it.kanji != it.reading) "${it.kanji}（${it.reading}）" else it.reading
            "\n今日拾遗：$head — ${it.displayMeaning}"
        }.orEmpty()
        return when (template) {
            ShareTemplate.DAILY ->
                "【言叶 · 今日一词】今天巩固了 ${data.todayReviews} 词，已连续学习 ${data.streakDays} 天！$wotdLine"
            ShareTemplate.STREAK ->
                "【言叶 · 连续打卡】已在言叶静心学习日语 ${data.streakDays} 天，近 30 日累计巩固 ${data.total30dReviews} 次。$wotdLine"
            ShareTemplate.MILESTONE ->
                "【言叶 · 进阶里程】已掌握 ${data.masteredVocab}/${data.totalVocab} 个 JLPT 离线词汇、${data.masteredKana}/${data.totalKana} 个假名，目标留存 ${(data.targetRetention * 100).roundToInt()}%。"
        }
    }

    fun sharePosterViaSystem(context: Context, bitmap: Bitmap, caption: String) {
        val dir = File(context.cacheDir, "shared_posters").apply { mkdirs() }
        val outFile = File(dir, "kotoba_poster_${System.currentTimeMillis()}.png")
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
        context.startActivity(Intent.createChooser(intent, "分享我的言叶海报"))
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
