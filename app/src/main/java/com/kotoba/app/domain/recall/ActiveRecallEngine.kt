package com.kotoba.app.domain.recall

import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.domain.fsrs.CardLearningState
import com.kotoba.app.domain.fsrs.FsrsCard

enum class KanaWeakBias {
    NONE,
    READ_WEAK,   // Recent failure on L2 Kana -> Reading (会写/辨形但不会读)
    WRITE_WEAK   // Recent failure on L3 Blind Write (会读但不会写)
}

/**
 * Multimodal Active Recall Engine for both:
 * 1. 50-On 5-Stage Reading-Writing-Listening Closed Loop (+ Rule Micro-Cards & Triplet Drills)
 * 2. Vocabulary Intra-Session 3-Stage Acquisition Loop & 4-Tier Objective Review Ladder
 */
class ActiveRecallEngine {

    // ==================== VOCAB MODE SELECTION ====================

    fun selectVocabMode(
        card: FsrsCard,
        hasClozeSentence: Boolean,
        hasConfusables: Boolean,
        hasDistinctKanji: Boolean = true
    ): RecallMode {
        if (card.state == CardLearningState.NEW || card.reps == 0) {
            return RecallMode.VOCAB_INTRO
        }
        return when {
            // Tier 1 (Day 1 overnight consolidation, S < 3.0): alternate Meaning <-> Kanji Reading (or Blind Audio for pure kana)
            card.stability < 3.0 -> {
                if (card.reps % 2 == 1) {
                    if (hasDistinctKanji) RecallMode.L1_VOCAB_READING_CHOICE else RecallMode.L2_VOCAB_AUDIO_CHOICE
                } else {
                    RecallMode.L1_WORD_RECOGNITION
                }
            }
            // Tier 2 (3.0 <= S < 8.0): Blind Listening <-> Confusable Meaning Discrimination
            card.stability < 8.0 -> {
                if (card.reps % 2 == 1 && hasConfusables) {
                    RecallMode.L4_CONFUSABLE_CHOICE
                } else {
                    RecallMode.L2_VOCAB_AUDIO_CHOICE
                }
            }
            // Tier 3 (8.0 <= S < 18.0): Interactive 4-Choice Context Cloze (fallback: Meaning -> Word choice)
            card.stability < 18.0 -> {
                if (hasClozeSentence) RecallMode.L2_CONTEXT_CLOZE else RecallMode.L1_WORD_RECOGNITION
            }
            // Tier 4 (S >= 18.0): Free Active Kana/Romaji Typing Production
            else -> RecallMode.L3_ACTIVE_TYPING
        }
    }

    // ==================== KANA MODE SELECTION ====================

    fun selectKanaMode(
        card: FsrsCard,
        weakBias: KanaWeakBias = KanaWeakBias.NONE
    ): RecallMode {
        // Brand-new kana always begins with Stage 0 (Intro + Stroke Tracing)
        if (card.state == CardLearningState.NEW || card.reps == 0) {
            return RecallMode.L0_KANA_INTRO_TRACE
        }
        // Reading-Writing Weak-Bias Auto-Correction from recent review_logs!
        if (weakBias == KanaWeakBias.READ_WEAK) return RecallMode.L1_KANA_READING_CHOICE
        if (weakBias == KanaWeakBias.WRITE_WEAK) return RecallMode.L3_KANA_BLIND_WRITE

        return when {
            // Day 1 (reps == 1 or low stability): Reverse Kana -> Reading (defeats "会写不会读"!)
            card.reps == 1 || card.stability < 2.5 -> RecallMode.L1_KANA_READING_CHOICE
            // Stage 3 (stability 2.5..10.0 or every 3rd review): Blind Writing + Overlay Self-Check (defeats "会读不会写"!)
            card.stability < 10.0 && (card.reps == 2 || card.reps % 3 == 2) -> RecallMode.L3_KANA_BLIND_WRITE
            // Stage 4 (high stability or lapsed card): Confusable Twins / Hira<->Kata Cross Drill
            card.stability >= 10.0 || card.lapses >= 1 -> {
                when (card.reps % 3) {
                    0 -> RecallMode.L4_KANA_CONFUSABLE_DRILL
                    1 -> RecallMode.L1_KANA_READING_CHOICE
                    else -> RecallMode.L3_KANA_BLIND_WRITE
                }
            }
            else -> RecallMode.L1_KANA_CHOICE
        }
    }

