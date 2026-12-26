package com.thumbmiles.app.ui

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser

enum class Mood { Happy, Grinning, Alarmed, Asleep }

private const val WIDTH = 156f
private const val HEIGHT = 178f
private const val BODY =
    "M62,20 C68,12 82,12 86,22 C88,30 87,36 90,46 C98,86 128,116 168,128 C180,132 184,144 176,154 " +
        "C150,184 96,180 66,146 C38,114 40,70 60,40 C64,34 60,28 62,20 Z"

/** The mascot, swaying gently. */
@Composable
fun Banana(mood: Mood, modifier: Modifier = Modifier) {
    val sway = rememberSway()
    StillBanana(mood, modifier.graphicsLayer { rotationZ = sway.value * 4f })
}

/** Rocks between -1 and 1. */
@Composable
internal fun rememberSway(): State<Float> = rememberInfiniteTransition(label = "sway").animateFloat(
    initialValue = -1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(1_400, easing = EaseInOut), RepeatMode.Reverse),
    label = "sway",
)

/** The mascot without movement, for anything that stays on screen over other apps. */
@Composable
fun StillBanana(mood: Mood, modifier: Modifier = Modifier, skin: Color? = null, spots: Int = 0, eyesOpen: () -> Float = { 1f }) {
    val body = remember { PathParser().parsePathString(BODY).toPath() }
    val smile = remember { PathParser().parsePathString("M78,116 Q80,128 92,130").toPath() }
    val wobble = remember { PathParser().parsePathString("M-26,56 q13,-14 26,0 t26,0").toPath() }
    val lids = remember { PathParser().parsePathString("M-62,0 q16,18 32,0 M30,0 q16,18 32,0").toPath() }
    Canvas(modifier.aspectRatio(WIDTH / HEIGHT)) {
        withTransform({
            scale(size.width / WIDTH, size.height / HEIGHT, Offset.Zero)
            translate(-33f, -7f)
        }) {
            drawPath(body, skin ?: if (mood != Mood.Happy && mood != Mood.Alarmed) Yellow else Color.White)
            for (spot in Spots.take(spots)) drawCircle(SpotColor, spot.z, Offset(spot.x, spot.y))
            drawPath(body, Ink, style = Stroke(8f, join = StrokeJoin.Round))
            when (mood) {
                Mood.Happy -> {
                    drawCircle(Ink, 7f, Offset(76f, 96f))
                    drawCircle(Ink, 7f, Offset(106f, 122f))
                    drawPath(smile, Ink, style = Stroke(6f, cap = StrokeCap.Round))
                }

                Mood.Grinning -> withTransform({ rotate(38f, Offset(90f, 116f)) }) { drawGrin(Offset(92f, 106f), 0.42f, eyesOpen()) }

                Mood.Alarmed -> face {
                    for (x in floatArrayOf(-46f, 46f)) wideEye(Offset(x, 0f), eyesOpen())
                    drawPath(wobble, Ink, style = Stroke(9f, cap = StrokeCap.Round))
                }

                Mood.Asleep -> face {
                    drawPath(lids, Ink, style = Stroke(9f, cap = StrokeCap.Round))
                    drawOval(Ink, Offset(-11f, 37f), Size(22f, 18f))
                }
            }
        }
    }
}

/** Turned to follow the curve of the banana, with the eyes at -46 and 46. */
private fun DrawScope.face(draw: DrawScope.() -> Unit) = withTransform({
    rotate(38f, Offset(90f, 116f))
    translate(92f, 106f)
    scale(0.42f, 0.42f, Offset.Zero)
}) { draw() }

private class Spot(val x: Float, val y: Float, val z: Float)

private val SpotColor = Color(0xFF5E3F10)
private val Spots = listOf(
    Spot(62f, 72f, 5f), Spot(140f, 150f, 6f), Spot(80f, 50f, 4f), Spot(88f, 152f, 6f),
    Spot(118f, 160f, 4f), Spot(60f, 118f, 5f), Spot(152f, 138f, 4f),
)

private val Green = Color(0xFFA9D65A)
private val Brown = Color(0xFFA9762B)

/** From green, through yellow, to brown as [ripeness] goes from 0 to 1. */
fun peelColor(ripeness: Float): Color = when {
    ripeness < 0.35f -> lerp(Green, Yellow, ripeness.coerceAtLeast(0f) / 0.35f)
    ripeness < 0.6f -> Yellow
    else -> lerp(Yellow, Brown, ((ripeness - 0.6f) / 0.4f).coerceAtMost(1f))
}

fun spotsFor(ripeness: Float): Int = ((ripeness - 0.3f) / 0.7f * Spots.size).toInt().coerceIn(0, Spots.size)

/** A banana that ripens towards the limit, gathering spots on the way, then falls asleep. */
@Composable
fun RipeningBanana(ripeness: Float, modifier: Modifier = Modifier) = StillBanana(
    mood = when {
        ripeness >= 1f -> Mood.Asleep
        ripeness >= 0.75f -> Mood.Alarmed
        else -> Mood.Happy
    },
    modifier = modifier,
    skin = peelColor(ripeness),
    spots = spotsFor(ripeness),
)

private val Cheek = Color(0xFFFFB000)
val Tongue = Color(0xFFFF9A3D)
private val GrinMouth by lazy { PathParser().parsePathString("M-44,26 Q0,42 44,26 C42,82 -42,82 -44,26 Z").toPath() }
private val GrinTongue by lazy { PathParser().parsePathString("M-24,58 C-14,44 14,44 24,58 C12,70 -12,70 -24,58 Z").toPath() }

/** A wide open smile with rosy cheeks, about 180 units across. [eyesOpen] goes down to 0 for a blink. */
fun DrawScope.drawGrin(center: Offset, scale: Float, eyesOpen: Float = 1f) = withTransform({
    translate(center.x, center.y)
    scale(scale, scale, Offset.Zero)
}) {
    for (x in floatArrayOf(-46f, 46f)) shinyEye(Offset(x, 0f), Size(30f, 38f), eyesOpen)
    for (x in floatArrayOf(-74f, 74f)) cheek(Offset(x, 31f), Size(30f, 20f))
    drawPath(GrinMouth, Ink)
    drawPath(GrinMouth, Ink, style = Stroke(6f, join = StrokeJoin.Round))
    drawPath(GrinTongue, Tongue)
}

fun DrawScope.shinyEye(center: Offset, size: Size, open: Float) = withTransform({ scale(1f, open, center) }) {
    drawOval(Ink, center - Offset(size.width / 2, size.height / 2), size)
    drawCircle(Color.White, size.width * 0.18f, center - Offset(size.width * 0.17f, size.height * 0.18f))
}

fun DrawScope.cheek(center: Offset, size: Size) =
    drawOval(Cheek, center - Offset(size.width / 2, size.height / 2), size)

private fun DrawScope.wideEye(center: Offset, open: Float) = withTransform({ scale(1f, open, center) }) {
    val corner = center - Offset(19f, 23f)
    drawOval(Color.White, corner, Size(38f, 46f))
    drawOval(Ink, corner, Size(38f, 46f), style = Stroke(7f))
    drawCircle(Ink, 8f, center + Offset(3f, 6f))
}
