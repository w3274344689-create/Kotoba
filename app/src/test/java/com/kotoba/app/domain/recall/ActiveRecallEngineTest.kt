package com.kotoba.app.domain.recall

import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.domain.fsrs.FsrsCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveRecallEngineTest {

    private val engine = ActiveRecallEngine()

    private fun sampleVocab(
        id: String = "v1",
        pitch: Int? = 2,
        cloze: String = "毎日 ______ で勉強します。",
        exJa: String = "毎日図書館で勉強します。",
        meaningZh: String = "图书馆",
        meaningEn: String = "library"
    ) = VocabEntity(
        stableId = id,
        kanji = "図書館",
        reading = "としょかん",
        romaji = "toshokan",
        meaningZh = meaningZh,
        meaningEn = meaningEn,
        posCode = "NOUN",
        posLabel = "名词",
        contextCode = "daily",
        contextLabel = "校园与学习",
        jlptLevel = 5,
        pitchAccent = pitch,
        conjugationsPipe = "关联: 映画館",
        exampleJa = exJa,
        exampleCloze = cloze,
        exampleZh = "每天在图书馆学习。",
        memoryTip = "2型中高调",
        enrichStatus = "curated",
        enrichError = ""
    )

    @Test
    fun recallMode_escalatesWithFsrsStability() {
        assertEquals(
            RecallMode.L1_WORD_RECOGNITION,
            engine.selectVocabMode(FsrsCard("v1", "VOCAB", stability = 0.5), hasClozeSentence = true, hasConfusables = true)
        )
        assertEquals(
            RecallMode.L2_CONTEXT_CLOZE,
            engine.selectVocabMode(FsrsCard("v1", "VOCAB", stability = 4.0), hasClozeSentence = true, hasConfusables = true)
        )
        assertEquals(
            RecallMode.L3_ACTIVE_TYPING,
            engine.selectVocabMode(FsrsCard("v1", "VOCAB", stability = 12.0), hasClozeSentence = true, hasConfusables = true)
        )
        assertEquals(
            RecallMode.L4_CONFUSABLE_CHOICE,
            engine.selectVocabMode(FsrsCard("v1", "VOCAB", stability = 30.0), hasClozeSentence = true, hasConfusables = true)
        )
    }

    @Test
    fun checkTypedAnswer_acceptsHiraganaRomajiAndKanji() {
        val vocab = sampleVocab()
        val item = engine.buildVocabQuestion(
            target = vocab,
            allVocab = listOf(vocab),
            fsrsCard = FsrsCard("v1", "VOCAB", stability = 10.0),
            forcedMode = RecallMode.L3_ACTIVE_TYPING
        )

        assertTrue(engine.checkTypedAnswer("としょかん", item))
        assertTrue(engine.checkTypedAnswer(" Toshokan ", item))
        assertTrue(engine.checkTypedAnswer("図書館", item))
        assertFalse(engine.checkTypedAnswer("えき", item))
        assertFalse(engine.checkTypedAnswer("   ", item))
    }

    @Test
    fun unenrichedVocab_nullPitchAndEmptyCloze_fallsBackGracefully() {
        val unenriched = sampleVocab(
            id = "v_tanos_n5_0001",
            pitch = null,
            cloze = "",
            exJa = "",
            meaningZh = "",
            meaningEn = "library"
        )
        val item = engine.buildVocabQuestion(
            target = unenriched,
            allVocab = listOf(unenriched),
            fsrsCard = FsrsCard("v_tanos_n5_0001", "VOCAB", stability = 4.0),
            forcedMode = RecallMode.L2_CONTEXT_CLOZE
        )

        assertEquals(RecallMode.L1_WORD_RECOGNITION, item.mode)
        assertNull(item.pitchAccent)
        assertEquals("library", item.meaningZh)
    }
}
