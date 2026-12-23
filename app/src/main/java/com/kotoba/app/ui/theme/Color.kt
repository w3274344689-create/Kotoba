package com.kotoba.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Curated Material 3 Expressive × Japanese Traditional Dye (和色 · 袭色目) 6-Theme Spectrum:
 * - 青磁 (DYNAMIC):          青磁 × 水色 (Seiji × Mizuiro — calm celadon teal & mist blue)
 * - 松叶 (WASHI_BAMBOO):     松叶 × 杏茶 (Matsuba × Anzucha — pine needle green & apricot tea)
 * - 蓝铁 (AIZOME_INDIGO):    蓝铁 × 藤紫 (Aitetsu × Fujimurasaki — iron indigo & wisteria)
 * - 藤纳户 (MATCHA_WHITE_TEA):藤纳户 × 薄红梅 (Fujinando × Usubenibai — dusk violet & pale plum)
 * - 苏芳 (SAKURA_WASHI):     苏芳 × 暖柿 (Suoh × Kakishibu — sappanwood rose & warm persimmon)
 * - 利休茶 (MOMIJI_CLAY):    利休茶 × 青白磁 (Rikyucha × Seihakuji — Rikyu tea & porcelain celadon)
 *
 * All 6 original enum names are strictly preserved for 100% SharedPreferences & JSON backup compatibility.
 */
enum class KotobaThemeSeed(
    val displayName: String,
    val shortName: String,
    val previewHex: Long,
    val secondaryPreviewHex: Long,
    val watermarkKanji: String,
    val vibeSubtitle: String,
    val poemJa: String
) {
    DYNAMIC(
        displayName = "青磁 × 水色",
        shortName = "青磁",
        previewHex = 0xFF1E5C58,
        secondaryPreviewHex = 0xFFD6EAE7,
        watermarkKanji = "磁",
        vibeSubtitle = "低饱和青磁绿配薄水色 · 朝霭山湖海报",
        poemJa = "光が移ろい、言葉が息づく。"
    ),
    WASHI_BAMBOO(
        displayName = "松叶 × 杏茶",
        shortName = "松叶",
        previewHex = 0xFF2D6342,
        secondaryPreviewHex = 0xFFDAEBE0,
        watermarkKanji = "松",
        vibeSubtitle = "静谧松叶翠配暖杏茶 · 竹寺晨雾海报",
        poemJa = "青嵐に、ひとひら言葉を添えて。"
    ),
    AIZOME_INDIGO(
        displayName = "蓝铁 × 藤紫",
        shortName = "蓝铁",
        previewHex = 0xFF2C5682,
        secondaryPreviewHex = 0xFFD9E6F4,
        watermarkKanji = "藍",
        vibeSubtitle = "沉稳蓝铁靛配淡藤紫 · 蓝海鸟居海报",
        poemJa = "澄み渡る空へ、響く言の葉。"
    ),
    MATCHA_WHITE_TEA(
        displayName = "藤纳户 × 薄红梅",
        shortName = "藤纳户",
        previewHex = 0xFF654B7E,
        secondaryPreviewHex = 0xFFEAE0F4,
        watermarkKanji = "藤",
        vibeSubtitle = "古韵藤纳户紫配薄红梅 · 藤塔夕映海报",
        poemJa = "藤波ゆれる夕暮れ、静かに記す。"
    ),
    SAKURA_WASHI(
        displayName = "苏芳 × 暖柿",
        shortName = "苏芳",
        previewHex = 0xFF864056,
        secondaryPreviewHex = 0xFFF5DCE3,
        watermarkKanji = "芳",
        vibeSubtitle = "古典苏芳绯配暖柿茶 · 暮山樱枝海报",
        poemJa = "暮桜の下で、一歩ずつ。"
    ),
    MOMIJI_CLAY(
        displayName = "利休茶 × 青白磁",
        shortName = "利休茶",
        previewHex = 0xFF7C581E,
        secondaryPreviewHex = 0xFFF2E4CB,
        watermarkKanji = "茶",
        vibeSubtitle = "温润利休茶配青白磁 · 金阁金继海报",
        poemJa = "茶の香りに、今日を留める。"
    );

    fun staticColorScheme(darkTheme: Boolean): ColorScheme = when (this) {
        DYNAMIC -> if (darkTheme) SeijiMizuiroDarkScheme else SeijiMizuiroLightScheme
        WASHI_BAMBOO -> if (darkTheme) MatsubaAnzuchaDarkScheme else MatsubaAnzuchaLightScheme
        AIZOME_INDIGO -> if (darkTheme) AitetsuFujimurasakiDarkScheme else AitetsuFujimurasakiLightScheme
        MATCHA_WHITE_TEA -> if (darkTheme) FujinandoUsubenibaiDarkScheme else FujinandoUsubenibaiLightScheme
        SAKURA_WASHI -> if (darkTheme) SuohKakishibuDarkScheme else SuohKakishibuLightScheme
        MOMIJI_CLAY -> if (darkTheme) RikyuchaSeihakujiDarkScheme else RikyuchaSeihakujiLightScheme
    }

    companion object {
        val SpectrumOrder: List<KotobaThemeSeed> = listOf(
            DYNAMIC,
            WASHI_BAMBOO,
            AIZOME_INDIGO,
            MATCHA_WHITE_TEA,
            SAKURA_WASHI,
            MOMIJI_CLAY
        )
    }
}

