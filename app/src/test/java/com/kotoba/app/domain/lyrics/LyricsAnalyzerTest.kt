package com.kotoba.app.domain.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsAnalyzerTest {

    private fun entry(
        id: String,
        kanji: String,
        reading: String,
        posCode: String,
        jlpt: Int = 5
    ) = VocabLexiconLite(
        stableId = id,
        kanji = kanji,
        reading = reading,
        meaningZh = "释义_$id",
        meaningEn = "",
        posCode = posCode,
        posLabel = posCode,
        jlptLevel = jlpt,
        pitchAccent = 0
    )

    @Test
    fun restoresGodanVerbInflectionsAcrossAllEndingsAndIkuException() {
        val lexicon = listOf(
            entry("v_au", "会う", "あう", "V5"),
            entry("v_kaku", "書く", "かく", "V5"),
            entry("v_oyogu", "泳ぐ", "およぐ", "V5"),
            entry("v_hanasu", "話す", "はなす", "V5"),
            entry("v_matsu", "待つ", "まつ", "V5"),
            entry("v_shinu", "死ぬ", "しぬ", "V5"),
            entry("v_asobu", "遊ぶ", "あそぶ", "V5"),
            entry("v_nomu", "飲む", "のむ", "V5"),
            entry("v_hashiru", "走る", "はしる", "V5"),
            entry("v_iku", "行く", "いく", "V5")
        )
        val analyzer = LyricsAnalyzer(lexicon)

        val cases = listOf(
            // (surface, expectedStableId, expectedFurigana)
            Triple("会って", "v_au", "あって"),
            Triple("会わない", "v_au", "あわない"),
            Triple("会います", "v_au", "あいます"),
            Triple("書いて", "v_kaku", "かいて"),
            Triple("書いた", "v_kaku", "かいた"),
            Triple("書かない", "v_kaku", "かかない"),
            Triple("泳いで", "v_oyogu", "およいで"),
            Triple("泳いだ", "v_oyogu", "およいだ"),
            Triple("話して", "v_hanasu", "はなして"),
            Triple("話しました", "v_hanasu", "はなしました"),
            Triple("待って", "v_matsu", "まって"),
            Triple("待たない", "v_matsu", "またない"),
            Triple("死んで", "v_shinu", "しんで"),
            Triple("遊んだ", "v_asobu", "あそんだ"),
            Triple("飲んで", "v_nomu", "のんで"),
            Triple("飲みたい", "v_nomu", "のみたい"),
            Triple("走った", "v_hashiru", "はしった"),
            Triple("走れば", "v_hashiru", "はしれば"),
            // Irregular te/ta form for 行く
            Triple("行って", "v_iku", "いって"),
            Triple("行った", "v_iku", "いった"),
            Triple("行きます", "v_iku", "いきます")
        )

        for ((surface, expectedId, expectedFurigana) in cases) {
            val tokens = analyzer.tokenizeLine(surface)
            assertEquals("Expected single matched token for $surface", 1, tokens.size)
            val matched = tokens.first() as LyricToken.Matched
            assertEquals("Wrong base entry for $surface", expectedId, matched.vocab.stableId)
            assertEquals("Wrong furigana for $surface", expectedFurigana, matched.furigana)
        }
    }

    @Test
    fun restoresIchidanVerbInflections() {
        val lexicon = listOf(
            entry("v_taberu", "食べる", "たべる", "V1"),
            entry("v_wasureru", "忘れる", "わすれる", "V1")
        )
        val analyzer = LyricsAnalyzer(lexicon)

        val cases = listOf(
            Triple("食べて", "v_taberu", "たべて"),
            Triple("食べた", "v_taberu", "たべた"),
            Triple("食べない", "v_taberu", "たべない"),
            Triple("食べます", "v_taberu", "たべます"),
            Triple("食べました", "v_taberu", "たべました"),
            Triple("食べたい", "v_taberu", "たべたい"),
            Triple("食べられる", "v_taberu", "たべられる"),
            Triple("食べよう", "v_taberu", "たべよう"),
            Triple("忘れない", "v_wasureru", "わすれない"),
            Triple("忘れなかった", "v_wasureru", "わすれなかった"),
            Triple("忘れれば", "v_wasureru", "わすれれば")
        )

        for ((surface, expectedId, expectedFurigana) in cases) {
            val matched = analyzer.tokenizeLine(surface).single() as LyricToken.Matched
            assertEquals(expectedId, matched.vocab.stableId)
            assertEquals(expectedFurigana, matched.furigana)
        }
    }

    @Test
    fun restoresSuruVerbInflectionsWithOrWithoutSuruSuffixInLexicon() {
        val lexicon = listOf(
            entry("v_yakusoku", "約束", "やくそく", "VS", jlpt = 4),
            entry("v_benkyou", "勉強する", "べんきょうする", "VS", jlpt = 5)
        )
        val analyzer = LyricsAnalyzer(lexicon)

        val cases = listOf(
            Triple("約束する", "v_yakusoku", "やくそくする"),
            Triple("約束した", "v_yakusoku", "やくそくした"),
            Triple("約束して", "v_yakusoku", "やくそくして"),
            Triple("約束しない", "v_yakusoku", "やくそくしない"),
            Triple("勉強します", "v_benkyou", "べんきょうします"),
            Triple("勉強したい", "v_benkyou", "べんきょうしたい"),
            Triple("勉強できる", "v_benkyou", "べんきょうできる")
        )

        for ((surface, expectedId, expectedFurigana) in cases) {
            val matched = analyzer.tokenizeLine(surface).single() as LyricToken.Matched
            assertEquals(expectedId, matched.vocab.stableId)
            assertEquals(expectedFurigana, matched.furigana)
        }
    }

    @Test
    fun restoresIAdjectiveInflections() {
        val lexicon = listOf(
            entry("a_utsukushii", "美しい", "うつくしい", "ADJ_I", jlpt = 4),
            entry("a_kanashii", "悲しい", "かなしい", "ADJ_I", jlpt = 4)
        )
        val analyzer = LyricsAnalyzer(lexicon)

        val cases = listOf(
            Triple("美しく", "a_utsukushii", "うつくしく"),
            Triple("美しくて", "a_utsukushii", "うつくしくて"),
            Triple("美しかった", "a_utsukushii", "うつくしかった"),
            Triple("美しくない", "a_utsukushii", "うつくしくない"),
            Triple("美しくなかった", "a_utsukushii", "うつくしくなかった"),
            Triple("美しければ", "a_utsukushii", "うつくしければ"),
            Triple("美しさ", "a_utsukushii", "うつくしさ"),
            Triple("悲しそう", "a_kanashii", "かなしそう")
        )

        for ((surface, expectedId, expectedFurigana) in cases) {
            val matched = analyzer.tokenizeLine(surface).single() as LyricToken.Matched
            assertEquals(expectedId, matched.vocab.stableId)
            assertEquals(expectedFurigana, matched.furigana)
        }
    }

    @Test
    fun prefersLongestMatchLeavesParticlesPlainAndOmitsFuriganaOnPureKana() {
        val lexicon = listOf(
            entry("n_ao", "青", "あお", "NOUN"),
            entry("n_sora", "空", "そら", "NOUN"),
            entry("n_aozora", "青空", "あおぞら", "NOUN"),
            entry("k_zutto", "", "ずっと", "ONO"),
            entry("k_single", "", "の", "NOUN") // 1-char pure kana must be ignored
        )
        val analyzer = LyricsAnalyzer(lexicon)

        val tokens = analyzer.tokenizeLine("ずっと青空の下で")
        val matched = tokens.filterIsInstance<LyricToken.Matched>()
        val plains = tokens.filterIsInstance<LyricToken.Plain>()

        assertEquals(listOf("ずっと", "青空"), matched.map { it.surface })
        assertNull("Pure kana word should not produce redundant furigana", matched[0].furigana)
        assertEquals("あおぞら", matched[1].furigana)
        assertTrue("Particles like の should remain plain text", plains.any { it.surface.contains("の") })
    }

    @Test
    fun deduplicatesUniqueVocabAcrossSongLinesInOrderOfAppearance() {
        val lexicon = listOf(
            entry("v_omou", "思う", "おもう", "V5"),
            entry("n_yume", "夢", "ゆめ", "NOUN")
        )
        val analyzer = LyricsAnalyzer(lexicon)
        val parsed = LyricsParser.parse(
            """
            夢を思った
            また夢を思っている
            """.trimIndent()
        )
        val analyzed = analyzer.analyze(parsed)

        assertEquals(2, analyzed.lines.size)
        assertEquals(listOf("n_yume", "v_omou"), analyzed.uniqueVocab.map { it.stableId })
    }
}
