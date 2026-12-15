package com.kotoba.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class KotobaThemeSeed(
    val displayName: String,
    val shortName: String,
    val previewHex: Long,
    val secondaryPreviewHex: Long,
    val watermarkKanji: String,
    val vibeSubtitle: String
) {
    WASHI_BAMBOO("和纸墨竹（默认）", "墨竹", 0xFF143E33, 0xFF2B6856, "竹", "宣纸衬线 · 禅意竹影"),
    SAKURA_WASHI("绯樱和纸", "绯樱", 0xFFBC4768, 0xFFE98FA9, "桜", "粉雾浮雕 · 春日落樱"),
    AIZOME_INDIGO("江户蓝染", "蓝染", 0xFF132856, 0xFF284A96, "藍", "锐角线框 · 青海波印"),
    MOMIJI_CLAY("金秋红叶", "红叶", 0xFF341309, 0xFF943618, "楓", "黑金漆器 · 岚山秋枫"),
    DYNAMIC("系统壁纸取色", "莫奈", 0xFF3B6E8C, 0xFF7B63A8, "彩", "流体极光 · 现代莫奈")
}

/**
 * Curated Washi Bamboo (和纸墨竹):
 * Warm Japanese washi-paper surface (#F7F5EE) paired with deep Kyoto bamboo-emerald primary (#1F5446)
 * and warm vermilion-terracotta tertiary (#A64B35). Zero clinical hospital-cyan harshness.
 */
val WashiBambooLightScheme = lightColorScheme(
    primary = Color(0xFF1F5446),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5EBE1),
    onPrimaryContainer = Color(0xFF0A2A22),
    secondary = Color(0xFF53635B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6E9E0),
    onSecondaryContainer = Color(0xFF1B2721),
    tertiary = Color(0xFFA64B35),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF6DFD8),
    onTertiaryContainer = Color(0xFF3E140B),
    background = Color(0xFFF4F0E4),
    onBackground = Color(0xFF1C1C18),
    surface = Color(0xFFF4F0E4),
    onSurface = Color(0xFF1C1C18),
    surfaceVariant = Color(0xFFE5E1D4),
    onSurfaceVariant = Color(0xFF4C4D46),
    outline = Color(0xFF7B7C73),
    outlineVariant = Color(0xFFD2CEC0),
    surfaceContainerLowest = Color(0xFFFFFDF7),
    surfaceContainerLow = Color(0xFFEEEADF),
    surfaceContainer = Color(0xFFE8E3D6),
    surfaceContainerHigh = Color(0xFFE1DCCD),
    surfaceContainerHighest = Color(0xFFDAD4C4)
)

val WashiBambooDarkScheme = darkColorScheme(
    primary = Color(0xFF8ECDB7),
    onPrimary = Color(0xFF043429),
    primaryContainer = Color(0xFF174337),
    onPrimaryContainer = Color(0xFFD5EBE1),
    secondary = Color(0xFFB5C7BD),
    onSecondary = Color(0xFF21312A),
    secondaryContainer = Color(0xFF2A3630),
    onSecondaryContainer = Color(0xFFDDE7E1),
    tertiary = Color(0xFFF1B3A2),
    onTertiary = Color(0xFF531D11),
    tertiaryContainer = Color(0xFF6B2B1D),
    onTertiaryContainer = Color(0xFFF6DFD8),
    background = Color(0xFF121411),
    onBackground = Color(0xFFE6E4DC),
    surface = Color(0xFF121411),
    onSurface = Color(0xFFE6E4DC),
    surfaceVariant = Color(0xFF42453E),
    onSurfaceVariant = Color(0xFFC2C4BA),
    outline = Color(0xFF8B8E85),
    outlineVariant = Color(0xFF343731),
    surfaceContainerLowest = Color(0xFF0D0E0C),
    surfaceContainerLow = Color(0xFF1A1C18),
    surfaceContainer = Color(0xFF1F221D),
    surfaceContainerHigh = Color(0xFF292C27),
    surfaceContainerHighest = Color(0xFF343731)
)

