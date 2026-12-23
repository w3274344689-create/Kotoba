package com.kotoba.app.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Resolves the exact curated Japanese Traditional Dye (和色) Material 3 Expressive [ColorScheme]
 * for any of the 6 [KotobaThemeSeed] palettes (zero wallpaper drift so colors always match spec).
 */
fun resolveKotobaColorScheme(
    context: Context,
    seed: KotobaThemeSeed,
    darkTheme: Boolean
): ColorScheme = seed.staticColorScheme(darkTheme = darkTheme)

@Composable
fun KotobaTheme(
    seed: KotobaThemeSeed = KotobaThemeSeed.DYNAMIC,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = remember(seed, darkTheme, context) {
        resolveKotobaColorScheme(context = context, seed = seed, darkTheme = darkTheme)
    }

    val atmosphere = remember(seed, darkTheme, colorScheme) {
        buildAtmosphere(seed = seed, isDark = darkTheme, scheme = colorScheme)
    }
    val typography = remember {
        kotobaTypography(
            titleFamily = atmosphere.titleFontFamily,
            titleLetterSpacingSp = atmosphere.titleLetterSpacingSp
        )
    }

    CompositionLocalProvider(LocalKotobaAtmosphere provides atmosphere) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onBackground,
                content = content
            )
        }
    }
}
