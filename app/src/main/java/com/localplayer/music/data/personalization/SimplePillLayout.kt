/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.personalization

/**
 * Where the Shuffle / Repeat / Sleep timer / Lyrics buttons sit with the simple buttons. [CAPSULE] is the wide capsule (on
 * the side of the action pill setting, left by default); [RIGHT] / [LEFT] squeeze the capsule to its content and put it at
 * that edge. The row keeps the same height in every case, so the Now Playing page never changes size.
 */
enum class SimplePillLayout(val key: String) {
    CAPSULE("capsule"),
    RIGHT("right"),
    LEFT("left"),
    ;

    companion object {
        fun fromKey(key: String?): SimplePillLayout = entries.firstOrNull { it.key == key } ?: CAPSULE
    }
}
