/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localplayer.music.LocalPlayerApp
import com.localplayer.music.R
import com.localplayer.music.data.personalization.ColorMath
import com.localplayer.music.data.personalization.ControlColorGroup
import com.localplayer.music.data.personalization.FontCategory
import com.localplayer.music.data.personalization.FontChoice
import com.localplayer.music.data.personalization.PureMode
import com.localplayer.music.ui.LibraryViewModel
import com.localplayer.music.ui.components.AppIcons
import com.localplayer.music.ui.components.SettingsCustomRow
import com.localplayer.music.ui.components.SettingsGroup
import com.localplayer.music.ui.components.SettingsLinkRow
import com.localplayer.music.ui.components.SettingsRadioRow
import com.localplayer.music.ui.components.SettingsScaffold
import com.localplayer.music.ui.components.SettingsSliderRow
import com.localplayer.music.ui.components.SettingsSwitchRow
import com.localplayer.music.ui.nav.NavState
import com.localplayer.music.ui.theme.AppColors
import com.localplayer.music.ui.theme.AppFonts
import com.localplayer.music.ui.theme.onColorFor
import com.localplayer.music.data.artwork.ArtworkBlur
import kotlin.math.roundToInt
import java.util.Locale
import com.localplayer.music.ui.components.SettingsNote

// ---------------------------------------------------------------- Colors

