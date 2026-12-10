/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.personalization

/**
 * How bright the LIGHT theme is. [NORMAL] is the pure white background; [SOFT] and [DIM] use a gentle warm grey (and
 * slightly darker cards), so the light theme does not glare, especially in a dark room. No effect on the dark theme.
 */
enum class LightSoftness(val key: String, val background: Long, val cardDarken: Float) {
    NORMAL("normal", 0xFFFFFFFF, 0f),
    SOFT("soft", 0xFFEDEBE6, 0.04f),
    DIM("dim", 0xFFDFDCD5, 0.09f),
    ;

    companion object {
        fun fromKey(key: String?): LightSoftness = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}
