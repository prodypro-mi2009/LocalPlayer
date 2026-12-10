/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.personalization

/**
 * Shape of the cover on the Now Playing page. Every shape fills exactly the same square as the default one, so the page is
 * never taller or wider than before (a taller page started to scroll by itself when the app was opened again).
 * [DEFAULT] keeps the rounded cover, [SQUARE] is 1:1 with sharp corners.
 */
enum class NpCoverShape(val key: String) {
    DEFAULT("default"),
    SQUARE("square"),
    ;

    companion object {
        fun fromKey(key: String?): NpCoverShape = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}
