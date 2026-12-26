package com.thumbmiles.app.tracking

import kotlin.math.abs

/** The parts of an accessibility scroll event that the app uses. Deltas are null when not reported. */
data class ScrollSample(
    val packageName: String,
    val className: String,
    val scrollX: Int,
    val scrollY: Int,
    val deltaX: Int?,
    val deltaY: Int?,
    val fromIndex: Int,
    val toIndex: Int,
    val timeMs: Long,
)

data class Travel(val dx: Int, val dy: Int) {
    companion object {
        val None = Travel(0, 0)
    }
}

/**
 * Works out how many pixels a scroll event moved.
 *
 * Apps report scrolling in different ways, so this uses the best source available: the event's own
 * delta, then the change in scroll position, then an estimate from the change in list row.
 */
class TravelCalculator {
    private data class Source(val packageName: String, val className: String)
    private data class Position(val x: Int, val y: Int, val fromIndex: Int)

    private val lastPositions = object : LinkedHashMap<Source, Position>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Source, Position>) = size > 64
    }

    fun measure(sample: ScrollSample, viewportWidth: Int, viewportHeight: Int): Travel {
        val source = Source(sample.packageName, sample.className)
        val previous = lastPositions.put(
            source,
            Position(sample.scrollX, sample.scrollY, sample.fromIndex),
        )

        val dx = sample.deltaX ?: 0
        val dy = sample.deltaY ?: 0
        val travel = when {
            dx != 0 || dy != 0 -> Travel(dx, dy)
            previous == null -> Travel.None
            sample.scrollX != previous.x || sample.scrollY != previous.y ->
                Travel(sample.scrollX - previous.x, sample.scrollY - previous.y)
            else -> estimateFromRows(sample, previous, viewportHeight)
        }

        // A hard fling covers about one screen between events. Far more than that is the app
        // jumping (a "scroll to top" tap, for example), not a thumb moving.
        val isJump = abs(travel.dx) > viewportWidth * MAX_SCREENS_PER_EVENT ||
            abs(travel.dy) > viewportHeight * MAX_SCREENS_PER_EVENT
        return if (isJump) Travel.None else travel
    }

    private fun estimateFromRows(sample: ScrollSample, previous: Position, viewportHeight: Int): Travel {
        val hasRows = sample.fromIndex >= 0 && previous.fromIndex >= 0 && sample.toIndex >= sample.fromIndex
        if (!hasRows) return Travel.None
        val visibleRows = sample.toIndex - sample.fromIndex + 1
        val rowsMoved = sample.fromIndex - previous.fromIndex
        return Travel(0, rowsMoved * (viewportHeight / visibleRows))
    }

    private companion object {
        const val MAX_SCREENS_PER_EVENT = 3
    }
}

private const val METERS_PER_INCH = 0.0254

/**
 * Converts pixels to real-world metres.
 *
 * Some phones report a nonsense physical DPI, so it is only trusted when it is close to the density
 * the system uses for layout.
 */
fun metersPerPixel(reportedDpi: Float, densityDpi: Int): Double {
    val isPlausible = reportedDpi in densityDpi * 0.6f..densityDpi * 1.6f
    val dpi = if (isPlausible) reportedDpi.toDouble() else densityDpi.toDouble()
    return METERS_PER_INCH / dpi
}
