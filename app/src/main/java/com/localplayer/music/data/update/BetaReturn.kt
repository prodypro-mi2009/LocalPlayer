/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.update

/**
 * Rules for going back from a Beta build to a stable one. Android never installs an APK with a LOWER versionCode over
 * an installed app, so a real "downgrade" is impossible: either the stable release is newer than the installed beta
 * (a normal update), or the app has to be reinstalled (backup, uninstall, install stable, restore).
 *
 * Two conditions decide whether going back is safe:
 *  1. The database (Room). A Beta that changes the schema (new table / column) or the format of the settings cannot be
 *     undone by installing the stable build: it would find data "from the future". A Beta that is meant to be reversible
 *     must change neither; otherwise the backup and reinstall guide is the only safe way.
 *  2. The name of a version says nothing to Android: only the versionCode counts. The stable "2.1.12" looks older than
 *     "2.1.13-beta1" by name, yet Android accepts it when its versionCode is not lower. The code of a release that has not
 *     been downloaded is unknown, so the APK is downloaded and its code read BEFORE anything is opened ([canInstallOver]).
 */
object BetaReturn {
    sealed interface Plan {
        /** The installed build is not a pre-release: nothing to return from. */
        data object NotBeta : Plan

        /** The latest stable release is newer than this beta: the normal update installs it over the beta. */
        data object UpdateInPlace : Plan

        /** The latest stable release is older than (or equal to) this beta: Android refuses it, reinstall is needed. */
        data object Reinstall : Plan
    }

    /** True for a pre-release version name such as "2.2.0-beta3" (a suffix after '-'). */
    fun isBeta(versionName: String): Boolean {
        val v = versionName.trim()
        val cut = v.indexOf('-')
        return cut in 1 until v.length - 1 && VersionCompare.isValid(v)
    }

    /**
     * True when Android accepts the APK over the installed build: its versionCode is not lower (an equal code is a plain
     * reinstall). An unreadable code (0 or less) is never accepted.
     */
    fun canInstallOver(apkVersionCode: Long, installedVersionCode: Long): Boolean =
        apkVersionCode > 0 && apkVersionCode >= installedVersionCode

    fun plan(installed: String, latestStable: String): Plan = when {
        !isBeta(installed) -> Plan.NotBeta
        VersionCompare.isNewer(latestStable, installed) -> Plan.UpdateInPlace
        else -> Plan.Reinstall
    }
}
