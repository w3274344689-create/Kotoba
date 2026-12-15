package com.kotoba.app.domain.recall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KanaPacingPlannerTest {

    @Test
    fun freshBeginnerFocusesOnSeionAndBlocksNewVocab() {
        val plan = KanaPacingPlanner.plan(seionTotal = 46, seionMastered = 0, introducedUnmasteredKana = 0)
        assertEquals(KanaPacingPlan.Phase.SEION_FOCUS, plan.phase)
        assertEquals(KanaPacingPlanner.MAX_NEW_KANA_PER_SESSION, plan.newKanaQuota)
        assertEquals(0, plan.newVocabQuota)
    }

    @Test
    fun inFlightWindowCapsNewKanaToAvoidPileUp() {
        val almostFull = KanaPacingPlanner.plan(46, 3, introducedUnmasteredKana = 7)
        assertEquals(1, almostFull.newKanaQuota)
        val full = KanaPacingPlanner.plan(46, 3, introducedUnmasteredKana = 12)
        assertEquals(0, full.newKanaQuota)
    }

    @Test
    fun halfwayThroughSeionBlendsSmallVocabQuota() {
        val plan = KanaPacingPlanner.plan(46, seionMastered = 23, introducedUnmasteredKana = 2)
        assertEquals(KanaPacingPlan.Phase.SEION_BLEND, plan.phase)
        assertEquals(KanaPacingPlanner.BLEND_VOCAB_QUOTA, plan.newVocabQuota)
        assertTrue(plan.newKanaQuota > 0)
    }

    @Test
    fun afterAllSeionMasteredFreeMixUnlocksVocab() {
        val plan = KanaPacingPlanner.plan(46, seionMastered = 46, introducedUnmasteredKana = 0)
        assertEquals(KanaPacingPlan.Phase.FREE_MIX, plan.phase)
        assertEquals(Int.MAX_VALUE, plan.newVocabQuota)
        assertEquals(KanaPacingPlanner.POST_SEION_NEW_KANA, plan.newKanaQuota)
    }

    @Test
    fun categoryRankOrdersSeionBeforeDakuonBeforeYouon() {
        val sorted = listOf("YOUON", "SEION", "DAKUON").sortedBy { KanaPacingPlanner.categoryRank(it) }
        assertEquals(listOf("SEION", "DAKUON", "YOUON"), sorted)
    }
}
