package com.thumbmiles.app.tracking

/** Counts reels in a row with less than a minute between them. */
class StreakCounter {
    var streak = 0
        private set

    private var lastReelMs = 0L

    /**
     * Returns how long the reel before this one was on screen. A long reel and a short distraction look the
     * same from here, so anything over a minute counts as one minute, and a real absence as nothing.
     */
    fun onReels(nowMs: Long, reels: Int): Long {
        if (reels <= 0) return 0
        val watchedMs = nowMs - lastReelMs
        val isFirst = lastReelMs == 0L
        val isBreak = isFirst || watchedMs > BREAK_MS
        streak = (if (isBreak) 0 else streak) + reels
        lastReelMs = nowMs
        return if (isFirst || watchedMs > AWAY_MS) 0 else watchedMs.coerceAtMost(BREAK_MS)
    }

    private companion object {
        const val BREAK_MS = 60_000L
        const val AWAY_MS = 180_000L
    }
}