// Common calm semantic error tokens (Enji / 朱红)
private val WashiErrorLight = Color(0xFFB33A3A)
private val WashiOnErrorLight = Color(0xFFFFFFFF)
private val WashiErrorContainerLight = Color(0xFFF9DEDC)
private val WashiOnErrorContainerLight = Color(0xFF410E0B)

private val WashiErrorDark = Color(0xFFF2B8B5)
private val WashiOnErrorDark = Color(0xFF601410)
private val WashiErrorContainerDark = Color(0xFF6B2323)
private val WashiOnErrorContainerDark = Color(0xFFF9DEDC)

// =================================================================================================
// 1. 青磁 × 水色 (DYNAMIC)
// =================================================================================================
val SeijiMizuiroLightScheme = lightColorScheme(
    primary = Color(0xFF1E5C58),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EAE7),
    onPrimaryContainer = Color(0xFF0D3532),
    secondary = Color(0xFF46615E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCEE2DF),
    onSecondaryContainer = Color(0xFF123633),
    tertiary = Color(0xFF3A6078),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD9E9F4),
    onTertiaryContainer = Color(0xFF142F40),
    background = Color(0xFFF4F7F6),
    onBackground = Color(0xFF181D1C),
    surface = Color(0xFFF4F7F6),
    onSurface = Color(0xFF181D1C),
    surfaceVariant = Color(0xFFDCE7E6),
    onSurfaceVariant = Color(0xFF505C5A),
    outline = Color(0xFF6F7B79),
    outlineVariant = Color(0xFFBFCBC9),
    error = WashiErrorLight,
    onError = WashiOnErrorLight,
    errorContainer = WashiErrorContainerLight,
    onErrorContainer = WashiOnErrorContainerLight,
    surfaceContainerLowest = Color(0xFFFCFEFD),
    surfaceContainerLow = Color(0xFFEDF3F2),
    surfaceContainer = Color(0xFFE7EFEF),
    surfaceContainerHigh = Color(0xFFDCE7E6),
    surfaceContainerHighest = Color(0xFFD1DDDC)
)

val SeijiMizuiroDarkScheme = darkColorScheme(
    primary = Color(0xFF8CCAC4),
    onPrimary = Color(0xFF063734),
    primaryContainer = Color(0xFF1B4E4A),
    onPrimaryContainer = Color(0xFFD6EAE7),
    secondary = Color(0xFFB0C9C6),
    onSecondary = Color(0xFF1D3532),
    secondaryContainer = Color(0xFF314946),
    onSecondaryContainer = Color(0xFFCEE2DF),
    tertiary = Color(0xFFA7CBE1),
    onTertiary = Color(0xFF123449),
    tertiaryContainer = Color(0xFF284A60),
    onTertiaryContainer = Color(0xFFD9E9F4),
    background = Color(0xFF101514),
    onBackground = Color(0xFFE0E6E4),
    surface = Color(0xFF101514),
    onSurface = Color(0xFFE0E6E4),
    surfaceVariant = Color(0xFF3F4947),
    onSurfaceVariant = Color(0xFFBCC7C5),
    outline = Color(0xFF86918F),
    outlineVariant = Color(0xFF3F4947),
    error = WashiErrorDark,
    onError = WashiOnErrorDark,
    errorContainer = WashiErrorContainerDark,
    onErrorContainer = WashiOnErrorContainerDark,
    surfaceContainerLowest = Color(0xFF0B0F0E),
    surfaceContainerLow = Color(0xFF171D1C),
    surfaceContainer = Color(0xFF1C2322),
    surfaceContainerHigh = Color(0xFF262D2C),
    surfaceContainerHighest = Color(0xFF313938)
)

