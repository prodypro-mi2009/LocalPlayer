/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

const val TRACK_COLS =
    "id, uri, title, artist, primaryArtist, primaryArtistKey, album, albumArtist, albumGroupKey, genre, year, " +
        "trackNumber, discNumber, durationMs, hasArtwork, lastModified"
const val TRACK_COLS_T =
    "t.id, t.uri, t.title, t.artist, t.primaryArtist, t.primaryArtistKey, t.album, t.albumArtist, " +
        "t.albumGroupKey, t.genre, t.year, t.trackNumber, t.discNumber, t.durationMs, t.hasArtwork, t.lastModified"
/**
 * What the library shows: the file is available, it is music, the user did not hide it and it is not in a
 * folder the user switched off. (excluded_folders.prefix is deliberately not called folderKey, so the column
 * inside the sub-select can never be confused with tracks.folderKey.)
 */
const val VISIBLE = "isAvailable = 1 AND isExcluded = 0 " +
    "AND uri NOT IN (SELECT trackUri FROM hidden_tracks) " +
    "AND NOT EXISTS (SELECT 1 FROM excluded_folders e WHERE substr(folderKey, 1, length(e.prefix)) = e.prefix)"
const val VISIBLE_T = "t.isAvailable = 1 AND t.isExcluded = 0 " +
    "AND t.uri NOT IN (SELECT trackUri FROM hidden_tracks) " +
    "AND NOT EXISTS (SELECT 1 FROM excluded_folders e WHERE substr(t.folderKey, 1, length(e.prefix)) = e.prefix)"

/** Lightweight projection used by lists and for building the playback queue. */
data class TrackListItem(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String?,
    val primaryArtist: String?,
    /** Library artist group key ("" / null = Unknown Artist). Used for "Go to artist". */
    val primaryArtistKey: String?,
    val album: String?,
    val albumArtist: String?,
    /** Library album group key. Used for "Go to album". */
    val albumGroupKey: String?,
    val genre: String?,
    val year: Int?,
    val trackNumber: Int?,
    val discNumber: Int?,
    val durationMs: Long,
    val hasArtwork: Boolean,
    val lastModified: Long,
)

/** What the scanner needs to decide whether a file is new, changed or unchanged. */
data class TrackSyncInfo(
    val id: Long,
    val uri: String,
    val mediaType: Int,
    val lastModified: Long,
    val sizeBytes: Long,
    val isAvailable: Boolean,
    val indexVersion: Int,
    val folderKey: String?,
    val artist: String?,
)

data class FolderFile(val folderKey: String, val displayName: String)

data class PlaylistHolds(val playlistId: Long, val n: Int)

data class FolderRow(val folderKey: String, val trackCount: Int)

data class HiddenOrphanRow(val uri: String, val hiddenAt: Long, val displayName: String?, val sizeBytes: Long?)

data class HiddenCandidateRow(val uri: String, val displayName: String, val sizeBytes: Long)

data class ArtRow(val trackId: Long, val uri: String, val lastModified: Long)

data class ArtistRow(
    val artistKey: String,
    val name: String?,
    val trackCount: Int,
    val artId: Long?,
    val artUri: String?,
    val artModified: Long?,
)

data class AlbumRow(
    val groupKey: String,
    val title: String?,
    val artist: String?,
    val year: Int?,
    val trackCount: Int,
    val durationMs: Long,
    val artId: Long?,
    val artUri: String?,
    val artModified: Long?,
)

data class GenreRow(val genreKey: String, val name: String?, val trackCount: Int)

data class YearRow(val year: Int, val trackCount: Int)

data class PlaylistRow(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val totalDurationMs: Long,
    val sourceFolderKey: String? = null,
    val sourceFolderLabel: String? = null,
    val sourceIncludesSubfolders: Boolean = true,
    val folderSyncedAt: Long = 0,
    val folderSyncAdded: Int = 0,
    val folderSyncRemoved: Int = 0,
    val folderSyncStatus: Int = 0,
    val coverFile: String? = null,
)

