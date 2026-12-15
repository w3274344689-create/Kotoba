package com.kotoba.app.domain.fsrs

import com.kotoba.app.data.progress.FsrsCardEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeakWordsSelectorTest {

    private fun card(
        id: String,
        type: String = "VOCAB",
        lapses: Int = 0,
        reps: Int = 1,
        stability: Double = 5.0,
        difficulty: Double = 5.0
    ) = FsrsCardEntity(
        cardId = id,
        cardType = type,
        state = 2,
        stability = stability,
        difficulty = difficulty,
        elapsedDays = 1.0,
        scheduledDays = 1.0,
        reps = reps,
        lapses = lapses,
        lastReviewEpochMs = 1000L,
        dueEpochMs = 2000L
    )

    @Test
    fun excludesKanaAndHealthyVocab() {
        assertFalse(WeakWordsSelector.isWeakVocab(card("kana_a", type = "KANA", lapses = 3)))
        assertFalse(WeakWordsSelector.isWeakVocab(card("v_ok", lapses = 0, reps = 3, stability = 8.0, difficulty = 4.5)))
        assertFalse(WeakWordsSelector.isWeakVocab(card("v_new", lapses = 0, reps = 0, stability = 0.0, difficulty = 8.0)))
    }

    @Test
    fun includesLapsedOrEarlyStrugglingVocab() {
        assertTrue(WeakWordsSelector.isWeakVocab(card("v_lapsed", lapses = 1, stability = 6.0, difficulty = 5.0)))
        assertTrue(WeakWordsSelector.isWeakVocab(card("v_hard", lapses = 0, reps = 1, stability = 1.2, difficulty = 7.2)))
    }

    @Test
    fun sortsByLapsesDescThenStabilityAscThenDifficultyDesc() {
        val states = listOf(
            card("v_hard_low_stab", lapses = 0, reps = 1, stability = 1.0, difficulty = 7.5),
            card("v_lapse1_stab3", lapses = 1, stability = 3.0, difficulty = 6.0),
            card("v_lapse1_stab1", lapses = 1, stability = 1.0, difficulty = 6.0),
            card("v_lapse3", lapses = 3, stability = 4.0, difficulty = 8.0),
            card("kana_ignored", type = "KANA", lapses = 5),
            card("v_strong", lapses = 0, reps = 5, stability = 20.0, difficulty = 4.0)
        )
        assertEquals(
            listOf("v_lapse3", "v_lapse1_stab1", "v_lapse1_stab3", "v_hard_low_stab"),
            WeakWordsSelector.selectWeakVocabIds(states)
        )
    }
}
