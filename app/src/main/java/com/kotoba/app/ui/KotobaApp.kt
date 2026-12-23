package com.kotoba.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kotoba.app.data.content.StudyGroupEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.prefs.DailyScopePreset
import com.kotoba.app.data.prefs.MemoryPace
import com.kotoba.app.data.prefs.StudyGoal
import com.kotoba.app.data.prefs.UserPreferencesStore
import com.kotoba.app.data.repository.BedtimeRecapItem
import com.kotoba.app.data.repository.KotobaRepository
import com.kotoba.app.domain.audio.AudioPackId
import com.kotoba.app.domain.audio.AudioPlayer
import com.kotoba.app.domain.audio.TtsStatus
import com.kotoba.app.domain.dojo.DojoMode
import com.kotoba.app.domain.fsrs.WeakWordsSelector
import com.kotoba.app.domain.goshuin.GoshuinRegistry
import com.kotoba.app.domain.goshuin.GoshuinStatsInput
import com.kotoba.app.domain.lyrics.LyricsStore
import com.kotoba.app.domain.recall.KanaPacingPlanner
import com.kotoba.app.domain.recall.RecallItem
import com.kotoba.app.ui.components.AppearanceQuickSheet
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.screens.AudioRadioScreen
import com.kotoba.app.ui.screens.BedtimeRecapSheet
import com.kotoba.app.ui.screens.DojoScreen
import com.kotoba.app.ui.screens.FlashcardDeckScreen
import com.kotoba.app.ui.screens.GroupsScreen
import com.kotoba.app.ui.screens.InsightsScreen
import com.kotoba.app.ui.screens.JlptStageProgress
import com.kotoba.app.ui.screens.PathScreen
import com.kotoba.app.ui.screens.QuickSentenceSheet
import com.kotoba.app.ui.screens.RadioSource
import com.kotoba.app.ui.screens.SessionScreen
import com.kotoba.app.ui.screens.ShareScreen
import com.kotoba.app.ui.screens.TodayScreen
import com.kotoba.app.ui.screens.TodaySummary
import com.kotoba.app.ui.screens.computeHeatmapStats
import com.kotoba.app.ui.share.ShareStatsData
import com.kotoba.app.ui.share.ShareTemplate
import com.kotoba.app.ui.theme.KotobaAtmosphericBackdrop
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.KotobaTheme
import com.kotoba.app.ui.theme.KotobaThemeSeed
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.ThemeTransitionCurtain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class KotobaTab(val label: String) {
    TODAY("今日"),
    PATH("路线"),
    GROUPS("词库"),
    INSIGHTS("洞察");

    fun icon(selected: Boolean): ImageVector = when (this) {
        TODAY -> KotobaIcons.SparkleOutlined
        PATH -> KotobaIcons.StairsPathOutlined
        GROUPS -> KotobaIcons.MenuBookOutlined
        INSIGHTS -> KotobaIcons.BarChartOutlined
    }
}

