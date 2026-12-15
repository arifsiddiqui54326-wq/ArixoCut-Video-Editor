package com.example.engine

import android.graphics.Path as AndroidPath
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.example.data.model.SubjectTrackKeyframe
import com.example.data.model.TimelineClip
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class BgIsolationPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val accentHex: Long,
    val bgBlur: Double,
    val bgSaturation: Double,
    val bgExposure: Double,
    val bgTemp: Double,
    val bgIntensity: Double
)

data class EvaluatedSubjectMask(
    val centerX: Float,       // 0..1
    val centerY: Float,       // 0..1
    val radiusX: Float,       // 0.06..0.50
    val radiusY: Float,       // 0.06..0.50
    val rotationDeg: Float,
    val scale: Float,
    val feather: Float,       // 0..1
    val expansion: Float,     // -0.25..0.25
    val invert: Boolean,
    val contourPoints: List<Offset> // normalized 0..1 polygon points centered & transformed
)

/**
 * Real-time AI Subject Masking, Smooth Edge Feathering, Multi-Keyframe Motion Tracking,
 * and Isolated Background Color Grading / Effects Engine.
 */
object SubjectMaskEngine {

    val bgIsolationPresets: List<BgIsolationPreset> = listOf(
        BgIsolationPreset("BG_BOKEH", "Cinema Bokeh", "Soft DSLR blur + subtle dim", 0xFF00E5FFL, 0.58, -0.15, -0.10, 0.0, 0.80),
        BgIsolationPreset("BG_NOIR", "Color Splash", "B&W background · vivid subject", 0xFFE0E0E0L, 0.24, -1.0, -0.12, 0.0, 0.90),
        BgIsolationPreset("BG_CYBER", "Cyber Neon BG", "Electric magenta-cyan wash", 0xFFFF2D78L, 0.36, 0.35, -0.18, -0.22, 0.85),
        BgIsolationPreset("BG_DARK", "Dark Studio", "Moody spotlight isolation", 0xFF7C4DFFL, 0.42, -0.45, -0.34, -0.05, 0.88),
        BgIsolationPreset("BG_GOLDEN", "Golden Hour", "Warm amber sunlit backdrop", 0xFFFFB300L, 0.32, 0.25, 0.05, 0.42, 0.82),
        BgIsolationPreset("BG_TEAL", "Teal Moody", "Cool cinematic shadow drop", 0xFF00BCD4L, 0.38, -0.20, -0.16, -0.38, 0.82),
        BgIsolationPreset("BG_GLITCH", "Glitch BG", "RGB cyber backdrop FX", 0xFF00E676L, 0.18, 0.20, -0.14, -0.15, 0.86),
        BgIsolationPreset("BG_SPARKLE", "Bokeh Sparkle", "Glittering defocused orbs", 0xFFFFD54FL, 0.48, 0.10, -0.08, 0.15, 0.84),
        BgIsolationPreset("NONE", "Grade Only", "Custom BG sliders only", 0xFF90A4AEL, 0.0, 0.0, 0.0, 0.0, 0.65)
    )

    fun findPreset(id: String): BgIsolationPreset =
        bgIsolationPresets.firstOrNull { it.id == id } ?: bgIsolationPresets.first()

