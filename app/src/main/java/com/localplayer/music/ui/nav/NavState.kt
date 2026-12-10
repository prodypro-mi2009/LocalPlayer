/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.nav

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver

/**
 * Back stack that survives rotation and process restarts. All decisions (no duplicates of Lyrics / Queue /
 * Settings / Search / Recent, ignoring a repeated push of the top screen, pop at the root) live in [NavRules];
 * this class only applies them to an observable list with the smallest possible number of writes.
 */
class NavState(initial: List<Screen> = listOf(Screen.Home)) {
    val stack = mutableStateListOf<Screen>().apply { addAll(initial.ifEmpty { listOf(Screen.Home) }) }

    val current: Screen get() = stack.last()

    /**
     * The screen removed by the last [pop], set in the same snapshot as the stack change, so the window can keep drawing it
     * while it slides out (nothing is ever drawn "one frame late"). Cleared by the window when the slide ends, and by any push.
     */
    var popped: Screen? by mutableStateOf(null)
        private set

    fun clearPopped() {
        popped = null
    }

    fun push(screen: Screen) {
        popped = null
        applyTarget(NavRules.push(stack.toList(), screen))
    }

    /** Returns false when already at the root. */
    fun pop(): Boolean {
        val next = NavRules.pop(stack.toList()) ?: return false
        val leaving = current
        applyTarget(next)
        popped = leaving
        return true
    }

    /** Back to the first screen of the stack (used by the guided tour, which starts from Home). */
    fun popToRoot() {
        popped = null
        applyTarget(listOf(stack.first()))
    }

    /** Removes the top screen and opens [screen] instead (used after creating things). */
    fun replaceTop(screen: Screen) {
        popped = null
        applyTarget(NavRules.replaceTop(stack.toList(), screen))
    }

    private fun applyTarget(target: List<Screen>) = NavRules.applyTo(stack, target)

    companion object {
        val Saver = listSaver<NavState, String>(
            save = { state -> state.stack.map { it.encode() } },
            restore = { saved -> NavState(saved.map { decodeScreen(it) }) },
        )
    }
}
