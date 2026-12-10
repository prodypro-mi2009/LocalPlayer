/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguageTest {
    @Test fun savedTagWins() {
        assertEquals(AppLanguage.GREEK, AppLanguage.fromTag("el", systemTag = "en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en", systemTag = "el"))
    }

    @Test fun missingOrUnknownFollowsSupportedSystemLanguageElseEnglish() {
        assertEquals(AppLanguage.GREEK, AppLanguage.fromTag(null, systemTag = "el"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.fromTag(null, systemTag = "de"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(null, systemTag = "ja"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromTag("xx", systemTag = "fr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("xx", systemTag = "ja"))
    }

    @Test fun shippedLanguages() = assertEquals(listOf("en", "el", "es", "fr", "de"), AppLanguage.entries.map { it.tag })

    private fun names(path: String): Set<String> {
        val dir = listOf("app/src/main/res", "src/main/res").map(::File).first { it.exists() }
        return Regex("""<string\s+name="([^"]+)"(?![^>]*translatable="false")""")
            .findAll(File(dir, path).readText()).map { it.groupValues[1] }.toSet()
    }

    /** Resource completeness: every English string has a translation in every shipped language and vice versa. */
    @Test fun allLanguageResourcesAreComplete() {
        val en = names("values/strings.xml")
        for (lang in AppLanguage.entries.filter { it != AppLanguage.ENGLISH }) {
            val other = names("values-${lang.tag}/strings.xml")
            assertEquals("missing in ${lang.tag}", emptySet<String>(), en - other)
            assertEquals("missing in English (${lang.tag})", emptySet<String>(), other - en)
        }
        assertTrue(en.contains("settings_language") && en.contains("settings_tab_order"))
    }
}
