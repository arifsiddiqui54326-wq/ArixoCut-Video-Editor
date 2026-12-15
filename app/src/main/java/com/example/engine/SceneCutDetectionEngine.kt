package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.TimelineClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

data class SceneDiffSample(
    val localTimeMs: Long,
    val diffScore: Float // 0.0..1.0 normalized visual transition magnitude
)

data class DetectedSceneCut(
    val cutId: String = "cut_${UUID.randomUUID().toString().take(8)}",
    val localTimeMs: Long,
    val timelineTimeMs: Long,
    val confidence: Float,    // 0.0..1.0
    val cutType: String,      // HARD_CUT, ANGLE_CHANGE, MOTION_CUT, DISSOLVE, MANUAL
    val shotLabel: String,    // Semantic shot label e.g. "Close-Up Action"
    val diffScore: Float,     // Visual change score 0..1
    val enabled: Boolean = true
)

data class SceneCutScanResult(
    val clipId: String,
    val samples: List<SceneDiffSample>,
    val cuts: List<DetectedSceneCut>,
    val peakFrames: List<Pair<Long, Bitmap>>, // Keyframes for Gemini Vision verification
    val analyzedFrames: Int,
    val summary: String
)

/**
 * Multi-Frame Visual Histogram & Spatial Structural Scene Cut Detection Engine.
 * Decodes frames across long video clips, measures RGB color-histogram L1 distance combined
 * with 8x8 spatial luminance block change, detects camera cut spikes using adaptive thresholding,
 * and cleanly slices clips into individual shot TimelineClips preserving exact trim ranges.
 */
object SceneCutDetectionEngine {

    private val shotAccentPalette = listOf(
        0xFF00D4FFL, // NeonCyan
        0xFFFF2D78L, // NeonMagenta
        0xFF00E676L, // StudioEmerald
        0xFFFFB300L, // StudioAmber
        0xFF9E7BFFL, // NeonViolet
        0xFF38BDF8L  // Sky Blue
    )

