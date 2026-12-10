/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localplayer.music.LocalPlayerApp
import com.localplayer.music.data.personalization.ColorMath
import com.localplayer.music.playback.ArtworkRef
import com.localplayer.music.ui.theme.rememberArtworkAccent

/**
 * [backdrop] is the colour behind the bar when it is not the plain surface (Now Playing with a cover-coloured background).
 * Colour of the progress bar (Now Playing and the bar at the bottom): the user's colour if one is chosen, or, with the mix on, the colour of the
 * song's cover. With neither option the [fallback] is returned untouched, so nothing changes for
 * people who do not use them. The cover colour is read here on its own, so the mix works even when the "artwork colours"
 * setting is off. A chosen / mixed colour is darkened or lightened when it would be hard to see on the background.
 */
@Composable
fun rememberProgressColor(artwork: ArtworkRef?, fallback: Color, backdrop: Color? = null): Color {
    val settings = (LocalContext.current.applicationContext as LocalPlayerApp).container.settings
    val chosen by settings.progressColor.collectAsStateWithLifecycle()
    val mix by settings.progressArtMix.collectAsStateWithLifecycle()
    val tone by rememberArtworkAccent(artwork, mix)
    val scheme = MaterialTheme.colorScheme
    if (chosen == null && !mix) return fallback
    // With the mix on the bar takes the colour of the cover itself (the chosen colour is not blended in); until the cover
    // colour is known, and when the mix is off, it is the chosen colour or the theme's.
    val base = if (mix && tone != null) tone!! else chosen?.let { Color(it) } ?: scheme.primary
    val target = Color(ColorMath.ensureContrast(base.toArgb(), (backdrop ?: scheme.surface).toArgb(), 4.5))
    val animated: State<Color> = animateColorAsState(target, label = "progressColor")
    return animated.value
}
