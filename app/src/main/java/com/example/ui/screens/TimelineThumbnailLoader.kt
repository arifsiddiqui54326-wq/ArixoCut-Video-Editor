package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

private data class FrameKey(val uri: String, val timeMs: Long)
private val thumbnailCache = object : LruCache<FrameKey, Bitmap>(12 * 1024 * 1024) {
    override fun sizeOf(key: FrameKey, value: Bitmap): Int = value.allocationByteCount
}
private val thumbnailDecoder = Semaphore(1)

internal suspend fun loadTimelineThumbnails(
    context: Context,
    uri: String,
    timesMs: List<Long>
): List<Bitmap?> = withContext(Dispatchers.IO) {
    thumbnailDecoder.withPermit {
        val keys = timesMs.map { FrameKey(uri, it) }
        val cached = keys.map(thumbnailCache::get)
        if (cached.all { it != null }) return@withPermit cached
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(uri))
            keys.mapIndexed { index, key ->
                ensureActive()
                cached[index] ?: runCatching {
                    val timeUs = key.timeMs * 1000L
                    val option = MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    if (Build.VERSION.SDK_INT >= 27) {
                        retriever.getScaledFrameAtTime(timeUs, option, 192, 108)
                    } else {
                        retriever.getFrameAtTime(timeUs, option)?.let { frame ->
                            try {
                                val scale = minOf(192f / frame.width, 108f / frame.height, 1f)
                                Bitmap.createScaledBitmap(
                                    frame, (frame.width * scale).toInt().coerceAtLeast(1),
                                    (frame.height * scale).toInt().coerceAtLeast(1), true
                                ).also { if (it !== frame) frame.recycle() }
                            } catch (e: Exception) {
                                frame.recycle()
                                throw e
                            }
                        }
                    }
                }.getOrNull()?.also { thumbnailCache.put(key, it) }
            }
        } catch (_: IllegalArgumentException) {
            cached
        } catch (_: SecurityException) {
            cached
        } catch (_: RuntimeException) {
            // Cancellation is also a RuntimeException: propagate it rather than caching a miss.
            ensureActive()
            cached
        } finally {
            runCatching { retriever.release() }
        }
    }
}
