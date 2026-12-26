package com.thumbmiles.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.thumbmiles.app.R
import com.thumbmiles.app.data.AppTotal
import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.data.Stats
import com.thumbmiles.app.facts.Goal
import com.thumbmiles.app.facts.Headline
import com.thumbmiles.app.facts.amount
import com.thumbmiles.app.facts.bananaLine
import com.thumbmiles.app.facts.comparisonsFor
import com.thumbmiles.app.facts.formatDistance
import com.thumbmiles.app.facts.formatNumber
import com.thumbmiles.app.facts.freshDays
import com.thumbmiles.app.facts.goal
import com.thumbmiles.app.facts.headline
import com.thumbmiles.app.facts.leftToday
import com.thumbmiles.app.facts.pokeLines
import com.thumbmiles.app.facts.ripeness
import com.thumbmiles.app.facts.text
import com.thumbmiles.app.facts.weekStart
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private val PageNames = listOf("Today", "This week", "History", "All time", "Settings")
private const val WEEK_PAGE = 1
private const val HISTORY_PAGE = 2
private const val SETTINGS_PAGE = 4

/** Quick to leave and soft to land. */
private val Settle = spring<Float>(dampingRatio = 0.9f, stiffness = 260f)

/** Space at the end of each page, so its last item can scroll clear of the fade above the tabs. */
val PageEnd = 32.dp
private val FadeHeight = 24.dp
private val SheetCorner = 28.dp

/**
 * One sheet and one header shared by every tab. Today opens with the banana in the middle of the sky. Scrolling
 * down, or swiping to another tab, slides the sheet up over the sky and docks the banana beside the number, so
 * the tabs read as one place. On the way to Settings, the last tab, the number folds away to leave room.
 */
@Composable
fun HomeScreen(
    stats: Stats,
    settings: Settings,
    isTracking: Boolean,
    onTurnOn: () -> Unit,
    onShare: () -> Unit,
    loadApps: suspend (from: LocalDate, to: LocalDate) -> List<AppTotal>,
    settingsPage: @Composable () -> Unit,
) {
    val pager = rememberPagerState { PageNames.size }
    val todayScroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    // Null means today, so the page moves on by itself at midnight.
    var picked by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val day = picked ?: stats.today.day
    val firstDayOfWeek = WeekFields.of(LocalConfiguration.current.locales[0]).firstDayOfWeek
    val thisWeek = weekStart(stats.today.day, firstDayOfWeek)
    // Kept as a number of weeks back, so that this week also moves on by itself.
    var weeksBack by rememberSaveable { mutableIntStateOf(0) }
    val week = thisWeek.minusWeeks(weeksBack.toLong())

    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    // Windows too short for the banana, such as a phone on its side, only show the number.
    val stageHeight = if (windowHeight < 600.dp) 0.dp else (windowHeight * 0.33f).coerceAtMost(290.dp)
    val stagePx = with(LocalDensity.current) { stageHeight.toPx() }
    // How far below the header the sheet starts on Today, and how much of that is left mid-swipe.
    val openPx = { (stagePx - todayScroll.value).coerceAtLeast(0f) }
    val leaving = { pager.position.coerceIn(0f, 1f) }
    val docked = { if (stagePx == 0f) 1f else 1 - openPx() / stagePx * (1 - leaving()) }

    // Never rests half open: the sheet settles all the way up or down.
    LaunchedEffect(todayScroll.isScrollInProgress) {
        if (todayScroll.isScrollInProgress || todayScroll.value <= 0 || todayScroll.value >= stagePx) return@LaunchedEffect
        todayScroll.animateScrollTo(if (todayScroll.value < stagePx / 2) 0 else ceil(stagePx).toInt(), Settle)
    }

    val ripeness by animateFloatAsState(ripeness(stats.today, settings).coerceAtMost(1f), tween(900), label = "ripeness")
    val sky = skyColor(ripeness)
    val isNight by remember { derivedStateOf { ripeness >= 1f && pager.position < 0.5f } }
    val onSky by animateColorAsState(if (isNight) Color.White else Ink, label = "on sky")
    StatusBarIcons(isLight = isNight)

    var pokes by rememberSaveable { mutableIntStateOf(0) }
    var isTickled by remember { mutableStateOf(false) }
    val line = if (isTickled && ripeness < 1f) pokeLines[(pokes - 1).mod(pokeLines.size)] else bananaLine(ripeness, leftToday(stats.today, settings))
    // A poke's answer soon gives way to how the day is going.
    LaunchedEffect(pokes, isTickled) {
        delay(3_000)
        isTickled = false
    }

    val openDay = { opened: LocalDate ->
        picked = opened.takeIf { it != stats.today.day }
        scope.launch { pager.animateScrollToPage(HISTORY_PAGE, animationSpec = Settle) }
        Unit
    }
    BackHandler(enabled = pager.currentPage != 0) {
        scope.launch { pager.animateScrollToPage(0) }
    }
    val page = MaterialTheme.colorScheme.background
    Column(Modifier.fillMaxSize().drawBehind { drawRect(lerp(sky, Yellow, leaving())) }) {
        Header(stats, settings, week, thisWeek, day, pager, onSky, stageHeight > 0.dp, onShare)
        Box(Modifier.weight(1f)) {
            if (stageHeight > 0.dp) BananaStage(stageHeight, ripeness, line, pokes, docked) { pager.settingsShare }
            HorizontalPager(
                state = pager,
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val top = openPx() * (1 - leaving())
                        val corner = CornerRadius(SheetCorner.toPx())
                        drawRoundRect(page, Offset(0f, top), Size(size.width, size.height + corner.y), corner)
                    }
                    .clip(RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner)),
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
            ) { index ->
                // Keeps every page level with the sheet while Today is on its way in or out.
                Box(Modifier.graphicsLayer { translationY = openPx() * if (index == 0) -leaving() else 1 - leaving() }) {
                    when (index) {
                        0 -> TodayPage(stats, settings, isTracking, todayScroll, stageHeight, line, onPoke = {
                            pokes++
                            isTickled = true
                        }, onTurnOn, openDay)
                        WEEK_PAGE -> WeekPage(
                            stats, settings, week,
                            onWeek = { weeksBack = ChronoUnit.WEEKS.between(it, thisWeek).toInt() },
                            openDay,
                            loadApps,
                        )
                        HISTORY_PAGE -> HistoryPage(stats, settings, day, { picked = it.takeIf { it != stats.today.day } }, loadApps)
                        3 -> AllTimePage(stats, settings)
                        else -> settingsPage()
                    }
                }
            }
            // Content fades out as it reaches the tabs instead of being cut off or running behind them.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(FadeHeight)
                    .background(Brush.verticalGradient(listOf(page.copy(alpha = 0f), page))),
            )
        }
        Box(Modifier.fillMaxWidth().background(page), contentAlignment = Alignment.Center) {
            Tabs(pager) { scope.launch { todayScroll.animateScrollTo(0) } }
        }
    }
}

