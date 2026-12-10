/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.welcome

import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.localplayer.music.R
import com.localplayer.music.ui.nav.NavState
import com.localplayer.music.ui.nav.Screen
import kotlinx.coroutines.delay

/**
 * One step of a guided tour. [target] is the key of a [tourTarget] on screen (null = a last step that only shows [text] with an
 * OK button). [label] is the name shown in "Tap X". [screen] is where the user must be for the step (null = the first screen).
 * [action] does what tapping the highlighted spot does: the highlighted button itself is covered by the dark layer.
 */
class TourStep(
    val target: String?,
    val label: Int = 0,
    val text: Int = 0,
    val screen: Screen? = null,
    val action: (NavState) -> Unit = {},
)

/** The running tour and the screen positions reported by the tagged elements. */
class TourState {
    var steps by mutableStateOf<List<TourStep>>(emptyList())
        private set
    var index by mutableIntStateOf(0)
        private set
    /** The tagged elements. Their position is read fresh every frame ([rectOf]), so slides and scrolling never leave a stale spot. */
    private val coords = HashMap<String, LayoutCoordinates>()

    /** Changes every display frame while a tour runs; reading it is what makes [rectOf] follow moving elements. */
    var frame by mutableLongStateOf(0L)

    fun register(key: String, c: LayoutCoordinates) {
        coords[key] = c
    }

    fun unregister(key: String) {
        coords.remove(key)
    }

    fun rectOf(key: String): Rect? {
        frame // subscribe to the frame clock
        val c = coords[key] ?: return null
        return if (c.isAttached) c.boundsInRoot() else null
    }

    val active: Boolean get() = index < steps.size

    fun start(list: List<TourStep>) {
        steps = list
        index = 0
    }

    fun next() {
        if (index + 1 >= steps.size) stop() else index += 1
    }

    fun stop() {
        steps = emptyList()
        index = 0
    }
}

val LocalTour = staticCompositionLocalOf { TourState() }

/** Marks an element as a place a tour can point at. Costs nothing while no tour is running. */
fun Modifier.tourTarget(key: String): Modifier = composed {
    val tour = LocalTour.current
    DisposableEffect(tour, key) { onDispose { tour.unregister(key) } }
    onGloballyPositioned { coords -> tour.register(key, coords) }
}

/**
 * Inside a scrolling settings page: while a tour step points at a row that is (almost) off screen, scrolls the page so
 * the row is in the middle part of the screen. Does nothing when no tour runs.
 */
@Composable
fun TourAutoScroll(scroll: ScrollState) {
    val tour = LocalTour.current
    if (!tour.active) return
    val key = tour.steps[tour.index].target ?: return
    val screenH = LocalWindowInfo.current.containerSize.height.toFloat()
    LaunchedEffect(key) {
        // Looks at the row every frame; when it is near or past an edge, scrolls it to the middle part of the screen.
        while (true) {
            withFrameNanos { }
            val rect = tour.rectOf(key)
            if (rect == null) {
                delay(100)
                continue
            }
            val margin = screenH * 0.22f
            if (rect.top < margin || rect.bottom > screenH - margin) {
                scroll.animateScrollBy(rect.center.y - screenH * 0.45f)
            } else {
                delay(120)
            }
        }
    }
}

/** The dark layer with a lit hole at the spot to tap, and the instruction. Draws nothing while no tour runs. */
@Composable
fun TourOverlay(tour: TourState, nav: NavState) {
    if (!tour.active) return
    val step = tour.steps[tour.index]
    val here = if (step.screen == null) nav.stack.size == 1 else nav.current == step.screen
    // The user wandered off the tour's path: end it quietly (a moment of grace for the screen slide).
    LaunchedEffect(tour.index, here) {
        if (!here) {
            delay(1800)
            tour.stop()
        }
    }
    // System back ends the tour instead of being swallowed.
    androidx.activity.compose.BackHandler(enabled = true) { tour.stop() }
    if (!here) return
    if (step.target == null) {
        TourFinalCard(step, onOk = { tour.stop() })
        return
    }
    // The frame clock runs only while a tour is shown.
    LaunchedEffect(Unit) {
        while (true) withFrameNanos { tour.frame = it }
    }
    val rect = tour.rectOf(step.target) ?: return
    val density = LocalDensity.current
    val pad = with(density) { 8.dp.toPx() }
    val hole = Rect(rect.left - pad, rect.top - pad, rect.right + pad, rect.bottom + pad)
    val round = hole.width <= hole.height * 1.3f
    val pulse by rememberInfiniteTransition(label = "tour").animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse",
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .pointerInput(hole, step) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        down.consume()
                        val inside = hole.contains(down.position)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        if (inside) {
                            step.action(nav)
                            tour.next()
                        } else {
                            // A tap anywhere else leaves the tour (and the interface works normally again).
                            tour.stop()
                        }
                    }
                },
        ) {
            drawRect(Color.Black.copy(alpha = 0.78f))
            if (round) {
                val radius = maxOf(hole.width, hole.height) / 2f
                drawCircle(Color.Transparent, radius, hole.center, blendMode = BlendMode.Clear)
                drawCircle(Color.White.copy(alpha = pulse), radius, hole.center, style = Stroke(width = 3.dp.toPx()))
            } else {
                val corner = CornerRadius(28.dp.toPx())
                drawRoundRect(Color.Transparent, hole.topLeft, Size(hole.width, hole.height), corner, blendMode = BlendMode.Clear)
                drawRoundRect(Color.White.copy(alpha = pulse), hole.topLeft, Size(hole.width, hole.height), corner, style = Stroke(width = 3.dp.toPx()))
            }
        }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val below = hole.center.y < screenHeightPx / 2f
        val gap = 20.dp
        val textPad = if (below) {
            Modifier.padding(top = with(density) { hole.bottom.toDp() } + gap, start = 24.dp, end = 24.dp)
        } else {
            Modifier.padding(bottom = with(density) { (screenHeightPx - hole.top).toDp() } + gap, start = 24.dp, end = 24.dp)
        }
        Box(
            Modifier.fillMaxSize().then(textPad),
            contentAlignment = if (below) androidx.compose.ui.Alignment.TopCenter else androidx.compose.ui.Alignment.BottomCenter,
        ) {
            TourCard(
                text = stringResource(R.string.tour_tap, stringResource(step.label)),
                onSkip = { tour.stop() },
            )
        }
    }
}

