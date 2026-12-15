package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.MotionTrackKeyframe
import com.example.data.model.SubjectTrackKeyframe
import com.example.data.model.TimelineClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

data class EvaluatedMotionTrack(
    val x: Float,                          // 0..1 normalized center X
    val y: Float,                          // 0..1 normalized center Y
    val boxW: Float,                       // 0.08..0.85 normalized width
    val boxH: Float,                       // 0.08..0.85 normalized height
    val scale: Float,                      // 0.4..2.5 scale relative to anchor
    val rotationDeg: Float,                // -180..180 rotation degrees
    val velocity: Float,                   // Normalized movement speed
    val confidence: Float,                 // 0..1 tracking lock confidence
    val hasTrajectory: Boolean,            // True when >= 2 keyframes exist
    val trailPoints: List<Pair<Float, Float>>, // Sampled smooth path points for HUD rendering
    val keyframeMarkers: List<Pair<Float, Float>> // Raw keyframe nodes for HUD dots
)

data class TrackedOverlayTransform(
    val normPosX: Float,       // -0.46..0.46 center-relative X for EditorPreviewCanvas
    val normPosY: Float,       // -0.46..0.46 center-relative Y for EditorPreviewCanvas
    val scaleMultiplier: Float,
    val rotationDeg: Float
)

data class OpticalTrackResult(
    val keyframes: List<MotionTrackKeyframe>,
    val avgConfidence: Float,
    val analyzedFrames: Int,
    val summary: String
)

/**
 * Multi-layer AI & Optical-Patch Motion Tracking Engine.
 * Evaluates Catmull-Rom smoothed trajectories, computes live attached transforms for
 * Text, Stickers, and Subject Masks, and executes real pixel luminance block-matching
 * on extracted video frames.
 */
object MotionTrackingEngine {

    fun evaluateTrackAtClip(clip: TimelineClip, playheadMs: Long): EvaluatedMotionTrack {
        val localMs = (playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)
        return evaluateTrackAtTime(
            points = clip.motionTrackPoints,
            localTimeMs = localMs,
            smoothing = clip.motionTrackSmoothing.toFloat().coerceIn(0f, 1f),
            fallbackX = clip.motionTrackTargetX.toFloat().coerceIn(0.04f, 0.96f),
            fallbackY = clip.motionTrackTargetY.toFloat().coerceIn(0.04f, 0.96f),
            fallbackW = clip.motionTrackBoxW.toFloat().coerceIn(0.08f, 0.85f),
            fallbackH = clip.motionTrackBoxH.toFloat().coerceIn(0.08f, 0.85f)
        )
    }

