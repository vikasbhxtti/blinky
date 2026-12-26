package com.thumbmiles.app

import android.app.Application
import com.thumbmiles.app.data.ScrollRepository
import com.thumbmiles.app.data.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow

/** Holds the two objects shared by the screens and the tracking service. */
class BlinkyApp : Application() {
    val repository by lazy { ScrollRepository(this) }
    val settings by lazy { SettingsStore(this) }

    /** True while the app itself is on screen, so the overlay can stay out of its way. */
    val isOpen = MutableStateFlow(false)
}
