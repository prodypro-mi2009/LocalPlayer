/*
 * Copyright (C) 2026 prodypro-mi2009
 * Original repository: https://github.com/prodypro-mi2009/LocalPlayer
 *
 * This file is part of LocalPlayer.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.localplayer.music.data.artwork

import androidx.core.graphics.scale
import androidx.core.net.toUri
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Loads embedded album art as downsampled bitmaps.
 *
 * - Sizes are rounded up to a power of two (64..1024 px) so one decoded bitmap serves many requests.
 * - A small memory cache (bounded by the app heap) sits in front of a JPEG thumbnail cache in cacheDir.
 * - Original images are never kept in memory at full resolution.
 */
class ArtworkRepository(private val context: Context) {

    private val diskDir = File(context.cacheDir, "artwork").apply { mkdirs() }
    /** Reading a small cached thumbnail is quick: several at once, so a screen full of covers fills in fast at app start. */
    private val diskDispatcher = Dispatchers.IO.limitedParallelism(4)

    /** Pulling a picture out of a music file is slow and heavy on memory: only a few at once. */
    private val extractDispatcher = Dispatchers.IO.limitedParallelism(2)
    /** Keys whose file was read fine and really has no (decodable) embedded picture. The key includes lastModified. */
    private val missing: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Keys whose read FAILED (I/O error, file busy, ...): retried with a bounded backoff, never forever. */
    private val failures = ConcurrentHashMap<String, ArtworkRetryPolicy.Failure>()

    /**
     * Called (off the main thread) when a track's file was read successfully and has no embedded
     * artwork although the index said it might. Lets the library stop treating that track as a
     * source of group artwork. Only a definitive "no picture" is reported, never a read error.
     */
    @Volatile
    var onDefinitiveMiss: ((trackId: Long) -> Unit)? = null

    private sealed interface Extracted {
        class Found(val bitmap: Bitmap) : Extracted
        data object None : Extracted
        data object Error : Extracted
    }

