package com.thumbmiles.app.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thumbmiles.app.facts.Reminder
import com.thumbmiles.app.facts.comparisonsFor
import com.thumbmiles.app.ui.Banana
import com.thumbmiles.app.ui.Ink
import com.thumbmiles.app.ui.Lexend
import com.thumbmiles.app.ui.Mood
import com.thumbmiles.app.ui.Yellow
import kotlinx.coroutines.delay

/** Interrupts scrolling when the distance limit is used up. */
@Composable
fun LimitReminder(reminder: Reminder, onStop: () -> Unit, onKeepGoing: () -> Unit) {
    val drop = remember { Animatable(1f) }
    // A thumb mid-swipe shouldn't press a button that has only just appeared.
    var isReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        drop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
    }
    LaunchedEffect(Unit) {
        delay(700)
        isReady = true
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = (1 - drop.value).coerceIn(0f, 1f) }
            .background(Ink.copy(alpha = 0.6f))
            .pointerInput(Unit) {},
    )
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.widthIn(max = 420.dp).graphicsLayer {
                translationY = -size.height * 1.6f * drop.value
                rotationZ = -10f * drop.value
            },
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .padding(top = 92.dp)
                    .fillMaxWidth()
                    .background(Yellow, RoundedCornerShape(40.dp))
                    .padding(start = 24.dp, end = 24.dp, top = 76.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    "${reminder.amount} m",
                    color = Ink,
                    fontFamily = Lexend,
                    fontWeight = FontWeight.Black,
                    fontSize = 64.sp,
                    lineHeight = 68.sp,
                    letterSpacing = (-3).sp,
                )
                Text(message(reminder), color = Ink, fontSize = 17.sp, lineHeight = 25.sp)
                Button(
                    onClick = onStop,
                    enabled = isReady,
                    modifier = Modifier.padding(top = 16.dp).fillMaxWidth().height(60.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Ink,
                        contentColor = Color.White,
                        disabledContainerColor = Ink,
                        disabledContentColor = Color.White,
                    ),
                ) { Text("Take a break", fontWeight = FontWeight.Medium, fontSize = 18.sp) }
                TextButton(
                    onClick = onKeepGoing,
                    enabled = isReady,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Ink, disabledContentColor = Ink),
                ) { Text("Keep scrolling", fontSize = 16.sp) }
            }
            Banana(
                Mood.Alarmed,
                Modifier.width(150.dp).offset(x = 6.dp),
            )
        }
    }
}

private fun message(reminder: Reminder): String =
    "Scrolled today. That's ${comparisonsFor(reminder.amount.toDouble()).first()}."