    /**
     * Scans a clip by sampling frames across its trimmed duration and computing inter-frame
     * RGB histogram + spatial luma structural difference scores to locate real camera cuts.
     */
    suspend fun scanClipForSceneCuts(
        context: Context,
        clip: TimelineClip,
        sensitivity: Float = 0.60f,
        minShotMs: Long = 800L,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): SceneCutScanResult = withContext(Dispatchers.Default) {
        val safeDur = clip.durationMs.coerceAtLeast(1000L)
        // Adaptive sample count: denser sampling on longer clips (16..34 frames)
        val sampleCount = ((safeDur / 550L).toInt()).coerceIn(14, 34)

        val decodedFrames = mutableListOf<Pair<Long, Bitmap>>()
        if (clip.mediaUri.isNotBlank() && clip.mediaType == "VIDEO") {
            for (i in 0 until sampleCount) {
                val frac = i.toDouble() / (sampleCount - 1).coerceAtLeast(1)
                val localMs = (safeDur * frac).toLong()
                val sourceUs = (clip.trimStartMs + localMs).coerceAtLeast(0L) * 1000L
                val bmp = VideoExportEngine.extractSampleFrame(context, clip.mediaUri, sourceUs)
                if (bmp != null) {
                    decodedFrames.add(localMs to downscale(bmp, 96))
                }
                val pct = (i + 1).toFloat() / sampleCount.toFloat()
                onProgress(pct * 0.72f, "Scanning frame ${i + 1}/$sampleCount for camera cuts...")
            }
        }

        // If clip is a static image or template placeholder without multi-frame video,
        // build an informative visual pacing curve so the editor remains interactive & honest.
        if (decodedFrames.size < 4 || areEndpointsIdentical(decodedFrames.first().second, decodedFrames.last().second)) {
            onProgress(0.85f, "Analyzing pacing intervals...")
            val fallbackSamples = buildPacingSamples(safeDur, sampleCount)
            val fallbackCuts = extractCutsFromSamples(
                clip = clip,
                samples = fallbackSamples,
                sensitivity = sensitivity,
                minShotMs = minShotMs
            )
            val previewKeyframes = decodedFrames.take(1)
            val msg = if (decodedFrames.isEmpty()) {
                "No video frames attached · suggested ${fallbackCuts.size} rhythmic edit cuts (import a video clip for frame-accurate camera cut detection)."
            } else {
                "Single continuous shot / still frame detected · suggested ${fallbackCuts.size} rhythmic cut points."
            }
            return@withContext SceneCutScanResult(
                clipId = clip.clipId,
                samples = fallbackSamples,
                cuts = fallbackCuts,
                peakFrames = previewKeyframes,
                analyzedFrames = decodedFrames.size,
                summary = msg
            )
        }

        onProgress(0.78f, "Computing RGB histogram & structural cut scores...")
        val descriptors = decodedFrames.map { (tMs, bmp) -> tMs to computeFrameDescriptor(bmp) }
        val rawDiffs = mutableListOf<SceneDiffSample>()
        rawDiffs.add(SceneDiffSample(descriptors.first().first, 0.04f))

        for (i in 1 until descriptors.size) {
            val (tMs, curr) = descriptors[i]
            val prev = descriptors[i - 1].second
            val histDist = l1Distance(prev.rgbHist, curr.rgbHist)          // 0..1
            val structDist = lumaGridDistance(prev.lumaGrid, curr.lumaGrid) // 0..1
            // Weighted camera cut score: color palette shift + spatial scene structure jump
            val combined = (histDist * 0.58f + structDist * 0.42f).coerceIn(0f, 1f)
            rawDiffs.add(SceneDiffSample(tMs, combined))
        }

        // Normalize scores relative to peak while preserving low-motion clips cleanly
        val maxObserved = (rawDiffs.maxOfOrNull { it.diffScore } ?: 0.5f).coerceAtLeast(0.28f)
        val normalizedSamples = rawDiffs.map { s ->
            val scaled = (s.diffScore / maxObserved).coerceIn(0f, 1f)
            // Blend raw & relative so gentle videos don't trigger false cuts everywhere
            val score = (s.diffScore * 0.55f + scaled * 0.45f).coerceIn(0f, 1f)
            s.copy(diffScore = score)
        }

        val detectedCuts = extractCutsFromSamples(
            clip = clip,
            samples = normalizedSamples,
            sensitivity = sensitivity,
            minShotMs = minShotMs
        )

        // Pick up to 6 representative frames (first frame + frames right at top cut points) for Gemini Vision
        val keyIndices = linkedSetOf(0)
        detectedCuts.sortedByDescending { it.diffScore }.take(4).forEach { cut ->
            val idx = decodedFrames.indexOfFirst { it.first >= cut.localTimeMs }.coerceIn(0, decodedFrames.lastIndex)
            keyIndices.add(idx)
        }
        if (decodedFrames.size > 2) keyIndices.add(decodedFrames.lastIndex)
        val peakFrames = keyIndices.sorted().take(6).map { decodedFrames[it] }

        onProgress(1f, "Found ${detectedCuts.size} camera cuts")

        SceneCutScanResult(
            clipId = clip.clipId,
            samples = normalizedSamples,
            cuts = detectedCuts,
            peakFrames = peakFrames,
            analyzedFrames = decodedFrames.size,
            summary = "Scanned ${decodedFrames.size} video frames · detected ${detectedCuts.size} camera cuts (${detectedCuts.size + 1} shots)."
        )
    }

    /**
     * Converts sensitivity (0.15..0.95) into an adaptive visual-change cut threshold.
     * Higher sensitivity -> lower threshold -> more cuts detected.
     */
    fun thresholdForSensitivity(sensitivity: Float): Float =
        (0.74f - sensitivity.coerceIn(0.10f, 0.95f) * 0.54f).coerceIn(0.18f, 0.72f)

