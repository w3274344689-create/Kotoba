package com.kotoba.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.content.StudyGroupEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.prefs.DailyScopePreset
import com.kotoba.app.data.prefs.DailyStudyScope
import com.kotoba.app.data.prefs.MemoryPace
import com.kotoba.app.data.prefs.StudyGoal
import com.kotoba.app.data.progress.FsrsCardEntity
import com.kotoba.app.data.repository.BedtimeRecapItem
import com.kotoba.app.domain.recall.DailyProgressCalculator
import com.kotoba.app.domain.recall.KanaPacingPlanner
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.MiniThemeSwatchButton
import com.kotoba.app.ui.components.PitchAccentText
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.M3CookieShape
import com.kotoba.app.ui.theme.M3WavyProgressIndicator
import com.kotoba.app.ui.theme.m3ExpressivePress
import com.kotoba.app.ui.theme.m3HorizontalSegmentedShape
import com.kotoba.app.ui.theme.m3SegmentedShape
import com.kotoba.app.ui.theme.performLightTickHaptic
import com.kotoba.app.ui.theme.rememberM3HorizontalMorphingShape
import com.kotoba.app.ui.theme.rememberM3MorphingShape
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val PillShape = RoundedCornerShape(999.dp)
private val CardShape20 = RoundedCornerShape(20.dp)
private val CardShape22 = RoundedCornerShape(22.dp)
private val CardShape28 = RoundedCornerShape(28.dp)
private val BentoCapsuleShape = RoundedCornerShape(17.dp)
private val KanaBadgeShape = RoundedCornerShape(9.dp)
private val AudioSquircleShape = RoundedCornerShape(16.dp)
private val BadgeShape13 = RoundedCornerShape(13.dp)
private val SceneSealShape = RoundedCornerShape(12.dp)

private fun formatCleanKanaSubtitle(badge: String, fallbackMastered: Int, fallbackTotal: Int): String {
    val trimmed = badge.trim()
    if (trimmed.isBlank()) return "平假名 · $fallbackMastered/$fallbackTotal"
    val stripped = trimmed
        .removePrefix("平假名")
        .removePrefix("片假名")
        .trim()
    val parts = stripped.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0]} · ${parts.drop(1).joinToString(" ")}"
        stripped.isNotBlank() -> stripped
        else -> "平假名 · $fallbackMastered/$fallbackTotal"
    }
}

