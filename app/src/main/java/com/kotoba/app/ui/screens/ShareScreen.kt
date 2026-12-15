package com.kotoba.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.share.SharePosterRenderer
import com.kotoba.app.ui.share.SharePosterStyle
import com.kotoba.app.ui.share.ShareStatsData
import com.kotoba.app.ui.share.ShareTemplate
import com.kotoba.app.ui.theme.KotobaAtmosphericBackdrop
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareScreen(
    stats: ShareStatsData,
    initialTemplate: ShareTemplate = ShareTemplate.DAILY,
    initialStyle: SharePosterStyle = SharePosterStyle.WASHI,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var selectedTemplate by remember(initialTemplate) { mutableStateOf(initialTemplate) }
    var selectedStyle by remember(initialStyle) { mutableStateOf(initialStyle) }
    var includeWordOfDay by remember { mutableStateOf(true) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    val localSnackbar = remember { SnackbarHostState() }

    fun showToast(msg: String) {
        onShowMessage(msg)
        scope.launch {
            localSnackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    // Render pixel-exact 1080x1440 poster off the main thread whenever user toggles template/style
    LaunchedEffect(stats, selectedTemplate, selectedStyle, includeWordOfDay) {
        val bmp = withContext(Dispatchers.Default) {
            SharePosterRenderer.renderPosterBitmap(
                context = context,
                data = stats,
                template = selectedTemplate,
                style = selectedStyle,
                showWordOfDay = includeWordOfDay
            )
        }
        previewBitmap = bmp
    }

    // SAF fallback for Android 6-9 when saving PNG
    val legacySaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bmp = previewBitmap ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                        } ?: error("无法写入图片")
                        true
                    }.getOrDefault(false)
                }
                showToast(if (ok) "海报已保存！" else "保存失败，请重试")
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        KotobaAtmosphericBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭")
                    }
                    Text(
                        text = "分享学习战报",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val text = SharePosterRenderer.buildShareText(stats, selectedTemplate)
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("言叶战报", text))
                        showToast("已复制文字战报到剪贴板")
                    }
                ) {
                    Icon(KotobaIcons.Copy, contentDescription = "复制文字战报")
                }
            }

            // Scrollable Studio Content (Poster Preview + Customization Controls)
            val nativeFling = rememberNativeAndroidFlingBehavior()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState(), flingBehavior = nativeFling),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Template Selector (今日战报 / 连续打卡 / 进阶里程)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ShareTemplate.entries.forEachIndexed { idx, tpl ->
                        SegmentedButton(
                            selected = selectedTemplate == tpl,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedTemplate = tpl
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, ShareTemplate.entries.size)
                        ) {
                            Text(tpl.label, maxLines = 1, softWrap = false)
                        }
                    }
                }

                // Live 3:4 Framed Poster Preview (100% pixel-identical to exported image)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(3f / 4f)
                        .shadow(16.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(
                        targetState = previewBitmap,
                        animationSpec = tween(200),
                        label = "posterPreviewCrossfade"
                    ) { bmp ->
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "学习战报预览",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // 4 Poster Style Swatches
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SharePosterStyle.entries, key = { it.name }) { style ->
                        FilterChip(
                            selected = selectedStyle == style,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedStyle = style
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(style.bgTop))
                                        .border(1.5.dp, Color(style.accentColor), CircleShape)
                                )
                            },
                            label = { Text(style.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                // Optional Word-of-the-Day Toggle (for Daily & Streak templates)
                if (selectedTemplate != ShareTemplate.MILESTONE && stats.wordOfTheDay != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("海报附带「今日拾遗」一词", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${stats.wordOfTheDay.kanji.ifBlank { stats.wordOfTheDay.reading }} · ${stats.wordOfTheDay.displayMeaning}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Switch(
                                checked = includeWordOfDay,
                                onCheckedChange = { includeWordOfDay = it }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
            }

            // Bottom Share & Save Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    enabled = !isBusy && previewBitmap != null,
                    onClick = {
                        val bmp = previewBitmap ?: return@FilledTonalButton
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            isBusy = true
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) {
                                    SharePosterRenderer.savePosterToGalleryQPlus(context, bmp)
                                }
                                isBusy = false
                                showToast(if (saved) "高清海报已保存至相册（Pictures/Kotoba）" else "保存失败，请重试")
                            }
                        } else {
                            val name = "Kotoba_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png"
                            legacySaveLauncher.launch(name)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(KotobaIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("保存相册", maxLines = 1)
                }

                Button(
                    enabled = !isBusy && previewBitmap != null,
                    onClick = {
                        val bmp = previewBitmap ?: return@Button
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isBusy = true
                        scope.launch {
                            val caption = SharePosterRenderer.buildShareText(stats, selectedTemplate)
                            val ok = withContext(Dispatchers.IO) {
                                runCatching {
                                    SharePosterRenderer.sharePosterViaSystem(context, bmp, caption)
                                    true
                                }.getOrDefault(false)
                            }
                            isBusy = false
                            if (!ok) showToast("拉起系统分享失败，请先保存相册再发送")
                        }
                    },
                    modifier = Modifier
                        .weight(1.35f)
                        .height(50.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(KotobaIcons.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("分享海报给好友", maxLines = 1)
                }
            }
        }
        SnackbarHost(
            hostState = localSnackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 68.dp)
        )
        }
    }
}
