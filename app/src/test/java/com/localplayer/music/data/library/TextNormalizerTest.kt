/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextNormalizerTest {
    @Test fun greekCaseAndAccents() {
        assertEquals("μουσικη", TextNormalizer.fold("Μουσική"))
        assertEquals("μουσικη", TextNormalizer.fold("μουσικη"))
        assertEquals("μουσικη", TextNormalizer.fold("ΜΟΥΣΙΚΗ"))
    }
    @Test fun finalSigma(): Unit = assertEquals(TextNormalizer.fold("ΟΔΥΣΣΕΥΣ"), TextNormalizer.fold("οδυσσευσ"))
    @Test fun latinAccents(): Unit = assertEquals("beyonce", TextNormalizer.fold("Beyoncé"))
    @Test fun punctuationBecomesSpace(): Unit = assertEquals("rack feat x", TextNormalizer.fold("Rack feat. X"))
    @Test fun groupKeyIgnoresCaseAndWhitespace() {
        assertEquals(TextNormalizer.groupKey("Artist A"), TextNormalizer.groupKey("artist a"))
        assertEquals(TextNormalizer.groupKey("Artist A"), TextNormalizer.groupKey("  ARTIST   A "))
    }
    @Test fun groupKeyKeepsAccentsDistinct() {
        assert(TextNormalizer.groupKey("Rosé") != TextNormalizer.groupKey("Rose"))
    }
    @Test fun groupKeyBlankIsNull(): Unit = assertNull(TextNormalizer.groupKey("   "))
    @Test fun tokens(): Unit = assertEquals(listOf("μουσικη", "rack"), TextNormalizer.searchTokens("Μουσική, RACK!"))
}
