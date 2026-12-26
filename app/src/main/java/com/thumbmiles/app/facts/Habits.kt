package com.thumbmiles.app.facts

import com.thumbmiles.app.data.DayTotal
import com.thumbmiles.app.data.Settings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** How far through the day's limits this is, whichever is nearer. 0 is untouched, 1 is the limit. */
fun ripeness(day: DayTotal, settings: Settings): Float =
    nearestLimit(day.meters, day.reels, day.reelMillis, settings).share.toFloat()

fun ripenessLine(ripeness: Float): String = when {
    ripeness < 0.2f -> "Green and fresh"
    ripeness < 0.5f -> "Still pretty fresh"
    ripeness < 0.75f -> "Getting spotty"
    ripeness < 1f -> "Nearly mush"
    else -> "It's mush"
}

/** Days in a row under the limits, ending today. Days with nothing recorded end the run. */
fun freshRun(days: List<DayTotal>, today: LocalDate, settings: Settings): Int {
    val byDay = days.associateBy { it.day }
    val isTodayFresh = byDay[today]?.let { ripeness(it, settings) < 1 } ?: true
    if (!isTodayFresh) return 0
    val start = if (today in byDay) today else today.minusDays(1)
    return generateSequence(start) { it.minusDays(1) }
        .takeWhile { day -> byDay[day]?.let { ripeness(it, settings) < 1 } ?: false }
        .count()
}

/** The most days in a row ever under the limits, among [finished] days in order. */
fun bestRun(finished: List<DayTotal>, settings: Settings): Int {
    var best = 0
    var run = 0
    var last: LocalDate? = null
    for (day in finished) {
        run = if (ripeness(day, settings) >= 1) 0 else if (last?.plusDays(1) == day.day) run + 1 else 1
        best = maxOf(best, run)
        last = day.day
    }
    return best
}

fun weekStart(day: LocalDate, firstDay: DayOfWeek): LocalDate = day.with(TemporalAdjusters.previousOrSame(firstDay))

/** Change from [before] to [now] in whole percent, or null when there is nothing to compare with. */
fun percentChange(now: Double, before: Double): Int? =
    if (before > 0) ((now - before) / before * 100).roundToInt() else null

enum class TradeKind { Walk, Book, Song, Nap, Episode, Film }
data class Trade(val kind: TradeKind, val what: String, val detail: String)

/** Things that fit in the same time, at an easy pace: 80 m of walking a minute, a page every minute and a half. */
fun tradesFor(millis: Long, units: Units): List<Trade> {
    val minutes = (millis / 60_000).toInt()
    if (minutes < 1) return emptyList()
    val walk = Trade(TradeKind.Walk, walkName(minutes * 80.0, units), "At an easy pace")
    val pages = (minutes / 1.5).toInt().coerceAtLeast(1)
    val book = Trade(TradeKind.Book, if (pages == 1) "A page of a book" else "$pages pages of a book", "Without rushing")
    val songs = (minutes / 3.5).roundToInt()
    val third = when {
        minutes >= 90 -> Trade(TradeKind.Film, "A whole film", "With the phone in another room")
        minutes >= 40 -> Trade(TradeKind.Episode, "An episode of something good", "One you actually chose")
        minutes >= 20 -> Trade(TradeKind.Nap, "A proper nap", "Twenty minutes is plenty")
        songs >= 1 -> Trade(TradeKind.Song, if (songs == 1) "A song" else "$songs songs", "Eyes shut, phone down")
        else -> null
    }
    return listOfNotNull(walk, book, third)
}

/** Rounded, because it's only a comparison: "A 480 m walk", "A 0.3 mi walk", "An 80 m walk". */
private fun walkName(meters: Double, units: Units): String {
    val distance = when (units) {
        Units.Metric -> if (meters < 1000) "${formatNumber(meters, 0)} m" else "${formatNumber(meters / 1000, 1)} km"
        Units.Imperial -> {
            val miles = meters / METERS_PER_MILE
            if (miles < 0.1) "${formatNumber(meters / METERS_PER_FOOT, 0)} ft" else "${formatNumber(miles, 1)} mi"
        }
    }
    // "An 8", "an 11" and "an 18", but "a 110".
    val whole = distance.takeWhile(Char::isDigit)
    return if (whole.startsWith("8") || whole == "11" || whole == "18") "An $distance walk" else "A $distance walk"
}
