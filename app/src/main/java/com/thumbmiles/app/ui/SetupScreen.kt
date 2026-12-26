package com.thumbmiles.app.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thumbmiles.app.facts.Units

/** Explains what tracking collects before sending anyone to the accessibility settings. */
@Composable
fun SetupScreen(
    units: Units,
    canSwitchItself: Boolean,
    onAgree: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onNotNow: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            Modifier.background(Yellow).statusBarsPadding().padding(start = 24.dp, end = 20.dp, top = 28.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "How far does your thumb go?",
                Modifier.weight(1f),
                color = Ink,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.5).sp,
            )
            Banana(Mood.Happy, Modifier.width(92.dp))
        }
        TapeMeasure(meters = { 0.18 }, units = units, Modifier.background(Yellow))
        Column(
            Modifier
                .fillMaxWidth()
                // Yellow shows only behind the rounded corners.
                .drawBehind { drawRect(Yellow, size = Size(size.width, 32.dp.toPx())) }
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Blinky uses Android's accessibility service to notice when any app scrolls, and to " +
                    "show your counter and reminders on top of other apps. It works even when Blinky " +
                    "is closed.",
            )
            Text(
                "It collects how far things moved, which app moved or opened, and how long the screen was on. It " +
                    "can't read your screen or what you type. Only daily totals are saved, and they never " +
                    "leave your phone.",
            )
            Text(
                if (canSwitchItself) {
                    "Blinky looks after its own switch. It's only on inside apps like Instagram and YouTube, so it's " +
                        "already off when you open your bank."
                } else {
                    "Some bank and ID apps won't open while a service like this is on. Blinky switches itself off " +
                        "when it notices one, and reminds you to turn it back on."
                },
            )
            if (!canSwitchItself) Text("On the next screen, choose Blinky and switch it on.")
            Button(onClick = if (canSwitchItself) onAgree else onOpenAccessibility, Modifier.fillMaxWidth().height(54.dp)) {
                Text(if (canSwitchItself) "Agree and start" else "Agree and open settings", fontSize = 15.sp)
            }
            TextButton(onClick = onNotNow, Modifier.fillMaxWidth()) { Text("Not now") }

            if (!canSwitchItself && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Switch greyed out?", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Android blocks this for apps installed from a file. Try the switch once, then open " +
                            "App info, tap the three dots and choose Allow restricted settings.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = onOpenAppInfo) { Text("Open App info") }
                }
            }
        }
    }
}
