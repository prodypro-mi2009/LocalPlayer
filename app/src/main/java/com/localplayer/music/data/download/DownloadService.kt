/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.localplayer.music.LocalPlayerApp
import com.localplayer.music.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Keeps the process alive (with a progress notification) only while a user-started download is running. */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var watcher: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = (application as LocalPlayerApp).container.downloads
        createChannel()
        val first = build(getString(R.string.dl_notif_title), "")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, first)
        }
        watcher?.cancel()
        watcher = scope.launch {
            manager.state.collect { state ->
                if (state.phase != DownloadPhase.DOWNLOADING) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@collect
                }
                val total = state.items.size
                val done = state.items.count { it.status == ItemStatus.DONE || it.status == ItemStatus.FAILED }
                val current = state.items.firstOrNull { it.status == ItemStatus.RUNNING }
                val text = getString(R.string.dl_notif_text, (done + 1).coerceAtMost(total), total, current?.title.orEmpty())
                getSystemService(NotificationManager::class.java)
                    .notify(NOTIFICATION_ID, build(getString(R.string.dl_notif_title), text, total, done))
            }
        }
        return START_NOT_STICKY
    }

    /**
     * Android 15+ limits how long a "data sync" service may run. When the time is up the service must stop at once
     * (otherwise the system crashes the app): the queue is stopped (songs already saved stay) and the person is told.
     */
    @android.annotation.SuppressLint("MissingPermission")
    override fun onTimeout(startId: Int, fgsType: Int) {
        (application as LocalPlayerApp).container.downloads.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            getSystemService(NotificationManager::class.java).notify(
                TIMEOUT_NOTIFICATION_ID,
                NotificationCompat.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(getString(R.string.dl_notif_title))
                    .setContentText(getString(R.string.dl_timeout))
                    .setAutoCancel(true)
                    .build(),
            )
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun build(title: String, text: String, total: Int = 0, done: Int = 0): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .apply { if (total > 0) setProgress(total, done, false) else setProgress(0, 0, true) }
            .build()

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, getString(R.string.dl_notif_channel), NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "downloads"
        const val NOTIFICATION_ID = 4107
        const val TIMEOUT_NOTIFICATION_ID = 4110
    }
}
