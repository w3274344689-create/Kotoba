package com.kotoba.app.domain.recall

import com.kotoba.app.domain.fsrs.FsrsCard

enum class RecallMode(val badge: String, val tier: Int) {
    // 50-On 5-Stage Reading-Writing-Listening Ladder + Learning Micro-Cards
    KANA_RULE_MICRO_CARD("规律速览 · 5秒开窍", 0),
    L0_KANA_INTRO_TRACE("初识 · 字源与描红", 0),
    L1_KANA_CHOICE("L1 · 50音听音辨形", 1),
    L1_KANA_READING_CHOICE("L2 · 50音看形辨音", 2),
    L3_KANA_BLIND_WRITE("L3 · 听音无字帖默写", 3),
    L4_KANA_CONFUSABLE_DRILL("L4 · 易混假名辨析", 4),
    KANA_MINI_WORD_DECODE("实战 · 假名拼真词", 1),

    // Vocab Intra-Session Acquisition + 4-Tier Objective Review Ladder
    VOCAB_INTRO("新词初识 · 先留印象", 0),
    L1_WORD_RECOGNITION("L1 · 看词辨义", 1),
    L1_VOCAB_READING_CHOICE("L1 · 看汉字选读音", 1),
    L2_VOCAB_AUDIO_CHOICE("L2 · 盲听选释义", 2),
    L4_CONFUSABLE_CHOICE("L2 · 易混词辨析", 2),
    L2_CONTEXT_CLOZE("L3 · 语境完形填空", 3),
    L3_ACTIVE_TYPING("L4 · 假名拼写输出", 4);

    val isObjectiveChoice: Boolean
        get() = this == L1_KANA_CHOICE ||
            this == L1_KANA_READING_CHOICE ||
            this == L4_KANA_CONFUSABLE_DRILL ||
            this == KANA_MINI_WORD_DECODE ||
            this == L1_WORD_RECOGNITION ||
            this == L1_VOCAB_READING_CHOICE ||
            this == L2_VOCAB_AUDIO_CHOICE ||
            this == L4_CONFUSABLE_CHOICE ||
            this == L2_CONTEXT_CLOZE

    val isKanaDrawingMode: Boolean
        get() = this == L0_KANA_INTRO_TRACE || this == L3_KANA_BLIND_WRITE

    val isIntroStage: Boolean
        get() = this == L0_KANA_INTRO_TRACE || this == VOCAB_INTRO
}

data class RecallItem(
    val cardId: String,
    val cardType: String, // "KANA", "KANA_KATA", "VOCAB", "RULE", "MINI_WORD"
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
    val fsrsCard: FsrsCard,
    // Multimodal 50-On + Weak-Memory Superpower Metadata
    val kanaHiragana: String = "",
    val kanaKatakana: String = "",
    val strokeGuideSpec: String = "",
    val originKanji: String = "",
    val isKatakanaTarget: Boolean = false,
    val confusableDiffHint: String = "",
    val kanjiFamilyHints: List<String> = emptyList(),
    val sampleWordText: String = "",
    val sampleWordSpeak: String = "",
    // Intra-session acquisition loop & ephemeral card controls
    val acquisitionStage: Int = 0, // 0=intro/normal, 1=R1, 2=R2, 99=skip-verification gate
    val isEphemeralCard: Boolean = false,
    val ruleCardId: String = "",
    val ruleBulletPoints: List<String> = emptyList(),
    val followUpR1: RecallItem? = null,
    val followUpR2: RecallItem? = null,
    val skipVerifyItem: RecallItem? = null,
    val oneHandFallbackItem: RecallItem? = null
)
