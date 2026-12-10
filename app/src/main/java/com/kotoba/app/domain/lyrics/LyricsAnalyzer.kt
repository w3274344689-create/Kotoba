package com.kotoba.app.domain.lyrics

/**
 * High-speed, 100% offline Japanese lyrics tokenizer, inflection restorer & Furigana annotator.
 * Expands the bundled 8,154-word JLPT lexicon with Godan (V5), Ichidan (V1), Suru (VS),
 * and i-Adjective (ADJ_I) surface inflections and performs greedy longest-match scanning.
 */
class LyricsAnalyzer(lexicon: List<VocabLexiconLite>) {

    private data class SurfaceEntry(
        val vocab: VocabLexiconLite,
        val reading: String,
        val priority: Int // Higher wins on surface collision
    )

    private val surfaceMap: HashMap<String, SurfaceEntry> = HashMap(lexicon.size * 5)
    private var maxSurfaceLen: Int = 1

    init {
        for (entry in lexicon) {
            val basePriority = entry.jlptLevel * 10 // Prefer more common JLPT N5 > N4 > ... > N1
            val kanji = entry.kanji.trim()
            val reading = entry.reading.trim()
            if (reading.isEmpty()) continue

            // 1. Register exact Kanji form (if present)
            if (kanji.isNotEmpty()) {
                putSurface(kanji, entry, reading, basePriority + 100)
                expandInflections(kanji, reading, entry, basePriority + 40)
            }

            // 2. Register pure-kana words of length >= 2 (avoid 1-char particle false positives)
            if (kanji.isEmpty() && reading.length >= 2) {
                putSurface(reading, entry, reading, basePriority + 80)
                expandInflections(reading, reading, entry, basePriority + 20)
            }
        }
    }

    fun analyze(parsed: ParsedLyrics): AnalyzedSong {
        val seenIds = LinkedHashSet<String>()
        val uniqueVocab = mutableListOf<VocabLexiconLite>()

        val analyzedLines = parsed.lines.map { line ->
            val tokens = tokenizeLine(line.japanese)
            for (tok in tokens) {
                if (tok is LyricToken.Matched && seenIds.add(tok.vocab.stableId)) {
                    uniqueVocab += tok.vocab
                }
            }
            AnalyzedLyricLine(line = line, tokens = tokens)
        }

        return AnalyzedSong(
            lines = analyzedLines,
            uniqueVocab = uniqueVocab
        )
    }

    fun tokenizeLine(text: String): List<LyricToken> {
        if (text.isEmpty()) return emptyList()
        val result = mutableListOf<LyricToken>()
        val plainBuf = StringBuilder()
        var i = 0
        val n = text.length

        fun flushPlain() {
            if (plainBuf.isNotEmpty()) {
                result += LyricToken.Plain(plainBuf.toString())
                plainBuf.setLength(0)
            }
        }

        while (i < n) {
            val maxTry = minOf(maxSurfaceLen, n - i)
            var matchedLen = 0
            var matchedEntry: SurfaceEntry? = null

            for (len in maxTry downTo 1) {
                val sub = text.substring(i, i + len)
                // Avoid matching a single lone kana character (particles like の/に/を/て/は/が)
                if (len == 1 && !LyricsParser.containsKanji(sub)) continue
                val hit = surfaceMap[sub]
                if (hit != null) {
                    matchedLen = len
                    matchedEntry = hit
                    break
                }
            }

            if (matchedEntry != null && matchedLen > 0) {
                flushPlain()
                val surface = text.substring(i, i + matchedLen)
                val furigana = if (LyricsParser.containsKanji(surface)) matchedEntry.reading else null
                result += LyricToken.Matched(
                    surface = surface,
                    vocab = matchedEntry.vocab,
                    furigana = furigana
                )
                i += matchedLen
            } else {
                plainBuf.append(text[i])
                i++
            }
        }
        flushPlain()
        return result
    }

    private fun putSurface(surface: String, vocab: VocabLexiconLite, reading: String, priority: Int) {
        if (surface.isEmpty() || surface.length > 14) return
        val existing = surfaceMap[surface]
        if (existing == null || priority > existing.priority) {
            surfaceMap[surface] = SurfaceEntry(vocab, reading, priority)
            if (surface.length > maxSurfaceLen) maxSurfaceLen = surface.length
        }
    }