/** Dark icons suit the yellow header, but not a night sky. */
@Composable
private fun StatusBarIcons(isLight: Boolean) {
    val view = LocalView.current
    val window = LocalActivity.current?.window ?: return
    SideEffect { WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isLight }
}

@Composable
private fun Header(
    stats: Stats,
    settings: Settings,
    week: LocalDate,
    thisWeek: LocalDate,
    day: LocalDate,
    pager: PagerState,
    color: Color,
    hasRoom: Boolean,
    onShare: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val summary = headerSummary(stats, settings, week, day)
    val numbers = summary.map {
        val number by animateFloatAsState(it.headline.number.toFloat(), tween(700), label = "number")
        number
    }
    val page = pager.currentPage.coerceAtMost(summary.lastIndex)

    Column(Modifier.statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = pager.currentPage to if (pager.currentPage == WEEK_PAGE) week else day,
                modifier = Modifier.weight(1f),
                contentKey = { (page, date) -> if (page == WEEK_PAGE || page == HISTORY_PAGE) page to date else page },
                transitionSpec = {
                    val isForward = targetState.first > initialState.first ||
                        targetState.first == initialState.first && targetState.second > initialState.second
                    val direction = if (isForward) 1 else -1
                    (slideInVertically { it * direction } + fadeIn()) togetherWith
                        (slideOutVertically { -it * direction } + fadeOut())
                },
                label = "period",
            ) { (page, date) ->
                Text(
                    when (page) {
                        0 -> "Today"
                        WEEK_PAGE -> weekTitle(date, thisWeek, locale)
                        HISTORY_PAGE -> if (date == stats.today.day) "Today" else date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
                        3 -> "All time"
                        else -> "Settings"
                    },
                    color = color,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            HeaderButton(R.drawable.ic_share, "Share today's distance", stats.today.meters > 0, color, onShare)
        }
        Column(
            Modifier
                .foldAway { pager.settingsShare }
                .padding(start = 24.dp, end = if (hasRoom) DockedWidth + 28.dp else 24.dp, bottom = if (hasRoom) 8.dp else 12.dp),
        ) {
            // Read as late as possible, so a swipe redraws only the number.
            val number by remember(numbers) { derivedStateOf { formatNumber(between(numbers, pager.position), 0) } }
            Row {
                BasicText(
                    number,
                    Modifier.alignByBaseline().weight(1f, fill = false),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp, lineHeight = 58.sp, letterSpacing = (-2).sp),
                    color = { color },
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 52.sp),
                )
                AnimatedContent(
                    summary[page].headline.unit,
                    Modifier.alignByBaseline().padding(start = 8.dp),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "unit",
                ) { Text(it, color = color, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1) }
            }
            if (hasRoom) Caption(summary[page].captions, color)
        }
    }
}

