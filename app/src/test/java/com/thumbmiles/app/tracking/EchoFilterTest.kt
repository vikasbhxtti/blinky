package com.thumbmiles.app.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

private const val SCREEN = 2244

class EchoFilterTest {
    private val filter = EchoFilter()

    private fun distance(events: List<Triple<Long, String, Int>>, items: IntRange? = null) = events.sumOf { (time, view, dy) ->
        val sample = ScrollSample("app", view, 0, 0, 0, dy, items?.first ?: -1, items?.last ?: -1, time)
        if (filter.isEcho(sample, Travel(0, dy))) 0 else dy
    }

    /** Recorded from YouTube 20.10 on Android 16. The three views don't always agree on timing. */
    @Test
    fun countsYouTubeScrollsOnce() {
        val recorded = listOf(
            Triple(541925L, "RecyclerView", 660),
            Triple(541925L, "ViewGroup", 660),
            Triple(541926L, "FrameLayout", 660),
            Triple(542049L, "RecyclerView", -57),
            Triple(542049L, "ViewGroup", -57),
            Triple(542049L, "FrameLayout", -57),
            Triple(542166L, "RecyclerView", -519),
            Triple(542196L, "ViewGroup", -560),
            Triple(542196L, "FrameLayout", -560),
            Triple(542310L, "RecyclerView", -81),
            Triple(542310L, "ViewGroup", -40),
            Triple(542310L, "FrameLayout", -40),
            Triple(542427L, "RecyclerView", -3),
            Triple(542427L, "ViewGroup", -3),
            Triple(542427L, "FrameLayout", -3),
        )
        assertEquals(0, distance(recorded))
        assertEquals(660, distance(recorded.take(3).map { it.copy(first = it.first + 5000) }))
    }

    @Test
    fun countsEverythingFromASingleView() {
        assertEquals(1500, distance((1..15L).map { Triple(it * 100, "List", 100) }))
    }

    @Test
    fun ignoresIdenticalViewsMovingTogether() {
        assertEquals(700, distance(listOf(Triple(100L, "List", 700), Triple(100L, "List", 700))))
    }

    @Test
    fun switchesViewAfterAPause() {
        assertEquals(500, distance(listOf(Triple(0L, "Feed", 300), Triple(900L, "Comments", 200))))
    }
}

/** Reels in apps that never say which item is showing. */
class UnnumberedReelsTest {
    private val detector = ReelDetector(mapOf("mixed" to ReelAppKind.Mixed))
    private var clock = 0L

    private fun swipe(vararg steps: Int, pauseMs: Long = 2000): Int {
        clock += pauseMs
        return steps.sumOf { dy ->
            clock += 110
            detector.onScroll(ScrollSample("mixed", "List", 0, 0, 0, dy, -1, -1, clock), dy, SCREEN)
        }
    }

    @Test
    fun recognisesAPagerByItsRepeatedLandings() {
        // Same 2100 px every time, however the swipe is shaped.
        var reels = swipe(900, 800, 400) + swipe(700, 1200, 190, 10) + swipe(1500, 500, 100)
        assertEquals(3, reels)
        repeat(5) { reels += swipe(1000, 900, 200) }
        assertEquals(8, reels)
    }

    @Test
    fun countsFastSwipesButNotSwipingBack() {
        repeat(3) { swipe(1000, 900, 200) }
        assertEquals(0, swipe(-1100, -900, -100))
        // Three pages in one go, the first of which was already seen.
        assertEquals(2, swipe(1400, 1500, 1600, 1500, 300))
    }

    @Test
    fun recognisesAPagerWhileSwipingBack() {
        assertEquals(0, swipe(1000, 900, 200) + swipe(-1000, -900, -200))
        // The first swipe turns out to have been a new reel. Going back and repeating it were not.
        assertEquals(1, swipe(1000, 900, 200))
        assertEquals(1, swipe(1000, 900, 200))
    }

    @Test
    fun ignoresASwipeThatSnapsBack() {
        repeat(3) { swipe(1000, 900, 200) }
        assertEquals(0, swipe(660, -57, -519, -81, -3))
        assertEquals(1, swipe(1000, 900, 200))
    }

    @Test
    fun countsAReelHeldPartWay() {
        repeat(3) { swipe(1000, 900, 200) }
        assertEquals(1, swipe(1000) + swipe(900, 200, pauseMs = 700))
        assertEquals(1, swipe(1000, 900, 200))
    }

    @Test
    fun ignoresOrdinaryFeeds() {
        val landings = listOf(1840, 2210, 1395, 1720, 2050, 1610, 1985, 2320, 1530, 1902)
        assertEquals(0, landings.sumOf { swipe(it / 2, it / 4, it - it / 2 - it / 4) })
    }

    @Test
    fun stopsCountingWhenAPagerGivesWayToAFeed() {
        repeat(3) { swipe(1000, 900, 200) }
        val falseReels = listOf(1840, 1395, 1720, 2350, 1610).sumOf { swipe(it / 2, it - it / 2) }
        assert(falseReels <= 1) { "counted $falseReels" }
    }
}