// Backwards-compatible aliases
val DynamicFallbackLightScheme = SeijiMizuiroLightScheme
val DynamicFallbackDarkScheme = SeijiMizuiroDarkScheme

// =================================================================================================
// 2. 松叶 × 杏茶 (WASHI_BAMBOO)
// =================================================================================================
val MatsubaAnzuchaLightScheme = lightColorScheme(
    primary = Color(0xFF2D6342),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDAEBE0),
    onPrimaryContainer = Color(0xFF11331E),
    secondary = Color(0xFF4B6051),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD2E4D7),
    onSecondaryContainer = Color(0xFF173623),
    tertiary = Color(0xFF855E2A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF5E6CE),
    onTertiaryContainer = Color(0xFF38240A),
    background = Color(0xFFF5F7F4),
    onBackground = Color(0xFF191D19),
    surface = Color(0xFFF5F7F4),
    onSurface = Color(0xFF191D19),
    surfaceVariant = Color(0xFFDFE7DE),
    onSurfaceVariant = Color(0xFF525C53),
    outline = Color(0xFF717B72),
    outlineVariant = Color(0xFFC2CCC2),
    error = WashiErrorLight,
    onError = WashiOnErrorLight,
    errorContainer = WashiErrorContainerLight,
    onErrorContainer = WashiOnErrorContainerLight,
    surfaceContainerLowest = Color(0xFFFDFDFB),
    surfaceContainerLow = Color(0xFFEFF3EE),
    surfaceContainer = Color(0xFFE9EFE8),
    surfaceContainerHigh = Color(0xFFDFE7DE),
    surfaceContainerHighest = Color(0xFFD4DDD3)
)

val MatsubaAnzuchaDarkScheme = darkColorScheme(
    primary = Color(0xFF97CDA8),
    onPrimary = Color(0xFF0A371C),
    primaryContainer = Color(0xFF214E33),
    onPrimaryContainer = Color(0xFFDAEBE0),
    secondary = Color(0xFFB5C9B9),
    onSecondary = Color(0xFF213427),
    secondaryContainer = Color(0xFF354A3B),
    onSecondaryContainer = Color(0xFFD2E4D7),
    tertiary = Color(0xFFE4C391),
    onTertiary = Color(0xFF422A0A),
    tertiaryContainer = Color(0xFF5B3F1B),
    onTertiaryContainer = Color(0xFFF5E6CE),
    background = Color(0xFF111511),
    onBackground = Color(0xFFE1E6E0),
    surface = Color(0xFF111511),
    onSurface = Color(0xFFE1E6E0),
    surfaceVariant = Color(0xFF404841),
    onSurfaceVariant = Color(0xFFBEC8BE),
    outline = Color(0xFF889288),
    outlineVariant = Color(0xFF404841),
    error = WashiErrorDark,
    onError = WashiOnErrorDark,
    errorContainer = WashiErrorContainerDark,
    onErrorContainer = WashiOnErrorContainerDark,
    surfaceContainerLowest = Color(0xFF0C100C),
    surfaceContainerLow = Color(0xFF181D18),
    surfaceContainer = Color(0xFF1D231D),
    surfaceContainerHigh = Color(0xFF272E27),
    surfaceContainerHighest = Color(0xFF323932)
)

val SeiranBambooLightScheme = MatsubaAnzuchaLightScheme
val SeiranBambooDarkScheme = MatsubaAnzuchaDarkScheme
val SageMaterialYouLightScheme = MatsubaAnzuchaLightScheme
val SageMaterialYouDarkScheme = MatsubaAnzuchaDarkScheme

