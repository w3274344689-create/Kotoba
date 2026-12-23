package com.kotoba.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.repository.KotobaRepository
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.PitchAccentText
import com.kotoba.app.ui.theme.KotobaAtmosphericBackdrop
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import kotlinx.coroutines.delay

enum class RadioSource(val label: String, val jlptLevel: Int? = null) {
    TODAY_FOCUS("今日新词+错题"),
    RECENT("最近学过"),
    WEAK("高频错题"),
    BOOKMARKS("生词本"),
    N5("N5 核心", 5),
    N4("N4 词汇", 4),
    N3("N3 词汇", 3),
    N2("N2 词汇", 2),
    N1("N1 词汇", 1)
}

private enum class RadioPhase(val label: String) {
    WORD_AUDIO("慢速听音"),
    THINK_PAUSE("停顿 2 秒 · 小声跟读一遍"),
    REVEAL_AND_EXAMPLE("释义 · 常速复听")
}

private val SleepTimerMinutes = listOf(0, 10, 20, 30)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioRadioScreen(
    repository: KotobaRepository,
    bookmarkedIds: Set<String>,
    initialCustomTitle: String? = null,
    initialCustomWords: List<VocabEntity>? = null,
    initialSource: RadioSource = RadioSource.RECENT,
    onToggleBookmark: (String) -> Unit,
    onSpeak: (text: String, slow: Boolean) -> Unit,
    onStopAudio: () -> Unit,
    onCompletedSession: () -> Unit,
    onClose: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hostView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme

    var useCustomList by remember(initialCustomWords) { mutableStateOf(!initialCustomWords.isNullOrEmpty()) }
    var selectedSource by remember(initialSource) { mutableStateOf(initialSource) }
    var playlist by remember(initialCustomWords) { mutableStateOf(initialCustomWords.orEmpty()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var phase by remember { mutableStateOf(RadioPhase.WORD_AUDIO) }

    var slowSpeed by remember { mutableStateOf(false) }
    var repeatWordCount by remember { mutableIntStateOf(2) }
    var readExample by remember { mutableStateOf(true) }
    var blindListen by remember { mutableStateOf(false) }
    var sleepMinutes by remember { mutableIntStateOf(0) }
    var sleepRemainingSec by remember { mutableLongStateOf(0L) }
    var listPlayedCount by remember { mutableIntStateOf(0) }

    // Load playlist whenever user switches source
    LaunchedEffect(selectedSource, useCustomList) {
        if (useCustomList && !initialCustomWords.isNullOrEmpty()) {
            playlist = initialCustomWords
            currentIndex = 0
            return@LaunchedEffect
        }
        val loaded = when (selectedSource) {
            RadioSource.TODAY_FOCUS -> repository.getTodayFocusRadioVocab(10)
            RadioSource.RECENT -> repository.getRecentStudiedVocab(40)
            RadioSource.WEAK -> repository.getWeakVocab().ifEmpty { repository.getRecentStudiedVocab(25) }
            RadioSource.BOOKMARKS -> repository.getBookmarkedVocab(bookmarkedIds)
            else -> {
                val lvl = selectedSource.jlptLevel ?: 5
                repository.getVocabForJlptLevel(lvl).shuffled().take(50)
            }
        }
        playlist = loaded
        currentIndex = 0
        phase = RadioPhase.WORD_AUDIO
    }

    // Keep screen gently awake only while actively playing in foreground (zero background Service!)
    DisposableEffect(isPlaying, hostView) {
        hostView.keepScreenOn = isPlaying
        onDispose {
            hostView.keepScreenOn = false
            onStopAudio()
        }
    }

    // Hard lifecycle gate: immediately pause playback loop & release screen-on when app backgrounds
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                isPlaying = false
                hostView.keepScreenOn = false
                onStopAudio()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Sleep timer countdown
    LaunchedEffect(sleepMinutes, isPlaying) {
        if (sleepMinutes <= 0) {
            sleepRemainingSec = 0L
            return@LaunchedEffect
        }
        if (sleepRemainingSec <= 0L) {
            sleepRemainingSec = sleepMinutes * 60L
        }
        while (isPlaying && sleepRemainingSec > 0L) {
            delay(1000L)
            sleepRemainingSec = (sleepRemainingSec - 1L).coerceAtLeast(0L)
        }
        if (sleepMinutes > 0 && sleepRemainingSec == 0L && isPlaying) {
            isPlaying = false
            onStopAudio()
        }
    }

    val currentWord = playlist.getOrNull(currentIndex)

    // Main hands-free immersion playback loop: Slow -> 2s Shadowing Pause -> Normal & Example!
    LaunchedEffect(isPlaying, currentIndex, playlist, slowSpeed, repeatWordCount, readExample) {
        if (!isPlaying || playlist.isEmpty()) return@LaunchedEffect
        val vocab = playlist.getOrNull(currentIndex) ?: return@LaunchedEffect

        phase = RadioPhase.WORD_AUDIO
        val firstSlow = slowSpeed || selectedSource == RadioSource.TODAY_FOCUS
        val wordDelayMs = ((vocab.reading.length * 180L) + 1250L).let { if (firstSlow) (it * 1.35).toLong() else it }
        onSpeak(vocab.reading, firstSlow)
        delay(wordDelayMs)

        // 2-second shadowing breath pause so learner's mouth + ears actively rehearse it!
        phase = RadioPhase.THINK_PAUSE
        delay(2000L)

        phase = RadioPhase.REVEAL_AND_EXAMPLE
        if (repeatWordCount > 1) {
            repeat(repeatWordCount - 1) {
                onSpeak(vocab.reading, slowSpeed)
                delay(((vocab.reading.length * 170L) + 1150L).let { if (slowSpeed) (it * 1.3).toLong() else it })
            }
        }
        if (readExample && vocab.exampleJa.isNotBlank() && vocab.exampleJa != vocab.reading) {
            onSpeak(vocab.exampleJa, slowSpeed)
            val exDelayMs = ((vocab.exampleJa.length * 165L) + 1850L)
                .coerceIn(2400L, 6200L)
                .let { if (slowSpeed) (it * 1.3).toLong() else it }
            delay(exDelayMs)
        } else {
            delay(1500L)
        }

        listPlayedCount += 1
        if (listPlayedCount == 5) {
            onCompletedSession()
        }
        currentIndex = (currentIndex + 1) % playlist.size
    }

    BackHandler {
        isPlaying = false
        onStopAudio()
        onClose()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = scheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            KotobaAtmosphericBackdrop()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                isPlaying = false
                                onStopAudio()
                                onClose()
                            }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭磨耳朵")
                        }
                        Column {
                            Text(
                                text = "随身磨耳朵",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (useCustomList && !initialCustomTitle.isNullOrBlank()) {
                                    "当前词单：$initialCustomTitle"
                                } else {
                                    "前台连播 · 离线优先 · 零后台耗电"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (sleepRemainingSec > 0L) {
                        val mm = sleepRemainingSec / 60
                        val ss = sleepRemainingSec % 60
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = scheme.tertiaryContainer,
                            contentColor = scheme.onTertiaryContainer
                        ) {
                            Text(
                                text = String.format("%02d:%02d", mm, ss),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Source selector strip
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    if (!initialCustomWords.isNullOrEmpty()) {
                        item(key = "custom_source") {
                            FilterChip(
                                selected = useCustomList,
                                onClick = {
                                    useCustomList = true
                                    currentIndex = 0
                                },
                                label = {
                                    Text(
                                        initialCustomTitle?.take(8) ?: "当前词单",
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                    }
                    items(RadioSource.entries, key = { it.name }) { src ->
                        FilterChip(
                            selected = !useCustomList && selectedSource == src,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                useCustomList = false
                                selectedSource = src
                            },
                            label = { Text(src.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                // Progress bar
                if (playlist.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (currentIndex + 1).toFloat() / playlist.size.coerceAtLeast(1) },
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50)),
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${currentIndex + 1} / ${playlist.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                // Main Card Stage
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState, flingBehavior = rememberNativeAndroidFlingBehavior()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (currentWord == null) {
                        Card(
                            shape = atmosphere.heroShape,
                            border = atmosphere.cardBorder(scheme),
                            colors = CardDefaults.cardColors(containerColor = atmosphere.cardSurface(scheme)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    KotobaIcons.Headphones,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "当前词源暂无词条",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "可切换到「N5 核心」或「最近学过」开始磨耳朵听词。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        val isStarred = currentWord.stableId in bookmarkedIds
                        val showMeaningNow = !blindListen || phase == RadioPhase.REVEAL_AND_EXAMPLE

                        AnimatedContent(
                            targetState = currentWord,
                            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                            label = "radioWordCard"
                        ) { vocab ->
                            Card(
                                shape = atmosphere.heroShape,
                                border = atmosphere.cardBorder(scheme),
                                colors = CardDefaults.cardColors(containerColor = atmosphere.cardSurface(scheme)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 22.dp, vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Top metadata + Star button
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = scheme.secondaryContainer,
                                            contentColor = scheme.onSecondaryContainer
                                        ) {
                                            Text(
                                                text = "JLPT N${vocab.jlptLevel} · ${vocab.posLabel}",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleBookmark(vocab.stableId)
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                if (isStarred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                                                contentDescription = "收藏",
                                                tint = if (isStarred) scheme.primary else scheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    // Breathing listening emblem
                                    ListeningRippleBadge(
                                        isPlaying = isPlaying,
                                        phaseLabel = phase.label
                                    )

                                    // Main Japanese Headword + Pitch Accent
                                    Text(
                                        text = vocab.kanji.ifBlank { vocab.reading },
                                        fontFamily = atmosphere.titleFontFamily,
                                        fontSize = 40.sp,
                                        lineHeight = 46.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        color = scheme.onSurface
                                    )

                                    PitchAccentText(
                                        reading = vocab.reading,
                                        pitchAccent = vocab.pitchAccent,
                                        style = MaterialTheme.typography.titleMedium,
                                        textColor = scheme.primary
                                    )

                                    // Meaning & Example (respects Blind Listen mode)
                                    AnimatedVisibility(
                                        visible = showMeaningNow,
                                        enter = fadeIn(tween(240)),
                                        exit = fadeOut(tween(150))
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = scheme.primaryContainer.copy(alpha = 0.55f),
                                                contentColor = scheme.onPrimaryContainer,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = vocab.displayMeaning,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                                )
                                            }
                                            if (vocab.exampleJa.isNotBlank()) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(scheme.surfaceContainerHigh.copy(alpha = 0.65f))
                                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = vocab.exampleJa,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = scheme.onSurface
                                                    )
                                                    if (vocab.exampleZh.isNotBlank()) {
                                                        Text(
                                                            text = vocab.exampleZh,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = scheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (!showMeaningNow) {
                                        Text(
                                            text = "盲听默想中… 即将揭晓释义",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Controls Deck
                Card(
                    shape = atmosphere.cardShape,
                    border = atmosphere.cardBorder(scheme),
                    colors = CardDefaults.cardColors(containerColor = atmosphere.cardSurface(scheme)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Transport Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    if (playlist.isNotEmpty()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStopAudio()
                                        currentIndex = if (currentIndex == 0) playlist.lastIndex else currentIndex - 1
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(KotobaIcons.SkipPrevious, contentDescription = "上一词")
                            }

                            FilledIconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isPlaying = !isPlaying
                                    if (!isPlaying) onStopAudio()
                                },
                                modifier = Modifier.size(64.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = scheme.primary,
                                    contentColor = scheme.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) KotobaIcons.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "暂停" else "开始播放",
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    if (playlist.isNotEmpty()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStopAudio()
                                        currentIndex = (currentIndex + 1) % playlist.size
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(KotobaIcons.SkipNext, contentDescription = "下一词")
                            }
                        }

                        // Compact Toggle Pills
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RadioOptionPill(
                                label = if (slowSpeed) "慢速 0.7x" else "常速 1.0x",
                                highlighted = slowSpeed,
                                onClick = { slowSpeed = !slowSpeed }
                            )
                            RadioOptionPill(
                                label = "单词读 ${repeatWordCount} 遍",
                                highlighted = repeatWordCount > 1,
                                onClick = { repeatWordCount = (repeatWordCount % 3) + 1 }
                            )
                            RadioOptionPill(
                                label = if (readExample) "读例句：开" else "读例句：关",
                                highlighted = readExample,
                                onClick = { readExample = !readExample }
                            )
                            RadioOptionPill(
                                label = if (blindListen) "盲听遮义：开" else "盲听遮义：关",
                                highlighted = blindListen,
                                onClick = { blindListen = !blindListen }
                            )
                            RadioOptionPill(
                                label = if (sleepMinutes == 0) "定时：不限" else "定时：${sleepMinutes}分",
                                highlighted = sleepMinutes > 0,
                                onClick = {
                                    val nextIdx = (SleepTimerMinutes.indexOf(sleepMinutes) + 1) % SleepTimerMinutes.size
                                    sleepMinutes = SleepTimerMinutes[nextIdx]
                                    sleepRemainingSec = sleepMinutes * 60L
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
private fun ListeningRippleBadge(
    isPlaying: Boolean,
    phaseLabel: String
) {
    val scheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "radioPulse")
    val scale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isPlaying) 1.08f else 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = scheme.tertiaryContainer.copy(alpha = 0.85f),
        contentColor = scheme.onTertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                KotobaIcons.Headphones,
                contentDescription = null,
                modifier = Modifier
                    .size(15.dp)
                    .graphicsLayer {
                        if (isPlaying) {
                            scaleX = scale
                            scaleY = scale
                        }
                    }
            )
            Text(
                text = if (isPlaying) phaseLabel else "已暂停",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun RadioOptionPill(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (highlighted) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (highlighted) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        border = if (highlighted) BorderStroke(1.dp, scheme.primary.copy(alpha = 0.35f)) else null
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            maxLines = 1,
            softWrap = false
        )
    }
}
