/*
 * SPDX-FileCopyrightText: 2025 Pixel Updater contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.github.pixelupdater.pixelupdater

import android.content.Context
import android.util.Log
import java.io.File

/**
 * Resolves the directory that log files are written to.
 *
 * The app-specific external directory is preferred so that logs can be opened
 * from a file manager, but it is not always writable: when the app is installed
 * as a privileged system app, that directory can be owned by a different UID,
 * which makes every file operation inside it fail with EACCES.
 *
 * Log output is diagnostics only, so such a directory is skipped and the
 * internal files directory is used instead of letting the failure abort an
 * update.
 */
object LogLocation {
    private const val TAG = "LogLocation"

    /**
     * Returns a writable directory for log files.
     */
    fun directory(context: Context): File {
        val external = context.getExternalFilesDir(null)

        if (external != null) {
            if (isWritable(external)) {
                return external
            }

            Log.w(TAG, "External log directory $external is not writable, using internal storage")
        }

        val internal = File(context.filesDir, "logs")
        internal.mkdirs()
        return internal
    }

    /**
     * Returns a file for log output in [directory].
     */
    fun file(context: Context, name: String): File {
        return File(directory(context), name)
    }

    private fun isWritable(dir: File): Boolean {
        return try {
            dir.mkdirs()
            val probe = File(dir, ".write-test")
            probe.writeText("")
            probe.delete()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Directory $dir is not writable", e)
            false
        }
    }
}