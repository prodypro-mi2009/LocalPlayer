/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.localplayer.music.playback.SleepTimer
import com.localplayer.music.ui.AppRoot
import com.localplayer.music.ui.LibraryViewModel
import com.localplayer.music.ui.theme.ConfigureSystemBars
import com.localplayer.music.ui.theme.LocalPlayerTheme
import com.localplayer.music.ui.theme.isDark
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as LocalPlayerApp).container

    private val viewModel: LibraryViewModel by viewModels {
        viewModelFactory { initializer { LibraryViewModel(container) } }
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        // Interface language chosen in Settings (English / Greek); changing it recreates the activity.
        super.attachBaseContext(com.localplayer.music.data.AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Content always draws behind the status / navigation bars, also in an activity that was recreated after a
        // language change (the window then once stayed "fitted" and showed a black strip under the status bar).
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)

        // The sleep timer has stopped playback and the service: close the app too (also while in the background).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                SleepTimer.finished.collect { finishAndRemoveTask() }
            }
        }

        setContent {
            val settings = container.settings
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            val dynamicColor by settings.dynamicColor.collectAsStateWithLifecycle()
            val pureMode by settings.pureMode.collectAsStateWithLifecycle()
            // App-wide cover colour (opt-in): the accent of the current cover; null = off, then nothing is read or computed.
            val appCoverTheme by settings.appCoverTheme.collectAsStateWithLifecycle()
            val playerState by viewModel.playerState.collectAsStateWithLifecycle()
            val coverAccent by com.localplayer.music.ui.theme.rememberArtworkAccent(
                playerState.nowPlaying?.artwork,
                appCoverTheme && !pureMode.isOn,
                initial = settings.lastCoverAccent.takeIf { it != 0 }?.let { Color(it) },
                onResolved = { settings.setLastCoverAccent(it.toArgb()) },
            )
            // Window bars follow the APP theme (transparent bars, matching icon colour and window background).
            val lightSoftness by settings.lightSoftness.collectAsStateWithLifecycle()
            ConfigureSystemBars(this@MainActivity, pureMode.forcedDark ?: themeMode.isDark(isSystemInDarkTheme()), Color(lightSoftness.background))
            val savedControlColors by settings.controlColors.collectAsStateWithLifecycle()
            val simpleButtons by settings.simpleButtons.collectAsStateWithLifecycle()
            // Simple buttons: the user's button colours are switched off everywhere (they stay saved, not lost).
            // The cover wins: with the app-wide cover colour on, the user's own button colours give way to it.
            val controlColors = if (simpleButtons || (appCoverTheme && !pureMode.isOn)) com.localplayer.music.data.personalization.ControlColors.None else savedControlColors
            val fontChoices by settings.fontChoices.collectAsStateWithLifecycle()
            val customFontVersion by settings.customFontVersion.collectAsStateWithLifecycle()
            val fonts = remember(fontChoices, customFontVersion) {
                com.localplayer.music.ui.theme.AppFonts.resolve(fontChoices, container.customFont.file)
            }
            // Re-dispatch the insets once the first frame exists, so the new window never keeps stale (zero) bar insets.
            androidx.compose.runtime.LaunchedEffect(Unit) {
                androidx.core.view.ViewCompat.requestApplyInsets(window.decorView)
            }
            LocalPlayerTheme(themeMode = themeMode, dynamicColor = dynamicColor, controlColors = controlColors, fonts = fonts, pureMode = pureMode, lightSoftness = lightSoftness, coverAccent = coverAccent) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AppRoot(viewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        container.playerConnection.connect()
    }

    override fun onStop() {
        // Playback continues in PlaybackService; we only drop the UI's controller.
        // While this phone hosts a Jam the controller stays connected: the guests' songs are queued through it.
        if (!com.localplayer.music.jam.JamSwitch.ENABLED || !container.jam.isHosting) container.playerConnection.release()
        super.onStop()
    }
}
