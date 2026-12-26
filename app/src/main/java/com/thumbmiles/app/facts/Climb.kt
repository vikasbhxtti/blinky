package com.thumbmiles.app.facts

import java.time.LocalDate
import kotlin.math.ceil

/** Things to climb by scrolling, in doom mode. [title] follows "up". */
enum class Peak(val title: String, val shortName: String, val meters: Double) {
    Giraffe("a giraffe", "Giraffe", 5.0),
    Whale("a blue whale on its tail", "Whale", 25.0),
    Liberty("the Statue of Liberty", "Liberty", 93.0),
    Eiffel("the Eiffel Tower", "Eiffel", 330.0),
    Burj("the Burj Khalifa", "Burj", 828.0),
    Fuji("Mount Fuji", "Fuji", 3_776.0),
    Everest("Mount Everest", "Everest", 8_849.0),
    Space("to the edge of space", "Space", 100_000.0),
    Station("to the Space Station", "Station", 408_000.0),
}

/** Every metre ever scrolled, counted as height from the ground. */
data class Climb(val meters: Double) {
    val topped: List<Peak> = Peak.entries.filter { meters >= it.meters }

    /** Null once there is nothing left to climb. */
    val next: Peak? = Peak.entries.getOrNull(topped.size)
    val metersToGo: Double = next?.let { it.meters - meters } ?: 0.0

    /** How far up [next] this is, from 0 to 1. */
    val progress: Float = next?.let { (meters / it.meters).toFloat() } ?: 1f

    /** When [next] is reached at [pace] metres a day, or null if that is more than a year away. */
    fun arrival(today: LocalDate, pace: Double): LocalDate? {
        if (next == null || pace <= 0) return null
        val days = ceil(metersToGo / pace)
        return if (days <= 365) today.plusDays(days.toLong()) else null
    }
}

fun climbFor(lifetimeMeters: Double) = Climb(lifetimeMeters)
