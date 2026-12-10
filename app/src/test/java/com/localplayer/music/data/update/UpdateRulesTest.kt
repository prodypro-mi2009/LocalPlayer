/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRulesTest {
    @Test fun newerVersionsAreDetected() {
        assertTrue(VersionCompare.isNewer("v1.0.1", "1.0.0"))
        assertTrue(VersionCompare.isNewer("1.1", "1.0.9"))
        assertTrue(VersionCompare.isNewer("2.0.0", "1.9.9"))
        assertTrue(VersionCompare.isNewer("1.0.0", "1.0.0-phase4"))      // final beats pre-release
        assertFalse(VersionCompare.isNewer("1.0.0", "1.0.0"))
        assertFalse(VersionCompare.isNewer("1.0.0-rc1", "1.0.0"))
        assertFalse(VersionCompare.isNewer("0.3.0", "1.0.0"))
        assertFalse(VersionCompare.isNewer("1.0", "1.0.0"))
        assertFalse(VersionCompare.isNewer("nightly", "1.0.0"))
        assertFalse(VersionCompare.isNewer("1.0.1", "garbage"))
        assertTrue(VersionCompare.isNewer("1.0.10", "1.0.9"))
    }

    @Test fun trailingBuildLabelLettersAreIgnoredForOrdering() {
        assertTrue(VersionCompare.isValid("1.0.9ap"))
        assertTrue(VersionCompare.isValid("1.0.9ap-rc1"))
        assertTrue(VersionCompare.isNewer("1.0.10", "1.0.9ap"))
        assertFalse(VersionCompare.isNewer("1.0.9", "1.0.9ap"))
        assertFalse(VersionCompare.isValid("1.0.ap"))
        assertFalse(VersionCompare.isValid("ap"))
        assertFalse(VersionCompare.isValid("1.a.9"))
        // the new beta label: a pre-release of 1.1.1, older than the final 1.1.1, newer than 1.1.0
        assertTrue(VersionCompare.isValid("v1.1.1-newbeta"))
        assertTrue(VersionCompare.isNewer("1.1.1", "1.1.1-newbeta"))
        assertTrue(VersionCompare.isNewer("1.1.2", "1.1.1-newbeta"))
        assertTrue(VersionCompare.isNewer("1.1.1-newbeta", "1.1.0"))
    }

    @Test fun onlyGithubReleaseDownloadsAreAllowed() {
        assertTrue(UpdateRules.isAllowedDownloadUrl("https://github.com/me/LocalPlayer/releases/download/v1.0.1/app-release.apk"))
        assertFalse(UpdateRules.isAllowedDownloadUrl("http://github.com/me/LocalPlayer/releases/download/v1/a.apk"))
        assertFalse(UpdateRules.isAllowedDownloadUrl("https://evil.example/releases/download/v1/a.apk"))
        assertFalse(UpdateRules.isAllowedDownloadUrl("https://github.com.evil.example/me/x/releases/download/v1/a.apk"))
        assertFalse(UpdateRules.isAllowedDownloadUrl("https://github.com/me/x/archive/main.zip"))
    }

    @Test fun repoNamesAreValidated() {
        assertTrue(UpdateRules.isValidRepo("me/LocalPlayer"))
        assertFalse(UpdateRules.isValidRepo(""))
        assertFalse(UpdateRules.isValidRepo("me"))
        assertFalse(UpdateRules.isValidRepo("me/x/../y"))
        assertFalse(UpdateRules.isValidRepo("me/x?y=1"))
    }

    @Test fun autoCheck_isLimitedToOncePerWeekAndNeedsOptInAndRepo() {
        val day = UpdateRules.AUTO_CHECK_INTERVAL_MS
        assertTrue(UpdateRules.shouldAutoCheck(enabled = true, repoConfigured = true, nowMs = 1000L, 0L))
        assertFalse(UpdateRules.shouldAutoCheck(enabled = false, repoConfigured = true, nowMs = 1000L, 0L))
        assertFalse(UpdateRules.shouldAutoCheck(enabled = true, repoConfigured = false, nowMs = 1000L, 0L))
        assertFalse(UpdateRules.shouldAutoCheck(enabled = true, repoConfigured = true, nowMs = day, 1L + 1000L))
        assertTrue(UpdateRules.shouldAutoCheck(enabled = true, repoConfigured = true, nowMs = day + 5000L, 1000L))
        // a clock that went backwards must not block checks forever
        assertTrue(UpdateRules.shouldAutoCheck(enabled = true, repoConfigured = true, nowMs = 500L, 10_000L))
    }

    @Test fun tagsWithDotAfterV_andBetaOrdering() {
        assertTrue(VersionCompare.isValid("v.1.5.0-beta3"))
        assertTrue(VersionCompare.isValid("V.1.5.1"))
        assertTrue(VersionCompare.isNewer("v.1.5.0-beta3", "1.4.2"))
        assertTrue(VersionCompare.isNewer("v1.5.0-beta4", "1.5.0-beta3"))
        assertTrue(VersionCompare.isNewer("v.1.5.0-beta10", "v1.5.0-beta9"))
        assertFalse(VersionCompare.isNewer("1.5.0-beta3", "1.5.0-beta4"))
        assertFalse(VersionCompare.isNewer("1.5.0-beta3", "1.5.0-beta3"))
        assertTrue(VersionCompare.isNewer("1.5.0-rc1", "1.5.0-beta9"))
        assertTrue(VersionCompare.isNewer("1.5.0", "1.5.0-beta4"))
        assertFalse(VersionCompare.isNewer("1.5.0-beta4", "1.5.0"))
        assertTrue(VersionCompare.isNewer("1.5.1-beta1", "1.5.0"))
    }
}
