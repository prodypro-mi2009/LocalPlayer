/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data

import androidx.core.content.edit
import com.localplayer.music.data.artwork.ArtworkBlur
import android.content.Context
import android.os.Build
import com.localplayer.music.data.effects.EqModel
import com.localplayer.music.data.effects.EqPreset
import com.localplayer.music.data.effects.ReplayGainMode
import com.localplayer.music.data.mix.MixRefresh
import com.localplayer.music.data.mix.MixSettings
import com.localplayer.music.data.personalization.ActionRowSide
import com.localplayer.music.data.personalization.NpCoverShape
import com.localplayer.music.data.personalization.SimplePillLayout
import com.localplayer.music.data.personalization.ActionRowStyle
import com.localplayer.music.data.personalization.BackButtonSide
import com.localplayer.music.data.personalization.ControlColors
import com.localplayer.music.data.personalization.FontChoices
import com.localplayer.music.data.personalization.LyricsAlignment
import com.localplayer.music.data.personalization.PureMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Small persistent app settings (SharedPreferences; local only). Every setting is exposed as a StateFlow. */
class AppSettings(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _useMediaStoreScanner = MutableStateFlow(
        prefs.getBoolean(KEY_MEDIASTORE, false) && mediaStoreScannerSupported(),
    )
    /** ON = MediaStore-only fast scanner. Always false below Android 11. */
    val useMediaStoreScanner: StateFlow<Boolean> = _useMediaStoreScanner.asStateFlow()

    fun setUseMediaStoreScanner(enabled: Boolean) {
        val value = enabled && mediaStoreScannerSupported()
        prefs.edit { putBoolean(KEY_MEDIASTORE, value) }
        _useMediaStoreScanner.value = value
    }

    private val _themeMode = MutableStateFlow(
        runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!) }
            .getOrDefault(ThemeMode.SYSTEM),
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME, mode.name) }
        _themeMode.value = mode
    }

    private val _dynamicColor = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC, true))
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DYNAMIC, enabled) }
        _dynamicColor.value = enabled
    }

    // Nobody has chosen a background style yet (new install, or never touched): the blurred cover is the default.
    private val styleNeverChosen = !prefs.contains(KEY_ARTWORK_COLORS) && !prefs.contains(KEY_ARTWORK_BLUR)

    private val _artworkColors = MutableStateFlow(prefs.getBoolean(KEY_ARTWORK_COLORS, false))
    /** Derive player colors from the current album artwork (off by default; the blurred cover is the default). */
    val artworkColors: StateFlow<Boolean> = _artworkColors.asStateFlow()

    /** Colours of the cover and the blurred cover exclude each other: switching one on switches the other off. */
    fun setArtworkColors(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ARTWORK_COLORS, enabled) }
        _artworkColors.value = enabled
        if (enabled) setArtworkBlur(false)
    }

    private val _artworkBlur = MutableStateFlow(prefs.getBoolean(KEY_ARTWORK_BLUR, styleNeverChosen) && !_artworkColors.value)
    /** The blurred cover as the background of Now Playing (on by default; when on, no colour is extracted at all). */
    val artworkBlur: StateFlow<Boolean> = _artworkBlur.asStateFlow()

    fun setArtworkBlur(enabled: Boolean) {
        if (_artworkBlur.value != enabled) {
            prefs.edit { putBoolean(KEY_ARTWORK_BLUR, enabled) }
            _artworkBlur.value = enabled
        }
        if (enabled && _artworkColors.value) {
            prefs.edit { putBoolean(KEY_ARTWORK_COLORS, false) }
            _artworkColors.value = false
        }
    }

    private val _blurStrength = MutableStateFlow(clampBlurStrength(prefs.getInt(KEY_BLUR_STRENGTH, ArtworkBlur.DEFAULT_LEVEL)))
    /** How much the blurred cover is blurred: [ArtworkBlur.MIN_LEVEL] (cover easy to recognise) .. [ArtworkBlur.MAX_LEVEL]. */
    val blurStrength: StateFlow<Int> = _blurStrength.asStateFlow()

    fun setBlurStrength(level: Int) {
        val v = clampBlurStrength(level)
        if (_blurStrength.value == v) return
        prefs.edit { putInt(KEY_BLUR_STRENGTH, v) }
        _blurStrength.value = v
    }

    private fun clampBlurStrength(level: Int) = level.coerceIn(ArtworkBlur.MIN_LEVEL, ArtworkBlur.MAX_LEVEL)

    private val _blurEverywhere = MutableStateFlow(prefs.getBoolean(KEY_BLUR_EVERYWHERE, true))
    /** With the blurred cover on: also use it behind the rest of the app (off = only Now Playing). */
    val blurEverywhere: StateFlow<Boolean> = _blurEverywhere.asStateFlow()

    fun setBlurEverywhere(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_BLUR_EVERYWHERE, enabled) }
        _blurEverywhere.value = enabled
    }

    private val _appCoverTheme = MutableStateFlow(prefs.getBoolean(KEY_APP_COVER_THEME, false))
    /** The whole app (queue, home, buttons) takes the colour of the cover instead of the theme / Material You colours. Off by default. */
    val appCoverTheme: StateFlow<Boolean> = _appCoverTheme.asStateFlow()

    fun setAppCoverTheme(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_APP_COVER_THEME, enabled) }
        _appCoverTheme.value = enabled
    }

    /** The cover colour of the last song (ARGB; 0 = none yet). Only so the next start does not flash the plain theme first; not part of the backup. */
    val lastCoverAccent: Int get() = prefs.getInt(KEY_LAST_COVER_ACCENT, 0)

    fun setLastCoverAccent(argb: Int) {
        if (prefs.getInt(KEY_LAST_COVER_ACCENT, 0) != argb) prefs.edit { putInt(KEY_LAST_COVER_ACCENT, argb) }
    }

    private val _playlistCustomOrder = MutableStateFlow(prefs.getBoolean(KEY_PLAYLIST_CUSTOM_ORDER, false))
    /** The playlists in "Add to playlist" are shown in the user's own order (off = the default order). */
    val playlistCustomOrder: StateFlow<Boolean> = _playlistCustomOrder.asStateFlow()

    fun setPlaylistCustomOrder(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_PLAYLIST_CUSTOM_ORDER, enabled) }
        _playlistCustomOrder.value = enabled
    }

    private val _playlistOrder = MutableStateFlow(
        prefs.getString(KEY_PLAYLIST_ORDER, "").orEmpty().split(',').mapNotNull { it.toLongOrNull() },
    )
    /** Playlist ids in the user's own order (playlists not in the list follow after them). Not stored in the database. */
    val playlistOrder: StateFlow<List<Long>> = _playlistOrder.asStateFlow()

    fun setPlaylistOrder(ids: List<Long>) {
        prefs.edit { putString(KEY_PLAYLIST_ORDER, ids.joinToString(",")) }
        _playlistOrder.value = ids
    }

    private val _backgroundVersion = MutableStateFlow(prefs.getLong(KEY_BACKGROUND, 0L))
    /** 0 = no custom background; otherwise changes every time the picture changes (cache key). */
    val backgroundVersion: StateFlow<Long> = _backgroundVersion.asStateFlow()

    fun setBackgroundVersion(version: Long) {
        prefs.edit { putLong(KEY_BACKGROUND, version) }
        _backgroundVersion.value = version
    }

    private val _backgroundDim = MutableStateFlow(clampDim(prefs.getFloat(KEY_BACKGROUND_DIM, DEFAULT_DIM)))
    /** How strongly the custom background is darkened/veiled (0 = picture as is, 1 = fully covered). */
    val backgroundDim: StateFlow<Float> = _backgroundDim.asStateFlow()

    fun setBackgroundDim(value: Float) {
        val v = clampDim(value)
        prefs.edit { putFloat(KEY_BACKGROUND_DIM, v) }
        _backgroundDim.value = v
    }

    private val _npHideCast = MutableStateFlow(prefs.getBoolean(KEY_NP_HIDE_CAST, false))
    /** Now Playing: hide the audio-output (cast) button in the top bar. */
    val npHideCast: StateFlow<Boolean> = _npHideCast.asStateFlow()
    fun setNpHideCast(value: Boolean) { prefs.edit { putBoolean(KEY_NP_HIDE_CAST, value) }; _npHideCast.value = value }

    private val _npHideCollapse = MutableStateFlow(prefs.getBoolean(KEY_NP_HIDE_COLLAPSE, false))
    /** Now Playing: hide the collapse arrow (pulling the player down still closes it). */
    val npHideCollapse: StateFlow<Boolean> = _npHideCollapse.asStateFlow()
    fun setNpHideCollapse(value: Boolean) { prefs.edit { putBoolean(KEY_NP_HIDE_COLLAPSE, value) }; _npHideCollapse.value = value }

    private val _npSubtleHeart = MutableStateFlow(prefs.getBoolean(KEY_NP_SUBTLE_HEART, false))
    /** A smaller, softer heart instead of the large bright red one. */
    val npSubtleHeart: StateFlow<Boolean> = _npSubtleHeart.asStateFlow()
    fun setNpSubtleHeart(value: Boolean) { prefs.edit { putBoolean(KEY_NP_SUBTLE_HEART, value) }; _npSubtleHeart.value = value }

    private val _simpleButtons = MutableStateFlow(prefs.getBoolean(KEY_SIMPLE_BUTTONS, false))
    /** Plain buttons: no background behind the Now Playing buttons and the button colour settings are switched off. */
    val simpleButtons: StateFlow<Boolean> = _simpleButtons.asStateFlow()

    fun setSimpleButtons(value: Boolean) {
        prefs.edit { putBoolean(KEY_SIMPLE_BUTTONS, value) }
        _simpleButtons.value = value
    }

    private val _progressColor = MutableStateFlow(
        com.localplayer.music.data.personalization.ColorMath.parseHex(prefs.getString(KEY_PROGRESS_COLOR, "").orEmpty())?.let { it or (0xFF shl 24) },
    )
    /** Colour of the progress bar (Now Playing and the bar at the bottom). Null = the normal colour. */
    val progressColor: StateFlow<Int?> = _progressColor.asStateFlow()
    fun setProgressColor(argb: Int?) {
        prefs.edit { if (argb == null) remove(KEY_PROGRESS_COLOR) else putString(KEY_PROGRESS_COLOR, com.localplayer.music.data.personalization.ColorMath.toHex(argb)) }
        _progressColor.value = argb?.let { it or (0xFF shl 24) }
    }

    private val _progressArtMix = MutableStateFlow(prefs.getBoolean(KEY_PROGRESS_ART_MIX, false))
    /** The progress bar colour is mixed with the colour of the song's cover. Off by default. */
    val progressArtMix: StateFlow<Boolean> = _progressArtMix.asStateFlow()
    fun setProgressArtMix(value: Boolean) { prefs.edit { putBoolean(KEY_PROGRESS_ART_MIX, value) }; _progressArtMix.value = value }

    private val _simplePlayColor = MutableStateFlow(
        com.localplayer.music.data.personalization.ColorMath.parseHex(prefs.getString(KEY_SIMPLE_PLAY_COLOR, "").orEmpty())?.let { it or (0xFF shl 24) },
    )
    /** With the simple buttons: colour of the round Play / Pause button (the symbol stays white). Null = the theme colour. */
    val simplePlayColor: StateFlow<Int?> = _simplePlayColor.asStateFlow()
    fun setSimplePlayColor(argb: Int?) {
        prefs.edit { if (argb == null) remove(KEY_SIMPLE_PLAY_COLOR) else putString(KEY_SIMPLE_PLAY_COLOR, com.localplayer.music.data.personalization.ColorMath.toHex(argb)) }
        _simplePlayColor.value = argb?.let { it or (0xFF shl 24) }
    }

    private val _miniCoverButtons = MutableStateFlow(prefs.getBoolean(KEY_MINI_COVER_BUTTONS, false))
    /** The mini player's Previous / Play / Next take the shades of the cover (like Next / Previous in Now Playing). Off by default. */
    val miniCoverButtons: StateFlow<Boolean> = _miniCoverButtons.asStateFlow()
    fun setMiniCoverButtons(value: Boolean) { prefs.edit { putBoolean(KEY_MINI_COVER_BUTTONS, value) }; _miniCoverButtons.value = value }

    private val _simplePlayArtMix = MutableStateFlow(prefs.getBoolean(KEY_SIMPLE_PLAY_ART_MIX, false))
    /** The Play / Pause colour is mixed with the colour of the song's cover. Off by default. */
    val simplePlayArtMix: StateFlow<Boolean> = _simplePlayArtMix.asStateFlow()
    fun setSimplePlayArtMix(value: Boolean) { prefs.edit { putBoolean(KEY_SIMPLE_PLAY_ART_MIX, value) }; _simplePlayArtMix.value = value }

    private val _simplePillLayout = MutableStateFlow(SimplePillLayout.fromKey(prefs.getString(KEY_SIMPLE_PILL_LAYOUT, null)))
    /** Where the Shuffle / Repeat / Sleep / Lyrics buttons sit with the simple buttons. */
    val simplePillLayout: StateFlow<SimplePillLayout> = _simplePillLayout.asStateFlow()
    fun setSimplePillLayout(value: SimplePillLayout) { prefs.edit { putString(KEY_SIMPLE_PILL_LAYOUT, value.key) }; _simplePillLayout.value = value }

    /** Id of the thank-you message the user has already seen ("" = none). Internal, not part of a backup. */
    var thanksSeenId: String
        get() = prefs.getString(KEY_THANKS_SEEN, "").orEmpty()
        set(value) = prefs.edit { putString(KEY_THANKS_SEEN, value) }

    private val _npCoverShape = MutableStateFlow(NpCoverShape.fromKey(prefs.getString(KEY_NP_COVER_SHAPE, null)))
    /** Shape of the Now Playing cover (same size for every shape). */
    val npCoverShape: StateFlow<NpCoverShape> = _npCoverShape.asStateFlow()
    fun setNpCoverShape(value: NpCoverShape) { prefs.edit { putString(KEY_NP_COVER_SHAPE, value.key) }; _npCoverShape.value = value }

    private val _pillStyle = MutableStateFlow(com.localplayer.music.data.personalization.PillStyle.fromKey(prefs.getString(KEY_PILL_STYLE, null)))
    /** Look of the Shuffle / Repeat / Sleep timer / Lyrics row (both button styles). */
    val pillStyle: StateFlow<com.localplayer.music.data.personalization.PillStyle> = _pillStyle.asStateFlow()
    fun setPillStyle(value: com.localplayer.music.data.personalization.PillStyle) { prefs.edit { putString(KEY_PILL_STYLE, value.key) }; _pillStyle.value = value }

    private val _npCoverCorner = MutableStateFlow(prefs.getInt(KEY_NP_COVER_CORNER, DEFAULT_NP_COVER_CORNER).coerceIn(0, MAX_NP_COVER_CORNER))
    /** Corner radius (dp) of the Now Playing cover when the shape is the normal rounded one. */
    val npCoverCorner: StateFlow<Int> = _npCoverCorner.asStateFlow()
    fun setNpCoverCorner(value: Int) {
        val v = value.coerceIn(0, MAX_NP_COVER_CORNER)
        prefs.edit { putInt(KEY_NP_COVER_CORNER, v) }
        _npCoverCorner.value = v
    }

    private val _playerButtonBg = MutableStateFlow(prefs.getFloat(KEY_PLAYER_BUTTON_BG, 1f).coerceIn(0f, 1f))
    /** Strength of the background behind the Now Playing buttons: 1 = as designed, 0 = flat (icons only). */
    val playerButtonBg: StateFlow<Float> = _playerButtonBg.asStateFlow()

    fun setPlayerButtonBg(value: Float) {
        val v = value.coerceIn(0f, 1f)
        prefs.edit { putFloat(KEY_PLAYER_BUTTON_BG, v) }
        _playerButtonBg.value = v
    }

    private val _language = MutableStateFlow(AppLanguage.fromTag(prefs.getString(KEY_LANGUAGE, null)))
    /** Interface language (English / Greek). Applied by recreating the activity with a wrapped context. */
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _languageChosen = MutableStateFlow(prefs.contains(KEY_LANGUAGE))
    /** False until the user has picked a language once (the first-run language page is shown until then). */
    val languageChosen: StateFlow<Boolean> = _languageChosen.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        prefs.edit { putString(KEY_LANGUAGE, language.tag) }
        _language.value = language
        _languageChosen.value = true
    }

    private val _tabOrder = MutableStateFlow(prefs.getString(KEY_TAB_ORDER, null))
    /** Raw saved tab order (parsed and repaired by `TabOrder.parse`); null = default order. */
    val tabOrder: StateFlow<String?> = _tabOrder.asStateFlow()

    fun setTabOrder(raw: String?) {
        prefs.edit { if (raw == null) remove(KEY_TAB_ORDER) else putString(KEY_TAB_ORDER, raw) }
        _tabOrder.value = raw
    }

    private val _hiddenTabs = MutableStateFlow(prefs.getString(KEY_HIDDEN_TABS, "").orEmpty())
    /** Names of the library tabs the user has removed (comma separated; empty = all tabs shown). The tabs themselves are only hidden. */
    val hiddenTabs: StateFlow<String> = _hiddenTabs.asStateFlow()

    fun setHiddenTabs(raw: String) {
        prefs.edit { putString(KEY_HIDDEN_TABS, raw) }
        _hiddenTabs.value = raw
    }

    private val _controlColors = MutableStateFlow(ControlColors.parse(prefs.getString(KEY_CONTROL_COLORS, null)))
    /** The user's own colours per button group (empty = normal theme colours). */
    val controlColors: StateFlow<ControlColors> = _controlColors.asStateFlow()

    fun setControlColors(colors: ControlColors) {
        prefs.edit { colors.serialize()?.let { putString(KEY_CONTROL_COLORS, it) } ?: remove(KEY_CONTROL_COLORS) }
        _controlColors.value = colors
    }

    private val _fontChoices = MutableStateFlow(FontChoices.parse(prefs.getString(KEY_FONT_CHOICES, null)))
    /** The user's font per text category (empty = default fonts). */
    val fontChoices: StateFlow<FontChoices> = _fontChoices.asStateFlow()

    fun setFontChoices(choices: FontChoices) {
        prefs.edit { choices.serialize()?.let { putString(KEY_FONT_CHOICES, it) } ?: remove(KEY_FONT_CHOICES) }
        _fontChoices.value = choices
    }

    private val _customFontVersion = MutableStateFlow(prefs.getLong(KEY_CUSTOM_FONT, 0L))
    /** 0 = no imported font file; otherwise changes every time a font is imported (so the UI reloads it). */
    val customFontVersion: StateFlow<Long> = _customFontVersion.asStateFlow()

    fun setCustomFontVersion(version: Long) {
        prefs.edit { putLong(KEY_CUSTOM_FONT, version) }
        _customFontVersion.value = version
    }

    private val _pureMode = MutableStateFlow(PureMode.fromKey(prefs.getString(KEY_PURE_MODE, null)))
    /** Pure black / pure white appearance (OFF = normal theme). */
    val pureMode: StateFlow<PureMode> = _pureMode.asStateFlow()

    fun setPureMode(mode: PureMode) {
        prefs.edit { putString(KEY_PURE_MODE, mode.key) }
        _pureMode.value = mode
    }

    private val _lightSoftness = MutableStateFlow(com.localplayer.music.data.personalization.LightSoftness.fromKey(prefs.getString(KEY_LIGHT_SOFTNESS, null)))
    /** Brightness of the light theme (NORMAL = pure white). Off (NORMAL) by default. */
    val lightSoftness: StateFlow<com.localplayer.music.data.personalization.LightSoftness> = _lightSoftness.asStateFlow()

    fun setLightSoftness(level: com.localplayer.music.data.personalization.LightSoftness) {
        prefs.edit { putString(KEY_LIGHT_SOFTNESS, level.key) }
        _lightSoftness.value = level
    }

    private val _lyricsAlignment = MutableStateFlow(LyricsAlignment.fromKey(prefs.getString(KEY_LYRICS_ALIGNMENT, null)))
    val lyricsAlignment: StateFlow<LyricsAlignment> = _lyricsAlignment.asStateFlow()

    fun setLyricsAlignment(value: LyricsAlignment) {
        prefs.edit { putString(KEY_LYRICS_ALIGNMENT, value.key) }
        _lyricsAlignment.value = value
    }

    private val _yourMixCardDismissed = MutableStateFlow(prefs.getBoolean(KEY_YOUR_MIX_DISMISSED, false))
    /** True after the user tapped the Your Mix card away on Home; Settings > Your Mix brings it back. */
    val yourMixCardDismissed: StateFlow<Boolean> = _yourMixCardDismissed.asStateFlow()

    fun setYourMixCardDismissed(value: Boolean) {
        prefs.edit { putBoolean(KEY_YOUR_MIX_DISMISSED, value) }
        _yourMixCardDismissed.value = value
    }

    private val _mixSettings = MutableStateFlow(MixSettings.parse(prefs.getString(KEY_MIX_SETTINGS, null)))
    /** How Your Mix is built (strategy, size, window, recency weight, variety, avoid-recent). */
    val mixSettings: StateFlow<MixSettings> = _mixSettings.asStateFlow()

    fun setMixSettings(value: MixSettings) {
        val v = value.normalized()
        prefs.edit { putString(KEY_MIX_SETTINGS, v.serialize()) }
        _mixSettings.value = v
    }

    /** The last generated Mix, so it stays the same between launches until it needs a refresh. */
    var mixSnapshot: MixRefresh.Snapshot?
        get() = MixRefresh.Snapshot.parse(prefs.getString(KEY_MIX_SNAPSHOT, null))
        set(value) {
            prefs.edit { if (value == null) remove(KEY_MIX_SNAPSHOT) else putString(KEY_MIX_SNAPSHOT, value.serialize()) }
        }

    private val _androidNoticeSeen = MutableStateFlow(prefs.getBoolean(KEY_ANDROID_NOTICE_SEEN, false))
    /** The one-time notice about Android developer registration has been shown (not part of the backup: it is a per-device fact). */
    val androidNoticeSeen: StateFlow<Boolean> = _androidNoticeSeen.asStateFlow()

    fun markAndroidNoticeSeen() {
        prefs.edit { putBoolean(KEY_ANDROID_NOTICE_SEEN, true) }
        _androidNoticeSeen.value = true
    }

    private val _autoUpdateCheck = MutableStateFlow(
        // 2.1.4: update checks are on for everyone, including existing installs, ONCE. After that the user's own
        // choice (switching it off in About) is respected and never overridden again.
        if (!prefs.getBoolean(KEY_AUTO_UPDATE_DEFAULT_ON, false)) {
            prefs.edit { putBoolean(KEY_AUTO_UPDATE, true); putBoolean(KEY_AUTO_UPDATE_DEFAULT_ON, true) }
            true
        } else {
            prefs.getBoolean(KEY_AUTO_UPDATE, true)
        },
    )
    /** Check GitHub Releases for a newer version at most once a week, 15 s after the app opens. On by default. */
    val autoUpdateCheck: StateFlow<Boolean> = _autoUpdateCheck.asStateFlow()

    fun setAutoUpdateCheck(value: Boolean) {
        prefs.edit { putBoolean(KEY_AUTO_UPDATE, value) }
        _autoUpdateCheck.value = value
    }

    private val _includeBetaUpdates = MutableStateFlow(prefs.getBoolean(KEY_BETA_UPDATES, false))
    /** Also offer GitHub pre-releases (betas) when checking for updates. Off by default. */
    val includeBetaUpdates: StateFlow<Boolean> = _includeBetaUpdates.asStateFlow()

    fun setIncludeBetaUpdates(value: Boolean) {
        prefs.edit { putBoolean(KEY_BETA_UPDATES, value) }
        _includeBetaUpdates.value = value
    }

    // ---- playback and lyrics options of 1.6 (per device, not part of a settings backup) ----

    private val _restoreQueue = MutableStateFlow(prefs.getBoolean(KEY_RESTORE_QUEUE, true))
    /** Put the queue and the position back after the app was closed. ON by default (it always worked this way). */
    val restoreQueue: StateFlow<Boolean> = _restoreQueue.asStateFlow()

    fun setRestoreQueue(value: Boolean) {
        prefs.edit { putBoolean(KEY_RESTORE_QUEUE, value) }
        _restoreQueue.value = value
    }

    private val _keepPlayerAfterClose = MutableStateFlow(prefs.getBoolean(KEY_KEEP_AFTER_CLOSE, false))
    /**
     * Swiping the app away from Recent apps keeps the player service: a song that plays keeps playing with its notification,
     * a paused one stays as a dimmed (stopped) player card that Play brings back. OFF by default: closing the app stops
     * playback, but the dimmed resume card stays in the quick settings (always, see PlaybackResumption) and Play on it
     * brings the saved queue back.
     */
    val keepPlayerAfterClose: StateFlow<Boolean> = _keepPlayerAfterClose.asStateFlow()

    fun setKeepPlayerAfterClose(value: Boolean) {
        prefs.edit { putBoolean(KEY_KEEP_AFTER_CLOSE, value) }
        _keepPlayerAfterClose.value = value
    }

    private val _fadeBetweenSongs = MutableStateFlow(prefs.getBoolean(KEY_FADE, false))
    /** Fade out at the end of a song and fade in the next one. Off by default. */
    val fadeBetweenSongs: StateFlow<Boolean> = _fadeBetweenSongs.asStateFlow()

    fun setFadeBetweenSongs(value: Boolean) {
        prefs.edit { putBoolean(KEY_FADE, value) }
        _fadeBetweenSongs.value = value
    }

    private val _fadeSeconds = MutableStateFlow(com.localplayer.music.playback.FadeMath.clampSeconds(
        prefs.getInt(KEY_FADE_SECONDS, com.localplayer.music.playback.FadeMath.DEFAULT_SECONDS),
    ))
    val fadeSeconds: StateFlow<Int> = _fadeSeconds.asStateFlow()

    fun setFadeSeconds(value: Int) {
        val v = com.localplayer.music.playback.FadeMath.clampSeconds(value)
        prefs.edit { putInt(KEY_FADE_SECONDS, v) }
        _fadeSeconds.value = v
    }

    private val _lyricsInPlayer = MutableStateFlow(prefs.getBoolean(KEY_LYRICS_IN_PLAYER, false))
    /** Show the current lyric line above the progress bar in Now Playing (synchronized lyrics only). Off by default. */
    val lyricsInPlayer: StateFlow<Boolean> = _lyricsInPlayer.asStateFlow()

    fun setLyricsInPlayer(value: Boolean) {
        prefs.edit { putBoolean(KEY_LYRICS_IN_PLAYER, value) }
        _lyricsInPlayer.value = value
    }

    /** Version name for which the welcome guide was last shown ("" = never). Internal, not part of a backup. */
    var welcomeSeenVersion: String
        get() = prefs.getString(KEY_WELCOME_SEEN, "").orEmpty()
        set(value) = prefs.edit { putString(KEY_WELCOME_SEEN, value) }

    private val _welcomeSeen = MutableStateFlow(prefs.getStringSet(KEY_WELCOME_ITEMS, emptySet()).orEmpty().toSet())
    /** Ids of the welcome-guide lines the user has already opened. Internal, not part of a backup. */
    val welcomeSeen: StateFlow<Set<String>> = _welcomeSeen.asStateFlow()

    fun markWelcomeSeen(id: String) {
        val next = _welcomeSeen.value + id
        prefs.edit { putStringSet(KEY_WELCOME_ITEMS, next) }
        _welcomeSeen.value = next
    }

    private val _hideFileInfoChip = MutableStateFlow(prefs.getBoolean(KEY_HIDE_FILE_INFO_CHIP, false))
    /** Hide the "44.1 kHz . 224 kbps . MP3" capsule in Now Playing (the text then gets bigger). Off by default. */
    val hideFileInfoChip: StateFlow<Boolean> = _hideFileInfoChip.asStateFlow()

    fun setHideFileInfoChip(value: Boolean) {
        prefs.edit { putBoolean(KEY_HIDE_FILE_INFO_CHIP, value) }
        _hideFileInfoChip.value = value
    }

    private val _backButtonSide = MutableStateFlow(BackButtonSide.fromKey(prefs.getString(KEY_BACK_BUTTON_SIDE, null)))
    /** Where the back button is (top bar, or floating above the mini player for one-handed use). Off by default. */
    val backButtonSide: StateFlow<BackButtonSide> = _backButtonSide.asStateFlow()

    fun setBackButtonSide(value: BackButtonSide) {
        prefs.edit { putString(KEY_BACK_BUTTON_SIDE, value.key) }
        _backButtonSide.value = value
    }

    private val _actionRowStyle = MutableStateFlow(ActionRowStyle.fromKey(prefs.getString(KEY_ACTION_ROW_STYLE, null)))
    /** Look of the Shuffle row of the library tabs: a pill that follows the scrolling (default) or the classic fixed row. */
    val actionRowStyle: StateFlow<ActionRowStyle> = _actionRowStyle.asStateFlow()

    fun setActionRowStyle(value: ActionRowStyle) {
        prefs.edit { putString(KEY_ACTION_ROW_STYLE, value.key) }
        _actionRowStyle.value = value
    }

    private val _actionRowSide = MutableStateFlow(ActionRowSide.fromKey(prefs.getString(KEY_ACTION_ROW_SIDE, null)))
    /** Which side the pill packs to (own choice, not tied to the back button setting). */
    val actionRowSide: StateFlow<ActionRowSide> = _actionRowSide.asStateFlow()

    fun setActionRowSide(value: ActionRowSide) {
        prefs.edit { putString(KEY_ACTION_ROW_SIDE, value.key) }
        _actionRowSide.value = value
    }

    private val _lyricsFill = MutableStateFlow(prefs.getBoolean(KEY_LYRICS_FILL, false))
    /** The active lyric line fills with colour across its length (an estimate from the line's duration). Off by default. */
    val lyricsFill: StateFlow<Boolean> = _lyricsFill.asStateFlow()

    fun setLyricsFill(value: Boolean) {
        prefs.edit { putBoolean(KEY_LYRICS_FILL, value) }
        _lyricsFill.value = value
    }

    // ---- automatic backups (opt-in, device-specific: deliberately NOT part of a settings backup) ----

    private val _autoBackupEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_BACKUP, false))
    /** Weekly complete backup into [autoBackupFolder], made a minute after the app opens. Off by default. */
    val autoBackupEnabled: StateFlow<Boolean> = _autoBackupEnabled.asStateFlow()

    fun setAutoBackupEnabled(value: Boolean) {
        prefs.edit { putBoolean(KEY_AUTO_BACKUP, value) }
        _autoBackupEnabled.value = value
    }

    private val _autoBackupFolder = MutableStateFlow(prefs.getString(KEY_AUTO_BACKUP_FOLDER, null))
    /** Tree URI of the folder for automatic backups, or null. */
    val autoBackupFolder: StateFlow<String?> = _autoBackupFolder.asStateFlow()

    fun setAutoBackupFolder(uri: String?) {
        prefs.edit { if (uri == null) remove(KEY_AUTO_BACKUP_FOLDER) else putString(KEY_AUTO_BACKUP_FOLDER, uri) }
        _autoBackupFolder.value = uri
    }

    private val _androidBackupCopy = MutableStateFlow(prefs.getBoolean(KEY_ANDROID_COPY, false))
    /** Keep a copy of the complete backup inside the app so Android's own (Google) backup carries it to a new phone. */
    val androidBackupCopy: StateFlow<Boolean> = _androidBackupCopy.asStateFlow()

    fun setAndroidBackupCopy(value: Boolean) {
        prefs.edit { putBoolean(KEY_ANDROID_COPY, value) }
        _androidBackupCopy.value = value
    }

    var lastAutoBackupAt: Long
        get() = prefs.getLong(KEY_LAST_AUTO_BACKUP, 0L)
        set(value) { prefs.edit { putLong(KEY_LAST_AUTO_BACKUP, value) } }

    var lastAutoBackupTryAt: Long
        get() = prefs.getLong(KEY_LAST_AUTO_BACKUP_TRY, 0L)
        set(value) { prefs.edit { putLong(KEY_LAST_AUTO_BACKUP_TRY, value) } }

    var lastAndroidCopyAt: Long
        get() = prefs.getLong(KEY_LAST_ANDROID_COPY, 0L)
        set(value) { prefs.edit { putLong(KEY_LAST_ANDROID_COPY, value) } }

    var lastAndroidCopyTryAt: Long
        get() = prefs.getLong(KEY_LAST_ANDROID_COPY_TRY, 0L)
        set(value) { prefs.edit { putLong(KEY_LAST_ANDROID_COPY_TRY, value) } }

    /** The "a restored backup copy was found" message is shown only once. */
    var restoredCopyNoticed: Boolean
        get() = prefs.getBoolean(KEY_RESTORED_NOTICED, false)
        set(value) { prefs.edit { putBoolean(KEY_RESTORED_NOTICED, value) } }

    private val _swipeActions = MutableStateFlow(prefs.getBoolean(KEY_SWIPE_ACTIONS, true))
    /** Swipe left/right on a song row (queue end / play next). Off = the gesture does nothing at all. */
    val swipeActionsEnabled: StateFlow<Boolean> = _swipeActions.asStateFlow()

    fun setSwipeActionsEnabled(value: Boolean) {
        prefs.edit { putBoolean(KEY_SWIPE_ACTIONS, value) }
        _swipeActions.value = value
    }

    private val _jamEnabled = MutableStateFlow(prefs.getBoolean(KEY_JAM, false))
    /** Jam (listening together over the local network). Off until switched on in Settings > Jam. */
    val jamEnabled: StateFlow<Boolean> = _jamEnabled.asStateFlow()

    fun setJamEnabled(value: Boolean) {
        prefs.edit { putBoolean(KEY_JAM, value) }
        _jamEnabled.value = value
    }

    private val _streamsEnabled = MutableStateFlow(prefs.getBoolean(KEY_STREAMS, false))
    /** Internet radio: playing a stream link pasted in Search. Off until switched on in Settings > Audio > Playback. */
    val streamsEnabled: StateFlow<Boolean> = _streamsEnabled.asStateFlow()

    fun setStreamsEnabled(value: Boolean) {
        prefs.edit { putBoolean(KEY_STREAMS, value) }
        _streamsEnabled.value = value
    }

    private val _queueButton = MutableStateFlow(prefs.getBoolean(KEY_QUEUE_BUTTON, false))
    /** A button on every song row that appends it to the queue. Only shown while swipe actions are off. */
    val queueButtonEnabled: StateFlow<Boolean> = _queueButton.asStateFlow()

    fun setQueueButtonEnabled(value: Boolean) {
        prefs.edit { putBoolean(KEY_QUEUE_BUTTON, value) }
        _queueButton.value = value
    }

    private val _queueButtonNext = MutableStateFlow(prefs.getBoolean(KEY_QUEUE_BUTTON_NEXT, true))
    /** What the queue button does: true = Play next (default), false = Play last (end of the queue). */
    val queueButtonPlayNext: StateFlow<Boolean> = _queueButtonNext.asStateFlow()

    fun setQueueButtonPlayNext(value: Boolean) {
        prefs.edit { putBoolean(KEY_QUEUE_BUTTON_NEXT, value) }
        _queueButtonNext.value = value
    }

    private val _downloadFolder = MutableStateFlow(prefs.getString(KEY_DOWNLOAD_FOLDER, null))
    /** Tree URI chosen as the download folder; null = Music/LocalPlayer. */
    val downloadFolder: StateFlow<String?> = _downloadFolder.asStateFlow()

    fun setDownloadFolder(uri: String?) {
        prefs.edit { if (uri == null) remove(KEY_DOWNLOAD_FOLDER) else putString(KEY_DOWNLOAD_FOLDER, uri) }
        _downloadFolder.value = uri
    }

    var lastUpdateCheckAt: Long
        get() = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        set(value) { prefs.edit { putLong(KEY_LAST_UPDATE_CHECK, value) } }

    /** The newest version an automatic check found (empty = none), shown in About. */
    private val _knownNewer = MutableStateFlow(prefs.getString(KEY_KNOWN_NEWER, "").orEmpty())
    /** Observable form of [knownNewerVersion] (drives the red dot on the Settings button). */
    val knownNewer: StateFlow<String> = _knownNewer.asStateFlow()
    var knownNewerVersion: String
        get() = _knownNewer.value
        set(value) {
            prefs.edit { putString(KEY_KNOWN_NEWER, value) }
            _knownNewer.value = value
        }

    /** Grid (true) or list (false) of a library tab, remembered per device. [tab] is a short id like "songs". */
    fun gridMode(tab: String, default: Boolean): Boolean = prefs.getBoolean(KEY_GRID_PREFIX + tab, default)
    fun setGridMode(tab: String, grid: Boolean) { prefs.edit { putBoolean(KEY_GRID_PREFIX + tab, grid) } }

    // --- optional features: ALL default to OFF and do nothing until the user switches them on -------------------

    private val _widgetsEnabled = MutableStateFlow(prefs.getBoolean(KEY_WIDGETS, false))
    /** Master switch of the home-screen widgets. Off = widgets show an inactive state and receive no updates. */
    val widgetsEnabled: StateFlow<Boolean> = _widgetsEnabled.asStateFlow()
    fun setWidgetsEnabled(value: Boolean) {
        prefs.edit { putBoolean(KEY_WIDGETS, value) }
        _widgetsEnabled.value = value
    }
    /** Synchronous read for widget callbacks that run before any flow is observed. */
    fun widgetsEnabledNow(): Boolean = prefs.getBoolean(KEY_WIDGETS, false)

    private val _replayGainEnabled = MutableStateFlow(prefs.getBoolean(KEY_RG, false))
    val replayGainEnabled: StateFlow<Boolean> = _replayGainEnabled.asStateFlow()
    fun setReplayGainEnabled(value: Boolean) {
        prefs.edit { putBoolean(KEY_RG, value) }
        _replayGainEnabled.value = value
    }

    private val _replayGainMode = MutableStateFlow(ReplayGainMode.fromKey(prefs.getString(KEY_RG_MODE, null)))
    val replayGainMode: StateFlow<ReplayGainMode> = _replayGainMode.asStateFlow()
    fun setReplayGainMode(value: ReplayGainMode) {
        prefs.edit { putString(KEY_RG_MODE, value.key) }
        _replayGainMode.value = value
    }

    private val _replayGainPreventClipping = MutableStateFlow(prefs.getBoolean(KEY_RG_CLIP, true))
    val replayGainPreventClipping: StateFlow<Boolean> = _replayGainPreventClipping.asStateFlow()
    fun setReplayGainPreventClipping(value: Boolean) {
        prefs.edit { putBoolean(KEY_RG_CLIP, value) }
        _replayGainPreventClipping.value = value
    }

    private val _equalizerEnabled = MutableStateFlow(prefs.getBoolean(KEY_EQ, false))
    val equalizerEnabled: StateFlow<Boolean> = _equalizerEnabled.asStateFlow()
    fun setEqualizerEnabled(value: Boolean) {
        prefs.edit { putBoolean(KEY_EQ, value) }
        _equalizerEnabled.value = value
    }

    private val _eqPreset = MutableStateFlow(EqPreset.fromKey(prefs.getString(KEY_EQ_PRESET, null)))
    val eqPreset: StateFlow<EqPreset> = _eqPreset.asStateFlow()
    fun setEqPreset(value: EqPreset) {
        prefs.edit { putString(KEY_EQ_PRESET, value.key) }
        _eqPreset.value = value
    }

    private val _eqCustom = MutableStateFlow(EqModel.parseCustom(prefs.getString(KEY_EQ_CUSTOM, null)) ?: EqModel.flat())
    /** Gains (dB) of the Custom profile for the five logical bands. */
    val eqCustom: StateFlow<FloatArray> = _eqCustom.asStateFlow()
    fun setEqCustom(gains: FloatArray) {
        val g = FloatArray(EqModel.BANDS) { EqModel.clamp(gains.getOrElse(it) { 0f }) }
        prefs.edit { putString(KEY_EQ_CUSTOM, EqModel.serializeCustom(g)) }
        _eqCustom.value = g
    }

    companion object {
        private const val KEY_WIDGETS = "widgetsEnabled"
        private const val KEY_DOWNLOAD_FOLDER = "downloadFolder"
        private const val KEY_SWIPE_ACTIONS = "swipeActionsEnabled"
        private const val KEY_QUEUE_BUTTON = "queueButtonEnabled"
        private const val KEY_QUEUE_BUTTON_NEXT = "queueButtonPlayNext"
        private const val KEY_JAM = "jamEnabled"
        private const val KEY_STREAMS = "streamsEnabled"
        private const val KEY_RG = "replayGainEnabled"
        private const val KEY_RG_MODE = "replayGainMode"
        private const val KEY_RG_CLIP = "replayGainPreventClipping"
        private const val KEY_EQ = "equalizerEnabled"
        private const val KEY_EQ_PRESET = "eqPreset"
        private const val KEY_EQ_CUSTOM = "eqCustom"
        private const val KEY_RESTORE_QUEUE = "restoreQueue"
        private const val KEY_FADE = "fadeBetweenSongs"
        private const val KEY_FADE_SECONDS = "fadeSeconds"
        private const val KEY_LYRICS_IN_PLAYER = "lyricsInPlayer"
        private const val KEY_KEEP_AFTER_CLOSE = "keepPlayerAfterClose"
        private const val KEY_HIDE_FILE_INFO_CHIP = "hideFileInfoChip"
        private const val KEY_WELCOME_SEEN = "welcomeSeenVersion"
        private const val KEY_WELCOME_ITEMS = "welcomeSeenItems"
        private const val KEY_LYRICS_FILL = "lyricsFill"
        private const val KEY_BACK_BUTTON_SIDE = "backButtonSide"
        private const val KEY_ACTION_ROW_STYLE = "actionRowStyle"
        private const val KEY_ACTION_ROW_SIDE = "actionRowSide"
        private const val KEY_AUTO_UPDATE = "autoUpdateCheck"
        private const val KEY_ANDROID_NOTICE_SEEN = "androidNoticeSeen"
        private const val KEY_AUTO_UPDATE_DEFAULT_ON = "autoUpdateDefaultOnDone"
        private const val KEY_BETA_UPDATES = "includeBetaUpdates"
        private const val KEY_AUTO_BACKUP = "autoBackupEnabled"
        private const val KEY_AUTO_BACKUP_FOLDER = "autoBackupFolder"
        private const val KEY_ANDROID_COPY = "androidBackupCopy"
        private const val KEY_LAST_AUTO_BACKUP = "lastAutoBackupAt"
        private const val KEY_LAST_AUTO_BACKUP_TRY = "lastAutoBackupTryAt"
        private const val KEY_LAST_ANDROID_COPY = "lastAndroidCopyAt"
        private const val KEY_LAST_ANDROID_COPY_TRY = "lastAndroidCopyTryAt"
        private const val KEY_RESTORED_NOTICED = "restoredCopyNoticed"
        private const val KEY_LAST_UPDATE_CHECK = "lastUpdateCheckAt"
        private const val KEY_KNOWN_NEWER = "knownNewerVersion"
        private const val KEY_GRID_PREFIX = "gridMode_"
        private const val KEY_MIX_SETTINGS = "mixSettings"
        private const val KEY_MIX_SNAPSHOT = "mixSnapshot"
        private const val KEY_PURE_MODE = "pureMode"
        private const val KEY_LIGHT_SOFTNESS = "lightSoftness"
        private const val KEY_LYRICS_ALIGNMENT = "lyricsAlignment"
        private const val KEY_YOUR_MIX_DISMISSED = "yourMixCardDismissed"
        private const val KEY_CONTROL_COLORS = "controlColors"
        private const val KEY_FONT_CHOICES = "fontChoices"
        private const val KEY_CUSTOM_FONT = "customFontVersion"
        const val PREFS_NAME = "settings"
        const val KEY_LANGUAGE = "language"
        private const val KEY_TAB_ORDER = "tabOrder"
        private const val KEY_HIDDEN_TABS = "hiddenTabs"
        const val DEFAULT_DIM = 0.78f
        /** Keeps the persisted value inside 0..1 (and recovers from NaN). */
        fun clampDim(value: Float): Float = if (value.isNaN()) DEFAULT_DIM else value.coerceIn(0f, 1f)

        fun mediaStoreScannerSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

        private const val KEY_MEDIASTORE = "useMediaStoreScanner"
        private const val KEY_THEME = "themeMode"
        private const val KEY_DYNAMIC = "dynamicColor"
        private const val KEY_ARTWORK_COLORS = "artworkColors"
        private const val KEY_ARTWORK_BLUR = "artworkBlur"
        private const val KEY_BLUR_EVERYWHERE = "blurEverywhere"
        private const val KEY_APP_COVER_THEME = "appCoverTheme"
        private const val KEY_LAST_COVER_ACCENT = "lastCoverAccent"
        private const val KEY_PLAYLIST_CUSTOM_ORDER = "playlistCustomOrder"
        private const val KEY_PLAYLIST_ORDER = "playlistOrder"
        private const val KEY_BLUR_STRENGTH = "blurStrength"
        private const val KEY_BACKGROUND = "backgroundVersion"
        private const val KEY_BACKGROUND_DIM = "backgroundDim"
        private const val KEY_PLAYER_BUTTON_BG = "playerButtonBg"
        private const val KEY_SIMPLE_BUTTONS = "simpleButtons"
        private const val KEY_PROGRESS_COLOR = "progressColor"
        private const val KEY_PROGRESS_ART_MIX = "progressArtMix"
        private const val KEY_SIMPLE_PLAY_COLOR = "simplePlayColor"
        private const val KEY_SIMPLE_PLAY_ART_MIX = "simplePlayArtMix"
        private const val KEY_SIMPLE_PILL_LAYOUT = "simplePillLayout"
        private const val KEY_MINI_COVER_BUTTONS = "miniCoverButtons"
        private const val KEY_THANKS_SEEN = "thanksSeenId"
        private const val KEY_NP_COVER_SHAPE = "npCoverShape"
        private const val KEY_NP_COVER_CORNER = "npCoverCorner"
        private const val KEY_PILL_STYLE = "pillStyle"
        const val DEFAULT_NP_COVER_CORNER = 64
        const val MAX_NP_COVER_CORNER = 120
        private const val KEY_NP_HIDE_CAST = "npHideCast"
        private const val KEY_NP_HIDE_COLLAPSE = "npHideCollapse"
        private const val KEY_NP_SUBTLE_HEART = "npSubtleHeart"
    }
}