@Dao
interface TrackDao {
    // --- lists and search (SQL is built in the repository from fixed fragments, never from user text) ---
    @RawQuery(observedEntities = [TrackEntity::class, HiddenTrackEntity::class, ExcludedFolderEntity::class])
    fun observeTracksRaw(query: SupportSQLiteQuery): Flow<List<TrackListItem>>

    @RawQuery
    suspend fun queryTracksRaw(query: SupportSQLiteQuery): List<TrackListItem>

    /** Everything Your Mix may choose from: the songs the library shows (not hidden, available, not switched off). */
    @Query(
        "SELECT id, uri, title, primaryArtistKey AS artistKey, albumGroupKey AS albumKey, genreKey, durationMs, " +
            "dateAdded FROM tracks WHERE $VISIBLE",
    )
    suspend fun mixCandidates(): List<com.localplayer.music.data.mix.MixCandidate>

    @Query("SELECT $TRACK_COLS FROM tracks WHERE $VISIBLE AND uri IN (:uris)")
    suspend fun itemsByUris(uris: List<String>): List<TrackListItem>

    @Query("SELECT uri FROM tracks WHERE $VISIBLE")
    suspend fun visibleUris(): List<String>

    /** Every song the library shows, with what duplicate detection and M3U matching need (one-shot, read on demand only). */
    @Query(
        "SELECT t.id AS id, t.uri AS uri, t.title AS title, COALESCE(t.primaryArtist, t.artist) AS artist, t.album AS album, " +
            "t.durationMs AS durationMs, t.sizeBytes AS sizeBytes, t.displayName AS name, t.lastModified AS lastModified " +
            "FROM tracks t WHERE $VISIBLE_T",
    )
    suspend fun visibleBriefs(): List<com.localplayer.music.data.library.DupTrack>

    @RawQuery
    suspend fun queryArtistsRaw(query: SupportSQLiteQuery): List<ArtistRow>

    @RawQuery
    suspend fun queryAlbumsRaw(query: SupportSQLiteQuery): List<AlbumRow>

    // --- single tracks ---
    @Query("SELECT $TRACK_COLS FROM tracks WHERE id = :id")
    suspend fun getItem(id: Long): TrackListItem?

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getEntity(id: Long): TrackEntity?

    @Query("SELECT * FROM tracks WHERE uri = :uri")
    suspend fun getEntityByUri(uri: String): TrackEntity?

    /**
     * The artwork loader read this file successfully and found no embedded picture. Only rows the
     * MediaStore fast scanner created (which cannot know) are corrected; rows read from the real
     * file already carry the true value.
     */
    @Query("UPDATE tracks SET hasArtwork = 0 WHERE id = :id AND hasArtwork = 1 AND indexVersion = :fastVersion")
    suspend fun clearUnverifiedArtwork(id: Long, fastVersion: Int): Int

    @Query("SELECT id AS trackId, uri, lastModified FROM tracks WHERE id IN (:ids)")
    suspend fun artRefs(ids: List<Long>): List<ArtRow>

    // --- library groups ---
    @Query(
        "SELECT g.k AS artistKey, g.n AS name, g.c AS trackCount, a.id AS artId, a.uri AS artUri, " +
            "a.lastModified AS artModified FROM (" +
            "SELECT COALESCE(primaryArtistKey, '') AS k, primaryArtist AS n, COUNT(*) AS c, " +
            "MAX(CASE WHEN hasArtwork = 1 THEN id END) AS artId " +
            "FROM tracks WHERE $VISIBLE GROUP BY COALESCE(primaryArtistKey, ''), primaryArtist) g " +
            "LEFT JOIN tracks a ON a.id = g.artId",
    )
    fun observeArtistRows(): Flow<List<ArtistRow>>

