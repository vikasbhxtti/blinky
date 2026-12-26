package com.thumbmiles.app.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thumbmiles.app.facts.Units
import com.thumbmiles.app.facts.formatDistance
import com.thumbmiles.app.ui.Ink
import com.thumbmiles.app.ui.Lexend
import com.thumbmiles.app.ui.Mood
import com.thumbmiles.app.ui.StillBanana
import com.thumbmiles.app.ui.Yellow
import com.thumbmiles.app.ui.peelColor

data class CounterState(
    val meters: Double = 0.0,
    val reels: Int = 0,
    val streak: Int = 0,
    val isOverLimit: Boolean = false,
    val units: Units = Units.Metric,
)

/** The pill that floats over other apps. Reels make it pop. */
@Composable
fun FloatingCounter(state: CounterState) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(state.reels) {
        // Pops from small to full size, so it needs no spare room and can sit right against an edge.
        pop.snapTo(0.86f)
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }

    Row(
        Modifier
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .clip(CircleShape)
            .background(Ink)
            .padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StillBanana(
            mood = when {
                state.isOverLimit -> Mood.Asleep
                state.streak >= 10 -> Mood.Alarmed
                else -> Mood.Happy
            },
            modifier = Modifier.width(34.dp),
            skin = if (state.isOverLimit) peelColor(1f) else null,
        )
        Column {
            Text(
                formatDistance(state.meters, state.units).toString(),
                color = Yellow,
                fontFamily = Lexend,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                lineHeight = 20.sp,
            )
            if (state.reels > 0) {
                Text(
                    if (state.reels == 1) "1 reel" else "${state.reels} reels",
                    color = Yellow,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                )
            }
        }
        if (state.streak >= 3) {
            Text(
                "×${state.streak}",
                Modifier.padding(start = 4.dp),
                color = Yellow,
                fontWeight = FontWeight.Black,
                fontSize = 26.sp,
            )
        }
    }
}
