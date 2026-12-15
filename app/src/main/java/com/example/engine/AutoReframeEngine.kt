package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.AutoReframeKeyframe
import com.example.data.model.TimelineClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class SocialPlatformPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val aspectRatio: String,
    val ratioFloat: Float,
    val accentHex: Long,
    val safeTopFrac: Float,
    val safeBottomFrac: Float,
    val safeRightFrac: Float,
    val safeLeftFrac: Float
)

data class ReframeMotionProfile(
    val id: String,
    val name: String,
    val defaultSmoothing: Double,
    val description: String
)

data class AutoReframeScanResult(
    val keyframes: List<AutoReframeKeyframe>,
    val sampledFrames: List<Pair<Long, Bitmap>>,
    val sourceAspectRatio: Float,
    val summary: String
)

data class EvaluatedAutoReframe(
    val isActive: Boolean = false,
    val panX: Float = 0f,        // Normalized graphicsLayer translationX fraction
    val panY: Float = 0f,        // Normalized graphicsLayer translationY fraction
    val zoomScale: Float = 1f,   // Required zoom multiplier to prevent black edge borders
    val subjectX: Float = 0.5f,  // Normalized subject X inside source frame (0..1)
    val subjectY: Float = 0.48f, // Normalized subject Y inside source frame (0..1)
    val subjectW: Float = 0.30f, // Normalized subject bounding box width
    val subjectH: Float = 0.44f, // Normalized subject bounding box height
    val confidence: Float = 0.92f
)

/**
 * AI Auto-Reframe Subject Tracking & Dynamic Aspect-Ratio Framing Engine.
 * Tracks primary subjects across frames via foreground visual saliency + inter-frame motion centroids,
 * pairs with Gemini Vision semantic subject detection, and evaluates smooth camera pan/zoom paths
 * that keep subjects centered across TikTok/Reels (9:16), Instagram (4:5), Square (1:1), YouTube (16:9),
 * and Cinema (2.39:1).
 */
object AutoReframeEngine {

    val platformPresets: List<SocialPlatformPreset> = listOf(
        SocialPlatformPreset(
            id = "TIKTOK_REELS",
            name = "TikTok / Reels",
            subtitle = "Shorts · Vertical",
            aspectRatio = "9:16",
            ratioFloat = 9f / 16f,
            accentHex = 0xFFFF2D78L,
            safeTopFrac = 0.11f,
            safeBottomFrac = 0.22f,
            safeRightFrac = 0.16f,
            safeLeftFrac = 0.05f
        ),
        SocialPlatformPreset(
            id = "IG_FEED",
            name = "Instagram",
            subtitle = "Portrait Feed",
            aspectRatio = "4:5",
            ratioFloat = 4f / 5f,
            accentHex = 0xFFFFB300L,
            safeTopFrac = 0.08f,
            safeBottomFrac = 0.12f,
            safeRightFrac = 0.06f,
            safeLeftFrac = 0.06f
        ),
        SocialPlatformPreset(
            id = "SQUARE",
            name = "Square",
            subtitle = "X · LinkedIn",
            aspectRatio = "1:1",
            ratioFloat = 1f,
            accentHex = 0xFF00D4FFL,
            safeTopFrac = 0.06f,
            safeBottomFrac = 0.08f,
            safeRightFrac = 0.06f,
            safeLeftFrac = 0.06f
        ),
        SocialPlatformPreset(
            id = "YOUTUBE",
            name = "YouTube",
            subtitle = "Widescreen HD",
            aspectRatio = "16:9",
            ratioFloat = 16f / 9f,
            accentHex = 0xFF00E676L,
            safeTopFrac = 0.06f,
            safeBottomFrac = 0.10f,
            safeRightFrac = 0.05f,
            safeLeftFrac = 0.05f
        ),
        SocialPlatformPreset(
            id = "CINEMA",
            name = "Cinema",
            subtitle = "Anamorphic Scope",
            aspectRatio = "2.39:1",
            ratioFloat = 2.39f,
            accentHex = 0xFF9E7BFFL,
            safeTopFrac = 0.05f,
            safeBottomFrac = 0.08f,
            safeRightFrac = 0.05f,
            safeLeftFrac = 0.05f
        )
    )

