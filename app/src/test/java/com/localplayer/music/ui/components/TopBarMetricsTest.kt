/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.components

import org.junit.Assert.assertTrue
import org.junit.Test

class TopBarMetricsTest {
    @Test fun buttonFitsInsideBarAndMeetsTouchTarget() {
        assertTrue(TopBarMetrics.ButtonSize.value >= 48f)
        assertTrue(TopBarMetrics.ButtonSize <= TopBarMetrics.Height)
    }
}
