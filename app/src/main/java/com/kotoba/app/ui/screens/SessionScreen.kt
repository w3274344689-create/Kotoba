package com.kotoba.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.repository.ReviewRecordReceipt
import com.kotoba.app.domain.fsrs.FsrsScheduler
import com.kotoba.app.domain.fsrs.ReviewRating
import com.kotoba.app.domain.recall.ActiveRecallEngine
import com.kotoba.app.domain.recall.KanaPacingPlanner
import com.kotoba.app.domain.recall.RecallItem
import com.kotoba.app.domain.recall.RecallMode
import com.kotoba.app.domain.recall.SessionQueueController
import com.kotoba.app.domain.recall.SessionStepOutcome
import com.kotoba.app.ui.components.DrawingPadMode
import com.kotoba.app.ui.components.KanaDrawingPad
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.PitchAccentText
import com.kotoba.app.ui.theme.KotobaAtmosphericBackdrop
import com.kotoba.app.ui.theme.KotobaMotion
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.M3CookieShape
import com.kotoba.app.ui.theme.M3WavyProgressIndicator
import com.kotoba.app.ui.theme.m3ExpressivePress
import com.kotoba.app.ui.theme.m3SegmentedShape
import com.kotoba.app.ui.theme.performConfirmHaptic
import com.kotoba.app.ui.theme.performLightTickHaptic
import com.kotoba.app.ui.theme.performRejectHaptic
import com.kotoba.app.ui.theme.rememberM3HorizontalMorphingShape
import com.kotoba.app.ui.theme.rememberM3MorphingShape
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SwipeFlyDirection { LEFT, RIGHT, UP }

private enum class SwipeCommitAction {
    REVIEW_GOOD,
    REVIEW_AGAIN,
    REVIEW_EASY,
    INTRO_LEARN,
    INTRO_SKIP_VERIFY,
    ACQUISITION_ADVANCE,
    EPHEMERAL_ADVANCE
}

private data class PendingSwipeCommit(
    val action: SwipeCommitAction,
    val direction: SwipeFlyDirection,
    val releaseVelocity: Float = 3400f
)

