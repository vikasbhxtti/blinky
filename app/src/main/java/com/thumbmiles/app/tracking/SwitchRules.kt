package com.thumbmiles.app.tracking

enum class SwitchTo { On, Off, Nothing, UserTurnedOff }

/**
 * Decides when the accessibility service should be on: only while a feed app is open. That way it's already off when a
 * bank app opens, whichever bank it is and however it was opened.
 */
class SwitchRules {
    private var turnedOffAtMs = 0L
    private var wasSeenOn = false

    /** The service noticed another app before the usage log did, and has been switched off. */
    fun onLeftEarly(nowMs: Long) {
        turnedOffAtMs = nowMs
        wasSeenOn = false
    }

    fun decide(isFeedOpen: Boolean, openedAtMs: Long, isOn: Boolean, nowMs: Long): SwitchTo {
        if (isOn) {
            wasSeenOn = isFeedOpen
            return if (isFeedOpen) SwitchTo.Nothing else SwitchTo.Off
        }
        if (!isFeedOpen) {
            wasSeenOn = false
            return SwitchTo.Nothing
        }
        // It was on in this feed, and nothing here switched it off.
        if (wasSeenOn) {
            wasSeenOn = false
            return SwitchTo.UserTurnedOff
        }
        // The usage log can run late, so the feed it names may be the app that was just left.
        val isOldNews = openedAtMs <= turnedOffAtMs && nowMs - turnedOffAtMs < SETTLE_MS
        return if (isOldNews) SwitchTo.Nothing else SwitchTo.On
    }

    private companion object {
        const val SETTLE_MS = 5_000L
    }
}
