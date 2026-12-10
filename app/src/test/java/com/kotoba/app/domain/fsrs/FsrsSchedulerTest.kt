package com.kotoba.app.domain.fsrs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsSchedulerTest {

    private val scheduler = FsrsScheduler()
    private val baseTime = 1_750_000_000_000L

    @Test
    fun newCard_goodRating_transitionsToReviewWithPositiveStability() {
        val fresh = FsrsCard(cardId = "v_n5_001", cardType = "VOCAB")
        val result = scheduler.schedule(fresh, ReviewRating.GOOD, baseTime)

        assertEquals(CardLearningState.REVIEW, result.updatedCard.state)
        assertTrue(result.updatedCard.stability > 1.0)
        assertTrue(result.updatedCard.scheduledDays >= 1.0)
        assertEquals(1, result.updatedCard.reps)
        assertEquals(0, result.updatedCard.lapses)
    }

    @Test
    fun newCard_againRating_schedulesShortRelearningStep() {
        val fresh = FsrsCard(cardId = "kana_seion_001_a", cardType = "KANA")
        val result = scheduler.schedule(fresh, ReviewRating.AGAIN, baseTime)

        assertEquals(CardLearningState.LEARNING, result.updatedCard.state)
        assertEquals("10分钟", result.intervalLabel)
        assertEquals(baseTime + 600_000L, result.updatedCard.dueEpochMs)
    }

    @Test
    fun higherTargetRetention_producesShorterIntervals() {
        val s = 10.0
        val relaxedDays = scheduler.nextIntervalDays(s, targetRetention = 0.85)
        val strictDays = scheduler.nextIntervalDays(s, targetRetention = 0.95)

        assertTrue("Expected strict retention interval ($strictDays) < relaxed ($relaxedDays)", strictDays < relaxedDays)
    }

    @Test
    fun reviewCard_lapseIncreasesLapseCountAndReducesStability() {
        val reviewed = FsrsCard(
            cardId = "v_n4_001",
            cardType = "VOCAB",
            state = CardLearningState.REVIEW,
            stability = 15.0,
            difficulty = 5.0,
            reps = 4,
            lapses = 0,
            lastReviewEpochMs = baseTime - 15L * 86_400_000L
        )
        val lapsed = scheduler.schedule(reviewed, ReviewRating.AGAIN, baseTime)

        assertEquals(CardLearningState.RELEARNING, lapsed.updatedCard.state)
        assertEquals(1, lapsed.updatedCard.lapses)
        assertTrue(lapsed.updatedCard.stability < reviewed.stability)
        assertTrue(lapsed.updatedCard.difficulty > reviewed.difficulty)
    }

    @Test
    fun previewAllRatings_ordersIntervalsMonotonically() {
        val reviewed = FsrsCard(
            cardId = "v_n4_011",
            cardType = "VOCAB",
            state = CardLearningState.REVIEW,
            stability = 6.0,
            difficulty = 5.0,
            reps = 2,
            lastReviewEpochMs = baseTime - 6L * 86_400_000L
        )
        val previews = scheduler.previewAllRatings(reviewed, baseTime, 0.90)

        val again = previews.getValue(ReviewRating.AGAIN).updatedCard.scheduledDays
        val hard = previews.getValue(ReviewRating.HARD).updatedCard.scheduledDays
        val good = previews.getValue(ReviewRating.GOOD).updatedCard.scheduledDays
        val easy = previews.getValue(ReviewRating.EASY).updatedCard.scheduledDays

        assertTrue(again < hard)
        assertTrue(hard <= good)
        assertTrue(good < easy)
    }
}