    // ==================== KANA QUESTION BUILDER ====================

    fun buildKanaQuestion(
        target: KanaEntity,
        allKana: List<KanaEntity>,
        fsrsCard: FsrsCard,
        useKatakana: Boolean = false,
        forcedMode: RecallMode? = null,
        weakBias: KanaWeakBias = KanaWeakBias.NONE,
        acquisitionStage: Int = 0
    ): RecallItem {
        val mode = forcedMode ?: selectKanaMode(fsrsCard, weakBias)
        val symbol = if (useKatakana) target.katakana else target.hiragana
        val scriptLabel = if (useKatakana) "片假名" else "平假名"
        val resolvedStroke = KanaStrokeRegistry.resolveStrokeSpec(
            kanaChar = symbol,
            dbSpec = if (useKatakana) target.strokeGuideKatakana else target.strokeGuideHiragana
        )
        val originKanji = KanaStrokeRegistry.originKanjiFor(symbol)
        val diffHint = KanaConfusableRegistry.diffHintFor(symbol, useKatakana)
        val sampleWordSpeak = extractSampleWordReading(target.sampleWord, target.hiragana)
        val categoryBadge = when (target.category) {
            "SEION" -> "清音"
            "DAKUON" -> "浊音"
            "YOUON" -> "拗音"
            else -> "假名"
        }

        // Stage 0: Initial Encoding + Guided Stroke Tracing (+ pre-built intra-session R1 listening check!)
        if (mode == RecallMode.L0_KANA_INTRO_TRACE) {
            val r1Listen = buildKanaQuestion(
                target = target,
                allKana = allKana,
                fsrsCard = fsrsCard,
                useKatakana = useKatakana,
                forcedMode = RecallMode.L1_KANA_CHOICE,
                acquisitionStage = 1
            )
            val skipGate = buildKanaQuestion(
                target = target,
                allKana = allKana,
                fsrsCard = fsrsCard,
                useKatakana = useKatakana,
                forcedMode = RecallMode.L1_KANA_READING_CHOICE,
                acquisitionStage = 99
            ).copy(followUpR1 = r1Listen)

            return RecallItem(
                cardId = fsrsCard.cardId,
                cardType = fsrsCard.cardType,
                mode = RecallMode.L0_KANA_INTRO_TRACE,
                promptTitle = "新学$scriptLabel · 听音看字源，顺手描一遍",
                promptSubtitle = "音 + 形 + 源汉字 + 手写四维锚定，记不住也能靠肌肉想起来",
                mainDisplay = symbol,
                speakText = target.hiragana,
                expectedAnswer = symbol,
                acceptedAnswers = listOf(symbol, target.romaji, target.hiragana, target.katakana),
                kanji = "${target.hiragana} / ${target.katakana}",
                reading = target.hiragana,
                romaji = target.romaji,
                meaningZh = "罗马音 ${target.romaji} · ${target.sampleWord}",
                posLabel = "${target.rowGroup} · $categoryBadge",
                contextLabel = if (useKatakana) "片假名轨道" else "平假名筑基",
                memoryHint = target.originMnemonic,
                fsrsCard = fsrsCard,
                kanaHiragana = target.hiragana,
                kanaKatakana = target.katakana,
                strokeGuideSpec = resolvedStroke,
                originKanji = originKanji,
                isKatakanaTarget = useKatakana,
                confusableDiffHint = diffHint,
                sampleWordText = target.sampleWord,
                sampleWordSpeak = sampleWordSpeak,
                acquisitionStage = 0,
                followUpR1 = r1Listen,
                skipVerifyItem = skipGate
            )
        }

        // Stage 2: Kana -> Reading (strictly NO pre-speak, NO rowGroup spoiler, confusable-glyph reading traps!)
        if (mode == RecallMode.L1_KANA_READING_CHOICE) {
            val distractors = KanaConfusableRegistry.pickConfusableKana(
                target = target,
                allKana = allKana,
                useKatakana = useKatakana,
                count = 3,
                uniqueRomaji = true,
                strictConfusableOnly = false
            ).map { it.romaji }
            val choices = (distractors + target.romaji).distinct().shuffled()

            return RecallItem(
                cardId = fsrsCard.cardId,
                cardType = fsrsCard.cardType,
                mode = RecallMode.L1_KANA_READING_CHOICE,
                promptTitle = "看$scriptLabel，选出它的正确读音",
                promptSubtitle = "先在脑中拼读（含形近字读音陷阱），选后播音核对",
                mainDisplay = symbol,
                speakText = target.hiragana,
                expectedAnswer = target.romaji,
                acceptedAnswers = listOf(target.romaji, symbol, target.hiragana, target.katakana),
                choices = choices,
                kanji = "${target.hiragana} / ${target.katakana}",
                reading = target.hiragana,
                romaji = target.romaji,
                meaningZh = "罗马音 ${target.romaji} · ${target.sampleWord}",
                posLabel = categoryBadge,
                contextLabel = if (useKatakana) "片假名辨音" else "平假名辨音",
                memoryHint = target.originMnemonic,
                fsrsCard = fsrsCard,
                kanaHiragana = target.hiragana,
                kanaKatakana = target.katakana,
                strokeGuideSpec = resolvedStroke,
                originKanji = originKanji,
                isKatakanaTarget = useKatakana,
                confusableDiffHint = diffHint,
                sampleWordText = target.sampleWord,
                sampleWordSpeak = sampleWordSpeak,
                acquisitionStage = acquisitionStage
            )
        }

        // Stage 3: Blind Writing + Overlay Self-Check (defeats "会读不会写"!, with 1-hand choice fallback)
        if (mode == RecallMode.L3_KANA_BLIND_WRITE) {
            val fallbackChoice = buildKanaQuestion(
                target = target,
                allKana = allKana,
                fsrsCard = fsrsCard,
                useKatakana = useKatakana,
                forcedMode = RecallMode.L1_KANA_CHOICE,
                acquisitionStage = acquisitionStage
            )
            val blankWordHint = buildBlankedSampleWord(target.sampleWord, symbol, target.hiragana)

            return RecallItem(
                cardId = fsrsCard.cardId,
                cardType = fsrsCard.cardType,
                mode = RecallMode.L3_KANA_BLIND_WRITE,
                promptTitle = "听发音，在空白格默写对应$scriptLabel",
                promptSubtitle = if (blankWordHint.isNotBlank()) "拼词提示：$blankWordHint" else "写完后点击「叠字核对」对比标准字形",
                mainDisplay = target.romaji,
                speakText = target.hiragana,
                expectedAnswer = symbol,
                acceptedAnswers = listOf(symbol, target.romaji, target.hiragana, target.katakana),
                kanji = "${target.hiragana} / ${target.katakana}",
                reading = target.hiragana,
                romaji = target.romaji,
                meaningZh = "罗马音 ${target.romaji} · ${target.sampleWord}",
                posLabel = categoryBadge,
                contextLabel = if (useKatakana) "片假名默写" else "平假名默写",
                memoryHint = target.originMnemonic,
                fsrsCard = fsrsCard,
                kanaHiragana = target.hiragana,
                kanaKatakana = target.katakana,
                strokeGuideSpec = resolvedStroke,
                originKanji = originKanji,
                isKatakanaTarget = useKatakana,
                confusableDiffHint = diffHint,
                sampleWordText = target.sampleWord,
                sampleWordSpeak = sampleWordSpeak,
                acquisitionStage = acquisitionStage,
                oneHandFallbackItem = fallbackChoice
            )
        }

        // Stage 4: Confusable Twins Discrimination (or Hira<->Kata cross-recognition when high stability!)
        if (mode == RecallMode.L4_KANA_CONFUSABLE_DRILL) {
            val crossToKatakana = !useKatakana && fsrsCard.stability >= 14.0 && fsrsCard.reps % 2 == 0
            val answerSym = if (crossToKatakana) target.katakana else symbol
            val distractors = KanaConfusableRegistry.pickConfusableKana(
                target = target,
                allKana = allKana,
                useKatakana = useKatakana || crossToKatakana,
                count = 3,
                uniqueRomaji = false,
                strictConfusableOnly = true
            ).map { if (useKatakana || crossToKatakana) it.katakana else it.hiragana }
            val choices = (distractors + answerSym).distinct().shuffled()

            val effectiveDiffHint = KanaConfusableRegistry.diffHintFor(answerSym, useKatakana || crossToKatakana)
                .ifBlank { diffHint }

            return RecallItem(
                cardId = fsrsCard.cardId,
                cardType = fsrsCard.cardType,
                mode = RecallMode.L4_KANA_CONFUSABLE_DRILL,
                promptTitle = if (crossToKatakana) {
                    "平片互认：选出「${target.hiragana}」对应的片假名"
                } else {
                    "易混辨析：听发音，在形近双胞胎里精准挑出它"
                },
                promptSubtitle = if (crossToKatakana) {
                    "仔细看笔画起收与点画方向"
                } else {
                    "纯听音辨形 · 专治形近混淆"
                },
                mainDisplay = if (crossToKatakana) target.hiragana else "",
                speakText = target.hiragana,
                expectedAnswer = answerSym,
                acceptedAnswers = listOf(answerSym, target.romaji, target.hiragana, target.katakana),
                choices = choices,
                kanji = "${target.hiragana} / ${target.katakana}",
                reading = target.hiragana,
                romaji = target.romaji,
                meaningZh = "罗马音 ${target.romaji} · ${target.sampleWord}",
                posLabel = categoryBadge,
                contextLabel = "高阶易混辨析",
                memoryHint = target.originMnemonic,
                fsrsCard = fsrsCard,
                kanaHiragana = target.hiragana,
                kanaKatakana = target.katakana,
                strokeGuideSpec = KanaStrokeRegistry.resolveStrokeSpec(answerSym),
                originKanji = KanaStrokeRegistry.originKanjiFor(answerSym),
                isKatakanaTarget = useKatakana || crossToKatakana,
                confusableDiffHint = effectiveDiffHint,
                sampleWordText = target.sampleWord,
                sampleWordSpeak = sampleWordSpeak,
                acquisitionStage = acquisitionStage
            )
        }

        // Stage 1: Pure Audio -> Kana (NO romaji spoiler on main hero, NO rowGroup spoiler, smart confusable distractors!)
        val distractors = KanaConfusableRegistry.pickConfusableKana(
            target = target,
            allKana = allKana,
            useKatakana = useKatakana,
            count = 3,
            uniqueRomaji = false,
            strictConfusableOnly = false
        ).map { if (useKatakana) it.katakana else it.hiragana }
        val choices = (distractors + symbol).distinct().shuffled()

        return RecallItem(
            cardId = fsrsCard.cardId,
            cardType = fsrsCard.cardType,
            mode = RecallMode.L1_KANA_CHOICE,
            promptTitle = "听发音，选出对应的$scriptLabel",
            promptSubtitle = "点击声波按钮可反复听读 · 静音时可点下方提示",
            mainDisplay = "", // Hidden by default so learner listens with ears instead of reading romaji!
            speakText = target.hiragana,
            expectedAnswer = symbol,
            acceptedAnswers = listOf(symbol, target.hiragana, target.katakana, target.romaji),
            choices = choices,
            kanji = "${target.hiragana} / ${target.katakana}",
            reading = target.hiragana,
            romaji = target.romaji,
            meaningZh = "罗马音 ${target.romaji} · ${target.sampleWord}",
            posLabel = categoryBadge,
            contextLabel = if (useKatakana) "片假名听辨" else "平假名听辨",
            memoryHint = target.originMnemonic,
            fsrsCard = fsrsCard,
            kanaHiragana = target.hiragana,
            kanaKatakana = target.katakana,
            strokeGuideSpec = resolvedStroke,
            originKanji = originKanji,
            isKatakanaTarget = useKatakana,
            confusableDiffHint = diffHint,
            sampleWordText = target.sampleWord,
            sampleWordSpeak = sampleWordSpeak,
            acquisitionStage = acquisitionStage
        )
    }

