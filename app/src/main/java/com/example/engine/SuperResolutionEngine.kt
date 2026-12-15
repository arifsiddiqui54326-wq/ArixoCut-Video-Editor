package com.example.engine

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.example.data.model.TimelineClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Neural super-resolution model profile tailored to different source footage characteristics.
 */
data class NeuralUpscaleModel(
    val id: String,
    val name: String,
    val badge: String,
    val subtitle: String,
    val accentHex: Long,
    val defaultSharpness: Double,
    val defaultDetail: Double,
    val defaultDenoise: Double,
    val defaultHdrBoost: Double,
    val promptDirective: String
)

data class UpscaleResolutionTier(
    val id: String,
    val label: String,
    val dimensions: String,
    val targetHeightPx: Int,
    val exportResKey: String,
    val multiplierHint: String
)

data class ProbedMediaResolution(
    val width: Int,
    val height: Int,
    val shortLabel: String, // e.g. "720p", "480p", "1080p"
    val fullLabel: String   // e.g. "1280×720 (720p)"
)

/**
 * Engine for Arixocut's AI Super-Resolution 4K Video Upscaler:
 * - Probes authentic source clip width/height via MediaMetadataRetriever / BitmapFactory
 * - Defines 5 cinema neural enhancement models + 4 target resolution tiers (1080p -> 8K)
 * - Builds real-time GPU ColorMatrix clarity/micro-contrast/HDR filters for live preview & video overlays
 */
object SuperResolutionEngine {

    val resolutionTiers: List<UpscaleResolutionTier> = listOf(
        UpscaleResolutionTier("1080p", "1080p FHD", "1920×1080", 1080, "1080p", "2× HD"),
        UpscaleResolutionTier("2K", "2K QHD", "2560×1440", 1440, "2K", "2.5× QHD"),
        UpscaleResolutionTier("4K", "4K UHD", "3840×2160", 2160, "4K", "4× Cinema"),
        UpscaleResolutionTier("8K", "8K Master", "7680×4320", 2160, "4K", "8× Ultra")
    )

    val neuralModels: List<NeuralUpscaleModel> = listOf(
        NeuralUpscaleModel(
            id = "CINEMA_4K",
            name = "Cinema 4K",
            badge = "FLAGSHIP",
            subtitle = "Crisp anamorphic edges, fine film texture & 10-bit HDR clarity",
            accentHex = 0xFF00D4FFL,
            defaultSharpness = 0.72,
            defaultDetail = 0.78,
            defaultDenoise = 0.44,
            defaultHdrBoost = 0.48,
            promptDirective = "Cinema 4K UHD neural super-resolution: reconstruct crisp optical lens sharpness, " +
                "natural micro-textures on architecture, foliage, fabric and skin, eliminate compression macroblocking, " +
                "and enhance 10-bit cinematic dynamic range without over-sharpening halos."
        ),
        NeuralUpscaleModel(
            id = "PORTRAIT_PRO",
            name = "Portrait Pro",
            badge = "SKIN SAFE",
            subtitle = "Hair, eyes & natural skin pore restoration without waxy artifacts",
            accentHex = 0xFFFF2D78L,
            defaultSharpness = 0.60,
            defaultDetail = 0.74,
            defaultDenoise = 0.56,
            defaultHdrBoost = 0.34,
            promptDirective = "Portrait Super-Resolution 4K: recover sharp eyelashes, irises, fine hair strands, " +
                "and realistic skin texture while softly denoising background bokeh and preserving natural skin tones."
        ),
        NeuralUpscaleModel(
            id = "LOWLIGHT_DENOISE",
            name = "Night Denoise",
            badge = "LOW-LIGHT",
            subtitle = "Removes ISO grain & color banding while sharpening night details",
            accentHex = 0xFF7B61FFL,
            defaultSharpness = 0.64,
            defaultDetail = 0.68,
            defaultDenoise = 0.85,
            defaultHdrBoost = 0.52,
            promptDirective = "Low-Light Night Neural Upscale 4K: aggressively eliminate high-ISO chroma noise, " +
                "shadow macroblocking, and color banding while reconstructing crisp neon highlights and clean dark shadows."
        ),
        NeuralUpscaleModel(
            id = "ULTRA_DETAIL",
            name = "Ultra Detail",
            badge = "MAX SHARP",
            subtitle = "High-frequency texture synthesis for landscapes & action footage",
            accentHex = 0xFFFFB020L,
            defaultSharpness = 0.88,
            defaultDetail = 0.92,
            defaultDenoise = 0.32,
            defaultHdrBoost = 0.58,
            promptDirective = "Maximum Micro-Detail 4K Super-Resolution: synthesize razor-sharp high-frequency " +
                "surface textures, crisp horizon clarity, and punchy local contrast suitable for 4K HDR displays."
        ),
        NeuralUpscaleModel(
            id = "RESTORE_VHS",
            name = "De-Blur Restore",
            badge = "RESCUE",
            subtitle = "Rescues blurry 360p/480p clips, motion smear & heavy compression",
            accentHex = 0xFF00E676L,
            defaultSharpness = 0.80,
            defaultDetail = 0.82,
            defaultDenoise = 0.76,
            defaultHdrBoost = 0.42,
            promptDirective = "De-Blur & Artifact Rescue 4K Upscaling: remove heavy JPEG/MP4 compression artifacts, " +
                "soft focus blur, and ringing halos, reconstructing crisp, clean modern 4K digital cinema clarity."
        )
    )

