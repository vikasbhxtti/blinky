package com.thumbmiles.app.data

import android.content.Context
import androidx.core.content.edit
import com.thumbmiles.app.facts.Units
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Settings(
    val units: Units,
    val includeSideways: Boolean,
    val hasSeenIntro: Boolean,
    /** The daily limits. 0 means that one is off. Either reels or minutes is on, never both. */
    val meterLimit: Int,
    val reelLimit: Int,
    val showCounter: Boolean,
    val showReminders: Boolean,
    val showCheckIns: Boolean,
    val counterSpot: CounterSpot = DEFAULT_COUNTER_SPOT,
    /** How far the counter was dragged from [counterSpot], in dp, measured inwards from its edges. */
    val counterOffsetX: Int = 0,
    val counterOffsetY: Int = 0,
    val counterPercent: Int = DEFAULT_COUNTER_PERCENT,
    val checkInEvery: Int = 20,
    /** Text size inside the app, on top of the phone's own font size. */
    val textPercent: Int = 100,
    val playNote: Boolean = true,
    /** The daily limit when it is set in time: minutes spent on reels. */
    val minuteLimit: Int = 0,
    /** Bank and ID apps often refuse to open while any accessibility service is on. */
    val pauseForPrivateApps: Boolean = true,
    /** Packages the user added to, or took off, the apps that pause Blinky. */
    val pauseApps: Set<String> = emptySet(),
    val keepOnApps: Set<String> = emptySet(),
    /** Why Blinky last switched itself off, until it's back on: an app's name, or empty if the user paused it. */
    val pausedFor: String? = null,
    val hasAskedToNotify: Boolean = false,
    /** Whether the user has agreed to Blinky looking after its own switch. Null if they haven't been asked. */
    val isAutoOn: Boolean? = null,
) {
    val isCounterDefault: Boolean
        get() = counterSpot == DEFAULT_COUNTER_SPOT && counterPercent == DEFAULT_COUNTER_PERCENT &&
            counterOffsetX == 0 && counterOffsetY == 0

    fun withDefaultCounter() = copy(
        counterSpot = DEFAULT_COUNTER_SPOT,
        counterPercent = DEFAULT_COUNTER_PERCENT,
        counterOffsetX = 0,
        counterOffsetY = 0,
    )
}

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _flow = MutableStateFlow(load())
    val flow: StateFlow<Settings> = _flow.asStateFlow()
    val current: Settings get() = _flow.value

    fun update(change: (Settings) -> Settings) {
        val next = change(current)
        prefs.edit {
            putBoolean(KEY_METRIC, next.units == Units.Metric)
            putBoolean(KEY_SIDEWAYS, next.includeSideways)
            putBoolean(KEY_INTRO, next.hasSeenIntro)
            putInt(KEY_METER_LIMIT, next.meterLimit)
            putInt(KEY_REEL_LIMIT, next.reelLimit)
            putBoolean(KEY_COUNTER, next.showCounter)
            putBoolean(KEY_REMINDERS, next.showReminders)
            putBoolean(KEY_CHECK_INS, next.showCheckIns)
            putString(KEY_SPOT, next.counterSpot.name)
            putInt(KEY_OFFSET_X, next.counterOffsetX)
            putInt(KEY_OFFSET_Y, next.counterOffsetY)
            putInt(KEY_PERCENT, next.counterPercent)
            putInt(KEY_CHECK_IN_EVERY, next.checkInEvery)
            putInt(KEY_TEXT_PERCENT, next.textPercent)
            putBoolean(KEY_NOTE, next.playNote)
            putInt(KEY_MINUTE_LIMIT, next.minuteLimit)
            putBoolean(KEY_PAUSE, next.pauseForPrivateApps)
            putStringSet(KEY_PAUSE_APPS, next.pauseApps)
            putStringSet(KEY_KEEP_ON_APPS, next.keepOnApps)
            putString(KEY_PAUSED_FOR, next.pausedFor)
            putBoolean(KEY_ASKED_TO_NOTIFY, next.hasAskedToNotify)
            if (next.isAutoOn != null) putBoolean(KEY_AUTO, next.isAutoOn)
        }
        _flow.value = next
    }

    private fun load(): Settings {
        // Before 1.10, reels and minutes could both be on, or both be off.
        val minutes = prefs.getInt(KEY_MINUTE_LIMIT, 0)
        val reels = prefs.getInt(KEY_REEL_LIMIT, 50).let { if (it == 0 && minutes == 0) 50 else it }
        val metricByDefault = Locale.getDefault().country !in MILE_COUNTRIES
        return Settings(
            units = if (prefs.getBoolean(KEY_METRIC, metricByDefault)) Units.Metric else Units.Imperial,
            includeSideways = prefs.getBoolean(KEY_SIDEWAYS, false),
            hasSeenIntro = prefs.getBoolean(KEY_INTRO, false),
            meterLimit = prefs.getInt(KEY_METER_LIMIT, 0),
            reelLimit = reels,
            showCounter = prefs.getBoolean(KEY_COUNTER, true),
            showReminders = prefs.getBoolean(KEY_REMINDERS, true),
            showCheckIns = prefs.getBoolean(KEY_CHECK_INS, true),
            counterSpot = prefs.getString(KEY_SPOT, null)
                .let { saved -> CounterSpot.entries.firstOrNull { it.name == saved } } ?: DEFAULT_COUNTER_SPOT,
            counterOffsetX = prefs.getInt(KEY_OFFSET_X, 0),
            counterOffsetY = prefs.getInt(KEY_OFFSET_Y, 0),
            counterPercent = prefs.getInt(KEY_PERCENT, DEFAULT_COUNTER_PERCENT),
            checkInEvery = prefs.getInt(KEY_CHECK_IN_EVERY, 20),
            textPercent = prefs.getInt(KEY_TEXT_PERCENT, 100),
            playNote = prefs.getBoolean(KEY_NOTE, true),
            minuteLimit = if (reels > 0) 0 else minutes,
            pauseForPrivateApps = prefs.getBoolean(KEY_PAUSE, true),
            pauseApps = prefs.getStringSet(KEY_PAUSE_APPS, null)?.toSet().orEmpty(),
            keepOnApps = prefs.getStringSet(KEY_KEEP_ON_APPS, null)?.toSet().orEmpty(),
            pausedFor = prefs.getString(KEY_PAUSED_FOR, null),
            hasAskedToNotify = prefs.getBoolean(KEY_ASKED_TO_NOTIFY, false),
            isAutoOn = if (KEY_AUTO in prefs) prefs.getBoolean(KEY_AUTO, false) else null,
        )
    }

    private companion object {
        const val KEY_METRIC = "metric"
        const val KEY_SIDEWAYS = "include_sideways"
        const val KEY_INTRO = "seen_intro"
        const val KEY_METER_LIMIT = "meter_limit"
        const val KEY_REEL_LIMIT = "reel_limit"
        const val KEY_COUNTER = "show_counter"
        const val KEY_REMINDERS = "show_reminders"
        const val KEY_CHECK_INS = "show_modes"
        const val KEY_SPOT = "counter_spot"
        const val KEY_OFFSET_X = "counter_offset_x"
        const val KEY_OFFSET_Y = "counter_offset_y"
        const val KEY_PERCENT = "counter_percent"
        const val KEY_CHECK_IN_EVERY = "check_in_every"
        const val KEY_TEXT_PERCENT = "text_percent"
        const val KEY_NOTE = "piano_note"
        const val KEY_MINUTE_LIMIT = "minute_limit"
        const val KEY_PAUSE = "pause_for_private_apps"
        const val KEY_PAUSE_APPS = "pause_apps"
        const val KEY_KEEP_ON_APPS = "keep_on_apps"
        const val KEY_PAUSED_FOR = "paused_for"
        const val KEY_ASKED_TO_NOTIFY = "asked_to_notify"
        const val KEY_AUTO = "auto_switch"
        val MILE_COUNTRIES = setOf("US", "GB", "LR", "MM")
    }
}
