/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.backup

import com.localplayer.music.data.effects.EqModel
import com.localplayer.music.data.effects.EqPreset
import com.localplayer.music.data.effects.ReplayGainMode
import com.localplayer.music.data.mix.MixSettings
import com.localplayer.music.playback.FadeMath
import com.localplayer.music.data.AppLanguage
import com.localplayer.music.data.artwork.ArtworkBlur
import com.localplayer.music.data.personalization.ActionRowSide
import com.localplayer.music.data.personalization.NpCoverShape
import com.localplayer.music.data.personalization.SimplePillLayout
import com.localplayer.music.data.personalization.ActionRowStyle
import com.localplayer.music.data.personalization.BackButtonSide
import com.localplayer.music.data.personalization.ControlColors
import com.localplayer.music.data.personalization.FontChoices
import com.localplayer.music.data.personalization.LyricsAlignment
import com.localplayer.music.data.personalization.PureMode

enum class SettingType { BOOL, STRING, FLOAT }

/**
 * One backed-up setting. [activation] marks the master switches of OPTIONAL features (widgets, ReplayGain,
 * equalizer): an import never changes them unless the user explicitly opts in.
 */
class SettingDef(
    val key: String,
    val type: SettingType,
    val group: String,
    val activation: Boolean = false,
    val validate: (Any) -> Boolean,
)

/**
 * THE inventory of backed-up settings (derived from AppSettings, the only settings store of the app) and of the
 * settings that are deliberately NOT backed up. Pure Kotlin: validated on the JVM.
 */
object SettingsSchema {
    private fun bool(key: String, group: String, activation: Boolean = false) =
        SettingDef(key, SettingType.BOOL, group, activation) { it is Boolean }

    private fun text(key: String, group: String, maxLen: Int = 400, ok: (String) -> Boolean) =
        SettingDef(key, SettingType.STRING, group) { it is String && it.length <= maxLen && ok(it) }

    /** A whole number kept as a Float in the format (JSON numbers are converted to Float on import). */
    private fun whole(key: String, group: String, range: IntRange) =
        SettingDef(key, SettingType.FLOAT, group) { it is Float && it == it.toInt().toFloat() && it.toInt() in range }

    /** The grid / list choice of the library tabs (see AppSettings.gridMode). */
    val gridTabs: List<Pair<String, Boolean>> = listOf(
        "songs" to false, "albums" to true, "artists" to false, "genres" to true, "playlists" to true,
    )

    val all: List<SettingDef> = listOf(
        bool("useMediaStoreScanner", "library"),
        text("themeMode", "appearance") { it in setOf("SYSTEM", "LIGHT", "DARK") },
        bool("dynamicColor", "appearance"),
        bool("artworkColors", "appearance"),
        bool("artworkBlur", "appearance"),
        bool("blurEverywhere", "appearance"),
        bool("appCoverTheme", "appearance"),
        bool("playlistCustomOrder", "appearance"),
        whole("blurStrength", "appearance", ArtworkBlur.MIN_LEVEL..ArtworkBlur.MAX_LEVEL),
        SettingDef("backgroundDim", SettingType.FLOAT, "appearance") { it is Float && it in 0f..1f },
        bool("simpleButtons", "appearance"),
        bool("npHideCast", "appearance"),
        bool("npHideCollapse", "appearance"),
        bool("npSubtleHeart", "appearance"),
        text("progressColor", "appearance", maxLen = 7) { v -> v.isEmpty() || com.localplayer.music.data.personalization.ColorMath.parseHex(v) != null },
        bool("progressArtMix", "appearance"),
        text("simplePlayColor", "appearance", maxLen = 7) { v -> v.isEmpty() || com.localplayer.music.data.personalization.ColorMath.parseHex(v) != null },
        bool("simplePlayArtMix", "appearance"),
        bool("miniCoverButtons", "appearance"),
        text("simplePillLayout", "appearance") { v -> SimplePillLayout.entries.any { it.key == v } },
        whole("npCoverCorner", "appearance", 0..com.localplayer.music.data.AppSettings.MAX_NP_COVER_CORNER),
        text("pillStyle", "appearance") { v -> com.localplayer.music.data.personalization.PillStyle.entries.any { it.key == v } },
        text("npCoverShape", "appearance") { v -> NpCoverShape.entries.any { it.key == v } },
        SettingDef("playerButtonBg", SettingType.FLOAT, "appearance") { it is Float && it in 0f..1f },
        text("lightSoftness", "appearance") { v -> com.localplayer.music.data.personalization.LightSoftness.entries.any { it.key == v } },
        text("pureMode", "appearance") { v -> PureMode.entries.any { it.key == v } },
        text("language", "appearance") { tag -> AppLanguage.entries.any { it.tag == tag } },
        text("tabOrder", "navigation", 200) { true },
        text("hiddenTabs", "navigation", 200) { true },
        text("controlColors", "appearance") { it.isEmpty() || ControlColors.parse(it).serialize() == it },
        text("fontChoices", "appearance") { it.isEmpty() || FontChoices.parse(it).serialize() == it },
        text("lyricsAlignment", "lyrics") { v -> LyricsAlignment.entries.any { it.key == v } },
        // layout and buttons
        text("backButtonSide", "navigation") { v -> BackButtonSide.entries.any { it.key == v } },
        text("actionRowStyle", "navigation") { v -> ActionRowStyle.entries.any { it.key == v } },
        text("actionRowSide", "navigation") { v -> ActionRowSide.entries.any { it.key == v } },
        bool("swipeActionsEnabled", "navigation"),
        bool("queueButtonEnabled", "navigation"),
        bool("queueButtonPlayNext", "navigation"),
        *gridTabs.map { (tab, _) -> bool("gridMode_$tab", "navigation") }.toTypedArray(),
        // Now Playing, lyrics and playback behaviour
        bool("hideFileInfoChip", "appearance"),
        bool("lyricsInPlayer", "lyrics"),
        bool("lyricsFill", "lyrics"),
        bool("restoreQueue", "playback"),
        bool("keepPlayerAfterClose", "playback"),
        bool("fadeBetweenSongs", "playback"),
        whole("fadeSeconds", "playback", FadeMath.MIN_SECONDS..FadeMath.MAX_SECONDS),
        bool("yourMixCardDismissed", "yourMix"),
        text("mixSettings", "yourMix") { MixSettings.parse(it).serialize() == it },
        bool("autoUpdateCheck", "updates"),
        bool("includeBetaUpdates", "updates"),
        // optional features: activation switches are never restored by default
        bool("widgetsEnabled", "widgets", activation = true),
        bool("replayGainEnabled", "replayGain", activation = true),
        text("replayGainMode", "replayGain") { v -> ReplayGainMode.entries.any { it.key == v } },
        bool("replayGainPreventClipping", "replayGain"),
        bool("equalizerEnabled", "equalizer", activation = true),
        bool("streamsEnabled", "playback", activation = true),
        text("eqPreset", "equalizer") { v -> EqPreset.entries.any { it.key == v } },
        text("eqCustom", "equalizer") { EqModel.parseCustom(it) != null },
    )

