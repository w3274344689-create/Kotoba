package com.kotoba.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.prefs.DarkModeOption
import com.kotoba.app.data.prefs.MemoryPace
import com.kotoba.app.data.prefs.StudyGoal
import com.kotoba.app.data.prefs.UserSettings
import com.kotoba.app.data.progress.FsrsCardEntity
import com.kotoba.app.data.progress.ReviewLogEntity
import com.kotoba.app.domain.audio.AudioPackId
import com.kotoba.app.domain.audio.OfflineAudioStorage
import com.kotoba.app.domain.audio.OfflineStorageStats
import com.kotoba.app.domain.audio.PackDownloadProgress
import com.kotoba.app.domain.audio.TtsStatus
import com.kotoba.app.domain.goshuin.GoshuinSeal
import com.kotoba.app.domain.recall.KanaMasterySnapshot
import com.kotoba.app.ui.components.GoshuinSquareHankoPreview
import com.kotoba.app.ui.components.GoshuinStampArtwork
import com.kotoba.app.ui.components.GoshuinStampBadge
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.MiniThemeSwatchButton
import com.kotoba.app.ui.share.ShareTemplate
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.KotobaThemeSeed
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.m3HorizontalSegmentedShape
import com.kotoba.app.ui.theme.m3SegmentedShape
import com.kotoba.app.ui.theme.performConfirmHaptic
import com.kotoba.app.ui.theme.performLightTickHaptic
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val PillShape = RoundedCornerShape(999.dp)
private val HeroShape28 = RoundedCornerShape(28.dp)
private val BentoShape22 = RoundedCornerShape(22.dp)
private val BentoSubShape18 = RoundedCornerShape(18.dp)
private val BadgeShape9 = RoundedCornerShape(9.dp)
private val ModeChipShape10 = RoundedCornerShape(10.dp)
private val SegTop22 = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val SegBottom22 = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 22.dp, bottomEnd = 22.dp)

private enum class InsightsSubTab(val label: String) {
    INSIGHTS("成长洞察"),
    SETTINGS("偏好设置")
}

@Immutable
private data class DayActivitySummary(
    val daysAgo: Int,
    val month: Int,
    val dayOfMonth: Int,
    val weekdayLabel: String,
    val reviewCount: Int,
    val goodCount: Int
) {
    val recallRatePct: Int?
        get() = if (reviewCount <= 0) null else ((goodCount * 100f) / reviewCount).roundToInt()
}

@Immutable
private data class InsightsBehaviorAnalytics(
    val days30: List<DayActivitySummary>,
    val activeDays30: Int,
    val recall7dPct: Int?,
    val reviews7d: Int,
    val studyPeriodHint: String,
    val modeListenPct: Int,
    val modeReadPct: Int,
    val modeWritePct: Int,
    val modeDecodePct: Int,
    val hasModeBreakdown: Boolean
)

@Immutable
private data class ForecastDayBucket(
    val label: String,
    val dueCount: Int,
    val isToday: Boolean
)

private data class GoshuinChapter(
    val title: String,
    val sealIds: List<String>
)

