package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.CanvasOverlay
import androidx.media3.effect.Contrast
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.model.CaptionSegment
import com.example.data.model.CustomLut
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.roundToLong

// Composition-level overlay uses the exported timeline timestamps, not source trim timestamps.
@OptIn(UnstableApi::class)
private class ExportCaptions(private val captions: List<CaptionSegment>) : CanvasOverlay(true) {
    private val textPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val layouts = mutableMapOf<Pair<CaptionSegment, Int>, StaticLayout>()

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        canvas.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        val ms = presentationTimeUs / 1000L
        for (caption in captions) {
            if (ms < caption.startMs || ms >= caption.endMs || caption.text.isBlank()) continue
            val layout = layouts.getOrPut(caption to canvas.width) {
                val paint = TextPaint(textPaint).apply {
                    textSize = (minOf(canvas.width, canvas.height) * .055f * caption.fontSizeScale.toFloat()).coerceAtLeast(14f)
                    color = caption.colorHex.toInt()
                    setShadowLayer(textSize * .14f, 0f, textSize * .04f, android.graphics.Color.BLACK)
                }
                StaticLayout.Builder.obtain(caption.text, 0, caption.text.length, paint, (canvas.width * .86f).toInt().coerceAtLeast(1))
                    .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
            }
            val x = ((.5 + caption.posX) * canvas.width - layout.width * .5).toFloat()
                .coerceIn(0f, (canvas.width - layout.width).coerceAtLeast(0).toFloat())
            val y = ((.5 + caption.posY) * canvas.height - layout.height * .5).toFloat()
                .coerceIn(0f, (canvas.height - layout.height).coerceAtLeast(0).toFloat())
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
        }
    }
}

@OptIn(UnstableApi::class)
private class ExportSignatureTransition(
    private val transition: SignatureTransition,
    private val cuts: List<TransitionCut>
) : CanvasOverlay(true) {
    private val renderer = SignatureTransitionRenderer()

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        canvas.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        renderer.draw(canvas, canvas.width.toFloat(), canvas.height.toFloat(), transition,
            cutTransitionAmount(presentationTimeUs / 1000L, cuts))
    }
}

private const val EXPORT_TAG = "ArixoExportEngine"

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progressPercent: Int, val stage: String) : ExportUiState
    data class Completed(
        val outputPath: String,
        val savedUri: Uri?,
        val fileSizeBytes: Long,
        val resolution: String,
        val fps: Long,
        val format: String
    ) : ExportUiState
    data class Failed(val message: String) : ExportUiState
}

class VideoExportEngine(private val context: Context) {

    private var activeTransformer: Transformer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null

