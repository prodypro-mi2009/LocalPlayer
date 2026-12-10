/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.widget

import androidx.core.graphics.createBitmap
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Shader
import android.content.res.Configuration
import android.view.View
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.widget.RemoteViews
import androidx.media3.common.Player
import com.localplayer.music.LocalPlayerApp
import com.localplayer.music.MainActivity
import com.localplayer.music.R
import com.localplayer.music.playback.MediaItemFactory
import com.localplayer.music.playback.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Home-screen widgets (a bar and a card, both resizable; the layout follows the size), driven by the EXISTING player of the playback service (no second player).
 *
 * Event driven: a Player.Listener is attached ONLY while widgets are enabled, at least one widget is placed and the
 * service is running; it coalesces events into one update after a short delay. There is no polling, no periodic
 * worker and no progress ticker. When widgets are disabled (the default) nothing is attached, nothing is decoded and
 * every placed widget is shown as an inactive tile without controls.
 */
object WidgetController {
    private val main = Handler(Looper.getMainLooper())
    private var player: Player? = null
    private var listener: Player.Listener? = null
    private var scope: CoroutineScope? = null
    private var artJob: Job? = null
    private var artKey: String? = null
    /** The decoded source (640 px) of the current track; every widget shape below is cut from it once per size. */
    private var artSrc: Bitmap? = null
    private val shaped = HashMap<String, Bitmap>()
    private var appContext: Context? = null
    private val refresh = Runnable { render() }

    private val providers = listOf(CompactWidgetProvider::class.java, ExpandedWidgetProvider::class.java)

    /** The service hands over / takes back its player (no work is done here besides storing the reference). */
    fun setPlayer(context: Context, p: Player?) {
        appContext = context.applicationContext
        if (p == null) detach()          // remove the listener from the OLD player before forgetting it
        player = p
        // Widgets off (the default): nothing else happens at service start, not even a widget lookup.
        if (p == null || enabled(context.applicationContext)) sync()
    }

