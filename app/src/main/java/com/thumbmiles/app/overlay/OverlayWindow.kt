package com.thumbmiles.app.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.thumbmiles.app.data.CounterSpot

/** A Compose window drawn on top of other apps. It can be shown and hidden repeatedly. */
class OverlayWindow(
    private val context: Context,
    private val params: LayoutParams,
    /** Takes the touches in the window, except where [isInteractiveAt] leaves them to the content. */
    private val onTouch: View.OnTouchListener? = null,
    private val isInteractiveAt: (x: Float, y: Float) -> Boolean = { _, _ -> false },
    private val content: @Composable () -> Unit,
) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var shown: Pair<View, Owner>? = null

    fun show() {
        if (shown != null) return
        val owner = Owner()
        val view = TouchFrame(context, onTouch, isInteractiveAt).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            addView(ComposeView(context).apply { setContent(content) })
        }
        windowManager.addView(view, params)
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        shown = view to owner
    }

    fun hide() {
        val (view, owner) = shown ?: return
        shown = null
        windowManager.removeView(view)
        owner.lifecycle.currentState = Lifecycle.State.DESTROYED
    }

    val isShown get() = shown != null
    val x get() = params.x
    val y get() = params.y

    /** Takes effect the next time the window is shown. */
    fun place(spot: CounterSpot, x: Int, y: Int) {
        params.gravity = spot.gravity
        params.x = x
        params.y = y
    }

    /** Follows a finger that moved right by [dx] and down by [dy], without leaving the screen. */
    fun moveBy(dx: Int, dy: Int) {
        val (view, _) = shown ?: return
        val screen = Rect().also(view::getWindowVisibleDisplayFrame)
        val horizontal = params.gravity and Gravity.HORIZONTAL_GRAVITY_MASK
        val vertical = params.gravity and Gravity.VERTICAL_GRAVITY_MASK
        // Offsets are measured inwards, so they shrink when moving towards the right or bottom edge.
        params.x = slide(params.x, if (horizontal == Gravity.RIGHT) -dx else dx,
            screen.width() - view.width, horizontal == Gravity.CENTER_HORIZONTAL)
        params.y = slide(params.y, if (vertical == Gravity.BOTTOM) -dy else dy,
            screen.height() - view.height, vertical == Gravity.CENTER_VERTICAL)
        windowManager.updateViewLayout(view, params)
    }

    private fun slide(from: Int, by: Int, room: Int, isCentered: Boolean): Int {
        val space = room.coerceAtLeast(0)
        return if (isCentered) (from + by).coerceIn(-space / 2, space / 2) else (from + by).coerceIn(0, space)
    }

    private class TouchFrame(
        context: Context,
        private val onTouch: OnTouchListener?,
        private val isInteractiveAt: (Float, Float) -> Boolean,
    ) : FrameLayout(context) {
        private var isForContent = false

        init {
            setOnTouchListener(onTouch)
        }

        override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
            // Whoever gets the first touch keeps the whole gesture.
            if (event.actionMasked == MotionEvent.ACTION_DOWN) isForContent = isInteractiveAt(event.x, event.y)
            return onTouch != null && !isForContent
        }
    }

    /** Compose needs the lifecycle an activity would normally provide. */
    private class Owner : SavedStateRegistryOwner {
        private val controller = SavedStateRegistryController.create(this)
        override val lifecycle = LifecycleRegistry(this)
        override val savedStateRegistry get() = controller.savedStateRegistry

        init {
            controller.performRestore(Bundle())
        }
    }
}

/** Covers the whole screen, and takes every touch until it is hidden. */
fun fullScreenParams() = LayoutParams(
    LayoutParams.MATCH_PARENT,
    LayoutParams.MATCH_PARENT,
    LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
    LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        LayoutParams.FLAG_LAYOUT_NO_LIMITS or LayoutParams.FLAG_HARDWARE_ACCELERATED,
    PixelFormat.TRANSLUCENT,
).apply {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        fitInsetsTypes = 0
    } else {
        layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
}

/** Wraps its content. The rest of the screen is unaffected. */
fun floatingParams() = LayoutParams(
    LayoutParams.WRAP_CONTENT,
    LayoutParams.WRAP_CONTENT,
    LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
    LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_HARDWARE_ACCELERATED,
    PixelFormat.TRANSLUCENT,
)

private val CounterSpot.gravity: Int
    get() = intArrayOf(Gravity.LEFT, Gravity.CENTER_HORIZONTAL, Gravity.RIGHT)[column] or
        intArrayOf(Gravity.TOP, Gravity.CENTER_VERTICAL, Gravity.BOTTOM)[row]
