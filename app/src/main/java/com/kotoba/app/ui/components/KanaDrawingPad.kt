package com.kotoba.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.domain.recall.KanaStrokeRegistry
import com.kotoba.app.ui.theme.performLightTickHaptic
import kotlin.math.min

enum class DrawingPadMode {
    TRACING,        // Stage 0 Intro: ghost glyph + stroke order numbers + current-stroke animation + optional source-kanji overlay
    BLIND_WRITE,    // Stage 3 Blind Write: clean blank rice grid (supports progressive hintLevel 0/1/2)
    REVEAL_COMPARE, // Stage 3 Self-Check: keeps user ink + overlays standard glyph & animated stroke order + gentle match hint
    FREE_PRACTICE   // PathScreen lookup sheet: full guided tracing + source-kanji overlay
}

private data class BrushSample(
    val offset: Offset,
    val widthFactor: Float // 0.55f (fast thin) .. 1.25f (slow bold)
)

@Composable
fun KanaDrawingPad(
    kanaChar: String,
    strokeGuideSpec: String,
    modifier: Modifier = Modifier,
    mode: DrawingPadMode = DrawingPadMode.FREE_PRACTICE,
    originKanji: String = KanaStrokeRegistry.originKanjiFor(kanaChar),
    blindHintLevel: Int = 0, // 0 = pure blank, 1 = start dot cue, 2 = faint ghost glyph
    clearNonce: Int = 0,
    maxPadSize: Dp = 248.dp,
    autoLockOnComplete: Boolean = false,
    onDrawingInteractionChanged: (Boolean) -> Unit = {},
    onStrokeCountChanged: (strokeCount: Int, targetStrokeCount: Int) -> Unit = { _, _ -> }
) {
    val hostView = LocalView.current
    val resolvedSpec = remember(kanaChar, strokeGuideSpec) {
        KanaStrokeRegistry.resolveStrokeSpec(kanaChar, strokeGuideSpec)
    }
    val guideStrokes = remember(resolvedSpec) { parseStrokeSpec(resolvedSpec) }
    val userStrokes = remember(kanaChar, clearNonce) { mutableStateListOf<List<BrushSample>>() }
    var activeStroke by remember(kanaChar, clearNonce) { mutableStateOf<List<BrushSample>>(emptyList()) }
    var showGuideToggle by remember(kanaChar, mode) {
        mutableStateOf(mode != DrawingPadMode.BLIND_WRITE)
    }
    var showOriginKanji by remember(kanaChar, mode) { mutableStateOf(false) }
    var showUserInk by remember(kanaChar, mode) { mutableStateOf(true) }
    var replayTrigger by remember(kanaChar, mode) { mutableIntStateOf(0) }
    var canvasWidthPx by remember { mutableStateOf(1f) }
    var canvasHeightPx by remember { mutableStateOf(1f) }

    val effectiveShowGuide = when (mode) {
        DrawingPadMode.BLIND_WRITE -> blindHintLevel >= 2
        DrawingPadMode.REVEAL_COMPARE -> true
        DrawingPadMode.TRACING, DrawingPadMode.FREE_PRACTICE -> showGuideToggle
    }

    val animProgress = remember(kanaChar, mode, replayTrigger) { Animatable(0f) }

    LaunchedEffect(kanaChar, mode, replayTrigger, effectiveShowGuide) {
        if (effectiveShowGuide && guideStrokes.isNotEmpty()) {
            animProgress.snapTo(0f)
            animProgress.animateTo(
                targetValue = guideStrokes.size.toFloat(),
                animationSpec = tween(
                    durationMillis = (guideStrokes.size * 680).coerceAtLeast(760),
                    easing = LinearEasing
                )
            )
        } else {
            animProgress.snapTo(0f)
        }
    }

    LaunchedEffect(userStrokes.size, guideStrokes.size) {
        onStrokeCountChanged(userStrokes.size, guideStrokes.size)
    }

    val scheme = MaterialTheme.colorScheme
    val surfaceColor = scheme.surfaceContainerLowest
    val borderColor = scheme.outlineVariant
    val gridColor = scheme.outlineVariant.copy(alpha = 0.52f)
    val diagGridColor = scheme.outlineVariant.copy(alpha = 0.24f)
    val guideColor = scheme.tertiary.copy(alpha = if (mode == DrawingPadMode.REVEAL_COMPARE) 0.58f else 0.46f)
    val activeGuideColor = scheme.tertiary.copy(alpha = 0.85f)
    val dotColor = scheme.tertiary
    val inkColor = scheme.primary
    val ghostTextColor = scheme.onSurface.copy(
        alpha = when (mode) {
            DrawingPadMode.REVEAL_COMPARE -> 0.16f
            DrawingPadMode.BLIND_WRITE -> if (blindHintLevel >= 2) 0.08f else 0f
            else -> 0.11f
        }
    )
    val originKanjiColor = scheme.tertiary.copy(alpha = 0.17f)

    // Gentle local geometry check (only shown in REVEAL_COMPARE — never blocks or harshly penalizes!)
    val compareFeedback = remember(mode, userStrokes.size, guideStrokes.size, canvasWidthPx, canvasHeightPx) {
        if (mode != DrawingPadMode.REVEAL_COMPARE || userStrokes.isEmpty()) {
            null
        } else {
            val targetCount = guideStrokes.size
            val writtenCount = userStrokes.size
            val coverage = if (targetCount > 0 && canvasWidthPx > 10f && canvasHeightPx > 10f) {
                computeStrokeCoverage(userStrokes, guideStrokes, canvasWidthPx, canvasHeightPx)
            } else 0f
            when {
                targetCount > 0 && writtenCount == targetCount && coverage >= 0.48f ->
                    "笔画数一致（$writtenCount/$targetCount 笔）· 字形很贴合！"
                targetCount > 0 && writtenCount == targetCount ->
                    "笔画数一致（$writtenCount/$targetCount 笔）· 可对照红线微调比例"
                targetCount > 0 ->
                    "你写了 $writtenCount 笔，标准为 $targetCount 笔 · 点播放对比笔顺"
                else -> "对照标准字形检查起收笔，诚实自评即可"
            }
        }
    }

    val strokeCompletedInTracing = mode == DrawingPadMode.TRACING &&
        guideStrokes.isNotEmpty() &&
        userStrokes.size >= guideStrokes.size

    // Release touch capture in REVEAL_COMPARE (read-only self-check) and after completing guided trace
    // so horizontal/vertical card swipes glide right over the pad without drawing accidental strokes!
    val drawingEnabled = when (mode) {
        DrawingPadMode.REVEAL_COMPARE -> false
        DrawingPadMode.TRACING -> !(autoLockOnComplete && strokeCompletedInTracing)
        DrawingPadMode.BLIND_WRITE, DrawingPadMode.FREE_PRACTICE -> true
    }

    LaunchedEffect(drawingEnabled) {
        if (!drawingEnabled) {
            activeStroke = emptyList()
            hostView.parent?.requestDisallowInterceptTouchEvent(false)
            onDrawingInteractionChanged(false)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header & compact tool controls (guaranteed never to clip on 360dp screens!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val titleText = when (mode) {
                    DrawingPadMode.BLIND_WRITE -> "默写 · ${userStrokes.size} 笔"
                    DrawingPadMode.REVEAL_COMPARE -> "叠字对比 · ${guideStrokes.size.coerceAtLeast(1)} 笔"
                    DrawingPadMode.TRACING -> when {
                        strokeCompletedInTracing -> "描红完成"
                        guideStrokes.isNotEmpty() -> "描红 ${userStrokes.size}/${guideStrokes.size} 笔"
                        else -> "跟写描红"
                    }
                    DrawingPadMode.FREE_PRACTICE ->
                        if (guideStrokes.isNotEmpty()) "笔顺 · ${guideStrokes.size} 笔"
                        else "手写临摹"
                }
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (strokeCompletedInTracing) scheme.primary else scheme.onSurfaceVariant,
                    fontWeight = if (strokeCompletedInTracing) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (strokeCompletedInTracing) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // "源字叠影" toggle — shows the Chinese source Kanji behind the kana!
                if (originKanji.isNotBlank() && mode != DrawingPadMode.BLIND_WRITE) {
                    Surface(
                        onClick = {
                            hostView.performLightTickHaptic()
                            showOriginKanji = !showOriginKanji
                        },
                        shape = RoundedCornerShape(50),
                        color = if (showOriginKanji) scheme.tertiaryContainer else scheme.surfaceContainerHigh,
                        contentColor = if (showOriginKanji) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                        modifier = Modifier.height(32.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "源「$originKanji」",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (showOriginKanji) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (mode != DrawingPadMode.BLIND_WRITE && guideStrokes.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            hostView.performLightTickHaptic()
                            replayTrigger++
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "重播笔顺", modifier = Modifier.size(17.dp))
                    }
                }

                if (mode == DrawingPadMode.REVEAL_COMPARE) {
                    FilledTonalIconButton(
                        onClick = {
                            hostView.performLightTickHaptic()
                            showUserInk = !showUserInk
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            if (showUserInk) KotobaIcons.VisibilityOn else KotobaIcons.VisibilityOff,
                            contentDescription = "显隐我的墨迹",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else if (mode == DrawingPadMode.FREE_PRACTICE || mode == DrawingPadMode.TRACING) {
                    FilledTonalIconButton(
                        onClick = {
                            hostView.performLightTickHaptic()
                            showGuideToggle = !showGuideToggle
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            if (showGuideToggle) KotobaIcons.VisibilityOn else KotobaIcons.VisibilityOff,
                            contentDescription = "切换参考线",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (mode != DrawingPadMode.REVEAL_COMPARE) {
                    FilledTonalIconButton(
                        onClick = {
                            if (userStrokes.isNotEmpty()) {
                                hostView.performLightTickHaptic()
                                userStrokes.removeAt(userStrokes.lastIndex)
                            }
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(KotobaIcons.Undo, contentDescription = "撤销一笔", modifier = Modifier.size(16.dp))
                    }
                    FilledTonalIconButton(
                        onClick = {
                            hostView.performLightTickHaptic()
                            userStrokes.clear()
                            activeStroke = emptyList()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(KotobaIcons.Trash, contentDescription = "清空重描", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 1:1 True Square Rice Grid (米字格) — eliminates 1.25f horizontal stretch misalignment!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxPadSize)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(surfaceColor)
                .border(1.dp, borderColor, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            val scaleRatio = (maxPadSize.value / 248f).coerceIn(0.74f, 1.0f)
            // Optional Chinese Source-Kanji Shadow Overlay ("奴" behind "ぬ")
            if (showOriginKanji && originKanji.isNotBlank() && mode != DrawingPadMode.BLIND_WRITE) {
                Text(
                    text = originKanji,
                    fontSize = ((if (originKanji.length > 1) 96f else 142f) * scaleRatio).sp,
                    fontWeight = FontWeight.Light,
                    color = originKanjiColor
                )
            }

            // Standard Kana Ghost Reference
            if (effectiveShowGuide) {
                Text(
                    text = kanaChar,
                    fontSize = ((if (kanaChar.length > 1) 104f else 144f) * scaleRatio).sp,
                    fontWeight = FontWeight.Normal,
                    color = ghostTextColor
                )
            }

            val badgeBgArgb = dotColor.toArgb()
            val badgeTextPaint = remember {
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            }

            val canvasModifier = if (drawingEnabled) {
                Modifier
                    .fillMaxSize()
                    .pointerInput(kanaChar, clearNonce, mode) {
                        // Zero-slop immediate pointer capture + 3-layer gesture isolation
                        // (prevents SessionScreen card swipe/scroll AND PathScreen ModalBottomSheet drag!)
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            hostView.parent?.requestDisallowInterceptTouchEvent(true)
                            onDrawingInteractionChanged(true)
                            down.consume()
                            var current = listOf(BrushSample(down.position, 1.12f))
                            activeStroke = current
                            try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    change.consume()
                                    val prev = current.lastOrNull()
                                    val dist = if (prev != null) (change.position - prev.offset).getDistance() else 0f
                                    if (dist >= 1.5f) {
                                        val targetFactor = (1.24f - (dist / 40f).coerceIn(0f, 0.68f))
                                        val smoothed = if (prev != null) prev.widthFactor * 0.68f + targetFactor * 0.32f else targetFactor
                                        current = current + BrushSample(change.position, smoothed)
                                        activeStroke = current
                                    }
                                }
                                if (current.isNotEmpty()) {
                                    // Allow single tap dots (for ゛ / ゜) by duplicating tiny stroke endpoint
                                    val finalized = if (current.size == 1) {
                                        val p = current.first()
                                        listOf(p, BrushSample(p.offset + Offset(2f, 2f), p.widthFactor))
                                    } else current
                                    userStrokes.add(finalized)
                                    hostView.performLightTickHaptic()
                                }
                            } finally {
                                activeStroke = emptyList()
                                hostView.parent?.requestDisallowInterceptTouchEvent(false)
                                onDrawingInteractionChanged(false)
                            }
                        }
                    }
            } else {
                Modifier.fillMaxSize()
            }

            Canvas(
                modifier = canvasModifier
            ) {
                canvasWidthPx = size.width
                canvasHeightPx = size.height

                // 米字格 Rice Grid (orthogonal + subtle diagonal dashes)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 9f), 0f)
                val diagDash = PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f)
                drawLine(diagGridColor, Offset(0f, 0f), Offset(size.width, size.height), 1.1f, pathEffect = diagDash)
                drawLine(diagGridColor, Offset(size.width, 0f), Offset(0f, size.height), 1.1f, pathEffect = diagDash)
                drawLine(gridColor, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1.4f, pathEffect = dashEffect)
                drawLine(gridColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.4f, pathEffect = dashEffect)

                // Blind Write Hint Level 1: show ONLY the first stroke starting dot as a gentle nudge!
                if (mode == DrawingPadMode.BLIND_WRITE && blindHintLevel == 1 && guideStrokes.isNotEmpty()) {
                    val firstStart = guideStrokes.first().firstOrNull()
                    if (firstStart != null) {
                        val pt = Offset(firstStart.x * size.width, firstStart.y * size.height)
                        drawCircle(color = dotColor.copy(alpha = 0.28f), radius = 14.dp.toPx(), center = pt)
                        drawCircle(color = dotColor, radius = 6.dp.toPx(), center = pt)
                    }
                }

                // Animated Vector Stroke Guide + Number Badges (①②③)
                if (effectiveShowGuide && guideStrokes.isNotEmpty()) {
                    val progress = animProgress.value
                    val nextStrokeIdx = userStrokes.size
                    guideStrokes.forEachIndexed { strokeIdx, normPts ->
                        val localFrac = (progress - strokeIdx).coerceIn(0f, 1f)
                        if (localFrac > 0f && normPts.size >= 2) {
                            val screenPts = normPts.map { Offset(it.x * size.width, it.y * size.height) }
                            val isNextToTrace = (mode == DrawingPadMode.TRACING || mode == DrawingPadMode.FREE_PRACTICE) &&
                                strokeIdx == nextStrokeIdx
                            drawPath(
                                path = buildPartialPath(screenPts, localFrac),
                                color = if (isNextToTrace) activeGuideColor else guideColor,
                                style = Stroke(
                                    width = (if (isNextToTrace) 9.5f else 7.5f).dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            val startPt = screenPts.first()
                            val badgeRadius = (if (isNextToTrace) 8.5f else 7.0f).dp.toPx()
                            drawCircle(
                                color = if (isNextToTrace) dotColor else dotColor.copy(alpha = 0.72f),
                                radius = badgeRadius,
                                center = startPt
                            )
                            drawIntoCanvas { canvas ->
                                badgeTextPaint.textSize = (if (isNextToTrace) 10.5f else 9.0f).dp.toPx()
                                val yOffset = -(badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f
                                canvas.nativeCanvas.drawText(
                                    "${strokeIdx + 1}",
                                    startPt.x,
                                    startPt.y + yOffset,
                                    badgeTextPaint
                                )
                            }
                        }
                    }
                }

                // User Brush Ink Strokes (pressure/speed-tapered calligraphy)
                if (showUserInk) {
                    val baseWidthPx = 10.5.dp.toPx()
                    (userStrokes + listOf(activeStroke)).forEach { samples ->
                        if (samples.size >= 2) {
                            for (i in 1 until samples.size) {
                                val a = samples[i - 1]
                                val b = samples[i]
                                val segWidth = baseWidthPx * ((a.widthFactor + b.widthFactor) * 0.5f)
                                drawLine(
                                    color = inkColor,
                                    start = a.offset,
                                    end = b.offset,
                                    strokeWidth = segWidth,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }

            if (autoLockOnComplete && strokeCompletedInTracing) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scheme.primaryContainer.copy(alpha = 0.90f),
                    contentColor = scheme.onPrimaryContainer,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                ) {
                    Text(
                        text = "描红完成 ✓ · 直接滑动切题（点清空可重描）",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Gentle geometry match helper in REVEAL_COMPARE mode (or swipe-ready cue when viewing answer directly)
        val footerCue = compareFeedback ?: if (mode == DrawingPadMode.REVEAL_COMPARE) {
            "叠字对照完毕 · 可直接在画板上左右滑或上滑切题"
        } else null
        if (footerCue != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = scheme.secondaryContainer.copy(alpha = 0.75f),
                contentColor = scheme.onSecondaryContainer
            ) {
                Text(
                    text = footerCue,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

private fun computeStrokeCoverage(
    userStrokes: List<List<BrushSample>>,
    guideStrokes: List<List<Offset>>,
    widthPx: Float,
    heightPx: Float
): Float {
    val normUserPts = userStrokes.flatten().map { s ->
        Offset(
            (s.offset.x / widthPx).coerceIn(0f, 1f),
            (s.offset.y / heightPx).coerceIn(0f, 1f)
        )
    }
    if (normUserPts.isEmpty()) return 0f

    // Sample intermediate points along every guide segment so long lines score fairly
    val guideSamples = mutableListOf<Offset>()
    for (stroke in guideStrokes) {
        for (i in 0 until stroke.lastIndex) {
            val a = stroke[i]
            val b = stroke[i + 1]
            guideSamples += a
            guideSamples += Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
        }
        stroke.lastOrNull()?.let { guideSamples += it }
    }
    if (guideSamples.isEmpty()) return 0f

    val hitRadius = 0.16f
    val hitGuideCount = guideSamples.count { g ->
        normUserPts.any { u -> (u - g).getDistance() <= hitRadius }
    }
    return hitGuideCount.toFloat() / guideSamples.size.toFloat()
}

private fun parseStrokeSpec(spec: String): List<List<Offset>> {
    if (spec.isBlank() || KanaStrokeRegistry.isPlaceholderStroke(spec)) return emptyList()
    return spec.split(";")
        .map { stroke ->
            stroke.trim().split(Regex("\\s+")).mapNotNull { pair ->
                val parts = pair.split(",")
                if (parts.size == 2) {
                    val x = parts[0].toFloatOrNull()
                    val y = parts[1].toFloatOrNull()
                    if (x != null && y != null) Offset(x, y) else null
                } else null
            }
        }
        .filter { it.size >= 2 }
}

private fun buildPartialPath(points: List<Offset>, fraction: Float): Path {
    val path = Path()
    if (points.size < 2) return path
    val segmentLengths = (0 until points.lastIndex).map { i -> (points[i + 1] - points[i]).getDistance() }
    val totalLength = segmentLengths.sum().coerceAtLeast(1f)
    var remaining = totalLength * fraction
    path.moveTo(points.first().x, points.first().y)
    for (i in segmentLengths.indices) {
        val segLen = segmentLengths[i]
        if (remaining >= segLen) {
            path.lineTo(points[i + 1].x, points[i + 1].y)
            remaining -= segLen
        } else {
            val t = (remaining / segLen.coerceAtLeast(0.001f)).coerceIn(0f, 1f)
            path.lineTo(
                points[i].x + (points[i + 1].x - points[i].x) * t,
                points[i].y + (points[i + 1].y - points[i].y) * t
            )
            break
        }
    }
    return path
}
