/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localplayer.music.AppContainer
import com.localplayer.music.data.update.AppInfo
import com.localplayer.music.data.update.BetaReturn
import com.localplayer.music.data.update.DownloadResult
import com.localplayer.music.data.update.ReleaseInfo
import com.localplayer.music.data.update.UpdateCheck
import com.localplayer.music.data.update.UpdateChecker
import com.localplayer.music.data.update.VersionCompare
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed interface UpdateUi {
    data object Idle : UpdateUi
    data object Checking : UpdateUi
    data class UpToDate(val latest: String) : UpdateUi
    data class Available(val release: ReleaseInfo) : UpdateUi
    data class Downloading(val release: ReleaseInfo, val progress: Float) : UpdateUi
    data class Downloaded(val release: ReleaseInfo, val file: File) : UpdateUi
    data object NotConfigured : UpdateUi
    data object NoRelease : UpdateUi
    data object Offline : UpdateUi
    data object RateLimited : UpdateUi
    data class Failed(val code: Int) : UpdateUi
    data class DownloadFailed(val release: ReleaseInfo, val corrupt: Boolean) : UpdateUi
    /** The downloaded APK has a LOWER versionCode than the installed app: Android would refuse it, so it is not offered. */
    data class Refused(val apkCode: Long, val installedCode: Long) : UpdateUi
}

/** State of the "return to stable" check, shown only while a beta build is installed. */
sealed interface StableUi {
    data object Idle : StableUi
    data object Checking : StableUi
    /**
     * The latest stable has an older NAME than this beta. Android decides by versionCode, which is only known once the APK
     * is downloaded: so a direct install is offered first ([failed] = the last download did not work).
     */
    data class TryDirect(val release: ReleaseInfo, val failed: Boolean = false) : StableUi
    /** Downloading the stable APK to read its versionCode. */
    data class Trying(val release: ReleaseInfo, val progress: Float) : StableUi
    /** The APK's versionCode is not lower than the installed one: Android accepts it, the user confirms the install. */
    data class DirectReady(val release: ReleaseInfo, val file: File, val apkCode: Long, val installedCode: Long) : StableUi
    /**
     * Android would refuse the APK: backup, uninstall, install, restore. [apkCode] / [installedCode] are set when the
     * guide was reached because the downloaded APK turned out to be older (0 = the guide was chosen directly).
     */
    data class Reinstall(val release: ReleaseInfo, val apkCode: Long = 0, val installedCode: Long = 0) : StableUi
    /** Network or release problem; the message comes from the normal update statuses. */
    data class Problem(val status: UpdateUi) : StableUi
}

/**
 * Manual update flow of the About screen: check -> show version and notes -> download the release APK -> hand it to
 * Android's package installer (which asks the user to confirm). It never installs silently and runs nothing itself.
 */
class UpdateViewModel(private val container: AppContainer) : ViewModel() {
    private val context get() = container.appContext
    private val checker = UpdateChecker(AppInfo.userAgent(context))
    private val _state = MutableStateFlow<UpdateUi>(UpdateUi.Idle)
    val state: StateFlow<UpdateUi> = _state.asStateFlow()
    private var job: Job? = null

    fun check() {
        if (_state.value is UpdateUi.Checking || _state.value is UpdateUi.Downloading) return
        _state.value = UpdateUi.Checking
        job = viewModelScope.launch {
            val current = AppInfo.versionName(context)
            val result = checker.check(AppInfo.repo(context), current, container.settings.includeBetaUpdates.value)
            if (result !is UpdateCheck.Offline) container.settings.lastUpdateCheckAt = System.currentTimeMillis()
            _state.value = when (result) {
                is UpdateCheck.Newer -> {
                    container.settings.knownNewerVersion = result.release.tag
                    UpdateUi.Available(result.release)
                }
                is UpdateCheck.UpToDate -> {
                    container.settings.knownNewerVersion = ""
                    UpdateUi.UpToDate(result.latestTag)
                }
                UpdateCheck.NotConfigured -> UpdateUi.NotConfigured
                UpdateCheck.NoRelease -> UpdateUi.NoRelease
                UpdateCheck.Offline -> UpdateUi.Offline
                UpdateCheck.RateLimited -> UpdateUi.RateLimited
                is UpdateCheck.Failed -> UpdateUi.Failed(result.code)
            }
        }
    }

    private val _stable = MutableStateFlow<StableUi>(StableUi.Idle)
    val stable: StateFlow<StableUi> = _stable.asStateFlow()

