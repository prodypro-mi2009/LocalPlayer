/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.player

import com.localplayer.music.ui.theme.controlColor
import com.localplayer.music.data.personalization.ControlColorGroup
import androidx.compose.material3.IconButtonDefaults
import com.localplayer.music.ui.theme.artistFont
import com.localplayer.music.ui.theme.songTitleFont
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.localplayer.music.R
import com.localplayer.music.playback.NowPlaying
import com.localplayer.music.ui.components.AppIcons
import com.localplayer.music.ui.components.ArtworkImage
import com.localplayer.music.ui.theme.pressScale

@Composable
fun MiniPlayer(
    now: NowPlaying,
    isPlaying: Boolean,
    hasNext: Boolean,
    durationMs: Long,
    positionMs: () -> Long,
    onOpen: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    /** Previous / Play / Next take the shades of the cover (opt-in). */
    coverColors: Boolean = false,
) {
    // Read only in the draw lambda of the progress bar below: a step redraws one 2 dp bar, nothing recomposes.
    val progress = rememberSmoothFraction(isPlaying, now.mediaId, durationMs, positionMs)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.open_player), onClick = onOpen),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                artwork = now.artwork,
                size = 44.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = now.title,
                    style = MaterialTheme.typography.bodyLarge.songTitleFont(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = now.artist,
                    style = MaterialTheme.typography.bodySmall.artistFont(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Same shades as in Now Playing: Play / Pause is the cover colour itself, Previous / Next a little lighter.
            val coverTone by com.localplayer.music.ui.theme.rememberArtworkAccent(now.artwork, coverColors)
            val behind = MaterialTheme.colorScheme.surface
            val playShade = coverTone?.let { Color(com.localplayer.music.data.personalization.ColorMath.ensureContrast(vividCover(it).toArgb(), behind.toArgb(), 3.0)) }
            val skipShade = playShade?.let { lerp(it, MaterialTheme.colorScheme.onSurface, 0.20f) }
            val skipColor = skipShade ?: controlColor(ControlColorGroup.PREV_NEXT)
            val skipColors = if (skipColor != null) IconButtonDefaults.iconButtonColors(contentColor = skipColor) else IconButtonDefaults.iconButtonColors()
            val playColor = playShade ?: controlColor(ControlColorGroup.PLAY_PAUSE)
            val playColors = if (playColor != null) IconButtonDefaults.iconButtonColors(contentColor = playColor) else IconButtonDefaults.iconButtonColors()
            val previousSource = remember { MutableInteractionSource() }
            val playSource = remember { MutableInteractionSource() }
            val nextSource = remember(hasNext) { MutableInteractionSource() }
            IconButton(
                onClick = onPrevious,
                colors = skipColors,
                interactionSource = previousSource,
                modifier = Modifier.pressScale(previousSource),
            ) {
                Icon(
                    imageVector = AppIcons.SkipPrevious,
                    contentDescription = stringResource(R.string.previous_track),
                )
            }
            IconButton(
                onClick = onTogglePlayPause,
                colors = playColors,
                interactionSource = playSource,
                modifier = Modifier.pressScale(playSource),
            ) {
                Icon(
                    imageVector = if (isPlaying) AppIcons.Pause else AppIcons.Play,
                    contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
                )
            }
            IconButton(
                onClick = onNext,
                enabled = hasNext,
                colors = skipColors,
                interactionSource = nextSource,
                modifier = Modifier.pressScale(nextSource),
            ) {
                Icon(
                    imageVector = AppIcons.SkipNext,
                    contentDescription = stringResource(R.string.next_track),
                )
            }
        }
        if (now.isStream) {
            // Live radio has no length: no progress line, the same 2 dp stay so the bar does not change height.
            Spacer(Modifier.fillMaxWidth().height(2.dp))
        } else {
            LinearProgressIndicator(
                progress = { progress.floatValue },
                color = rememberProgressColor(now.artwork, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
            )
        }
    }
}