// =================================================================================================
// 3. 蓝铁 × 藤紫 (AIZOME_INDIGO)
// =================================================================================================
val AitetsuFujimurasakiLightScheme = lightColorScheme(
    primary = Color(0xFF2C5682),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E6F4),
    onPrimaryContainer = Color(0xFF122A44),
    secondary = Color(0xFF4D5E72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1DFEE),
    onSecondaryContainer = Color(0xFF183049),
    tertiary = Color(0xFF6C5278),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFECE0F2),
    onTertiaryContainer = Color(0xFF2D1B36),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF181C21),
    surface = Color(0xFFF4F6FA),
    onSurface = Color(0xFF181C21),
    surfaceVariant = Color(0xFFDCE3EE),
    onSurfaceVariant = Color(0xFF505864),
    outline = Color(0xFF6F7783),
    outlineVariant = Color(0xFFBFC7D3),
    error = WashiErrorLight,
    onError = WashiOnErrorLight,
    errorContainer = WashiErrorContainerLight,
    onErrorContainer = WashiOnErrorContainerLight,
    surfaceContainerLowest = Color(0xFFFCFDFE),
    surfaceContainerLow = Color(0xFFEDF1F7),
    surfaceContainer = Color(0xFFE7ECF4),
    surfaceContainerHigh = Color(0xFFDCE3EE),
    surfaceContainerHighest = Color(0xFFD2DAE7)
)

val AitetsuFujimurasakiDarkScheme = darkColorScheme(
    primary = Color(0xFFA0C2E6),
    onPrimary = Color(0xFF0E2F50),
    primaryContainer = Color(0xFF204266),
    onPrimaryContainer = Color(0xFFD9E6F4),
    secondary = Color(0xFFB6C6D9),
    onSecondary = Color(0xFF223142),
    secondaryContainer = Color(0xFF364759),
    onSecondaryContainer = Color(0xFFD1DFEE),
    tertiary = Color(0xFFD6BEE1),
    onTertiary = Color(0xFF3A2544),
    tertiaryContainer = Color(0xFF513A5B),
    onTertiaryContainer = Color(0xFFECE0F2),
    background = Color(0xFF101318),
    onBackground = Color(0xFFE1E4EA),
    surface = Color(0xFF101318),
    onSurface = Color(0xFFE1E4EA),
    surfaceVariant = Color(0xFF414750),
    onSurfaceVariant = Color(0xFFC0C6D0),
    outline = Color(0xFF89909A),
    outlineVariant = Color(0xFF414750),
    error = WashiErrorDark,
    onError = WashiOnErrorDark,
    errorContainer = WashiErrorContainerDark,
    onErrorContainer = WashiOnErrorContainerDark,
    surfaceContainerLowest = Color(0xFF0B0E12),
    surfaceContainerLow = Color(0xFF171C21),
    surfaceContainer = Color(0xFF1C2128),
    surfaceContainerHigh = Color(0xFF262B33),
    surfaceContainerHighest = Color(0xFF31363E)
)

val RuriIndigoLightScheme = AitetsuFujimurasakiLightScheme
val RuriIndigoDarkScheme = AitetsuFujimurasakiDarkScheme

// =================================================================================================
// 4. 藤纳户 × 薄红梅 (MATCHA_WHITE_TEA)
// =================================================================================================
val FujinandoUsubenibaiLightScheme = lightColorScheme(
    primary = Color(0xFF654B7E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEAE0F4),
    onPrimaryContainer = Color(0xFF2B193D),
    secondary = Color(0xFF5F546A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2D6EE),
    onSecondaryContainer = Color(0xFF301E42),
    tertiary = Color(0xFF8F4E5A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF7E1E4),
    onTertiaryContainer = Color(0xFF3F1820),
    background = Color(0xFFF8F5FA),
    onBackground = Color(0xFF1D1920),
    surface = Color(0xFFF8F5FA),
    onSurface = Color(0xFF1D1920),
    surfaceVariant = Color(0xFFE4DDEC),
    onSurfaceVariant = Color(0xFF5A5260),
    outline = Color(0xFF79717F),
    outlineVariant = Color(0xFFC9C0D0),
    error = WashiErrorLight,
    onError = WashiOnErrorLight,
    errorContainer = WashiErrorContainerLight,
    onErrorContainer = WashiOnErrorContainerLight,
    surfaceContainerLowest = Color(0xFFFEFCFF),
    surfaceContainerLow = Color(0xFFF3EFF6),
    surfaceContainer = Color(0xFFEEE9F3),
    surfaceContainerHigh = Color(0xFFE4DDEC),
    surfaceContainerHighest = Color(0xFFDAD2E4)
)

