package com.example.engine

import com.example.data.model.SpeedRampPoint
import com.example.data.model.TimelineClip
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

data class SpeedRampPreset(
    val id: String,
    val name: String,
    val tagline: String,
    val accentHex: Long,
    val nodes: List<SpeedRampPoint>
)

/**
 * Professional Speed Ramping Engine with logarithmic 0.1x..10.0x speed mapping,
 * C1-smooth cubic Bezier interpolation across arbitrary control nodes,
 * live playback speed evaluation, and integral duration calculation.
 */
object SpeedRampEngine {

    const val MIN_SPEED = 0.1f
    const val MAX_SPEED = 10.0f

    val presets: List<SpeedRampPreset> = listOf(
        SpeedRampPreset(
            id = "MONTAGE",
            name = "Montage",
            tagline = "Fast burst → smooth slow → surge",
            accentHex = 0xFFFF2D78L,
            nodes = listOf(
                SpeedRampPoint("m0", 0.00, 1.0, 0.45, 0.55),
                SpeedRampPoint("m1", 0.16, 3.6, 0.42, 0.58),
                SpeedRampPoint("m2", 0.38, 0.42, 0.48, 0.52),
                SpeedRampPoint("m3", 0.64, 0.48, 0.45, 0.55),
                SpeedRampPoint("m4", 0.84, 2.8, 0.42, 0.58),
                SpeedRampPoint("m5", 1.00, 1.0, 0.42, 0.58)
            )
        ),
        SpeedRampPreset(
            id = "BULLET_TIME",
            name = "Bullet Time",
            tagline = "Ultra-smooth Matrix slow-mo dip",
            accentHex = 0xFF00E5FFL,
            nodes = listOf(
                SpeedRampPoint("b0", 0.00, 2.4, 0.52, 0.48),
                SpeedRampPoint("b1", 0.24, 1.8, 0.55, 0.45),
                SpeedRampPoint("b2", 0.42, 0.18, 0.58, 0.42),
                SpeedRampPoint("b3", 0.60, 0.18, 0.55, 0.45),
                SpeedRampPoint("b4", 0.78, 2.2, 0.50, 0.50),
                SpeedRampPoint("b5", 1.00, 2.6, 0.45, 0.55)
            )
        ),
        SpeedRampPreset(
            id = "HERO_TIME",
            name = "Hero",
            tagline = "Hyper rush-in → epic slow reveal",
            accentHex = 0xFFFFB300L,
            nodes = listOf(
                SpeedRampPoint("h0", 0.00, 1.2, 0.45, 0.55),
                SpeedRampPoint("h1", 0.18, 4.2, 0.48, 0.52),
                SpeedRampPoint("h2", 0.46, 0.34, 0.55, 0.45),
                SpeedRampPoint("h3", 0.72, 0.40, 0.48, 0.52),
                SpeedRampPoint("h4", 0.88, 3.8, 0.45, 0.55),
                SpeedRampPoint("h5", 1.00, 1.0, 0.45, 0.55)
            )
        ),
        SpeedRampPreset(
            id = "JUMPCUT",
            name = "Jump Cut",
            tagline = "Punchy multi-beat speed spikes",
            accentHex = 0xFF9D4EDDL,
            nodes = listOf(
                SpeedRampPoint("j0", 0.00, 1.0, 0.28, 0.72),
                SpeedRampPoint("j1", 0.18, 4.8, 0.25, 0.75),
                SpeedRampPoint("j2", 0.34, 0.38, 0.28, 0.72),
                SpeedRampPoint("j3", 0.52, 4.5, 0.25, 0.75),
                SpeedRampPoint("j4", 0.70, 0.42, 0.28, 0.72),
                SpeedRampPoint("j5", 0.86, 4.2, 0.28, 0.72),
                SpeedRampPoint("j6", 1.00, 1.0, 0.30, 0.70)
            )
        ),
        SpeedRampPreset(
            id = "FLASH_IN",
            name = "Flash In",
            tagline = "6x whip-in → silky 1.0x settle",
            accentHex = 0xFF00E676L,
            nodes = listOf(
                SpeedRampPoint("fi0", 0.00, 6.2, 0.22, 0.78),
                SpeedRampPoint("fi1", 0.28, 2.1, 0.45, 0.55),
                SpeedRampPoint("fi2", 0.55, 1.0, 0.50, 0.50),
                SpeedRampPoint("fi3", 1.00, 1.0, 0.45, 0.55)
            )
        ),
        SpeedRampPreset(
            id = "FLASH_OUT",
            name = "Flash Out",
            tagline = "Steady build → 6x whip exit",
            accentHex = 0xFF29B6F6L,
            nodes = listOf(
                SpeedRampPoint("fo0", 0.00, 1.0, 0.50, 0.50),
                SpeedRampPoint("fo1", 0.48, 1.0, 0.55, 0.45),
                SpeedRampPoint("fo2", 0.76, 2.4, 0.42, 0.58),
                SpeedRampPoint("fo3", 1.00, 6.4, 0.25, 0.75)
            )
        ),
        SpeedRampPreset(
            id = "VELOCITY_DROP",
            name = "Velocity Drop",
            tagline = "Beat-drop snap into smooth slow",
            accentHex = 0xFFFF5252L,
            nodes = listOf(
                SpeedRampPoint("v0", 0.00, 3.8, 0.38, 0.62),
                SpeedRampPoint("v1", 0.25, 4.6, 0.22, 0.78),
                SpeedRampPoint("v2", 0.40, 0.24, 0.55, 0.45),
                SpeedRampPoint("v3", 0.74, 0.32, 0.48, 0.52),
                SpeedRampPoint("v4", 1.00, 1.6, 0.42, 0.58)
            )
        ),
        SpeedRampPreset(
            id = "HYPER_WAVE",
            name = "Hyper Wave",
            tagline = "Rolling timelapse speed wave",
            accentHex = 0xFF40C4FFL,
            nodes = listOf(
                SpeedRampPoint("w0", 0.00, 1.2, 0.48, 0.52),
                SpeedRampPoint("w1", 0.26, 5.4, 0.48, 0.52),
                SpeedRampPoint("w2", 0.52, 1.1, 0.48, 0.52),
                SpeedRampPoint("w3", 0.78, 5.6, 0.48, 0.52),
                SpeedRampPoint("w4", 1.00, 1.2, 0.48, 0.52)
            )
        ),
        SpeedRampPreset(
            id = "DRAMATIC_DIP",
            name = "Dramatic Dip",
            tagline = "Near-freeze 0.12x focus moment",
            accentHex = 0xFFE040FBL,
            nodes = listOf(
                SpeedRampPoint("d0", 0.00, 1.4, 0.50, 0.50),
                SpeedRampPoint("d1", 0.30, 0.12, 0.60, 0.40),
                SpeedRampPoint("d2", 0.56, 0.12, 0.58, 0.42),
                SpeedRampPoint("d3", 0.80, 3.0, 0.45, 0.55),
                SpeedRampPoint("d4", 1.00, 1.0, 0.45, 0.55)
            )
        ),
        SpeedRampPreset(
            id = "CUSTOM",
            name = "Custom",
            tagline = "5 editable Bezier ramp nodes",
            accentHex = 0xFFB0BEC5L,
            nodes = listOf(
                SpeedRampPoint("c0", 0.00, 1.0, 0.45, 0.55),
                SpeedRampPoint("c1", 0.25, 1.0, 0.45, 0.55),
                SpeedRampPoint("c2", 0.50, 1.0, 0.45, 0.55),
                SpeedRampPoint("c3", 0.75, 1.0, 0.45, 0.55),
                SpeedRampPoint("c4", 1.00, 1.0, 0.45, 0.55)
            )
        )
    )

