package com.thumbmiles.reelsim

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import kotlin.math.abs

/**
 * Shows numbered pages and logs exactly how far they moved, under the tag "ReelSim".
 *
 * Choose the layout with: adb shell am start -n com.thumbmiles.reelsim/.SimulatorActivity --es mode MODE
 * where MODE is "pager" (ViewPager2), "snap" (a snapping list) or "feed" (an ordinary list). Add
 * "-echo" to "snap" or "feed" to report scrolling the way YouTube does: three times over, and without
 * saying which item is showing.
 */
class SimulatorActivity : Activity() {
    private var pixels = 0L
    private var netPixels = 0L

    private val logger = object : RecyclerView.OnScrollListener() {
        override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
            pixels += abs(dy)
            netPixels += dy
        }

        override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
            if (newState == RecyclerView.SCROLL_STATE_IDLE) Log.i("ReelSim", "pixels=$pixels net=$netPixels")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val view = when (intent.getStringExtra("mode")) {
            "feed" -> list(rowHeight = 500)
            "snap" -> list(rowHeight = MATCH_PARENT).also { PagerSnapHelper().attachToRecyclerView(it) }
            "feed-echo" -> EchoingFrame(this, list(rowHeight = 500, namesItems = false))
            "snap-echo" -> EchoingFrame(
                this,
                list(rowHeight = MATCH_PARENT, namesItems = false)
                    .also { PagerSnapHelper().attachToRecyclerView(it) },
            )
            else -> ViewPager2(this).apply {
                orientation = ViewPager2.ORIENTATION_VERTICAL
                adapter = Pages(MATCH_PARENT)
                (getChildAt(0) as RecyclerView).addOnScrollListener(logger)
            }
        }
        setContentView(view)
    }

    private fun list(rowHeight: Int, namesItems: Boolean = true) = RecyclerView(this).apply {
        layoutManager = object : LinearLayoutManager(context) {
            override fun onInitializeAccessibilityEvent(event: AccessibilityEvent) {
                super.onInitializeAccessibilityEvent(event)
                if (!namesItems) {
                    event.fromIndex = -1
                    event.toIndex = -1
                }
            }
        }
        adapter = Pages(rowHeight)
        addOnScrollListener(logger)
    }

    /** Repeats everything its list reports, twice, under other class names. */
    private class EchoingFrame(context: Context, list: RecyclerView) : FrameLayout(context) {
        init {
            // Leaves room for a bottom bar, so a page is a little shorter than the screen.
            addView(list, LayoutParams(MATCH_PARENT, MATCH_PARENT).apply { bottomMargin = 180 })
        }

        override fun onRequestSendAccessibilityEvent(child: View, event: AccessibilityEvent): Boolean {
            if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
                for (name in listOf("android.view.ViewGroup", "android.widget.FrameLayout")) {
                    val echo = AccessibilityEvent.obtain(event)
                    echo.className = name
                    parent?.requestSendAccessibilityEvent(this, echo)
                }
            }
            return super.onRequestSendAccessibilityEvent(child, event)
        }
    }

    private class Pages(private val rowHeight: Int) : RecyclerView.Adapter<Pages.Holder>() {
        class Holder(val label: TextView) : RecyclerView.ViewHolder(label)

        override fun getItemCount() = 1000

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
            TextView(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, rowHeight)
                gravity = Gravity.CENTER
                textSize = 72f
                setTextColor(Color.WHITE)
            },
        )

        override fun onBindViewHolder(holder: Holder, position: Int) {
            holder.label.text = "${position + 1}"
            holder.label.setBackgroundColor(Color.HSVToColor(floatArrayOf(position * 47f % 360, 0.6f, 0.5f)))
        }
    }
}
