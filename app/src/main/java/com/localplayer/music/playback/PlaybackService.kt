/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.media3.session.CommandButton
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.Job
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import com.localplayer.music.LocalPlayerApp
import com.localplayer.music.MainActivity
import com.localplayer.music.R
import com.localplayer.music.AppContainer
import com.localplayer.music.playback.session.SavedState
import com.localplayer.music.playback.session.SessionRestorePlan
import com.localplayer.music.playback.session.SessionStoreCore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Owns the ExoPlayer and the MediaLibrarySession. Media3 automatically runs this service in the
 * foreground (with the media notification) only while playback is active, and exposes
 * lock-screen, Bluetooth and headset controls through the session.
 */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class PlaybackService : MediaLibraryService() {

    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(com.localplayer.music.data.AppLanguage.wrap(base))
    }

    private var mediaSession: MediaLibrarySession? = null
    private var historyRecorder: HistoryRecorder? = null
    private var listeningRecorder: ListeningRecorder? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var consecutiveErrorSkips = 0
    private var sessionKeeper: PlaybackSessionKeeper? = null
    private var sessionStore: SessionStoreCore? = null
    private var sessionExecutor: ExecutorService? = null
    private var trackFader: TrackFader? = null
    private var favoriteJob: Job? = null
    private var appContainer: AppContainer? = null
    private var artworkLoader: ArtworkBitmapLoader? = null

    override fun onCreate() {
        super.onCreate()
        val container = (application as LocalPlayerApp).container
        appContainer = container
        // The media-button receiver must be enabled for Media3 to advertise playback resumption: that is what keeps the
        // dimmed "resume" card in the quick settings / lock screen after the app was closed (like Spotify). It is set
        // before the session is built, because Media3 looks the receiver up when the session is created.
        PlaybackResumption.ensureEnabled(this)

        // Internet radio: stations often redirect between http and https, and a stalled connection should give up
        // (the error policy then pauses, Play retries) instead of waiting for ever. Local files are read exactly as before.
        val dataSources = DefaultDataSource.Factory(
            this,
            DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(20_000),
        )
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSources))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        // The queue order IS the playback order (Shuffle reorders the real queue, see QueueOps / ShuffleQueue), so
        // Media3's own hidden shuffle order is switched off: with it, Play next / Add / reorder / Clear upcoming
        // would act on a different order than the one that plays.
        player.setShuffleOrder(ShuffleOrder.UnshuffledShuffleOrder(0))

        // MP4 files may contain video; this is a music player, so the video track is never decoded.
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                handlePlayerError(player, error.errorCode) { trackId -> container.database.trackDao().markUnavailable(trackId) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                // A track that reaches READY proves playback works again: the skip budget starts over.
                if (playbackState == Player.STATE_READY) consecutiveErrorSkips = 0
            }
        })

        // Saved playback session: all disk work happens on this single background thread. The user can switch the
        // restore off (Settings > Audio > Playback): then nothing is saved and an old saved queue is deleted.
        if (container.settings.restoreQueue.value) {
            val executor = Executors.newSingleThreadExecutor { r -> Thread(r, "playback-session").apply { isDaemon = true } }
            val store = SessionStoreCore(File(filesDir, "playback-session"), executor, { Log.w(TAG, it) })
            sessionExecutor = executor
            sessionStore = store
            sessionKeeper = PlaybackSessionKeeper(player, store, log = { Log.w(TAG, it) }).also { it.start() }
            scope.launch { restoreSession(player, container, store) }
        } else {
            scope.launch(Dispatchers.IO) { runCatching { File(filesDir, "playback-session").deleteRecursively() } }
        }

        // Opt-in fade between songs: nothing is created or scheduled until the switch is on.
        val fader = TrackFader(player) { container.settings.fadeSeconds.value * 1000L }
        trackFader = fader
        scope.launch { container.settings.fadeBetweenSongs.collect { on -> if (on) fader.start() else fader.stop() } }

        historyRecorder = HistoryRecorder(player, container.database.historyDao(), scope)
        listeningRecorder = ListeningRecorder(player, container.stats)
        SleepTimer.attach(player) { stopSelf() }
        com.localplayer.music.widget.WidgetController.setPlayer(this, player)
        AudioEffectsHub.setPlayer(container, player)    // does nothing unless ReplayGain / equalizer are switched on

        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        // Standard Media3 MediaStyle notification, owned by this service (not by the Activity),
        // with a monochrome small icon, ongoing while music is playing.
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this).build()
        notificationProvider.setSmallIcon(R.drawable.ic_notification)
        setMediaNotificationProvider(OngoingMediaNotificationProvider(notificationProvider))

        // A MediaLibraryService (not a plain MediaSessionService): Android's System UI finds the "recent" item of a media
        // app through the legacy browser interface, and only a library session answers it. Media3 handles that request
        // itself (see onPlaybackResumption below); the app has no browsable library, so nothing else is overridden.
        val bitmapLoader = ArtworkBitmapLoader(container.artwork, scope)
        artworkLoader = bitmapLoader
        mediaSession = MediaLibrarySession.Builder(this, player, ControllerGate())
            .setSessionActivity(sessionActivity)
            .setBitmapLoader(bitmapLoader)
            .build()

        // The heart button of the notification / lock screen: follows the favourite state of the current song.
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                observeFavorite(player, container)
                applyWakeMode(player, mediaItem)
            }
        })
        observeFavorite(player, container)
        applyWakeMode(player, player.currentMediaItem)
    }

    /**
     * A stream needs the network (Wi-Fi radio and CPU awake) while the screen is off; a local file needs nothing extra,
     * exactly as before. Switched per item, so a library song never holds the Wi-Fi lock.
     */
    private fun applyWakeMode(player: ExoPlayer, item: androidx.media3.common.MediaItem?) {
        player.setWakeMode(if (item != null && MediaItemFactory.isStream(item)) C.WAKE_MODE_NETWORK else C.WAKE_MODE_NONE)
    }

    /** Watches whether the current song is a favourite (one small Room query) and shows the matching heart button. */
    private fun observeFavorite(player: Player, container: AppContainer) {
        favoriteJob?.cancel()
        val uri = player.currentMediaItem?.let { MediaItemFactory.libraryUri(it) }
        if (uri == null) {
            mediaSession?.setMediaButtonPreferences(ImmutableList.of())
            return
        }
        favoriteJob = scope.launch {
            container.library.isFavorite(uri).collect { favorite -> showHeart(favorite) }
        }
    }

    private fun showHeart(favorite: Boolean) {
        val button = CommandButton.Builder(if (favorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED)
            .setDisplayName(getString(if (favorite) R.string.remove_favorite else R.string.add_favorite))
            .setSessionCommand(TOGGLE_FAVORITE)
            .build()
        mediaSession?.setMediaButtonPreferences(ImmutableList.of(button))
    }

    /**
     * Puts the saved queue back after the service was recreated (app swiped away, process killed). The player
     * only gets it when it is still EMPTY and the session was not closed meanwhile, so a song the user picked in
     * the meantime is never replaced. It is prepared but NEVER started: the song waits, ready for Play.
     */
    private suspend fun restoreSession(player: ExoPlayer, container: AppContainer, store: SessionStoreCore) {
        val saved = withContext(Dispatchers.IO) { store.load() } ?: return
        val resolved = withContext(Dispatchers.IO) { resolveSaved(container, saved) }
        if (resolved == null) {
            // None of the saved songs exists anymore.
            if (player.mediaItemCount == 0 && sessionKeeper?.isFrozen != true) store.invalidate()
            return
        }
        val (plan, items, state) = resolved
        // Never over an active queue, a song the user picked meanwhile (even if the queue is empty again), a
        // closing app, or a service that was already torn down.
        if (player.mediaItemCount != 0 || sessionKeeper?.queueTouched != false || sessionKeeper?.isFrozen == true || sessionStore !== store) return
        player.setMediaItems(items, plan.startIndex, plan.positionMs)
        player.shuffleModeEnabled = state?.shuffle ?: false
        player.repeatMode = state?.repeatMode ?: Player.REPEAT_MODE_OFF
        player.playWhenReady = false
        player.prepare()
    }

    /** The saved queue as ready media items (suspends on the database: call from Dispatchers.IO). Null when none of its songs exists anymore. */
    private suspend fun resolveSaved(container: AppContainer, saved: com.localplayer.music.playback.session.SavedSession): Triple<SessionRestorePlan.Plan, List<androidx.media3.common.MediaItem>, SavedState?>? {
        val uris = saved.queue.entries.map { it.trackUri }.distinct()
        val tracks = uris.chunked(400).flatMap { container.database.trackDao().itemsByUris(it) }.associateBy { it.uri }
        val plan = SessionRestorePlan.plan(saved, tracks.keys) ?: return null
        val ctx = container.localizedContext()
        val unknownArtist = ctx.getString(R.string.unknown_artist)
        val unknownAlbum = ctx.getString(R.string.unknown_album)
        val items = plan.entries.map { e ->
            MediaItemFactory.restored(tracks.getValue(e.trackUri), unknownArtist, unknownAlbum, e.occurrenceId, e.playNext, e.rank)
        }
        return Triple(plan, items, saved.state)
    }

    /** The item with its cover as JPEG bytes (and without the private artwork uri), for the resume card of System UI. */
    private suspend fun withCoverBytes(item: androidx.media3.common.MediaItem): androidx.media3.common.MediaItem {
        val bytes = artworkLoader?.let { loader -> item.mediaMetadata.artworkUri?.let { loader.loadJpegBytes(it) } } ?: return item
        val metadata = item.mediaMetadata.buildUpon()
            .setArtworkUri(null)
            .setArtworkData(bytes, androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            .build()
        return item.buildUpon().setMediaMetadata(metadata).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaSession

    /**
     * The service is exported (the system, Bluetooth, the lock screen and Android Auto must reach it), and Media3's
     * default accepts every app that asks. This keeps full control for this app, trusted callers (the system, apps with
     * the media-control permission) and a few known media hosts; any other app may connect but only READ what is playing.
     * A limited connection is logged, so a legitimate remote that stopped working can be recognised by its package name.
     */
    private inner class ControllerGate : MediaLibrarySession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            if (controller.packageName == packageName || controller.isTrusted || controller.packageName in KNOWN_HOSTS) {
                // Library commands too: System UI asks the "recent" root through them to keep the resume card.
                return MediaSession.ConnectionResult.accept(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon().add(TOGGLE_FAVORITE).build(),
                    MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS,
                )
            }
            Log.w(TAG, "controller ${controller.packageName} limited to read-only")
            return MediaSession.ConnectionResult.accept(
                MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS,
                READ_ONLY_COMMANDS,
            )
        }

        /**
         * Playback resumption: the service was stopped (app swiped away, "Stop" in the active-apps list, process killed)
         * and the resume card in the quick settings / lock screen, a media button (Bluetooth, headset) or the widget asks
         * for playback. The saved queue and position come back and Media3 starts them. Works whenever the saved session
         * is on (Settings > Audio > Playback); with it off there is nothing to resume and the request fails.
         *
         * With [isForPlayback] false System UI only wants to DRAW the card (for example after a reboot): then one item is
         * returned, with its cover embedded as bytes because System UI cannot read the private artwork scheme.
         */
        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            isForPlayback: Boolean,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val container = appContainer
            val store = sessionStore
            if (container == null || store == null) {
                return Futures.immediateFailedFuture(UnsupportedOperationException("saved session is off"))
            }
            val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            scope.launch {
                try {
                    val saved = withContext(Dispatchers.IO) { store.load() }
                    val resolved = saved?.let { withContext(Dispatchers.IO) { resolveSaved(container, it) } }
                    if (resolved == null) {
                        future.setException(IllegalStateException("nothing saved to resume"))
                    } else {
                        val (plan, items, state) = resolved
                        if (isForPlayback) {
                            mediaSession.player.shuffleModeEnabled = state?.shuffle ?: false
                            mediaSession.player.repeatMode = state?.repeatMode ?: Player.REPEAT_MODE_OFF
                            future.set(MediaSession.MediaItemsWithStartPosition(items, plan.startIndex, plan.positionMs))
                        } else {
                            val index = plan.startIndex.coerceIn(0, items.lastIndex)
                            val card = withCoverBytes(items[index])
                            future.set(MediaSession.MediaItemsWithStartPosition(listOf(card), 0, plan.positionMs))
                        }
                    }
                } catch (e: Throwable) {
                    future.setException(e)
                }
            }
            return future
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == TOGGLE_FAVORITE.customAction) {
                val uri = session.player.currentMediaItem?.let { MediaItemFactory.libraryUri(it) }
                val library = appContainer?.library
                if (uri != null && library != null) {
                    // The button follows the database, so it changes by itself when this finishes.
                    scope.launch(Dispatchers.IO) { library.toggleFavorite(uri) }
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    /**
     * A queue entry failed to play. [PlaybackErrorPolicy] decides from the error code:
     *  - the file is demonstrably at fault: skip it and mark the track unavailable;
     *  - cannot be played now but the file is not proven gone: skip it, do NOT mark the track;
     *  - not the track's fault (audio output, timeouts, unknown): keep the queue and pause (Play retries);
     *  - too many skips in a row without one successful start: stop skipping and pause.
     * Only `removeMediaItem` is used on the failing entry, so the other entries keep their occurrence ids and
     * the saved session follows the queue change; the entry that takes its place continues (Repeat ALL wraps from
     * the last entry; Repeat OFF / ONE pause after the last one).
     */
    private fun handlePlayerError(player: ExoPlayer, errorCode: Int, markUnavailable: suspend (Long) -> Unit) {
        val item = player.currentMediaItem ?: return
        val index = player.currentMediaItemIndex
        when (val decision = PlaybackErrorPolicy.decide(errorCode, consecutiveErrorSkips)) {
            PlaybackErrorPolicy.Decision.PauseKeep -> {
                Log.w(TAG, "playback error $errorCode: queue kept, paused")
                player.pause()
            }
            is PlaybackErrorPolicy.Decision.Skip -> {
                consecutiveErrorSkips++
                if (decision.markUnavailable) {
                    item.mediaId.toLongOrNull()?.let { trackId -> scope.launch { markUnavailable(trackId) } }
                }
                val wasLast = index == player.mediaItemCount - 1
                player.removeMediaItem(index)
                if (PlaybackErrorPolicy.pauseAfterRemoval(wasLast, player.mediaItemCount, player.repeatMode)) {
                    player.pause()
                } else {
                    player.prepare()
                    player.play()
                }
            }
        }
    }

    /**
     * The user swiped the app away from Recent Apps. By default, that means "close the app": stop playback and the
     * service; resources are released in [onDestroy] and the foreground notification goes away with the service.
     * With "keep the player after closing" (Settings > Playback) the service stays instead (see below).
     * (Home, screen off, lock screen and switching apps do NOT call this.)
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val keepPlayer = appContainer?.settings?.keepPlayerAfterClose?.value == true
        val live = mediaSession?.player
        if (keepPlayer && live != null && live.mediaItemCount > 0) {
            // The service and its notification stay (Media3 itself ends the foreground state after ten idle minutes).
            // A song that plays simply keeps playing. A paused one is STOPPED, not cleared: the queue and the position
            // stay, the notification turns into the dimmed player card, and Play prepares the song again. The saved
            // session is NOT frozen here: it keeps following the queue and the position like before.
            val playing = live.playWhenReady &&
                live.playbackState != Player.STATE_IDLE && live.playbackState != Player.STATE_ENDED
            if (!playing) live.stop()
            return
        }
        // Save the live queue and position FIRST: nothing below (super, stop, clear) may touch the saved session.
        sessionKeeper?.freezeAndSave(SAVE_ON_EXIT_TIMEOUT_MS)
        super.onTaskRemoved(rootIntent)
        mediaSession?.player?.let {
            it.stop()
            it.clearMediaItems()
        }
        stopSelf()
    }

    override fun onDestroy() {
        favoriteJob?.cancel()
        favoriteJob = null
        // Final save for a stop by the system (a no-op after onTaskRemoved or after an intentional clear).
        sessionKeeper?.freezeAndSave(SAVE_ON_EXIT_TIMEOUT_MS)
        sessionKeeper?.release()
        sessionKeeper = null
        sessionExecutor?.shutdown()
        sessionExecutor = null
        sessionStore = null
        trackFader?.stop()
        trackFader = null
        SleepTimer.detach()
        com.localplayer.music.widget.WidgetController.setPlayer(this, null)
        AudioEffectsHub.setPlayer(null, null)
        historyRecorder?.release()
        historyRecorder = null
        listeningRecorder?.release()
        listeningRecorder = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        artworkLoader = null
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "PlaybackService"

        /** The heart button of the media notification. */
        val TOGGLE_FAVORITE = SessionCommand("com.localplayer.music.TOGGLE_FAVORITE", Bundle.EMPTY)
        /** Upper bound for waiting on the background writer when the app is closed (no disk I/O on this thread). */
        const val SAVE_ON_EXIT_TIMEOUT_MS = 1_500L

        /** Hosts that are not "trusted" by Android's own test but are legitimate controllers of a media app. */
        val KNOWN_HOSTS = setOf(
            "com.google.android.projection.gearhead", // Android Auto
            "com.google.android.googlequicksearchbox", // Google Assistant
            "com.google.android.wearable.app", // Wear OS companion
        )

        /** What any other app may do: read the current song and state, nothing that changes playback. */
        val READ_ONLY_COMMANDS: Player.Commands = Player.Commands.Builder()
            .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
            .add(Player.COMMAND_GET_METADATA)
            .add(Player.COMMAND_GET_TIMELINE)
            .add(Player.COMMAND_GET_AUDIO_ATTRIBUTES)
            .build()
    }
}