    fun findPreset(id: String): SpeedRampPreset? = presets.firstOrNull { it.id == id }

    /**
     * Maps playback speed in [0.1x .. 10.0x] onto normalized vertical graph coordinate [0f .. 1f]
     * using a base-10 logarithmic scale so 1.0x sits squarely at 0.5f,
     * giving equal visual precision to Slow-Mo (0.1x..1.0x) and Fast-Motion (1.0x..10.0x).
     */
    fun speedToNormY(speed: Float): Float {
        val clamped = speed.coerceIn(MIN_SPEED, MAX_SPEED)
        // log10(0.1) = -1, log10(1.0) = 0, log10(10.0) = +1 -> maps cleanly to [0f, 1f]
        val log10 = ln(clamped.toDouble()) / ln(10.0)
        return ((log10 + 1.0) * 0.5).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Inverse logarithmic mapping from normalized vertical coordinate [0f .. 1f] to speed [0.1x .. 10.0x].
     */
    fun normYToSpeed(normY: Float): Float {
        val clamped = normY.coerceIn(0f, 1f)
        val exp = (clamped * 2.0) - 1.0 // [-1 .. +1]
        return 10.0.pow(exp).toFloat().coerceIn(MIN_SPEED, MAX_SPEED)
    }

    /**
     * Returns the active sorted speed ramp points for a clip (falling back to preset nodes if needed).
     */
    fun activePointsFor(clip: TimelineClip?): List<SpeedRampPoint> {
        if (clip == null) return emptyList()
        if (clip.speedRampPoints.size >= 2) {
            return clip.speedRampPoints.sortedBy { it.position }
        }
        if (clip.speedCurve != "NONE" && clip.speedCurve.isNotBlank()) {
            return findPreset(clip.speedCurve)?.nodes.orEmpty()
        }
        return emptyList()
    }

    /**
     * Evaluates the smooth Cubic-Bezier ramped playback speed multiplier at normalized position [pos] in [0f..1f].
     */
    fun evaluateSpeedAtNorm(points: List<SpeedRampPoint>, pos: Float, fallbackSpeed: Float = 1.0f): Float {
        if (points.size < 2) return fallbackSpeed.coerceIn(MIN_SPEED, MAX_SPEED)
        val sorted = points.sortedBy { it.position }
        val p = pos.coerceIn(0f, 1f)
        if (p <= sorted.first().position.toFloat()) return sorted.first().speed.toFloat().coerceIn(MIN_SPEED, MAX_SPEED)
        if (p >= sorted.last().position.toFloat()) return sorted.last().speed.toFloat().coerceIn(MIN_SPEED, MAX_SPEED)

        for (i in 0 until sorted.lastIndex) {
            val a = sorted[i]
            val b = sorted[i + 1]
            val ax = a.position.toFloat()
            val bx = b.position.toFloat()
            if (p in ax..bx) {
                val span = (bx - ax).coerceAtLeast(1e-4f)
                val localT = ((p - ax) / span).coerceIn(0f, 1f)
                // Smooth horizontal-tangent Cubic Bezier S-curve controlled by node easeOut & easeIn tension!
                val easedT = KeyframeCurveEngine.evaluateCubicBezier(
                    t = localT,
                    x1 = a.easeOut.toFloat().coerceIn(0.05f, 0.95f),
                    y1 = 0f,
                    x2 = b.easeIn.toFloat().coerceIn(0.05f, 0.95f),
                    y2 = 1f
                )
                // Interpolate in log-speed space for perceptually silky speed ramps
                val nyA = speedToNormY(a.speed.toFloat())
                val nyB = speedToNormY(b.speed.toFloat())
                val ny = nyA + (nyB - nyA) * easedT
                return normYToSpeed(ny)
            }
        }
        return fallbackSpeed.coerceIn(MIN_SPEED, MAX_SPEED)
    }

    /**
     * Evaluates instantaneous playback speed for [clip] at timeline timestamp [playheadMs].
     */
    fun evaluateSpeedAt(clip: TimelineClip?, playheadMs: Long): Float {
        if (clip == null) return 1.0f
        val pts = activePointsFor(clip)
        if (pts.size < 2) return clip.speed.toFloat().coerceIn(MIN_SPEED, MAX_SPEED)
        val dur = clip.durationMs.coerceAtLeast(1L).toFloat()
        val norm = ((playheadMs - clip.startMs) / dur).coerceIn(0f, 1f)
        return evaluateSpeedAtNorm(pts, norm, clip.speed.toFloat())
    }

    /**
     * Numerically integrates the speed ramp curve to estimate the resulting ramped clip duration.
     */
    fun estimateRampedDurationMs(clip: TimelineClip?): Long {
        if (clip == null) return 0L
        val pts = activePointsFor(clip)
        if (pts.size < 2) {
            val spd = clip.speed.coerceIn(0.1, 10.0)
            return (clip.durationMs / spd).toLong().coerceAtLeast(300L)
        }
        val samples = 64
        var invSpeedSum = 0.0
        for (i in 0 until samples) {
            val t = (i + 0.5f) / samples.toFloat()
            val spd = evaluateSpeedAtNorm(pts, t, clip.speed.toFloat()).toDouble().coerceIn(0.1, 10.0)
            invSpeedSum += (1.0 / spd)
        }
        val avgFactor = invSpeedSum / samples.toDouble()
        return (clip.durationMs * avgFactor).toLong().coerceIn(300L, 120_000L)
    }

    /**
     * Average effective speed multiplier across the curve (used for legacy compatibility & summary chips).
     */
    fun averageEffectiveSpeed(points: List<SpeedRampPoint>): Double {
        if (points.size < 2) return 1.0
        val samples = 32
        var sum = 0.0
        for (i in 0 until samples) {
            val t = (i + 0.5f) / samples.toFloat()
            sum += evaluateSpeedAtNorm(points, t, 1.0f).toDouble()
        }
        return (sum / samples).coerceIn(0.1, 10.0)
    }

    fun formatSpeed(speed: Float): String = when {
        abs(speed - 1f) < 0.03f -> "1.0x"
        speed < 1f -> "%.2fx".format(speed)
        else -> "%.1fx".format(speed)
    }
}
