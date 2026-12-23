package com.kotoba.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kotoba.app.domain.goshuin.GoshuinSeal
import com.kotoba.app.ui.components.GoshuinStampBadge
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.PixelThemeSwatchRow
import com.kotoba.app.ui.share.SharePosterRenderer
import com.kotoba.app.ui.share.ShareStatsData
import com.kotoba.app.ui.share.ShareTemplate
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.KotobaThemeSeed
import com.kotoba.app.ui.theme.m3ExpressivePress
import com.kotoba.app.ui.theme.m3HorizontalSegmentedShape
import com.kotoba.app.ui.theme.performConfirmHaptic
import com.kotoba.app.ui.theme.performLightTickHaptic
import com.kotoba.app.ui.theme.rememberM3HorizontalMorphingShape
import com.kotoba.app.ui.theme.resolveKotobaColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

@Composable
fun ShareScreen(
    stats: ShareStatsData,
    unlockedSeals: List<GoshuinSeal> = emptyList(),
    selectedSealId: String = "kotoba_origin",
    onSelectSeal: (String) -> Unit = {},
    initialTemplate: ShareTemplate = ShareTemplate.DAILY,
    initialSeed: KotobaThemeSeed = KotobaThemeSeed.DYNAMIC,
    initialDark: Boolean = false,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val templates = ShareTemplate.entries
    val pagerState = rememberPagerState(
        initialPage = templates.indexOf(initialTemplate).coerceAtLeast(0),
        pageCount = { templates.size }
    )
    val selectedTemplate = templates[pagerState.currentPage]
    var selectedSeed by remember(initialSeed) { mutableStateOf(initialSeed) }
    var posterDark by remember(initialDark) { mutableStateOf(initialDark) }
    var includeWordOfDay by remember { mutableStateOf(true) }
    var hideNumbers by remember { mutableStateOf(false) }
    var showSealTray by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    val localSnackbar = remember { SnackbarHostState() }

    // Harmonize ShareScreen chrome with the currently previewed poster theme (zero green-vs-gold clash!)
    val previewScheme = remember(selectedSeed, posterDark, context) {
        resolveKotobaColorScheme(context = context, seed = selectedSeed, darkTheme = posterDark)
    }
    val chromeBg by animateColorAsState(previewScheme.surfaceContainerLow, tween(220), label = "shareChromeBg")
    val chromePrimary by animateColorAsState(previewScheme.primary, tween(220), label = "sharePrimary")
    val chromeOnPrimary by animateColorAsState(previewScheme.onPrimary, tween(220), label = "shareOnPrimary")
    val chromePrimCont by animateColorAsState(previewScheme.primaryContainer, tween(220), label = "sharePrimCont")
    val chromeOnPrimCont by animateColorAsState(previewScheme.onPrimaryContainer, tween(220), label = "shareOnPrimCont")
    val chromeSecCont by animateColorAsState(previewScheme.secondaryContainer, tween(220), label = "shareSecCont")
    val chromeOnSecCont by animateColorAsState(previewScheme.onSecondaryContainer, tween(220), label = "shareOnSecCont")
    val chromeSurfaceHigh by animateColorAsState(previewScheme.surfaceContainerHigh, tween(220), label = "shareSurfHigh")
    val chromeOnSurface by animateColorAsState(previewScheme.onSurface, tween(220), label = "shareOnSurf")
    val chromeOnSurfaceVar by animateColorAsState(previewScheme.onSurfaceVariant, tween(220), label = "shareOnSurfVar")

    val activePalette = remember(selectedSeed, posterDark, context) {
        SharePosterRenderer.resolvePosterPalette(context = context, seed = selectedSeed, isDark = posterDark)
    }
    val previewBitmaps = remember { mutableStateMapOf<ShareTemplate, Bitmap>() }
    DisposableEffect(Unit) {
        onDispose {
            previewBitmaps.clear()
        }
    }

    fun showToast(msg: String) {
        onShowMessage(msg)
        scope.launch {
            localSnackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    LaunchedEffect(stats, selectedSeed, posterDark, includeWordOfDay, hideNumbers) {
        val order = listOf(selectedTemplate) + templates.filter { it != selectedTemplate }
        for (tpl in order) {
            val bmp = withContext(Dispatchers.Default) {
                SharePosterRenderer.renderPosterBitmap(
                    context = context,
                    data = stats,
                    template = tpl,
                    seed = selectedSeed,
                    isDark = posterDark,
                    showWordOfDay = includeWordOfDay,
                    hideNumbers = hideNumbers
                )
            }
            previewBitmaps[tpl] = bmp
        }
    }

    suspend fun getOrRenderExportBitmap(): Bitmap {
        previewBitmaps[selectedTemplate]?.let { return it }
        return withContext(Dispatchers.Default) {
            SharePosterRenderer.renderPosterBitmap(
                context = context,
                data = stats,
                template = selectedTemplate,
                seed = selectedSeed,
                isDark = posterDark,
                showWordOfDay = includeWordOfDay,
                hideNumbers = hideNumbers
            )
        }
    }

    val legacySaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val bmp = getOrRenderExportBitmap()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                        } ?: error("无法写入图片")
                    }
                    true
                }.getOrDefault(false)
                showToast(if (ok) "学习海报已保存！" else "保存失败，请重试")
            }
        }
    }

    // Apply local ColorScheme so nested shared swatch disks also match the live preview polarity & tokens!
    MaterialTheme(
        colorScheme = previewScheme,
        typography = MaterialTheme.typography
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = chromeBg,
            contentColor = chromeOnSurface
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. Clean Top Bar with Template Pill Switcher & Non-Truncating Copy Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = chromeOnSurface, modifier = Modifier.size(22.dp))
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            templates.forEachIndexed { idx, tpl ->
                                val active = pagerState.currentPage == idx
                                Surface(
                                    onClick = {
                                        view.performLightTickHaptic()
                                        scope.launch {
                                            pagerState.animateScrollToPage(idx, animationSpec = KotobaMotion.pagerSnapSpring())
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (active) chromePrimCont else Color.Transparent,
                                    contentColor = if (active) chromeOnPrimCont else chromeOnSurfaceVar
                                ) {
                                    Text(
                                        text = tpl.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                val text = SharePosterRenderer.buildShareText(stats, selectedTemplate)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("言叶海报文案", text))
                                showToast("已复制文字战报到剪贴板")
                            },
                            shape = RoundedCornerShape(50),
                            color = chromeSurfaceHigh,
                            contentColor = chromeOnSurfaceVar,
                            modifier = Modifier.height(32.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(KotobaIcons.Copy, contentDescription = "复制文案", modifier = Modifier.size(13.dp))
                                Text("文案", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    // 2. Crisp 9:16 Gallery Print Carousel (8dp print edge matches exported PNG closely!)
                    val pagerFling = PagerDefaults.flingBehavior(
                        state = pagerState,
                        pagerSnapDistance = PagerSnapDistance.atMost(1),
                        snapPositionalThreshold = 0.28f,
                        snapAnimationSpec = KotobaMotion.pagerSnapSpring()
                    )
                    HorizontalPager(
                        state = pagerState,
                        flingBehavior = pagerFling,
                        contentPadding = PaddingValues(horizontal = 52.dp),
                        pageSpacing = 14.dp,
                        beyondViewportPageCount = 1,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { page ->
                        val tpl = templates[page]
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                        val scale = lerp(0.91f, 1f, 1f - pageOffset.coerceIn(0f, 1f))
                        val alpha = lerp(0.62f, 1f, 1f - pageOffset.coerceIn(0f, 1f))

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(activePalette.bgTop),
                                border = BorderStroke(
                                    0.6.dp,
                                    if (posterDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
                                ),
                                modifier = Modifier
                                    .fillMaxHeight(0.98f)
                                    .aspectRatio(9f / 16f)
                                    .shadow(if (posterDark) 24.dp else 16.dp, RoundedCornerShape(12.dp))
                            ) {
                                Crossfade(
                                    targetState = previewBitmaps[tpl],
                                    animationSpec = tween(170),
                                    label = "posterCrossfade_$page"
                                ) { bmp ->
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = tpl.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Synchronized Controls: Caption + 6-Theme Spectrum Row + Distinct Toggles
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "${selectedSeed.displayName}  ·  ${activePalette.artTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = chromeOnSurfaceVar,
                            maxLines = 1
                        )

                        PixelThemeSwatchRow(
                            selectedSeed = selectedSeed,
                            previewDark = posterDark,
                            diskSize = 38.dp,
                            onSelectSeed = { selectedSeed = it }
                        )

                        // Clear affordance pills: [浅纸 | 墨夜] switch + 今日一词 + 纯享 + 御印 ⌄
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Clear 2-part Light/Dark paper toggle
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Surface(
                                    onClick = {
                                        if (posterDark) {
                                            view.performLightTickHaptic()
                                            posterDark = false
                                        }
                                    },
                                    shape = m3HorizontalSegmentedShape(0, 2, outerCorner = 15.dp, innerCorner = 4.dp),
                                    color = if (!posterDark) chromePrimCont else chromeSurfaceHigh,
                                    contentColor = if (!posterDark) chromeOnPrimCont else chromeOnSurfaceVar,
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
                                        Text("浅纸", style = MaterialTheme.typography.labelSmall, fontWeight = if (!posterDark) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                                    }
                                }
                                Surface(
                                    onClick = {
                                        if (!posterDark) {
                                            view.performLightTickHaptic()
                                            posterDark = true
                                        }
                                    },
                                    shape = m3HorizontalSegmentedShape(1, 2, outerCorner = 15.dp, innerCorner = 4.dp),
                                    color = if (posterDark) chromePrimCont else chromeSurfaceHigh,
                                    contentColor = if (posterDark) chromeOnPrimCont else chromeOnSurfaceVar,
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
                                        Text("墨夜", style = MaterialTheme.typography.labelSmall, fontWeight = if (posterDark) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                                    }
                                }
                            }

                            if (stats.wordOfTheDay != null) {
                                Surface(
                                    onClick = {
                                        view.performLightTickHaptic()
                                        includeWordOfDay = !includeWordOfDay
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (includeWordOfDay) chromeSecCont else chromeSurfaceHigh,
                                    contentColor = if (includeWordOfDay) chromeOnSecCont else chromeOnSurfaceVar,
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (includeWordOfDay) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(12.dp))
                                        }
                                        Text("一词", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                                    }
                                }
                            }

                            Surface(
                                onClick = {
                                    view.performLightTickHaptic()
                                    hideNumbers = !hideNumbers
                                },
                                shape = RoundedCornerShape(50),
                                color = if (hideNumbers) chromeSecCont else chromeSurfaceHigh,
                                contentColor = if (hideNumbers) chromeOnSecCont else chromeOnSurfaceVar,
                                modifier = Modifier.height(30.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (hideNumbers) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(12.dp))
                                    }
                                    Text("纯享", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                                }
                            }

                            if (unlockedSeals.isNotEmpty()) {
                                val currentSeal = unlockedSeals.firstOrNull { it.id == selectedSealId } ?: unlockedSeals.first()
                                Surface(
                                    onClick = {
                                        view.performLightTickHaptic()
                                        if (unlockedSeals.size > 1) {
                                            showSealTray = !showSealTray
                                        } else {
                                            showToast("在「洞察」解锁更多御印即可更换落款")
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (showSealTray) chromePrimCont else chromeSurfaceHigh,
                                    contentColor = if (showSealTray) chromeOnPrimCont else chromeOnSurfaceVar,
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 7.dp, end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        GoshuinStampBadge(seal = currentSeal, size = 16.dp)
                                        Text(currentSeal.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                                        if (unlockedSeals.size > 1) {
                                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = showSealTray && unlockedSeals.size > 1) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(unlockedSeals, key = { it.id }) { seal ->
                                    val picked = seal.id == selectedSealId
                                    Surface(
                                        onClick = {
                                            view.performLightTickHaptic()
                                            onSelectSeal(seal.id)
                                            showSealTray = false
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = if (picked) chromePrimCont else chromeSurfaceHigh,
                                        contentColor = if (picked) chromeOnPrimCont else chromeOnSurface,
                                        border = if (picked) BorderStroke(1.dp, chromePrimary) else null
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            GoshuinStampBadge(seal = seal, size = 18.dp)
                                            Text(
                                                text = seal.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Harmonized Morphing Connected Save & Share Buttons
                    val saveInteraction = remember { MutableInteractionSource() }
                    val shareInteraction = remember { MutableInteractionSource() }
                    val saveShape = rememberM3HorizontalMorphingShape(0, 2, saveInteraction, outerCorner = 24.dp, innerCorner = 6.dp)
                    val shareShape = rememberM3HorizontalMorphingShape(1, 2, shareInteraction, outerCorner = 24.dp, innerCorner = 6.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Surface(
                            enabled = !isBusy,
                            onClick = {
                                view.performLightTickHaptic()
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    isBusy = true
                                    scope.launch {
                                        val bmp = getOrRenderExportBitmap()
                                        val saved = withContext(Dispatchers.IO) {
                                            SharePosterRenderer.savePosterToGalleryQPlus(context, bmp)
                                        }
                                        isBusy = false
                                        if (saved) view.performConfirmHaptic()
                                        showToast(if (saved) "高清海报已保存至相册（Pictures/Kotoba）" else "保存失败，请重试")
                                    }
                                } else {
                                    val name = "Kotoba_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png"
                                    legacySaveLauncher.launch(name)
                                }
                            },
                            interactionSource = saveInteraction,
                            shape = saveShape,
                            color = chromeSecCont,
                            contentColor = chromeOnSecCont,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .m3ExpressivePress(saveInteraction, pressedScale = 0.97f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(KotobaIcons.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("保存相册", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }

                        Surface(
                            enabled = !isBusy,
                            onClick = {
                                view.performLightTickHaptic()
                                isBusy = true
                                scope.launch {
                                    val bmp = getOrRenderExportBitmap()
                                    val caption = SharePosterRenderer.buildShareText(stats, selectedTemplate)
                                    val ok = runCatching {
                                        withContext(Dispatchers.IO) {
                                            SharePosterRenderer.sharePosterViaSystem(context, bmp, caption)
                                        }
                                        true
                                    }.getOrDefault(false)
                                    isBusy = false
                                    if (!ok) showToast("调起系统分享失败，请先保存相册再发送")
                                }
                            },
                            interactionSource = shareInteraction,
                            shape = shareShape,
                            color = chromePrimary,
                            contentColor = chromeOnPrimary,
                            modifier = Modifier
                                .weight(1.18f)
                                .height(48.dp)
                                .m3ExpressivePress(shareInteraction, pressedScale = 0.97f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(KotobaIcons.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("分享学习海报", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                SnackbarHost(
                    hostState = localSnackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 66.dp)
                )
            }
        }
    }
}
