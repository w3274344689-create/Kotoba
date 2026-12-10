package com.kotoba.app.domain.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsParserAndAnalyzerTest {

    @Test
    fun parsesBilingualLrcWithMetadataAndSameTimestampPairing() {
        val lrc = """
            [ti:夜風と電車のうた]
            [ar:Kotoba]
            [00:05.50]青い空の下を歩いて帰る
            [00:05.50]在蓝天之下步行归家
            [00:12.00]忘れないよ あの夏の約束を
            [00:12.00]不会忘记啊 那个夏天的约定
        """.trimIndent()

        val parsed = LyricsParser.parse(lrc)
        assertEquals("夜風と電車のうた", parsed.detectedTitle)
        assertEquals("Kotoba", parsed.detectedArtist)
        assertEquals(2, parsed.lines.size)
        assertEquals(5500L, parsed.lines[0].timestampMs)
        assertEquals("青い空の下を歩いて帰る", parsed.lines[0].japanese)
        assertEquals("在蓝天之下步行归家", parsed.lines[0].translation)
        assertEquals(12000L, parsed.lines[1].timestampMs)
        assertEquals("不会忘记啊 那个夏天的约定", parsed.lines[1].translation)
    }

    @Test
    fun parsesPlainAlternatingBilingualLyrics() {
        val raw = """
            さくら さくら
            樱花呀 樱花呀
            美しく光る
            美丽地闪耀
        """.trimIndent()

        val parsed = LyricsParser.parse(raw)
        assertEquals(2, parsed.lines.size)
        assertEquals("さくら さくら", parsed.lines[0].japanese)
        assertEquals("樱花呀 樱花呀", parsed.lines[0].translation)
        assertEquals("美しく光る", parsed.lines[1].japanese)
        assertEquals("美丽地闪耀", parsed.lines[1].translation)
    }

    @Test
    fun restoresInflectedVerbsAndAdjectivesWithFurigana() {
        val sampleLexicon = listOf(
            VocabLexiconLite("v1", "忘れる", "わすれる", "忘记", "", "V1", "一段动词", 5, 0),
            VocabLexiconLite("v2", "歩く", "あるく", "步行", "", "V5", "五段动词", 5, 2),
            VocabLexiconLite("v3", "美しい", "うつくしい", "美丽", "", "ADJ_I", "い形容词", 4, 4),
            VocabLexiconLite("v4", "約束", "やくそく", "约定", "", "VS", "する动词", 4, 0),
            VocabLexiconLite("v5", "帰る", "かえる", "回家", "", "V5", "五段动词", 5, 1)
        )
        val analyzer = LyricsAnalyzer(sampleLexicon)
        val parsed = LyricsParser.parse("忘れない約束を歩いて美しく帰る")
        val analyzed = analyzer.analyze(parsed)

        val matchedTokens = analyzed.lines.first().tokens.filterIsInstance<LyricToken.Matched>()
        val surfaces = matchedTokens.map { it.surface }
        val furiganas = matchedTokens.map { it.furigana }

        assertTrue("Expected 忘れない in $surfaces", "忘れない" in surfaces)
        assertTrue("Expected 約束 in $surfaces", "約束" in surfaces)
        assertTrue("Expected 歩いて in $surfaces", "歩いて" in surfaces)
        assertTrue("Expected 美しく in $surfaces", "美しく" in surfaces)
        assertTrue("Expected 帰る in $surfaces", "帰る" in surfaces)
        assertTrue("Expected furigana わすれない in $furiganas", "わすれない" in furiganas)
        assertTrue("Expected furigana あるいて in $furiganas", "あるいて" in furiganas)
        assertTrue("Expected furigana うつくしく in $furiganas", "うつくしく" in furiganas)
        assertEquals(5, analyzed.uniqueVocab.size)
    }
}
