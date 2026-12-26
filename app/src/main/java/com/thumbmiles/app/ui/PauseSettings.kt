package com.thumbmiles.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.thumbmiles.app.data.Settings
import com.thumbmiles.app.tracking.pausesFor
import com.thumbmiles.app.tracking.withPause
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What to do about bank apps until Blinky can look after its own switch. */
@Composable
internal fun PauseSettings(settings: Settings, isTracking: Boolean, onChange: ((Settings) -> Settings) -> Unit, onPause: () -> Unit) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    var isExplaining by rememberSaveable { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onSurface
    Card {
        ActionRow("Make this automatic", ink) { isExplaining = true }
        Divider()
        Toggle(
            "Pause when one opens",
            "Switches Blinky off, because some of these apps won't open while it's on.",
            settings.pauseForPrivateApps,
        ) { on -> onChange { it.copy(pauseForPrivateApps = on) } }
        if (settings.pauseForPrivateApps) {
            Divider()
            ActionRow("Choose which apps", ink) { isChoosing = true }
        }
        if (isTracking) {
            Divider()
            ActionRow("Pause now", ink, onPause)
        }
    }
    Quiet(
        "You switch Blinky back on afterwards. For a quick way, open Blinky in Android's accessibility settings and " +
            "turn on its shortcut. Then holding both volume keys for a few seconds switches it back on.",
    )
    if (isChoosing) PauseAppsDialog(settings, onChange, onClose = { isChoosing = false })
    if (isExplaining) AutomaticDialog(onClose = { isExplaining = false })
}

@Composable
private fun AutomaticDialog(onClose: () -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text("Never think about it again") },
    text = {
        Text(
            "Blinky can switch itself on inside apps like Instagram and off everywhere else, so bank apps just open. " +
                "Android only lets it do that after a one-time setup with a computer and a USB cable. The steps are " +
                "on Blinky's GitHub page, under Install from a computer.",
        )
    },
    confirmButton = { TextButton(onClick = onClose) { Text("Got it") } },
)

private class InstalledApp(val packageName: String, val label: String)

/** Every app on the phone, with the ones that already pause Blinky first. */
@Composable
internal fun PauseAppsDialog(settings: Settings, onChange: ((Settings) -> Settings) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val apps by produceState<List<InstalledApp>?>(null) {
        value = withContext(Dispatchers.IO) { context.installedApps() }
            // Sorted once, so rows don't jump when switched.
            .sortedWith(compareBy({ !settings.pausesFor(it.packageName, it.label) }, { it.label.lowercase() }))
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Pause for these apps") },
        text = {
            val list = apps
            if (list == null) {
                CircularProgressIndicator(Modifier.padding(24.dp))
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(list, key = { it.packageName }) { app ->
                        Toggle(app.label, null, settings.pausesFor(app.packageName, app.label)) { on ->
                            onChange { it.withPause(app.packageName, app.label, on) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } },
    )
}

private fun Context.installedApps(): List<InstalledApp> =
    packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .map { it.activityInfo.applicationInfo }
        .distinctBy { it.packageName }
        .filter { it.packageName != packageName }
        .map { InstalledApp(it.packageName, it.loadLabel(packageManager).toString()) }
