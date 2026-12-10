/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music

import android.app.Application
import com.localplayer.music.data.metadata.FileTagEngine
import kotlinx.coroutines.launch

class LocalPlayerApp : Application() {
    /** Manual dependency container. Everything inside is created lazily. */
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Tag library setup (Android image handling, exact-text options). Cheap and does no file I/O.
        FileTagEngine.configure(android = true)
        // Opt-in crash reports (Settings > About): a single File.exists() when off.
        com.localplayer.music.util.CrashReports.installIfEnabled(this)
        // The start screen's covers (saved last time) go into memory right away, in the background, so the first
        // screen shows them at once instead of grey notes.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch { container.artwork.preloadStartup() }
    }
}
