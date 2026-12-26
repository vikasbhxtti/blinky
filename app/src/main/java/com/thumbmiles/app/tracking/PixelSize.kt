package com.thumbmiles.app.tracking

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display

/** The real-world size of one pixel, in metres. */
data class PixelSize(val width: Double, val height: Double)

/**
 * Phones can run below their panel's own resolution, which makes each pixel bigger. The reported DPI
 * still describes the panel, so it has to be scaled to match.
 */
@Suppress("DEPRECATION") // The replacement needs a visual context, which a service doesn't have.
fun Context.pixelSize(): PixelSize {
    val metrics = resources.displayMetrics
    val display = getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
    val inUse = DisplayMetrics().also(display::getRealMetrics)
    val panel = display.mode
    val scale = minOf(inUse.widthPixels, inUse.heightPixels).toFloat() /
        minOf(panel.physicalWidth, panel.physicalHeight)
    return PixelSize(
        width = metersPerPixel(metrics.xdpi * scale, metrics.densityDpi),
        height = metersPerPixel(metrics.ydpi * scale, metrics.densityDpi),
    )
}
