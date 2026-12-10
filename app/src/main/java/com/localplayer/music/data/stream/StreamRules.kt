/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.stream

/**
 * Pure rules for internet radio / stream links (no Android classes, so a plain JVM test covers them).
 */
object StreamRules {

    /**
     * The link in [input], or null when it is not an http / https link. Surrounding spaces are removed; a link with
     * spaces inside, or without a host, is not accepted (the text is then treated as an ordinary search).
     */
    fun parseUrl(input: String): String? {
        val text = input.trim()
        if (text.length < 10 || text.any { it.isWhitespace() }) return null
        val lower = text.lowercase()
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return null
        val host = hostOf(text) ?: return null
        return if (host.isBlank()) null else text
    }

    /**
     * The host name of [url] (what a station is called until the stream tells its real name), or null. Written by hand
     * instead of with java.net.URI, which refuses perfectly working names such as `my_radio.example.com`.
     */
    fun hostOf(url: String): String? {
        val at = url.indexOf("://")
        if (at < 0) return null
        var rest = url.substring(at + 3)
        rest = rest.substringBefore('/').substringBefore('?').substringBefore('#')
        rest = rest.substringAfterLast('@')
        // [ipv6]:port keeps its brackets; otherwise the port goes.
        val host = if (rest.startsWith("[")) rest.substringBefore(']') + "]" else rest.substringBefore(':')
        return host.removePrefix("www.").takeIf { it.isNotBlank() && it != "[]" }
    }

    /** What a stream announces about the song now playing, split into its parts. Either part may be missing. */
    data class SongTag(val artist: String?, val title: String)

    /**
     * ICY "StreamTitle" is one free text field; stations almost always write "Artist - Title". The text is split at the
     * FIRST " - " (spaces around the dash are required, so "Jay-Z" or "AC/DC - Back In Black" stay correct). Without
     * that separator the whole text is the title. Null for empty text.
     */
    fun splitStreamTitle(raw: String?): SongTag? {
        var text = raw?.trim().orEmpty()
        // A leading "- " means an empty artist ("- Title"): the trim above removed the space that " - " needs.
        if (text.startsWith("- ")) text = text.removePrefix("- ").trim()
        if (text.isEmpty() || text == "-") return null
        val at = text.indexOf(" - ")
        if (at <= 0) return SongTag(null, text)
        val artist = text.substring(0, at).trim()
        val title = text.substring(at + 3).trim()
        return when {
            artist.isEmpty() && title.isEmpty() -> null
            artist.isEmpty() -> SongTag(null, title)
            title.isEmpty() -> SongTag(null, artist)
            else -> SongTag(artist, title)
        }
    }

    /** Keeps [url] first and the list at most [max] long, without duplicates (case-insensitive). */
    fun pushRecent(list: List<String>, url: String, max: Int = 8): List<String> =
        (listOf(url) + list.filterNot { it.equals(url, ignoreCase = true) }).take(max)
}
