package com.thumbmiles.app.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.thumbmiles.app.data.COUNTER_SIZES
import com.thumbmiles.app.data.CounterSpot
import com.thumbmiles.app.ui.Ink
import com.thumbmiles.app.ui.Yellow
import kotlin.math.roundToInt

/** Shrinks its content evenly when it is wider than the space, instead of squashing the text. */
private fun Modifier.shrinkToWidth() = layout { measurable, constraints ->
    val content = measurable.measure(Constraints())
    val scale = if (constraints.hasBoundedWidth) minOf(1f, constraints.maxWidth / content.width.toFloat()) else 1f
    layout((content.width * scale).roundToInt(), (content.height * scale).roundToInt()) {
        content.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

/** The counter at [percent] of its normal size, or as wide as fits. Laid out at that size, so it stays sharp. */
@Composable
fun SizedCounter(state: CounterState, percent: Int, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    // The phone's own font size: the text size chosen in Settings is for the app's screens only.
    val fontScale = LocalConfiguration.current.fontScale
    CompositionLocalProvider(
        LocalDensity provides Density(density.density * percent / 100f, fontScale),
    ) {
        Box(modifier.shrinkToWidth()) { FloatingCounter(state) }
    }
}

/** The counter, with a size slider next to it once it has been tapped. */
@Composable
fun EditableCounter(
    state: CounterState,
    percent: Int,
    spot: CounterSpot,
    isEditing: Boolean,
    onResize: (Int) -> Unit,
    onOpenApp: () -> Unit,
    onDone: () -> Unit,
    onControlsMoved: (Rect) -> Unit,
) {
    val alignment = when (spot.column) {
        0 -> Alignment.Start
        1 -> Alignment.CenterHorizontally
        else -> Alignment.End
    }
    Column(horizontalAlignment = alignment) {
        // On whichever side has room, so the counter itself stays where it was.
        val isAbove = spot.row == 2
        val controls = @Composable {
            CounterControls(
                percent, onResize, onOpenApp, onDone,
                Modifier.onGloballyPositioned { onControlsMoved(it.boundsInWindow()) },
            )
        }
        if (isEditing && isAbove) controls()
        SizedCounter(
            state,
            percent,
            if (isEditing) Modifier.border(3.dp, Yellow, CircleShape) else Modifier,
        )
        if (isEditing && !isAbove) controls()
    }
}

@Composable
private fun CounterControls(
    percent: Int,
    onResize: (Int) -> Unit,
    onOpenApp: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier
            .padding(6.dp)
            .width(260.dp)
            .background(Ink, RoundedCornerShape(28.dp))
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Size", color = Yellow, fontWeight = FontWeight.Bold)
            Text("$percent%", color = Yellow)
        }
        SizeSlider(percent, onResize, onInk = true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val colors = ButtonDefaults.textButtonColors(contentColor = Yellow)
            TextButton(onClick = onOpenApp, colors = colors) { Text("Open app") }
            TextButton(onClick = onDone, colors = colors) { Text("Done") }
        }
    }
}

@Composable
fun SizeSlider(percent: Int, onResize: (Int) -> Unit, onInk: Boolean, modifier: Modifier = Modifier) {
    Slider(
        value = percent.toFloat(),
        onValueChange = { onResize((it / 5).roundToInt() * 5) },
        modifier = modifier.semantics { contentDescription = "Counter size" },
        valueRange = COUNTER_SIZES.first.toFloat()..COUNTER_SIZES.last.toFloat(),
        colors = if (onInk) {
            SliderDefaults.colors(
                thumbColor = Yellow,
                activeTrackColor = Yellow,
                inactiveTrackColor = Yellow.copy(alpha = 0.25f),
            )
        } else {
            SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        },
    )
}
