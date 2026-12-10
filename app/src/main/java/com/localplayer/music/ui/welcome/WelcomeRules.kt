/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.welcome

/** Pure rules of the welcome guide (no Android), so they can be unit tested. */
object WelcomeRules {
    /** Every line of the welcome guide. A new line in a later version makes the guide come back with only that line. */
    val ids: List<String> = listOf(
        "shuffle", "back", "queue", "blur", "genres", "lyricsplayer", "lyricstools", "details", "keep", "rg", "sleep",
        "bulk", "m3u", "folder", "radio", "updates",
        "covercolors", "playlistorder", "npplaylist", "hidetabs", "filechip",
    )

    /** True when the user has opened every line: the guide then disappears for good. */
    fun allSeen(seen: Set<String>): Boolean = ids.all { it in seen }

    /** Shown once per installed version: a new install, or the first start after an update. Never with an unknown version. */
    fun shouldShow(seenVersion: String, currentVersion: String): Boolean =
        currentVersion.isNotEmpty() && seenVersion != currentVersion

    /** True when the app was never updated since it was installed (install and last-update time are the same moment). */
    fun isFreshInstall(firstInstallTime: Long, lastUpdateTime: Long): Boolean =
        lastUpdateTime - firstInstallTime < 2_000L
}
