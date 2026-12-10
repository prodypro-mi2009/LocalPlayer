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

class UpdateRateLimitTest {
    @Test fun exhaustedLimitIsRateLimit() = assertTrue(UpdateChecker.isRateLimit("0", null))

    @Test fun retryAfterIsRateLimit() = assertTrue(UpdateChecker.isRateLimit(null, "60"))

    @Test fun plainForbiddenIsNot() {
        assertFalse(UpdateChecker.isRateLimit(null, null))
        assertFalse(UpdateChecker.isRateLimit("42", null))
        assertFalse(UpdateChecker.isRateLimit("42", " "))
    }
}
