package com.thumbmiles.app.tracking

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * Parts of the phone that scroll but aren't really apps, so nothing is shown over them: home screens with their app drawers,
 * system menus and the keyboard.
 */
fun Context.findMenuApps(): Set<String> {
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val launchers = packageManager.queryIntentActivities(home, PackageManager.MATCH_ALL)
        .map { it.activityInfo.packageName }
    val keyboard = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        ?.substringBefore('/')
    return systemMenus + launchers + listOfNotNull(keyboard)
}

private val systemMenus = setOf(
    "com.android.systemui", // Notifications, quick settings and, on some phones, recent apps.
    "com.android.settings",
    // Phone search that opens from the home screen or app drawer as an app of its own.
    "com.samsung.android.app.galaxyfinder",
    "com.android.quicksearchbox", // Xiaomi, Redmi and POCO
    "com.heytap.quicksearchbox", // OnePlus, Oppo and realme
)