    @Query(
        "SELECT g.k AS groupKey, g.t AS title, g.ar AS artist, g.y AS year, g.c AS trackCount, g.d AS durationMs, " +
            "a.id AS artId, a.uri AS artUri, a.lastModified AS artModified FROM (" +
            "SELECT albumGroupKey AS k, MIN(album) AS t, COALESCE(MIN(albumArtist), MIN(primaryArtist)) AS ar, " +
            "MIN(year) AS y, COUNT(*) AS c, COALESCE(SUM(durationMs), 0) AS d, " +
            "MAX(CASE WHEN hasArtwork = 1 THEN id END) AS artId " +
            "FROM tracks WHERE $VISIBLE AND albumGroupKey IS NOT NULL GROUP BY albumGroupKey) g " +
            "LEFT JOIN tracks a ON a.id = g.artId",
    )
    fun observeAlbumRows(): Flow<List<AlbumRow>>

    @Query(
        "SELECT g.k AS groupKey, g.t AS title, g.ar AS artist, g.y AS year, g.c AS trackCount, g.d AS durationMs, " +
            "a.id AS artId, a.uri AS artUri, a.lastModified AS artModified FROM (" +
            "SELECT albumGroupKey AS k, MIN(album) AS t, COALESCE(MIN(albumArtist), MIN(primaryArtist)) AS ar, " +
            "MIN(year) AS y, COUNT(*) AS c, COALESCE(SUM(durationMs), 0) AS d, " +
            "MAX(CASE WHEN hasArtwork = 1 THEN id END) AS artId " +
            "FROM tracks WHERE $VISIBLE AND albumGroupKey IS NOT NULL " +
            "AND (primaryArtistKey = :artistKey OR (:artistKey = '' AND primaryArtistKey IS NULL)) " +
            "GROUP BY albumGroupKey) g LEFT JOIN tracks a ON a.id = g.artId",
    )
    fun observeAlbumRowsForArtist(artistKey: String): Flow<List<AlbumRow>>

    @Query(
        "SELECT COALESCE(genreKey, '') AS genreKey, genre AS name, COUNT(*) AS trackCount " +
            "FROM tracks WHERE $VISIBLE GROUP BY COALESCE(genreKey, ''), genre",
    )
    fun observeGenreRows(): Flow<List<GenreRow>>

    @Query(
        "SELECT COALESCE(year, 0) AS year, COUNT(*) AS trackCount FROM tracks WHERE $VISIBLE " +
            "GROUP BY COALESCE(year, 0) ORDER BY year DESC",
    )
    fun observeYearRows(): Flow<List<YearRow>>

    // --- detail lists ---
    @Query(
        "SELECT $TRACK_COLS FROM tracks WHERE $VISIBLE " +
            "AND (primaryArtistKey = :artistKey OR (:artistKey = '' AND primaryArtistKey IS NULL)) " +
            "ORDER BY albumSort IS NULL, albumSort, COALESCE(discNumber, 1), trackNumber IS NULL, trackNumber, titleSort",
    )
    fun observeArtistTracks(artistKey: String): Flow<List<TrackListItem>>

    @Query(
        "SELECT $TRACK_COLS FROM tracks WHERE $VISIBLE AND albumGroupKey = :groupKey " +
            "ORDER BY COALESCE(discNumber, 1), trackNumber IS NULL, trackNumber, titleSort",
    )
    fun observeAlbumTracks(groupKey: String): Flow<List<TrackListItem>>

    @Query(
        "SELECT $TRACK_COLS FROM tracks WHERE $VISIBLE " +
            "AND (genreKey = :genreKey OR (:genreKey = '' AND genreKey IS NULL)) ORDER BY titleSort",
    )
    fun observeGenreTracks(genreKey: String): Flow<List<TrackListItem>>

    @Query(
        "SELECT $TRACK_COLS FROM tracks WHERE $VISIBLE " +
            "AND (year = :year OR (:year = 0 AND year IS NULL)) ORDER BY titleSort",
    )
    fun observeYearTracks(year: Int): Flow<List<TrackListItem>>

    @Query(
        "SELECT $TRACK_COLS_T FROM (SELECT trackUri, MAX(playedAt) AS lastPlayed FROM listening_history " +
            "GROUP BY trackUri ORDER BY lastPlayed DESC LIMIT 200) h " +
            "JOIN tracks t ON t.uri = h.trackUri WHERE $VISIBLE_T ORDER BY h.lastPlayed DESC",
    )
    fun observeRecentlyPlayed(): Flow<List<TrackListItem>>

