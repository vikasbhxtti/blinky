package com.thumbmiles.app

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thumbmiles.app.facts.Reminder
import com.thumbmiles.app.facts.shareText
import com.thumbmiles.app.overlay.ReminderScreen
import com.thumbmiles.app.tracking.AutoSwitchService
import com.thumbmiles.app.tracking.canShowPauseNotice
import com.thumbmiles.app.tracking.canSwitchItself
import com.thumbmiles.app.ui.GreetingScreen
import com.thumbmiles.app.ui.HomeScreen
import com.thumbmiles.app.ui.SettingsPage
import com.thumbmiles.app.ui.SetupScreen
import com.thumbmiles.app.ui.BlinkyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The status bar sits on yellow, so its icons start out dark. The home screen lightens them at night.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT))
        // The tab bar already sits on a solid strip, so the system needn't tint behind its buttons.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        setContent { BlinkyRoot(application as BlinkyApp) }
    }
}

@Composable
private fun BlinkyRoot(app: BlinkyApp) {
    val context = LocalContext.current
    val stats by app.repository.stats.collectAsStateWithLifecycle()
    val settings by app.settings.flow.collectAsStateWithLifecycle()
    var canSwitchItself by remember { mutableStateOf(context.canSwitchItself()) }
    var isServiceOn by remember { mutableStateOf(context.isTrackerEnabled()) }
    val isTracking = if (canSwitchItself) settings.isAutoOn == true else isServiceOn
    var isGreetingOpen by rememberSaveable { mutableStateOf(!settings.hasSeenIntro) }
    var isSetupOpen by rememberSaveable { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Reminder?>(null) }

    fun closeSetup() {
        isSetupOpen = false
    }

    fun finishGreeting(reelLimit: Int, minuteLimit: Int) {
        app.settings.update { it.copy(hasSeenIntro = true, reelLimit = reelLimit, minuteLimit = minuteLimit) }
        isGreetingOpen = false
        isSetupOpen = !isTracking
    }

    /** Someone who has paused has seen the explanation already, so they go straight to the switch. */
    fun turnOn() {
        if (settings.pausedFor != null && !canSwitchItself) context.openAccessibilitySettings() else isSetupOpen = true
    }

    val askToNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LifecycleResumeEffect(Unit) {
        app.isOpen.value = true
        isServiceOn = context.isTrackerEnabled()
        canSwitchItself = context.canSwitchItself()
        // Someone who had already switched Blinky on has agreed to this.
        val hasAgreed = isServiceOn || settings.pausedFor != null
        if (canSwitchItself && settings.isAutoOn == null && hasAgreed) {
            app.settings.update { it.copy(isAutoOn = true, pausedFor = null) }
        }
        AutoSwitchService.startIfReady(context)
        if (isServiceOn && !canSwitchItself && isSetupOpen) closeSetup()
        app.repository.refresh()
        onPauseOrDispose { app.isOpen.value = false }
    }

    BlinkyTheme(settings.textPercent) {
        Box(Modifier.fillMaxSize()) {
            val current = stats
            if (current != null) { // The first load takes a few milliseconds.
                // Screen readers shouldn't wander into a page that's covered.
                val isCovered = isGreetingOpen || isSetupOpen || preview != null
                Box(if (isCovered) Modifier.clearAndSetSemantics {} else Modifier) {
                    HomeScreen(
                        stats = current,
                        settings = settings,
                        isTracking = isTracking,
                        onTurnOn = ::turnOn,
                        onShare = {
                            context.share(shareText(current.today.meters, current.today.reels, settings.units))
                        },
                        loadApps = app.repository::appsBetween,
                    ) {
                        SettingsPage(
                            settings = settings,
                            isTracking = isTracking,
                            canSwitchItself = canSwitchItself,
                            onSwitch = { isOn ->
                                app.settings.update { it.copy(isAutoOn = isOn) }
                                AutoSwitchService.startIfReady(context)
                            },
                            onChange = app.settings::update,
                            onPreview = { preview = it },
                            onGreeting = { isGreetingOpen = true },
                            onTurnOn = ::turnOn,
                            onPause = {
                                app.pauseTracking?.invoke()
                                isServiceOn = false
                            },
                            onOpenAccessibility = context::openAccessibilitySettings,
                            onDeleteHistory = app.repository::clear,
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = isSetupOpen,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                BackHandler(onBack = ::closeSetup)
                // A surface keeps taps from reaching the page behind.
                Surface {
                    SetupScreen(
                        units = settings.units,
                        canSwitchItself = canSwitchItself,
                        onAgree = {
                            app.settings.update { it.copy(isAutoOn = true) }
                            AutoSwitchService.startIfReady(context)
                            closeSetup()
                        },
                        onOpenAccessibility = context::openAccessibilitySettings,
                        onOpenAppInfo = context::openAppInfo,
                        onNotNow = ::closeSetup,
                    )
                }
            }
            AnimatedVisibility(visible = isGreetingOpen, enter = slideInVertically { it }, exit = slideOutVertically { -it }) {
                GreetingScreen(
                    settings = settings,
                    onDone = ::finishGreeting,
                    onClose = if (settings.hasSeenIntro) ({ isGreetingOpen = false }) else null,
                )
            }
            val needsAsking = isTracking && !canSwitchItself && settings.pauseForPrivateApps && !settings.hasAskedToNotify
            if (needsAsking && !isGreetingOpen && !isSetupOpen && !context.canShowPauseNotice()) {
                PauseReminderQuestion { isWanted ->
                    app.settings.update { it.copy(hasAskedToNotify = true) }
                    if (isWanted) askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            preview?.let { shown ->
                BackHandler { preview = null }
                ReminderScreen(shown, settings.playNote, onStop = { preview = null }, onKeepGoing = { preview = null })
            }
        }
    }
}

/** Asked once, before Android's own question, which doesn't say what the notification is for. */
@Composable
private fun PauseReminderQuestion(onAnswer: (isWanted: Boolean) -> Unit) = AlertDialog(
    onDismissRequest = { onAnswer(false) },
    title = { Text("Want a reminder after banking?") },
    text = {
        Text(
            "Some bank and ID apps won't open while Blinky is on, so it switches itself off for them. " +
                "A quiet notification can remind you to switch it back on.",
        )
    },
    confirmButton = { TextButton(onClick = { onAnswer(true) }) { Text("Remind me") } },
    dismissButton = { TextButton(onClick = { onAnswer(false) }) { Text("No thanks") } },
)

private fun Context.isTrackerEnabled(): Boolean =
    getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo.serviceInfo.packageName == packageName }

private fun Context.openAccessibilitySettings() =
    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

private fun Context.openAppInfo() =
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))

private fun Context.share(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, null))
}
