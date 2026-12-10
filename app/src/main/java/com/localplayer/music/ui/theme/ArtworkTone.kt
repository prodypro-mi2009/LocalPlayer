/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.ui.theme

import androidx.core.graphics.scale
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.localplayer.music.LocalPlayerApp
import com.localplayer.music.data.personalization.ColorMath
import com.localplayer.music.playback.ArtworkRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * The colour of the current artwork as ONE tone ("the seed"); the screens derive their tonal background from it.
 * It is a MIX of all the colours of the picture, like paint poured into one bucket (not the single most vivid hue),
 * so a grey cover gives grey and a red-and-white cover gives a red-ish rose. Pipeline: cached small bitmap -> 16x16
 * sample -> [mix]. Results (also failures) are cached per artwork: computed at most once per track.
 * Nothing here runs unless the user chose "colours from the cover" (see rememberArtworkTone).
 */
object ArtworkTone {
    private const val NONE = 0 // cached "no usable colour" (a real seed always has alpha 0xFF)
    private val cache = LruCache<String, Int>(128)

    private fun key(ref: ArtworkRef) = "${ref.trackId}:${ref.lastModified}"

    fun cached(ref: ArtworkRef): Int? = cache[key(ref)]?.takeIf { it != NONE }

    suspend fun seedFor(
        ref: ArtworkRef,
        load: suspend (ArtworkRef) -> Bitmap?,
    ): Int? {
        val k = key(ref)
        cache[k]?.let { return it.takeIf { c -> c != NONE } }
        val seed = withContext(Dispatchers.Default) {
            try {
                val bitmap = load(ref) ?: return@withContext null
                val small = bitmap.scale(SAMPLE, SAMPLE)
                val pixels = IntArray(SAMPLE * SAMPLE)
                small.getPixels(pixels, 0, SAMPLE, 0, 0, SAMPLE, SAMPLE)
                if (small !== bitmap) small.recycle()
                mix(pixels)
            } catch (e: Exception) {
                null // extraction failure: callers fall back to the theme colour
            }
        }
        cache.put(k, seed ?: NONE)
        return seed
    }

    private val accentCache = LruCache<String, Int>(128)

    fun cachedAccent(ref: ArtworkRef): Int? = accentCache[key(ref)]?.takeIf { it != NONE }

    /** The cover's most prominent VIVID colour (see [accent]); a cover without one gives the mixed tone instead. */
    suspend fun accentFor(ref: ArtworkRef, load: suspend (ArtworkRef) -> Bitmap?): Int? {
        val k = key(ref)
        accentCache[k]?.let { return it.takeIf { c -> c != NONE } }
        val result = withContext(Dispatchers.Default) {
            try {
                val bitmap = load(ref) ?: return@withContext null
                val small = bitmap.scale(SAMPLE, SAMPLE)
                val pixels = IntArray(SAMPLE * SAMPLE)
                small.getPixels(pixels, 0, SAMPLE, 0, 0, SAMPLE, SAMPLE)
                if (small !== bitmap) small.recycle()
                accent(pixels) ?: mix(pixels)
            } catch (e: Exception) {
                null
            }
        }
        accentCache.put(k, result ?: NONE)
        return result
    }

