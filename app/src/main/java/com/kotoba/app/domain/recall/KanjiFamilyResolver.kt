package com.kotoba.app.domain.recall

import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.content.VocabLexiconRow

/**
 * Connects isolated Japanese vocabulary into a Chinese-friendly Kanji family network
 * (e.g., for 勉強 -> "強：強い(强) · 勉強(学习)", for 図書館 -> "図：地図(地图) · 図書館(图书馆)").
 */
object KanjiFamilyResolver {

    private fun isKanji(ch: Char): Boolean {
        val code = ch.code
        return code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF
    }

    fun extractKanjiChars(text: String): List<Char> {
        return text.filter(::isKanji).toList().distinct()
    }

    /**
     * Builds an inverted index from single Kanji -> sorted list of high-frequency vocab rows
     * (N5 first, shorter cleaner words first). Cached once in [com.kotoba.app.data.repository.KotobaRepository].
     */
    fun buildIndex(rows: List<VocabLexiconRow>): Map<Char, List<VocabLexiconRow>> {
        val map = HashMap<Char, MutableList<VocabLexiconRow>>(2048)
        for (row in rows) {
            if (row.kanji.isBlank()) continue
            val seen = HashSet<Char>(4)
            for (ch in row.kanji) {
                if (isKanji(ch) && seen.add(ch)) {
                    map.getOrPut(ch) { ArrayList() }.add(row)
                }
            }
        }
        // Prioritize N5/N4 familiar words and concise compounds
        for (list in map.values) {
            list.sortWith(compareByDescending<VocabLexiconRow> { it.jlptLevel }.thenBy { it.kanji.length })
        }
        return map
    }

    /**
     * Returns up to 2 crisp Kanji-family hint lines for [target], linking it to familiar sibling words.
     */
    fun resolveHints(
        target: VocabEntity,
        index: Map<Char, List<VocabLexiconRow>>,
        maxKanjiGroups: Int = 2,
        maxSiblingsPerKanji: Int = 3
    ): List<String> {
        val kanjiChars = extractKanjiChars(target.kanji)
        if (kanjiChars.isEmpty() || index.isEmpty()) return emptyList()

        val result = mutableListOf<String>()
        for (ch in kanjiChars) {
            if (result.size >= maxKanjiGroups) break
            val siblings = index[ch].orEmpty()
                .filter {
                    it.stableId != target.stableId &&
                        it.kanji != target.kanji &&
                        (it.meaningZh.isNotBlank() || it.meaningEn.isNotBlank())
                }
                .distinctBy { it.kanji }
                .take(maxSiblingsPerKanji)
            if (siblings.isEmpty()) continue
            val formatted = siblings.joinToString(" · ") { s ->
                val shortMeaning = s.meaningZh.ifBlank { s.meaningEn }
                    .split("、", "；", ";", "/", "，", ",")
                    .firstOrNull()
                    ?.trim()
                    ?.take(6)
                    .orEmpty()
                "${s.kanji}(${s.reading} $shortMeaning)"
            }
            result += "同字「$ch」：$formatted"
        }
        return result
    }
}
