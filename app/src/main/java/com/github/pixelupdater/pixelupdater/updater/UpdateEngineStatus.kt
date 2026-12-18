/*
 * SPDX-FileCopyrightText: 2023 Andrew Gunnerson
 * SPDX-FileContributor: Modified by Pixel Updater contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.github.pixelupdater.pixelupdater.updater

/**
 * Must match AOSP's system/update_engine/client_library/include/update_engine/update_status.h.
 */
@Suppress("MemberVisibilityCanBePrivate")
object UpdateEngineStatus {
    const val IDLE = 0
    const val CHECKING_FOR_UPDATE = 1
    const val UPDATE_AVAILABLE = 2
    const val DOWNLOADING = 3
    const val VERIFYING = 4
    const val FINALIZING = 5
    const val UPDATED_NEED_REBOOT = 6
    const val REPORTING_ERROR_EVENT = 7
    const val ATTEMPTING_ROLLBACK = 8
    const val DISABLED = 9
    const val NEED_PERMISSION_TO_UPDATE = 10
    const val CLEANUP_PREVIOUS_UPDATE = 11

    /**
     * True only for the statuses the engine reports while it is actually applying a
     * payload; those are the ones that end with an onPayloadApplicationComplete().
     * Everything else (e.g. [CLEANUP_PREVIOUS_UPDATE], the post-reboot snapshot merge)
     * is housekeeping and must not be mistaken for an update in flight.
     */
    @JvmStatic
    fun isUpdateInProgress(status: Int): Boolean =
        status == DOWNLOADING || status == VERIFYING || status == FINALIZING

    private val STRINGS = arrayOf(
        UpdateEngineStatus::IDLE.name,
        UpdateEngineStatus::CHECKING_FOR_UPDATE.name,
        UpdateEngineStatus::UPDATE_AVAILABLE.name,
        UpdateEngineStatus::DOWNLOADING.name,
        UpdateEngineStatus::VERIFYING.name,
        UpdateEngineStatus::FINALIZING.name,
        UpdateEngineStatus::UPDATED_NEED_REBOOT.name,
        UpdateEngineStatus::REPORTING_ERROR_EVENT.name,
        UpdateEngineStatus::ATTEMPTING_ROLLBACK.name,
        UpdateEngineStatus::DISABLED.name,
        UpdateEngineStatus::NEED_PERMISSION_TO_UPDATE.name,
        UpdateEngineStatus::CLEANUP_PREVIOUS_UPDATE.name,
    )

    init {
        assert(STRINGS.size == CLEANUP_PREVIOUS_UPDATE + 1)
    }

    @JvmStatic
    fun toString(status: Int): String {
        val text = if (status in STRINGS.indices) {
            STRINGS[status]
        } else {
            "<unknown>"
        }

        return "$status/$text"
    }
}