    @Query(
        "SELECT COALESCE(MAX(scannedAt), 0) + COUNT(*) " +
            "+ (SELECT COALESCE(MAX(hiddenAt), 0) + COUNT(*) FROM hidden_tracks) " +
            "+ (SELECT COALESCE(MAX(excludedAt), 0) + COUNT(*) FROM excluded_folders) FROM tracks",
    )
    fun observeStamp(): Flow<Long>

    // --- scanner ---
    @Query("SELECT id, uri, mediaType, lastModified, sizeBytes, isAvailable, indexVersion, folderKey, artist FROM tracks")
    suspend fun getSyncInfo(): List<TrackSyncInfo>

    @Query("SELECT DISTINCT albumArtist FROM tracks WHERE albumArtist IS NOT NULL")
    suspend fun distinctAlbumArtists(): List<String>

    @Query("SELECT trackUri, primaryArtist FROM primary_artist_overrides")
    suspend fun allOverrides(): List<PrimaryArtistOverrideEntity>

    /** The primary-artist override of one track (null when there is none); avoids loading them all. */
    @Query("SELECT primaryArtist FROM primary_artist_overrides WHERE trackUri = :uri")
    suspend fun overrideFor(uri: String): String?

    /** Inserts rows with id = 0 (returns the new row id) and updates rows whose id exists (returns -1). */
    @Upsert
    suspend fun upsertAll(tracks: List<TrackEntity>): List<Long>

    @Upsert
    suspend fun upsert(track: TrackEntity): Long

    @Query("UPDATE tracks SET folderKey = :key WHERE id IN (:ids)")
    suspend fun setFolderKey(key: String, ids: List<Long>)

    /** (folderKey, displayName) of everything MediaStore lists; used so a picked folder never duplicates it. */
    @Query("SELECT folderKey, displayName FROM tracks WHERE uri LIKE 'content://media/%' AND folderKey IS NOT NULL")
    suspend fun mediaStoreFiles(): List<FolderFile>

    @Query("SELECT id FROM tracks WHERE substr(uri, 1, length(:prefix)) = :prefix")
    suspend fun idsByUriPrefix(prefix: String): List<Long>

    /** Songs (available, any visibility) in a folder, optionally with its subfolders, in file-name order. */
    @Query(
        "SELECT uri FROM tracks WHERE isAvailable = 1 AND isExcluded = 0 AND folderKey IS NOT NULL " +
            "AND (folderKey = :key OR (:recursive = 1 AND substr(folderKey, 1, length(:key)) = :key)) " +
            "ORDER BY folderKey COLLATE NOCASE, displayName COLLATE NOCASE",
    )
    suspend fun urisInFolder(key: String, recursive: Int): List<String>

    @Query(
        "SELECT folderKey AS folderKey, COUNT(*) AS trackCount FROM tracks WHERE folderKey IS NOT NULL " +
            "AND isAvailable = 1 AND isExcluded = 0 GROUP BY folderKey",
    )
    fun observeFolderRows(): Flow<List<FolderRow>>

    @Query("DELETE FROM tracks WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("UPDATE tracks SET isAvailable = 0 WHERE id = :id")
    suspend fun markUnavailable(id: Long)

    // --- primary artist classification (app data, never touches the file) ---
    @Upsert
    suspend fun upsertOverride(override: PrimaryArtistOverrideEntity)

    @Query("DELETE FROM primary_artist_overrides WHERE trackUri = :uri")
    suspend fun deleteOverride(uri: String)

    @Query(
        "UPDATE tracks SET primaryArtist = :name, primaryArtistKey = :key, artistSort = :sort, scannedAt = :now " +
            "WHERE uri = :uri",
    )
    suspend fun applyPrimaryArtist(uri: String, name: String?, key: String?, sort: String?, now: Long)
}

@Dao
interface PlaylistDao {
    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrack(entry: PlaylistTrackEntity): Long

