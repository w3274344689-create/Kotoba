package com.kotoba.app.domain.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsParserTest {

    @Test
    fun parsesStandardLrcTimestampFormatsAndMetadata() {
        val raw = "\uFEFF" +
            "[TI:テスト曲]\r\n" +
            "[ar:テスト歌手]\r\n" +
            "[al:アルバム名]\r\n" +
            "[by:Uploader]\r\n" +
            "[00:01.5]一桁ミリ秒\r\n" +
            "[00:05.25]二桁ミリ秒\r\n" +
            "[01:02.345]三桁ミリ秒\r\n" +
            "[02:10]秒のみ\r\n" +
            "[03:00:50]コロン区切り"

        val parsed = LyricsParser.parse(raw)

        assertEquals("テスト曲", parsed.detectedTitle)
        assertEquals("テスト歌手", parsed.detectedArtist)
        assertEquals(5, parsed.lines.size)
        assertEquals(1_500L, parsed.lines[0].timestampMs)
        assertEquals(5_250L, parsed.lines[1].timestampMs)
        assertEquals(62_345L, parsed.lines[2].timestampMs)
        assertEquals(130_000L, parsed.lines[3].timestampMs)
        assertEquals(180_500L, parsed.lines[4].timestampMs)
    }

    @Test
    fun expandsMultipleTimestampsOnSingleLineAndSortsChronologically() {
        val raw = """
            [01:20.00][00:10.50]繰り返すサビの歌詞
            [00:30.00]間の歌詞
        """.trimIndent()

        val parsed = LyricsParser.parse(raw)

        assertEquals(3, parsed.lines.size)
        assertEquals(10_500L, parsed.lines[0].timestampMs)
        assertEquals("繰り返すサビの歌詞", parsed.lines[0].japanese)
        assertEquals(30_000L, parsed.lines[1].timestampMs)
        assertEquals("間の歌詞", parsed.lines[1].japanese)
        assertEquals(80_000L, parsed.lines[2].timestampMs)
        assertEquals("繰り返すサビの歌詞", parsed.lines[2].japanese)
    }

    @Test
    fun pairsSameTimestampBilingualLyricsRegardlessOfLanguageOrder() {
        val raw = """
            [00:08.00]君の声が聞こえる
            [00:08.00]能听见你的声音
            [00:15.20]即使在雨夜之中
            [00:15.20]雨の夜の中でも
        """.trimIndent()

        val parsed = LyricsParser.parse(raw)

        assertEquals(2, parsed.lines.size)
        assertEquals("君の声が聞こえる", parsed.lines[0].japanese)
        assertEquals("能听见你的声音", parsed.lines[0].translation)
        assertEquals("雨の夜の中でも", parsed.lines[1].japanese)
        assertEquals("即使在雨夜之中", parsed.lines[1].translation)
    }

    @Test
    fun pairsNearTimestampTranslationWithin400msOnly() {
        val raw = """
            [00:10.00]空を見上げて
            [00:10.30]抬头仰望天空
            [00:20.00]風を感じる
            [00:22.00]感受清风
        """.trimIndent()

        val parsed = LyricsParser.parse(raw)

        assertEquals(3, parsed.lines.size)
        assertEquals("空を見上げて", parsed.lines[0].japanese)
        assertEquals("抬头仰望天空", parsed.lines[0].translation)
        assertEquals("風を感じる", parsed.lines[1].japanese)
        assertEquals("", parsed.lines[1].translation)
        assertEquals("感受清风", parsed.lines[2].japanese)
    }

    @Test
    fun skipsEmptyLinesBlankTimestampsAndCreditLines() {
        val raw = """
            
               
            [00:00.00]
            [00:01.00]   
            [00:02.00]作词 : 某作者
            [00:03.00]作曲 : 某作曲家
            [00:04.00]編曲: Test
            [00:05.00]本物の歌詞だけ残る
            
        """.trimIndent()

        val parsed = LyricsParser.parse(raw)

        assertEquals(1, parsed.lines.size)
        assertEquals(5_000L, parsed.lines[0].timestampMs)
        assertEquals("本物の歌詞だけ残る", parsed.lines[0].japanese)
    }

    @Test
    fun parsesPlainLyricsWithoutTimestampsAndHandlesMissingTranslations() {
        val raw = """
            最近何だか君からの
            愛がぬるくなったような気がしてさ

            忘れないよ
            不会忘记啊
        """.trimIndent()

        val parsed = LyricsParser.parse(raw)

        assertEquals(3, parsed.lines.size)
        assertNull(parsed.lines[0].timestampMs)
        assertEquals("最近何だか君からの", parsed.lines[0].japanese)
        assertEquals("", parsed.lines[0].translation)

        assertEquals("愛がぬるくなったような気がしてさ", parsed.lines[1].japanese)
        assertEquals("", parsed.lines[1].translation)

        assertEquals("忘れないよ", parsed.lines[2].japanese)
        assertEquals("不会忘记啊", parsed.lines[2].translation)
    }

    @Test
    fun handlesMalformedTagsAbnormalSymbolsAndEmptyInputGracefully() {
        val emptyParsed = LyricsParser.parse("   \n\r\n   ")
        assertTrue(emptyParsed.lines.isEmpty())
        assertNull(emptyParsed.detectedTitle)

        val weird = """
            [99:ab]壊れたタイムスタンプ行
            [not_a_tag] ♪ ★ ✨ 記号テスト！
            [00:03.10]正常な行（全角括弧＆！？）
        """.trimIndent()
        val parsed = LyricsParser.parse(weird)

        assertEquals(3, parsed.lines.size)
        // Timestamped line sorts ahead of untimestamped malformed lines
        assertEquals(3_100L, parsed.lines[0].timestampMs)
        assertEquals("正常な行（全角括弧＆！？）", parsed.lines[0].japanese)
        assertTrue(parsed.lines.any { it.japanese.contains("壊れたタイムスタンプ行") })
        assertTrue(parsed.lines.any { it.japanese.contains("記号テスト") })
    }
}
