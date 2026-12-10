/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.welcome

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.localplayer.music.R
import com.localplayer.music.ui.components.AppIcons

/**
 * The one-off thank-you message of the author, as a window with a close button (X) at the top right. Shown once (see
 * ThanksMessage); closing it, by the X or outside the window, counts as seen.
 */
@Composable
fun ThanksDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, tonalElevation = 6.dp) {
            Box(Modifier.fillMaxWidth()) {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 24.dp),
                ) {
                    // Room for the close button next to the title.
                    Text(
                        stringResource(R.string.thanks_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(end = 40.dp),
                    )
                    Text(
                        stringResource(R.string.thanks_body),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(48.dp)) {
                    Icon(AppIcons.Close, contentDescription = stringResource(R.string.thanks_close))
                }
            }
        }
    }
}