    /** For each playlist: how many of the given songs it already holds (at most 900 uris per call). */
    @Query("SELECT playlistId, COUNT(DISTINCT trackUri) AS n FROM playlist_tracks WHERE trackUri IN (:uris) GROUP BY playlistId")
    suspend fun countContained(uris: List<String>): List<PlaylistHolds>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun maxPosition(playlistId: Long): Int

    @Query("UPDATE playlists SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: Long, name: String, now: Long)

    @Query("UPDATE playlists SET coverFile = :file, updatedAt = :now WHERE id = :id")
    suspend fun setCover(id: Long, file: String?, now: Long)

    @Query("UPDATE playlists SET updatedAt = :now WHERE id = :id")
    suspend fun touch(id: Long, now: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackUri = :uri")
    suspend fun removeTrack(playlistId: Long, uri: String)

    @Query("UPDATE playlist_tracks SET position = :position WHERE playlistId = :playlistId AND trackUri = :uri")
    suspend fun setPosition(playlistId: Long, uri: String, position: Int)

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getPlaylist(id: Long): PlaylistEntity?

    @Query("SELECT * FROM playlists WHERE sourceFolderKey IS NOT NULL")
    suspend fun folderPlaylists(): List<PlaylistEntity>

    @Query(
        "UPDATE playlists SET sourceFolderKey = :key, sourceFolderLabel = :label, sourceIncludesSubfolders = :recursive " +
            "WHERE id = :id",
    )
    suspend fun linkFolder(id: Long, key: String?, label: String?, recursive: Boolean)

    @Query(
        "UPDATE playlists SET folderSyncedAt = :at, folderSyncAdded = :added, folderSyncRemoved = :removed, " +
            "folderSyncStatus = :status WHERE id = :id",
    )
    suspend fun setSyncResult(id: Long, at: Long, added: Int, removed: Int, status: Int)

    @Query("SELECT trackUri FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position")
    suspend fun orderedUris(playlistId: Long): List<String>

    /** The songs of a playlist in order, with the file name (for an .m3u export). Songs that are not in the library anymore are left out. */
    @Query(
        "SELECT t.id AS id, t.uri AS uri, t.title AS title, COALESCE(t.primaryArtist, t.artist) AS artist, t.album AS album, " +
            "t.durationMs AS durationMs, t.sizeBytes AS sizeBytes, t.displayName AS name, t.lastModified AS lastModified " +
            "FROM playlist_tracks pt JOIN tracks t ON t.uri = pt.trackUri WHERE pt.playlistId = :id AND t.isAvailable = 1 " +
            "ORDER BY pt.position",
    )
    suspend fun exportBriefs(id: Long): List<com.localplayer.music.data.library.DupTrack>

    @Query(
        "SELECT p.id AS id, p.name AS name, COUNT(t.id) AS trackCount, COALESCE(SUM(t.durationMs), 0) AS totalDurationMs, " +
            "p.sourceFolderKey AS sourceFolderKey, p.sourceFolderLabel AS sourceFolderLabel, " +
            "p.sourceIncludesSubfolders AS sourceIncludesSubfolders, p.folderSyncedAt AS folderSyncedAt, " +
            "p.folderSyncAdded AS folderSyncAdded, p.folderSyncRemoved AS folderSyncRemoved, " +
            "p.folderSyncStatus AS folderSyncStatus, p.coverFile AS coverFile " +
            "FROM playlists p LEFT JOIN playlist_tracks pt ON pt.playlistId = p.id " +
            "LEFT JOIN tracks t ON t.uri = pt.trackUri AND $VISIBLE_T " +
            "GROUP BY p.id ORDER BY p.name COLLATE NOCASE",
    )
    fun observePlaylists(): Flow<List<PlaylistRow>>

    @Query(
        "SELECT p.id AS id, p.name AS name, COUNT(t.id) AS trackCount, COALESCE(SUM(t.durationMs), 0) AS totalDurationMs, " +
            "p.sourceFolderKey AS sourceFolderKey, p.sourceFolderLabel AS sourceFolderLabel, " +
            "p.sourceIncludesSubfolders AS sourceIncludesSubfolders, p.folderSyncedAt AS folderSyncedAt, " +
            "p.folderSyncAdded AS folderSyncAdded, p.folderSyncRemoved AS folderSyncRemoved, " +
            "p.folderSyncStatus AS folderSyncStatus, p.coverFile AS coverFile " +
            "FROM playlists p LEFT JOIN playlist_tracks pt ON pt.playlistId = p.id " +
            "LEFT JOIN tracks t ON t.uri = pt.trackUri AND $VISIBLE_T " +
            "WHERE p.id = :id GROUP BY p.id",
    )
    fun observePlaylist(id: Long): Flow<PlaylistRow?>

    @Query(
        "SELECT $TRACK_COLS_T FROM playlist_tracks pt JOIN tracks t ON t.uri = pt.trackUri " +
            "WHERE pt.playlistId = :id AND $VISIBLE_T ORDER BY pt.position",
    )
    fun observeTracks(id: Long): Flow<List<TrackListItem>>

    /** Every visible song of the given playlists in ONE query (a song in several playlists appears once). */
    @Query(
        "SELECT DISTINCT $TRACK_COLS_T FROM playlist_tracks pt JOIN tracks t ON t.uri = pt.trackUri " +
            "WHERE pt.playlistId IN (:ids) AND $VISIBLE_T",
    )
    suspend fun tracksOfPlaylists(ids: List<Long>): List<TrackListItem>

    @Query(
        "SELECT t.id AS trackId, t.uri AS uri, t.lastModified AS lastModified FROM playlist_tracks pt " +
            "JOIN tracks t ON t.uri = pt.trackUri WHERE pt.playlistId = :id AND t.hasArtwork = 1 " +
            "AND $VISIBLE_T ORDER BY pt.position LIMIT 4",
    )
    fun observeArtwork(id: Long): Flow<List<ArtRow>>
}

@Dao
interface HistoryDao {
    @Insert
    suspend fun insert(entry: HistoryEntity): Long

    @Query("SELECT MAX(playedAt) FROM listening_history WHERE trackUri = :uri")
    suspend fun lastPlayedAt(uri: String): Long?

    @Query(
        "DELETE FROM listening_history WHERE id NOT IN " +
            "(SELECT id FROM listening_history ORDER BY playedAt DESC, id DESC LIMIT :keep)",
    )
    suspend fun prune(keep: Int)

    @Query("DELETE FROM listening_history")
    suspend fun clear()
}

@Dao
interface FavoriteDao {
    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE trackUri = :uri)")
    fun observeIsFavorite(uri: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE trackUri = :uri)")
    suspend fun isFavorite(uri: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: FavoriteEntity): Long

    @Query("DELETE FROM favorites WHERE trackUri = :uri")
    suspend fun delete(uri: String)

    @Query(
        "SELECT $TRACK_COLS_T FROM favorites f JOIN tracks t ON t.uri = f.trackUri " +
            "WHERE $VISIBLE_T ORDER BY f.addedAt DESC",
    )
    fun observeFavoriteTracks(): Flow<List<TrackListItem>>
}

@Dao
interface HiddenDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hide(entry: HiddenTrackEntity)

