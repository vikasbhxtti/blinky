package com.thumbmiles.app.facts

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FactsTest {
    private fun metric(meters: Double) = formatDistance(meters, Units.Metric, Locale.US).toString()
    private fun imperial(meters: Double) = formatDistance(meters, Units.Imperial, Locale.US).toString()

    @Test
    fun formatsMetric() {
        assertEquals("0.0 m", metric(0.0))
        assertEquals("12.3 m", metric(12.34))
        assertEquals("850 m", metric(850.0))
        assertEquals("1.50 km", metric(1500.0))
    }

    @Test
    fun formatsImperial() {
        assertEquals("10.0 ft", imperial(3.048))
        assertEquals("1.00 mi", imperial(1609.344))
    }

    @Test
    fun formatsDuration() {
        assertEquals("0 min", formatDuration(59_000))
        assertEquals("2 h 5 min", formatDuration(125 * 60_000L))
    }

    @Test
    fun bananasComeFirst() {
        assertEquals("1,000 bananas laid end to end", comparisonsFor(180.0, Locale.US).first())
    }

    @Test
    fun shortDistancesBecomeAPercentage() {
        assertTrue("50% of the height of the Eiffel Tower" in comparisonsFor(165.0, Locale.US))
    }

    @Test
    fun nothingToCompareAtZero() {
        assertTrue(comparisonsFor(0.0, Locale.US).isEmpty())
    }

    @Test
    fun sharesDistanceBananasAndReels() {
        assertEquals(
            "My thumb scrolled 180 m today. That's 1,000 bananas laid end to end. I also swiped past 42 reels.",
            shareText(180.0, 42, Units.Metric, Locale.US),
        )
    }
}
