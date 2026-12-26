package com.thumbmiles.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.thumbmiles.app.facts.Peak

private val Rock = Color(0xFF8F8AB8)
private val Snow = Color(0xFFF7F5FF)

/** Drawn standing on [foot], [height] pixels tall. Each is sketched on a grid 100 units high. */
internal fun DrawScope.peak(peak: Peak, foot: Offset, height: Float, lineWidth: Float) = withTransform({
    translate(foot.x, foot.y)
    scale(height / 100, height / 100, Offset.Zero)
}) { sketch(peak, lineWidth * 100 / height) }

private fun DrawScope.shape(fill: Color, line: Float, build: Path.() -> Unit) {
    val path = Path().apply(build)
    drawPath(path, fill)
    drawPath(path, Ink, style = Stroke(line, join = StrokeJoin.Round, cap = StrokeCap.Round))
}

private fun DrawScope.sketch(peak: Peak, line: Float) {
    fun box(fill: Color, left: Float, top: Float, right: Float, bottom: Float) = shape(fill, line) {
        moveTo(left, top); lineTo(right, top); lineTo(right, bottom); lineTo(left, bottom); close()
    }
    fun mark(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(Ink, Offset(x1, y1), Offset(x2, y2), line, StrokeCap.Round)
    when (peak) {
        Peak.Giraffe -> {
            val hide = Color(0xFFFFC94D)
            for (x in floatArrayOf(-24f, -14f, 6f, 16f)) box(hide, x - 3, -38f, x + 3, 0f)
            shape(hide, line) {
                moveTo(-30f, -34f)
                quadraticTo(-32f, -54f, -14f, -54f)
                lineTo(6f, -56f)
                lineTo(14f, -90f)
                quadraticTo(16f, -98f, 24f, -96f)
                lineTo(38f, -88f)
                quadraticTo(38f, -82f, 26f, -83f)
                lineTo(20f, -40f)
                quadraticTo(18f, -32f, 6f, -32f)
                close()
            }
            mark(19f, -96f, 18f, -100f)
            for ((x, y) in listOf(-20f to -45f, -7f to -41f, 6f to -46f, 14f to -58f, 17f to -72f)) {
                drawCircle(Color(0xFFA9651B), 3.6f, Offset(x, y))
            }
            drawCircle(Ink, 1.8f, Offset(25f, -91f))
        }

        Peak.Whale -> {
            shape(Color(0xFF5C93C4), line) {
                moveTo(-20f, 0f)
                quadraticTo(-8f, -14f, -4f, -16f)
                quadraticTo(-24f, -52f, -17f, -84f)
                quadraticTo(-10f, -100f, 2f, -100f)
                quadraticTo(18f, -98f, 17f, -72f)
                quadraticTo(16f, -40f, 4f, -16f)
                quadraticTo(10f, -12f, 22f, 0f)
                quadraticTo(6f, -4f, 0f, -8f)
                quadraticTo(-6f, -4f, -20f, 0f)
                close()
            }
            for (x in listOf(4f, 9f)) mark(x, -92f, x + 1, -62f)
            drawCircle(Ink, 2.4f, Offset(-8f, -78f))
            shape(Color(0xFF477AA8), line) { moveTo(-14f, -56f); quadraticTo(-32f, -48f, -30f, -34f); quadraticTo(-18f, -38f, -12f, -46f); close() }
        }

        Peak.Liberty -> {
            val copper = Color(0xFF7FC8A9)
            box(Color(0xFFE2C27E), -17f, -28f, 17f, 0f)
            box(Color(0xFFF3EBDD), -12f, -40f, 12f, -28f)
            shape(copper, line) { moveTo(-11f, -40f); quadraticTo(-9f, -58f, -6f, -70f); lineTo(6f, -70f); quadraticTo(9f, -58f, 11f, -40f); close() }
            shape(copper, line) { moveTo(4f, -68f); lineTo(12f, -89f); lineTo(16f, -88f); lineTo(9f, -63f); close() }
            for (x in listOf(-8f, -4f, 0f, 4f)) mark(x * 0.6f - 1, -80f, x * 1.3f - 1, -88f)
            drawCircle(copper, 5.5f, Offset(-1f, -76f))
            drawCircle(Ink, 5.5f, Offset(-1f, -76f), style = Stroke(line))
            shape(Yellow, line) { moveTo(10f, -90f); quadraticTo(10f, -96f, 15f, -100f); quadraticTo(20f, -95f, 18f, -89f); close() }
        }

        Peak.Eiffel -> {
            shape(Color(0xFFB98A4B), line) {
                moveTo(-26f, 0f)
                quadraticTo(-6f, -34f, -2f, -92f)
                lineTo(2f, -92f)
                quadraticTo(6f, -34f, 26f, 0f)
                lineTo(14f, 0f)
                quadraticTo(0f, -26f, -14f, 0f)
                close()
            }
            mark(0f, -92f, 0f, -100f)
            mark(-13f, -26f, 13f, -26f)
            mark(-7f, -50f, 7f, -50f)
        }

        Peak.Burj -> {
            val steel = Color(0xFFCAD6E8)
            for ((half, top) in listOf(19f to -26f, 14f to -44f, 9.5f to -62f, 5.5f to -78f)) box(steel, -half, top, half, 0f)
            shape(steel, line) { moveTo(-2.5f, -78f); lineTo(0f, -100f); lineTo(2.5f, -78f); close() }
            for (x in listOf(-3f, 3f)) mark(x, -72f, x, -4f)
            for (x in listOf(-12f, 12f)) mark(x, -38f, x, -4f)
        }

        Peak.Fuji -> {
            shape(Color(0xFF6E8FC7), line) { moveTo(-62f, 0f); quadraticTo(-24f, -30f, -11f, -98f); lineTo(11f, -100f); quadraticTo(24f, -30f, 62f, 0f); close() }
            shape(Snow, line) {
                moveTo(-11f, -98f); lineTo(11f, -100f); quadraticTo(15f, -78f, 21f, -62f)
                lineTo(11f, -70f); lineTo(4f, -58f); lineTo(-5f, -70f); lineTo(-13f, -58f); lineTo(-20f, -64f)
                quadraticTo(-14f, -80f, -11f, -98f); close()
            }
        }

        Peak.Everest -> {
            shape(Color(0xFF6B668F), line) { moveTo(6f, 0f); lineTo(36f, -66f); lineTo(64f, 0f); close() }
            shape(Rock, line) { moveTo(-60f, 0f); lineTo(-34f, -48f); lineTo(-24f, -44f); lineTo(0f, -100f); lineTo(22f, -52f); lineTo(30f, -46f); lineTo(50f, 0f); close() }
            shape(Snow, line) { moveTo(-16f, -62f); lineTo(0f, -100f); lineTo(17f, -63f); lineTo(8f, -70f); lineTo(1f, -58f); lineTo(-6f, -70f); close() }
        }

        Peak.Space -> {
            shape(Signal, line) { moveTo(-12f, -36f); lineTo(-24f, -14f); lineTo(-12f, -18f); close() }
            shape(Signal, line) { moveTo(12f, -36f); lineTo(24f, -14f); lineTo(12f, -18f); close() }
            shape(Yellow, line) { moveTo(-8f, -16f); quadraticTo(-6f, -6f, 0f, 0f); quadraticTo(6f, -6f, 8f, -16f); close() }
            shape(Color.White, line) { moveTo(-13f, -16f); lineTo(-13f, -62f); quadraticTo(-11f, -88f, 0f, -100f); quadraticTo(11f, -88f, 13f, -62f); lineTo(13f, -16f); close() }
            drawCircle(Color(0xFF7DB9EA), 6f, Offset(0f, -60f))
            drawCircle(Ink, 6f, Offset(0f, -60f), style = Stroke(line))
        }

        Peak.Station -> {
            mark(-48f, -62f, 48f, -62f)
            for (x in listOf(-46f, -30f, 18f, 34f)) {
                box(Color(0xFF4F9BD9), x, -96f, x + 12, -66f)
                box(Color(0xFF4F9BD9), x, -58f, x + 12, -28f)
            }
            box(Color.White, -14f, -72f, 14f, -52f)
            box(Color(0xFFCAD6E8), -6f, -86f, 6f, -72f)
            box(Color(0xFFCAD6E8), -6f, -52f, 6f, -38f)
        }
    }
}
