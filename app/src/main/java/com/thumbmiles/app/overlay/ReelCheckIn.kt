package com.thumbmiles.app.overlay

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thumbmiles.app.facts.Reminder
import com.thumbmiles.app.facts.ReminderKind
import com.thumbmiles.app.facts.formatMinutes
import com.thumbmiles.app.facts.nudgeFor
import com.thumbmiles.app.facts.quoteFor
import com.thumbmiles.app.ui.Ink
import com.thumbmiles.app.ui.Yellow
import kotlin.math.pow
import kotlinx.coroutines.delay

/** Shows whichever interruption [reminder] calls for, with a piano note. It stays until one of its buttons is pressed. */
@Composable
fun ReminderScreen(reminder: Reminder, playNote: Boolean, onStop: () -> Unit, onKeepGoing: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(reminder) { if (playNote) playPianoNote(context) }
    if (reminder.kind == ReminderKind.DistanceLimit) {
        LimitReminder(reminder, onStop, onKeepGoing)
    } else {
        ReelCheckIn(reminder, remember(reminder) { nextScene() }, onStop, onKeepGoing)
    }
}

/** When the banana has moved out of the way and the words start to arrive. */
internal const val WORDS_MS = 2_000f
private const val ENTER_MS = 380f
private const val READY_MS = WORDS_MS + 1_100f

/**
 * A smiling banana slides up over the reels, then opens to ask a question, or to bring a quote at the
 * reel or time limit. It slides away again once it's answered.
 */
@Composable
fun ReelCheckIn(reminder: Reminder, scene: BananaScene, onStop: () -> Unit, onKeepGoing: () -> Unit) {
    val canMove = remember { ValueAnimator.areAnimatorsEnabled() }
    val clock = rememberClock(READY_MS, canMove)
    val eyes = rememberBlink(canMove)
    val leaving = remember { Animatable(0f) }
    var answer by remember { mutableStateOf<(() -> Unit)?>(null) }
    // The buttons only work once everything has settled, so a thumb in mid-swipe can't press them by accident.
    val isReady by remember { derivedStateOf { clock.floatValue >= READY_MS && answer == null } }

    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    LaunchedEffect(answer) {
        val act = answer ?: return@LaunchedEffect
        leaving.animateTo(1f, tween(420))
        act()
    }

    val words = @Composable { look: Look -> Words(reminder, clock, look) }
    val buttons = @Composable {
        Buttons(isReady, clock, onStop = { answer = onStop }, onKeepGoing = { answer = onKeepGoing })
    }
    Box(Modifier.fillMaxSize().pointerInput(Unit) {}) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                translationY = size.height * (1 - easeOut(phase(clock.floatValue, 0f, ENTER_MS)) + leaving.value)
            },
        ) {
            when (scene) {
                BananaScene.SmilingFruit -> SmilingFruit(clock, eyes, words, buttons)
                BananaScene.BigGrin -> BigGrin(clock, eyes, words, buttons)
                BananaScene.Bunch -> Bunch(clock, eyes, words, buttons)
            }
        }
    }
}

/** How a scene wants its words and buttons to look. */
internal class Look(
    val title: Color = Ink,
    val text: Color = Ink,
    val badge: Color = Ink,
    val onBadge: Color = Yellow,
    val isCentered: Boolean = true,
    val titleSize: Int = 32,
    val quoteSize: Int = 24,
)