/**
 * Curated Sakura Washi (绯樱和纸): Soft warm ivory paper + muted antique rose plum.
 */
val SakuraLightScheme = lightColorScheme(
    primary = Color(0xFFA23E5C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCE5),
    onPrimaryContainer = Color(0xFF3E0A1D),
    secondary = Color(0xFF7A5561),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFCE2E9),
    onSecondaryContainer = Color(0xFF2E151E),
    tertiary = Color(0xFF8C5A3C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE4D1),
    onTertiaryContainer = Color(0xFF321A0B),
    background = Color(0xFFFDF1F4),
    onBackground = Color(0xFF23181B),
    surface = Color(0xFFFDF1F4),
    onSurface = Color(0xFF23181B),
    surfaceVariant = Color(0xFFF3DFE4),
    onSurfaceVariant = Color(0xFF5A444A),
    outlineVariant = Color(0xFFE4C6CE),
    surfaceContainerLowest = Color(0xFFFFFAFB),
    surfaceContainerLow = Color(0xFFFAE9EE),
    surfaceContainer = Color(0xFFF5E1E7),
    surfaceContainerHigh = Color(0xFFEFD8DF),
    surfaceContainerHighest = Color(0xFFE9CFD7)
)

val SakuraDarkScheme = darkColorScheme(
    primary = Color(0xFFF5B2C5),
    onPrimary = Color(0xFF57122A),
    primaryContainer = Color(0xFF73253E),
    onPrimaryContainer = Color(0xFFF8DCE3),
    secondary = Color(0xFFDDC0C8),
    onSecondary = Color(0xFF3F2930),
    secondaryContainer = Color(0xFF4E363E),
    onSecondaryContainer = Color(0xFFF0E3E6),
    tertiary = Color(0xFFEAC09A),
    onTertiary = Color(0xFF472A0F),
    tertiaryContainer = Color(0xFF5F3E20),
    onTertiaryContainer = Color(0xFFF7E2CE),
    background = Color(0xFF171213),
    onBackground = Color(0xFFECE0E2),
    surface = Color(0xFF171213),
    onSurface = Color(0xFFECE0E2),
    surfaceVariant = Color(0xFF4F4245),
    onSurfaceVariant = Color(0xFFD2C2C5),
    outlineVariant = Color(0xFF3E3336),
    surfaceContainerLowest = Color(0xFF110D0E),
    surfaceContainerLow = Color(0xFF1F191A),
    surfaceContainer = Color(0xFF251E20),
    surfaceContainerHigh = Color(0xFF2F2729),
    surfaceContainerHighest = Color(0xFF3A3133)
)

/**
 * Curated Aizome Indigo (江户蓝染): Crisp natural cotton paper + deep traditional Japanese indigo.
 */
val IndigoLightScheme = lightColorScheme(
    primary = Color(0xFF233E7A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E2FF),
    onPrimaryContainer = Color(0xFF0A1C46),
    secondary = Color(0xFF4A5875),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDEE5F5),
    onSecondaryContainer = Color(0xFF141E33),
    tertiary = Color(0xFF8C533D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF8E0D5),
    onTertiaryContainer = Color(0xFF35160A),
    background = Color(0xFFEDF1F8),
    onBackground = Color(0xFF151923),
    surface = Color(0xFFEDF1F8),
    onSurface = Color(0xFF151923),
    surfaceVariant = Color(0xFFDCE2F0),
    onSurfaceVariant = Color(0xFF424A5C),
    outlineVariant = Color(0xFFBAC4DB),
    surfaceContainerLowest = Color(0xFFFAFBFD),
    surfaceContainerLow = Color(0xFFE5EBF5),
    surfaceContainer = Color(0xFFDEE5F1),
    surfaceContainerHigh = Color(0xFFD6DEEC),
    surfaceContainerHighest = Color(0xFFCFD8E8)
)

