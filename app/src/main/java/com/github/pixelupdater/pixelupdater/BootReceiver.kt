/*
 * SPDX-FileCopyrightText: 2025 Pixel Updater contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.github.pixelupdater.pixelupdater

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.github.pixelupdater.pixelupdater.updater.UpdaterJob

/**
 * Registers the periodic update check again after a reboot or an in-place
 * update of the app.
 *
 * The job is persisted, so it normally comes back on its own. This covers the
 * cases where it does not: an older build cancelled every job when the system
 * trimmed the app out of memory, and the app is only launched again when the
 * user opens it - which can be days later. The first run is skipped so that
 * booting the phone does not immediately start a network operation.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> Unit
            else -> return
        }

        Log.i(TAG, "Re-scheduling the periodic update check (${intent.action})")
        UpdaterJob.schedulePeriodic(context, true)
    }

    companion object {
        private val TAG = BootReceiver::class.java.simpleName
    }
}
