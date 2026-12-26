package com.thumbmiles.app.ui

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thumbmiles.app.data.CounterSpot
import com.thumbmiles.app.data.DEFAULT_COUNTER_PERCENT
import com.thumbmiles.app.data.DEFAULT_COUNTER_SPOT
import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.facts.Goal
import com.thumbmiles.app.facts.MeterLimits
import com.thumbmiles.app.facts.MinuteLimits
import com.thumbmiles.app.facts.ReelLimits
import com.thumbmiles.app.facts.Reminder
import com.thumbmiles.app.facts.ReminderKind
import com.thumbmiles.app.facts.Units
import com.thumbmiles.app.facts.formatDistance
import com.thumbmiles.app.facts.goal
import com.thumbmiles.app.facts.goalLimit
import com.thumbmiles.app.facts.limitFor
import com.thumbmiles.app.overlay.CounterState
import com.thumbmiles.app.overlay.SizeSlider
import com.thumbmiles.app.overlay.SizedCounter

private val CheckInSteps = listOf(5, 10, 15, 20, 25, 30, 40, 50)
private val TextSizes = listOf(80, 90, 100, 110, 120, 130)

@Composable
fun SettingsPage(
    settings: Settings,
    isTracking: Boolean,
    canSwitchItself: Boolean,
    onSwitch: (Boolean) -> Unit,
    onChange: ((Settings) -> Settings) -> Unit,
    onPreview: (Reminder) -> Unit,
    onGreeting: () -> Unit,
    onTurnOn: () -> Unit,
    onPause: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onDeleteHistory: () -> Unit,
) {
    var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = PageEnd),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        if (!isTracking) {
            Button(onClick = onTurnOn, Modifier.fillMaxWidth()) { Text(if (settings.pausedFor != null) "Turn Blinky back on" else "Turn on tracking") }
        }

        Section("How much is enough?") {
            GoalCard(settings, onChange)
        }

        Section("Check in on me") {
            Card {
                Toggle("Reel check-ins", "A smiling banana asks if it's worth your time.", settings.showCheckIns) { on ->
                    onChange { it.copy(showCheckIns = on) }
                }
                if (settings.showCheckIns) {
                    Stepper(
                        "Every",
                        "${settings.checkInEvery} reels",
                        CheckInSteps,
                        settings.checkInEvery,
                        "Check in more often",
                        "Check in less often",
                    ) { step -> onChange { it.copy(checkInEvery = step) } }
                }
                Divider()
                Toggle("Limit pop-up", "Interrupts you each time you use up a full limit.", settings.showReminders) { on ->
                    onChange { it.copy(showReminders = on) }
                }
                Divider()
                Toggle(
                    "Piano note",
                    "Plays once with each pop-up, unless your phone is on silent or vibrate.",
                    settings.playNote,
                ) { on -> onChange { it.copy(playNote = on) } }
            }
        }

        Section("On top of other apps") {
            Card {
                Toggle("Floating counter", "Shows while you scroll apps like Instagram, YouTube and X.", settings.showCounter) { on ->
                    onChange { it.copy(showCounter = on) }
                }
                if (settings.showCounter) {
                    Divider()
                    DefaultCounterRow(settings.isCounterDefault) { onChange { it.withDefaultCounter() } }
                    Divider()
                    CounterPlacer(settings) { spot ->
                        onChange { it.copy(counterSpot = spot, counterOffsetX = 0, counterOffsetY = 0) }
                    }
                    Divider()
                    CounterSizer(settings) { percent -> onChange { it.copy(counterPercent = percent) } }
                }
            }
        }

        Section("Bank and ID apps") {
            if (canSwitchItself) {
                Card {
                    Toggle(
                        "Blinky",
                        "On inside apps like Instagram. Off in your bank and everywhere else.",
                        isTracking,
                        onSwitch,
                    )
                }
            } else {
                PauseSettings(settings, isTracking, onChange, onPause)
            }
        }

        Section("Text size") {
            Card {
                Stepper("Size", "${settings.textPercent}%", TextSizes, settings.textPercent, "Smaller text", "Larger text") { size ->
                    onChange { it.copy(textPercent = size) }
                }
            }
        }

        Section("See them now") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PreviewButton("Check-in", Modifier.weight(1f)) {
                    onPreview(Reminder(ReminderKind.CheckIn, settings.checkInEvery, timesReached = 1))
                }
                val kind = if (settings.reelLimit > 0 || settings.minuteLimit == 0) ReminderKind.ReelLimit else ReminderKind.TimeLimit
                PreviewButton(if (kind == ReminderKind.ReelLimit) "Reel limit" else "Time limit", Modifier.weight(1f)) {
                    onPreview(Reminder(kind, limitFor(kind, settings).orExample(50), timesReached = 1))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PreviewButton("Distance limit", Modifier.weight(1f)) {
                    onPreview(Reminder(ReminderKind.DistanceLimit, settings.meterLimit.orExample(100), timesReached = 1))
                }
                PreviewButton("Greeting", Modifier.weight(1f), onGreeting)
            }
        }

        Section("Measuring") {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val choices = listOf(Units.Imperial to "Feet and miles", Units.Metric to "Meters and km")
                choices.forEachIndexed { index, (units, label) ->
                    SegmentedButton(
                        selected = settings.units == units,
                        onClick = { onChange { it.copy(units = units) } },
                        shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                        icon = {},
                    ) { Text(label, maxLines = 1) }
                }
            }
            Card {
                Toggle(
                    "Count sideways scrolling",
                    "Adds photo carousels, tabs and home screen swipes from now on.",
                    settings.includeSideways,
                ) { on -> onChange { it.copy(includeSideways = on) } }
                Divider()
                Stepper(
                    "Distance limit",
                    if (settings.meterLimit > 0) formatDistance(settings.meterLimit.toDouble(), settings.units).toString() else "Off",
                    listOf(0) + MeterLimits,
                    settings.meterLimit,
                    "Lower the distance limit",
                    "Raise the distance limit",
                ) { limit -> onChange { it.copy(meterLimit = limit) } }
            }
            Quiet(
                if (canSwitchItself) {
                    "Distance is measured in apps made for scrolling, because Blinky is off everywhere else."
                } else {
                    "Chats, menus and other apps add distance too, but the counter stays hidden over them."
                },
            )
            Quiet(
                "Reels are counted when TikTok, Instagram, YouTube, Facebook or Snapchat moves by one " +
                    "full-screen item. Going back to one you've already seen doesn't count. It's an " +
                    "estimate, because Blinky can't see your screen.",
            )
        }

        Section("Your data") {
            Card {
                if (isTracking && !canSwitchItself) {
                    ActionRow("Turn tracking off in Android settings", MaterialTheme.colorScheme.onSurface, onOpenAccessibility)
                    Divider()
                }
                ActionRow("Delete history", MaterialTheme.colorScheme.error) { isConfirmingDelete = true }
            }
            Quiet("Only daily totals are saved, and only on this phone. Blinky has no internet access.")
            Quiet("Version ${LocalContext.current.versionName()}")
        }
    }

    if (isConfirmingDelete) {
        AlertDialog(
            onDismissRequest = { isConfirmingDelete = false },
            title = { Text("Delete all history?") },
            text = { Text("This removes every distance, reel count, sitting and time. You can't undo it.") },
            confirmButton = {
                TextButton(onClick = {
                    isConfirmingDelete = false
                    onDeleteHistory()
                }) { Text("Delete history", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmingDelete = false }) { Text("Keep it") }
            },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        content()
    }
}

