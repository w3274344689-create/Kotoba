package com.kotoba.app.domain.recall

/**
 * Pure, unit-testable pacing planner for absolute beginners (study goal "50音起").
 *
 * Instead of mixing new kana and new vocab from minute one, learners first conquer the 46 clean
 * (seion) kana row by row (あ行 → か行 → さ行 …) with a small "in-flight" window, and only after
 * enough seion are mastered do N5 words get blended in smoothly.
 */
data class KanaPacingPlan(
    val newKanaQuota: Int,
    val newVocabQuota: Int,
    val phase: Phase
) {
    enum class Phase { SEION_FOCUS, SEION_BLEND, FREE_MIX }
}

object KanaPacingPlanner {
    const val MAX_IN_FLIGHT_KANA = 8
    const val MAX_NEW_KANA_PER_SESSION = 5
    const val BLEND_VOCAB_QUOTA = 3
    const val POST_SEION_NEW_KANA = 2

    fun plan(
        seionTotal: Int,
        seionMastered: Int,
        introducedUnmasteredKana: Int
    ): KanaPacingPlan {
        if (seionTotal <= 0 || seionMastered >= seionTotal) {
            return KanaPacingPlan(
                newKanaQuota = POST_SEION_NEW_KANA,
                newVocabQuota = Int.MAX_VALUE,
                phase = KanaPacingPlan.Phase.FREE_MIX
            )
        }
        val room = (MAX_IN_FLIGHT_KANA - introducedUnmasteredKana).coerceAtLeast(0)
        val newKana = minOf(MAX_NEW_KANA_PER_SESSION, room)
        val ratio = seionMastered.toFloat() / seionTotal
        return if (ratio < 0.5f) {
            KanaPacingPlan(newKana, 0, KanaPacingPlan.Phase.SEION_FOCUS)
        } else {
            KanaPacingPlan(newKana, BLEND_VOCAB_QUOTA, KanaPacingPlan.Phase.SEION_BLEND)
        }
    }

    fun categoryRank(category: String): Int = when (category) {
        "SEION" -> 0
        "DAKUON" -> 1
        "YOUON" -> 2
        else -> 3
    }
}
