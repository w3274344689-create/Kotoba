package com.kotoba.app.domain.recall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyProgressCalculatorTest {

    @Test
    fun reachesFull100PercentOnceDailyTargetMetAndNoDueRemain() {
        assertEquals(0f, DailyProgressCalculator.progressFraction(0, 0, 12), 1e-5f)
        assertEquals(0.5f, DailyProgressCalculator.progressFraction(6, 0, 12), 1e-5f)
        assertEquals(1f, DailyProgressCalculator.progressFraction(12, 0, 12), 1e-5f)
        // Regression test for the 84/(84+12)=88% Zeno paradox bug
        assertEquals(1f, DailyProgressCalculator.progressFraction(84, 0, 12), 1e-5f)
        assertTrue(DailyProgressCalculator.isGoalMet(84, 0, 12))
    }

    @Test
    fun accountsForRemainingDueCardsBeforeReaching100Percent() {
        assertEquals(10f / 15f, DailyProgressCalculator.progressFraction(10, 5, 12), 1e-5f)
        assertFalse(DailyProgressCalculator.isGoalMet(10, 5, 12))
        assertEquals(1f, DailyProgressCalculator.progressFraction(15, 0, 12), 1e-5f)
        assertTrue(DailyProgressCalculator.isGoalMet(15, 0, 12))
    }
}