    @Query("DELETE FROM hidden_tracks WHERE trackUri = :uri")
    suspend fun unhide(uri: String)

    @Query("DELETE FROM hidden_tracks")
    suspend fun unhideAll()

    @Query("DELETE FROM hidden_tracks WHERE trackUri IN (:uris)")
    suspend fun delete(uris: List<String>)

    @Query("SELECT EXISTS(SELECT 1 FROM hidden_tracks WHERE trackUri = :uri)")
    suspend fun isHidden(uri: String): Boolean

    @Query(
        "SELECT $TRACK_COLS_T FROM hidden_tracks h JOIN tracks t ON t.uri = h.trackUri " +
            "WHERE t.isAvailable = 1 AND t.isExcluded = 0 ORDER BY h.hiddenAt DESC",
    )
    fun observeHiddenTracks(): Flow<List<TrackListItem>>

    @Query(
        "SELECT COUNT(*) FROM hidden_tracks h JOIN tracks t ON t.uri = h.trackUri " +
            "WHERE t.isAvailable = 1 AND t.isExcluded = 0",
    )
    fun observeHiddenCount(): Flow<Int>

    @Query(
        "SELECT trackUri AS uri, hiddenAt, displayName, sizeBytes FROM hidden_tracks " +
            "WHERE trackUri NOT IN (SELECT uri FROM tracks)",
    )
    suspend fun orphans(): List<HiddenOrphanRow>

