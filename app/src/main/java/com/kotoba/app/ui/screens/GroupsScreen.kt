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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kotoba.app.data.content.StudyGroupEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.progress.FsrsCardEntity
import com.kotoba.app.data.repository.KotobaRepository
import com.kotoba.app.domain.audio.AudioPlayer
import com.kotoba.app.domain.lyrics.LyricsStore
import com.kotoba.app.domain.lyrics.SavedSong
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.PitchAccentText
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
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

    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val cardBorder = atmosphere.cardBorder(scheme)
    val cardSurface = atmosphere.cardSurface(scheme)
    val cardElevation = CardDefaults.cardElevation(defaultElevation = atmosphere.cardElevation)

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Unified compact header sitting snugly right below the status bar (zero wasted void!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("搜索汉字、假名、罗马音或释义...", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "清空")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50)
                    )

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
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "lyrics_chip") {
                            FilterChip(
                                selected = showLyrics && searchQuery.isBlank(),
                                onClick = {
                                    searchQuery = ""
                                    selectedJlpt = null
                                    showBookmarks = false
                                    showWeakWords = false
                                    showLyrics = !showLyrics
                                    if (!showLyrics) {
                                        viewState = GroupsViewState.Grid(dimension)
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        KotobaIcons.MusicNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("歌词学日语", maxLines = 1, softWrap = false) }
                            )
                        }
                        item(key = "weak_words_chip") {
                            FilterChip(
                                selected = showWeakWords && searchQuery.isBlank(),
                                onClick = {
                                    searchQuery = ""
                                    selectedJlpt = null
                                    showLyrics = false
                                    showBookmarks = false
                                    showWeakWords = !showWeakWords
                                    if (!showWeakWords) {
                                        viewState = GroupsViewState.Grid(dimension)
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        KotobaIcons.Flame,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("错题本 · $weakVocabCount", maxLines = 1, softWrap = false) }
                            )
                        }
                        item(key = "bookmarks_chip") {
                            FilterChip(
                                selected = showBookmarks && searchQuery.isBlank(),
                                onClick = {
                                    searchQuery = ""
                                    selectedJlpt = null
                                    showLyrics = false
                                    showWeakWords = false
                                    showBookmarks = !showBookmarks
                                    if (!showBookmarks) {
                                        viewState = GroupsViewState.Grid(dimension)
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        if (showBookmarks) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("生词本 · ${bookmarkedIds.size}", maxLines = 1, softWrap = false) }
                            )
                        }
                        items(levels, key = { it.first ?: -1 }) { (lvl, label) ->
                            FilterChip(
                                selected = !showLyrics && !showWeakWords && !showBookmarks && selectedJlpt == lvl && searchQuery.isBlank(),
                                onClick = {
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
                                },
                                label = { Text(label, maxLines = 1, softWrap = false) }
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
                        ctaLabel = "对本组发起主动回忆训练（${state.words.size} 词）",
                        onCtaClick = { onStartGroupSession(state.group.dimension, state.group.groupCode) },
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
                        headerTitle = if (state.words.isEmpty()) "还没有收藏生词，点击任意词卡右侧星标即可收录" else "我的生词本共收藏 ${state.words.size} 词",
                        ctaLabel = if (state.words.isNotEmpty()) "发起生词本专项回炉训练（${state.words.size} 词）" else null,
                        onCtaClick = onStartBookmarkSession,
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
                        headerTitle = if (state.words.isEmpty()) {
                            "太棒了！目前没有高频易忘词，复习中点「重来」或偏难的词会自动聚合到这里"
                        } else {
                            "FSRS 自动聚合 ${state.words.size} 个高频易忘词（按遗忘次数与薄弱度排序）"
                        },
                        ctaLabel = if (state.words.isNotEmpty()) "发起错题本专项扫盲训练（${state.words.size} 词）" else null,
                        onCtaClick = onStartWeakWordsSession,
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
                        ctaLabel = null,
                        onCtaClick = {},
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
                        headerTitle = "JLPT N${state.level} 离线全量词汇",
                        ctaLabel = "发起 JLPT N${state.level} 专项主动回忆训练（${state.words.size} 词）",
                        onCtaClick = { onStartJlptSession(state.level) },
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
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "dimension_switch", contentType = "segmented") {
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SegmentedButton(
                                        selected = state.dimension == "CONTEXT",
                                        onClick = {
                                            dimension = "CONTEXT"
                                            viewState = GroupsViewState.Grid("CONTEXT")
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                                    ) { Text("18 语境场景", maxLines = 1, softWrap = false) }
                                    SegmentedButton(
                                        selected = state.dimension == "POS",
                                        onClick = {
                                            dimension = "POS"
                                            viewState = GroupsViewState.Grid("POS")
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                                    ) { Text("7 词性结构", maxLines = 1, softWrap = false) }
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

                                        Card(
                                            onClick = { onSelectGroup(group) },
                                            modifier = Modifier.weight(1f),
                                            shape = atmosphere.cardShape,
                                            border = cardBorder,
                                            elevation = cardElevation,
                                            colors = CardDefaults.cardColors(
                                                containerColor = cardSurface
                                            )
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
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = groupEmblem(group.groupCode),
                                                                style = MaterialTheme.typography.titleMedium,
                                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "$total 词",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary,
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
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                LinearProgressIndicator(
                                                    progress = { progress },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(5.dp)
                                                        .clip(PillShape50),
                                                    strokeCap = StrokeCap.Round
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
private fun VocabWordLazyList(
    headerTitle: String,
    ctaLabel: String?,
    onCtaClick: () -> Unit,
    words: List<VocabEntity>,
    fsrsMap: Map<String, FsrsCardEntity>,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onWordClick: (VocabEntity) -> Unit
) {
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "list_header", contentType = "header") {
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (words.isNotEmpty()) {
            item(key = "mastery_filter", contentType = "filter") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MasteryFilter.entries.forEach { f ->
                        FilterChip(
                            selected = masteryFilter == f,
                            onClick = { masteryFilter = f },
                            label = { Text(f.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }
        }
        if (ctaLabel != null && words.isNotEmpty()) {
            item(key = "list_cta", contentType = "cta") {
                Button(
                    onClick = onCtaClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = PillShape50
                ) {
                    Text(ctaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        items(
            items = filteredWords,
            key = { it.stableId },
            contentType = { "vocab_card" }
        ) { vocab ->
            VocabListCard(
                vocab = vocab,
                mastered = (fsrsMap[vocab.stableId]?.stability ?: 0.0) >= 3.0,
                starred = vocab.stableId in bookmarkedIds,
                onToggleStar = { onToggleBookmark(vocab.stableId) },
                onClick = { onWordClick(vocab) }
            )
        }
        item(key = "bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
internal fun VocabListCard(
    vocab: VocabEntity,
    mastered: Boolean,
    starred: Boolean,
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
    Card(
        onClick = onClick,
        shape = atmosphere.cardShape,
        border = atmosphere.cardBorder(scheme),
        elevation = CardDefaults.cardElevation(defaultElevation = atmosphere.cardElevation),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = vocab.kanji.ifBlank { vocab.reading },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    PitchAccentText(
                        reading = vocab.reading,
                        pitchAccent = vocab.pitchAccent,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = PillShape50,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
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
                            tint = if (starred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
