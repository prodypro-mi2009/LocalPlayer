/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.localplayer.music.ui.components.AppIcons
import com.localplayer.music.ui.components.AppTopBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.localplayer.music.ui.components.topFade
import com.localplayer.music.ui.components.AppBackButton
import com.localplayer.music.ui.components.SettingsTopBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.localplayer.music.R
import com.localplayer.music.ui.LibraryViewModel
import com.localplayer.music.ui.components.LocalBottomBarInset
import com.localplayer.music.ui.nav.NavState
import com.localplayer.music.ui.nav.Screen
import com.localplayer.music.ui.welcome.tourTarget

/**
 * Settings main page: ONE grouped container. Every entry is a row with a coloured round icon, a bold title and a
 * one-line description; rows are separated by thin gaps, the outer corners are large and the inner ones small.
 * Each entry opens its own sub-screen, so nothing is dumped flat here.
 */
@Composable
fun SettingsScreen(nav: NavState, viewModel: LibraryViewModel) {
    val welcomeSeen by viewModel.settings.welcomeSeen.collectAsStateWithLifecycle()
    fun e(title: Int, icon: ImageVector, tint: Color, screen: Screen, subtitle: Int = title) =
        SettingsEntry(title, subtitle, icon, tint) { nav.push(screen) }
    // Seven groups, each with a short title; a row is just an icon and a name (the one-line descriptions are gone).
    val sections: List<Pair<Int, List<SettingsEntry>>> = listOf(
        R.string.settings_sec_look to listOf(
            e(R.string.settings_appearance, AppIcons.Palette, Color(0xFF8A4F6B), Screen.SettingsAppearance),
            e(R.string.settings_language, AppIcons.Language, Color(0xFF1E5E8C), Screen.SettingsLanguage),
        ),
        R.string.settings_sec_music to listOf(
            e(R.string.settings_audio, AppIcons.GraphicEq, Color(0xFF7A5A12), Screen.SettingsAudio),
            e(R.string.settings_lyrics, AppIcons.Lyrics, Color(0xFF5E4B7A), Screen.SettingsLyrics),
            e(R.string.settings_your_mix, AppIcons.MusicNote, Color(0xFF7A3E5A), Screen.SettingsYourMix),
            e(R.string.settings_widgets, AppIcons.Widgets, Color(0xFF2F6B4A), Screen.SettingsWidgets),
        ),
        R.string.settings_sec_library to listOf(
            e(R.string.settings_library, AppIcons.Folder, Color(0xFF0B5C80), Screen.SettingsLibrary),
            e(R.string.stats_title, AppIcons.History, Color(0xFF3F5A82), Screen.TimeUsage),
        ),
        R.string.settings_sec_controls to listOf(
            e(R.string.settings_navigation, AppIcons.Compass, Color(0xFF6A4FA0), Screen.SettingsNavigation),
        ),
        R.string.settings_sec_online to listOfNotNull(
            e(R.string.dl_title, AppIcons.Download, Color(0xFFB23A3A), Screen.SettingsDownload),
            e(R.string.spotify_title, AppIcons.MusicNote, Color(0xFF1E7A45), Screen.SettingsSpotify),
            if (com.localplayer.music.jam.JamSwitch.ENABLED) e(R.string.jam_title, AppIcons.Cast, Color(0xFF2A7A8C), Screen.SettingsJam) else null,
        ),
        R.string.settings_sec_data to listOf(
            e(R.string.settings_backup, AppIcons.CloudUpload, Color(0xFF3A4A80), Screen.SettingsBackup),
        ),
        R.string.settings_sec_app to listOfNotNull(
            if (!com.localplayer.music.ui.welcome.WelcomeRules.allSeen(welcomeSeen)) e(R.string.welcome_title, AppIcons.Compass, Color(0xFF8A5A9A), Screen.Welcome) else null,
            e(R.string.settings_about, AppIcons.Info, Color(0xFF4A5560), Screen.SettingsAbout),
        ),
    )
    Column(Modifier.fillMaxSize()) {
        AppTopBar(
            leading = {
                AppBackButton(onClick = { nav.pop() })
                Text(
                    text = stringResource(R.string.settings),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                )
            },
        )
        val scrollState = rememberScrollState()
        com.localplayer.music.ui.welcome.TourAutoScroll(scrollState)
        Column(
            Modifier.topFade(scrollState).verticalScroll(scrollState).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            sections.forEach { (titleRes, list) ->
                Text(
                    stringResource(titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp),
                )
                list.forEachIndexed { i, entry -> SettingsRow(entry, position = i, count = list.size) }
            }
            Spacer(Modifier.height(16.dp + LocalBottomBarInset.current))
        }
    }
}

internal class SettingsEntry(
    val title: Int,
    val subtitle: Int,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit,
)

/** One row of the grouped list: big rounded outer corners on the first/last row, small ones between rows. */
@Composable
internal fun SettingsRow(entry: SettingsEntry, position: Int, count: Int) {
    val name = stringResource(entry.title)
    val outer = 28.dp
    val inner = 4.dp
    val shape = RoundedCornerShape(
        topStart = if (position == 0) outer else inner,
        topEnd = if (position == 0) outer else inner,
        bottomStart = if (position == count - 1) outer else inner,
        bottomEnd = if (position == count - 1) outer else inner,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .tourTarget("row:${entry.title}")
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClickLabel = name, onClick = entry.onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(entry.tint), contentAlignment = Alignment.Center) {
            Icon(entry.icon, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A settings hub: a page of coloured cards (same look as the main Settings list) that open the sub-pages. */
@Composable
internal fun SettingsHub(title: Int, nav: NavState, entries: List<SettingsEntry>) {
    Column(Modifier.fillMaxSize()) {
        SettingsTopBar(stringResource(title), onBack = { nav.pop() })
        val scrollState = rememberScrollState()
        Column(
            Modifier.topFade(scrollState).verticalScroll(scrollState).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            entries.forEachIndexed { i, e -> SettingsRow(e, position = i, count = entries.size) }
            Spacer(Modifier.height(16.dp + LocalBottomBarInset.current))
        }
    }
}

/** Navigation & gestures: the tab order and the song-row gestures. */
@Composable
fun NavigationHubScreen(nav: NavState) = SettingsHub(
    R.string.settings_navigation, nav,
    listOf(
        SettingsEntry(R.string.settings_tab_order, R.string.settings_card_tab_order, AppIcons.Tab, Color(0xFF4A5FA8)) { nav.push(Screen.SettingsTabOrder) },
        SettingsEntry(R.string.settings_gestures, R.string.settings_card_gestures, AppIcons.Gesture, Color(0xFF8A4A9A)) { nav.push(Screen.SettingsGestures) },
        SettingsEntry(R.string.settings_back_button, R.string.settings_card_back_button, AppIcons.ArrowBack, Color(0xFF3F8F7A)) { nav.push(Screen.SettingsBackButton) },
        SettingsEntry(R.string.settings_action_row, R.string.settings_card_action_row, AppIcons.Shuffle, Color(0xFFB0703A)) { nav.push(Screen.SettingsActionRow) },
    ),
)