/** Related settings share one card, with a thin line between them. */
@Composable
internal fun Card(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 4.dp),
        content = content,
    )
}

@Composable
internal fun Divider() = HorizontalDivider(
    Modifier.padding(horizontal = 16.dp),
    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
)

@Composable
internal fun ActionRow(label: String, color: Color, onClick: () -> Unit) {
    Text(
        label,
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        color = color,
        fontWeight = FontWeight.SemiBold,
    )
}

/** One daily limit, in reels or in minutes spent on them. Switching back brings back the last number. */
@Composable
private fun GoalCard(settings: Settings, onChange: ((Settings) -> Settings) -> Unit) {
    var lastReels by rememberSaveable { mutableIntStateOf(50) }
    var lastMinutes by rememberSaveable { mutableIntStateOf(30) }
    val goal = settings.goal
    val limit = settings.goalLimit
    val choices = if (goal == Goal.Reels) ReelLimits else MinuteLimits
    fun pick(next: Int) = onChange { if (goal == Goal.Reels) it.copy(reelLimit = next) else it.copy(minuteLimit = next) }

    Card {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.background(MaterialTheme.colorScheme.background, CircleShape).padding(3.dp).selectableGroup()) {
                for ((choice, label) in listOf(Goal.Reels to "Reels", Goal.Time to "Time")) {
                    val isChosen = choice == goal
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(if (isChosen) panelColor else Color.Transparent)
                            .selectable(isChosen, role = Role.RadioButton) {
                                if (isChosen) return@selectable
                                if (goal == Goal.Reels) lastReels = limit else lastMinutes = limit
                                onChange {
                                    if (choice == Goal.Reels) it.copy(reelLimit = lastReels, minuteLimit = 0) else it.copy(reelLimit = 0, minuteLimit = lastMinutes)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            color = if (isChosen) Yellow else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepButton("−", "Lower the limit", choices.lastOrNull { it < limit }, ::pick, 56.dp)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(
                        limit,
                        transitionSpec = {
                            val direction = if (targetState > initialState) 1 else -1
                            (slideInVertically { it / 2 * direction } + fadeIn()) togetherWith (slideOutVertically { -it / 2 * direction } + fadeOut())
                        },
                        contentAlignment = Alignment.Center,
                        label = "limit",
                    ) { Text("$it", style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp, lineHeight = 46.sp)) }
                    Quiet(if (goal == Goal.Reels) "reels a day" else "minutes of reels a day")
                }
                StepButton("+", "Raise the limit", choices.firstOrNull { it > limit }, ::pick, 56.dp)
            }
        }
    }
}

