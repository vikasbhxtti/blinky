package com.thumbmiles.app.facts

import com.thumbmiles.app.data.DayTotal
import com.thumbmiles.app.data.Settings
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HabitsTest {
    private val today = LocalDate.of(2026, 12, 26)
    private val settings = Settings(
        units = Units.Imperial, includeSideways = false, hasSeenIntro = true, meterLimit = 100, reelLimit = 50,
        showCounter = true, showReminders = true, showCheckIns = true,
    )

    private fun day(ago: Long, reels: Int, meters: Double = 1.0) = DayTotal(today.minusDays(ago), meters, reels)

    @Test
    fun ripensByWhicheverLimitIsNearer() {
        assertEquals(0.42f, ripeness(day(0, 21), settings), 0.001f)
        assertEquals(0.9f, ripeness(day(0, 21, 90.0), settings), 0.001f)
    }

    @Test
    fun freshRunStopsAtMushAndAtGaps() {
        assertEquals(3, freshRun(listOf(day(3, 50), day(2, 10), day(1, 49), day(0, 5)), today, settings))
        assertEquals(1, freshRun(listOf(day(2, 10), day(0, 5)), today, settings))
        assertEquals(0, freshRun(listOf(day(1, 10), day(0, 50)), today, settings))
        assertEquals(1, freshRun(listOf(day(1, 10)), today, settings))
        assertEquals(0, freshRun(emptyList(), today, settings))
    }

    @Test
    fun bestRunSurvivesLaterMush() {
        val days = listOf(day(9, 1), day(8, 1), day(7, 1), day(6, 50), day(5, 1), day(3, 1), day(2, 1))
        assertEquals(3, bestRun(days, settings))
        assertEquals(2, bestRun(days.drop(3), settings)) // The gap on day 4 starts a new run.
        assertEquals(0, bestRun(emptyList(), settings))
    }

    @Test
    fun weeksStartOnTheLocalFirstDay() {
        assertEquals(LocalDate.of(2026, 12, 20), weekStart(today, DayOfWeek.SUNDAY))
        assertEquals(LocalDate.of(2026, 12, 21), weekStart(today, DayOfWeek.MONDAY))
        assertEquals(today, weekStart(today, DayOfWeek.SATURDAY))
    }

    @Test
    fun comparesOnlyWithSomething() {
        assertEquals(-25, percentChange(30.0, 40.0))
        assertNull(percentChange(30.0, 0.0))
    }

    @Test
    fun tradesGrowWithTheTime() {
        assertEquals(emptyList<Trade>(), tradesFor(59_000, Units.Metric))
        assertEquals(listOf("A 480 m walk", "4 pages of a book", "2 songs"), tradesFor(6 * 60_000L, Units.Metric).map { it.what })
        assertEquals("An 80 m walk", tradesFor(60_000L, Units.Metric).first().what)
        assertEquals("An 11.2 km walk", tradesFor(140 * 60_000L, Units.Metric).first().what)
        assertEquals(TradeKind.Nap, tradesFor(25 * 60_000L, Units.Metric).last().kind)
        assertEquals(TradeKind.Film, tradesFor(120 * 60_000L, Units.Metric).last().kind)
    }
}
