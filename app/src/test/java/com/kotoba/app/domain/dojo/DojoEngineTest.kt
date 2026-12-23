package com.kotoba.app.domain.dojo

import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.content.VocabEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DojoEngineTest {

    private fun sampleKana(): List<KanaEntity> = listOf(
        KanaEntity("k1", "し", "シ", "shi", "SEION", "さ行", 1, "", "", "", ""),
        KanaEntity("k2", "つ", "ツ", "tsu", "SEION", "た行", 2, "", "", "", ""),
        KanaEntity("k3", "そ", "ソ", "so", "SEION", "さ行", 3, "", "", "", ""),
        KanaEntity("k4", "ん", "ン", "n", "SEION", "わ行", 4, "", "", "", ""),
        KanaEntity("k5", "あ", "ア", "a", "SEION", "あ行", 5, "", "", "", ""),
        KanaEntity("k6", "ぎゃ", "ギャ", "gya", "YOUON", "ぎゃ行", 6, "", "", "", "")
    )

    private fun sampleVocab(): List<VocabEntity> = listOf(
        VocabEntity(
            stableId = "v1",
            kanji = "買う",
            reading = "かう",
            romaji = "kau",
            meaningZh = "买",
            posCode = "V5",
            posLabel = "五段动词",
            contextCode = "SHOPPING",
            contextLabel = "购物",
            jlptLevel = 5,
            pitchAccent = 0,
            conjugationsPipe = "ます形: 買います|て形: 買って|ない形: 買わない|た形: 買った",
            exampleJa = "",
            exampleCloze = "",
            exampleZh = "",
            memoryTip = ""
        ),
        VocabEntity(
            stableId = "v2",
            kanji = "食べる",
            reading = "たべる",
            romaji = "taberu",
            meaningZh = "吃",
            posCode = "V1",
            posLabel = "一段动词",
            contextCode = "DINING",
            contextLabel = "点餐",
            jlptLevel = 5,
            pitchAccent = 2,
            conjugationsPipe = "ます形: 食べます|て形: 食べて|ない形: 食べない|た形: 食べた",
            exampleJa = "",
            exampleCloze = "",
            exampleZh = "",
            memoryTip = ""
        ),
        VocabEntity(
            stableId = "v3",
            kanji = "安い",
            reading = "やすい",
            romaji = "yasui",
            meaningZh = "便宜",
            posCode = "ADJ_I",
            posLabel = "い形容词",
            contextCode = "SHOPPING",
            contextLabel = "购物",
            jlptLevel = 5,
            pitchAccent = 2,
            conjugationsPipe = "否定: 安くない|过去: 安かった|副词: 安く",
            exampleJa = "",
            exampleCloze = "",
            exampleZh = "",
            memoryTip = ""
        )
    )

    @Test
    fun parseConjugations_parsesPipeDelimitedPairsCleanly() {
        val pairs = DojoEngine.parseConjugations("ます形: 買います|て形: 買って|修饰名词: 必要な〜")
        assertEquals(
            listOf("ます形" to "買います", "て形" to "買って", "修饰名词" to "必要な"),
            pairs
        )
    }

    @Test
    fun buildKatakanaQuestions_returnsFourDistinctOptionsContainingAnswer() {
        val questions = DojoEngine.buildKatakanaQuestions(
            allKana = sampleKana(),
            filter = KatakanaFilter.SEION,
            count = 5,
            random = Random(42)
        )
        assertEquals(5, questions.size)
        for (q in questions) {
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.toSet().size)
            assertTrue("Correct answer ${q.correctAnswer} missing from ${q.options}", q.correctAnswer in q.options)
            assertTrue(q.ruleFormula.isNotBlank())
        }
    }

    @Test
    fun buildConjugationQuestions_respectsPosFilterAndGeneratesMorphologicalDistractors() {
        val questions = DojoEngine.buildConjugationQuestions(
            vocabPool = sampleVocab(),
            filter = ConjugationFilter.V5,
            count = 10,
            random = Random(7)
        )
        assertEquals(1, questions.size)
        val q = questions.first()
        assertEquals("買う", q.promptMain)
        assertEquals(4, q.options.size)
        assertEquals(4, q.options.toSet().size)
        assertTrue(q.correctAnswer in q.options)
        assertTrue(q.ruleFormula.contains("五段"))
    }

    @Test
    fun buildRuleFormula_handlesIkuExceptionAndGodanSoundChanges() {
        assertTrue(DojoEngine.buildRuleFormula("V5", "行く", "いく", "て形").contains("特例"))
        assertTrue(DojoEngine.buildRuleFormula("V5", "書く", "かく", "て形").contains("いて"))
        assertTrue(DojoEngine.buildRuleFormula("V5", "読む", "よむ", "て形").contains("んで"))
        assertTrue(DojoEngine.buildRuleFormula("ADJ_I", "安い", "やすい", "过去").contains("かった"))
    }
}
