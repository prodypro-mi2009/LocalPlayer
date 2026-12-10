/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.localplayer.music.R

const val KEEP_ANDROID_OPEN_URL = "https://keepandroidopen.org/el/"

/**
 * A one-time notice (and an entry in Settings > About to read it again) about Google's announced developer registration
 * for Android apps, which may affect apps that are not distributed through Google Play. Purely informational.
 */
@Composable
fun AndroidOpenNoticeDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val moreUrl = stringResource(R.string.android_notice_url)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.android_notice_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.android_notice_body_1), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.android_notice_body_2), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.android_notice_body_3), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.android_notice_body_4), style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
        dismissButton = {
            TextButton(onClick = {
                runCatching { uriHandler.openUri(moreUrl) }
                onDismiss()
            }) { Text(stringResource(R.string.android_notice_more)) }
        },
    )
}
