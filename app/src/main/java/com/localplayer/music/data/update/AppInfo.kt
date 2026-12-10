/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.update

import android.content.Context
import com.localplayer.music.R

/** Version and repository of THIS app, read from the installed package and from res/values/config.xml. */
object AppInfo {
    fun versionName(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    } catch (e: Exception) {
        ""
    }

    /** versionCode of the installed app (what Android compares when installing over it); 0 when unreadable. */
    fun versionCode(context: Context): Long = try {
        androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
    } catch (e: Exception) {
        0L
    }

    /** versionCode written inside a downloaded APK, read before the installer is opened; 0 when it cannot be read. */
    fun apkVersionCode(context: Context, apk: java.io.File): Long = try {
        context.packageManager.getPackageArchiveInfo(apk.path, 0)
            ?.let { androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(it) } ?: 0L
    } catch (e: Exception) {
        0L
    }

    /** "owner/name" of the official GitHub repository, or "" when it has not been configured. */
    fun repo(context: Context): String =
        context.getString(R.string.github_repo).trim().takeIf { UpdateRules.isValidRepo(it) }.orEmpty()

    fun repoUrl(context: Context): String? = repo(context).takeIf { it.isNotEmpty() }?.let { "https://github.com/$it" }

    /** Identifies the app to LRCLIB / GitHub (both ask for a User-Agent). No device or user information. */
    fun userAgent(context: Context): String = "LocalPlayer/${versionName(context).ifEmpty { "1" }}"
}
