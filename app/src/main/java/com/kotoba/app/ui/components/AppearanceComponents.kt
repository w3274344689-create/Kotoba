package com.kotoba.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kotoba.app.data.prefs.DarkModeOption
import com.kotoba.app.ui.theme.KotobaThemeSeed
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.m3ExpressivePress
import com.kotoba.app.ui.theme.m3HorizontalSegmentedShape
import com.kotoba.app.ui.theme.performLightTickHaptic
import com.kotoba.app.ui.theme.resolveKotobaColorScheme
import kotlinx.coroutines.launch

/**
 * Pixel Android 16 Native 4-Quadrant Swatch Disk:
 * - Static seeds: Top semicircle = primary, bottom-left = primaryContainer, bottom-right = tertiaryContainer.
 * - Dynamic Monet ([isDynamic] = true): Renders a delicate spectral halo ring so users immediately
 *   recognize it dynamically tracks the phone's wallpaper hue even if the wallpaper happens to be green!
 * - Selected label text follows [topPrimary] (never conflicts with the outer App theme during Share preview!).
 */
@Composable
fun PixelThemeSwatchDisk(
    label: String,
    topPrimary: Color,
    bottomLeftTone: Color,
    bottomRightTone: Color,
    checkBg: Color,
    selected: Boolean,
    isDynamic: Boolean = false,
    diskSize: Dp = 46.dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(diskSize)
                .m3ExpressivePress(interactionSource, pressedScale = 0.90f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ringStroke = 2.2.dp.toPx()
                val ringInset = ringStroke / 2f
                val diskInset = if (selected || isDynamic) 4.5.dp.toPx() else 2.5.dp.toPx()
                val diskDiameter = (size.minDimension - diskInset * 2f).coerceAtLeast(1f)
                val diskTopLeft = Offset(
                    (size.width - diskDiameter) / 2f,
                    (size.height - diskDiameter) / 2f
                )
                val diskSizePx = Size(diskDiameter, diskDiameter)

                if (isDynamic) {
                    val spectrum = listOf(
                        Color(0xFF4BA39C),
                        Color(0xFF5D7CC9),
                        Color(0xFF9F6EC4),
                        Color(0xFFE0839E),
                        Color(0xFFE6BE67),
                        Color(0xFF4BA39C)
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(colors = spectrum),
                        radius = size.minDimension / 2f - ringInset,
                        style = Stroke(width = if (selected) ringStroke else 1.5.dp.toPx())
                    )
                } else if (selected) {
                    drawCircle(
                        color = topPrimary,
                        radius = size.minDimension / 2f - ringInset,
                        style = Stroke(width = ringStroke)
                    )
                }
                drawArc(
                    color = topPrimary,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = diskTopLeft,
                    size = diskSizePx
                )
                drawArc(
                    color = bottomLeftTone,
                    startAngle = 90f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = diskTopLeft,
                    size = diskSizePx
                )
                drawArc(
                    color = bottomRightTone,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = diskTopLeft,
                    size = diskSizePx
                )
            }

            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = checkBg,
                    contentColor = topPrimary,
                    modifier = Modifier.size(19.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "已选中",
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) topPrimary else scheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Equal-width 6-Theme Spectrum Row (随光 → 青岚 → 蓝染 → 藤暮 → 暮樱 → 金继).
 */
@Composable
fun PixelThemeSwatchRow(
    selectedSeed: KotobaThemeSeed,
    previewDark: Boolean,
    diskSize: Dp = 46.dp,
    onSelectSeed: (KotobaThemeSeed) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val atmosphere = LocalKotobaAtmosphere.current
    val checkBg = atmosphere.elevatedIconSurface(scheme)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        KotobaThemeSeed.SpectrumOrder.forEach { seed ->
            val selected = selectedSeed == seed
            val previewScheme = remember(seed, previewDark, context) {
                resolveKotobaColorScheme(context = context, seed = seed, darkTheme = previewDark)
            }
            PixelThemeSwatchDisk(
                label = seed.shortName,
                topPrimary = previewScheme.primary,
                bottomLeftTone = previewScheme.primaryContainer,
                bottomRightTone = previewScheme.tertiaryContainer,
                checkBg = checkBg,
                selected = selected,
                isDynamic = false,
                diskSize = diskSize,
                modifier = Modifier.weight(1f),
                onClick = {
                    if (!selected) {
                        view.performLightTickHaptic()
                        onSelectSeed(seed)
                    }
                }
            )
        }
    }
}

/**
 * Compact 32dp visual swatch button (expanded 44dp touch target) for TodayScreen top bar.
 */
@Composable
fun MiniThemeSwatchButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = scheme.surfaceContainer,
            modifier = Modifier
                .size(32.dp)
                .m3ExpressivePress(interactionSource, pressedScale = 0.90f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val d = size.minDimension
                    val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                    val sz = Size(d, d)
                    drawArc(scheme.primary, 180f, 180f, true, tl, sz)
                    drawArc(scheme.primaryContainer, 90f, 90f, true, tl, sz)
                    drawArc(scheme.tertiaryContainer, 0f, 90f, true, tl, sz)
                }
            }
        }
    }
}

/**
 * Compact 1-tap Live Appearance BottomSheet with light translucent scrim so live re-theming shows behind it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceQuickSheet(
    currentSeed: KotobaThemeSeed,
    currentDarkMode: DarkModeOption,
    onSelectSeed: (KotobaThemeSeed) -> Unit,
    onSelectDarkMode: (DarkModeOption) -> Unit,
    onOpenSharePoster: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val atmosphere = LocalKotobaAtmosphere.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetScope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = scheme.surfaceContainerLow,
        scrimColor = Color.Black.copy(alpha = 0.22f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "和色主题 · 袭色目",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer
                ) {
                    Text(
                        text = currentSeed.shortName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val opts = DarkModeOption.entries
                opts.forEachIndexed { idx, opt ->
                    val selected = currentDarkMode == opt
                    Surface(
                        onClick = {
                            view.performLightTickHaptic()
                            onSelectDarkMode(opt)
                        },
                        shape = m3HorizontalSegmentedShape(idx, opts.size, outerCorner = 20.dp, innerCorner = 6.dp),
                        color = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                        contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            PixelThemeSwatchRow(
                selectedSeed = currentSeed,
                previewDark = atmosphere.isDark,
                onSelectSeed = onSelectSeed
            )

            Surface(
                onClick = {
                    if (onOpenSharePoster != null) {
                        view.performLightTickHaptic()
                        sheetScope.launch { sheetState.hide() }.invokeOnCompletion {
                            onDismiss()
                            onOpenSharePoster()
                        }
                    }
                },
                enabled = onOpenSharePoster != null,
                shape = RoundedCornerShape(16.dp),
                color = atmosphere.cardSurface(scheme),
                contentColor = scheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = currentSeed.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentSeed.vibeSubtitle + if (onOpenSharePoster != null) "  · 点此预览海报 ›" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            scheme.primary,
                            scheme.primaryContainer,
                            scheme.secondaryContainer,
                            scheme.tertiaryContainer
                        ).forEach { swatchColor ->
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                            )
                        }
                    }
                }
            }
        }
    }
}
