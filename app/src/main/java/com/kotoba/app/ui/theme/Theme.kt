package com.kotoba.app.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
fun KotobaTheme(
    seed: KotobaThemeSeed = KotobaThemeSeed.WASHI_BAMBOO,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val targetScheme = when {
        seed == KotobaThemeSeed.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        seed == KotobaThemeSeed.SAKURA_WASHI -> if (darkTheme) SakuraDarkScheme else SakuraLightScheme
        seed == KotobaThemeSeed.AIZOME_INDIGO -> if (darkTheme) IndigoDarkScheme else IndigoLightScheme
        seed == KotobaThemeSeed.MOMIJI_CLAY -> if (darkTheme) MomijiDarkScheme else MomijiLightScheme
        else -> if (darkTheme) WashiBambooDarkScheme else WashiBambooLightScheme
    }

    // Smooth 360ms Material You color morphing when cycling palettes
    val animatedScheme = targetScheme.animateColors()

    MaterialTheme(
        colorScheme = animatedScheme,
        typography = KotobaTypography,
        content = content
    )
}

@Composable
private fun Color.animated(): Color = animateColorAsState(
    targetValue = this,
    animationSpec = tween(durationMillis = 240, easing = KotobaMotion.StandardEasing),
    label = "themeColor"
).value

@Composable
private fun ColorScheme.animateColors(): ColorScheme = copy(
    primary = primary.animated(),
    onPrimary = onPrimary.animated(),
    primaryContainer = primaryContainer.animated(),
    onPrimaryContainer = onPrimaryContainer.animated(),
    secondary = secondary.animated(),
    onSecondary = onSecondary.animated(),
    secondaryContainer = secondaryContainer.animated(),
    onSecondaryContainer = onSecondaryContainer.animated(),
    tertiary = tertiary.animated(),
    onTertiary = onTertiary.animated(),
    tertiaryContainer = tertiaryContainer.animated(),
    onTertiaryContainer = onTertiaryContainer.animated(),
    background = background.animated(),
    onBackground = onBackground.animated(),
    surface = surface.animated(),
    onSurface = onSurface.animated(),
    surfaceVariant = surfaceVariant.animated(),
    onSurfaceVariant = onSurfaceVariant.animated(),
    surfaceContainerLowest = surfaceContainerLowest.animated(),
    surfaceContainerLow = surfaceContainerLow.animated(),
    surfaceContainer = surfaceContainer.animated(),
    surfaceContainerHigh = surfaceContainerHigh.animated(),
    surfaceContainerHighest = surfaceContainerHighest.animated()
)
