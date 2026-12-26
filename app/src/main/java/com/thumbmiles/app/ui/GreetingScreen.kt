package com.thumbmiles.app.ui

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.facts.MinuteLimits
import com.thumbmiles.app.facts.ReelLimits
import com.thumbmiles.app.facts.formatMinutes
import com.thumbmiles.app.overlay.SmilingFruit
import com.thumbmiles.app.overlay.WORDS_MS
import com.thumbmiles.app.overlay.rememberBlink
import com.thumbmiles.app.overlay.rememberClock
import com.thumbmiles.app.overlay.riseIn

private const val READY_MS = WORDS_MS + 900f

/**
 * The first thing anyone sees: a banana peels open to say hello, then asks for one daily limit, in reels
 * or in time spent on them. [onDone] gets the chosen limit, with 0 for the other one.
 */
@Composable
fun GreetingScreen(settings: Settings, onDone: (reelLimit: Int, minuteLimit: Int) -> Unit, onClose: (() -> Unit)?) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    var isTime by rememberSaveable { mutableStateOf(settings.reelLimit == 0 && settings.minuteLimit > 0) }
    var reels by rememberSaveable { mutableIntStateOf(settings.reelLimit.takeIf { it > 0 } ?: 50) }
    var minutes by rememberSaveable { mutableIntStateOf(settings.minuteLimit.takeIf { it > 0 } ?: 30) }

    val canMove = remember { ValueAnimator.areAnimatorsEnabled() }
    val clock = rememberClock(READY_MS, canMove)
    val eyes = rememberBlink(canMove)
    val isReady by remember { derivedStateOf { clock.floatValue >= READY_MS } }

    // Only the replay from Settings can be left without choosing.
    BackHandler(enabled = isAsking || onClose != null) { if (isAsking) isAsking = false else onClose?.invoke() }

    Box(Modifier.fillMaxSize().background(Yellow).navigationBarsPadding().pointerInput(Unit) {}) {
        SmilingFruit(
            clock, eyes,
            words = {
                Step(isAsking, Modifier.riseIn(clock, WORDS_MS - 100)) { isQuestion ->
                    if (isQuestion) {
                        LimitQuestion(isTime, reels, minutes, { isTime = it }, { reels = it }, { minutes = it })
                    } else {
                        Hello()
                    }
                }
            },
            buttons = {
                Column(Modifier.riseIn(clock, WORDS_MS + 350), horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(
                        onClick = {
                            when {
                                !isAsking -> isAsking = true
                                isTime -> onDone(0, minutes)
                                else -> onDone(reels, 0)
                            }
                        },
                        enabled = isReady,
                        modifier = Modifier.fillMaxWidth().height(60.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Ink,
                            contentColor = Yellow,
                            disabledContainerColor = Ink,
                            disabledContentColor = Yellow,
                        ),
                    ) { Text(if (isAsking) "That's my limit" else "Nice to meet you", fontWeight = FontWeight.Medium, fontSize = 18.sp) }
                    // Keeps its room on the first step, so the button above doesn't move.
                    TextButton(
                        onClick = { isAsking = false },
                        enabled = isAsking,
                        modifier = Modifier.height(52.dp).alpha(if (isAsking) 1f else 0f),
                        colors = ButtonDefaults.textButtonColors(contentColor = Ink),
                    ) { Text("Back", fontSize = 16.sp) }
                }
            },
        )
    }
}

@Composable
private fun Step(isAsking: Boolean, modifier: Modifier, content: @Composable (Boolean) -> Unit) = AnimatedContent(
    targetState = isAsking,
    modifier = modifier.fillMaxWidth(),
    transitionSpec = {
        (slideInVertically { it / 4 } + fadeIn()) togetherWith (slideOutVertically { -it / 4 } + fadeOut())
    },
    contentAlignment = Alignment.Center,
    label = "greeting",
) { isQuestion ->
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content(isQuestion) }
}

@Composable
private fun Hello() {
    Title("Hello! I'm your thumb's new best friend.")
    Detail("I'll count your reels while you scroll, and pop up when it's time for a break.")
}

@Composable
private fun LimitQuestion(
    isTime: Boolean,
    reels: Int,
    minutes: Int,
    onKind: (isTime: Boolean) -> Unit,
    onReels: (Int) -> Unit,
    onMinutes: (Int) -> Unit,
) {
    Title("How much is enough for one day?")
    Row(Modifier.background(Ink.copy(alpha = 0.08f), CircleShape).padding(4.dp).selectableGroup()) {
        for ((label, time) in listOf("Reels" to false, "Time" to true)) {
            val isPicked = time == isTime
            Text(
                label,
                Modifier
                    .clip(CircleShape)
                    .selectable(isPicked, role = Role.RadioButton) { onKind(time) }
                    .background(if (isPicked) Ink else Ink.copy(alpha = 0f))
                    .padding(horizontal = 26.dp, vertical = 12.dp),
                color = if (isPicked) Yellow else Ink,
                fontSize = 15.sp,
            )
        }
    }
    val choices = if (isTime) MinuteLimits else ReelLimits
    val current = if (isTime) minutes else reels
    val onPick = if (isTime) onMinutes else onReels
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundButton("−", "Less", choices.lastOrNull { it < current }, onPick)
        Text(
            if (isTime) formatMinutes(minutes) else "$reels",
            Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            color = Ink,
            // "1 h 30 min" needs more room than "500".
            fontSize = if (isTime) 28.sp else 44.sp,
            lineHeight = 50.sp,
            letterSpacing = (-1).sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        RoundButton("+", "More", choices.firstOrNull { it > current }, onPick)
    }
    Detail(if (isTime) "of time on reels a day" else "reels a day")
}

@Composable
private fun RoundButton(symbol: String, label: String, target: Int?, onPick: (Int) -> Unit) = Box(
    Modifier
        .size(52.dp)
        .alpha(if (target == null) 0.25f else 1f)
        .clip(CircleShape)
        .background(Ink)
        .clickable(enabled = target != null, role = Role.Button) { target?.let(onPick) }
        .semantics { contentDescription = label },
    contentAlignment = Alignment.Center,
) { Text(symbol, color = Yellow, fontSize = 26.sp, lineHeight = 26.sp) }

@Composable
private fun Title(text: String) =
    Text(text, color = Ink, fontSize = 25.sp, lineHeight = 31.sp, letterSpacing = (-0.5).sp, textAlign = TextAlign.Center)

@Composable
private fun Detail(text: String) =
    Text(text, color = Ink, fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
