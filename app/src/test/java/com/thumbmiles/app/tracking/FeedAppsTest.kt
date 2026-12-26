package com.thumbmiles.app.tracking

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedAppsTest {
    @Test
    fun `every app with counted reels can show the counter`() {
        assertTrue(feedApps.containsAll(knownReelApps.keys))
    }

    @Test
    fun `nothing is shown over chats, browsers or the phone's own screens`() {
        val others = listOf(
            "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "com.google.android.apps.messaging",
            "com.android.chrome", "com.android.settings", "com.android.systemui",
        )
        others.forEach { assertFalse(it, it in feedApps) }
    }
}