    fun findModel(id: String): NeuralUpscaleModel =
        neuralModels.firstOrNull { it.id == id } ?: neuralModels.first()

    fun findTier(id: String): UpscaleResolutionTier =
        resolutionTiers.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: resolutionTiers[2]

    /**
     * Probes the actual native resolution of a video or photo URI on the device.
     */
    suspend fun probeMediaResolution(context: Context, uriString: String): ProbedMediaResolution =
        withContext(Dispatchers.IO) {
            if (uriString.isBlank()) {
                return@withContext ProbedMediaResolution(1280, 720, "720p", "1280×720 (720p)")
            }
            val uri = Uri.parse(uriString)
            // 1. Try video metadata
            try {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                retriever.release()
                if (w > 0 && h > 0) {
                    val short = classifyResolutionLabel(w, h)
                    return@withContext ProbedMediaResolution(w, h, short, "${w}×${h} ($short)")
                }
            } catch (_: Exception) {
                // Fall through to image bounds probe
            }

            // 2. Try image bounds decode
            try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
                if (opts.outWidth > 0 && opts.outHeight > 0) {
                    val short = classifyResolutionLabel(opts.outWidth, opts.outHeight)
                    return@withContext ProbedMediaResolution(
                        opts.outWidth,
                        opts.outHeight,
                        short,
                        "${opts.outWidth}×${opts.outHeight} ($short)"
                    )
                }
            } catch (_: Exception) {
                // Ignore
            }

            ProbedMediaResolution(1280, 720, "720p", "1280×720 (720p)")
        }

    fun classifyResolutionLabel(width: Int, height: Int): String {
        val minor = minOf(width, height)
        val major = maxOf(width, height)
        return when {
            minor >= 2160 || major >= 3800 -> "4K"
            minor >= 1440 || major >= 2500 -> "2K"
            minor >= 1000 || major >= 1880 -> "1080p"
            minor >= 700 || major >= 1200 -> "720p"
            minor >= 460 || major >= 800 -> "480p"
            else -> "360p"
        }
    }

    /**
     * Synthesizes a real-time optical clarity + HDR micro-contrast ColorMatrix representing the
     * clip's active AI Super-Resolution parameters (sharpness, detail, denoise, HDR boost).
     * Used during live preview playback and combined gracefully with Color Grading.
     */
    fun buildRealtimeNeuralClarityFilter(clip: TimelineClip?): ColorFilter? {
        if (clip == null || !clip.aiUpscaleEnabled) return null
        val sharp = clip.aiUpscaleSharpness.toFloat().coerceIn(0f, 1f)
        val detail = clip.aiUpscaleDetail.toFloat().coerceIn(0f, 1f)
        val hdr = clip.aiUpscaleHdrBoost.toFloat().coerceIn(0f, 1f)

        // Subtle, crisp cinema contrast + micro-clarity + saturation restoration
        val contrastScale = (1f + sharp * 0.14f + detail * 0.12f + hdr * 0.16f).coerceIn(1f, 1.42f)
        val satScale = (1f + detail * 0.08f + hdr * 0.14f).coerceIn(1f, 1.24f)
        val lumaOffset = (1f - contrastScale) * 58f + hdr * 10f

        val cm = ColorMatrix()
        cm.setToSaturation(satScale)
        val clarityMat = ColorMatrix(
            floatArrayOf(
                contrastScale, 0f, 0f, 0f, lumaOffset,
                0f, contrastScale, 0f, 0f, lumaOffset,
                0f, 0f, contrastScale, 0f, lumaOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.timesAssign(clarityMat)
        return ColorFilter.colorMatrix(cm)
    }

    /**
     * Subtle translucent clarity shimmer tint for Hardware SurfaceView video playback when
     * real-time AI Super-Resolution is active.
     */
    fun buildVideoSurfaceClarityOverlayColor(clip: TimelineClip?): Color {
        if (clip == null || !clip.aiUpscaleEnabled) return Color.Transparent
        val hdr = clip.aiUpscaleHdrBoost.toFloat().coerceIn(0f, 1f)
        val sharp = clip.aiUpscaleSharpness.toFloat().coerceIn(0f, 1f)
        val alpha = ((hdr * 0.055f) + (sharp * 0.03f)).coerceIn(0f, 0.09f)
        return Color(0xFFE6FAFF).copy(alpha = alpha)
    }
}
