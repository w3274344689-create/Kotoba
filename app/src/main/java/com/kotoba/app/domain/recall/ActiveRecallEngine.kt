package com.kotoba.app.domain.recall

import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.domain.fsrs.FsrsCard

/**
 * Selects the optimal Active Recall exercise tier based on card FSRS Stability (S)
 * and evaluates user production input cleanly (accepting Hiragana, Katakana, or Romaji).
 */
class ActiveRecallEngine {

    fun selectVocabMode(card: FsrsCard, hasClozeSentence: Boolean, hasConfusables: Boolean): RecallMode {
        return when {
            card.stability < 2.0 -> RecallMode.L1_WORD_RECOGNITION
            card.stability < 7.0 && hasClozeSentence -> RecallMode.L2_CONTEXT_CLOZE
            card.stability < 21.0 -> RecallMode.L3_ACTIVE_TYPING
            hasConfusables -> RecallMode.L4_CONFUSABLE_CHOICE
            hasClozeSentence -> RecallMode.L2_CONTEXT_CLOZE
            else -> RecallMode.L3_ACTIVE_TYPING
        }
    }

    fun buildKanaQuestion(
        target: KanaEntity,
        allKana: List<KanaEntity>,
        fsrsCard: FsrsCard,
        useKatakana: Boolean = false
    ): RecallItem {
        val symbol = if (useKatakana) target.katakana else target.hiragana
        val distractors = allKana
            .filter { it.stableId != target.stableId && it.category == target.category }
            .shuffled()
            .take(3)
            .map { if (useKatakana) it.katakana else it.hiragana }

        val choices = (distractors + symbol).distinct().shuffled()
        val scriptLabel = if (useKatakana) "片假名" else "平假名"

        return RecallItem(
            cardId = target.stableId,
            cardType = "KANA",
            mode = RecallMode.L1_KANA_CHOICE,
            promptTitle = "听发音，选出对应「${target.romaji}」的$scriptLabel",
            promptSubtitle = "${target.rowGroup} · 点击喇叭可反复听读",
            mainDisplay = target.romaji,
            speakText = target.hiragana,
            expectedAnswer = symbol,
            acceptedAnswers = listOf(symbol, target.hiragana, target.katakana, target.romaji),
            choices = choices,
            kanji = "${target.hiragana} / ${target.katakana}",
            reading = target.hiragana,
            romaji = target.romaji,
            meaningZh = "罗马音 ${target.romaji} · ${target.sampleWord}",
            posLabel = target.rowGroup,
            contextLabel = "Stage 0 · 五十音",
            memoryHint = target.originMnemonic,
            fsrsCard = fsrsCard
        )
    }

    fun buildVocabQuestion(
        target: VocabEntity,
        allVocab: List<VocabEntity>,
        fsrsCard: FsrsCard,
        forcedMode: RecallMode? = null
    ): RecallItem {
        val displayMeaning = target.displayMeaning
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
            hasConfusables = samePosDistractors.size >= 3
        )
        val mode = when {
            requestedMode == RecallMode.L2_CONTEXT_CLOZE && !hasCloze -> RecallMode.L1_WORD_RECOGNITION
            requestedMode == RecallMode.L4_CONFUSABLE_CHOICE && samePosDistractors.size < 3 -> RecallMode.L1_WORD_RECOGNITION
            else -> requestedMode
        }

        val conjugations = target.conjugationsPipe
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val accepted = listOf(
            target.reading,
            target.romaji,
            target.kanji.ifBlank { target.reading }
        ).map { normalizeAnswer(it) }.distinct()

        val choices = if (mode == RecallMode.L4_CONFUSABLE_CHOICE) {
            (samePosDistractors.shuffled().take(3).map { it.displayMeaning } + displayMeaning).shuffled()
        } else {
            emptyList()
        }

        val pitchSuffix = target.pitchAccent?.let { " [$it]" } ?: ""

        val (title, subtitle, mainDisplay) = when (mode) {
            RecallMode.L1_WORD_RECOGNITION -> Triple(
                "先在脑中主动回忆读音与词义",
                "避免直接偷看答案，提取后再核对",
                target.kanji.ifBlank { target.reading }
            )
            RecallMode.L2_CONTEXT_CLOZE -> Triple(
                "根据语境回忆空缺处的日语单词",
                if (target.exampleZh.isNotBlank()) "中文语境：${target.exampleZh}" else "结合句子语境回忆空缺词",
                target.exampleCloze
            )
            RecallMode.L3_ACTIVE_TYPING -> Triple(
                "主动拼写该词的平假名或罗马音",
                "释义：$displayMeaning",
                target.kanji.ifBlank { displayMeaning }
            )
            RecallMode.L4_CONFUSABLE_CHOICE -> Triple(
                "从同类词性易混释义中选出精准含义",
                "读音：${target.reading}$pitchSuffix",
                target.kanji.ifBlank { target.reading }
            )
            RecallMode.L1_KANA_CHOICE -> Triple(
                "选出正确读音",
                "",
                target.reading
            )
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
            expectedAnswer = if (mode == RecallMode.L4_CONFUSABLE_CHOICE) displayMeaning else target.reading,
            acceptedAnswers = accepted,
            choices = choices,
            kanji = target.kanji.ifBlank { target.reading },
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
            fsrsCard = fsrsCard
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
}
