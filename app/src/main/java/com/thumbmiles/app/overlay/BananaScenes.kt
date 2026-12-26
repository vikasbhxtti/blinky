package com.thumbmiles.app.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.util.lerp
import com.thumbmiles.app.ui.Banana
import com.thumbmiles.app.ui.Ink
import com.thumbmiles.app.ui.Mood
import com.thumbmiles.app.ui.Tongue
import com.thumbmiles.app.ui.Yellow
import com.thumbmiles.app.ui.cheek
import com.thumbmiles.app.ui.drawGrin
import com.thumbmiles.app.ui.shinyEye
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private val Fruit = Color(0xFFFFF6CF)
private val Stem = Color(0xFF6B4A12)

// The scenes are drawn on a page of this size, then stretched to fit the screen.
private const val PAGE_WIDTH = 390f
private const val PAGE_HEIGHT = 844f

/** Turns distances on the page into pixels. Faces use [unit], so that they are never stretched. */
private class Page(size: Size) {
    val x = size.width / PAGE_WIDTH
    val y = size.height / PAGE_HEIGHT
    val unit = min(x, y)

    fun path(data: String) = PathParser().parsePathString(data).toPath().apply {
        transform(Matrix().apply { scale(this@Page.x, this@Page.y) })
    }
}

private fun DrawScope.outlined(path: Path, fill: Color) {
    drawPath(path, fill)
    drawPath(path, Ink, style = Stroke(6.dp.toPx(), join = StrokeJoin.Round))
}

private const val FRUIT =
    "M24,720 C16,440 26,240 70,120 C100,40 150,34 195,34 C240,34 290,40 320,120 C364,240 374,440 366,720 Z"
private const val PEEL_CUP = "M-10,600 C60,660 110,664 195,664 C280,664 330,660 400,600 L400,860 L-10,860 Z"
private const val PEEL_LEFT = "M-12,-12 L172,-12 C120,220 96,440 104,852 L-12,852 Z"
private const val PEEL_RIGHT = "M402,-12 L218,-12 C270,220 294,440 286,852 L402,852 Z"
private const val PEEL_FRONT = "M172,-12 L218,-12 C270,220 294,440 286,852 L104,852 C96,440 120,220 172,-12 Z"
private const val STEM = "M168,-6 L222,-6 L214,34 L176,34 Z"

@Composable
internal fun SmilingFruit(clock: FloatState, eyes: Animatable<Float, *>, words: @Composable (Look) -> Unit, buttons: @Composable () -> Unit) {
    val look = remember { Look() }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val y = maxHeight / PAGE_HEIGHT
        Canvas(
            Modifier.fillMaxSize().drawWithCache {
                val page = Page(size)
                val fruit = page.path(FRUIT)
                val cup = page.path(PEEL_CUP)
                onDrawBehind {
                    drawRect(Yellow)
                    outlined(fruit, Fruit)
                    outlined(cup, Yellow)
                }
            },
        ) {}
        WordColumn(
            Modifier.padding(top = y * 300).size(min(maxWidth * 0.76f, 420.dp), y * 330),
            look,
        ) { words(look) }
        BottomButtons { buttons() }
        Canvas(
            Modifier.fillMaxSize().drawWithCache {
                val page = Page(size)
                val left = page.path(PEEL_LEFT)
                val right = page.path(PEEL_RIGHT)
                val front = page.path(PEEL_FRONT)
                val stem = page.path(STEM)
                onDrawBehind {
                    val ms = clock.floatValue
                    peelOff(easeInOut(phase(ms, 1_050f, 1_050f)), left, side = -1)
                    peelOff(easeInOut(phase(ms, 1_180f, 1_050f)), right, side = 1)
                    val fallen = easeInOut(phase(ms, 850f, 1_000f))
                    if (fallen < 1f) {
                        withTransform({ translate(0f, size.height * 1.12f * fallen) }) {
                            outlined(front, Yellow)
                            outlined(stem, Stem)
                        }
                    }
                    // The face climbs up into the fruit, looking around as it goes.
                    val climbed = easeInOut(phase(ms, 850f, 950f))
                    val tilt = -4f * bump(phase(ms, 430f, 380f)) + 5f * sin(phase(ms, 1_300f, 1_100f) * 2 * PI.toFloat())
                    val center = Offset(size.width / 2, lerp(490f, 196f, climbed) * page.y)
                    withTransform({ rotate(tilt, center) }) {
                        drawGrin(center, page.unit * lerp(0.88f, 1.02f, climbed), eyes.value)
                    }
                }
            },
        ) {}
    }
}

