package com.kotoba.app.domain.fsrs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsSchedulerTest {

    private val scheduler = FsrsScheduler()
    private val baseTime = 1_750_000_000_000L
    private val dayMs = 86_400_000L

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
    fun newCard_allFourRatings_verifyStateIntervalStabilityAndDifficultyBoundaries() {
        val fresh = FsrsCard(cardId = "v_n5_010", cardType = "VOCAB")
        val previews = scheduler.previewAllRatings(fresh, baseTime, targetRetention = 0.90)

        assertEquals(4, previews.size)

        val again = previews.getValue(ReviewRating.AGAIN)
        val hard = previews.getValue(ReviewRating.HARD)
        val good = previews.getValue(ReviewRating.GOOD)
        val easy = previews.getValue(ReviewRating.EASY)

        // State transitions on first learning
        assertEquals(CardLearningState.LEARNING, again.updatedCard.state)
        assertEquals(CardLearningState.LEARNING, hard.updatedCard.state)
        assertEquals(CardLearningState.REVIEW, good.updatedCard.state)
        assertEquals(CardLearningState.REVIEW, easy.updatedCard.state)

        // Exact short-step labels & due timestamps for AGAIN / HARD
        assertEquals("10分钟", again.intervalLabel)
        assertEquals("12小时", hard.intervalLabel)
        assertEquals(baseTime + 12L * 3_600_000L, hard.updatedCard.dueEpochMs)

        // Monotonic intervals: AGAIN < HARD < GOOD < EASY
        assertTrue(again.updatedCard.scheduledDays < hard.updatedCard.scheduledDays)
        assertTrue(hard.updatedCard.scheduledDays < good.updatedCard.scheduledDays)
        assertTrue(good.updatedCard.scheduledDays < easy.updatedCard.scheduledDays)
        assertTrue(good.updatedCard.scheduledDays >= 1.0)
        assertTrue(easy.updatedCard.scheduledDays >= 2.0)

        // Monotonic initial stability: AGAIN < HARD < GOOD < EASY
        assertTrue(again.updatedCard.stability >= 0.1)
        assertTrue(again.updatedCard.stability < hard.updatedCard.stability)
        assertTrue(hard.updatedCard.stability < good.updatedCard.stability)
        assertTrue(good.updatedCard.stability < easy.updatedCard.stability)

        // Difficulty bounded within [1.0, 10.0] and decreasing as rating improves
        previews.values.forEach { opt ->
            assertTrue("Difficulty out of bounds: ${opt.updatedCard.difficulty}", opt.updatedCard.difficulty in 1.0..10.0)
            assertEquals(1, opt.updatedCard.reps)
            assertEquals(0, opt.updatedCard.lapses)
            assertEquals(0.0, opt.updatedCard.elapsedDays, 1e-6)
        }
        assertTrue(again.updatedCard.difficulty > hard.updatedCard.difficulty)
        assertTrue(hard.updatedCard.difficulty > good.updatedCard.difficulty)
        assertTrue(good.updatedCard.difficulty > easy.updatedCard.difficulty)
    }

    @Test
    fun higherTargetRetention_producesShorterIntervals() {
        val s = 10.0
        val relaxedDays = scheduler.nextIntervalDays(s, targetRetention = 0.85)
        val strictDays = scheduler.nextIntervalDays(s, targetRetention = 0.95)

        assertTrue("Expected strict retention interval ($strictDays) < relaxed ($relaxedDays)", strictDays < relaxedDays)
    }

    @Test
    fun nextIntervalDays_clampsExtremeRetentionAndBoundsOutput() {
        val lowClamped = scheduler.nextIntervalDays(stability = 10.0, targetRetention = 0.20)
        val atMinRetention = scheduler.nextIntervalDays(stability = 10.0, targetRetention = 0.75)
        assertEquals(atMinRetention, lowClamped, 1e-6)

        val highClamped = scheduler.nextIntervalDays(stability = 10.0, targetRetention = 0.999)
        val atMaxRetention = scheduler.nextIntervalDays(stability = 10.0, targetRetention = 0.98)
        assertEquals(atMaxRetention, highClamped, 1e-6)

        val tinyStability = scheduler.nextIntervalDays(stability = 0.05, targetRetention = 0.95)
        assertEquals(1.0, tinyStability, 1e-6)

        val hugeStability = scheduler.nextIntervalDays(stability = 2000.0, targetRetention = 0.80)
        assertEquals(365.0, hugeStability, 1e-6)
    }

    @Test
    fun retrievability_boundaryAndDecayProperties() {
        assertEquals(0.0, scheduler.retrievability(elapsedDays = 5.0, stability = 0.0), 1e-6)
        assertEquals(0.0, scheduler.retrievability(elapsedDays = 5.0, stability = -2.0), 1e-6)
        assertEquals(1.0, scheduler.retrievability(elapsedDays = 0.0, stability = 10.0), 1e-6)
        assertEquals(1.0, scheduler.retrievability(elapsedDays = -3.0, stability = 10.0), 1e-6)

        val rShort = scheduler.retrievability(elapsedDays = 3.0, stability = 10.0)
        val rLong = scheduler.retrievability(elapsedDays = 20.0, stability = 10.0)
        assertTrue(rShort in 0.0..1.0)
        assertTrue(rLong in 0.0..1.0)
        assertTrue("Retrievability should decay over time: $rShort vs $rLong", rShort > rLong)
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
            lastReviewEpochMs = baseTime - 15L * dayMs
        )
        val lapsed = scheduler.schedule(reviewed, ReviewRating.AGAIN, baseTime)

        assertEquals(CardLearningState.RELEARNING, lapsed.updatedCard.state)
        assertEquals(1, lapsed.updatedCard.lapses)
        assertEquals(5, lapsed.updatedCard.reps)
        assertEquals("10分钟", lapsed.intervalLabel)
        assertTrue(lapsed.updatedCard.stability >= 0.2)
        assertTrue(lapsed.updatedCard.stability < reviewed.stability)
        assertTrue(lapsed.updatedCard.difficulty > reviewed.difficulty)
    }

    @Test
    fun reviewCard_hardGoodEasy_growStabilityAndOrderDifficulty() {
        val reviewed = FsrsCard(
            cardId = "v_n3_020",
            cardType = "VOCAB",
            state = CardLearningState.REVIEW,
            stability = 8.0,
            difficulty = 5.5,
            reps = 3,
            lapses = 0,
            lastReviewEpochMs = baseTime - 8L * dayMs
        )

        val hard = scheduler.schedule(reviewed, ReviewRating.HARD, baseTime).updatedCard
        val good = scheduler.schedule(reviewed, ReviewRating.GOOD, baseTime).updatedCard
        val easy = scheduler.schedule(reviewed, ReviewRating.EASY, baseTime).updatedCard

        assertEquals(CardLearningState.REVIEW, hard.state)
        assertEquals(CardLearningState.REVIEW, good.state)
        assertEquals(CardLearningState.REVIEW, easy.state)

        // All non-lapse ratings must grow stability monotonically
        assertTrue(hard.stability > reviewed.stability)
        assertTrue(hard.stability < good.stability)
        assertTrue(good.stability < easy.stability)

        // Difficulty increases on HARD, eases on EASY, always within [1.0, 10.0]
        assertTrue(hard.difficulty > reviewed.difficulty)
        assertTrue(easy.difficulty < reviewed.difficulty)
        assertTrue(hard.difficulty > good.difficulty)
        assertTrue(good.difficulty > easy.difficulty)
        assertTrue(hard.difficulty in 1.0..10.0)
        assertTrue(good.difficulty in 1.0..10.0)
        assertTrue(easy.difficulty in 1.0..10.0)

        // Interval ordering
        assertTrue(hard.scheduledDays <= good.scheduledDays)
        assertTrue(good.scheduledDays < easy.scheduledDays)
    }

    @Test
    fun reviewCard_extremeDifficultyAndInterval_stayStrictlyClamped() {
        val hardest = FsrsCard(
            cardId = "v_n1_hard",
            cardType = "VOCAB",
            state = CardLearningState.REVIEW,
            stability = 0.3,
            difficulty = 9.95,
            reps = 5,
            lapses = 3,
            lastReviewEpochMs = baseTime - 5L * dayMs
        )
        val afterAgain = scheduler.schedule(hardest, ReviewRating.AGAIN, baseTime).updatedCard
        assertTrue("Difficulty must not exceed 10.0", afterAgain.difficulty <= 10.0)
        assertTrue("Post-lapse stability floor is 0.2", afterAgain.stability >= 0.2)
        assertEquals(4, afterAgain.lapses)

        val easiest = FsrsCard(
            cardId = "v_n5_easy",
            cardType = "VOCAB",
            state = CardLearningState.REVIEW,
            stability = 400.0,
            difficulty = 1.05,
            reps = 10,
            lapses = 0,
            lastReviewEpochMs = baseTime - 300L * dayMs
        )
        val afterEasy = scheduler.schedule(easiest, ReviewRating.EASY, baseTime)
        assertTrue("Difficulty must not drop below 1.0", afterEasy.updatedCard.difficulty >= 1.0)
        assertEquals(365.0, afterEasy.updatedCard.scheduledDays, 1e-6)
        assertTrue("Expected year label for 365d, got ${afterEasy.intervalLabel}", afterEasy.intervalLabel.endsWith("年"))
    }

    @Test
    fun multiStepLifecycle_newToReviewToLapseAndRecovery() {
        var card = FsrsCard(cardId = "v_n4_seq", cardType = "VOCAB")
        var now = baseTime

        val step1 = scheduler.schedule(card, ReviewRating.GOOD, now)
        card = step1.updatedCard
        assertEquals(CardLearningState.REVIEW, card.state)
        assertEquals(1, card.reps)

        now += (card.scheduledDays * dayMs).toLong()
        val step2 = scheduler.schedule(card, ReviewRating.GOOD, now)
        assertTrue(step2.updatedCard.stability > card.stability)
        card = step2.updatedCard
        assertEquals(2, card.reps)

        now += (card.scheduledDays * dayMs).toLong()
        val step3 = scheduler.schedule(card, ReviewRating.AGAIN, now)
        assertEquals(CardLearningState.RELEARNING, step3.updatedCard.state)
        assertEquals(1, step3.updatedCard.lapses)
        assertTrue(step3.updatedCard.stability < card.stability)
        card = step3.updatedCard

        now += 600_000L
        val step4 = scheduler.schedule(card, ReviewRating.GOOD, now)
        assertEquals(CardLearningState.REVIEW, step4.updatedCard.state)
        assertEquals(4, step4.updatedCard.reps)
        assertEquals(1, step4.updatedCard.lapses)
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
            lastReviewEpochMs = baseTime - 6L * dayMs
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

    @Test
    fun sameDayRecovery_againThenGoodEnforcesOvernightConsolidation() {
        val fresh = FsrsCard(cardId = "kana_seion_001_a", cardType = "KANA")
        val failed = scheduler.schedule(fresh, ReviewRating.AGAIN, baseTime).updatedCard
        assertTrue("Initial AGAIN stability should be low", failed.stability < 1.0)

        // Reviewing 10 minutes later on the same day and answering GOOD must require overnight
        // consolidation (S < 3.0 mastery bar, due +1 day) rather than falsely marking mastered!
        val recovered = scheduler.schedule(failed, ReviewRating.GOOD, baseTime + 600_000L).updatedCard
        assertEquals(CardLearningState.REVIEW, recovered.state)
        assertTrue(
            "Same-day GOOD graduation should stay below 3.0 mastery until overnight review, got ${recovered.stability}",
            recovered.stability in 1.0..2.99
        )
        assertEquals(1.0, recovered.scheduledDays, 1e-6)

        // After sleeping 1 day and recalling GOOD again, stability naturally crosses >= 3.0 mastery!
        val nextDay = scheduler.schedule(recovered, ReviewRating.GOOD, baseTime + dayMs).updatedCard
        assertTrue("Day-1 recall must cross >= 3.0 mastery, got ${nextDay.stability}", nextDay.stability >= 3.0)
    }

    @Test
    fun dayZeroHard_doesNotFalselyTriggerWeakWordsThreshold() {
        val fresh = FsrsCard(cardId = "v_n5_new", cardType = "VOCAB")
        val hard = scheduler.schedule(fresh, ReviewRating.HARD, baseTime).updatedCard
        assertTrue("Day-0 HARD difficulty must stay < 6.5 so beginners aren't penalized", hard.difficulty < 6.5)
        assertEquals(FsrsScheduler.DAY_ZERO_HARD_STABILITY, hard.stability, 1e-6)
    }
}
