package com.kotoba.app.domain.recall

/**
 * 6-phase beginner curriculum pacing planner (study goal "五十音 · N5").
 *
 * Strictly completes ALL 104 Hiragana (46 Seion -> 25 Dakuon -> 33 Youon) with ZERO new vocab
 * interference so learners can actually read N5 vocabulary (45.9% of N5 requires Dakuon/Youon!).
 * Once all 104 Hiragana are mastered, unlocks N5 non-Katakana core vocabulary (665 words) while
 * introducing Katakana smoothly on an independent FSRS track (`kata_<stableId>`). Once Katakana
 * Seion (46) is mastered, unlocks all 726 N5 words including Katakana loanwords.
 */
data class KanaPacingPlan(
    val newKanaQuota: Int,
    val newVocabQuota: Int,
    val phase: Phase,
    val targetKanaCategory: String?, // "SEION", "DAKUON", "YOUON", or null when finished
    val targetKatakana: Boolean,
    val allowKatakanaVocab: Boolean,
    val phaseBadge: String,
    val phaseSubtitle: String
) {
    enum class Phase {
        HIRA_SEION,
        HIRA_DAKUON,
        HIRA_YOUON,
        VOCAB_AND_KATA_SEION,
        VOCAB_AND_KATA_EXT,
        FREE_VOCAB
    }

    val isPureHiraganaPhase: Boolean
        get() = phase == Phase.HIRA_SEION || phase == Phase.HIRA_DAKUON || phase == Phase.HIRA_YOUON
}

data class KanaMasterySnapshot(
    val hiraSeionTotal: Int,
    val hiraSeionMastered: Int,
    val hiraDakuonTotal: Int,
    val hiraDakuonMastered: Int,
    val hiraYouonTotal: Int,
    val hiraYouonMastered: Int,
    val hiraInFlight: Int,
    val kataSeionTotal: Int,
    val kataSeionMastered: Int,
    val kataExtTotal: Int,
    val kataExtMastered: Int,
    val kataInFlight: Int
) {
    val totalHiragana: Int get() = hiraSeionTotal + hiraDakuonTotal + hiraYouonTotal
    val masteredHiragana: Int get() = hiraSeionMastered + hiraDakuonMastered + hiraYouonMastered
    val totalKatakana: Int get() = kataSeionTotal + kataExtTotal
    val masteredKatakana: Int get() = kataSeionMastered + kataExtMastered
}

object KanaPacingPlanner {
    const val MASTERY_STABILITY_THRESHOLD = 3.0
    const val KATA_ID_PREFIX = "kata_"

    const val MAX_IN_FLIGHT_SEION = 8
    const val MAX_IN_FLIGHT_DAKUON = 10
    const val MAX_IN_FLIGHT_YOUON = 12
    const val MAX_IN_FLIGHT_KATA = 6

    const val MAX_NEW_KANA_PER_SESSION = 5
    const val MAX_NEW_YOUON_PER_SESSION = 6
    const val PARALLEL_KATA_NEW_QUOTA = 2

    fun kataCardId(baseStableId: String): String =
        if (baseStableId.startsWith(KATA_ID_PREFIX)) baseStableId else "$KATA_ID_PREFIX$baseStableId"

    fun isKatakanaCardId(cardId: String): Boolean = cardId.startsWith(KATA_ID_PREFIX)

    fun baseKanaId(cardId: String): String = cardId.removePrefix(KATA_ID_PREFIX)

    fun isMastered(stability: Double): Boolean = stability >= MASTERY_STABILITY_THRESHOLD

    fun containsKatakana(text: String): Boolean {
        for (ch in text) {
            if (ch in '\u30A1'..'\u30FA' || ch == 'ー') return true
        }
        return false
    }