    /**
     * Smoothly evaluates the tracked subject mask position, size, rotation, and organic contour
     * at the current timeline playhead position.
     */
    fun evaluateMaskAt(clip: TimelineClip, playheadMs: Long): EvaluatedSubjectMask {
        val tracks = clip.aiMaskTrackPoints.sortedBy { it.timeMs }
        val localMs = (playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)

        val pose = when {
            tracks.isEmpty() -> SubjectTrackKeyframe(timeMs = 0L, centerX = 0.5, centerY = 0.5, radiusX = 0.27, radiusY = 0.36, rotationDeg = 0.0, scale = 1.0)
            !clip.aiMaskTrackingEnabled || tracks.size == 1 -> tracks.first()
            localMs <= tracks.first().timeMs -> tracks.first()
            localMs >= tracks.last().timeMs -> tracks.last()
            else -> {
                val nextIdx = tracks.indexOfFirst { it.timeMs >= localMs }.coerceAtLeast(1)
                val a = tracks[nextIdx - 1]
                val b = tracks[nextIdx]
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toDouble()
                val rawT = ((localMs - a.timeMs) / span).coerceIn(0.0, 1.0)
                // Smoothstep ease for cinematic optical-flow feel
                val t = rawT * rawT * (3.0 - 2.0 * rawT)
                SubjectTrackKeyframe(
                    timeMs = localMs,
                    centerX = lerp(a.centerX, b.centerX, t),
                    centerY = lerp(a.centerY, b.centerY, t),
                    radiusX = lerp(a.radiusX, b.radiusX, t),
                    radiusY = lerp(a.radiusY, b.radiusY, t),
                    rotationDeg = lerp(a.rotationDeg, b.rotationDeg, t),
                    scale = lerp(a.scale, b.scale, t)
                )
            }
        }

        val cx = pose.centerX.toFloat().coerceIn(0.08f, 0.92f)
        val cy = pose.centerY.toFloat().coerceIn(0.08f, 0.92f)
        val rx = pose.radiusX.toFloat().coerceIn(0.07f, 0.48f)
        val ry = pose.radiusY.toFloat().coerceIn(0.07f, 0.48f)
        val sc = pose.scale.toFloat().coerceIn(0.45f, 2.0f)
        val rot = pose.rotationDeg.toFloat()
        val exp = clip.aiMaskExpansion.toFloat().coerceIn(-0.25f, 0.25f)
        val feather = clip.aiMaskFeather.toFloat().coerceIn(0f, 1f)

        val rawContour = buildContourOffsets(clip, cx, cy, rx, ry, sc, exp, rot)

        return EvaluatedSubjectMask(
            centerX = cx,
            centerY = cy,
            radiusX = rx,
            radiusY = ry,
            rotationDeg = rot,
            scale = sc,
            feather = feather,
            expansion = exp,
            invert = clip.aiMaskInvert,
            contourPoints = rawContour
        )
    }

    private fun buildContourOffsets(
        clip: TimelineClip,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        scale: Float,
        expansion: Float,
        rotationDeg: Float
    ): List<Offset> {
        val expandFactor = (scale + expansion * 1.4f).coerceIn(0.35f, 2.2f)
        val rad = rotationDeg * PI.toFloat() / 180f
        val cosA = cos(rad)
        val sinA = sin(rad)

        val hasCustomContour = clip.aiMaskContourX.size >= 6 && clip.aiMaskContourX.size == clip.aiMaskContourY.size
        if (hasCustomContour) {
            // Compute centroid of stored AI contour so tracking shifts translate smoothly from anchor
            val baseCx = clip.aiMaskContourX.average().toFloat()
            val baseCy = clip.aiMaskContourY.average().toFloat()
            return clip.aiMaskContourX.indices.map { i ->
                val dx = (clip.aiMaskContourX[i].toFloat() - baseCx) * expandFactor
                val dy = (clip.aiMaskContourY[i].toFloat() - baseCy) * expandFactor
                val rotX = dx * cosA - dy * sinA
                val rotY = dx * sinA + dy * cosA
                Offset(
                    x = (cx + rotX).coerceIn(-0.15f, 1.15f),
                    y = (cy + rotY).coerceIn(-0.15f, 1.15f)
                )
            }
        }

        // Default smooth 12-point organic portrait/subject silhouette
        val n = 12
        return (0 until n).map { i ->
            val angle = (i.toFloat() / n) * (2f * PI.toFloat())
            // Subtle head-and-shoulders organic taper
            val organicMod = 1f + 0.08f * sin(angle * 2f) - 0.05f * cos(angle * 3f)
            val dx = cos(angle) * rx * expandFactor * organicMod
            val dy = sin(angle) * ry * expandFactor * organicMod
            val rotX = dx * cosA - dy * sinA
            val rotY = dx * sinA + dy * cosA
            Offset(
                x = (cx + rotX).coerceIn(-0.15f, 1.15f),
                y = (cy + rotY).coerceIn(-0.15f, 1.15f)
            )
        }
    }

