/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.roundToInt

/** Opacity of the theme-coloured veil over the blurred cover: Now Playing / the whole app (more, so lists stay readable). */
const val NOW_PLAYING_BLUR_VEIL = 0.32f
const val APP_BLUR_VEIL = 0.55f

/**
 * Over a LIGHT background colour the veil is white, and the same strength that darkens a dark theme just washes the cover
 * out in the light theme (it looks like a white film over the screen). So a light veil is left out completely; a dark one is unchanged.
 */
fun lightAwareVeil(veil: Float, base: Color): Float = if (base.luminance() > 0.5f) 0f else veil

/**
 * The blurred cover as a full-screen background (the user's choice "Blurred cover"). The picture is the tiny pre-blurred
 * bitmap of [rememberBlurredArtwork] (made once per song), only scaled up here. The veil uses the theme's background colour,
 * so the text keeps its contrast in the dark and in the light theme. [image] null = still loading: just the veil.
 */
@Composable
fun BlurredCoverBackground(image: ImageBitmap?, veil: Float, modifier: Modifier = Modifier, veilColor: Color? = null, applyLightThinning: Boolean = false) {
    // Two layers: the old picture stays fully opaque underneath while the new one fades in on top. (A plain Crossfade
    // fades the old one OUT as well, so for a moment neither is opaque and the dark window shows through = a flash.)
    var base by remember { mutableStateOf(image) }
    var top by remember { mutableStateOf<ImageBitmap?>(null) }
    val progress = remember { Animatable(0f) }
    // 1 = picture fully visible. When the picture goes away (the song was removed) it fades out smoothly into the plain
    // background instead of vanishing in one frame.
    val visible = remember { Animatable(1f) }
    LaunchedEffect(image) {
        val shownNow = top ?: base
        if (image === shownNow) return@LaunchedEffect
        if (image == null) {
            visible.animateTo(0f, tween(350))
            base = null
            top = null
            visible.snapTo(1f)
            return@LaunchedEffect
        }
        visible.snapTo(1f)
        // Nothing shown yet (first picture, or back from an empty state): show it at once; a fade from the bare
        // dark window would look like a black flash.
        if (shownNow == null) {
            base = image
            top = null
            return@LaunchedEffect
        }
        // A fade that was still running is accepted as it is, then the next picture fades over it.
        if (top != null) base = top
        top = image
        progress.snapTo(0f)
        progress.animateTo(1f, tween(450))
        base = image
        top = null
    }
    Box(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = visible.value }) {
        base?.let { Image(bitmap = it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        top?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = progress.value },
            )
        }
        }
        val veilBase = veilColor ?: MaterialTheme.colorScheme.background
        Box(Modifier.fillMaxSize().background(veilBase.copy(alpha = if (applyLightThinning) lightAwareVeil(veil, veilBase) else veil)))
    }
}

/**
 * The same picture as [BlurredCoverBackground], drawn straight into a draw scope (for the card of a screen that is being
 * left with a back step: it paints its own opaque background, which must look like the page did a moment ago).
 */
fun DrawScope.drawBlurredCover(image: ImageBitmap?, veil: Color) {
    if (image != null && image.width > 0 && image.height > 0) {
        val scale = max(size.width / image.width, size.height / image.height)
        val w = (image.width * scale).roundToInt()
        val h = (image.height * scale).roundToInt()
        clipRect {
            drawImage(
                image,
                dstOffset = IntOffset(((size.width - w) / 2f).roundToInt(), ((size.height - h) / 2f).roundToInt()),
                dstSize = IntSize(w, h),
            )
        }
    }
    drawRect(veil, size = Size(size.width, size.height))
}