val FujinandoUsubenibaiDarkScheme = darkColorScheme(
    primary = Color(0xFFCDB6E4),
    onPrimary = Color(0xFF36204B),
    primaryContainer = Color(0xFF4B3561),
    onPrimaryContainer = Color(0xFFEAE0F4),
    secondary = Color(0xFFC8BCD4),
    onSecondary = Color(0xFF31273B),
    secondaryContainer = Color(0xFF473D52),
    onSecondaryContainer = Color(0xFFE2D6EE),
    tertiary = Color(0xFFEBBCBF),
    onTertiary = Color(0xFF4C1F27),
    tertiaryContainer = Color(0xFF67343E),
    onTertiaryContainer = Color(0xFFF7E1E4),
    background = Color(0xFF141117),
    onBackground = Color(0xFFE6E0EA),
    surface = Color(0xFF141117),
    onSurface = Color(0xFFE6E0EA),
    surfaceVariant = Color(0xFF47414D),
    onSurfaceVariant = Color(0xFFC8C0CE),
    outline = Color(0xFF918898),
    outlineVariant = Color(0xFF47414D),
    error = WashiErrorDark,
    onError = WashiOnErrorDark,
    errorContainer = WashiErrorContainerDark,
    onErrorContainer = WashiOnErrorContainerDark,
    surfaceContainerLowest = Color(0xFF0E0C11),
    surfaceContainerLow = Color(0xFF1C1820),
    surfaceContainer = Color(0xFF211C25),
    surfaceContainerHigh = Color(0xFF2B2630),
    surfaceContainerHighest = Color(0xFF36313B)
)

val FujikureWisteriaLightScheme = FujinandoUsubenibaiLightScheme
val FujikureWisteriaDarkScheme = FujinandoUsubenibaiDarkScheme

// =================================================================================================
// 5. 苏芳 × 暖柿 (SAKURA_WASHI)
// =================================================================================================
val SuohKakishibuLightScheme = lightColorScheme(
    primary = Color(0xFF864056),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF5DCE3),
    onPrimaryContainer = Color(0xFF3B1421),
    secondary = Color(0xFF6F535C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEED2DA),
    onSecondaryContainer = Color(0xFF401926),
    tertiary = Color(0xFF8A5636),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF6E2D5),
    onTertiaryContainer = Color(0xFF3C1F0E),
    background = Color(0xFFFAF5F6),
    onBackground = Color(0xFF20191B),
    surface = Color(0xFFFAF5F6),
    onSurface = Color(0xFF20191B),
    surfaceVariant = Color(0xFFE8DCE0),
    onSurfaceVariant = Color(0xFF5F5054),
    outline = Color(0xFF7E6F73),
    outlineVariant = Color(0xFFCFC0C4),
    error = WashiErrorLight,
    onError = WashiOnErrorLight,
    errorContainer = WashiErrorContainerLight,
    onErrorContainer = WashiOnErrorContainerLight,
    surfaceContainerLowest = Color(0xFFFFFDFD),
    surfaceContainerLow = Color(0xFFF5EEEF),
    surfaceContainer = Color(0xFFF1E8EA),
    surfaceContainerHigh = Color(0xFFE8DCE0),
    surfaceContainerHighest = Color(0xFFDFD1D5)
)

