/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.screens

import com.localplayer.music.ui.components.FadingLazyColumn

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localplayer.music.R
import com.localplayer.music.data.library.AddedFolder
import com.localplayer.music.data.library.FolderEntry
import com.localplayer.music.data.library.FolderKeys
import com.localplayer.music.ui.LibraryViewModel
import com.localplayer.music.ui.components.AppIcons
import com.localplayer.music.ui.components.ArtworkImage
import com.localplayer.music.ui.components.ConfirmDialog
import com.localplayer.music.ui.components.SettingsTopBar
import com.localplayer.music.ui.components.SettingsNote
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import com.localplayer.music.ui.components.EmptyState
import com.localplayer.music.ui.components.artworkRef
import com.localplayer.music.ui.components.barPadding
import com.localplayer.music.ui.nav.NavState

/** "Internal storage" / "SD card 1234-abcd" for a folder key's volume. */
@Composable
fun volumeLabel(key: String): String {
    val volume = FolderKeys.volumeOf(key)
    return if (volume == FolderKeys.PRIMARY_VOLUME) stringResource(R.string.storage_internal)
    else stringResource(R.string.storage_card, volume)
}

/** "Internal storage / Music / Rock" */
@Composable
fun folderDisplay(key: String): String {
    val path = FolderKeys.relativePathOf(key)
    return if (path.isEmpty()) volumeLabel(key) else "${volumeLabel(key)} / ${path.replace("/", " / ")}"
}

private val OuterCorner = 24.dp
private val InnerCorner = 5.dp

/** One card of a connected group (big corners at the ends, small ones between), like the cards of the Settings pages. */
@Composable
private fun GroupCard(index: Int, count: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val top = if (index == 0) OuterCorner else InnerCorner
    val bottom = if (index == count - 1) OuterCorner else InnerCorner
    Surface(
        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) { content() }
}

/** Small coloured title above a group (same look as the group titles in Settings). */
@Composable
private fun GroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 32.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
    )
}

/** Round icon on a soft accent circle, the leading element of the cards. */
@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onPrimaryContainer) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp)) }
    }
}

/** A card that explains why the list is empty. */
@Composable
private fun EmptyCard(text: String) {
    GroupCard(0, 1) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
        )
    }
}

private val ListPadding = 16.dp
private val ListGap = 3.dp

