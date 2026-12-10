/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.welcome

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeRulesTest {
    @Test fun showsOnFirstStartAndAfterAnUpdateOnly() {
        assertTrue(WelcomeRules.shouldShow("", "2.0.1"))
        assertTrue(WelcomeRules.shouldShow("2.0.0", "2.0.1"))
        assertFalse(WelcomeRules.shouldShow("2.0.1", "2.0.1"))
    }

    @Test fun guideDisappearsOnlyWhenEveryLineWasOpened() {
        assertFalse(WelcomeRules.allSeen(emptySet()))
        assertFalse(WelcomeRules.allSeen(WelcomeRules.ids.drop(1).toSet()))
        assertTrue(WelcomeRules.allSeen(WelcomeRules.ids.toSet()))
        assertTrue(WelcomeRules.allSeen(WelcomeRules.ids.toSet() + "future"))
    }

    @Test fun lineIdsAreUnique() {
        assertTrue(WelcomeRules.ids.size == WelcomeRules.ids.toSet().size)
    }

    @Test fun neverShowsWithoutAKnownVersion() {
        assertFalse(WelcomeRules.shouldShow("", ""))
    }

    @Test fun freshInstallMeansNoUpdateYet() {
        assertTrue(WelcomeRules.isFreshInstall(1_000L, 1_500L))
        assertFalse(WelcomeRules.isFreshInstall(1_000L, 90_000L))
    }
}
