/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistOrderTest {
    @Test fun emptyOrderKeepsList() = assertEquals(listOf(1L, 2L), PlaylistOrder.apply(listOf(1L, 2L), emptyList()) { it })
    @Test fun knownFirstUnknownAfter() =
        assertEquals(listOf(3L, 2L, 1L, 4L), PlaylistOrder.apply(listOf(1L, 2L, 3L, 4L), listOf(3L, 2L, 99L)) { it })
    @Test fun moveWorksAndStaysInRange() {
        assertEquals(listOf(2, 1, 3), PlaylistOrder.move(listOf(1, 2, 3), 1, -1))
        assertEquals(listOf(1, 2, 3), PlaylistOrder.move(listOf(1, 2, 3), 0, -1))
    }
}
