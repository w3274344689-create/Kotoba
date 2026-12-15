package com.kotoba.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.content.StudyGroupEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.prefs.StudyGoal
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.PitchAccentText
import com.kotoba.app.ui.theme.KotobaThemeSeed
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.ThemeHeroArtwork
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import kotlin.math.roundToInt

private val PillShape = RoundedCornerShape(50)
private val CardShape20 = RoundedCornerShape(20.dp)
private val CardShape24 = RoundedCornerShape(24.dp)
private val HeroShape28 = RoundedCornerShape(28.dp)
private val BadgeShape14 = RoundedCornerShape(14.dp)

@Immutable
data class TodaySummary(
    val dueCount: Int,
    val reviewedToday: Int,
    val masteredKanaCount: Int,
    val totalKanaCount: Int,
    val masteredVocabCount: Int,
    val totalVocabCount: Int,
    val targetRetention: Double,
    val dailyQueueTarget: Int,
    val studyGoalShortLabel: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    summary: TodaySummary,
    currentStudyGoal: StudyGoal,
    jlptStages: List<JlptStageProgress>,
    currentSeed: KotobaThemeSeed,
    wordOfTheDay: VocabEntity?,
    bookmarkedIds: Set<String>,
    featuredGroups: List<StudyGroupEntity>,
    onUpdateStudyGoal: (StudyGoal) -> Unit,
    onCycleTheme: () -> Unit,
    onOpenShare: () -> Unit,
    onRefreshWordOfDay: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onStartDailySession: () -> Unit,
    onOpenKanaPath: () -> Unit,
    onOpenVocabLibrary: () -> Unit,
    onOpenLyricsStudio: () -> Unit,
    onStartKanaQuiz: () -> Unit,
    onStartBookmarkSession: () -> Unit,
    onOpenGroup: (StudyGroupEntity) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showWotdDetail by remember { mutableStateOf(false) }
    var showStagePicker by remember { mutableStateOf(false) }

    val queueCount = summary.dueCount.coerceAtLeast(summary.dailyQueueTarget)
    val dailyGoal = (queueCount + summary.reviewedToday).coerceAtLeast(summary.dailyQueueTarget)
    val rawDailyProgress = (summary.reviewedToday.toFloat() / dailyGoal).coerceIn(0f, 1f)
    val animatedDailyProgressState = animateFloatAsState(
        targetValue = rawDailyProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "dailyProgress"
    )
    val rawKanaProgress = if (summary.totalKanaCount > 0) {
        (summary.masteredKanaCount.toFloat() / summary.totalKanaCount).coerceIn(0f, 1f)
    } else 0f
    val animatedKanaProgressState = animateFloatAsState(
        targetValue = rawKanaProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "kanaProgress"
    )

    val isBeginnerFresh = currentStudyGoal == StudyGoal.KANA_AND_N5 && summary.masteredKanaCount < 46
    val currentStageInfo = remember(currentStudyGoal, jlptStages) {
        currentStudyGoal.jlptLevel?.let { lvl -> jlptStages.firstOrNull { it.level == lvl } }
    }

    val heroEyebrow = when {
        isBeginnerFresh -> "第 1 步 · 零基础五十音启蒙"
        currentStageInfo != null -> "当前目标 · ${currentStudyGoal.label}（已掌握 ${currentStageInfo.mastered}/${currentStageInfo.total}）"
        else -> "当前目标 · ${currentStudyGoal.label}"
    }
    val heroSubtitle = when {
        summary.reviewedToday == 0 && isBeginnerFresh ->
            "建议先从假名与基础词开始，听音 + 拼写四步记忆"
        summary.dueCount > 0 ->
            "含 ${summary.dueCount} 词到期复习 · 今日已完成 ${summary.reviewedToday} 词"
        summary.reviewedToday > 0 ->
            "今日已完成 ${summary.reviewedToday} 词 · 可继续学新词"
        else ->
            "每轮 ${summary.dailyQueueTarget} 词 · 离线记忆曲线自动排期"
    }
    val primaryCtaLabel = when {
        summary.reviewedToday == 0 && isBeginnerFresh -> "从第 1 课开始学习"
        summary.dueCount > 0 -> "开始今日复习（$queueCount 词）"
        summary.reviewedToday >= dailyGoal -> "再学一轮新词"
        else -> "开始今日学习（$queueCount 词）"
    }

    val nativeFling = rememberNativeAndroidFlingBehavior()
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val cardShape = atmosphere.cardShape
    val cardBorder = atmosphere.cardBorder(scheme)
    val cardSurface = atmosphere.cardSurface(scheme)
    val cardElevation = CardDefaults.cardElevation(defaultElevation = atmosphere.cardElevation)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        flingBehavior = nativeFling,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Unified Compact Header (zero wasted top space + 1-tap Learning Stage selector!)
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "言叶",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showStagePicker = true
                        },
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = currentStudyGoal.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "切换学习起点",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleTheme()
                        },
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(currentSeed.previewHex))
                            )
                            Text(
                                text = currentSeed.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenShare()
                        },
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(KotobaIcons.Sparkle, contentDescription = null, modifier = Modifier.size(13.dp))
                            Text(
                                text = "${summary.reviewedToday}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Icon(
                                KotobaIcons.Share,
                                contentDescription = "分享今日战报",
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Clear Guided Primary Task Hero Card (Bespoke Atmosphere Artwork & Geometry!)
        item(key = "hero", contentType = "hero") {
            val heroBrush = remember(atmosphere.heroStart, atmosphere.heroEnd) {
                Brush.linearGradient(colors = listOf(atmosphere.heroStart, atmosphere.heroEnd))
            }
            val heroText = Color.White
            val heroAccent = atmosphere.heroAccent
            val heroCtaBg = atmosphere.heroCtaBg
            val heroCtaFg = atmosphere.heroCtaFg

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(atmosphere.heroShape)
                    .background(heroBrush)
            ) {
                ThemeHeroArtwork(
                    inkColor = heroText,
                    modifier = Modifier.matchParentSize()
                )

                Text(
                    text = atmosphere.watermarkKanji,
                    fontFamily = atmosphere.titleFontFamily,
                    fontSize = 112.sp,
                    fontWeight = FontWeight.Bold,
                    color = heroAccent.copy(alpha = 0.11f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 10.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${atmosphere.vibeTagline} · $heroEyebrow",
                                style = MaterialTheme.typography.labelMedium,
                                color = heroAccent.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "$queueCount",
                                    fontFamily = atmosphere.titleFontFamily,
                                    fontSize = 42.sp,
                                    lineHeight = 44.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = heroText
                                )
                                Text(
                                    text = "词今日计划",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = heroText.copy(alpha = 0.92f),
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                            Text(
                                text = heroSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = heroText.copy(alpha = 0.80f),
                                maxLines = 2
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        DailyProgressRing(
                            progressState = animatedDailyProgressState,
                            heroText = heroAccent
                        )
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStartDailySession()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = atmosphere.ctaShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = heroCtaBg,
                            contentColor = heroCtaFg
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = primaryCtaLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Friendly starter guide link so users immediately know they can jump to N5-N1
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showStagePicker = true
                        },
                        shape = atmosphere.ctaShape,
                        color = heroAccent.copy(alpha = 0.14f),
                        contentColor = heroText
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isBeginnerFresh) "已认识五十音？点此切换起点（N5–N1）" else "调整当前学习起点（当前：${currentStudyGoal.shortLabel}）",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                KotobaIcons.ChevronRight,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Clear 4-Entry Learning Hub (2x2 Bento: Kana, JLPT Vocab, Lyrics Studio, Quick Quiz/Bookmarks)
        item(key = "section_hub", contentType = "section_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = atmosphere.sectionOrnament,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "学习入口",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "五十音 → 词库 → 歌词跟唱",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "bento_row_1", contentType = "bento") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ① 五十音入门
                Card(
                    onClick = onOpenKanaPath,
                    modifier = Modifier.weight(1f),
                    shape = cardShape,
                    border = cardBorder,
                    elevation = cardElevation,
                    colors = CardDefaults.cardColors(
                        containerColor = if (atmosphere.seed == KotobaThemeSeed.AIZOME_INDIGO || atmosphere.seed == KotobaThemeSeed.MOMIJI_CLAY) {
                            cardSurface
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = atmosphere.badgeShape,
                                color = if (atmosphere.seed == KotobaThemeSeed.AIZOME_INDIGO) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                border = if (atmosphere.seed == KotobaThemeSeed.AIZOME_INDIGO) cardBorder else null,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "あ",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "${summary.masteredKanaCount}/${summary.totalKanaCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "五十音入门",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            LinearProgressIndicator(
                                progress = { animatedKanaProgressState.value },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(PillShape),
                                strokeCap = StrokeCap.Round,
                                trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.14f)
                            )
                        }
                    }
                }

                // ② 歌词学日语（直达入口！）
                Card(
                    onClick = onOpenLyricsStudio,
                    modifier = Modifier.weight(1f),
                    shape = cardShape,
                    border = cardBorder,
                    elevation = cardElevation,
                    colors = CardDefaults.cardColors(
                        containerColor = if (atmosphere.seed == KotobaThemeSeed.AIZOME_INDIGO || atmosphere.seed == KotobaThemeSeed.MOMIJI_CLAY) {
                            cardSurface
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = atmosphere.badgeShape,
                                color = if (atmosphere.seed == KotobaThemeSeed.AIZOME_INDIGO) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                border = if (atmosphere.seed == KotobaThemeSeed.AIZOME_INDIGO) cardBorder else null,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        KotobaIcons.MusicNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Text(
                                text = "LRC 跟唱",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "歌词学日语",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = "标假名 · 点词查释义",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        item(key = "bento_row_2", contentType = "bento") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ③ 分级词库
                Card(
                    onClick = onOpenVocabLibrary,
                    modifier = Modifier.weight(1f),
                    shape = cardShape,
                    border = cardBorder,
                    elevation = cardElevation,
                    colors = CardDefaults.cardColors(
                        containerColor = cardSurface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = atmosphere.badgeShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    KotobaIcons.GridModules,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "全量词库",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "N5–N1 · ${summary.totalVocabCount}词",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // ④ 假名听辨速测 / 生词本复习
                val hasBookmarks = bookmarkedIds.isNotEmpty()
                Card(
                    onClick = if (hasBookmarks) onStartBookmarkSession else onStartKanaQuiz,
                    modifier = Modifier.weight(1f),
                    shape = cardShape,
                    border = cardBorder,
                    elevation = cardElevation,
                    colors = CardDefaults.cardColors(
                        containerColor = cardSurface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = atmosphere.badgeShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (hasBookmarks) KotobaIcons.StarFilled else KotobaIcons.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasBookmarks) "生词本复习" else "假名听辨测",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (hasBookmarks) "${bookmarkedIds.size} 词待巩固" else "8 题听音热身",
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

        // 4. Editorial "Word of the Day · 今日拾遗" Card
        if (wordOfTheDay != null) {
            item(key = "wotd", contentType = "wotd") {
                val isStarred = wordOfTheDay.stableId in bookmarkedIds
                Card(
                    onClick = { showWotdDetail = true },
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
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(14.dp)
                                        .clip(PillShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = "今日一词 · JLPT N${wordOfTheDay.jlptLevel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRefreshWordOfDay()
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        KotobaIcons.Refresh,
                                        contentDescription = "换一词",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleBookmark(wordOfTheDay.stableId)
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        if (isStarred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                                        contentDescription = if (isStarred) "移出生词本" else "加入生词本",
                                        tint = if (isStarred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = { onSpeak(wordOfTheDay.reading, false) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        KotobaIcons.VolumeUp,
                                        contentDescription = "朗读今日一词",
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = wordOfTheDay.kanji.ifBlank { wordOfTheDay.reading },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            PitchAccentText(
                                reading = wordOfTheDay.reading,
                                pitchAccent = wordOfTheDay.pitchAccent,
                                style = MaterialTheme.typography.bodyMedium,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        Text(
                            text = "${wordOfTheDay.posLabel} · ${wordOfTheDay.displayMeaning}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )

                        if (wordOfTheDay.exampleJa.isNotBlank()) {
                            Text(
                                text = wordOfTheDay.exampleJa,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 5. Curated Context Groups
        item(key = "section_groups", contentType = "section_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = atmosphere.sectionOrnament,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "按场景背词",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "18 生活场景 × 7 词性",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(
            items = featuredGroups,
            key = { it.groupCode },
            contentType = { "featured_group" }
        ) { group ->
            Card(
                onClick = { onOpenGroup(group) },
                shape = cardShape,
                border = cardBorder,
                elevation = cardElevation,
                colors = CardDefaults.cardColors(
                    containerColor = cardSurface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = atmosphere.badgeShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = groupEmblem(group.groupCode),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = group.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        KotobaIcons.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Inline Stage Picker BottomSheet (Zero hunting in Settings!)
    if (showStagePicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showStagePicker = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "选择你的学习起点",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "切换后，首页「开始今日学习」将直接推送该阶段词库，随时可改。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))

                StudyGoal.entries.forEach { goal ->
                    val selected = goal == currentStudyGoal
                    val stageMeta = goal.jlptLevel?.let { lvl -> jlptStages.firstOrNull { it.level == lvl } }
                    val subtitle = when (goal) {
                        StudyGoal.KANA_AND_N5 -> "零基础推荐：104 假名 + N5 核心词（已掌握 ${summary.masteredKanaCount}/${summary.totalKanaCount} 假名）"
                        else -> {
                            val progress = stageMeta?.let { "已掌握 ${it.mastered}/${it.total} 词" } ?: ""
                            "已认识假名，直接专攻 ${goal.shortLabel} · $progress"
                        }
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdateStudyGoal(goal)
                            showStagePicker = false
                        },
                        shape = CardShape20,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = if (selected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = goal.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "当前选中",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Full Word-of-the-Day Detail BottomSheet
    if (showWotdDetail && wordOfTheDay != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isStarred = wordOfTheDay.stableId in bookmarkedIds
        val conjugations = remember(wordOfTheDay.conjugationsPipe) {
            wordOfTheDay.conjugationsPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        }
        ModalBottomSheet(
            onDismissRequest = { showWotdDetail = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = PillShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(wordOfTheDay.posLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        if (wordOfTheDay.contextLabel.isNotBlank()) {
                            Surface(shape = PillShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                                Text(wordOfTheDay.contextLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        Text("JLPT N${wordOfTheDay.jlptLevel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleBookmark(wordOfTheDay.stableId)
                    }) {
                        Icon(
                            if (isStarred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                            contentDescription = "收藏生词",
                            tint = if (isStarred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PitchAccentText(reading = wordOfTheDay.reading, pitchAccent = wordOfTheDay.pitchAccent)
                            wordOfTheDay.pitchAccent?.let { accent ->
                                Text("[${accent}型]", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Text(wordOfTheDay.kanji.ifBlank { wordOfTheDay.reading }, style = MaterialTheme.typography.headlineMedium)
                        Text(wordOfTheDay.displayMeaning, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    FilledTonalIconButton(onClick = { onSpeak(wordOfTheDay.reading, false) }) {
                        Icon(KotobaIcons.VolumeUp, contentDescription = "朗读单词")
                    }
                }

                if (conjugations.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        conjugations.forEach { chip -> AssistChip(onClick = {}, label = { Text(chip) }) }
                    }
                }

                if (wordOfTheDay.exampleJa.isNotBlank()) {
                    Card(
                        shape = CardShape20,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("语境例句", style = MaterialTheme.typography.labelMedium)
                            Text(wordOfTheDay.exampleJa, style = MaterialTheme.typography.titleMedium)
                            if (wordOfTheDay.exampleZh.isNotBlank()) Text(wordOfTheDay.exampleZh, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (wordOfTheDay.memoryTip.isNotBlank()) {
                    Text(
                        text = "记忆提示：${wordOfTheDay.memoryTip}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { onSpeak(wordOfTheDay.exampleJa.ifBlank { wordOfTheDay.reading }, false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = PillShape
                ) {
                    Icon(KotobaIcons.VolumeUp, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (wordOfTheDay.exampleJa.isNotBlank()) "朗读整句例句" else "朗读单词发音", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DailyProgressRing(
    progressState: State<Float>,
    heroText: Color
) {
    val value = progressState.value
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(62.dp)
    ) {
        CircularProgressIndicator(
            progress = { value },
            modifier = Modifier.fillMaxSize(),
            strokeWidth = 5.5.dp,
            strokeCap = StrokeCap.Round,
            color = heroText,
            trackColor = heroText.copy(alpha = 0.20f)
        )
        Text(
            text = "${(value * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge,
            color = heroText,
            fontWeight = FontWeight.Bold
        )
    }
}

fun groupEmblem(groupCode: String): String = when (groupCode) {
    "konbini" -> "店"
    "train" -> "駅"
    "food" -> "食"
    "daily" -> "学"
    "weather" -> "季"
    "home" -> "家"
    "travel" -> "旅"
    "emotion" -> "心"
    "shopping" -> "服"
    "work" -> "職"
    "health" -> "健"
    "social" -> "友"
    "society" -> "社"
    "mindset" -> "思"
    "nature_sci" -> "科"
    "nuance_n3" -> "語"
    "business_keigo" -> "敬"
    "literature_n1" -> "文"
    "V5" -> "五"
    "V1" -> "一"
    "VS" -> "為"
    "ADJ_I" -> "い"
    "ADJ_NA" -> "な"
    "NOUN" -> "名"
    "ONO" -> "擬"
    else -> "言"
}
