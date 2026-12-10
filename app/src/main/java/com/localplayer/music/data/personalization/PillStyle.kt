/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.personalization

/**
 * Look of the row of Shuffle / Repeat / Sleep timer / Lyrics under the player buttons. Works with both the normal and the
 * simple buttons. [CAPSULE] is the dark capsule, [ICONS] only the icons (no background), [GLASS] a frosted see-through
 * capsule, [SMALL] a smaller capsule in the middle.
 */
enum class PillStyle(val key: String) {
    CAPSULE("capsule"),
    ICONS("icons"),
    GLASS("glass"),
    SMALL("small"),
    ;

    companion object {
        fun fromKey(key: String?): PillStyle = entries.firstOrNull { it.key == key } ?: CAPSULE
    }
}
