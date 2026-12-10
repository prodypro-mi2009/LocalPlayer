/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.localplayer.music.data.AppLanguage
import com.localplayer.music.data.AppSettings
import com.localplayer.music.data.ThemeMode
import com.localplayer.music.data.artwork.BackgroundRepository
import com.localplayer.music.data.artwork.CustomFontRepository
import com.localplayer.music.data.effects.EqModel
import com.localplayer.music.data.effects.EqPreset
import com.localplayer.music.data.effects.ReplayGainMode
import com.localplayer.music.data.mix.MixSettings
import com.localplayer.music.data.personalization.ActionRowSide
import com.localplayer.music.data.personalization.NpCoverShape
import com.localplayer.music.data.personalization.SimplePillLayout
import com.localplayer.music.data.personalization.ActionRowStyle
import com.localplayer.music.data.personalization.BackButtonSide
import com.localplayer.music.data.personalization.ControlColors
import com.localplayer.music.data.personalization.FontChoice
import com.localplayer.music.data.personalization.FontChoices
import com.localplayer.music.data.personalization.LyricsAlignment
import com.localplayer.music.data.personalization.PureMode
import com.localplayer.music.data.update.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

/** A backup that was read and validated but NOT applied yet. [archive] is null for a portable .json. */
class PreparedImport(
    val plan: ImportPlan,
    val validation: SettingsSchema.Validation,
    val archive: ParsedArchive?,
    val isArchive: Boolean,
    internal val tempDir: File?,
    /** Playlists, favourites, history and rules of an archive that has them. */
    val library: LibraryData? = null,
    /** For every song of [library]: the matching song of THIS library, or null. */
    val resolved: List<String?> = emptyList(),
    val libraryPreview: List<SectionPreview> = emptyList(),
)

sealed interface ApplyResult {
    data class Success(val changed: Int, val background: Boolean, val font: Boolean) : ApplyResult
    data class Failed(val reason: String, val restoredPrevious: Boolean) : ApplyResult
}

/**
 * Glue between the pure backup code and the real storage (AppSettings + the two asset files). Idle unless the user
 * picks an export or import: nothing here runs at startup.
 */