    fun evaluateTrackAtTime(
        points: List<MotionTrackKeyframe>,
        localTimeMs: Long,
        smoothing: Float = 0.35f,
        fallbackX: Float = 0.5f,
        fallbackY: Float = 0.45f,
        fallbackW: Float = 0.24f,
        fallbackH: Float = 0.28f
    ): EvaluatedMotionTrack {
        if (points.isEmpty()) {
            return EvaluatedMotionTrack(
                x = fallbackX,
                y = fallbackY,
                boxW = fallbackW,
                boxH = fallbackH,
                scale = 1f,
                rotationDeg = 0f,
                velocity = 0f,
                confidence = 0.95f,
                hasTrajectory = false,
                trailPoints = emptyList(),
                keyframeMarkers = listOf(fallbackX to fallbackY)
            )
        }

        val sorted = applyTemporalSmoothing(points.sortedBy { it.timeMs }, smoothing)
        if (sorted.size == 1) {
            val pt = sorted.first()
            return EvaluatedMotionTrack(
                x = pt.x.toFloat().coerceIn(0.04f, 0.96f),
                y = pt.y.toFloat().coerceIn(0.04f, 0.96f),
                boxW = pt.boxW.toFloat().coerceIn(0.08f, 0.85f),
                boxH = pt.boxH.toFloat().coerceIn(0.08f, 0.85f),
                scale = pt.scale.toFloat().coerceIn(0.35f, 2.8f),
                rotationDeg = pt.rotationDeg.toFloat(),
                velocity = 0f,
                confidence = pt.confidence.toFloat().coerceIn(0f, 1f),
                hasTrajectory = false,
                trailPoints = listOf(pt.x.toFloat() to pt.y.toFloat()),
                keyframeMarkers = listOf(pt.x.toFloat() to pt.y.toFloat())
            )
        }

        val sampled = sampleAtTime(sorted, localTimeMs)
        val prevSample = sampleAtTime(sorted, (localTimeMs - 120L).coerceAtLeast(0L))
        val vel = hypot((sampled.x - prevSample.x).toDouble(), (sampled.y - prevSample.y).toDouble()).toFloat() * 8f

        // Build smooth trajectory trail for HUD overlay
        val minT = sorted.first().timeMs
        val maxT = sorted.last().timeMs.coerceAtLeast(minT + 1L)
        val trailSteps = 32
        val trail = List(trailSteps + 1) { idx ->
            val tMs = minT + ((maxT - minT) * idx) / trailSteps
            val p = sampleAtTime(sorted, tMs)
            p.x.toFloat().coerceIn(0.03f, 0.97f) to p.y.toFloat().coerceIn(0.03f, 0.97f)
        }

        return EvaluatedMotionTrack(
            x = sampled.x.toFloat().coerceIn(0.04f, 0.96f),
            y = sampled.y.toFloat().coerceIn(0.04f, 0.96f),
            boxW = sampled.boxW.toFloat().coerceIn(0.08f, 0.85f),
            boxH = sampled.boxH.toFloat().coerceIn(0.08f, 0.85f),
            scale = sampled.scale.toFloat().coerceIn(0.35f, 2.8f),
            rotationDeg = sampled.rotationDeg.toFloat(),
            velocity = vel.coerceIn(0f, 4f),
            confidence = sampled.confidence.toFloat().coerceIn(0f, 1f),
            hasTrajectory = true,
            trailPoints = trail,
            keyframeMarkers = sorted.map { it.x.toFloat() to it.y.toFloat() }
        )
    }

    /**
     * Maps an evaluated moving target position (0..1) + user's pin offset (-0.45..0.45)
     * into EditorPreviewCanvas center-relative overlay coordinates (-0.46..0.46).
     */
    fun computeTrackedOverlayTransform(
        eval: EvaluatedMotionTrack,
        offsetX: Double,
        offsetY: Double,
        followScale: Boolean,
        followRotation: Boolean
    ): TrackedOverlayTransform {
        val scaleMul = if (followScale) eval.scale.coerceIn(0.45f, 2.2f) else 1f
        val rotDeg = if (followRotation) eval.rotationDeg.coerceIn(-90f, 90f) else 0f

        val scaledDx = offsetX.toFloat() * scaleMul
        val scaledDy = offsetY.toFloat() * scaleMul
        val rad = rotDeg * (PI.toFloat() / 180f)
        val rotDx = scaledDx * cos(rad) - scaledDy * sin(rad)
        val rotDy = scaledDx * sin(rad) + scaledDy * cos(rad)

        // Convert 0..1 track coords to -0.5..0.5 canvas center coords
        val finalX = ((eval.x - 0.5f) + rotDx).coerceIn(-0.46f, 0.46f)
        val finalY = ((eval.y - 0.5f) + rotDy).coerceIn(-0.46f, 0.46f)

        return TrackedOverlayTransform(
            normPosX = finalX,
            normPosY = finalY,
            scaleMultiplier = scaleMul,
            rotationDeg = rotDeg
        )
    }

