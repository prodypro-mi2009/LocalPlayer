/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BetaReturnDirectTest {
    @Test fun anApkIsAcceptedOnlyWhenItsVersionCodeIsNotLower() {
        assertTrue(BetaReturn.canInstallOver(apkVersionCode = 187, installedVersionCode = 186))
        assertTrue(BetaReturn.canInstallOver(apkVersionCode = 186, installedVersionCode = 186))
        assertFalse(BetaReturn.canInstallOver(apkVersionCode = 185, installedVersionCode = 186))
    }

    @Test fun anUnreadableCodeIsNeverAccepted() {
        assertFalse(BetaReturn.canInstallOver(apkVersionCode = 0, installedVersionCode = 0))
        assertFalse(BetaReturn.canInstallOver(apkVersionCode = -1, installedVersionCode = 5))
    }
}
