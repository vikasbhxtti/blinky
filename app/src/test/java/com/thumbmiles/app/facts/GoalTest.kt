package com.thumbmiles.app.facts

import com.thumbmiles.app.data.DayTotal
import com.thumbmiles.app.data.Settings
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalTest {
    private val today = LocalDate.of(2026, 12, 26)
    private val byReels = Settings(
        units = Units.Imperial, includeSideways = false, hasSeenIntro = true, meterLimit = 0, reelLimit = 50,
        showCounter = true, showReminders = true, showCheckIns = true,
    )
    private val byTime = byReels.copy(reelLimit = 0, minuteLimit = 30)

    private fun day(reels: Int = 0, minutes: Double = 0.0, meters: Double = 0.0) =
        DayTotal(today, meters, reels, reelMillis = (minutes * 60_000).toLong())

    @Test
    fun countsInWhicheverLimitIsOn() {
        assertEquals(Goal.Reels to 50, byReels.goal to byReels.goalLimit)
        assertEquals(Goal.Time to 30, byTime.goal to byTime.goalLimit)
        assertEquals(12, day(reels = 12, minutes = 4.9).amount(Goal.Reels))
        assertEquals(4, day(reels = 12, minutes = 4.9).amount(Goal.Time))
    }

    @Test
    fun saysWhatIsLeft() {
        assertEquals(Headline(32, "reels left"), leftToday(day(reels = 18), byReels))
        assertEquals(Headline(1, "reel left"), leftToday(day(reels = 49), byReels))
        assertEquals(Headline(0, "reels left"), leftToday(day(reels = 70), byReels))
        assertEquals(Headline(1, "min left"), leftToday(day(minutes = 29.2), byTime))
        assertEquals(Headline(0, "min left"), leftToday(day(minutes = 30.0), byTime))
    }

    @Test
    fun saysWhatIsLeftOfTheDistanceWhenThatRunsOutFirst() {
        val withDistance = byReels.copy(meterLimit = 100)
        assertEquals(Headline(33, "ft left"), leftToday(day(reels = 5, meters = 90.0), withDistance))
        assertEquals(Headline(10, "m left"), leftToday(day(reels = 5, meters = 90.0), withDistance.copy(units = Units.Metric)))
        assertEquals(Headline(45, "reels left"), leftToday(day(reels = 5, meters = 9.0), withDistance))
    }

    @Test
    fun countsOnlyFreshDays() {
        assertEquals(2, freshDays(listOf(day(reels = 49), day(reels = 50), day(reels = 0)), byReels))
    }
}