    val motionProfiles: List<ReframeMotionProfile> = listOf(
        ReframeMotionProfile(
            id = "SMOOTH_FOLLOW",
            name = "Smooth Pan",
            defaultSmoothing = 0.68,
            description = "Cinematic damped camera pan following subject movement"
        ),
        ReframeMotionProfile(
            id = "FAST_ACTION",
            name = "Fast Action",
            defaultSmoothing = 0.28,
            description = "Responsive tracking for sports, dance, and fast motion"
        ),
        ReframeMotionProfile(
            id = "CENTER_LOCK",
            name = "Center Lock",
            defaultSmoothing = 0.88,
            description = "Steady tripod-like framing centered on average subject position"
        ),
        ReframeMotionProfile(
            id = "RULE_OF_THIRDS",
            name = "Rule of 3rds",
            defaultSmoothing = 0.65,
            description = "Aligns subject eyes near the upper-third golden composition line"
        )
    )

    fun findPlatform(id: String): SocialPlatformPreset =
        platformPresets.firstOrNull { it.id == id } ?: platformPresets.first()

    fun findPlatformByRatio(ratio: String): SocialPlatformPreset =
        platformPresets.firstOrNull { it.aspectRatio == ratio } ?: platformPresets.first()

    fun findMotionProfile(id: String): ReframeMotionProfile =
        motionProfiles.firstOrNull { it.id == id } ?: motionProfiles.first()

    fun aspectRatioFloat(ratio: String): Float = when (ratio) {
        "16:9" -> 16f / 9f
        "1:1" -> 1f
        "4:5" -> 4f / 5f
        "2.39:1" -> 2.39f
        else -> 9f / 16f
    }

    /**
     * Scans frames across a video or image clip using visual saliency (edge contrast +
     * skin/foreground pop + inter-frame motion energy) to estimate the primary subject trajectory.
     */
    suspend fun scanClipSubjectTrajectory(
        context: Context,
        clip: TimelineClip,
        smoothing: Double = 0.65,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): AutoReframeScanResult = withContext(Dispatchers.Default) {
        val safeDur = clip.durationMs.coerceAtLeast(1000L)
        val sampleCount = ((safeDur / 1100L).toInt()).coerceIn(6, 12)
        val rawFrames = mutableListOf<Pair<Long, Bitmap>>()
        var detectedSrcRatio = 16f / 9f

        if (clip.mediaUri.isNotBlank() && clip.mediaType == "VIDEO") {
            for (i in 0 until sampleCount) {
                val frac = i.toDouble() / (sampleCount - 1).coerceAtLeast(1)
                val localMs = (safeDur * frac).toLong()
                val sourceUs = (clip.trimStartMs + localMs).coerceAtLeast(0L) * 1000L
                val bmp = VideoExportEngine.extractSampleFrame(context, clip.mediaUri, sourceUs)
                if (bmp != null) {
                    if (i == 0 && bmp.height > 0) {
                        detectedSrcRatio = bmp.width.toFloat() / bmp.height.toFloat()
                    }
                    rawFrames.add(localMs to downscale(bmp, 160))
                }
                onProgress(((i + 1).toFloat() / sampleCount) * 0.72f, "Tracking subject frame ${i + 1}/$sampleCount...")
            }
        } else if (clip.mediaUri.isNotBlank()) {
            val bmp = VideoExportEngine.extractSampleFrame(context, clip.mediaUri, 0L)
            if (bmp != null) {
                if (bmp.height > 0) detectedSrcRatio = bmp.width.toFloat() / bmp.height.toFloat()
                rawFrames.add(0L to downscale(bmp, 160))
            }
        }

        if (rawFrames.isEmpty()) {
            // Static template clip without attached device media: provide centered baseline trajectory
            val fallbackKfs = listOf(
                AutoReframeKeyframe(0L, 0.50, 0.46, 0.34, 0.48, 1.06, 0.88),
                AutoReframeKeyframe(safeDur / 2L, 0.50, 0.46, 0.34, 0.48, 1.06, 0.88),
                AutoReframeKeyframe(safeDur, 0.50, 0.46, 0.34, 0.48, 1.06, 0.88)
            )
            return@withContext AutoReframeScanResult(
                keyframes = fallbackKfs,
                sampledFrames = emptyList(),
                sourceAspectRatio = detectedSrcRatio,
                summary = "Centered composition lock ready (import video media for frame-by-frame motion tracking)."
            )
        }

        onProgress(0.82f, "Computing subject saliency & motion center...")

        val rawKfs = mutableListOf<AutoReframeKeyframe>()
        var prevLuma: FloatArray? = null
        for ((idx, pair) in rawFrames.withIndex()) {
            val (tMs, bmp) = pair
            val (kf, luma) = estimateFrameSubject(bmp, tMs, prevLuma)
            rawKfs.add(kf)
            prevLuma = luma
            if (rawFrames.size == 1 && idx == 0) {
                // Single still image: duplicate anchor at clip end for constant smooth framing
                rawKfs.add(kf.copy(timeMs = safeDur))
            }
        }

        val smoothed = smoothKeyframes(rawKfs, smoothing)
        // Select up to 6 chronological frames to send to Gemini Vision for high-accuracy semantic confirmation
        val visionFrames = pickRepresentativeFrames(rawFrames, 6)
        onProgress(1f, "Tracked subject across ${rawFrames.size} frames")

        AutoReframeScanResult(
            keyframes = smoothed,
            sampledFrames = visionFrames,
            sourceAspectRatio = detectedSrcRatio,
            summary = "Tracked primary subject across ${rawFrames.size} frames with smooth camera damping."
        )
    }