/** Appearance > Theme and background: light / dark, pure black / white, dynamic colours, the cover as the background of the app, and the background picture. */
@Composable
fun ThemeBackgroundScreen(nav: NavState, viewModel: LibraryViewModel) {
    val settings = viewModel.settings
    val themeMode by settings.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by settings.dynamicColor.collectAsStateWithLifecycle()
    val artworkColors by settings.artworkColors.collectAsStateWithLifecycle()
    val appCoverTheme by settings.appCoverTheme.collectAsStateWithLifecycle()
    val artworkBlur by settings.artworkBlur.collectAsStateWithLifecycle()
    val blurEverywhere by settings.blurEverywhere.collectAsStateWithLifecycle()
    val blurStrength by settings.blurStrength.collectAsStateWithLifecycle()
    val backgroundVersion by settings.backgroundVersion.collectAsStateWithLifecycle()
    val backgroundDim by settings.backgroundDim.collectAsStateWithLifecycle()
    val pureMode by settings.pureMode.collectAsStateWithLifecycle()
    val lightSoftness by settings.lightSoftness.collectAsStateWithLifecycle()
    val container = (LocalContext.current.applicationContext as LocalPlayerApp).container
    val background by produceState<ImageBitmap?>(initialValue = null, backgroundVersion) {
        value = if (backgroundVersion == 0L) null else container.background.load()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setBackground(uri)
    }

    SettingsScaffold(title = stringResource(R.string.settings_theme_background), onBack = { nav.pop() }) {
        val pureOn = pureMode.isOn
        SettingsGroup(title = stringResource(R.string.settings_theme), note = if (pureOn) stringResource(R.string.theme_forced_by_pure) else null) {
            com.localplayer.music.data.ThemeMode.entries.forEach { mode ->
                item {
                    SettingsRadioRow(
                        title = stringResource(
                            when (mode) {
                                com.localplayer.music.data.ThemeMode.SYSTEM -> R.string.theme_system
                                com.localplayer.music.data.ThemeMode.LIGHT -> R.string.theme_light
                                com.localplayer.music.data.ThemeMode.DARK -> R.string.theme_dark
                            },
                        ),
                        selected = themeMode == mode,
                        enabled = !pureOn,
                        onClick = { viewModel.setThemeMode(mode) },
                    )
                }
            }
        }
        // Light theme brightness: a softer grey instead of the pure white that glares.
        SettingsGroup(title = stringResource(R.string.light_softness_title), note = stringResource(R.string.light_softness_note)) {
            com.localplayer.music.data.personalization.LightSoftness.entries.forEach { level ->
                item {
                    SettingsRadioRow(
                        stringResource(
                            when (level) {
                                com.localplayer.music.data.personalization.LightSoftness.NORMAL -> R.string.light_softness_normal
                                com.localplayer.music.data.personalization.LightSoftness.SOFT -> R.string.light_softness_soft
                                com.localplayer.music.data.personalization.LightSoftness.DIM -> R.string.light_softness_dim
                            },
                        ),
                        lightSoftness == level,
                        { viewModel.settings.setLightSoftness(level) },
                        enabled = !pureOn,
                    )
                }
            }
        }
        // Pure black / pure white: no colour at all; background one uniform colour, every button the exact opposite.
        SettingsGroup(
            title = stringResource(R.string.pure_mode_title),
            note = if (pureOn) stringResource(R.string.pure_mode_active_note) else stringResource(R.string.pure_mode_note),
        ) {
            PureMode.entries.forEach { mode ->
                item {
                    SettingsRadioRow(
                        stringResource(
                            when (mode) {
                                PureMode.OFF -> R.string.pure_off
                                PureMode.BLACK -> R.string.pure_black
                                PureMode.WHITE -> R.string.pure_white
                            },
                        ),
                        pureMode == mode,
                        { viewModel.setPureMode(mode) },
                    )
                }
            }
        }

        SettingsGroup {
            item {
                SettingsSwitchRow(
                    stringResource(R.string.settings_dynamic_color), dynamicColor, viewModel::setDynamicColor,
                    enabled = !pureOn,
                )
            }
        }

        // Background made from the album art: exactly one choice. Only the chosen one runs; the others are not
        // even read (no colour is extracted for the blurred cover, no picture is blurred for the colours).
        SettingsGroup(title = stringResource(R.string.artwork_bg_title), note = stringResource(R.string.artwork_bg_note)) {
            item {
                SettingsRadioRow(
                    stringResource(R.string.artwork_bg_off), !artworkColors && !artworkBlur,
                    { viewModel.setArtworkStyle(colors = false, blur = false) }, enabled = !pureOn,
                )
            }
            item {
                SettingsRadioRow(
                    stringResource(R.string.artwork_bg_color), artworkColors,
                    { viewModel.setArtworkStyle(colors = true, blur = false) }, enabled = !pureOn,
                )
            }
            item {
                SettingsRadioRow(
                    stringResource(R.string.artwork_bg_blur), artworkBlur,
                    { viewModel.setArtworkStyle(colors = false, blur = true) }, enabled = !pureOn,
                )
            }
            if (artworkBlur && !pureOn) {
                item {
                    SettingsSliderRow(
                        title = stringResource(R.string.artwork_blur_strength),
                        valueText = "$blurStrength / ${ArtworkBlur.MAX_LEVEL}",
                        value = blurStrength.toFloat(),
                        onChange = { viewModel.setBlurStrength(it.roundToInt()) },
                        range = ArtworkBlur.MIN_LEVEL.toFloat()..ArtworkBlur.MAX_LEVEL.toFloat(),
                        steps = ArtworkBlur.MAX_LEVEL - ArtworkBlur.MIN_LEVEL - 1,
                        note = stringResource(R.string.artwork_blur_strength_note),
                    )
                }
            }
            item {
                SettingsSwitchRow(
                    stringResource(R.string.artwork_bg_blur_everywhere), blurEverywhere, viewModel::setBlurEverywhere,
                    enabled = artworkBlur && !pureOn,
                )
            }
        }

        // Opt-in: the accent of the cover builds the colours of the whole app (queue, buttons, home...).
        SettingsGroup {
            item {
                SettingsSwitchRow(
                    stringResource(R.string.app_cover_theme), appCoverTheme, settings::setAppCoverTheme,
                    note = stringResource(R.string.app_cover_theme_note), enabled = !pureOn,
                )
            }
        }

        // Background picture (unchanged behaviour, moved here from the main settings list).
        SettingsGroup(title = stringResource(R.string.settings_background)) {
            item {
                SettingsCustomRow {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            val image = background
                            if (image != null) {
                                Image(bitmap = image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = backgroundDim)))
                            } else {
                                Text(
                                    stringResource(R.string.background_none),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                            IconButton(
                                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                            ) { Icon(AppIcons.Add, contentDescription = stringResource(R.string.background_add)) }
                        }
                    }
                }
            }
            if (backgroundVersion != 0L) {
                item {
                    SettingsSliderRow(
                        title = stringResource(R.string.background_dim),
                        valueText = "${(backgroundDim * 100).toInt()}%",
                        value = backgroundDim,
                        onChange = viewModel::setBackgroundDim,
                    )
                }
                item {
                    SettingsLinkRow(stringResource(R.string.background_reset), onClick = viewModel::resetBackground)
                }
            }
        }
    }
}

