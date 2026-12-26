package com.thumbmiles.app.tracking

/**
 * Apps made for scrolling through content. The counter and pop-ups only appear over these. Everything else, such as
 * chats, maps, settings and the home screen, still adds distance, but nothing is shown over it.
 */
val feedApps: Set<String> = knownReelApps.keys + extraReelApps.keys + setOf(
    "com.instagram.lite",
    "com.instagram.barcelona", // Threads
    "com.facebook.lite",
    "com.zhiliaoapp.musically.go", // TikTok Lite
    "com.twitter.android", // X
    "com.reddit.frontpage",
    "com.pinterest",
    "com.linkedin.android",
    "com.tumblr",
    "com.quora.android",
    "xyz.blueskyweb.app", // Bluesky
    "in.mohalla.video", // Moj
    "in.mohalla.sharechat",
    "com.eterno.shortvideos", // Josh
)