@Composable
fun KotobaApp(
    repository: KotobaRepository,
    preferencesStore: UserPreferencesStore,
    lyricsStore: LyricsStore,
    audioPlayer: AudioPlayer,
    darkTheme: Boolean
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by preferencesStore.settings.collectAsStateWithLifecycle()
    val bookmarkedIds by preferencesStore.bookmarks.collectAsStateWithLifecycle()
    val milestones by preferencesStore.milestones.collectAsStateWithLifecycle()
    val memoryNotes by preferencesStore.memoryNotes.collectAsStateWithLifecycle()
    val seenRuleCards by preferencesStore.seenRuleCards.collectAsStateWithLifecycle()
    val savedSongs by lyricsStore.songs.collectAsStateWithLifecycle()
    val ttsStatus by audioPlayer.status.collectAsStateWithLifecycle()
    val ttsEngineLabel by audioPlayer.activeEngineLabel.collectAsStateWithLifecycle()
    val cachedAudioCount by audioPlayer.cachedClipCount.collectAsStateWithLifecycle()
    val audioStorageStats by audioPlayer.storageStats.collectAsStateWithLifecycle()
    val packDownloadProgress by audioPlayer.downloadProgress.collectAsStateWithLifecycle()

    val allKanaFlow = remember(repository) { repository.observeAllKana() }
    val totalVocabCountFlow = remember(repository) { repository.observeTotalVocabCount() }
    val jlptCountsFlow = remember(repository) { repository.observeJlptCounts() }
    val contextCountsFlow = remember(repository) { repository.observeContextCounts() }
    val posCountsFlow = remember(repository) { repository.observePosCounts() }
    val vocabIndexFlow = remember(repository) { repository.observeVocabIndex() }
    val contextGroupsFlow = remember(repository) { repository.observeGroups("CONTEXT") }
    val posGroupsFlow = remember(repository) { repository.observeGroups("POS") }
    val allFsrsStatesFlow = remember(repository) { repository.observeAllFsrsStates() }
    val recentLogsFlow = remember(repository) { repository.observeRecentLogs(35) }
    val todayReviewsFlow = remember(repository) { repository.observeTodayReviewCount() }

    val allKana by allKanaFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val totalVocabCount by totalVocabCountFlow.collectAsStateWithLifecycle(initialValue = 0)
    val jlptCountList by jlptCountsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val contextCountList by contextCountsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val posCountList by posCountsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val vocabIndex by vocabIndexFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val contextGroups by contextGroupsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val posGroups by posGroupsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val allFsrsStates by allFsrsStatesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val recentLogs by recentLogsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val todayReviews by todayReviewsFlow.collectAsStateWithLifecycle(initialValue = 0)

    val fsrsMap = remember(allFsrsStates) { allFsrsStates.associateBy { it.cardId } }
    val jlptCounts = remember(jlptCountList) { jlptCountList.associate { it.jlptLevel to it.count } }
    val contextCounts = remember(contextCountList) { contextCountList.associate { it.key to it.count } }
    val posCounts = remember(posCountList) { posCountList.associate { it.key to it.count } }

    val masteredSummary = remember(vocabIndex, fsrsMap) {
        val byJlpt = mutableMapOf<Int, Int>()
        val byCtx = mutableMapOf<String, Int>()
        val byPos = mutableMapOf<String, Int>()
        var totalMastered = 0
        for (row in vocabIndex) {
            if ((fsrsMap[row.stableId]?.stability ?: 0.0) >= 3.0) {
                totalMastered++
                byJlpt[row.jlptLevel] = (byJlpt[row.jlptLevel] ?: 0) + 1
                if (row.contextCode.isNotEmpty()) {
                    byCtx[row.contextCode] = (byCtx[row.contextCode] ?: 0) + 1
                }
                byPos[row.posCode] = (byPos[row.posCode] ?: 0) + 1
            }
        }
        Triple(totalMastered, byJlpt, byCtx to byPos)
    }

    val masteredVocab = masteredSummary.first
    val masteredByJlpt = masteredSummary.second
    val masteredByContext = masteredSummary.third.first
    val masteredByPos = masteredSummary.third.second

    val jlptStages = remember(jlptCounts, masteredByJlpt) {
        listOf(
            JlptStageProgress(5, "N5 生存核心", "Stage 1", masteredByJlpt[5] ?: 0, jlptCounts[5] ?: 0),
            JlptStageProgress(4, "N4 生活场景", "Stage 2", masteredByJlpt[4] ?: 0, jlptCounts[4] ?: 0),
            JlptStageProgress(3, "N3 跃升核心", "Stage 3", masteredByJlpt[3] ?: 0, jlptCounts[3] ?: 0),
            JlptStageProgress(2, "N2 商务进阶", "Stage 4", masteredByJlpt[2] ?: 0, jlptCounts[2] ?: 0),
            JlptStageProgress(1, "N1 高阶精进", "Stage 5", masteredByJlpt[1] ?: 0, jlptCounts[1] ?: 0)
        )
    }

    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { KotobaTab.entries.size })
    val currentTab = KotobaTab.entries[pagerState.currentPage]

    var selectedGroup by remember { mutableStateOf<StudyGroupEntity?>(null) }
    var openLyricsNonce by remember { mutableIntStateOf(0) }
    var activeSessionItems by remember { mutableStateOf<List<RecallItem>?>(null) }
    var lastSessionStarter by remember { mutableStateOf<(suspend () -> List<RecallItem>)?>(null) }
    var shareModalTemplate by remember { mutableStateOf<ShareTemplate?>(null) }
    var radioModalPayload by remember { mutableStateOf<Pair<String?, List<VocabEntity>?>?>(null) }
    var dojoModalMode by remember { mutableStateOf<DojoMode?>(null) }
    var flashcardModalPayload by remember { mutableStateOf<Pair<String, List<VocabEntity>>?>(null) }
    var showQuickSentenceSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var bedtimeRecapItems by remember { mutableStateOf<List<BedtimeRecapItem>?>(null) }
    var wordOfTheDay by remember { mutableStateOf<VocabEntity?>(null) }
    var wotdOffset by remember { mutableIntStateOf(0) }
    var displayedThemeSeed by remember { mutableStateOf(settings.themeSeed) }

    LaunchedEffect(wotdOffset, settings.studyGoal) {
        wordOfTheDay = repository.getWordOfTheDay(
            seedOffset = wotdOffset,
            jlptLevel = settings.studyGoal.jlptLevel
        )
    }

    LaunchedEffect(settings.preferOnlineAudio) {
        audioPlayer.setPreferOnline(settings.preferOnlineAudio)
    }

    // Keep the screen awake ONLY while an offline audio pack is downloading in the foreground
    val hostView = LocalView.current
    val isDownloadingPack = packDownloadProgress != null
    DisposableEffect(isDownloadingPack, hostView) {
        hostView.keepScreenOn = isDownloadingPack
        onDispose { hostView.keepScreenOn = false }
    }

    // SAF JSON Export / Import Launchers (Zero Storage Permissions Needed)
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    val json = repository.exportBackupJson(settings, bookmarkedIds, memoryNotes)
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("无法写入目标文件")
                    }
                }
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "备份成功！FSRS 进度与生词本已导出" else "导出失败：${result.exceptionOrNull()?.message ?: "未知错误"}"
                )
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    val jsonText = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("无法读取备份文件")
                    }
                    repository.importBackupJson(jsonText, preferencesStore)
                }
                snackbarHostState.showSnackbar(
                    result.fold(
                        onSuccess = { r -> "恢复完成：${r.cardsRestored} 张卡片 · ${r.logsRestored} 条记录 · ${r.bookmarksRestored} 个生词" },
                        onFailure = { e -> "导入失败：文件格式无效（${e.message ?: "请检查 JSON"}）" }
                    )
                )
            }
        }
    }

    fun speakJapaneseWithGuidance(text: String, explicitSlow: Boolean) {
        audioPlayer.speakJapanese(
            text = text,
            slow = explicitSlow || settings.slowSpeechDefault,
            onError = { msg ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = msg,
                        duration = SnackbarDuration.Short
                    )
                }
            }
        )
    }

    val contentIndexReady = allKana.isNotEmpty() && vocabIndex.isNotEmpty()
    val validCardIds = remember(allKana, vocabIndex) {
        HashSet<String>(allKana.size * 2 + vocabIndex.size).apply {
            allKana.forEach {
                add(it.stableId)
                add(KanaPacingPlanner.kataCardId(it.stableId))
            }
            vocabIndex.forEach { add(it.stableId) }
        }
    }
    // Scope-aware valid card IDs so selecting e.g. "平假名清音" tracks due cards INSIDE that scope
    // instead of getting permanently stuck at 87% due to overdue vocab/dakuon cards outside the scope!
    val scopedValidCardIds = remember(settings.dailyScope, allKana, vocabIndex, allFsrsStates, validCardIds) {
        val scope = settings.dailyScope
        val preset = scope.preset
        when {
            preset == DailyScopePreset.AUTO || preset == DailyScopePreset.DUE_ONLY -> validCardIds
            preset.isKanaScope -> {
                val cat = preset.kanaCategory
                val rows = scope.selectedRowGroups
                val isKata = preset.useKatakana
                allKana
                    .filter { k -> (cat == null || k.category == cat) && (rows.isEmpty() || k.rowGroup in rows) }
                    .mapTo(HashSet()) { k -> if (isKata) KanaPacingPlanner.kataCardId(k.stableId) else k.stableId }
            }
            preset == DailyScopePreset.WEAK_ONLY -> {
                val ids = HashSet<String>()
                for (st in allFsrsStates) {
                    if ((st.cardType == "KANA" || st.cardType == "KANA_KATA") && (st.lapses >= 1 || (st.reps >= 1 && st.stability < 3.0))) {
                        ids.add(st.cardId)
                    } else if (WeakWordsSelector.isWeakVocab(st)) {
                        ids.add(st.cardId)
                    }
                }
                ids
            }
            preset.jlptLevel != null -> {
                vocabIndex.filter { it.jlptLevel == preset.jlptLevel }.mapTo(HashSet()) { it.stableId }
            }
            else -> validCardIds
        }
    }
    val globalDueCount = remember(allFsrsStates, validCardIds, contentIndexReady, todayReviews, activeSessionItems) {
        val now = System.currentTimeMillis()
        allFsrsStates.count {
            it.dueEpochMs in 1..now && (!contentIndexReady || it.cardId in validCardIds)
        }
    }
    val dueCount = remember(allFsrsStates, scopedValidCardIds, contentIndexReady, todayReviews, activeSessionItems) {
        val now = System.currentTimeMillis()
        allFsrsStates.count {
            it.dueEpochMs in 1..now && (!contentIndexReady || it.cardId in scopedValidCardIds)
        }
    }
    val otherScopeDueCount = (globalDueCount - dueCount).coerceAtLeast(0)
    val kanaSnapshot = remember(allKana, fsrsMap) {
        repository.computeKanaMasterySnapshot(allKana, fsrsMap)
    }
    val kanaPlan = remember(kanaSnapshot, settings.memoryPace) {
        KanaPacingPlanner.plan(kanaSnapshot, gentlePace = settings.memoryPace == MemoryPace.GENTLE)
    }
    val masteredKana = kanaSnapshot.masteredHiragana
    val masteredKatakana = kanaSnapshot.masteredKatakana
    val (dailyBuckets30d, streakDays, total30dReviews) = remember(recentLogs) {
        computeHeatmapStats(recentLogs, days = 30)
    }

    val featuredGroups = remember(contextGroups) { contextGroups.take(4) }
    val todaySummary = remember(
        dueCount,
        otherScopeDueCount,
        todayReviews,
        streakDays,
        masteredKana,
        masteredKatakana,
        allKana.size,
        masteredVocab,
        totalVocabCount,
        settings.targetRetention,
        settings.dailyNewLimit,
        settings.studyGoal,
        kanaPlan
    ) {
        TodaySummary(
            dueCount = dueCount,
            otherScopeDueCount = otherScopeDueCount,
            reviewedToday = todayReviews,
            streakDays = streakDays,
            masteredKanaCount = masteredKana,
            totalKanaCount = allKana.size,
            masteredKatakanaCount = masteredKatakana,
            masteredVocabCount = masteredVocab,
            totalVocabCount = totalVocabCount,
            targetRetention = settings.targetRetention,
            dailyQueueTarget = settings.dailyNewLimit,
            studyGoalShortLabel = settings.studyGoal.shortLabel,
            isPureHiraganaPhase = settings.studyGoal == StudyGoal.KANA_AND_N5 && kanaPlan.isPureHiraganaPhase,
            kanaPhaseBadge = kanaPlan.phaseBadge,
            kanaPhaseSubtitle = kanaPlan.phaseSubtitle
        )
    }

    var tabNavJob by remember { mutableStateOf<Job?>(null) }

    // Self-healing guard: if a nested horizontal gesture (Slider / LazyRow) or modal interrupts
    // HorizontalPager mid-drag, always settle cleanly back to an exact full page (offset == 0).
    LaunchedEffect(pagerState.isScrollInProgress, pagerState.settledPage) {
        if (!pagerState.isScrollInProgress && abs(pagerState.currentPageOffsetFraction) > 0.001f) {
            pagerState.animateScrollToPage(
                page = pagerState.currentPage,
                animationSpec = KotobaMotion.pagerSnapSpring()
            )
        }
    }

    fun navigateToTab(tab: KotobaTab) {
        val hasStuckOffset = abs(pagerState.currentPageOffsetFraction) > 0.001f
        if (tab.ordinal == pagerState.currentPage && !hasStuckOffset && (tab != KotobaTab.GROUPS || selectedGroup == null)) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (tab != KotobaTab.GROUPS) selectedGroup = null
        tabNavJob?.cancel()
        tabNavJob = scope.launch {
            pagerState.animateScrollToPage(
                page = tab.ordinal,
                animationSpec = KotobaMotion.tabSwitchSpring()
            )
        }
    }

    val weakVocabCount = remember(allFsrsStates) {
        WeakWordsSelector.selectWeakVocabIds(allFsrsStates).size
    }

    fun launchSession(
        emptyMessage: String? = null,
        builder: suspend () -> List<RecallItem>
    ) {
        lastSessionStarter = builder
        scope.launch {
            val items = builder()
            if (items.isEmpty()) {
                if (!emptyMessage.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(emptyMessage)
                }
            } else {
                activeSessionItems = items
            }
        }
    }

    fun startBookmarkSession() {
        launchSession("生词本为空，点击词卡星标即可收藏") {
            repository.buildBookmarkSession(bookmarkedIds, maxItems = 20)
        }
    }

    fun startWeakWordsSession() {
        launchSession("目前没有高频错题，继续保持！") {
            repository.buildWeakWordsSession(maxItems = 20)
        }
    }

    val goshuinSeals = remember(
        masteredKana,
        allKana.size,
        masteredVocab,
        total30dReviews,
        streakDays,
        savedSongs.size,
        bookmarkedIds.size,
        milestones,
        masteredByJlpt,
        jlptCounts
    ) {
        GoshuinRegistry.evaluate(
            GoshuinStatsInput(
                masteredKana = masteredKana,
                totalKana = allKana.size,
                masteredVocab = masteredVocab,
                totalReviews = total30dReviews,
                streakDays = streakDays,
                savedSongsCount = savedSongs.size,
                bookmarkCount = bookmarkedIds.size,
                dojoCompletedCount = milestones.dojoCompletedCount,
                perfectSessionCount = milestones.perfectSessionCount,
                immersionCompletedCount = milestones.immersionCompletedCount,
                n5Mastered = masteredByJlpt[5] ?: 0,
                n5Total = jlptCounts[5] ?: 0
            )
        )
    }
    val activeSeal = remember(goshuinSeals, settings.selectedSealId) {
        GoshuinRegistry.resolveActiveSeal(goshuinSeals, settings.selectedSealId)
    }
    val unlockedSeals = remember(goshuinSeals) { goshuinSeals.filter { it.unlocked } }

    fun launchHomeFlashcards() {
        scope.launch {
            val words = when {
                bookmarkedIds.isNotEmpty() -> repository.getBookmarkedVocab(bookmarkedIds)
                weakVocabCount > 0 -> repository.getWeakVocab()
                else -> {
                    val lvl = settings.studyGoal.jlptLevel ?: 5
                    repository.getVocabForJlptLevel(lvl).shuffled().take(30)
                }
            }
            if (words.isEmpty()) {
                snackbarHostState.showSnackbar("当前暂无可刷词汇")
            } else {
                val title = when {
                    bookmarkedIds.isNotEmpty() -> "我的生词本"
                    weakVocabCount > 0 -> "高频错题本"
                    else -> "JLPT N${settings.studyGoal.jlptLevel ?: 5} 精选速刷"
                }
                flashcardModalPayload = title to words.take(40)
            }
        }
    }

    // Predictive Back handling for Modals & returning to Home tab smoothly
    val anyFullScreenModalOpen =
        activeSessionItems != null ||
            shareModalTemplate != null ||
            radioModalPayload != null ||
            dojoModalMode != null ||
            flashcardModalPayload != null

    BackHandler(enabled = shareModalTemplate != null) {
        shareModalTemplate = null
    }
    BackHandler(enabled = shareModalTemplate == null && activeSessionItems != null) {
        audioPlayer.stop()
        activeSessionItems = null
    }
    BackHandler(enabled = !anyFullScreenModalOpen && selectedGroup == null && pagerState.currentPage != 0) {
        navigateToTab(KotobaTab.TODAY)
    }

    // Deferred draw-phase state for background depth scale & scrim (ZERO recomposition during animation)
    val isSessionOpen = anyFullScreenModalOpen
    val backgroundScaleState = animateFloatAsState(
        targetValue = if (isSessionOpen) 0.95f else 1f,
        animationSpec = tween(durationMillis = 300, easing = KotobaMotion.EmphasizedDecelerate),
        label = "bgDepthScale"
    )
    val scrimAlphaState = animateFloatAsState(
        targetValue = if (isSessionOpen) 0.28f else 0f,
        animationSpec = tween(durationMillis = 240, easing = KotobaMotion.StandardEasing),
        label = "bgScrimAlpha"
    )

    val pagerFlingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapPositionalThreshold = 0.36f,
        snapAnimationSpec = KotobaMotion.pagerSnapSpring()
    )

    KotobaTheme(seed = displayedThemeSeed, darkTheme = darkTheme) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            KotobaAtmosphericBackdrop()
            val isWideScreen = maxWidth >= 600.dp

            val mainPagerContent: @Composable (Modifier) -> Unit = { contentModifier ->
                Box(
                    modifier = contentModifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    HorizontalPager(
                        state = pagerState,
                        flingBehavior = pagerFlingBehavior,
                        beyondViewportPageCount = 1,
                        userScrollEnabled = selectedGroup == null && !isSessionOpen,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) { page ->
                        // Pure 1:1 pixel-locked page tracking (zero fake scaling gap, feels glued to the thumb!)
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (KotobaTab.entries[page]) {
                                    KotobaTab.TODAY -> TodayScreen(
                                        summary = todaySummary,
                                        currentStudyGoal = settings.studyGoal,
                                        currentMemoryPace = settings.memoryPace,
                                        currentDailyScope = settings.dailyScope,
                                        provideAllKana = { allKana },
                                        provideFsrsMap = { fsrsMap },
                                        jlptStages = jlptStages,
                                        isActiveTab = currentTab == KotobaTab.TODAY &&
                                            !isSessionOpen &&
                                            shareModalTemplate == null &&
                                            radioModalPayload == null &&
                                            dojoModalMode == null &&
                                            flashcardModalPayload == null,
                                        wordOfTheDay = wordOfTheDay,
                                        bookmarkedIds = bookmarkedIds,
                                        weakVocabCount = weakVocabCount,
                                        featuredGroups = featuredGroups,
                                        onUpdateStudyGoal = { preferencesStore.updateStudyGoal(it) },
                                        onUpdateMemoryPace = { pace ->
                                            preferencesStore.updateMemoryPace(pace)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "已切换为「${pace.label}」模式（${pace.subtitle}）",
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        },
                                        onUpdateDailyScope = { chosen ->
                                            preferencesStore.updateDailyScope(chosen)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (chosen.isCustom) "今日范围已设为「${chosen.displayShortLabel()}」"
                                                    else "已恢复智能自动推进",
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        },
                                        onStartDailySessionWithScope = { chosen ->
                                            val clearRemainingDueOnly = !chosen.isCustom && todayReviews >= settings.dailyNewLimit && dueCount > 0
                                            launchSession("当前所选范围暂无可练卡片，请放宽条件或切回智能推进") {
                                                repository.buildDailySession(
                                                    studyGoal = settings.studyGoal,
                                                    maxItems = settings.dailyNewLimit,
                                                    dueOnly = clearRemainingDueOnly,
                                                    memoryPace = settings.memoryPace,
                                                    dailyScope = chosen,
                                                    seenRuleCards = preferencesStore.seenRuleCards.value
                                                )
                                            }
                                        },
                                        onOpenBedtimeRecap = {
                                            scope.launch {
                                                bedtimeRecapItems = repository.getBedtimeRecapItems(limit = 8)
                                            }
                                        },
                                        onOpenAppearance = { showAppearanceSheet = true },
                                        onOpenShare = { shareModalTemplate = ShareTemplate.DAILY },
                                        onRefreshWordOfDay = { wotdOffset += 1 },
                                        onToggleBookmark = { id ->
                                            val added = preferencesStore.toggleBookmark(id)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (added) "已加入生词本" else "已移出生词本",
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        },
                                        onSpeak = ::speakJapaneseWithGuidance,
                                        onStartDailySession = {
                                            val activeScope = settings.dailyScope
                                            val clearRemainingDueOnly = todayReviews >= settings.dailyNewLimit && dueCount > 0
                                            launchSession("当前所选范围暂无待练项，已全部清空或可切回智能推进") {
                                                repository.buildDailySession(
                                                    studyGoal = settings.studyGoal,
                                                    maxItems = settings.dailyNewLimit,
                                                    dueOnly = clearRemainingDueOnly,
                                                    memoryPace = settings.memoryPace,
                                                    dailyScope = activeScope,
                                                    seenRuleCards = preferencesStore.seenRuleCards.value
                                                )
                                            }
                                        },
                                        onOpenKanaPath = { navigateToTab(KotobaTab.PATH) },
                                        onOpenLyricsStudio = {
                                            selectedGroup = null
                                            openLyricsNonce += 1
                                            navigateToTab(KotobaTab.GROUPS)
                                        },
                                        onOpenAudioRadio = { radioModalPayload = null to null },
                                        onOpenDojo = { dojoModalMode = DojoMode.CONJUGATION },
                                        onOpenQuickSentence = { showQuickSentenceSheet = true },
                                        onOpenFlashcards = ::launchHomeFlashcards,
                                        onStartBookmarkSession = ::startBookmarkSession,
                                        onStartWeakWordsSession = ::startWeakWordsSession,
                                        onOpenAllGroups = {
                                            selectedGroup = null
                                            navigateToTab(KotobaTab.GROUPS)
                                        },
                                        onOpenGroup = { group ->
                                            selectedGroup = group
                                            navigateToTab(KotobaTab.GROUPS)
                                        }
                                    )

                                    KotobaTab.PATH -> PathScreen(
                                        allKana = allKana,
                                        jlptStages = jlptStages,
                                        currentStudyGoal = settings.studyGoal,
                                        fsrsMap = fsrsMap,
                                        memoryNotes = memoryNotes,
                                        onSpeak = ::speakJapaneseWithGuidance,
                                        onSaveMemoryNote = { cardId, note ->
                                            preferencesStore.saveMemoryNote(cardId, note)
                                        },
                                        onToggleKanaMaster = { stableId, useKata ->
                                            scope.launch { repository.toggleKanaQuickMaster(stableId, useKatakana = useKata) }
                                        },
                                        onStartKanaQuiz = { category, useKatakana ->
                                            launchSession {
                                                repository.buildKanaQuizSession(category, useKatakana, 8)
                                            }
                                        },
                                        onStartConfusableTriplet = { stableId, useKatakana ->
                                            launchSession("该假名暂无易混三胞胎组") {
                                                repository.buildConfusableTripletSession(stableId, useKatakana)
                                            }
                                        },
                                        onStartSingleKanaWriteVerify = { stableId, useKatakana ->
                                            launchSession {
                                                repository.buildSingleKanaWriteVerifySession(stableId, useKatakana)
                                            }
                                        },
                                        onStartJlptSession = { level ->
                                            launchSession {
                                                repository.buildJlptLevelSession(level, settings.dailyNewLimit)
                                            }
                                        },
                                        onOpenKatakanaDojo = { dojoModalMode = DojoMode.KATAKANA },
                                        onOpenConjugationDojo = { dojoModalMode = DojoMode.CONJUGATION }
                                    )

                                    KotobaTab.GROUPS -> GroupsScreen(
                                        repository = repository,
                                        lyricsStore = lyricsStore,
                                        audioPlayer = audioPlayer,
                                        openLyricsNonce = openLyricsNonce,
                                        contextGroups = contextGroups,
                                        posGroups = posGroups,
                                        totalVocabCount = totalVocabCount,
                                        jlptCounts = jlptCounts,
                                        contextCounts = contextCounts,
                                        posCounts = posCounts,
                                        masteredByContext = masteredByContext,
                                        masteredByPos = masteredByPos,
                                        fsrsMap = fsrsMap,
                                        bookmarkedIds = bookmarkedIds,
                                        weakVocabCount = weakVocabCount,
                                        selectedGroup = selectedGroup,
                                        onSelectGroup = { selectedGroup = it },
                                        onToggleBookmark = { id -> preferencesStore.toggleBookmark(id) },
                                        onBatchBookmark = { ids -> preferencesStore.addBookmarks(ids) },
                                        onSpeak = ::speakJapaneseWithGuidance,
                                        onStartGroupSession = { dimension, groupCode ->
                                            launchSession {
                                                repository.buildGroupSession(dimension, groupCode, settings.dailyNewLimit)
                                            }
                                        },
                                        onStartJlptSession = { level ->
                                            launchSession {
                                                repository.buildJlptLevelSession(level, settings.dailyNewLimit)
                                            }
                                        },
                                        onStartBookmarkSession = ::startBookmarkSession,
                                        onStartWeakWordsSession = ::startWeakWordsSession,
                                        onStartSongVocabSession = { vocabIds ->
                                            launchSession("本首歌未匹配到可复习词汇") {
                                                repository.buildVocabIdsSession(vocabIds, maxItems = 25)
                                            }
                                        },
                                        onOpenQuickSentence = { showQuickSentenceSheet = true },
                                        onOpenFlashcards = { title, words ->
                                            flashcardModalPayload = title to words
                                        },
                                        onOpenRadio = { title, words ->
                                            radioModalPayload = title to words
                                        },
                                        onShowMessage = { msg ->
                                            scope.launch {
                                                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                                            }
                                        }
                                    )

                                    KotobaTab.INSIGHTS -> InsightsScreen(
                                        allStates = allFsrsStates,
                                        recentLogs = recentLogs,
                                        jlptStages = jlptStages,
                                        goshuinSeals = goshuinSeals,
                                        activeSealId = activeSeal.id,
                                        totalKanaCount = allKana.size,
                                        totalCards = allKana.size + totalVocabCount,
                                        bookmarkCount = bookmarkedIds.size,
                                        weakVocabCount = weakVocabCount,
                                        ttsStatus = ttsStatus,
                                        ttsEngineLabel = ttsEngineLabel,
                                        cachedAudioCount = cachedAudioCount,
                                        storageStats = audioStorageStats,
                                        downloadProgress = packDownloadProgress,
                                        settings = settings,
                                        kanaSnapshot = kanaSnapshot,
                                        masteredVocabCount = masteredVocab,
                                        todayReviewCount = todayReviews,
                                        onSelectGoshuinSeal = { seal ->
                                            if (seal.unlocked) {
                                                preferencesStore.updateSelectedSealId(seal.id)
                                            }
                                        },
                                        onUpdateStudyGoal = { preferencesStore.updateStudyGoal(it) },
                                        onUpdateMemoryPace = { preferencesStore.updateMemoryPace(it) },
                                        onUpdateDailyNewLimit = { preferencesStore.updateDailyNewLimit(it) },
                                        onUpdateRetention = { preferencesStore.updateTargetRetention(it) },
                                        onUpdateThemeSeed = { preferencesStore.updateThemeSeed(it) },
                                        onUpdateDarkMode = { preferencesStore.updateDarkMode(it) },
                                        onUpdateAutoSpeak = { preferencesStore.updateAutoSpeak(it) },
                                        onUpdateSlowSpeech = { preferencesStore.updateSlowSpeechDefault(it) },
                                        onUpdatePreferOnlineAudio = { preferencesStore.updatePreferOnlineAudio(it) },
                                        onDownloadAudioPack = { packId ->
                                            scope.launch {
                                                val texts = repository.getTextsForAudioPack(packId)
                                                audioPlayer.downloadOfflinePack(
                                                    packKey = packId.packKey,
                                                    label = packId.title,
                                                    texts = texts
                                                ) { downloaded, failed ->
                                                    scope.launch {
                                                        val msg = if (failed == 0) {
                                                            "${packId.title}离线语音包已就绪（$downloaded 条）"
                                                        } else {
                                                            "${packId.title}已离线 $downloaded 条，失败 $failed 条（可再次点继续补齐）"
                                                        }
                                                        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                                                    }
                                                }
                                            }
                                        },
                                        onCancelAudioDownload = {
                                            audioPlayer.cancelOfflineDownload()
                                            scope.launch {
                                                snackbarHostState.showSnackbar("已暂停下载，已获取语音已保留", duration = SnackbarDuration.Short)
                                            }
                                        },
                                        onDeleteAudioPack = { packId ->
                                            audioPlayer.deleteOfflinePack(packId.packKey)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("已卸载「${packId.title}」离线语音包", duration = SnackbarDuration.Short)
                                            }
                                        },
                                        onOpenTtsSettings = { audioPlayer.openTtsSettings(context) },
                                        onRetryTts = { audioPlayer.retryInit(context) },
                                        onClearAudioCache = {
                                            audioPlayer.clearAudioCache()
                                            scope.launch {
                                                snackbarHostState.showSnackbar("已清空临时听词缓存（已下载离线包不受影响）")
                                            }
                                        },
                                        onTestSpeak = { speakJapaneseWithGuidance("おはようございます", false) },
                                        onExportBackup = {
                                            val dateTag = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                            exportBackupLauncher.launch("kotoba_backup_$dateTag.json")
                                        },
                                        onImportBackup = {
                                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        },
                                        onStartBookmarkSession = ::startBookmarkSession,
                                        onStartWeakWordsSession = ::startWeakWordsSession,
                                        onOpenAppearance = { showAppearanceSheet = true },
                                        onOpenShareStreak = { shareModalTemplate = ShareTemplate.STREAK },
                                        onOpenShareWithTemplate = { tpl -> shareModalTemplate = tpl },
                                        onNavigateForSealAction = { seal ->
                                            when (seal.id) {
                                                "dojo_master" -> dojoModalMode = DojoMode.CONJUGATION
                                                "lyrics_poet" -> {
                                                    openLyricsNonce++
                                                    scope.launch {
                                                        pagerState.animateScrollToPage(
                                                            page = KotobaTab.GROUPS.ordinal,
                                                            animationSpec = KotobaMotion.tabSwitchSpring()
                                                        )
                                                    }
                                                }
                                                "first_sound", "kana_complete" -> {
                                                    scope.launch {
                                                        pagerState.animateScrollToPage(
                                                            page = KotobaTab.PATH.ordinal,
                                                            animationSpec = KotobaMotion.tabSwitchSpring()
                                                        )
                                                    }
                                                }
                                                else -> {
                                                    scope.launch {
                                                        pagerState.animateScrollToPage(
                                                            page = KotobaTab.TODAY.ordinal,
                                                            animationSpec = KotobaMotion.tabSwitchSpring()
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Main Shell with draw-phase depth scale when Session rises
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = backgroundScaleState.value
                            if (s != 1f) {
                                scaleX = s
                                scaleY = s
                            }
                        }
                ) {
                    val atmosphere = LocalKotobaAtmosphere.current
                    if (isWideScreen) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                val railColors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                KotobaTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    val iconScale by animateFloatAsState(
                                        targetValue = if (selected) 1.06f else 1f,
                                        animationSpec = KotobaMotion.expressiveSpatialSpring(),
                                        label = "railIconScale_${tab.name}"
                                    )
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab) },
                                        colors = railColors,
                                        icon = {
                                            Icon(
                                                imageVector = tab.icon(selected),
                                                contentDescription = tab.label,
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = iconScale
                                                    scaleY = iconScale
                                                }
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) }
                                    )
                                }
                            }
                            Scaffold(
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onBackground,
                                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            ) { innerPadding ->
                                mainPagerContent(Modifier.padding(bottom = innerPadding.calculateBottomPadding()))
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp
                                ) {
                                    val navColors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    KotobaTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        val iconScale by animateFloatAsState(
                                            targetValue = if (selected) 1.06f else 1f,
                                            animationSpec = KotobaMotion.expressiveSpatialSpring(),
                                            label = "navIconScale_${tab.name}"
                                        )
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab) },
                                            colors = navColors,
                                            icon = {
                                                Icon(
                                                    imageVector = tab.icon(selected),
                                                    contentDescription = tab.label,
                                                    modifier = Modifier.graphicsLayer {
                                                        scaleX = iconScale
                                                        scaleY = iconScale
                                                    }
                                                )
                                            },
                                            label = { Text(tab.label, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            mainPagerContent(Modifier.padding(bottom = innerPadding.calculateBottomPadding()))
                        }
                    }
                }

                // Draw-phase dim scrim behind rising Session modal
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val a = scrimAlphaState.value
                            if (a > 0.005f) {
                                drawRect(Color.Black.copy(alpha = a))
                            }
                        }
                )

                // Material 3 Full-Screen Modal Rise-Up & Smooth Retreat Transitions
                // (Retains last non-null payload across exit frames so screens glide out cleanly instead of snapping away!)
                AnimatedModalOverlay(target = activeSessionItems) { session ->
                    SessionScreen(
                        items = session,
                        targetRetention = settings.targetRetention,
                        autoSpeak = settings.autoSpeak,
                        slowSpeechDefault = settings.slowSpeechDefault,
                        gentlePace = settings.memoryPace == MemoryPace.GENTLE,
                        bookmarkedIds = bookmarkedIds,
                        memoryNotes = memoryNotes,
                        fsrsScheduler = repository.fsrsScheduler,
                        recallEngine = repository.recallEngine,
                        onToggleBookmark = { id -> preferencesStore.toggleBookmark(id) },
                        onSaveMemoryNote = { cardId, note -> preferencesStore.saveMemoryNote(cardId, note) },
                        onMarkRuleSeen = { ruleId -> preferencesStore.markRuleCardSeen(ruleId) },
                        onSpeak = ::speakJapaneseWithGuidance,
                        onRateItem = { item, rating ->
                            repository.recordReview(item, rating, settings.targetRetention)
                        },
                        onUndoReview = { receipt ->
                            repository.undoReview(receipt)
                        },
                        onStartAnotherRound = lastSessionStarter?.let { starter ->
                            {
                                audioPlayer.stop()
                                launchSession("当前阶段暂无更多可复习卡片") { starter() }
                            }
                        },
                        onOpenShare = {
                            audioPlayer.stop()
                            activeSessionItems = null
                            shareModalTemplate = ShareTemplate.DAILY
                        },
                        onClose = {
                            audioPlayer.stop()
                            activeSessionItems = null
                        }
                    )
                }

                // Material 3 Full-Screen Rise-Up Share Poster Studio
                AnimatedModalOverlay(target = shareModalTemplate) { tpl ->
                    val shareStats = remember(
                        todayReviews,
                        streakDays,
                        total30dReviews,
                        dailyBuckets30d,
                        masteredVocab,
                        totalVocabCount,
                        masteredKana,
                        allKana.size,
                        settings.studyGoal,
                        settings.targetRetention,
                        jlptStages,
                        wordOfTheDay,
                        activeSeal
                    ) {
                        ShareStatsData(
                            todayReviews = todayReviews,
                            streakDays = streakDays,
                            total30dReviews = total30dReviews,
                            dailyBuckets30d = dailyBuckets30d,
                            masteredVocab = masteredVocab,
                            totalVocab = totalVocabCount,
                            masteredKana = masteredKana,
                            totalKana = allKana.size,
                            studyGoalLabel = settings.studyGoal.label,
                            targetRetention = settings.targetRetention,
                            jlptStages = jlptStages,
                            wordOfTheDay = wordOfTheDay,
                            sealId = activeSeal.id,
                            sealChars = activeSeal.stampChars,
                            sealTitle = activeSeal.title
                        )
                    }
                    ShareScreen(
                        stats = shareStats,
                        unlockedSeals = unlockedSeals,
                        selectedSealId = activeSeal.id,
                        onSelectSeal = { preferencesStore.updateSelectedSealId(it) },
                        initialTemplate = tpl,
                        initialSeed = displayedThemeSeed,
                        initialDark = darkTheme,
                        onShowMessage = { msg ->
                            scope.launch {
                                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                            }
                        },
                        onClose = { shareModalTemplate = null }
                    )
                }

                // 🎧 Audio Immersion Loop Radio Modal (Foreground only, 0 Service)
                AnimatedModalOverlay(target = radioModalPayload) { (customTitle, customWords) ->
                    AudioRadioScreen(
                        repository = repository,
                        bookmarkedIds = bookmarkedIds,
                        initialCustomTitle = customTitle,
                        initialCustomWords = customWords,
                        initialSource = RadioSource.TODAY_FOCUS,
                        onToggleBookmark = { id -> preferencesStore.toggleBookmark(id) },
                        onSpeak = ::speakJapaneseWithGuidance,
                        onStopAudio = { audioPlayer.stop() },
                        onCompletedSession = { preferencesStore.incrementImmersionCompleted() },
                        onClose = {
                            audioPlayer.stop()
                            radioModalPayload = null
                        }
                    )
                }

                // ⚔️ Conjugation & Katakana Dojo Modal
                AnimatedModalOverlay(target = dojoModalMode) { mode ->
                    DojoScreen(
                        repository = repository,
                        allKana = allKana,
                        initialMode = mode,
                        autoSpeak = settings.autoSpeak,
                        onSpeak = ::speakJapaneseWithGuidance,
                        onRoundCompleted = { preferencesStore.incrementDojoCompleted() },
                        onClose = {
                            audioPlayer.stop()
                            dojoModalMode = null
                        }
                    )
                }

                // 🃏 One-Handed 3D Swipe Flashcards Modal
                AnimatedModalOverlay(target = flashcardModalPayload) { (deckTitle, words) ->
                    FlashcardDeckScreen(
                        deckTitle = deckTitle,
                        initialWords = words,
                        bookmarkedIds = bookmarkedIds,
                        autoSpeak = settings.autoSpeak,
                        onToggleBookmark = { id -> preferencesStore.toggleBookmark(id) },
                        onSpeak = ::speakJapaneseWithGuidance,
                        onRecordSwipe = { vocab, remembered ->
                            scope.launch {
                                repository.recordFlashcardSwipe(vocab, remembered, settings.targetRetention)
                            }
                        },
                        onClose = {
                            audioPlayer.stop()
                            flashcardModalPayload = null
                        }
                    )
                }

                // 🔍 Quick Offline Sentence Furigana & Lookup Bottom Sheet
                if (showQuickSentenceSheet) {
                    QuickSentenceSheet(
                        repository = repository,
                        bookmarkedIds = bookmarkedIds,
                        onToggleBookmark = { id -> preferencesStore.toggleBookmark(id) },
                        onBatchBookmark = { ids -> preferencesStore.addBookmarks(ids) },
                        onSpeak = ::speakJapaneseWithGuidance,
                        onShowMessage = { msg ->
                            scope.launch {
                                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                            }
                        },
                        onDismiss = { showQuickSentenceSheet = false }
                    )
                }

                // 🌙 60-Second Zero-Stress Bedtime Recap Sheet
                bedtimeRecapItems?.let { recapList ->
                    BedtimeRecapSheet(
                        items = recapList,
                        memoryNotes = memoryNotes,
                        onSpeak = ::speakJapaneseWithGuidance,
                        onStopAudio = { audioPlayer.stop() },
                        onDismiss = { bedtimeRecapItems = null }
                    )
                }

                // 🎨 1-Tap Live Appearance & Palette Quick Sheet (Instant live preview behind sheet!)
                if (showAppearanceSheet) {
                    AppearanceQuickSheet(
                        currentSeed = settings.themeSeed,
                        currentDarkMode = settings.darkMode,
                        onSelectSeed = { preferencesStore.updateThemeSeed(it) },
                        onSelectDarkMode = { preferencesStore.updateDarkMode(it) },
                        onOpenSharePoster = { shareModalTemplate = ShareTemplate.DAILY },
                        onDismiss = { showAppearanceSheet = false }
                    )
                }

                // 120Hz GPU-accelerated Theme Sync Curtain
                ThemeTransitionCurtain(
                    targetSeed = settings.themeSeed,
                    displayedSeed = displayedThemeSeed,
                    onCommitSeed = { displayedThemeSeed = it }
                )
            }
        }
    }

/**
 * Retains the last non-null modal payload while [AnimatedVisibility] plays its exit transition
 * so full-screen modals glide smoothly down & fade out instead of vanishing on frame 0.
 */
@Composable
private fun <T : Any> AnimatedModalOverlay(
    target: T?,
    enter: EnterTransition = KotobaMotion.sessionEnter,
    exit: ExitTransition = KotobaMotion.sessionExit,
    content: @Composable (T) -> Unit
) {
    var cached by remember { mutableStateOf(target) }
    if (target != null) {
        cached = target
    }
    AnimatedVisibility(
        visible = target != null,
        enter = enter,
        exit = exit
    ) {
        cached?.let { value ->
            content(value)
        }
    }
}
