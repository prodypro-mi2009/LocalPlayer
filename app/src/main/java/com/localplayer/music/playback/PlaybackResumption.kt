/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.playback

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaButtonReceiver

/**
 * Playback resumption. The Media3 media-button receiver is declared in the manifest and is ALWAYS enabled: Media3 only
 * advertises "this app can resume" to Android's System UI when that receiver exists, and that is what keeps the dimmed
 * resume card (cover, title, Play) in the quick settings and on the lock screen after the app was closed or stopped,
 * exactly like Spotify. A media button (Bluetooth, headset) can therefore also bring the saved queue back.
 */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
object PlaybackResumption {
    /**
     * Also repairs an installation where an older version had switched the receiver OFF (that explicit state survives
     * app updates, so the manifest default alone would not be enough).
     */
    fun ensureEnabled(context: Context) {
        val component = ComponentName(context, MediaButtonReceiver::class.java)
        val pm = context.packageManager
        if (pm.getComponentEnabledSetting(component) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return
        runCatching { pm.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP) }
    }
}