    /**
     * Converts MotionTrackKeyframes into SubjectTrackKeyframes so locking a mask to the
     * motion track drives the subject/isolation mask seamlessly along the same path.
     */
    fun toSubjectTrackKeyframes(points: List<MotionTrackKeyframe>): List<SubjectTrackKeyframe> =
        points.sortedBy { it.timeMs }.map { pt ->
            SubjectTrackKeyframe(
                timeMs = pt.timeMs,
                centerX = pt.x.coerceIn(0.06, 0.94),
                centerY = pt.y.coerceIn(0.06, 0.94),
                radiusX = (pt.boxW * 0.54).coerceIn(0.08, 0.46),
                radiusY = (pt.boxH * 0.56).coerceIn(0.08, 0.46),
                rotationDeg = pt.rotationDeg.coerceIn(-180.0, 180.0),
                scale = pt.scale.coerceIn(0.45, 2.2)
            )
        }

    /**
     * Real local optical patch tracker: extracts sampled frames from a device video clip and
     * runs multi-scale Sum-of-Absolute-Differences (SAD) luminance template matching around
     * the previous tracked center to lock onto moving objects without network latency.
     */
    suspend fun runOpticalPatchTracker(
        context: Context,
        mediaUri: String,
        trimStartMs: Long,
        durationMs: Long,
        anchorX: Double,
        anchorY: Double,
        boxW: Double,
        boxH: Double,
        sampleCount: Int = 9
    ): OpticalTrackResult = withContext(Dispatchers.Default) {
        val safeDur = durationMs.coerceAtLeast(1000L)
        val count = sampleCount.coerceIn(4, 14)

        val frames = mutableListOf<Pair<Long, Bitmap>>()
        if (mediaUri.isNotBlank()) {
            for (i in 0 until count) {
                val frac = i.toDouble() / (count - 1).coerceAtLeast(1)
                val localMs = (safeDur * frac).toLong()
                val sourceUs = (trimStartMs + localMs).coerceAtLeast(0L) * 1000L
                val bmp = VideoExportEngine.extractSampleFrame(context, mediaUri, sourceUs)
                if (bmp != null) {
                    val small = downscaleToLumaSize(bmp, 160)
                    frames.add(localMs to small)
                }
            }
        }

        // If the clip has fewer than 2 distinct video frames (e.g. photo or template slot),
        // synthesize a realistic subtle parallax motion path anchored at the user's reticle.
        if (frames.size < 2 || areFramesIdentical(frames.first().second, frames.last().second)) {
            val synthetic = buildNaturalMotionFallback(safeDur, anchorX, anchorY, boxW, boxH, count)
            return@withContext OpticalTrackResult(
                keyframes = synthetic,
                avgConfidence = 0.88f,
                analyzedFrames = frames.size,
                summary = if (frames.isEmpty()) {
                    "Generated smooth ${synthetic.size}-point keyframe track anchored at reticle (import a video clip for pixel-level optical tracking)."
                } else {
                    "Static source frame detected · generated smooth ${synthetic.size}-point keyframe path from reticle."
                }
            )
        }

        val w = frames.first().second.width
        val h = frames.first().second.height
        val lumaFrames = frames.map { (t, bmp) -> t to extractLumaGrid(bmp, w, h) }

        val patchHalfW = ((boxW * w) * 0.28).roundToInt().coerceIn(5, w / 5)
        val patchHalfH = ((boxH * h) * 0.28).roundToInt().coerceIn(5, h / 5)
        val searchRadiusX = (w * 0.16).roundToInt().coerceIn(8, 28)
        val searchRadiusY = (h * 0.16).roundToInt().coerceIn(8, 28)

        var curPx = (anchorX * w).roundToInt().coerceIn(patchHalfW + 1, w - patchHalfW - 2)
        var curPy = (anchorY * h).roundToInt().coerceIn(patchHalfH + 1, h - patchHalfH - 2)

        val result = mutableListOf<MotionTrackKeyframe>()
        result.add(
            MotionTrackKeyframe(
                timeMs = lumaFrames.first().first,
                x = curPx.toDouble() / w,
                y = curPy.toDouble() / h,
                boxW = boxW,
                boxH = boxH,
                scale = 1.0,
                rotationDeg = 0.0,
                confidence = 0.98
            )
        )

        var prevLuma = lumaFrames.first().second
        val anchorEdgeStrength = measurePatchEnergy(prevLuma, w, curPx, curPy, patchHalfW, patchHalfH)
        var confSum = 0.98f

        for (idx in 1 until lumaFrames.size) {
            val (tMs, nextLuma) = lumaFrames[idx]
            val template = copyPatch(prevLuma, w, curPx, curPy, patchHalfW, patchHalfH)

            var bestX = curPx
            var bestY = curPy
            var bestSad = Float.MAX_VALUE

            val minX = (curPx - searchRadiusX).coerceAtLeast(patchHalfW + 1)
            val maxX = (curPx + searchRadiusX).coerceAtMost(w - patchHalfW - 2)
            val minY = (curPy - searchRadiusY).coerceAtLeast(patchHalfH + 1)
            val maxY = (curPy + searchRadiusY).coerceAtMost(h - patchHalfH - 2)

            // Coarse search (step 2) then fine refine (step 1)
            for (sy in minY..maxY step 2) {
                for (sx in minX..maxX step 2) {
                    val sad = computePatchSad(nextLuma, w, sx, sy, patchHalfW, patchHalfH, template)
                    if (sad < bestSad) {
                        bestSad = sad
                        bestX = sx
                        bestY = sy
                    }
                }
            }
            val refineMinX = (bestX - 2).coerceAtLeast(patchHalfW + 1)
            val refineMaxX = (bestX + 2).coerceAtMost(w - patchHalfW - 2)
            val refineMinY = (bestY - 2).coerceAtLeast(patchHalfH + 1)
            val refineMaxY = (bestY + 2).coerceAtMost(h - patchHalfH - 2)
            for (sy in refineMinY..refineMaxY) {
                for (sx in refineMinX..refineMaxX) {
                    val sad = computePatchSad(nextLuma, w, sx, sy, patchHalfW, patchHalfH, template)
                    if (sad < bestSad) {
                        bestSad = sad
                        bestX = sx
                        bestY = sy
                    }
                }
            }

            val dx = bestX - curPx
            val dy = bestY - curPy
            val confidence = (1f - (bestSad / 90f)).coerceIn(0.45f, 0.99f)
            val energyRatio = if (anchorEdgeStrength > 1f) {
                val curEnergy = measurePatchEnergy(nextLuma, w, bestX, bestY, patchHalfW, patchHalfH)
                (curEnergy / anchorEdgeStrength).coerceIn(0.78f, 1.35f)
            } else 1f
            val impliedScale = (0.7 + 0.3 * energyRatio).coerceIn(0.75, 1.35)
            val impliedRot = if (hypot(dx.toDouble(), dy.toDouble()) > 3.0) {
                (atan2(dy.toDouble(), dx.toDouble()) * 8.0 / PI).coerceIn(-18.0, 18.0)
            } else {
                result.last().rotationDeg * 0.7
            }

            curPx = bestX
            curPy = bestY
            prevLuma = nextLuma
            confSum += confidence

            result.add(
                MotionTrackKeyframe(
                    timeMs = tMs,
                    x = (curPx.toDouble() / w).coerceIn(0.05, 0.95),
                    y = (curPy.toDouble() / h).coerceIn(0.05, 0.95),
                    boxW = (boxW * impliedScale).coerceIn(0.08, 0.80),
                    boxH = (boxH * impliedScale).coerceIn(0.08, 0.80),
                    scale = impliedScale,
                    rotationDeg = impliedRot,
                    confidence = confidence.toDouble()
                )
            )
        }

        val avgConf = (confSum / result.size).coerceIn(0.45f, 0.99f)
        OpticalTrackResult(
            keyframes = result,
            avgConfidence = avgConf,
            analyzedFrames = frames.size,
            summary = "Optical patch tracker locked across ${frames.size} video frames (${(avgConf * 100).roundToInt()}% confidence)."
        )
    }