/** Appearance > Now Playing: the cover, the player buttons, the action buttons, the progress bar and the layout of the playing screen. */
@Composable
fun NowPlayingSettingsScreen(nav: NavState, viewModel: LibraryViewModel) {
    val settings = viewModel.settings
    SettingsScaffold(title = stringResource(R.string.settings_np_screen), onBack = { nav.pop() }) {
        val playerButtonBg by settings.playerButtonBg.collectAsStateWithLifecycle()
        val simpleButtons by settings.simpleButtons.collectAsStateWithLifecycle()
        val progressColor by settings.progressColor.collectAsStateWithLifecycle()
        val progressArtMix by settings.progressArtMix.collectAsStateWithLifecycle()
        var editingProgress by remember { mutableStateOf(false) }
        val npCoverShape by settings.npCoverShape.collectAsStateWithLifecycle()
        val simplePlayColor by settings.simplePlayColor.collectAsStateWithLifecycle()
        val simplePlayArtMix by settings.simplePlayArtMix.collectAsStateWithLifecycle()
        val miniCoverButtons by settings.miniCoverButtons.collectAsStateWithLifecycle()
        val simplePillLayout by settings.simplePillLayout.collectAsStateWithLifecycle()
        var editingPlay by remember { mutableStateOf(false) }
        val npCoverCorner by settings.npCoverCorner.collectAsStateWithLifecycle()
        SettingsGroup(title = stringResource(R.string.np_cover_title), note = stringResource(R.string.np_cover_note)) {
            item {
                SettingsCustomRow {
                    // Live preview: same proportions as the real cover (the real one is about twice this size).
                    val previewCorner = if (npCoverShape == com.localplayer.music.data.personalization.NpCoverShape.SQUARE) 0f else npCoverCorner / 2f
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(180.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(previewCorner.dp))
                                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                AppIcons.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(72.dp),
                            )
                        }
                    }
                }
            }
            item {
                SettingsSliderRow(
                    title = stringResource(R.string.np_cover_corner),
                    valueText = if (npCoverShape == com.localplayer.music.data.personalization.NpCoverShape.SQUARE) "0 dp" else "$npCoverCorner dp",
                    value = npCoverCorner.toFloat(),
                    onChange = { if (npCoverShape != com.localplayer.music.data.personalization.NpCoverShape.SQUARE) settings.setNpCoverCorner(it.toInt()) },
                    range = 0f..com.localplayer.music.data.AppSettings.MAX_NP_COVER_CORNER.toFloat(),
                )
            }
            com.localplayer.music.data.personalization.NpCoverShape.entries.forEach { option ->
                item {
                    SettingsRadioRow(
                        stringResource(
                            when (option) {
                                com.localplayer.music.data.personalization.NpCoverShape.DEFAULT -> R.string.np_cover_default
                                com.localplayer.music.data.personalization.NpCoverShape.SQUARE -> R.string.np_cover_square
                            },
                        ),
                        npCoverShape == option,
                        { settings.setNpCoverShape(option) },
                    )
                }
            }
        }

        SettingsGroup(title = stringResource(R.string.player_buttons_title), note = stringResource(R.string.player_buttons_note)) {
            item {
                SettingsSwitchRow(
                    stringResource(R.string.simple_buttons),
                    simpleButtons,
                    settings::setSimpleButtons,
                    note = stringResource(R.string.simple_buttons_note),
                )
            }
            item {
                SettingsLinkRow(
                    title = stringResource(R.string.simple_play_color),
                    summary = simplePlayColor?.let { ColorMath.toHex(it) } ?: stringResource(R.string.color_default),
                    enabled = simpleButtons,
                    onClick = { editingPlay = true },
                    trailing = { Swatch(simplePlayColor?.let { Color(it) }, 32.dp) },
                )
            }
            item {
                SettingsSwitchRow(
                    stringResource(R.string.simple_play_art_mix),
                    simplePlayArtMix,
                    settings::setSimplePlayArtMix,
                    note = stringResource(R.string.simple_play_art_mix_note),
                )
            }
            item {
                SettingsSwitchRow(
                    stringResource(R.string.mini_cover_buttons),
                    miniCoverButtons,
                    settings::setMiniCoverButtons,
                    info = stringResource(R.string.mini_cover_buttons_info),
                )
            }
            item {
                // Only the capsule (Shuffle / Repeat / Sleep timer / Lyrics) follows this; Previous / Play / Next do not.
                SettingsSliderRow(
                    title = stringResource(R.string.player_buttons_bg),
                    valueText = "${(playerButtonBg * 100).toInt()}%",
                    value = playerButtonBg,
                    onChange = { settings.setPlayerButtonBg(it) },
                )
            }
        }

        val pillStyle by settings.pillStyle.collectAsStateWithLifecycle()
        SettingsGroup(title = stringResource(R.string.pill_style_title)) {
            com.localplayer.music.data.personalization.PillStyle.entries.forEach { option ->
                item {
                    SettingsRadioRow(
                        stringResource(
                            when (option) {
                                com.localplayer.music.data.personalization.PillStyle.CAPSULE -> R.string.pill_style_capsule
                                com.localplayer.music.data.personalization.PillStyle.ICONS -> R.string.pill_style_icons
                                com.localplayer.music.data.personalization.PillStyle.GLASS -> R.string.pill_style_glass
                                com.localplayer.music.data.personalization.PillStyle.SMALL -> R.string.pill_style_small
                            },
                        ),
                        pillStyle == option,
                        { settings.setPillStyle(option) },
                    )
                }
            }
        }

        SettingsGroup(title = stringResource(R.string.simple_pill_title), note = stringResource(R.string.simple_pill_note)) {
            com.localplayer.music.data.personalization.SimplePillLayout.entries.forEach { option ->
                item {
                    SettingsRadioRow(
                        stringResource(
                            when (option) {
                                com.localplayer.music.data.personalization.SimplePillLayout.CAPSULE -> R.string.simple_pill_capsule
                                com.localplayer.music.data.personalization.SimplePillLayout.RIGHT -> R.string.simple_pill_right
                                com.localplayer.music.data.personalization.SimplePillLayout.LEFT -> R.string.simple_pill_left
                            },
                        ),
                        simplePillLayout == option,
                        { settings.setSimplePillLayout(option) },
                        enabled = simpleButtons,
                    )
                }
            }
        }

        SettingsGroup(title = stringResource(R.string.progress_title), note = stringResource(R.string.progress_note)) {
            item {
                SettingsLinkRow(
                    title = stringResource(R.string.progress_color),
                    summary = progressColor?.let { ColorMath.toHex(it) } ?: stringResource(R.string.color_default),
                    onClick = { editingProgress = true },
                    trailing = { Swatch(progressColor?.let { Color(it) }, 32.dp) },
                )
            }
            item {
                SettingsSwitchRow(
                    stringResource(R.string.progress_art_mix),
                    progressArtMix,
                    settings::setProgressArtMix,
                    note = stringResource(R.string.progress_art_mix_note),
                )
            }
        }

        val npHideCast by settings.npHideCast.collectAsStateWithLifecycle()
        val npHideCollapse by settings.npHideCollapse.collectAsStateWithLifecycle()
        val npSubtleHeart by settings.npSubtleHeart.collectAsStateWithLifecycle()
        val npHideChip by settings.hideFileInfoChip.collectAsStateWithLifecycle()
        SettingsGroup(title = stringResource(R.string.np_layout_title), note = stringResource(R.string.np_layout_note)) {
            item { SettingsSwitchRow(stringResource(R.string.np_hide_cast), npHideCast, settings::setNpHideCast) }
            item { SettingsSwitchRow(stringResource(R.string.np_hide_collapse), npHideCollapse, settings::setNpHideCollapse) }
            item { SettingsSwitchRow(stringResource(R.string.np_subtle_heart), npSubtleHeart, settings::setNpSubtleHeart) }
            item { SettingsSwitchRow(stringResource(R.string.hide_file_chip), npHideChip, settings::setHideFileInfoChip) }
        }

        if (editingProgress) {
            ColorPickerDialog(
                group = ControlColorGroup.PLAY_PAUSE,
                initial = progressColor,
                label = R.string.progress_color,
                onApply = { settings.setProgressColor(it); editingProgress = false },
                onDismiss = { editingProgress = false },
            )
        }

        if (editingPlay) {
            ColorPickerDialog(
                group = ControlColorGroup.PLAY_PAUSE,
                initial = simplePlayColor,
                onApply = { settings.setSimplePlayColor(it); editingPlay = false },
                onDismiss = { editingPlay = false },
            )
        }

    }
}

