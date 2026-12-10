/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkAccentTest {
    private val blue = 0xFF1E50C8.toInt()
    private val red = 0xFFDC2828.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val grey = 0xFF808080.toInt()

    private fun picture(vararg parts: Pair<Int, Int>): IntArray = parts.flatMap { (c, n) -> List(n) { c } }.toIntArray()

    @Test fun strongestHueWinsInsteadOfTheBrownMix() {
        val a = ArtworkTone.accent(picture(blue to 120, white to 60, red to 76))
        assertNotNull(a)
        val b = a!! and 0xFF
        val r = (a shr 16) and 0xFF
        assertTrue("blue should win: r=$r b=$b", b > r)
    }

    @Test fun greyAndWhiteCoversHaveNoAccent() {
        assertNull(ArtworkTone.accent(picture(grey to 256)))
        assertNull(ArtworkTone.accent(picture(white to 256)))
    }

    @Test fun mostlyNeutralCoverWithSmallVividDetailHasNoAccent() {
        val black = 0xFF101010.toInt()
        assertNull(ArtworkTone.accent(picture(black to 120, white to 110, red to 26)))
    }

    @Test fun emptyPictureHasNoAccent() {
        assertNull(ArtworkTone.accent(IntArray(0)))
        assertEquals(null, ArtworkTone.accent(picture(0x00FF0000 to 10)))
    }

    @Test fun accentIsVividAndOpaque() {
        val a = ArtworkTone.accent(picture(red to 256))!!
        assertEquals(0xFF, a ushr 24)
        assertTrue(((a shr 16) and 0xFF) > 150)
    }
}
