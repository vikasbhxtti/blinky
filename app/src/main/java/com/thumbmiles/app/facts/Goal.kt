package com.thumbmiles.app.facts

import com.thumbmiles.app.data.DayTotal
import com.thumbmiles.app.data.Settings
import kotlin.math.ceil
import kotlin.math.roundToInt

/** What a day is counted in, picked in Settings: reels, or minutes spent on them. */
enum class Goal { Reels, Time }

val Settings.goal: Goal get() = if (reelLimit > 0 || minuteLimit == 0) Goal.Reels else Goal.Time
val Settings.goalLimit: Int get() = if (goal == Goal.Reels) reelLimit else minuteLimit

fun DayTotal.amount(goal: Goal): Int = if (goal == Goal.Reels) reels else (reelMillis / 60_000).toInt()

/** A big number and the words that follow it. */
data class Headline(val number: Int, val unit: String)

fun Goal.headline(number: Int, suffix: String = ""): Headline = Headline(
    number,
    when {
        this == Goal.Time -> "min"
        number == 1 -> "reel"
        else -> "reels"
    } + suffix,
)

fun Goal.text(amount: Int): String = if (this == Goal.Reels) reelText(amount) else formatMinutes(amount)

fun reelText(reels: Int): String = if (reels == 1) "1 reel" else "${formatNumber(reels.toDouble(), 0)} reels"

/** How much of today's limit is left, going by whichever limit is closest to running out. */
fun leftToday(today: DayTotal, settings: Settings): Headline =
    when (nearestLimit(today.meters, today.reels, today.reelMillis, settings).kind) {
        ReminderKind.TimeLimit ->
            Goal.Time.headline(ceil(settings.minuteLimit - today.reelMillis / 60_000.0).toInt().coerceAtLeast(0), " left")
        ReminderKind.DistanceLimit -> {
            val left = (settings.meterLimit - today.meters).coerceAtLeast(0.0)
            if (settings.units == Units.Metric) {
                Headline(left.roundToInt(), "m left")
            } else {
                Headline((left / METERS_PER_FOOT).roundToInt(), "ft left")
            }
        }
        else -> Goal.Reels.headline((settings.reelLimit - today.reels).coerceAtLeast(0), " left")
    }

/** Finished days that stayed under the limits. Today isn't over, so it doesn't count yet. */
fun freshDays(finished: List<DayTotal>, settings: Settings): Int = finished.count { ripeness(it, settings) < 1 }

/** What the banana says about how today is going. */
fun bananaLine(ripeness: Float, left: Headline): String = when {
    ripeness >= 1f -> "That's today's lot. I'm off to bed."
    ripeness >= 0.75f -> "Only ${formatNumber(left.number.toDouble(), 0)} ${left.unit}. Make them good ones."
    ripeness >= 0.35f -> "Going nicely. Fancy a stretch?"
    ripeness > 0f -> "Fresh as anything. No rush."
    else -> "All green. Nothing scrolled yet."
}

val pokeLines = listOf(
    "Hee hee, that tickles!",
    "Boop! Your turn to look up.",
    "Careful, I bruise easily.",
    "Still me. Still a banana.",
)
