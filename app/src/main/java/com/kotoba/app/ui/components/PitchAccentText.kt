package com.kotoba.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private class TextLayoutHolder {
    var result: TextLayoutResult? = null
}

/**
 * High-performance single-Text renderer for Japanese hiragana reading with Tokyo standard
 * Pitch Accent line overlay. Uses Layout-phase [onTextLayout] bounding boxes + a single
 * Draw-phase [drawBehind] pass — ZERO per-character Text nodes and ZERO extra recompositions
 * during 120Hz LazyColumn scrolling.
 */
@Composable
fun PitchAccentText(
    reading: String,
    pitchAccent: Int?,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    if (pitchAccent == null || reading.isEmpty()) {
        Text(
            text = reading,
            style = style,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
        return
    }

    val layoutHolder = remember { TextLayoutHolder() }

    Text(
        text = reading,
        style = style,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layoutHolder.result = it },
        modifier = modifier
            .padding(top = 3.dp, end = 2.dp)
            .drawBehind {
                val layout = layoutHolder.result ?: return@drawBehind
                val len = reading.length
                if (len == 0) return@drawBehind

                val strokePx = 1.8.dp.toPx()
                val topY = strokePx * 0.6f

                val startIdx: Int
                val endIdx: Int
                val hasDrop: Boolean

                when {
                    pitchAccent == 0 -> {
                        if (len <= 1) return@drawBehind
                        startIdx = 1
                        endIdx = len - 1
                        hasDrop = false
                    }
                    pitchAccent == 1 -> {
                        startIdx = 0
                        endIdx = 0
                        hasDrop = true
                    }
                    else -> {
                        if (len <= 1) return@drawBehind
                        startIdx = 1
                        endIdx = (pitchAccent - 1).coerceAtMost(len - 1)
                        hasDrop = pitchAccent <= len
                    }
                }

                if (startIdx >= layout.layoutInput.text.length || endIdx >= layout.layoutInput.text.length) {
                    return@drawBehind
                }

                val startX = layout.getBoundingBox(startIdx).left.coerceIn(0f, size.width)
                val endX = layout.getBoundingBox(endIdx).right.coerceIn(startX, size.width)

                if (endX > startX) {
                    drawLine(
                        color = lineColor,
                        start = Offset(startX, topY),
                        end = Offset(endX, topY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
                if (hasDrop && endX <= size.width + 1f) {
                    val dropX = endX.coerceAtMost(size.width)
                    drawLine(
                        color = lineColor,
                        start = Offset(dropX, topY),
                        end = Offset(dropX, size.height * 0.56f),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}
