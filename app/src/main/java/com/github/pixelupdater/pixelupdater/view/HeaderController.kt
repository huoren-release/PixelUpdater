/*
 * SPDX-FileCopyrightText: 2025 Pixel Updater contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.github.pixelupdater.pixelupdater.view

import android.app.Activity
import android.widget.TextView
import com.github.pixelupdater.pixelupdater.R

/**
 * Drives the two-title header from a page's scroll offset.
 *
 * Pages with a big title (the first row of the content, see
 * `preference_header_title.xml` / `fragment_home.xml`) fade it out as it slides
 * under the bar and fade the small title in; pages without one simply show the
 * small title at full alpha.
 *
 * Two distances matter:
 *
 * - `clippedDistance`: where the big title's text has just slid under the bar.
 *   It is `paddingTop + row height - bottom margin`.
 * - `collapsedDistance`: the snap target, a little further
 *   (`header_collapsed_extra`), so a collapsed page keeps the same
 *   text-to-first-card distance as an expanded one.
 */
class HeaderController(
    private val activity: Activity,
    private val hasLargeTitle: Boolean,
) {
    private val collapsedTitle: TextView? = activity.findViewById(R.id.collapsed_title)

    private val appearDistance =
        activity.resources.getDimensionPixelSize(R.dimen.header_appear_distance)
    private val collapsedDistance = activity.resources
        .getDimensionPixelSize(R.dimen.header_list_top_padding) +
            activity.resources.getDimensionPixelSize(R.dimen.header_title_space) -
            activity.resources.getDimensionPixelSize(R.dimen.header_title_gap) +
            activity.resources.getDimensionPixelSize(R.dimen.header_collapsed_extra)
    // The big title is fully faded out just before it slides under the bar, so
    // the two fades never overlap and the small one lands exactly on the snap.
    private val fadeDistance = (collapsedDistance - appearDistance).coerceAtLeast(1)
    private val slop = (2 * activity.resources.displayMetrics.density).toInt()

    private var snapping = false

    /** Sets the page title and puts the header into its default state. */
    fun bind(title: CharSequence) {
        val collapsed = collapsedTitle ?: return
        collapsed.text = title
        collapsed.alpha = if (hasLargeTitle) 0f else 1f
    }

    /** Called on every scroll frame with the current offset. */
    fun onScrolled(offset: Int, bigTitle: TextView?) {
        if (!hasLargeTitle) {
            return
        }

        val collapsed = collapsedTitle ?: return
        bigTitle?.alpha = (1f - offset.toFloat() / fadeDistance).coerceIn(0f, 1f)
        collapsed.alpha = ((offset - fadeDistance).toFloat() / appearDistance).coerceIn(0f, 1f)
    }

    /**
     * Snaps to the nearer end when the scroll comes to rest between the two
     * states. [smoothBy] is only called when a snap is actually needed.
     */
    fun settle(offset: Int, maxScroll: Int, smoothBy: (Int) -> Unit) {
        if (!hasLargeTitle) {
            return
        }

        if (snapping) {
            // The scroll just came to rest at the end of our own snap.
            snapping = false
            return
        }

        if (offset <= slop || offset >= collapsedDistance - slop) {
            return
        }

        val target = if (offset * 2 < collapsedDistance) 0 else collapsedDistance
        if (target > maxScroll) {
            // The content is too short to reach the collapsed state.
            return
        }

        snapping = true
        smoothBy(target - offset)
    }
}
