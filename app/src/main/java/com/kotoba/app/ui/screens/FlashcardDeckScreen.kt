package com.kotoba.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.PitchAccentText
import com.kotoba.app.ui.theme.KotobaAtmosphericBackdrop
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun FlashcardDeckScreen(
    deckTitle: String,
    initialWords: List<VocabEntity>,
    bookmarkedIds: Set<String>,
    autoSpeak: Boolean,
    onToggleBookmark: (String) -> Unit,
    onSpeak: (text: String, slow: Boolean) -> Unit,
    onRecordSwipe: (vocab: VocabEntity, remembered: Boolean) -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val correctBorder = atmosphere.feedbackCorrectAccent
    val correctContainer = atmosphere.feedbackCorrectBg
    val correctContent = atmosphere.feedbackCorrectOnBg
    val wrongBorder = atmosphere.feedbackWrongAccent
    val wrongContainer = atmosphere.feedbackWrongBg
    val wrongContent = atmosphere.feedbackWrongOnBg

    val queue = remember(initialWords) {
        mutableStateListOf<VocabEntity>().apply { addAll(initialWords) }
    }
    var currentIndex by remember(initialWords) { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    var syncFsrs by remember { mutableStateOf(true) }
    var rememberedCount by remember { mutableIntStateOf(0) }
    var retryCount by remember { mutableIntStateOf(0) }
    var isAnimatingOut by remember { mutableStateOf(false) }

    val offsetX = remember { Animatable(0f) }
    val swipeThresholdPx = with(density) { 80.dp.toPx() }
    val swipeMinTravelPx = with(density) { 18.dp.toPx() }
    val swipeVelocityThresholdPx = with(density) { 420.dp.toPx() }
    val flyOutPx = with(density) { 460.dp.toPx() }

    val currentWord = queue.getOrNull(currentIndex)
    val nextWord = queue.getOrNull(currentIndex + 1)
    val isFinished = currentWord == null

    LaunchedEffect(currentIndex, currentWord?.stableId) {
        isFlipped = false
        offsetX.snapTo(0f)
        if (autoSpeak && currentWord != null) {
            onSpeak(currentWord.reading, false)
        }
    }

    fun commitSwipe(remembered: Boolean, initialVelocity: Float = 0f) {
        val word = currentWord ?: return
        if (isAnimatingOut) return
        isAnimatingOut = true
        scope.launch {
            // Natural page-turn: Left (←) = Remembered/Next, Right (→) = Retry
            // Velocity-matched linear exit eliminates the 300ms spring asymptotic tail pause!
            val targetX = if (remembered) -flyOutPx else flyOutPx
            val remaining = abs(targetX - offsetX.value)
            val speed = maxOf(abs(initialVelocity), 2800f)
            val exitMs = ((remaining / speed) * 1000f).toInt().coerceIn(70, 140)
            offsetX.animateTo(
                targetValue = targetX,
                animationSpec = tween(durationMillis = exitMs, easing = LinearEasing)
            )
            if (remembered) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                rememberedCount += 1
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                retryCount += 1
                // Requeue 4 cards later (or at end) so the learner actually conquers it in this pass
                val insertAt = (currentIndex + 5).coerceAtMost(queue.size)
                queue.add(insertAt, word)
            }
            if (syncFsrs) {
                onRecordSwipe(word, remembered)
            }
            currentIndex += 1
            offsetX.snapTo(0f)
            isAnimatingOut = false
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
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭闪卡")
                        }
                        Column {
                            Text(
                                text = "速刷闪卡",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = deckTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FilterChip(
                        selected = syncFsrs,
                        onClick = { syncFsrs = !syncFsrs },
                        label = { Text(if (syncFsrs) "同步曲线" else "仅速览", maxLines = 1, softWrap = false) }
                    )
                }

                // Progress bar
                if (!isFinished) {
                    val total = queue.size.coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (currentIndex + 1).toFloat() / total },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${currentIndex + 1}/$total",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                // Center Card Deck Stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isFinished) {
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
                                Icon(
                                    KotobaIcons.Flashcards,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "本组闪卡速刷完成！",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "左滑记住 $rememberedCount 次 · 右滑重练 $retryCount 次",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = scheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = {
                                        queue.clear()
                                        queue.addAll(initialWords.shuffled())
                                        currentIndex = 0
                                        rememberedCount = 0
                                        retryCount = 0
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = atmosphere.ctaShape
                                ) {
                                    Text("打乱再来一轮", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onClose,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = atmosphere.ctaShape
                                ) {
                                    Text("返回")
                                }
                            }
                        }
                    } else {
                        val dragProgress = (abs(offsetX.value) / swipeThresholdPx).coerceIn(0f, 1f)

                        // Peeking Next Card Underneath
                        if (nextWord != null) {
                            val underScale = 0.93f + 0.07f * dragProgress
                            val underAlpha = 0.55f + 0.45f * dragProgress
                            Card(
                                shape = atmosphere.heroShape,
                                border = atmosphere.cardBorder(scheme),
                                colors = CardDefaults.cardColors(containerColor = atmosphere.cardSurface(scheme)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(410.dp)
                                    .graphicsLayer {
                                        scaleX = underScale
                                        scaleY = underScale
                                        alpha = underAlpha
                                        translationY = (1f - dragProgress) * 18.dp.toPx()
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = nextWord.kanji.ifBlank { nextWord.reading },
                                        fontFamily = atmosphere.titleFontFamily,
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface.copy(alpha = 0.35f)
                                    )
                                }
                            }
                        }

                        // Active Top 3D Flip + Swipeable Card
                        val flipRotation by animateFloatAsState(
                            targetValue = if (isFlipped) 180f else 0f,
                            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                            label = "flashcardFlipY"
                        )
                        val showingBack = flipRotation > 90f
                        val isStarred = currentWord.stableId in bookmarkedIds

                        val swipeTiltDeg = (offsetX.value / swipeThresholdPx).coerceIn(-1.4f, 1.4f) * 4.2f
                        val leftRememberAlpha = (-offsetX.value / swipeThresholdPx).coerceIn(0f, 1f) * 0.24f
                        val rightRetryAlpha = (offsetX.value / swipeThresholdPx).coerceIn(0f, 1f) * 0.24f

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                                .graphicsLayer {
                                    translationX = offsetX.value
                                    rotationZ = swipeTiltDeg
                                    rotationY = flipRotation
                                    cameraDistance = 14f * density.density
                                }
                                .pointerInput(currentIndex, isAnimatingOut) {
                                    val velocityTracker = VelocityTracker()
                                    detectHorizontalDragGestures(
                                        onDragStart = { velocityTracker.resetTracking() },
                                        onHorizontalDrag = { change, dragAmount ->
                                            if (!isAnimatingOut) {
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                scope.launch {
                                                    offsetX.snapTo(offsetX.value + dragAmount)
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            if (isAnimatingOut) return@detectHorizontalDragGestures
                                            val vx = velocityTracker.calculateVelocity().x
                                            val commitLeft = offsetX.value <= -swipeThresholdPx ||
                                                (vx <= -swipeVelocityThresholdPx && offsetX.value <= -swipeMinTravelPx)
                                            val commitRight = offsetX.value >= swipeThresholdPx ||
                                                (vx >= swipeVelocityThresholdPx && offsetX.value >= swipeMinTravelPx)
                                            when {
                                                commitLeft -> commitSwipe(true, vx)
                                                commitRight -> commitSwipe(false, vx)
                                                else -> scope.launch {
                                                    offsetX.animateTo(0f, KotobaMotion.swipeCancelSpring(), initialVelocity = vx * 0.25f)
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            if (!isAnimatingOut) {
                                                scope.launch { offsetX.animateTo(0f, KotobaMotion.swipeCancelSpring()) }
                                            }
                                        }
                                    )
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isFlipped = !isFlipped
                                }
                        ) {
                            Card(
                                shape = atmosphere.heroShape,
                                border = when {
                                    leftRememberAlpha > 0.05f -> BorderStroke(1.5.dp, correctBorder.copy(alpha = 0.72f))
                                    rightRetryAlpha > 0.05f -> BorderStroke(1.5.dp, wrongBorder.copy(alpha = 0.72f))
                                    else -> atmosphere.cardBorder(scheme)
                                },
                                colors = CardDefaults.cardColors(containerColor = atmosphere.cardSurface(scheme)),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            // Un-mirror the back face text once past 90 degrees
                                            if (showingBack) rotationY = 180f
                                        }
                                        .padding(22.dp)
                                ) {
                                    // Top Row: Level Badge + Star
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.TopCenter),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = scheme.secondaryContainer,
                                            contentColor = scheme.onSecondaryContainer
                                        ) {
                                            Text(
                                                text = "N${currentWord.jlptLevel} · ${currentWord.posLabel}",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onSpeak(currentWord.reading, false) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(KotobaIcons.VolumeUp, contentDescription = "朗读", tint = scheme.primary)
                                            }
                                            IconButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onToggleBookmark(currentWord.stableId)
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    if (isStarred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                                                    contentDescription = "收藏",
                                                    tint = if (isStarred) scheme.primary else scheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    // Center Face Content
                                    if (!showingBack) {
                                        // FRONT FACE
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = currentWord.kanji.ifBlank { currentWord.reading },
                                                fontFamily = atmosphere.titleFontFamily,
                                                fontSize = 46.sp,
                                                lineHeight = 52.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            if (currentWord.kanji.isBlank()) {
                                                Text(
                                                    text = currentWord.romaji,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = scheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = "轻点翻面  ·  ← 往左滑记住  ｜  往右滑重练 →",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scheme.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.BottomCenter)
                                        )
                                    } else {
                                        // BACK FACE
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .fillMaxWidth()
                                                .padding(top = 24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = currentWord.kanji.ifBlank { currentWord.reading },
                                                fontFamily = atmosphere.titleFontFamily,
                                                fontSize = 32.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            PitchAccentText(
                                                reading = currentWord.reading,
                                                pitchAccent = currentWord.pitchAccent,
                                                style = MaterialTheme.typography.titleMedium,
                                                textColor = scheme.primary
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = scheme.primaryContainer.copy(alpha = 0.6f),
                                                contentColor = scheme.onPrimaryContainer,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = currentWord.displayMeaning,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                                )
                                            }
                                            if (currentWord.exampleJa.isNotBlank()) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = currentWord.exampleJa,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (currentWord.exampleZh.isNotBlank()) {
                                                        Text(
                                                            text = currentWord.exampleZh,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = scheme.onSurfaceVariant,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            if (currentWord.exampleJa.isNotBlank()) {
                                                FilledTonalButton(
                                                    onClick = { onSpeak(currentWord.exampleJa, false) },
                                                    shape = RoundedCornerShape(50),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text("读例句", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }

                                    // Directional Drag Stamp Overlay (← Remembered / Retry →)
                                    if (leftRememberAlpha > 0.04f) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = correctBorder.copy(alpha = (leftRememberAlpha * 4f).coerceIn(0f, 0.94f)),
                                            contentColor = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 44.dp)
                                        ) {
                                            Text(
                                                text = "← ✓ 记住了",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                        }
                                    } else if (rightRetryAlpha > 0.04f) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = wrongBorder.copy(alpha = (rightRetryAlpha * 4f).coerceIn(0f, 0.94f)),
                                            contentColor = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(top = 44.dp)
                                        ) {
                                            Text(
                                                text = "再练一次 →",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom One-Handed Controls
                if (!isFinished) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilledTonalIconButton(
                                onClick = { commitSwipe(true) },
                                modifier = Modifier.size(56.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = correctContainer,
                                    contentColor = correctContent
                                )
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = "记住了", modifier = Modifier.size(26.dp))
                            }
                            Text("记住了", style = MaterialTheme.typography.labelSmall, color = correctBorder)
                        }

                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isFlipped = !isFlipped
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (isFlipped) "翻回正面" else "3D 翻面看答案", fontWeight = FontWeight.SemiBold)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilledTonalIconButton(
                                onClick = { commitSwipe(false) },
                                modifier = Modifier.size(56.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = wrongContainer,
                                    contentColor = wrongContent
                                )
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "没记住", modifier = Modifier.size(26.dp))
                            }
                            Text("没记住", style = MaterialTheme.typography.labelSmall, color = wrongBorder)
                        }
                    }
                }
            }
        }
    }
}
