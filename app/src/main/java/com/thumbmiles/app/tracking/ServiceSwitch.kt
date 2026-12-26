package com.thumbmiles.app.tracking

import android.Manifest
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings.Secure

/**
 * Turns Blinky's accessibility service on and off without the user. Android only allows that with a permission that has
 * to be granted from a computer, once. It leaves every other accessibility service as it is.
 */
class ServiceSwitch(private val context: Context) {
    private val resolver = context.contentResolver
    private val service = ComponentName(context, ScrollTrackerService::class.java)

    val isOn get() = service in enabled()

    fun turnOn() {
        if (isOn) return
        save(enabled() + service)
        Secure.putInt(resolver, Secure.ACCESSIBILITY_ENABLED, 1)
    }

    fun turnOff() {
        if (!isOn) return
        val others = enabled() - service
        save(others)
        // Bank apps look at this one too.
        if (others.isEmpty()) Secure.putInt(resolver, Secure.ACCESSIBILITY_ENABLED, 0)
    }

    private fun enabled(): Set<ComponentName> = parseServices(Secure.getString(resolver, Secure.ENABLED_ACCESSIBILITY_SERVICES))

    private fun save(services: Set<ComponentName>) {
        Secure.putString(resolver, Secure.ENABLED_ACCESSIBILITY_SERVICES, services.joinToString(":") { it.flattenToString() })
    }
}

/** Android writes the list as "package/class:package/class", sometimes with shortened class names. */
private fun parseServices(list: String?): Set<ComponentName> =
    list.orEmpty().split(':').mapNotNull(ComponentName::unflattenFromString).toSet()

/** Usage access says which app is open. */
@Suppress("DEPRECATION") // The replacement needs Android 10.
fun Context.canSeeOpenApp(): Boolean = getSystemService(AppOpsManager::class.java)
    .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED

/** True once the one-time setup from a computer is done, so Blinky can look after its own switch. */
fun Context.canSwitchItself(): Boolean = canSeeOpenApp() &&
    checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