    /**
     * Builds the 5-second rule micro-cards shown once when unlocking Dakuon, Youon, or N5 Vocab.
     */
    fun buildRuleMicroCard(ruleId: String): RecallItem {
        return when (ruleId) {
            "DAKUON_RULE" -> RecallItem(
                cardId = "rule_dakuon",
                cardType = "RULE",
                mode = RecallMode.KANA_RULE_MICRO_CARD,
                promptTitle = "清音 46 全通关！5 秒看懂浊音与半浊音",
                promptSubtitle = "不用死背 25 个新字——全都是你刚学会的清音加小尾巴！",
                mainDisplay = "か → が  ·  は → ば / ぱ",
                speakText = "かが はばぱ",
                expectedAnswer = "",
                acceptedAnswers = emptyList(),
                kanji = "浊音「゛」与半浊音「゜」规律",
                meaningZh = "只需记住 4 组声母变化，25 个字秒懂",
                fsrsCard = FsrsCard(cardId = "rule_dakuon", cardType = "RULE"),
                isEphemeralCard = true,
                ruleCardId = ruleId,
                ruleBulletPoints = listOf(
                    "か行 + ゛ → が行（k → g，如 か ka → が ga）",
                    "さ行 + ゛ → ざ行（s → z，注意 し → じ 读 ji）",
                    "た行 + ゛ → だ行（t → d，ち→ぢ读 ji、つ→づ读 zu）",
                    "は行 + ゛ → ば行（h → b）；は行 + ゜ → ぱ行（h → p）"
                )
            )
            "YOUON_RULE" -> RecallItem(
                cardId = "rule_youon",
                cardType = "RULE",
                mode = RecallMode.KANA_RULE_MICRO_CARD,
                promptTitle = "浊音通关！5 秒看懂 33 个拗音拼读",
                promptSubtitle = "不需要背新字形，像中文拼音一样把两个音快速拼成 1 拍！",
                mainDisplay = "き + ゃ = きゃ (kya)",
                speakText = "きゃ きゅ きょ",
                expectedAnswer = "",
                acceptedAnswers = emptyList(),
                kanji = "拗音拼读规律（i段 + 小写 ゃ / ゅ / ょ）",
                meaningZh = "大字 i 段假名 + 右下角小写 ゃ/ゅ/ょ = 滑音合读",
                fsrsCard = FsrsCard(cardId = "rule_youon", cardType = "RULE"),
                isEphemeralCard = true,
                ruleCardId = ruleId,
                ruleBulletPoints = listOf(
                    "き(ki) + ゃ(ya) → きゃ(kya)，快速连读成 1 拍",
                    "し(shi) + ゃ/ゅ/ょ → しゃ(sha) / しゅ(shu) / しょ(sho)",
                    "ち(chi) + ゃ/ゅ/ょ → ちゃ(cha) / ちゅ(chu) / ちょ(cho)",
                    "注意对比：きょ(kyo 1拍) ≠ きよ(kiyo 2拍)"
                )
            )
            else -> RecallItem(
                cardId = "rule_sokuon_choon",
                cardType = "RULE",
                mode = RecallMode.KANA_RULE_MICRO_CARD,
                promptTitle = "🎉 104 个平假名全部打通！解锁 N5 核心词库",
                promptSubtitle = "开始背单词前，5 秒认识最后 2 个高频节奏符号",
                mainDisplay = "っ（促音顿1拍） · ー（长音拖1拍）",
                speakText = "きって コーヒー",
                expectedAnswer = "",
                acceptedAnswers = emptyList(),
                kanji = "促音「っ」与长音「ー」速览",
                meaningZh = "掌握这两个节奏符，N5 86% 单词现在就能直接拼读！",
                fsrsCard = FsrsCard(cardId = "rule_sokuon_choon", cardType = "RULE"),
                isEphemeralCard = true,
                ruleCardId = "SOKUON_CHOON_RULE",
                ruleBulletPoints = listOf(
                    "促音 小「っ」：不单独发音，憋气停顿 1 拍（例：きって ki-tte 邮票）",
                    "平假名长音：元音后加 あ/い/う/え/お 拉长 1 拍（例：おかあさん 妈妈）",
                    "片假名长音「ー」：把前面元音拉长 1 拍（例：コーヒー 咖啡）",
                    "接下来每轮主攻 N5 核心词，同时少量顺带学片假名！"
                )
            )
        }
    }

