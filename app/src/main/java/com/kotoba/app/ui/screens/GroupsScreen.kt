package com.kotoba.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kotoba.app.data.content.StudyGroupEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.progress.FsrsCardEntity
import com.kotoba.app.data.repository.KotobaRepository
import com.kotoba.app.domain.audio.AudioPlayer
import com.kotoba.app.domain.lyrics.LyricsStore
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.PitchAccentText
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.M3CookieShape
import com.kotoba.app.ui.theme.m3ExpressivePress
import com.kotoba.app.ui.theme.m3HorizontalSegmentedShape
import com.kotoba.app.ui.theme.m3SegmentedShape
import com.kotoba.app.ui.theme.performLightTickHaptic
import com.kotoba.app.ui.theme.rememberM3HorizontalMorphingShape
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val GroupCardShape22 = RoundedCornerShape(22.dp)
private val VocabCardShape20 = RoundedCornerShape(20.dp)
private val EmblemShape12 = RoundedCornerShape(12.dp)
private val PillShape50 = RoundedCornerShape(50)

private enum class MasteryFilter(val label: String) {
    ALL("全部"),
    UNMASTERED("未掌握"),
    MASTERED("已掌握")
}

@Immutable
private sealed interface GroupsViewState {
    val depth: Int
    data class Grid(val dimension: String) : GroupsViewState { override val depth: Int = 0 }
    data class LyricsLibrary(val count: Int) : GroupsViewState { override val depth: Int = 1 }
    data class LyricsSong(val songId: String) : GroupsViewState { override val depth: Int = 2 }
    data class Bookmarks(val words: List<VocabEntity>) : GroupsViewState { override val depth: Int = 1 }
    data class WeakWords(val words: List<VocabEntity>) : GroupsViewState { override val depth: Int = 1 }
    data class Search(val query: String, val words: List<VocabEntity>) : GroupsViewState { override val depth: Int = 1 }
    data class Jlpt(val level: Int, val words: List<VocabEntity>) : GroupsViewState { override val depth: Int = 1 }
    data class GroupDetail(val group: StudyGroupEntity, val words: List<VocabEntity>) : GroupsViewState { override val depth: Int = 2 }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroupsScreen(
    repository: KotobaRepository,
    lyricsStore: LyricsStore,
    audioPlayer: AudioPlayer,
    openLyricsNonce: Int,
    contextGroups: List<StudyGroupEntity>,
    posGroups: List<StudyGroupEntity>,
    totalVocabCount: Int,
    jlptCounts: Map<Int, Int>,
    contextCounts: Map<String, Int>,
    posCounts: Map<String, Int>,
    masteredByContext: Map<String, Int>,
    masteredByPos: Map<String, Int>,
    fsrsMap: Map<String, FsrsCardEntity>,
    bookmarkedIds: Set<String>,
    weakVocabCount: Int,
    selectedGroup: StudyGroupEntity?,
    onSelectGroup: (StudyGroupEntity?) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onBatchBookmark: (List<String>) -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onStartGroupSession: (dimension: String, groupCode: String) -> Unit,
    onStartJlptSession: (jlptLevel: Int) -> Unit,
    onStartBookmarkSession: () -> Unit,
    onStartWeakWordsSession: () -> Unit,
    onStartSongVocabSession: (List<String>) -> Unit,
    onOpenQuickSentence: () -> Unit,
    onOpenFlashcards: (title: String, words: List<VocabEntity>) -> Unit,
    onOpenRadio: (title: String, words: List<VocabEntity>) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val savedSongs by lyricsStore.songs.collectAsStateWithLifecycle()

    var dimension by remember { mutableStateOf("CONTEXT") }
    var selectedJlpt by remember { mutableStateOf<Int?>(null) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showWeakWords by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var activeSongId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var detailVocab by remember { mutableStateOf<VocabEntity?>(null) }

    val activeSong = remember(savedSongs, activeSongId) {
        activeSongId?.let { id -> savedSongs.firstOrNull { it.id == id } }
    }

    // Preloaded view state so Shared-Axis X animates directly with real content (ZERO spinner blink!)
    var viewState by remember { mutableStateOf<GroupsViewState>(GroupsViewState.Grid("CONTEXT")) }

    LaunchedEffect(openLyricsNonce) {
        if (openLyricsNonce > 0) {
            searchQuery = ""
            selectedJlpt = null
            showBookmarks = false
            showWeakWords = false
            activeSongId = null
            showLyrics = true
            viewState = GroupsViewState.LyricsLibrary(savedSongs.size)
        }
    }

    LaunchedEffect(selectedGroup) {
        if (selectedGroup != null) {
            activeSongId = null
            showLyrics = false
            showWeakWords = false
            val words = repository.getVocabForGroup(selectedGroup.dimension, selectedGroup.groupCode)
            viewState = GroupsViewState.GroupDetail(selectedGroup, words)
        } else if (viewState is GroupsViewState.GroupDetail) {
            viewState = when {
                showLyrics -> GroupsViewState.LyricsLibrary(savedSongs.size)
                showWeakWords -> GroupsViewState.WeakWords(repository.getWeakVocab())
                showBookmarks -> GroupsViewState.Bookmarks(repository.getBookmarkedVocab(bookmarkedIds))
                selectedJlpt != null -> {
                    val lvl = selectedJlpt!!
                    GroupsViewState.Jlpt(lvl, repository.getVocabForJlptLevel(lvl))
                }
                searchQuery.isNotBlank() -> GroupsViewState.Search(searchQuery, repository.searchVocab(searchQuery))
                else -> GroupsViewState.Grid(dimension)
            }
        }
    }

    // Keep Bookmarks view live when user stars/unstars inside it
    LaunchedEffect(showBookmarks, bookmarkedIds) {
        if (selectedGroup == null && activeSongId == null && showBookmarks) {
            viewState = GroupsViewState.Bookmarks(repository.getBookmarkedVocab(bookmarkedIds))
        }
    }

    // Keep Weak Words ("错题本") live whenever FSRS states update
    LaunchedEffect(showWeakWords, weakVocabCount) {
        if (selectedGroup == null && activeSongId == null && showWeakWords) {
            viewState = GroupsViewState.WeakWords(repository.getWeakVocab())
        }
    }

    // Keep Lyrics views live when songs are added/deleted/opened
    LaunchedEffect(showLyrics, activeSongId, savedSongs.size) {
        if (selectedGroup != null) return@LaunchedEffect
        val songId = activeSongId
        if (songId != null && savedSongs.any { it.id == songId }) {
            viewState = GroupsViewState.LyricsSong(songId)
        } else if (songId != null) {
            activeSongId = null
            viewState = GroupsViewState.LyricsLibrary(savedSongs.size)
        } else if (showLyrics) {
            viewState = GroupsViewState.LyricsLibrary(savedSongs.size)
        }
    }

    // 180ms Debounced offline search to prevent per-keystroke SQLite churn
    LaunchedEffect(searchQuery) {
        if (selectedGroup != null || activeSongId != null) return@LaunchedEffect
        if (searchQuery.isNotBlank()) {
            delay(180)
            showBookmarks = false
            showWeakWords = false
            showLyrics = false
            val hits = repository.searchVocab(searchQuery)
            viewState = GroupsViewState.Search(searchQuery, hits)
        } else if (showLyrics) {
            viewState = GroupsViewState.LyricsLibrary(savedSongs.size)
        } else if (showWeakWords) {
            viewState = GroupsViewState.WeakWords(repository.getWeakVocab())
        } else if (showBookmarks) {
            viewState = GroupsViewState.Bookmarks(repository.getBookmarkedVocab(bookmarkedIds))
        } else if (selectedJlpt != null) {
            val lvl = selectedJlpt!!
            viewState = GroupsViewState.Jlpt(lvl, repository.getVocabForJlptLevel(lvl))
        } else {
            viewState = GroupsViewState.Grid(dimension)
        }
    }

    // Predictive Back inside GroupsScreen
    BackHandler(
        enabled = selectedGroup != null || activeSongId != null || showLyrics || showWeakWords || selectedJlpt != null || showBookmarks || searchQuery.isNotBlank()
    ) {
        when {
            activeSongId != null -> activeSongId = null
            selectedGroup != null -> onSelectGroup(null)
            searchQuery.isNotBlank() -> searchQuery = ""
            showLyrics -> {
                showLyrics = false
                viewState = GroupsViewState.Grid(dimension)
            }
            showWeakWords -> {
                showWeakWords = false
                viewState = GroupsViewState.Grid(dimension)
            }
            showBookmarks -> {
                showBookmarks = false
                viewState = GroupsViewState.Grid(dimension)
            }
            selectedJlpt != null -> {
                selectedJlpt = null
                viewState = GroupsViewState.Grid(dimension)
            }
        }
    }

    val view = LocalView.current
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val cardSurface = atmosphere.cardSurface(scheme)

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Unified compact header sitting snugly right below the status bar (18dp aligned across all 4 tabs)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (activeSong != null) {
                IconButton(
                    onClick = { activeSongId = null },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回歌词本")
                }
            } else if (selectedGroup != null) {
                IconButton(
                    onClick = { onSelectGroup(null) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
            }
            val topTitle = when {
                activeSong != null -> activeSong.title
                selectedGroup != null -> selectedGroup.title
                showLyrics && searchQuery.isBlank() -> "歌词学日语"
                showWeakWords && searchQuery.isBlank() -> "高频错题本"
                showBookmarks && searchQuery.isBlank() -> "我的生词本"
                else -> "词库 · $totalVocabCount 词"
            }
            AnimatedContent(
                targetState = topTitle,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 4 }) togetherWith
                        (fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 4 })
                },
                label = "groupsTitleTransition",
                modifier = Modifier.weight(1f)
            ) { titleText ->
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (selectedGroup == null && activeSong == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pixel-style borderless pill search bar + tonal sentence scan button (unified 46dp height)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = PillShape50,
                            color = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 14.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "搜汉字、假名、罗马音或释义…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
                                        cursorBrush = SolidColor(scheme.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "清空",
                                            tint = scheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                onOpenQuickSentence()
                            },
                            shape = PillShape50,
                            color = scheme.secondaryContainer,
                            contentColor = scheme.onSecondaryContainer,
                            modifier = Modifier.height(46.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    KotobaIcons.SentenceScan,
                                    contentDescription = "随手贴一句标假名",
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "句读",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    val levels = remember(jlptCounts) {
                        listOf<Pair<Int?, String>>(
                            null to "全部分组",
                            5 to "N5 · ${jlptCounts[5] ?: 0}",
                            4 to "N4 · ${jlptCounts[4] ?: 0}",
                            3 to "N3 · ${jlptCounts[3] ?: 0}",
                            2 to "N2 · ${jlptCounts[2] ?: 0}",
                            1 to "N1 · ${jlptCounts[1] ?: 0}"
                        )
                    }
                    // Borderless Tonal Pills with subtle visual separator between functional collections & JLPT levels
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "lyrics_chip") {
                            M3TonalFilterPill(
                                selected = showLyrics && searchQuery.isBlank(),
                                label = "歌词学日语",
                                leadingIcon = KotobaIcons.MusicNote,
                                accentContainer = scheme.tertiaryContainer,
                                accentContent = scheme.onTertiaryContainer,
                                onClick = {
                                    view.performLightTickHaptic()
                                    searchQuery = ""
                                    selectedJlpt = null
                                    showBookmarks = false
                                    showWeakWords = false
                                    showLyrics = !showLyrics
                                    if (!showLyrics) {
                                        viewState = GroupsViewState.Grid(dimension)
                                    }
                                }
                            )
                        }
                        item(key = "weak_words_chip") {
                            M3TonalFilterPill(
                                selected = showWeakWords && searchQuery.isBlank(),
                                label = "错题本 · $weakVocabCount",
                                leadingIcon = KotobaIcons.Flame,
                                accentContainer = scheme.tertiaryContainer,
                                accentContent = scheme.onTertiaryContainer,
                                onClick = {
                                    view.performLightTickHaptic()
                                    searchQuery = ""
                                    selectedJlpt = null
                                    showLyrics = false
                                    showBookmarks = false
                                    showWeakWords = !showWeakWords
                                    if (!showWeakWords) {
                                        viewState = GroupsViewState.Grid(dimension)
                                    }
                                }
                            )
                        }
                        item(key = "bookmarks_chip") {
                            M3TonalFilterPill(
                                selected = showBookmarks && searchQuery.isBlank(),
                                label = "生词本 · ${bookmarkedIds.size}",
                                leadingIcon = if (showBookmarks) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                                accentContainer = scheme.tertiaryContainer,
                                accentContent = scheme.onTertiaryContainer,
                                onClick = {
                                    view.performLightTickHaptic()
                                    searchQuery = ""
                                    selectedJlpt = null
                                    showLyrics = false
                                    showWeakWords = false
                                    showBookmarks = !showBookmarks
                                    if (!showBookmarks) {
                                        viewState = GroupsViewState.Grid(dimension)
                                    }
                                }
                            )
                        }
                        item(key = "filter_divider") {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .width(1.dp)
                                    .height(16.dp)
                                    .clip(PillShape50)
                                    .background(scheme.outlineVariant.copy(alpha = 0.6f))
                            )
                        }
                        items(levels, key = { it.first ?: -1 }) { (lvl, label) ->
                            M3TonalFilterPill(
                                selected = !showLyrics && !showWeakWords && !showBookmarks && selectedJlpt == lvl && searchQuery.isBlank(),
                                label = label,
                                leadingIcon = null,
                                accentContainer = scheme.primaryContainer,
                                accentContent = scheme.onPrimaryContainer,
                                onClick = {
                                    view.performLightTickHaptic()
                                    searchQuery = ""
                                    showLyrics = false
                                    showWeakWords = false
                                    showBookmarks = false
                                    selectedJlpt = lvl
                                    scope.launch {
                                        viewState = if (lvl == null) {
                                            GroupsViewState.Grid(dimension)
                                        } else {
                                            GroupsViewState.Jlpt(lvl, repository.getVocabForJlptLevel(lvl))
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Material 3 Directional Shared-Axis X Transition across Grid / JLPT / Search / GroupDetail
            AnimatedContent(
                targetState = viewState,
                transitionSpec = {
                    val target = targetState
                    val initial = initialState
                    val forward = when {
                        target.depth != initial.depth -> target.depth > initial.depth
                        target is GroupsViewState.Grid && initial is GroupsViewState.Grid ->
                            target.dimension == "POS"
                        target is GroupsViewState.Jlpt && initial is GroupsViewState.Jlpt ->
                            target.level < initial.level // N5 -> N4 -> N3 -> N2 -> N1 slides forward
                        else -> true
                    }
                    KotobaMotion.sharedAxisX(forward = forward)
                },
                modifier = Modifier.weight(1f),
                label = "groupsSharedAxisX"
            ) { state ->
                when (state) {
                    is GroupsViewState.LyricsLibrary -> LyricsLibraryView(
                        songs = savedSongs,
                        lyricsStore = lyricsStore,
                        audioPlayer = audioPlayer,
                        onOpenSong = { song -> activeSongId = song.id },
                        onShowMessage = onShowMessage
                    )

                    is GroupsViewState.LyricsSong -> {
                        val songObj = savedSongs.firstOrNull { it.id == state.songId }
                        if (songObj != null) {
                            LyricsSongStudyView(
                                song = songObj,
                                repository = repository,
                                lyricsStore = lyricsStore,
                                audioPlayer = audioPlayer,
                                fsrsMap = fsrsMap,
                                bookmarkedIds = bookmarkedIds,
                                onToggleBookmark = onToggleBookmark,
                                onBatchBookmark = onBatchBookmark,
                                onSpeak = onSpeak,
                                onInspectVocab = { detailVocab = it },
                                onStartSongVocabSession = onStartSongVocabSession,
                                onShowMessage = onShowMessage
                            )
                        }
                    }

                    is GroupsViewState.GroupDetail -> VocabWordLazyList(
                        headerTitle = state.group.subtitle,
                        ctaLabel = "主动回忆",
                        onCtaClick = { onStartGroupSession(state.group.dimension, state.group.groupCode) },
                        onFlashcardsClick = { onOpenFlashcards(state.group.title, it) },
                        onRadioClick = { onOpenRadio(state.group.title, it) },
                        words = state.words,
                        fsrsMap = fsrsMap,
                        bookmarkedIds = bookmarkedIds,
                        onToggleBookmark = onToggleBookmark,
                        onWordClick = { v ->
                            onSpeak(v.reading, false)
                            detailVocab = v
                        }
                    )

                    is GroupsViewState.Bookmarks -> VocabWordLazyList(
                        headerTitle = "我的生词本共收藏 ${state.words.size} 词",
                        emptyTitle = "生词本还是空的",
                        emptySubtitle = "在背词、查词或歌词里点亮右侧星标，即可收录到这里随时巩固",
                        emptyIcon = KotobaIcons.StarOutline,
                        emptyActionLabel = "浏览全部分组",
                        onEmptyAction = {
                            showBookmarks = false
                            viewState = GroupsViewState.Grid(dimension)
                        },
                        ctaLabel = if (state.words.isNotEmpty()) "主动回忆" else null,
                        onCtaClick = onStartBookmarkSession,
                        onFlashcardsClick = { onOpenFlashcards("我的生词本", it) },
                        onRadioClick = { onOpenRadio("我的生词本", it) },
                        words = state.words,
                        fsrsMap = fsrsMap,
                        bookmarkedIds = bookmarkedIds,
                        onToggleBookmark = onToggleBookmark,
                        onWordClick = { v ->
                            onSpeak(v.reading, false)
                            detailVocab = v
                        }
                    )

                    is GroupsViewState.WeakWords -> VocabWordLazyList(
                        headerTitle = "FSRS 自动聚合 ${state.words.size} 个高频易忘词（按薄弱度排序）",
                        emptyTitle = "目前没有高频错题",
                        emptySubtitle = "复习中点「重来」或偏难的词会自动汇总到这里进行定向扫盲",
                        emptyIcon = KotobaIcons.Flame,
                        emptyActionLabel = "回到全部分组",
                        onEmptyAction = {
                            showWeakWords = false
                            viewState = GroupsViewState.Grid(dimension)
                        },
                        ctaLabel = if (state.words.isNotEmpty()) "扫盲训练" else null,
                        onCtaClick = onStartWeakWordsSession,
                        onFlashcardsClick = { onOpenFlashcards("高频错题本", it) },
                        onRadioClick = { onOpenRadio("高频错题本", it) },
                        words = state.words,
                        fsrsMap = fsrsMap,
                        bookmarkedIds = bookmarkedIds,
                        onToggleBookmark = onToggleBookmark,
                        onWordClick = { v ->
                            onSpeak(v.reading, false)
                            detailVocab = v
                        }
                    )

                    is GroupsViewState.Search -> VocabWordLazyList(
                        headerTitle = "搜索「${state.query}」共命中 ${state.words.size} 条（最多显示 80 条）",
                        emptyTitle = "未找到「${state.query}」相关词汇",
                        emptySubtitle = "可尝试输入平假名、汉字原型，或点右上「句读」整句拆词",
                        emptyIcon = KotobaIcons.SentenceScan,
                        emptyActionLabel = "清空搜索",
                        onEmptyAction = { searchQuery = "" },
                        ctaLabel = null,
                        onCtaClick = {},
                        onFlashcardsClick = { onOpenFlashcards("搜索：${state.query}", it) },
                        onRadioClick = { onOpenRadio("搜索：${state.query}", it) },
                        words = state.words,
                        fsrsMap = fsrsMap,
                        bookmarkedIds = bookmarkedIds,
                        onToggleBookmark = onToggleBookmark,
                        onWordClick = { v ->
                            onSpeak(v.reading, false)
                            detailVocab = v
                        }
                    )

                    is GroupsViewState.Jlpt -> VocabWordLazyList(
                        headerTitle = "JLPT N${state.level} 离线全量词汇（共 ${state.words.size} 词）",
                        ctaLabel = "主动回忆",
                        onCtaClick = { onStartJlptSession(state.level) },
                        onFlashcardsClick = { onOpenFlashcards("JLPT N${state.level}", it) },
                        onRadioClick = { onOpenRadio("JLPT N${state.level}", it) },
                        words = state.words,
                        fsrsMap = fsrsMap,
                        bookmarkedIds = bookmarkedIds,
                        onToggleBookmark = onToggleBookmark,
                        onWordClick = { v ->
                            onSpeak(v.reading, false)
                            detailVocab = v
                        }
                    )

                    is GroupsViewState.Grid -> {
                        val groups = if (state.dimension == "CONTEXT") contextGroups else posGroups
                        val rows = remember(groups) { groups.chunked(2) }
                        val nativeFling = rememberNativeAndroidFlingBehavior()
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            flingBehavior = nativeFling,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "dimension_switch", contentType = "segmented") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    val isContext = state.dimension == "CONTEXT"
                                    Surface(
                                        onClick = {
                                            view.performLightTickHaptic()
                                            dimension = "CONTEXT"
                                            viewState = GroupsViewState.Grid("CONTEXT")
                                        },
                                        shape = m3HorizontalSegmentedShape(0, 2, outerCorner = 20.dp, innerCorner = 6.dp),
                                        color = if (isContext) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                        contentColor = if (isContext) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "18 语境场景",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isContext) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            view.performLightTickHaptic()
                                            dimension = "POS"
                                            viewState = GroupsViewState.Grid("POS")
                                        },
                                        shape = m3HorizontalSegmentedShape(1, 2, outerCorner = 20.dp, innerCorner = 6.dp),
                                        color = if (!isContext) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                        contentColor = if (!isContext) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "7 词性结构",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (!isContext) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            items(
                                items = rows,
                                key = { it.first().groupCode },
                                contentType = { "group_pair_row" }
                            ) { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { group ->
                                        val total = if (group.dimension == "CONTEXT") {
                                            contextCounts[group.groupCode] ?: 0
                                        } else {
                                            posCounts[group.groupCode] ?: 0
                                        }
                                        val mastered = if (group.dimension == "CONTEXT") {
                                            masteredByContext[group.groupCode] ?: 0
                                        } else {
                                            masteredByPos[group.groupCode] ?: 0
                                        }
                                        val progress = if (total > 0) mastered.toFloat() / total else 0f
                                        val tileInteraction = remember { MutableInteractionSource() }

                                        Surface(
                                            onClick = {
                                                view.performLightTickHaptic()
                                                onSelectGroup(group)
                                            },
                                            interactionSource = tileInteraction,
                                            modifier = Modifier
                                                .weight(1f)
                                                .m3ExpressivePress(tileInteraction, pressedScale = 0.97f),
                                            shape = atmosphere.cardShape,
                                            color = cardSurface,
                                            contentColor = scheme.onSurface
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = atmosphere.badgeShape,
                                                        color = scheme.secondaryContainer,
                                                        contentColor = scheme.onSecondaryContainer,
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = groupEmblem(group.groupCode),
                                                                style = MaterialTheme.typography.titleMedium,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "$total 词",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                        color = scheme.primary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                Text(
                                                    text = group.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = group.subtitle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = scheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                LinearProgressIndicator(
                                                    progress = { progress },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(5.dp)
                                                        .clip(PillShape50),
                                                    color = scheme.primary,
                                                    trackColor = scheme.surfaceContainerHighest,
                                                    strokeCap = StrokeCap.Round,
                                                    gapSize = 0.dp,
                                                    drawStopIndicator = {}
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Word Detail BottomSheet
    detailVocab?.let { vocab ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val conjugations = vocab.conjugationsPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }

        ModalBottomSheet(
            onDismissRequest = { detailVocab = null },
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
                val isDetailStarred = vocab.stableId in bookmarkedIds
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(vocab.posLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        if (vocab.contextLabel.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                Text(vocab.contextLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        Text("JLPT N${vocab.jlptLevel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onToggleBookmark(vocab.stableId) }) {
                        Icon(
                            if (isDetailStarred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                            contentDescription = "收藏生词",
                            tint = if (isDetailStarred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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
                            PitchAccentText(reading = vocab.reading, pitchAccent = vocab.pitchAccent)
                            vocab.pitchAccent?.let { accent ->
                                Text("[${accent}型]", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Text(vocab.kanji.ifBlank { vocab.reading }, style = MaterialTheme.typography.headlineMedium)
                        Text(vocab.displayMeaning, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onSpeak(vocab.reading, false) }) {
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

                if (vocab.exampleJa.isNotBlank()) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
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
                            Text(vocab.exampleJa, style = MaterialTheme.typography.titleMedium)
                            if (vocab.exampleZh.isNotBlank()) Text(vocab.exampleZh, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (vocab.memoryTip.isNotBlank()) {
                    Text(
                        text = "记忆提示：${vocab.memoryTip}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { onSpeak(vocab.exampleJa.ifBlank { vocab.reading }, false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(KotobaIcons.VolumeUp, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (vocab.exampleJa.isNotBlank()) "朗读整句例句" else "朗读单词发音", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun M3TonalFilterPill(
    selected: Boolean,
    label: String,
    leadingIcon: ImageVector?,
    accentContainer: androidx.compose.ui.graphics.Color,
    accentContent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = PillShape50,
        color = if (selected) accentContainer else scheme.surfaceContainerHigh,
        contentColor = if (selected) accentContent else scheme.onSurfaceVariant,
        modifier = Modifier.height(34.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun VocabWordLazyList(
    headerTitle: String,
    emptyTitle: String = "暂无符合条件的词汇",
    emptySubtitle: String = "切换筛选条件或继续学习积累新词",
    emptyIcon: ImageVector = KotobaIcons.BookOpen,
    emptyActionLabel: String? = null,
    onEmptyAction: (() -> Unit)? = null,
    ctaLabel: String?,
    onCtaClick: () -> Unit,
    onFlashcardsClick: (List<VocabEntity>) -> Unit,
    onRadioClick: (List<VocabEntity>) -> Unit,
    words: List<VocabEntity>,
    fsrsMap: Map<String, FsrsCardEntity>,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onWordClick: (VocabEntity) -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    var masteryFilter by remember(headerTitle) { mutableStateOf(MasteryFilter.ALL) }
    val filteredWords = remember(words, fsrsMap, masteryFilter) {
        when (masteryFilter) {
            MasteryFilter.ALL -> words
            MasteryFilter.UNMASTERED -> words.filter { (fsrsMap[it.stableId]?.stability ?: 0.0) < 3.0 }
            MasteryFilter.MASTERED -> words.filter { (fsrsMap[it.stableId]?.stability ?: 0.0) >= 3.0 }
        }
    }

    val nativeFling = rememberNativeAndroidFlingBehavior()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        flingBehavior = nativeFling,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (words.isNotEmpty()) {
            item(key = "list_header", contentType = "header") {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Borderless M3 Expressive Connected Mastery Filter Strip
            item(key = "mastery_filter", contentType = "filter") {
                val entries = MasteryFilter.entries
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    entries.forEachIndexed { idx, f ->
                        val selected = masteryFilter == f
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                masteryFilter = f
                            },
                            shape = m3HorizontalSegmentedShape(idx, entries.size, outerCorner = 18.dp, innerCorner = 5.dp),
                            color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh,
                            contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = f.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // M3 Expressive Morphing Connected Action Bar (主动回忆 | 速刷闪卡 | 磨耳朵)
        if (filteredWords.isNotEmpty()) {
            item(key = "list_cta", contentType = "cta") {
                val count = if (ctaLabel != null) 3 else 2
                val ctaInteraction = remember { MutableInteractionSource() }
                val flashInteraction = remember { MutableInteractionSource() }
                val radioInteraction = remember { MutableInteractionSource() }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    var slot = 0
                    if (ctaLabel != null) {
                        val shape = rememberM3HorizontalMorphingShape(slot++, count, ctaInteraction, outerCorner = 22.dp, innerCorner = 6.dp)
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                onCtaClick()
                            },
                            interactionSource = ctaInteraction,
                            shape = shape,
                            color = scheme.primary,
                            contentColor = scheme.onPrimary,
                            modifier = Modifier
                                .weight(1.22f)
                                .height(44.dp)
                                .m3ExpressivePress(ctaInteraction, pressedScale = 0.97f)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    ctaLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    val flashShape = rememberM3HorizontalMorphingShape(slot++, count, flashInteraction, outerCorner = 22.dp, innerCorner = 6.dp)
                    Surface(
                        onClick = {
                            view.performLightTickHaptic()
                            onFlashcardsClick(filteredWords.take(40))
                        },
                        interactionSource = flashInteraction,
                        shape = flashShape,
                        color = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .m3ExpressivePress(flashInteraction, pressedScale = 0.97f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(KotobaIcons.Flashcards, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("速刷闪卡", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                    val radioShape = rememberM3HorizontalMorphingShape(slot, count, radioInteraction, outerCorner = 22.dp, innerCorner = 6.dp)
                    Surface(
                        onClick = {
                            view.performLightTickHaptic()
                            onRadioClick(filteredWords.take(50))
                        },
                        interactionSource = radioInteraction,
                        shape = radioShape,
                        color = scheme.tertiaryContainer,
                        contentColor = scheme.onTertiaryContainer,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(44.dp)
                            .m3ExpressivePress(radioInteraction, pressedScale = 0.97f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(KotobaIcons.Headphones, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("磨耳朵", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // Centered M3 Expressive 8-Petal Cookie Empty State
        if (filteredWords.isEmpty()) {
            item(key = "empty_state", contentType = "empty") {
                val cookie8 = remember { M3CookieShape(lobes = 8, amplitudeFraction = 0.07f) }
                val isFilterEmpty = words.isNotEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = cookie8,
                        color = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = emptyIcon,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isFilterEmpty) "当前筛选下暂无词汇" else emptyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isFilterEmpty) "点下方按钮切回「全部」，查看本组全部 ${words.size} 个词汇" else emptySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    val actionLabel = if (isFilterEmpty) "显示全部词汇" else emptyActionLabel
                    val actionHandler = if (isFilterEmpty) ({ masteryFilter = MasteryFilter.ALL }) else onEmptyAction
                    if (actionLabel != null && actionHandler != null) {
                        Spacer(Modifier.height(2.dp))
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                actionHandler()
                            },
                            shape = PillShape50,
                            color = scheme.primaryContainer,
                            contentColor = scheme.onPrimaryContainer,
                            modifier = Modifier.height(40.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // M3 Expressive Vertical Segmented Connected Vocab Card Group (2dp seam!)
            itemsIndexed(
                items = filteredWords,
                key = { _, it -> it.stableId },
                contentType = { _, _ -> "vocab_card" }
            ) { idx, vocab ->
                VocabListCard(
                    vocab = vocab,
                    mastered = (fsrsMap[vocab.stableId]?.stability ?: 0.0) >= 3.0,
                    starred = vocab.stableId in bookmarkedIds,
                    shape = m3SegmentedShape(idx, filteredWords.size, outerCorner = 22.dp, innerCorner = 4.dp),
                    onToggleStar = { onToggleBookmark(vocab.stableId) },
                    onClick = { onWordClick(vocab) }
                )
            }
        }
        item(key = "bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VocabListCard(
    vocab: VocabEntity,
    mastered: Boolean,
    starred: Boolean,
    shape: Shape? = null,
    onToggleStar: () -> Unit,
    onClick: () -> Unit
) {
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val containerColor = if (mastered) {
        scheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        atmosphere.cardSurface(scheme)
    }
    Surface(
        onClick = onClick,
        shape = shape ?: atmosphere.cardShape,
        color = containerColor,
        contentColor = scheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = vocab.kanji.ifBlank { vocab.reading },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (vocab.kanji.isNotBlank() && vocab.kanji != vocab.reading) {
                        PitchAccentText(
                            reading = vocab.reading,
                            pitchAccent = vocab.pitchAccent,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else if (vocab.pitchAccent != null) {
                        PitchAccentText(
                            reading = vocab.reading,
                            pitchAccent = vocab.pitchAccent,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = PillShape50,
                        color = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurfaceVariant
                    ) {
                        Text(
                            text = "${vocab.posLabel} · N${vocab.jlptLevel}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onToggleStar,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (starred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                            contentDescription = "收藏生词",
                            tint = if (starred) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Text(
                text = vocab.displayMeaning,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (vocab.exampleJa.isNotBlank()) {
                Text(
                    text = vocab.exampleJa,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
