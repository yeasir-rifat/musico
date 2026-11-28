package io.github.yeasirrifat.musico.android

import android.app.Activity
import android.os.Build
import android.view.Display
import android.view.View

/**
 * Asks the system for the display's highest refresh rate at the current resolution.
 *
 * Many phones (Xiaomi/MIUI, Samsung, OnePlus) keep a window at 60 Hz unless the app names a display
 * mode itself, so a 90/120/144 Hz panel feels like 60 Hz in scrolling and animation. Called on create and
 * on every resume, since the mode list can change (display switch, battery saver, a foldable opening).
 */
internal object HighRefreshRate {
    fun apply(activity: Activity) {
        val window = activity.window
        val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay
        }
        if (display != null) {
            val current = display.mode
            // Same resolution only: a different one would make the panel re-sync (a visible flicker).
            val best = display.supportedModes
                .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
                .maxByOrNull { it.refreshRate }
            if (best != null) {
                val attrs = window.attributes
                if (attrs.preferredDisplayModeId != best.modeId || attrs.preferredRefreshRate != best.refreshRate) {
                    attrs.preferredDisplayModeId = best.modeId
                    attrs.preferredRefreshRate = best.refreshRate
                    window.attributes = attrs
                }
            }
        }
        // Android 15+: variable-refresh panels pick the rate per frame; ask for the high category.
        if (Build.VERSION.SDK_INT >= 35) {
            window.decorView.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
        }
    }
}
