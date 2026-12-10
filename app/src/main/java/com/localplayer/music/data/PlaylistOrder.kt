/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data

/** The user's own order of playlists (pure rules, no Android). */
object PlaylistOrder {
    /** Items whose id is in [order] come first in that order; the others follow in their original order. */
    fun <T> apply(items: List<T>, order: List<Long>, id: (T) -> Long): List<T> {
        if (order.isEmpty()) return items
        val rank = HashMap<Long, Int>()
        order.forEachIndexed { i, v -> rank.putIfAbsent(v, i) }
        val (known, unknown) = items.partition { id(it) in rank }
        return known.sortedBy { rank.getValue(id(it)) } + unknown
    }

    /** Moves the element at [index] by [delta] (-1 up, +1 down); unchanged when it would leave the list. */
    fun <T> move(items: List<T>, index: Int, delta: Int): List<T> {
        val to = index + delta
        if (index !in items.indices || to !in items.indices) return items
        val m = items.toMutableList()
        m.add(to, m.removeAt(index))
        return m
    }
}