val SuohKakishibuDarkScheme = darkColorScheme(
    primary = Color(0xFFE6ADC0),
    onPrimary = Color(0xFF4C192A),
    primaryContainer = Color(0xFF662A3E),
    onPrimaryContainer = Color(0xFFF5DCE3),
    secondary = Color(0xFFD8BDC5),
    onSecondary = Color(0xFF3D272F),
    secondaryContainer = Color(0xFF543C44),
    onSecondaryContainer = Color(0xFFEED2DA),
    tertiary = Color(0xFFE8BEA3),
    onTertiary = Color(0xFF4A2812),
    tertiaryContainer = Color(0xFF643D23),
    onTertiaryContainer = Color(0xFFF6E2D5),
    background = Color(0xFF161113),
    onBackground = Color(0xFFEBE0E3),
    surface = Color(0xFF161113),
    onSurface = Color(0xFFEBE0E3),
    surfaceVariant = Color(0xFF4C4144),
    onSurfaceVariant = Color(0xFFCEBFC3),
    outline = Color(0xFF97888C),
    outlineVariant = Color(0xFF4C4144),
    error = WashiErrorDark,
    onError = WashiOnErrorDark,
    errorContainer = WashiErrorContainerDark,
    onErrorContainer = WashiOnErrorContainerDark,
    surfaceContainerLowest = Color(0xFF100C0D),
    surfaceContainerLow = Color(0xFF1F181B),
    surfaceContainer = Color(0xFF241D20),
    surfaceContainerHigh = Color(0xFF2F272A),
    surfaceContainerHighest = Color(0xFF3A3235)
)

val HanagasumiSakuraLightScheme = SuohKakishibuLightScheme
val HanagasumiSakuraDarkScheme = SuohKakishibuDarkScheme

// =================================================================================================
// 6. 利休茶 × 青白磁 (MOMIJI_CLAY)
// =================================================================================================
val RikyuchaSeihakujiLightScheme = lightColorScheme(
    primary = Color(0xFF7C581E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF2E4CB),
    onPrimaryContainer = Color(0xFF352306),
    secondary = Color(0xFF685B44),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEBDBC0),
    onSecondaryContainer = Color(0xFF3B280A),
    tertiary = Color(0xFF3A6460),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD8EAE7),
    onTertiaryContainer = Color(0xFF13312E),
    background = Color(0xFFFAF7F0),
    onBackground = Color(0xFF1F1C16),
    surface = Color(0xFFFAF7F0),
    onSurface = Color(0xFF1F1C16),
    surfaceVariant = Color(0xFFE6DFD2),
    onSurfaceVariant = Color(0xFF5D5549),
    outline = Color(0xFF7C7468),
    outlineVariant = Color(0xFFCEC6B8),
    error = WashiErrorLight,
    onError = WashiOnErrorLight,
    errorContainer = WashiErrorContainerLight,
    onErrorContainer = WashiOnErrorContainerLight,
    surfaceContainerLowest = Color(0xFFFFFDF9),
    surfaceContainerLow = Color(0xFFF4F0E7),
    surfaceContainer = Color(0xFFEFEAE0),
    surfaceContainerHigh = Color(0xFFE6DFD2),
    surfaceContainerHighest = Color(0xFFDDD5C6)
)

val RikyuchaSeihakujiDarkScheme = darkColorScheme(
    primary = Color(0xFFE0BE82),
    onPrimary = Color(0xFF422C07),
    primaryContainer = Color(0xFF5B3F14),
    onPrimaryContainer = Color(0xFFF2E4CB),
    secondary = Color(0xFFD2C3A8),
    onSecondary = Color(0xFF372D19),
    secondaryContainer = Color(0xFF4E422C),
    onSecondaryContainer = Color(0xFFEBDBC0),
    tertiary = Color(0xFFA2CEC9),
    onTertiary = Color(0xFF0F3632),
    tertiaryContainer = Color(0xFF254D49),
    onTertiaryContainer = Color(0xFFD8EAE7),
    background = Color(0xFF15120D),
    onBackground = Color(0xFFE9E2D7),
    surface = Color(0xFF15120D),
    onSurface = Color(0xFFE9E2D7),
    surfaceVariant = Color(0xFF4B453B),
    onSurfaceVariant = Color(0xFFCCC4B7),
    outline = Color(0xFF958E82),
    outlineVariant = Color(0xFF4B453B),
    error = WashiErrorDark,
    onError = WashiOnErrorDark,
    errorContainer = WashiErrorContainerDark,
    onErrorContainer = WashiOnErrorContainerDark,
    surfaceContainerLowest = Color(0xFF0F0D09),
    surfaceContainerLow = Color(0xFF1E1A14),
    surfaceContainer = Color(0xFF231F18),
    surfaceContainerHigh = Color(0xFF2E2921),
    surfaceContainerHighest = Color(0xFF39342B)
)

val IchoGoldLightScheme = RikyuchaSeihakujiLightScheme
val IchoGoldDarkScheme = RikyuchaSeihakujiDarkScheme
