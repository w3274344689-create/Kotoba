package com.kotoba.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.repository.ReviewRecordReceipt
import com.kotoba.app.domain.fsrs.FsrsScheduler
import com.kotoba.app.domain.fsrs.ReviewRating
import com.kotoba.app.domain.recall.ActiveRecallEngine
import com.kotoba.app.domain.recall.RecallItem
import com.kotoba.app.domain.recall.RecallMode
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.PitchAccentText
import com.kotoba.app.ui.theme.KotobaAtmosphericBackdrop
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch

private data class UndoSessionStep(
    val previousIndex: Int,
    val cardId: String,
    val receiptDeferred: CompletableDeferred<ReviewRecordReceipt>,
    val appendedRequeue: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionScreen(
    items: List<RecallItem>,
    targetRetention: Double,
    autoSpeak: Boolean,
    slowSpeechDefault: Boolean,
    bookmarkedIds: Set<String>,
    fsrsScheduler: FsrsScheduler,
    recallEngine: ActiveRecallEngine,
    onToggleBookmark: (String) -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onRateItem: suspend (RecallItem, ReviewRating) -> ReviewRecordReceipt,
    onUndoReview: suspend (ReviewRecordReceipt) -> Unit,
    onStartAnotherRound: (() -> Unit)? = null,
    onOpenShare: () -> Unit,
    onClose: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sessionQueue = remember(items) { mutableStateListOf<RecallItem>().apply { addAll(items) } }
    val requeueCounts = remember(items) { mutableStateMapOf<String, Int>() }
    val undoStack = remember(items) { mutableStateListOf<UndoSessionStep>() }
    var currentIndex by remember(items) { mutableIntStateOf(0) }
    var isRevealed by remember(items, currentIndex) { mutableStateOf(false) }
    var typedInput by remember(items, currentIndex) { mutableStateOf("") }
    var selectedChoice by remember(items, currentIndex) { mutableStateOf<String?>(null) }
    var typedCorrect by remember(items, currentIndex) { mutableStateOf<Boolean?>(null) }
    var requeuedBanner by remember(items) { mutableStateOf<String?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val totalCount = sessionQueue.size
    val isMidSession = currentIndex in 1 until totalCount

    BackHandler(enabled = isMidSession) {
        showExitConfirm = true
    }
    val targetProgress = if (totalCount > 0) {
        (currentIndex.toFloat() / totalCount).coerceIn(0f, 1f)
    } else 1f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "sessionProgress"
    )
    val activeItem = sessionQueue.getOrNull(currentIndex)
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val cardBorder = atmosphere.cardBorder(scheme)
    val cardSurface = atmosphere.cardSurface(scheme)
    val cardElevation = CardDefaults.cardElevation(defaultElevation = atmosphere.cardElevation)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        KotobaAtmosphericBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Sleek Top Progress Bar + Bookmark Star
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        if (isMidSession) showExitConfirm = true else onClose()
                    }
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "退出复习")
                }
                if (undoStack.isNotEmpty() && currentIndex > 0) {
                    IconButton(
                        onClick = {
                            val step = undoStack.removeAt(undoStack.lastIndex)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (step.appendedRequeue && sessionQueue.size > items.size) {
                                sessionQueue.removeAt(sessionQueue.lastIndex)
                                val prevCount = (requeueCounts[step.cardId] ?: 1) - 1
                                if (prevCount <= 0) requeueCounts.remove(step.cardId) else requeueCounts[step.cardId] = prevCount
                            }
                            scope.launch {
                                runCatching { onUndoReview(step.receiptDeferred.await()) }
                            }
                            requeuedBanner = "已撤回上一题评分，可重新作答"
                            currentIndex = step.previousIndex
                        }
                    ) {
                        Icon(
                            KotobaIcons.Undo,
                            contentDescription = "撤回上一题",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = if (currentIndex < totalCount) "${currentIndex + 1}/$totalCount" else "完成",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (activeItem != null && activeItem.cardType == "VOCAB") {
                    val isStarred = activeItem.cardId in bookmarkedIds
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleBookmark(activeItem.cardId)
                        }
                    ) {
                        Icon(
                            imageVector = if (isStarred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                            contentDescription = if (isStarred) "移出生词本" else "加入生词本",
                            tint = if (isStarred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(visible = requeuedBanner != null) {
                requeuedBanner?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Smooth M3 Emphasized Shared-Axis + Spring Depth Card Transition
            AnimatedContent(
                targetState = currentIndex,
                transitionSpec = {
                    val enter = slideInHorizontally(
                        animationSpec = tween(240, easing = KotobaMotion.EmphasizedDecelerate),
                        initialOffsetX = { (it * 0.16f).toInt() }
                    ) + fadeIn(tween(180, easing = KotobaMotion.StandardEasing))
                    val exit = slideOutHorizontally(
                        animationSpec = tween(170, easing = KotobaMotion.EmphasizedAccelerate),
                        targetOffsetX = { (-it * 0.12f).toInt() }
                    ) + fadeOut(tween(120, easing = KotobaMotion.EmphasizedAccelerate))
                    enter togetherWith exit
                },
                modifier = Modifier.weight(1f),
                label = "sessionCardTransition"
            ) { idx ->
                if (sessionQueue.isEmpty() || idx >= sessionQueue.size) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        Text("本次主动回忆完成！", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(8.dp))
                        val requeuedTotal = requeueCounts.values.sum()
                        Text(
                            text = if (requeuedTotal > 0) {
                                "已完成 ${sessionQueue.size} 次提取（含 $requeuedTotal 次错词回炉巩固），FSRS-5 已自动重算稳定性与下次复习时间。"
                            } else {
                                "已完成 ${sessionQueue.size} 张卡片提取，FSRS-5 已自动重算稳定性与下次复习时间。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(28.dp))
                        if (onStartAnotherRound != null) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onStartAnotherRound()
                                },
                                shape = atmosphere.ctaShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text("再来一轮", fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenShare()
                            },
                            shape = atmosphere.ctaShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(KotobaIcons.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("生成今日学习海报分享")
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onClose,
                            shape = atmosphere.ctaShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("返回主页")
                        }
                    }
                } else {
                    val item = sessionQueue[idx]
                    val isRequeued = idx >= items.size
                    LaunchedEffect(idx) {
                        if (autoSpeak && (item.mode == RecallMode.L1_KANA_CHOICE || item.mode == RecallMode.L1_WORD_RECOGNITION)) {
                            onSpeak(item.speakText, slowSpeechDefault)
                        }
                    }

                    val nativeFling = rememberNativeAndroidFlingBehavior()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState(), flingBehavior = nativeFling)
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                ) {
                                    Text(
                                        text = item.mode.badge,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        maxLines = 1
                                    )
                                }
                                if (isRequeued) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ) {
                                        Text(
                                            text = "错词回炉",
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            val metaTag = listOf(item.contextLabel, item.posLabel)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            if (metaTag.isNotBlank()) {
                                Text(
                                    text = metaTag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        Card(
                            shape = atmosphere.heroShape,
                            border = cardBorder,
                            elevation = cardElevation,
                            colors = CardDefaults.cardColors(
                                containerColor = cardSurface
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = item.promptTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (isRevealed && item.mode == RecallMode.L2_CONTEXT_CLOZE && item.fullSentence.isNotBlank()) {
                                        item.fullSentence
                                    } else {
                                        item.mainDisplay
                                    },
                                    fontSize = if (item.mode == RecallMode.L2_CONTEXT_CLOZE) 21.sp else 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 32.sp
                                )
                                if (item.promptSubtitle.isNotBlank()) {
                                    Text(
                                        text = item.promptSubtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onSpeak(item.speakText, false) },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("播放日语发音", maxLines = 1, softWrap = false)
                                }
                            }
                        }

                        // Mode-specific Interaction
                        when (item.mode) {
                            RecallMode.L1_KANA_CHOICE, RecallMode.L4_CONFUSABLE_CHOICE -> {
                                val cols = if (item.mode == RecallMode.L1_KANA_CHOICE) 2 else 1
                                item.choices.chunked(cols).forEach { rowChoices ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowChoices.forEach { choice ->
                                            val isRight = choice == item.expectedAnswer
                                            val isPicked = choice == selectedChoice
                                            val containerColor = when {
                                                !isRevealed -> MaterialTheme.colorScheme.surfaceContainerLow
                                                isRight -> MaterialTheme.colorScheme.primaryContainer
                                                isPicked && !isRight -> MaterialTheme.colorScheme.errorContainer
                                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                                            }
                                            Card(
                                                onClick = {
                                                    if (!isRevealed) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        selectedChoice = choice
                                                        isRevealed = true
                                                        onSpeak(item.speakText, false)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = atmosphere.cardShape,
                                                border = cardBorder,
                                                colors = CardDefaults.cardColors(containerColor = containerColor)
                                            ) {
                                                Text(
                                                    text = choice,
                                                    fontSize = if (cols == 2) 28.sp else 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = if (cols == 2) 18.dp else 14.dp, horizontal = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            RecallMode.L3_ACTIVE_TYPING -> {
                                if (!isRevealed) {
                                    val submitTyping = {
                                        if (!isRevealed) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            typedCorrect = recallEngine.checkTypedAnswer(typedInput, item)
                                            isRevealed = true
                                            onSpeak(item.speakText, false)
                                        }
                                    }
                                    OutlinedTextField(
                                        value = typedInput,
                                        onValueChange = { typedInput = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        placeholder = { Text("输入平假名或罗马音（如 ${item.romaji.take(2)}...）", maxLines = 1) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { submitTyping() }),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { submitTyping() },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text("核对拼写", maxLines = 1, softWrap = false)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                typedCorrect = false
                                                isRevealed = true
                                                onSpeak(item.speakText, false)
                                            },
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text("看答案", maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }

                            RecallMode.L1_WORD_RECOGNITION, RecallMode.L2_CONTEXT_CLOZE -> {
                                if (!isRevealed) {
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isRevealed = true
                                            onSpeak(item.speakText, false)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text("我已回忆 · 揭示答案", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }

                        // Smoothly Expandable Answer Breakdown
                        AnimatedVisibility(
                            visible = isRevealed,
                            enter = fadeIn(tween(220)) + expandVertically(tween(260)),
                            exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
                        ) {
                            Card(
                                shape = atmosphere.cardShape,
                                elevation = cardElevation,
                                colors = CardDefaults.cardColors(
                                    containerColor = cardSurface
                                ),
                                border = cardBorder ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (typedCorrect != null) {
                                        Text(
                                            text = if (typedCorrect == true) "✓ 拼写准确！" else "标准读音：${item.reading} (${item.romaji})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (typedCorrect == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        )
                                    }
                                    if (item.cardType == "VOCAB") {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            PitchAccentText(reading = item.reading, pitchAccent = item.pitchAccent)
                                            item.pitchAccent?.let { accent ->
                                                Text(
                                                    text = "[${accent}型声调]",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${item.kanji} — ${item.meaningZh}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    // Post-reveal listening toolbar: normal / slow 0.7x / full example sentence
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { onSpeak(item.speakText, false) },
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("常速", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                        }
                                        FilledTonalButton(
                                            onClick = { onSpeak(item.speakText, true) },
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(KotobaIcons.SlowSpeed, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("慢速 0.7x", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                        }
                                        if (item.fullSentence.isNotBlank()) {
                                            FilledTonalButton(
                                                onClick = { onSpeak(item.fullSentence, false) },
                                                shape = RoundedCornerShape(50),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("读例句", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                    if (item.conjugations.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            item.conjugations.forEach { c -> AssistChip(onClick = {}, label = { Text(c) }) }
                                        }
                                    }
                                    if (item.fullSentence.isNotBlank()) {
                                        val sentenceBlock = if (item.sentenceZh.isNotBlank()) {
                                            "${item.fullSentence}\n${item.sentenceZh}"
                                        } else item.fullSentence
                                        Text(
                                            text = sentenceBlock,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (item.memoryHint.isNotBlank()) {
                                        Text(
                                            text = "记忆提示：${item.memoryHint}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Smooth Bottom FSRS Rating Bar
            AnimatedVisibility(
                visible = isRevealed && activeItem != null,
                enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
            ) {
                activeItem?.let { item ->
                    val ratingPreviews = remember(item, targetRetention) {
                        fsrsScheduler.previewAllRatings(item.fsrsCard, System.currentTimeMillis(), targetRetention)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "根据回忆顺畅程度评分（点「重来」自动加入本轮末尾回炉）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReviewRating.entries.forEach { rating ->
                                val preview = ratingPreviews[rating]
                                val bg = when (rating) {
                                    ReviewRating.AGAIN -> MaterialTheme.colorScheme.errorContainer
                                    ReviewRating.HARD -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    ReviewRating.GOOD -> MaterialTheme.colorScheme.secondaryContainer
                                    ReviewRating.EASY -> MaterialTheme.colorScheme.primaryContainer
                                }
                                Card(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val ratedIndex = currentIndex
                                        var appendedRequeue = false
                                        if (rating == ReviewRating.AGAIN) {
                                            val count = requeueCounts[item.cardId] ?: 0
                                            if (count < 2) {
                                                requeueCounts[item.cardId] = count + 1
                                                val updatedCard = preview?.updatedCard ?: item.fsrsCard
                                                sessionQueue.add(item.copy(fsrsCard = updatedCard))
                                                requeuedBanner = "「${item.kanji.ifBlank { item.reading }}」已加入本轮末尾回炉巩固"
                                                appendedRequeue = true
                                            } else {
                                                requeuedBanner = null
                                            }
                                        } else {
                                            requeuedBanner = null
                                        }
                                        val receiptDeferred = CompletableDeferred<ReviewRecordReceipt>()
                                        undoStack.add(
                                            UndoSessionStep(
                                                previousIndex = ratedIndex,
                                                cardId = item.cardId,
                                                receiptDeferred = receiptDeferred,
                                                appendedRequeue = appendedRequeue
                                            )
                                        )
                                        scope.launch {
                                            runCatching { onRateItem(item, rating) }
                                                .onSuccess { receiptDeferred.complete(it) }
                                                .onFailure { receiptDeferred.completeExceptionally(it) }
                                        }
                                        currentIndex += 1
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = atmosphere.tileShape,
                                    colors = CardDefaults.cardColors(containerColor = bg)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = rating.labelZh,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = preview?.intervalLabel ?: "1天",
                                            style = MaterialTheme.typography.labelMedium,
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
        if (showExitConfirm) {
            AlertDialog(
                onDismissRequest = { showExitConfirm = false },
                title = { Text("退出当前复习？") },
                text = {
                    Text("已完成的 $currentIndex 题记忆进度均已实时保存，退出后可随时继续下一轮。")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showExitConfirm = false
                            onClose()
                        }
                    ) {
                        Text("确认退出")
                    }
                },
                dismissButton = {
                    Button(onClick = { showExitConfirm = false }) {
                        Text("继续背词")
                    }
                }
            )
        }
        }
    }
}
