/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.backup

import com.localplayer.music.data.personalization.SimplePillLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleButtonsSettingTest {
    @Test fun unknownPillLayoutIsTheCapsule() {
        assertEquals(SimplePillLayout.CAPSULE, SimplePillLayout.fromKey(null))
        assertEquals(SimplePillLayout.CAPSULE, SimplePillLayout.fromKey("middle"))
        SimplePillLayout.entries.forEach { assertEquals(it, SimplePillLayout.fromKey(it.key)) }
    }

    @Test fun playColorLayoutAndMixAreValidated() {
        listOf("simplePlayColor", "simplePlayArtMix", "simplePillLayout").forEach { assertNotNull(SettingsSchema.def(it)) }
        val ok = SettingsSchema.validate(mapOf("simplePlayColor" to "#1E88E5", "simplePillLayout" to "left", "simplePlayArtMix" to true))
        assertTrue(ok.rejected.toString(), ok.rejected.isEmpty())
        assertTrue(SettingsSchema.validate(mapOf("simplePlayColor" to "")).valid.containsKey("simplePlayColor"))
        val bad = SettingsSchema.validate(mapOf("simplePlayColor" to "blue", "simplePillLayout" to "middle", "simplePlayArtMix" to "yes"))
        assertTrue("simplePlayColor" in bad.rejected)
        assertTrue("simplePillLayout" in bad.rejected)
        assertTrue("simplePlayArtMix" in bad.rejected)
    }
}
