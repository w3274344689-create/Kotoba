package com.kotoba.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class PitchAccentMoraTest {

    @Test
    fun plainHiraganaSplitsOneCharPerMora() {
        val ranges = splitIntoMoraRanges("はしる")
        assertEquals(listOf(0..0, 1..1, 2..2), ranges)
    }

    @Test
    fun smallYoonKanaCombinesWithPrecedingMora() {
        val ranges = splitIntoMoraRanges("きょう")
        assertEquals(listOf(0..1, 2..2), ranges)
        val katakana = splitIntoMoraRanges("コンピュータ")
        // コ(0), ン(1), ピュ(2..3), ー(4), タ(5)
        assertEquals(listOf(0..0, 1..1, 2..3, 4..4, 5..5), rangesOf(katakana))
    }

    @Test
    fun sokuonStaysIndependentMora() {
        val ranges = splitIntoMoraRanges("がっこう")
        assertEquals(listOf(0..0, 1..1, 2..2, 3..3), ranges)
    }

    private fun rangesOf(list: List<IntRange>) = list
}
