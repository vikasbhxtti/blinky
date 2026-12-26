package com.thumbmiles.app.data

/** How big the floating counter can be, as a percentage of its normal size. */
val COUNTER_SIZES = 70..200

val DEFAULT_COUNTER_SPOT = CounterSpot.TopCenter
const val DEFAULT_COUNTER_PERCENT = 80

/** Where the floating counter sits. The very middle is left out, because it would cover the content. */
enum class CounterSpot(val label: String, val column: Int, val row: Int) {
    TopLeft("Top left", 0, 0),
    TopCenter("Top center", 1, 0),
    TopRight("Top right", 2, 0),
    MiddleLeft("Middle left", 0, 1),
    MiddleRight("Middle right", 2, 1),
    BottomLeft("Bottom left", 0, 2),
    BottomCenter("Bottom center", 1, 2),
    BottomRight("Bottom right", 2, 2),
}
