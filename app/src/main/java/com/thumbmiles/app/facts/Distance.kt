package com.thumbmiles.app.facts

import java.text.NumberFormat
import java.util.Locale

enum class Units { Metric, Imperial }

data class DistanceText(val value: String, val unit: String) {
    override fun toString() = "$value $unit"
}

const val METERS_PER_FOOT = 0.3048
const val METERS_PER_MILE = 1609.344
private const val FEET_UNTIL_MILES = 528 // A tenth of a mile.

fun formatDistance(meters: Double, units: Units, locale: Locale = Locale.getDefault()): DistanceText =
    when (units) {
        Units.Metric ->
            if (meters < 1000) {
                DistanceText(formatNumber(meters, if (meters < 100) 1 else 0, locale), "m")
            } else {
                DistanceText(formatNumber(meters / 1000, 2, locale), "km")
            }

        Units.Imperial -> {
            val feet = meters / METERS_PER_FOOT
            if (feet < FEET_UNTIL_MILES) {
                DistanceText(formatNumber(feet, if (feet < 100) 1 else 0, locale), "ft")
            } else {
                DistanceText(formatNumber(meters / METERS_PER_MILE, 2, locale), "mi")
            }
        }
    }

fun formatNumber(value: Double, decimals: Int, locale: Locale = Locale.getDefault()): String =
    NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = decimals
        maximumFractionDigits = decimals
    }.format(value)

fun formatDuration(millis: Long): String {
    val minutes = millis / 60_000
    val hours = minutes / 60
    return if (hours > 0) "$hours h ${minutes % 60} min" else "$minutes min"
}
