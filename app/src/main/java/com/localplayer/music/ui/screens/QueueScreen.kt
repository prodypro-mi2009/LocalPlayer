/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.localplayer.music.R
import com.localplayer.music.ui.LibraryViewModel
import com.localplayer.music.ui.components.SettingsTopBar
import com.localplayer.music.ui.components.UiFeedback
import com.localplayer.music.ui.nav.NavState
import com.localplayer.music.ui.player.QueueList
import com.localplayer.music.ui.player.rememberQueueActions

/** The current playback queue (the real Media3 queue). Remove and Clear upcoming offer Undo. */
@Composable
fun QueueScreen(nav: NavState, viewModel: LibraryViewModel, feedback: UiFeedback) {
    // Same actions (and Undo logic) as the Next-up sheet in Now Playing.
    val actions = rememberQueueActions(viewModel, feedback)
    Column(Modifier.fillMaxSize()) {
        SettingsTopBar(stringResource(R.string.queue), onBack = { nav.pop() })
        // The two clearing actions as round pills, like the other buttons of the app.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onClick = actions::clearUpcoming, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.queue_clear_upcoming), maxLines = 1)
            }
            FilledTonalButton(onClick = actions::clearQueue, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.clear_queue), maxLines = 1)
            }
        }
        QueueList(viewModel = viewModel, onRemove = actions::remove)
    }
}
