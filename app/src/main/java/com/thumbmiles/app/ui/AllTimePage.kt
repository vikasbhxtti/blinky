package com.thumbmiles.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.thumbmiles.app.data.DayTotal
import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.data.Stats
import com.thumbmiles.app.facts.bestRun
import com.thumbmiles.app.facts.climbFor
import com.thumbmiles.app.facts.formatDistance
import com.thumbmiles.app.facts.formatDuration
import com.thumbmiles.app.facts.formatNumber
import com.thumbmiles.app.facts.percentChange
import com.thumbmiles.app.facts.reelText
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Whether things are getting lighter, then the averages, then doom mode for fun, then lifetime totals. */
@Composable
fun AllTimePage(stats: Stats, settings: Settings) {
    val locale = LocalConfiguration.current.locales[0]
    // Today isn't over, so it can't be a light day yet.
    val finished = stats.days.filter { it.day < stats.today.day }
    val quiet = MaterialTheme.colorScheme.surfaceVariant
    val onQuiet = MaterialTheme.colorScheme.onSurface

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = PageEnd),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Trend(stats, finished, settings)
        if (finished.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FigureTile(
                    formatDistance(finished.map { it.meters }.average(), settings.units).toString(),
                    "a day on average", quiet, onQuiet, Modifier.weight(1f),
                )
                FigureTile(
                    formatNumber(finished.map { it.reels }.average(), 0),
                    "reels a day", quiet, onQuiet, Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val best = bestRun(finished, settings)
                FigureTile(
                    if (best == 1) "1 day" else "$best days",
                    "best fresh run", quiet, onQuiet, Modifier.weight(1f),
                )
                val lightest = finished.minBy { it.meters }
                FigureTile(
                    formatDistance(lightest.meters, settings.units).toString(),
                    "lightest, ${lightest.day.format(DateTimeFormatter.ofPattern("d MMM", locale))}",
                    quiet, onQuiet, Modifier.weight(1f),
                )
            }
        }
        ClimbCard(climbFor(stats.lifetimeMeters), pace(finished.takeLast(7)), stats.today.day, settings.units)
        val since = stats.days.firstOrNull()?.day ?: stats.today.day
        Text(
            "Since ${since.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))}",
            Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        Column(Modifier.fillMaxWidth().background(quiet, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 4.dp)) {
            val lines = listOf(
                "Distance" to formatDistance(stats.lifetimeMeters, settings.units).toString(),
                "Reels" to formatNumber(stats.lifetimeReels.toDouble(), 0),
                "Time on reels" to formatDuration(stats.lifetimeReelMillis),
                "Days recorded" to formatNumber(stats.days.size.toDouble(), 0),
            )
            lines.forEachIndexed { index, (name, value) ->
                if (index > 0) HorizontalDivider(color = onQuiet.copy(alpha = 0.08f))
                Row(Modifier.padding(vertical = 12.dp)) {
                    Text(name, Modifier.weight(1f))
                    Text(value, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

private fun pace(days: List<DayTotal>) = if (days.isEmpty()) 0.0 else days.map { it.meters }.average()

/** Whether the last seven finished days were lighter than the seven before. */
@Composable
private fun Trend(stats: Stats, finished: List<DayTotal>, settings: Settings) {
    val split = stats.today.day.minusDays(7)
    val recent = finished.filter { it.day >= split }
    val before = finished.filter { it.day < split && it.day >= split.minusDays(7) }
    val hasReels = (recent + before).any { it.reels > 0 }
    fun average(days: List<DayTotal>) = days.map { if (hasReels) it.reels.toDouble() else it.meters }.average()
    fun text(amount: Double) =
        if (hasReels) reelText(amount.roundToInt()) else formatDistance(amount, settings.units).toString()

    val change = if (recent.isEmpty() || before.isEmpty()) null else percentChange(average(recent), average(before))
    val (title, detail) = if (change == null) {
        "Finding your normal" to "After about a week, this shows whether you're scrolling less."
    } else {
        when {
            change <= -5 -> "Your days are getting lighter"
            change >= 5 -> "Your days are getting heavier"
            else -> "Holding steady"
        } to "${text(average(recent))} a day over the last 7 days, and ${text(average(before))} the 7 before."
    }
    Column(
        Modifier.fillMaxWidth().background(panelColor, RoundedCornerShape(20.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, color = Yellow, style = MaterialTheme.typography.headlineSmall)
        Text(detail, color = Yellow.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
    }
}