private enum class BottomDragAxis { NONE, HORIZONTAL, UP }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionScreen(
    items: List<RecallItem>,
    targetRetention: Double,
    autoSpeak: Boolean,
    slowSpeechDefault: Boolean,
    gentlePace: Boolean = false,
    bookmarkedIds: Set<String>,
    memoryNotes: Map<String, String> = emptyMap(),
    fsrsScheduler: FsrsScheduler,
    recallEngine: ActiveRecallEngine,
    onToggleBookmark: (String) -> Unit,
    onSaveMemoryNote: (cardId: String, note: String) -> Unit = { _, _ -> },
    onMarkRuleSeen: (ruleId: String) -> Unit = {},
    onSpeak: (String, Boolean) -> Unit,
    onRateItem: suspend (RecallItem, ReviewRating) -> ReviewRecordReceipt,
    onUndoReview: suspend (ReviewRecordReceipt) -> Unit,
    onStartAnotherRound: (() -> Unit)? = null,
    onOpenShare: () -> Unit,
    onClose: () -> Unit
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val controller = remember(items, gentlePace) {
        SessionQueueController(
            initialItems = items,
            maxActiveNew = if (gentlePace) 2 else 3
        )
    }
    var stepTick by remember(items) { mutableIntStateOf(0) }
    val activeItem = remember(stepTick, items) { controller.currentItem() }
    val currentIndex = remember(stepTick, items) { controller.completedSteps() }
    val totalCount = remember(stepTick, items) { controller.totalStepsEstimate() }
    val isFinished = remember(stepTick, items) { controller.isFinished() }

    // Per-card local interaction state (resets cleanly on stepTick change)
    var isRevealed by remember(items, stepTick) {
        val cur = controller.currentItem()
        mutableStateOf(
            cur != null && (cur.mode.isIntroStage || cur.mode == RecallMode.KANA_RULE_MICRO_CARD)
        )
    }
    var typedInput by remember(items, stepTick) { mutableStateOf("") }
    var selectedChoice by remember(items, stepTick) { mutableStateOf<String?>(null) }
    var typedCorrect by remember(items, stepTick) { mutableStateOf<Boolean?>(null) }
    var hintLevel by remember(items, stepTick) { mutableIntStateOf(0) }
    var showVocabDetails by remember(items, stepTick) { mutableStateOf(false) }
    var showExtraTracePad by remember(items, stepTick) { mutableStateOf(false) }
    var blindWriteTracingRetry by remember(items, stepTick) { mutableStateOf(false) }
    var padClearNonce by remember(items, stepTick) { mutableIntStateOf(0) }
    var isDrawingActive by remember(items, stepTick) { mutableStateOf(false) }
    var tracedStrokeCount by remember(items, stepTick) { mutableIntStateOf(0) }
    var tracedTargetStrokeCount by remember(items, stepTick) { mutableIntStateOf(0) }
    var showShadowingPulse by remember(items, stepTick) { mutableStateOf(false) }

    // Custom "我的记忆梗" note editor dialog state
    var editingNoteCard by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingNoteDraft by remember { mutableStateOf("") }

    var bannerMessage by remember(items) { mutableStateOf<String?>(null) }

    LaunchedEffect(blindWriteTracingRetry, tracedStrokeCount, tracedTargetStrokeCount) {
        if (blindWriteTracingRetry && tracedTargetStrokeCount > 0 && tracedStrokeCount >= tracedTargetStrokeCount) {
            bannerMessage = "补描完成 ✓ · 可直接右滑回炉或点下方按钮"
        }
    }
    var showExitConfirm by remember { mutableStateOf(false) }
    var completedFsrsCount by remember(items) { mutableIntStateOf(0) }

    val isMidSession = currentIndex > 0 && !isFinished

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

    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val correctContainer = atmosphere.feedbackCorrectBg
    val correctBorder = atmosphere.feedbackCorrectAccent
    val correctContent = atmosphere.feedbackCorrectOnBg
    val wrongContainer = atmosphere.feedbackWrongBg
    val wrongBorder = atmosphere.feedbackWrongAccent
    val wrongContent = atmosphere.feedbackWrongOnBg
    val cardSurface = atmosphere.cardSurface(scheme)

    val density = LocalDensity.current
    var isSwipingOut by remember(items, stepTick) { mutableStateOf(false) }
    var lastAdvanceWasSwipe by remember(items) { mutableStateOf(false) }
    var pendingButtonSwipe by remember(items, stepTick) { mutableStateOf<PendingSwipeCommit?>(null) }
    val bottomDragX = remember(items, stepTick) { Animatable(0f) }
    val bottomDragUp = remember(items, stepTick) { Animatable(0f) }
    val horizontalSlopPx = with(density) { 10.dp.toPx() }
    val verticalSlopPx = with(density) { 18.dp.toPx() }
    val swipeThresholdPx = with(density) { 58.dp.toPx() }
    val swipeMinTravelPx = with(density) { 14.dp.toPx() }
    val swipeVelocityThresholdPx = with(density) { 340.dp.toPx() }
    val swipeFlyOutPx = with(density) { 420.dp.toPx() }
    val swipeUpThresholdPx = with(density) { 64.dp.toPx() }
    val swipeUpVelocityThresholdPx = with(density) { 360.dp.toPx() }
    val swipeUpFlyOutPx = with(density) { 540.dp.toPx() }

    fun leftSwipeActionFor(item: RecallItem, objectiveResult: Boolean?): SwipeCommitAction = when {
        item.isEphemeralCard -> SwipeCommitAction.EPHEMERAL_ADVANCE
        item.mode.isIntroStage -> SwipeCommitAction.INTRO_LEARN
        item.acquisitionStage > 0 -> SwipeCommitAction.ACQUISITION_ADVANCE
        objectiveResult == false -> SwipeCommitAction.REVIEW_AGAIN
        else -> SwipeCommitAction.REVIEW_GOOD
    }

    fun rightSwipeActionFor(item: RecallItem): SwipeCommitAction = when {
        item.isEphemeralCard -> SwipeCommitAction.EPHEMERAL_ADVANCE
        item.mode.isIntroStage -> SwipeCommitAction.INTRO_LEARN
        item.acquisitionStage > 0 -> SwipeCommitAction.ACQUISITION_ADVANCE
        else -> SwipeCommitAction.REVIEW_AGAIN
    }

    fun upSwipeActionFor(item: RecallItem): SwipeCommitAction =
        if (item.mode.isIntroStage) SwipeCommitAction.INTRO_SKIP_VERIFY else SwipeCommitAction.REVIEW_EASY

    fun triggerSpeakWithShadowingCue(text: String, slow: Boolean) {
        onSpeak(text, slow)
        showShadowingPulse = true
    }

    LaunchedEffect(showShadowingPulse) {
        if (showShadowingPulse) {
            delay(2600L)
            showShadowingPulse = false
        }
    }

    fun applyOutcome(outcome: SessionStepOutcome, viaSwipe: Boolean = false) {
        lastAdvanceWasSwipe = viaSwipe
        bannerMessage = outcome.bannerMessage
        if (outcome.shouldCommitToFsrs && outcome.commitItem != null && outcome.commitRating != null) {
            completedFsrsCount += 1
            val itemToSave = outcome.commitItem
            val ratingToSave = outcome.commitRating
            scope.launch {
                runCatching { onRateItem(itemToSave, ratingToSave) }
            }
        }
        stepTick += 1
    }

    fun submitReviewRating(item: RecallItem, rating: ReviewRating, viaSwipe: Boolean = false) {
        if (rating == ReviewRating.AGAIN) view.performRejectHaptic() else view.performConfirmHaptic()
        val previews = fsrsScheduler.previewAllRatings(item.fsrsCard, System.currentTimeMillis(), targetRetention)
        val updatedCard = previews[rating]?.updatedCard ?: item.fsrsCard
        val outcome = controller.completeReviewCard(item, rating, updatedCard)
        applyOutcome(outcome, viaSwipe = viaSwipe)
    }

    // Helper: lookup user's personal sticky note ("我的记忆梗") by cardId or base kana id
    fun personalNoteFor(item: RecallItem): String {
        return memoryNotes[item.cardId]
            ?: memoryNotes[KanaPacingPlanner.baseKanaId(item.cardId)]
            ?: ""
    }

    fun noteKeyFor(item: RecallItem): String {
        return if (item.cardType == "KANA" || item.cardType == "KANA_KATA") {
            KanaPacingPlanner.baseKanaId(item.cardId)
        } else {
            item.cardId
        }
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
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Top Progress Bar + Bookmark Star + One-hand fallback
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { if (isMidSession) showExitConfirm = true else onClose() }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "退出学习")
                    }
                    M3WavyProgressIndicator(
                        progress = animatedProgress,
                        isActive = !isFinished,
                        color = scheme.primary,
                        trackColor = scheme.surfaceContainerHighest,
                        strokeWidth = 3.4.dp,
                        waveAmplitude = 2.0.dp,
                        wavelength = 20.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp)
                    )
                    Text(
                        text = if (!isFinished) "${currentIndex + 1}/$totalCount" else "完成",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = scheme.onSurfaceVariant
                    )
                    if (activeItem != null && activeItem.cardType == "VOCAB") {
                        val isStarred = activeItem.cardId in bookmarkedIds
                        IconButton(
                            onClick = {
                                view.performLightTickHaptic()
                                onToggleBookmark(activeItem.cardId)
                            }
                        ) {
                            Icon(
                                imageVector = if (isStarred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                                contentDescription = if (isStarred) "移出生词本" else "加入生词本",
                                tint = if (isStarred) scheme.primary else scheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Gentle status / acquisition progress pill
                AnimatedVisibility(visible = bannerMessage != null) {
                    bannerMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = scheme.secondaryContainer,
                            contentColor = scheme.onSecondaryContainer,
                            modifier = Modifier
                                .padding(bottom = 6.dp)
                                .align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Main Animated Card Stage
                AnimatedContent(
                    targetState = stepTick,
                    transitionSpec = {
                        if (lastAdvanceWasSwipe) {
                            val enter = scaleIn(
                                initialScale = 0.965f,
                                animationSpec = tween(160, easing = KotobaMotion.EmphasizedDecelerate)
                            ) + fadeIn(tween(120, easing = KotobaMotion.StandardEasing))
                            val exit = fadeOut(tween(55))
                            enter togetherWith exit
                        } else {
                            val enter = slideInHorizontally(
                                animationSpec = tween(200, easing = KotobaMotion.EmphasizedDecelerate),
                                initialOffsetX = { (it * 0.10f).toInt() }
                            ) + fadeIn(tween(150, easing = KotobaMotion.StandardEasing))
                            val exit = slideOutHorizontally(
                                animationSpec = tween(140, easing = KotobaMotion.EmphasizedAccelerate),
                                targetOffsetX = { (-it * 0.08f).toInt() }
                            ) + fadeOut(tween(100))
                            enter togetherWith exit
                        }
                    },
                    modifier = Modifier.weight(1f),
                    label = "sessionCardTransition"
                ) { tick ->
                    val item = remember(tick, items) { controller.currentItem() }
                    if (item == null) {
                        SessionCompletedView(
                            completedFsrsCount = completedFsrsCount,
                            totalSteps = currentIndex,
                            requeuedTotal = controller.totalRequeues(),
                            onStartAnotherRound = onStartAnotherRound,
                            onOpenShare = onOpenShare,
                            onClose = onClose
                        )
                    } else {
                        // STRICT anti-spoiler autoSpeak: ONLY speak automatically on listening / intro / blind-write modes!
                        LaunchedEffect(tick) {
                            if (autoSpeak) {
                                val shouldAutoSpeak = when (item.mode) {
                                    RecallMode.L0_KANA_INTRO_TRACE,
                                    RecallMode.L1_KANA_CHOICE,
                                    RecallMode.L3_KANA_BLIND_WRITE,
                                    RecallMode.VOCAB_INTRO,
                                    RecallMode.L2_VOCAB_AUDIO_CHOICE -> true
                                    RecallMode.L4_KANA_CONFUSABLE_DRILL -> item.mainDisplay.isBlank()
                                    RecallMode.KANA_MINI_WORD_DECODE -> item.cardId.startsWith("mini_word_spell_")
                                    else -> false
                                }
                                if (shouldAutoSpeak && item.speakText.isNotBlank()) {
                                    triggerSpeakWithShadowingCue(item.speakText, slowSpeechDefault)
                                }
                            }
                        }

                        val objectiveResult: Boolean? = when {
                            item.mode.isObjectiveChoice -> selectedChoice?.let { it == item.expectedAnswer }
                            item.mode == RecallMode.L3_ACTIVE_TYPING -> typedCorrect
                            else -> null
                        }

                        val personalNote = personalNoteFor(item)
                        val nativeFling = rememberNativeAndroidFlingBehavior()
                        val cardScrollState = rememberScrollState()
                        val cardSwipeX = remember(tick) { Animatable(0f) }
                        val cardSwipeY = remember(tick) { Animatable(0f) }
                        val cardEasyInterval = remember(item, targetRetention) {
                            fsrsScheduler.previewAllRatings(item.fsrsCard, System.currentTimeMillis(), targetRetention)[ReviewRating.EASY]?.intervalLabel ?: "4天"
                        }

                        LaunchedEffect(tick, isRevealed, showExtraTracePad) {
                            if (
                                isRevealed &&
                                !item.mode.isIntroStage &&
                                item.mode != RecallMode.KANA_RULE_MICRO_CARD &&
                                item.mode != RecallMode.L3_KANA_BLIND_WRITE
                            ) {
                                cardScrollState.animateScrollTo(cardScrollState.maxValue)
                            }
                        }

                        // Universal revealed-card swipes (always disabled before reveal & while drawing on KanaDrawingPad!)
                        val isRegularFsrsReview = !item.mode.isIntroStage &&
                            !item.isEphemeralCard &&
                            item.acquisitionStage == 0
                        val canRateGoodOrEasy = objectiveResult != false
                        val swipeEnabled = isRevealed && !isDrawingActive
                        val upSwipeEnabled = swipeEnabled && (
                            item.mode.isIntroStage || (isRegularFsrsReview && canRateGoodOrEasy)
                            )

                        fun flyOutAndExecute(action: SwipeCommitAction, direction: SwipeFlyDirection, releaseVelocity: Float = 0f) {
                            if (isSwipingOut) return
                            isSwipingOut = true
                            scope.launch {
                                when (direction) {
                                    SwipeFlyDirection.LEFT, SwipeFlyDirection.RIGHT -> {
                                        val startX = cardSwipeX.value + bottomDragX.value
                                        if (bottomDragX.value != 0f) {
                                            cardSwipeX.snapTo(startX)
                                            bottomDragX.snapTo(0f)
                                        }
                                        val targetX = if (direction == SwipeFlyDirection.LEFT) -swipeFlyOutPx else swipeFlyOutPx
                                        val remaining = kotlin.math.abs(targetX - cardSwipeX.value)
                                        val speed = maxOf(kotlin.math.abs(releaseVelocity), 2800f)
                                        val exitMs = ((remaining / speed) * 1000f).toInt().coerceIn(65, 135)
                                        cardSwipeX.animateTo(targetX, tween(exitMs, easing = LinearEasing))
                                    }
                                    SwipeFlyDirection.UP -> {
                                        val startY = cardSwipeY.value + bottomDragUp.value
                                        if (bottomDragUp.value != 0f) {
                                            cardSwipeY.snapTo(startY)
                                            bottomDragUp.snapTo(0f)
                                        }
                                        val targetY = -swipeUpFlyOutPx
                                        val remaining = kotlin.math.abs(targetY - cardSwipeY.value)
                                        val speed = maxOf(kotlin.math.abs(releaseVelocity), 3200f)
                                        val exitMs = ((remaining / speed) * 1000f).toInt().coerceIn(70, 145)
                                        cardSwipeY.animateTo(targetY, tween(exitMs, easing = LinearEasing))
                                    }
                                }
                                when (action) {
                                    SwipeCommitAction.REVIEW_GOOD -> submitReviewRating(item, ReviewRating.GOOD, viaSwipe = true)
                                    SwipeCommitAction.REVIEW_AGAIN -> submitReviewRating(item, ReviewRating.AGAIN, viaSwipe = true)
                                    SwipeCommitAction.REVIEW_EASY -> submitReviewRating(item, ReviewRating.EASY, viaSwipe = true)
                                    SwipeCommitAction.INTRO_LEARN -> {
                                        view.performConfirmHaptic()
                                        applyOutcome(controller.completeIntroAndScheduleR1(item), viaSwipe = true)
                                    }
                                    SwipeCommitAction.INTRO_SKIP_VERIFY -> {
                                        view.performLightTickHaptic()
                                        applyOutcome(controller.triggerSkipVerification(item), viaSwipe = true)
                                    }
                                    SwipeCommitAction.ACQUISITION_ADVANCE -> {
                                        val passed = objectiveResult == true
                                        if (passed) view.performConfirmHaptic() else view.performRejectHaptic()
                                        applyOutcome(controller.completeAcquisitionQuiz(item, answeredCorrectly = passed), viaSwipe = true)
                                    }
                                    SwipeCommitAction.EPHEMERAL_ADVANCE -> {
                                        view.performConfirmHaptic()
                                        if (item.ruleCardId.isNotBlank()) onMarkRuleSeen(item.ruleCardId)
                                        applyOutcome(controller.completeEphemeral(), viaSwipe = true)
                                    }
                                }
                            }
                        }

                        LaunchedEffect(pendingButtonSwipe, tick) {
                            val req = pendingButtonSwipe
                            if (req != null && tick == stepTick) {
                                pendingButtonSwipe = null
                                flyOutAndExecute(req.action, direction = req.direction, releaseVelocity = req.releaseVelocity)
                            }
                        }

                        val effectiveSwipeX = cardSwipeX.value + if (tick == stepTick) bottomDragX.value else 0f
                        val effectiveSwipeY = cardSwipeY.value + if (tick == stepTick) bottomDragUp.value else 0f
                        val dragFraction = (effectiveSwipeX / swipeThresholdPx).coerceIn(-1.4f, 1.4f)
                        val upDragFraction = (-effectiveSwipeY / swipeUpThresholdPx).coerceIn(0f, 1.5f)

                        val swipeUpNestedConnection = remember(tick, upSwipeEnabled) {
                            var liveUpY = 0f
                            object : NestedScrollConnection {
                                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                    if (!upSwipeEnabled || isSwipingOut || kotlin.math.abs(cardSwipeX.value) > 4f || kotlin.math.abs(bottomDragX.value) > 4f) return Offset.Zero
                                    if (liveUpY < 0f && available.y > 0f) {
                                        val nextY = (liveUpY + available.y).coerceAtMost(0f)
                                        val consumedY = nextY - liveUpY
                                        liveUpY = nextY
                                        scope.launch { cardSwipeY.snapTo(nextY) }
                                        return Offset(0f, consumedY)
                                    }
                                    return Offset.Zero
                                }

                                override fun onPostScroll(
                                    consumed: Offset,
                                    available: Offset,
                                    source: NestedScrollSource
                                ): Offset {
                                    if (!upSwipeEnabled || isSwipingOut || source != NestedScrollSource.UserInput || kotlin.math.abs(cardSwipeX.value) > 4f || kotlin.math.abs(bottomDragX.value) > 4f) {
                                        return Offset.Zero
                                    }
                                    if (available.y < 0f) {
                                        liveUpY = (liveUpY + available.y).coerceAtMost(0f)
                                        val targetY = liveUpY
                                        scope.launch { cardSwipeY.snapTo(targetY) }
                                        return Offset(0f, available.y)
                                    }
                                    return Offset.Zero
                                }

                                override suspend fun onPreFling(available: Velocity): Velocity {
                                    if (!upSwipeEnabled || isSwipingOut || liveUpY >= 0f) {
                                        liveUpY = 0f
                                        return Velocity.Zero
                                    }
                                    val vy = available.y
                                    val currentY = liveUpY
                                    liveUpY = 0f
                                    val commitUp = currentY <= -swipeUpThresholdPx ||
                                        (vy <= -swipeUpVelocityThresholdPx && currentY <= -swipeMinTravelPx)
                                    if (commitUp) {
                                        flyOutAndExecute(upSwipeActionFor(item), direction = SwipeFlyDirection.UP, releaseVelocity = vy)
                                    } else {
                                        scope.launch {
                                            cardSwipeY.animateTo(0f, KotobaMotion.swipeCancelSpring(), initialVelocity = vy * 0.2f)
                                        }
                                    }
                                    return available
                                }
                            }
                        }

                        val latestSwipeEnabled by rememberUpdatedState(swipeEnabled)
                        val latestIsSwipingOut by rememberUpdatedState(isSwipingOut)
                        val latestIsDrawingActive by rememberUpdatedState(isDrawingActive)
                        val latestObjectiveResult by rememberUpdatedState(objectiveResult)
                        val latestItem by rememberUpdatedState(item)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(swipeUpNestedConnection)
                                .pointerInput(tick) {
                                    // 2-phase directional-lock horizontal swipe:
                                    // Phase 1 (Main) resolves direction at 10dp slop (beating verticalScroll on natural thumb arcs,
                                    // while still yielding cleanly to active KanaDrawingPad strokes & true vertical scrolling).
                                    // Phase 2 (Initial) owns all moves + up event so clicks & scroll NEVER steal mid-swipe!
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        if (!latestSwipeEnabled || latestIsSwipingOut || latestIsDrawingActive || cardSwipeY.value < -6f) {
                                            return@awaitEachGesture
                                        }
                                        val velocityTracker = VelocityTracker()
                                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                                        var lastPos = down.position
                                        var totalDx = 0f
                                        var totalDy = 0f
                                        var lockedHorizontal = false

                                        while (!lockedHorizontal) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                                            if (!change.pressed) return@awaitEachGesture
                                            if (!latestSwipeEnabled || latestIsSwipingOut || latestIsDrawingActive || cardSwipeY.value < -6f) {
                                                return@awaitEachGesture
                                            }
                                            if (change.isConsumed) return@awaitEachGesture

                                            val delta = change.position - lastPos
                                            lastPos = change.position
                                            totalDx += delta.x
                                            totalDy += delta.y
                                            velocityTracker.addPosition(change.uptimeMillis, change.position)

                                            val absDx = kotlin.math.abs(totalDx)
                                            val absDy = kotlin.math.abs(totalDy)
                                            if (absDy >= verticalSlopPx && absDy > absDx) {
                                                return@awaitEachGesture
                                            }
                                            if (absDx >= horizontalSlopPx && absDx >= absDy * 1.1f) {
                                                lockedHorizontal = true
                                                change.consume()
                                            }
                                        }

                                        var liveX = totalDx
                                        scope.launch { cardSwipeX.snapTo(liveX) }
                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) {
                                                    change.consume()
                                                    break
                                                }
                                                val delta = change.position - lastPos
                                                lastPos = change.position
                                                liveX += delta.x
                                                change.consume()
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                val snapTarget = liveX
                                                scope.launch { cardSwipeX.snapTo(snapTarget) }
                                            }
                                            if (latestIsSwipingOut) return@awaitEachGesture
                                            val vx = velocityTracker.calculateVelocity().x
                                            val commitLeft = liveX <= -swipeThresholdPx ||
                                                (vx <= -swipeVelocityThresholdPx && liveX <= -swipeMinTravelPx)
                                            val commitRight = liveX >= swipeThresholdPx ||
                                                (vx >= swipeVelocityThresholdPx && liveX >= swipeMinTravelPx)
                                            val curItem = latestItem
                                            when {
                                                commitLeft -> flyOutAndExecute(leftSwipeActionFor(curItem, latestObjectiveResult), SwipeFlyDirection.LEFT, vx)
                                                commitRight -> flyOutAndExecute(rightSwipeActionFor(curItem), SwipeFlyDirection.RIGHT, vx)
                                                else -> scope.launch {
                                                    cardSwipeX.animateTo(0f, KotobaMotion.swipeCancelSpring(), initialVelocity = vx * 0.25f)
                                                }
                                            }
                                        } catch (_: CancellationException) {
                                            if (!latestIsSwipingOut) {
                                                scope.launch { cardSwipeX.animateTo(0f, KotobaMotion.swipeCancelSpring()) }
                                            }
                                        }
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = effectiveSwipeX
                                        translationY = effectiveSwipeY
                                        rotationZ = dragFraction * 1.8f
                                        val horizFade = kotlin.math.abs(effectiveSwipeX) / (swipeFlyOutPx * 1.25f)
                                        val upProgress = (-effectiveSwipeY / swipeUpFlyOutPx).coerceIn(0f, 1f)
                                        val cardScale = 1f - upProgress * 0.055f
                                        scaleX = cardScale
                                        scaleY = cardScale
                                        alpha = (1f - maxOf(horizFade, upProgress * 0.82f)).coerceIn(0.30f, 1f)
                                    }
                                    .verticalScroll(
                                        state = cardScrollState,
                                        enabled = !isDrawingActive,
                                        flingBehavior = nativeFling
                                    )
                                    .padding(vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // 1. Top Badge Row (+ One-Hand Switch fallback on blind write!)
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
                                            color = scheme.tertiaryContainer,
                                            contentColor = scheme.onTertiaryContainer
                                        ) {
                                            Text(
                                                text = item.mode.badge,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                                maxLines = 1
                                            )
                                        }
                                        val stageChipText = when {
                                            item.mode == RecallMode.KANA_RULE_MICRO_CARD -> "规律微卡"
                                            item.mode == RecallMode.KANA_MINI_WORD_DECODE -> "拼读彩蛋"
                                            item.acquisitionStage == 99 -> "验真跳级"
                                            item.acquisitionStage == 1 -> "初学 · 1/2关"
                                            item.acquisitionStage == 2 -> "初学 · 2/2关"
                                            item.mode.isIntroStage -> "新学初识"
                                            item.fsrsCard.reps == 0 -> "新学"
                                            else -> "复习 · 第${item.fsrsCard.reps + 1}次"
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (item.acquisitionStage > 0 || item.mode.isIntroStage) {
                                                scheme.primaryContainer
                                            } else {
                                                scheme.secondaryContainer
                                            },
                                            contentColor = if (item.acquisitionStage > 0 || item.mode.isIntroStage) {
                                                scheme.onPrimaryContainer
                                            } else {
                                                scheme.onSecondaryContainer
                                            }
                                        ) {
                                            Text(
                                                text = stageChipText,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    // One-Hand Commute Fallback button for blind-write kana card!
                                    if (item.mode == RecallMode.L3_KANA_BLIND_WRITE && !isRevealed && item.oneHandFallbackItem != null) {
                                        Surface(
                                            onClick = {
                                                view.performLightTickHaptic()
                                                if (controller.replaceCurrentWithFallback() != null) {
                                                    bannerMessage = "已切为单手选择题模式"
                                                    stepTick += 1
                                                }
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = scheme.surfaceContainerHigh,
                                            contentColor = scheme.onSurfaceVariant
                                        ) {
                                            Text(
                                                text = "单手切选择题",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    } else {
                                        val metaTag = listOf(item.contextLabel, item.posLabel)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · ")
                                        if (metaTag.isNotBlank()) {
                                            Text(
                                                text = metaTag,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f, fill = false)
                                                    .padding(start = 8.dp)
                                            )
                                        }
                                    }
                                }

                                // 2. Rule Micro-Card Special View (5-second Dakuon / Youon / Sokuon-Choon orientation)
                                if (item.mode == RecallMode.KANA_RULE_MICRO_CARD) {
                                    Surface(
                                        shape = atmosphere.heroShape,
                                        color = cardSurface,
                                        contentColor = scheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(20.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = item.promptTitle,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = item.promptSubtitle,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = scheme.onSurfaceVariant
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(18.dp),
                                                color = scheme.primaryContainer.copy(alpha = 0.72f),
                                                contentColor = scheme.onPrimaryContainer,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = item.mainDisplay,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                                )
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                item.ruleBulletPoints.forEach { bullet ->
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = scheme.surfaceContainerHigh.copy(alpha = 0.7f),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            text = "• $bullet",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (item.speakText.isNotBlank()) {
                                                FilledTonalButton(
                                                    onClick = { onSpeak(item.speakText, true) },
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                                ) {
                                                    Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("慢速听一组对比发音")
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // 3. Hero Prompt Card (compact 1-row horizontal header for Blind Write so ZERO scrolling is needed!)
                                    val isAudioHero = (item.mode == RecallMode.L1_KANA_CHOICE ||
                                        item.mode == RecallMode.L2_VOCAB_AUDIO_CHOICE ||
                                        (item.mode == RecallMode.L4_KANA_CONFUSABLE_DRILL && item.mainDisplay.isBlank())) && !isRevealed

                                    if (item.mode == RecallMode.L3_KANA_BLIND_WRITE) {
                                        Surface(
                                            shape = atmosphere.heroShape,
                                            color = cardSurface,
                                            contentColor = scheme.onSurface,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 11.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = item.mainDisplay,
                                                            fontSize = 32.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = scheme.primary
                                                        )
                                                        Text(
                                                            text = if (item.isKatakanaTarget) "默写片假名" else "默写平假名",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = scheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (item.promptSubtitle.isNotBlank()) {
                                                        Text(
                                                            text = item.promptSubtitle,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = scheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    FilledTonalButton(
                                                        onClick = { triggerSpeakWithShadowingCue(item.speakText, false) },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(34.dp)
                                                    ) {
                                                        Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(3.dp))
                                                        Text("发音", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                    FilledTonalButton(
                                                        onClick = { triggerSpeakWithShadowingCue(item.speakText, true) },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(34.dp)
                                                    ) {
                                                        Text("0.7x", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                    Surface(
                                        shape = atmosphere.heroShape,
                                        color = cardSurface,
                                        contentColor = scheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    horizontal = 16.dp,
                                                    vertical = when {
                                                        item.mode == RecallMode.L0_KANA_INTRO_TRACE -> 11.dp
                                                        isRevealed && item.mode != RecallMode.VOCAB_INTRO -> 13.dp
                                                        else -> 16.dp
                                                    }
                                                ),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(if (item.mode == RecallMode.L0_KANA_INTRO_TRACE) 6.dp else 8.dp)
                                        ) {
                                            Text(
                                                text = item.promptTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = scheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )

                                            if (isAudioHero) {
                                                // Pure-Listening Pulse Speaker Hero (NO romaji or spelling spoiler!)
                                                PulsingAudioHeroButton(
                                                    label = if (item.cardType == "VOCAB") "点击聆听日语发音" else "点击听音选假名",
                                                    onClick = { triggerSpeakWithShadowingCue(item.speakText, false) }
                                                )
                                                FilledTonalButton(
                                                    onClick = { triggerSpeakWithShadowingCue(item.speakText, true) },
                                                    shape = RoundedCornerShape(50),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    Icon(KotobaIcons.SlowSpeed, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("慢速 0.7x", style = MaterialTheme.typography.labelMedium)
                                                }
                                            } else if (item.mode == RecallMode.L0_KANA_INTRO_TRACE) {
                                                // Stage 0 Kana Intro Hero: Compact so Hero + Tracing Pad + Bottom CTA all fit in 1 screen!
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Text(
                                                        text = item.mainDisplay,
                                                        fontSize = 44.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = scheme.primary
                                                    )
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = item.romaji,
                                                                style = MaterialTheme.typography.headlineSmall,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            if (item.originKanji.isNotBlank()) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(8.dp),
                                                                    color = scheme.tertiaryContainer,
                                                                    contentColor = scheme.onTertiaryContainer
                                                                ) {
                                                                    Text(
                                                                        text = "源字「${item.originKanji}」",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontWeight = FontWeight.Bold,
                                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Text(
                                                            text = "平 ${item.kanaHiragana}  ·  片 ${item.kanaKatakana}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = scheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = { triggerSpeakWithShadowingCue(item.speakText, false) },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(34.dp)
                                                    ) {
                                                        Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("发音", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                    FilledTonalButton(
                                                        onClick = { triggerSpeakWithShadowingCue(item.speakText, true) },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(34.dp)
                                                    ) {
                                                        Icon(KotobaIcons.SlowSpeed, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("慢速", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                    if (item.sampleWordText.isNotBlank()) {
                                                        FilledTonalButton(
                                                            onClick = { triggerSpeakWithShadowingCue(item.sampleWordSpeak.ifBlank { item.speakText }, false) },
                                                            shape = RoundedCornerShape(50),
                                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                            modifier = Modifier.height(34.dp)
                                                        ) {
                                                            Text(
                                                                text = "例词：${item.sampleWordText}",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                                if (item.memoryHint.isNotBlank()) {
                                                    Text(
                                                        text = "字源记忆：${item.memoryHint}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = scheme.primary,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                                PersonalMemoryNotePill(
                                                    note = personalNote,
                                                    onClick = {
                                                        editingNoteCard = noteKeyFor(item) to item.mainDisplay
                                                        editingNoteDraft = personalNote
                                                    }
                                                )
                                            } else if (item.mode == RecallMode.VOCAB_INTRO) {
                                                // Stage 0 Vocab Intro: Clean, Zero-Overload First Impression!
                                                Text(
                                                    text = item.mainDisplay,
                                                    fontSize = 36.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    textAlign = TextAlign.Center
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    PitchAccentText(reading = item.reading, pitchAccent = item.pitchAccent)
                                                    item.pitchAccent?.let { acc ->
                                                        Text(
                                                            text = "[${acc}型]",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = scheme.primary
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = scheme.primaryContainer.copy(alpha = 0.65f),
                                                    contentColor = scheme.onPrimaryContainer,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = item.meaningZh,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                                    )
                                                }
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = { triggerSpeakWithShadowingCue(item.speakText, false) },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(34.dp)
                                                    ) {
                                                        Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("常速", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                    FilledTonalButton(
                                                        onClick = { triggerSpeakWithShadowingCue(item.speakText, true) },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(34.dp)
                                                    ) {
                                                        Icon(KotobaIcons.SlowSpeed, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("慢速跟读", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                                if (showShadowingPulse) {
                                                    Text(
                                                        text = "小声跟着念一遍「${item.reading}」，留存率翻倍",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = scheme.tertiary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                if (item.memoryHint.isNotBlank()) {
                                                    Text(
                                                        text = "记忆锚点：${item.memoryHint}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = scheme.primary,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                                // Kanji Family Network Hints ("同字「強」：強い · 勉強")
                                                if (item.kanjiFamilyHints.isNotEmpty()) {
                                                    Column(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        item.kanjiFamilyHints.forEach { familyLine ->
                                                            Surface(
                                                                shape = RoundedCornerShape(12.dp),
                                                                color = scheme.secondaryContainer.copy(alpha = 0.55f),
                                                                contentColor = scheme.onSecondaryContainer,
                                                                modifier = Modifier.fillMaxWidth()
                                                            ) {
                                                                Text(
                                                                    text = familyLine,
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                PersonalMemoryNotePill(
                                                    note = personalNote,
                                                    onClick = {
                                                        editingNoteCard = noteKeyFor(item) to item.mainDisplay
                                                        editingNoteDraft = personalNote
                                                    }
                                                )
                                                // Collapsible Details Drawer (Conjugations + Example Sentence) — Zero Day-0 Overload!
                                                if (item.conjugations.isNotEmpty() || item.fullSentence.isNotBlank()) {
                                                    Surface(
                                                        onClick = {
                                                            view.performLightTickHaptic()
                                                            showVocabDetails = !showVocabDetails
                                                        },
                                                        shape = RoundedCornerShape(50),
                                                        color = scheme.surfaceContainerHigh,
                                                        contentColor = scheme.onSurfaceVariant
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Text(
                                                                text = if (showVocabDetails) "收起例句与变形" else "展开例句与变形（可选看）",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                            Icon(
                                                                Icons.Rounded.KeyboardArrowDown,
                                                                contentDescription = null,
                                                                modifier = Modifier
                                                                    .size(15.dp)
                                                                    .graphicsLayer { rotationZ = if (showVocabDetails) 180f else 0f }
                                                            )
                                                        }
                                                    }
                                                    AnimatedVisibility(visible = showVocabDetails) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(top = 4.dp),
                                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            if (item.conjugations.isNotEmpty()) {
                                                                FlowRow(
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    item.conjugations.forEach { c ->
                                                                        AssistChip(onClick = {}, label = { Text(c) })
                                                                    }
                                                                }
                                                            }
                                                            if (item.fullSentence.isNotBlank()) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(14.dp),
                                                                    color = scheme.surfaceContainerHigh.copy(alpha = 0.65f),
                                                                    modifier = Modifier.fillMaxWidth()
                                                                ) {
                                                                    Column(
                                                                        modifier = Modifier.padding(12.dp),
                                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                                    ) {
                                                                        Text(item.fullSentence, style = MaterialTheme.typography.bodyMedium)
                                                                        if (item.sentenceZh.isNotBlank()) {
                                                                            Text(
                                                                                item.sentenceZh,
                                                                                style = MaterialTheme.typography.labelMedium,
                                                                                color = scheme.onSurfaceVariant
                                                                            )
                                                                        }
                                                                        FilledTonalButton(
                                                                            onClick = { onSpeak(item.fullSentence, false) },
                                                                            shape = RoundedCornerShape(50),
                                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                                            modifier = Modifier.height(30.dp)
                                                                        ) {
                                                                            Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(14.dp))
                                                                            Spacer(Modifier.width(4.dp))
                                                                            Text("听例句", style = MaterialTheme.typography.labelSmall)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                // Standard Quiz Hero (Kana Reading / Blind Write / Vocab Choice / Cloze / Typing / Mini-Word)
                                                val heroText = when {
                                                    isRevealed && item.mode == RecallMode.L2_CONTEXT_CLOZE && item.fullSentence.isNotBlank() ->
                                                        item.fullSentence
                                                    isRevealed && item.mainDisplay.isBlank() ->
                                                        item.kanji.ifBlank { item.expectedAnswer }
                                                    else -> item.mainDisplay
                                                }
                                                if (heroText.isNotBlank()) {
                                                    Text(
                                                        text = heroText,
                                                        fontSize = when {
                                                            item.mode == RecallMode.L2_CONTEXT_CLOZE -> 20.sp
                                                            item.mode == RecallMode.L1_KANA_READING_CHOICE -> if (isRevealed) 38.sp else 54.sp
                                                            item.mode == RecallMode.KANA_MINI_WORD_DECODE -> 40.sp
                                                            item.mode == RecallMode.L3_KANA_BLIND_WRITE -> 34.sp
                                                            isRevealed -> 28.sp
                                                            else -> 34.sp
                                                        },
                                                        fontWeight = FontWeight.Bold,
                                                        textAlign = TextAlign.Center,
                                                        lineHeight = when {
                                                            item.mode == RecallMode.L1_KANA_READING_CHOICE && !isRevealed -> 60.sp
                                                            item.mode == RecallMode.KANA_MINI_WORD_DECODE -> 46.sp
                                                            else -> 32.sp
                                                        }
                                                    )
                                                }
                                                if (!isRevealed && item.promptSubtitle.isNotBlank()) {
                                                    Text(
                                                        text = item.promptSubtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = scheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                                // Audio button before reveal ONLY on modes where sound doesn't spoil the reading test!
                                                val allowPreRevealAudio = !isRevealed && (
                                                    item.mode == RecallMode.L3_KANA_BLIND_WRITE ||
                                                        item.mode == RecallMode.L2_VOCAB_AUDIO_CHOICE ||
                                                        item.mode == RecallMode.L1_KANA_CHOICE ||
                                                        (item.mode == RecallMode.KANA_MINI_WORD_DECODE && item.cardId.startsWith("mini_word_spell_"))
                                                    )
                                                if (allowPreRevealAudio) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        FilledTonalButton(
                                                            onClick = { triggerSpeakWithShadowingCue(item.speakText, false) },
                                                            shape = RoundedCornerShape(50),
                                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                            modifier = Modifier.height(34.dp)
                                                        ) {
                                                            Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(5.dp))
                                                            Text("听发音", style = MaterialTheme.typography.labelMedium)
                                                        }
                                                        FilledTonalButton(
                                                            onClick = { triggerSpeakWithShadowingCue(item.speakText, true) },
                                                            shape = RoundedCornerShape(50),
                                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                            modifier = Modifier.height(34.dp)
                                                        ) {
                                                            Icon(KotobaIcons.SlowSpeed, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text("慢速", style = MaterialTheme.typography.labelMedium)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    }

                                    // 4. Progressive 3-Level Hint Ladder (for Blind Write, hint trigger lives in fixed bottom bar; only show clue banner once requested!)
                                    if (!isRevealed && !item.mode.isIntroStage && item.mode != RecallMode.KANA_RULE_MICRO_CARD) {
                                        if (item.mode != RecallMode.L3_KANA_BLIND_WRITE || hintLevel > 0) {
                                            ProgressiveHintCard(
                                                item = item,
                                                personalNote = personalNote,
                                                hintLevel = hintLevel,
                                                showActionButton = item.mode != RecallMode.L3_KANA_BLIND_WRITE,
                                                onRequestNextHint = {
                                                    view.performLightTickHaptic()
                                                    if (hintLevel < 2) {
                                                        hintLevel += 1
                                                        if (hintLevel == 2 && (item.mode == RecallMode.L1_WORD_RECOGNITION || item.mode == RecallMode.KANA_MINI_WORD_DECODE)) {
                                                            onSpeak(item.speakText, true)
                                                        }
                                                    } else {
                                                        // 3rd tap reveals the answer cleanly
                                                        if (item.mode == RecallMode.L3_ACTIVE_TYPING) typedCorrect = false
                                                        isRevealed = true
                                                        onSpeak(item.speakText, false)
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    // 5. Mode-Specific Interaction Area
                                    when {
                                        // Stage 0 Kana Tracing Pad (196dp square so entire screen fits without scrolling!)
                                        item.mode == RecallMode.L0_KANA_INTRO_TRACE -> {
                                            Surface(
                                                shape = atmosphere.cardShape,
                                                color = cardSurface,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                KanaDrawingPad(
                                                    kanaChar = item.mainDisplay,
                                                    strokeGuideSpec = item.strokeGuideSpec,
                                                    mode = DrawingPadMode.TRACING,
                                                    originKanji = item.originKanji,
                                                    clearNonce = padClearNonce,
                                                    maxPadSize = 196.dp,
                                                    autoLockOnComplete = true,
                                                    onDrawingInteractionChanged = { isDrawingActive = it },
                                                    onStrokeCountChanged = { written, target ->
                                                        tracedStrokeCount = written
                                                        tracedTargetStrokeCount = target
                                                    },
                                                    modifier = Modifier.padding(12.dp)
                                                )
                                            }
                                        }

                                        // Stage 3 Kana Blind Write -> Reveal Overlay Self-Check!
                                        // Action button is pinned in fixed bottom bar so ZERO scrolling is needed!
                                        item.mode == RecallMode.L3_KANA_BLIND_WRITE -> {
                                            val padMode = when {
                                                !isRevealed -> DrawingPadMode.BLIND_WRITE
                                                blindWriteTracingRetry -> DrawingPadMode.TRACING
                                                else -> DrawingPadMode.REVEAL_COMPARE
                                            }
                                            Surface(
                                                shape = atmosphere.cardShape,
                                                color = cardSurface,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                KanaDrawingPad(
                                                    kanaChar = item.expectedAnswer,
                                                    strokeGuideSpec = item.strokeGuideSpec,
                                                    mode = padMode,
                                                    originKanji = item.originKanji,
                                                    blindHintLevel = hintLevel,
                                                    clearNonce = padClearNonce,
                                                    maxPadSize = 216.dp,
                                                    autoLockOnComplete = true,
                                                    onDrawingInteractionChanged = { isDrawingActive = it },
                                                    onStrokeCountChanged = { written, target ->
                                                        tracedStrokeCount = written
                                                        tracedTargetStrokeCount = target
                                                    },
                                                    modifier = Modifier.padding(12.dp)
                                                )
                                            }
                                        }

                                        // 2×2 Grid Choices for Kana Choice / Kana Reading / Confusable Kana
                                        item.mode == RecallMode.L1_KANA_CHOICE ||
                                            item.mode == RecallMode.L1_KANA_READING_CHOICE ||
                                            item.mode == RecallMode.L4_KANA_CONFUSABLE_DRILL -> {
                                            item.choices.chunked(2).forEach { rowChoices ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    rowChoices.forEach { choice ->
                                                        val isRight = choice == item.expectedAnswer
                                                        val isPicked = choice == selectedChoice
                                                        val choiceInteraction = remember { MutableInteractionSource() }
                                                        val containerColor = when {
                                                            !isRevealed -> cardSurface
                                                            isRight -> correctContainer
                                                            isPicked && !isRight -> wrongContainer
                                                            else -> scheme.surfaceContainerHigh
                                                        }
                                                        val contentColor = when {
                                                            !isRevealed -> scheme.onSurface
                                                            isRight -> correctContent
                                                            isPicked && !isRight -> wrongContent
                                                            else -> scheme.onSurfaceVariant.copy(alpha = 0.55f)
                                                        }
                                                        Surface(
                                                            onClick = {
                                                                if (!isRevealed) {
                                                                    if (isRight) view.performConfirmHaptic() else view.performRejectHaptic()
                                                                    selectedChoice = choice
                                                                    isRevealed = true
                                                                    triggerSpeakWithShadowingCue(item.speakText, false)
                                                                }
                                                            },
                                                            interactionSource = choiceInteraction,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .m3ExpressivePress(choiceInteraction, pressedScale = 0.96f)
                                                                .graphicsLayer {
                                                                    alpha = if (isRevealed && !isRight && !isPicked) 0.58f else 1f
                                                                },
                                                            shape = atmosphere.cardShape,
                                                            color = containerColor,
                                                            contentColor = contentColor
                                                        ) {
                                                            Box(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Text(
                                                                    text = choice,
                                                                    fontSize = 24.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    textAlign = TextAlign.Center,
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(vertical = 15.dp, horizontal = 14.dp)
                                                                )
                                                                if (isRevealed && (isRight || isPicked)) {
                                                                    Icon(
                                                                        imageVector = if (isRight) Icons.Rounded.Check else Icons.Rounded.Close,
                                                                        contentDescription = null,
                                                                        tint = if (isRight) correctBorder else wrongBorder,
                                                                        modifier = Modifier
                                                                            .align(Alignment.CenterEnd)
                                                                            .padding(end = 12.dp)
                                                                            .size(20.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Vertical Segmented 4-Choice for Vocab Meaning / Reading / Audio / Cloze / Confusable / Mini-Word
                                        item.mode.isObjectiveChoice && item.choices.isNotEmpty() -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                item.choices.forEachIndexed { choiceIdx, choice ->
                                                    val isRight = choice == item.expectedAnswer
                                                    val isPicked = choice == selectedChoice
                                                    val choiceInteraction = remember { MutableInteractionSource() }
                                                    val containerColor = when {
                                                        !isRevealed -> cardSurface
                                                        isRight -> correctContainer
                                                        isPicked && !isRight -> wrongContainer
                                                        else -> scheme.surfaceContainerHigh
                                                    }
                                                    val contentColor = when {
                                                        !isRevealed -> scheme.onSurface
                                                        isRight -> correctContent
                                                        isPicked && !isRight -> wrongContent
                                                        else -> scheme.onSurfaceVariant.copy(alpha = 0.55f)
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            if (!isRevealed) {
                                                                if (isRight) view.performConfirmHaptic() else view.performRejectHaptic()
                                                                selectedChoice = choice
                                                                isRevealed = true
                                                                triggerSpeakWithShadowingCue(item.speakText, false)
                                                            }
                                                        },
                                                        interactionSource = choiceInteraction,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .m3ExpressivePress(choiceInteraction, pressedScale = 0.98f)
                                                            .graphicsLayer {
                                                                alpha = if (isRevealed && !isRight && !isPicked) 0.58f else 1f
                                                            },
                                                        shape = m3SegmentedShape(choiceIdx, item.choices.size, outerCorner = 22.dp, innerCorner = 5.dp),
                                                        color = containerColor,
                                                        contentColor = contentColor
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = choice,
                                                                fontSize = when (item.mode) {
                                                                    RecallMode.KANA_MINI_WORD_DECODE -> 19.sp
                                                                    RecallMode.L1_VOCAB_READING_CHOICE, RecallMode.L2_CONTEXT_CLOZE -> 18.sp
                                                                    else -> 15.sp
                                                                },
                                                                fontWeight = FontWeight.SemiBold,
                                                                textAlign = TextAlign.Center,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(vertical = 13.dp, horizontal = 38.dp)
                                                            )
                                                            if (isRevealed && (isRight || isPicked)) {
                                                                Icon(
                                                                    imageVector = if (isRight) Icons.Rounded.Check else Icons.Rounded.Close,
                                                                    contentDescription = null,
                                                                    tint = if (isRight) correctBorder else wrongBorder,
                                                                    modifier = Modifier
                                                                        .align(Alignment.CenterEnd)
                                                                        .padding(end = 14.dp)
                                                                        .size(20.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Tier 4 Active Typing Production
                                        item.mode == RecallMode.L3_ACTIVE_TYPING -> {
                                            if (!isRevealed) {
                                                val submitTyping = {
                                                    if (!isRevealed) {
                                                        val ok = recallEngine.checkTypedAnswer(typedInput, item)
                                                        if (ok) view.performConfirmHaptic() else view.performRejectHaptic()
                                                        typedCorrect = ok
                                                        isRevealed = true
                                                        triggerSpeakWithShadowingCue(item.speakText, false)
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
                                                val checkInteraction = remember { MutableInteractionSource() }
                                                val revealInteraction = remember { MutableInteractionSource() }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Surface(
                                                        onClick = { submitTyping() },
                                                        interactionSource = checkInteraction,
                                                        shape = rememberM3HorizontalMorphingShape(0, 2, checkInteraction, outerCorner = 24.dp, innerCorner = 6.dp),
                                                        color = scheme.primary,
                                                        contentColor = scheme.onPrimary,
                                                        modifier = Modifier
                                                            .weight(1.3f)
                                                            .height(48.dp)
                                                            .m3ExpressivePress(checkInteraction, pressedScale = 0.97f)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text("核对拼写", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                                                        }
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            view.performLightTickHaptic()
                                                            typedCorrect = false
                                                            isRevealed = true
                                                            triggerSpeakWithShadowingCue(item.speakText, false)
                                                        },
                                                        interactionSource = revealInteraction,
                                                        shape = rememberM3HorizontalMorphingShape(1, 2, revealInteraction, outerCorner = 24.dp, innerCorner = 6.dp),
                                                        color = scheme.surfaceContainerHigh,
                                                        contentColor = scheme.onSurface,
                                                        modifier = Modifier
                                                            .weight(0.8f)
                                                            .height(48.dp)
                                                            .m3ExpressivePress(revealInteraction, pressedScale = 0.97f)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text("看答案", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // 6. Post-Reveal Breakdown Card (for Quiz / Typing / Blind-Write cards; NOT intro or rule cards)
                                    AnimatedVisibility(
                                        visible = isRevealed && !item.mode.isIntroStage && item.mode != RecallMode.KANA_RULE_MICRO_CARD,
                                        enter = fadeIn(tween(220)) + expandVertically(tween(260)),
                                        exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
                                    ) {
                                        Surface(
                                            shape = atmosphere.cardShape,
                                            color = cardSurface,
                                            contentColor = scheme.onSurface,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (objectiveResult != null) {
                                                    val resText = when {
                                                        item.mode == RecallMode.L3_ACTIVE_TYPING ->
                                                            if (objectiveResult) "✓ 拼写准确！" else "✗ 标准读音：${item.reading} (${item.romaji})"
                                                        objectiveResult -> "✓ 回答正确！"
                                                        else -> "✗ 答错了 · 正确答案：${item.expectedAnswer}"
                                                    }
                                                    Text(
                                                        text = resText,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (objectiveResult) correctBorder else wrongBorder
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
                                                                color = scheme.primary
                                                            )
                                                        }
                                                    }
                                                }

                                                Text(
                                                    text = "${item.kanji} — ${item.meaningZh}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )

                                                // Confusable Twins Comparison Mnemonic Card (专治 ぬ/め/ね, シ/ツ/ソ/ン!)
                                                if (item.confusableDiffHint.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = scheme.tertiaryContainer.copy(alpha = 0.7f),
                                                        contentColor = scheme.onTertiaryContainer,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            text = "易混辨析：${item.confusableDiffHint}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                        )
                                                    }
                                                }

                                                // Audio & Shadowing Toolbar
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = { triggerSpeakWithShadowingCue(item.speakText, false) },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(32.dp)
                                                    ) {
                                                        Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("常速", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                    FilledTonalButton(
                                                        onClick = { triggerSpeakWithShadowingCue(item.speakText, true) },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(32.dp)
                                                    ) {
                                                        Icon(KotobaIcons.SlowSpeed, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("慢速 0.7x", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                    if (item.fullSentence.isNotBlank()) {
                                                        FilledTonalButton(
                                                            onClick = { triggerSpeakWithShadowingCue(item.fullSentence, false) },
                                                            shape = RoundedCornerShape(50),
                                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                            modifier = Modifier.height(32.dp)
                                                        ) {
                                                            Icon(KotobaIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text("读例句", style = MaterialTheme.typography.labelMedium)
                                                        }
                                                    }
                                                    // Quick 1-tap trace correction for missed Kana choice!
                                                    if ((item.cardType == "KANA" || item.cardType == "KANA_KATA") &&
                                                        item.mode != RecallMode.L3_KANA_BLIND_WRITE &&
                                                        objectiveResult == false
                                                    ) {
                                                        FilledTonalButton(
                                                            onClick = {
                                                                view.performLightTickHaptic()
                                                                showExtraTracePad = !showExtraTracePad
                                                            },
                                                            shape = RoundedCornerShape(50),
                                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                            modifier = Modifier.height(32.dp)
                                                        ) {
                                                            Text(
                                                                text = if (showExtraTracePad) "收起补描" else "顺手补描 1 遍",
                                                                style = MaterialTheme.typography.labelMedium
                                                            )
                                                        }
                                                    }
                                                }

                                                if (showShadowingPulse) {
                                                    Text(
                                                        text = "跟着小声念一遍，把声音刻进耳朵里",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = scheme.tertiary
                                                    )
                                                }

                                                // Optional inline quick-trace pad when user missed a Kana choice
                                                AnimatedVisibility(visible = showExtraTracePad) {
                                                    val traceSym = if (item.isKatakanaTarget) item.kanaKatakana else item.kanaHiragana
                                                    KanaDrawingPad(
                                                        kanaChar = traceSym.ifBlank { item.expectedAnswer },
                                                        strokeGuideSpec = item.strokeGuideSpec,
                                                        mode = DrawingPadMode.TRACING,
                                                        originKanji = item.originKanji,
                                                        autoLockOnComplete = true,
                                                        onDrawingInteractionChanged = { isDrawingActive = it },
                                                        modifier = Modifier.padding(top = 4.dp)
                                                    )
                                                }

                                                if (item.kanjiFamilyHints.isNotEmpty()) {
                                                    item.kanjiFamilyHints.forEach { familyLine ->
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = scheme.secondaryContainer.copy(alpha = 0.55f),
                                                            contentColor = scheme.onSecondaryContainer,
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Text(
                                                                text = familyLine,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                            )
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
                                                        color = scheme.onSurfaceVariant
                                                    )
                                                }

                                                if (item.memoryHint.isNotBlank()) {
                                                    Text(
                                                        text = "记忆提示：${item.memoryHint}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = scheme.primary
                                                    )
                                                }

                                                if (!item.isEphemeralCard) {
                                                    PersonalMemoryNotePill(
                                                        note = personalNote,
                                                        onClick = {
                                                            editingNoteCard = noteKeyFor(item) to item.kanji.ifBlank { item.reading }
                                                            editingNoteDraft = personalNote
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Floating Swipe Direction Indicators (now works smoothly across ALL revealed modes!)
                            if (swipeEnabled) {
                                val leftAlpha = ((-dragFraction).coerceAtLeast(0f) * 1.3f).coerceIn(0f, 0.96f)
                                val rightAlpha = (dragFraction.coerceAtLeast(0f) * 1.3f).coerceIn(0f, 0.96f)
                                val upAlpha = if (upSwipeEnabled) (upDragFraction * 1.3f).coerceIn(0f, 0.96f) else 0f

                                val isWrongOutcome = objectiveResult == false
                                val leftLabel = when {
                                    item.isEphemeralCard -> "← 继续下一题"
                                    item.mode.isIntroStage -> "← 记一下，等会考我"
                                    item.acquisitionStage > 0 -> if (isWrongOutcome) "← 看明白了 · 2题后再考" else "← 过关 · 下一题"
                                    isWrongOutcome -> "← 3题后回炉巩固"
                                    else -> "← 记住了 · 下一题"
                                }
                                val rightLabel = when {
                                    item.isEphemeralCard -> "继续下一题 →"
                                    item.mode.isIntroStage -> "记一下，等会考我 →"
                                    item.acquisitionStage > 0 -> if (isWrongOutcome) "2题后再考我 →" else "过关 · 下一题 →"
                                    else -> "没记住 · 3题后回炉 →"
                                }
                                val upLabel = if (item.mode.isIntroStage) {
                                    "↑ 我早就会了 · 1秒验真跳过"
                                } else {
                                    "↑ 太简单 · ${cardEasyInterval}后再复习"
                                }

                                if (upAlpha > 0.14f && upAlpha >= leftAlpha && upAlpha >= rightAlpha) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = scheme.tertiary.copy(alpha = upAlpha),
                                        contentColor = scheme.onTertiary,
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 44.dp)
                                    ) {
                                        Text(
                                            text = upLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                    }
                                } else if (leftAlpha > 0.14f) {
                                    val badgeBg = if (isWrongOutcome && !item.isEphemeralCard) wrongBorder else correctBorder
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = badgeBg.copy(alpha = leftAlpha),
                                        contentColor = Color.White,
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 44.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (!isWrongOutcome || item.isEphemeralCard) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                            Text(leftLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else if (rightAlpha > 0.14f) {
                                    val rightBg = when {
                                        item.isEphemeralCard || item.mode.isIntroStage || (item.acquisitionStage > 0 && !isWrongOutcome) -> correctBorder
                                        else -> wrongBorder
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = rightBg.copy(alpha = rightAlpha),
                                        contentColor = Color.White,
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 44.dp)
                                    ) {
                                        Text(
                                            text = rightLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== BOTTOM ACTION BAR (Always Pinned — ZERO scrolling to reach Blind-Write CTA!) ====================
                AnimatedVisibility(
                    visible = activeItem != null && (isRevealed || activeItem.mode == RecallMode.L3_KANA_BLIND_WRITE),
                    enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(130)) + shrinkVertically(tween(160))
                ) {
                    activeItem?.let { item ->
                        val objectiveResult: Boolean? = when {
                            item.mode.isObjectiveChoice -> selectedChoice?.let { it == item.expectedAnswer }
                            item.mode == RecallMode.L3_ACTIVE_TYPING -> typedCorrect
                            else -> null
                        }
                        val isRegularFsrsReview = !item.mode.isIntroStage &&
                            !item.isEphemeralCard &&
                            item.acquisitionStage == 0
                        val bottomSwipeEnabled = isRevealed && !isSwipingOut
                        val bottomUpEnabled = bottomSwipeEnabled && (
                            item.mode.isIntroStage || (isRegularFsrsReview && objectiveResult != false)
                            )

                        val latestBottomItem by rememberUpdatedState(item)
                        val latestBottomObjResult by rememberUpdatedState(objectiveResult)
                        val latestBottomSwipeEnabled by rememberUpdatedState(bottomSwipeEnabled)
                        val latestBottomUpEnabled by rememberUpdatedState(bottomUpEnabled)
                        val latestBottomSwipingOut by rememberUpdatedState(isSwipingOut)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(stepTick) {
                                    // Unified Left / Right / Up swipe directly on the Bottom Action Bar & gesture pill!
                                    // Phase 1 (Main) lets quick taps (< 10dp) trigger buttons normally;
                                    // Phase 2 (Initial) locks axis, cancels button press, and drives live card translation 1:1.
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        if (!latestBottomSwipeEnabled || latestBottomSwipingOut) return@awaitEachGesture

                                        val velocityTracker = VelocityTracker()
                                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                                        var lastPos = down.position
                                        var totalDx = 0f
                                        var totalDy = 0f
                                        var lockedAxis = BottomDragAxis.NONE

                                        while (lockedAxis == BottomDragAxis.NONE) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                                            if (!change.pressed) return@awaitEachGesture
                                            if (!latestBottomSwipeEnabled || latestBottomSwipingOut) return@awaitEachGesture

                                            val delta = change.position - lastPos
                                            lastPos = change.position
                                            totalDx += delta.x
                                            totalDy += delta.y
                                            velocityTracker.addPosition(change.uptimeMillis, change.position)

                                            val absDx = kotlin.math.abs(totalDx)
                                            val absDy = kotlin.math.abs(totalDy)
                                            when {
                                                absDx >= horizontalSlopPx && absDx >= absDy * 1.1f -> {
                                                    lockedAxis = BottomDragAxis.HORIZONTAL
                                                    change.consume()
                                                }
                                                latestBottomUpEnabled && totalDy <= -12.dp.toPx() && absDy > absDx * 1.1f -> {
                                                    lockedAxis = BottomDragAxis.UP
                                                    change.consume()
                                                }
                                                totalDy >= verticalSlopPx && absDy > absDx -> {
                                                    return@awaitEachGesture
                                                }
                                            }
                                        }

                                        try {
                                            if (lockedAxis == BottomDragAxis.HORIZONTAL) {
                                                var liveX = totalDx
                                                scope.launch { bottomDragX.snapTo(liveX) }
                                                while (true) {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!change.pressed) {
                                                        change.consume()
                                                        break
                                                    }
                                                    val delta = change.position - lastPos
                                                    lastPos = change.position
                                                    liveX += delta.x
                                                    change.consume()
                                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                    val snapTarget = liveX
                                                    scope.launch { bottomDragX.snapTo(snapTarget) }
                                                }
                                                if (latestBottomSwipingOut) {
                                                    scope.launch { bottomDragX.snapTo(0f) }
                                                    return@awaitEachGesture
                                                }
                                                val vx = velocityTracker.calculateVelocity().x
                                                val commitLeft = liveX <= -swipeThresholdPx ||
                                                    (vx <= -swipeVelocityThresholdPx && liveX <= -swipeMinTravelPx)
                                                val commitRight = liveX >= swipeThresholdPx ||
                                                    (vx >= swipeVelocityThresholdPx && liveX >= swipeMinTravelPx)
                                                val curItem = latestBottomItem
                                                when {
                                                    commitLeft -> pendingButtonSwipe = PendingSwipeCommit(
                                                        leftSwipeActionFor(curItem, latestBottomObjResult),
                                                        SwipeFlyDirection.LEFT,
                                                        vx
                                                    )
                                                    commitRight -> pendingButtonSwipe = PendingSwipeCommit(
                                                        rightSwipeActionFor(curItem),
                                                        SwipeFlyDirection.RIGHT,
                                                        vx
                                                    )
                                                    else -> scope.launch {
                                                        bottomDragX.animateTo(0f, KotobaMotion.swipeCancelSpring(), initialVelocity = vx * 0.25f)
                                                    }
                                                }
                                            } else {
                                                var liveY = totalDy.coerceAtMost(0f)
                                                scope.launch { bottomDragUp.snapTo(liveY) }
                                                while (true) {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!change.pressed) {
                                                        change.consume()
                                                        break
                                                    }
                                                    val delta = change.position - lastPos
                                                    lastPos = change.position
                                                    liveY = (liveY + delta.y).coerceAtMost(0f)
                                                    change.consume()
                                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                    val snapTarget = liveY
                                                    scope.launch { bottomDragUp.snapTo(snapTarget) }
                                                }
                                                if (latestBottomSwipingOut) {
                                                    scope.launch { bottomDragUp.snapTo(0f) }
                                                    return@awaitEachGesture
                                                }
                                                val vy = velocityTracker.calculateVelocity().y
                                                val commitUp = liveY <= -swipeUpThresholdPx ||
                                                    (vy <= -swipeUpVelocityThresholdPx && liveY <= -swipeMinTravelPx)
                                                if (commitUp) {
                                                    pendingButtonSwipe = PendingSwipeCommit(
                                                        upSwipeActionFor(latestBottomItem),
                                                        SwipeFlyDirection.UP,
                                                        vy
                                                    )
                                                } else {
                                                    scope.launch {
                                                        bottomDragUp.animateTo(0f, KotobaMotion.swipeCancelSpring(), initialVelocity = vy * 0.2f)
                                                    }
                                                }
                                            }
                                        } catch (_: CancellationException) {
                                            if (!latestBottomSwipingOut) {
                                                scope.launch {
                                                    bottomDragX.animateTo(0f, KotobaMotion.swipeCancelSpring())
                                                    bottomDragUp.animateTo(0f, KotobaMotion.swipeCancelSpring())
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                        when {
                            // 0. Unrevealed Blind-Write: Pinned Hint + "写好了 · 叠字核对" bar right at thumb height!
                            !isRevealed && item.mode == RecallMode.L3_KANA_BLIND_WRITE -> {
                                val hintInteraction = remember { MutableInteractionSource() }
                                val checkInteraction = remember { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = {
                                            view.performLightTickHaptic()
                                            if (hintLevel < 2) {
                                                hintLevel += 1
                                            } else {
                                                isRevealed = true
                                                onSpeak(item.speakText, false)
                                            }
                                        },
                                        interactionSource = hintInteraction,
                                        shape = rememberM3HorizontalMorphingShape(0, 2, hintInteraction, outerCorner = 24.dp, innerCorner = 6.dp),
                                        color = scheme.surfaceContainerHigh,
                                        contentColor = scheme.onSurface,
                                        modifier = Modifier
                                            .weight(0.72f)
                                            .height(48.dp)
                                            .m3ExpressivePress(hintInteraction, pressedScale = 0.97f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = when (hintLevel) {
                                                    0 -> "给点提示"
                                                    1 -> "看淡轮廓"
                                                    else -> "看答案"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            view.performConfirmHaptic()
                                            isRevealed = true
                                            onSpeak(item.speakText, false)
                                        },
                                        interactionSource = checkInteraction,
                                        shape = rememberM3HorizontalMorphingShape(1, 2, checkInteraction, outerCorner = 24.dp, innerCorner = 6.dp),
                                        color = scheme.primary,
                                        contentColor = scheme.onPrimary,
                                        modifier = Modifier
                                            .weight(1.38f)
                                            .height(48.dp)
                                            .m3ExpressivePress(checkInteraction, pressedScale = 0.97f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (tracedStrokeCount > 0) "写好了 · 叠字核对" else "查看标准字形",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // 1. Ephemeral Cards (5-second Rule Micro-Card, Celebratory Mini-Word, 30s Triplet)
                            item.isEphemeralCard -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = scheme.surfaceContainerHigh.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = "← 左右滑动均可快速切换下一题 →",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                            maxLines = 1
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            pendingButtonSwipe = PendingSwipeCommit(SwipeCommitAction.EPHEMERAL_ADVANCE, SwipeFlyDirection.LEFT)
                                        },
                                        shape = RoundedCornerShape(24.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                item.mode == RecallMode.KANA_RULE_MICRO_CARD -> "懂了，开始练习 →"
                                                objectiveResult == false -> "看明白了，继续 →"
                                                else -> "太棒了，继续 →"
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // 2. Stage 0 Intro (VOCAB_INTRO or L0_KANA_INTRO_TRACE) — supports ← swipe learn & ↑ swipe skip!
                            item.mode.isIntroStage -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = scheme.surfaceContainerHigh.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = "← 左滑记下稍后考  ｜  ↑ 上滑验真跳过",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                            maxLines = 1
                                        )
                                    }
                                    val primaryInteraction = remember { MutableInteractionSource() }
                                    Surface(
                                        onClick = {
                                            pendingButtonSwipe = PendingSwipeCommit(SwipeCommitAction.INTRO_LEARN, SwipeFlyDirection.LEFT)
                                        },
                                        interactionSource = primaryInteraction,
                                        shape = rememberM3MorphingShape(primaryInteraction, baseCorner = 24.dp, pressedCorner = 14.dp),
                                        color = scheme.primary,
                                        contentColor = scheme.onPrimary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .m3ExpressivePress(primaryInteraction, pressedScale = 0.98f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (item.mode == RecallMode.L0_KANA_INTRO_TRACE) {
                                                    if (tracedStrokeCount > 0) "描好了，等会考我 →" else "先记住（单手跳过描红）→"
                                                } else {
                                                    "记一下，等会考我 →"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            pendingButtonSwipe = PendingSwipeCommit(SwipeCommitAction.INTRO_SKIP_VERIFY, SwipeFlyDirection.UP)
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = Color.Transparent,
                                        contentColor = scheme.onSurfaceVariant
                                    ) {
                                        Text(
                                            text = "↑ 我早就会了 · 1秒验真跳过",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            // 3. Intra-Session Acquisition Quiz (R1 / R2 / Skip Gate)
                            item.acquisitionStage > 0 -> {
                                val passed = objectiveResult == true
                                val nextInteraction = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = scheme.surfaceContainerHigh.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = if (passed) "← 左右滑动均可继续下一题 →" else "← 左右滑动 · 2题后再巩固 →",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                            maxLines = 1
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            pendingButtonSwipe = PendingSwipeCommit(
                                                SwipeCommitAction.ACQUISITION_ADVANCE,
                                                if (passed) SwipeFlyDirection.LEFT else SwipeFlyDirection.RIGHT
                                            )
                                        },
                                        interactionSource = nextInteraction,
                                        shape = rememberM3MorphingShape(nextInteraction, baseCorner = 24.dp, pressedCorner = 14.dp),
                                        color = if (passed) scheme.primary else wrongContainer,
                                        contentColor = if (passed) scheme.onPrimary else wrongContent,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .m3ExpressivePress(nextInteraction, pressedScale = 0.98f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = when {
                                                    item.acquisitionStage == 99 && passed -> "验真通过 · 4天后再见 →"
                                                    item.acquisitionStage == 99 -> "没关系，排入本轮轻松学 →"
                                                    passed && item.followUpR2 != null -> "词义过关 · 继续 →"
                                                    passed -> "本轮通关 · 明天隔夜巩固 →"
                                                    else -> "看明白了 · 2题后再考我 →"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // 4. Objective Review Card Answered WRONG -> Lock out GOOD/EASY, still allow smooth swipe to retry!
                            objectiveResult == false -> {
                                val retryInteraction = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = scheme.surfaceContainerHigh.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = "← 左右滑动 · 3题后回炉巩固 →",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                            maxLines = 1
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            pendingButtonSwipe = PendingSwipeCommit(SwipeCommitAction.REVIEW_AGAIN, SwipeFlyDirection.RIGHT)
                                        },
                                        interactionSource = retryInteraction,
                                        shape = rememberM3MorphingShape(retryInteraction, baseCorner = 24.dp, pressedCorner = 14.dp),
                                        color = wrongContainer,
                                        contentColor = wrongContent,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .m3ExpressivePress(retryInteraction, pressedScale = 0.98f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "继续 · 3题后回炉巩固",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // 5. Blind-Write Self-Check OR Regular Review Answered CORRECTLY
                            else -> {
                                val ratingPreviews = remember(item, targetRetention) {
                                    fsrsScheduler.previewAllRatings(item.fsrsCard, System.currentTimeMillis(), targetRetention)
                                }
                                val goodInterval = ratingPreviews[ReviewRating.GOOD]?.intervalLabel ?: "1天"
                                val hardInterval = ratingPreviews[ReviewRating.HARD]?.intervalLabel ?: "12小时"
                                val easyInterval = ratingPreviews[ReviewRating.EASY]?.intervalLabel ?: "4天"

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = scheme.surfaceContainerHigh.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = "← 左滑记住  ｜  ↑ 上滑太简单  ｜  右滑重练 →",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    val goodInteraction = remember { MutableInteractionSource() }
                                    val hardInteraction = remember { MutableInteractionSource() }
                                    val againInteraction = remember { MutableInteractionSource() }
                                    val goodShape = rememberM3HorizontalMorphingShape(0, 3, goodInteraction, outerCorner = 24.dp, innerCorner = 6.dp)
                                    val hardShape = rememberM3HorizontalMorphingShape(1, 3, hardInteraction, outerCorner = 24.dp, innerCorner = 6.dp)
                                    val againShape = rememberM3HorizontalMorphingShape(2, 3, againInteraction, outerCorner = 24.dp, innerCorner = 6.dp)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = { pendingButtonSwipe = PendingSwipeCommit(SwipeCommitAction.REVIEW_GOOD, SwipeFlyDirection.LEFT) },
                                            interactionSource = goodInteraction,
                                            shape = goodShape,
                                            color = scheme.primary,
                                            contentColor = scheme.onPrimary,
                                            modifier = Modifier
                                                .weight(1.35f)
                                                .height(48.dp)
                                                .m3ExpressivePress(goodInteraction, pressedScale = 0.97f)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (item.mode == RecallMode.L3_KANA_BLIND_WRITE) "写对了 · $goodInterval" else "记住了 · $goodInterval",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = { submitReviewRating(item, ReviewRating.HARD) },
                                            interactionSource = hardInteraction,
                                            shape = hardShape,
                                            color = scheme.secondaryContainer,
                                            contentColor = scheme.onSecondaryContainer,
                                            modifier = Modifier
                                                .weight(0.85f)
                                                .height(48.dp)
                                                .m3ExpressivePress(hardInteraction, pressedScale = 0.97f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "有点模糊 · $hardInterval",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                if (item.mode == RecallMode.L3_KANA_BLIND_WRITE && !blindWriteTracingRetry) {
                                                    // First tap switches pad to trace-once correction right in place!
                                                    view.performRejectHaptic()
                                                    tracedStrokeCount = 0
                                                    blindWriteTracingRetry = true
                                                    padClearNonce += 1
                                                    bannerMessage = "在上方顺手补描 1 遍，描完可直接右滑回炉"
                                                } else {
                                                    pendingButtonSwipe = PendingSwipeCommit(SwipeCommitAction.REVIEW_AGAIN, SwipeFlyDirection.RIGHT)
                                                }
                                            },
                                            interactionSource = againInteraction,
                                            shape = againShape,
                                            color = wrongContainer,
                                            contentColor = wrongContent,
                                            modifier = Modifier
                                                .weight(0.85f)
                                                .height(48.dp)
                                                .m3ExpressivePress(againInteraction, pressedScale = 0.97f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = when {
                                                        item.mode == RecallMode.L3_KANA_BLIND_WRITE && !blindWriteTracingRetry -> "写错了·描1遍"
                                                        item.mode == RecallMode.L3_KANA_BLIND_WRITE -> "回炉巩固"
                                                        else -> "重练"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        onClick = { pendingButtonSwipe = PendingSwipeCommit(SwipeCommitAction.REVIEW_EASY, SwipeFlyDirection.UP) },
                                        shape = RoundedCornerShape(50),
                                        color = Color.Transparent,
                                        contentColor = scheme.onSurfaceVariant
                                    ) {
                                        Text(
                                            text = "↑ 太简单 · ${easyInterval}后再复习",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }

    // Custom Sticky Note Editor ("我的土味记忆梗")
    editingNoteCard?.let { (cardKey, displayLabel) ->
        AlertDialog(
            onDismissRequest = { editingNoteCard = null },
            title = { Text("给「$displayLabel」贴个我的记忆梗") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "自己编的谐音、画面或土味梗最难忘！下次卡壳点「给点提示」会第一时间弹出来。",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = editingNoteDraft,
                        onValueChange = { editingNoteDraft = it },
                        placeholder = { Text("例如：ち像数字5，5块钱吃(chi)个包子") },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        view.performConfirmHaptic()
                        onSaveMemoryNote(cardKey, editingNoteDraft)
                        editingNoteCard = null
                    }
                ) { Text("保存便利贴") }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteCard = null }) { Text("取消") }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("暂离本轮学习？") },
            text = {
                Text("已通关的卡片进度均已自动写入离线 FSRS-5 记忆曲线，随时可以回来继续。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        onClose()
                    }
                ) { Text("退出") }
            },
            dismissButton = {
                Button(onClick = { showExitConfirm = false }) { Text("继续学习") }
            }
        )
    }
}

@Composable
private fun PulsingAudioHeroButton(
    label: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "audioPulse")
    val scale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "speakerScale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
            modifier = Modifier
                .size(76.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = KotobaIcons.VolumeUp,
                    contentDescription = label,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.primary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PersonalMemoryNotePill(
    note: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val hasNote = note.isNotBlank()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (hasNote) scheme.tertiaryContainer.copy(alpha = 0.78f) else scheme.surfaceContainerHigh.copy(alpha = 0.7f),
        contentColor = if (hasNote) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
        border = if (hasNote) BorderStroke(1.dp, scheme.tertiary.copy(alpha = 0.35f)) else null
    ) {
        Text(
            text = if (hasNote) "我的记忆梗：$note（点此编辑）" else "+ 贴一条我的记忆梗（自编梗最难忘）",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (hasNote) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ProgressiveHintCard(
    item: RecallItem,
    personalNote: String,
    hintLevel: Int,
    showActionButton: Boolean = true,
    onRequestNextHint: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    val level1Text = buildString {
        if (item.mode == RecallMode.KANA_MINI_WORD_DECODE) {
            val parts = item.romaji.split("·").map { it.trim() }.filter { it.isNotEmpty() }
            val firstChar = item.reading.take(1)
            val firstRomaji = parts.firstOrNull().orEmpty()
            if (item.cardId.startsWith("mini_word_spell_")) {
                append("首字平假名是「$firstChar」（$firstRomaji），对照后续每个音挑出正确拼写")
            } else {
                append("第一个假名「$firstChar」读作「$firstRomaji」，接着往后一格格拼读！")
            }
        } else if (personalNote.isNotBlank()) {
            append("我的记忆梗：$personalNote")
        } else if (item.originKanji.isNotBlank()) {
            append("源汉字「${item.originKanji}」")
            if (item.memoryHint.isNotBlank()) append(" · ${item.memoryHint}")
        } else if (item.memoryHint.isNotBlank()) {
            append("记忆线索：${item.memoryHint}")
        } else if (item.kanjiFamilyHints.isNotEmpty()) {
            append(item.kanjiFamilyHints.first())
        } else if (item.posLabel.isNotBlank()) {
            append("词性提示：${item.posLabel}")
        } else {
            append("试着先在脑中回想声音或画面")
        }
    }

    val level2Text = when (item.mode) {
        RecallMode.KANA_MINI_WORD_DECODE -> {
            val parts = item.romaji.split("·").map { it.trim() }.filter { it.isNotEmpty() }
            val halfCount = (parts.size / 2).coerceAtLeast(1)
            if (item.cardId.startsWith("mini_word_spell_")) {
                "已为你慢速播报整词！前半拼写：${item.reading.take(halfCount)}…"
            } else {
                "已为你慢速播报整词！前半读音：${parts.take(halfCount).joinToString(" · ")} · …"
            }
        }
        RecallMode.L1_KANA_CHOICE, RecallMode.L4_KANA_CONFUSABLE_DRILL ->
            "罗马音提示：${item.romaji}（静音场景可直接对照）"
        RecallMode.L1_KANA_READING_CHOICE ->
            "首字母线索：${item.romaji.take(1)}… · 例词 ${item.sampleWordText.ifBlank { item.kanaHiragana }}"
        RecallMode.L3_KANA_BLIND_WRITE ->
            "画板已点亮淡字轮廓！照着起笔顺手写出来"
        RecallMode.L1_VOCAB_READING_CHOICE ->
            "首假名线索：「${item.reading.take(1)}…」 · 意思：${item.meaningZh}"
        RecallMode.L2_VOCAB_AUDIO_CHOICE ->
            "词形线索：${item.kanji}（${item.reading}）"
        RecallMode.L3_ACTIVE_TYPING ->
            "首音线索：${item.reading.take(2)}… (${item.romaji.take(3)}…)"
        else ->
            "读音线索：${item.reading}（${item.romaji}）"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (hintLevel >= 1) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = scheme.tertiaryContainer.copy(alpha = 0.72f),
                contentColor = scheme.onTertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "提示 1 · $level1Text",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (hintLevel >= 2) {
                        Text(
                            text = "提示 2 · $level2Text",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (showActionButton) {
            val buttonText = when (hintLevel) {
                0 -> "卡壳了？给点线索（不直接剧透）"
                1 -> "再给一步线索（起笔 / 首音）"
                else -> "还是想不起，直接看答案"
            }
            Surface(
                onClick = onRequestNextHint,
                shape = RoundedCornerShape(50),
                color = scheme.surfaceContainerHigh.copy(alpha = 0.85f),
                contentColor = scheme.onSurfaceVariant
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SessionCompletedView(
    completedFsrsCount: Int,
    totalSteps: Int,
    requeuedTotal: Int,
    onStartAnotherRound: (() -> Unit)?,
    onOpenShare: () -> Unit,
    onClose: () -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val atmosphere = LocalKotobaAtmosphere.current
    var badgeEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        view.performConfirmHaptic()
        badgeEntered = true
    }
    val badgeScale by animateFloatAsState(
        targetValue = if (badgeEntered) 1f else 0.72f,
        animationSpec = KotobaMotion.expressiveSpatialSpring(),
        label = "completeSealScale"
    )
    val badgeRotation by animateFloatAsState(
        targetValue = if (badgeEntered) 18f else 0f,
        animationSpec = KotobaMotion.expressiveSpatialSpring(),
        label = "completeSealRot"
    )
    val cookie12 = remember { M3CookieShape(lobes = 12, amplitudeFraction = 0.08f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .graphicsLayer {
                    scaleX = badgeScale
                    scaleY = badgeScale
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = cookie12,
                color = scheme.primaryContainer,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = badgeRotation }
            ) {}
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text("本轮主动回忆通关！", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            text = buildString {
                append("共完成 $totalSteps 步扎实提取")
                if (completedFsrsCount > 0) append("（$completedFsrsCount 张卡片已同步记忆曲线）")
                if (requeuedTotal > 0) append("，含 $requeuedTotal 次回炉加固")
                append("。睡前记得点 60 秒回味，明天醒来更牢！")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        if (onStartAnotherRound != null) {
            val anotherInteraction = remember { MutableInteractionSource() }
            val anotherShape = rememberM3MorphingShape(anotherInteraction, baseCorner = 25.dp, pressedCorner = 14.dp)
            Button(
                onClick = {
                    view.performLightTickHaptic()
                    onStartAnotherRound()
                },
                interactionSource = anotherInteraction,
                shape = anotherShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .m3ExpressivePress(anotherInteraction, pressedScale = 0.98f)
            ) {
                Text("再来一轮", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
        }
        FilledTonalButton(
            onClick = {
                view.performLightTickHaptic()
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
        Surface(
            onClick = onClose,
            shape = atmosphere.ctaShape,
            color = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("返回主页", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
