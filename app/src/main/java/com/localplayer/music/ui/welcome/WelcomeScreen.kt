/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.welcome

import android.content.pm.PackageInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localplayer.music.AppContainer
import com.localplayer.music.R
import com.localplayer.music.ui.components.AppIcons
import com.localplayer.music.ui.components.LocalBottomBarInset
import com.localplayer.music.ui.components.SettingsTopBar
import com.localplayer.music.ui.components.topFade
import com.localplayer.music.ui.nav.NavState
import com.localplayer.music.ui.nav.Screen

private class WelcomeItem(val id: String, val title: Int, val desc: Int, val icon: ImageVector, val tint: Color, val target: Screen?, val tour: String?)

private class WelcomeSection(val title: Int, val items: List<WelcomeItem>)

/** Everything added since version 1.7.7, grouped by where it is used. A line with an arrow-less tap target opens its page. */
private val sections: List<WelcomeSection> = listOf(
    WelcomeSection(R.string.welcome_sec_buttons, listOf(
        WelcomeItem("shuffle", R.string.welcome_shuffle_t, R.string.welcome_shuffle_d, AppIcons.Shuffle, Color(0xFF6A4FA0), Screen.SettingsActionRow, "shuffle"),
        WelcomeItem("back", R.string.welcome_back_t, R.string.welcome_back_d, AppIcons.ArrowBack, Color(0xFF3A4A80), Screen.SettingsBackButton, "back"),
        WelcomeItem("queue", R.string.welcome_queue_t, R.string.welcome_queue_d, AppIcons.PlayLast, Color(0xFF5A3F8F), Screen.SettingsGestures, "queue"),
    )),
    WelcomeSection(R.string.welcome_sec_look, listOf(
        WelcomeItem("blur", R.string.welcome_blur_t, R.string.welcome_blur_d, AppIcons.Image, Color(0xFF8A4F6B), Screen.SettingsTheme, "blur"),
        WelcomeItem("covercolors", R.string.welcome_covercolors_t, R.string.welcome_covercolors_d, AppIcons.Palette, Color(0xFF8A4F6B), Screen.SettingsTheme, null),
        WelcomeItem("genres", R.string.welcome_genres_t, R.string.welcome_genres_d, AppIcons.Dashboard, Color(0xFF3F7A7A), null, null),
    )),
    WelcomeSection(R.string.welcome_sec_player, listOf(
        WelcomeItem("lyricsplayer", R.string.welcome_lyricsplayer_t, R.string.welcome_lyricsplayer_d, AppIcons.Lyrics, Color(0xFF5E4B7A), Screen.SettingsLyrics, "lyricsplayer"),
        WelcomeItem("lyricstools", R.string.welcome_lyricstools_t, R.string.welcome_lyricstools_d, AppIcons.Edit, Color(0xFF7A5A12), Screen.SettingsLyrics, "lyricstools"),
        WelcomeItem("filechip", R.string.welcome_filechip_t, R.string.welcome_filechip_d, AppIcons.VisibilityOff, Color(0xFF4A5560), Screen.SettingsNowPlaying, "filechip"),
        WelcomeItem("details", R.string.welcome_details_t, R.string.welcome_details_d, AppIcons.Info, Color(0xFF4A5560), null, null),
        WelcomeItem("npplaylist", R.string.welcome_npplaylist_t, R.string.welcome_npplaylist_d, AppIcons.Add, Color(0xFF2F6B4A), null, null),
        WelcomeItem("hidetabs", R.string.welcome_hidetabs_t, R.string.welcome_hidetabs_d, AppIcons.Tab, Color(0xFF4A5FA8), Screen.SettingsTabOrder, null),
        WelcomeItem("keep", R.string.welcome_keep_t, R.string.welcome_keep_d, AppIcons.Play, Color(0xFF2F6B4A), Screen.SettingsPlayback, "keep"),
    )),
    WelcomeSection(R.string.welcome_sec_sound, listOf(
        WelcomeItem("rg", R.string.welcome_rg_t, R.string.welcome_rg_d, AppIcons.VolumeUp, Color(0xFF7A5A12), Screen.SettingsReplayGain, "rg"),
        WelcomeItem("sleep", R.string.welcome_sleep_t, R.string.welcome_sleep_d, AppIcons.Timer, Color(0xFF1E5E8C), null, null),
    )),
    WelcomeSection(R.string.welcome_sec_library, listOf(
        WelcomeItem("bulk", R.string.welcome_bulk_t, R.string.welcome_bulk_d, AppIcons.Edit, Color(0xFF0B5C80), null, null),
        WelcomeItem("m3u", R.string.welcome_m3u_t, R.string.welcome_m3u_d, AppIcons.Upload, Color(0xFF2A7A8C), null, null),
        WelcomeItem("playlistorder", R.string.welcome_playlistorder_t, R.string.welcome_playlistorder_d, AppIcons.Add, Color(0xFF7A4B3F), Screen.SettingsLibrary, null),
        WelcomeItem("folder", R.string.welcome_folder_t, R.string.welcome_folder_d, AppIcons.Folder, Color(0xFF0B5C80), Screen.LibraryFolders, "folder"),
    )),
    WelcomeSection(R.string.welcome_sec_online, listOf(
        WelcomeItem("radio", R.string.welcome_radio_t, R.string.welcome_radio_d, AppIcons.Cast, Color(0xFF2F6B7A), Screen.SettingsPlayback, null),
    )),
    WelcomeSection(R.string.welcome_sec_safety, listOf(
        WelcomeItem("updates", R.string.welcome_updates_t, R.string.welcome_updates_d, AppIcons.Info, Color(0xFF4A5560), Screen.SettingsAbout, "updates"),
    )),
)