    fun plan(
        snapshot: KanaMasterySnapshot,
        gentlePace: Boolean = false
    ): KanaPacingPlan {
        val seionWindow = if (gentlePace) 5 else MAX_IN_FLIGHT_SEION
        val dakuonWindow = if (gentlePace) 6 else MAX_IN_FLIGHT_DAKUON
        val youonWindow = if (gentlePace) 6 else MAX_IN_FLIGHT_YOUON
        val kataWindow = if (gentlePace) 4 else MAX_IN_FLIGHT_KATA

        val seionNewCap = if (gentlePace) 3 else MAX_NEW_KANA_PER_SESSION
        val dakuonNewCap = if (gentlePace) 3 else MAX_NEW_KANA_PER_SESSION
        val youonNewCap = if (gentlePace) 3 else MAX_NEW_YOUON_PER_SESSION
        val kataNewCap = if (gentlePace) 2 else PARALLEL_KATA_NEW_QUOTA
        val vocabNewCap = if (gentlePace) 4 else Int.MAX_VALUE

        // Phase 1: Hiragana Seion (46)
        if (snapshot.hiraSeionTotal > 0 && snapshot.hiraSeionMastered < snapshot.hiraSeionTotal) {
            val room = (seionWindow - snapshot.hiraInFlight).coerceAtLeast(0)
            return KanaPacingPlan(
                newKanaQuota = minOf(seionNewCap, room),
                newVocabQuota = 0,
                phase = KanaPacingPlan.Phase.HIRA_SEION,
                targetKanaCategory = "SEION",
                targetKatakana = false,
                allowKatakanaVocab = false,
                phaseBadge = "平假名清音 ${snapshot.hiraSeionMastered}/${snapshot.hiraSeionTotal}",
                phaseSubtitle = "按行打牢 46 清音 · 暂不混入生词"
            )
        }

        // Phase 2: Hiragana Dakuon / Handakuon (25)
        if (snapshot.hiraDakuonTotal > 0 && snapshot.hiraDakuonMastered < snapshot.hiraDakuonTotal) {
            val room = (dakuonWindow - snapshot.hiraInFlight).coerceAtLeast(0)
            return KanaPacingPlan(
                newKanaQuota = minOf(dakuonNewCap, room),
                newVocabQuota = 0,
                phase = KanaPacingPlan.Phase.HIRA_DAKUON,
                targetKanaCategory = "DAKUON",
                targetKatakana = false,
                allowKatakanaVocab = false,
                phaseBadge = "平假名浊音 ${snapshot.hiraDakuonMastered}/${snapshot.hiraDakuonTotal}",
                phaseSubtitle = "攻克 ゛/゜ 浊半浊音 · 学完平假名即解锁词库"
            )
        }

        // Phase 3: Hiragana Youon (33)
        if (snapshot.hiraYouonTotal > 0 && snapshot.hiraYouonMastered < snapshot.hiraYouonTotal) {
            val room = (youonWindow - snapshot.hiraInFlight).coerceAtLeast(0)
            return KanaPacingPlan(
                newKanaQuota = minOf(youonNewCap, room),
                newVocabQuota = 0,
                phase = KanaPacingPlan.Phase.HIRA_YOUON,
                targetKanaCategory = "YOUON",
                targetKatakana = false,
                allowKatakanaVocab = false,
                phaseBadge = "平假名拗音 ${snapshot.hiraYouonMastered}/${snapshot.hiraYouonTotal}",
                phaseSubtitle = "最后 33 个拗音拼读 · 完成后立刻解锁 N5 词库"
            )
        }

        // Phase 4: All 104 Hiragana mastered! Unlock N5 non-Katakana core vocab + parallel Katakana Seion
        if (snapshot.kataSeionTotal > 0 && snapshot.kataSeionMastered < snapshot.kataSeionTotal) {
            val room = (kataWindow - snapshot.kataInFlight).coerceAtLeast(0)
            return KanaPacingPlan(
                newKanaQuota = minOf(kataNewCap, room),
                newVocabQuota = vocabNewCap,
                phase = KanaPacingPlan.Phase.VOCAB_AND_KATA_SEION,
                targetKanaCategory = "SEION",
                targetKatakana = true,
                allowKatakanaVocab = false,
                phaseBadge = "N5 核心 + 片假名 ${snapshot.kataSeionMastered}/${snapshot.kataSeionTotal}",
                phaseSubtitle = "平假名全通！主攻 N5 词汇 · 少量并行片假名"
            )
        }

        // Phase 5: Katakana Seion mastered! Unlock ALL N5 words (including loanwords) + Katakana Dakuon/Youon
        if (snapshot.kataExtTotal > 0 && snapshot.kataExtMastered < snapshot.kataExtTotal) {
            val room = (kataWindow - snapshot.kataInFlight).coerceAtLeast(0)
            return KanaPacingPlan(
                newKanaQuota = minOf(kataNewCap, room),
                newVocabQuota = vocabNewCap,
                phase = KanaPacingPlan.Phase.VOCAB_AND_KATA_EXT,
                targetKanaCategory = null, // DAKUON then YOUON
                targetKatakana = true,
                allowKatakanaVocab = true,
                phaseBadge = "全量 N5 + 片假名进阶 ${snapshot.kataExtMastered}/${snapshot.kataExtTotal}",
                phaseSubtitle = "外来语已解锁 · 轻松收尾片假名浊/拗音"
            )
        }

        // Phase 6: All 208 Kana mastered -> 100% Free Vocab progression
        return KanaPacingPlan(
            newKanaQuota = 0,
            newVocabQuota = vocabNewCap,
            phase = KanaPacingPlan.Phase.FREE_VOCAB,
            targetKanaCategory = null,
            targetKatakana = false,
            allowKatakanaVocab = true,
            phaseBadge = "208 假名全精通",
            phaseSubtitle = "五十音筑基圆满 · 全力推进 JLPT 核心词库"
        )
    }

    fun categoryRank(category: String): Int = when (category) {
        "SEION" -> 0
        "DAKUON" -> 1
        "YOUON" -> 2
        else -> 3
    }
}