    /**
     * The most prominent vivid colour of the picture (pure, JVM-testable). Greys, near-black and near-white pixels are
     * ignored; the rest vote by area (weighted by saturation) for one of 12 hue sectors (a sector counts half of each neighbour),
     * and the winning sector gives the colour. So a blue-white-red cover gives its strongest hue, not the brown that
     * mixing them all would give. Null when less than 15% of the picture is vivid (grey, black, white or mostly neutral cover).
     */
    fun accent(pixels: IntArray): Int? {
        val weight = DoubleArray(SECTORS)
        val sumR = DoubleArray(SECTORS)
        val sumG = DoubleArray(SECTORS)
        val sumB = DoubleArray(SECTORS)
        var opaque = 0
        var vivid = 0
        for (p in pixels) {
            if ((p ushr 24) < 128) continue
            opaque++
            val r = ((p shr 16) and 0xFF) / 255.0
            val g = ((p shr 8) and 0xFF) / 255.0
            val b = (p and 0xFF) / 255.0
            val hsv = hsv(r, g, b)
            if (hsv[1] < MIN_SATURATION || hsv[2] < MIN_VALUE) continue
            vivid++
            val sector = (hsv[0] / (360.0 / SECTORS)).toInt().coerceIn(0, SECTORS - 1)
            val w = hsv[1] // by AREA (a little by saturation): a small vivid detail must not outvote a big area
            weight[sector] += w
            sumR[sector] += r * w
            sumG[sector] += g * w
            sumB[sector] += b * w
        }
        if (opaque == 0) return null
        var best = -1
        var bestScore = 0.0
        for (i in 0 until SECTORS) {
            if (weight[i] <= 0.0) continue
            val score = weight[i] + 0.5 * (weight[(i + 1) % SECTORS] + weight[(i + SECTORS - 1) % SECTORS])
            if (score > bestScore) {
                bestScore = score
                best = i
            }
        }
        // A cover that is mostly neutral (black, white, grey, skin tones) has no accent: a few vivid details do not count.
        if (best < 0 || vivid < opaque * MIN_VIVID_SHARE) return null
        val hsv = hsv(sumR[best] / weight[best], sumG[best] / weight[best], sumB[best] / weight[best])
        return ColorMath.hsvToArgb(hsv[0].toFloat(), hsv[1].coerceIn(0.45, 0.80).toFloat(), hsv[2].coerceIn(0.50, 0.85).toFloat())
    }

    /** h 0..360, s 0..1, v 0..1 of an RGB colour given as 0..1 components. */
    private fun hsv(r: Double, g: Double, b: Double): DoubleArray {
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val d = mx - mn
        val h = when {
            d == 0.0 -> 0.0
            mx == r -> (((g - b) / d) % 6.0 + 6.0) % 6.0
            mx == g -> (b - r) / d + 2.0
            else -> (r - g) / d + 4.0
        } * 60.0
        return doubleArrayOf(h, if (mx == 0.0) 0.0 else d / mx, mx)
    }

    /**
     * Pure colour logic (JVM-testable). Pixels are ARGB. The result is the average of all opaque pixels, with two rules
     * that keep the text readable (the screens draw white text on top of this tone):
     *  1. If light ("white") pixels make up more than [whiteCap] of the picture, their weight is reduced until they make
     *     up exactly [whiteCap]; so the OTHER colours of the cover are emphasised, and only then (a cover that is 80 %
     *     white would otherwise give a near-white tone).
     *  2. The final lightness is limited to [MAX_LIGHTNESS] (hue and saturation are kept), so even an all-white cover
     *     gives a calm grey, never a bright background.
     * Null only when the picture has no opaque pixel.
     */
    fun mix(pixels: IntArray, whiteCap: Float = WHITE_CAP): Int? {
        var count = 0
        var light = 0
        for (p in pixels) {
            if ((p ushr 24) < 128) continue
            count++
            if (lightness(p) >= LIGHT_LEVEL) light++
        }
        if (count == 0) return null
        val share = light.toDouble() / count
        val lightWeight =
            if (share > whiteCap && light < count) whiteCap * (count - light) / ((1.0 - whiteCap) * light) else 1.0
        var weight = 0.0
        var r = 0.0
        var g = 0.0
        var b = 0.0
        for (p in pixels) {
            if ((p ushr 24) < 128) continue
            val w = if (lightness(p) >= LIGHT_LEVEL) lightWeight else 1.0
            weight += w
            r += ((p shr 16) and 0xFF) * w
            g += ((p shr 8) and 0xFF) * w
            b += (p and 0xFF) * w
        }
        return limitLightness(
            (r / weight).toInt().coerceIn(0, 255),
            (g / weight).toInt().coerceIn(0, 255),
            (b / weight).toInt().coerceIn(0, 255),
        )
    }

    /** HSL lightness 0..1 of an ARGB pixel. */
    private fun lightness(p: Int): Double {
        val red = (p shr 16) and 0xFF
        val green = (p shr 8) and 0xFF
        val blue = p and 0xFF
        return (max(red, max(green, blue)) + min(red, min(green, blue))) / 510.0
    }