/**
 * A guide to where the features are, in the same look as Settings (round coloured icons, grouped rounded cards).
 * Opened once per installed version (see [WelcomeRules]) and any time from Settings.
 */
@Composable
fun WelcomeScreen(nav: NavState, container: AppContainer) {
    val context = LocalContext.current
    val fresh = remember(context) {
        try {
            val info: PackageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            WelcomeRules.isFreshInstall(info.firstInstallTime, info.lastUpdateTime)
        } catch (e: Exception) {
            true
        }
    }
    val seen by container.settings.welcomeSeen.collectAsStateWithLifecycle()
    val tour = LocalTour.current
    val open: (WelcomeItem) -> Unit = { item ->
        container.settings.markWelcomeSeen(item.id)
        val steps = item.tour?.let { WelcomeTours.all[it] }
        when {
            steps != null -> {
                // Leave the guide with the normal slide, then begin at the first step that fits the screen we land on.
                nav.pop()
                val from = steps.indexOfFirst { st -> if (st.screen == null) nav.stack.size == 1 else nav.current == st.screen }
                if (from >= 0) {
                    tour.start(steps.drop(from))
                } else {
                    while (nav.stack.size > 1) nav.pop()
                    tour.start(steps)
                }
            }
            item.target != null -> nav.push(item.target)
        }
    }
    Column(Modifier.fillMaxSize()) {
        SettingsTopBar(stringResource(R.string.welcome_title), onBack = { nav.pop() })
        val scroll = rememberScrollState()
        Column(
            Modifier.topFade(scroll).verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer).padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    Icon(AppIcons.Compass, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
                }
                Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(if (fresh) R.string.welcome_headline_new else R.string.welcome_headline_update),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        stringResource(if (fresh) R.string.welcome_intro_new else R.string.welcome_intro_update),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            val left = sections.map { sec -> WelcomeSection(sec.title, sec.items.filter { it.id !in seen }) }.filter { it.items.isNotEmpty() }
            if (left.isEmpty()) {
                Text(
                    stringResource(R.string.welcome_all_seen),
                    modifier = Modifier.padding(start = 12.dp, top = 18.dp, end = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            left.forEach { section ->
                Text(
                    stringResource(section.title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 12.dp, top = 18.dp, bottom = 6.dp),
                )
                section.items.forEachIndexed { i, item ->
                    WelcomeRow(item, position = i, count = section.items.size, onOpen = { open(item) })
                }
            }
            Text(
                stringResource(R.string.welcome_reopen),
                modifier = Modifier.padding(start = 12.dp, top = 18.dp, end = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { nav.pop() },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp),
            ) { Text(stringResource(R.string.welcome_got_it)) }
            Spacer(Modifier.height(16.dp + LocalBottomBarInset.current))
        }
    }
}

@Composable
private fun WelcomeRow(item: WelcomeItem, position: Int, count: Int, onOpen: () -> Unit) {
    val outer = 28.dp
    val inner = 4.dp
    val shape = RoundedCornerShape(
        topStart = if (position == 0) outer else inner,
        topEnd = if (position == 0) outer else inner,
        bottomStart = if (position == count - 1) outer else inner,
        bottomEnd = if (position == count - 1) outer else inner,
    )
    val name = stringResource(item.title)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClickLabel = name, onClick = onOpen)
            .heightIn(min = 80.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(item.tint), contentAlignment = Alignment.Center) {
            Icon(item.icon, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(item.desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (item.target == null && item.tour == null) {
            Icon(AppIcons.Close, contentDescription = stringResource(R.string.welcome_dismiss), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp).size(20.dp))
        }
    }
}