    private val memoryCache: LruCache<String, Bitmap> = run {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024 / 16).toInt()
            .coerceIn(4 * 1024, 24 * 1024)
        object : LruCache<String, Bitmap>(maxKb) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
        }
    }

    /**
     * Remembers the covers of the start screen in the app's own storage (not the cache folder, which Android may empty):
     * the big tiles and the first rows. [items] are (trackId, lastModified). Everything saved for other songs is removed,
     * so when the first favourite changes, the set follows it. Small files only (sizes up to 512 px).
     */
    suspend fun saveStartupSet(items: List<Pair<Long, Long>>) = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext
        val dir = File(context.filesDir, STARTUP_DIR).apply { mkdirs() }
        val prefixes = items.map { "${it.first}_${it.second}_" }
        for (prefix in prefixes) {
            val keys = LinkedHashSet<String>()
            for (k in memoryCache.snapshot().keys) if (k.startsWith(prefix)) keys.add(k)
            diskDir.listFiles()?.forEach { if (it.name.startsWith(prefix) && it.name.endsWith(".jpg")) keys.add(it.name.removeSuffix(".jpg")) }
            for (key in keys) {
                val bucket = key.substringAfterLast('_').toIntOrNull() ?: continue
                if (bucket > STARTUP_MAX_BUCKET) continue
                val target = File(dir, "$key.jpg")
                if (target.exists()) continue
                val source = File(diskDir, "$key.jpg")
                try {
                    if (source.exists()) source.copyTo(target, overwrite = true) else memoryCache[key]?.let { writeFile(target, it) }
                } catch (e: Exception) {
                    // Optional speed-up only.
                }
            }
        }
        dir.listFiles()?.forEach { f -> if (prefixes.none { f.name.startsWith(it) }) f.delete() }
    }

    /** Reads the saved start-screen covers into the memory cache, before the first screen is drawn (called at app start). */
    suspend fun preloadStartup() = withContext(Dispatchers.IO) {
        val files = File(context.filesDir, STARTUP_DIR).listFiles()?.filter { it.name.endsWith(".jpg") } ?: return@withContext
        coroutineScope {
            files.map { f ->
                async(diskDispatcher) {
                    val key = f.name.removeSuffix(".jpg")
                    val bucket = key.substringAfterLast('_').toIntOrNull() ?: return@async
                    if (memoryCache[key] == null) decodeFile(f, bucket)?.let { memoryCache.put(key, it) }
                }
            }.forEach { it.await() }
        }
    }

    /** Synchronous memory-cache lookup so list rows can avoid a placeholder flash. */
    fun peek(trackId: Long, lastModified: Long, targetPx: Int): Bitmap? =
        memoryCache[cacheKey(trackId, lastModified, bucketFor(targetPx))]

    /**
     * Memory or disk cache only (never reads the music file): a quick, smaller picture to show while the big one loads.
     * Returns null when this size has not been saved yet.
     */
    suspend fun loadCached(trackId: Long, lastModified: Long, targetPx: Int): Bitmap? {
        val bucket = bucketFor(targetPx)
        val key = cacheKey(trackId, lastModified, bucket)
        memoryCache[key]?.let { return it }
        return withContext(diskDispatcher) {
            memoryCache[key]?.let { return@withContext it }
            val file = File(diskDir, "$key.jpg")
            val decoded = if (file.exists()) decodeFile(file, bucket) else null
            if (decoded != null) memoryCache.put(key, decoded)
            decoded
        }
    }

    suspend fun load(trackId: Long, sourceUri: String, lastModified: Long, targetPx: Int): Bitmap? {
        val bucket = bucketFor(targetPx)
        val key = cacheKey(trackId, lastModified, bucket)
        memoryCache[key]?.let { return it }
        if (key in missing) return null
        val previous = failures[key]
        if (previous != null && !ArtworkRetryPolicy.mayRetry(previous, System.currentTimeMillis())) return null

        val file = File(diskDir, "$key.jpg")
        val cached = withContext(diskDispatcher) {
            memoryCache[key]?.let { return@withContext it }
            val decoded = if (file.exists()) decodeFile(file, bucket) else null
            if (decoded != null) {
                memoryCache.put(key, decoded)
                failures.remove(key)
                // The disk cache drops the oldest files first: a cover in use must not look old.
                if (System.currentTimeMillis() - file.lastModified() > TOUCH_AFTER_MS) file.setLastModified(System.currentTimeMillis())
            }
            decoded
        }
        if (cached != null) return cached

        return withContext(extractDispatcher) {
            memoryCache[key]?.let { return@withContext it }
            var bitmap: Bitmap? = null
            when (val result = extract(sourceUri.toUri(), bucket)) {
                is Extracted.Found -> {
                    bitmap = result.bitmap
                    writeFile(file, bitmap)
                    memoryCache.put(key, bitmap)
                    failures.remove(key)
                }
                Extracted.None -> {
                    if (missing.size > MAX_TRACKED) missing.clear()
                    missing.add(key)
                    failures.remove(key)
                    onDefinitiveMiss?.invoke(trackId)
                }
                Extracted.Error -> {
                    if (failures.size > MAX_TRACKED) failures.clear()
                    failures[key] = ArtworkRetryPolicy.after(previous, System.currentTimeMillis())
                }
            }
            bitmap
        }
    }

    /**
     * Forgets everything known about one track's picture (memory, disk thumbnails, "no picture" and failure marks).
     * Called after the cover inside the file was changed, because the file's modification stamp may not have
     * changed yet in MediaStore and the old "no picture" answer would otherwise be reused.
     */
    fun invalidate(trackId: Long) {
        val prefix = "${trackId}_"
        missing.removeAll { it.startsWith(prefix) }
        failures.keys.removeAll { it.startsWith(prefix) }
        for (key in memoryCache.snapshot().keys) if (key.startsWith(prefix)) memoryCache.remove(key)
        diskDir.listFiles()?.forEach { if (it.name.startsWith(prefix)) it.delete() }
        File(context.filesDir, STARTUP_DIR).listFiles()?.forEach { if (it.name.startsWith(prefix)) it.delete() }
    }

    /** Keeps the on-disk thumbnail cache under a size limit by deleting the oldest files. */
    suspend fun trimDisk(maxBytes: Long = 64L * 1024 * 1024) = withContext(Dispatchers.IO) {
        val files = diskDir.listFiles() ?: return@withContext
        var total = files.sumOf { it.length() }
        if (total <= maxBytes) return@withContext
        for (file in files.sortedBy { it.lastModified() }) {
            if (total <= maxBytes) break
            total -= file.length()
            file.delete()
        }
    }

    private fun cacheKey(trackId: Long, lastModified: Long, bucket: Int) = "${trackId}_${lastModified}_$bucket"

    private fun bucketFor(px: Int): Int {
        var bucket = 64
        while (bucket < px && bucket < 1024) bucket = bucket shl 1
        return bucket
    }

    private fun decodeFile(file: File, bucket: Int): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = if (bucket <= 128) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        return try {
            BitmapFactory.decodeFile(file.path, options)
        } catch (e: Exception) {
            null
        }
    }

    private fun writeFile(file: File, bitmap: Bitmap) {
        try {
            val temp = File(file.path + ".tmp")
            temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            if (!temp.renameTo(file)) temp.delete()
        } catch (e: Exception) {
            // The cache is optional; ignore write failures.
        }
    }

    private fun extract(uri: Uri, bucket: Int): Extracted {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val data = retriever.embeddedPicture ?: return Extracted.None
            decodeScaled(data, bucket)?.let { Extracted.Found(it) } ?: Extracted.None
        } catch (e: Exception) {
            // Could not read the file right now: this is NOT proof that there is no artwork.
            Extracted.Error
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {
                // Nothing useful to do.
            }
        }
    }

    private fun decodeScaled(data: ByteArray, bucket: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val minSide = min(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (minSide / (sample * 2) >= bucket) sample *= 2

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = if (bucket <= 128) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(data, 0, data.size, options) ?: return null
        val shortSide = min(decoded.width, decoded.height)
        if (shortSide <= bucket) return decoded

        val scale = bucket.toFloat() / shortSide
        val scaled = decoded.scale(
            (decoded.width * scale).roundToInt().coerceAtLeast(1),
            (decoded.height * scale).roundToInt().coerceAtLeast(1),
        )
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private companion object {
        /** Upper bound for the in-memory miss/failure bookkeeping. */
        const val MAX_TRACKED = 4000
        const val STARTUP_DIR = "startup_art"
        const val STARTUP_MAX_BUCKET = 512
        const val TOUCH_AFTER_MS = 24L * 60 * 60 * 1000
    }
}
