package com.thumbmiles.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thumbmiles.app.facts.Climb
import com.thumbmiles.app.facts.Peak
import com.thumbmiles.app.facts.Units
import com.thumbmiles.app.facts.formatDistance
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal val Night = Color(0xFF3B3170)
internal val Star = Color(0xFFFFF6CF)
private val Hills = Color(0xFF241D4A)
private val Locked = Color(0xFF8F8AB8)

/** Doom mode: a banana climbs one landmark after another, as high as everything ever scrolled. Tap for all of them. */
@Composable
fun ClimbCard(climb: Climb, pace: Double, today: LocalDate, units: Units) {
    val locale = LocalConfiguration.current.locales[0]
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val next = climb.next
    val arrival = climb.arrival(today, pace)?.format(DateTimeFormatter.ofPattern("d MMMM", locale))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(panelColor)
            .clickable(role = Role.Button, onClickLabel = if (isOpen) "Hide the landmarks" else "Show every landmark") { isOpen = !isOpen },
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            ClimbScene(climb, Modifier.width(116.dp).fillMaxHeight())
            Column(Modifier.weight(1f).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Doom mode", color = Yellow, style = MaterialTheme.typography.headlineSmall)
                Text(
                    if (next == null) {
                        "You've scrolled past the Space Station. Nothing left to climb."
                    } else {
                        "Your thumb is ${percent(climb.progress)} of the way up ${next.title}."
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (next != null) {
                    ClimbProgress(climb.progress)
                    Text(
                        "${formatDistance(climb.metersToGo, units)} to go" + if (arrival == null) "." else ". At this pace, you're there around $arrival.",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        AnimatedVisibility(isOpen) { Peaks(climb, units) }
        Text(
            if (isOpen) "Hide the landmarks" else "See all ${Peak.entries.size} landmarks",
            Modifier.fillMaxWidth().padding(bottom = 12.dp, top = 10.dp),
            color = Yellow,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
    }
}

/** Never says 100% before the top. */
private fun percent(progress: Float) = "${(progress * 100).toInt().coerceAtMost(99)}%"

@Composable
private fun ClimbProgress(progress: Float) {
    val shown by animateFloatAsState(progress, tween(900), label = "climb")
    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Yellow.copy(alpha = 0.22f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(shown.coerceAtLeast(0.03f)).background(Yellow, CircleShape))
    }
}

@Composable
private fun ClimbScene(climb: Climb, modifier: Modifier) {
    val peak = climb.next ?: Peak.entries.last()
    val height by animateFloatAsState(climb.progress, tween(1_400), label = "banana")
    Box(modifier.background(Night).clipToBounds().clearAndSetSemantics {}) {
        Canvas(Modifier.matchParentSize()) {
            val ground = size.height - 12.dp.toPx()
            val top = 22.dp.toPx()
            for ((x, y) in Stars) drawCircle(Star.copy(alpha = 0.8f), 1.2.dp.toPx(), Offset(size.width * x, size.height * y))
            drawRect(Hills, Offset(0f, ground), Size(size.width, size.height - ground))
            // Wide mountains run off the edge instead of shrinking.
            peak(peak, Offset(size.width * 0.68f, ground), (ground - top).coerceAtMost(size.width * 1.1f), 2.dp.toPx())
            val rope = size.width * 0.2f
            drawLine(
                Yellow.copy(alpha = 0.7f), Offset(rope, top), Offset(rope, ground), 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
            )
            drawLine(Yellow, Offset(rope - 7.dp.toPx(), top), Offset(rope + 7.dp.toPx(), top), 3.dp.toPx(), StrokeCap.Round)
        }
        // From standing on the ground to hanging just below the top of the rope.
        Box(Modifier.matchParentSize().padding(top = 10.dp, bottom = 8.dp), BiasAlignment(-0.83f, 1 - 2 * height)) {
            Banana(Mood.Grinning, Modifier.width(32.dp))
        }
    }
}

private val Stars = listOf(0.08f to 0.1f, 0.4f to 0.07f, 0.52f to 0.24f, 0.9f to 0.12f, 0.36f to 0.42f, 0.93f to 0.36f)

/** Every peak in order. The ones still ahead are greyed out. */
@Composable
private fun Peaks(climb: Climb, units: Units) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 10.dp, end = 10.dp, top = 14.dp)) {
        for (peak in Peak.entries) {
            val isTopped = peak in climb.topped
            val distance = formatDistance(peak.meters, units).toString()
            Column(
                Modifier.width(70.dp).clearAndSetSemantics {
                    contentDescription = "${peak.shortName}, $distance" + if (isTopped) ", climbed" else ""
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Canvas(
                    Modifier
                        .size(48.dp)
                        .alpha(if (isTopped) 1f else 0.45f)
                        .background(if (isTopped) Yellow else Locked, CircleShape),
                ) { peak(peak, Offset(size.width / 2, size.height * 0.81f), size.height * 0.62f, 1.5.dp.toPx()) }
                Text(peak.shortName, color = Color.White, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1)
                Text(distance, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
        }
    }
}
