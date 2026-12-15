package com.kotoba.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.kotoba.app.data.content.StudyGroupEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.prefs.UserPreferencesStore
import com.kotoba.app.data.repository.KotobaRepository
import com.kotoba.app.domain.audio.AudioPackId
import com.kotoba.app.domain.audio.AudioPlayer
import com.kotoba.app.domain.audio.TtsStatus
import com.kotoba.app.domain.fsrs.WeakWordsSelector
import com.kotoba.app.domain.lyrics.LyricsStore
import com.kotoba.app.domain.recall.RecallItem
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.screens.GroupsScreen
import com.kotoba.app.ui.screens.InsightsScreen
import com.kotoba.app.ui.screens.JlptStageProgress
import com.kotoba.app.ui.screens.PathScreen
import com.kotoba.app.ui.screens.SessionScreen
import com.kotoba.app.ui.screens.ShareScreen
import com.kotoba.app.ui.screens.TodayScreen
import com.kotoba.app.ui.screens.TodaySummary
import com.kotoba.app.ui.screens.computeHeatmapStats
import com.kotoba.app.ui.share.SharePosterStyle
import com.kotoba.app.ui.share.ShareStatsData
import com.kotoba.app.ui.share.ShareTemplate
import com.kotoba.app.ui.theme.KotobaAtmosphericBackdrop
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.KotobaTheme
import com.kotoba.app.ui.theme.KotobaThemeSeed
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.ThemeTransitionCurtain
import kotlinx.coroutines.Dispatchers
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

    fun icon(): ImageVector = when (this) {
        TODAY -> KotobaIcons.Sparkle
        PATH -> KotobaIcons.StairsPath
        GROUPS -> KotobaIcons.GridModules
        INSIGHTS -> KotobaIcons.BarChart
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
                    val json = repository.exportBackupJson(settings, bookmarkedIds)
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

    val dueCount = remember(allFsrsStates, todayReviews) {
        val now = System.currentTimeMillis()
        allFsrsStates.count { it.dueEpochMs in 1..now }
    }
    val masteredKana = remember(allKana, fsrsMap) {
        allKana.count { (fsrsMap[it.stableId]?.stability ?: 0.0) >= 3.0 }
    }
    val featuredGroups = remember(contextGroups) { contextGroups.take(4) }
    val todaySummary = remember(
        dueCount,
        todayReviews,
        masteredKana,
        allKana.size,
        masteredVocab,
        totalVocabCount,
        settings.targetRetention,
        settings.dailyNewLimit,
        settings.studyGoal
    ) {
        TodaySummary(
            dueCount = dueCount,
            reviewedToday = todayReviews,
            masteredKanaCount = masteredKana,
            totalKanaCount = allKana.size,
            masteredVocabCount = masteredVocab,
            totalVocabCount = totalVocabCount,
            targetRetention = settings.targetRetention,
            dailyQueueTarget = settings.dailyNewLimit,
            studyGoalShortLabel = settings.studyGoal.shortLabel
        )
    }

    fun navigateToTab(tab: KotobaTab) {
        if (tab.ordinal == pagerState.currentPage && (tab != KotobaTab.GROUPS || selectedGroup == null)) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (tab != KotobaTab.GROUPS) selectedGroup = null
        scope.launch {
            val target = tab.ordinal
            val current = pagerState.currentPage
            val dist = abs(target - current)
            if (dist > 1) {
                // Jump to immediate neighbor first so we never fly wildly across 2 unrelated pages
                val staging = if (target > current) target - 1 else target + 1
                pagerState.scrollToPage(staging)
            }
            pagerState.animateScrollToPage(
                page = target,
                animationSpec = KotobaMotion.pagerSnapSpring()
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

    val (dailyBuckets30d, streakDays, total30dReviews) = remember(recentLogs) {
        computeHeatmapStats(recentLogs, days = 30)
    }

    // Predictive Back handling for Share / Session modals & returning to Home tab smoothly
    BackHandler(enabled = shareModalTemplate != null) {
        shareModalTemplate = null
    }
    BackHandler(enabled = shareModalTemplate == null && activeSessionItems != null) {
        audioPlayer.stop()
        activeSessionItems = null
    }
    BackHandler(enabled = shareModalTemplate == null && activeSessionItems == null && selectedGroup == null && pagerState.currentPage != 0) {
        navigateToTab(KotobaTab.TODAY)
    }

    // Deferred draw-phase state for background depth scale & scrim (ZERO recomposition during animation)
    val isSessionOpen = activeSessionItems != null || shareModalTemplate != null
    val backgroundScaleState = animateFloatAsState(
        targetValue = if (isSessionOpen) 0.96f else 1f,
        animationSpec = tween(durationMillis = 250, easing = KotobaMotion.EmphasizedDecelerate),
        label = "bgDepthScale"
    )
    val scrimAlphaState = animateFloatAsState(
        targetValue = if (isSessionOpen) 0.24f else 0f,
        animationSpec = tween(durationMillis = 200, easing = KotobaMotion.StandardEasing),
        label = "bgScrimAlpha"
    )

    val pagerFlingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapPositionalThreshold = 0.26f,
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
                                        jlptStages = jlptStages,
                                        currentSeed = settings.themeSeed,
                                        wordOfTheDay = wordOfTheDay,
                                        bookmarkedIds = bookmarkedIds,
                                        featuredGroups = featuredGroups,
                                        onUpdateStudyGoal = { preferencesStore.updateStudyGoal(it) },
                                        onCycleTheme = {
                                            val all = KotobaThemeSeed.entries
                                            val next = all[(all.indexOf(settings.themeSeed) + 1) % all.size]
                                            preferencesStore.updateThemeSeed(next)
                                        },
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
                                            launchSession {
                                                repository.buildDailySession(
                                                    studyGoal = settings.studyGoal,
                                                    maxItems = settings.dailyNewLimit
                                                )
                                            }
                                        },
                                        onOpenKanaPath = { navigateToTab(KotobaTab.PATH) },
                                        onOpenVocabLibrary = {
                                            selectedGroup = null
                                            navigateToTab(KotobaTab.GROUPS)
                                        },
                                        onOpenLyricsStudio = {
                                            selectedGroup = null
                                            openLyricsNonce += 1
                                            navigateToTab(KotobaTab.GROUPS)
                                        },
                                        onStartKanaQuiz = {
                                            launchSession {
                                                repository.buildKanaQuizSession("SEION", false, 8)
                                            }
                                        },
                                        onStartBookmarkSession = ::startBookmarkSession,
                                        onOpenGroup = { group ->
                                            selectedGroup = group
                                            navigateToTab(KotobaTab.GROUPS)
                                        }
                                    )

                                    KotobaTab.PATH -> PathScreen(
                                        allKana = allKana,
                                        jlptStages = jlptStages,
                                        fsrsMap = fsrsMap,
                                        onSpeak = ::speakJapaneseWithGuidance,
                                        onToggleKanaMaster = { stableId ->
                                            scope.launch { repository.toggleKanaQuickMaster(stableId) }
                                        },
                                        onStartKanaQuiz = { category, useKatakana ->
                                            launchSession {
                                                repository.buildKanaQuizSession(category, useKatakana, 10)
                                            }
                                        },
                                        onStartJlptSession = { level ->
                                            launchSession {
                                                repository.buildJlptLevelSession(level, settings.dailyNewLimit)
                                            }
                                        }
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
                                        onUpdateStudyGoal = { preferencesStore.updateStudyGoal(it) },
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
                                        onOpenShareStreak = { shareModalTemplate = ShareTemplate.STREAK }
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
                                containerColor = atmosphere.navBarBg
                            ) {
                                KotobaTab.entries.forEach { tab ->
                                    NavigationRailItem(
                                        selected = currentTab == tab,
                                        onClick = { navigateToTab(tab) },
                                        icon = { Icon(tab.icon(), contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1) }
                                    )
                                }
                            }
                            Scaffold(
                                containerColor = Color.Transparent,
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
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                Column {
                                    if (atmosphere.navBarDividerWidth > 0.dp) {
                                        HorizontalDivider(
                                            thickness = atmosphere.navBarDividerWidth,
                                            color = atmosphere.navBarDividerColor
                                        )
                                    }
                                    NavigationBar(
                                        containerColor = atmosphere.navBarBg
                                    ) {
                                        KotobaTab.entries.forEach { tab ->
                                            NavigationBarItem(
                                                selected = currentTab == tab,
                                                onClick = { navigateToTab(tab) },
                                                icon = { Icon(tab.icon(), contentDescription = tab.label) },
                                                label = { Text(tab.label, maxLines = 1, softWrap = false) }
                                            )
                                        }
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

                // Material 3 Full-Screen Modal Rise-Up Transition for Active Recall Session
                AnimatedVisibility(
                    visible = activeSessionItems != null,
                    enter = KotobaMotion.sessionEnter,
                    exit = KotobaMotion.sessionExit
                ) {
                    activeSessionItems?.let { session ->
                        SessionScreen(
                            items = session,
                            targetRetention = settings.targetRetention,
                            autoSpeak = settings.autoSpeak,
                            slowSpeechDefault = settings.slowSpeechDefault,
                            bookmarkedIds = bookmarkedIds,
                            fsrsScheduler = repository.fsrsScheduler,
                            recallEngine = repository.recallEngine,
                            onToggleBookmark = { id -> preferencesStore.toggleBookmark(id) },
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
                }

                // Material 3 Full-Screen Rise-Up Share Poster Studio
                AnimatedVisibility(
                    visible = shareModalTemplate != null,
                    enter = KotobaMotion.sessionEnter,
                    exit = KotobaMotion.sessionExit
                ) {
                    shareModalTemplate?.let { tpl ->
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
                            wordOfTheDay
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
                                wordOfTheDay = wordOfTheDay
                            )
                        }
                        val defaultPosterStyle = remember(displayedThemeSeed, darkTheme) {
                            when (displayedThemeSeed) {
                                KotobaThemeSeed.WASHI_BAMBOO -> if (darkTheme) SharePosterStyle.BAMBOO_NIGHT else SharePosterStyle.WASHI
                                KotobaThemeSeed.SAKURA_WASHI -> SharePosterStyle.SAKURA
                                KotobaThemeSeed.AIZOME_INDIGO -> SharePosterStyle.INDIGO
                                KotobaThemeSeed.MOMIJI_CLAY -> SharePosterStyle.MOMIJI_LACQUER
                                KotobaThemeSeed.DYNAMIC -> if (darkTheme) SharePosterStyle.KINTSUGI_NOIR else SharePosterStyle.WASHI
                            }
                        }
                        ShareScreen(
                            stats = shareStats,
                            initialTemplate = tpl,
                            initialStyle = defaultPosterStyle,
                            onShowMessage = { msg ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                                }
                            },
                            onClose = { shareModalTemplate = null }
                        )
                    }
                }

                // 120Hz GPU-accelerated Japanese Ink-Wash Curtain for smooth theme transitions
                ThemeTransitionCurtain(
                    targetSeed = settings.themeSeed,
                    displayedSeed = displayedThemeSeed,
                    onCommitSeed = { displayedThemeSeed = it }
                )
            }
        }
    }