private val GoshuinChapters = listOf(
    GoshuinChapter("一 · 启程与假名", listOf("kotoba_origin", "first_sound", "kana_complete")),
    GoshuinChapter("二 · 日课修持", listOf("streak_3", "streak_7", "streak_30")),
    GoshuinChapter("三 · 词海进阶", listOf("vocab_100", "vocab_500", "vocab_1000")),
    GoshuinChapter("四 · 艺道破境", listOf("dojo_master", "lyrics_poet", "n5_conquer"))
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    allStates: List<FsrsCardEntity>,
    recentLogs: List<ReviewLogEntity>,
    jlptStages: List<JlptStageProgress>,
    goshuinSeals: List<GoshuinSeal>,
    activeSealId: String,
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
    kanaSnapshot: KanaMasterySnapshot = KanaMasterySnapshot(46, 0, 25, 0, 33, 0, 0, 46, 0, 58, 0, 0),
    masteredVocabCount: Int = 0,
    todayReviewCount: Int = 0,
    onSelectGoshuinSeal: (GoshuinSeal) -> Unit,
    onUpdateStudyGoal: (StudyGoal) -> Unit,
    onUpdateMemoryPace: (MemoryPace) -> Unit = {},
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
    onOpenAppearance: () -> Unit = {},
    onOpenShareStreak: () -> Unit,
    onOpenShareWithTemplate: (ShareTemplate) -> Unit = { onOpenShareStreak() },
    onNavigateForSealAction: (GoshuinSeal) -> Unit = {}
) {
    val view = LocalView.current
    val sheetScope = rememberCoroutineScope()
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val nativeFling = rememberNativeAndroidFlingBehavior()

    var activeSubTab by remember { mutableStateOf(InsightsSubTab.INSIGHTS) }
    var inspectingSeal by remember { mutableStateOf<GoshuinSeal?>(null) }
    var showFullGoshuinBook by remember { mutableStateOf(false) }

    val insightsScrollState = rememberScrollState()
    val settingsScrollState = rememberScrollState()

    val vermilionColor = remember(scheme.primary, atmosphere.isDark) {
        Color(GoshuinStampArtwork.harmonizedVermilionArgb(scheme.primary.toArgb(), atmosphere.isDark))
    }
    val washiSurface = if (atmosphere.isDark) scheme.surfaceContainerLow else scheme.surfaceContainerLowest

    // Stability breakdown using LEARNED cards denominator (fixes 8,258 denominator trap!)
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
    val learnedTotal = stableCount + consolidatingCount + weakCount

    // 30-day streak & review analytics from SQLite review_logs
    val (_, streakDays, total30dReviews) = remember(recentLogs) {
        computeHeatmapStats(recentLogs, days = 30)
    }
    val analytics = remember(recentLogs) {
        computeBehaviorAnalytics(recentLogs)
    }
    val forecast7d = remember(allStates) {
        compute7DayForecast(allStates)
    }

    val activeSeal = remember(goshuinSeals, activeSealId) {
        goshuinSeals.firstOrNull { it.id == activeSealId && it.unlocked }
            ?: goshuinSeals.firstOrNull { it.unlocked }
            ?: goshuinSeals.firstOrNull()
    }
    val unlockedSeals = remember(goshuinSeals) { goshuinSeals.filter { it.unlocked } }
    val nextClosestSeal = remember(goshuinSeals) {
        goshuinSeals
            .filter { !it.unlocked }
            .sortedWith(
                compareByDescending<GoshuinSeal> { (it.target - it.current) == 1 }
                    .thenByDescending { it.progressFraction }
                    .thenBy { it.target - it.current }
            )
            .firstOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // ==================== TOP MASTHEAD (Aligned 100% with TodayScreen) ====================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Serif Anchor 1/4: Page wordmark
                Text(
                    text = "洞察",
                    fontFamily = FontFamily.Serif,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    letterSpacing = 1.0.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(PillShape)
                        .background(scheme.secondaryContainer)
                        .clickable {
                            view.performLightTickHaptic()
                            activeSubTab = InsightsSubTab.SETTINGS
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = settings.studyGoal.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSecondaryContainer,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniThemeSwatchButton(
                    onClick = {
                        view.performLightTickHaptic()
                        onOpenAppearance()
                    }
                )
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(PillShape)
                        .background(scheme.surfaceContainer)
                        .clickable {
                            view.performLightTickHaptic()
                            onOpenShareStreak()
                        }
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        KotobaIcons.ShareOutlined,
                        contentDescription = "制作藏书票海报",
                        tint = scheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "藏书票",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // ==================== M3 EXPRESSIVE DUAL-TRACK SEGMENTED SWITCHER ====================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp)
                .height(42.dp)
                .background(scheme.surfaceContainer, PillShape)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            InsightsSubTab.entries.forEach { tab ->
                val selected = activeSubTab == tab
                val pillBg by animateColorAsState(
                    targetValue = when {
                        selected && atmosphere.isDark -> scheme.primaryContainer
                        selected -> scheme.surfaceContainerLowest
                        else -> Color.Transparent
                    },
                    animationSpec = tween(160),
                    label = "insightsSubTabBg"
                )
                val pillFg = when {
                    selected && atmosphere.isDark -> scheme.onPrimaryContainer
                    selected -> scheme.onSurface
                    else -> scheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(PillShape)
                        .background(pillBg)
                        .clickable {
                            if (activeSubTab != tab) {
                                view.performLightTickHaptic()
                                activeSubTab = tab
                            }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = pillFg,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (tab == InsightsSubTab.SETTINGS && downloadProgress != null) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(scheme.primary, CircleShape)
                        )
                    }
                }
            }
        }

        // ==================== DUAL-TRACK BODY (Zero AnimatedContent Compositing Overhead!) ====================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (activeSubTab) {
                InsightsSubTab.INSIGHTS -> {
                    InsightsJournalTab(
                        scrollState = insightsScrollState,
                        nativeFling = nativeFling,
                        streakDays = streakDays,
                        total30dReviews = total30dReviews,
                        todayReviewCount = todayReviewCount,
                        analytics = analytics,
                        forecast7d = forecast7d,
                        stableCount = stableCount,
                        consolidatingCount = consolidatingCount,
                        weakCount = weakCount,
                        learnedTotal = learnedTotal,
                        kanaSnapshot = kanaSnapshot,
                        masteredVocabCount = masteredVocabCount,
                        jlptStages = jlptStages,
                        settings = settings,
                        bookmarkCount = bookmarkCount,
                        weakVocabCount = weakVocabCount,
                        activeSeal = activeSeal,
                        unlockedSeals = unlockedSeals,
                        totalSealsCount = goshuinSeals.size,
                        nextClosestSeal = nextClosestSeal,
                        vermilionColor = vermilionColor,
                        washiSurface = washiSurface,
                        onInspectSeal = { inspectingSeal = it },
                        onOpenFullGoshuinBook = { showFullGoshuinBook = true },
                        onStartWeakWordsSession = onStartWeakWordsSession,
                        onStartBookmarkSession = onStartBookmarkSession,
                        onJumpToSettings = { activeSubTab = InsightsSubTab.SETTINGS }
                    )
                }

                InsightsSubTab.SETTINGS -> {
                    InsightsSettingsTab(
                        scrollState = settingsScrollState,
                        nativeFling = nativeFling,
                        settings = settings,
                        jlptStages = jlptStages,
                        totalKanaCount = totalKanaCount,
                        ttsStatus = ttsStatus,
                        ttsEngineLabel = ttsEngineLabel,
                        cachedAudioCount = cachedAudioCount,
                        storageStats = storageStats,
                        downloadProgress = downloadProgress,
                        isDark = atmosphere.isDark,
                        onUpdateStudyGoal = onUpdateStudyGoal,
                        onUpdateMemoryPace = onUpdateMemoryPace,
                        onUpdateDailyNewLimit = onUpdateDailyNewLimit,
                        onUpdateRetention = onUpdateRetention,
                        onUpdateDarkMode = onUpdateDarkMode,
                        onUpdateAutoSpeak = onUpdateAutoSpeak,
                        onUpdateSlowSpeech = onUpdateSlowSpeech,
                        onUpdatePreferOnlineAudio = onUpdatePreferOnlineAudio,
                        onDownloadAudioPack = onDownloadAudioPack,
                        onCancelAudioDownload = onCancelAudioDownload,
                        onDeleteAudioPack = onDeleteAudioPack,
                        onOpenTtsSettings = onOpenTtsSettings,
                        onRetryTts = onRetryTts,
                        onClearAudioCache = onClearAudioCache,
                        onTestSpeak = onTestSpeak,
                        onExportBackup = onExportBackup,
                        onImportBackup = onImportBackup,
                        onOpenAppearance = onOpenAppearance
                    )
                }
            }
        }
    }

    // ==================== FULL 4-CHAPTER GOSHUIN FOLIO SHEET ====================
    if (showFullGoshuinBook) {
        val bookSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFullGoshuinBook = false },
            sheetState = bookSheetState,
            containerColor = scheme.surface
        ) {
            FullGoshuinBookSheetContent(
                seals = goshuinSeals,
                activeSealId = activeSealId,
                vermilionColor = vermilionColor,
                washiSurface = washiSurface,
                onSelectSealForInspection = { seal ->
                    sheetScope.launch { bookSheetState.hide() }.invokeOnCompletion {
                        showFullGoshuinBook = false
                        inspectingSeal = seal
                    }
                }
            )
        }
    }

    // ==================== ARTISAN GOSHUIN APPRECIATION SHEET ====================
    inspectingSeal?.let { seal ->
        val appreciationSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isActive = seal.unlocked && seal.id == activeSealId
        ModalBottomSheet(
            onDismissRequest = { inspectingSeal = null },
            sheetState = appreciationSheetState,
            containerColor = scheme.surface
        ) {
            GoshuinAppreciationSheetContent(
                seal = seal,
                isActive = isActive,
                vermilionColor = vermilionColor,
                washiSurface = washiSurface,
                onEquipSeal = {
                    onSelectGoshuinSeal(seal)
                },
                onCreatePoster = {
                    onSelectGoshuinSeal(seal)
                    val targetTemplate = templateForSeal(seal)
                    sheetScope.launch { appreciationSheetState.hide() }.invokeOnCompletion {
                        inspectingSeal = null
                        onOpenShareWithTemplate(targetTemplate)
                    }
                },
                onGoPractice = {
                    sheetScope.launch { appreciationSheetState.hide() }.invokeOnCompletion {
                        inspectingSeal = null
                        onNavigateForSealAction(seal)
                    }
                }
            )
        }
    }
}

