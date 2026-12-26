package com.thumbmiles.app.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

private const val SCREEN = 2400

class ReelDetectorTest {
    private val detector = ReelDetector(
        mapOf("video" to ReelAppKind.VideoOnly, "mixed" to ReelAppKind.Mixed),
    )
    private var clock = 0L

    private fun scroll(app: String, dy: Int, items: IntRange?, afterMs: Long = 100): Int {
        clock += afterMs
        val sample = ScrollSample(app, "Pager", 0, 0, 0, dy, items?.first ?: -1, items?.last ?: -1, clock)
        return detector.onScroll(sample, dy, SCREEN)
    }

    /** A list-style pager: both items are visible during the slide, one when it lands. */
    private fun swipe(app: String, from: Int, to: Int): Int {
        val direction = to - from
        val between = minOf(from, to)..maxOf(from, to)
        return scroll(app, direction * 1000, between, afterMs = 2000) +
            scroll(app, direction * 1000, between) +
            scroll(app, direction * 400, to..to)
    }

    @Test
    fun countsEachFullScreenSwipe() {
        scroll("mixed", 0, 0..0)
        assertEquals(5, (0 until 5).sumOf { swipe("mixed", it, it + 1) })
    }

    @Test
    fun countsTheFirstReelAfterOpeningTheApp() {
        assertEquals(1, swipe("mixed", 0, 1))
    }

    @Test
    fun countsFromTheStartAfterReopeningTheApp() {
        scroll("mixed", 0, 0..0)
        for (lastItemBefore in listOf(1, 10)) {
            (0 until lastItemBefore).forEach { swipe("mixed", it, it + 1) }
            // Reopened: the items start again from zero.
            assertEquals(3, (0 until 3).sumOf { swipe("mixed", it, it + 1) })
        }
    }

    @Test
    fun countsFastSwipesAfterReopeningTheApp() {
        scroll("mixed", 0, 10..10)
        val reels = (1..10).sumOf {
            scroll("mixed", 900, it - 1..it) + scroll("mixed", 1300, it - 1..it) + scroll("mixed", 200, it..it)
        }
        assertEquals(10, reels)
    }

    @Test
    fun countsFastSwipesThatNeverComeToRest() {
        scroll("mixed", 0, 0..0)
        repeat(4) { scroll("mixed", SCREEN, it..it + 1) }
        assertEquals(5, scroll("mixed", SCREEN, 5..5))
    }

    @Test
    fun countsAReelHeldPartWay() {
        scroll("mixed", 0, 0..0)
        val list = scroll("mixed", 1200, 0..1, afterMs = 1000) + scroll("mixed", 1200, 1..1, afterMs = 1500)
        assertEquals(1, list)

        scroll("mixed", 0, 1..1, afterMs = 5000)
        val pager = scroll("mixed", 1200, 1..1, afterMs = 1000) + scroll("mixed", 1200, 2..2, afterMs = 1500)
        assertEquals(1, pager)
    }

    @Test
    fun countsReelsOpenedFromAFeed() {
        repeat(20) { scroll("mixed", 700, it..it + 2) }
        scroll("mixed", 0, 0..0)
        assertEquals(3, (0 until 3).sumOf { swipe("mixed", it, it + 1) })
    }

    @Test
    fun countsTheFirstReelWhenPagerAnnouncesItEarly() {
        assertEquals(1, scroll("mixed", 700, 1..1) + scroll("mixed", 1000, 1..1) + scroll("mixed", 700, 1..1))
    }

    @Test
    fun ignoresReelsAlreadySeen() {
        scroll("mixed", 0, 3..3)
        assertEquals(2, swipe("mixed", 3, 4) + swipe("mixed", 4, 5))
        // Back past the start and forward again: nothing new until item 6.
        val back = (5 downTo 2).sumOf { swipe("mixed", it, it - 1) }
        val forward = (1 until 5).sumOf { swipe("mixed", it, it + 1) }
        assertEquals(0, back + forward)
        assertEquals(1, swipe("mixed", 5, 6))
    }

    @Test
    fun ignoresGoingBackInPagersThatNameOneItem() {
        scroll("mixed", 0, 5..5)
        val back = scroll("mixed", -1200, 5..5, afterMs = 1000) + scroll("mixed", -1200, 4..4)
        val forward = scroll("mixed", 1200, 4..4, afterMs = 1000) + scroll("mixed", 1200, 5..5)
        assertEquals(0, back + forward)
    }

    @Test
    fun countsAgainAfterReopeningPartWayBack() {
        scroll("mixed", 0, 0..0)
        repeat(6) { swipe("mixed", it, it + 1) }
        (6 downTo 4).forEach { swipe("mixed", it, it - 1) }
        assertEquals(3, (0 until 3).sumOf { swipe("mixed", it, it + 1) })
    }

    @Test
    fun countsAgainAfterALongBreak() {
        scroll("mixed", 0, 5..5)
        swipe("mixed", 5, 4)
        scroll("mixed", 0, 4..4, afterMs = 6 * 60_000)
        assertEquals(1, swipe("mixed", 4, 5))
    }

    @Test
    fun videoAppsIgnoreSwipingBack() {
        fun oneSwipe(dy: Int) = scroll("video", dy, null, afterMs = 1000) + scroll("video", dy, null)
        assertEquals(2, oneSwipe(1200) + oneSwipe(1200))
        assertEquals(0, oneSwipe(-1200) + oneSwipe(1200))
        assertEquals(1, oneSwipe(1200))
    }

    @Test
    fun countsOnceWhenPagerAnnouncesItemEarly() {
        scroll("mixed", 0, 0..0)
        var reels = 0
        for (item in 1..4) {
            reels += scroll("mixed", 600, item - 1..item - 1, afterMs = 1000)
            reels += scroll("mixed", 600, item..item)
            reels += scroll("mixed", 600, item..item)
            reels += scroll("mixed", 600, item..item)
        }
        assertEquals(4, reels)
    }

    @Test
    fun countsRapidSwipesWithoutAPause() {
        scroll("mixed", 0, 0..0)
        val reels = (1..6).sumOf {
            scroll("mixed", 1200, it - 1..it) + scroll("mixed", 1200, it..it)
        }
        assertEquals(6, reels)
    }

    @Test
    fun ignoresSwipeThatSnapsBack() {
        scroll("mixed", 0, 0..0)
        assertEquals(0, scroll("mixed", 900, 0..1, afterMs = 1000) + scroll("mixed", -900, 0..0))
    }

    @Test
    fun ignoresOrdinaryFeeds() {
        assertEquals(0, (0 until 30).sumOf { scroll("mixed", 700, it..it + 2) })
    }

    @Test
    fun ignoresShortItemsShownOneAtATime() {
        scroll("mixed", 0, 0..0)
        assertEquals(0, (1..10).sumOf { scroll("mixed", 500, it..it, afterMs = 1000) })
    }

    @Test
    fun ignoresOtherApps() {
        scroll("browser", 0, 0..0)
        assertEquals(0, swipe("browser", 0, 1))
    }

    @Test
    fun videoAppsCountByDistanceWhenItemsAreNotReported() {
        val oneSwipe = { scroll("video", 1200, null, afterMs = 1000) + scroll("video", 1200, null) }
        assertEquals(3, oneSwipe() + oneSwipe() + oneSwipe())
    }

    @Test
    fun mixedAppsNeedItemNumbers() {
        assertEquals(0, scroll("mixed", 1200, null) + scroll("mixed", 1200, null))
    }
}