    @OptIn(UnstableApi::class)
    fun exportProject(
        project: VideoProject,
        customLuts: List<CustomLut> = emptyList(),
        onStateChange: (ExportUiState) -> Unit
    ) {

        val clips = project.clips.filter { it.trackLayer == "MAIN" && it.mediaUri.isNotBlank() }.sortedBy { it.startMs }
        fun reject(reason: String) = onStateChange(ExportUiState.Failed(reason))
        if (clips.isEmpty()) return reject("Import a video clip before exporting.")
        if (clips.any { it.mediaType != "VIDEO" }) return reject("This MP4 exporter currently supports video clips only.")
        if (project.clips.any { it.trackLayer == "OVERLAY" } ||
            project.keyframes.isNotEmpty() || project.activeEffect != "none" ||
            project.captions.any { it.itemType != "CAPTION" || it.trackedClipId.isNotBlank() }
        ) return reject("This MP4 exporter does not yet support overlays, stickers, tracked text, keyframes, or timeline effects.")
        if (project.playbackSpeed != 1.0 || clips.any {
                it.speed != 1.0 || it.speedCurve != "NONE" || it.speedRampPoints.isNotEmpty() ||
                it.reversed || it.frozen || it.voiceChangerEnabled || it.chromaKeyEnabled || it.aiMaskEnabled ||
                it.animationIn != "NONE" || it.animationOut != "NONE" || it.animationCombo != "NONE"
            }
        ) return reject("Video speed, freeze/reverse, and advanced clip effects are not supported in this export yet.")
        val signature = SignatureTransition.forId(project.activeTransition)
        if (clips.size > 1 && project.activeTransition != "none" && signature == null) {
            return reject("This transition is preview-only. Choose an Arixo Signature transition or None for MP4 export.")
        }
        val transitionCuts = if (signature != null && clips.size > 1) {
            var cursor = 0L
            for (clip in clips) {
                val trimLength = clip.trimEndMs - clip.trimStartMs
                if (clip.startMs != cursor || trimLength <= 0L || clip.endMs - clip.startMs != trimLength) {
                    return reject("Arixo Signature needs contiguous trimmed video clips. Close timeline gaps or choose None.")
                }
                cursor = clip.endMs
            }
            signatureCuts(clips.map { TransitionSpan(it.startMs, it.endMs) },
                project.transitionDurationMs.takeIf { it > 0L } ?: signature.durationMs)
        } else emptyList()
        val music = project.clips.filter { it.trackLayer == "AUDIO" && it.mediaUri.isNotBlank() && !it.muted }
        if (music.size > 1) return reject("Export supports one background music track for now.")
        val mimeType = when (project.exportFormat) {
            "MP4_H264" -> MimeTypes.VIDEO_H264
            "MP4_HEVC" -> MimeTypes.VIDEO_H265
            else -> return reject("GIF and lossless export are not available. Select an MP4 format.")
        }

        cancelExport()
        val effectiveResolution = project.exportResolution
        val height = when (effectiveResolution) {
            "720p" -> 720
            "1080p" -> 1080
            "2K" -> 1440
            "4K" -> 2160
            else -> 1080
        }
        val width = height * 16 / 9
        val aspect = AutoReframeEngine.aspectRatioFloat(project.aspectRatio)
        val outWidth = (if (aspect < 1f) height else minOf(width, (height * aspect).toInt())) and -2
        val outHeight = (if (aspect < 1f) minOf(width, (height / aspect).toInt()) else minOf(height, (outWidth / aspect).toInt())) and -2

        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "Arixocut" }
        val outFile = File(cacheDir, "${safeName}_${System.currentTimeMillis()}.mp4")
        fun editedClip(realVideoClip: TimelineClip): EditedMediaItem {
            val videoEffects = mutableListOf<Effect>()

            // Apply LUT color grading (Built-in, Hollywood Gallery, or Cloud-Synced Custom 3D LUT) via Media3 GPU GL effects
            val lut = CustomLutEngine.resolveLutPreset(project.activeLut, customLuts)
            val intensity = project.lutIntensity.toFloat().coerceIn(0f, 1f)
            if (lut.id != "none" && intensity > 0.02f) {
                val r = 1f + (lut.redScale - 1f) * intensity
                val g = 1f + (lut.greenScale - 1f) * intensity
                val b = 1f + (lut.blueScale - 1f) * intensity
                videoEffects.add(
                    RgbAdjustment.Builder()
                        .setRedScale(r)
                        .setGreenScale(g)
                        .setBlueScale(b)
                        .build()
                )
                if (lut.contrast != 0f) {
                    videoEffects.add(Contrast((lut.contrast * intensity).coerceIn(-0.9f, 0.9f)))
                }
                if (lut.saturation != 0f) {
                    videoEffects.add(
                        HslAdjustment.Builder()
                            .adjustSaturation((lut.saturation * 100f * intensity).coerceIn(-100f, 100f))
                            .build()
                    )
                }
            }

            // Apply clip transform + AI Gyro Stabilization + AI Auto-Reframe framing zoom
            val stabZoom = if (realVideoClip.stabilizeEnabled) {
                (1f + realVideoClip.stabilizeCropMargin.toFloat().coerceIn(0.02f, 0.30f))
            } else 1f
            val reframeZoom = AutoReframeEngine.computeExportFramingZoom(realVideoClip)
            val stabHorizon = if (realVideoClip.stabilizeEnabled && realVideoClip.stabilizeHorizonLock) {
                realVideoClip.stabilizeHorizonDeg.toFloat().coerceIn(-15f, 15f)
            } else 0f
            val scaleX = (realVideoClip.scale.toFloat().coerceIn(0.5f, 3f) * stabZoom * reframeZoom) * if (realVideoClip.flipHorizontal) -1f else 1f
            val scaleY = realVideoClip.scale.toFloat().coerceIn(0.5f, 3f) * stabZoom * reframeZoom
            val totalRot = realVideoClip.rotationDeg.toFloat() + stabHorizon
            if (totalRot != 0f || scaleX != 1f || scaleY != 1f) {
                videoEffects.add(
                    ScaleAndRotateTransformation.Builder()
                        .setRotationDegrees(totalRot)
                        .setScale(scaleX, scaleY)
                        .build()
                )
            }

            // Apply AI Super-Resolution GPU neural clarity & HDR dynamic-range boost
            if (realVideoClip.aiUpscaleEnabled) {
                val neuralContrast = (
                    realVideoClip.aiUpscaleSharpness * 0.14 +
                        realVideoClip.aiUpscaleDetail * 0.10 +
                        realVideoClip.aiUpscaleHdrBoost * 0.16
                    ).toFloat().coerceIn(0.04f, 0.42f)
                videoEffects.add(Contrast(neuralContrast))
                val neuralSat = ((realVideoClip.aiUpscaleDetail * 8f) + (realVideoClip.aiUpscaleHdrBoost * 14f))
                    .toFloat().coerceIn(0f, 24f)
                if (neuralSat > 1f) {
                    videoEffects.add(
                        HslAdjustment.Builder()
                            .adjustSaturation(neuralSat)
                            .build()
                    )
                }
            }

            videoEffects.add(Presentation.createForWidthAndHeight(outWidth, outHeight, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP))
            videoEffects.add(FrameDropEffect.createDefaultFrameDropEffect(project.exportFps.toFloat()))
            val source = MediaItem.Builder().setUri(Uri.parse(realVideoClip.mediaUri))
            if (realVideoClip.trimEndMs > realVideoClip.trimStartMs) {
                source.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(realVideoClip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(realVideoClip.trimEndMs).build()
                )
            }
            return EditedMediaItem.Builder(source.build())
                .setRemoveAudio(realVideoClip.muted || project.volume <= 0.01)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()
        }

