package com.kotoba.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.repository.KotobaRepository
import com.kotoba.app.domain.dojo.ConjugationFilter
import com.kotoba.app.domain.dojo.DojoEngine
import com.kotoba.app.domain.dojo.DojoMode
import com.kotoba.app.domain.dojo.DojoQuestion
import com.kotoba.app.domain.dojo.KatakanaFilter
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.theme.KotobaAtmosphericBackdrop
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun DojoScreen(
    repository: KotobaRepository,
    allKana: List<KanaEntity>,
    initialMode: DojoMode = DojoMode.CONJUGATION,
    autoSpeak: Boolean,
    onSpeak: (text: String, slow: Boolean) -> Unit,
    onRoundCompleted: () -> Unit,
    onClose: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val correctContainer = atmosphere.feedbackCorrectBg
    val correctBorder = atmosphere.feedbackCorrectAccent
    val correctContent = atmosphere.feedbackCorrectOnBg
    val wrongContainer = atmosphere.feedbackWrongBg
    val wrongBorder = atmosphere.feedbackWrongAccent
    val wrongContent = atmosphere.feedbackWrongOnBg

    val dojoSwipeX = remember { Animatable(0f) }
    var isDojoSwiping by remember { mutableStateOf(false) }
    val dojoSwipeThresholdPx = with(density) { 72.dp.toPx() }
    val dojoMinTravelPx = with(density) { 18.dp.toPx() }
    val dojoVelocityThresholdPx = with(density) { 420.dp.toPx() }
    val dojoFlyOutPx = with(density) { 420.dp.toPx() }

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var katakanaFilter by remember { mutableStateOf(KatakanaFilter.ALL) }
    var conjFilter by remember { mutableStateOf(ConjugationFilter.ALL) }
    var conjugatableVocab by remember { mutableStateOf<List<VocabEntity>>(emptyList()) }
    var roundNonce by remember { mutableIntStateOf(0) }

    var questions by remember { mutableStateOf<List<DojoQuestion>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        conjugatableVocab = repository.getConjugatableVocab()
    }

    LaunchedEffect(mode, katakanaFilter, conjFilter, allKana, conjugatableVocab, roundNonce) {
        val next = when (mode) {
            DojoMode.KATAKANA -> DojoEngine.buildKatakanaQuestions(allKana, katakanaFilter, count = 12)
            DojoMode.CONJUGATION -> DojoEngine.buildConjugationQuestions(conjugatableVocab, conjFilter, count = 12)
        }
        questions = next
        index = 0
        selectedOption = null
        correctCount = 0
        combo = 0
        bestCombo = 0
        finished = false
    }

    val currentQ = questions.getOrNull(index)

    LaunchedEffect(currentQ?.id) {
        dojoSwipeX.snapTo(0f)
        isDojoSwiping = false
        if (autoSpeak && currentQ != null && mode == DojoMode.KATAKANA) {
            onSpeak(currentQ.speakText, false)
        }
    }

    fun advanceDojoNext() {
        if (index + 1 >= questions.size) {
            finished = true
            onRoundCompleted()
        } else {
            index += 1
            selectedOption = null
        }
    }

    BackHandler { onClose() }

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
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭道场")
                        }
                        Text(
                            text = "活用道场",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (combo >= 2 && !finished) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = scheme.tertiaryContainer,
                            contentColor = scheme.onTertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(KotobaIcons.Flame, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "$combo 连击",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Mode Switcher
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DojoMode.entries.forEachIndexed { i, m ->
                        SegmentedButton(
                            selected = mode == m,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                mode = m
                            },
                            shape = SegmentedButtonDefaults.itemShape(i, DojoMode.entries.size)
                        ) {
                            Text(m.label, maxLines = 1, softWrap = false)
                        }
                    }
                }

                // Sub-filter strip
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    if (mode == DojoMode.KATAKANA) {
                        items(KatakanaFilter.entries, key = { it.name }) { f ->
                            FilterChip(
                                selected = katakanaFilter == f,
                                onClick = { katakanaFilter = f },
                                label = { Text(f.label, maxLines = 1, softWrap = false) }
                            )
                        }
                    } else {
                        items(ConjugationFilter.entries, key = { it.name }) { f ->
                            FilterChip(
                                selected = conjFilter == f,
                                onClick = { conjFilter = f },
                                label = { Text(f.label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }

                // Progress bar
                if (questions.isNotEmpty() && !finished) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (index + 1).toFloat() / questions.size.coerceAtLeast(1) },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${index + 1}/${questions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                if (finished) {
                    // Completion Summary Card
                    val accuracy = if (questions.isEmpty()) 0 else (correctCount * 100 / questions.size)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = atmosphere.heroShape,
                            border = atmosphere.cardBorder(scheme),
                            colors = CardDefaults.cardColors(containerColor = atmosphere.cardSurface(scheme)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = scheme.primaryContainer,
                                    contentColor = scheme.onPrimaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(KotobaIcons.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("${mode.label} · 修行完成", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(
                                    text = "$accuracy%",
                                    fontFamily = atmosphere.titleFontFamily,
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.primary
                                )
                                Text(
                                    text = "答对 $correctCount / ${questions.size} 题 · 最高连击 $bestCombo",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = scheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = { roundNonce += 1 },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = atmosphere.ctaShape
                                ) {
                                    Text("再来一轮（12 题）", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onClose,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = atmosphere.ctaShape
                                ) {
                                    Text("返回主界面")
                                }
                            }
                        }
                    }
                } else if (currentQ != null) {
                    val scrollState = rememberScrollState()
                    val isAnswered = selectedOption != null
                    val isCorrect = selectedOption == currentQ.correctAnswer

                    AnimatedContent(
                        targetState = currentQ,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                        modifier = Modifier
                            .weight(1f)
                            .pointerInput(currentQ.id, isAnswered, isDojoSwiping) {
                                if (!isAnswered) return@pointerInput
                                val velocityTracker = VelocityTracker()
                                detectHorizontalDragGestures(
                                    onDragStart = { velocityTracker.resetTracking() },
                                    onHorizontalDrag = { change, dragAmount ->
                                        if (!isDojoSwiping) {
                                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                                            scope.launch { dojoSwipeX.snapTo(dojoSwipeX.value + dragAmount) }
                                        }
                                    },
                                    onDragEnd = {
                                        if (isDojoSwiping) return@detectHorizontalDragGestures
                                        val vx = velocityTracker.calculateVelocity().x
                                        val committed = abs(dojoSwipeX.value) >= dojoSwipeThresholdPx ||
                                            (abs(vx) >= dojoVelocityThresholdPx && abs(dojoSwipeX.value) >= dojoMinTravelPx)
                                        if (committed) {
                                            isDojoSwiping = true
                                            val dir = if (dojoSwipeX.value < 0f || (dojoSwipeX.value == 0f && vx < 0f)) -1f else 1f
                                            scope.launch {
                                                val targetX = dir * dojoFlyOutPx
                                                val remaining = abs(targetX - dojoSwipeX.value)
                                                val speed = maxOf(abs(vx), 2800f)
                                                val exitMs = ((remaining / speed) * 1000f).toInt().coerceIn(65, 135)
                                                dojoSwipeX.animateTo(targetX, tween(durationMillis = exitMs, easing = LinearEasing))
                                                advanceDojoNext()
                                            }
                                        } else {
                                            scope.launch { dojoSwipeX.animateTo(0f, KotobaMotion.swipeCancelSpring(), initialVelocity = vx * 0.25f) }
                                        }
                                    },
                                    onDragCancel = {
                                        if (!isDojoSwiping) scope.launch { dojoSwipeX.animateTo(0f, KotobaMotion.swipeCancelSpring()) }
                                    }
                                )
                            },
                        label = "dojoQuestionCard"
                    ) { q ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationX = dojoSwipeX.value
                                    rotationZ = (dojoSwipeX.value / dojoSwipeThresholdPx).coerceIn(-1.2f, 1.2f) * 1.8f
                                }
                                .verticalScroll(scrollState, flingBehavior = rememberNativeAndroidFlingBehavior()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Prompt Card
                            Card(
                                shape = atmosphere.heroShape,
                                border = atmosphere.cardBorder(scheme),
                                colors = CardDefaults.cardColors(containerColor = atmosphere.cardSurface(scheme)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = scheme.secondaryContainer,
                                        contentColor = scheme.onSecondaryContainer
                                    ) {
                                        Text(
                                            text = q.badge,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = q.questionHint,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = q.promptMain,
                                        fontFamily = atmosphere.titleFontFamily,
                                        fontSize = if (q.promptMain.length <= 3) 48.sp else 36.sp,
                                        lineHeight = if (q.promptMain.length <= 3) 54.sp else 42.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = q.promptSub,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    FilledTonalButton(
                                        onClick = { onSpeak(q.speakText, false) },
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                    ) {
                                        Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (mode == DojoMode.KATAKANA) "听假名发音" else "听目标活用发音", maxLines = 1)
                                    }
                                }
                            }

                            // 2x2 Option Grid
                            val optionRows = remember(q.options) { q.options.chunked(2) }
                            optionRows.forEach { rowOpts ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowOpts.forEach { opt ->
                                        val isThisCorrect = opt == q.correctAnswer
                                        val isThisSelected = opt == selectedOption
                                        val bgColor = when {
                                            !isAnswered -> atmosphere.cardSurface(scheme)
                                            isThisCorrect -> correctContainer
                                            isThisSelected -> wrongContainer
                                            else -> scheme.surfaceContainerLow
                                        }
                                        val fgColor = when {
                                            !isAnswered -> scheme.onSurface
                                            isThisCorrect -> correctContent
                                            isThisSelected -> wrongContent
                                            else -> scheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        }
                                        val border = when {
                                            isAnswered && isThisCorrect -> BorderStroke(1.4.dp, correctBorder.copy(alpha = 0.65f))
                                            isAnswered && isThisSelected -> BorderStroke(1.4.dp, wrongBorder.copy(alpha = 0.65f))
                                            else -> atmosphere.cardBorder(scheme)
                                        }
                                        Card(
                                            onClick = {
                                                if (selectedOption != null) return@Card
                                                selectedOption = opt
                                                onSpeak(q.speakText, false)
                                                if (opt == q.correctAnswer) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    correctCount += 1
                                                    combo += 1
                                                    if (combo > bestCombo) bestCombo = combo
                                                } else {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    combo = 0
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(68.dp)
                                                .graphicsLayer {
                                                    alpha = if (isAnswered && !isThisCorrect && !isThisSelected) 0.58f else 1f
                                                },
                                            shape = atmosphere.cardShape,
                                            border = border,
                                            colors = CardDefaults.cardColors(
                                                containerColor = bgColor,
                                                contentColor = fgColor
                                            )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = opt,
                                                    style = if (opt.length <= 2) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                                if (isAnswered && (isThisCorrect || isThisSelected)) {
                                                    Icon(
                                                        imageVector = if (isThisCorrect) Icons.Rounded.Check else Icons.Rounded.Close,
                                                        contentDescription = null,
                                                        tint = if (isThisCorrect) correctBorder else wrongBorder,
                                                        modifier = Modifier
                                                            .align(Alignment.CenterEnd)
                                                            .size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Conjugation Rule Formula & Explanation Card after Answer
                            AnimatedVisibility(visible = isAnswered) {
                                Card(
                                    shape = atmosphere.cardShape,
                                    border = BorderStroke(1.2.dp, if (isCorrect) correctBorder.copy(alpha = 0.55f) else wrongBorder.copy(alpha = 0.55f)),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isCorrect) correctContainer.copy(alpha = 0.72f) else wrongContainer.copy(alpha = 0.72f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isCorrect) Icons.Rounded.Check else Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = if (isCorrect) correctBorder else wrongBorder,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = if (isCorrect) "回答正确！" else "正确答案：${q.correctAnswer}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCorrect) correctBorder else wrongBorder
                                            )
                                        }
                                        Text(
                                            text = q.ruleFormula,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurface
                                        )
                                        if (q.detailNote.isNotBlank()) {
                                            Text(
                                                text = q.detailNote,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Next Button (plus swipe cue)
                    if (isAnswered) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "← / → 左右轻滑即可切换下一题",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { advanceDojoNext() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = atmosphere.ctaShape
                            ) {
                                Text(
                                    text = if (index + 1 >= questions.size) "查看本轮战绩" else "下一题",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
