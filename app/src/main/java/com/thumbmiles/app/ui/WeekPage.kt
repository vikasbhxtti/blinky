package com.thumbmiles.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thumbmiles.app.data.AppTotal
import com.thumbmiles.app.data.DayTotal
import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.data.Stats
import com.thumbmiles.app.facts.amount
import com.thumbmiles.app.facts.formatDistance
import com.thumbmiles.app.facts.formatDuration
import com.thumbmiles.app.facts.goal
import com.thumbmiles.app.facts.goalLimit
import com.thumbmiles.app.facts.percentChange
import com.thumbmiles.app.facts.reelText
import com.thumbmiles.app.facts.ripeness
import com.thumbmiles.app.facts.text
import com.thumbmiles.app.facts.weekStart
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs

/** What the week starting on [start] is called, next to [thisWeek]. */
fun weekTitle(start: LocalDate, thisWeek: LocalDate, locale: Locale): String {
    val short = DateTimeFormatter.ofPattern("d MMM", locale)
    return when (start) {
        thisWeek -> "This week"
        thisWeek.minusWeeks(1) -> "Last week"
        else -> "${start.format(short)} to ${start.plusDays(6).format(short)}"
    }
}

/** Seven days side by side, starting with this week. The header shows a usual day. */
@Composable
fun WeekPage(
    stats: Stats,
    settings: Settings,
    start: LocalDate,
    onWeek: (LocalDate) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    loadApps: suspend (from: LocalDate, to: LocalDate) -> List<AppTotal>,
) {
    val days = (0L..6L).map { stats.on(start.plusDays(it)) }
    val recorded = days.filter { stats.recorded(it.day) != null }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = PageEnd),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        WeekCard(stats, settings, start, days, onWeek, onOpenDay)
        WeekTiles(recorded, settings)
        val apps by produceState<List<AppTotal>?>(null, start, stats) {
            value = loadApps(start, start.plusDays(6))
        }
        apps?.let { AppList(it, "Nothing was recorded that week.", settings.units) }
    }
}

@Composable
private fun WeekTiles(recorded: List<DayTotal>, settings: Settings) {
    val quiet = MaterialTheme.colorScheme.surfaceVariant
    val onQuiet = MaterialTheme.colorScheme.onSurface
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FigureTile(formatDuration(recorded.sumOf { it.reelMillis }), "on reels", panelColor, Yellow, Modifier.weight(1f))
            FigureTile(formatDuration(recorded.sumOf { it.screenMillis }), "screen time", quiet, onQuiet, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FigureTile(
                if (recorded.isEmpty()) "0" else "${recorded.count { ripeness(it, settings) < 1 }} of ${recorded.size}",
                "days under limit", quiet, onQuiet, Modifier.weight(1f),
            )
            FigureTile(reelText(recorded.maxOfOrNull { it.longestStreak } ?: 0), "longest sitting", quiet, onQuiet, Modifier.weight(1f))
        }
    }
}

