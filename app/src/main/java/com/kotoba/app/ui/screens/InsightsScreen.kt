package com.kotoba.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.prefs.DarkModeOption
import com.kotoba.app.data.prefs.StudyGoal
import com.kotoba.app.data.prefs.UserSettings
import com.kotoba.app.data.progress.FsrsCardEntity
import com.kotoba.app.data.progress.ReviewLogEntity
import com.kotoba.app.domain.audio.AudioPackId
import com.kotoba.app.domain.audio.OfflineAudioStorage
import com.kotoba.app.domain.audio.OfflineStorageStats
import com.kotoba.app.domain.audio.PackDownloadProgress
import com.kotoba.app.domain.audio.TtsStatus
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.theme.KotobaThemeSeed
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.ThemeHeroArtwork
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import java.util.Calendar
import kotlin.math.roundToInt

private val InsightsCardShape = RoundedCornerShape(24.dp)
private val HeatmapCellShape = RoundedCornerShape(6.dp)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    allStates: List<FsrsCardEntity>,
    recentLogs: List<ReviewLogEntity>,
    jlptStages: List<JlptStageProgress>,
    totalKanaCount: Int,
    totalCards: Int,
    bookmarkCount: Int,
    weakVocabCount: Int,
    ttsStatus: TtsStatus,
    ttsEngineLabel: String,
    cachedAudioCount: Int,
    storageStats: OfflineStorageStats,
    downloadProgress: PackDownloadProgress?,
    settings: UserSettings,
    onUpdateStudyGoal: (StudyGoal) -> Unit,
    onUpdateDailyNewLimit: (Int) -> Unit,
    onUpdateRetention: (Double) -> Unit,
    onUpdateThemeSeed: (KotobaThemeSeed) -> Unit,
    onUpdateDarkMode: (DarkModeOption) -> Unit,
    onUpdateAutoSpeak: (Boolean) -> Unit,
    onUpdateSlowSpeech: (Boolean) -> Unit,
    onUpdatePreferOnlineAudio: (Boolean) -> Unit,
    onDownloadAudioPack: (AudioPackId) -> Unit,
    onCancelAudioDownload: () -> Unit,
    onDeleteAudioPack: (AudioPackId) -> Unit,
    onOpenTtsSettings: () -> Unit,
    onRetryTts: () -> Unit,
    onClearAudioCache: () -> Unit,
    onTestSpeak: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onStartBookmarkSession: () -> Unit,
    onStartWeakWordsSession: () -> Unit,
    onOpenShareStreak: () -> Unit
) {
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current

    val (stableCount, consolidatingCount, weakCount) = remember(allStates) {
        var stable = 0
        var consolidating = 0
        var weak = 0
        for (st in allStates) {
            when {
                st.stability >= 21.0 -> stable++
                st.stability >= 2.0 -> consolidating++
                st.stability > 0.0 -> weak++
            }
        }
        Triple(stable, consolidating, weak)
    }

    // 30-day heatmap buckets & streak calculation from SQLite review_logs
    val (dailyBuckets, streakDays, total30dReviews) = remember(recentLogs) {
        computeHeatmapStats(recentLogs, days = 30)
    }

    val totalDenominator = totalCards.coerceAtLeast(1).toFloat()
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val cardShape = atmosphere.cardShape
    val cardBorder = atmosphere.cardBorder(scheme)
    val cardSurface = atmosphere.cardSurface(scheme)
    val cardElevation = CardDefaults.cardElevation(defaultElevation = atmosphere.cardElevation)

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        InsightsScrollAwareHeader(
            listState = listState,
            onShareClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenShareStreak()
            }
        )

        val nativeFling = rememberNativeAndroidFlingBehavior()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            flingBehavior = nativeFling,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 30-Day Study Heatmap & Streak Hero Card (Bespoke Theme Artwork!)
            item(key = "heatmap", contentType = "heatmap") {
                val heroBrush = remember(atmosphere.heroStart, atmosphere.heroEnd) {
                    Brush.linearGradient(listOf(atmosphere.heroStart, atmosphere.heroEnd))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(atmosphere.heroShape)
                        .background(heroBrush)
                ) {
                    ThemeHeroArtwork(
                        inkColor = Color.White,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    KotobaIcons.Flame,
                                    contentDescription = null,
                                    tint = atmosphere.heroAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "连续学习 $streakDays 天",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "近 30 天共提取 $total30dReviews 次 · 生词本 $bookmarkCount 词",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.84f)
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenShareStreak()
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.18f),
                                    contentColor = Color.White
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(KotobaIcons.Share, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "晒打卡",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (bookmarkCount > 0) {
                                    Surface(
                                        onClick = onStartBookmarkSession,
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "练生词",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 3 rows x 10 columns = 30-day activity heatmap
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            dailyBuckets.chunked(10).forEach { rowCounts ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    rowCounts.forEach { count ->
                                        val alpha = when {
                                            count == 0 -> 0.16f
                                            count < 8 -> 0.42f
                                            count < 20 -> 0.70f
                                            else -> 0.96f
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1.45f)
                                                .clip(HeatmapCellShape)
                                                .background(atmosphere.heroAccent.copy(alpha = alpha))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Study Goal & Daily Queue Plan
            item(key = "study_plan", contentType = "card") {
                val retentionPct = (settings.targetRetention * 100).roundToInt()
                Card(
                    shape = cardShape,
                    border = cardBorder,
                    elevation = cardElevation,
                    colors = CardDefaults.cardColors(
                        containerColor = cardSurface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("备考目标与每日队列", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "首页「开始主动回忆复习」将优先推送该阶段词库（已会 50 音可直接选 N5–N1）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudyGoal.entries.forEach { goal ->
                                FilterChip(
                                    selected = settings.studyGoal == goal,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateStudyGoal(goal)
                                    },
                                    label = { Text(goal.shortLabel, maxLines = 1, softWrap = false) }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("每轮队列容量（新词+复习）", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${settings.dailyNewLimit} 词",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = settings.dailyNewLimit.toFloat(),
                            onValueChange = { onUpdateDailyNewLimit(it.roundToInt()) },
                            valueRange = 5f..40f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("FSRS-5 目标记忆留存率", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "$retentionPct%",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = settings.targetRetention.toFloat(),
                            onValueChange = { onUpdateRetention(it.toDouble()) },
                            valueRange = 0.82f..0.96f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("82% 轻松", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("90% 推荐均衡", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("96% 冲刺", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 3. JLPT N5-N1 Mastery & FSRS Stability Breakdown
            item(key = "mastery", contentType = "card") {
                Card(
                    shape = cardShape,
                    border = cardBorder,
                    elevation = cardElevation,
                    colors = CardDefaults.cardColors(
                        containerColor = cardSurface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("JLPT 分级掌握进度", style = MaterialTheme.typography.titleMedium)
                        jlptStages.forEach { st ->
                            val frac = if (st.total > 0) st.mastered.toFloat() / st.total else 0f
                            StabilityBarRow(
                                label = "JLPT N${st.level} · ${st.title}",
                                valueLabel = "${st.mastered} / ${st.total}",
                                fraction = frac
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("FSRS 记忆稳定性分布", style = MaterialTheme.typography.titleMedium)
                            if (weakVocabCount > 0) {
                                FilledTonalButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStartWeakWordsSession()
                                    },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("攻克错题 ($weakVocabCount)", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                            }
                        }
                        StabilityBarRow("长期稳定 (S ≥ 21天)", "$stableCount 张", stableCount / totalDenominator)
                        StabilityBarRow("主动巩固中 (2–21天)", "$consolidatingCount 张", consolidatingCount / totalDenominator)
                        StabilityBarRow("薄弱 / 初学 (S < 2天)", "$weakCount 张", weakCount / totalDenominator)
                    }
                }
            }

            // 4. Japanese Offline TTS Diagnostics & Speech Preferences
            item(key = "tts_card", contentType = "card") {
                Card(
                    shape = cardShape,
                    border = cardBorder,
                    elevation = cardElevation,
                    colors = CardDefaults.cardColors(
                        containerColor = cardSurface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("日语语音朗读 (TTS)", style = MaterialTheme.typography.titleMedium)
                            val (statusText, statusBg, statusFg) = when (ttsStatus) {
                                TtsStatus.LOCAL_READY -> Triple(
                                    "本地离线就绪",
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                TtsStatus.INITIALIZING -> Triple(
                                    "检测中…",
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TtsStatus.ONLINE_FALLBACK_READY -> Triple(
                                    "在线兜底已启用",
                                    MaterialTheme.colorScheme.tertiaryContainer,
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = statusBg,
                                contentColor = statusFg
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = when (ttsStatus) {
                                TtsStatus.LOCAL_READY -> "当前使用：$ttsEngineLabel（已核验离线日语声库）"
                                TtsStatus.ONLINE_FALLBACK_READY ->
                                    "当前使用：$ttsEngineLabel（已缓存 $cachedAudioCount 条，听过一次即可断网离线播放）。"
                                TtsStatus.INITIALIZING -> "正在自动扫描本机全部语音引擎…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !settings.preferOnlineAudio,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdatePreferOnlineAudio(false)
                                },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) {
                                Text("自动检测引擎", maxLines = 1, softWrap = false)
                            }
                            SegmentedButton(
                                selected = settings.preferOnlineAudio,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdatePreferOnlineAudio(true)
                                },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) {
                                Text("内置日语（离线优先）", maxLines = 1, softWrap = false)
                            }
                        }

                        Button(
                            onClick = onTestSpeak,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("试听日语发音 · おはよう", maxLines = 1, softWrap = false)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenTtsSettings,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text("系统语音", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onRetryTts,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text("重扫引擎", maxLines = 1)
                            }
                            if (storageStats.autoCacheClipCount > 0) {
                                OutlinedButton(
                                    onClick = onClearAudioCache,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("清缓存", maxLines = 1)
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Two-Tier Offline Audio Pack Manager (Persistent Packs + 30MB LRU Auto-Cache)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "分级离线语音包（按需下载）",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "已占 ${OfflineAudioStorage.formatMegabytes(storageStats.totalSizeBytes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "离线包 ${storageStats.packClipCount} 条（${OfflineAudioStorage.formatMegabytes(storageStats.packSizeBytes)}，持久保留可单独卸载） · 临时缓存 ${storageStats.autoCacheClipCount} 条（${OfflineAudioStorage.formatMegabytes(storageStats.autoCacheSizeBytes)} / 上限 30 MB）",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (downloadProgress != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "正在下载 ${downloadProgress.label}（${downloadProgress.completed}/${downloadProgress.total}）",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedButton(
                                                onClick = onCancelAudioDownload,
                                                shape = RoundedCornerShape(50),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                modifier = Modifier.height(30.dp)
                                            ) {
                                                Text("暂停", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { downloadProgress.fraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50)),
                                            strokeCap = StrokeCap.Round
                                        )
                                        Text(
                                            text = "下载期间已保持屏幕常亮，请留在前台；退出会自动暂停，下次点「续传」即可。",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                                        )
                                    }
                                }
                            }

                            val stageTotalByLevel = remember(jlptStages) {
                                jlptStages.associate { it.level to it.total }
                            }
                            AudioPackId.entries.forEach { packId ->
                                val packTotal = if (packId == AudioPackId.KANA) {
                                    totalKanaCount
                                } else {
                                    stageTotalByLevel[packId.jlptLevel] ?: 0
                                }
                                val packCached = storageStats.packManifestCounts[packId.packKey] ?: 0
                                val isComplete = packTotal > 0 && packCached >= (packTotal * 0.92).toInt().coerceAtLeast(1)
                                val isPartial = !isComplete && packCached > 0
                                val isThisDownloading = downloadProgress?.packKey == packId.packKey

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = packId.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            val subText = when {
                                                isComplete -> "已完整离线 · $packCached 条"
                                                isPartial -> "已离线 $packCached / $packTotal 条 · 可续传"
                                                else -> "$packTotal 词 · ${packId.estimateLabel}"
                                            }
                                            Text(
                                                text = subText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isComplete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (packCached > 0 && !isThisDownloading) {
                                                OutlinedButton(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onDeleteAudioPack(packId)
                                                    },
                                                    shape = RoundedCornerShape(50),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(30.dp)
                                                ) {
                                                    Text("卸载", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                                }
                                            }
                                            if (!isComplete) {
                                                FilledTonalButton(
                                                    enabled = downloadProgress == null,
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onDownloadAudioPack(packId)
                                                    },
                                                    shape = RoundedCornerShape(50),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(30.dp)
                                                ) {
                                                    Text(
                                                        text = when {
                                                            isThisDownloading -> "下载中"
                                                            isPartial -> "续传"
                                                            else -> "下载"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("切题自动朗读", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "复习听辨题时自动播报日语发音",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = settings.autoSpeak, onCheckedChange = onUpdateAutoSpeak)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("默认慢速朗读（0.7x）", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "更清晰分辨长音、促音与东京声调起伏",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = settings.slowSpeechDefault, onCheckedChange = onUpdateSlowSpeech)
                        }
                    }
                }
            }

            // 5. Appearance: Dark Mode + Washi Material You Palette
            item(key = "appearance", contentType = "card") {
                Card(
                    shape = cardShape,
                    border = cardBorder,
                    elevation = cardElevation,
                    colors = CardDefaults.cardColors(
                        containerColor = cardSurface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("外观与和风动态配色", style = MaterialTheme.typography.titleMedium)

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            DarkModeOption.entries.forEachIndexed { idx, opt ->
                                SegmentedButton(
                                    selected = settings.darkMode == opt,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateDarkMode(opt)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(idx, DarkModeOption.entries.size)
                                ) {
                                    Text(opt.label, maxLines = 1, softWrap = false)
                                }
                            }
                        }

                        Text(
                            text = "切换主题会同步变换色盘、纸布纹样、卡片圆角描边与标题字体气质",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(KotobaThemeSeed.entries, key = { it.name }) { seed ->
                                val isSelected = settings.themeSeed == seed
                                val previewCorner = when (seed) {
                                    KotobaThemeSeed.WASHI_BAMBOO -> 18.dp
                                    KotobaThemeSeed.SAKURA_WASHI -> 26.dp
                                    KotobaThemeSeed.AIZOME_INDIGO -> 6.dp
                                    KotobaThemeSeed.MOMIJI_CLAY -> 14.dp
                                    KotobaThemeSeed.DYNAMIC -> 22.dp
                                }
                                val previewFont = if (seed == KotobaThemeSeed.WASHI_BAMBOO || seed == KotobaThemeSeed.MOMIJI_CLAY) {
                                    FontFamily.Serif
                                } else {
                                    FontFamily.SansSerif
                                }
                                val swatchBrush = remember(seed) {
                                    Brush.linearGradient(
                                        colors = listOf(Color(seed.previewHex), Color(seed.secondaryPreviewHex))
                                    )
                                }

                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateThemeSeed(seed)
                                    },
                                    shape = RoundedCornerShape(previewCorner),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                                    border = if (isSelected) {
                                        BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    },
                                    modifier = Modifier.width(128.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .clip(RoundedCornerShape((previewCorner.value * 0.65f).dp))
                                                .background(swatchBrush)
                                        ) {
                                            Text(
                                                text = seed.watermarkKanji,
                                                fontFamily = previewFont,
                                                fontSize = 36.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White.copy(alpha = 0.28f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(end = 6.dp)
                                            )
                                            if (isSelected) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.White,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .size(18.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            Icons.Rounded.Check,
                                                            contentDescription = "已选中",
                                                            tint = Color(seed.previewHex),
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = seed.shortName,
                                                fontFamily = previewFont,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(start = 8.dp, bottom = 6.dp)
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = seed.displayName.removeSuffix("（默认）"),
                                                fontFamily = previewFont,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = seed.vibeSubtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Local JSON Backup & Restore (SAF - Zero Permissions Required)
            item(key = "backup", contentType = "card") {
                Card(
                    shape = cardShape,
                    border = cardBorder,
                    elevation = cardElevation,
                    colors = CardDefaults.cardColors(
                        containerColor = cardSurface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("学习进度备份与恢复", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "完整导出 FSRS 记忆曲线、打卡记录、生词本与偏好设置至本地 JSON 文件，换机或重装随时恢复。",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onExportBackup,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(KotobaIcons.Upload, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("导出 JSON", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onImportBackup,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(KotobaIcons.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("导入恢复", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 7. About Kotoba v0.8.0
            item(key = "about", contentType = "card") {
                Card(
                    shape = cardShape,
                    border = cardBorder,
                    elevation = cardElevation,
                    colors = CardDefaults.cardColors(
                        containerColor = cardSurface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("关于言叶 v1.4.0", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "• 内置只读内容库 (kotoba_content_v4.db，104 假名 + 8,154 词全量 N5–N1 精补词库) 与用户 FSRS 进度库物理分离。\n" +
                                "• 支持 120Hz 高刷物理阻尼滚动、生词本专项回炉、30 天打卡热力图与 JSON 本地备份。\n" +
                                "• 适配 Android 6.0+（API 23）及以上手机、折叠屏与平板。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightsScrollAwareHeader(
    listState: androidx.compose.foundation.lazy.LazyListState,
    onShareClick: () -> Unit
) {
    val isScrolled by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }
    val topBarColorState = animateColorAsState(
        targetValue = if (isScrolled) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f) else Color.Transparent,
        animationSpec = tween(200),
        label = "insightsTopBarColor"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(topBarColorState.value) }
            .statusBarsPadding()
            .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "洞察与设置",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = onShareClick) {
            Icon(KotobaIcons.Share, contentDescription = "分享打卡海报")
        }
    }
}

@Composable
private fun StabilityBarRow(label: String, valueLabel: String, fraction: Float) {
    val animState = animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "stabilityBar"
    )
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { animState.value },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50)),
            strokeCap = StrokeCap.Round
        )
    }
}

internal fun computeHeatmapStats(
    logs: List<ReviewLogEntity>,
    days: Int = 30
): Triple<List<Int>, Int, Int> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayStart = cal.timeInMillis
    val dayMs = 86_400_000L
    val counts = IntArray(days)
    val activeDayOffsets = HashSet<Int>()

    for (log in logs) {
        val diff = todayStart - log.reviewedAtEpochMs
        val daysAgo = if (log.reviewedAtEpochMs >= todayStart) 0 else ((diff / dayMs).toInt() + 1)
        if (daysAgo in 0 until days) {
            counts[days - 1 - daysAgo]++
        }
        if (daysAgo >= 0) {
            activeDayOffsets += daysAgo
        }
    }

    var streak = 0
    var cursor = if (0 in activeDayOffsets) 0 else 1
    while (cursor in activeDayOffsets) {
        streak++
        cursor++
    }

    return Triple(counts.toList(), streak, counts.sum())
}