// =================================================================================================
// TAB 0: 成长洞察 · 言叶手账与藏书阁 (Ultra-flat zero-clip RenderThread architecture for 120Hz!)
// =================================================================================================
@Composable
private fun InsightsJournalTab(
    scrollState: ScrollState,
    nativeFling: FlingBehavior,
    streakDays: Int,
    total30dReviews: Int,
    todayReviewCount: Int,
    analytics: InsightsBehaviorAnalytics,
    forecast7d: List<ForecastDayBucket>,
    stableCount: Int,
    consolidatingCount: Int,
    weakCount: Int,
    learnedTotal: Int,
    kanaSnapshot: KanaMasterySnapshot,
    masteredVocabCount: Int,
    jlptStages: List<JlptStageProgress>,
    settings: UserSettings,
    bookmarkCount: Int,
    weakVocabCount: Int,
    activeSeal: GoshuinSeal?,
    unlockedSeals: List<GoshuinSeal>,
    totalSealsCount: Int,
    nextClosestSeal: GoshuinSeal?,
    vermilionColor: Color,
    washiSurface: Color,
    onInspectSeal: (GoshuinSeal) -> Unit,
    onOpenFullGoshuinBook: () -> Unit,
    onStartWeakWordsSession: () -> Unit,
    onStartBookmarkSession: () -> Unit,
    onJumpToSettings: () -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme

    var userRangeOverride by remember { mutableStateOf<Boolean?>(null) }
    val showSevenDay = userRangeOverride ?: (analytics.activeDays30 < 10 && streakDays < 7)
    var inspectedDayIndex by remember { mutableIntStateOf(-1) }
    var expandAllJlpt by remember { mutableStateOf(false) }

    val totalMasteredItems = kanaSnapshot.masteredHiragana + kanaSnapshot.masteredKatakana + masteredVocabCount
    val showKanaSection = settings.studyGoal == StudyGoal.KANA_AND_N5 ||
        kanaSnapshot.masteredHiragana < kanaSnapshot.totalHiragana
    val lunarMonth = remember { japaneseLunarMonthLabel() }
    val cookieBgColor = scheme.surfaceContainerLowest.copy(alpha = 0.82f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState, flingBehavior = nativeFling)
            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        // ==================== MODULE A: 修行轨迹 Hero (Flat background, zero Surface clip bloat) ====================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(scheme.primaryContainer, HeroShape28)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top meta chip + [7日 | 30日] toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(scheme.surfaceContainerLowest.copy(alpha = 0.78f), PillShape)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "$lunarMonth · 近30天活跃 ${analytics.activeDays30} 天",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onPrimaryContainer,
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier
                        .background(scheme.surfaceContainerLowest.copy(alpha = 0.45f), PillShape)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(true to "7日", false to "30日").forEach { (isSeven, label) ->
                        val picked = showSevenDay == isSeven
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(if (picked) scheme.surfaceContainerLowest.copy(alpha = 0.92f) else Color.Transparent)
                                .clickable {
                                    view.performLightTickHaptic()
                                    userRangeOverride = isSeven
                                    inspectedDayIndex = -1
                                }
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                color = if (picked) scheme.primary else scheme.onPrimaryContainer.copy(alpha = 0.76f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Main KPI + Active Vermilion Hanko Cookie Medallion (drawWithCache fill -> ZERO stencil path clipping!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Serif Anchor 2/4: Big streak numeral
                        Text(
                            text = "$streakDays",
                            fontFamily = FontFamily.Serif,
                            fontSize = 48.sp,
                            lineHeight = 50.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary,
                            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = "天连续修行",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    val insightLine = when {
                        analytics.recall7dPct != null && analytics.reviews7d >= 5 ->
                            "近7日一次回忆率 ${analytics.recall7dPct}% · ${analytics.studyPeriodHint}"
                        total30dReviews > 0 ->
                            "今日已巩固 $todayReviewCount 次 · 近30天累计 $total30dReviews 次"
                        else ->
                            "开始今日练习，点亮你的第一枚修行印迹"
                    }
                    Text(
                        text = insightLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (activeSeal != null) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .drawWithCache {
                                val cookiePath = buildCookiePath(size, lobes = 10, amplitudeFraction = 0.075f)
                                onDrawBehind {
                                    drawPath(path = cookiePath, color = cookieBgColor)
                                }
                            }
                            .clip(CircleShape)
                            .clickable {
                                view.performLightTickHaptic()
                                onInspectSeal(activeSeal)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        GoshuinSquareHankoPreview(
                            seal = activeSeal,
                            size = 38.dp
                        )
                    }
                }
            }

            // Embedded Adaptive Heatmap / 7-Day Stamp Tray (Zero nested Surface!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceContainerLowest.copy(alpha = 0.56f), BentoSubShape18)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showSevenDay) {
                    val days7 = analytics.days30.takeLast(7)
                    val active7 = days7.count { it.reviewCount > 0 }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "本周七日修持印迹",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onPrimaryContainer
                        )
                        Text(
                            text = "已点亮 $active7 / 7 天",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = scheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        days7.forEachIndexed { idx, day ->
                            val globalIdx = analytics.days30.size - 7 + idx
                            val isToday = day.daysAgo == 0
                            val isStamped = day.reviewCount > 0
                            val isSelected = inspectedDayIndex == globalIdx
                            val ringColor = if (isStamped) scheme.surfaceContainerLowest.copy(alpha = 0.72f) else scheme.primary
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clickable {
                                        view.performLightTickHaptic()
                                        inspectedDayIndex = if (isSelected) -1 else globalIdx
                                    }
                                    .padding(horizontal = 3.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isToday) "今" else day.weekdayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday) scheme.primary else scheme.onPrimaryContainer.copy(alpha = 0.68f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(31.dp)
                                        .background(
                                            when {
                                                isStamped -> scheme.primary
                                                isSelected -> scheme.primary.copy(alpha = 0.22f)
                                                else -> scheme.onPrimaryContainer.copy(alpha = 0.09f)
                                            },
                                            CircleShape
                                        )
                                        .drawBehind {
                                            if (isToday || isSelected) {
                                                drawCircle(
                                                    color = ringColor,
                                                    radius = size.minDimension * 0.45f,
                                                    style = Stroke(width = 1.5.dp.toPx())
                                                )
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isStamped) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = scheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "${day.dayOfMonth}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontSize = 10.sp,
                                            color = scheme.onPrimaryContainer.copy(alpha = 0.56f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Single-Canvas 30-day heatmap (1 node instead of 30 clipped/clickable Boxes -> < 0.04ms!)
                    SingleCanvas30DayHeatmap(
                        days30 = analytics.days30,
                        selectedIndex = inspectedDayIndex,
                        emptyColor = scheme.onPrimaryContainer.copy(alpha = 0.09f),
                        primaryColor = scheme.primary,
                        ringOnDarkColor = scheme.surfaceContainerLowest.copy(alpha = 0.85f),
                        onTapDay = { idx ->
                            view.performLightTickHaptic()
                            inspectedDayIndex = if (inspectedDayIndex == idx) -1 else idx
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "30日前",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onPrimaryContainer.copy(alpha = 0.62f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("少", style = MaterialTheme.typography.labelSmall, color = scheme.onPrimaryContainer.copy(alpha = 0.58f))
                            listOf(
                                scheme.onPrimaryContainer.copy(alpha = 0.11f),
                                scheme.primary.copy(alpha = 0.32f),
                                scheme.primary.copy(alpha = 0.64f),
                                scheme.primary
                            ).forEach { tone ->
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(tone, RoundedCornerShape(3.dp))
                                )
                            }
                            Text("多", style = MaterialTheme.typography.labelSmall, color = scheme.onPrimaryContainer.copy(alpha = 0.58f))
                        }
                        Text(
                            text = "今日",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary
                        )
                    }
                }

                val inspected = analytics.days30.getOrNull(inspectedDayIndex)
                if (inspected != null) {
                    val dateLabel = if (inspected.daysAgo == 0) {
                        "今日 (${inspected.month}月${inspected.dayOfMonth}日)"
                    } else {
                        "${inspected.month}月${inspected.dayOfMonth}日 · 周${inspected.weekdayLabel}"
                    }
                    val detailText = if (inspected.reviewCount > 0) {
                        val pctPart = inspected.recallRatePct?.let { " · 一次记住 $it%" } ?: ""
                        "$dateLabel：巩固 ${inspected.reviewCount} 次$pctPart"
                    } else {
                        "$dateLabel：暂未留下修行记录"
                    }
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = scheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // ==================== MODULE B: 2×2 ASYMMETRIC BENTO DATA TILES ====================
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left static tile (pure background, zero Surface RenderNode!)
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .height(106.dp)
                        .background(scheme.surfaceContainer, BentoShape22)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(scheme.secondaryContainer, BadgeShape9),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (showKanaSection) "あ" else "N${settings.studyGoal.jlptLevel ?: 5}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = "累计掌握",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Serif Anchor 3/4: Mastered total numeral
                        Text(
                            text = "$totalMasteredItems",
                            fontFamily = FontFamily.Serif,
                            fontSize = 31.sp,
                            lineHeight = 33.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = "项",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Text(
                        text = "假名 ${kanaSnapshot.masteredHiragana}/${kanaSnapshot.totalHiragana} · 词汇 $masteredVocabCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val hasWeak = weakVocabCount > 0
                val weakBg = if (hasWeak) scheme.errorContainer else scheme.surfaceContainer
                val weakFg = if (hasWeak) scheme.onErrorContainer else scheme.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .height(106.dp)
                        .clip(BentoShape22)
                        .background(weakBg)
                        .clickable {
                            view.performLightTickHaptic()
                            onStartWeakWordsSession()
                        }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "薄弱错题",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = weakFg
                        )
                        Icon(
                            KotobaIcons.EditNoteOutlined,
                            contentDescription = null,
                            tint = weakFg,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (weakVocabCount > 99) "99+" else "$weakVocabCount",
                            fontFamily = FontFamily.Serif,
                            fontSize = 31.sp,
                            lineHeight = 33.sp,
                            fontWeight = FontWeight.Bold,
                            color = weakFg,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = if (hasWeak) "题待清" else "已清空",
                            style = MaterialTheme.typography.labelSmall,
                            color = weakFg,
                            modifier = Modifier.padding(bottom = 4.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            // Row 2: Dual 50/50 Action Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clip(BentoSubShape18)
                        .background(scheme.surfaceContainer)
                        .clickable {
                            view.performLightTickHaptic()
                            if (bookmarkCount > 0) onStartBookmarkSession()
                        }
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        KotobaIcons.BookmarkOutlined,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "生词本 · $bookmarkCount",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = if (bookmarkCount > 0) "点此专项复习" else "词卡点星收藏",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clip(BentoSubShape18)
                        .background(scheme.surfaceContainer)
                        .clickable {
                            view.performLightTickHaptic()
                            onJumpToSettings()
                        }
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        KotobaIcons.TuneOutlined,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "每轮 ${settings.dailyNewLimit} 词",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = "${(settings.targetRetention * 100).roundToInt()}% · ${settings.memoryPace.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // ==================== MODULE C: 和纸「御朱印匣」精选陈列 ====================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(washiSurface, HeroShape28)
        ) {
            Text(
                text = "印\n帖",
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = scheme.onSurfaceVariant.copy(alpha = 0.26f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp, end = 16.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 22.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "和风御朱印帖",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        Box(
                            modifier = Modifier
                                .background(scheme.secondaryContainer, PillShape)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "已集 ${unlockedSeals.size} / $totalSealsCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(PillShape)
                            .clickable {
                                view.performLightTickHaptic()
                                onOpenFullGoshuinBook()
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "翻阅全册",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary
                        )
                        Icon(
                            KotobaIcons.ChevronRightOutlined,
                            contentDescription = "翻阅全部 12 枚御朱印",
                            tint = scheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Curated Unlocked Gallery directly on clean Washi paper
                if (unlockedSeals.size <= 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        unlockedSeals.forEach { seal ->
                            WashiSealCell(
                                seal = seal,
                                isActive = seal.id == activeSeal?.id,
                                vermilionColor = vermilionColor,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    view.performLightTickHaptic()
                                    onInspectSeal(seal)
                                }
                            )
                        }
                        if (unlockedSeals.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(unlockedSeals, key = { it.id }) { seal ->
                            WashiSealCell(
                                seal = seal,
                                isActive = seal.id == activeSeal?.id,
                                vermilionColor = vermilionColor,
                                modifier = Modifier.width(96.dp),
                                onClick = {
                                    view.performLightTickHaptic()
                                    onInspectSeal(seal)
                                }
                            )
                        }
                    }
                }

                // Goal-Gradient Spotlight Strip: Closest-to-Unlock Next Seal
                if (nextClosestSeal != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(BentoSubShape18)
                            .background(scheme.surfaceContainer.copy(alpha = 0.72f))
                            .clickable {
                                view.performLightTickHaptic()
                                onInspectSeal(nextClosestSeal)
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GoshuinStampBadge(
                            seal = nextClosestSeal,
                            size = 50.dp,
                            showProgressArc = true
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "即将点亮 · ${nextClosestSeal.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .background(scheme.primaryContainer, PillShape)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${nextClosestSeal.current}/${nextClosestSeal.target}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onPrimaryContainer,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Text(
                                text = buildNextSealMotivationText(nextClosestSeal),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            KotobaIcons.ChevronRightOutlined,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // ==================== MODULE D: FSRS 记忆稳固度 & 阶段图谱 (M3 Connected 2-Part) ====================
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // Segment 0: FSRS Stability + 7-Day Forecast + Mode Balance (Zero clip/Surface bloat!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceContainer, SegTop22)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FSRS-5 记忆稳固结构",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "已学 $learnedTotal 项",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Single-Canvas 3-segment stacked bar (ZERO animateFloatAsState, ZERO clip!)
                FsrsStackedStabilityBar(
                    stableCount = stableCount,
                    consolidatingCount = consolidatingCount,
                    weakCount = weakCount
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val denom = learnedTotal.coerceAtLeast(1)
                    StabilityLegendItem(
                        dotColor = scheme.primary,
                        label = "长期稳定",
                        value = "$stableCount · ${(stableCount * 100f / denom).roundToInt()}%"
                    )
                    StabilityLegendItem(
                        dotColor = scheme.tertiary,
                        label = "主动巩固",
                        value = "$consolidatingCount · ${(consolidatingCount * 100f / denom).roundToInt()}%"
                    )
                    StabilityLegendItem(
                        dotColor = scheme.error.copy(alpha = 0.78f),
                        label = "初学薄弱",
                        value = "$weakCount · ${(weakCount * 100f / denom).roundToInt()}%"
                    )
                }

                // Single-Canvas 7-Day Review Forecast bars (replaces 21 nested/clipped Boxes!)
                if (learnedTotal > 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "未来 7 日待复习负荷",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = "共 ${forecast7d.sumOf { it.dueCount }} 项到期",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            forecast7d.forEach { bucket ->
                                Text(
                                    text = if (bucket.dueCount > 0) "${bucket.dueCount}" else "·",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center,
                                    color = if (bucket.isToday) scheme.primary else scheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        ForecastBarsCanvas(
                            buckets = forecast7d,
                            primaryColor = scheme.primary,
                            idleColor = scheme.onSurfaceVariant.copy(alpha = 0.12f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            forecast7d.forEach { bucket ->
                                Text(
                                    text = bucket.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (bucket.isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (bucket.isToday) scheme.primary else scheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (analytics.hasModeBreakdown) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "听辨" to analytics.modeListenPct,
                            "认读" to analytics.modeReadPct,
                            "默写" to analytics.modeWritePct,
                            "拼词" to analytics.modeDecodePct
                        ).forEach { (label, pct) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(washiSurface.copy(alpha = 0.72f), ModeChipShape10)
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Segment 1: Stage Mastery Map (Zero-clip Canvas bars!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceContainer, SegBottom22)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showKanaSection) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "五十音筑基进度",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "平假名 ${kanaSnapshot.masteredHiragana}/${kanaSnapshot.totalHiragana}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = scheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    StageProgressBarRow(
                        badge = "清",
                        title = "平假名清音",
                        valueLabel = "${kanaSnapshot.hiraSeionMastered}/${kanaSnapshot.hiraSeionTotal}",
                        fraction = kanaSnapshot.hiraSeionMastered.toFloat() / kanaSnapshot.hiraSeionTotal.coerceAtLeast(1)
                    )
                    StageProgressBarRow(
                        badge = "浊",
                        title = "浊音 · 半浊音",
                        valueLabel = "${kanaSnapshot.hiraDakuonMastered}/${kanaSnapshot.hiraDakuonTotal}",
                        fraction = kanaSnapshot.hiraDakuonMastered.toFloat() / kanaSnapshot.hiraDakuonTotal.coerceAtLeast(1)
                    )
                    StageProgressBarRow(
                        badge = "拗",
                        title = "平假名拗音",
                        valueLabel = "${kanaSnapshot.hiraYouonMastered}/${kanaSnapshot.hiraYouonTotal}",
                        fraction = kanaSnapshot.hiraYouonMastered.toFloat() / kanaSnapshot.hiraYouonTotal.coerceAtLeast(1)
                    )
                    StageProgressBarRow(
                        badge = "片",
                        title = "片假名全量",
                        valueLabel = "${kanaSnapshot.masteredKatakana}/${kanaSnapshot.totalKatakana}",
                        fraction = kanaSnapshot.masteredKatakana.toFloat() / kanaSnapshot.totalKatakana.coerceAtLeast(1)
                    )

                    Spacer(Modifier.height(2.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "JLPT 分级词库",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    if (showKanaSection) {
                        Text(
                            text = if (expandAllJlpt) "收起远期等级" else "展开 N4–N1",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary,
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable {
                                    view.performLightTickHaptic()
                                    expandAllJlpt = !expandAllJlpt
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                val targetLevel = settings.studyGoal.jlptLevel ?: 5
                val displayedStages = if (showKanaSection && !expandAllJlpt) {
                    jlptStages.filter { it.level == targetLevel || it.mastered > 0 }.ifEmpty { jlptStages.take(1) }
                } else {
                    jlptStages
                }
                displayedStages.forEach { st ->
                    val frac = if (st.total > 0) st.mastered.toFloat() / st.total else 0f
                    StageProgressBarRow(
                        badge = "N${st.level}",
                        title = st.title,
                        valueLabel = "${st.mastered}/${st.total}",
                        fraction = frac,
                        highlightTag = if (st.level == targetLevel) "主攻" else null
                    )
                }
            }
        }
    }
}

// =================================================================================================
// TAB 1: 偏好设置 · 4 组整洁 M3 连接式设置（无冗余 Surface / 无按压重组）
// =================================================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InsightsSettingsTab(
    scrollState: ScrollState,
    nativeFling: FlingBehavior,
    settings: UserSettings,
    jlptStages: List<JlptStageProgress>,
    totalKanaCount: Int,
    ttsStatus: TtsStatus,
    ttsEngineLabel: String,
    cachedAudioCount: Int,
    storageStats: OfflineStorageStats,
    downloadProgress: PackDownloadProgress?,
    isDark: Boolean,
    onUpdateStudyGoal: (StudyGoal) -> Unit,
    onUpdateMemoryPace: (MemoryPace) -> Unit,
    onUpdateDailyNewLimit: (Int) -> Unit,
    onUpdateRetention: (Double) -> Unit,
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
    onOpenAppearance: () -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val innerChipSurface = if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest.copy(alpha = 0.86f)
    var packsExpanded by remember { mutableStateOf(downloadProgress != null) }
    val showPacksList = packsExpanded || downloadProgress != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState, flingBehavior = nativeFling)
            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. 学习计划与记忆算法 (2-part Connected Group)
        val retentionPct = (settings.targetRetention * 100).roundToInt()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InsightsSectionLabel("学习计划与记忆算法")
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainer, SegTop22)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("备考起点", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                    Text(
                        text = "首页「开始练习」将优先推送该阶段词库（已会假名可直接选 N5–N1）",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        StudyGoal.entries.forEach { goal ->
                            val selected = settings.studyGoal == goal
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(PillShape)
                                    .background(if (selected) scheme.primaryContainer else innerChipSurface)
                                    .clickable {
                                        view.performLightTickHaptic()
                                        onUpdateStudyGoal(goal)
                                    }
                                    .padding(horizontal = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = goal.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainer, SegBottom22)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("记忆节奏档位（易忘救星）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val paces = MemoryPace.entries
                        paces.forEachIndexed { idx, pace ->
                            val selected = settings.memoryPace == pace
                            val segShape = m3HorizontalSegmentedShape(idx, paces.size, outerCorner = 20.dp, innerCorner = 6.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(segShape)
                                    .background(if (selected) scheme.primaryContainer else innerChipSurface)
                                    .clickable {
                                        view.performLightTickHaptic()
                                        onUpdateMemoryPace(pace)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pace.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Text(
                        text = settings.memoryPace.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("每轮队列容量（新词+复习）", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                        Text(
                            text = "${settings.dailyNewLimit} 词",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = scheme.primary,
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
                        Text("FSRS-5 目标记忆留存率", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                        Text(
                            text = "$retentionPct%",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = scheme.primary,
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
                        Text("82% 轻松", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        Text("90% 推荐均衡", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        Text("96% 冲刺", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                }
            }
        }

        // 2. 语音引擎与离线发音包 (4-part Connected Group)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InsightsSectionLabel("语音引擎与离线发音包")
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainer, m3SegmentedShape(0, 4))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("日语语音朗读 (TTS)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                        val (statusText, statusBg, statusFg) = when (ttsStatus) {
                            TtsStatus.LOCAL_READY -> Triple("本地离线就绪", scheme.primaryContainer, scheme.onPrimaryContainer)
                            TtsStatus.INITIALIZING -> Triple("检测中…", innerChipSurface, scheme.onSurfaceVariant)
                            TtsStatus.ONLINE_FALLBACK_READY -> Triple("在线兜底已启用", scheme.tertiaryContainer, scheme.onTertiaryContainer)
                        }
                        Box(
                            modifier = Modifier
                                .background(statusBg, PillShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = statusFg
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
                        color = scheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val autoEngine = !settings.preferOnlineAudio
                        val leftShape = m3HorizontalSegmentedShape(0, 2, outerCorner = 20.dp, innerCorner = 6.dp)
                        val rightShape = m3HorizontalSegmentedShape(1, 2, outerCorner = 20.dp, innerCorner = 6.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(leftShape)
                                .background(if (autoEngine) scheme.primaryContainer else innerChipSurface)
                                .clickable {
                                    view.performLightTickHaptic()
                                    onUpdatePreferOnlineAudio(false)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "自动检测引擎",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (autoEngine) FontWeight.Bold else FontWeight.Medium,
                                color = if (autoEngine) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(rightShape)
                                .background(if (!autoEngine) scheme.primaryContainer else innerChipSurface)
                                .clickable {
                                    view.performLightTickHaptic()
                                    onUpdatePreferOnlineAudio(true)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "内置日语优先",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (!autoEngine) FontWeight.Bold else FontWeight.Medium,
                                color = if (!autoEngine) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = onTestSpeak,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = PillShape
                    ) {
                        Icon(KotobaIcons.VolumeUpOutlined, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("试听日语发音 · おはよう", maxLines = 1, softWrap = false)
                    }

                    val hasCache = storageStats.autoCacheClipCount > 0
                    val toolCount = if (hasCache) 3 else 2
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(m3HorizontalSegmentedShape(0, toolCount, outerCorner = 18.dp, innerCorner = 5.dp))
                                .background(innerChipSurface)
                                .clickable(onClick = onOpenTtsSettings),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("系统语音", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurface, maxLines = 1)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(m3HorizontalSegmentedShape(1, toolCount, outerCorner = 18.dp, innerCorner = 5.dp))
                                .background(innerChipSurface)
                                .clickable(onClick = onRetryTts),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("重扫引擎", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurface, maxLines = 1)
                        }
                        if (hasCache) {
                            Box(
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(38.dp)
                                    .clip(m3HorizontalSegmentedShape(2, toolCount, outerCorner = 18.dp, innerCorner = 5.dp))
                                    .background(innerChipSurface)
                                    .clickable(onClick = onClearAudioCache),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("清缓存", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurface, maxLines = 1)
                            }
                        }
                    }
                }

                // Segment 1: Collapsible Offline Audio Packs
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainer, m3SegmentedShape(1, 4))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ModeChipShape10)
                            .clickable {
                                view.performLightTickHaptic()
                                packsExpanded = !packsExpanded
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("分级离线语音包（按需下载）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                            Text(
                                text = "已占 ${OfflineAudioStorage.formatMegabytes(storageStats.totalSizeBytes)} · 离线 ${storageStats.packClipCount} 条",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (showPacksList) "收起" else "管理 6 组",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                if (showPacksList) KotobaIcons.ChevronDownOutlined else KotobaIcons.ChevronRightOutlined,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (downloadProgress != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(scheme.secondaryContainer, RoundedCornerShape(16.dp))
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
                                    color = scheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(PillShape)
                                        .background(scheme.surfaceContainerLowest.copy(alpha = 0.85f))
                                        .clickable(onClick = onCancelAudioDownload)
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("暂停", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { downloadProgress.fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(PillShape),
                                strokeCap = StrokeCap.Round,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                            Text(
                                text = "下载期间已保持屏幕常亮，退出会自动暂停，下次点「续传」即可。",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSecondaryContainer.copy(alpha = 0.78f)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showPacksList,
                        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        val stageTotalByLevel = remember(jlptStages) {
                            jlptStages.associate { it.level to it.total }
                        }
                        val allPacks = AudioPackId.entries
                        Column(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            allPacks.forEachIndexed { idx, packId ->
                                val packTotal = if (packId == AudioPackId.KANA) {
                                    totalKanaCount
                                } else {
                                    stageTotalByLevel[packId.jlptLevel] ?: 0
                                }
                                val packCached = storageStats.packManifestCounts[packId.packKey] ?: 0
                                val isComplete = packTotal > 0 && packCached >= (packTotal * 0.92).toInt().coerceAtLeast(1)
                                val isPartial = !isComplete && packCached > 0
                                val isThisDownloading = downloadProgress?.packKey == packId.packKey

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(innerChipSurface, m3SegmentedShape(idx, allPacks.size, outerCorner = 16.dp, innerCorner = 4.dp))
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
                                            fontWeight = FontWeight.Medium,
                                            color = scheme.onSurface
                                        )
                                        val subText = when {
                                            isComplete -> "已完整离线 · $packCached 条"
                                            isPartial -> "已离线 $packCached / $packTotal 条 · 可续传"
                                            else -> "$packTotal 词 · ${packId.estimateLabel}"
                                        }
                                        Text(
                                            text = subText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isComplete) scheme.primary else scheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (packCached > 0 && !isThisDownloading) {
                                            Box(
                                                modifier = Modifier
                                                    .height(30.dp)
                                                    .clip(PillShape)
                                                    .background(scheme.surfaceContainerHigh)
                                                    .clickable {
                                                        view.performLightTickHaptic()
                                                        onDeleteAudioPack(packId)
                                                    }
                                                    .padding(horizontal = 11.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("卸载", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = scheme.onSurfaceVariant, maxLines = 1)
                                            }
                                        }
                                        if (!isComplete) {
                                            FilledTonalButton(
                                                enabled = downloadProgress == null,
                                                onClick = {
                                                    view.performLightTickHaptic()
                                                    onDownloadAudioPack(packId)
                                                },
                                                shape = PillShape,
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
                }

                // Segment 2: Auto-speak switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainer, m3SegmentedShape(2, 4))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("切题自动朗读", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = scheme.onSurface)
                        Text(
                            "复习听辨题时自动播报日语发音",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = settings.autoSpeak, onCheckedChange = onUpdateAutoSpeak)
                }

                // Segment 3: Slow speech switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainer, m3SegmentedShape(3, 4))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("默认慢速朗读（0.7x）", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = scheme.onSurface)
                        Text(
                            "更清晰分辨长音、促音与东京声调起伏",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = settings.slowSpeechDefault, onCheckedChange = onUpdateSlowSpeech)
                }
            }
        }

        // 3. 外观与和色主题
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InsightsSectionLabel("外观与和色主题")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceContainer, BentoShape22)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val opts = DarkModeOption.entries
                    opts.forEachIndexed { idx, opt ->
                        val selected = settings.darkMode == opt
                        val segShape = m3HorizontalSegmentedShape(idx, opts.size, outerCorner = 20.dp, innerCorner = 6.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(segShape)
                                .background(if (selected) scheme.primaryContainer else innerChipSurface)
                                .clickable {
                                    view.performLightTickHaptic()
                                    onUpdateDarkMode(opt)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BentoSubShape18)
                        .background(innerChipSurface)
                        .clickable {
                            view.performLightTickHaptic()
                            onOpenAppearance()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "当前和色 · ${settings.themeSeed.displayName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = settings.themeSeed.vibeSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            scheme.primary,
                            scheme.primaryContainer,
                            scheme.secondaryContainer,
                            scheme.tertiaryContainer
                        ).forEach { tone ->
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .background(tone, CircleShape)
                            )
                        }
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            KotobaIcons.ChevronRightOutlined,
                            contentDescription = "切换 6 套和色主题",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 4. 数据备份与关于 (Zero collectIsPressedAsState recomposition during scroll!)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InsightsSectionLabel("数据与关于")
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainer, SegTop22)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("学习进度备份与恢复", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                    Text(
                        text = "完整导出 FSRS 记忆曲线、打卡记录、生词本与偏好设置至本地 JSON 文件，换机或重装随时恢复。",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(m3HorizontalSegmentedShape(0, 2, outerCorner = 20.dp, innerCorner = 6.dp))
                                .background(scheme.primaryContainer)
                                .clickable {
                                    view.performLightTickHaptic()
                                    onExportBackup()
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(KotobaIcons.UploadOutlined, contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("导出 JSON", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = scheme.onPrimaryContainer, maxLines = 1)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(m3HorizontalSegmentedShape(1, 2, outerCorner = 20.dp, innerCorner = 6.dp))
                                .background(innerChipSurface)
                                .clickable {
                                    view.performLightTickHaptic()
                                    onImportBackup()
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(KotobaIcons.DownloadOutlined, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("导入恢复", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = scheme.onSurface, maxLines = 1)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainer, SegBottom22)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("关于言叶 v1.5.0", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                    Text(
                        "• 内置只读内容库 (kotoba_content_v4.db，104 假名 + 8,154 词全量 N5–N1 词库) 与用户 FSRS-5 进度库物理分离。\n" +
                            "• 集成歌词跟唱、随身磨耳朵电台、片假名与动词活用道场、随手贴一句离线标假名、3D 速刷闪卡与 12 枚京都御朱印藏书票。\n" +
                            "• 零后台常驻服务与广播接收器，退后台自动释放内存与音频资源；内置 20 MB 自动音频 LRU 封顶与历史日志自动裁剪，久用不膨胀。",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// =================================================================================================
// FULL 4-CHAPTER GOSHUIN FOLIO SHEET & APPRECIATION SHEET
// =================================================================================================
@Composable
private fun FullGoshuinBookSheetContent(
    seals: List<GoshuinSeal>,
    activeSealId: String,
    vermilionColor: Color,
    washiSurface: Color,
    onSelectSealForInspection: (GoshuinSeal) -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val sealById = remember(seals) { seals.associateBy { it.id } }
    val unlockedCount = remember(seals) { seals.count { it.unlocked } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "和风御朱印帖",
                    fontFamily = FontFamily.Serif,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    text = "点按任意御朱印鉴赏家纹，已点亮印章可直接落款至藏书票海报",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .background(scheme.secondaryContainer, PillShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$unlockedCount / ${seals.size}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSecondaryContainer
                )
            }
        }

        GoshuinChapters.forEach { chapter ->
            val chapterSeals = chapter.sealIds.mapNotNull { sealById[it] }
            if (chapterSeals.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(washiSurface, BentoShape22)
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chapterSeals.forEach { seal ->
                            WashiSealCell(
                                seal = seal,
                                isActive = seal.unlocked && seal.id == activeSealId,
                                vermilionColor = vermilionColor,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    view.performLightTickHaptic()
                                    onSelectSealForInspection(seal)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoshuinAppreciationSheetContent(
    seal: GoshuinSeal,
    isActive: Boolean,
    vermilionColor: Color,
    washiSurface: Color,
    onEquipSeal: () -> Unit,
    onCreatePoster: () -> Unit,
    onGoPractice: () -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val stampScale = remember { Animatable(1f) }
    val lunarMonth = remember { japaneseLunarMonthLabel() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GoshuinStampBadge(
            seal = seal,
            size = 112.dp,
            showProgressArc = !seal.unlocked
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Serif Anchor 4/4: Seal appreciation title
            Text(
                text = seal.title,
                fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Surface(
                shape = PillShape,
                color = if (seal.unlocked) vermilionColor.copy(alpha = 0.12f) else scheme.surfaceContainer,
                contentColor = if (seal.unlocked) vermilionColor else scheme.onSurfaceVariant
            ) {
                Text(
                    text = if (seal.unlocked) {
                        if (isActive) "已点亮 · 当前海报落款" else "京都御朱印 · 已点亮"
                    } else {
                        "未点亮 · ${seal.current}/${seal.target}"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Text(
                text = seal.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        // Dual-Seal Mini Washi Bookmark Preview Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(washiSurface, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "$lunarMonth · 藏书票落款预览",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
                Text(
                    text = "方印落款「${seal.stampChars}」",
                    fontFamily = FontFamily.Serif,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    text = if (seal.unlocked) "设为落款后，将自动加盖于学习战报右下角" else "解锁条件：${seal.conditionHint}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier.graphicsLayer {
                    val s = stampScale.value
                    scaleX = s
                    scaleY = s
                }
            ) {
                GoshuinSquareHankoPreview(
                    seal = seal,
                    size = 50.dp,
                    unlockedOverride = seal.unlocked
                )
            }
        }

        if (seal.unlocked) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        view.performConfirmHaptic()
                        onCreatePoster()
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(KotobaIcons.ShareOutlined, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("以此印生成藏书票海报", fontWeight = FontWeight.SemiBold)
                }

                FilledTonalButton(
                    onClick = {
                        view.performConfirmHaptic()
                        onEquipSeal()
                        scope.launch {
                            stampScale.snapTo(1.22f)
                            stampScale.animateTo(0.92f, tween(90))
                            stampScale.animateTo(1f, KotobaMotion.expressiveSpatialSpring())
                        }
                    },
                    shape = PillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    if (isActive) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = if (isActive) "已设为默认海报落款" else "设为默认海报落款",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { seal.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(PillShape),
                    strokeCap = StrokeCap.Round,
                    trackColor = scheme.onSurfaceVariant.copy(alpha = 0.14f),
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
                Button(
                    onClick = {
                        view.performLightTickHaptic()
                        onGoPractice()
                    },
                    shape = PillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "还差 ${(seal.target - seal.current).coerceAtLeast(1)} · 前往修行",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// =================================================================================================
// SINGLE-CANVAS HIGH-FPS VISUAL PRIMITIVES (Zero clip bloat, zero scroll recomposition!)
// =================================================================================================
@Composable
private fun SingleCanvas30DayHeatmap(
    days30: List<DayActivitySummary>,
    selectedIndex: Int,
    emptyColor: Color,
    primaryColor: Color,
    ringOnDarkColor: Color,
    onTapDay: (Int) -> Unit
) {
    val c1 = primaryColor.copy(alpha = 0.32f)
    val c2 = primaryColor.copy(alpha = 0.64f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .pointerInput(days30.size) {
                detectTapGestures { pos ->
                    val cols = 10
                    val rows = 3
                    val gapPx = 5.dp.toPx()
                    val cellW = (size.width - gapPx * (cols - 1)) / cols
                    val cellH = (size.height - gapPx * (rows - 1)) / rows
                    val col = (pos.x / (cellW + gapPx)).toInt().coerceIn(0, cols - 1)
                    val row = (pos.y / (cellH + gapPx)).toInt().coerceIn(0, rows - 1)
                    val idx = row * cols + col
                    if (idx in days30.indices) {
                        onTapDay(idx)
                    }
                }
            }
    ) {
        val cols = 10
        val rows = 3
        val gapPx = 5.dp.toPx()
        val cellW = (size.width - gapPx * (cols - 1)) / cols
        val cellH = (size.height - gapPx * (rows - 1)) / rows
        val radius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
        val strokePx = 1.6.dp.toPx()

        for (row in 0 until rows) {
            val top = row * (cellH + gapPx)
            for (col in 0 until cols) {
                val idx = row * cols + col
                val left = col * (cellW + gapPx)
                val count = days30.getOrNull(idx)?.reviewCount ?: 0
                val fill = when {
                    count == 0 -> emptyColor
                    count < 8 -> c1
                    count < 20 -> c2
                    else -> primaryColor
                }
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(left, top),
                    size = Size(cellW, cellH),
                    cornerRadius = radius
                )
                if (idx == days30.lastIndex || idx == selectedIndex) {
                    val inset = strokePx * 0.5f
                    drawRoundRect(
                        color = if (count >= 20) ringOnDarkColor else primaryColor,
                        topLeft = Offset(left + inset, top + inset),
                        size = Size((cellW - strokePx).coerceAtLeast(1f), (cellH - strokePx).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }
    }
}

@Composable
private fun ForecastBarsCanvas(
    buckets: List<ForecastDayBucket>,
    primaryColor: Color,
    idleColor: Color
) {
    val maxDue = (buckets.maxOfOrNull { it.dueCount } ?: 0).coerceAtLeast(1)
    val mutedBar = primaryColor.copy(alpha = 0.48f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val count = buckets.size.coerceAtLeast(1)
        val gapPx = 6.dp.toPx()
        val slotW = (size.width - gapPx * (count - 1)) / count
        val barW = slotW * 0.54f
        val barRadius = CornerRadius(4.5.dp.toPx(), 4.5.dp.toPx())

        buckets.forEachIndexed { idx, bucket ->
            val left = idx * (slotW + gapPx) + (slotW - barW) * 0.5f
            val frac = if (bucket.dueCount == 0) 0.12f
            else (bucket.dueCount.toFloat() / maxDue).coerceIn(0.20f, 1f)
            val barH = size.height * frac
            val top = size.height - barH
            val barColor = when {
                bucket.dueCount == 0 -> idleColor
                bucket.isToday -> primaryColor
                else -> mutedBar
            }
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barW, barH),
                cornerRadius = barRadius
            )
        }
    }
}

@Composable
private fun WashiSealCell(
    seal: GoshuinSeal,
    isActive: Boolean,
    vermilionColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(BentoSubShape18)
            .background(if (isActive) scheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(onClick = onClick)
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(6.dp)
                    .background(vermilionColor, CircleShape)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            GoshuinStampBadge(
                seal = seal,
                size = 62.dp,
                showProgressArc = !seal.unlocked
            )
            Text(
                text = seal.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (seal.unlocked) FontWeight.Bold else FontWeight.Medium,
                color = if (seal.unlocked) scheme.onSurface else scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            val subText = when {
                isActive -> "海报落款"
                seal.unlocked -> "${seal.stampChars}印"
                else -> "${seal.current}/${seal.target}"
            }
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isActive) vermilionColor else scheme.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FsrsStackedStabilityBar(
    stableCount: Int,
    consolidatingCount: Int,
    weakCount: Int
) {
    val scheme = MaterialTheme.colorScheme
    val stableColor = scheme.primary
    val consColor = scheme.tertiary
    val weakColor = scheme.error.copy(alpha = 0.78f)
    val idleColor = scheme.onSurfaceVariant.copy(alpha = 0.14f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val total = stableCount + consolidatingCount + weakCount
        val radius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
        if (total <= 0) {
            drawRoundRect(color = idleColor, cornerRadius = radius)
            return@Canvas
        }
        val gapPx = 2.dp.toPx()
        val segments = ArrayList<Pair<Float, Color>>(3)
        if (stableCount > 0) segments.add((stableCount.toFloat() / total) to stableColor)
        if (consolidatingCount > 0) segments.add((consolidatingCount.toFloat() / total) to consColor)
        if (weakCount > 0) segments.add((weakCount.toFloat() / total) to weakColor)

        val totalGap = gapPx * (segments.size - 1).coerceAtLeast(0)
        val availW = (size.width - totalGap).coerceAtLeast(1f)
        val minSegW = size.height
        var cursorX = 0f
        segments.forEachIndexed { idx, (frac, col) ->
            val segW = if (idx == segments.lastIndex) {
                (size.width - cursorX).coerceAtLeast(minSegW * 0.5f)
            } else {
                (availW * frac).coerceAtLeast(minSegW)
            }
            drawRoundRect(
                color = col,
                topLeft = Offset(cursorX, 0f),
                size = Size(segW.coerceAtMost(size.width - cursorX), size.height),
                cornerRadius = radius
            )
            cursorX += segW + gapPx
        }
    }
}

@Composable
private fun StabilityLegendItem(
    dotColor: Color,
    label: String,
    value: String
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface
        )
    }
}

@Composable
private fun StageProgressBarRow(
    badge: String,
    title: String,
    valueLabel: String,
    fraction: Float,
    highlightTag: String? = null
) {
    val scheme = MaterialTheme.colorScheme
    val clamped = fraction.coerceIn(0f, 1f)
    val trackColor = scheme.onSurfaceVariant.copy(alpha = 0.12f)
    val activeColor = scheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        .size(25.dp)
                        .background(scheme.secondaryContainer, BadgeShape9),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSecondaryContainer
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface
                )
                if (highlightTag != null) {
                    Box(
                        modifier = Modifier
                            .background(scheme.primaryContainer, PillShape)
                            .padding(horizontal = 7.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = highlightTag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onPrimaryContainer
                        )
                    }
                }
            }
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurfaceVariant
            )
        }
        // Zero-clip pure Canvas progress bar (no animateFloatAsState recomposition, no clip mask!)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        ) {
            val cy = size.height * 0.5f
            val r = cy
            drawLine(
                color = trackColor,
                start = Offset(r, cy),
                end = Offset(size.width - r, cy),
                strokeWidth = size.height,
                cap = StrokeCap.Round
            )
            if (clamped > 0.004f) {
                val endX = r + ((size.width - size.height) * clamped).coerceAtLeast(0f)
                drawLine(
                    color = activeColor,
                    start = Offset(r, cy),
                    end = Offset(endX, cy),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun InsightsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp)
    )
}

private fun buildCookiePath(
    size: Size,
    lobes: Int,
    amplitudeFraction: Float
): Path {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val minHalf = min(cx, cy)
    val baseR = minHalf * (1f - amplitudeFraction)
    val amp = minHalf * amplitudeFraction
    val steps = lobes * 8
    val path = Path()
    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        val r = baseR + amp * cos(lobes * theta).toFloat()
        val x = cx + r * cos(theta).toFloat()
        val y = cy + r * sin(theta).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

// =================================================================================================
// ANALYTICS & HELPERS (Pure functions over existing SQLite logs & FSRS states — zero DB migration!)
// =================================================================================================
private fun templateForSeal(seal: GoshuinSeal): ShareTemplate = when {
    seal.id == "kotoba_origin" -> ShareTemplate.DAILY
    seal.id.startsWith("streak_") -> ShareTemplate.STREAK
    else -> ShareTemplate.MILESTONE
}

private fun buildNextSealMotivationText(seal: GoshuinSeal): String {
    val diff = (seal.target - seal.current).coerceAtLeast(1)
    return when {
        seal.id.startsWith("streak_") -> "再连续打卡 $diff 天即可点亮"
        seal.id == "first_sound" || seal.id == "kana_complete" -> "再掌握 $diff 个假名即可点亮"
        seal.id.startsWith("vocab_") -> "再掌握 $diff 个词汇即可点亮"
        seal.id == "dojo_master" -> "再完成 $diff 轮道场即可点亮"
        seal.id == "lyrics_poet" -> "歌词本再添 $diff 首曲目即可点亮"
        else -> "还差 $diff 项即可点亮"
    }
}

private fun japaneseLunarMonthLabel(): String {
    val names = arrayOf(
        "睦月", "如月", "弥生", "卯月", "皐月", "水無月",
        "文月", "葉月", "長月", "神無月", "霜月", "師走"
    )
    val cal = Calendar.getInstance()
    val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
    return "${names[monthIdx]} · ${cal.get(Calendar.YEAR)}"
}

private fun weekdayShortLabel(dayOfWeek: Int): String = when (dayOfWeek) {
    Calendar.MONDAY -> "一"
    Calendar.TUESDAY -> "二"
    Calendar.WEDNESDAY -> "三"
    Calendar.THURSDAY -> "四"
    Calendar.FRIDAY -> "五"
    Calendar.SATURDAY -> "六"
    else -> "日"
}

private fun computeBehaviorAnalytics(logs: List<ReviewLogEntity>): InsightsBehaviorAnalytics {
    val days = 30
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayStart = cal.timeInMillis
    val dayMs = 86_400_000L

    val counts = IntArray(days)
    val goods = IntArray(days)
    val hourBuckets = IntArray(4)
    var reviews7d = 0
    var good7d = 0

    var listenCount = 0
    var readCount = 0
    var writeCount = 0
    var decodeCount = 0
    val logCal = Calendar.getInstance()

    for (log in logs) {
        val diff = todayStart - log.reviewedAtEpochMs
        val daysAgo = if (log.reviewedAtEpochMs >= todayStart) 0 else ((diff / dayMs).toInt() + 1)
        if (daysAgo in 0 until days) {
            val idx = days - 1 - daysAgo
            counts[idx]++
            if (log.rating >= 3) goods[idx]++
            if (daysAgo < 7) {
                reviews7d++
                if (log.rating >= 3) good7d++
            }
        }
        logCal.timeInMillis = log.reviewedAtEpochMs
        val hour = logCal.get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> hourBuckets[0]++
            in 12..16 -> hourBuckets[1]++
            in 17..20 -> hourBuckets[2]++
            else -> hourBuckets[3]++
        }

        val mode = log.recallMode
        when {
            mode.contains("WRITE") || mode.contains("TRACE") -> writeCount++
            mode.contains("DECODE") || mode.contains("CLOZE") || mode.contains("CONTEXT") -> decodeCount++
            mode.contains("AUDIO") || mode == "L1_KANA_CHOICE" -> listenCount++
            else -> readCount++
        }
    }

    val dayList = ArrayList<DayActivitySummary>(days)
    val iterCal = Calendar.getInstance()
    for (idx in 0 until days) {
        val daysAgo = days - 1 - idx
        iterCal.timeInMillis = todayStart - daysAgo * dayMs
        dayList.add(
            DayActivitySummary(
                daysAgo = daysAgo,
                month = iterCal.get(Calendar.MONTH) + 1,
                dayOfMonth = iterCal.get(Calendar.DAY_OF_MONTH),
                weekdayLabel = weekdayShortLabel(iterCal.get(Calendar.DAY_OF_WEEK)),
                reviewCount = counts[idx],
                goodCount = goods[idx]
            )
        )
    }

    val periodIdx = hourBuckets.indices.maxByOrNull { hourBuckets[it] } ?: 3
    val periodHint = when (periodIdx) {
        0 -> "常在晨光静修"
        1 -> "常在午间研习"
        2 -> "常在暮色温习"
        else -> "常在夜间静修"
    }

    val modeTotal = listenCount + readCount + writeCount + decodeCount
    val hasModeBreakdown = modeTotal >= 5
    val denom = modeTotal.coerceAtLeast(1)

    return InsightsBehaviorAnalytics(
        days30 = dayList,
        activeDays30 = counts.count { it > 0 },
        recall7dPct = if (reviews7d > 0) ((good7d * 100f) / reviews7d).roundToInt() else null,
        reviews7d = reviews7d,
        studyPeriodHint = periodHint,
        modeListenPct = (listenCount * 100f / denom).roundToInt(),
        modeReadPct = (readCount * 100f / denom).roundToInt(),
        modeWritePct = (writeCount * 100f / denom).roundToInt(),
        modeDecodePct = (decodeCount * 100f / denom).roundToInt(),
        hasModeBreakdown = hasModeBreakdown
    )
}

private fun compute7DayForecast(allStates: List<FsrsCardEntity>): List<ForecastDayBucket> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayStart = cal.timeInMillis
    val dayMs = 86_400_000L
    val buckets = IntArray(7)

    for (st in allStates) {
        if (st.dueEpochMs <= 0L || st.stability <= 0.0) continue
        val dayOffset = if (st.dueEpochMs <= todayStart + dayMs) {
            0
        } else {
            ((st.dueEpochMs - todayStart) / dayMs).toInt()
        }
        if (dayOffset in 0 until 7) {
            buckets[dayOffset]++
        }
    }

    val iterCal = Calendar.getInstance()
    return List(7) { offset ->
        iterCal.timeInMillis = todayStart + offset * dayMs
        val label = when (offset) {
            0 -> "今日"
            1 -> "明日"
            else -> "周${weekdayShortLabel(iterCal.get(Calendar.DAY_OF_WEEK))}"
        }
        ForecastDayBucket(label = label, dueCount = buckets[offset], isToday = offset == 0)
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
