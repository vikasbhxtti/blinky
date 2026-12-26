package com.thumbmiles.app

import android.app.Application
import com.thumbmiles.app.data.ScrollRepository
import com.thumbmiles.app.data.SettingsStore
import com.thumbmiles.app.tracking.ReelDetector
import com.thumbmiles.app.tracking.StreakCounter
import com.thumbmiles.app.tracking.extraReelApps
import com.thumbmiles.app.tracking.knownReelApps
import kotlinx.coroutines.flow.MutableStateFlow

/** Holds the two objects shared by the screens and the tracking service. */
class BlinkyApp : Application() {
    val repository by lazy { ScrollRepository(this) }
    val settings by lazy { SettingsStore(this) }

    /** True while the app itself is on screen, so the overlay can stay out of its way. */
    val isOpen = MutableStateFlow(false)

    /** Switches tracking off until the user turns it back on. Set while the tracking service is running. */
    var pauseTracking: (() -> Unit)? = null

    /** Switches the tracking service off at once when another app opens. Set while Blinky looks after its own switch. */
    var leaveFeedEarly: (() -> Unit)? = null

    /** These outlive the tracking service, which comes and goes as feeds open and close. */
    val streakCounter = StreakCounter()
    val reelDetector = ReelDetector(knownReelApps + extraReelApps)
}