    /**
     * Looks up the latest STABLE release and offers a direct install, because only the APK's versionCode decides whether
     * Android accepts it over the Beta (see [tryDirectInstall]); the reinstall guide is the fallback.
     */
    fun returnToStable() {
        if (_stable.value is StableUi.Checking || _state.value is UpdateUi.Downloading) return
        _stable.value = StableUi.Checking
        viewModelScope.launch {
            // "0.0.0" is older than any release, so the latest stable always comes back as "newer".
            _stable.value = when (val r = checker.check(AppInfo.repo(context), "0.0.0", includeBeta = false)) {
                // The NAME of a release says nothing to Android, only its versionCode counts, and that is known only after
                // the APK is downloaded. So even a stable with a newer name is checked first ([tryDirectInstall]).
                is UpdateCheck.Newer -> StableUi.TryDirect(r.release)
                UpdateCheck.NotConfigured -> StableUi.Problem(UpdateUi.NotConfigured)
                UpdateCheck.Offline -> StableUi.Problem(UpdateUi.Offline)
                UpdateCheck.RateLimited -> StableUi.Problem(UpdateUi.RateLimited)
                is UpdateCheck.Failed -> StableUi.Problem(UpdateUi.Failed(r.code))
                else -> StableUi.Problem(UpdateUi.NoRelease)
            }
        }
    }

    /** Downloads the stable APK, reads its versionCode and decides: install offered, or the reinstall guide. */
    fun tryDirectInstall(release: ReleaseInfo) {
        if (_stable.value is StableUi.Trying || _state.value is UpdateUi.Downloading) return
        _stable.value = StableUi.Trying(release, 0f)
        viewModelScope.launch {
            val dir = File(context.cacheDir, "updates")
            dir.listFiles()?.forEach { it.delete() }
            val safeTag = release.tag.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val target = File(dir, "LocalPlayer-$safeTag.apk")
            val result = checker.download(release, target) { p -> _stable.value = StableUi.Trying(release, p) }
            if (result !is DownloadResult.Done) {
                _stable.value = StableUi.TryDirect(release, failed = true)
                return@launch
            }
            // Whatever the outcome, the user asked to leave the Beta: the Beta channel stops offering Betas.
            container.settings.setIncludeBetaUpdates(false)
            val apkCode = AppInfo.apkVersionCode(context, result.file)
            val installedCode = AppInfo.versionCode(context)
            if (BetaReturn.canInstallOver(apkCode, installedCode)) {
                _stable.value = StableUi.DirectReady(release, result.file, apkCode, installedCode)
            } else {
                result.file.delete()
                _stable.value = StableUi.Reinstall(release, apkCode, installedCode)
            }
        }
    }

    /** The user chose the backup and reinstall guide instead of the direct install. */
    fun showReinstallGuide(release: ReleaseInfo) {
        _stable.value = StableUi.Reinstall(release)
    }

    fun download(release: ReleaseInfo) {
        if (_state.value is UpdateUi.Downloading) return
        _state.value = UpdateUi.Downloading(release, 0f)
        job = viewModelScope.launch {
            val dir = File(context.cacheDir, "updates")
            dir.listFiles()?.forEach { it.delete() }      // only the newest download is kept
            val safeTag = release.tag.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val target = File(dir, "LocalPlayer-$safeTag.apk")
            val result = checker.download(release, target) { p ->
                _state.value = UpdateUi.Downloading(release, p)
            }
            _state.value = when (result) {
                is DownloadResult.Done -> {
                    val apkCode = AppInfo.apkVersionCode(context, result.file)
                    val installedCode = AppInfo.versionCode(context)
                    if (apkCode in 1 until installedCode) {
                        result.file.delete()
                        UpdateUi.Refused(apkCode, installedCode)
                    } else {
                        UpdateUi.Downloaded(release, result.file)
                    }
                }
                DownloadResult.Corrupt -> UpdateUi.DownloadFailed(release, corrupt = true)
                else -> UpdateUi.DownloadFailed(release, corrupt = false)
            }
        }
    }

    /** Back to the "update available" state after a failed download so the user can retry. */
    fun backToAvailable(release: ReleaseInfo) {
        _state.value = UpdateUi.Available(release)
    }

    /** The newer version found by an earlier automatic check, if it is still newer than the installed one. */
    fun knownNewer(): String? =
        container.settings.knownNewerVersion.takeIf { it.isNotEmpty() && VersionCompare.isNewer(it, AppInfo.versionName(context)) }
}