    private fun hasWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return providers.any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
    }

    private fun enabled(context: Context) = (context.applicationContext as LocalPlayerApp).container.settings.widgetsEnabledNow()

    /** Brings listener / artwork state in line with: widgets enabled + a widget placed + player available. */
    fun sync(context: Context? = null) {
        val ctx = (context ?: appContext)?.applicationContext ?: return
        appContext = ctx
        val shouldListen = player != null && enabled(ctx) && hasWidgets(ctx)
        if (shouldListen && listener == null) attach() else if (!shouldListen && listener != null) detach()
        render()
    }

    private fun attach() {
        val p = player ?: return
        val l = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (events.containsAny(
                        Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_MEDIA_METADATA_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED,
                    )
                ) schedule()
            }
        }
        p.addListener(l)
        listener = l
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }

    private fun detach() {
        listener?.let { player?.removeListener(it) }
        listener = null
        main.removeCallbacks(refresh)
        artJob?.cancel(); artJob = null
        scope?.cancel(); scope = null
        artSrc = null; shaped.clear(); artKey = null
    }

    private enum class Kind(val layout: Int) {
        MINI(R.layout.widget_mini), BAR(R.layout.widget_bar), WIDE(R.layout.widget_wide), CARD(R.layout.widget_card)
    }

    /** The size of one placed widget in dp, in the current orientation (launchers report a range per orientation). */
    private fun sizeDp(ctx: Context, manager: AppWidgetManager, id: Int, expanded: Boolean): Pair<Int, Int> {
        val o = manager.getAppWidgetOptions(id)
        val land = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val w = o.getInt(if (land) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val h = o.getInt(if (land) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        return (if (w > 0) w else if (expanded) 146 else 250) to (if (h > 0) h else if (expanded) 146 else 60)
    }

    private fun kindFor(w: Int, h: Int): Kind = when {
        h < 100 -> if (w < 205) Kind.MINI else Kind.BAR
        w >= h * 1.7f -> Kind.WIDE
        else -> Kind.CARD
    }

    /** Rounded square (centre-crop) for the small and wide layouts. */
    private fun square(src: Bitmap, px: Int): Bitmap {
        val side = minOf(src.width, src.height)
        val out = createBitmap(px, px)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val radius = px * 0.18f
        canvas.drawRoundRect(RectF(0f, 0f, px.toFloat(), px.toFloat()), radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val from = Rect((src.width - side) / 2, (src.height - side) / 2, (src.width + side) / 2, (src.height + side) / 2)
        canvas.drawBitmap(src, from, Rect(0, 0, px, px), paint)
        return out
    }

    /** The cover fills the whole card: centre-cropped to the widget's shape, rounded, darkened towards the bottom. */
    private fun card(src: Bitmap, wDp: Int, hDp: Int, density: Float): Bitmap {
        val scale = minOf(1f, 640f / (maxOf(wDp, hDp) * density))
        val w = (wDp * density * scale).toInt().coerceAtLeast(2)
        val h = (hDp * density * scale).toInt().coerceAtLeast(2)
        val out = createBitmap(w, h)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val radius = 28f * density * scale
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        // Largest source rectangle with the widget's aspect, centred.
        val target = w.toFloat() / h
        var cw = src.width.toFloat(); var ch = cw / target
        if (ch > src.height) { ch = src.height.toFloat(); cw = ch * target }
        val l = ((src.width - cw) / 2).toInt(); val t = ((src.height - ch) / 2).toInt()
        canvas.drawBitmap(src, Rect(l, t, l + cw.toInt(), t + ch.toInt()), Rect(0, 0, w, h), paint)
        val gh = minOf(0.7f * h, 200f * density * scale)
        val grad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, h - gh, 0f, h.toFloat(), 0x00101018, 0xE6101018.toInt(), Shader.TileMode.CLAMP)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        }
        canvas.drawRect(0f, h - gh, w.toFloat(), h.toFloat(), grad)
        return out
    }

    private fun shapedFor(kind: Kind, wDp: Int, hDp: Int, density: Float): Bitmap? {
        val src = artSrc ?: return null
        val key = "$kind|$wDp|$hDp"
        return shaped.getOrPut(key) {
            when (kind) {
                Kind.MINI, Kind.BAR -> square(src, 240)
                Kind.WIDE -> square(src, 480)
                Kind.CARD -> card(src, wDp, hDp, density)
            }
        }
    }

    private fun schedule() {
        main.removeCallbacks(refresh)
        main.postDelayed(refresh, 150)
    }

    /** Renders every placed widget for the current state (inactive tile / idle / playing). */
    fun render() {
        val ctx = appContext ?: return
        val manager = AppWidgetManager.getInstance(ctx)
        val isEnabled = enabled(ctx)
        for (cls in providers) {
            val ids = manager.getAppWidgetIds(ComponentName(ctx, cls))
            if (ids.isEmpty()) continue
            val expanded = cls == ExpandedWidgetProvider::class.java
            if (!isEnabled) { manager.updateAppWidget(ids, inactive(ctx)); continue }
            for (id in ids) {
                val (w, h) = sizeDp(ctx, manager, id, expanded)
                manager.updateAppWidget(id, active(ctx, w, h))
            }
        }
    }

    private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Widgets turned off in the app: no controls, just a hint. Android cannot remove a pinned widget by itself. */
    private fun inactive(ctx: Context): RemoteViews = RemoteViews(ctx.packageName, R.layout.widget_inactive).apply {
        setTextViewText(R.id.widget_title, ctx.getString(R.string.widget_inactive))
        setOnClickPendingIntent(R.id.widget_root, openApp(ctx))
    }

    private fun mediaKey(ctx: Context, code: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_MEDIA_BUTTON)
            .setComponent(ComponentName(ctx, PlaybackService::class.java))
            .putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, code))
        return PendingIntent.getForegroundService(ctx, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun active(ctx: Context, wDp: Int, hDp: Int): RemoteViews {
        val kind = kindFor(wDp, hDp)
        val density = ctx.resources.displayMetrics.density
        val views = RemoteViews(ctx.packageName, kind.layout)
        val p = player
        val item = p?.currentMediaItem
        views.setOnClickPendingIntent(R.id.widget_root, openApp(ctx))
        // A narrow bar has no room for Previous: it goes, the cover stays big.
        if (kind == Kind.BAR && wDp < 290) views.setViewVisibility(R.id.widget_prev, View.GONE)
        if (p == null || item == null) {
            // Nothing is loaded (or the service is not running): show the app name, the play button opens the app.
            views.setTextViewText(R.id.widget_title, ctx.getString(R.string.app_name))
            views.setTextViewText(R.id.widget_artist, ctx.getString(R.string.widget_nothing_playing))
            views.setImageViewResource(R.id.widget_play, R.drawable.ic_widget_play_dark)
            views.setOnClickPendingIntent(R.id.widget_play, openApp(ctx))
            views.setOnClickPendingIntent(R.id.widget_prev, openApp(ctx))
            views.setOnClickPendingIntent(R.id.widget_next, openApp(ctx))
            return views
        }
        // A radio stream announces its song tag while it plays: the player's live metadata carries it.
        val md = if (MediaItemFactory.isStream(item)) p.mediaMetadata else item.mediaMetadata
        views.setTextViewText(R.id.widget_title, md.title ?: "")
        views.setTextViewText(R.id.widget_artist, md.artist ?: "")
        views.setImageViewResource(R.id.widget_play, if (p.isPlaying) R.drawable.ic_widget_pause_dark else R.drawable.ic_widget_play_dark)
        views.setOnClickPendingIntent(R.id.widget_play, mediaKey(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        views.setOnClickPendingIntent(R.id.widget_prev, mediaKey(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS))
        views.setOnClickPendingIntent(R.id.widget_next, mediaKey(ctx, KeyEvent.KEYCODE_MEDIA_NEXT))

        // Artwork: the app's own cached bitmap, loaded once per track, then cut to each widget's shape (cached per size).
        val ref = MediaItemFactory.artworkRef(item)
        val key = ref?.let { "${it.trackId}_${it.lastModified}" }
        if (key != artKey) {
            // A new track (or one without a picture): forget the old cover at once so it never shows for the wrong song.
            artJob?.cancel(); artJob = null
            artKey = key; artSrc = null; shaped.clear()
            if (ref != null) {
                val container = (ctx.applicationContext as LocalPlayerApp).container
                artJob = scope?.launch {
                    val bmp = container.artwork.load(ref.trackId, ref.sourceUri, ref.lastModified, 640)
                    if (bmp != null && artKey == key) {
                        artSrc = bmp
                        schedule()
                    }
                }
            }
        }
        val art = shapedFor(kind, wDp, hDp, density)
        if (art != null) views.setImageViewBitmap(R.id.widget_art, art)
        else views.setImageViewResource(R.id.widget_art, R.drawable.widget_art_placeholder)
        return views
    }
}
