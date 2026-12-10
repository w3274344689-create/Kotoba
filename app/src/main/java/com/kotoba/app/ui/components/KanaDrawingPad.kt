package com.kotoba.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class BrushSample(
    val offset: Offset,
    val widthFactor: Float // 0.55f (fast thin) .. 1.25f (slow bold)
)

@Composable
fun KanaDrawingPad(
    kanaChar: String,
    strokeGuideSpec: String,
    modifier: Modifier = Modifier
) {
    val guideStrokes = remember(strokeGuideSpec) { parseStrokeSpec(strokeGuideSpec) }
    val userStrokes = remember(kanaChar) { mutableStateListOf<List<BrushSample>>() }
    var activeStroke by remember(kanaChar) { mutableStateOf<List<BrushSample>>(emptyList()) }
    var showGuide by remember { mutableStateOf(true) }
    var replayTrigger by remember { mutableIntStateOf(0) }

    val animProgress = remember(kanaChar, replayTrigger) { Animatable(0f) }

    LaunchedEffect(kanaChar, replayTrigger) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = guideStrokes.size.toFloat(),
            animationSpec = tween(
                durationMillis = (guideStrokes.size * 700).coerceAtLeast(800),
                easing = LinearEasing
            )
        )
    }

    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val guideColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.50f)
    val dotColor = MaterialTheme.colorScheme.tertiary
    val inkColor = MaterialTheme.colorScheme.primary
    val ghostTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "笔顺描红（${guideStrokes.size} 笔）",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(onClick = { replayTrigger++ }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "重播笔顺")
                }
                FilledTonalIconButton(onClick = { showGuide = !showGuide }) {
                    Icon(
                        if (showGuide) KotobaIcons.VisibilityOn else KotobaIcons.VisibilityOff,
                        contentDescription = "切换参考线"
                    )
                }
                FilledTonalIconButton(
                    onClick = { if (userStrokes.isNotEmpty()) userStrokes.removeAt(userStrokes.lastIndex) }
                ) {
                    Icon(KotobaIcons.Undo, contentDescription = "撤销一笔")
                }
                FilledTonalIconButton(
                    onClick = {
                        userStrokes.clear()
                        activeStroke = emptyList()
                    }
                ) {
                    Icon(KotobaIcons.Trash, contentDescription = "清空画板")
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 250.dp)
                .aspectRatio(1.25f)
                .clip(RoundedCornerShape(24.dp))
                .background(surfaceColor)
                .border(1.dp, borderColor, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (showGuide) {
                Text(
                    text = kanaChar,
                    fontSize = 136.sp,
                    fontWeight = FontWeight.Normal,
                    color = ghostTextColor
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(kanaChar) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                activeStroke = listOf(BrushSample(offset, 1.12f))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val prev = activeStroke.lastOrNull()
                                val dist = if (prev != null) (change.position - prev.offset).getDistance() else 0f
                                // Slower stroke = fuller ink, fast sweep = tapered calligraphy tip
                                val targetFactor = (1.24f - (dist / 42f).coerceIn(0f, 0.68f))
                                val smoothed = if (prev != null) prev.widthFactor * 0.68f + targetFactor * 0.32f else targetFactor
                                activeStroke = activeStroke + BrushSample(change.position, smoothed)
                            },
                            onDragEnd = {
                                if (activeStroke.size > 1) userStrokes.add(activeStroke)
                                activeStroke = emptyList()
                            },
                            onDragCancel = { activeStroke = emptyList() }
                        )
                    }
            ) {
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                drawLine(gridColor, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1.5f, pathEffect = dashEffect)
                drawLine(gridColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.5f, pathEffect = dashEffect)

                if (showGuide) {
                    val progress = animProgress.value
                    guideStrokes.forEachIndexed { strokeIdx, normPts ->
                        val localFrac = (progress - strokeIdx).coerceIn(0f, 1f)
                        if (localFrac > 0f && normPts.size >= 2) {
                            val screenPts = normPts.map { Offset(it.x * size.width, it.y * size.height) }
                            drawPath(
                                path = buildPartialPath(screenPts, localFrac),
                                color = guideColor,
                                style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawCircle(color = dotColor, radius = 4.5.dp.toPx(), center = screenPts.first())
                        }
                    }
                }

                val baseWidthPx = 11.dp.toPx()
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
    }
}

private fun parseStrokeSpec(spec: String): List<List<Offset>> {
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
