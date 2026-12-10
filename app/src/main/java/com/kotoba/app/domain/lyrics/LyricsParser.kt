package com.kotoba.app.domain.lyrics

/**
 * Parses both timestamped `.lrc` lyrics (including NetEase/QQ bilingual LRC where two lines
 * share one timestamp) and plain pasted bilingual or Japanese-only lyrics.
 */
object LyricsParser {

    private val timeTagRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val metaTagRegex = Regex("""^\[(ti|ar|al|by|offset):(.*)]$""", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String): ParsedLyrics {
        val cleaned = rawInput.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n")
        val rawLines = cleaned.split("\n")

        var detectedTitle: String? = null
        var detectedArtist: String? = null

        data class RawEntry(val timeMs: Long?, val text: String, val order: Int)

        val entries = mutableListOf<RawEntry>()
        var hasAnyTimestamp = false
        var orderCounter = 0

        for (raw in rawLines) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) continue

            val metaMatch = metaTagRegex.matchEntire(trimmed)
            if (metaMatch != null) {
                val key = metaMatch.groupValues[1].lowercase()
                val value = metaMatch.groupValues[2].trim()
                if (value.isNotEmpty()) {
                    if (key == "ti" && detectedTitle == null) detectedTitle = value
                    if (key == "ar" && detectedArtist == null) detectedArtist = value
                }
                continue
            }

            val timeMatches = timeTagRegex.findAll(trimmed).toList()
            if (timeMatches.isNotEmpty()) {
                hasAnyTimestamp = true
                val lyricBody = trimmed.replace(timeTagRegex, "").trim()
                if (lyricBody.isEmpty()) continue
                // Skip common credit noise lines like "作词 : ..." / "作曲 : ..."
                if (isCreditLine(lyricBody)) continue
                for (m in timeMatches) {
                    val min = m.groupValues[1].toLongOrNull() ?: 0L
                    val sec = m.groupValues[2].toLongOrNull() ?: 0L
                    val fracStr = m.groupValues[3]
                    val ms = when (fracStr.length) {
                        0 -> 0L
                        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                        else -> (fracStr.take(3).toLongOrNull() ?: 0L)
                    }
                    entries += RawEntry(min * 60_000L + sec * 1000L + ms, lyricBody, orderCounter++)
                }
            } else {
                if (isCreditLine(trimmed)) continue
                entries += RawEntry(null, trimmed, orderCounter++)
            }
        }

        if (entries.isEmpty()) {
            return ParsedLyrics(detectedTitle, detectedArtist, emptyList())
        }

        val paired = mutableListOf<LyricLine>()

        if (hasAnyTimestamp) {
            // Sort by timestamp while preserving relative order for same-timestamp bilingual lines
            val sorted = entries.sortedWith(compareBy<RawEntry>({ it.timeMs ?: Long.MAX_VALUE }, { it.order }))
            var i = 0
            while (i < sorted.size) {
                val cur = sorted[i]
                val next = sorted.getOrNull(i + 1)
                if (next != null && cur.timeMs != null && next.timeMs == cur.timeMs) {
                    // Same timestamp: pair Japanese + Chinese translation cleanly
                    val (ja, zh) = chooseJaAndTranslation(cur.text, next.text)
                    paired += LyricLine(paired.size, cur.timeMs, ja, zh)
                    i += 2
                } else if (
                    next != null &&
                    containsKana(cur.text) &&
                    isLikelyTranslationLine(next.text) &&
                    (cur.timeMs != null && next.timeMs != null && (next.timeMs - cur.timeMs) <= 400L)
                ) {
                    paired += LyricLine(paired.size, cur.timeMs, cur.text, next.text)
                    i += 2
                } else {
                    paired += LyricLine(paired.size, cur.timeMs, cur.text, "")
                    i += 1
                }
            }
        } else {
            // Plain text mode: pair alternating Japanese line + Chinese translation line if detected
            var i = 0
            while (i < entries.size) {
                val cur = entries[i]
                val next = entries.getOrNull(i + 1)
                if (next != null && containsKana(cur.text) && isLikelyTranslationLine(next.text)) {
                    paired += LyricLine(paired.size, null, cur.text, next.text)
                    i += 2
                } else {
                    paired += LyricLine(paired.size, null, cur.text, "")
                    i += 1
                }
            }
        }

        return ParsedLyrics(
            detectedTitle = detectedTitle,
            detectedArtist = detectedArtist,
            lines = paired
        )
    }

    private fun chooseJaAndTranslation(a: String, b: String): Pair<String, String> {
        val aKana = containsKana(a)
        val bKana = containsKana(b)
        return when {
            aKana && !bKana -> a to b
            bKana && !aKana -> b to a
            else -> a to b
        }
    }

    fun containsKana(text: String): Boolean {
        return text.any { ch ->
            ch in '\u3040'..'\u309F' || ch in '\u30A0'..'\u30FF'
        }
    }

    fun containsKanji(text: String): Boolean {
        return text.any { ch ->
            ch in '\u4E00'..'\u9FFF' || ch in '\u3400'..'\u4DBF' || ch == '々'
        }
    }

    private fun isLikelyTranslationLine(text: String): Boolean {
        if (containsKana(text)) return false
        val hasCjk = text.any { it in '\u4E00'..'\u9FFF' }
        val hasAsciiWord = text.count { it in 'a'..'z' || it in 'A'..'Z' } >= 4
        return hasCjk || hasAsciiWord
    }

    private fun isCreditLine(text: String): Boolean {
        val lower = text.lowercase()
        return lower.startsWith("作词") ||
            lower.startsWith("作曲") ||
            lower.startsWith("编曲") ||
            lower.startsWith("作詞") ||
            lower.startsWith("作曲") ||
            lower.startsWith("編曲") ||
            lower.startsWith("lyricist") ||
            lower.startsWith("composer")
    }
}
