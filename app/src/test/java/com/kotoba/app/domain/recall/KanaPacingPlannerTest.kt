package com.kotoba.app.domain.recall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KanaPacingPlannerTest {

    private fun snapshot(
        hiraSeionMastered: Int = 0,
        hiraDakuonMastered: Int = 0,
        hiraYouonMastered: Int = 0,
        hiraInFlight: Int = 0,
        kataSeionMastered: Int = 0,
        kataExtMastered: Int = 0,
        kataInFlight: Int = 0
    ) = KanaMasterySnapshot(
        hiraSeionTotal = 46,
        hiraSeionMastered = hiraSeionMastered,
        hiraDakuonTotal = 25,
        hiraDakuonMastered = hiraDakuonMastered,
        hiraYouonTotal = 33,
        hiraYouonMastered = hiraYouonMastered,
        hiraInFlight = hiraInFlight,
        kataSeionTotal = 46,
        kataSeionMastered = kataSeionMastered,
        kataExtTotal = 58,
        kataExtMastered = kataExtMastered,
        kataInFlight = kataInFlight
    )

    @Test
    fun blocksNewVocabUntilAll104HiraganaMastered() {
        val seion = KanaPacingPlanner.plan(snapshot(hiraSeionMastered = 45))
        assertEquals(KanaPacingPlan.Phase.HIRA_SEION, seion.phase)
        assertEquals(0, seion.newVocabQuota)
        assertTrue(seion.isPureHiraganaPhase)

        val dakuon = KanaPacingPlanner.plan(snapshot(hiraSeionMastered = 46, hiraDakuonMastered = 10))
        assertEquals(KanaPacingPlan.Phase.HIRA_DAKUON, dakuon.phase)
        assertEquals("DAKUON", dakuon.targetKanaCategory)
        assertEquals(0, dakuon.newVocabQuota)

        val youon = KanaPacingPlanner.plan(snapshot(hiraSeionMastered = 46, hiraDakuonMastered = 25, hiraYouonMastered = 32))
        assertEquals(KanaPacingPlan.Phase.HIRA_YOUON, youon.phase)
        assertEquals("YOUON", youon.targetKanaCategory)
        assertEquals(0, youon.newVocabQuota)
    }

    @Test
    fun afterAll104HiraganaMastered_unlocksNonKatakanaN5VocabAndParallelKatakana() {
        val plan = KanaPacingPlanner.plan(snapshot(hiraSeionMastered = 46, hiraDakuonMastered = 25, hiraYouonMastered = 33))
        assertEquals(KanaPacingPlan.Phase.VOCAB_AND_KATA_SEION, plan.phase)
        assertFalse(plan.isPureHiraganaPhase)
        assertTrue(plan.targetKatakana)
        assertFalse(plan.allowKatakanaVocab)
        assertTrue(plan.newVocabQuota > 0)
        assertEquals(KanaPacingPlanner.PARALLEL_KATA_NEW_QUOTA, plan.newKanaQuota)
    }

    @Test
    fun afterKatakanaSeionMastered_unlocksKatakanaLoanwordVocab() {
        val plan = KanaPacingPlanner.plan(
            snapshot(hiraSeionMastered = 46, hiraDakuonMastered = 25, hiraYouonMastered = 33, kataSeionMastered = 46)
        )
        assertEquals(KanaPacingPlan.Phase.VOCAB_AND_KATA_EXT, plan.phase)
        assertTrue(plan.allowKatakanaVocab)
        assertTrue(plan.targetKatakana)
    }

    @Test
    fun gentlePaceCapsInFlightWindowAndNewKana() {
        val gentle = KanaPacingPlanner.plan(snapshot(hiraInFlight = 3), gentlePace = true)
        assertEquals(2, gentle.newKanaQuota)
        val full = KanaPacingPlanner.plan(snapshot(hiraInFlight = 5), gentlePace = true)
        assertEquals(0, full.newKanaQuota)
    }

    @Test
    fun containsKatakanaDetectsLoanwordsAndChoon() {
        assertTrue(KanaPacingPlanner.containsKatakana("コーヒー"))
        assertTrue(KanaPacingPlanner.containsKatakana("カメラ"))
        assertFalse(KanaPacingPlanner.containsKatakana("図書館"))
        assertFalse(KanaPacingPlanner.containsKatakana("べんきょうする"))
    }
}
