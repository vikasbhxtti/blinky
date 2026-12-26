package com.thumbmiles.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thumbmiles.app.R
import com.thumbmiles.app.data.AppTotal
import com.thumbmiles.app.data.DayTotal
import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.data.Stats
import com.thumbmiles.app.facts.Units
import com.thumbmiles.app.facts.formatDistance
import com.thumbmiles.app.facts.formatDuration
import com.thumbmiles.app.facts.reelText
import com.thumbmiles.app.facts.ripeness
import com.thumbmiles.app.facts.ripenessLine
import com.thumbmiles.app.facts.weekStart
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import kotlinx.coroutines.launch

/** Any past day, picked from a calendar. The header shows its reels. */
@Composable
fun HistoryPage(
    stats: Stats,
    settings: Settings,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    loadApps: suspend (from: LocalDate, to: LocalDate) -> List<AppTotal>,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = PageEnd),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Calendar(stats, settings, selected, onSelect)
        DayTiles(stats.on(selected), settings.units)
        DayApps(stats, settings, selected, loadApps)
    }
}

/** A title between two arrows. An arrow with nothing beyond it is greyed out. */
@Composable
internal fun Pages(
    title: String,
    what: String,
    onBack: (() -> Unit)?,
    onForward: (() -> Unit)?,
    extra: @Composable () -> Unit = {},
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        extra()
        for ((icon, label, go) in listOf(
            Triple(R.drawable.ic_back, "Earlier $what", onBack),
            Triple(R.drawable.ic_forward, "Later $what", onForward),
        )) {
            IconButton(onClick = { go?.invoke() }, enabled = go != null) {
                Icon(painterResource(icon), contentDescription = label)
            }
        }
    }
}

/** The middle of the calendar's pages, which stands for the current month. There are 200 years either way. */
private const val THIS_MONTH = 2_400

/** Goes as far back or ahead as you like, by swiping or with the arrows. Each day is coloured by how ripe it got. */
@Composable
private fun Calendar(stats: Stats, settings: Settings, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val thisMonth = YearMonth.from(stats.today.day)
    fun pageOf(day: LocalDate) = THIS_MONTH + ChronoUnit.MONTHS.between(thisMonth, YearMonth.from(day)).toInt()
    val months = rememberPagerState(pageOf(selected)) { THIS_MONTH * 2 }
    val scope = rememberCoroutineScope()
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    // Follows a day picked somewhere else, such as in This week.
    LaunchedEffect(selected) { months.animateScrollToPage(pageOf(selected)) }

    Column {
        // The arrows aim from the target, so quick taps add up.
        fun turn(by: Int) = scope.launch { months.animateScrollToPage(months.targetPage + by) }
        val shown = thisMonth.plusMonths((months.targetPage - THIS_MONTH).toLong())
        Pages(
            shown.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
            "month",
            onBack = { turn(-1) },
            onForward = { turn(1) },
        ) {
            if (shown != thisMonth || selected != stats.today.day) {
                TextButton(onClick = {
                    onSelect(stats.today.day)
                    scope.launch { months.animateScrollToPage(THIS_MONTH) }
                }) { Text("Today") }
            }
        }
        Row(Modifier.padding(bottom = 4.dp).clearAndSetSemantics {}) {
            for (offset in 0L..6L) {
                Text(
                    firstDay.plus(offset).getDisplayName(TextStyle.NARROW, locale),
                    Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        HorizontalPager(months, verticalAlignment = Alignment.Top) { page ->
            Month(thisMonth.plusMonths((page - THIS_MONTH).toLong()), firstDay, stats, settings, selected, onSelect)
        }
        Row(
            Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for ((ripeness, name) in listOf(0f to "Fresh", 0.5f to "Ripe", 1f to "Mush")) {
                Box(Modifier.size(12.dp).background(peelColor(ripeness), CircleShape))
                Text(
                    name,
                    Modifier.padding(end = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/** Always six weeks tall, so the page doesn't jump from month to month. Days of the months either side are greyed out. */
@Composable
private fun Month(
    month: YearMonth,
    firstDay: DayOfWeek,
    stats: Stats,
    settings: Settings,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    val start = weekStart(month.atDay(1), firstDay)
    Column {
        for (week in 0L..5L) {
            Row {
                for (offset in 0L..6L) {
                    val date = start.plusDays(week * 7 + offset)
                    if (YearMonth.from(date) != month) {
                        Box(Modifier.weight(1f).height(44.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                            Text(
                                "${date.dayOfMonth}",
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        key(date) { DayCell(date, stats, settings, date == selected, onSelect, Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    stats: Stats,
    settings: Settings,
    isSelected: Boolean,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val day = stats.recorded(date)
    val isFuture = date > stats.today.day
    val ripeness = day?.let { ripeness(it, settings) }
    val spoken = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale)) +
        (day?.let { ", ${formatDistance(it.meters, settings.units)}, ${reelText(it.reels)}, ${ripenessLine(ripeness ?: 0f)}" } ?: ", nothing recorded")
    Box(
        modifier
            .height(44.dp)
            .clip(CircleShape)
            .selectable(isSelected, enabled = !isFuture) { onSelect(date) }
            .clearAndSetSemantics { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .then(if (isSelected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                .padding(if (isSelected) 4.dp else 1.dp)
                .then(if (ripeness != null) Modifier.background(peelColor(ripeness), CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${date.dayOfMonth}",
                color = when {
                    ripeness != null -> Ink
                    isFuture -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (ripeness != null || isSelected) FontWeight.Bold else FontWeight.Normal,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun DayTiles(day: DayTotal, units: Units) {
    val quiet = MaterialTheme.colorScheme.surfaceVariant
    val onQuiet = MaterialTheme.colorScheme.onSurface
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FigureTile(formatDuration(day.reelMillis), "on reels", panelColor, Yellow, Modifier.weight(1f))
            FigureTile(formatDistance(day.meters, units).toString(), "scrolled", quiet, onQuiet, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FigureTile(reelText(day.longestStreak), "longest sitting", quiet, onQuiet, Modifier.weight(1f))
            FigureTile(formatDuration(day.screenMillis), "screen time", quiet, onQuiet, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DayApps(stats: Stats, settings: Settings, day: LocalDate, load: suspend (LocalDate, LocalDate) -> List<AppTotal>) {
    val isToday = day == stats.today.day
    val past by produceState<List<AppTotal>?>(null, day) {
        value = null
        value = if (isToday) null else load(day, day)
    }
    val apps = (if (isToday) stats.appsToday else past) ?: return
    AppList(apps, "Nothing was recorded that day.", settings.units)
}

@Composable
internal fun AppList(apps: List<AppTotal>, emptyText: String, units: Units) {
    Text("Where you scrolled", Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium)
    if (apps.isEmpty()) Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
    for (app in apps) key(app.packageName) { AppRow(app, apps.first().meters, units, Modifier) }
}
