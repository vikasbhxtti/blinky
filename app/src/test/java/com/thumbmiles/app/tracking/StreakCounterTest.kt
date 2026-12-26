package com.thumbmiles.app.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

class StreakCounterTest {
    @Test
    fun survivesALongReelButNotABreak() {
        val counter = StreakCounter()
        var clock = 1_000_000L
        repeat(5) {
            clock += 50_000
            counter.onReels(clock, 1)
        }
        assertEquals(5, counter.streak)
        counter.onReels(clock + 61_000, 1)
        assertEquals(1, counter.streak)
    }

    @Test
    fun timesReelsButNotAbsences() {
        val counter = StreakCounter()
        assertEquals(0L, counter.onReels(1_000_000, 1))
        assertEquals(12_000L, counter.onReels(1_012_000, 1))
        assertEquals("a long reel, or a short distraction", 60_000L, counter.onReels(1_112_000, 1))
        assertEquals(0L, counter.onReels(1_300_000, 1))
    }
}
