package com.thumbmiles.app.tracking

/** Debug builds also count reels in the bundled test app (the :reelsim module). */
internal val extraReelApps: Map<String, ReelAppKind> =
    mapOf("com.thumbmiles.reelsim" to ReelAppKind.Mixed)
