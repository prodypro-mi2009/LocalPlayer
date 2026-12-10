/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.util

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * Tells whether this APK is signed with the developer's own key. It only informs the user (Settings > About) and never
 * turns anything off. Switched off (UNKNOWN) while [OFFICIAL_CERT_SHA256] is empty, in debug builds, and when the
 * signature cannot be read.
 */
object IntegrityGuard {
    /** SHA-256 of the official signing certificate: 64 hex characters (colons and case do not matter). Empty = off. */
    private const val OFFICIAL_CERT_SHA256 = "B7:4B:6D:C6:8B:7D:E7:89:AD:1A:3B:35:73:E4:97:C4:9D:3E:97:92:71:67:6D:CA:55:9E:5F:BB:4C:66:A1:05"

    enum class Status { OFFICIAL, UNOFFICIAL, UNKNOWN }

    fun status(context: Context): Status {
        val expected = OFFICIAL_CERT_SHA256.replace(":", "").trim()
        if (expected.isEmpty()) return Status.UNKNOWN
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) return Status.UNKNOWN
        return try {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                info.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
            } ?: return Status.UNKNOWN
            val digest = MessageDigest.getInstance("SHA-256")
            val matches = signatures.any { sig ->
                digest.digest(sig.toByteArray()).joinToString("") { "%02X".format(it) }.equals(expected, ignoreCase = true)
            }
            if (matches) Status.OFFICIAL else Status.UNOFFICIAL
        } catch (_: Exception) {
            Status.UNKNOWN
        }
    }
}
