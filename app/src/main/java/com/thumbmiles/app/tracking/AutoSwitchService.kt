package com.thumbmiles.app.tracking

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import com.thumbmiles.app.BlinkyApp
import com.thumbmiles.app.MainActivity
import com.thumbmiles.app.R

/** Watches which app is open, and keeps the accessibility service on only inside feed apps. */
class AutoSwitchService : Service() {
    private val app get() = application as BlinkyApp
    private val handler = Handler(Looper.getMainLooper())
    private val rules = SwitchRules()
    private lateinit var switch: ServiceSwitch
    private lateinit var frontApp: FrontApp
    private var screenOnSinceMs: Long? = null
    private var wasLeaving = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_ON) start() else stop()
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            if (app.settings.current.isAutoOn != true || !canSwitchItself()) {
                if (canSwitchItself()) switch.turnOff()
                stopSelf()
                return
            }
            screenOnSinceMs?.let { if (SystemClock.elapsedRealtime() - it >= SCREEN_TICK_MS) saveScreenTime() }
            val isFeedOpen = isFeedOpen()
            when (if (isFeedOpen == null) SwitchTo.Nothing else rules.decide(isFeedOpen, frontApp.openedAtMs, switch.isOn, System.currentTimeMillis())) {
                SwitchTo.On -> switch.turnOn()
                SwitchTo.Off -> switch.turnOff()
                SwitchTo.UserTurnedOff -> app.settings.update { it.copy(isAutoOn = false) }
                SwitchTo.Nothing -> Unit
            }
            handler.postDelayed(this, CHECK_MS)
        }
    }

    /** Null while a feed is changing screens, or has only just started to close. */
    private fun isFeedOpen(): Boolean? {
        val isFeed = frontApp.find() in feedApps
        val hasJustPaused = frontApp.isLeaving && !wasLeaving
        wasLeaving = frontApp.isLeaving
        return if (isFeed && hasJustPaused) null else isFeed && !frontApp.isLeaving
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        showOngoingNotice()
        switch = ServiceSwitch(this)
        frontApp = FrontApp(this)
        app.leaveFeedEarly = {
            switch.turnOff()
            rules.onLeftEarly(System.currentTimeMillis())
        }
        registerReceiver(screenReceiver, IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_SCREEN_OFF) })
        if (getSystemService(PowerManager::class.java).isInteractive) start()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        unregisterReceiver(screenReceiver)
        stop()
        app.leaveFeedEarly = null
        super.onDestroy()
    }

    private fun start() {
        if (screenOnSinceMs != null) return
        screenOnSinceMs = SystemClock.elapsedRealtime()
        handler.post(tick)
    }

    private fun stop() {
        handler.removeCallbacks(tick)
        saveScreenTime()
        screenOnSinceMs = null
        if (!canSwitchItself()) return
        switch.turnOff()
        rules.onLeftEarly(System.currentTimeMillis())
    }

    private fun saveScreenTime() {
        val now = SystemClock.elapsedRealtime()
        app.repository.recordScreenTime(now - (screenOnSinceMs ?: return))
        screenOnSinceMs = now
    }

    private fun showOngoingNotice() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Running", NotificationManager.IMPORTANCE_MIN),
        )
        val openBlinky = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notice = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_nap)
            .setContentTitle("Blinky is ready")
            .setContentText("It wakes up in apps like Instagram, and stays off everywhere else.")
            .setContentIntent(openBlinky)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTICE_ID, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTICE_ID, notice)
        }
    }

    companion object {
        private const val CHANNEL = "running"
        private const val NOTICE_ID = 2
        private const val CHECK_MS = 500L
        private const val SCREEN_TICK_MS = 15_000L

        /** Does nothing until the one-time setup is done, or if the user has switched Blinky off. */
        fun startIfReady(context: Context) {
            val app = context.applicationContext as BlinkyApp
            if (app.settings.current.isAutoOn == true && context.canSwitchItself()) {
                try {
                    context.startForegroundService(Intent(context, AutoSwitchService::class.java))
                } catch (_: IllegalStateException) {
                    // Android can refuse this while Blinky is in the background. Opening Blinky starts it.
                }
            }
        }
    }
}

/** Carries on after the phone restarts or Blinky is updated. */
class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)) {
            AutoSwitchService.startIfReady(context)
        }
    }
}
