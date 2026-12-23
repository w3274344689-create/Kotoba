package com.kotoba.app.domain.recall

/**
 * Pure daily study progress calculator (eliminates the Zeno's paradox where
 * adding a fixed daily target on top of reviewedToday prevented progress from ever reaching 100%).
 */
object DailyProgressCalculator {

    fun progressFraction(
        reviewedToday: Int,
        dueCount: Int,
        dailyTarget: Int
    ): Float {
        val safeReviewed = reviewedToday.coerceAtLeast(0)
        val safeDue = dueCount.coerceAtLeast(0)
        val safeTarget = dailyTarget.coerceAtLeast(1)
        if (safeDue == 0 && safeReviewed >= safeTarget) return 1f
        val denominator = (safeReviewed + safeDue).coerceAtLeast(safeTarget)
        return (safeReviewed.toFloat() / denominator).coerceIn(0f, 1f)
    }

    fun isGoalMet(
        reviewedToday: Int,
        dueCount: Int,
        dailyTarget: Int
    ): Boolean = dueCount <= 0 && reviewedToday >= dailyTarget.coerceAtLeast(1)
}
