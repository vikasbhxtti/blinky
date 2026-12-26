package com.thumbmiles.app.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

private const val WIDTH = 1080
private const val HEIGHT = 2400

class TravelCalculatorTest {
    private val calculator = TravelCalculator()

    private fun measure(
        deltaY: Int? = null,
        scrollY: Int = 0,
        rows: IntRange? = null,
        className: String = "List",
    ) = calculator.measure(
        ScrollSample("app", className, 0, scrollY, deltaY?.let { 0 }, deltaY, rows?.first ?: -1, rows?.last ?: -1, 0),
        WIDTH,
        HEIGHT,
    )

    @Test
    fun usesReportedDelta() {
        assertEquals(Travel(0, 300), measure(deltaY = 300))
        assertEquals(Travel(0, -120), measure(deltaY = -120))
    }

    @Test
    fun fallsBackToChangeInPosition() {
        assertEquals(Travel.None, measure(scrollY = 500))
        assertEquals(Travel(0, 250), measure(scrollY = 750))
    }

    @Test
    fun fallsBackToRowsMoved() {
        assertEquals(Travel.None, measure(rows = 0..7))
        // Eight rows fill 2400 px, so each is about 300 px.
        assertEquals(Travel(0, 600), measure(rows = 2..9))
    }

    @Test
    fun keepsSeparateViewsApart() {
        measure(scrollY = 5000, className = "A")
        assertEquals(Travel.None, measure(scrollY = 100, className = "B"))
        assertEquals(Travel(0, 100), measure(scrollY = 5100, className = "A"))
    }

    @Test
    fun ignoresJumpsNoThumbCouldMake() {
        assertEquals(Travel.None, measure(deltaY = -HEIGHT * 10))
    }

    @Test
    fun convertsPixelsToMeters() {
        // 400 dpi: 400 px is one inch.
        assertEquals(0.0254, 400 * metersPerPixel(400f, 420), 1e-6)
    }

    @Test
    fun ignoresImplausibleDpi() {
        assertEquals(0.0254 / 420, metersPerPixel(72f, 420), 1e-9)
        assertEquals(0.0254 / 420, metersPerPixel(0f, 420), 1e-9)
    }
}
