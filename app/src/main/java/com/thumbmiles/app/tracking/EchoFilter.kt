package com.thumbmiles.app.tracking

import kotlin.math.abs

/**
 * Spots the same movement being reported more than once.
 *
 * Some apps put a scrolling list inside other scrolling views, and every one of them reports the
 * movement. YouTube sends each scroll three times. While one view is moving, the rest are ignored.
 */
class EchoFilter {
    private class Leader(var className: String, var lastMs: Long, var namesItems: Boolean) {
        var lastTravel = Travel.None
    }

    private val leaders = object : LinkedHashMap<String, Leader>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Leader>) = size > 16
    }

    fun isEcho(sample: ScrollSample, travel: Travel): Boolean {
        val namesItems = sample.fromIndex >= 0
        val leader = leaders[sample.packageName]
        val isFree = leader == null || sample.timeMs - leader.lastMs > LEAD_MS

        val isEcho = when {
            isFree -> false
            // Two views of the same class can't be told apart, except by moving identically at once.
            leader.className == sample.className ->
                travel != Travel.None && travel == leader.lastTravel &&
                    abs(sample.timeMs - leader.lastMs) <= SAME_MOMENT_MS
            // A view that names its items is better for counting reels, so let it take over. This
            // movement was already reported by the old leader.
            namesItems && !leader.namesItems -> {
                lead(sample, travel, namesItems = true)
                true
            }
            else -> true
        }
        if (!isEcho) lead(sample, travel, namesItems || (!isFree && leader.namesItems))
        return isEcho
    }

    private fun lead(sample: ScrollSample, travel: Travel, namesItems: Boolean) {
        leaders[sample.packageName] = Leader(sample.className, sample.timeMs, namesItems).apply {
            lastTravel = travel
        }
    }

    private companion object {
        const val LEAD_MS = 500L
        const val SAME_MOMENT_MS = 3L
    }
}
