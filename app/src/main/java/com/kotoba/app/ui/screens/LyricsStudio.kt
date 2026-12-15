package com.kotoba.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.progress.FsrsCardEntity
import com.kotoba.app.data.repository.KotobaRepository
import com.kotoba.app.domain.audio.AudioPlayer
import com.kotoba.app.domain.lyrics.AnalyzedLyricLine
import com.kotoba.app.domain.lyrics.AnalyzedSong
import com.kotoba.app.domain.lyrics.LyricToken
import com.kotoba.app.domain.lyrics.LyricsParser
import com.kotoba.app.domain.lyrics.LyricsStore
import com.kotoba.app.domain.lyrics.LyricsTranslator
import com.kotoba.app.domain.lyrics.SavedSong
import com.kotoba.app.domain.lyrics.SongAudioController
import com.kotoba.app.domain.lyrics.SongPlaybackState
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import kotlin.math.abs
private enum class LyricsStudyMode(val label: String) {
    READ("精读注音"),
    CLOZE("挖空跟练"),
    VOCAB("本歌词单")
}

private val LyricsCardShape = RoundedCornerShape(22.dp)
private val LyricsPillShape = RoundedCornerShape(50)

private const val AUTO_FOLLOW_PAUSE_MS = 3500L

/**
 * Music-player style auto-follow: while local audio plays, the active lyric line glides to the
 * vertical center of the viewport. Pauses for [AUTO_FOLLOW_PAUSE_MS] whenever the user touches or
 * flings the list so it never fights the finger, then resumes on the next line change.
 */
