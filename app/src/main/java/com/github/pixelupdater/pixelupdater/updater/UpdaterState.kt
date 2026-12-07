/*
 * SPDX-FileCopyrightText: 2025 Pixel Updater contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.github.pixelupdater.pixelupdater.updater

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * In-process view of a running updater job.
 *
 * The UI lives in the same process as [UpdaterService], but the service owns the
 * [UpdaterThread] and only surfaces progress through its notification. This
 * object mirrors that progress so the home page can show the same steps and
 * progress bar while the user is looking at it.
 */
object UpdaterState {
    data class Running(
        val action: UpdaterThread.Action,
        val type: UpdaterThread.ProgressType? = null,
        val current: Int = 0,
        val max: Int = 0,
    )

    /**
     * How the last install ended.
     *
     * The updater only reports the final result through its notification, so
     * the home page keeps it here to say what actually happened: the OTA itself,
     * and whether Magisk made it onto the inactive slot.
     */
    data class InstallOutcome(
        val otaOk: Boolean,
        /** `null` when this device does not patch Magisk after an OTA. */
        val magiskOk: Boolean? = null,
        /** Extra text for failures that are neither the OTA nor Magisk. */
        val detail: String? = null,
    )

    private val _running = MutableStateFlow<Running?>(null)

    /** The job that is currently running, or `null` when the updater is idle. */
    val running: StateFlow<Running?> = _running

    private val _installOutcome = MutableStateFlow<InstallOutcome?>(null)

    /** Result of the last install, until another action replaces it. */
    val installOutcome: StateFlow<InstallOutcome?> = _installOutcome

    fun installFinished(outcome: InstallOutcome?) {
        _installOutcome.value = outcome
    }

    /**
     * Wall clock at process start, set by [com.github.pixelupdater.pixelupdater.MainApplication].
     *
     * A stored result older than this was produced by an earlier run, so the
     * home page shows "not checked" instead of presenting it as current.
     */
    @Volatile
    var sessionStartedAt: Long = System.currentTimeMillis()

    fun begin(action: UpdaterThread.Action) {
        _running.value = Running(action)
    }

    fun progress(type: UpdaterThread.ProgressType, current: Int, max: Int) {
        _running.value = _running.value?.copy(type = type, current = current, max = max)
    }

    fun finish() {
        _running.value = null
    }
}