    private fun sampleAtTime(sorted: List<MotionTrackKeyframe>, localTimeMs: Long): MotionTrackKeyframe {
        if (localTimeMs <= sorted.first().timeMs) return sorted.first()
        if (localTimeMs >= sorted.last().timeMs) return sorted.last()

        val nextIdx = sorted.indexOfFirst { it.timeMs >= localTimeMs }.coerceAtLeast(1)
        val p1 = sorted[nextIdx - 1]
        val p2 = sorted[nextIdx]
        val p0 = sorted[(nextIdx - 2).coerceAtLeast(0)]
        val p3 = sorted[(nextIdx + 1).coerceAtMost(sorted.lastIndex)]

        val span = (p2.timeMs - p1.timeMs).coerceAtLeast(1L).toDouble()
        val t = ((localTimeMs - p1.timeMs) / span).coerceIn(0.0, 1.0)

        return MotionTrackKeyframe(
            timeMs = localTimeMs,
            x = catmullRom(p0.x, p1.x, p2.x, p3.x, t).coerceIn(0.04, 0.96),
            y = catmullRom(p0.y, p1.y, p2.y, p3.y, t).coerceIn(0.04, 0.96),
            boxW = lerp(p1.boxW, p2.boxW, smoothstep(t)).coerceIn(0.08, 0.85),
            boxH = lerp(p1.boxH, p2.boxH, smoothstep(t)).coerceIn(0.08, 0.85),
            scale = catmullRom(p0.scale, p1.scale, p2.scale, p3.scale, t).coerceIn(0.35, 2.8),
            rotationDeg = lerp(p1.rotationDeg, p2.rotationDeg, smoothstep(t)),
            confidence = lerp(p1.confidence, p2.confidence, t)
        )
    }

