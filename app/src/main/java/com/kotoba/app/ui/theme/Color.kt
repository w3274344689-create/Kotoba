package com.kotoba.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class KotobaThemeSeed(
    val displayName: String,
    val shortName: String,
    val previewHex: Long
) {
    WASHI_BAMBOO("和纸墨竹（默认）", "墨竹", 0xFF1F5446),
    SAKURA_WASHI("绯樱和纸", "绯樱", 0xFF8F3853),
    AIZOME_INDIGO("江户蓝染", "蓝染", 0xFF2D4886),
    MOMIJI_CLAY("金秋红叶", "红叶", 0xFF944126),
    DYNAMIC("系统壁纸取色", "莫奈", 0xFF4A6B5D)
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
    background = Color(0xFFF7F5EE),
    onBackground = Color(0xFF1C1C18),
    surface = Color(0xFFF7F5EE),
    onSurface = Color(0xFF1C1C18),
    surfaceVariant = Color(0xFFE7E4DA),
    onSurfaceVariant = Color(0xFF4C4D46),
    outline = Color(0xFF7B7C73),
    outlineVariant = Color(0xFFD6D2C7),
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerLow = Color(0xFFF2EFE7),
    surfaceContainer = Color(0xFFECE8DE),
    surfaceContainerHigh = Color(0xFFE5E1D6),
    surfaceContainerHighest = Color(0xFFDFDACE)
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
    primary = Color(0xFF8F3853),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF8DCE3),
    onPrimaryContainer = Color(0xFF3A0A1B),
    secondary = Color(0xFF6F565E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF0E3E6),
    onSecondaryContainer = Color(0xFF2A181E),
    tertiary = Color(0xFF7B5736),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF7E2CE),
    onTertiaryContainer = Color(0xFF2E1A07),
    background = Color(0xFFFAF6F4),
    onBackground = Color(0xFF201A1B),
    surface = Color(0xFFFAF6F4),
    onSurface = Color(0xFF201A1B),
    surfaceVariant = Color(0xFFEDE2E4),
    onSurfaceVariant = Color(0xFF534548),
    outlineVariant = Color(0xFFD9C9CC),
    surfaceContainerLowest = Color(0xFFFFFBFB),
    surfaceContainerLow = Color(0xFFF5EEEC),
    surfaceContainer = Color(0xFFEFE7E5),
    surfaceContainerHigh = Color(0xFFE8DFDD),
    surfaceContainerHighest = Color(0xFFE1D8D6)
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
    primary = Color(0xFF2D4886),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE4FA),
    onPrimaryContainer = Color(0xFF0D1E46),
    secondary = Color(0xFF545D73),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE4E7F2),
    onSecondaryContainer = Color(0xFF181F30),
    tertiary = Color(0xFF8C533D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF7E1D8),
    onTertiaryContainer = Color(0xFF35160A),
    background = Color(0xFFF6F6F9),
    onBackground = Color(0xFF191B20),
    surface = Color(0xFFF6F6F9),
    onSurface = Color(0xFF191B20),
    surfaceVariant = Color(0xFFE3E4EC),
    onSurfaceVariant = Color(0xFF464852),
    outlineVariant = Color(0xFFCCCEDB),
    surfaceContainerLowest = Color(0xFFFCFCFF),
    surfaceContainerLow = Color(0xFFF0F1F6),
    surfaceContainer = Color(0xFFE9EBF2),
    surfaceContainerHigh = Color(0xFFE2E5EE),
    surfaceContainerHighest = Color(0xFFDBDEE8)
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
    primary = Color(0xFF944126),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFADFD5),
    onPrimaryContainer = Color(0xFF381004),
    secondary = Color(0xFF72584E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF0E4DF),
    onSecondaryContainer = Color(0xFF2B1A13),
    tertiary = Color(0xFF566444),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE3ECDA),
    onTertiaryContainer = Color(0xFF19220F),
    background = Color(0xFFFAF6F2),
    onBackground = Color(0xFF211A17),
    surface = Color(0xFFFAF6F2),
    onSurface = Color(0xFF211A17),
    surfaceVariant = Color(0xFFEEE3DD),
    onSurfaceVariant = Color(0xFF53453F),
    outlineVariant = Color(0xFFD9CAC3),
    surfaceContainerLowest = Color(0xFFFFFBF8),
    surfaceContainerLow = Color(0xFFF4EDE8),
    surfaceContainer = Color(0xFFEDE5DF),
    surfaceContainerHigh = Color(0xFFE6DDD6),
    surfaceContainerHighest = Color(0xFFDFD5CE)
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