    @Query(
        "SELECT uri, displayName, sizeBytes FROM tracks WHERE isAvailable = 1 " +
            "AND uri NOT IN (SELECT trackUri FROM hidden_tracks)",
    )
    suspend fun candidates(): List<HiddenCandidateRow>
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM library_folders ORDER BY addedAt")
    fun observeLibraryFolders(): Flow<List<LibraryFolderEntity>>

    @Query("SELECT * FROM library_folders ORDER BY addedAt")
    suspend fun libraryFolders(): List<LibraryFolderEntity>

    @Upsert
    suspend fun upsertLibraryFolder(folder: LibraryFolderEntity)

    @Query("DELETE FROM library_folders WHERE treeUri = :treeUri")
    suspend fun deleteLibraryFolder(treeUri: String)

    // --- re-linking a renamed / moved picked folder: the song keeps its row id and every reference moves to the new URI ---

    @Query("SELECT id, uri FROM tracks WHERE substr(uri, 1, length(:prefix)) = :prefix")
    suspend fun idsAndUrisByPrefix(prefix: String): List<IdUri>

    @Query("UPDATE OR IGNORE tracks SET uri = :newUri, folderKey = :folderKey WHERE id = :id")
    suspend fun moveTrackRow(id: Long, newUri: String, folderKey: String?)

    @Query("UPDATE OR IGNORE playlist_tracks SET trackUri = :newUri WHERE trackUri = :oldUri")
    suspend fun moveInPlaylists(oldUri: String, newUri: String)

    @Query("UPDATE OR IGNORE listening_history SET trackUri = :newUri WHERE trackUri = :oldUri")
    suspend fun moveInHistory(oldUri: String, newUri: String)

    @Query("UPDATE OR IGNORE favorites SET trackUri = :newUri WHERE trackUri = :oldUri")
    suspend fun moveInFavorites(oldUri: String, newUri: String)

    @Query("UPDATE OR IGNORE primary_artist_overrides SET trackUri = :newUri WHERE trackUri = :oldUri")
    suspend fun moveInOverrides(oldUri: String, newUri: String)

    @Query("UPDATE OR IGNORE hidden_tracks SET trackUri = :newUri WHERE trackUri = :oldUri")
    suspend fun moveInHidden(oldUri: String, newUri: String)

    @Query("UPDATE OR IGNORE listening_days SET trackUri = :newUri WHERE trackUri = :oldUri")
    suspend fun moveInListening(oldUri: String, newUri: String)

    @Query("SELECT * FROM excluded_folders")
    fun observeExcluded(): Flow<List<ExcludedFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun exclude(folder: ExcludedFolderEntity)

