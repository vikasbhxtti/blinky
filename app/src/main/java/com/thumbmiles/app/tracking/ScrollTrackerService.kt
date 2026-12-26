package com.thumbmiles.app.tracking

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.thumbmiles.app.BlinkyApp
import com.thumbmiles.app.overlay.OverlayController
import kotlin.math.abs
import kotlin.math.hypot

/** Receives scroll events from every app and turns them into distance, reels and screen time. */
class ScrollTrackerService : AccessibilityService() {
    private val travelCalculator = TravelCalculator()
    private val echoFilter = EchoFilter()
    private val reelDetector = ReelDetector(knownReelApps + extraReelApps)
    private val streakCounter = StreakCounter()
    private var overlay: OverlayController? = null
    private val handler = Handler(Looper.getMainLooper())
    private val app get() = application as BlinkyApp

    private var isConnected = false
    private lateinit var pixelSize: PixelSize
    private var menuApps = emptySet<String>()
    private var screenOnSinceMs: Long? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> {
                    startScreenClock()
                    menuApps = findMenuApps() // The launcher or keyboard may have been changed.
                }
                Intent.ACTION_SCREEN_OFF -> {
                    stopScreenClock()
                    overlay?.hideEverything()
                }
            }
        }
    }

    private val screenTick = object : Runnable {
        override fun run() {
            saveScreenTime()
            handler.postDelayed(this, SCREEN_TICK_MS)
        }
    }

    override fun onServiceConnected() {
        if (isConnected) return
        isConnected = true
        pixelSize = pixelSize()
        menuApps = findMenuApps()
        overlay = OverlayController(this, app)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(screenReceiver, filter)
        if (getSystemService(PowerManager::class.java).isInteractive) startScreenClock()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        pixelSize = pixelSize()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return
        if (screenOnSinceMs == null) return
        val sourcePackage = event.packageName?.toString() ?: return
        if (sourcePackage == packageName) return // Checking your score doesn't add to it.

        val metrics = resources.displayMetrics
        val sample = event.toSample(sourcePackage)
        val travel = travelCalculator.measure(sample, metrics.widthPixels, metrics.heightPixels)
        if (echoFilter.isEcho(sample, travel)) return
        val reels = reelDetector.onScroll(sample, travel.dy, metrics.heightPixels)

        val horizontal = if (app.settings.current.includeSideways) {
            abs(travel.dx) * pixelSize.width
        } else {
            0.0
        }
        val vertical = abs(travel.dy) * pixelSize.height
        val meters = hypot(horizontal, vertical)
        if (meters == 0.0 && reels == 0) return

        val watchedMs = streakCounter.onReels(SystemClock.uptimeMillis(), reels)
        val progress = app.repository.recordScroll(sourcePackage, meters, reels, watchedMs)
        if (reels > 0) app.repository.recordStreak(streakCounter.streak)
        if (progress == null) return
        if (sourcePackage in menuApps) {
            overlay?.onMenuScroll(progress)
        } else {
            overlay?.onScroll(progress, streakCounter.streak)
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (isConnected) {
            unregisterReceiver(screenReceiver)
            stopScreenClock()
            overlay?.close()
        }
        super.onDestroy()
    }

    private fun startScreenClock() {
        if (screenOnSinceMs != null) return
        screenOnSinceMs = SystemClock.elapsedRealtime()
        handler.postDelayed(screenTick, SCREEN_TICK_MS)
    }

    private fun stopScreenClock() {
        handler.removeCallbacks(screenTick)
        saveScreenTime()
        screenOnSinceMs = null
    }

    private fun saveScreenTime() {
        val since = screenOnSinceMs ?: return
        val now = SystemClock.elapsedRealtime()
        app.repository.recordScreenTime(now - since)
        screenOnSinceMs = now
    }

    private fun AccessibilityEvent.toSample(sourcePackage: String): ScrollSample {
        // Android uses -1 in both fields to mean "not reported".
        val hasDelta = scrollDeltaX != -1 || scrollDeltaY != -1
        return ScrollSample(
            packageName = sourcePackage,
            className = className?.toString().orEmpty(),
            scrollX = scrollX,
            scrollY = scrollY,
            deltaX = scrollDeltaX.takeIf { hasDelta },
            deltaY = scrollDeltaY.takeIf { hasDelta },
            fromIndex = fromIndex,
            toIndex = toIndex,
            timeMs = eventTime,
        )
    }

    private companion object {
        const val SCREEN_TICK_MS = 15_000L
    }
}
