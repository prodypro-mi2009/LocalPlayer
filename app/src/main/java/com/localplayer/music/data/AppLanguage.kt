/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** The interface languages (each shown by its own name). Music metadata is never translated. */
enum class AppLanguage(val tag: String, val nativeName: String) {
    ENGLISH("en", "English"),
    GREEK("el", "Ελληνικά"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français"),
    GERMAN("de", "Deutsch"),
    ;

    companion object {
        /** Unknown / missing value -> [systemTag] if it is supported, otherwise English. */
        fun fromTag(tag: String?, systemTag: String = Locale.getDefault().language): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: entries.firstOrNull { it.tag == systemTag } ?: ENGLISH

        /**
         * Wraps [base] so every resource lookup (strings.xml / values-el) uses the saved language. The app is shipped as
         * an APK with all languages inside, so no downloaded language packs are involved.
         */
        @SuppressLint("AppBundleLocaleChanges")
        fun wrap(base: Context): Context {
            val saved = base.getSharedPreferences(AppSettings.PREFS_NAME, Context.MODE_PRIVATE)
                .getString(AppSettings.KEY_LANGUAGE, null)
            val locale = Locale.forLanguageTag(fromTag(saved).tag)
            Locale.setDefault(locale)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            return base.createConfigurationContext(config)
        }
    }
}
