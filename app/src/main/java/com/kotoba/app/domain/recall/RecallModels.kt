package com.kotoba.app.domain.recall

import com.kotoba.app.domain.fsrs.FsrsCard

enum class RecallMode(val badge: String, val tier: Int) {
    L1_KANA_CHOICE("L1 · 50音听音辨形", 1),
    L1_WORD_RECOGNITION("L1 · 听辨与初识回忆", 1),
    L2_CONTEXT_CLOZE("L2 · 语境完形填空", 2),
    L3_ACTIVE_TYPING("L3 · 假名拼写输出", 3),
    L4_CONFUSABLE_CHOICE("L4 · 易混词精准辨析", 4)
}

data class RecallItem(
    val cardId: String,
    val cardType: String, // "KANA" or "VOCAB"
    val mode: RecallMode,
    val promptTitle: String,
    val promptSubtitle: String,
    val mainDisplay: String,
    val speakText: String,
    val expectedAnswer: String,
    val acceptedAnswers: List<String>,
    val choices: List<String> = emptyList(),
    val kanji: String = "",
    val reading: String = "",
    val romaji: String = "",
    val meaningZh: String = "",
    val pitchAccent: Int? = null,
    val posLabel: String = "",
    val contextLabel: String = "",
    val conjugations: List<String> = emptyList(),
    val fullSentence: String = "",
    val sentenceZh: String = "",
    val memoryHint: String = "",
    val fsrsCard: FsrsCard
)