@Composable
private fun Words(reminder: Reminder, clock: FloatState, look: Look) {
    val align = if (look.isCentered) TextAlign.Center else TextAlign.Start
    Text(
        if (reminder.kind == ReminderKind.TimeLimit) {
            "${formatMinutes(reminder.amount)} of reels today"
        } else {
            "${reminder.amount} reels today"
        },
        Modifier
            .riseIn(clock, WORDS_MS - 100)
            .background(look.badge, RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 6.dp),
        color = look.onBadge,
        fontSize = 15.sp,
    )
    if (reminder.kind != ReminderKind.CheckIn) {
        val quote = remember(reminder) { quoteFor(reminder) }
        Title("“${quote.text}”", look, look.quoteSize, Modifier.riseIn(clock, WORDS_MS + 80))
        Text(
            quote.author,
            Modifier.riseIn(clock, WORDS_MS + 260),
            color = look.text,
            fontSize = 15.sp,
            textAlign = align,
        )
        Detail(
            if (reminder.timesReached == 1) {
                "That's your limit for today. Is one more worth it?"
            } else {
                "That's ${reminder.timesReached} times your limit for today."
            },
            look,
            Modifier.riseIn(clock, WORDS_MS + 420),
        )
    } else {
        val nudge = remember(reminder) { nudgeFor(reminder) }
        Title(nudge.question, look, look.titleSize, Modifier.riseIn(clock, WORDS_MS + 80))
        Detail(nudge.suggestion, look, Modifier.riseIn(clock, WORDS_MS + 260))
    }
}

@Composable
private fun Title(text: String, look: Look, size: Int, modifier: Modifier) = Text(
    text,
    modifier,
    color = look.title,
    fontWeight = FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = (size * 1.2f).sp,
    letterSpacing = (-0.02f * size).sp,
    textAlign = if (look.isCentered) TextAlign.Center else TextAlign.Start,
)

@Composable
private fun Detail(text: String, look: Look, modifier: Modifier) = Text(
    text,
    modifier,
    color = look.text,
    fontSize = 16.sp,
    lineHeight = 23.sp,
    textAlign = if (look.isCentered) TextAlign.Center else TextAlign.Start,
)

@Composable
private fun Buttons(isReady: Boolean, clock: FloatState, onStop: () -> Unit, onKeepGoing: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().riseIn(clock, WORDS_MS + 550),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(
            onClick = onStop,
            enabled = isReady,
            modifier = Modifier.fillMaxWidth().height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Ink,
                contentColor = Yellow,
                disabledContainerColor = Ink,
                disabledContentColor = Yellow,
            ),
        ) { Text("Take a break", fontWeight = FontWeight.Medium, fontSize = 18.sp) }
        TextButton(
            onClick = onKeepGoing,
            enabled = isReady,
            modifier = Modifier.height(52.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = Ink, disabledContentColor = Ink),
        ) { Text("Keep scrolling", fontSize = 16.sp) }
    }
}

/** Holds a scene's words, centred in whatever room is left, and scrolling if large text needs more. */
@Composable
internal fun WordColumn(modifier: Modifier, look: Look, content: @Composable () -> Unit) = Column(
    modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    horizontalAlignment = if (look.isCentered) Alignment.CenterHorizontally else Alignment.Start,
) { content() }

/**
 * Milliseconds since the start, stopping at [endMs]. When the phone's animations are turned off it
 * starts at the end, so the question appears without any movement.
 */
@Composable
internal fun rememberClock(endMs: Float, canMove: Boolean): FloatState {
    val clock = remember { mutableFloatStateOf(if (canMove) 0f else endMs) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (clock.floatValue < endMs) {
            withFrameMillis { clock.floatValue = (it - start).toFloat().coerceAtMost(endMs) }
        }
    }
    return clock
}

/** How open the eyes are, from 0 to 1. They blink every few seconds for as long as the banana waits. */
@Composable
internal fun rememberBlink(canMove: Boolean): Animatable<Float, *> {
    val open = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        if (!canMove) return@LaunchedEffect
        delay(520)
        while (true) {
            open.animateTo(0.1f, tween(80))
            open.animateTo(1f, tween(130))
            delay(3_200)
        }
    }
    return open
}

internal fun Modifier.riseIn(clock: FloatState, startMs: Float) = graphicsLayer {
    val arrived = easeOut(phase(clock.floatValue, startMs, 480f))
    alpha = arrived
    translationY = (1 - arrived) * 56.dp.toPx()
}

internal fun phase(ms: Float, start: Float, length: Float) = ((ms - start) / length).coerceIn(0f, 1f)
internal fun easeOut(t: Float) = 1 - (1 - t).pow(3)
internal fun easeInOut(t: Float) = t * t * (3 - 2 * t)
