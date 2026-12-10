package com.kotoba.app.domain.lyrics

import androidx.compose.runtime.Immutable

@Immutable
data class LyricLine(
    val index: Int,
    val timestampMs: Long?,
    val japanese: String,
    val translation: String = ""
)

@Immutable
data class SavedSong(
    val id: String,
    val title: String,
    val artist: String,
    val rawLyrics: String,
    val audioUri: String? = null,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Immutable
data class ParsedLyrics(
    val detectedTitle: String?,
    val detectedArtist: String?,
    val lines: List<LyricLine>
)

@Immutable
data class VocabLexiconLite(
    val stableId: String,
    val kanji: String,
    val reading: String,
    val meaningZh: String,
    val meaningEn: String,
    val posCode: String,
    val posLabel: String,
    val jlptLevel: Int,
    val pitchAccent: Int?
) {
    val displayMeaning: String
        get() = meaningZh.ifBlank { meaningEn }
}

@Immutable
sealed interface LyricToken {
    val surface: String

    @Immutable
    data class Plain(override val surface: String) : LyricToken

    @Immutable
    data class Matched(
        override val surface: String,
        val vocab: VocabLexiconLite,
        val furigana: String? // Non-null when surface contains Kanji
    ) : LyricToken
}

@Immutable
data class AnalyzedLyricLine(
    val line: LyricLine,
    val tokens: List<LyricToken>
)

@Immutable
data class AnalyzedSong(
    val lines: List<AnalyzedLyricLine>,
    val uniqueVocab: List<VocabLexiconLite>
)
