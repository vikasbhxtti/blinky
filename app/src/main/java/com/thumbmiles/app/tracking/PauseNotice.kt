package com.thumbmiles.app.tracking

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.thumbmiles.app.R

private const val CHANNEL = "paused"
private const val NOTICE_ID = 1

/** A quiet reminder that Blinky is off. Tapping it opens the place to switch it back on. */
fun Context.showPauseNotice(appName: String?) {
    val manager = getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(CHANNEL, "Paused", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Reminds you to switch Blinky back on"
        },
    )
    val openSettings = PendingIntent.getActivity(
        this, 0, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS), PendingIntent.FLAG_IMMUTABLE,
    )
    // Without permission to notify, Android drops this and the Today page says it instead.
    manager.notify(
        NOTICE_ID,
        Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_nap)
            .setContentTitle(if (appName == null) "Blinky is paused" else "Blinky is paused for $appName")
            .setContentText("When you're done, tap here and switch it back on.")
            .setContentIntent(openSettings)
            .setAutoCancel(true)
            .build(),
    )
}

fun Context.clearPauseNotice() = getSystemService(NotificationManager::class.java).cancel(NOTICE_ID)

fun Context.canShowPauseNotice(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