    /** Keeps hue and (HSL) saturation, lowers the lightness to [MAX_LIGHTNESS] when it is higher. */
    private fun limitLightness(r: Int, g: Int, b: Int): Int {
        val maxC = max(r, max(g, b)) / 255.0
        val minC = min(r, min(g, b)) / 255.0
        val l = (maxC + minC) / 2.0
        if (l <= MAX_LIGHTNESS) return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        val d = maxC - minC
        val s = if (d == 0.0) 0.0 else d / (1.0 - kotlin.math.abs(2.0 * l - 1.0))
        val h = if (d == 0.0) 0.0 else when (maxC) {
            r / 255.0 -> (((g - b) / 255.0 / d) % 6.0 + 6.0) % 6.0
            g / 255.0 -> (b - r) / 255.0 / d + 2.0
            else -> (r - g) / 255.0 / d + 4.0
        }
        val l2 = MAX_LIGHTNESS
        val c = (1.0 - kotlin.math.abs(2.0 * l2 - 1.0)) * s
        val x = c * (1.0 - kotlin.math.abs(h % 2.0 - 1.0))
        val m = l2 - c / 2.0
        val (r1, g1, b1) = when (h.toInt()) {
            0 -> Triple(c, x, 0.0)
            1 -> Triple(x, c, 0.0)
            2 -> Triple(0.0, c, x)
            3 -> Triple(0.0, x, c)
            4 -> Triple(x, 0.0, c)
            else -> Triple(c, 0.0, x)
        }
        val rr = ((r1 + m) * 255).toInt().coerceIn(0, 255)
        val gg = ((g1 + m) * 255).toInt().coerceIn(0, 255)
        val bb = ((b1 + m) * 255).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
    }

    private const val SAMPLE = 16
    private const val SECTORS = 12
    private const val MIN_SATURATION = 0.35
    private const val MIN_VALUE = 0.20

    /** At least this share of the picture must be vivid, else the cover counts as neutral (no accent). */
    private const val MIN_VIVID_SHARE = 0.15

    /** Share of "white" pixels above which the other colours start to be emphasised. */
    const val WHITE_CAP = 0.40f

    /** Pixels at or above this HSL lightness count as "white" (also pale pastels, which would wash out the text). */
    private const val LIGHT_LEVEL = 0.80

    /** Highest lightness of the final tone (white text stays readable on it). */
    const val MAX_LIGHTNESS = 0.40
}

/**
 * The accent colour of the artwork, or null while loading / when disabled / when none could be found.
 * Callers then use the theme colour, which is the safe fallback.
 */
@Composable
fun rememberArtworkTone(artwork: ArtworkRef?, enabled: Boolean): State<Color?> {
    val repository = (LocalContext.current.applicationContext as LocalPlayerApp).container.artwork
    // A cover seen before is read from the cache at once (no first frame in the wrong colour, which showed as a flash
    // when the screen was opened again); only a new cover is worked out asynchronously.
    val cached = if (enabled && artwork != null) ArtworkTone.cachedAccent(artwork)?.let { Color(it) } else null
    return produceState<Color?>(initialValue = cached, artwork, enabled) {
        value = if (!enabled || artwork == null) {
            null
        } else {
            ArtworkTone.cached(artwork)?.let { Color(it) }
                ?: ArtworkTone.seedFor(artwork) { ref ->
                    repository.load(ref.trackId, ref.sourceUri, ref.lastModified, 96)
                }?.let { Color(it) }
        }
    }
}

/**
 * The cover's most prominent vivid colour (the mixed tone for a cover without one), or null while loading / when disabled.
 * Used where the cover's character matters (progress bar, buttons) rather than the calm background tone.
 */
@Composable
fun rememberArtworkAccent(
    artwork: ArtworkRef?,
    enabled: Boolean,
    /**
     * The colour the app had when it was closed. It is used until the real one is read, and while there is no song yet
     * (the player state is restored a moment after the first frame), so the app never flashes the plain theme colours first.
     */
    initial: Color? = null,
    /** Called with each newly read colour (to remember it for the next start). */
    onResolved: ((Color) -> Unit)? = null,
): State<Color?> {
    val repository = (LocalContext.current.applicationContext as LocalPlayerApp).container.artwork
    return produceState<Color?>(initialValue = if (enabled) initial else null, artwork, enabled) {
        if (!enabled) {
            value = null
        } else if (artwork != null) {
            val read = ArtworkTone.cachedAccent(artwork)?.let { Color(it) }
                ?: ArtworkTone.accentFor(artwork) { ref ->
                    repository.load(ref.trackId, ref.sourceUri, ref.lastModified, 96)
                }?.let { Color(it) }
            value = read
            if (read != null) onResolved?.invoke(read)
        }
        // Enabled but no song (yet): the last colour stays.
    }
}
