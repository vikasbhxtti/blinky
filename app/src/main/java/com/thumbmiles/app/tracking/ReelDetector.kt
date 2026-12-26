package com.thumbmiles.app.tracking

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

enum class ReelAppKind {
    /** Almost everything in the app is a full-screen vertical video. */
    VideoOnly,

    /** Reels sit alongside ordinary feeds, so stricter evidence is needed. */
    Mixed,
}

val knownReelApps: Map<String, ReelAppKind> = mapOf(
    "com.zhiliaoapp.musically" to ReelAppKind.VideoOnly, // TikTok
    "com.ss.android.ugc.trill" to ReelAppKind.VideoOnly, // TikTok, parts of Asia
    "com.ss.android.ugc.aweme" to ReelAppKind.VideoOnly, // Douyin
    "com.instagram.android" to ReelAppKind.Mixed,
    "com.google.android.youtube" to ReelAppKind.Mixed,
    "com.facebook.katana" to ReelAppKind.Mixed,
    "com.snapchat.android" to ReelAppKind.Mixed,
)

/**
 * Counts reels by recognising how a full-screen pager moves: the item number changes and the
 * content travels about one screen for each item. Ordinary feeds rarely do both at once.
 *
 * Pagers report in one of three ways. Some name a single current item, and may switch to the next one
 * before it has finished sliding in. Others are lists that name both visible items during the slide
 * and a single item once it lands. And some, like YouTube, never name items at all. Those are
 * recognised by landing exactly the same distance away every time, which feeds don't.
 *
 * Only reels further along than any seen so far are counted, so going back to an earlier one, and then
 * forward again to where you were, adds nothing.
 *
 * This is a heuristic. It never sees what is on screen, so it cannot know for certain.
 */
class ReelDetector(private val apps: Map<String, ReelAppKind>) {
    private data class Source(val packageName: String, val className: String)

    private class Swipe(var lastEventMs: Long) {
        /** The item the current swipe started from, or null if that isn't known. */
        var anchorIndex: Int? = null
        var lastIndex: Int? = null
        var wasBetweenItems = false
        var travel = 0
        var pagesCounted = 0

        /** How far each swipe travels, once two in a row have matched. */
        var pageSize: Int? = null
        var previousLanding = 0
        var isHeldPartWay = false

        /** How many reels along we are, and the furthest we have been. Going back lowers only the first. */
        private var position = 0
        private var furthest = 0

        /** Moves along by [reels], negative for going back, and returns how many of them are new. */
        fun moveBy(reels: Int): Int {
            position += reels
            val fresh = (position - furthest).coerceAtLeast(0)
            furthest += fresh
            return fresh
        }

        /** The reels have been replaced by others, so nothing behind or ahead has been seen. */
        fun forgetSeen() {
            furthest = position
        }
    }

