package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.data.model.KeyframePoint
import com.example.data.model.TimelineClip
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import kotlin.math.abs

enum class KeyframeProperty(
    val label: String,
    val shortLabel: String,
    val minValue: Float,
    val maxValue: Float,
    val defaultValue: Float,
    val stepSize: Float,
    val accentColor: Color
) {
    SCALE("Scale", "Scale", 0.25f, 3.0f, 1.0f, 0.05f, NeonCyan),
    POSITION_X("Position X", "Pos X", -0.85f, 0.85f, 0.0f, 0.02f, NeonMagenta),
    POSITION_Y("Position Y", "Pos Y", -0.85f, 0.85f, 0.0f, 0.02f, StudioEmerald),
    ROTATION("Rotation", "Rotate", -180f, 180f, 0.0f, 5.0f, StudioAmber),
    OPACITY("Opacity", "Opacity", 0.0f, 1.0f, 1.0f, 0.05f, NeonViolet);

    fun readFrom(kf: KeyframePoint): Float = when (this) {
        SCALE -> kf.scale.toFloat()
        POSITION_X -> kf.offsetX.toFloat()
        POSITION_Y -> kf.offsetY.toFloat()
        ROTATION -> kf.rotationDeg.toFloat()
        OPACITY -> kf.opacity.toFloat()
    }

    fun readFromClip(clip: TimelineClip?): Float = when (this) {
        SCALE -> clip?.scale?.toFloat() ?: 1.0f
        POSITION_X -> clip?.offsetX?.toFloat() ?: 0.0f
        POSITION_Y -> clip?.offsetY?.toFloat() ?: 0.0f
        ROTATION -> clip?.rotationDeg?.toFloat() ?: 0.0f
        OPACITY -> clip?.opacity?.toFloat() ?: 1.0f
    }

    fun writeTo(kf: KeyframePoint, value: Float): KeyframePoint {
        val clamped = value.coerceIn(minValue, maxValue).toDouble()
        return when (this) {
            SCALE -> kf.copy(scale = clamped)
            POSITION_X -> kf.copy(offsetX = clamped)
            POSITION_Y -> kf.copy(offsetY = clamped)
            ROTATION -> kf.copy(rotationDeg = clamped)
            OPACITY -> kf.copy(opacity = clamped)
        }
    }

    fun normalize(value: Float): Float =
        ((value - minValue) / (maxValue - minValue)).coerceIn(-0.35f, 1.35f)

    fun denormalize(norm: Float): Float =
        (minValue + norm * (maxValue - minValue)).coerceIn(minValue, maxValue)

    fun formatValue(value: Float): String = when (this) {
        SCALE -> "%.2fx".format(value)
        POSITION_X, POSITION_Y -> "%+.0f%%".format(value * 100f)
        ROTATION -> "%+.0f°".format(value)
        OPACITY -> "${(value * 100f).toInt()}%"
    }
}

data class EasingCurvePreset(
    val id: String,
    val name: String,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val isHold: Boolean = false
)

data class EvaluatedKeyframeTransform(
    val scale: Float,
    val opacity: Float,
    val rotationDeg: Float,
    val offsetX: Float,
    val offsetY: Float
)

object KeyframeCurveEngine {

    val easingPresets: List<EasingCurvePreset> = listOf(
        EasingCurvePreset("LINEAR", "Linear", 0.25f, 0.25f, 0.75f, 0.75f),
        EasingCurvePreset("EASE_IN_OUT", "Smooth", 0.42f, 0.0f, 0.58f, 1.0f),
        EasingCurvePreset("EASE_OUT", "Ease Out", 0.0f, 0.0f, 0.58f, 1.0f),
        EasingCurvePreset("EASE_IN", "Ease In", 0.42f, 0.0f, 1.0f, 1.0f),
        EasingCurvePreset("EASE_OUT_EXPO", "Expo Out", 0.16f, 1.0f, 0.30f, 1.0f),
        EasingCurvePreset("EASE_IN_EXPO", "Expo In", 0.70f, 0.0f, 0.84f, 0.0f),
        EasingCurvePreset("CINEMA_DRIFT", "Cinema S", 0.65f, 0.0f, 0.35f, 1.0f),
        EasingCurvePreset("SNAP_FAST", "Whip Snap", 0.85f, 0.0f, 0.15f, 1.0f),
        EasingCurvePreset("OVERSHOOT", "Overshoot", 0.34f, 1.48f, 0.64f, 1.0f),
        EasingCurvePreset("ANTICIPATE", "Anticipate", 0.36f, -0.45f, 0.66f, 1.0f),
        EasingCurvePreset("ELASTIC_POP", "Elastic", 0.22f, 1.55f, 0.36f, 0.82f),
        EasingCurvePreset("SLOW_MO_MID", "Slow Mid", 0.05f, 0.90f, 0.95f, 0.10f),
        EasingCurvePreset("RAMP_PUNCH", "Punch", 0.12f, 0.95f, 0.24f, 1.0f),
        EasingCurvePreset("HOLD", "Step Hold", 0.0f, 0.0f, 1.0f, 0.0f, isHold = true)
    )

