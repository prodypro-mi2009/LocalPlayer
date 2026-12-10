/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui

import com.localplayer.music.ui.components.LibraryTab
import com.localplayer.music.ui.components.TabOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabOrderTest {
    private val default = LibraryTab.entries.toList()

    @Test fun nullBlankAndGarbageGiveDefault() {
        assertEquals(TabOrder.parse(null), default)
        assertEquals(TabOrder.parse(""), default)
        assertEquals(TabOrder.parse("nonsense,YEARS"), default)
    }

    @Test fun serializeRoundTrips() {
        val order = listOf(LibraryTab.SONGS, LibraryTab.HOME, LibraryTab.GENRES, LibraryTab.ARTISTS, LibraryTab.PLAYLISTS, LibraryTab.ALBUMS)
        assertEquals(order, TabOrder.parse(TabOrder.serialize(order)))
    }

    @Test fun missingTabsAreAppendedAndDuplicatesAndUnknownDropped() {
        val parsed = TabOrder.parse("GENRES,YEARS,GENRES,SONGS")
        assertEquals(listOf(LibraryTab.GENRES, LibraryTab.SONGS), parsed.take(2))
        assertEquals(LibraryTab.entries.size, parsed.size)
        assertEquals(LibraryTab.entries.toSet(), parsed.toSet())
    }

    @Test fun songsIsAlwaysPresent() {
        assertTrue(LibraryTab.SONGS in TabOrder.parse("HOME"))
    }

    @Test fun moveUpAndDownAndBounds() {
        assertEquals(LibraryTab.SONGS, TabOrder.move(default, 1, -1)[0])
        assertEquals(LibraryTab.HOME, TabOrder.move(default, 0, +1)[1])
        assertEquals(default, TabOrder.move(default, 0, -1))
        assertEquals(default, TabOrder.move(default, default.lastIndex, +1))
    }
}
