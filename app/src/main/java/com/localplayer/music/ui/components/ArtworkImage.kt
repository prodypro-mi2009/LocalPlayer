/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.localplayer.music.LocalPlayerApp
import com.localplayer.music.playback.ArtworkRef

/** Square artwork with a neutral placeholder. Loads a downsampled bitmap only while it is on screen. */
@Composable
fun ArtworkImage(
    artwork: ArtworkRef?,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 6.dp,
    /** Largest picture to load, in pixels (a big tile does not need the 1024 px version). */
    maxLoadPx: Int = Int.MAX_VALUE,
) {
    val repository = (LocalContext.current.applicationContext as LocalPlayerApp).container.artwork
    val targetPx = with(LocalDensity.current) { size.roundToPx() }.coerceAtMost(maxLoadPx)
    // State is keyed by the artwork reference: when the track changes, the old bitmap is dropped
    // immediately (never shown for the new track), and the previous load is cancelled by
    // LaunchedEffect, so a slow response for track A can never overwrite track B.
    var bitmap by remember(artwork, targetPx) {
        mutableStateOf<Bitmap?>(
            artwork?.let { repository.peek(it.trackId, it.lastModified, targetPx) },
        )
    }
    // A big picture takes longer to read: a small one (usually saved already by the lists) is shown at once, then the sharp one replaces it.
    var preview by remember(artwork, targetPx) { mutableStateOf<Bitmap?>(null) }
    var settled by remember(artwork, targetPx) { mutableStateOf(artwork == null || bitmap != null) }
    LaunchedEffect(artwork, targetPx) {
        if (artwork != null && bitmap == null) {
            if (targetPx > PREVIEW_PX) preview = repository.loadCached(artwork.trackId, artwork.lastModified, PREVIEW_PX)
            bitmap = repository.load(artwork.trackId, artwork.sourceUri, artwork.lastModified, targetPx)
        }
        settled = true
    }
    // The grey note is only for a song that really has no picture. While a picture is still being read (the first
    // moments after the app opens) the square stays plain, and the picture fades in when it is ready.
    val loadedLate = remember(artwork, targetPx) { bitmap == null && artwork != null }
    val fade by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if ((bitmap ?: preview) != null || !loadedLate) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(if (loadedLate) 160 else 0),
        label = "artFade",
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap ?: preview
        if (image != null) {
            // Covers that are not square (a YouTube thumbnail is 16:9 with plain side bands around the real square
            // art) show only their centred square, so a tile that is a little wider than tall never shows the bands.
            val painter = remember(image) {
                val side = minOf(image.width, image.height)
                androidx.compose.ui.graphics.painter.BitmapPainter(
                    image.asImageBitmap(),
                    srcOffset = androidx.compose.ui.unit.IntOffset((image.width - side) / 2, (image.height - side) / 2),
                    srcSize = androidx.compose.ui.unit.IntSize(side, side),
                )
            }
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = fade },
            )
        } else if (settled) {
            Icon(
                imageVector = AppIcons.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size / 2),
            )
        }
    }
}

/** Size of the quick preview shown while a bigger picture loads. */
private const val PREVIEW_PX = 256