/** Tap a banana to see its day. */
@Composable
private fun WeekCard(
    stats: Stats,
    settings: Settings,
    start: LocalDate,
    days: List<DayTotal>,
    onWeek: (LocalDate) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val today = stats.today.day
    val thisWeek = weekStart(today, WeekFields.of(locale).firstDayOfWeek)
    val firstWeek = weekStart(stats.days.firstOrNull()?.day ?: today, start.dayOfWeek)
    val latest = if (start == thisWeek) today else days.lastOrNull { stats.recorded(it.day) != null }?.day ?: start
    var picked by rememberSaveable(start, latest) { mutableStateOf(latest) }

    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Pages(
            weekTitle(start, thisWeek, locale),
            "week",
            onBack = { onWeek(start.minusWeeks(1)) }.takeIf { start > firstWeek },
            onForward = { onWeek(start.plusWeeks(1)) }.takeIf { start < thisWeek },
        )
        Bars(days, settings, today, picked) { picked = it }
        PickedDay(stats.on(picked), stats.recorded(picked) != null, settings, onOpenDay)

        fun average(from: LocalDate) =
            (0L..6L).mapNotNull { stats.recorded(from.plusDays(it))?.amount(settings.goal) }.let { if (it.isEmpty()) null else it.average() }
        val change = average(start)?.let { now -> average(start.minusWeeks(1))?.let { percentChange(now, it) } }
        if (change != null) {
            Text(
                if (change == 0) "The same as the week before." else "${abs(change)}% ${if (change < 0) "less" else "more"} a day than the week before.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** The numbers behind one bar, and the way to the rest of them. */
@Composable
private fun PickedDay(day: DayTotal, isRecorded: Boolean, settings: Settings, onOpen: (LocalDate) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(day.day.format(DateTimeFormatter.ofPattern("EEEE d MMM", locale)), style = MaterialTheme.typography.titleMedium)
            Text(
                if (isRecorded) "${reelText(day.reels)}, ${formatDuration(day.reelMillis)}, ${formatDistance(day.meters, settings.units)}" else "Nothing recorded",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        TextButton(onClick = { onOpen(day.day) }) { Text("See the day") }
    }
}

private val ChartHeight = 176.dp
private val BananaWidth = 30.dp

/** How much of a banana stands above its bar. */
private val BananaRise = 24.dp

/** Each day's bar with its banana on top. The dashed line is the limit, left out when it would flatten every bar. */
@Composable
private fun Bars(days: List<DayTotal>, settings: Settings, today: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val goal = settings.goal
    val limit = settings.goalLimit
    val most = days.maxOf { it.amount(goal) }
    val isLimitInView = limit > 0 && (most == 0 || limit <= most * 3)
    val top = (if (isLimitInView) maxOf(most.toFloat(), limit * 1.08f) else most.toFloat()).coerceAtLeast(1f)
    val limitColor = MaterialTheme.colorScheme.onSurface
    val barRoom = ChartHeight - BananaRise - 12.dp

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.fillMaxWidth().height(ChartHeight)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (day in days) {
                    val amount = day.amount(goal)
                    val isSelected = day.day == selected
                    val height by animateFloatAsState(amount / top, spring(dampingRatio = 0.62f, stiffness = 220f), label = "bar")
                    val lift by animateFloatAsState(if (isSelected) 1f else 0f, spring(dampingRatio = 0.4f, stiffness = 400f), label = "lift")
                    Box(
                        Modifier
                            .weight(1f)
                            .height(ChartHeight)
                            .selectable(isSelected, enabled = day.day <= today) { onSelect(day.day) }
                            .semantics {
                                contentDescription = "${day.day.dayOfWeek.getDisplayName(TextStyle.FULL, locale)}, ${goal.text(amount)}"
                            },
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        val hasBanana = day.day <= today && (amount > 0 || day.meters > 0)
                        val shape = RoundedCornerShape(if (hasBanana) 12.dp else 3.dp)
                        // Room for the banana's lower half, so even a tiny day shows a bit of bar.
                        val barHeight = (barRoom * height.coerceAtLeast(0f)).coerceAtLeast(if (hasBanana) 16.dp else 6.dp)
                        val ripeness = ripeness(day, settings)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(barHeight)
                                .background(if (hasBanana) peelColor(ripeness) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), shape),
                        )
                        if (hasBanana) {
                            RipeningBanana(
                                ripeness,
                                Modifier
                                    .padding(bottom = (barHeight - 10.dp).coerceAtLeast(0.dp))
                                    .width(BananaWidth)
                                    .graphicsLayer {
                                        translationY = -5.dp.toPx() * lift
                                        scaleX = 1 + 0.18f * lift
                                        scaleY = scaleX
                                        rotationZ = -6f * lift
                                    },
                            )
                        }
                    }
                }
            }
            if (isLimitInView) {
                val y = ChartHeight - barRoom * (limit / top)
                Canvas(Modifier.fillMaxWidth().height(ChartHeight)) {
                    drawLine(
                        limitColor, Offset(0f, y.toPx()), Offset(size.width, y.toPx()), 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())),
                    )
                }
            }
        }
        Row(Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (day in days) {
                Text(
                    day.day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (day.day == selected) FontWeight.ExtraBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        if (isLimitInView) {
            Text(
                "Dashed line: your limit of ${goal.text(limit)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