    /**
     * Smooths a raw subject trajectory using a Gaussian-weighted temporal kernel controlled by
     * `smoothing` (0.0 = tight fast tracking, 1.0 = ultra-steady tripod lock).
     */
    fun smoothKeyframes(
        raw: List<AutoReframeKeyframe>,
        smoothing: Double
    ): List<AutoReframeKeyframe> {
        if (raw.size <= 2) return raw
        val s = smoothing.coerceIn(0.0, 1.0)
        if (s < 0.05) return raw

        val avgX = raw.map { it.subjectX }.average()
        val avgY = raw.map { it.subjectY }.average()
        val sigma = 0.65 + s * 2.4

        return raw.mapIndexed { i, cur ->
            var wSum = 0.0
            var sx = 0.0
            var sy = 0.0
            var sw = 0.0
            var sh = 0.0
            var sz = 0.0
            for (j in raw.indices) {
                val dist = abs(i - j).toDouble()
                val w = exp(-(dist * dist) / (2.0 * sigma * sigma))
                wSum += w
                sx += raw[j].subjectX * w
                sy += raw[j].subjectY * w
                sw += raw[j].subjectW * w
                sh += raw[j].subjectH * w
                sz += raw[j].zoom * w
            }
            val filtX = sx / wSum
            val filtY = sy / wSum
            // At very high smoothing (>0.80), gently blend toward global mean for tripod-like steadiness
            val lockPull = ((s - 0.72) / 0.28).coerceIn(0.0, 0.75)
            cur.copy(
                subjectX = (filtX * (1.0 - lockPull) + avgX * lockPull).coerceIn(0.10, 0.90),
                subjectY = (filtY * (1.0 - lockPull) + avgY * lockPull).coerceIn(0.10, 0.90),
                subjectW = (sw / wSum).coerceIn(0.12, 0.85),
                subjectH = (sh / wSum).coerceIn(0.14, 0.88),
                zoom = (sz / wSum).coerceIn(1.0, 1.75)
            )
        }
    }

