package com.thumbmiles.app.facts

import java.util.Locale

/** Something to measure a scroll against. */
data class Yardstick(
    val meters: Double,
    /** Follows a number: "412 bananas laid end to end". */
    val many: String,
    /** Follows a percentage: "40% of the height of the Eiffel Tower". */
    val partOf: String,
)

val yardsticks = listOf(
    Yardstick(0.18, "bananas laid end to end", "one banana"),
    Yardstick(5.0, "giraffes standing on each other's heads", "the height of a giraffe"),
    Yardstick(11.0, "double-decker buses in a traffic jam", "the length of a double-decker bus"),
    Yardstick(25.0, "blue whales nose to tail", "the length of a blue whale"),
    Yardstick(91.44, "American football fields", "an American football field"),
    Yardstick(330.0, "Eiffel Towers stacked up", "the height of the Eiffel Tower"),
    Yardstick(828.0, "Burj Khalifas stacked up", "the height of the Burj Khalifa"),
    Yardstick(8_849.0, "Mount Everests", "the height of Mount Everest"),
    Yardstick(42_195.0, "marathons, run entirely by thumb", "a marathon"),
)

/** Every comparison that makes sense for this distance, bananas first. */
fun comparisonsFor(meters: Double, locale: Locale = Locale.getDefault()): List<String> =
    yardsticks.filter { meters / it.meters >= 0.05 }.map { describe(meters, it, locale) }

private fun describe(meters: Double, yardstick: Yardstick, locale: Locale): String {
    val count = meters / yardstick.meters
    return when {
        count < 0.995 -> "${formatNumber(count * 100, 0, locale)}% of ${yardstick.partOf}"
        count < 9.95 -> "${formatNumber(count, 1, locale)} ${yardstick.many}"
        else -> "${formatNumber(count, 0, locale)} ${yardstick.many}"
    }
}

fun shareText(meters: Double, reels: Int, units: Units, locale: Locale = Locale.getDefault()): String {
    val comparison = comparisonsFor(meters, locale).firstOrNull()?.let { " That's $it." }.orEmpty()
    val reelLine = when (reels) {
        0 -> ""
        1 -> " I also swiped past 1 reel."
        else -> " I also swiped past ${formatNumber(reels.toDouble(), 0, locale)} reels."
    }
    return "My thumb scrolled ${formatDistance(meters, units, locale)} today.$comparison$reelLine"
}