    /**
     * Builds a 30-second high-contrast 6-question Confusable Triplet micro-drill
     * (e.g. ぬ / め / ね or シ / ツ / ソ) forcing perceptual contrast!
     */
    fun buildConfusableTripletItems(
        target: KanaEntity,
        allKana: List<KanaEntity>,
        useKatakana: Boolean
    ): List<RecallItem> {
        val triplet = KanaConfusableRegistry.pickConfusableTriplet(target, allKana, useKatakana)
        if (triplet.size < 2) return emptyList()
        val items = mutableListOf<RecallItem>()
        // 2 rounds × 3 characters = 6 rapid contrast questions (alternating Sound->Kana & Kana->Reading)
        for (round in 0..1) {
            for (kana in triplet.shuffled()) {
                val sym = if (useKatakana) kana.katakana else kana.hiragana
                val choices = if (round == 0) {
                    triplet.map { if (useKatakana) it.katakana else it.hiragana }.distinct().shuffled()
                } else {
                    triplet.map { it.romaji }.distinct().shuffled()
                }
                val isReadMode = round == 1
                items += RecallItem(
                    cardId = "triplet_${kana.stableId}_$round",
                    cardType = if (useKatakana) "KANA_KATA" else "KANA",
                    mode = if (isReadMode) RecallMode.L1_KANA_READING_CHOICE else RecallMode.L4_KANA_CONFUSABLE_DRILL,
                    promptTitle = if (isReadMode) "三胞胎快辨 · 这一个怎么读？" else "三胞胎快辨 · 听发音选出它",
                    promptSubtitle = "高频对比差异，30 秒攻克形近死穴",
                    mainDisplay = if (isReadMode) sym else "",
                    speakText = kana.hiragana,
                    expectedAnswer = if (isReadMode) kana.romaji else sym,
                    acceptedAnswers = listOf(sym, kana.romaji),
                    choices = choices,
                    kanji = "${kana.hiragana} / ${kana.katakana}",
                    reading = kana.hiragana,
                    romaji = kana.romaji,
                    meaningZh = "罗马音 ${kana.romaji} · ${kana.sampleWord}",
                    posLabel = "30秒三胞胎",
                    contextLabel = "易混专治",
                    memoryHint = kana.originMnemonic,
                    fsrsCard = FsrsCard(cardId = "triplet_${kana.stableId}_$round", cardType = "MINI_WORD"),
                    kanaHiragana = kana.hiragana,
                    kanaKatakana = kana.katakana,
                    strokeGuideSpec = KanaStrokeRegistry.resolveStrokeSpec(sym),
                    originKanji = KanaStrokeRegistry.originKanjiFor(sym),
                    isKatakanaTarget = useKatakana,
                    confusableDiffHint = KanaConfusableRegistry.diffHintFor(sym, useKatakana),
                    sampleWordText = kana.sampleWord,
                    sampleWordSpeak = extractSampleWordReading(kana.sampleWord, kana.hiragana),
                    isEphemeralCard = true
                )
            }
        }
        return items
    }

