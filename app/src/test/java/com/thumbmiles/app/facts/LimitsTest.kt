package com.thumbmiles.app.facts

import com.thumbmiles.app.data.Progress
import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.data.TodaySoFar
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LimitsTest {
    private val day = LocalDate.of(2026, 12, 22)
    private val settings = Settings(
        units = Units.Metric,
        includeSideways = false,
        hasSeenIntro = true,
        meterLimit = 100,
        reelLimit = 50,
        showCounter = true,
        showReminders = true,
        showCheckIns = true,
    )

    private fun reminder(meters: Pair<Double, Double>, reels: Pair<Int, Int> = 0 to 0, settings: Settings = this.settings) = reminderFor(
        Progress(TodaySoFar(day, meters.first, reels.first), TodaySoFar(day, meters.second, reels.second)),
        settings,
    )

    @Test
    fun remindsAtEveryFullLimit() {
        assertNull(reminder(98.0 to 99.9))
        assertEquals(Reminder(ReminderKind.DistanceLimit, 100, 1), reminder(99.9 to 100.1))
        assertNull(reminder(100.1 to 100.4))
        assertEquals(Reminder(ReminderKind.DistanceLimit, 200, 2), reminder(199.9 to 200.0))
    }

    @Test
    fun remindsAboutReels() {
        assertEquals(Reminder(ReminderKind.ReelLimit, 50, 1), reminder(1.0 to 1.1, 49 to 50))
        assertNull(reminder(1.1 to 1.2, 50 to 51))
    }

    @Test
    fun showsOneReminderWhenBothLimitsAreReached() {
        assertEquals(ReminderKind.ReelLimit, reminder(99.9 to 100.1, 49 to 50)?.kind)
    }

    @Test
    fun checksInEveryTwentyReels() {
        val due = (1..120).filter { reminder(1.0 to 1.0, it - 1 to it)?.kind == ReminderKind.CheckIn }
        assertEquals(listOf(20, 40, 60, 80, 120), due) // 100 is twice the limit, which matters more.
        val limits = (1..120).filter { reminder(1.0 to 1.0, it - 1 to it)?.kind == ReminderKind.ReelLimit }
        assertEquals(listOf(50, 100), limits)
        assertEquals(20, reminder(1.0 to 1.0, 19 to 21)?.amount)
    }

    @Test
    fun eachKindCanBeTurnedOff() {
        assertNull(reminder(1.0 to 1.0, 19 to 20, settings.copy(showCheckIns = false)))
        assertNull(reminder(99.0 to 101.0, 49 to 50, settings.copy(showReminders = false)))
        assertEquals(ReminderKind.CheckIn, reminder(1.0 to 1.0, 19 to 20, settings.copy(showReminders = false))?.kind)
    }

    @Test
    fun neverRepeatsANudgeOrQuoteStraightAway() {
        for (times in 1..30) {
            fun at(n: Int) = Reminder(ReminderKind.CheckIn, n * 20, n)
            assertTrue(nudgeFor(at(times), day) != nudgeFor(at(times + 1), day))
            assertTrue(quoteFor(at(times), day) != quoteFor(at(times + 1), day))
        }
    }

    @Test
    fun eitherLimitCounts() {
        assertFalse(isLimitReached(99.0, 49, 3_600_000, settings))
        assertTrue(isLimitReached(100.0, 0, 0, settings))
        assertTrue(isLimitReached(0.0, 50, 0, settings))
    }

    private fun afterReel(minutesBefore: Double, minutesAfter: Double, settings: Settings) = reminderFor(
        Progress(
            TodaySoFar(day, 0.0, 7, (minutesBefore * 60_000).toLong()),
            TodaySoFar(day, 0.0, 8, (minutesAfter * 60_000).toLong()),
        ),
        settings,
    )

    @Test
    fun remindsWhenTheTimeOnReelsIsUsedUp() {
        val timed = settings.copy(minuteLimit = 30, reelLimit = 0, meterLimit = 0)
        assertNull(afterReel(29.0, 29.9, timed))
        assertEquals(Reminder(ReminderKind.TimeLimit, 30, 1), afterReel(29.9, 30.0, timed))
        assertNull(afterReel(30.0, 31.0, timed))
        assertEquals(Reminder(ReminderKind.TimeLimit, 60, 2), afterReel(59.5, 60.2, timed))
        assertFalse(isLimitReached(9_999.0, 9_999, 29 * 60_000, timed))
        assertTrue(isLimitReached(0.0, 0, 30 * 60_000, timed))
    }

    @Test
    fun aLimitThatIsOffNeverRunsOut() {
        val onlyReels = settings.copy(meterLimit = 0)
        assertNull(reminder(1.0 to 5_000.0, settings = onlyReels))
        assertEquals(LimitUse(ReminderKind.ReelLimit, 0.0), nearestLimit(5_000.0, 0, 9_000_000, onlyReels))
        assertEquals(LimitUse(ReminderKind.DistanceLimit, 0.5), nearestLimit(50.0, 10, 0, settings))
    }

    @Test
    fun saysMinutesPlainly() {
        assertEquals(listOf("45 min", "1 h", "1 h 30 min"), listOf(45, 60, 90).map(::formatMinutes))
    }
}