@Composable
private fun TourCard(text: String, onSkip: () -> Unit, okLabel: String? = null, onOk: (() -> Unit)? = null) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer, shadowElevation = 6.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (okLabel == null) {
                    TextButton(onClick = onSkip) { Text(stringResource(R.string.tour_skip)) }
                } else {
                    TextButton(onClick = onOk ?: onSkip) { Text(okLabel) }
                }
            }
        }
    }
}

@Composable
private fun TourFinalCard(step: TourStep, onOk: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = androidx.compose.ui.Alignment.BottomCenter,
    ) {
        TourCard(
            text = stringResource(step.text),
            onSkip = onOk,
            okLabel = stringResource(R.string.welcome_got_it),
            onOk = onOk,
        )
    }
}

/** The tours the welcome guide can start, keyed by the guide line. Every one starts on the first screen. */
object WelcomeTours {
    private fun settingsPill() = TourStep(
        target = "settings", label = R.string.settings, screen = null,
        action = { it.push(Screen.Settings) },
    )

    private fun row(title: Int, from: Screen, to: Screen) = TourStep(
        target = "row:$title", label = title, screen = from, action = { it.push(to) },
    )

    private fun last(text: Int, at: Screen) = TourStep(target = null, text = text, screen = at)

    val all: Map<String, List<TourStep>> = mapOf(
        "shuffle" to listOf(
            settingsPill(),
            row(R.string.settings_navigation, Screen.Settings, Screen.SettingsNavigation),
            row(R.string.settings_action_row, Screen.SettingsNavigation, Screen.SettingsActionRow),
            last(R.string.tour_end_shuffle, Screen.SettingsActionRow),
        ),
        "back" to listOf(
            settingsPill(),
            row(R.string.settings_navigation, Screen.Settings, Screen.SettingsNavigation),
            row(R.string.settings_back_button, Screen.SettingsNavigation, Screen.SettingsBackButton),
            last(R.string.tour_end_back, Screen.SettingsBackButton),
        ),
        "queue" to listOf(
            settingsPill(),
            row(R.string.settings_navigation, Screen.Settings, Screen.SettingsNavigation),
            row(R.string.settings_gestures, Screen.SettingsNavigation, Screen.SettingsGestures),
            last(R.string.tour_end_queue, Screen.SettingsGestures),
        ),
        "blur" to listOf(
            settingsPill(),
            row(R.string.settings_appearance, Screen.Settings, Screen.SettingsAppearance),
            row(R.string.settings_theme_background, Screen.SettingsAppearance, Screen.SettingsTheme),
            last(R.string.tour_end_blur, Screen.SettingsTheme),
        ),
        "lyricsplayer" to listOf(
            settingsPill(),
            row(R.string.settings_lyrics, Screen.Settings, Screen.SettingsLyrics),
            last(R.string.tour_end_lyricsplayer, Screen.SettingsLyrics),
        ),
        "filechip" to listOf(
            settingsPill(),
            row(R.string.settings_appearance, Screen.Settings, Screen.SettingsAppearance),
            row(R.string.settings_np_screen, Screen.SettingsAppearance, Screen.SettingsNowPlaying),
            last(R.string.tour_end_filechip, Screen.SettingsNowPlaying),
        ),
        "lyricstools" to listOf(
            settingsPill(),
            row(R.string.settings_lyrics, Screen.Settings, Screen.SettingsLyrics),
            last(R.string.tour_end_lyrics, Screen.SettingsLyrics),
        ),
        "keep" to listOf(
            settingsPill(),
            row(R.string.settings_audio, Screen.Settings, Screen.SettingsAudio),
            row(R.string.playback_title, Screen.SettingsAudio, Screen.SettingsPlayback),
            last(R.string.tour_end_keep, Screen.SettingsPlayback),
        ),
        "rg" to listOf(
            settingsPill(),
            row(R.string.settings_audio, Screen.Settings, Screen.SettingsAudio),
            row(R.string.rg_title, Screen.SettingsAudio, Screen.SettingsReplayGain),
            last(R.string.tour_end_rg, Screen.SettingsReplayGain),
        ),
        "folder" to listOf(
            settingsPill(),
            row(R.string.settings_library, Screen.Settings, Screen.SettingsLibrary),
            row(R.string.library_folders, Screen.SettingsLibrary, Screen.LibraryFolders),
            last(R.string.tour_end_folder, Screen.LibraryFolders),
        ),
        "updates" to listOf(
            settingsPill(),
            row(R.string.settings_about, Screen.Settings, Screen.SettingsAbout),
            last(R.string.tour_end_updates, Screen.SettingsAbout),
        ),
    )
}