private class Summary(val headline: Headline, val captions: List<String>)

/** What the header says on each tab before Settings. */
private fun headerSummary(stats: Stats, settings: Settings, week: LocalDate, day: LocalDate): List<Summary> {
    val goal = settings.goal
    fun travel(meters: Double) = "${formatDistance(meters, settings.units)} of thumb travel."
    fun recordedIn(start: LocalDate) = (0L..6L).mapNotNull { stats.recorded(start.plusDays(it)) }

    val today = stats.today
    val inWeek = recordedIn(week).map { it.amount(goal) }
    val average = if (inWeek.isEmpty()) 0 else inWeek.average().roundToInt()
    val picked = stats.on(day)
    val finished = stats.days.filter { it.day < today.day }
    val fresh = freshDays(finished, settings)
    return listOf(
        Summary(leftToday(today, settings), if (today.meters > 0) {
                listOf("That's ${travel(today.meters)}") + comparisonsFor(today.meters).map { "That's $it." }
            } else {
                listOf("Your thumb hasn't moved an inch.")
            }),
        Summary(goal.headline(average, " a day"), listOf(if (inWeek.isEmpty()) "Nothing recorded." else "${goal.text(inWeek.sum())} in all.")),
        Summary(goal.headline(picked.amount(goal), if (goal == Goal.Time) " on reels" else ""), listOf(if (picked.meters > 0) "And ${travel(picked.meters)}" else "Nothing recorded.")),
        Summary(
            Headline(fresh, if (fresh == 1) "fresh day" else "fresh days"),
            listOf(if (finished.isEmpty()) "Your first one can count at midnight." else "Under your limit, out of ${finished.size} so far."),
        ),
    )
}

/** Shrinks to nothing as [share] goes from 0 to 1, sliding up under whatever is above. */
private fun Modifier.foldAway(share: () -> Float) = clipToBounds().layout { measurable, constraints ->
    val content = measurable.measure(constraints)
    val height = (content.height * (1 - share())).roundToInt()
    layout(content.width, height) { content.place(0, height - content.height) }
}

/** Where the pager is, counting part-way swipes. */
private val PagerState.position get() = currentPage + currentPageOffsetFraction

/** From 0 on any page of numbers to 1 on Settings. */
private val PagerState.settingsShare: Float
    get() {
        val share = (position - (SETTINGS_PAGE - 1)).coerceIn(0f, 1f)
        return if (share > 0.99f) 1f else share // So the last sliver of tape never lingers.
    }

/** Slides between neighbouring totals as the pages move. */
private fun between(totals: List<Float>, position: Float): Double {
    val left = floor(position).toInt().coerceIn(totals.indices)
    val right = (left + 1).coerceAtMost(totals.lastIndex)
    val share = (position - left).coerceIn(0f, 1f).toDouble()
    return totals[left] + (totals[right].toDouble() - totals[left]) * share
}

@Composable
private fun HeaderButton(icon: Int, label: String, isEnabled: Boolean, color: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = isEnabled) {
        Icon(
            painterResource(icon),
            contentDescription = label,
            tint = color.copy(alpha = if (isEnabled) 1f else 0.3f),
        )
    }
}

/** Tapping it goes through the rest, when there are more. */
@Composable
private fun Caption(captions: List<String>, color: Color) {
    var turn by rememberSaveable { mutableIntStateOf(0) }
    AnimatedContent(
        targetState = captions[turn % captions.size],
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = captions.size > 1,
                onClickLabel = "Show another comparison",
            ) { turn++ }
            // Room for two lines, so the page doesn't jump when the words change.
            .heightIn(min = 38.dp),
        transitionSpec = {
            (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
        },
        contentAlignment = Alignment.TopStart,
        label = "comparison",
    ) { Text(it, color = color, fontSize = 14.sp, lineHeight = 18.sp) }
}

