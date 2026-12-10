/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.playback

/**
 * The player's "normal" volume (1.0 unless ReplayGain lowers it for the current track). The sleep-timer fade works
 * relative to it, so a fade-out never jumps above the ReplayGain level and a cancelled timer restores it.
 * Only the player's own volume is touched, never the system volume or other apps.
 */
object PlaybackVolume {
    @Volatile var base: Float = 1f

    /** 0..1 multiplier of the fade between songs (1 = no fade; only [TrackFader] changes it, and only when that option is on). */
    @Volatile var fade: Float = 1f
}
