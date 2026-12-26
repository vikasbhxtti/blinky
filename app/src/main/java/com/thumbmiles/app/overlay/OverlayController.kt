package com.thumbmiles.app.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.thumbmiles.app.MainActivity
import com.thumbmiles.app.BlinkyApp
import com.thumbmiles.app.data.DEFAULT_COUNTER_PERCENT
import com.thumbmiles.app.data.DEFAULT_COUNTER_SPOT
import com.thumbmiles.app.data.Progress
import com.thumbmiles.app.facts.Reminder
import com.thumbmiles.app.facts.isLimitReached
import com.thumbmiles.app.facts.reminderFor
import com.thumbmiles.app.ui.BlinkyTheme
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Decides what to show on top of other apps: the counter, and the check-ins and limit reminders. */
class OverlayController(
    private val service: AccessibilityService,
    private val app: BlinkyApp,
) {
    private val scope = MainScope()
    private var idleTimer: Job? = null
    private var counterUpdate: Job? = null
    private var latestCounter = CounterState()

    private var counter by mutableStateOf(CounterState())
    private var spot by mutableStateOf(DEFAULT_COUNTER_SPOT)
    private var percent by mutableStateOf(DEFAULT_COUNTER_PERCENT)
    private var isEditing by mutableStateOf(false)
    private var controls = Rect.Zero

    private var reminder by mutableStateOf<Reminder?>(null)
    private var waitingReminder: Reminder? = null
    private var waitingSince: LocalDate? = null

    private val density = service.resources.displayMetrics.density

    private val counterWindow = OverlayWindow(
        context = service,
        params = floatingParams(),
        onTouch = DragOrTap(),
        isInteractiveAt = { x, y -> isEditing && controls.contains(Offset(x, y)) },
    ) {
        BlinkyTheme {
            EditableCounter(
                state = counter,
                percent = percent,
                spot = spot,
                isEditing = isEditing,
                onResize = ::resize,
                onOpenApp = ::openApp,
                onDone = ::finishEditing,
                onControlsMoved = { controls = it },
            )
        }
    }

    private val reminderWindow = OverlayWindow(service, fullScreenParams()) {
        val settings by app.settings.flow.collectAsState()
        BlinkyTheme(textPercent = settings.textPercent) {
            reminder?.let {
                key(it) { ReminderScreen(it, settings.playNote, onStop = ::stopScrolling, onKeepGoing = ::closeReminder) }
            }
        }
    }

    init {
        scope.launch {
            app.isOpen.collect { isOpen -> if (isOpen) hideEverything() }
        }
    }

    fun onFeedScroll(progress: Progress, streak: Int) {
        if (app.isOpen.value) return
        val settings = app.settings.current
        val today = progress.after

        latestCounter = CounterState(
            meters = today.meters,
            reels = today.reels,
            streak = streak,
            isOverLimit = isLimitReached(today.meters, today.reels, today.reelMillis, settings),
            units = settings.units,
        )
        refreshCounter()
        if (settings.showCounter) showCounter() else counterWindow.hide()
        hideCounterWhenIdle()

        keepReminder(progress)
        if (waitingSince != LocalDate.now()) waitingReminder = null // Yesterday's limit no longer matters.
        if (reminder == null && waitingReminder != null) {
            reminder = waitingReminder
            waitingReminder = null
            isEditing = false
            reminderWindow.show()
        }
    }

    /** Chats, menus and the like add distance, but nothing is shown over them. Reminders wait for a feed. */
    fun onOtherScroll(progress: Progress) {
        keepReminder(progress)
        isEditing = false
        counterWindow.hide()
    }

    private fun keepReminder(progress: Progress) {
        waitingReminder = reminderFor(progress, app.settings.current) ?: return
        waitingSince = LocalDate.now()
    }

    private fun showCounter() {
        if (counterWindow.isShown) return
        val settings = app.settings.current
        spot = settings.counterSpot
        percent = settings.counterPercent
        isEditing = false
        counterWindow.place(
            spot,
            x = (settings.counterOffsetX * density).roundToInt(),
            y = (settings.counterOffsetY * density).roundToInt(),
        )
        counterWindow.show()
    }

    private fun hideCounterWhenIdle() {
        idleTimer?.cancel()
        idleTimer = scope.launch {
            delay(if (isEditing) HIDE_WHEN_EDITING_MS else HIDE_WHEN_IDLE_MS)
            isEditing = false
            counterWindow.hide()
        }
    }

    private fun resize(to: Int) {
        percent = to
        app.settings.update { it.copy(counterPercent = to) }
        hideCounterWhenIdle()
    }

    private fun finishEditing() {
        isEditing = false
    }

    private fun saveCounterPlace() = app.settings.update {
        it.copy(
            counterOffsetX = (counterWindow.x / density).roundToInt(),
            counterOffsetY = (counterWindow.y / density).roundToInt(),
        )
    }

    /** Scroll events arrive in a flood. Redrawing for each one would slow down the app underneath. */
    private fun refreshCounter() {
        if (counterUpdate?.isActive == true) return
        counterUpdate = scope.launch {
            counter = latestCounter
            delay(COUNTER_REFRESH_MS)
            counter = latestCounter
        }
    }

    /** A reminder that is still waiting for a feed survives, because it may not be earned again today. */
    fun onScreenOff() {
        val waiting = waitingReminder
        hideEverything()
        waitingReminder = waiting
    }

    private fun hideEverything() {
        idleTimer?.cancel()
        isEditing = false
        reminder = null
        waitingReminder = null
        counterWindow.hide()
        reminderWindow.hide()
    }

    fun close() {
        hideEverything()
        scope.cancel()
    }

    private fun closeReminder() {
        reminder = null
        reminderWindow.hide()
    }

    private fun stopScrolling() {
        hideEverything()
        service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
    }

    private fun openApp() {
        service.startActivity(
            Intent(service, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /**
     * Dragging moves the counter and tapping it shows its size slider. Uses screen coordinates, because
     * the window moves under the finger while it is dragged.
     */
    private inner class DragOrTap : View.OnTouchListener {
        private val slop = ViewConfiguration.get(service).scaledTouchSlop
        private var lastX = 0f
        private var lastY = 0f
        private var isDragging = false

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            hideCounterWhenIdle()
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.rawX
                    lastY = event.rawY
                    isDragging = false
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - lastX
                    val dy = event.rawY - lastY
                    if (isDragging || abs(dx) > slop || abs(dy) > slop) {
                        isDragging = true
                        isEditing = false // The slider would get in the way near an edge.
                        counterWindow.moveBy(dx.toInt(), dy.toInt())
                        lastX = event.rawX
                        lastY = event.rawY
                    }
                }

                MotionEvent.ACTION_CANCEL -> if (isDragging) saveCounterPlace()

                MotionEvent.ACTION_UP -> if (isDragging) {
                    saveCounterPlace()
                } else {
                    view.performClick()
                    isEditing = !isEditing
                    hideCounterWhenIdle()
                }
            }
            return true
        }
    }

    private companion object {
        /** Short, so the counter doesn't linger over the next app after leaving a feed. */
        const val HIDE_WHEN_IDLE_MS = 4_000L
        const val HIDE_WHEN_EDITING_MS = 8_000L
        const val COUNTER_REFRESH_MS = 250L
    }
}