    // ==================== VOCAB QUESTION BUILDER ====================

    fun buildVocabQuestion(
        target: VocabEntity,
        allVocab: List<VocabEntity>,
        fsrsCard: FsrsCard,
        forcedMode: RecallMode? = null,
        kanjiFamilyHints: List<String> = emptyList(),
        acquisitionStage: Int = 0
    ): RecallItem {
        val displayMeaning = target.displayMeaning
        val headword = target.kanji.ifBlank { target.reading }
        val hasDistinctKanji = target.kanji.isNotBlank() && target.kanji != target.reading
        val hasCloze = target.exampleCloze.isNotBlank() && target.exampleJa.isNotBlank()

        val samePosDistractors = allVocab
            .filter {
                it.stableId != target.stableId &&
                    it.posCode == target.posCode &&
                    it.displayMeaning.isNotBlank() &&
                    it.displayMeaning != displayMeaning
            }
            .ifEmpty {
                allVocab.filter {
                    it.stableId != target.stableId &&
                        it.displayMeaning.isNotBlank() &&
                        it.displayMeaning != displayMeaning
                }
            }

        val requestedMode = forcedMode ?: selectVocabMode(
            card = fsrsCard,
            hasClozeSentence = hasCloze,
            hasConfusables = samePosDistractors.size >= 3,
            hasDistinctKanji = hasDistinctKanji
        )

        val mode = when {
            requestedMode == RecallMode.L2_CONTEXT_CLOZE && !hasCloze -> RecallMode.L1_WORD_RECOGNITION
            requestedMode == RecallMode.L4_CONFUSABLE_CHOICE && samePosDistractors.size < 3 -> RecallMode.L1_WORD_RECOGNITION
            requestedMode == RecallMode.L1_VOCAB_READING_CHOICE && !hasDistinctKanji -> RecallMode.L2_VOCAB_AUDIO_CHOICE
            else -> requestedMode
        }

        val conjugations = target.conjugationsPipe
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val accepted = listOf(
            target.reading,
            target.romaji,
            headword
        ).map { normalizeAnswer(it) }.distinct()

        // Stage 0: Clean Minimal New-Word Intro + Pre-built R1 (Meaning) & R2 (Reading/Audio) & Skip Gate!
        if (mode == RecallMode.VOCAB_INTRO) {
            val r2Mode = if (hasDistinctKanji) RecallMode.L1_VOCAB_READING_CHOICE else RecallMode.L2_VOCAB_AUDIO_CHOICE
            val r2Item = buildVocabQuestion(
                target = target,
                allVocab = allVocab,
                fsrsCard = fsrsCard,
                forcedMode = r2Mode,
                kanjiFamilyHints = kanjiFamilyHints,
                acquisitionStage = 2
            )
            val r1Item = buildVocabQuestion(
                target = target,
                allVocab = allVocab,
                fsrsCard = fsrsCard,
                forcedMode = RecallMode.L1_WORD_RECOGNITION,
                kanjiFamilyHints = kanjiFamilyHints,
                acquisitionStage = 1
            ).copy(followUpR2 = r2Item)

            val skipVerify = buildVocabQuestion(
                target = target,
                allVocab = allVocab,
                fsrsCard = fsrsCard,
                forcedMode = r2Mode,
                kanjiFamilyHints = kanjiFamilyHints,
                acquisitionStage = 99
            ).copy(followUpR1 = r1Item)

            return RecallItem(
                cardId = target.stableId,
                cardType = "VOCAB",
                mode = RecallMode.VOCAB_INTRO,
                promptTitle = "新词初识 · 听音念一遍，先留个第一印象",
                promptSubtitle = "不需要死背全部细节，等会分 2 步小测帮你牢牢锁住",
                mainDisplay = headword,
                speakText = target.reading,
                expectedAnswer = displayMeaning,
                acceptedAnswers = accepted,
                kanji = headword,
                reading = target.reading,
                romaji = target.romaji,
                meaningZh = displayMeaning,
                pitchAccent = target.pitchAccent,
                posLabel = target.posLabel,
                contextLabel = target.contextLabel,
                conjugations = conjugations,
                fullSentence = target.exampleJa,
                sentenceZh = target.exampleZh,
                memoryHint = target.memoryTip,
                fsrsCard = fsrsCard,
                kanjiFamilyHints = kanjiFamilyHints,
                acquisitionStage = 0,
                followUpR1 = r1Item,
                followUpR2 = r2Item,
                skipVerifyItem = skipVerify
            )
        }

        // Build objective 4-choice options for all choice modes (ZERO passive flip cards!)
        val meaningChoices = if (samePosDistractors.size >= 3) {
            (samePosDistractors.shuffled().take(3).map { it.displayMeaning } + displayMeaning).distinct().shuffled()
        } else {
            val extra = allVocab
                .filter { it.stableId != target.stableId && it.displayMeaning.isNotBlank() && it.displayMeaning != displayMeaning }
                .shuffled()
                .take(3)
                .map { it.displayMeaning }
            (extra + displayMeaning).distinct().shuffled()
        }

        val readingChoices = if (mode == RecallMode.L1_VOCAB_READING_CHOICE) {
            val distReadings = allVocab
                .filter { it.stableId != target.stableId && it.reading.isNotBlank() && it.reading != target.reading }
                .sortedBy { kotlin.math.abs(it.reading.length - target.reading.length) }
                .take(18)
                .shuffled()
                .distinctBy { it.reading }
                .take(3)
                .map { it.reading }
            (distReadings + target.reading).distinct().shuffled()
        } else emptyList()

        val clozeChoices = if (mode == RecallMode.L2_CONTEXT_CLOZE) {
            val distWords = samePosDistractors
                .shuffled()
                .map { it.kanji.ifBlank { it.reading } }
                .filter { it != headword }
                .distinct()
                .take(3)
            (distWords + headword).distinct().shuffled()
        } else emptyList()

        val (choices, expected) = when (mode) {
            RecallMode.L1_WORD_RECOGNITION -> meaningChoices to displayMeaning
            RecallMode.L1_VOCAB_READING_CHOICE -> readingChoices to target.reading
            RecallMode.L2_VOCAB_AUDIO_CHOICE -> meaningChoices to displayMeaning
            RecallMode.L4_CONFUSABLE_CHOICE -> meaningChoices to displayMeaning
            RecallMode.L2_CONTEXT_CLOZE -> clozeChoices to headword
            else -> emptyList<String>() to target.reading
        }

        val (title, subtitle, mainDisplay) = when (mode) {
            RecallMode.L1_WORD_RECOGNITION -> Triple(
                if (acquisitionStage == 1) "初学第 1 关 · 选出这个词的核心意思" else "看词辨义 · 选出准确释义",
                "别靠蒙，先在心里默念读音再选",
                headword
            )
            RecallMode.L1_VOCAB_READING_CHOICE -> Triple(
                if (acquisitionStage == 2) "初学第 2 关 · 不播音，选出它的日语读音"
                else if (acquisitionStage == 99) "验真挑战 · 选出它的准确日语读音"
                else "汉字验音 · 选出正确的假名读音",
                "打破「看汉字猜意思但不会读」· 选后播音核对",
                headword
            )
            RecallMode.L2_VOCAB_AUDIO_CHOICE -> Triple(
                if (acquisitionStage == 2) "初学第 2 关 · 盲听发音，选出对应意思"
                else if (acquisitionStage == 99) "验真挑战 · 听发音选出准确词义"
                else "盲听辨义 · 听日语发音选出词义",
                "点击喇叭可重听慢速 · 训练耳朵直接反应",
                "" // Hide spelling so learner truly listens!
            )
            RecallMode.L4_CONFUSABLE_CHOICE -> Triple(
                "易混辨析 · 从同类词义中选出精准含义",
                "已隐藏读音剧透 · 请凭字形独立辨析",
                headword
            )
            RecallMode.L2_CONTEXT_CLOZE -> Triple(
                "语境完形 · 选出填入空缺处的单词",
                if (target.exampleZh.isNotBlank()) "中文语境：${target.exampleZh}" else "结合整句语境选出最贴切的词",
                target.exampleCloze
            )
            RecallMode.L3_ACTIVE_TYPING -> Triple(
                "高阶产出 · 拼写它的平假名或罗马音",
                if (hasDistinctKanji) "释义：$displayMeaning" else "根据中文意思拼出日语读音",
                if (hasDistinctKanji) headword else displayMeaning
            )
            else -> Triple("回忆并选出正确答案", "", headword)
        }

        return RecallItem(
            cardId = target.stableId,
            cardType = "VOCAB",
            mode = mode,
            promptTitle = title,
            promptSubtitle = subtitle,
            mainDisplay = mainDisplay,
            speakText = if (mode == RecallMode.L2_CONTEXT_CLOZE && target.exampleJa.isNotBlank()) {
                target.exampleJa
            } else {
                target.reading
            },
            expectedAnswer = expected,
            acceptedAnswers = accepted,
            choices = choices,
            kanji = headword,
            reading = target.reading,
            romaji = target.romaji,
            meaningZh = displayMeaning,
            pitchAccent = target.pitchAccent,
            posLabel = target.posLabel,
            contextLabel = target.contextLabel,
            conjugations = conjugations,
            fullSentence = target.exampleJa,
            sentenceZh = target.exampleZh,
            memoryHint = target.memoryTip,
            fsrsCard = fsrsCard,
            kanjiFamilyHints = kanjiFamilyHints,
            acquisitionStage = acquisitionStage
        )
    }

    fun checkTypedAnswer(userInput: String, item: RecallItem): Boolean {
        val cleaned = normalizeAnswer(userInput)
        if (cleaned.isEmpty()) return false
        return item.acceptedAnswers.any { it == cleaned }
    }

    fun normalizeAnswer(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace(" ", "")
            .replace("　", "")
    }

    private fun extractSampleWordReading(sampleWord: String, fallbackKana: String): String {
        val trimmed = sampleWord.trim()
        if (trimmed.isEmpty()) return fallbackKana
        // Typical format: "ゆき (雪) 雪" or "あめ（雨）" -> take leading kana token before space/(
        val token = trimmed.split(" ", "(", "（", "·", "-", "—").firstOrNull()?.trim().orEmpty()
        return if (token.isNotEmpty()) token else fallbackKana
    }

    private fun buildBlankedSampleWord(sampleWord: String, targetSymbol: String, targetHiragana: String): String {
        if (sampleWord.isBlank()) return ""
        return when {
            sampleWord.contains(targetSymbol) -> sampleWord.replaceFirst(targetSymbol, "＿")
            sampleWord.contains(targetHiragana) -> sampleWord.replaceFirst(targetHiragana, "＿")
            else -> ""
        }
    }
}