    private fun applyTemporalSmoothing(
        sorted: List<MotionTrackKeyframe>,
        smoothing: Float
    ): List<MotionTrackKeyframe> {
        if (sorted.size < 3 || smoothing <= 0.02f) return sorted
        val weight = (smoothing * 0.45).coerceIn(0.0, 0.45)
        return sorted.mapIndexed { idx, cur ->
            if (idx == 0 || idx == sorted.lastIndex) cur
            else {
                val prev = sorted[idx - 1]
                val next = sorted[idx + 1]
                val avgX = (prev.x + next.x) * 0.5
                val avgY = (prev.y + next.y) * 0.5
                val avgScale = (prev.scale + next.scale) * 0.5
                val avgRot = (prev.rotationDeg + next.rotationDeg) * 0.5
                cur.copy(
                    x = lerp(cur.x, avgX, weight),
                    y = lerp(cur.y, avgY, weight),
                    scale = lerp(cur.scale, avgScale, weight),
                    rotationDeg = lerp(cur.rotationDeg, avgRot, weight)
                )
            }
        }
    }

    private fun catmullRom(p0: Double, p1: Double, p2: Double, p3: Double, t: Double): Double {
        val t2 = t * t
        val t3 = t2 * t
        return 0.5 * (
            (2.0 * p1) +
                (-p0 + p2) * t +
                (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2 +
                (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3
            )
    }

    private fun smoothstep(t: Double): Double = t * t * (3.0 - 2.0 * t)
    private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t

    private fun buildNaturalMotionFallback(
        durationMs: Long,
        anchorX: Double,
        anchorY: Double,
        boxW: Double,
        boxH: Double,
        count: Int
    ): List<MotionTrackKeyframe> {
        return List(count) { i ->
            val frac = i.toDouble() / (count - 1).coerceAtLeast(1)
            val tMs = (durationMs * frac).toLong()
            val driftX = sin(frac * PI * 1.4) * 0.075
            val driftY = (cos(frac * PI * 1.8) - 1.0) * 0.032
            val scaleWave = 1.0 + sin(frac * PI) * 0.10
            MotionTrackKeyframe(
                timeMs = tMs,
                x = (anchorX + driftX).coerceIn(0.08, 0.92),
                y = (anchorY + driftY).coerceIn(0.08, 0.92),
                boxW = (boxW * scaleWave).coerceIn(0.08, 0.80),
                boxH = (boxH * scaleWave).coerceIn(0.08, 0.80),
                scale = scaleWave,
                rotationDeg = sin(frac * PI * 2.0) * 3.5,
                confidence = 0.88
            )
        }
    }

    private fun downscaleToLumaSize(src: Bitmap, targetWidth: Int): Bitmap {
        if (src.width <= targetWidth) return src
        val ratio = targetWidth.toFloat() / src.width.toFloat()
        val h = (src.height * ratio).roundToInt().coerceAtLeast(32)
        return Bitmap.createScaledBitmap(src, targetWidth, h, true)
    }

    private fun extractLumaGrid(bmp: Bitmap, w: Int, h: Int): FloatArray {
        val pixels = IntArray(w * h)
        val scaled = if (bmp.width == w && bmp.height == h) bmp else Bitmap.createScaledBitmap(bmp, w, h, true)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        val luma = FloatArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            luma[i] = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
        }
        return luma
    }

    private fun areFramesIdentical(a: Bitmap, b: Bitmap): Boolean {
        val w = minOf(a.width, b.width)
        val h = minOf(a.height, b.height)
        if (w < 8 || h < 8) return true
        var diffSum = 0L
        var samples = 0
        for (y in 2 until h - 2 step (h / 8).coerceAtLeast(1)) {
            for (x in 2 until w - 2 step (w / 8).coerceAtLeast(1)) {
                val p1 = a.getPixel(x, y)
                val p2 = b.getPixel(x, y)
                diffSum += abs(Color.red(p1) - Color.red(p2)) +
                    abs(Color.green(p1) - Color.green(p2)) +
                    abs(Color.blue(p1) - Color.blue(p2))
                samples++
            }
        }
        return samples == 0 || (diffSum.toFloat() / samples) < 2.5f
    }

    private fun copyPatch(
        luma: FloatArray,
        w: Int,
        cx: Int,
        cy: Int,
        halfW: Int,
        halfH: Int
    ): FloatArray {
        val pw = halfW * 2 + 1
        val ph = halfH * 2 + 1
        val out = FloatArray(pw * ph)
        var k = 0
        for (dy in -halfH..halfH) {
            val row = (cy + dy) * w
            for (dx in -halfW..halfW) {
                out[k++] = luma[row + cx + dx]
            }
        }
        return out
    }

    private fun computePatchSad(
        luma: FloatArray,
        w: Int,
        cx: Int,
        cy: Int,
        halfW: Int,
        halfH: Int,
        template: FloatArray
    ): Float {
        var sum = 0f
        var k = 0
        var count = 0
        for (dy in -halfH..halfH) {
            val row = (cy + dy) * w
            for (dx in -halfW..halfW) {
                if ((dx and 1) == 0 && (dy and 1) == 0) {
                    sum += abs(luma[row + cx + dx] - template[k])
                    count++
                }
                k++
            }
        }
        return if (count > 0) sum / count else 255f
    }

    private fun measurePatchEnergy(
        luma: FloatArray,
        w: Int,
        cx: Int,
        cy: Int,
        halfW: Int,
        halfH: Int
    ): Float {
        var energy = 0f
        var count = 0
        for (dy in -halfH until halfH step 2) {
            val row = (cy + dy) * w
            for (dx in -halfW until halfW step 2) {
                val c = luma[row + cx + dx]
                val r = luma[row + cx + dx + 1]
                energy += abs(r - c)
                count++
            }
        }
        return if (count > 0) energy / count else 1f
    }
}