/** The biggest size, up to 13 sp, at which every tab's name fits, so they all match. */
@Composable
private fun tabLabelStyle(tabWidth: Int): TextStyle {
    val largest = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp)
    val measurer = rememberTextMeasurer()
    val room = tabWidth - with(LocalDensity.current) { 10.dp.toPx() }
    val widest = remember(measurer, largest) { PageNames.maxOf { measurer.measure(it, largest).size.width } }
    return largest.copy(fontSize = largest.fontSize * (room / widest).coerceAtMost(1f))
}

/**
 * A pill whose highlight follows the finger, stretching as it goes. Dragging along the pill, or holding
 * a tab first, runs through all of them, and lifting the finger settles on the nearest.
 */
@Composable
private fun Tabs(pager: PagerState, onTodayAgain: () -> Unit) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    var isHeld by remember { mutableStateOf(false) }
    // Where the finger is along the pill, in pages. Null until the pill is first held.
    var target by remember { mutableStateOf<Float?>(null) }
    val swell by animateFloatAsState(if (isHeld) 1.05f else 1f, label = "swell")

    LaunchedEffect(isHeld) {
        if (isHeld) {
            // Glides after the finger instead of jumping, because the drag can start on a distant tab.
            while (true) {
                withFrameNanos {}
                val gap = (target ?: break) - pager.position
                if (abs(gap) < 0.002f) continue
                val next = pager.position + gap * 0.38f
                pager.scrollToPage(next.roundToInt(), next - next.roundToInt())
            }
        } else {
            target?.let { pager.animateScrollToPage(it.roundToInt(), animationSpec = Settle) }
        }
    }
    LaunchedEffect(Unit) {
        // A tick each time the finger reaches another tab.
        snapshotFlow { target?.roundToInt() }.drop(1).collect {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    BoxWithConstraints(
        Modifier
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp)
            .widthIn(max = 420.dp)
            .graphicsLayer {
                scaleX = swell
                scaleY = swell
            }
            .background(panelColor, CircleShape)
            .padding(5.dp)
            .fillMaxWidth()
            .height(46.dp)
            .pointerInput(Unit) {
                fun follow(x: Float) {
                    target = (x / size.width * PageNames.size - 0.5f).coerceIn(0f, PageNames.lastIndex.toFloat())
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var isHold = true
                    val drag = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                            .also { isHold = false }
                    }
                    if (drag == null && !isHold) return@awaitEachGesture // Just a tap.

                    follow((drag ?: down).position.x)
                    isHeld = true
                    try {
                        horizontalDrag(down.id) {
                            follow(it.position.x)
                            it.consume()
                        }
                    } finally {
                        isHeld = false
                    }
                }
            },
    ) {
        val labelStyle = tabLabelStyle(constraints.maxWidth / PageNames.size)
        Box(
            Modifier
                .layout { measurable, constraints ->
                    // Between two tabs it stretches towards both and gets a little thinner, like a drop.
                    val tab = constraints.maxWidth / PageNames.size
                    val between = sin(PI.toFloat() * (pager.position - floor(pager.position)))
                    val width = (tab * (1 + 0.42f * between)).roundToInt()
                    val height = (constraints.maxHeight * (1 - 0.16f * between)).roundToInt()
                    val content = measurable.measure(Constraints.fixed(width, height))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        val x = (tab * (pager.position + 0.5f) - width / 2f).roundToInt()
                        content.place(x.coerceIn(0, constraints.maxWidth - width), (constraints.maxHeight - height) / 2)
                    }
                }
                .background(Yellow, CircleShape),
        )
        Row {
            PageNames.forEachIndexed { index, name ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(selected = pager.currentPage == index, role = Role.Tab) {
                            if (index == 0 && pager.currentPage == 0) onTodayAgain()
                            scope.launch { pager.animateScrollToPage(index, animationSpec = Settle) }
                        }
                        .padding(horizontal = 3.dp)
                        .graphicsLayer {
                            val closeness = (1 - abs(pager.position - index)).coerceIn(0f, 1f)
                            scaleX = 0.94f + 0.08f * closeness
                            scaleY = scaleX
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        name,
                        style = labelStyle,
                        color = {
                            val closeness = (1 - abs(pager.position - index)).coerceIn(0f, 1f)
                            lerp(Color.White, Ink, closeness)
                        },
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