/** Puts the counter back where it started, at its usual size. */
@Composable
private fun DefaultCounterRow(isInUse: Boolean, onUse: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Default", fontWeight = FontWeight.SemiBold)
            Quiet("${DEFAULT_COUNTER_SPOT.label}, $DEFAULT_COUNTER_PERCENT% size")
        }
        Button(
            onClick = onUse,
            enabled = !isInUse,
            colors = ButtonDefaults.buttonColors(containerColor = Yellow, contentColor = Ink),
        ) { Text(if (isInUse) "In use" else "Use default") }
    }
}

/** A small phone with a tappable place for the counter along each edge. */
@Composable
private fun CounterPlacer(settings: Settings, onPick: (CounterSpot) -> Unit) {
    val isDragged = settings.counterOffsetX != 0 || settings.counterOffsetY != 0
    val outline = MaterialTheme.colorScheme.onSurface
    val chosen = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .width(124.dp)
                .aspectRatio(0.78f)
                .border(2.5.dp, outline, RoundedCornerShape(18.dp))
                .padding(6.dp),
        ) {
            for (row in 0..2) {
                Row(Modifier.weight(1f)) {
                    for (column in 0..2) {
                        val spot = CounterSpot.entries.find { it.row == row && it.column == column }
                        if (spot == null) {
                            Box(Modifier.weight(1f))
                            continue
                        }
                        val isSelected = spot == settings.counterSpot && !isDragged
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .selectable(isSelected, role = Role.RadioButton) { onPick(spot) }
                                .semantics { contentDescription = "Counter at the ${spot.label.lowercase()}" }
                                .padding(4.dp),
                            contentAlignment = SpotAlignments[row][column],
                        ) {
                            Box(
                                Modifier
                                    .size(width = 26.dp, height = 10.dp)
                                    .background(if (isSelected) chosen else outline.copy(alpha = 0.22f), CircleShape),
                            )
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Position", fontWeight = FontWeight.SemiBold)
            Text(
                if (isDragged) "Where you dragged it" else settings.counterSpot.label,
                style = MaterialTheme.typography.titleMedium,
            )
            Quiet(
                if (isDragged) {
                    "Tap a spot to snap it back to an edge."
                } else {
                    "Tap a spot, or drag the counter itself. It stays where you leave it."
                },
            )
        }
    }
}

/** Tapping the counter itself while scrolling brings up the same slider. */
@Composable
private fun CounterSizer(settings: Settings, onResize: (Int) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Tall enough for the biggest size, so nothing below jumps around.
        Box(Modifier.height(120.dp), contentAlignment = Alignment.Center) {
            SizedCounter(CounterState(meters = 42.0, reels = 12, streak = 5, units = settings.units), settings.counterPercent)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Size", fontWeight = FontWeight.SemiBold)
            Text("${settings.counterPercent}%")
        }
        SizeSlider(settings.counterPercent, onResize, onInk = false)
        Quiet("You can also tap the counter while scrolling to resize it there.")
    }
}