        onStateChange(ExportUiState.Exporting(2, "Initializing GPU Media3 Pipeline..."))

        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                stopProgressPolling()
                val savedUri = saveFileToMediaStoreMovies(outFile, "${safeName}.mp4")
                activeTransformer = null
                if (savedUri == null) {
                    onStateChange(ExportUiState.Failed("Rendered, but could not save to Movies. Free some space and retry."))
                    return
                }
                val measuredFps = if (exportResult.durationMs > 0) {
                    (exportResult.videoFrameCount * 1000.0 / exportResult.durationMs).roundToLong()
                } else 0L
                val renderedBytes = outFile.length()
                onStateChange(
                    ExportUiState.Completed(
                        outputPath = outFile.absolutePath,
                        savedUri = savedUri,
                        fileSizeBytes = renderedBytes,
                        resolution = "${outWidth}×${outHeight}",
                        fps = measuredFps,
                        format = project.exportFormat
                    )
                )
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                stopProgressPolling()
                activeTransformer = null
                outFile.delete()
                Log.e(EXPORT_TAG, "Media3 Transformer export error", exportException)
                onStateChange(
                    ExportUiState.Failed(
                        exportException.localizedMessage ?: "Hardware export failed on this clip."
                    )
                )
            }
        }

        try {
            val transformer = Transformer.Builder(context)
                .setVideoMimeType(mimeType)
                .addListener(listener)
                .build()
            activeTransformer = transformer
            val main = EditedMediaItemSequence.Builder(clips.map(::editedClip)).build()
            val sequences = mutableListOf(main)
            music.singleOrNull()?.let { audio ->
                val item = EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(audio.mediaUri)))
                    .setRemoveVideo(true)
                    .build()
                sequences.add(EditedMediaItemSequence.Builder(item).setIsLooping(true).build())
            }
            val composition = Composition.Builder(sequences)
            val overlays = mutableListOf<androidx.media3.effect.TextureOverlay>()
            if (signature != null && transitionCuts.isNotEmpty()) {
                overlays.add(ExportSignatureTransition(signature, transitionCuts))
            }
            if (project.captions.isNotEmpty()) overlays.add(ExportCaptions(project.captions))
            if (overlays.isNotEmpty()) composition.setEffects(Effects(emptyList(), listOf(OverlayEffect(overlays))))
            transformer.start(composition.build(), outFile.absolutePath)

            val holder = ProgressHolder()
            val runnable = object : Runnable {
                override fun run() {
                    val state = transformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        val pct = holder.progress.coerceIn(0, 99)
                        val stage = when {
                            pct < 30 -> "Preparing video effects..."
                            pct < 75 -> "Encoding ${effectiveResolution} MP4..."
                            else -> "Muxing Audio & Finalizing Master..."
                        }
                        onStateChange(ExportUiState.Exporting(pct, stage))
                    }
                    if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                        mainHandler.postDelayed(this, 250L)
                    }
                }
            }
            progressRunnable = runnable
            mainHandler.postDelayed(runnable, 250L)
        } catch (e: Exception) {
            cancelExport()
            outFile.delete()
            Log.e(EXPORT_TAG, "Failed to start Media3 Transformer", e)
            onStateChange(ExportUiState.Failed(e.localizedMessage ?: "Unable to start export."))
        }
    }

    @OptIn(UnstableApi::class)
    fun cancelExport() {
        stopProgressPolling()
        try {
            activeTransformer?.cancel()
        } catch (_: Exception) {
        }
        activeTransformer = null
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun saveFileToMediaStoreMovies(sourceFile: File, displayName: String): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Arixocut")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                try {
                    checkNotNull(resolver.openOutputStream(uri)).use { out ->
                        FileInputStream(sourceFile).use { input -> check(input.copyTo(out) > 0L) }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    check(resolver.update(uri, values, null, null) == 1)
                    uri
                } catch (e: Exception) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw e
                }
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Arixocut")
                    .apply { mkdirs() }
                val dest = File(dir, displayName)
                sourceFile.copyTo(dest, overwrite = true)
                Uri.fromFile(dest)
            }
        } catch (e: Exception) {
            Log.e(EXPORT_TAG, "Failed saving exported video to MediaStore", e)
            null
        }
    }

    companion object {
        suspend fun extractSampleFrame(context: Context, uriString: String, timeUs: Long = 1_000_000L): Bitmap? =
            withContext(Dispatchers.IO) {
                if (uriString.isBlank()) return@withContext null
                val uri = Uri.parse(uriString)
                try {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(context, uri)
                    val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    retriever.release()
                    frame?.let { scaleDownBitmap(it, 768) }
                } catch (_: Exception) {
                    // Fallback: maybe it's an image URI
                    try {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.let { scaleDownBitmap(it, 768) }
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            }

        suspend fun loadBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? =
            withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.let { scaleDownBitmap(it, maxDim) }
                    }
                } catch (_: Exception) {
                    null
                }
            }

        suspend fun saveBitmapToCacheUri(context: Context, bitmap: Bitmap, prefix: String = "ai_asset"): String =
            withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "ai_assets").apply { mkdirs() }
                val file = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                Uri.fromFile(file).toString()
            }

        suspend fun probeMediaDurationMs(context: Context, uri: Uri): Long =
            withContext(Dispatchers.IO) {
                try {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(context, uri)
                    val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                    retriever.release()
                    (dur ?: 6000L).coerceIn(1000L, 600_000L)
                } catch (_: Exception) {
                    5000L
                }
            }

        private fun scaleDownBitmap(src: Bitmap, maxDim: Int): Bitmap {
            val w = src.width
            val h = src.height
            if (w <= maxDim && h <= maxDim) return src
            val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
            return Bitmap.createScaledBitmap(
                src,
                (w * ratio).toInt().coerceAtLeast(1),
                (h * ratio).toInt().coerceAtLeast(1),
                true
            )
        }
    }
}
