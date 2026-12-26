package com.thumbmiles.app.tracking

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings.Secure
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.thumbmiles.app.BlinkyApp
import com.thumbmiles.app.overlay.OverlayController
import kotlin.math.abs
import kotlin.math.hypot

/** Receives scroll events from every app and turns them into distance, reels and screen time. */
class ScrollTrackerService : AccessibilityService() {
    private val travelCalculator = TravelCalculator()
    private val echoFilter = EchoFilter()
    private val reelDetector get() = app.reelDetector
    private val streakCounter get() = app.streakCounter
    private var overlay: OverlayController? = null
    private val handler = Handler(Looper.getMainLooper())
    private val app get() = application as BlinkyApp

    private var isConnected = false
    private lateinit var pixelSize: PixelSize
    private var screenOnSinceMs: Long? = null
    private val appNames = mutableMapOf<String, String>()
    private var isPausing = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> startScreenClock()
                Intent.ACTION_SCREEN_OFF -> {
                    stopScreenClock()
                    overlay?.onScreenOff()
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
        overlay = OverlayController(this, app)
        app.pauseTracking = { pause(appName = null) }
        clearPauseNotice()
        AutoSwitchService.startIfReady(this) // In case the phone closed it.
        app.settings.update { it.copy(pausedFor = null) }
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
        val sourcePackage = event.packageName?.toString() ?: return
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> onAppOpened(sourcePackage)
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> onScrolled(event, sourcePackage)
        }
    }

    private fun onAppOpened(openedPackage: String) {
        if (openedPackage == packageName) return
        val leaveFeed = app.leaveFeedEarly
        if (leaveFeed != null) {
            if (openedPackage !in feedApps && isOrdinaryApp(openedPackage)) leaveFeed()
            return
        }
        val name = appNames.getOrPut(openedPackage) { appName(openedPackage) }
        if (app.settings.current.pausesFor(openedPackage, name)) pause(name)
    }

    /** The home screen or an app, but not the keyboard, notification shade or other things that open on top of a feed. */
    private fun isOrdinaryApp(packageName: String): Boolean {
        val home = packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
        if (packageName == home?.activityInfo?.packageName) return true
        val keyboard = Secure.getString(contentResolver, Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')
        return packageName != keyboard && packageManager.getLaunchIntentForPackage(packageName) != null
    }

    private fun appName(ofPackage: String): String = try {
        packageManager.getApplicationInfo(ofPackage, 0).loadLabel(packageManager).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        ofPackage // Android hides some system parts from other apps.
    }

    /**
     * Really switches the service off, because bank apps look for any that are on. Android doesn't let an app
     * switch its own service back on, so the user has to.
     */
    private fun pause(appName: String?) {
        if (isPausing) return
        isPausing = true
        app.settings.update { it.copy(pausedFor = appName.orEmpty()) }
        showPauseNotice(appName)
        if (appName != null) {
            Toast.makeText(app, "Blinky is off. If $appName won't open, try it again.", Toast.LENGTH_LONG).show()
        }
        disableSelf()
    }

    private fun onScrolled(event: AccessibilityEvent, sourcePackage: String) {
        if (screenOnSinceMs == null) return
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
        if (sourcePackage in feedApps) {
            overlay?.onFeedScroll(progress, streakCounter.streak)
        } else {
            overlay?.onOtherScroll(progress)
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (isConnected) {
            unregisterReceiver(screenReceiver)
            stopScreenClock()
            overlay?.close()
            app.pauseTracking = null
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
        if (app.leaveFeedEarly == null) app.repository.recordScreenTime(now - since)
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
