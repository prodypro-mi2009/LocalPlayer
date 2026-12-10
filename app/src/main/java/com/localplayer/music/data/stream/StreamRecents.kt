/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.stream

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The last few stream links the user played, newest first. Stored on the phone only (a small private preferences file). */
class StreamRecents(context: Context) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<String>> = _items.asStateFlow()

    private fun load(): List<String> =
        prefs.getString(KEY, null).orEmpty().split('\n').map { it.trim() }.filter { it.isNotEmpty() }

    fun add(url: String) {
        val next = StreamRules.pushRecent(_items.value, url)
        prefs.edit { putString(KEY, next.joinToString("\n")) }
        _items.value = next
    }

    fun remove(url: String) {
        val next = _items.value.filterNot { it == url }
        prefs.edit { putString(KEY, next.joinToString("\n")) }
        _items.value = next
    }

    private companion object {
        const val FILE = "stream_recents"
        const val KEY = "urls"
    }
}