    fun findPreset(id: String): EasingCurvePreset? = easingPresets.firstOrNull { it.id == id }

    /**
     * Evaluates a standard 1D-time Cubic Bezier easing curve defined by
     * P0=(0,0), P1=(x1,y1), P2=(x2,y2), P3=(1,1) at normalized time t in [0, 1].
     * Solves B_x(u) = t using Newton-Raphson with binary-search fallback so
     * curves with overshoot (y > 1) or anticipation (y < 0) stay exact and smooth.
     */
    fun evaluateCubicBezier(
        t: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        isHold: Boolean = false
    ): Float {
        if (t <= 0f) return 0f
        if (t >= 1f) return 1f
        if (isHold) return 0f

        val cx1 = x1.coerceIn(0f, 1f)
        val cx2 = x2.coerceIn(0f, 1f)

        // Fast path for linear
        if (abs(cx1 - y1) < 0.002f && abs(cx2 - y2) < 0.002f) return t

        var u = t
        for (i in 0 until 6) {
            val x = sampleBezierAxis(u, cx1, cx2) - t
            if (abs(x) < 1e-4f) break
            val dx = sampleBezierDerivative(u, cx1, cx2)
            if (abs(dx) < 1e-5f) break
            u = (u - x / dx).coerceIn(0f, 1f)
        }

        // Binary search refinement if Newton didn't converge tightly
        if (abs(sampleBezierAxis(u, cx1, cx2) - t) > 1e-3f) {
            var lo = 0f
            var hi = 1f
            u = t
            for (i in 0 until 12) {
                val mid = (lo + hi) * 0.5f
                val x = sampleBezierAxis(mid, cx1, cx2)
                if (x < t) lo = mid else hi = mid
                u = mid
            }
        }

        return sampleBezierAxis(u, y1, y2)
    }

    private fun sampleBezierAxis(u: Float, p1: Float, p2: Float): Float {
        val inv = 1f - u
        return (3f * inv * inv * u * p1) + (3f * inv * u * u * p2) + (u * u * u)
    }

    private fun sampleBezierDerivative(u: Float, p1: Float, p2: Float): Float {
        val inv = 1f - u
        return 3f * inv * inv * p1 + 6f * inv * u * (p2 - p1) + 3f * u * u * (1f - p2)
    }

    fun evaluateSegmentProgress(startKf: KeyframePoint, linearT: Float): Float {
        val isHold = startKf.easingPreset == "HOLD"
        return evaluateCubicBezier(
            t = linearT.coerceIn(0f, 1f),
            x1 = startKf.bezierX1.toFloat(),
            y1 = startKf.bezierY1.toFloat(),
            x2 = startKf.bezierX2.toFloat(),
            y2 = startKf.bezierY2.toFloat(),
            isHold = isHold
        )
    }

    /**
     * Computes instantaneous easing velocity |d(easedT)/dt| normalized into [0f, 1f]
     * for plotting the speed/acceleration bell curve alongside the value spline.
     */
    fun evaluateSegmentVelocity(startKf: KeyframePoint, linearT: Float): Float {
        if (startKf.easingPreset == "HOLD") return 0f
        val eps = 0.015f
        val t0 = (linearT - eps).coerceIn(0f, 1f)
        val t1 = (linearT + eps).coerceIn(0f, 1f)
        val dt = (t1 - t0).coerceAtLeast(0.001f)
        val dy = abs(evaluateSegmentProgress(startKf, t1) - evaluateSegmentProgress(startKf, t0))
        // Normalize typical velocities (0..3.5x linear speed) cleanly into 0..1
        return ((dy / dt) / 3.2f).coerceIn(0f, 1f)
    }