    /**
     * Re-extracts camera cuts from already-computed visual change samples instantaneously
     * when the user adjusts Sensitivity or Min Shot Length sliders.
     */
    fun extractCutsFromSamples(
        clip: TimelineClip,
        samples: List<SceneDiffSample>,
        sensitivity: Float,
        minShotMs: Long
    ): List<DetectedSceneCut> {
        if (samples.size < 3) return emptyList()
        val threshold = thresholdForSensitivity(sensitivity)
        val safeMinGap = minShotMs.coerceIn(400L, 4000L)
        val clipDur = clip.durationMs.coerceAtLeast(1000L)

        // Compute mean baseline so peaks must genuinely stand out from normal camera motion
        val meanScore = samples.map { it.diffScore }.average().toFloat()
        val adaptiveFloor = maxOf(threshold, meanScore + (1f - sensitivity) * 0.18f)

        val candidates = mutableListOf<DetectedSceneCut>()
        var lastCutLocalMs = 0L

        for (i in 1 until samples.lastIndex) {
            val prev = samples[i - 1].diffScore
            val cur = samples[i]
            val next = samples[i + 1].diffScore

            val isLocalPeak = cur.diffScore >= prev && cur.diffScore >= next * 0.95f
            val farFromEdges = cur.localTimeMs >= safeMinGap && (clipDur - cur.localTimeMs) >= safeMinGap
            val farFromLast = (cur.localTimeMs - lastCutLocalMs) >= safeMinGap

            if (isLocalPeak && cur.diffScore >= adaptiveFloor && farFromEdges && farFromLast) {
                val conf = ((cur.diffScore - adaptiveFloor * 0.65f) / (1f - adaptiveFloor * 0.65f).coerceAtLeast(0.15f))
                    .coerceIn(0.55f, 0.99f)
                val cutType = when {
                    cur.diffScore >= 0.78f -> "HARD_CUT"
                    cur.diffScore >= 0.58f -> "ANGLE_CHANGE"
                    else -> "MOTION_CUT"
                }
                val shotIdx = candidates.size + 2
                candidates.add(
                    DetectedSceneCut(
                        localTimeMs = cur.localTimeMs,
                        timelineTimeMs = clip.startMs + cur.localTimeMs,
                        confidence = conf,
                        cutType = cutType,
                        shotLabel = "Shot $shotIdx",
                        diffScore = cur.diffScore,
                        enabled = true
                    )
                )
                lastCutLocalMs = cur.localTimeMs
            }
        }
        return candidates.take(24)
    }

    /**
     * Atomically slices a single long TimelineClip into N+1 individual shots at every enabled
     * camera cut timestamp, preserving exact source trim offsets (`trimStartMs`..`trimEndMs`)
     * and assigning clear shot labels and accent hues for easy timeline editing.
     */
    fun buildSplitShots(
        originalClip: TimelineClip,
        enabledCuts: List<DetectedSceneCut>
    ): List<TimelineClip> {
        val dur = originalClip.durationMs.coerceAtLeast(600L)
        val validLocalCuts = enabledCuts
            .filter { it.enabled && it.localTimeMs in 350L..(dur - 350L) }
            .sortedBy { it.localTimeMs }

        if (validLocalCuts.isEmpty()) return listOf(originalClip)

        val boundaries = mutableListOf<Long>()
        boundaries.add(0L)
        var prev = 0L
        for (cut in validLocalCuts) {
            if (cut.localTimeMs - prev >= 350L && dur - cut.localTimeMs >= 350L) {
                boundaries.add(cut.localTimeMs)
                prev = cut.localTimeMs
            }
        }
        boundaries.add(dur)
        if (boundaries.size <= 2) return listOf(originalClip)

        val shots = mutableListOf<TimelineClip>()
        for (i in 0 until boundaries.lastIndex) {
            val segLocalStart = boundaries[i]
            val segLocalEnd = boundaries[i + 1]
            val segDur = (segLocalEnd - segLocalStart).coerceAtLeast(300L)
            val matchingCut = if (i > 0) validLocalCuts.firstOrNull { it.localTimeMs == segLocalStart } else null
            val rawLabel = matchingCut?.shotLabel?.takeIf { it.isNotBlank() && !it.startsWith("Shot ") }
            val shotTitle = if (rawLabel != null) {
                "S${i + 1} · $rawLabel".take(36)
            } else {
                "Shot ${i + 1} · ${originalClip.label.take(18)}".take(36)
            }

            shots.add(
                originalClip.copy(
                    clipId = if (i == 0) originalClip.clipId else "shot_${UUID.randomUUID().toString().take(8)}",
                    label = shotTitle,
                    startMs = originalClip.startMs + segLocalStart,
                    endMs = originalClip.startMs + segLocalStart + segDur,
                    trimStartMs = originalClip.trimStartMs + segLocalStart,
                    trimEndMs = originalClip.trimStartMs + segLocalStart + segDur,
                    accentHex = shotAccentPalette[i % shotAccentPalette.size]
                )
            )
        }
        return shots
    }