    private val byKey = all.associateBy { it.key }
    fun def(key: String): SettingDef? = byKey[key]

    /** Settings that exist in the app but are intentionally not part of a settings backup, with the reason. */
    val excluded: List<Pair<String, String>> = listOf(
        "mixSnapshot" to "Regenerated automatically from the library and listening history.",
        "lastUpdateCheckAt" to "Internal timestamp of this installation.",
        "knownNewerVersion" to "Internal state of this installation.",
        "welcomeSeenItems" to "Internal state of this installation (which welcome-guide lines were opened).",
        "autoUpdateDefaultOnDone" to "Internal state of this installation (the one-time switch-on of update checks in 2.1.4).",
        "welcomeSeenVersion" to "Internal state of this installation (whether the welcome guide was shown).",
        "backgroundVersion / customFontVersion" to "Cache keys; the picture and font FILES are backed up instead (.lpbackup only).",
        "autoBackupEnabled / autoBackupFolder / androidBackupCopy and their timestamps" to
            "Device-specific (a folder permission cannot be transferred); the user switches them on per device.",
        "downloadFolder" to "Folder access is device-specific (a folder permission cannot be transferred).",
        "yt-dlp options (channel, cookies, other ways to connect)" to "Device-specific and may hold sign-in data: never written to a backup.",
        "jamEnabled" to "Optional feature switch of version 1.9.81; each device switches it on itself (it opens a local network server).",
        "thank-you message seen" to "Which one-off message of the author was already shown on this device, not a setting.",
        "recent stream links" to "Listening history of this device (a small private file), not a setting; the switch itself is backed up.",
        "library folders" to "Folder access is device-specific and cannot be transferred.",
        "playlists, favourites, history, statistics, hidden songs, artist rules" to
            "Library data, not settings: they travel in library.json of a complete .lpbackup (see LibraryBackupManager).",
    )

    class Validation(val valid: Map<String, Any>, val rejected: Map<String, String>, val unknown: List<String>)

    /** Keeps only known keys with correctly typed, allowed values. Numbers from JSON (Int, Long or Double) are converted to Float. */
    fun validate(raw: Map<String, Any?>): Validation {
        val valid = LinkedHashMap<String, Any>()
        val rejected = LinkedHashMap<String, String>()
        val unknown = ArrayList<String>()
        for ((key, value) in raw) {
            val def = byKey[key]
            if (def == null) { unknown += key; continue }
            val typed: Any? = when (def.type) {
                SettingType.BOOL -> value as? Boolean
                SettingType.STRING -> value as? String
                // JSON numbers may arrive as Int / Long / Double (a hand-edited "1" is as valid as "1.0"); NaN / infinity never are.
                SettingType.FLOAT -> (value as? Number)?.toFloat()?.takeIf { it.isFinite() }
            }
            when {
                typed == null -> rejected[key] = "wrong type"
                !def.validate(typed) -> rejected[key] = "value not allowed"
                else -> valid[key] = typed
            }
        }
        return Validation(valid, rejected, unknown)
    }
}