/** Swings a side of the peel down around its bottom corner until it's off the screen. */
private fun DrawScope.peelOff(amount: Float, peel: Path, side: Int) {
    if (amount >= 1f) return
    withTransform({
        translate(0f, size.height * 0.25f * amount)
        rotate(86f * side * amount, Offset(if (side < 0) 0f else size.width, size.height))
    }) { outlined(peel, Yellow) }
}

/** The top of a banana seen so close that its sides run off the screen. */
private const val CLOSE_UP =
    "M170,-10 C160,34 52,18 14,130 C-2,190 -10,300 -12,420 L-12,860 L402,860 L402,420 C400,300 392,190 376,130 C338,18 230,34 220,-10 Z"

@Composable
internal fun BigGrin(clock: FloatState, eyes: Animatable<Float, *>, words: @Composable (Look) -> Unit, buttons: @Composable () -> Unit) {
    val look = remember { Look(title = Yellow, text = Color.White, badge = Yellow, onBadge = Ink) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Yellow), contentAlignment = Alignment.TopCenter) {
        val y = maxHeight / PAGE_HEIGHT
        val mouthWidth = min(maxWidth * (354 / PAGE_WIDTH), 460.dp)
        Canvas(
            Modifier.fillMaxSize().drawWithCache {
                val page = Page(size)
                val body = page.path(CLOSE_UP)
                val stem = page.path(STEM)
                val middle = size.width / 2
                val unit = page.unit * 1.85f
                val wide = mouthWidth.toPx() / 2
                val mouth = Path()
                onDrawBehind {
                    val ms = clock.floatValue
                    outlined(body, Yellow)
                    outlined(stem, Stem)
                    val opened = easeInOut(phase(ms, 900f, 1_000f))
                    // Two little laughs before it opens wide.
                    val chuckle = 9 * unit * (bump(phase(ms, 420f, 220f)) + bump(phase(ms, 640f, 220f)))
                    val eyeLine = lerp(350f, 104f, opened) * page.y - chuckle
                    for (side in intArrayOf(-1, 1)) {
                        shinyEye(Offset(middle + side * 46 * unit, eyeLine), Size(30f, 38f) * unit, eyes.value)
                        cheek(Offset(middle + side * 74 * unit, eyeLine + 31 * unit), Size(30f, 20f) * unit)
                    }

                    // Starts as the same smile the other bananas have, and grows until the words fit in it.
                    val top = lerp(350 * page.y + 26 * unit, 212 * page.y, opened) - chuckle
                    val bottom = lerp(350 * page.y + 68 * unit, 668 * page.y, opened)
                    val half = lerp(44 * unit, wide, opened)
                    val tall = bottom - top
                    val fullness = lerp(0.49f, 0.7f, opened)
                    val sides = lerp(0.98f, 1.08f, opened)
                    val shoulder = top + tall * lerp(0.67f, 0.78f, opened)
                    mouth.rewind()
                    mouth.moveTo(middle - half, top)
                    mouth.quadraticTo(middle, top + lerp(16 * unit, 76 * page.unit, opened), middle + half, top)
                    mouth.cubicTo(middle + half * sides, shoulder, middle + half * fullness, bottom, middle, bottom)
                    mouth.cubicTo(middle - half * fullness, bottom, middle - half * sides, shoulder, middle - half, top)
                    mouth.close()
                    drawPath(mouth, Ink)
                    drawPath(mouth, Ink, style = Stroke(lerp(6 * unit, 16.dp.toPx(), opened), join = StrokeJoin.Round))

                    val tongueWidth = lerp(26 * unit, 112.dp.toPx(), opened)
                    val tongueTop = lerp(bottom - 20 * unit, bottom - 74 * page.y, opened)
                    clipPath(mouth) {
                        drawOval(
                            Tongue,
                            Offset(middle - tongueWidth, tongueTop),
                            Size(tongueWidth * 2, lerp(36 * unit, 210.dp.toPx(), opened)),
                        )
                    }
                }
            },
        ) {}
        // The words sit above the tongue, where the mouth is widest.
        WordColumn(Modifier.padding(top = y * 256).size(mouthWidth - 64.dp, y * 332), look) { words(look) }
        BottomButtons { buttons() }
    }
}

