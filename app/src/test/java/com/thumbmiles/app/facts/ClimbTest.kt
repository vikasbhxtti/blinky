package com.thumbmiles.app.facts

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClimbTest {
    private val today = LocalDate.of(2026, 12, 26)

    @Test
    fun climbsOnePeakAfterAnother() {
        assertEquals(Peak.Giraffe, climbFor(0.0).next)
        val climb = climbFor(414.0)
        assertEquals(listOf(Peak.Giraffe, Peak.Whale, Peak.Liberty, Peak.Eiffel), climb.topped)
        assertEquals(Peak.Burj, climb.next)
        assertEquals(0.5f, climb.progress)
        assertEquals(414.0, climb.metersToGo, 0.001)
        assertEquals(Peak.Fuji, climbFor(828.0).next)
    }

    @Test
    fun guessesWhenTheTopIsReached() {
        assertEquals(LocalDate.of(2027, 1, 7), climbFor(414.0).arrival(today, pace = 35.0))
        assertNull("nothing scrolled lately", climbFor(414.0).arrival(today, pace = 0.0))
        assertNull("years away", climbFor(9_000.0).arrival(today, pace = 10.0))
    }

    @Test
    fun runsOutOfThingsToClimb() {
        val climb = climbFor(500_000.0)
        assertNull(climb.next)
        assertEquals(1f, climb.progress)
        assertNull(climb.arrival(today, pace = 100.0))
    }
}
