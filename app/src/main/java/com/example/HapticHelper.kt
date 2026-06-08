package com.example

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Enhanced Tactile Haptic Feedback Engine for MusicApp.
 * Exposes a clean, high-fidelity tactile feedback API utilizing standard Android haptic constants.
 */
class AppHapticFeedback(private val view: View) {

    /**
     * Standard keyboard click/tap. Extremely clean, low latency, and supported on all devices.
     * Ideal for general navigation buttons, tab clicks, and small list items.
     */
    fun click() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    /**
     * Standard virtual key feedback. Usually slightly stronger than KEYBOARD_TAP.
     * Great for major actions like Play/Pause, Next, and Add/Delete items.
     */
    fun majorClick() {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    /**
     * Tiny mechanical-like dial or tick feedback. Highly satisfying for dragging Sliders or Swiping list items.
     */
    fun tick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            // HapticFeedbackConstants.TEXT_HANDLE_DRAG = 9
            view.performHapticFeedback(9)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    /**
     * Standard long-press tactile shock.
     */
    fun longPress() {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    /**
     * Satisfying double-pulse confirm feedback. Falls back gracefully on older Android versions.
     */
    fun success() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // HapticFeedbackConstants.CONFIRM = 16
            view.performHapticFeedback(16)
        } else {
            // Manual short double-tap fallback
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            view.postDelayed({
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }, 100)
        }
    }

    /**
     * Staccato triple-pulse reject/warning feedback. Falls back gracefully on older Android versions.
     */
    fun reject() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // HapticFeedbackConstants.REJECT = 17
            view.performHapticFeedback(17)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    /**
     * Slight dragging bump feel, excellent when a drag threshold (gesture limit) is met.
     */
    fun thresholdActivated() {
        if (Build.VERSION.SDK_INT >= 34) {
            // HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE = 23
            view.performHapticFeedback(23)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }
}

/**
 * Access the AppHapticFeedback engine within Compose screens.
 */
@Composable
fun rememberAppHapticFeedback(): AppHapticFeedback {
    val view = LocalView.current
    return remember(view) { AppHapticFeedback(view) }
}
