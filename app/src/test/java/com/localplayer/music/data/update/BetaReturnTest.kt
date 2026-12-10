/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BetaReturnTest {
    @Test fun detectsBeta() {
        assertTrue(BetaReturn.isBeta("2.2.0-beta3"))
        assertTrue(BetaReturn.isBeta("v2.2.0-rc1"))
        assertFalse(BetaReturn.isBeta("2.1.12"))
        assertFalse(BetaReturn.isBeta("2.1.12-"))
        assertFalse(BetaReturn.isBeta("garbage-beta"))
    }

    @Test fun stableNewerThanBetaUpdatesInPlace() {
        assertEquals(BetaReturn.Plan.UpdateInPlace, BetaReturn.plan("2.2.0-beta3", "2.2.0"))
        assertEquals(BetaReturn.Plan.UpdateInPlace, BetaReturn.plan("2.2.0-beta3", "2.3.0"))
    }

    @Test fun olderStableNeedsReinstall() {
        assertEquals(BetaReturn.Plan.Reinstall, BetaReturn.plan("2.2.0-beta3", "2.1.12"))
    }

    @Test fun stableBuildHasNothingToReturnFrom() {
        assertEquals(BetaReturn.Plan.NotBeta, BetaReturn.plan("2.1.12", "2.1.13"))
    }
}
