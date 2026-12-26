package com.thumbmiles.app.facts

import com.thumbmiles.app.data.Progress
import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.data.TodaySoFar
import kotlin.math.floor

private const val MILLIS_PER_MINUTE = 60_000.0

val ReelLimits = listOf(10, 20, 30, 50, 75, 100, 150, 200, 300, 500)
val MinuteLimits = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120, 180)
val MeterLimits = listOf(10, 25, 50, 100, 150, 200, 300, 500, 1000)

enum class ReminderKind { CheckIn, ReelLimit, TimeLimit, DistanceLimit }

/** Something that interrupts scrolling until it's answered. [amount] is in reels, minutes or metres. */
data class Reminder(val kind: ReminderKind, val amount: Int, val timesReached: Int)

/** The reminder this scroll has earned, if any. The most important wins when several are due at once. */
fun reminderFor(progress: Progress, settings: Settings): Reminder? {
    fun reached(kind: ReminderKind, step: Int, amount: (TodaySoFar) -> Double): Reminder? {
        if (step == 0) return null
        val times = floor(amount(progress.after) / step).toInt()
        return if (times > floor(amount(progress.before) / step).toInt()) Reminder(kind, times * step, times) else null
    }

    val limit = if (!settings.showReminders) {
        null
    } else {
        reached(ReminderKind.ReelLimit, settings.reelLimit) { it.reels.toDouble() }
            ?: reached(ReminderKind.TimeLimit, settings.minuteLimit) { it.reelMillis / MILLIS_PER_MINUTE }
            ?: reached(ReminderKind.DistanceLimit, settings.meterLimit) { it.meters }
    }
    return limit ?: if (settings.showCheckIns) {
        reached(ReminderKind.CheckIn, settings.checkInEvery) { it.reels.toDouble() }
    } else {
        null
    }
}

/** How much of a limit is used up. A [share] of 1 is all of it. */
data class LimitUse(val kind: ReminderKind, val share: Double)

/** The limit that is closest to running out, or furthest past it. */
fun nearestLimit(meters: Double, reels: Int, reelMillis: Long, settings: Settings): LimitUse {
    fun use(kind: ReminderKind, amount: Double, limit: Int) = LimitUse(kind, if (limit > 0) amount / limit else 0.0)
    return listOf(
        use(ReminderKind.ReelLimit, reels.toDouble(), settings.reelLimit),
        use(ReminderKind.TimeLimit, reelMillis / MILLIS_PER_MINUTE, settings.minuteLimit),
        use(ReminderKind.DistanceLimit, meters, settings.meterLimit),
    ).filter { limitFor(it.kind, settings) > 0 }.maxByOrNull { it.share } ?: LimitUse(ReminderKind.ReelLimit, 0.0)
}

fun limitFor(kind: ReminderKind, settings: Settings): Int = when (kind) {
    ReminderKind.CheckIn -> 0
    ReminderKind.ReelLimit -> settings.reelLimit
    ReminderKind.TimeLimit -> settings.minuteLimit
    ReminderKind.DistanceLimit -> settings.meterLimit
}

fun isLimitReached(meters: Double, reels: Int, reelMillis: Long, settings: Settings): Boolean =
    nearestLimit(meters, reels, reelMillis, settings).share >= 1

/** 45 becomes "45 min" and 90 becomes "1 h 30 min". */
fun formatMinutes(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}
