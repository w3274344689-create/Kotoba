package com.kotoba.app.domain.recall

import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.domain.fsrs.CardLearningState
import com.kotoba.app.domain.fsrs.FsrsCard
import com.kotoba.app.domain.fsrs.ReviewRating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveRecallEngineTest {

    private val engine = ActiveRecallEngine()

    private fun sampleVocab(
        id: String = "v1",
        kanji: String = "図書館",
        reading: String = "としょかん",
        romaji: String = "toshokan",
        pitch: Int? = 2,
        cloze: String = "毎日 ______ で勉強します。",
        exJa: String = "毎日図書館で勉強します。",
        meaningZh: String = "图书馆",
        meaningEn: String = "library"
    ) = VocabEntity(
        stableId = id,
        kanji = kanji,
        reading = reading,
        romaji = romaji,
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
    fun vocabMode_startsInIntroAndEscalatesAcross4ObjectiveTiers() {
        assertEquals(
            RecallMode.VOCAB_INTRO,
            engine.selectVocabMode(FsrsCard("v1", "VOCAB", reps = 0), hasClozeSentence = true, hasConfusables = true)
        )
        assertEquals(
            RecallMode.L1_VOCAB_READING_CHOICE,
            engine.selectVocabMode(FsrsCard("v1", "VOCAB", state = CardLearningState.REVIEW, stability = 1.35, reps = 1), hasClozeSentence = true, hasConfusables = true, hasDistinctKanji = true)
        )
        assertEquals(
            RecallMode.L2_VOCAB_AUDIO_CHOICE,
            engine.selectVocabMode(FsrsCard("v1", "VOCAB", state = CardLearningState.REVIEW, stability = 4.5, reps = 2), hasClozeSentence = true, hasConfusables = true)
        )
        assertEquals(
            RecallMode.L2_CONTEXT_CLOZE,
            engine.selectVocabMode(FsrsCard("v1", "VOCAB", state = CardLearningState.REVIEW, stability = 10.0, reps = 3), hasClozeSentence = true, hasConfusables = true)
        )
        assertEquals(
            RecallMode.L3_ACTIVE_TYPING,
            engine.selectVocabMode(FsrsCard("v1", "VOCAB", state = CardLearningState.REVIEW, stability = 22.0, reps = 5), hasClozeSentence = true, hasConfusables = true)
        )
    }

    @Test
    fun vocabIntro_preBuildsR1MeaningAndR2ReadingWithoutLeakingReadingInConfusable() {
        val pool = listOf(
            sampleVocab("v1", "図書館", "としょかん", "toshokan", meaningZh = "图书馆"),
            sampleVocab("v2", "学校", "がっこう", "gakkou", meaningZh = "学校"),
            sampleVocab("v3", "病院", "びょういん", "byouin", meaningZh = "医院"),
            sampleVocab("v4", "銀行", "ぎんこう", "ginkou", meaningZh = "银行")
        )
        val intro = engine.buildVocabQuestion(pool[0], pool, FsrsCard("v1", "VOCAB", reps = 0))
        assertEquals(RecallMode.VOCAB_INTRO, intro.mode)
        assertNotNull(intro.followUpR1)
        assertNotNull(intro.followUpR1?.followUpR2)
        assertEquals(RecallMode.L1_WORD_RECOGNITION, intro.followUpR1?.mode)
        assertEquals(RecallMode.L1_VOCAB_READING_CHOICE, intro.followUpR1?.followUpR2?.mode)

        val confusable = engine.buildVocabQuestion(
            pool[0],
            pool,
            FsrsCard("v1", "VOCAB", state = CardLearningState.REVIEW, stability = 5.0, reps = 3),
            forcedMode = RecallMode.L4_CONFUSABLE_CHOICE
        )
        assertFalse("L4 confusable must not leak reading in subtitle", confusable.promptSubtitle.contains("としょかん"))
    }

    @Test
    fun checkTypedAnswer_acceptsHiraganaRomajiAndKanji() {
        val vocab = sampleVocab()
        val item = engine.buildVocabQuestion(
            target = vocab,
            allVocab = listOf(vocab),
            fsrsCard = FsrsCard("v1", "VOCAB", state = CardLearningState.REVIEW, stability = 20.0, reps = 4),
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
            fsrsCard = FsrsCard("v_tanos_n5_0001", "VOCAB", state = CardLearningState.REVIEW, stability = 10.0, reps = 3),
            forcedMode = RecallMode.L2_CONTEXT_CLOZE
        )

        assertEquals(RecallMode.L1_WORD_RECOGNITION, item.mode)
        assertNull(item.pitchAccent)
        assertEquals("library", item.meaningZh)
    }

    @Test
    fun kana5StageLadder_progressesFromIntroTraceToReadingToBlindWrite() {
        val pool = listOf(
            KanaEntity("k_nu", "ぬ", "ヌ", "nu", "SEION", "な行", 23, "源自奴字", "いぬ (犬) 狗", "", ""),
            KanaEntity("k_me", "め", "メ", "me", "SEION", "ま行", 34, "源自女字", "あめ (雨) 雨", "", ""),
            KanaEntity("k_ne", "ね", "ネ", "ne", "SEION", "な行", 24, "源自祢字", "ねこ (猫) 猫", "", ""),
            KanaEntity("k_no", "の", "ノ", "no", "SEION", "な行", 25, "源自乃字", "のみもの 饮料", "", "")
        )
        val target = pool[0] // ぬ

        // Stage 0: Brand new -> L0 Intro + Trace with resolved strokes & origin Kanji "奴"!
        val s0 = engine.buildKanaQuestion(target, pool, FsrsCard("k_nu", "KANA", reps = 0))
        assertEquals(RecallMode.L0_KANA_INTRO_TRACE, s0.mode)
        assertEquals("奴", s0.originKanji)
        assertFalse(KanaStrokeRegistry.isPlaceholderStroke(s0.strokeGuideSpec))
        assertNotNull(s0.followUpR1)
        assertEquals(RecallMode.L1_KANA_CHOICE, s0.followUpR1?.mode)
        assertEquals("", s0.followUpR1?.mainDisplay) // Pure listening — no romaji spoiler!

        // Stage 2: Day 1 (reps == 1) -> Kana -> Reading with confusable traps
        val s2 = engine.buildKanaQuestion(target, pool, FsrsCard("k_nu", "KANA", state = CardLearningState.REVIEW, stability = 1.35, reps = 1))
        assertEquals(RecallMode.L1_KANA_READING_CHOICE, s2.mode)
        assertEquals("ぬ", s2.mainDisplay)
        assertEquals("nu", s2.expectedAnswer)
        assertEquals(4, s2.choices.distinct().size)

        // Stage 3: reps == 2, S >= 2.5 -> Blind Write + one-hand choice fallback
        val s3 = engine.buildKanaQuestion(target, pool, FsrsCard("k_nu", "KANA", state = CardLearningState.REVIEW, stability = 4.2, reps = 2))
        assertEquals(RecallMode.L3_KANA_BLIND_WRITE, s3.mode)
        assertNotNull(s3.oneHandFallbackItem)

        // Weak-bias override forces targeted correction
        val biasRead = engine.buildKanaQuestion(
            target, pool, FsrsCard("k_nu", "KANA", state = CardLearningState.REVIEW, stability = 6.0, reps = 3),
            weakBias = KanaWeakBias.READ_WEAK
        )
        assertEquals(RecallMode.L1_KANA_READING_CHOICE, biasRead.mode)
    }

    @Test
    fun sessionQueueController_doesNotCommitUntilFinalAcquisitionStagePasses() {
        val pool = listOf(
            sampleVocab("v1", "図書館", "としょかん", "toshokan", meaningZh = "图书馆"),
            sampleVocab("v2", "学校", "がっこう", "gakkou", meaningZh = "学校"),
            sampleVocab("v3", "病院", "びょういん", "byouin", meaningZh = "医院"),
            sampleVocab("v4", "銀行", "ぎんこう", "ginkou", meaningZh = "银行")
        )
        val intro = engine.buildVocabQuestion(pool[0], pool, FsrsCard("v1", "VOCAB", reps = 0))
        val controller = SessionQueueController(listOf(intro))

        // Stage 0 Intro -> schedules R1, ZERO FSRS commit!
        val out0 = controller.completeIntroAndScheduleR1(controller.currentItem()!!)
        assertFalse(out0.shouldCommitToFsrs)

        // Stage 1 R1 Pass -> schedules R2, still ZERO FSRS commit!
        val r1 = controller.currentItem()!!
        assertEquals(1, r1.acquisitionStage)
        val out1 = controller.completeAcquisitionQuiz(r1, answeredCorrectly = true)
        assertFalse(out1.shouldCommitToFsrs)

        // Stage 2 R2 Pass -> commits ONCE as GOOD (0 errors)!
        val r2 = controller.currentItem()!!
        assertEquals(2, r2.acquisitionStage)
        val out2 = controller.completeAcquisitionQuiz(r2, answeredCorrectly = true)
        assertTrue(out2.shouldCommitToFsrs)
        assertEquals(ReviewRating.GOOD, out2.commitRating)
    }
}
