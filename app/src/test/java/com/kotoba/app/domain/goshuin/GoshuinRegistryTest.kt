package com.kotoba.app.domain.goshuin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoshuinRegistryTest {

    @Test
    fun evaluate_freshLearnerOnlyHasDefaultKotobaOriginUnlocked() {
        val seals = GoshuinRegistry.evaluate(
            GoshuinStatsInput(
                masteredKana = 0,
                totalKana = 104,
                masteredVocab = 0,
                totalReviews = 0,
                streakDays = 0,
                savedSongsCount = 1,
                bookmarkCount = 0,
                dojoCompletedCount = 0,
                perfectSessionCount = 0,
                immersionCompletedCount = 0,
                n5Mastered = 0,
                n5Total = 750
            )
        )
        assertEquals(12, seals.size)
        val unlocked = seals.filter { it.unlocked }
        assertEquals(listOf(GoshuinRegistry.DEFAULT_SEAL_ID), unlocked.map { it.id })
        assertTrue(seals.all { it.stampChars.length == 2 })
    }

    @Test
    fun evaluate_unlocksExpectedMilestonesAndResolvesPreferredUnlockedSeal() {
        val seals = GoshuinRegistry.evaluate(
            GoshuinStatsInput(
                masteredKana = 52,
                totalKana = 104,
                masteredVocab = 120,
                totalReviews = 300,
                streakDays = 7,
                savedSongsCount = 3,
                bookmarkCount = 25,
                dojoCompletedCount = 3,
                perfectSessionCount = 2,
                immersionCompletedCount = 1,
                n5Mastered = 120,
                n5Total = 750
            )
        )
        val byId = seals.associateBy { it.id }
        assertTrue(byId.getValue("first_sound").unlocked)
        assertFalse(byId.getValue("kana_complete").unlocked)
        assertTrue(byId.getValue("streak_3").unlocked)
        assertTrue(byId.getValue("streak_7").unlocked)
        assertFalse(byId.getValue("streak_30").unlocked)
        assertTrue(byId.getValue("vocab_100").unlocked)
        assertTrue(byId.getValue("dojo_master").unlocked)
        assertTrue(byId.getValue("lyrics_poet").unlocked)

        // Selecting an unlocked seal returns it; selecting a locked seal falls back safely
        assertEquals("dojo_master", GoshuinRegistry.resolveActiveSeal(seals, "dojo_master").id)
        assertEquals(GoshuinRegistry.DEFAULT_SEAL_ID, GoshuinRegistry.resolveActiveSeal(seals, "vocab_1000").id)
    }
}
