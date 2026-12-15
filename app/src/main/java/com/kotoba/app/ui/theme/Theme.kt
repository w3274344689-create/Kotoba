package com.kotoba.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Zero-jank KotobaTheme:
 * Provides the exact target ColorScheme, Typography, and KotobaAtmosphere in ONE clean frame
 * (removing 34 simultaneous root animateColorAsState ticks that previously caused 35 full-app
 * recompositions during theme changes). Visual theme transitions are handled smoothly on the GPU
 * via [ThemeTransitionCurtain] at locked 120Hz.
 */
@Composable
fun KotobaTheme(
    seed: KotobaThemeSeed = KotobaThemeSeed.WASHI_BAMBOO,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = remember(seed, darkTheme, context) {
        when {
            seed == KotobaThemeSeed.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            seed == KotobaThemeSeed.SAKURA_WASHI -> if (darkTheme) SakuraDarkScheme else SakuraLightScheme
            seed == KotobaThemeSeed.AIZOME_INDIGO -> if (darkTheme) IndigoDarkScheme else IndigoLightScheme
            seed == KotobaThemeSeed.MOMIJI_CLAY -> if (darkTheme) MomijiDarkScheme else MomijiLightScheme
            else -> if (darkTheme) WashiBambooDarkScheme else WashiBambooLightScheme
        }
    }

    val atmosphere = remember(seed, darkTheme, colorScheme) {
        buildAtmosphere(seed = seed, isDark = darkTheme, scheme = colorScheme)
    }
    val typography = remember(atmosphere.titleFontFamily, atmosphere.titleLetterSpacingSp) {
        kotobaTypography(
            titleFamily = atmosphere.titleFontFamily,
            titleLetterSpacingSp = atmosphere.titleLetterSpacingSp
        )
    }

    CompositionLocalProvider(LocalKotobaAtmosphere provides atmosphere) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