@Composable
private fun BottomButtons(buttons: @Composable () -> Unit) = Column(
    Modifier.fillMaxSize().padding(start = 28.dp, end = 28.dp, bottom = 24.dp),
    verticalArrangement = Arrangement.Bottom,
    horizontalAlignment = Alignment.CenterHorizontally,
) { Column(Modifier.widthIn(max = 420.dp)) { buttons() } }

private const val TALL_BANANA =
    "M92,0 L138,0 C150,90 218,220 218,480 C218,760 190,980 115,980 C40,980 12,760 12,480 C12,220 80,90 92,0 Z"
private const val TALL_STEM = "M90,-4 L140,-4 L134,50 L96,50 Z"

@Composable
internal fun Bunch(clock: FloatState, eyes: Animatable<Float, *>, words: @Composable (Look) -> Unit, buttons: @Composable () -> Unit) {
    val look = remember { Look(isCentered = false, titleSize = 38, quoteSize = 30) }
    Box(Modifier.fillMaxSize().background(Fruit), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 480.dp)
                .fillMaxSize()
                .padding(start = 28.dp, end = 28.dp, top = 56.dp, bottom = 24.dp),
        ) {
            WordColumn(Modifier.weight(1f), look) {
                Row(Modifier.riseIn(clock, WORDS_MS - 250), verticalAlignment = Alignment.Bottom) {
                    Banana(Mood.Grinning, Modifier.width(74.dp).rotate(-8f))
                    Banana(Mood.Grinning, Modifier.width(94.dp))
                    Banana(Mood.Grinning, Modifier.width(74.dp).rotate(8f))
                }
                words(look)
            }
            buttons()
        }
        Canvas(
            Modifier.fillMaxSize().drawWithCache {
                val page = Page(size)
                val body = page.path(TALL_BANANA)
                val stem = page.path(TALL_STEM)
                onDrawBehind {
                    val ms = clock.floatValue
                    val gone = easeInOut(phase(ms, 1_250f, 950f))
                    if (gone >= 1f) return@onDrawBehind
                    drawRect(Yellow, alpha = 1 - phase(ms, 1_250f, 350f))

                    fun banana(x: Float, y: Float, hopMs: Float, side: Int) {
                        val hop = bump(phase(ms, hopMs, 340f)) * 34
                        val away = if (side == 0) Offset(0f, 1_000 * gone) else Offset(330f * side * gone, 0f)
                        withTransform({
                            translate((x + away.x) * page.x, (y + away.y - hop) * page.y)
                            rotate(24f * side * gone, Offset(115 * page.x, 900 * page.y))
                        }) {
                            outlined(body, Yellow)
                            outlined(stem, Stem)
                            drawGrin(Offset(115 * page.x, 400 * page.y), page.unit * 0.98f, eyes.value)
                        }
                    }
                    banana(-88f, 30f, hopMs = 380f, side = -1)
                    banana(248f, 50f, hopMs = 840f, side = 1)
                    banana(80f, -40f, hopMs = 610f, side = 0)
                }
            },
        ) {}
    }
}

/** Up and back down again as [t] goes from 0 to 1. */
private fun bump(t: Float) = sin(t * PI.toFloat())