    private fun expandInflections(
        baseForm: String,
        baseReading: String,
        entry: VocabLexiconLite,
        priority: Int
    ) {
        if (baseForm.length < 2 || baseReading.length < 2) return

        when (entry.posCode) {
            "V1" -> {
                if (baseForm.endsWith('る') && baseReading.endsWith('る')) {
                    val stem = baseForm.dropLast(1)
                    val rStem = baseReading.dropLast(1)
                    val suffixes = listOf(
                        "" to "",
                        "た" to "た",
                        "て" to "て",
                        "ない" to "ない",
                        "なかった" to "なかった",
                        "なく" to "なく",
                        "ます" to "ます",
                        "ました" to "ました",
                        "ません" to "ません",
                        "たい" to "たい",
                        "たく" to "たく",
                        "たかった" to "たかった",
                        "られる" to "られる",
                        "られた" to "られた",
                        "られて" to "られて",
                        "よう" to "よう",
                        "れば" to "れば",
                        "ろ" to "ろ",
                        "ず" to "ず"
                    )
                    for ((s, rs) in suffixes) {
                        if (stem.isNotEmpty() && (stem.length + s.length >= 2 || LyricsParser.containsKanji(stem))) {
                            putSurface(stem + s, entry, rStem + rs, priority)
                        }
                    }
                }
            }

            "V5" -> {
                val ending = baseForm.last()
                if (ending != baseReading.last()) return
                val stem = baseForm.dropLast(1)
                val rStem = baseReading.dropLast(1)
                if (stem.isEmpty()) return

                val isIku = baseForm == "行く" || baseForm.endsWith("行く")
                val row = godanRow(ending, isIku) ?: return

                val forms = listOf(
                    row.iDan,
                    row.iDan + "ます",
                    row.iDan + "ました",
                    row.iDan + "ません",
                    row.iDan + "たい",
                    row.iDan + "たく",
                    row.iDan + "ながら",
                    row.aDan + "ない",
                    row.aDan + "なかった",
                    row.aDan + "なく",
                    row.aDan + "ず",
                    row.aDan + "れる",
                    row.aDan + "れた",
                    row.aDan + "れて",
                    row.aDan + "せる",
                    row.eDan + "ば",
                    row.eDan + "る",
                    row.eDan + "た",
                    row.eDan + "て",
                    row.eDan + "ない",
                    row.oDan + "う",
                    row.teForm,
                    row.taForm
                )
                for (suf in forms) {
                    if (stem.length + suf.length >= 2 || LyricsParser.containsKanji(stem)) {
                        putSurface(stem + suf, entry, rStem + suf, priority)
                    }
                }
            }

            "ADJ_I" -> {
                if (baseForm.endsWith('い') && baseReading.endsWith('い')) {
                    val stem = baseForm.dropLast(1)
                    val rStem = baseReading.dropLast(1)
                    if (stem.isEmpty()) return
                    val suffixes = listOf("く", "くて", "かった", "くない", "くなかった", "ければ", "さ", "そう")
                    for (suf in suffixes) {
                        putSurface(stem + suf, entry, rStem + suf, priority)
                    }
                }
            }

            "VS" -> {
                val stem = if (baseForm.endsWith("する")) baseForm.dropLast(2) else baseForm
                val rStem = if (baseReading.endsWith("する")) baseReading.dropLast(2) else baseReading
                if (stem.length >= 2 || LyricsParser.containsKanji(stem)) {
                    val suffixes = listOf("する", "し", "した", "して", "しない", "します", "しました", "したい", "できる")
                    for (suf in suffixes) {
                        putSurface(stem + suf, entry, rStem + suf, priority)
                    }
                }
            }
        }
    }

    private data class GodanRow(
        val aDan: String,
        val iDan: String,
        val eDan: String,
        val oDan: String,
        val teForm: String,
        val taForm: String
    )

    private fun godanRow(ending: Char, isIku: Boolean): GodanRow? = when (ending) {
        'う' -> GodanRow("わ", "い", "え", "お", "って", "った")
        'く' -> GodanRow("か", "き", "け", "こ", if (isIku) "って" else "いて", if (isIku) "った" else "いた")
        'ぐ' -> GodanRow("が", "ぎ", "げ", "ご", "いで", "いだ")
        'す' -> GodanRow("さ", "し", "せ", "そ", "して", "した")
        'つ' -> GodanRow("た", "ち", "て", "と", "って", "った")
        'ぬ' -> GodanRow("な", "に", "ね", "の", "んで", "んだ")
        'ぶ' -> GodanRow("ば", "び", "べ", "ぼ", "んで", "んだ")
        'む' -> GodanRow("ま", "み", "め", "も", "んで", "んだ")
        'る' -> GodanRow("ら", "り", "れ", "ろ", "って", "った")
        else -> null
    }
}
