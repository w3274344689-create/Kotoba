package com.kotoba.app.domain.recall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyQueueMixerTest {

    @Test
    fun computeReviewCap_reservesRoughlyThirtyPercentForNewCards() {
        assertEquals(8, DailyQueueMixer.computeReviewCap(maxItems = 12, hasAvailableNewCards = true))
        assertEquals(14, DailyQueueMixer.computeReviewCap(maxItems = 20, hasAvailableNewCards = true))
        assertEquals(6, DailyQueueMixer.computeReviewCap(maxItems = 8, hasAvailableNewCards = true))
    }

    @Test
    fun computeReviewCap_usesFullCapacityWhenNoNewCardsOrTinySession() {
        assertEquals(12, DailyQueueMixer.computeReviewCap(maxItems = 12, hasAvailableNewCards = false))
        assertEquals(3, DailyQueueMixer.computeReviewCap(maxItems = 3, hasAvailableNewCards = true))
        assertEquals(1, DailyQueueMixer.computeReviewCap(maxItems = 0, hasAvailableNewCards = true))
    }

    @Test
    fun interleave_weavesReviewsAndNewCardsEvenlyWhilePreservingRelativeOrder() {
        val reviews = listOf("R1", "R2", "R3", "R4", "R5", "R6", "R7", "R8")
        val newItems = listOf("N1", "N2", "N3", "N4")

        val mixed = DailyQueueMixer.interleave(reviews, newItems)

        assertEquals(12, mixed.size)
        assertEquals(reviews, mixed.filter { it.startsWith("R") })
        assertEquals(newItems, mixed.filter { it.startsWith("N") })
        // First card should be an overdue review, and new cards should appear well before the end
        assertEquals("R1", mixed.first())
        val firstNewIndex = mixed.indexOf("N1")
        assertTrue("Expected N1 interleaved early, got index $firstNewIndex in $mixed", firstNewIndex in 1..3)
        // New cards should never be clumped back-to-back when outnumbered 2:1 by reviews
        for (i in 0 until mixed.lastIndex) {
            assertTrue(
                "New cards should not clump consecutively in $mixed",
                !(mixed[i].startsWith("N") && mixed[i + 1].startsWith("N"))
            )
        }
    }

    @Test
    fun interleave_handlesEmptyReviewOrNewListsGracefully() {
        assertEquals(listOf("N1", "N2"), DailyQueueMixer.interleave(emptyList(), listOf("N1", "N2")))
        assertEquals(listOf("R1", "R2"), DailyQueueMixer.interleave(listOf("R1", "R2"), emptyList()))
        assertEquals(emptyList<String>(), DailyQueueMixer.interleave<String>(emptyList(), emptyList()))
    }
}
