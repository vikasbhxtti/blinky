package com.thumbmiles.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thumbmiles.app.facts.METERS_PER_FOOT
import com.thumbmiles.app.facts.Units
import com.thumbmiles.app.tracking.pixelSize
import kotlin.math.ceil
import kotlin.math.floor

/** How a real tape is printed: small ticks, a number every few ticks, a bold mark every metre or foot. */
private class Markings(
    val tickMeters: Double,
    val ticksPerNumber: Int,
    val numbersPerMajor: Int,
    val majorUnit: String,
)

private val MetricMarkings = Markings(0.001, ticksPerNumber = 10, numbersPerMajor = 100, majorUnit = "m")
private val ImperialMarkings =
    Markings(METERS_PER_FOOT / 96, ticksPerNumber = 8, numbersPerMajor = 12, majorUnit = "ft")

/** A life-size tape measure, stopped at [meters]. The distance is only read while drawing. */
@Composable
fun TapeMeasure(meters: () -> Double, units: Units, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val pixelsPerMeter = remember(LocalConfiguration.current) { 1 / context.pixelSize().width }
    val markings = if (units == Units.Metric) MetricMarkings else ImperialMarkings
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier.fillMaxWidth().height(40.dp).clearAndSetSemantics {}) {
        val tickPixels = markings.tickMeters * pixelsPerMeter
        val centerTick = meters() / markings.tickMeters
        val halfWidthInTicks = size.width / 2 / tickPixels
        val first = floor(centerTick - halfWidthInTicks).toLong().coerceAtLeast(0) - markings.ticksPerNumber
        val last = ceil(centerTick + halfWidthInTicks).toLong()

        for (tick in first.coerceAtLeast(0)..last) {
            val x = (size.width / 2 + (tick - centerTick) * tickPixels).toFloat()
            val isNumber = tick % markings.ticksPerNumber == 0L
            val isHalf = tick % markings.ticksPerNumber == markings.ticksPerNumber / 2L
            val length = when {
                isNumber -> 21.dp
                isHalf -> 13.dp
                else -> 8.dp
            }.toPx()
            drawLine(
                color = Ink,
                start = Offset(x, size.height - length),
                end = Offset(x, size.height),
                strokeWidth = (if (isNumber) 2.dp else 1.dp).toPx(),
            )
            if (isNumber) {
                val number = tick / markings.ticksPerNumber
                val isMajor = number % markings.numbersPerMajor == 0L
                val label = if (isMajor) {
                    "${number / markings.numbersPerMajor} ${markings.majorUnit}"
                } else {
                    "${number % markings.numbersPerMajor}"
                }
                drawText(
                    textMeasurer = textMeasurer,
                    text = label,
                    topLeft = Offset(x + 5.dp.toPx(), size.height - 31.dp.toPx()),
                    style = TextStyle(
                        color = if (isMajor) Signal else Ink,
                        fontFamily = Lexend,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    ),
                    size = androidx.compose.ui.geometry.Size(80.dp.toPx(), 28.dp.toPx()),
                )
            }
        }

        val pointer = Path().apply {
            moveTo(size.width / 2 - 6.dp.toPx(), 0f)
            lineTo(size.width / 2 + 6.dp.toPx(), 0f)
            lineTo(size.width / 2, 8.dp.toPx())
            close()
        }
        drawPath(pointer, Ink)
    }
}
