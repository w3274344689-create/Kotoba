package com.kotoba.app.domain.fsrs

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin FSRS-5 (Free Spaced Repetition Scheduler) implementation.
 * Computes Stability (S), Difficulty (D), Retrievability (R), and optimal review intervals.
 */
class FsrsScheduler(
    private val params: FsrsParameters = FsrsParameters()
) {
    private val factor = 19.0 / 81.0
    private val decay = -0.5

    fun retrievability(elapsedDays: Double, stability: Double): Double {
        if (stability <= 0.0) return 0.0
        val t = max(0.0, elapsedDays)
        return (1.0 + factor * t / stability).pow(decay)
    }

    fun nextIntervalDays(stability: Double, targetRetention: Double = params.requestRetention): Double {
        val r = targetRetention.coerceIn(0.75, 0.98)
        val raw = (stability / factor) * (r.pow(1.0 / decay) - 1.0)
        return raw.coerceIn(1.0, params.maximumIntervalDays)
    }

    fun previewAllRatings(
        card: FsrsCard,
        nowEpochMs: Long,
        targetRetention: Double = params.requestRetention
    ): Map<ReviewRating, SchedulingOption> {
        return ReviewRating.entries.associateWith { rating ->
            schedule(card, rating, nowEpochMs, targetRetention)
        }
    }

    fun schedule(
        card: FsrsCard,
        rating: ReviewRating,
        nowEpochMs: Long,
        targetRetention: Double = params.requestRetention
    ): SchedulingOption {
        val elapsedDays = if (card.lastReviewEpochMs > 0L) {
            max(0.0, (nowEpochMs - card.lastReviewEpochMs) / MS_PER_DAY)
        } else {
            0.0
        }

        val w = params.w
        val nextReps = card.reps + 1
        var nextLapses = card.lapses

        val nextS: Double
        val nextD: Double
        val nextState: CardLearningState
        val intervalDays: Double
        val dueMs: Long
        val label: String

        if (card.state == CardLearningState.NEW || card.stability <= 0.0) {
            nextD = initDayZeroDifficulty(rating, w)
            when (rating) {
                ReviewRating.AGAIN -> {
                    nextS = initStability(ReviewRating.AGAIN, w)
                    nextState = CardLearningState.LEARNING
                    intervalDays = 10.0 / (24.0 * 60.0)
                    dueMs = nowEpochMs + 10 * MS_PER_MINUTE
                    label = "10分钟"
                }
                ReviewRating.HARD -> {
                    // Deliberately stays below 3.0 mastery & D < 6.5 so honest first-time learners
                    // get a gentle 12-hour check-in without being falsely pushed into Weak Words.
                    nextS = DAY_ZERO_HARD_STABILITY
                    nextState = CardLearningState.LEARNING
                    intervalDays = 12.0 / 24.0
                    dueMs = nowEpochMs + 12 * MS_PER_HOUR
                    label = "12小时"
                }
                ReviewRating.GOOD -> {
                    // Overnight sleep-consolidation lock: S = 1.35 (< 3.0 mastery bar) + 1 day due.
                    // Day-1 successful recall naturally elevates stability past 3.0 for true mastery.
                    nextS = DAY_ZERO_GOOD_STABILITY
                    nextState = CardLearningState.REVIEW
                    intervalDays = 1.0
                    dueMs = nowEpochMs + MS_PER_DAY.toLong()
                    label = formatDays(intervalDays)
                }
                ReviewRating.EASY -> {
                    // Verified skip for genuinely already-known cards: crosses mastery cleanly at 4 days
                    // instead of overshooting 16 days with zero testing.
                    nextS = DAY_ZERO_EASY_STABILITY
                    nextState = CardLearningState.REVIEW
                    intervalDays = max(3.0, min(4.0, nextIntervalDays(nextS, targetRetention).roundToInt().toDouble()))
                    dueMs = nowEpochMs + (intervalDays * MS_PER_DAY).toLong()
                    label = formatDays(intervalDays)
                }
            }
        } else {
            val r = retrievability(elapsedDays, card.stability)
            nextD = nextDifficulty(card.difficulty, rating, w)

            if (rating == ReviewRating.AGAIN) {
                nextLapses += 1
                nextS = max(
                    0.2,
                    w[11] *
                        card.difficulty.pow(-w[12]) *
                        ((card.stability + 1.0).pow(w[13]) - 1.0) *
                        exp(w[14] * (1.0 - r))
                )
                nextState = CardLearningState.RELEARNING
                intervalDays = 10.0 / (24.0 * 60.0)
                dueMs = nowEpochMs + 10 * MS_PER_MINUTE
                label = "10分钟"
            } else {
                val isSameDay = elapsedDays < 1.0
                if (isSameDay) {
                    // Official FSRS-5 short-term stability update using w[17], w[18]
                    val shortTermS = card.stability * exp(w[17] * (rating.value - 3.0 + w[18]))
                    val graduatingOrRecovering =
                        card.state == CardLearningState.LEARNING ||
                            card.state == CardLearningState.RELEARNING ||
                            card.stability < DAY_ZERO_GOOD_STABILITY
                    nextS = when {
                        graduatingOrRecovering && rating == ReviewRating.GOOD ->
                            max(DAY_ZERO_GOOD_STABILITY, min(2.4, max(card.stability * 1.15, shortTermS)))
                        graduatingOrRecovering && rating == ReviewRating.EASY ->
                            max(DAY_ZERO_EASY_STABILITY * 0.8, min(4.5, shortTermS))
                        rating == ReviewRating.HARD ->
                            max(card.stability * 1.10, shortTermS)
                        else ->
                            max(card.stability * 1.05, shortTermS)
                    }
                } else {
                    val hardPenalty = if (rating == ReviewRating.HARD) w[15] else 1.0
                    val easyBonus = if (rating == ReviewRating.EASY) w[16] else 1.0
                    val sInc = exp(w[8]) *
                        (11.0 - card.difficulty) *
                        card.stability.pow(-w[9]) *
                        (exp(w[10] * (1.0 - r)) - 1.0) *
                        hardPenalty *
                        easyBonus
                    nextS = max(card.stability * 1.02, card.stability * (1.0 + sInc))
                }
                nextState = CardLearningState.REVIEW

                val rawDays = nextIntervalDays(nextS, targetRetention)
                val adjustedDays = when (rating) {
                    ReviewRating.HARD -> max(1.0, (rawDays * 0.85).roundToInt().toDouble())
                    ReviewRating.GOOD -> max(1.0, rawDays.roundToInt().toDouble())
                    ReviewRating.EASY -> max(2.0, (rawDays * 1.25).roundToInt().toDouble())
                    ReviewRating.AGAIN -> 1.0
                }
                intervalDays = min(adjustedDays, params.maximumIntervalDays)
                dueMs = nowEpochMs + (intervalDays * MS_PER_DAY).toLong()
                label = formatDays(intervalDays)
            }
        }

        val updated = card.copy(
            state = nextState,
            stability = nextS,
            difficulty = nextD,
            elapsedDays = elapsedDays,
            scheduledDays = intervalDays,
            reps = nextReps,
            lapses = nextLapses,
            lastReviewEpochMs = nowEpochMs,
            dueEpochMs = dueMs
        )

        return SchedulingOption(
            rating = rating,
            updatedCard = updated,
            intervalLabel = label
        )
    }

    private fun initStability(rating: ReviewRating, w: DoubleArray): Double {
        return max(0.1, w[rating.value - 1])
    }

    private fun initDifficulty(rating: ReviewRating, w: DoubleArray): Double {
        val d = w[4] - exp(w[5] * (rating.value - 1)) + 1.0
        return d.coerceIn(1.0, 10.0)
    }

    private fun initDayZeroDifficulty(rating: ReviewRating, w: DoubleArray): Double {
        val base = initDifficulty(rating, w)
        return when (rating) {
            // Keep first-day HARD below WeakWordsSelector's 6.5 threshold so beginners aren't
            // falsely penalized into the Mistake Notebook on their first exposure.
            ReviewRating.HARD -> min(base, 6.45)
            else -> base
        }
    }

    private fun nextDifficulty(currentD: Double, rating: ReviewRating, w: DoubleArray): Double {
        val deltaD = -w[6] * (rating.value - 3.0)
        val damped = currentD + deltaD * (10.0 - currentD) / 9.0
        val meanReversion = w[7] * initDifficulty(ReviewRating.EASY, w) + (1.0 - w[7]) * damped
        return meanReversion.coerceIn(1.0, 10.0)
    }

    private fun formatDays(days: Double): String {
        val rounded = days.roundToInt()
        return when {
            rounded < 1 -> "今天"
            rounded < 30 -> "${rounded}天"
            rounded < 365 -> "${String.format("%.1f", days / 30.0)}月"
            else -> "${String.format("%.1f", days / 365.0)}年"
        }
    }

    companion object {
        const val DAY_ZERO_HARD_STABILITY = 0.85
        const val DAY_ZERO_GOOD_STABILITY = 1.35
        const val DAY_ZERO_EASY_STABILITY = 4.20

        private const val MS_PER_MINUTE = 60_000L
        private const val MS_PER_HOUR = 3_600_000L
        private const val MS_PER_DAY = 86_400_000.0
    }
}