    @Query("DELETE FROM excluded_folders WHERE prefix = :prefix")
    suspend fun include(prefix: String)
}

/** One Top-N row: the song (with everything lists need) and its numbers for the period. */
data class TopTrackRow(
    @androidx.room.Embedded val track: TrackListItem,
    val plays: Int,
    val listenedMs: Long,
)

data class IdUri(val id: Long, val uri: String)

data class UriCount(val trackUri: String, val plays: Int)

data class UriStats(val trackUri: String, val totalPlays: Int, val lastAt: Long?)

@Dao
interface ListeningDao {
    @Query(
        "UPDATE listening_days SET listenedMs = listenedMs + :ms, plays = plays + :plays, lastListenedAt = :now " +
            "WHERE day = :day AND trackUri = :uri",
    )
    suspend fun addTo(day: Int, uri: String, ms: Long, plays: Int, now: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(row: ListeningDayEntity): Long

    @Query("SELECT COALESCE(SUM(listenedMs), 0) FROM listening_days WHERE day BETWEEN :from AND :to")
    fun observeListenedMs(from: Int, to: Int): Flow<Long>

    @Query("SELECT COALESCE(SUM(plays), 0) FROM listening_days WHERE day BETWEEN :from AND :to")
    fun observePlays(from: Int, to: Int): Flow<Int>

    /** The 20 most played visible songs of the period; ties are broken by listening time, then by title. */
    @Query(
        "SELECT $TRACK_COLS_T, s.plays AS plays, s.ms AS listenedMs FROM " +
            "(SELECT trackUri, SUM(plays) AS plays, SUM(listenedMs) AS ms FROM listening_days " +
            "WHERE day BETWEEN :from AND :to GROUP BY trackUri HAVING SUM(plays) > 0) s " +
            "JOIN tracks t ON t.uri = s.trackUri WHERE $VISIBLE_T " +
            "ORDER BY s.plays DESC, s.ms DESC, t.titleSort LIMIT 20",
    )
    fun observeTop20(from: Int, to: Int): Flow<List<TopTrackRow>>

    @Query("SELECT COALESCE(SUM(plays), 0) FROM listening_days")
    suspend fun totalPlays(): Int

    @Query("SELECT trackUri, SUM(plays) AS plays FROM listening_days WHERE day >= :fromDay GROUP BY trackUri")
    suspend fun playsSince(fromDay: Int): List<UriCount>

    @Query("SELECT trackUri, SUM(plays) AS totalPlays, MAX(lastListenedAt) AS lastAt FROM listening_days GROUP BY trackUri")
    suspend fun totals(): List<UriStats>

    /** Play history from before the statistics existed (version 6 and older), used for "last heard". */
    @Query("SELECT trackUri, 0 AS totalPlays, MAX(playedAt) AS lastAt FROM listening_history GROUP BY trackUri")
    suspend fun legacyLastPlayed(): List<UriStats>
}


/** What song matching needs from a library row (see TrackMatcher). */
data class TrackMatchRow(
    val uri: String,
    val displayName: String?,
    val title: String?,
    val artist: String?,
    val durationMs: Long,
    val sizeBytes: Long,
)

/** Reads and bulk-writes the app data that the library backup covers. Used only by backup export/import. */
@Dao
interface BackupDao {
    @Query("SELECT uri, displayName, title, artist, durationMs, sizeBytes FROM tracks")
    suspend fun matchRows(): List<TrackMatchRow>

    @Query("SELECT * FROM playlists ORDER BY id")
    suspend fun playlists(): List<PlaylistEntity>

    @Query("SELECT * FROM playlist_tracks ORDER BY playlistId, position")
    suspend fun playlistTracks(): List<PlaylistTrackEntity>

    @Query("SELECT * FROM favorites")
    suspend fun favorites(): List<FavoriteEntity>

    @Query("SELECT * FROM listening_history ORDER BY playedAt")
    suspend fun history(): List<HistoryEntity>

    @Query("SELECT * FROM listening_days")
    suspend fun days(): List<ListeningDayEntity>

    @Query("SELECT * FROM primary_artist_overrides")
    suspend fun overrides(): List<PrimaryArtistOverrideEntity>

    @Query("SELECT * FROM hidden_tracks")
    suspend fun hidden(): List<HiddenTrackEntity>

    @Query("SELECT * FROM excluded_folders")
    suspend fun excluded(): List<ExcludedFolderEntity>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistTracks(rows: List<PlaylistTrackEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFavorites(rows: List<FavoriteEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHistory(rows: List<HistoryEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDays(rows: List<ListeningDayEntity>)

    @Query("UPDATE playlists SET coverFile = :file WHERE id = :id")
    suspend fun setCover(id: Long, file: String?)

    @Query("DELETE FROM playlists")
    suspend fun deleteAllPlaylists()

    @Query("DELETE FROM favorites")
    suspend fun deleteAllFavorites()

    @Query("DELETE FROM listening_history")
    suspend fun deleteAllHistory()

    @Query("DELETE FROM listening_days")
    suspend fun deleteAllDays()

    @Query("DELETE FROM excluded_folders")
    suspend fun deleteAllExcluded()
}
