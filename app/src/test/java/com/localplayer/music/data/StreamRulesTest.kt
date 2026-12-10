/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data

import com.localplayer.music.data.stream.StreamRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamRulesTest {

    @Test
    fun acceptsHttpAndHttpsLinks() {
        assertEquals("https://mediacp.jb-radio.net:8001/aac", StreamRules.parseUrl("  https://mediacp.jb-radio.net:8001/aac "))
        assertEquals("http://radio.example.org/live.mp3", StreamRules.parseUrl("http://radio.example.org/live.mp3"))
        assertEquals("HTTPS://Radio.Example.org/x", StreamRules.parseUrl("HTTPS://Radio.Example.org/x"))
    }

    @Test
    fun rejectsEverythingElse() {
        assertNull(StreamRules.parseUrl(""))
        assertNull(StreamRules.parseUrl("beatles"))
        assertNull(StreamRules.parseUrl("ftp://radio.example.org/live"))
        assertNull(StreamRules.parseUrl("radio.example.org/live"))
        assertNull(StreamRules.parseUrl("https://radio example.org/live"))
        assertNull(StreamRules.parseUrl("https:///nohost"))
    }

    @Test
    fun hostWithoutWww() {
        assertEquals("jb-radio.net", StreamRules.hostOf("https://www.jb-radio.net:8001/aac"))
        assertEquals("mediacp.jb-radio.net", StreamRules.hostOf("https://mediacp.jb-radio.net:8001/aac"))
        assertNull(StreamRules.hostOf("not a url"))
        assertEquals("my_radio.example.com", StreamRules.hostOf("http://my_radio.example.com:8000/stream?x=1"))
        assertEquals("radio.org", StreamRules.hostOf("https://user:pw@www.radio.org:8001/x#t"))
        assertEquals("http://my_radio.example.com/s", StreamRules.parseUrl("http://my_radio.example.com/s"))
    }

    @Test
    fun splitsArtistAndTitleAtFirstSpacedDash() {
        assertEquals(StreamRules.SongTag("Queen", "Bohemian Rhapsody"), StreamRules.splitStreamTitle("Queen - Bohemian Rhapsody"))
        assertEquals(StreamRules.SongTag("AC/DC", "Back In Black - Live"), StreamRules.splitStreamTitle(" AC/DC - Back In Black - Live "))
        assertEquals(StreamRules.SongTag(null, "Jay-Z"), StreamRules.splitStreamTitle("Jay-Z"))
        assertEquals(StreamRules.SongTag(null, "Just a title"), StreamRules.splitStreamTitle("Just a title"))
        assertEquals(StreamRules.SongTag(null, "Title"), StreamRules.splitStreamTitle(" - Title"))
        assertNull(StreamRules.splitStreamTitle("   "))
        assertNull(StreamRules.splitStreamTitle(null))
    }

    @Test
    fun recentListIsNewestFirstWithoutDuplicates() {
        var list = emptyList<String>()
        for (i in 1..10) list = StreamRules.pushRecent(list, "https://r$i.example.org/s")
        assertEquals(8, list.size)
        assertEquals("https://r10.example.org/s", list.first())
        list = StreamRules.pushRecent(list, "HTTPS://R5.example.org/s")
        assertEquals("HTTPS://R5.example.org/s", list.first())
        assertEquals(1, list.count { it.equals("https://r5.example.org/s", ignoreCase = true) })
    }
}
