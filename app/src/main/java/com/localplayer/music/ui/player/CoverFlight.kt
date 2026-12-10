/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.localplayer.music.playback.ArtworkRef
import com.localplayer.music.ui.components.ArtworkImage
import com.localplayer.music.ui.theme.SheetMorph
import kotlin.math.roundToInt

/**
 * The cover that "flies" between the mini player and the full-screen player: while the sheet opens or closes, ONE picture
 * moves and grows from the small thumbnail of the mini player to the big cover (and back); the two real covers are
 * hidden for that time. Everything is read in the layout / draw phase, so nothing recomposes per frame.
 */
@Stable
class CoverFlight(private val sheet: PlayerSheetState) {
    /** Off under reduced motion: the covers then just stay where they are. */
    var enabled: Boolean = true

    /** The mini player's thumbnail, in root pixels (measured only while the sheet is closed). */
    var mini by mutableStateOf(Rect.Zero)

    /** The big cover in the open sheet, in root pixels as it is when the sheet is fully open. */
    var big by mutableStateOf(Rect.Zero)

    private var sheetCoords: LayoutCoordinates? = null
    private var coverCoords: LayoutCoordinates? = null

    fun progress(): Float = SheetMorph.progress(sheet.offsetPx.value, sheet.extentPx)

    fun isClosed(): Boolean = sheet.offsetPx.value >= sheet.extentPx - 0.5f

    /** True while a picture is flying: both ends are known and the sheet is somewhere between closed and open. */
    fun active(): Boolean {
        if (!enabled || mini.width <= 0f || big.width <= 0f) return false
        val p = progress()
        return p > 0.001f && p < 0.999f
    }

    /** 0 = at the mini player, 1 = at the big cover: arrives together with the top edge of the sheet. */
    fun t(): Float = SheetMorph.smooth(progress() / SheetMorph.TOP_DONE)

    fun onMiniPositioned(c: LayoutCoordinates) {
        if (isClosed()) mini = Rect(c.positionInRoot(), Size(c.size.width.toFloat(), c.size.height.toFloat()))
    }

    fun onSheetPositioned(c: LayoutCoordinates) {
        sheetCoords = c
        update()
    }

    fun onCoverPositioned(c: LayoutCoordinates) {
        coverCoords = c
        update()
    }

    /** The big cover's place inside the sheet; independent of the sheet's own (animated) movement. */
    private fun update() {
        val s = sheetCoords ?: return
        val c = coverCoords ?: return
        if (!s.isAttached || !c.isAttached) return
        val o = s.localPositionOf(c, Offset.Zero)
        val r = Rect(o, Size(c.size.width.toFloat(), c.size.height.toFloat()))
        if (r != big) big = r
    }
}

/** Hides the real cover (alpha 0) while the flying picture stands in for it. */
fun Modifier.hiddenWhileFlying(flight: CoverFlight?): Modifier =
    if (flight == null) this else this.graphicsLayer { alpha = if (flight.active()) 0f else 1f }

/** The flying picture itself. Drawn above the sheet; touches pass through it. */
@Composable
fun CoverFlightLayer(flight: CoverFlight, artwork: ArtworkRef?, miniCorner: Dp, bigCorner: Dp) {
    if (artwork == null) return
    val density = LocalDensity.current
    val miniCornerPx = with(density) { miniCorner.toPx() }
    val bigCornerPx = with(density) { bigCorner.toPx() }
    Layout(
        content = {
            Box { ArtworkImage(artwork = artwork, size = 320.dp, cornerRadius = 0.dp, modifier = Modifier) }
        },
        modifier = Modifier,
    ) { measurables, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        if (!flight.active()) return@Layout layout(w, h) {}
        val t = flight.t()
        val a = flight.mini
        val b = flight.big
        fun mix(x: Float, y: Float) = x + (y - x) * t
        val width = mix(a.width, b.width).roundToInt().coerceAtLeast(1)
        val height = mix(a.height, b.height).roundToInt().coerceAtLeast(1)
        val left = mix(a.left, b.left).roundToInt()
        val top = mix(a.top, b.top).roundToInt()
        val radius = mix(miniCornerPx, bigCornerPx)
        val placeable = measurables.first().measure(Constraints.fixed(width, height))
        layout(w, h) {
            placeable.placeWithLayer(left, top) {
                shape = RoundedCornerShape(radius)
                clip = true
            }
        }
    }
}
