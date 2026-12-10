/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.components

/**
 * The user-configurable order of the library tabs (Search is a fixed control and not part of it).
 * Pure functions so the persistence format and the repair rules are unit tested.
 *
 * Stored as a comma separated list of [LibraryTab] names in SharedPreferences (no database change).
 */
object TabOrder {
    val Default: List<LibraryTab> = LibraryTab.entries.toList()

    /** Missing / malformed / outdated input never throws: unknown names and duplicates are dropped and missing tabs appended in default order. */
    fun parse(raw: String?): List<LibraryTab> {
        if (raw.isNullOrBlank()) return Default
        val seen = LinkedHashSet<LibraryTab>()
        raw.split(',').forEach { token ->
            val tab = LibraryTab.entries.firstOrNull { it.name == token.trim() }
            if (tab != null) seen.add(tab)
        }
        if (seen.isEmpty()) return Default
        Default.forEach { seen.add(it) }
        return seen.toList()
    }

    fun serialize(order: List<LibraryTab>): String = order.joinToString(",") { it.name }

    /** Moves the tab at [index] by [delta] (-1 up, +1 down); out-of-range moves return the list unchanged. */
    fun move(order: List<LibraryTab>, index: Int, delta: Int): List<LibraryTab> {
        val to = index + delta
        if (index !in order.indices || to !in order.indices) return order
        return order.toMutableList().apply { add(to, removeAt(index)) }
    }

    /** Names of hidden tabs -> set (unknown names ignored). */
    fun parseHidden(raw: String?): Set<LibraryTab> =
        raw.orEmpty().split(',').mapNotNull { t -> LibraryTab.entries.firstOrNull { it.name == t.trim() } }.toSet()

    fun serializeHidden(hidden: Set<LibraryTab>): String = hidden.joinToString(",") { it.name }

    /** The tabs that are shown: the order without the hidden ones. At least one tab always stays (never an empty app). */
    fun visible(order: List<LibraryTab>, hidden: Set<LibraryTab>): List<LibraryTab> =
        order.filter { it !in hidden }.ifEmpty { order.take(1) }
}
