package com.thumbmiles.app.ui

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.thumbmiles.app.R
import com.thumbmiles.app.data.AppTotal
import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.data.Stats
import com.thumbmiles.app.facts.TradeKind
import com.thumbmiles.app.facts.Units
import com.thumbmiles.app.facts.formatDistance
import com.thumbmiles.app.facts.formatDuration
import com.thumbmiles.app.facts.formatNumber
import com.thumbmiles.app.facts.freshRun
import com.thumbmiles.app.facts.ripeness
import com.thumbmiles.app.facts.ripenessLine
import com.thumbmiles.app.facts.tradesFor
import java.time.LocalDate
import java.time.format.TextStyle

/** Starts with a gap as tall as the sky above the sheet. The banana shows through it, and it catches the pokes. */
@Composable
fun TodayPage(
    stats: Stats,
    settings: Settings,
    isTracking: Boolean,
    scroll: ScrollState,
    stageHeight: Dp,
    bananaSays: String,
    onPoke: () -> Unit,
    onTurnOn: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
) {
    BoxWithConstraints {
        val pageHeight = maxHeight
        Column(
            Modifier
                .fillMaxWidth()
                .reachBelow(stageHeight)
                .verticalScroll(scroll)
                .padding(bottom = stageHeight),
        ) {
            if (stageHeight > 0.dp) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(stageHeight)
                        .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Poke the banana", onClick = onPoke)
                        .semantics { contentDescription = bananaSays },
                )
            }
            Column(
                // At least a full page, so the sheet can always slide right up to the header.
                Modifier.heightIn(min = pageHeight).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = PageEnd),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isTracking) TrackingOffNotice(settings.pausedFor, onTurnOn)
                LastDays(stats, settings, onOpenDay)
                ReelTime(stats.today.reelMillis, settings.units)
                AppList(
                    stats.appsToday,
                    if (isTracking) {
                        "Nothing yet today. Scroll in any app and it shows up here."
                    } else {
                        "Turn on tracking to see which apps you scroll the most."
                    },
                    settings.units,
                )
            }
        }
    }
}

/** Lays out [extra] more below the page, so nothing is missing there while the page slides up during a swipe. */
private fun Modifier.reachBelow(extra: Dp) = layout { measurable, constraints ->
    val height = constraints.maxHeight
    val content = measurable.measure(constraints.copy(minHeight = 0, maxHeight = height + extra.roundToPx()))
    layout(content.width, height) { content.place(0, 0) }
}

@Composable
private fun TrackingOffNotice(pausedFor: String?, onTurnOn: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(panelColor, RoundedCornerShape(24.dp)).padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val message = when {
            pausedFor == null -> "Tracking is off, so nothing is being measured."
            pausedFor.isEmpty() -> "Blinky is paused. Switch it back on when you're ready."
            else -> "Blinky paused itself for $pausedFor. Switch it back on when you're done."
        }
        Text(message, Modifier.weight(1f), color = Color.White)
        Button(
            onClick = onTurnOn,
            colors = ButtonDefaults.buttonColors(containerColor = Yellow, contentColor = Ink),
        ) { Text("Turn on") }
    }
}

/** The last seven days, each as ripe as it got. Tapping one opens it in History. */
@Composable
private fun LastDays(stats: Stats, settings: Settings, onOpenDay: (LocalDate) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val run = freshRun(stats.days, stats.today.day, settings)
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
            .padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Your last seven days", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (run >= 2) {
                Text("$run fresh in a row", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Row {
            for (ago in 6L downTo 0L) {
                val date = stats.today.day.minusDays(ago)
                val day = if (ago == 0L) stats.today else stats.recorded(date)
                val state = day?.let { ripenessLine(ripeness(it, settings)) } ?: "Nothing recorded"
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(role = Role.Button) { onOpenDay(date) }
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)}: $state"
                        }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.height(36.dp), contentAlignment = Alignment.Center) {
                        if (day != null) {
                            RipeningBanana(ripeness(day, settings), Modifier.width(31.dp))
                        } else {
                            Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape))
                        }
                    }
                    Text(
                        if (ago == 0L) "Today" else date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                        Modifier.clearAndSetSemantics {},
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (ago == 0L) FontWeight.ExtraBold else FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                    )
                }
            }
        }
    }
}

/** Time on reels, beside something else that would have fit in it. Tapping goes through the ideas. */
@Composable
private fun ReelTime(reelMillis: Long, units: Units) {
    val trades = tradesFor(reelMillis, units)
    var turn by rememberSaveable { mutableIntStateOf(0) }
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FigureTile(formatDuration(reelMillis), "on reels", panelColor, Yellow, Modifier.weight(0.8f).fillMaxHeight())
        val trade = trades.getOrNull(turn % trades.size.coerceAtLeast(1))
        Row(
            Modifier
                .weight(1.2f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(enabled = trades.size > 1, onClickLabel = "Show another idea") { turn++ }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(trade?.kind.icon), contentDescription = null)
            AnimatedContent(
                trade,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "trade",
            ) {
                Column {
                    Text(it?.what ?: "A deep breath", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (it == null) "No time lost yet" else "instead? Tap for more",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

private val TradeKind?.icon: Int
    get() = when (this) {
        TradeKind.Walk -> R.drawable.ic_walk
        TradeKind.Book -> R.drawable.ic_book
        TradeKind.Song -> R.drawable.ic_song
        TradeKind.Nap, null -> R.drawable.ic_nap
        TradeKind.Episode, TradeKind.Film -> R.drawable.ic_film
    }

@Composable
fun FigureTile(value: String, label: String, background: Color, color: Color, modifier: Modifier) {
    Column(modifier.background(background, RoundedCornerShape(20.dp)).padding(16.dp)) {
        BasicText(
            value,
            style = MaterialTheme.typography.headlineMedium.copy(color = color),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 22.sp),
        )
        Text(label, color = color.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
    }
}

/** The highlighter behind each row shows its share of the most-scrolled app. */
@Composable
fun AppRow(app: AppTotal, furthestMeters: Double, units: Units, modifier: Modifier) {
    val context = LocalContext.current
    val identity = remember(app.packageName) { context.appIdentity(app.packageName) }
    val share by animateFloatAsState(
        if (furthestMeters > 0) (app.meters / furthestMeters).toFloat() else 0f,
        tween(900),
        label = "share",
    )
    val highlighter = MaterialTheme.colorScheme.secondaryContainer
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .drawBehind { drawRect(highlighter, size = Size(size.width * share, size.height)) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val iconModifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
        if (identity.icon != null) {
            Image(identity.icon, contentDescription = null, iconModifier)
        } else {
            Box(iconModifier.background(MaterialTheme.colorScheme.surfaceContainerHighest))
        }
        Column(Modifier.weight(1f)) {
            Text(identity.label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (app.reels > 0) {
                Text(
                    if (app.reels == 1) "1 reel" else "${formatNumber(app.reels.toDouble(), 0)} reels",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Text(formatDistance(app.meters, units).toString(), style = MaterialTheme.typography.titleMedium)
    }
}

private class AppIdentity(val label: String, val icon: ImageBitmap?)

private fun Context.appIdentity(packageName: String): AppIdentity = try {
    val info = packageManager.getApplicationInfo(packageName, 0)
    AppIdentity(
        label = info.loadLabel(packageManager).toString(),
        icon = info.loadIcon(packageManager).toBitmap(width = 120, height = 120).asImageBitmap(),
    )
} catch (_: PackageManager.NameNotFoundException) {
    // Uninstalled since, or a system component Android hides from other apps.
    AppIdentity(packageName, null)
}