@Composable
fun ColorsScreen(nav: NavState, viewModel: LibraryViewModel) {
    val settings = viewModel.settings
    val controlColors by settings.controlColors.collectAsStateWithLifecycle()
    val simpleButtons by settings.simpleButtons.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ControlColorGroup?>(null) }

    SettingsScaffold(title = stringResource(R.string.settings_colors), onBack = { nav.pop() }) {
        SettingsGroup(title = stringResource(R.string.colors_buttons_title), note = stringResource(R.string.colors_buttons_note)) {
            ControlColorGroup.entries.forEach { group ->
                item {
                    val saved = controlColors[group]
                    val name = stringResource(groupLabel(group))
                    SettingsLinkRow(
                        title = name,
                        summary = saved?.let { ColorMath.toHex(it) } ?: stringResource(R.string.color_default),
                        enabled = !simpleButtons,
                        onClick = { editing = group },
                        trailing = { Swatch(saved?.let { Color(it) }, 32.dp) },
                    )
                }
            }
            // The one colour no setting can change.
            item {
                SettingsCustomRow {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.color_favorite_fixed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(AppIcons.Heart, contentDescription = null, tint = AppColors.FavoriteRed, modifier = Modifier.size(32.dp))
                    }
                }
            }
            item {
                SettingsLinkRow(
                    stringResource(R.string.color_reset_all),
                    onClick = viewModel::resetControlColors,
                    enabled = !controlColors.isEmpty && !simpleButtons,
                )
            }
        }
    }

    editing?.let { group ->
        ColorPickerDialog(
            group = group,
            initial = controlColors[group],
            onApply = {
                viewModel.setControlColor(group, it)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

private fun groupLabel(group: ControlColorGroup): Int = when (group) {
    ControlColorGroup.PLAY_PAUSE -> R.string.color_group_play_pause
    ControlColorGroup.PREV_NEXT -> R.string.color_group_prev_next
    ControlColorGroup.PLAYBACK_OPTIONS -> R.string.color_group_playback_options
    ControlColorGroup.NOW_PLAYING_TEXT -> R.string.color_group_now_playing_text
    ControlColorGroup.NAVIGATION -> R.string.color_group_navigation
}

/** A round colour sample; null shows an empty ring (= default colour). */
@Composable
private fun Swatch(color: Color?, size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(size).clip(CircleShape)
            .then(if (color != null) Modifier.background(color) else Modifier)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
}

private val PresetColors = listOf(
    0xFF1E88E5, 0xFF3949AB, 0xFF8E24AA, 0xFFD81B60, 0xFFE53935, 0xFFFB8C00,
    0xFFFDD835, 0xFF43A047, 0xFF00ACC1, 0xFFFFFFFF, 0xFF9E9E9E, 0xFF000000,
).map { it.toInt() }

/** Where the controls of a group are drawn, so the preview and the contrast check use the right background. */
@Composable
private fun previewBackground(group: ControlColorGroup): Color = when (group) {
    ControlColorGroup.PLAYBACK_OPTIONS -> MaterialTheme.colorScheme.surfaceContainerHigh
    ControlColorGroup.NAVIGATION -> MaterialTheme.colorScheme.surfaceContainer
    else -> MaterialTheme.colorScheme.surface
}

/**
 * Colour picker for one button group: hue / saturation / brightness sliders, a row of ready colours, exact HEX
 * entry and a preview on the real background. Nothing is saved until "Apply".
 */
@Composable
private fun ColorPickerDialog(
    group: ControlColorGroup,
    initial: Int?,
    onApply: (Int?) -> Unit,
    onDismiss: () -> Unit,
    label: Int? = null,
) {
    val start = initial ?: PresetColors[0]
    val startHsv = remember { ColorMath.argbToHsv(start) }
    var hue by remember { mutableFloatStateOf(startHsv[0]) }
    var sat by remember { mutableFloatStateOf(startHsv[1]) }
    var value by remember { mutableFloatStateOf(startHsv[2]) }
    var hexText by remember { mutableStateOf(ColorMath.toHex(start)) }
    val current = ColorMath.hsvToArgb(hue, sat, value)
    val background = previewBackground(group)
    val bg = background.toArgb()
    val effective = ColorMath.ensureContrast(current, bg, group.minContrast)
    val ratio = ColorMath.contrast(current, bg)
    val name = stringResource(label ?: groupLabel(group))

    fun setFrom(argb: Int, updateHex: Boolean) {
        val hsv = ColorMath.argbToHsv(argb)
        hue = hsv[0]; sat = hsv[1]; value = hsv[2]
        if (updateHex) hexText = ColorMath.toHex(argb)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.color_pick_title, name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Preview on the real background.
                Text(stringResource(R.string.color_preview), style = MaterialTheme.typography.labelLarge)
                Box(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(background).padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) { GroupPreview(group, Color(effective)) }

                Text(
                    if (effective == current) {
                        stringResource(R.string.color_contrast_ok, String.format(Locale.US, "%.1f", ratio))
                    } else {
                        stringResource(
                            R.string.color_contrast_adjusted,
                            String.format(Locale.US, "%.1f", ratio),
                            ColorMath.toHex(effective),
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (effective == current) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )

                // Ready colours.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PresetColors.take(6).forEach { PresetSwatch(it, current == it) { setFrom(it, true) } }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PresetColors.drop(6).forEach { PresetSwatch(it, current == it) { setFrom(it, true) } }
                }

                GradientSlider(
                    label = stringResource(R.string.color_hue),
                    value = hue,
                    range = 0f..360f,
                    brush = Brush.horizontalGradient((0..6).map { Color(ColorMath.hsvToArgb(it * 60f, 1f, 1f)) }),
                    onChange = { hue = it; hexText = ColorMath.toHex(ColorMath.hsvToArgb(it, sat, value)) },
                )
                GradientSlider(
                    label = stringResource(R.string.color_saturation),
                    value = sat,
                    range = 0f..1f,
                    brush = Brush.horizontalGradient(listOf(Color(ColorMath.hsvToArgb(hue, 0f, value)), Color(ColorMath.hsvToArgb(hue, 1f, value)))),
                    onChange = { sat = it; hexText = ColorMath.toHex(ColorMath.hsvToArgb(hue, it, value)) },
                )
                GradientSlider(
                    label = stringResource(R.string.color_brightness),
                    value = value,
                    range = 0f..1f,
                    brush = Brush.horizontalGradient(listOf(Color.Black, Color(ColorMath.hsvToArgb(hue, sat, 1f)))),
                    onChange = { value = it; hexText = ColorMath.toHex(ColorMath.hsvToArgb(hue, sat, it)) },
                )

                val parsed = ColorMath.parseHex(hexText)
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { text ->
                        hexText = text.take(7)
                        ColorMath.parseHex(hexText)?.let { setFrom(it, false) }
                    },
                    singleLine = true,
                    isError = parsed == null,
                    label = { Text(stringResource(R.string.color_hex)) },
                    supportingText = { if (parsed == null) Text(stringResource(R.string.color_hex_invalid)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(current) }, enabled = ColorMath.parseHex(hexText) != null) {
                Text(stringResource(R.string.color_apply))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onApply(null) }) { Text(stringResource(R.string.color_reset_group)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

@Composable
private fun PresetSwatch(argb: Int, selected: Boolean, onClick: () -> Unit) {
    val hex = ColorMath.toHex(argb)
    val description = stringResource(R.string.color_swatch_cd, hex)
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Color(argb))
            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    )
}

@Composable
private fun GradientSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, brush: Brush, onChange: (Float) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(brush))
            Slider(
                value = value,
                onValueChange = onChange,
                valueRange = range,
                colors = SliderDefaults.colors(activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            )
        }
    }
}

/** A small sample of the controls the group colours. */
@Composable
private fun GroupPreview(group: ControlColorGroup, color: Color) {
    when (group) {
        ControlColorGroup.PLAY_PAUSE -> FilledIconButton(
            onClick = {},
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = color, contentColor = onColorFor(color)),
            modifier = Modifier.size(64.dp),
        ) { Icon(AppIcons.Play, contentDescription = null, modifier = Modifier.size(36.dp)) }

        ControlColorGroup.PREV_NEXT -> Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Icon(AppIcons.SkipPrevious, contentDescription = null, tint = color, modifier = Modifier.size(36.dp))
            Icon(AppIcons.SkipNext, contentDescription = null, tint = color, modifier = Modifier.size(36.dp))
        }

        ControlColorGroup.PLAYBACK_OPTIONS -> Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Icon(AppIcons.Shuffle, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
            Icon(AppIcons.Repeat, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
            Icon(AppIcons.Timer, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
            Icon(AppIcons.Lyrics, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
        }

        ControlColorGroup.NOW_PLAYING_TEXT -> Text(
            "Αγαπημένο τραγούδι · Artist · 2:49",
            style = MaterialTheme.typography.bodyLarge,
            color = color,
        )

        ControlColorGroup.NAVIGATION -> Box(
            Modifier.clip(CircleShape).background(color).padding(horizontal = 20.dp, vertical = 10.dp),
        ) { Text("Songs", style = MaterialTheme.typography.labelLarge, color = onColorFor(color)) }
    }
}

// ---------------------------------------------------------------- Fonts

@Composable
fun FontsScreen(nav: NavState, viewModel: LibraryViewModel) {
    val settings = viewModel.settings
    val choices by settings.fontChoices.collectAsStateWithLifecycle()
    val customVersion by settings.customFontVersion.collectAsStateWithLifecycle()
    val container = (LocalContext.current.applicationContext as LocalPlayerApp).container
    val customFile = container.customFont.file
    val hasCustom = customVersion != 0L && container.customFont.exists()
    var editing by remember { mutableStateOf<FontCategory?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importCustomFont(uri)
    }

    SettingsScaffold(title = stringResource(R.string.settings_fonts), onBack = { nav.pop() }) {
        SettingsGroup(note = stringResource(R.string.fonts_note)) {
            FontCategory.entries.forEach { category ->
                item {
                    val choice = choices[category]
                    val family = remember(choice, customVersion) { AppFonts.familyFor(choice, customFile) }
                    val name = stringResource(categoryLabel(category))
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 72.dp)
                            .clickable(role = Role.Button, onClickLabel = name) { editing = category }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text(
                                stringResource(choiceLabel(choice)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            stringResource(R.string.font_sample),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = family ?: FontFamily.Default),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            item {
                SettingsLinkRow(stringResource(R.string.font_reset_all), onClick = viewModel::resetFonts, enabled = !choices.isEmpty)
            }
        }

        SettingsGroup(title = stringResource(R.string.font_custom_title), note = stringResource(R.string.font_dot_note)) {
            item {
                SettingsCustomRow {
                    Text(
                        stringResource(R.string.font_custom_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.font_import))
                    }
                }
            }
            if (hasCustom) {
                item { SettingsLinkRow(stringResource(R.string.font_remove), onClick = viewModel::removeCustomFont) }
            }
        }
        SettingsNote(stringResource(R.string.font_licenses))
    }

    editing?.let { category ->
        FontPickerDialog(
            category = category,
            current = choices[category],
            hasCustom = hasCustom,
            customFile = customFile,
            onApply = {
                viewModel.setFont(category, it)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

internal fun categoryLabel(category: FontCategory): Int = when (category) {
    FontCategory.SONG_TITLE -> R.string.font_category_song_title
    FontCategory.ARTIST -> R.string.font_category_artist
    FontCategory.ALBUM_GENRE -> R.string.font_category_album_genre
    FontCategory.HEADING -> R.string.font_category_heading
    FontCategory.GENERAL -> R.string.font_category_general
    FontCategory.LYRICS -> R.string.font_category_lyrics
}

internal fun choiceLabel(choice: FontChoice): Int = when (choice) {
    FontChoice.DEFAULT -> R.string.font_default
    FontChoice.LIGHT -> R.string.font_light
    FontChoice.MEDIUM -> R.string.font_medium
    FontChoice.BLACK -> R.string.font_black
    FontChoice.CONDENSED -> R.string.font_condensed
    FontChoice.SERIF -> R.string.font_serif
    FontChoice.MONOSPACE -> R.string.font_monospace
    FontChoice.DOT_MATRIX -> R.string.font_dot_matrix
    FontChoice.CUSTOM -> R.string.font_custom
}

/** Every option is shown in its own font (live preview); nothing is saved until "Apply". */
@Composable
internal fun FontPickerDialog(
    category: FontCategory,
    current: FontChoice,
    hasCustom: Boolean,
    customFile: java.io.File,
    onApply: (FontChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf(current) }
    val options = FontChoice.entries.filter { it != FontChoice.CUSTOM || hasCustom }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.font_pick_title, stringResource(categoryLabel(category)))) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { option ->
                    val family = remember(option) { AppFonts.familyFor(option, customFile) }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .selectable(selected = selected == option, role = Role.RadioButton, onClick = { selected = option }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == option, onClick = null)
                        Column(Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp)) {
                            Text(stringResource(choiceLabel(option)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                stringResource(R.string.font_sample),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = family ?: FontFamily.Default),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(selected) }) { Text(stringResource(R.string.color_apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
