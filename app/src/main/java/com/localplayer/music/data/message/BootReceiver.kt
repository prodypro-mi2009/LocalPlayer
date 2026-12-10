/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.message

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Runs once when the phone has started: posts the thank-you notification if it was not seen yet. Does nothing else. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        ThanksNotifier.postIfPending(context)
    }
}