@Composable
private fun AutoFollowActiveLyric(
    listState: LazyListState,
    activeLineIndex: Int,
    isPlaying: Boolean,
    enabled: Boolean,
    headerItemCount: Int
) {
    val userDragging by listState.interactionSource.collectIsDraggedAsState()
    var lastUserTouchMs by remember { mutableLongStateOf(0L) }
    var wasDragging by remember { mutableStateOf(false) }

    LaunchedEffect(userDragging) {
        if (userDragging || wasDragging) {
            lastUserTouchMs = SystemClock.elapsedRealtime()
        }
        wasDragging = userDragging
    }

    LaunchedEffect(listState, activeLineIndex, isPlaying, enabled) {
        if (!enabled || !isPlaying || activeLineIndex < 0) return@LaunchedEffect
        if (userDragging) return@LaunchedEffect
        if (SystemClock.elapsedRealtime() - lastUserTouchMs < AUTO_FOLLOW_PAUSE_MS) return@LaunchedEffect

        val target = activeLineIndex + headerItemCount
        runCatching {
            // Step 1: make sure the target item is composed/visible
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == target }) {
                listState.animateScrollToItem(target)
            }
            // Step 2: glide so the active line sits at the viewport center
            val info = listState.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.index == target } ?: return@runCatching
            val viewportHeight = info.viewportEndOffset - info.viewportStartOffset
            val itemCenter = item.offset + item.size / 2f
            val delta = itemCenter - viewportHeight / 2f
            if (abs(delta) > 24f) {
                listState.animateScrollBy(delta)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsLibraryView(
    songs: List<SavedSong>,
    lyricsStore: LyricsStore,
    audioPlayer: AudioPlayer,
    onOpenSong: (SavedSong) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var showImportSheet by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }
    var draftArtist by remember { mutableStateOf("") }
    var draftRawLyrics by remember { mutableStateOf("") }

    // SAF .lrc / .txt file importer (zero storage permissions needed)
    val lrcFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }.getOrNull()
                }
                if (text.isNullOrBlank()) {
                    onShowMessage("无法读取该歌词文件，请确认是 UTF-8 文本或 .lrc 文件")
                } else {
                    val parsed = LyricsParser.parse(text)
                    val fallbackName = uri.lastPathSegment
                        ?.substringAfterLast('/')
                        ?.substringAfterLast(':')
                        ?.substringBeforeLast('.')
                        .orEmpty()
                    draftTitle = parsed.detectedTitle?.ifBlank { fallbackName } ?: fallbackName
                    draftArtist = parsed.detectedArtist.orEmpty()
                    draftRawLyrics = text
                    showImportSheet = true
                }
            }
        }
    }

    val nativeFling = rememberNativeAndroidFlingBehavior()
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val cardBorder = atmosphere.cardBorder(scheme)
    val cardSurface = atmosphere.cardSurface(scheme)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        flingBehavior = nativeFling,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero intro + Import Actions
        item(key = "lyrics_hero", contentType = "hero") {
            Card(
                shape = atmosphere.cardShape,
                border = cardBorder,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(KotobaIcons.MusicNote, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(
                            text = "导入歌词学日语",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "粘贴日文歌词或导入 .lrc 双语文件，离线自动标振假名、点词查声调释义、挖空跟练，还能关联本地歌曲同步跟唱并一键转入 FSRS 复习。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                                if (clipText.length >= 8 && LyricsParser.containsKana(clipText)) {
                                    val parsed = LyricsParser.parse(clipText)
                                    draftTitle = parsed.detectedTitle.orEmpty()
                                    draftArtist = parsed.detectedArtist.orEmpty()
                                    draftRawLyrics = clipText
                                } else {
                                    draftTitle = ""
                                    draftArtist = ""
                                    draftRawLyrics = ""
                                }
                                showImportSheet = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = LyricsPillShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(KotobaIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("粘贴歌词", maxLines = 1, softWrap = false)
                        }
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lrcFileLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                            },
                            modifier = Modifier.weight(1f),
                            shape = LyricsPillShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(KotobaIcons.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("导入文件", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        item(key = "songs_header", contentType = "header") {
            Text(
                text = "我的歌词本（${songs.size} 首）",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(songs, key = { it.id }, contentType = { "song_card" }) { song ->
            val lineCount = remember(song.rawLyrics) { LyricsParser.parse(song.rawLyrics).lines.size }
            Card(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenSong(song)
                },
                shape = atmosphere.cardShape,
                border = cardBorder,
                colors = CardDefaults.cardColors(
                    containerColor = cardSurface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = atmosphere.badgeShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                KotobaIcons.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildString {
                            if (song.artist.isNotBlank()) append("${song.artist} · ")
                            append("$lineCount 句歌词")
                            if (!song.audioUri.isNullOrBlank()) append(" · 已关联音频")
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            lyricsStore.deleteSong(song.id)
                            audioPlayer.deleteOfflinePack("song_${song.id}")
                            onShowMessage("已删除「${song.title}」并清理对应离线句读")
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            KotobaIcons.Trash,
                            contentDescription = "删除歌曲",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item(key = "lyrics_spacer") { Spacer(Modifier.height(14.dp)) }
    }

    // Paste / Import Lyrics Modal Sheet
    if (showImportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showImportSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("导入日文歌词", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "支持直接粘贴网易云/QQ音乐双语歌词、纯日文歌词或带 [00:12.30] 时间戳的 .lrc 内容。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    label = { Text("歌名（必填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = draftArtist,
                    onValueChange = { draftArtist = it },
                    label = { Text("歌手 / 出处（选填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = draftRawLyrics,
                    onValueChange = { draftRawLyrics = it },
                    label = { Text("粘贴歌词内容") },
                    placeholder = { Text("例：\n青い空の下を歩いて帰る\n在蓝天之下步行归家") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                Button(
                    enabled = draftRawLyrics.isNotBlank(),
                    onClick = {
                        val parsed = LyricsParser.parse(draftRawLyrics)
                        if (parsed.lines.isEmpty()) {
                            onShowMessage("未识别到有效歌词行，请检查粘贴内容")
                            return@Button
                        }
                        val saved = lyricsStore.addOrUpdateSong(
                            title = draftTitle.ifBlank { parsed.detectedTitle ?: "未命名日文歌" },
                            artist = draftArtist.ifBlank { parsed.detectedArtist ?: "" },
                            rawLyrics = draftRawLyrics
                        )
                        showImportSheet = false
                        onShowMessage("已导入「${saved.title}」（共 ${parsed.lines.size} 句）")
                        onOpenSong(saved)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = LyricsPillShape
                ) {
                    Text("解析并开始学习")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LyricsSongStudyView(
    song: SavedSong,
    repository: KotobaRepository,
    lyricsStore: LyricsStore,
    audioPlayer: AudioPlayer,
    fsrsMap: Map<String, FsrsCardEntity>,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onBatchBookmark: (List<String>) -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onInspectVocab: (VocabEntity) -> Unit,
    onStartSongVocabSession: (List<String>) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var studyMode by remember(song.id) { mutableStateOf(LyricsStudyMode.READ) }
    var showFurigana by remember { mutableStateOf(true) }
    var showTranslation by remember { mutableStateOf(true) }
    var isTranslating by remember(song.id) { mutableStateOf(false) }
    val revealedClozeKeys = remember(song.id) { mutableStateMapOf<String, Boolean>() }

    var analyzedSong by remember(song.id, song.rawLyrics) { mutableStateOf<AnalyzedSong?>(null) }
    var fullSongVocab by remember(song.id, song.rawLyrics) { mutableStateOf<List<VocabEntity>>(emptyList()) }

    val parsedLyrics = remember(song.rawLyrics) { LyricsParser.parse(song.rawLyrics) }
    val hasMissingTranslations = remember(parsedLyrics) {
        parsedLyrics.lines.any { it.translation.isBlank() && it.japanese.isNotBlank() }
    }

    // Off-main-thread 8,154-word offline analysis (~5-15ms!)
    LaunchedEffect(song.id, song.rawLyrics) {
        val analyzed = withContext(Dispatchers.Default) {
            val analyzer = repository.getLyricsAnalyzer()
            analyzer.analyze(parsedLyrics)
        }
        analyzedSong = analyzed
        val ids = analyzed.uniqueVocab.map { it.stableId }
        val map = repository.getVocabByIds(ids).associateBy { it.stableId }
        fullSongVocab = ids.mapNotNull { map[it] }
    }

    // Local synced audio controller (auto-pauses on app background, auto-releases on exit!)
    val audioController = remember { SongAudioController(context) }
    val playback by audioController.state.collectAsStateWithLifecycle()

    LaunchedEffect(song.audioUri) {
        audioController.load(song.audioUri)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                audioController.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioController.release()
        }
    }

    // SAF local audio file picker with persistable read permission
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            lyricsStore.updateAudioUri(song.id, uri.toString())
            onShowMessage("已关联本地音频，点击带时间轴的歌词即可同步跟唱")
        }
    }

    // Determine currently active lyric line from audio playback position
    val activeLineIndex = remember(parsedLyrics.lines, playback.positionMs, playback.isPlaying) {
        if (!playback.isReady) -1
        else {
            var active = -1
            for (line in parsedLyrics.lines) {
                val ts = line.timestampMs ?: continue
                if (ts <= playback.positionMs + 120L) active = line.index
                else break
            }
            active
        }
    }

    val readListState = rememberLazyListState()
    val clozeListState = rememberLazyListState()
    val activeListState = if (studyMode == LyricsStudyMode.CLOZE) clozeListState else readListState
    AutoFollowActiveLyric(
        listState = activeListState,
        activeLineIndex = activeLineIndex,
        isPlaying = playback.isPlaying,
        enabled = studyMode == LyricsStudyMode.READ || studyMode == LyricsStudyMode.CLOZE,
        headerItemCount = 1
    )

    val uniqueCount = analyzedSong?.uniqueVocab?.size ?: 0

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 3-Mode Switcher: 精读注音 | 挖空跟练 | 词单 (N)
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            LyricsStudyMode.entries.forEachIndexed { idx, mode ->
                val label = if (mode == LyricsStudyMode.VOCAB) "词单 ($uniqueCount)" else mode.label
                SegmentedButton(
                    selected = studyMode == mode,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        studyMode = mode
                    },
                    shape = SegmentedButtonDefaults.itemShape(idx, LyricsStudyMode.entries.size)
                ) {
                    Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Compact Synced Local Audio Bar (when in Read / Cloze mode)
        if (studyMode != LyricsStudyMode.VOCAB) {
            SongAudioMiniBar(
                hasAudioUri = !song.audioUri.isNullOrBlank(),
                playback = playback,
                onPickAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                onClearAudio = {
                    audioController.pause()
                    lyricsStore.updateAudioUri(song.id, null)
                },
                onTogglePlayPause = { audioController.togglePlayPause() },
                onSeekTo = { audioController.seekTo(it) },
                onToggleSpeed = { audioController.toggleSpeed() },
                onClearLoop = { audioController.clearLoop() },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        val currentAnalyzed = analyzedSong
        if (currentAnalyzed == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "正在离线分析 8,154 词词库与活用形…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        // Full-song offline reading pack status & 1-tap cache bar
        val audioStorageStats by audioPlayer.storageStats.collectAsStateWithLifecycle()
        val activeDownload by audioPlayer.downloadProgress.collectAsStateWithLifecycle()
        val songPackKey = remember(song.id) { "song_${song.id}" }
        val songAudioTexts = remember(parsedLyrics, fullSongVocab) {
            buildList {
                parsedLyrics.lines.forEach { line ->
                    val ja = line.japanese.trim()
                    if (ja.isNotEmpty()) add(ja)
                }
                fullSongVocab.forEach { v ->
                    val r = v.reading.trim()
                    if (r.isNotEmpty()) add(r)
                }
            }.distinct()
        }
        val cachedSongClips = remember(songAudioTexts, audioStorageStats) {
            audioPlayer.countAvailableOffline(songAudioTexts)
        }
        val isSongFullyOffline = songAudioTexts.isNotEmpty() && cachedSongClips >= songAudioTexts.size
        val isDownloadingThisSong = activeDownload?.packKey == songPackKey

        val studyAtmosphere = LocalKotobaAtmosphere.current
        val studyScheme = MaterialTheme.colorScheme
        val studyCardBorder = studyAtmosphere.cardBorder(studyScheme)
        val studyCardSurface = studyAtmosphere.cardSurface(studyScheme)

        if (songAudioTexts.isNotEmpty() && studyMode != LyricsStudyMode.VOCAB) {
            Surface(
                shape = studyAtmosphere.cardShape,
                border = studyCardBorder,
                color = if (isSongFullyOffline) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    studyCardSurface
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                KotobaIcons.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when {
                                    isDownloadingThisSong ->
                                        "正在离线全曲句读（${activeDownload?.completed ?: 0}/${activeDownload?.total ?: songAudioTexts.size}）"
                                    isSongFullyOffline ->
                                        "全曲句读与词汇已离线（${songAudioTexts.size} 条 · 断网可听）"
                                    else ->
                                        "离线句读 $cachedSongClips/${songAudioTexts.size} 条 · 缓存后断网可听"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSongFullyOffline) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isDownloadingThisSong) {
                            OutlinedButton(
                                onClick = { audioPlayer.cancelOfflineDownload() },
                                shape = LyricsPillShape,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("暂停", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        } else if (!isSongFullyOffline) {
                            FilledTonalButton(
                                enabled = activeDownload == null,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    audioPlayer.downloadOfflinePack(
                                        packKey = songPackKey,
                                        label = song.title,
                                        texts = songAudioTexts
                                    ) { downloaded, failed ->
                                        onShowMessage(
                                            if (failed == 0) "「${song.title}」全曲句读与词汇已离线就绪（$downloaded 条）"
                                            else "已离线 $downloaded 条，失败 $failed 条（可再次点缓存补齐）"
                                        )
                                    }
                                },
                                shape = LyricsPillShape,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(
                                    text = if (cachedSongClips > 0) "补齐离线" else "离线全曲",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    if (isDownloadingThisSong && activeDownload != null) {
                        LinearProgressIndicator(
                            progress = { activeDownload!!.fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(LyricsPillShape),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        val nativeFling = rememberNativeAndroidFlingBehavior()
        when (studyMode) {
            LyricsStudyMode.READ -> {
                LazyColumn(
                    state = readListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    flingBehavior = nativeFling,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "read_toggles", contentType = "toggles") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = showFurigana,
                                onClick = { showFurigana = !showFurigana },
                                label = { Text("振假名", maxLines = 1, softWrap = false) }
                            )
                            FilterChip(
                                selected = showTranslation,
                                onClick = { showTranslation = !showTranslation },
                                label = { Text("中文译文", maxLines = 1, softWrap = false) }
                            )
                            Spacer(Modifier.weight(1f))
                            if (hasMissingTranslations) {
                                FilledTonalButton(
                                    enabled = !isTranslating,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isTranslating = true
                                        scope.launch {
                                            val translated = LyricsTranslator.translateSongLines(parsedLyrics.lines)
                                            isTranslating = false
                                            if (translated != null) {
                                                val merged = LyricsTranslator.serializeBilingualLyrics(translated)
                                                lyricsStore.updateRawLyrics(song.id, merged)
                                                showTranslation = true
                                                onShowMessage("全曲中文译文已自动补全并保存到本地！")
                                            } else {
                                                onShowMessage("在线翻译暂时不可用，请检查网络或直接粘贴双语歌词")
                                            }
                                        }
                                    },
                                    shape = LyricsPillShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(
                                        text = if (isTranslating) "翻译中…" else "一键翻译",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            } else {
                                Text(
                                    text = "点高亮词查释义",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(
                        items = currentAnalyzed.lines,
                        key = { it.line.index },
                        contentType = { "lyric_read_line" }
                    ) { analyzedLine ->
                        val lineIdx = analyzedLine.line.index
                        val isActive = lineIdx == activeLineIndex
                        val isLooped = playback.loopLineIndex == lineIdx
                        val nextTs = currentAnalyzed.lines.getOrNull(lineIdx + 1)?.line?.timestampMs
                            ?: playback.durationMs.takeIf { it > 0L }
                            ?: ((analyzedLine.line.timestampMs ?: 0L) + 6000L)

                        LyricReadCard(
                            analyzedLine = analyzedLine,
                            showFurigana = showFurigana,
                            showTranslation = showTranslation,
                            isActive = isActive,
                            isLooped = isLooped,
                            hasSyncedAudio = playback.isReady && analyzedLine.line.timestampMs != null,
                            onSeekLine = {
                                analyzedLine.line.timestampMs?.let { ts ->
                                    audioController.seekTo(ts, autoPlay = true)
                                }
                            },
                            onToggleLoop = {
                                analyzedLine.line.timestampMs?.let { ts ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    audioController.toggleLineLoop(lineIdx, ts, nextTs)
                                }
                            },
                            onSpeakLine = { onSpeak(analyzedLine.line.japanese, false) },
                            onClickWord = { vocabId ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    repository.getVocabById(vocabId)?.let { full ->
                                        onSpeak(full.reading, false)
                                        onInspectVocab(full)
                                    }
                                }
                            }
                        )
                    }

                    item(key = "read_bottom_spacer") { Spacer(Modifier.height(14.dp)) }
                }
            }

            LyricsStudyMode.CLOZE -> {
                val totalClozeTargets = remember(currentAnalyzed) {
                    currentAnalyzed.lines.sumOf { line ->
                        line.tokens.count { it is LyricToken.Matched }
                    }
                }
                val revealedCount = revealedClozeKeys.values.count { it }

                LazyColumn(
                    state = clozeListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    flingBehavior = nativeFling,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "cloze_controls", contentType = "toggles") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "已揭晓 $revealedCount / $totalClozeTargets 处关键词",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { revealedClozeKeys.clear() },
                                    shape = LyricsPillShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("全部隐藏", style = MaterialTheme.typography.labelMedium)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        currentAnalyzed.lines.forEach { al ->
                                            al.tokens.forEachIndexed { ti, tok ->
                                                if (tok is LyricToken.Matched) {
                                                    revealedClozeKeys["${al.line.index}_$ti"] = true
                                                }
                                            }
                                        }
                                    },
                                    shape = LyricsPillShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("全部揭晓", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    items(
                        items = currentAnalyzed.lines,
                        key = { it.line.index },
                        contentType = { "lyric_cloze_line" }
                    ) { analyzedLine ->
                        Card(
                            shape = studyAtmosphere.cardShape,
                            border = studyCardBorder,
                            colors = CardDefaults.cardColors(
                                containerColor = studyCardSurface
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    FlowRow(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        analyzedLine.tokens.forEachIndexed { tokIdx, token ->
                                            when (token) {
                                                is LyricToken.Plain -> {
                                                    Text(
                                                        text = token.surface,
                                                        fontSize = 18.sp,
                                                        modifier = Modifier.padding(top = 6.dp)
                                                    )
                                                }
                                                is LyricToken.Matched -> {
                                                    val key = "${analyzedLine.line.index}_$tokIdx"
                                                    val isRevealed = revealedClozeKeys[key] == true
                                                    Surface(
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            revealedClozeKeys[key] = !isRevealed
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (isRevealed) {
                                                            MaterialTheme.colorScheme.primaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.secondaryContainer
                                                        }
                                                    ) {
                                                        if (isRevealed) {
                                                            Column(
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                                horizontalAlignment = Alignment.CenterHorizontally
                                                            ) {
                                                                if (token.furigana != null) {
                                                                    Text(
                                                                        text = token.furigana,
                                                                        fontSize = 10.sp,
                                                                        lineHeight = 11.sp,
                                                                        color = MaterialTheme.colorScheme.primary
                                                                    )
                                                                }
                                                                Text(
                                                                    text = token.surface,
                                                                    fontSize = 17.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                                )
                                                            }
                                                        } else {
                                                            Text(
                                                                text = "N${token.vocab.jlptLevel} · ${token.vocab.displayMeaning.take(6)}",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { onSpeak(analyzedLine.line.japanese, false) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            KotobaIcons.VolumeUp,
                                            contentDescription = "朗读本句",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                if (analyzedLine.line.translation.isNotBlank()) {
                                    Text(
                                        text = analyzedLine.line.translation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item(key = "cloze_spacer") { Spacer(Modifier.height(14.dp)) }
                }
            }

            LyricsStudyMode.VOCAB -> {
                val masteredInSong = remember(fullSongVocab, fsrsMap) {
                    fullSongVocab.count { (fsrsMap[it.stableId]?.stability ?: 0.0) >= 3.0 }
                }
                val unmasteredIds = remember(fullSongVocab, fsrsMap) {
                    fullSongVocab.filter { (fsrsMap[it.stableId]?.stability ?: 0.0) < 3.0 }.map { it.stableId }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    flingBehavior = nativeFling,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "song_vocab_summary", contentType = "summary") {
                        Card(
                            shape = studyAtmosphere.cardShape,
                            border = studyCardBorder,
                            colors = CardDefaults.cardColors(
                                containerColor = studyCardSurface
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "本歌命中 ${fullSongVocab.size} 个 JLPT 核心词",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "已掌握 $masteredInSong/${fullSongVocab.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = {
                                        if (fullSongVocab.isNotEmpty()) masteredInSong.toFloat() / fullSongVocab.size else 0f
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(LyricsPillShape),
                                    strokeCap = StrokeCap.Round
                                )
                                if (fullSongVocab.isNotEmpty()) {
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStartSongVocabSession(fullSongVocab.map { it.stableId })
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = LyricsPillShape
                                    ) {
                                        Text("用本歌词单开启 FSRS 主动回忆复习")
                                    }
                                    if (unmasteredIds.isNotEmpty()) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onBatchBookmark(unmasteredIds)
                                                onShowMessage("已将本歌 ${unmasteredIds.size} 个未掌握词汇加入生词本")
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp),
                                            shape = LyricsPillShape
                                        ) {
                                            Icon(KotobaIcons.StarFilled, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("未掌握的 ${unmasteredIds.size} 词一键加入生词本")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(
                        items = fullSongVocab,
                        key = { it.stableId },
                        contentType = { "song_vocab_item" }
                    ) { vocab ->
                        VocabListCard(
                            vocab = vocab,
                            mastered = (fsrsMap[vocab.stableId]?.stability ?: 0.0) >= 3.0,
                            starred = vocab.stableId in bookmarkedIds,
                            onToggleStar = { onToggleBookmark(vocab.stableId) },
                            onClick = {
                                onSpeak(vocab.reading, false)
                                onInspectVocab(vocab)
                            }
                        )
                    }
                    item(key = "song_vocab_spacer") { Spacer(Modifier.height(14.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SongAudioMiniBar(
    hasAudioUri: Boolean,
    playback: SongPlaybackState,
    onPickAudio: () -> Unit,
    onClearAudio: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleSpeed: () -> Unit,
    onClearLoop: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!hasAudioUri) {
        Surface(
            onClick = onPickAudio,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        KotobaIcons.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "关联本地音频（MP3/FLAC）同步跟唱与单句复读",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "选择",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        return
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onTogglePlayPause,
                    enabled = playback.isReady,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) KotobaIcons.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "暂停" else "播放",
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    if (playback.error != null) {
                        Text(
                            text = playback.error,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1
                        )
                    } else {
                        val total = playback.durationMs.coerceAtLeast(1L)
                        Slider(
                            value = playback.positionMs.toFloat().coerceIn(0f, total.toFloat()),
                            onValueChange = { onSeekTo(it.toLong()) },
                            valueRange = 0f..total.toFloat(),
                            modifier = Modifier.height(26.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatAudioTime(playback.positionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatAudioTime(playback.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    onClick = onToggleSpeed,
                    shape = LyricsPillShape,
                    color = if (playback.speed < 0.9f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    Text(
                        text = if (playback.speed < 0.9f) "0.75x" else "1.0x",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (playback.speed < 0.9f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                IconButton(onClick = onClearAudio, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "移除音频",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (playback.loopLineIndex != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "单句复读中：第 ${playback.loopLineIndex + 1} 句",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "取消循环",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(onClick = onClearLoop)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LyricReadCard(
    analyzedLine: AnalyzedLyricLine,
    showFurigana: Boolean,
    showTranslation: Boolean,
    isActive: Boolean,
    isLooped: Boolean,
    hasSyncedAudio: Boolean,
    onSeekLine: () -> Unit,
    onToggleLoop: () -> Unit,
    onSpeakLine: () -> Unit,
    onClickWord: (String) -> Unit
) {
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val bgColor = when {
        isLooped -> scheme.tertiaryContainer.copy(alpha = 0.65f)
        isActive -> scheme.primaryContainer.copy(alpha = 0.55f)
        else -> atmosphere.cardSurface(scheme)
    }

    Card(
        shape = atmosphere.cardShape,
        border = atmosphere.cardBorder(scheme),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    analyzedLine.tokens.forEach { token ->
                        when (token) {
                            is LyricToken.Plain -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (showFurigana) {
                                        // Reserve ruby height so baseline stays cleanly aligned with annotated kanji
                                        Text(text = " ", fontSize = 10.sp, lineHeight = 11.sp)
                                    }
                                    Text(
                                        text = token.surface,
                                        fontSize = 18.sp,
                                        lineHeight = 24.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            is LyricToken.Matched -> {
                                val hasRuby = showFurigana && token.furigana != null
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (showFurigana && !hasRuby) {
                                        // Keep baseline aligned WITHOUT stretching the highlight pill vertically
                                        Text(text = " ", fontSize = 10.sp, lineHeight = 11.sp)
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                            .clickable { onClickWord(token.vocab.stableId) }
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        if (hasRuby) {
                                            Text(
                                                text = token.furigana!!,
                                                fontSize = 10.sp,
                                                lineHeight = 11.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = token.surface,
                                            fontSize = 18.sp,
                                            lineHeight = 24.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasSyncedAudio) {
                            IconButton(
                                onClick = onToggleLoop,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    KotobaIcons.RepeatOne,
                                    contentDescription = "单句复读",
                                    modifier = Modifier.size(17.dp),
                                    tint = if (isLooped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onSpeakLine,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                KotobaIcons.VolumeUp,
                                contentDescription = "朗读本句",
                                modifier = Modifier.size(17.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    analyzedLine.line.timestampMs?.let { ts ->
                        Text(
                            text = formatAudioTime(ts),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                            modifier = Modifier
                                .clip(LyricsPillShape)
                                .clickable(enabled = hasSyncedAudio, onClick = onSeekLine)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            if (showTranslation && analyzedLine.line.translation.isNotBlank()) {
                Text(
                    text = analyzedLine.line.translation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatAudioTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
