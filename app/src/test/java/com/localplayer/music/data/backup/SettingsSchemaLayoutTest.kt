/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSchemaLayoutTest {
    @Test fun layoutAndButtonSettingsAreBackedUp() {
        val v = SettingsSchema.validate(
            mapOf(
                "backButtonSide" to "right",
                "actionRowStyle" to "classic",
                "actionRowSide" to "right",
                "hideFileInfoChip" to true,
                "blurStrength" to 4,
                "artworkBlur" to true,
                "blurEverywhere" to true,
                "gridMode_songs" to true,
                "fadeSeconds" to 5.0,
                "lyricsFill" to true,
            ),
        )
        assertTrue(v.rejected.toString(), v.rejected.isEmpty())
        assertTrue(v.unknown.isEmpty())
        assertEquals(4f, v.valid["blurStrength"])
        assertEquals(5f, v.valid["fadeSeconds"])
    }

    @Test fun outOfRangeAndFractionalNumbersAreRejected() {
        val v = SettingsSchema.validate(mapOf("blurStrength" to 9, "fadeSeconds" to 2.5, "backButtonSide" to "diagonal", "gridMode_unknown" to true))
        assertTrue("blurStrength" in v.rejected)
        assertTrue("fadeSeconds" in v.rejected)
        assertTrue("backButtonSide" in v.rejected)
        assertEquals(listOf("gridMode_unknown"), v.unknown)
    }

    @Test fun everyGridTabIsInTheSchema() {
        SettingsSchema.gridTabs.forEach { (tab, _) -> assertFalse(SettingsSchema.def("gridMode_$tab") == null) }
    }
}