    private val swipes = object : LinkedHashMap<Source, Swipe>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Source, Swipe>) = size > 16
    }

    /** Returns how many new reels this event completed. */
    fun onScroll(sample: ScrollSample, dy: Int, viewportHeight: Int): Int {
        val kind = apps[sample.packageName] ?: return 0
        if (viewportHeight <= 0) return 0

        val swipe = swipes.getOrPut(Source(sample.packageName, sample.className)) { Swipe(sample.timeMs) }
        if (sample.timeMs - swipe.lastEventMs > FORGET_MS) swipe.forgetSeen()
        val isUnnumbered = sample.fromIndex < 0
        val matchedReels = if (isUnnumbered && kind == ReelAppKind.Mixed) {
            compareLandings(swipe, sample.timeMs, viewportHeight)
        } else {
            startNewSwipeAfterPause(swipe, sample.timeMs, viewportHeight)
            0
        }
        swipe.travel += dy

        val reels = when {
            isUnnumbered && kind == ReelAppKind.VideoOnly -> countByTravel(swipe, viewportHeight)
            isUnnumbered -> countByPageSize(swipe)
            sample.fromIndex == sample.toIndex -> countByIndex(swipe, sample.fromIndex, viewportHeight)
            else -> 0
        }
        swipe.wasBetweenItems = !isUnnumbered && sample.toIndex > sample.fromIndex
        return matchedReels + reels
    }

    /**
     * When a new swipe starts, looks at where the last one landed. Returns reels that only now turn
     * out to have been reels, because their landings match.
     */
    private fun compareLandings(swipe: Swipe, nowMs: Long, viewportHeight: Int): Int {
        val pause = nowMs - swipe.lastEventMs
        swipe.lastEventMs = nowMs
        if (pause <= LANDED_MS) return 0

        val landing = abs(swipe.travel)
        val slack = maxOf(MIN_SLACK_PX, viewportHeight / 200)
        var matched = 0
        val page = swipe.pageSize
        if (page != null) {
            val overshoot = landing % page
            val hasLanded = overshoot <= slack || page - overshoot <= slack
            if (!hasLanded && !swipe.isHeldPartWay && pause < LONGEST_HOLD_MS) {
                // Probably a finger resting mid-swipe. Give it one chance to finish.
                swipe.isHeldPartWay = true
                return 0
            }
            if (!hasLanded) {
                swipe.pageSize = null
                swipe.forgetSeen()
            }
        } else if (landing > slack) {
            val isOneScreen = landing.toDouble() / viewportHeight in MIN_SCREENS_PER_REEL..MAX_SCREENS_PER_REEL
            if (isOneScreen && abs(landing - abs(swipe.previousLanding)) <= slack) {
                swipe.pageSize = landing
                matched = swipe.moveBy(swipe.previousLanding.sign) + swipe.moveBy(swipe.travel.sign)
            }
            swipe.previousLanding = swipe.travel
        }
        swipe.isHeldPartWay = false
        swipe.travel = 0
        swipe.pagesCounted = 0
        return matched
    }

    private fun countByPageSize(swipe: Swipe): Int {
        val page = swipe.pageSize ?: return 0
        return moveToPage(swipe, (abs(swipe.travel) + page / 10) / page)
    }

    /** [pages] is how many pages this swipe has covered so far, in whichever direction it went. */
    private fun moveToPage(swipe: Swipe, pages: Int): Int {
        val signed = pages * swipe.travel.sign
        val moved = signed - swipe.pagesCounted
        swipe.pagesCounted = signed
        return swipe.moveBy(moved)
    }

    private fun startNewSwipeAfterPause(swipe: Swipe, nowMs: Long, viewportHeight: Int) {
        val pause = nowMs - swipe.lastEventMs
        swipe.lastEventMs = nowMs

        // A finger can hold a reel half way for a moment. That is still the same swipe.
        val isPartWay = swipe.lastIndex != null && swipe.lastIndex == swipe.anchorIndex &&
            abs(swipe.travel) > viewportHeight * PART_WAY_SCREENS
        val isHeld = swipe.wasBetweenItems || isPartWay
        if (pause > (if (isHeld) LONGEST_HOLD_MS else SETTLE_MS)) {
            swipe.anchorIndex = swipe.lastIndex
            swipe.travel = 0
            swipe.pagesCounted = 0
        }
    }

    private fun countByIndex(swipe: Swipe, index: Int, viewportHeight: Int): Int {
        swipe.lastIndex = index
        val screens = swipe.travel.toDouble() / viewportHeight

        swipe.anchorIndex?.let { anchor ->
            val moved = index - anchor
            // A list that lands on its old number after a full screen has been reopened or refreshed.
            if (moved == 0 && !(swipe.wasBetweenItems && abs(screens) >= MIN_SCREENS_PER_REEL)) return 0
            if (moved != 0) {
                val screensPerItem = screens / moved
                if (screensPerItem in MIN_SCREENS_PER_REEL..MAX_SCREENS_PER_REEL) {
                    return land(swipe, index, moved, viewportHeight)
                }
                val isStillSliding = abs(moved) == 1 && screensPerItem in 0.0..MIN_SCREENS_PER_REEL
                if (isStillSliding) return 0
            }
            swipe.anchorIndex = null
            swipe.forgetSeen()
        }

        // The starting item is unknown, because the app was just opened or its list changed. One
        // screen of travel ending on a single item is one reel.
        return when {
            swipe.travel == 0 -> land(swipe, index, moved = 0, viewportHeight)
            abs(screens) > MAX_SCREENS_PER_REEL -> land(swipe, index, moved = 0, viewportHeight)
            abs(screens) >= MIN_SCREENS_PER_REEL ->
                land(swipe, index, moved = swipe.travel.sign, viewportHeight)
            else -> 0
        }
    }

    /** Makes [index] the new starting point and returns how many new reels were passed to reach it. */
    private fun land(swipe: Swipe, index: Int, moved: Int, viewportHeight: Int): Int {
        swipe.anchorIndex = index
        // Keep any unfinished part of the slide so it isn't mistaken for the start of the next reel.
        swipe.travel = if (moved == 0) 0 else swipe.travel - moved * viewportHeight
        return swipe.moveBy(moved)
    }

    private fun countByTravel(swipe: Swipe, viewportHeight: Int): Int {
        val screens = abs(swipe.travel).toDouble() / viewportHeight
        val pages = (screens - MIN_SCREENS_PER_REEL + 0.5).roundToInt()
        return moveToPage(swipe, pages.coerceAtLeast(0))
    }

    private companion object {
        const val SETTLE_MS = 400L
        const val LANDED_MS = 250L
        const val LONGEST_HOLD_MS = 3_000L

        /** After this long without scrolling, the app has probably loaded different reels. */
        const val FORGET_MS = 5 * 60_000L
        const val PART_WAY_SCREENS = 0.2
        const val MIN_SLACK_PX = 4
        const val MIN_SCREENS_PER_REEL = 0.6
        const val MAX_SCREENS_PER_REEL = 1.1
    }
}