@Immutable
data class TodaySummary(
    val dueCount: Int,
    val otherScopeDueCount: Int = 0,
    val reviewedToday: Int,
    val streakDays: Int = 0,
    val masteredKanaCount: Int,
    val totalKanaCount: Int,
    val masteredKatakanaCount: Int = 0,
    val masteredVocabCount: Int,
    val totalVocabCount: Int,
    val targetRetention: Double,
    val dailyQueueTarget: Int,
    val studyGoalShortLabel: String,
    val isPureHiraganaPhase: Boolean = false,
    val kanaPhaseBadge: String = "",
    val kanaPhaseSubtitle: String = ""
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    summary: TodaySummary,
    currentStudyGoal: StudyGoal,
    currentMemoryPace: MemoryPace = MemoryPace.STANDARD,
    currentDailyScope: DailyStudyScope = DailyStudyScope(),
    provideAllKana: () -> List<KanaEntity> = { emptyList() },
    provideFsrsMap: () -> Map<String, FsrsCardEntity> = { emptyMap() },
    jlptStages: List<JlptStageProgress>,
    isActiveTab: Boolean = true,
    wordOfTheDay: VocabEntity?,
    bookmarkedIds: Set<String>,
    weakVocabCount: Int,
    featuredGroups: List<StudyGroupEntity>,
    onUpdateStudyGoal: (StudyGoal) -> Unit,
    onUpdateMemoryPace: (MemoryPace) -> Unit = {},
    onUpdateDailyScope: (DailyStudyScope) -> Unit = {},
    onStartDailySessionWithScope: (DailyStudyScope) -> Unit = {},
    onOpenBedtimeRecap: () -> Unit = {},
    onOpenAppearance: () -> Unit = {},
    onOpenShare: () -> Unit,
    onRefreshWordOfDay: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onStartDailySession: () -> Unit,
    onOpenKanaPath: () -> Unit,
    onOpenLyricsStudio: () -> Unit,
    onOpenAudioRadio: () -> Unit,
    onOpenDojo: () -> Unit,
    onOpenQuickSentence: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onStartBookmarkSession: () -> Unit,
    onStartWeakWordsSession: () -> Unit,
    onOpenAllGroups: () -> Unit = {},
    onOpenGroup: (StudyGroupEntity) -> Unit
) {
    val view = LocalView.current
    var showWotdDetail by remember { mutableStateOf(false) }
    var showStagePicker by remember { mutableStateOf(false) }
    var showScopePicker by remember { mutableStateOf(false) }
    var showToolboxSheet by remember { mutableStateOf(false) }

    val rawDailyProgress = DailyProgressCalculator.progressFraction(
        reviewedToday = summary.reviewedToday,
        dueCount = summary.dueCount,
        dailyTarget = summary.dailyQueueTarget
    )
    val isDailyGoalMet = DailyProgressCalculator.isGoalMet(
        reviewedToday = summary.reviewedToday,
        dueCount = summary.dueCount,
        dailyTarget = summary.dailyQueueTarget
    )
    val dueBatchCount = if (summary.reviewedToday >= summary.dailyQueueTarget && summary.dueCount > 0) {
        minOf(summary.dueCount, summary.dailyQueueTarget)
    } else {
        summary.dailyQueueTarget
    }
    val queueCount = if (summary.dueCount > 0) summary.dueCount else summary.dailyQueueTarget
    val animatedDailyProgress by animateFloatAsState(
        targetValue = rawDailyProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "dailyProgress"
    )
    val animatedHeroCount by animateIntAsState(
        targetValue = if (isDailyGoalMet) summary.reviewedToday else queueCount,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "heroCount"
    )

    val isBeginnerFresh = currentStudyGoal == StudyGoal.KANA_AND_N5 && summary.isPureHiraganaPhase
    val activeJlptStage = remember(currentStudyGoal, jlptStages) {
        val targetLevel = currentStudyGoal.jlptLevel ?: 5
        jlptStages.firstOrNull { it.level == targetLevel } ?: jlptStages.firstOrNull()
    }

    // Dynamic left Bento progress: all 104 Hiragana for fresh beginners, active JLPT stage once unlocked!
    val rawLeftProgress = if (isBeginnerFresh) {
        if (summary.totalKanaCount > 0) {
            (summary.masteredKanaCount.toFloat() / summary.totalKanaCount).coerceIn(0f, 1f)
        } else 0f
    } else {
        val total = activeJlptStage?.total ?: 0
        if (total > 0) ((activeJlptStage?.mastered ?: 0).toFloat() / total).coerceIn(0f, 1f) else 0f
    }
    val animatedLeftProgress by animateFloatAsState(
        targetValue = rawLeftProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "leftBentoProgress"
    )

    val heroSubtitle = when {
        currentDailyScope.isCustom ->
            when {
                currentDailyScope.preset == DailyScopePreset.DUE_ONLY ->
                    "仅清到期复习 · 暂不加新内容"
                currentDailyScope.preset == DailyScopePreset.WEAK_ONLY ->
                    "集中回炉薄弱假名与错词"
                isDailyGoalMet && summary.otherScopeDueCount > 0 ->
                    "本范围已达标 · 范围外 ${summary.otherScopeDueCount} 项到期"
                isDailyGoalMet ->
                    "本范围已达标 · 睡前回味更牢"
                currentDailyScope.reviewOnlyNoNew ->
                    "仅巩固已学 · 暂不加新字"
                summary.dueCount > 0 ->
                    "${summary.dueCount} 项到期 · 今日已巩固 ${summary.reviewedToday} 次"
                summary.otherScopeDueCount > 0 ->
                    "优先薄弱项 · 范围外 ${summary.otherScopeDueCount} 项到期"
                else ->
                    "优先薄弱项 · 进度同步曲线"
            }
        isDailyGoalMet && summary.reviewedToday > summary.dailyQueueTarget ->
            "超额完成 ${summary.dailyQueueTarget} 项 · 睡前回味更牢"
        isDailyGoalMet ->
            "今日目标已达标 · 睡前回味更牢"
        isBeginnerFresh && summary.kanaPhaseSubtitle.isNotBlank() ->
            summary.kanaPhaseSubtitle
        summary.dueCount > 0 ->
            "${summary.dueCount} 项到期 · 今日已巩固 ${summary.reviewedToday} 次"
        summary.reviewedToday > 0 ->
            "已完成 ${summary.reviewedToday}/${summary.dailyQueueTarget} · 曲线实时同步"
        else ->
            "${currentMemoryPace.label} · 每轮 ${summary.dailyQueueTarget} 项"
    }
    // Deduplicated CTA label: top chip already carries the active scope name!
    val primaryCtaLabel = when {
        isDailyGoalMet -> "再学一轮"
        currentDailyScope.isCustom -> if (summary.dueCount > 0) "继续复习" else "开始练习"
        summary.dueCount > 0 -> "继续复习 · $dueBatchCount 词"
        summary.reviewedToday == 0 -> "开始练习"
        else -> "继续练习"
    }

    val nativeFling = rememberNativeAndroidFlingBehavior()
    val scrollState = rememberScrollState()
    val sheetScope = rememberCoroutineScope()
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val cardSurface = atmosphere.cardSurface(scheme)
    val elevatedIconBg = atmosphere.elevatedIconSurface(scheme)

    // Celebratory one-shot spring pulse on cookie medallion when daily goal is reached (zero idle redraw)
    var sealCelebrated by remember { mutableStateOf(false) }
    LaunchedEffect(isDailyGoalMet) {
        sealCelebrated = isDailyGoalMet
    }
    val cookieRotation by animateFloatAsState(
        targetValue = if (sealCelebrated) 12f else 0f,
        animationSpec = KotobaMotion.expressiveSpatialSpring(),
        label = "cookieCelebrateRotation"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scrollState, flingBehavior = nativeFling)
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.Top
    ) {
        // ==================== MODULE A: Top Masthead Bar ====================
        run {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Anchor 1/4: Serif brand wordmark
                    Text(
                        text = "言叶",
                        fontFamily = FontFamily.Serif,
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Surface(
                        onClick = {
                            view.performLightTickHaptic()
                            showStagePicker = true
                        },
                        shape = PillShape,
                        color = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer,
                        modifier = Modifier.height(30.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 11.dp, end = 6.dp),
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
                                KotobaIcons.ChevronDownOutlined,
                                contentDescription = "切换学习起点",
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniThemeSwatchButton(
                        onClick = {
                            view.performLightTickHaptic()
                            onOpenAppearance()
                        }
                    )

                    Surface(
                        onClick = {
                            view.performLightTickHaptic()
                            onOpenShare()
                        },
                        shape = PillShape,
                        color = scheme.surfaceContainer,
                        contentColor = scheme.onSurfaceVariant,
                        modifier = Modifier.height(32.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (summary.streakDays > 0) {
                                // Flame icon is strictly exclusive to this streak capsule!
                                Icon(
                                    KotobaIcons.FlameOutlined,
                                    contentDescription = null,
                                    tint = scheme.tertiary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${summary.streakDays}天",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = scheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            } else {
                                Text(
                                    text = "战报",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Icon(
                                KotobaIcons.ShareOutlined,
                                contentDescription = "分享今日战报",
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // ==================== MODULE B: Hero Learning Card (Sole Heavy Focus — primaryContainer) ====================
        run {
            val rawPct = (animatedDailyProgress * 100).roundToInt().coerceIn(0, 100)
            val progressPct = if (!isDailyGoalMet && rawPct >= 100) 99 else rawPct
            val cookieShape = remember { M3CookieShape(lobes = 10, amplitudeFraction = 0.075f) }
            val ctaInteraction = remember { MutableInteractionSource() }
            val ctaShape = rememberM3MorphingShape(
                interactionSource = ctaInteraction,
                baseCorner = 24.dp,
                pressedCorner = 15.dp
            )
            val isGentlePace = currentMemoryPace == MemoryPace.GENTLE
            val showInlineBedtime = summary.reviewedToday > 0 || isDailyGoalMet

            Surface(
                shape = CardShape28,
                color = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = 15.dp,
                            bottom = if (showInlineBedtime) 12.dp else 16.dp
                        )
                ) {
                    // Top Row: Single Merged Closable Scope Chip | Memory Pace Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val scopeDisplayText = if (currentDailyScope.isCustom) {
                            "范围 · ${currentDailyScope.displayShortLabel()}"
                        } else if (isBeginnerFresh && summary.kanaPhaseBadge.isNotBlank()) {
                            "智能 · ${formatCleanKanaSubtitle(summary.kanaPhaseBadge, summary.masteredKanaCount, summary.totalKanaCount)}"
                        } else {
                            "范围 · 智能推进"
                        }

                        Surface(
                            shape = PillShape,
                            color = scheme.surfaceContainerLowest.copy(alpha = 0.80f),
                            contentColor = scheme.onPrimaryContainer,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(end = 8.dp)
                                .height(29.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clickable {
                                            view.performLightTickHaptic()
                                            showScopePicker = true
                                        }
                                        .padding(
                                            start = 11.dp,
                                            end = if (currentDailyScope.isCustom) 5.dp else 7.dp,
                                            top = 4.dp,
                                            bottom = 4.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = scopeDisplayText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        KotobaIcons.ChevronDownOutlined,
                                        contentDescription = "自选今日学习范围",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                if (currentDailyScope.isCustom) {
                                    Box(
                                        modifier = Modifier
                                            .width(0.8.dp)
                                            .height(12.dp)
                                            .background(scheme.onPrimaryContainer.copy(alpha = 0.16f))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clickable {
                                                view.performLightTickHaptic()
                                                onUpdateDailyScope(DailyStudyScope())
                                            }
                                            .padding(start = 6.dp, end = 9.dp, top = 6.dp, bottom = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            KotobaIcons.CloseOutlined,
                                            contentDescription = "恢复智能推进",
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                val next = if (isGentlePace) MemoryPace.STANDARD else MemoryPace.GENTLE
                                onUpdateMemoryPace(next)
                            },
                            shape = PillShape,
                            color = scheme.surfaceContainerLowest.copy(alpha = 0.80f),
                            contentColor = scheme.onPrimaryContainer,
                            modifier = Modifier.height(29.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isGentlePace) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(scheme.primary)
                                    )
                                }
                                Text(
                                    text = currentMemoryPace.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Core Serif Metric + Scalloped Seal Badge ("袭色目朱印落款" on 100%)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Anchor 2/4: Hero super-large Serif numeral
                                Text(
                                    text = "$animatedHeroCount",
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 48.sp,
                                    lineHeight = 48.sp,
                                    letterSpacing = (-0.8).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.primary,
                                    modifier = Modifier.alignByBaseline()
                                )
                                Text(
                                    text = if (isDailyGoalMet) "词已完成" else if (summary.dueCount > 0) "词待复习" else "词今日计划",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onPrimaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.alignByBaseline()
                                )
                            }
                            Text(
                                text = heroSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onPrimaryContainer.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        val sealBg = if (isDailyGoalMet) {
                            scheme.tertiaryContainer
                        } else {
                            scheme.surfaceContainerLowest.copy(alpha = 0.75f)
                        }
                        val sealFg = if (isDailyGoalMet) {
                            scheme.onTertiaryContainer
                        } else {
                            scheme.onPrimaryContainer
                        }
                        Box(
                            modifier = Modifier.size(62.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = cookieShape,
                                color = sealBg,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationZ = cookieRotation }
                            ) {}
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$progressPct%",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = sealFg
                                )
                                Text(
                                    text = if (isDailyGoalMet) "已达标" else "今日进度",
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = sealFg.copy(alpha = 0.80f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Always-wavy M3 Expressive Progress Indicator (never flattens at 0%!)
                    M3WavyProgressIndicator(
                        progress = animatedDailyProgress,
                        isActive = isActiveTab,
                        color = scheme.primary,
                        trackColor = scheme.onPrimaryContainer.copy(alpha = 0.18f),
                        strokeWidth = 3.2.dp,
                        waveAmplitude = 2.0.dp,
                        wavelength = 22.dp,
                        alwaysWaveTrack = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(11.dp)
                    )

                    Spacer(Modifier.height(12.dp))

                    // Deduplicated solid primary CTA pill
                    Button(
                        onClick = {
                            view.performLightTickHaptic()
                            onStartDailySession()
                        },
                        interactionSource = ctaInteraction,
                        shape = ctaShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(45.dp)
                            .m3ExpressivePress(ctaInteraction, pressedScale = 0.98f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary
                        )
                    ) {
                        Icon(KotobaIcons.PlayArrowOutlined, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = primaryCtaLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false
                        )
                    }

                    // Translucent inner Bedtime Recap strip (distinct crescent moon icon!)
                    if (showInlineBedtime) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                onOpenBedtimeRecap()
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.surfaceContainerLowest.copy(alpha = 0.56f),
                            contentColor = scheme.onPrimaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        KotobaIcons.BedtimeOutlined,
                                        contentDescription = null,
                                        tint = scheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "睡前回味 60 秒",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "· 只听不考",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onPrimaryContainer.copy(alpha = 0.72f)
                                    )
                                }
                                Icon(
                                    KotobaIcons.ChevronRightOutlined,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer.copy(alpha = 0.62f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==================== MODULE C: Asymmetric Bento Box (Plan A: 62/38 Row 1 + Unified 3-Col Row 2) ====================
        run {
            val leftTitle = if (isBeginnerFresh) "平假名筑基" else (activeJlptStage?.title ?: "JLPT 进阶")
            val leftSubtitle = if (isBeginnerFresh) {
                formatCleanKanaSubtitle(summary.kanaPhaseBadge, summary.masteredKanaCount, summary.totalKanaCount)
            } else {
                "已掌握 · ${activeJlptStage?.mastered ?: 0}/${activeJlptStage?.total ?: 0}"
            }
            val leftBadgeText = if (isBeginnerFresh) "あ" else "N${activeJlptStage?.level ?: 5}"
            val hasWeakItems = weakVocabCount > 0
            val weakCountDisplay = if (weakVocabCount > 99) "99+" else "$weakVocabCount"

            val foundationInteraction = remember { MutableInteractionSource() }
            val weakInteraction = remember { MutableInteractionSource() }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Row 1: Strict equal-height asymmetric dual cards (62% : 38%, 104dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left 62%: Stage Foundation Progress Card
                    Surface(
                        onClick = {
                            view.performLightTickHaptic()
                            onOpenKanaPath()
                        },
                        interactionSource = foundationInteraction,
                        shape = CardShape22,
                        color = scheme.surfaceContainer,
                        contentColor = scheme.onSurface,
                        modifier = Modifier
                            .weight(0.62f)
                            .height(104.dp)
                            .m3ExpressivePress(foundationInteraction, pressedScale = 0.97f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = KanaBadgeShape,
                                        color = scheme.secondaryContainer,
                                        contentColor = scheme.onSecondaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = leftBadgeText,
                                                fontSize = if (leftBadgeText.length > 1) 11.5.sp else 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = leftTitle,
                                        fontSize = 15.sp,
                                        lineHeight = 19.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    KotobaIcons.ChevronRightOutlined,
                                    contentDescription = "查看学习路线",
                                    tint = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Text(
                                text = leftSubtitle,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = scheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            LinearProgressIndicator(
                                progress = { animatedLeftProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(PillShape),
                                color = scheme.primary,
                                trackColor = scheme.onSurfaceVariant.copy(alpha = 0.12f),
                                strokeCap = StrokeCap.Round,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                        }
                    }

                    // Right 38%: High-Priority Weak Words Card (errorContainer when > 0, surfaceContainer when 0)
                    Surface(
                        onClick = {
                            view.performLightTickHaptic()
                            onStartWeakWordsSession()
                        },
                        interactionSource = weakInteraction,
                        shape = CardShape22,
                        color = if (hasWeakItems) scheme.errorContainer else scheme.surfaceContainer,
                        contentColor = if (hasWeakItems) scheme.onErrorContainer else scheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(0.38f)
                            .height(104.dp)
                            .m3ExpressivePress(weakInteraction, pressedScale = 0.97f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "错题本",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                                Icon(
                                    KotobaIcons.EditNoteOutlined,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                // Anchor 3/4: Pending Weak Words large Serif numeral
                                Text(
                                    text = weakCountDisplay,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 32.sp,
                                    lineHeight = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.alignByBaseline()
                                )
                                Text(
                                    text = if (hasWeakItems) "题待清" else "已清空",
                                    fontSize = 12.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier.alignByBaseline()
                                )
                            }
                        }
                    }
                }

                // Row 2: Three equal-width lightweight horizontal capsules (no icon background squares!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BentoRow2Capsule(
                        label = "生词本",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            view.performLightTickHaptic()
                            onStartBookmarkSession()
                        }
                    ) {
                        Icon(KotobaIcons.BookmarkOutlined, contentDescription = null, modifier = Modifier.size(18.dp))
                    }

                    BentoRow2Capsule(
                        label = "磨耳朵",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            view.performLightTickHaptic()
                            onOpenAudioRadio()
                        }
                    ) {
                        Icon(KotobaIcons.HeadphonesOutlined, contentDescription = null, modifier = Modifier.size(18.dp))
                    }

                    BentoRow2Capsule(
                        label = "工具箱",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            view.performLightTickHaptic()
                            showToolboxSheet = true
                        }
                    ) {
                        Icon(KotobaIcons.TuneOutlined, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // ==================== MODULE D: Word of the Day · Washi Tanzaku (和风词笺) ====================
        if (wordOfTheDay != null) {
            run {
                val isStarred = wordOfTheDay.stableId in bookmarkedIds
                val wotdInteraction = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, bottom = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "今日一词",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "JLPT N${wordOfTheDay.jlptLevel} · 词笺",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        onClick = { showWotdDetail = true },
                        interactionSource = wotdInteraction,
                        shape = CardShape28,
                        color = scheme.surfaceContainerLowest,
                        contentColor = scheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .m3ExpressivePress(wotdInteraction, pressedScale = 0.99f)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Subtle vertical 2-char Washi watermark in top-right corner
                            Text(
                                text = "词\n笺",
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.32f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 12.dp, end = 14.dp)
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                            ) {
                                // Headword (Serif Anchor 4/4) + Pitch Reading + Squircle Audio Button
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        PitchAccentText(
                                            reading = wordOfTheDay.reading,
                                            pitchAccent = wordOfTheDay.pitchAccent,
                                            style = MaterialTheme.typography.labelMedium,
                                            lineColor = scheme.primary,
                                            textColor = scheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = wordOfTheDay.kanji.ifBlank { wordOfTheDay.reading },
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 27.sp,
                                            lineHeight = 33.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        onClick = {
                                            view.performLightTickHaptic()
                                            onSpeak(wordOfTheDay.reading, false)
                                        },
                                        shape = AudioSquircleShape,
                                        color = scheme.primaryContainer,
                                        contentColor = scheme.onPrimaryContainer,
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                KotobaIcons.VolumeUpOutlined,
                                                contentDescription = "朗读今日一词",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                // POS Pill + Meaning
                                Spacer(Modifier.height(7.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (wordOfTheDay.posLabel.isNotBlank()) {
                                        Surface(
                                            shape = PillShape,
                                            color = scheme.secondaryContainer,
                                            contentColor = scheme.onSecondaryContainer
                                        ) {
                                            Text(
                                                text = wordOfTheDay.posLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Text(
                                        text = wordOfTheDay.displayMeaning,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Example Quote with Tertiary Vertical Accent Line
                                if (wordOfTheDay.exampleJa.isNotBlank()) {
                                    Spacer(Modifier.height(9.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.5.dp)
                                                .height(15.dp)
                                                .clip(PillShape)
                                                .background(scheme.tertiary)
                                        )
                                        Text(
                                            text = wordOfTheDay.exampleJa,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Footer Action Bar (换一词 · 收藏 | 详情 ›)
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clip(PillShape)
                                                .clickable {
                                                    view.performLightTickHaptic()
                                                    onRefreshWordOfDay()
                                                }
                                                .padding(vertical = 2.dp, horizontal = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                KotobaIcons.RefreshOutlined,
                                                contentDescription = "换一词",
                                                tint = scheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "换一词",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }

                                        Row(
                                            modifier = Modifier
                                                .clip(PillShape)
                                                .clickable {
                                                    view.performLightTickHaptic()
                                                    onToggleBookmark(wordOfTheDay.stableId)
                                                }
                                                .padding(vertical = 2.dp, horizontal = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                KotobaIcons.StarLineOutlined,
                                                contentDescription = if (isStarred) "移出生词本" else "加入生词本",
                                                tint = if (isStarred) scheme.primary else scheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (isStarred) "已收藏" else "收藏",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isStarred) scheme.primary else scheme.onSurfaceVariant,
                                                fontWeight = if (isStarred) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "详情",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant
                                        )
                                        Icon(
                                            KotobaIcons.ChevronRightOutlined,
                                            contentDescription = null,
                                            tint = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Below the fold: Curated Context Groups (unified surfaceContainer + outline icons!)
        run {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 2.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "按场景背词",
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    onClick = {
                        view.performLightTickHaptic()
                        onOpenAllGroups()
                    },
                    shape = PillShape,
                    color = Color.Transparent,
                    contentColor = scheme.onSurfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "全部 18 场景",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            KotobaIcons.ChevronRightOutlined,
                            contentDescription = "查看全部场景词库",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        run {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                featuredGroups.forEachIndexed { idx, group ->
                    Surface(
                        onClick = { onOpenGroup(group) },
                        shape = m3SegmentedShape(idx, featuredGroups.size, outerCorner = 22.dp, innerCorner = 4.dp),
                        color = scheme.surfaceContainer,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = SceneSealShape,
                                color = scheme.secondaryContainer,
                                contentColor = scheme.onSecondaryContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = groupEmblem(group.groupCode),
                                        style = MaterialTheme.typography.titleMedium,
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
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = group.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                KotobaIcons.ChevronRightOutlined,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // 1-Tap In-Place Learning Toolbox ModalBottomSheet (Unified outline icons + surfaceContainer tiles!)
    if (showToolboxSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        fun closeToolbox(after: () -> Unit = {}) {
            sheetScope.launch { sheetState.hide() }.invokeOnCompletion {
                showToolboxSheet = false
                after()
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showToolboxSheet = false },
            sheetState = sheetState,
            containerColor = scheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "学习工具箱",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "专项练习与辅助工具，点击原地直达",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ToolboxGridTile(
                            title = "速刷闪卡",
                            subtitle = "单手 3D 卡片速刷",
                            iconBg = scheme.primaryContainer,
                            iconTint = scheme.onPrimaryContainer,
                            cardSurface = scheme.surfaceContainer,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                view.performLightTickHaptic()
                                closeToolbox { onOpenFlashcards() }
                            }
                        ) {
                            Icon(KotobaIcons.FlashcardsOutlined, contentDescription = null, modifier = Modifier.size(19.dp))
                        }

                        ToolboxGridTile(
                            title = "歌词学日语",
                            subtitle = "贴歌词 · 逐句标假名",
                            iconBg = scheme.tertiaryContainer,
                            iconTint = scheme.onTertiaryContainer,
                            cardSurface = scheme.surfaceContainer,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                view.performLightTickHaptic()
                                closeToolbox { onOpenLyricsStudio() }
                            }
                        ) {
                            Icon(KotobaIcons.MusicNoteOutlined, contentDescription = null, modifier = Modifier.size(19.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ToolboxGridTile(
                            title = "贴句查词",
                            subtitle = "长句智能分词查意",
                            iconBg = scheme.secondaryContainer,
                            iconTint = scheme.onSecondaryContainer,
                            cardSurface = scheme.surfaceContainer,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                view.performLightTickHaptic()
                                closeToolbox { onOpenQuickSentence() }
                            }
                        ) {
                            Icon(KotobaIcons.SentenceScanOutlined, contentDescription = null, modifier = Modifier.size(19.dp))
                        }

                        ToolboxGridTile(
                            title = "活用道场",
                            subtitle = "动词变形 · 片假名速配",
                            iconBg = scheme.tertiaryContainer,
                            iconTint = scheme.onTertiaryContainer,
                            cardSurface = scheme.surfaceContainer,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                view.performLightTickHaptic()
                                closeToolbox { onOpenDojo() }
                            }
                        ) {
                            Icon(KotobaIcons.BoltOutlined, contentDescription = null, modifier = Modifier.size(19.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ToolboxGridTile(
                            title = "睡前回味",
                            subtitle = "60 秒只听不考",
                            iconBg = scheme.primaryContainer,
                            iconTint = scheme.onPrimaryContainer,
                            cardSurface = scheme.surfaceContainer,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                view.performLightTickHaptic()
                                closeToolbox { onOpenBedtimeRecap() }
                            }
                        ) {
                            Icon(KotobaIcons.BedtimeOutlined, contentDescription = null, modifier = Modifier.size(19.dp))
                        }

                        val isGentle = currentMemoryPace == MemoryPace.GENTLE
                        ToolboxGridTile(
                            title = currentMemoryPace.label,
                            subtitle = if (isGentle) "每轮 8 项 · 点此切换" else "每轮 12 项 · 点此切换",
                            iconBg = if (isGentle) scheme.primaryContainer else scheme.secondaryContainer,
                            iconTint = if (isGentle) scheme.onPrimaryContainer else scheme.onSecondaryContainer,
                            cardSurface = scheme.surfaceContainer,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                view.performLightTickHaptic()
                                val next = if (isGentle) MemoryPace.STANDARD else MemoryPace.GENTLE
                                onUpdateMemoryPace(next)
                            }
                        ) {
                            Icon(KotobaIcons.SparkleOutlined, contentDescription = null, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }

    // Custom Daily Scope Picker BottomSheet (only reads full kana/fsrs data when opened!)
    if (showScopePicker) {
        DailyScopePickerSheet(
            initialScope = currentDailyScope,
            allKana = provideAllKana(),
            fsrsMap = provideFsrsMap(),
            dueCount = summary.dueCount + summary.otherScopeDueCount,
            weakVocabCount = weakVocabCount,
            onSaveOnly = { chosen ->
                onUpdateDailyScope(chosen)
                showScopePicker = false
            },
            onSaveAndStart = { chosen ->
                onUpdateDailyScope(chosen)
                showScopePicker = false
                onStartDailySessionWithScope(chosen)
            },
            onDismiss = { showScopePicker = false }
        )
    }

    // Inline Stage Picker BottomSheet (Smooth Animated Dismiss)
    if (showStagePicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        fun closeStagePicker(after: () -> Unit = {}) {
            sheetScope.launch { sheetState.hide() }.invokeOnCompletion {
                showStagePicker = false
                after()
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showStagePicker = false },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainerLow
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
                    color = scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val goals = StudyGoal.entries
                    goals.forEachIndexed { idx, goal ->
                        val selected = goal == currentStudyGoal
                        val stageMeta = goal.jlptLevel?.let { lvl -> jlptStages.firstOrNull { it.level == lvl } }
                        val subtitle = when (goal) {
                            StudyGoal.KANA_AND_N5 -> "零基础推荐：先攻克 104 平假名再解锁 N5（平 ${summary.masteredKanaCount}/${summary.totalKanaCount} · 片 ${summary.masteredKatakanaCount}/${summary.totalKanaCount}）"
                            else -> {
                                val progress = stageMeta?.let { "已掌握 ${it.mastered}/${it.total} 词" } ?: ""
                                "已认识假名，直接专攻 ${goal.shortLabel} · $progress"
                            }
                        }
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                closeStagePicker { onUpdateStudyGoal(goal) }
                            },
                            shape = m3SegmentedShape(idx, goals.size),
                            color = if (selected) scheme.primaryContainer else elevatedIconBg,
                            contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurface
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
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            scheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            scheme.onSurfaceVariant
                                        }
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "当前选中",
                                        tint = scheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "记忆节奏（易忘推荐「慢火护脑」）",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val paces = MemoryPace.entries
                    paces.forEachIndexed { idx, pace ->
                        val selected = pace == currentMemoryPace
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                onUpdateMemoryPace(pace)
                            },
                            shape = m3HorizontalSegmentedShape(idx, paces.size, outerCorner = 20.dp, innerCorner = 6.dp),
                            color = if (selected) scheme.primaryContainer else elevatedIconBg,
                            contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = pace.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Text(
                    text = currentMemoryPace.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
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
            containerColor = scheme.surfaceContainerLow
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
                        Surface(shape = PillShape, color = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer) {
                            Text(wordOfTheDay.posLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        if (wordOfTheDay.contextLabel.isNotBlank()) {
                            Surface(shape = PillShape, color = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer) {
                                Text(wordOfTheDay.contextLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        Text("JLPT N${wordOfTheDay.jlptLevel}", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        view.performLightTickHaptic()
                        onToggleBookmark(wordOfTheDay.stableId)
                    }) {
                        Icon(
                            KotobaIcons.StarLineOutlined,
                            contentDescription = "收藏生词",
                            tint = if (isStarred) scheme.primary else scheme.onSurfaceVariant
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
                                Text("[${accent}型]", style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                            }
                        }
                        Text(wordOfTheDay.kanji.ifBlank { wordOfTheDay.reading }, style = MaterialTheme.typography.headlineMedium)
                        Text(wordOfTheDay.displayMeaning, style = MaterialTheme.typography.titleMedium, color = scheme.primary)
                    }
                    FilledTonalIconButton(onClick = { onSpeak(wordOfTheDay.reading, false) }) {
                        Icon(KotobaIcons.VolumeUpOutlined, contentDescription = "朗读单词")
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
                            containerColor = scheme.primaryContainer,
                            contentColor = scheme.onPrimaryContainer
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
                        color = scheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { onSpeak(wordOfTheDay.exampleJa.ifBlank { wordOfTheDay.reading }, false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = PillShape
                ) {
                    Icon(KotobaIcons.VolumeUpOutlined, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (wordOfTheDay.exampleJa.isNotBlank()) "朗读整句例句" else "朗读单词发音", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun BentoRow2Capsule(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = BentoCapsuleShape,
        color = scheme.surfaceContainer,
        contentColor = scheme.onSurface,
        modifier = modifier
            .height(48.dp)
            .m3ExpressivePress(interactionSource, pressedScale = 0.96f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalContentColor provides scheme.primary) {
                icon()
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ToolboxGridTile(
    title: String,
    subtitle: String,
    iconBg: Color,
    iconTint: Color,
    cardSurface: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        color = cardSurface,
        contentColor = scheme.onSurface,
        modifier = modifier.m3ExpressivePress(interactionSource, pressedScale = 0.97f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = BadgeShape13,
                color = iconBg,
                contentColor = iconTint,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CompositionLocalProvider(LocalContentColor provides iconTint) {
                        icon()
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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

/**
 * Zero-Stress 60-Second Bedtime Recap Sheet ("睡前回味 60 秒").
 * Slowly plays today's studied kana & vocab twice with ZERO quiz pressure so sleep consolidation locks them in!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BedtimeRecapSheet(
    items: List<BedtimeRecapItem>,
    memoryNotes: Map<String, String>,
    onSpeak: (String, Boolean) -> Unit,
    onStopAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentIdx by remember(items) { mutableStateOf(0) }
    var isAutoPlaying by remember(items) { mutableStateOf(items.isNotEmpty()) }

    // Hard lifecycle gate: immediately pause bedtime recap when screen locks or app backgrounds
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                isAutoPlaying = false
                onStopAudio()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onStopAudio()
        }
    }

    LaunchedEffect(isAutoPlaying, currentIdx, items) {
        if (!isAutoPlaying || items.isEmpty()) return@LaunchedEffect
        val cur = items.getOrNull(currentIdx) ?: return@LaunchedEffect
        onSpeak(cur.speakText, true)
        delay(2200L)
        onSpeak(cur.speakText, false)
        delay(2600L)
        if (currentIdx + 1 < items.size) {
            currentIdx += 1
        } else {
            // Auto-stop after 1 complete pass so falling asleep never loops TTS all night!
            isAutoPlaying = false
            onStopAudio()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            isAutoPlaying = false
            onStopAudio()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = scheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("睡前回味 60 秒", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "不考试、零压力 · 慢速听两遍就能睡觉，明天记得更牢",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                if (items.isNotEmpty()) {
                    Text(
                        text = "${currentIdx + 1}/${items.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = scheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (items.isEmpty()) {
                Surface(
                    shape = CardShape20,
                    color = scheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "今天还没有学习记录哦，先去学 3 个假名或新词，睡前再来这里轻松听一遍！",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                val cur = items[currentIdx.coerceIn(0, items.lastIndex)]
                val myNote = memoryNotes[cur.cardId].orEmpty()
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = scheme.surfaceContainerLowest,
                    contentColor = scheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = PillShape,
                            color = scheme.secondaryContainer,
                            contentColor = scheme.onSecondaryContainer
                        ) {
                            Text(
                                text = cur.tag,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = cur.title,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.primary
                        )
                        Text(
                            text = cur.reading,
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurfaceVariant
                        )
                        if (cur.meaning.isNotBlank()) {
                            Text(
                                text = cur.meaning,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface
                            )
                        }
                        if (myNote.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = scheme.tertiaryContainer.copy(alpha = 0.72f),
                                contentColor = scheme.onTertiaryContainer
                            ) {
                                Text(
                                    text = "我的记忆梗：$myNote",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        } else if (cur.hint.isNotBlank()) {
                            Text(
                                text = cur.hint,
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            isAutoPlaying = !isAutoPlaying
                            if (!isAutoPlaying) onStopAudio()
                        },
                        shape = PillShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text(if (isAutoPlaying) "暂停自动回味" else "继续慢速连播", fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        onClick = {
                            onStopAudio()
                            currentIdx = (currentIdx + 1) % items.size
                        },
                        shape = PillShape,
                        color = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.height(46.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("下一条 ›", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom Today Study Scope Picker Sheet ("自选今日学习范围").
 * Lets learners freely pick 50-on categories, specific rows (e.g. あ/か/さ行), "review-only no new",
 * due-only, weak-only, or any JLPT level whenever automatic pacing feels too fast or off-focus.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DailyScopePickerSheet(
    initialScope: DailyStudyScope,
    allKana: List<KanaEntity>,
    fsrsMap: Map<String, FsrsCardEntity>,
    dueCount: Int,
    weakVocabCount: Int,
    onSaveOnly: (DailyStudyScope) -> Unit,
    onSaveAndStart: (DailyStudyScope) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetScope = rememberCoroutineScope()

    var selectedPreset by remember(initialScope) { mutableStateOf(initialScope.preset) }
    var selectedRows by remember(initialScope) { mutableStateOf(initialScope.selectedRowGroups) }
    var reviewOnlyNoNew by remember(initialScope) { mutableStateOf(initialScope.reviewOnlyNoNew) }

    // Available kana rows for the currently chosen kana preset (ordered by sortOrder)
    val availableRows = remember(selectedPreset, allKana) {
        if (!selectedPreset.isKanaScope) {
            emptyList()
        } else {
            val filtered = allKana
                .filter { selectedPreset.kanaCategory == null || it.category == selectedPreset.kanaCategory }
                .sortedWith(compareBy({ KanaPacingPlanner.categoryRank(it.category) }, { it.sortOrder }))
            val grouped = LinkedHashMap<String, MutableList<KanaEntity>>()
            for (k in filtered) {
                grouped.getOrPut(k.rowGroup) { mutableListOf() }.add(k)
            }
            grouped.entries.map { it.key to it.value.toList() }
        }
    }

    val effectiveScope = remember(selectedPreset, selectedRows, reviewOnlyNoNew, availableRows) {
        val validRowNames = availableRows.map { it.first }.toSet()
        DailyStudyScope(
            preset = selectedPreset,
            selectedRowGroups = if (selectedPreset.isKanaScope) selectedRows.intersect(validRowNames) else emptySet(),
            reviewOnlyNoNew = reviewOnlyNoNew
        )
    }

    val selectedKanaCount = remember(effectiveScope, availableRows) {
        if (!effectiveScope.preset.isKanaScope) 0
        else if (effectiveScope.selectedRowGroups.isEmpty()) availableRows.sumOf { it.second.size }
        else availableRows.filter { it.first in effectiveScope.selectedRowGroups }.sumOf { it.second.size }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = scheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("自选今日学习范围", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (!effectiveScope.isCustom) {
                            "当前未自选范围，将按系统默认智能推进（点任意项可覆盖，再点取消）"
                        } else {
                            "已选「${effectiveScope.displayShortLabel()}」（再次点击已选项可取消并恢复默认）"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Group 1: Smart Auto & Focus Modes
                Text("智能与复习模式", style = MaterialTheme.typography.labelLarge, color = scheme.primary, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf(
                        DailyScopePreset.AUTO to "智能推进（默认）",
                        DailyScopePreset.DUE_ONLY to if (dueCount > 0) "仅清到期 ($dueCount)" else "仅清到期复习",
                        DailyScopePreset.WEAK_ONLY to if (weakVocabCount > 0) "错题回炉 ($weakVocabCount+)" else "薄弱错题回炉"
                    ).forEach { (preset, label) ->
                        val active = selectedPreset == preset
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                selectedPreset = if (active && preset != DailyScopePreset.AUTO) {
                                    DailyScopePreset.AUTO
                                } else {
                                    preset
                                }
                                if (!selectedPreset.isKanaScope) selectedRows = emptySet()
                            },
                            shape = PillShape,
                            color = if (active) scheme.primaryContainer else scheme.surfaceContainerHigh,
                            contentColor = if (active) scheme.onPrimaryContainer else scheme.onSurface,
                            modifier = Modifier.height(36.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Group 2: 50-On Kana Scopes
                Text("五十音范围（可按行精准回炉）", style = MaterialTheme.typography.labelLarge, color = scheme.primary, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf(
                        DailyScopePreset.HIRA_SEION,
                        DailyScopePreset.HIRA_DAKUON,
                        DailyScopePreset.HIRA_YOUON,
                        DailyScopePreset.HIRA_ALL,
                        DailyScopePreset.KATA_SEION,
                        DailyScopePreset.KATA_ALL
                    ).forEach { preset ->
                        val active = selectedPreset == preset
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                if (active) {
                                    // Tapping selected scope again cleanly deselects back to default AUTO!
                                    selectedPreset = DailyScopePreset.AUTO
                                    selectedRows = emptySet()
                                } else {
                                    selectedPreset = preset
                                    selectedRows = emptySet()
                                }
                            },
                            shape = PillShape,
                            color = if (active) scheme.primaryContainer else scheme.surfaceContainerHigh,
                            contentColor = if (active) scheme.onPrimaryContainer else scheme.onSurface,
                            modifier = Modifier.height(36.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Fine-grained Row Selector whenever a Kana Scope is active!
                if (selectedPreset.isKanaScope && availableRows.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = scheme.surfaceContainerHigh.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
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
                                    text = if (effectiveScope.selectedRowGroups.isEmpty()) {
                                        "按行细分（当前：全部 ${availableRows.size} 行 / $selectedKanaCount 字）"
                                    } else {
                                        "已勾选 ${effectiveScope.selectedRowGroups.size} 行（共 $selectedKanaCount 字）"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface
                                )
                            }

                            // Quick row-subset helpers (Front 5 rows / Back rows / Weak rows / All)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        view.performLightTickHaptic()
                                        selectedRows = emptySet()
                                    },
                                    shape = PillShape,
                                    color = if (effectiveScope.selectedRowGroups.isEmpty()) scheme.secondaryContainer else scheme.surfaceContainerLowest,
                                    contentColor = if (effectiveScope.selectedRowGroups.isEmpty()) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                                ) {
                                    Text("全部行", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                                if (selectedPreset.kanaCategory == "SEION") {
                                    val front5 = setOf("あ行", "か行", "さ行", "た行", "な行")
                                    val backRows = setOf("は行", "ま行", "や行", "ら行", "わ行", "拨音")
                                    Surface(
                                        onClick = {
                                            view.performLightTickHaptic()
                                            selectedRows = front5
                                        },
                                        shape = PillShape,
                                        color = if (effectiveScope.selectedRowGroups == front5) scheme.secondaryContainer else scheme.surfaceContainerLowest,
                                        contentColor = if (effectiveScope.selectedRowGroups == front5) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                                    ) {
                                        Text("前半 あ~な行", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                    Surface(
                                        onClick = {
                                            view.performLightTickHaptic()
                                            selectedRows = backRows
                                        },
                                        shape = PillShape,
                                        color = if (effectiveScope.selectedRowGroups == backRows) scheme.secondaryContainer else scheme.surfaceContainerLowest,
                                        contentColor = if (effectiveScope.selectedRowGroups == backRows) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                                    ) {
                                        Text("后半 は~ん行", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                }
                                // Quick select rows containing unmastered or lapsed kana
                                val weakRowSet = availableRows.filter { (_, list) ->
                                    list.any { k ->
                                        val tid = if (selectedPreset.useKatakana) KanaPacingPlanner.kataCardId(k.stableId) else k.stableId
                                        val st = fsrsMap[tid]
                                        st != null && (!KanaPacingPlanner.isMastered(st.stability) || st.lapses >= 1)
                                    }
                                }.map { it.first }.toSet()
                                if (weakRowSet.isNotEmpty()) {
                                    Surface(
                                        onClick = {
                                            view.performLightTickHaptic()
                                            selectedRows = weakRowSet
                                        },
                                        shape = PillShape,
                                        color = if (effectiveScope.selectedRowGroups == weakRowSet) scheme.tertiaryContainer else scheme.surfaceContainerLowest,
                                        contentColor = if (effectiveScope.selectedRowGroups == weakRowSet) scheme.onTertiaryContainer else scheme.tertiary
                                    ) {
                                        Text("只选薄弱行 (${weakRowSet.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                }
                            }

                            // Individual Row Multi-Select Chips with real kana preview + mastery count
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableRows.forEach { (rowName, list) ->
                                    val isPicked = rowName in effectiveScope.selectedRowGroups
                                    val preview = list.take(3).joinToString("") {
                                        if (selectedPreset.useKatakana) it.katakana else it.hiragana
                                    }
                                    val masteredCnt = list.count { k ->
                                        val tid = if (selectedPreset.useKatakana) KanaPacingPlanner.kataCardId(k.stableId) else k.stableId
                                        KanaPacingPlanner.isMastered(fsrsMap[tid]?.stability ?: 0.0)
                                    }
                                    Surface(
                                        onClick = {
                                            view.performLightTickHaptic()
                                            selectedRows = if (isPicked) selectedRows - rowName else selectedRows + rowName
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isPicked) scheme.primary else scheme.surfaceContainerLowest,
                                        contentColor = if (isPicked) scheme.onPrimary else scheme.onSurface
                                    ) {
                                        Text(
                                            text = "$rowName $preview ($masteredCnt/${list.size})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Group 3: Direct JLPT Level Vocab
                Text("JLPT 词库专项", style = MaterialTheme.typography.labelLarge, color = scheme.primary, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf(
                        DailyScopePreset.VOCAB_N5,
                        DailyScopePreset.VOCAB_N4,
                        DailyScopePreset.VOCAB_N3,
                        DailyScopePreset.VOCAB_N2,
                        DailyScopePreset.VOCAB_N1
                    ).forEach { preset ->
                        val active = selectedPreset == preset
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                selectedPreset = if (active) DailyScopePreset.AUTO else preset
                                selectedRows = emptySet()
                            },
                            shape = PillShape,
                            color = if (active) scheme.primaryContainer else scheme.surfaceContainerHigh,
                            contentColor = if (active) scheme.onPrimaryContainer else scheme.onSurface,
                            modifier = Modifier.height(34.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = preset.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Pace Safety Switch: "暂不加新字/新词（仅巩固回炉）"
                if (selectedPreset != DailyScopePreset.DUE_ONLY && selectedPreset != DailyScopePreset.WEAK_ONLY) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = scheme.surfaceContainerHigh.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "暂不加新字/新词（仅巩固回炉）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "觉得进度太快时打开：只练所选范围里的已学与薄弱项",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = reviewOnlyNoNew,
                                onCheckedChange = {
                                    view.performLightTickHaptic()
                                    reviewOnlyNoNew = it
                                }
                            )
                        }
                    }
                }
            }

            // Bottom Action Bar: Save Only | Save & Start Immediately!
            val saveOnlyInteraction = remember { MutableInteractionSource() }
            val startInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Surface(
                    onClick = {
                        view.performLightTickHaptic()
                        sheetScope.launch { sheetState.hide() }.invokeOnCompletion {
                            onSaveOnly(effectiveScope)
                        }
                    },
                    interactionSource = saveOnlyInteraction,
                    shape = rememberM3HorizontalMorphingShape(0, 2, saveOnlyInteraction, outerCorner = 24.dp, innerCorner = 6.dp),
                    color = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface,
                    modifier = Modifier
                        .weight(0.85f)
                        .height(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("仅保存范围", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    onClick = {
                        view.performLightTickHaptic()
                        sheetScope.launch { sheetState.hide() }.invokeOnCompletion {
                            onSaveAndStart(effectiveScope)
                        }
                    },
                    interactionSource = startInteraction,
                    shape = rememberM3HorizontalMorphingShape(1, 2, startInteraction, outerCorner = 24.dp, innerCorner = 6.dp),
                    color = scheme.primary,
                    contentColor = scheme.onPrimary,
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(KotobaIcons.PlayArrowOutlined, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (effectiveScope.isCustom) "保存并立刻开练" else "按默认智能推进开练",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