    /**
     * Returns keyframes scoped to [clip] (including legacy global keyframes with empty clipId
     * whose timestamp lies inside or across the project).
     */
    fun keyframesForClip(allKeyframes: List<KeyframePoint>, clip: TimelineClip?): List<KeyframePoint> {
        if (allKeyframes.isEmpty()) return emptyList()
        val cid = clip?.clipId.orEmpty()
        return allKeyframes
            .filter { it.clipId.isEmpty() || it.clipId == cid }
            .sortedBy { it.timeMs }
    }

    /**
     * Evaluates smooth Cubic-Bezier interpolated transform properties at [playheadMs] for [activeClip].
     */
    fun evaluateTransformAt(
        allKeyframes: List<KeyframePoint>,
        playheadMs: Long,
        activeClip: TimelineClip?
    ): EvaluatedKeyframeTransform {
        val base = EvaluatedKeyframeTransform(
            scale = activeClip?.scale?.toFloat() ?: 1f,
            opacity = activeClip?.opacity?.toFloat() ?: 1f,
            rotationDeg = activeClip?.rotationDeg?.toFloat() ?: 0f,
            offsetX = activeClip?.offsetX?.toFloat() ?: 0f,
            offsetY = activeClip?.offsetY?.toFloat() ?: 0f
        )
        val sorted = keyframesForClip(allKeyframes, activeClip)
        if (sorted.isEmpty()) return base
        if (sorted.size == 1) {
            val k = sorted.first()
            return EvaluatedKeyframeTransform(
                scale = k.scale.toFloat(),
                opacity = k.opacity.toFloat(),
                rotationDeg = k.rotationDeg.toFloat(),
                offsetX = k.offsetX.toFloat(),
                offsetY = k.offsetY.toFloat()
            )
        }
        if (playheadMs <= sorted.first().timeMs) {
            val k = sorted.first()
            return EvaluatedKeyframeTransform(
                scale = k.scale.toFloat(),
                opacity = k.opacity.toFloat(),
                rotationDeg = k.rotationDeg.toFloat(),
                offsetX = k.offsetX.toFloat(),
                offsetY = k.offsetY.toFloat()
            )
        }
        if (playheadMs >= sorted.last().timeMs) {
            val k = sorted.last()
            return EvaluatedKeyframeTransform(
                scale = k.scale.toFloat(),
                opacity = k.opacity.toFloat(),
                rotationDeg = k.rotationDeg.toFloat(),
                offsetX = k.offsetX.toFloat(),
                offsetY = k.offsetY.toFloat()
            )
        }
        for (i in 0 until sorted.lastIndex) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (playheadMs in a.timeMs..b.timeMs) {
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toFloat()
                val linearT = ((playheadMs - a.timeMs) / span).coerceIn(0f, 1f)
                val easedT = evaluateSegmentProgress(a, linearT)
                fun lerp(v1: Double, v2: Double) = (v1 + (v2 - v1) * easedT).toFloat()
                return EvaluatedKeyframeTransform(
                    scale = lerp(a.scale, b.scale).coerceIn(0.12f, 4.5f),
                    opacity = lerp(a.opacity, b.opacity).coerceIn(0f, 1f),
                    rotationDeg = lerp(a.rotationDeg, b.rotationDeg),
                    offsetX = lerp(a.offsetX, b.offsetX).coerceIn(-1.4f, 1.4f),
                    offsetY = lerp(a.offsetY, b.offsetY).coerceIn(-1.4f, 1.4f)
                )
            }
        }
        return base
    }

    /**
     * Evaluates a single [property] value at [timeMs] across [sortedClipKeyframes] for graph plotting.
     */
    fun evaluatePropertyAt(
        sortedClipKeyframes: List<KeyframePoint>,
        property: KeyframeProperty,
        timeMs: Long,
        fallback: Float
    ): Float {
        if (sortedClipKeyframes.isEmpty()) return fallback
        if (sortedClipKeyframes.size == 1 || timeMs <= sortedClipKeyframes.first().timeMs) {
            return property.readFrom(sortedClipKeyframes.first())
        }
        if (timeMs >= sortedClipKeyframes.last().timeMs) {
            return property.readFrom(sortedClipKeyframes.last())
        }
        for (i in 0 until sortedClipKeyframes.lastIndex) {
            val a = sortedClipKeyframes[i]
            val b = sortedClipKeyframes[i + 1]
            if (timeMs in a.timeMs..b.timeMs) {
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toFloat()
                val linearT = ((timeMs - a.timeMs) / span).coerceIn(0f, 1f)
                val easedT = evaluateSegmentProgress(a, linearT)
                val va = property.readFrom(a)
                val vb = property.readFrom(b)
                return va + (vb - va) * easedT
            }
        }
        return fallback
    }
}
