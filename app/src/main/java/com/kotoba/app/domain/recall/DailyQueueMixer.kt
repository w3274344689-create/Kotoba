package com.kotoba.app.domain.recall

import kotlin.math.roundToInt

/**
 * Pure daily session mixer for FSRS-5 Spaced Repetition:
 * 1. Reserves ~30% of each round for new material whenever new cards exist, so even if reviews
 *    pile up after a busy day, the learner still gets fresh cards alongside urgent due reviews.
 * 2. Evenly interleaves reviews and new cards (e.g. R, R, N, R, R, N...) while preserving
 *    overdue priority within reviews and curriculum order within new cards.
 */
object DailyQueueMixer {

    fun computeReviewCap(maxItems: Int, hasAvailableNewCards: Boolean): Int {
        val safeMax = maxItems.coerceAtLeast(1)
        if (!hasAvailableNewCards || safeMax < 4) return safeMax
        val newReserve = (safeMax * 0.30).roundToInt().coerceIn(2, safeMax - 2)
        return (safeMax - newReserve).coerceAtLeast(1)
    }

    fun <T> interleave(reviews: List<T>, newItems: List<T>): List<T> {
        if (reviews.isEmpty()) return newItems
        if (newItems.isEmpty()) return reviews

        val total = reviews.size + newItems.size
        val result = ArrayList<T>(total)
        var rIdx = 0
        var nIdx = 0

        // Spread the smaller group smoothly across the larger group using error accumulation
        while (rIdx < reviews.size && nIdx < newItems.size) {
            val rProgress = rIdx.toDouble() / reviews.size
            val nProgress = nIdx.toDouble() / newItems.size
            if (rProgress <= nProgress) {
                result.add(reviews[rIdx++])
            } else {
                result.add(newItems[nIdx++])
            }
        }
        while (rIdx < reviews.size) result.add(reviews[rIdx++])
        while (nIdx < newItems.size) result.add(newItems[nIdx++])
        return result
    }
}
