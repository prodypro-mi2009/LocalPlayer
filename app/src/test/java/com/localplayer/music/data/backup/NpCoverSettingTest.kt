/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.backup

import com.localplayer.music.data.personalization.NpCoverShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NpCoverSettingTest {
    @Test fun unknownOrMissingShapeIsTheDefault() {
        assertEquals(NpCoverShape.DEFAULT, NpCoverShape.fromKey(null))
        assertEquals(NpCoverShape.DEFAULT, NpCoverShape.fromKey("triangle"))
        NpCoverShape.entries.forEach { assertEquals(it, NpCoverShape.fromKey(it.key)) }
    }

    @Test fun shapeAndFullArtAreInTheSchema() {
        assertNotNull(SettingsSchema.def("npCoverShape"))
        assertNotNull(SettingsSchema.def("progressColor"))
        assertNotNull(SettingsSchema.def("progressArtMix"))
        assertFalse(SettingsSchema.def("progressArtMix")!!.activation)
        assertTrue(SettingsSchema.validate(mapOf("npCoverShape" to "square")).valid.containsKey("npCoverShape"))
        assertTrue("npCoverShape" in SettingsSchema.validate(mapOf("npCoverShape" to "triangle")).rejected)
        assertTrue("progressArtMix" in SettingsSchema.validate(mapOf("progressArtMix" to "yes")).rejected)
        assertTrue("progressColor" in SettingsSchema.validate(mapOf("progressColor" to "blue")).rejected)
        assertTrue(SettingsSchema.validate(mapOf("progressColor" to "#FF8800", "progressArtMix" to true)).rejected.isEmpty())
    }

    @Test fun aRemovedShapeFallsBackToTheDefault() {
        // "vinyl" was a shape in an earlier test build; a stored value that no longer exists must not break anything.
        assertEquals(NpCoverShape.DEFAULT, NpCoverShape.fromKey("vinyl"))
        assertTrue("npCoverShape" in SettingsSchema.validate(mapOf("npCoverShape" to "vinyl")).rejected)
    }
}