private fun Context.versionName() = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

private val SpotAlignments = listOf(
    listOf(Alignment.TopStart, Alignment.TopCenter, Alignment.TopEnd),
    listOf(Alignment.CenterStart, Alignment.Center, Alignment.CenterEnd),
    listOf(Alignment.BottomStart, Alignment.BottomCenter, Alignment.BottomEnd),
)

/** Something to show in a preview when the limit itself is off. */
private fun Int.orExample(example: Int) = if (this > 0) this else example

@Composable
private fun Stepper(
    name: String,
    value: String,
    choices: List<Int>,
    current: Int,
    lowerLabel: String,
    raiseLabel: String,
    onPick: (Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        StepButton("−", lowerLabel, choices.lastOrNull { it < current }, onPick)
        Text(
            value,
            Modifier.widthIn(min = 68.dp),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        StepButton("+", raiseLabel, choices.firstOrNull { it > current }, onPick)
    }
}

/** Looks smaller than the area around it that can be tapped. */
@Composable
private fun StepButton(symbol: String, description: String, target: Int?, onPick: (Int) -> Unit, diameter: Dp = 48.dp) {
    val isEnabled = target != null
    // Dark panels nearly match the card behind them in dark mode, so go a shade lighter there.
    val enabledColor = if (panelColor == Ink) Ink else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    Box(
        Modifier
            .size(diameter)
            .clip(CircleShape)
            .clickable(enabled = isEnabled, role = Role.Button) { target?.let(onPick) }
            .semantics { contentDescription = description }
            .padding(7.dp)
            .background(if (isEnabled) enabledColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val color = if (isEnabled) Yellow else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        // Sized in dp, so the sign always fits its circle.
        val size = with(LocalDensity.current) { 18.dp.toSp() }
        Text(symbol, color = color, fontSize = size, lineHeight = size, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PreviewButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = panelColor, contentColor = Yellow),
    ) { Text(label, maxLines = 1) }
}

@Composable
internal fun Toggle(title: String, detail: String?, isOn: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(isOn, role = Role.Switch, onValueChange = onToggle)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (detail != null) Quiet(detail)
        }
        Switch(
            checked = isOn,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = Yellow, checkedThumbColor = Ink, checkedBorderColor = Ink),
        )
    }
}

@Composable
internal fun Quiet(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}