val IndigoDarkScheme = darkColorScheme(
    primary = Color(0xFFB3C7FA),
    onPrimary = Color(0xFF0F265C),
    primaryContainer = Color(0xFF203970),
    onPrimaryContainer = Color(0xFFDCE4FA),
    secondary = Color(0xFFC0C7DC),
    onSecondary = Color(0xFF273044),
    secondaryContainer = Color(0xFF364056),
    onSecondaryContainer = Color(0xFFE4E7F2),
    tertiary = Color(0xFFEDBAA6),
    onTertiary = Color(0xFF4E2313),
    tertiaryContainer = Color(0xFF673522),
    onTertiaryContainer = Color(0xFFF7E1D8),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E4EC),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E4EC),
    surfaceVariant = Color(0xFF434652),
    onSurfaceVariant = Color(0xFFC4C6D2),
    outlineVariant = Color(0xFF323540),
    surfaceContainerLowest = Color(0xFF0C0E12),
    surfaceContainerLow = Color(0xFF191B22),
    surfaceContainer = Color(0xFF1E2129),
    surfaceContainerHigh = Color(0xFF282B35),
    surfaceContainerHighest = Color(0xFF333742)
)

/**
 * Curated Momiji Clay (金秋红叶): Warm autumn stone paper + kiln-fired terracotta maple.
 */
val MomijiLightScheme = lightColorScheme(
    primary = Color(0xFFA23E20),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCD0),
    onPrimaryContainer = Color(0xFF3D0E02),
    secondary = Color(0xFF7B5644),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF7E2D5),
    onSecondaryContainer = Color(0xFF2F180D),
    tertiary = Color(0xFF5A6B3F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE3EED4),
    onTertiaryContainer = Color(0xFF19240B),
    background = Color(0xFFF9EEE4),
    onBackground = Color(0xFF241812),
    surface = Color(0xFFF9EEE4),
    onSurface = Color(0xFF241812),
    surfaceVariant = Color(0xFFF0DFD2),
    onSurfaceVariant = Color(0xFF5A463B),
    outlineVariant = Color(0xFFDFC4B2),
    surfaceContainerLowest = Color(0xFFFFFAF5),
    surfaceContainerLow = Color(0xFFF5E6DA),
    surfaceContainer = Color(0xFFEFDDD0),
    surfaceContainerHigh = Color(0xFFE8D4C5),
    surfaceContainerHighest = Color(0xFFE1CBB9)
)

val MomijiDarkScheme = darkColorScheme(
    primary = Color(0xFFF4B6A1),
    onPrimary = Color(0xFF561B07),
    primaryContainer = Color(0xFF742E16),
    onPrimaryContainer = Color(0xFFFADFD5),
    secondary = Color(0xFFE0C1B6),
    onSecondary = Color(0xFF402A22),
    secondaryContainer = Color(0xFF523930),
    onSecondaryContainer = Color(0xFFF0E4DF),
    tertiary = Color(0xFFC2D0B1),
    onTertiary = Color(0xFF29351C),
    tertiaryContainer = Color(0xFF3C4B2D),
    onTertiaryContainer = Color(0xFFE3ECDA),
    background = Color(0xFF171210),
    onBackground = Color(0xFFEDE1DC),
    surface = Color(0xFF171210),
    onSurface = Color(0xFFEDE1DC),
    surfaceVariant = Color(0xFF4F423D),
    onSurfaceVariant = Color(0xFFD3C3BC),
    outlineVariant = Color(0xFF3D322E),
    surfaceContainerLowest = Color(0xFF110D0C),
    surfaceContainerLow = Color(0xFF1F1917),
    surfaceContainer = Color(0xFF251F1C),
    surfaceContainerHigh = Color(0xFF2F2825),
    surfaceContainerHighest = Color(0xFF3A322E)
)
