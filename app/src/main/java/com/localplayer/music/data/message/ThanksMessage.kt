/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.message

/**
 * The one-off thank-you message of the author: shown once as a window when the app opens, and once as a notification when
 * the phone has started. Pure rules (no Android classes), so a plain JVM test covers them.
 */
object ThanksMessage {
    /** Changes only when a NEW message should reach everybody again. */
    const val ID = "thanks-2.1.12"

    /** Shown (window or notification) until the user has seen it once: [seenId] is what was stored when it was closed. */
    fun pending(seenId: String): Boolean = seenId != ID
}