/** Songs the user hid. Nothing here deletes a file; "Show again" puts the song back everywhere. */
@Composable
fun HiddenSongsScreen(nav: NavState, viewModel: LibraryViewModel) {
    val hidden by viewModel.hiddenTracks.collectAsStateWithLifecycle()
    val list = hidden
    Column(Modifier.fillMaxSize()) {
        SettingsTopBar(title = stringResource(R.string.hidden_songs), onBack = { nav.pop() }, infoTexts = listOf(stringResource(R.string.hidden_songs_note)))
        when {
            list == null -> Unit
            list.isEmpty() -> EmptyState(stringResource(R.string.hidden_songs_empty), Modifier.fillMaxSize())
            else -> FadingLazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = barPadding(extra = 16.dp, horizontal = ListPadding, top = 4.dp),
            ) {
                item(key = "all") {
                    FilledTonalButton(onClick = viewModel::unhideAll, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).heightIn(min = 52.dp)) {
                        Icon(AppIcons.Visibility, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.show_all_again))
                    }
                }
                items(list.size, key = { list[it].id }) { index ->
                    val song = list[index]
                    GroupCard(index, list.size, Modifier.padding(bottom = if (index == list.lastIndex) 0.dp else ListGap)) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtworkImage(artwork = song.artworkRef(), size = 52.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(song.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    song.artist ?: stringResource(R.string.unknown_artist),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            FilledTonalIconButton(onClick = { viewModel.unhideTrack(song.uri) }) {
                                Icon(AppIcons.Visibility, contentDescription = stringResource(R.string.show_again))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Library folders: add a folder through the system picker (persisted permission), see which folders are in the
 * library, switch folders off/on, remove the access of an added folder and rescan.
 */
@Composable
fun LibraryFoldersScreen(nav: NavState, viewModel: LibraryViewModel) {
    val state by viewModel.folderState.collectAsStateWithLifecycle()
    val scan by viewModel.scanState.collectAsStateWithLifecycle()
    var removing by remember { mutableStateOf<AddedFolder?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.addLibraryFolder(uri)
    }

    Column(Modifier.fillMaxSize()) {
        SettingsTopBar(title = stringResource(R.string.library_folders), onBack = { nav.pop() }, infoTexts = listOf(stringResource(R.string.library_folders_note)))
        FadingLazyColumn(Modifier.fillMaxSize(), contentPadding = barPadding(extra = 16.dp, horizontal = ListPadding, top = 4.dp)) {
            item(key = "intro") {
                Column {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { picker.launch(null) }, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                            Icon(AppIcons.FolderAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.add_folder), maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                        FilledTonalButton(onClick = viewModel::rescan, enabled = !scan.isScanning, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                            Icon(AppIcons.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.rescan_folders), maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                    if (scan.isScanning) {
                        com.localplayer.music.ui.components.ChunkyProgress(null, Modifier.padding(top = 14.dp))
                        Text(
                            stringResource(R.string.folders_scanning),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp, start = 16.dp),
                        )
                    }
                }
            }

            item(key = "added-header") { GroupTitle(stringResource(R.string.added_folders)) }
            val folders = state ?: return@FadingLazyColumn
            if (folders.added.isEmpty()) {
                item(key = "added-empty") { EmptyCard(stringResource(R.string.no_added_folders)) }
            }
            items(folders.added.size, key = { "added-" + folders.added[it].treeUri }) { index ->
                AddedFolderCard(folders.added[index], index, folders.added.size, onRemove = { removing = folders.added[index] })
            }

            item(key = "all-header") { GroupTitle(stringResource(R.string.folders_in_library)) }
            if (folders.folders.isEmpty()) {
                item(key = "all-empty") { EmptyCard(stringResource(R.string.no_folders_yet)) }
            }
            items(folders.folders.size, key = { "folder-" + folders.folders[it].key }) { index ->
                val entry = folders.folders[index]
                FolderSwitchCard(entry, index, folders.folders.size, onChange = { included -> viewModel.setFolderExcluded(entry.key, !included) })
            }
        }
    }

    removing?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.remove_folder_access),
            body = stringResource(R.string.remove_folder_access_body, target.label),
            confirmLabel = stringResource(R.string.remove),
            onConfirm = {
                viewModel.removeLibraryFolder(target.treeUri)
                removing = null
            },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun AddedFolderCard(folder: AddedFolder, index: Int, count: Int, onRemove: () -> Unit) {
    GroupCard(index, count, Modifier.padding(bottom = if (index == count - 1) 0.dp else ListGap)) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(AppIcons.Folder)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(folder.label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    folderDisplay(folder.key),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    pluralStringResource(R.plurals.track_count, folder.trackCount, folder.trackCount) + " · " +
                        stringResource(if (folder.accessible) R.string.folder_access_ok else R.string.folder_access_lost),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (folder.accessible) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
            }
            TextButton(onClick = onRemove) { Text(stringResource(R.string.remove_folder_access_short)) }
        }
    }
}

@Composable
private fun FolderSwitchCard(entry: FolderEntry, index: Int, count: Int, onChange: (Boolean) -> Unit) {
    // A folder under an excluded parent cannot be switched on by itself: the parent decides.
    val lockedByParent = entry.excluded && entry.excludedBy != entry.key
    val included = !entry.excluded
    val path = FolderKeys.relativePathOf(entry.key)
    val name = if (path.isEmpty()) volumeLabel(entry.key) else path.substringAfterLast('/')
    val parent = if (path.isEmpty()) "" else folderDisplay(entry.key).substringBeforeLast(" / ", "")
    GroupCard(index, count, Modifier.padding(bottom = if (index == count - 1) 0.dp else ListGap)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .toggleable(value = included, enabled = !lockedByParent, role = Role.Switch, onValueChange = onChange)
                .padding(start = 14.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIcon(AppIcons.Folder)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (parent.isNotEmpty()) {
                    Text(
                        parent,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val subtitle = when {
                    lockedByParent -> stringResource(R.string.folder_excluded_by, folderDisplay(entry.excludedBy.orEmpty()))
                    entry.excluded -> stringResource(R.string.folder_excluded)
                    else -> pluralStringResource(R.plurals.track_count, entry.trackCount, entry.trackCount)
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = included, onCheckedChange = null, enabled = !lockedByParent)
        }
    }
}

/**
 * Settings > Library > Duplicate songs. The check runs only when this screen opens (title + artist + duration, no file is read).
 * "Hide extra copies" hides all but the biggest file of each group; nothing is deleted, and Hidden songs brings them back.
 */
@Composable
fun DuplicatesScreen(nav: NavState, viewModel: LibraryViewModel) {
    val groups by viewModel.duplicates.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.findDuplicates() }
    val list = groups
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxSize()) {
        SettingsTopBar(
            title = stringResource(R.string.duplicates_title),
            onBack = { nav.pop() },
            infoTexts = if (list.isNullOrEmpty()) emptyList() else listOf(pluralStringResource(R.plurals.duplicates_note, list.size, list.size)),
        )
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            list.isEmpty() -> EmptyState(stringResource(R.string.duplicates_empty), Modifier.fillMaxSize())
            else -> FadingLazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = barPadding(extra = 16.dp, horizontal = ListPadding, top = 4.dp),
            ) {
                item(key = "all") {
                    FilledTonalButton(onClick = { viewModel.hideDuplicateCopies(list) }, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).heightIn(min = 52.dp)) {
                        Icon(AppIcons.VisibilityOff, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.duplicates_hide_all))
                    }
                }
                items(list.size, key = { list[it].keep.id }) { index ->
                    val g = list[index]
                    GroupCard(index, list.size, Modifier.padding(bottom = if (index == list.lastIndex) 0.dp else ListGap)) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                            Text(g.keep.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(
                                    g.keep.artist,
                                    stringResource(if (g.sameFile) R.string.duplicates_same_file else R.string.duplicates_similar),
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (t in g.tracks) {
                                    val keep = t.id == g.keep.id
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (keep) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            (if (keep) "✓  " else "–  ") + (t.name ?: t.title) + "  (" + android.text.format.Formatter.formatShortFileSize(context, t.sizeBytes) + ")",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (keep) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                            TextButton(onClick = { viewModel.hideDuplicateCopies(listOf(g)) }, modifier = Modifier.padding(top = 4.dp)) {
                                Text(stringResource(R.string.duplicates_hide_extra))
                            }
                        }
                    }
                }
            }
        }
    }
}
