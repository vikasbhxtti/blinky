package com.thumbmiles.app.ui

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.thumbmiles.app.overlay.rememberBlink

/** The banana's size once it has moved up beside the number. */
private val DockedHeight = 88.dp
val DockedWidth = 77.dp
private const val SHAPE = 156f / 178f
private val BubbleRoom = 66.dp
private val Dusk = Color(0xFFFFC23D)

/** Yellow while there's plenty left, warmer near the limit, and night once it's reached. */
@Composable
fun skyColor(ripeness: Float): Color {
    val color by animateColorAsState(
        when {
            ripeness >= 1f -> Night
            ripeness >= 0.75f -> Dusk
            else -> Yellow
        },
        tween(900),
        label = "sky",
    )
    return color
}

/**
 * The living banana, in the middle of Today and then beside the number everywhere else. [docked] says how
 * far along that way it is, from 0 to 1, and [hidden] fades it out on the way to Settings.
 */
@Composable
fun BananaStage(height: Dp, ripeness: Float, line: String, pokes: Int, docked: () -> Float, hidden: () -> Float) {
    val canMove = remember { ValueAnimator.areAnimatorsEnabled() }
    val sway = rememberSway()
    val eyes = rememberBlink(canMove)
    val squash = remember { Animatable(0f) }
    LaunchedEffect(pokes) {
        if (pokes == 0 || !canMove) return@LaunchedEffect
        squash.snapTo(1f)
        squash.animateTo(0f, spring(dampingRatio = 0.28f, stiffness = Spring.StiffnessMediumLow))
    }
    val isAsleep = ripeness >= 1f
    val skin by animateColorAsState(peelColor(ripeness), tween(700), label = "peel")
    val mood = if (isAsleep) Mood.Asleep else if (ripeness >= 0.75f) Mood.Alarmed else Mood.Grinning

    BoxWithConstraints(Modifier.fillMaxWidth().height(height).clearAndSetSemantics {}) {
        val dockedShift = maxWidth / 2 - 20.dp - DockedWidth / 2
        if (isAsleep) NightSky(Modifier.fillMaxSize().graphicsLayer { alpha = (1 - docked()) * (1 - hidden()) })
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .height(height - BubbleRoom - 6.dp)
                .width((height - BubbleRoom - 6.dp) * SHAPE)
                .graphicsLayer {
                    val share = docked()
                    val stage = size.width / SHAPE
                    val scale = lerp(1f, DockedHeight.toPx() / stage, share)
                    transformOrigin = TransformOrigin.Center
                    // Swings out to the side first, so it never crosses the words beside the number.
                    translationX = share * (2 - share) * dockedShift.toPx()
                    translationY = share * share * -(6.dp.toPx() + stage / 2 + DockedHeight.toPx() / 2 + 10.dp.toPx())
                    scaleX = scale
                    scaleY = scale
                    alpha = 1 - hidden()
                }
                .graphicsLayer {
                    // Squashes when poked, then springs back past upright a few times.
                    transformOrigin = TransformOrigin(0.5f, 0.9f)
                    scaleX = 1 + 0.16f * squash.value
                    scaleY = 1 - 0.18f * squash.value
                    rotationZ = sway.value * 3f + squash.value * if (pokes % 2 == 0) 8f else -8f
                },
        ) {
            AnimatedContent(mood, transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) }, label = "mood") {
                StillBanana(it, Modifier.fillMaxSize(), skin, spotsFor(ripeness)) { eyes.value }
            }
        }
        AnimatedContent(
            line,
            Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
                .graphicsLayer { alpha = (1 - docked() * 2.5f).coerceIn(0f, 1f) },
            transitionSpec = { (scaleIn(initialScale = 0.8f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.9f) + fadeOut()) },
            contentAlignment = Alignment.Center,
            label = "bubble",
        ) {
            Text(
                it,
                Modifier.background(Ink, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 9.dp),
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun NightSky(modifier: Modifier) {
    val sway = rememberSway()
    val zStyle = MaterialTheme.typography.displaySmall
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            for ((x, y) in NightStars) drawCircle(Star, 1.6.dp.toPx(), Offset(size.width * x, size.height * y))
            val moon = Offset(size.width * 0.87f, size.height * 0.16f)
            drawCircle(Star, 20.dp.toPx(), moon)
            drawCircle(Night, 18.dp.toPx(), moon + Offset(-9.dp.toPx(), -6.dp.toPx()))
        }
        Text(
            "zzz",
            Modifier.align(Alignment.TopCenter).graphicsLayer {
                translationX = (74 + 5 * sway.value).dp.toPx()
                translationY = (34 - 6 * sway.value).dp.toPx()
            },
            color = Star,
            style = zStyle,
        )
    }
}

private val NightStars = listOf(
    0.08f to 0.12f, 0.2f to 0.38f, 0.07f to 0.62f, 0.3f to 0.08f, 0.72f to 0.42f, 0.93f to 0.5f, 0.82f to 0.7f, 0.17f to 0.8f,
)