    /**
     * Converts normalized contour points into a smooth closed Android native Path (quadratic midpoint smoothing)
     * ready for GPU BlurMaskFilter feathering and DstIn/DstOut compositing.
     */
    fun buildNativeSmoothPath(
        points: List<Offset>,
        width: Float,
        height: Float
    ): AndroidPath {
        val path = AndroidPath()
        if (points.size < 3) return path
        val px = points.map { it.x * width }
        val py = points.map { it.y * height }
        val count = points.size

        val startMidX = (px[count - 1] + px[0]) * 0.5f
        val startMidY = (py[count - 1] + py[0]) * 0.5f
        path.moveTo(startMidX, startMidY)
        for (i in 0 until count) {
            val next = (i + 1) % count
            val midX = (px[i] + px[next]) * 0.5f
            val midY = (py[i] + py[next]) * 0.5f
            path.quadTo(px[i], py[i], midX, midY)
        }
        path.close()
        return path
    }

    /**
     * Dedicated GPU 4x5 ColorMatrix for the isolated background layer (independent of the protected subject!).
     */
    fun buildIsolatedBgColorFilter(clip: TimelineClip): ColorFilter? {
        val sat = clip.aiMaskBgSaturation.toFloat().coerceIn(-1f, 1f)
        val exp = clip.aiMaskBgExposure.toFloat().coerceIn(-0.5f, 0.5f)
        val temp = clip.aiMaskBgTemp.toFloat().coerceIn(-0.5f, 0.5f)
        val intensity = clip.aiMaskBgIntensity.toFloat().coerceIn(0f, 1f)
        val preset = clip.aiMaskBgEffect

        val hasCustom = abs(sat) > 0.01f || abs(exp) > 0.01f || abs(temp) > 0.01f
        val hasPresetTone = preset in setOf("BG_NOIR", "BG_CYBER", "BG_DARK", "BG_GOLDEN", "BG_TEAL") && intensity > 0.03f
        if (!hasCustom && !hasPresetTone) return null

        val presetSat = when (preset) {
            "BG_NOIR" -> -1.0f * intensity
            "BG_DARK" -> -0.35f * intensity
            "BG_CYBER" -> 0.25f * intensity
            else -> 0f
        }
        val finalSat = (1f + sat + presetSat).coerceIn(0f, 2.2f)
        val cm = ColorMatrix()
        cm.setToSaturation(finalSat)

        val expScale = (1f + exp * 1.15f + (if (preset == "BG_DARK") -0.22f * intensity else 0f)).coerceIn(0.28f, 1.85f)
        val warmShift = temp + when (preset) {
            "BG_GOLDEN" -> 0.26f * intensity
            "BG_TEAL" -> -0.28f * intensity
            "BG_CYBER" -> -0.14f * intensity
            else -> 0f
        }
        val rScale = (expScale * (1f + warmShift * 0.42f)).coerceIn(0.25f, 2.2f)
        val gScale = (expScale * (1f + (if (preset == "BG_CYBER") -0.14f * intensity else 0f))).coerceIn(0.25f, 2.2f)
        val bScale = (expScale * (1f - warmShift * 0.42f + (if (preset == "BG_CYBER") 0.24f * intensity else 0f))).coerceIn(0.25f, 2.2f)
        val lumaOffset = exp * 48f

        val gradeMat = ColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, lumaOffset,
                0f, gScale, 0f, 0f, lumaOffset,
                0f, 0f, bScale, 0f, lumaOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.timesAssign(gradeMat)
        return ColorFilter.colorMatrix(cm)
    }

    /**
     * Background atmospheric color wash for isolated background effects (e.g., Cyber Neon, Golden Hour, Dark Studio).
     */
    fun buildBgEffectTintColor(clip: TimelineClip): Color {
        val alpha = (clip.aiMaskBgIntensity.toFloat() * 0.34f).coerceIn(0f, 0.42f)
        return when (clip.aiMaskBgEffect) {
            "BG_CYBER" -> Color(0xFFFF2D78).copy(alpha = alpha)
            "BG_DARK" -> Color(0xFF06060C).copy(alpha = (alpha * 1.45f).coerceAtMost(0.62f))
            "BG_GOLDEN" -> Color(0xFFFF9100).copy(alpha = alpha * 0.72f)
            "BG_TEAL" -> Color(0xFF00ACC1).copy(alpha = alpha * 0.72f)
            "BG_NOIR" -> Color(0xFF0A0A0E).copy(alpha = alpha * 0.45f)
            else -> Color.Transparent
        }
    }

    private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t
}
