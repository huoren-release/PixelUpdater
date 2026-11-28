/*
 * SPDX-FileCopyrightText: 2025 Pixel Updater contributors
 * SPDX-FileContributor: Modified by Pixel Updater contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.github.pixelupdater.pixelupdater

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import android.util.Log
import java.util.Locale

/**
 * Per-app language handling. The app ships with en, ru, uk and zh-rCN, but the
 * system's per-app language picker is not available on every build (and not on
 * every device), so the language is chosen in-app instead.
 */
object AppLocale {
    const val SYSTEM = "system"
    const val DEFAULT = "zh-CN"

    private const val TAG = "AppLocale"
    private val SUPPORTED = setOf(SYSTEM, "zh-CN", "en", "ru", "uk")

    fun sanitize(value: String?): String =
        if (value != null && value in SUPPORTED) value else DEFAULT

    private fun localesFor(value: String): LocaleList =
        if (value == SYSTEM) LocaleList.getEmptyLocaleList()
        else LocaleList.forLanguageTags(value)

    /**
     * Applies the language override. Setting the same value again is a no-op so
     * this is safe to call on every process start.
     */
    fun apply(context: Context, value: String) {
        val manager = context.getSystemService(LocaleManager::class.java) ?: return
        val desired = localesFor(sanitize(value))

        if (sameLocales(manager.applicationLocales, desired)) {
            return
        }

        Log.i(TAG, "Setting app locales to '${desired.toLanguageTags()}'")

        try {
            manager.applicationLocales = desired
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set app locales", e)
        }
    }

    private fun sameLocales(current: LocaleList, desired: LocaleList): Boolean {
        if (current.isEmpty || desired.isEmpty) {
            return current.isEmpty && desired.isEmpty
        }
        val a = current[0]
        val b = desired[0]
        return a.language == b.language && (b.country.isEmpty() || a.country == b.country)
    }

    /**
     * Returns a base context whose resources use the selected language.
     *
     * The framework's per-app locale API is not reliable for an app that is
     * installed as a privileged system app (it fails silently), so the language
     * is forced by overriding the context's configuration instead. Call this
     * from `attachBaseContext()` of the Application and every Activity.
     */
    fun wrap(base: Context): Context {
        val value = sanitize(Preferences(base).language)

        if (value == SYSTEM) {
            return base
        }

        Log.i(TAG, "Overriding the context locale with '$value'")

        return try {
            val configuration = Configuration(base.resources.configuration)
            configuration.setLocale(Locale.forLanguageTag(value))
            configuration.setLocales(LocaleList.forLanguageTags(value))
            base.createConfigurationContext(configuration)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to override the context locale", e)
            base
        }
    }

    /** Applies the stored preference, which defaults to Simplified Chinese. */
    fun applyStored(context: Context) = apply(context, Preferences(context).language)
}
