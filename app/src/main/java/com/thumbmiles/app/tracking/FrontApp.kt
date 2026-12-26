package com.thumbmiles.app.tracking

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/** Works out which app is on screen from Android's usage log. */
class FrontApp(context: Context) {
    private val usage = context.getSystemService(UsageStatsManager::class.java)
    private var readUpTo = System.currentTimeMillis() - LOOK_BACK_MS
    private var current: String? = null

    /** When [find]'s app came to the front, by the wall clock. */
    var openedAtMs = 0L
        private set

    /** True between one screen closing and the next opening, when [find]'s app may already be on its way out. */
    var isLeaving = false
        private set

    /** The app that opened last, or null if nothing has since tracking started. */
    fun find(): String? {
        val events = usage.queryEvents(readUpTo, System.currentTimeMillis()) ?: return current
        val event = UsageEvents.Event()
        while (events.getNextEvent(event)) {
            if (event.eventType == UsageEvents.Event.ACTIVITY_PAUSED && event.packageName == current) isLeaving = true
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                isLeaving = false
                current = event.packageName
                openedAtMs = event.timeStamp
                readUpTo = event.timeStamp // Read again next time, because events can be logged late.
            }
        }
        return current
    }

    private companion object {
        const val LOOK_BACK_MS = 10 * 60_000L
    }
}
