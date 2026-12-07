/*
 * SPDX-FileCopyrightText: 2025 Pixel Updater contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.github.pixelupdater.pixelupdater.view

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * The two haptic strengths the UI uses: a tick for switches and buttons, a
 * firmer one for something that opens over the page.
 *
 * Both go through [View.performHapticFeedback] so the system's haptic settings
 * (and a device with haptics turned off) decide what actually happens.
 */
object Haptics {
    private const val DEBOUNCE_MS = 80L

    private var lastLightAt = 0L

    /** Light. Rows are tapped more than once per gesture, so this debounces. */
    fun light(view: View?) {
        val target = view ?: return

        val now = SystemClock.uptimeMillis()
        if (now - lastLightAt < DEBOUNCE_MS) {
            return
        }
        lastLightAt = now

        target.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Heavy, for a menu or dialog that appears. */
    fun heavy(view: View?) {
        view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}
