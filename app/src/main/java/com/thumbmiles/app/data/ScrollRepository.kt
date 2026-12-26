package com.thumbmiles.app.data

import android.content.Context
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ScrollKey(val day: LocalDate, val packageName: String)
data class ScrollTally(val meters: Double, val reels: Int)

data class TodaySoFar(val day: LocalDate, val meters: Double, val reels: Int, val reelMillis: Long = 0)

/** Today's totals either side of one scroll. */
data class Progress(val before: TodaySoFar, val after: TodaySoFar)

data class Stats(
    /** The current date, with zeros until something is scrolled. */
    val today: DayTotal,
    val appsToday: List<AppTotal>,
    /** Every day with any scrolling, oldest first. */
    val days: List<DayTotal>,
) {
    private val byDay = days.associateBy { it.day }

    /** Null when nothing was recorded. */
    fun recorded(day: LocalDate): DayTotal? = byDay[day]
    fun on(day: LocalDate): DayTotal = if (day == today.day) today else byDay[day] ?: DayTotal(day, 0.0, 0)

    val lifetimeMeters = days.sumOf { it.meters }
    val lifetimeReels = days.sumOf { it.reels }
    val lifetimeReelMillis = days.sumOf { it.reelMillis }
}

/** Batches scroll events in memory, saves them about once a second and publishes the totals. */
class ScrollRepository(context: Context) {
    private val database = ScrollDatabase(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    private val lock = Any()
    private val pendingScroll = mutableMapOf<ScrollKey, ScrollTally>()
    private val pendingScreen = mutableMapOf<LocalDate, Long>()
    private val pendingReelTime = mutableMapOf<LocalDate, Long>()
    private val pendingStreaks = mutableMapOf<LocalDate, Int>()
    private var isSaveScheduled = false

    /** Up to date with every scroll, unlike [stats]. Null until loaded. */
    private var today: TodaySoFar? = null

    private val _stats = MutableStateFlow<Stats?>(null)
    val stats: StateFlow<Stats?> = _stats.asStateFlow()

    init {
        scope.launch { loadToday() }
    }

    /**
     * Returns how this scroll changed today's totals, or null while they are still loading. [watchedMs] is
     * how long the last reel was on screen.
     */
    fun recordScroll(packageName: String, meters: Double, reels: Int, watchedMs: Long): Progress? = synchronized(lock) {
        val day = LocalDate.now()
        val key = ScrollKey(day, packageName)
        val soFar = pendingScroll[key] ?: ScrollTally(0.0, 0)
        pendingScroll[key] = ScrollTally(soFar.meters + meters, soFar.reels + reels)
        if (watchedMs > 0) pendingReelTime.merge(day, watchedMs, Long::plus)
        scheduleSave()

        val before = today?.let { if (it.day == day) it else TodaySoFar(day, 0.0, 0) } ?: return null
        val after = TodaySoFar(day, before.meters + meters, before.reels + reels, before.reelMillis + watchedMs)
        today = after
        Progress(before, after)
    }

    fun recordStreak(reels: Int) = synchronized(lock) {
        val day = LocalDate.now()
        // A streak that began before midnight only counts from there.
        val reelsToday = today?.takeIf { it.day == day }?.reels ?: reels
        pendingStreaks.merge(day, minOf(reels, reelsToday), ::maxOf)
        scheduleSave()
    }

    fun recordScreenTime(millis: Long) = synchronized(lock) {
        pendingScreen.merge(LocalDate.now(), millis, Long::plus)
        scheduleSave()
    }

    /** Reloads totals, so the day rolls over when the app is reopened after midnight. */
    fun refresh() {
        scope.launch { publish() }
    }

    fun clear() {
        scope.launch {
            synchronized(lock) {
                pendingScroll.clear()
                pendingScreen.clear()
                pendingReelTime.clear()
                pendingStreaks.clear()
                today = TodaySoFar(LocalDate.now(), 0.0, 0)
            }
            database.clear()
            publish()
        }
    }

    private fun scheduleSave() {
        if (isSaveScheduled) return
        isSaveScheduled = true
        scope.launch {
            delay(SAVE_INTERVAL_MS)
            val scroll: Map<ScrollKey, ScrollTally>
            val screen: Map<LocalDate, Long>
            val reelTime: Map<LocalDate, Long>
            val streaks: Map<LocalDate, Int>
            synchronized(lock) {
                scroll = pendingScroll.toMap()
                screen = pendingScreen.toMap()
                reelTime = pendingReelTime.toMap()
                streaks = pendingStreaks.toMap()
                pendingScroll.clear()
                pendingScreen.clear()
                pendingReelTime.clear()
                pendingStreaks.clear()
                isSaveScheduled = false
            }
            database.add(scroll, screen, reelTime, streaks)
            publish()
        }
    }

    /** Runs on the same single thread as saves, so nothing is counted twice or missed. */
    private fun loadToday() = synchronized(lock) {
        val day = LocalDate.now()
        val saved = database.appsBetween(day, day)
        val pending = pendingScroll.filterKeys { it.day == day }.values
        today = TodaySoFar(
            day = day,
            meters = saved.sumOf { it.meters } + pending.sumOf { it.meters },
            reels = saved.sumOf { it.reels } + pending.sumOf { it.reels },
            reelMillis = database.reelMillisOn(day) + (pendingReelTime[day] ?: 0),
        )
    }

    private fun publish() {
        val today = LocalDate.now()
        val days = database.days()
        _stats.value = Stats(
            today = days.lastOrNull { it.day == today } ?: DayTotal(today, 0.0, 0),
            appsToday = database.appsBetween(today, today),
            days = days,
        )
    }

    /** The apps scrolled from [from] to [to], furthest first. */
    suspend fun appsBetween(from: LocalDate, to: LocalDate): List<AppTotal> =
        withContext(scope.coroutineContext.minusKey(Job)) { database.appsBetween(from, to) }

    private companion object {
        const val SAVE_INTERVAL_MS = 1_000L
    }
}