class SettingsBackupManager(
    private val context: Context,
    private val settings: AppSettings,
    private val background: BackgroundRepository,
    private val font: CustomFontRepository,
    private val libraryBackup: LibraryBackupManager,
) {
    // ---- settings <-> map -------------------------------------------------------------------------------------

    /** The current value of every backed-up setting. */
    fun snapshot(): Map<String, Any> = linkedMapOf<String, Any>().apply {
        put("useMediaStoreScanner", settings.useMediaStoreScanner.value)
        put("themeMode", settings.themeMode.value.name)
        put("dynamicColor", settings.dynamicColor.value)
        put("artworkColors", settings.artworkColors.value)
        put("artworkBlur", settings.artworkBlur.value)
        put("blurEverywhere", settings.blurEverywhere.value)
        put("appCoverTheme", settings.appCoverTheme.value)
        put("playlistCustomOrder", settings.playlistCustomOrder.value)
        put("blurStrength", settings.blurStrength.value.toFloat())
        put("backgroundDim", settings.backgroundDim.value)
        put("playerButtonBg", settings.playerButtonBg.value)
        put("simpleButtons", settings.simpleButtons.value)
        put("progressColor", settings.progressColor.value?.let { com.localplayer.music.data.personalization.ColorMath.toHex(it) } ?: "")
        put("progressArtMix", settings.progressArtMix.value)
        put("simplePlayColor", settings.simplePlayColor.value?.let { com.localplayer.music.data.personalization.ColorMath.toHex(it) } ?: "")
        put("simplePlayArtMix", settings.simplePlayArtMix.value)
        put("miniCoverButtons", settings.miniCoverButtons.value)
        put("simplePillLayout", settings.simplePillLayout.value.key)
        put("npCoverShape", settings.npCoverShape.value.key)
        put("pillStyle", settings.pillStyle.value.key)
        put("npCoverCorner", settings.npCoverCorner.value.toFloat())
        put("npHideCast", settings.npHideCast.value)
        put("npHideCollapse", settings.npHideCollapse.value)
        put("npSubtleHeart", settings.npSubtleHeart.value)
        put("pureMode", settings.pureMode.value.key)
        put("lightSoftness", settings.lightSoftness.value.key)
        put("language", settings.language.value.tag)
        put("tabOrder", settings.tabOrder.value.orEmpty())
        put("hiddenTabs", settings.hiddenTabs.value)
        put("controlColors", settings.controlColors.value.serialize().orEmpty())
        put("fontChoices", settings.fontChoices.value.serialize().orEmpty())
        put("lyricsAlignment", settings.lyricsAlignment.value.key)
        put("backButtonSide", settings.backButtonSide.value.key)
        put("actionRowStyle", settings.actionRowStyle.value.key)
        put("actionRowSide", settings.actionRowSide.value.key)
        put("swipeActionsEnabled", settings.swipeActionsEnabled.value)
        put("queueButtonEnabled", settings.queueButtonEnabled.value)
        put("queueButtonPlayNext", settings.queueButtonPlayNext.value)
        for ((tab, default) in SettingsSchema.gridTabs) put("gridMode_$tab", settings.gridMode(tab, default))
        put("hideFileInfoChip", settings.hideFileInfoChip.value)
        put("lyricsInPlayer", settings.lyricsInPlayer.value)
        put("lyricsFill", settings.lyricsFill.value)
        put("restoreQueue", settings.restoreQueue.value)
        put("streamsEnabled", settings.streamsEnabled.value)
        put("keepPlayerAfterClose", settings.keepPlayerAfterClose.value)
        put("fadeBetweenSongs", settings.fadeBetweenSongs.value)
        put("fadeSeconds", settings.fadeSeconds.value.toFloat())
        put("yourMixCardDismissed", settings.yourMixCardDismissed.value)
        put("mixSettings", settings.mixSettings.value.serialize())
        put("autoUpdateCheck", settings.autoUpdateCheck.value)
        put("includeBetaUpdates", settings.includeBetaUpdates.value)
        put("widgetsEnabled", settings.widgetsEnabled.value)
        put("replayGainEnabled", settings.replayGainEnabled.value)
        put("replayGainMode", settings.replayGainMode.value.key)
        put("replayGainPreventClipping", settings.replayGainPreventClipping.value)
        put("equalizerEnabled", settings.equalizerEnabled.value)
        put("eqPreset", settings.eqPreset.value.key)
        put("eqCustom", EqModel.serializeCustom(settings.eqCustom.value))
    }

    private fun write(key: String, value: Any) {
        when (key) {
            "useMediaStoreScanner" -> settings.setUseMediaStoreScanner(value as Boolean)
            "themeMode" -> settings.setThemeMode(ThemeMode.valueOf(value as String))
            "dynamicColor" -> settings.setDynamicColor(value as Boolean)
            "artworkColors" -> settings.setArtworkColors(value as Boolean)
            "artworkBlur" -> settings.setArtworkBlur(value as Boolean)
            "blurEverywhere" -> settings.setBlurEverywhere(value as Boolean)
            "appCoverTheme" -> settings.setAppCoverTheme(value as Boolean)
            "playlistCustomOrder" -> settings.setPlaylistCustomOrder(value as Boolean)
            "blurStrength" -> settings.setBlurStrength((value as Float).toInt())
            "backgroundDim" -> settings.setBackgroundDim(value as Float)
            "playerButtonBg" -> settings.setPlayerButtonBg(value as Float)
            "simpleButtons" -> settings.setSimpleButtons(value as Boolean)
            "progressColor" -> settings.setProgressColor(com.localplayer.music.data.personalization.ColorMath.parseHex(value as String))
            "progressArtMix" -> settings.setProgressArtMix(value as Boolean)
            "simplePlayColor" -> settings.setSimplePlayColor(com.localplayer.music.data.personalization.ColorMath.parseHex(value as String))
            "simplePlayArtMix" -> settings.setSimplePlayArtMix(value as Boolean)
            "miniCoverButtons" -> settings.setMiniCoverButtons(value as Boolean)
            "simplePillLayout" -> settings.setSimplePillLayout(SimplePillLayout.fromKey(value as String))
            "pillStyle" -> settings.setPillStyle(com.localplayer.music.data.personalization.PillStyle.fromKey(value as String))
            "npCoverShape" -> settings.setNpCoverShape(NpCoverShape.fromKey(value as String))
            "npCoverCorner" -> settings.setNpCoverCorner((value as Float).toInt())
            "npHideCast" -> settings.setNpHideCast(value as Boolean)
            "npHideCollapse" -> settings.setNpHideCollapse(value as Boolean)
            "npSubtleHeart" -> settings.setNpSubtleHeart(value as Boolean)
            "pureMode" -> settings.setPureMode(PureMode.fromKey(value as String))
            "lightSoftness" -> settings.setLightSoftness(com.localplayer.music.data.personalization.LightSoftness.fromKey(value as String))
            "language" -> settings.setLanguage(AppLanguage.fromTag(value as String))
            "tabOrder" -> settings.setTabOrder((value as String).ifEmpty { null })
            "hiddenTabs" -> settings.setHiddenTabs(value as String)
            "controlColors" -> settings.setControlColors(ControlColors.parse(value as String))
            "fontChoices" -> settings.setFontChoices(FontChoices.parse(value as String))
            "lyricsAlignment" -> settings.setLyricsAlignment(LyricsAlignment.fromKey(value as String))
            "backButtonSide" -> settings.setBackButtonSide(BackButtonSide.fromKey(value as String))
            "actionRowStyle" -> settings.setActionRowStyle(ActionRowStyle.fromKey(value as String))
            "actionRowSide" -> settings.setActionRowSide(ActionRowSide.fromKey(value as String))
            "swipeActionsEnabled" -> settings.setSwipeActionsEnabled(value as Boolean)
            "queueButtonEnabled" -> settings.setQueueButtonEnabled(value as Boolean)
            "queueButtonPlayNext" -> settings.setQueueButtonPlayNext(value as Boolean)
            "hideFileInfoChip" -> settings.setHideFileInfoChip(value as Boolean)
            "lyricsInPlayer" -> settings.setLyricsInPlayer(value as Boolean)
            "lyricsFill" -> settings.setLyricsFill(value as Boolean)
            "restoreQueue" -> settings.setRestoreQueue(value as Boolean)
            "streamsEnabled" -> settings.setStreamsEnabled(value as Boolean)
            "keepPlayerAfterClose" -> settings.setKeepPlayerAfterClose(value as Boolean)
            "fadeBetweenSongs" -> settings.setFadeBetweenSongs(value as Boolean)
            "fadeSeconds" -> settings.setFadeSeconds((value as Float).toInt())
            "yourMixCardDismissed" -> settings.setYourMixCardDismissed(value as Boolean)
            "mixSettings" -> settings.setMixSettings(MixSettings.parse(value as String))
            "autoUpdateCheck" -> settings.setAutoUpdateCheck(value as Boolean)
            "includeBetaUpdates" -> settings.setIncludeBetaUpdates(value as Boolean)
            "widgetsEnabled" -> settings.setWidgetsEnabled(value as Boolean)
            "replayGainEnabled" -> settings.setReplayGainEnabled(value as Boolean)
            "replayGainMode" -> settings.setReplayGainMode(ReplayGainMode.fromKey(value as String))
            "replayGainPreventClipping" -> settings.setReplayGainPreventClipping(value as Boolean)
            "equalizerEnabled" -> settings.setEqualizerEnabled(value as Boolean)
            "eqPreset" -> settings.setEqPreset(EqPreset.fromKey(value as String))
            "eqCustom" -> settings.setEqCustom(EqModel.parseCustom(value as String) ?: error("Invalid custom equalizer values"))
            else -> {
                val tab = key.removePrefix("gridMode_")
                if (key.startsWith("gridMode_") && SettingsSchema.gridTabs.any { it.first == tab }) settings.setGridMode(tab, value as Boolean)
                else error("Unknown setting $key")
            }
        }
    }

    // ---- export -----------------------------------------------------------------------------------------------

    /** Writes the portable JSON or the complete .lpbackup to [target], re-reads it, and deletes it again if it is not valid. */
    suspend fun export(target: Uri, complete: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        try {
            val lib = if (complete) libraryBackup.collect() else null
            val libraryJson = lib?.takeIf { !it.data.isEmpty }?.let {
                LibraryBackupCodec.encode(it.data, AppInfo.versionName(context), System.currentTimeMillis())
            }
            val bg = if (complete) background.fileForBackup() else null
            val ft = if (complete) font.fileForBackup() else null
            val json = BackupFormat.encodeSettings(
                snapshot(), AppInfo.versionName(context), System.currentTimeMillis(),
                hasBackground = background.fileForBackup() != null, hasFont = font.fileForBackup() != null, assetsIncluded = complete,
            )
            val out = resolver.openOutputStream(target, "wt") ?: error("Cannot open the destination")
            out.use {
                if (complete) {
                    val assets = listOfNotNull(
                        bg?.let { f -> BackupArchive.Asset(BackupFormat.BACKGROUND_PATH) { f.inputStream() } },
                        ft?.let { f -> BackupArchive.Asset(BackupFormat.FONT_PATH) { f.inputStream() } },
                    ) + (if (libraryJson != null) lib.covers.map { (name, f) -> BackupArchive.Asset(BackupFormat.coverPath(name)) { f.inputStream() } } else emptyList())
                    BackupArchive.write(it, json, AppInfo.versionName(context), System.currentTimeMillis(), assets, libraryJson)
                } else {
                    it.write(json.toByteArray(Charsets.UTF_8))
                }
                it.flush()
            }
            // verify what was really written
            val temp = File(context.cacheDir, "backup-verify").also { it.mkdirs() }
            try {
                (resolver.openInputStream(target) ?: error("Cannot read back the written file")).use { input ->
                    if (complete) BackupArchive.read(input, temp).also { parsed -> parsed.library?.let { LibraryBackupCodec.decode(it) } }
                    else BackupFormat.decodeSettings(input.readBytes().toString(Charsets.UTF_8))
                }
            } finally {
                BackupArchive.cleanup(temp)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, target) }   // never leave a half-written file behind
            Result.failure(e)
        }
    }

    // ---- import: read + validate + plan (changes nothing) -----------------------------------------------------

    suspend fun prepare(source: Uri, restoreActivation: Boolean): Result<PreparedImport> = withContext(Dispatchers.IO) {
        val temp = File(context.cacheDir, "backup-import").also { BackupArchive.cleanup(it); it.mkdirs() }
        try {
            val input = context.contentResolver.openInputStream(source) ?: throw BackupFormat.InvalidBackup("Cannot open the file")
            val bytes = input.use { readLimited(it) }
            val isZip = bytes.size > 3 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
            val archive = if (isZip) BackupArchive.read(bytes.inputStream(), temp) else null
            val doc = archive?.settings ?: BackupFormat.decodeSettings(bytes.toString(Charsets.UTF_8))
            val validation = SettingsSchema.validate(doc.settings)
            if (validation.valid.isEmpty()) throw BackupFormat.InvalidBackup("The file contains no usable settings")
            val plan = planFor(validation, restoreActivation, archive?.background != null, archive?.font != null)
            val library = archive?.library?.let { LibraryBackupCodec.decode(it) }?.takeIf { !it.isEmpty }
            val resolved = library?.let { LibraryPlan.resolve(it, libraryBackup.matcher()) }.orEmpty()
            val preview = if (library != null) LibraryPlan.preview(library, resolved) else emptyList()
            Result.success(PreparedImport(plan, validation, archive, isZip, temp, library, resolved, preview))
        } catch (e: BackupFormat.InvalidBackup) {
            BackupArchive.cleanup(temp); Result.failure(e)
        } catch (e: Exception) {
            BackupArchive.cleanup(temp); Result.failure(BackupFormat.InvalidBackup("The file could not be read: ${e.message}"))
        }
    }

    fun planFor(v: SettingsSchema.Validation, restoreActivation: Boolean, bg: Boolean, ft: Boolean): ImportPlan =
        BackupFormat.plan(snapshot(), v, restoreActivation, bg, ft)

    private fun readLimited(input: InputStream): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(32 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            total += n
            if (total > BackupFormat.MAX_TOTAL_BYTES) throw BackupFormat.InvalidBackup("The file is larger than a settings backup can be")
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    // ---- import: apply (after the user confirmed) -------------------------------------------------------------

    /**
     * Applies [prepared] with the plan for [restoreActivation]. Assets are restored first (each one validated),
     * then the settings. The result is read back and compared; on any mismatch or error the previous settings
     * and asset files are put back.
     */
    suspend fun apply(prepared: PreparedImport, restoreActivation: Boolean, applySettings: Boolean = true): ApplyResult = withContext(Dispatchers.IO) {
        if (!applySettings) {
            prepared.tempDir?.let { BackupArchive.cleanup(it) }
            return@withContext ApplyResult.Success(changed = 0, background = false, font = false)
        }
        val before = snapshot()
        val oldBg = background.fileForBackup()?.let { f -> File(context.cacheDir, "undo-bg").also { f.copyTo(it, overwrite = true) } }
        val oldFont = font.fileForBackup()?.let { f -> File(context.cacheDir, "undo-font").also { f.copyTo(it, overwrite = true) } }
        var restoredBg = false
        var restoredFont = false
        try {
            val archive = prepared.archive
            archive?.background?.let { if (!background.restoreFrom(it)) error("The background picture in the backup could not be used"); restoredBg = true }
            archive?.font?.let { if (!font.restoreFrom(it)) error("The font in the backup could not be used"); restoredFont = true }

            val values = LinkedHashMap(prepared.validation.valid)
            // A font choice that points to a custom font nobody has must not be restored (it would silently fall back).
            values["fontChoices"]?.let { raw ->
                if (!font.exists()) {
                    var fc = FontChoices.parse(raw as String)
                    com.localplayer.music.data.personalization.FontCategory.entries.forEach { c -> if (fc[c] == FontChoice.CUSTOM) fc = fc.with(c, FontChoice.DEFAULT) }
                    values["fontChoices"] = fc.serialize().orEmpty()
                }
            }
            val expected = HashMap<String, Any>()
            for ((key, value) in values) {
                val def = SettingsSchema.def(key) ?: continue
                if (def.activation && !restoreActivation) continue
                write(key, value)
                expected[key] = if (key == "useMediaStoreScanner") (value as Boolean) && AppSettings.mediaStoreScannerSupported() else value
            }
            val after = snapshot()
            val wrong = expected.filter { (k, v) -> after[k] != v }.keys
            if (wrong.isNotEmpty()) error("Verification failed for: ${wrong.joinToString()}")
            ApplyResult.Success(expected.count { (k, v) -> before[k] != v }, restoredBg, restoredFont)
        } catch (e: Exception) {
            val ok = rollback(before, oldBg, oldFont, restoredBg, restoredFont)
            ApplyResult.Failed(e.message ?: "unknown error", ok)
        } finally {
            oldBg?.delete(); oldFont?.delete()
            prepared.tempDir?.let { BackupArchive.cleanup(it) }
        }
    }

    private suspend fun rollback(before: Map<String, Any>, oldBg: File?, oldFont: File?, bgTouched: Boolean, fontTouched: Boolean): Boolean = try {
        // One setting that fails to go back must not stop the others from being restored.
        var allBack = true
        for ((k, v) in before) {
            try { write(k, v) } catch (e: Exception) { allBack = false }
        }
        if (bgTouched) { if (oldBg != null) background.restoreFrom(oldBg) else background.reset() }
        if (fontTouched) { if (oldFont != null) font.restoreFrom(oldFont) else font.remove() }
        allBack && snapshot() == before
    } catch (e: Exception) {
        false
    }

    fun discard(prepared: PreparedImport) { prepared.tempDir?.let { BackupArchive.cleanup(it) } }
}
