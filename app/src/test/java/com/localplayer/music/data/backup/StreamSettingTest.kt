/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamSettingTest {
    /** Internet radio is an OPTIONAL feature: its master switch is an activation switch, never restored by default. */
    @Test fun internetRadioSwitchIsAnActivationSwitch() {
        val def = SettingsSchema.def("streamsEnabled")
        assertNotNull(def)
        assertTrue(def!!.activation)
        assertEquals(SettingType.BOOL, def.type)
    }

    @Test fun onlyABooleanIsAccepted() {
        val v = SettingsSchema.validate(mapOf("streamsEnabled" to "yes"))
        assertTrue("streamsEnabled" in v.rejected)
        assertTrue(SettingsSchema.validate(mapOf("streamsEnabled" to true)).valid.containsKey("streamsEnabled"))
    }
}
