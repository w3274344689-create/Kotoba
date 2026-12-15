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
import androidx.compose.ui.unit.sp

private class TextLayoutHolder {
    var result: TextLayoutResult? = null
}

private val SMALL_YOON_KANA = setOf(
    'ゃ', 'ゅ', 'ょ', 'ぁ', 'ぃ', 'ぅ', 'ぇ', 'ぉ',
    'ャ', 'ュ', 'ョ', 'ァ', 'ィ', 'ゥ', 'ェ', 'ォ'
)

/**
 * Splits a Japanese kana reading into phonological morae (combining small yoon kana like ゃ/ゅ/ょ
 * with the preceding base kana, while keeping っ/ー/ん as independent morae).
 */
internal fun splitIntoMoraRanges(reading: String): List<IntRange> {
    if (reading.isEmpty()) return emptyList()
    val ranges = ArrayList<IntRange>(reading.length)
    var i = 0
    while (i < reading.length) {
        val start = i
        i++
        if (i < reading.length && reading[i] in SMALL_YOON_KANA) {
            i++
        }
        ranges.add(start until i)
    }
    return ranges
}

/**
 * High-performance single-Text renderer for Japanese hiragana reading with Tokyo standard
 * Pitch Accent line overlay.
 *
 * Key visual precision guarantees:
 * 1. `drawBehind` sits OUTSIDE `padding(top = 6.dp, end = 4.dp)` so the horizontal overline floats
 *    cleanly above the glyphs and NEVER collides with kana strokes.
 * 2. Subtle `letterSpacing` adds clean inter-mora breathing room so the downward pitch drop hook `┐`
 *    lands cleanly in the gap after the accented mora without slashing through characters.
 * 3. Uses phonological mora grouping so digraphs like `きょ` / `しゃ` are accented as a single mora.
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

    val layoutHolder = remember(reading) { TextLayoutHolder() }
    val moraRanges = remember(reading) { splitIntoMoraRanges(reading) }
    val spacedStyle = remember(style) {
        style.copy(letterSpacing = 1.4.sp)
    }

    Text(
        text = reading,
        style = spacedStyle,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layoutHolder.result = it },
        modifier = modifier
            .drawBehind {
                val layout = layoutHolder.result ?: return@drawBehind
                val moraCount = moraRanges.size
                if (moraCount == 0) return@drawBehind

                val strokePx = 1.6.dp.toPx()
                val topPadPx = 6.dp.toPx()
                val endPadPx = 4.dp.toPx()
                val lineY = strokePx * 0.85f
                // Crisp short downward hook ending cleanly near the upper shoulder of the mora gap
                val dropBottomY = topPadPx + 5.dp.toPx()

                val startMoraIdx: Int
                val endMoraIdx: Int
                val hasDrop: Boolean

                when {
                    pitchAccent == 0 -> {
                        if (moraCount <= 1) return@drawBehind
                        startMoraIdx = 1
                        endMoraIdx = moraCount - 1
                        hasDrop = false
                    }
                    pitchAccent == 1 -> {
                        startMoraIdx = 0
                        endMoraIdx = 0
                        hasDrop = true
                    }
                    else -> {
                        if (moraCount <= 1) return@drawBehind
                        startMoraIdx = 1
                        endMoraIdx = (pitchAccent - 1).coerceAtMost(moraCount - 1)
                        hasDrop = pitchAccent <= moraCount
                    }
                }

                val startCharIdx = moraRanges[startMoraIdx].first
                val endCharIdx = moraRanges[endMoraIdx].last
                val textLen = layout.layoutInput.text.length
                if (startCharIdx >= textLen || endCharIdx >= textLen) return@drawBehind

                val startBox = layout.getBoundingBox(startCharIdx)
                val endBox = layout.getBoundingBox(endCharIdx)

                val maxDrawX = (size.width - strokePx).coerceAtLeast(0f)
                val startX = (startBox.left + 1.dp.toPx()).coerceIn(0f, maxDrawX)
                val endX = if (endCharIdx + 1 < textLen) {
                    val nextBox = layout.getBoundingBox(endCharIdx + 1)
                    // Place drop line precisely in the midpoint gap between accented mora and next mora!
                    ((endBox.right + nextBox.left) * 0.5f).coerceIn(startX, maxDrawX)
                } else {
                    (endBox.right + endPadPx * 0.45f).coerceIn(startX, maxDrawX)
                }

                if (endX > startX) {
                    drawLine(
                        color = lineColor,
                        start = Offset(startX, lineY),
                        end = Offset(endX, lineY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
                if (hasDrop) {
                    drawLine(
                        color = lineColor,
                        start = Offset(endX, lineY),
                        end = Offset(endX, dropBottomY.coerceAtMost(size.height * 0.65f)),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
            }
            .padding(top = 6.dp, end = 4.dp)
    )
}