    /**
     * Evaluates the live auto-reframe pan & zoom transform at the given timeline playhead position.
     * Ensures the detected subject stays centered (or upper-third aligned in RULE_OF_THIRDS mode)
     * while guaranteeing zero black edge gaps by computing safe zoom & pan clamping.
     */
    fun evaluateAtPlayhead(
        clip: TimelineClip?,
        playheadMs: Long,
        targetAspectRatio: String,
        bypassRaw: Boolean = false
    ): EvaluatedAutoReframe {
        if (clip == null || !clip.autoReframeEnabled) {
            return EvaluatedAutoReframe(isActive = false)
        }
        val kfs = clip.autoReframeKeyframes
        val localMs = (playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)
        val interp = interpolateKeyframe(kfs, localMs)

        if (bypassRaw) {
            return EvaluatedAutoReframe(
                isActive = false,
                panX = 0f,
                panY = 0f,
                zoomScale = 1f,
                subjectX = interp.subjectX.toFloat().coerceIn(0.06f, 0.94f),
                subjectY = interp.subjectY.toFloat().coerceIn(0.06f, 0.94f),
                subjectW = interp.subjectW.toFloat().coerceIn(0.12f, 0.86f),
                subjectH = interp.subjectH.toFloat().coerceIn(0.14f, 0.88f),
                confidence = interp.confidence.toFloat().coerceIn(0.4f, 1f)
            )
        }
        val mode = clip.autoReframeMotionMode
        val headroom = clip.autoReframeHeadroom.toFloat().coerceIn(-0.25f, 0.25f)

        // Desired composition target position inside output frame
        val desiredTargetX = 0.50f
        val desiredTargetY = when (mode) {
            "RULE_OF_THIRDS" -> 0.40f
            else -> 0.50f
        } - (headroom * 0.45f)

        // Raw shift required to bring subject to desiredTarget
        val deltaX = (desiredTargetX - interp.subjectX.toFloat())
        val deltaY = (desiredTargetY - interp.subjectY.toFloat())

        // Compute adaptive zoom boost so panning never exposes empty edges outside the video bounds
        val ratioFactor = when (targetAspectRatio) {
            "9:16" -> 1.12f
            "4:5" -> 1.08f
            "1:1" -> 1.08f
            "2.39:1" -> 1.10f
            else -> 1.06f
        }
        val baseZoom = max(clip.autoReframeZoomBoost.toFloat().coerceIn(1.0f, 1.70f), interp.zoom.toFloat())
        val minZoomForPan = 1f + max(abs(deltaX), abs(deltaY)) * 1.85f
        val finalZoom = max(max(baseZoom, ratioFactor), minZoomForPan).coerceIn(1.02f, 1.85f)

        // Max allowed translation fraction without exposing frame edges: (zoom - 1) / (2 * zoom) * zoom = (zoom - 1) * 0.48
        val maxSafePan = ((finalZoom - 1f) * 0.48f).coerceAtLeast(0f)
        val clampedPanX = (deltaX * finalZoom).coerceIn(-maxSafePan, maxSafePan)
        val clampedPanY = (deltaY * finalZoom).coerceIn(-maxSafePan, maxSafePan)

        return EvaluatedAutoReframe(
            isActive = true,
            panX = clampedPanX,
            panY = clampedPanY,
            zoomScale = finalZoom,
            subjectX = interp.subjectX.toFloat().coerceIn(0.06f, 0.94f),
            subjectY = interp.subjectY.toFloat().coerceIn(0.06f, 0.94f),
            subjectW = interp.subjectW.toFloat().coerceIn(0.12f, 0.86f),
            subjectH = interp.subjectH.toFloat().coerceIn(0.14f, 0.88f),
            confidence = interp.confidence.toFloat().coerceIn(0.4f, 1f)
        )
    }

    /**
     * Computes a representative average zoom & framing offset for hardware Media3 Transformer export.
     */
    fun computeExportFramingZoom(clip: TimelineClip): Float {
        if (!clip.autoReframeEnabled) return 1f
        val eval = evaluateAtPlayhead(clip, clip.startMs + clip.durationMs / 2L, clip.autoReframeTargetRatio)
        return if (eval.isActive) eval.zoomScale.coerceIn(1f, 1.65f) else 1f
    }

    private fun interpolateKeyframe(
        keyframes: List<AutoReframeKeyframe>,
        localMs: Long
    ): AutoReframeKeyframe {
        if (keyframes.isEmpty()) {
            return AutoReframeKeyframe(localMs, 0.5, 0.48, 0.32, 0.46, 1.06, 0.90)
        }
        if (keyframes.size == 1 || localMs <= keyframes.first().timeMs) return keyframes.first()
        if (localMs >= keyframes.last().timeMs) return keyframes.last()

        var leftIdx = 0
        for (i in 0 until keyframes.lastIndex) {
            if (localMs >= keyframes[i].timeMs && localMs <= keyframes[i + 1].timeMs) {
                leftIdx = i
                break
            }
        }
        val a = keyframes[leftIdx]
        val b = keyframes[leftIdx + 1]
        val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toDouble()
        val rawT = ((localMs - a.timeMs) / span).coerceIn(0.0, 1.0)
        // Smoothstep S-curve interpolation for buttery cinema gimbal panning
        val t = rawT * rawT * (3.0 - 2.0 * rawT)

        return AutoReframeKeyframe(
            timeMs = localMs,
            subjectX = a.subjectX + (b.subjectX - a.subjectX) * t,
            subjectY = a.subjectY + (b.subjectY - a.subjectY) * t,
            subjectW = a.subjectW + (b.subjectW - a.subjectW) * t,
            subjectH = a.subjectH + (b.subjectH - a.subjectH) * t,
            zoom = a.zoom + (b.zoom - a.zoom) * t,
            confidence = a.confidence + (b.confidence - a.confidence) * t
        )
    }