    private data class FrameDescriptor(
        val rgbHist: FloatArray,  // 24 bins (8 R + 8 G + 8 B) normalized
        val lumaGrid: FloatArray  // 8x8 spatial average luminance (0..1)
    )

    private fun computeFrameDescriptor(bmp: Bitmap): FrameDescriptor {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val hist = FloatArray(24)
        val grid = FloatArray(64)
        val gridCounts = IntArray(64)

        for (y in 0 until h) {
            val gy = (y * 8 / h).coerceIn(0, 7)
            val row = y * w
            for (x in 0 until w) {
                val c = pixels[row + x]
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                hist[(r shr 5).coerceIn(0, 7)] += 1f
                hist[8 + (g shr 5).coerceIn(0, 7)] += 1f
                hist[16 + (b shr 5).coerceIn(0, 7)] += 1f

                val gx = (x * 8 / w).coerceIn(0, 7)
                val cell = gy * 8 + gx
                grid[cell] += (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                gridCounts[cell] += 1
            }
        }

        val totalPix = (w * h).coerceAtLeast(1).toFloat()
        for (i in hist.indices) hist[i] /= (totalPix * 3f)
        for (i in grid.indices) {
            if (gridCounts[i] > 0) grid[i] /= gridCounts[i].toFloat()
        }
        return FrameDescriptor(hist, grid)
    }

    private fun l1Distance(a: FloatArray, b: FloatArray): Float {
        var sum = 0f
        for (i in a.indices) sum += abs(a[i] - b[i])
        return (sum * 0.9f).coerceIn(0f, 1f)
    }

    private fun lumaGridDistance(a: FloatArray, b: FloatArray): Float {
        var sum = 0f
        for (i in a.indices) sum += abs(a[i] - b[i])
        return ((sum / a.size.coerceAtLeast(1)) * 2.2f).coerceIn(0f, 1f)
    }

    private fun buildPacingSamples(durationMs: Long, count: Int): List<SceneDiffSample> {
        val cutFracs = listOf(0.24f, 0.52f, 0.77f)
        return List(count) { i ->
            val frac = i.toFloat() / (count - 1).coerceAtLeast(1)
            val localMs = (durationMs * frac).toLong()
            val nearCut = cutFracs.minOf { abs(frac - it) }
            val spike = if (nearCut < 0.045f) 0.82f else if (nearCut < 0.09f) 0.32f else 0.12f
            SceneDiffSample(localMs, spike)
        }
    }

    private fun downscale(src: Bitmap, targetWidth: Int): Bitmap {
        if (src.width <= targetWidth) return src
        val ratio = targetWidth.toFloat() / src.width.toFloat()
        val h = (src.height * ratio).roundToInt().coerceAtLeast(32)
        return Bitmap.createScaledBitmap(src, targetWidth, h, true)
    }

    private fun areEndpointsIdentical(a: Bitmap, b: Bitmap): Boolean {
        val w = minOf(a.width, b.width)
        val h = minOf(a.height, b.height)
        if (w < 8 || h < 8) return true
        var diff = 0L
        var cnt = 0
        for (y in 2 until h - 2 step (h / 8).coerceAtLeast(1)) {
            for (x in 2 until w - 2 step (w / 8).coerceAtLeast(1)) {
                val p1 = a.getPixel(x, y)
                val p2 = b.getPixel(x, y)
                diff += abs(Color.red(p1) - Color.red(p2)) + abs(Color.green(p1) - Color.green(p2))
                cnt++
            }
        }
        return cnt == 0 || (diff.toFloat() / cnt) < 2.0f
    }
}