    private fun estimateFrameSubject(
        bmp: Bitmap,
        timeMs: Long,
        prevLuma: FloatArray?
    ): Pair<AutoReframeKeyframe, FloatArray> {
        val w = bmp.width.coerceAtLeast(8)
        val h = bmp.height.coerceAtLeast(8)
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = FloatArray(w * h)
        var meanR = 0f
        var meanG = 0f
        var meanB = 0f
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = Color.red(c) / 255f
            val g = Color.green(c) / 255f
            val b = Color.blue(c) / 255f
            meanR += r
            meanG += g
            meanB += b
            luma[i] = 0.299f * r + 0.587f * g + 0.114f * b
        }
        val n = pixels.size.toFloat().coerceAtLeast(1f)
        meanR /= n
        meanG /= n
        meanB /= n

        var sumW = 0.0
        var sumX = 0.0
        var sumY = 0.0
        var sumX2 = 0.0
        var sumY2 = 0.0

        val stepX = max(1, w / 40)
        val stepY = max(1, h / 40)

        for (y in 1 until h - 1 step stepY) {
            val ny = y.toFloat() / h
            for (x in 1 until w - 1 step stepX) {
                val nx = x.toFloat() / w
                val idx = y * w + x
                val c = pixels[idx]
                val r = Color.red(c) / 255f
                val g = Color.green(c) / 255f
                val b = Color.blue(c) / 255f

                // 1. Edge / texture detail salience
                val gx = abs(luma[idx + 1] - luma[idx - 1])
                val gy = abs(luma[idx + w] - luma[idx - w])
                val edge = (gx + gy).coerceIn(0f, 1f)

                // 2. Color pop vs global background average
                val colorContrast = (abs(r - meanR) + abs(g - meanG) + abs(b - meanB)) / 3f

                // 3. Human skin-tone / warm foreground prior
                val skinBonus = if (r > 0.34f && g > 0.18f && b > 0.10f && r > g && g > b && (r - b) > 0.09f) 0.26f else 0f

                // 4. Inter-frame motion energy if previous frame exists
                val motion = if (prevLuma != null && prevLuma.size == luma.size) {
                    abs(luma[idx] - prevLuma[idx]) * 1.4f
                } else 0f

                // 5. Gentle center-composition prior so border noise doesn't hijack framing
                val dx = nx - 0.5f
                val dy = ny - 0.46f
                val centerPrior = exp(-((dx * dx + dy * dy) * 2.1f))

                val weight = ((edge * 0.42f + colorContrast * 0.28f + skinBonus + motion * 0.45f) * (0.45f + 0.55f * centerPrior)).toDouble()
                if (weight > 0.06) {
                    sumW += weight
                    sumX += nx * weight
                    sumY += ny * weight
                    sumX2 += nx * nx * weight
                    sumY2 += ny * ny * weight
                }
            }
        }

        val cx = if (sumW > 0.001) (sumX / sumW).coerceIn(0.14, 0.86) else 0.50
        val cy = if (sumW > 0.001) (sumY / sumW).coerceIn(0.16, 0.84) else 0.47
        val varX = if (sumW > 0.001) max(0.01, (sumX2 / sumW) - cx * cx) else 0.03
        val varY = if (sumW > 0.001) max(0.01, (sumY2 / sumW) - cy * cy) else 0.04
        val boxW = (kotlin.math.sqrt(varX) * 2.2).coerceIn(0.18, 0.65)
        val boxH = (kotlin.math.sqrt(varY) * 2.3).coerceIn(0.22, 0.72)

        return AutoReframeKeyframe(
            timeMs = timeMs,
            subjectX = cx,
            subjectY = cy,
            subjectW = boxW,
            subjectH = boxH,
            zoom = 1.08,
            confidence = 0.84
        ) to luma
    }

    private fun pickRepresentativeFrames(
        frames: List<Pair<Long, Bitmap>>,
        maxCount: Int
    ): List<Pair<Long, Bitmap>> {
        if (frames.size <= maxCount) return frames
        val result = mutableListOf<Pair<Long, Bitmap>>()
        for (i in 0 until maxCount) {
            val idx = ((i.toFloat() / (maxCount - 1)) * frames.lastIndex).roundToInt().coerceIn(0, frames.lastIndex)
            result.add(frames[idx])
        }
        return result
    }

    private fun downscale(src: Bitmap, targetWidth: Int): Bitmap {
        if (src.width <= targetWidth) return src
        val ratio = targetWidth.toFloat() / src.width.toFloat()
        val h = (src.height * ratio).roundToInt().coerceAtLeast(32)
        return Bitmap.createScaledBitmap(src, targetWidth, h, true)
    }
}
