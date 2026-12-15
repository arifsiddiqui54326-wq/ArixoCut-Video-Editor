package com.example.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.model.LutPreset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun buildPresetColorFilter(preset: LutPreset, intensity: Float = 1f): ColorFilter? {
    if (preset.id == "none" || intensity < 0.02f) return null
    val t = intensity.coerceIn(0f, 1f)
    val cm = ColorMatrix()
    cm.setToSaturation((1f + preset.saturation * t).coerceIn(0f, 2.5f))
    val contrast = (1f + preset.contrast * 0.65f * t).coerceIn(0.45f, 2.4f)
    val r = (1f + (preset.redScale - 1f) * t) * contrast
    val g = (1f + (preset.greenScale - 1f) * t) * contrast
    val b = (1f + (preset.blueScale - 1f) * t) * contrast
    val off = (1f - contrast) * 44f + preset.brightnessOffset * t
    val mat = ColorMatrix(
        floatArrayOf(
            r, 0f, 0f, 0f, off,
            0f, g, 0f, 0f, off,
            0f, 0f, b, 0f, off,
            0f, 0f, 0f, 1f, 0f
        )
    )
    cm.timesAssign(mat)
    return ColorFilter.colorMatrix(cm)
}

data class AnimationMotionResult(
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val alpha: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotationZ: Float = 0f,
    val rotationX: Float = 0f,
    val rotationY: Float = 0f,
    val flashAlpha: Float = 0f,
    val glitchIntensity: Float = 0f,
    val maskStyle: String = "NONE",
    val maskAmount: Float = 0f
) {
    val scale: Float get() = (scaleX + scaleY) * 0.5f
}

fun computeAnimationMotion(
    motionStyle: String,
    group: String,
    t: Float,
    phase: Float
): AnimationMotionResult {
    val inv = (1f - t).coerceIn(0f, 1f)
    return when (motionStyle) {
        "NONE" -> AnimationMotionResult()
        "FADE_IN" -> AnimationMotionResult(alpha = t)
        "FADE_OUT" -> AnimationMotionResult(alpha = if (group == "OUT") inv else t)
        "ZOOM_IN" -> AnimationMotionResult(scaleX = 0.45f + 0.55f * t, scaleY = 0.45f + 0.55f * t)
        "CRASH_ZOOM_IN" -> AnimationMotionResult(scaleX = 1.9f - 0.9f * t, scaleY = 1.9f - 0.9f * t, alpha = (t * 2f).coerceIn(0f, 1f))
        "CRASH_ZOOM_OUT" -> AnimationMotionResult(scaleX = 1f + t * 0.95f, scaleY = 1f + t * 0.95f, alpha = inv)
        "ZOOM_OUT", "SHRINK_OUT" -> AnimationMotionResult(scaleX = 1f - 0.65f * t, scaleY = 1f - 0.65f * t, alpha = 1f - t * 0.6f)
        "ELASTIC_IN" -> {
            val s = 1f + sin(t * PI.toFloat() * 2.5f) * inv * 0.42f
            AnimationMotionResult(scaleX = (0.5f + 0.5f * t) * s, scaleY = (0.5f + 0.5f * t) * s)
        }
        "DROP_IN" -> {
            val bounce = abs(sin(inv * PI.toFloat() * 2f)) * inv * 0.45f
            AnimationMotionResult(offsetY = -bounce - inv * 0.35f)
        }
        "STRETCH_IN" -> AnimationMotionResult(scaleX = 1f + inv * 0.55f, scaleY = 1f - inv * 0.38f)
        "STRETCH_OUT" -> AnimationMotionResult(scaleX = 1f + t * 0.6f, scaleY = 1f - t * 0.5f, alpha = inv)
        "SLIDE_UP" -> AnimationMotionResult(offsetY = inv * 0.85f)
        "SLIDE_DOWN_IN" -> AnimationMotionResult(offsetY = -inv * 0.85f)
        "SLIDE_DOWN" -> AnimationMotionResult(offsetY = t * 0.85f)
        "SLIDE_UP_OUT" -> AnimationMotionResult(offsetY = -t * 0.85f)
        "SLIDE_LEFT_IN" -> AnimationMotionResult(offsetX = inv * 0.85f)
        "SLIDE_RIGHT_IN" -> AnimationMotionResult(offsetX = -inv * 0.85f)
        "SLIDE_LEFT_OUT" -> AnimationMotionResult(offsetX = -t * 0.85f)
        "SLIDE_RIGHT_OUT" -> AnimationMotionResult(offsetX = t * 0.85f)
        "SPIN_IN" -> AnimationMotionResult(rotationZ = -inv * 180f, scaleX = 0.4f + 0.6f * t, scaleY = 0.4f + 0.6f * t)
        "SPIN_OUT" -> AnimationMotionResult(rotationZ = t * 180f, scaleX = 1f - t * 0.6f, scaleY = 1f - t * 0.6f, alpha = inv)
        "SPIRAL_IN" -> AnimationMotionResult(rotationZ = -inv * 320f, scaleX = 0.25f + 0.75f * t, scaleY = 0.25f + 0.75f * t)
        "SPIRAL_OUT" -> AnimationMotionResult(rotationZ = t * 320f, scaleX = 1f - 0.75f * t, scaleY = 1f - 0.75f * t, alpha = inv)
        "ROCK_VERT" -> AnimationMotionResult(offsetY = -sin(t * PI.toFloat()) * 0.28f, scaleX = 1.1f, scaleY = 1.1f)
        "SWING_IN" -> AnimationMotionResult(rotationZ = sin(inv * PI.toFloat() * 2f) * 32f)
        "SWING_OUT" -> AnimationMotionResult(rotationZ = t * 48f, offsetX = t * 0.55f, alpha = inv)
        "SHAKE_IN" -> AnimationMotionResult(offsetX = sin(t * 32f) * inv * 0.16f, rotationZ = cos(t * 26f) * inv * 8f)
        "LIGHT_FLASH_IN" -> AnimationMotionResult(flashAlpha = inv * 0.92f)
        "LIGHT_FLASH_OUT" -> AnimationMotionResult(flashAlpha = t * 0.92f)
        "NEON_FLICKER" -> AnimationMotionResult(flashAlpha = abs(sin(phase * 6f)) * 0.50f, alpha = 0.78f + abs(sin(phase * 6f)) * 0.22f)
        "WARM_FLASH", "PRISM_FLASH" -> AnimationMotionResult(flashAlpha = sin(t * PI.toFloat()) * 0.72f, scaleX = 1.08f, scaleY = 1.08f)
        "LASER_SCAN_IN" -> AnimationMotionResult(maskStyle = "LASER", maskAmount = inv)
        "LIGHT_STROBE" -> AnimationMotionResult(flashAlpha = if (sin(phase * 7f) > 0.25f) 0.62f else 0f)
        "GLITCH_IN", "GLITCH_OUT", "GLITCH_COMBO" -> AnimationMotionResult(offsetX = sin(phase * 15f) * 0.10f, glitchIntensity = 1f)
        "GLITCH_SLICE_IN", "RGB_SNAP" -> AnimationMotionResult(offsetX = if (sin(phase * 11f) > 0.35f) 0.14f else -0.08f, scaleX = 1.08f, scaleY = 1.08f, glitchIntensity = 1f)
        "TV_ON_IN" -> AnimationMotionResult(scaleY = 0.06f + 0.94f * t, flashAlpha = inv * 0.6f)
        "TV_OFF_OUT" -> AnimationMotionResult(scaleY = (1f - t * 0.94f).coerceAtLeast(0.04f), flashAlpha = t * 0.55f)
        "PIXEL_POP" -> AnimationMotionResult(scaleX = if (sin(phase * 8f) > 0f) 1.12f else 0.92f, scaleY = if (sin(phase * 8f) > 0f) 0.92f else 1.12f, glitchIntensity = 0.8f)
        "MASK_WIPE_IN", "MASK_SPLIT_IN" -> AnimationMotionResult(maskStyle = "SPLIT", maskAmount = inv)
        "MASK_SPLIT_OUT" -> AnimationMotionResult(maskStyle = "SPLIT", maskAmount = t)
        "MASK_SPLIT_PULSE" -> AnimationMotionResult(maskStyle = "SPLIT", maskAmount = abs(sin(phase * 2f)) * 0.65f)
        "MASK_CIRCLE_IN" -> AnimationMotionResult(maskStyle = "CIRCLE", maskAmount = inv)
        "MASK_CIRCLE_OUT" -> AnimationMotionResult(maskStyle = "CIRCLE", maskAmount = t)
        "MASK_PULSE" -> AnimationMotionResult(maskStyle = "CIRCLE", maskAmount = abs(sin(phase * 2f)) * 0.7f)
        "MASK_HEART_IN" -> AnimationMotionResult(maskStyle = "HEART", maskAmount = inv)
        "MASK_HEART_OUT" -> AnimationMotionResult(maskStyle = "HEART", maskAmount = t)
        "MASK_HEART_PULSE" -> AnimationMotionResult(maskStyle = "HEART", maskAmount = abs(sin(phase * 2f)) * 0.7f)
        "MASK_DIAMOND_IN" -> AnimationMotionResult(maskStyle = "DIAMOND", maskAmount = inv)
        "MASK_DIAMOND_OUT" -> AnimationMotionResult(maskStyle = "DIAMOND", maskAmount = t)
        "MASK_DIAMOND_PULSE" -> AnimationMotionResult(maskStyle = "DIAMOND", maskAmount = abs(sin(phase * 2f)) * 0.7f)
        "MASK_BLINDS_IN" -> AnimationMotionResult(maskStyle = "BLINDS", maskAmount = inv)
        "MASK_BLINDS_OUT" -> AnimationMotionResult(maskStyle = "BLINDS", maskAmount = t)
        "MASK_BLINDS_PULSE" -> AnimationMotionResult(maskStyle = "BLINDS", maskAmount = abs(sin(phase * 2f)) * 0.7f)
        "MASK_DIAG_IN" -> AnimationMotionResult(maskStyle = "DIAGONAL", maskAmount = inv)
        "MASK_DIAG_OUT" -> AnimationMotionResult(maskStyle = "DIAGONAL", maskAmount = t)
        "MASK_DIAG_PULSE" -> AnimationMotionResult(maskStyle = "DIAGONAL", maskAmount = abs(sin(phase * 2f)) * 0.7f)
        "FLIP_3D_IN" -> AnimationMotionResult(rotationY = inv * 90f)
        "FLIP_3D_OUT" -> AnimationMotionResult(rotationY = -t * 90f)
        "FLIP_3D_X_IN" -> AnimationMotionResult(rotationX = inv * 90f)
        "FLIP_3D_X_OUT" -> AnimationMotionResult(rotationX = -t * 90f)
        "DOOR_3D_IN" -> AnimationMotionResult(rotationY = -inv * 78f, scaleX = 0.78f + 0.22f * t, scaleY = 0.78f + 0.22f * t)
        "TILT_3D_IN" -> AnimationMotionResult(rotationX = inv * 50f, rotationY = inv * 32f, offsetY = inv * 0.3f)
        "TILT_3D_OUT" -> AnimationMotionResult(rotationX = -t * 50f, rotationY = -t * 32f, scaleX = 1f - t * 0.3f, scaleY = 1f - t * 0.3f)
        "VIBRATE_HARD" -> AnimationMotionResult(offsetX = sin(phase * 20f) * 0.10f, offsetY = cos(phase * 23f) * 0.09f, rotationZ = sin(phase * 18f) * 5f)
        "VIBRATE_MICRO" -> AnimationMotionResult(offsetX = sin(phase * 28f) * 0.045f, offsetY = cos(phase * 30f) * 0.045f)
        "HEARTBEAT" -> {
            val s = 1f + abs(sin(phase * 4f)) * 0.22f
            AnimationMotionResult(scaleX = s, scaleY = s)
        }
        "PENDULUM" -> AnimationMotionResult(rotationZ = sin(phase * 2f) * 16f, scaleX = 1.14f, scaleY = 1.14f)
        "PENDULUM_FAST" -> AnimationMotionResult(rotationZ = sin(phase * 4f) * 20f, scaleX = 1.16f, scaleY = 1.16f)
        "BOUNCE_BEAT" -> {
            val s = 1f + abs(sin(phase * 3f)) * 0.18f
            AnimationMotionResult(scaleX = s, scaleY = s)
        }
        "JELLY_LOOP" -> AnimationMotionResult(scaleX = 1f + sin(phase * 4f) * 0.18f, scaleY = 1f - sin(phase * 4f) * 0.16f)
        "WAVE_LOOP" -> AnimationMotionResult(offsetX = sin(phase * 2f) * 0.14f, offsetY = cos(phase * 2f) * 0.10f, rotationZ = sin(phase * 2f) * 8f)
        "ZOOM_PULSE" -> {
            val s = 1.06f + sin(phase * 2f) * 0.14f
            AnimationMotionResult(scaleX = s, scaleY = s)
        }
        "DISTORT_RIGHT" -> AnimationMotionResult(rotationY = sin(phase * 2f) * 30f, offsetX = cos(phase * 2f) * 0.10f)
        "FLOAT_3D" -> AnimationMotionResult(rotationY = cos(phase) * 24f, offsetY = sin(phase * 2f) * 0.10f)
        "SWAY_BASIC" -> AnimationMotionResult(offsetX = sin(phase * 2f) * 0.16f)
        "BREATHE" -> {
            val s = 1.08f + sin(phase) * 0.10f
            AnimationMotionResult(scaleX = s, scaleY = s)
        }
        "SLIDE_BOUNCE" -> AnimationMotionResult(offsetY = sin(phase * 3f) * 0.16f)
        "LEVITATE" -> AnimationMotionResult(offsetY = sin(phase * 1.5f) * 0.14f, scaleX = 0.94f, scaleY = 0.94f)
        "SPIN_3D_LOOP" -> AnimationMotionResult(rotationY = (phase / (2f * PI.toFloat())) * 360f)
        "ROCK_3D" -> AnimationMotionResult(rotationY = sin(phase * 2f) * 38f, rotationZ = cos(phase * 2f) * 7f)
        "ROCK_3D_X" -> AnimationMotionResult(rotationX = sin(phase * 2f) * 38f, scaleX = 1.06f, scaleY = 1.06f)
        else -> AnimationMotionResult()
    }
}

fun DrawScope.drawAnimationMaskOverlay(
    maskStyle: String,
    amount: Float,
    accent: Color
) {
    if (maskStyle == "NONE" || amount <= 0.02f) return
    val w = size.width
    val h = size.height
    when (maskStyle) {
        "SPLIT" -> {
            val bar = h * 0.5f * amount
            drawRect(Color.Black, Offset.Zero, Size(w, bar))
            drawRect(Color.Black, Offset(0f, h - bar), Size(w, bar))
            drawLine(accent.copy(alpha = 0.8f), Offset(0f, bar), Offset(w, bar), 2f)
            drawLine(accent.copy(alpha = 0.8f), Offset(0f, h - bar), Offset(w, h - bar), 2f)
        }
        "CIRCLE" -> {
            val rad = minOf(w, h) * 0.58f * (1f - amount * 0.72f)
            drawCircle(accent, radius = rad, style = Stroke(width = 3f))
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.88f * amount)),
                    center = Offset(w / 2f, h / 2f),
                    radius = rad.coerceAtLeast(6f)
                )
            )
        }
        "HEART" -> {
            val cx = w / 2f; val cy = h / 2f; val r = minOf(w, h) * 0.42f * (1f - amount * 0.5f)
            val path = Path().apply {
                moveTo(cx, cy + r * 0.65f)
                cubicTo(cx - r * 1.1f, cy, cx - r * 0.6f, cy - r * 0.85f, cx, cy - r * 0.25f)
                cubicTo(cx + r * 0.6f, cy - r * 0.85f, cx + r * 1.1f, cy, cx, cy + r * 0.65f)
                close()
            }
            drawPath(path, color = accent, style = Stroke(width = 3f))
        }
        "DIAMOND" -> {
            val cx = w / 2f; val cy = h / 2f; val r = minOf(w, h) * 0.45f * (1f - amount * 0.55f)
            val path = Path().apply {
                moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close()
            }
            drawPath(path, color = accent, style = Stroke(width = 3f))
        }
        "BLINDS" -> {
            val cols = 5
            val cw = w / cols
            for (i in 0 until cols) {
                drawRect(Color.Black.copy(alpha = 0.85f), Offset(i * cw, 0f), Size(cw * amount, h))
            }
        }
        "DIAGONAL" -> {
            val slash = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * amount, 0f)
                lineTo(0f, h * amount)
                close()
            }
            drawPath(slash, Color.Black.copy(alpha = 0.85f))
            drawLine(accent, Offset(w * amount, 0f), Offset(0f, h * amount), 3f)
        }
        "LASER" -> {
            val y = h * (1f - amount)
            drawLine(accent, Offset(0f, y), Offset(w, y), 4f)
            drawLine(Color.White, Offset(0f, y), Offset(w, y), 1.5f)
        }
    }
}

fun DrawScope.drawTransitionPeakOverlay(
    style: String,
    accent: Color,
    peak: Float,
    t: Float
) {
    if (peak <= 0.02f && style !in setOf("HEART_WIPE", "STAR_WIPE", "CLOCK_WIPE", "BLINDS", "DIAGONAL_WIPE", "QUAD_SPLIT", "MOSAIC_CUT")) return
    val w = size.width
    val h = size.height
    when (style) {
        "WHITE_FLASH" -> drawRect(Color.White.copy(alpha = peak * 0.92f))
        "BLACK_FADE" -> drawRect(Color.Black.copy(alpha = peak * 0.94f))
        "COLOR_FLASH" -> drawRect(accent.copy(alpha = peak * 0.82f))
        "LIGHT_LEAK", "FILM_BURN" -> {
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, accent.copy(alpha = peak * 0.88f), Color.White.copy(alpha = peak * 0.72f), Color.Transparent)
                )
            )
        }
        "PRISM_SWEEP" -> {
            drawRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFF00E5FF).copy(alpha = peak * 0.65f), Color(0xFFFF2D78).copy(alpha = peak * 0.65f), Color(0xFFFFE600).copy(alpha = peak * 0.65f))
                )
            )
        }
        "LASER_WIPE" -> {
            val lx = w * t
            drawLine(accent, Offset(lx, 0f), Offset(lx, h), strokeWidth = 6f)
            drawLine(Color.White, Offset(lx, 0f), Offset(lx, h), strokeWidth = 2f)
        }
        "GLITCH_CUT", "SLICE_GLITCH" -> {
            drawRect(Color(0xFF00E5FF).copy(alpha = peak * 0.6f), Offset(0f, h * 0.18f), Size(w, h * 0.14f))
            drawRect(Color(0xFFFF2D78).copy(alpha = peak * 0.6f), Offset(0f, h * 0.56f), Size(w, h * 0.13f))
            drawRect(accent.copy(alpha = peak * 0.45f), Offset(0f, h * 0.80f), Size(w, h * 0.08f))
        }
        "TV_OFF" -> {
            val barH = (h * 0.48f * peak)
            drawRect(Color.Black, Offset.Zero, Size(w, barH))
            drawRect(Color.Black, Offset(0f, h - barH), Size(w, barH))
            drawLine(Color.White.copy(alpha = peak), Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 4f)
        }
        "STATIC_CUT" -> {
            for (i in 0 until 28) {
                val sx = ((i * 37f + peak * 90f) % w)
                val sy = ((i * 53f + t * 80f) % h)
                drawRect(Color.White.copy(alpha = peak * 0.72f), Offset(sx, sy), Size(7f, 2.5f))
            }
        }
        "MOSAIC_CUT" -> {
            val step = w / 5f
            for (r in 0 until 5) {
                for (c in 0 until 5) {
                    if ((r + c) % 2 == 0) {
                        drawRect(accent.copy(alpha = peak * 0.52f), Offset(c * step, r * step), Size(step, step))
                    }
                }
            }
        }
        "SHUTTER" -> {
            drawRect(Color.Black.copy(alpha = peak * 0.92f))
            drawRect(Color.White.copy(alpha = peak * 0.75f), style = Stroke(width = 3.5f))
        }
        "BLINDS" -> {
            val stripes = 5
            val sw = w / stripes
            for (i in 0 until stripes) {
                drawRect(Color.Black.copy(alpha = peak * 0.88f), Offset(i * sw, 0f), Size(sw * peak, h))
            }
        }
        "QUAD_SPLIT" -> {
            drawLine(accent.copy(alpha = peak), Offset(w / 2f, 0f), Offset(w / 2f, h), 3.5f)
            drawLine(accent.copy(alpha = peak), Offset(0f, h / 2f), Offset(w, h / 2f), 3.5f)
        }
        "DIAGONAL_WIPE" -> {
            drawLine(accent.copy(alpha = peak), Offset(w * t, 0f), Offset(0f, h * t), 4f)
        }
        "CLOCK_WIPE" -> {
            drawArc(
                color = accent.copy(alpha = peak * 0.6f),
                startAngle = -90f,
                sweepAngle = 360f * t,
                useCenter = true,
                style = Stroke(width = 3.5f)
            )
        }
        "RIPPLE_CUT", "WAVE_CUT", "INK_BLEED" -> {
            drawCircle(accent.copy(alpha = peak * 0.78f), radius = minOf(w, h) * 0.52f * t, style = Stroke(width = 4f))
            drawCircle(Color.White.copy(alpha = peak * 0.55f), radius = minOf(w, h) * 0.30f * t, style = Stroke(width = 2.5f))
        }
        "HEART_WIPE" -> {
            if (peak > 0.05f) {
                val cx = w / 2f; val cy = h / 2f; val r = minOf(w, h) * 0.38f * (0.35f + t * 0.65f)
                val path = Path().apply {
                    moveTo(cx, cy + r * 0.65f)
                    cubicTo(cx - r * 1.1f, cy, cx - r * 0.6f, cy - r * 0.85f, cx, cy - r * 0.25f)
                    cubicTo(cx + r * 0.6f, cy - r * 0.85f, cx + r * 1.1f, cy, cx, cy + r * 0.65f)
                    close()
                }
                drawPath(path, color = accent.copy(alpha = peak * 0.9f), style = Stroke(width = 3.5f))
            }
        }
        "STAR_WIPE" -> {
            if (peak > 0.05f) {
                val cx = w / 2f; val cy = h / 2f; val r = minOf(w, h) * 0.44f * (0.3f + t * 0.7f)
                val path = Path().apply {
                    for (i in 0 until 10) {
                        val a = (i * 36.0 - 90.0) * PI / 180.0
                        val rad = if (i % 2 == 0) r else r * 0.42f
                        val px = cx + (cos(a) * rad).toFloat()
                        val py = cy + (sin(a) * rad).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(path, color = accent.copy(alpha = peak * 0.92f), style = Stroke(width = 3.5f))
            }
        }
        "BOX_ZOOM" -> {
            val inset = minOf(w, h) * 0.4f * (1f - t)
            drawRect(accent.copy(alpha = peak), Offset(inset, inset), Size(w - inset * 2f, h - inset * 2f), style = Stroke(3.5f))
        }
        "FILM_ROLL" -> {
            val y = h * t
            drawRect(Color.Black.copy(alpha = peak * 0.85f), Offset(0f, y - 6f), Size(w, 12f))
        }
    }
}

// =============================================================================
// 45+ GENUINELY DISTINCT PROCEDURAL VISUAL EFFECT SHADERS
// =============================================================================
fun DrawScope.drawEffectVisualStyle(
    renderStyle: String,
    accent: Color,
    secondary: Color,
    phase: Float,
    isThumbnail: Boolean = false,
    seed: Int = 0
) {
    val w = size.width
    val h = size.height
    val ds = if (isThumbnail) 0.58f else 1.25f
    val sOff = seed * 0.73f

    when (renderStyle) {
        "NONE" -> Unit

        "BLUR_HALO" -> {
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, accent.copy(alpha = 0.34f), secondary.copy(alpha = 0.42f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.62f
                )
            )
            drawCircle(Color.White.copy(alpha = 0.45f), minOf(w, h) * 0.34f, style = Stroke(3f * ds))
        }
        "DIAMOND_BLUR" -> {
            for (i in 0 until 5) {
                val dx = w * (0.2f + ((i * 23 + seed * 11) % 65) / 100f)
                val dy = h * (0.2f + ((i * 31 + seed * 17) % 60) / 100f)
                val r = (7f + (i % 3) * 4f) * ds
                val p = Path().apply {
                    moveTo(dx, dy - r); lineTo(dx + r, dy); lineTo(dx, dy + r); lineTo(dx - r, dy); close()
                }
                drawPath(p, color = (if (i % 2 == 0) accent else Color.White).copy(alpha = 0.55f))
            }
        }
        "BLUR_MOTION" -> {
            // Directional horizontal velocity streaks
            for (i in 0 until 7) {
                val y = h * (0.12f + i * 0.13f)
                val xOff = ((phase * 30f + i * 19f + seed * 11f) % (w * 0.4f))
                drawLine(
                    Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.65f), Color.Transparent)),
                    Offset(xOff, y),
                    Offset(xOff + w * 0.65f, y),
                    strokeWidth = (2.8f + (i % 3) * 1.4f) * ds,
                    cap = StrokeCap.Round
                )
            }
        }
        "ZOOM_BLUR" -> {
            val cx = w / 2f; val cy = h / 2f
            for (i in 0 until 14) {
                val a = (i * (360.0 / 14.0) + seed * 9.0) * PI / 180.0
                drawLine(
                    (if (i % 2 == 0) accent else Color.White).copy(alpha = 0.55f),
                    Offset(cx + (cos(a) * w * 0.18f).toFloat(), cy + (sin(a) * h * 0.18f).toFloat()),
                    Offset(cx + (cos(a) * w * 0.62f).toFloat(), cy + (sin(a) * h * 0.62f).toFloat()),
                    strokeWidth = 2.6f * ds,
                    cap = StrokeCap.Round
                )
            }
        }
        "BLUR_EDGE" -> {
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color.Transparent, accent.copy(alpha = 0.52f), secondary.copy(alpha = 0.62f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.58f
                )
            )
            drawRoundRect(
                accent.copy(alpha = 0.55f),
                Offset(w * 0.08f, h * 0.08f),
                Size(w * 0.84f, h * 0.84f),
                CornerRadius(18f, 18f),
                style = Stroke(2.2f * ds)
            )
        }
        "FIREWORKS" -> {
            val cx = w * (0.35f + (seed % 3) * 0.15f)
            val cy = h * (0.30f + (seed % 2) * 0.16f)
            val burst = ((phase + sOff) % (2f * PI.toFloat())) / (2f * PI.toFloat())
            val r = minOf(w, h) * (0.12f + burst * 0.36f)
            for (i in 0 until 14) {
                val a = (i * (360.0 / 14.0)) * PI / 180.0
                val sx = cx + (cos(a) * r * 0.3f).toFloat()
                val sy = cy + (sin(a) * r * 0.3f).toFloat()
                val ex = cx + (cos(a) * r).toFloat()
                val ey = cy + (sin(a) * r).toFloat()
                drawLine(if (i % 2 == 0) accent else secondary, Offset(sx, sy), Offset(ex, ey), 2.6f * ds, cap = StrokeCap.Round)
                drawCircle(Color.White, 2.2f * ds, Offset(ex, ey))
            }
        }
        "LANTERNS" -> {
            val count = if (isThumbnail) 5 else 12
            for (i in 0 until count) {
                val lx = ((i * 53f + seed * 19f + sin(phase + i) * 8f) % w)
                val ly = h - ((i * 47f + phase * 24f) % h)
                drawCircle(accent.copy(alpha = 0.35f), 11f * ds, Offset(lx, ly))
                drawRoundRect(
                    color = secondary.copy(alpha = 0.90f),
                    topLeft = Offset(lx - 4.5f * ds, ly - 6.5f * ds),
                    size = Size(9f * ds, 13f * ds),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        "SPARKLE_GOLD" -> {
            val count = if (isThumbnail) 7 else 18
            for (i in 0 until count) {
                val sx = ((i * 43f + seed * 23f + phase * 14f) % w)
                val sy = ((i * 59f + sin(phase + i) * 12f + h) % h)
                val sz = (4.5f + abs(sin(phase * 2.5f + i)) * 6.5f) * ds
                val col = if (i % 2 == 0) accent else Color.White
                drawLine(col, Offset(sx - sz, sy), Offset(sx + sz, sy), 2.2f * ds, cap = StrokeCap.Round)
                drawLine(col, Offset(sx, sy - sz), Offset(sx, sy + sz), 2.2f * ds, cap = StrokeCap.Round)
            }
        }
        "SPARKLE_DIAMOND" -> {
            val count = if (isThumbnail) 6 else 14
            for (i in 0 until count) {
                val sx = ((i * 51f + seed * 17f) % w)
                val sy = ((i * 47f + cos(phase + i) * 10f + h) % h)
                val sz = (5f + (i % 3) * 3.5f) * ds
                val diamond = Path().apply {
                    moveTo(sx, sy - sz); lineTo(sx + sz * 0.72f, sy); lineTo(sx, sy + sz); lineTo(sx - sz * 0.72f, sy); close()
                }
                drawPath(diamond, secondary.copy(alpha = 0.55f))
                drawPath(diamond, Color.White.copy(alpha = 0.90f), style = Stroke(1.5f * ds))
            }
        }
        "SPARKLE_CYAN" -> {
            val count = if (isThumbnail) 8 else 20
            for (i in 0 until count) {
                val sx = ((i * 37f + seed * 29f + phase * 16f) % w)
                val sy = ((i * 61f + sin(phase * 2f + i) * 9f + h) % h)
                val sz = (4f + abs(cos(phase * 3f + i)) * 6f) * ds
                drawLine(accent, Offset(sx - sz, sy - sz), Offset(sx + sz, sy + sz), 1.8f * ds, cap = StrokeCap.Round)
                drawLine(secondary, Offset(sx + sz, sy - sz), Offset(sx - sz, sy + sz), 1.8f * ds, cap = StrokeCap.Round)
                drawCircle(Color.White, 1.8f * ds, Offset(sx, sy))
            }
        }
        "STAR_CROSS" -> {
            val cx = w * (0.38f + (seed % 3) * 0.12f); val cy = h * 0.38f
            val r = minOf(w, h) * (0.28f + abs(sin(phase * 2f)) * 0.12f)
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.White, accent, Color.Transparent)), Offset(cx - r, cy), Offset(cx + r, cy), 3.5f * ds)
            drawLine(Brush.verticalGradient(listOf(Color.Transparent, accent, Color.White, accent, Color.Transparent)), Offset(cx, cy - r), Offset(cx, cy + r), 3.5f * ds)
            drawCircle(Color.White.copy(alpha = 0.8f), 4f * ds, Offset(cx, cy))
        }
        "HEARTS_FLOAT" -> {
            val count = if (isThumbnail) 5 else 14
            for (i in 0 until count) {
                val hx = ((i * 57f + seed * 17f + sin(phase + i) * 10f) % w)
                val hy = h - ((i * 49f + phase * 26f) % h)
                val r = (5.5f + (i % 3) * 2f) * ds
                val p = Path().apply {
                    moveTo(hx, hy + r * 0.65f)
                    cubicTo(hx - r * 1.1f, hy, hx - r * 0.6f, hy - r * 0.85f, hx, hy - r * 0.25f)
                    cubicTo(hx + r * 0.6f, hy - r * 0.85f, hx + r * 1.1f, hy, hx, hy + r * 0.65f)
                    close()
                }
                drawPath(p, color = (if (i % 2 == 0) accent else secondary).copy(alpha = 0.88f))
            }
        }
        "PETALS" -> {
            val count = if (isThumbnail) 9 else 22
            for (i in 0 until count) {
                val px = ((i * 47f + phase * 22f) % w)
                val py = ((i * 53f + phase * 30f) % h)
                drawOval(
                    color = (if (i % 2 == 0) accent else secondary).copy(alpha = 0.85f),
                    topLeft = Offset(px, py),
                    size = Size(7f * ds, 4.2f * ds)
                )
            }
        }
        "CONFETTI", "CONFETTI_DUCK" -> {
            val pal = listOf(accent, secondary, Color(0xFFFFEA00), Color(0xFF00E5FF), Color(0xFF00E676))
            val count = if (isThumbnail) 14 else 32
            for (i in 0 until count) {
                val px = ((i * 39f + sin(phase + i) * 10f + w) % w)
                val py = ((i * 51f + phase * 34f) % h)
                drawRect(pal[i % pal.size].copy(alpha = 0.9f), Offset(px, py), Size(5.5f * ds, 3.2f * ds))
            }
        }
        "SNOWFALL" -> {
            val count = if (isThumbnail) 14 else 36
            for (i in 0 until count) {
                val px = ((i * 43f + sin(phase + i) * 12f + w) % w)
                val py = ((i * 57f + phase * 24f) % h)
                val r = (2.4f + (i % 3) * 1.2f) * ds
                drawCircle(Color.White.copy(alpha = 0.90f), r, Offset(px, py))
                if (i % 3 == 0) {
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(px - r * 1.5f, py), Offset(px + r * 1.5f, py), 1.2f)
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(px, py - r * 1.5f), Offset(px, py + r * 1.5f), 1.2f)
                }
            }
        }
        "RAIN_STREAKS" -> {
            val count = if (isThumbnail) 12 else 28
            for (i in 0 until count) {
                val rx = ((i * 37f + seed * 13f) % w)
                val ry = ((i * 51f + phase * 62f) % h)
                drawLine(accent.copy(alpha = 0.78f), Offset(rx, ry), Offset(rx - 4f * ds, ry + 16f * ds), 2f * ds, cap = StrokeCap.Round)
            }
        }
        "MATRIX_RAIN" -> {
            val cols = if (isThumbnail) 7 else 16
            val cw = w / cols
            for (i in 0 until cols) {
                val y = ((i * 43f + phase * 48f) % h)
                drawRect(accent.copy(alpha = 0.68f), Offset(i * cw + 2f, y), Size(3.5f * ds, 18f * ds))
                drawRect(Color.White.copy(alpha = 0.85f), Offset(i * cw + 2f, y + 16f * ds), Size(3.5f * ds, 3.5f * ds))
            }
        }
        "BUBBLES_YELLOW" -> {
            val count = if (isThumbnail) 7 else 16
            for (i in 0 until count) {
                val bx = ((i * 53f + sin(phase + i) * 10f + w) % w)
                val by = h - ((i * 47f + phase * 22f) % h)
                val r = (5f + (i % 4) * 2.5f) * ds
                drawCircle(accent.copy(alpha = 0.25f), r, Offset(bx, by))
                drawCircle(accent.copy(alpha = 0.88f), r, Offset(bx, by), style = Stroke(2f))
                drawCircle(Color.White.copy(alpha = 0.85f), r * 0.25f, Offset(bx - r * 0.3f, by - r * 0.3f))
            }
        }
        "BOKEH_WARM", "BOKEH_MULTI", "PARTICLES_CYBER" -> {
            val count = if (isThumbnail) 9 else 20
            for (i in 0 until count) {
                val px = ((i * 59f + seed * 17f + phase * 18f) % w)
                val py = ((i * 71f + cos(phase + i) * 14f + h) % h)
                val rad = (if (renderStyle == "PARTICLES_CYBER") 3.2f else 6.5f + (i % 3) * 3f) * ds
                drawCircle((if (i % 2 == 0) accent else secondary).copy(alpha = 0.52f), rad, Offset(px, py))
            }
        }
        "AURORA_WAVE" -> {
            drawRect(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.52f), secondary.copy(alpha = 0.34f), Color.Transparent)
                )
            )
            val wave = Path().apply {
                moveTo(0f, h * 0.35f)
                cubicTo(w * 0.33f, h * (0.20f + sin(phase) * 0.08f), w * 0.66f, h * (0.48f - sin(phase) * 0.08f), w, h * 0.30f)
            }
            drawPath(wave, accent.copy(alpha = 0.85f), style = Stroke(5f * ds, cap = StrokeCap.Round))
        }
        "PRISM_RAINBOW" -> {
            drawRect(
                Brush.linearGradient(
                    listOf(
                        Color(0xFFFF1744).copy(alpha = 0.34f),
                        Color(0xFFFFEA00).copy(alpha = 0.32f),
                        Color(0xFF00E676).copy(alpha = 0.32f),
                        Color(0xFF00E5FF).copy(alpha = 0.34f),
                        Color(0xFFE040FB).copy(alpha = 0.36f)
                    )
                )
            )
        }
        "LENS_FLARE" -> {
            val fy = h * 0.40f
            drawLine(
                Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.White, accent, Color.Transparent)),
                Offset(0f, fy), Offset(w, fy), 6f * ds
            )
            drawCircle(Color.White.copy(alpha = 0.72f), 9f * ds, Offset(w * 0.5f, fy))
            drawCircle(secondary.copy(alpha = 0.40f), 6f * ds, Offset(w * 0.25f, fy + 10f * ds))
        }
        "GOD_RAYS" -> {
            for (i in 0 until 4) {
                val path = Path().apply {
                    moveTo(w * 0.1f, 0f)
                    lineTo(w * (0.22f + i * 0.24f), h)
                    lineTo(w * (0.34f + i * 0.24f), h)
                    close()
                }
                drawPath(path, Brush.verticalGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent)))
            }
        }
        "LIGHT_LEAK_WARM" -> {
            drawRect(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.65f), secondary.copy(alpha = 0.28f), Color.Transparent),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.78f, h * 0.65f)
                )
            )
            drawCircle(Color.White.copy(alpha = 0.35f), minOf(w, h) * 0.22f, Offset(w * 0.14f, h * 0.18f))
        }
        "HALATION" -> {
            val cx = w * 0.62f; val cy = h * 0.35f
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.65f), Color(0xFFFF3D00).copy(alpha = 0.50f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = minOf(w, h) * 0.46f
                ),
                radius = minOf(w, h) * 0.46f,
                center = Offset(cx, cy)
            )
        }
        "SOFT_BLOOM" -> {
            drawRect(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.34f), accent.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.65f
                )
            )
            drawCircle(accent.copy(alpha = 0.45f), minOf(w, h) * 0.38f, style = Stroke(2.4f * ds))
        }
        "DISCO_BEAMS" -> {
            for (i in 0 until 3) {
                val endX = w * (0.18f + i * 0.32f) + sin(phase * 2f + i) * w * 0.16f
                val cone = Path().apply {
                    moveTo(w * 0.5f, 0f)
                    lineTo(endX - w * 0.12f, h)
                    lineTo(endX + w * 0.12f, h)
                    close()
                }
                drawPath(cone, (if (i % 2 == 0) accent else secondary).copy(alpha = 0.36f))
            }
        }
        "LASER_BEAMS" -> {
            for (i in 0 until 4) {
                val ox = w * (0.1f + i * 0.26f)
                val tx = w - ox + sin(phase * 3f + i) * w * 0.15f
                drawLine(if (i % 2 == 0) accent else secondary, Offset(ox, 0f), Offset(tx, h), 2.8f * ds)
            }
        }
        "STROBE", "BEAT_STROBE" -> {
            val flash = abs(sin(phase * 4.5f)) * 0.54f
            drawRect(accent.copy(alpha = flash))
        }
        "GLITCH_RGB", "GLITCH_SLICE" -> {
            val bandY = ((phase / (2f * PI.toFloat())) * h) % h
            drawRect(accent.copy(alpha = 0.45f), Offset(0f, bandY), Size(w, 9f * ds))
            drawRect(secondary.copy(alpha = 0.45f), Offset(0f, (bandY + 15f * ds) % h), Size(w, 6f * ds))
            if (renderStyle == "GLITCH_SLICE") {
                drawRect(Color.White.copy(alpha = 0.45f), Offset(w * 0.2f, (bandY + 30f * ds) % h), Size(w * 0.6f, 3f * ds))
            }
        }
        "ANAGLYPH_3D" -> {
            drawRect(Color(0xFFFF1744).copy(alpha = 0.28f), Offset(-4f * ds, 0f), Size(w, h), style = Stroke(5f * ds))
            drawRect(Color(0xFF00E5FF).copy(alpha = 0.28f), Offset(4f * ds, 0f), Size(w, h), style = Stroke(5f * ds))
        }
        "TV_STATIC", "FILM_GRAIN" -> {
            val count = if (isThumbnail) 34 else 80
            for (i in 0 until count) {
                val gx = ((i * 71f + phase * 67f) % w)
                val gy = ((i * 89f + phase * 47f) % h)
                drawRect(
                    if (i % 2 == 0) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.45f),
                    Offset(gx, gy),
                    Size(if (renderStyle == "TV_STATIC") 4.5f * ds else 2f * ds, 2f * ds)
                )
            }
        }
        "FILM_SCRATCH" -> {
            val x1 = ((phase * 38f) % w)
            val x2 = ((phase * 21f + w * 0.5f) % w)
            drawLine(Color.White.copy(alpha = 0.65f), Offset(x1, 0f), Offset(x1, h), 1.6f)
            drawLine(accent.copy(alpha = 0.45f), Offset(x2, 0f), Offset(x2, h), 1.2f)
        }
        "VHS_RETRO", "CRT_LINES" -> {
            var y = 0f
            val step = if (isThumbnail) 5f else 8f
            while (y < h) {
                drawLine(Color.Black.copy(alpha = 0.30f), Offset(0f, y), Offset(w, y), 1.5f)
                y += step
            }
            if (renderStyle == "VHS_RETRO") {
                drawCircle(Color(0xFFFF3B30), 3.5f * ds, Offset(w * 0.16f, h * 0.16f))
            }
        }
        "SUPER8_FILM" -> {
            drawRect(Color.Black.copy(alpha = 0.80f), Offset.Zero, Size(w * 0.13f, h))
            drawRect(Color.Black.copy(alpha = 0.80f), Offset(w * 0.87f, 0f), Size(w * 0.13f, h))
            for (i in 0 until 4) {
                val sy = h * (0.10f + i * 0.24f)
                drawRoundRect(Color.White.copy(alpha = 0.82f), Offset(w * 0.03f, sy), Size(w * 0.07f, h * 0.11f), CornerRadius(2f, 2f))
                drawRoundRect(Color.White.copy(alpha = 0.82f), Offset(w * 0.90f, sy), Size(w * 0.07f, h * 0.11f), CornerRadius(2f, 2f))
            }
        }
        "BODY_AURA" -> {
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.Transparent, accent.copy(alpha = 0.60f), secondary.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(w / 2f, h / 2f),
                    radius = minOf(w, h) * 0.50f
                )
            )
            drawOval(accent.copy(alpha = 0.9f), Offset(w * 0.22f, h * 0.14f), Size(w * 0.56f, h * 0.76f), style = Stroke(3.2f * ds))
        }
        "NEBULA_GLOW" -> {
            drawRect(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.48f), secondary.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.65f
                )
            )
        }
        "MAGIC_RING" -> {
            val r = minOf(w, h) * 0.35f
            drawCircle(accent.copy(alpha = 0.92f), r, style = Stroke(3.2f * ds))
            drawCircle(secondary.copy(alpha = 0.78f), r * 0.78f, style = Stroke(2f * ds, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
        }
        "CUTE_HALO" -> {
            drawOval(accent.copy(alpha = 0.95f), Offset(w * 0.24f, h * 0.12f), Size(w * 0.52f, h * 0.16f), style = Stroke(3.5f * ds))
            drawCircle(Color.White, 2.8f * ds, Offset(w * 0.22f, h * 0.20f))
            drawCircle(secondary, 2.8f * ds, Offset(w * 0.78f, h * 0.20f))
        }
        "BODY_LIGHTNING" -> {
            val bolt = Path().apply {
                moveTo(w * 0.56f, h * 0.06f)
                lineTo(w * 0.34f, h * 0.44f)
                lineTo(w * 0.58f, h * 0.48f)
                lineTo(w * 0.38f, h * 0.92f)
            }
            drawPath(bolt, accent.copy(alpha = 0.95f), style = Stroke(4.5f * ds, cap = StrokeCap.Round))
            drawPath(bolt, Color.White, style = Stroke(1.8f * ds, cap = StrokeCap.Round))
        }
        "BODY_FLAME" -> {
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.45f), secondary.copy(alpha = 0.75f))))
            for (i in 0 until 4) {
                val fx = w * (0.18f + i * 0.21f)
                val fh = h * (0.34f + abs(sin(phase * 3f + i)) * 0.18f)
                val flame = Path().apply {
                    moveTo(fx - w * 0.10f, h)
                    quadraticTo(fx, h - fh, fx + w * 0.10f, h)
                    close()
                }
                drawPath(flame, accent.copy(alpha = 0.72f))
            }
        }
        "BODY_WINGS" -> {
            val lw = Path().apply {
                moveTo(w * 0.46f, h * 0.56f)
                cubicTo(w * 0.05f, h * 0.15f, w * 0.05f, h * 0.75f, w * 0.46f, h * 0.68f)
            }
            val rw = Path().apply {
                moveTo(w * 0.54f, h * 0.56f)
                cubicTo(w * 0.95f, h * 0.15f, w * 0.95f, h * 0.75f, w * 0.54f, h * 0.68f)
            }
            drawPath(lw, accent.copy(alpha = 0.92f), style = Stroke(4f * ds, cap = StrokeCap.Round))
            drawPath(rw, secondary.copy(alpha = 0.92f), style = Stroke(4f * ds, cap = StrokeCap.Round))
        }
        "CUTOUT_NEON" -> {
            drawRoundRect(accent, Offset(w * 0.10f, h * 0.10f), Size(w * 0.80f, h * 0.80f), CornerRadius(12f, 12f), style = Stroke(4f * ds))
            drawRoundRect(secondary.copy(alpha = 0.6f), Offset(w * 0.15f, h * 0.15f), Size(w * 0.70f, h * 0.70f), CornerRadius(10f, 10f), style = Stroke(2f * ds))
        }
        "CUTOUT_WHITE" -> {
            drawRoundRect(Color.White, Offset(w * 0.08f, h * 0.08f), Size(w * 0.84f, h * 0.84f), CornerRadius(14f, 14f), style = Stroke(5.5f * ds))
        }
        "CUTOUT_LASER" -> {
            val p = w * 0.12f; val l = w * 0.24f
            drawLine(accent, Offset(p, p), Offset(p + l, p), 3.5f * ds)
            drawLine(accent, Offset(p, p), Offset(p, p + l), 3.5f * ds)
            drawLine(secondary, Offset(w - p, p), Offset(w - p - l, p), 3.5f * ds)
            drawLine(secondary, Offset(w - p, p), Offset(w - p, p + l), 3.5f * ds)
            drawLine(secondary, Offset(p, h - p), Offset(p + l, h - p), 3.5f * ds)
            drawLine(secondary, Offset(p, h - p), Offset(p, h - p - l), 3.5f * ds)
            drawLine(accent, Offset(w - p, h - p), Offset(w - p - l, h - p), 3.5f * ds)
            drawLine(accent, Offset(w - p, h - p), Offset(w - p, h - p - l), 3.5f * ds)
        }
        "CUTOUT_DASHED" -> {
            drawRoundRect(
                accent,
                Offset(w * 0.10f, h * 0.10f),
                Size(w * 0.80f, h * 0.80f),
                CornerRadius(10f, 10f),
                style = Stroke(3.2f * ds, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f)))
            )
        }
        "BDUCK_FRAME" -> {
            drawRoundRect(Color(0xFFFFD600), Offset(w * 0.06f, h * 0.06f), Size(w * 0.88f, h * 0.88f), CornerRadius(14f, 14f), style = Stroke(5f * ds))
            drawCircle(Color(0xFFFFD600), 8f * ds, Offset(w * 0.82f, h * 0.82f))
            drawCircle(Color(0xFFFF6D00), 3.5f * ds, Offset(w * 0.86f, h * 0.84f))
        }
        "DOODLE_FRAME" -> {
            drawRoundRect(accent, Offset(w * 0.08f, h * 0.08f), Size(w * 0.84f, h * 0.84f), CornerRadius(16f, 16f), style = Stroke(3f * ds))
            drawCircle(secondary, 4f * ds, Offset(w * 0.14f, h * 0.14f))
            drawCircle(accent, 4f * ds, Offset(w * 0.86f, h * 0.86f))
        }
        "POLAROID_FRAME" -> {
            drawRect(Color(0xFFFFF8E1), Offset.Zero, Size(w, h * 0.08f))
            drawRect(Color(0xFFFFF8E1), Offset(0f, h * 0.78f), Size(w, h * 0.22f))
            drawRect(Color(0xFFFFF8E1), Offset.Zero, Size(w * 0.08f, h))
            drawRect(Color(0xFFFFF8E1), Offset(w * 0.92f, 0f), Size(w * 0.08f, h))
        }
        "CLONE_ECHO" -> {
            drawRect(accent.copy(alpha = 0.45f), Offset(-6f * ds, 0f), Size(w, h), style = Stroke(3.5f * ds))
            drawRect(secondary.copy(alpha = 0.45f), Offset(6f * ds, 0f), Size(w, h), style = Stroke(3.5f * ds))
        }
        "COMIC_SPEED", "SPEED_LINES" -> {
            val cx = w / 2f; val cy = h / 2f
            for (i in 0 until 18) {
                val a = (i * 20.0) * PI / 180.0
                drawLine(
                    accent.copy(alpha = 0.78f),
                    Offset(cx + (cos(a) * minOf(w, h) * 0.28f).toFloat(), cy + (sin(a) * minOf(w, h) * 0.28f).toFloat()),
                    Offset(cx + (cos(a) * maxOf(w, h) * 0.78f).toFloat(), cy + (sin(a) * maxOf(w, h) * 0.78f).toFloat()),
                    2.2f * ds
                )
            }
        }
        "COMIC_HALFTONE" -> {
            val step = if (isThumbnail) 11f else 22f
            var y = step / 2f
            while (y < h) {
                var x = step / 2f
                while (x < w) {
                    drawCircle(accent.copy(alpha = 0.42f), 2.5f * ds, Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        "COMIC_INK" -> {
            drawRect(Color.Black, style = Stroke(6f * ds))
            drawRect(accent, Offset(4f, 4f), Size(w - 8f, h - 8f), style = Stroke(3f * ds))
        }
        "COMIC_STAR" -> {
            val cx = w / 2f; val cy = h / 2f; val r = minOf(w, h) * 0.46f
            val star = Path().apply {
                for (i in 0 until 16) {
                    val a = (i * 22.5) * PI / 180.0
                    val rad = if (i % 2 == 0) r else r * 0.62f
                    val px = cx + (cos(a) * rad).toFloat()
                    val py = cy + (sin(a) * rad).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(star, accent.copy(alpha = 0.85f), style = Stroke(3.2f * ds))
        }
        "PIXEL_GRID" -> {
            val step = w / 6f
            for (r in 0 until 6) {
                for (c in 0 until 6) {
                    if ((r + c) % 2 == 0) {
                        drawRect(accent.copy(alpha = 0.24f), Offset(c * step, r * step), Size(step, step))
                    }
                }
            }
        }
        "PAPER_GRAIN" -> {
            drawLine(Color.White.copy(alpha = 0.45f), Offset(0f, h * 0.25f), Offset(w, h * 0.72f), 2f)
            drawLine(Color.White.copy(alpha = 0.35f), Offset(w * 0.2f, 0f), Offset(w * 0.75f, h), 1.8f)
            drawLine(Color.Black.copy(alpha = 0.25f), Offset(0f, h * 0.78f), Offset(w, h * 0.30f), 1.5f)
        }
        "CANVAS_WEAVE" -> {
            val step = if (isThumbnail) 9f else 16f
            var p = 0f
            while (p < maxOf(w, h)) {
                drawLine(accent.copy(alpha = 0.22f), Offset(p, 0f), Offset(p, h), 1f)
                drawLine(secondary.copy(alpha = 0.20f), Offset(0f, p), Offset(w, p), 1f)
                p += step
            }
        }
        "GRAFFITI_NEON", "GRAFFITI_SCRIBBLE" -> {
            val path = Path().apply {
                moveTo(w * 0.12f, h * 0.74f)
                lineTo(w * 0.34f, h * 0.24f)
                lineTo(w * 0.54f, h * 0.68f)
                lineTo(w * 0.74f, h * 0.22f)
                lineTo(w * 0.90f, h * 0.60f)
            }
            drawPath(path, accent.copy(alpha = 0.94f), style = Stroke(4.5f * ds, cap = StrokeCap.Round))
            drawPath(path, secondary.copy(alpha = 0.7f), style = Stroke(2f * ds, cap = StrokeCap.Round))
        }
        "GRAFFITI_DRIP" -> {
            drawRect(accent.copy(alpha = 0.78f), Offset.Zero, Size(w, h * 0.14f))
            for (i in 0 until 5) {
                val dx = w * (0.14f + i * 0.18f)
                val dh = h * (0.18f + (i % 3) * 0.12f)
                drawLine(accent.copy(alpha = 0.85f), Offset(dx, h * 0.10f), Offset(dx, dh), 5.5f * ds, cap = StrokeCap.Round)
            }
        }
        "CINEMA_BARS" -> {
            drawRect(Color.Black, Offset.Zero, Size(w, h * 0.17f))
            drawRect(Color.Black, Offset(0f, h * 0.83f), Size(w, h * 0.17f))
        }
        "IRIS_SPOT", "VIGNETTE_DARK" -> {
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.90f)),
                    center = Offset(w / 2f, h / 2f),
                    radius = minOf(w, h) * (if (renderStyle == "IRIS_SPOT") 0.42f else 0.62f)
                )
            )
        }
        "REC_FRAME", "CCTV_HUD", "LIVE_HUD", "CYBER_SCAN" -> {
            if (renderStyle == "CCTV_HUD") drawRect(Color(0xFF00E676).copy(alpha = 0.16f))
            val m = w * 0.10f; val len = w * 0.18f
            drawLine(accent, Offset(m, m), Offset(m + len, m), 2.8f * ds)
            drawLine(accent, Offset(m, m), Offset(m, m + len), 2.8f * ds)
            drawLine(accent, Offset(w - m, h - m), Offset(w - m - len, h - m), 2.8f * ds)
            drawLine(accent, Offset(w - m, h - m), Offset(w - m, h - m - len), 2.8f * ds)
            drawCircle(Color(0xFFFF3B30), 3.8f * ds, Offset(m + 8f * ds, m + 10f * ds))
            if (renderStyle == "CYBER_SCAN") {
                val scanY = ((phase / (2f * PI.toFloat())) * h) % h
                drawLine(accent, Offset(0f, scanY), Offset(w, scanY), 3f * ds)
            }
        }
        "CYBER_GRID", "EDIT_GRID" -> {
            for (i in 1..2) {
                drawLine(accent.copy(alpha = 0.65f), Offset(w * i / 3f, 0f), Offset(w * i / 3f, h), 1.6f)
                drawLine(accent.copy(alpha = 0.65f), Offset(0f, h * i / 3f), Offset(w, h * i / 3f), 1.6f)
            }
        }
        "WATER_RIPPLE" -> {
            val r = minOf(w, h) * (0.16f + ((phase / (2f * PI.toFloat())) * 0.34f))
            drawCircle(accent.copy(alpha = 0.80f), r, style = Stroke(3f * ds))
            drawCircle(Color.White.copy(alpha = 0.60f), r * 0.55f, style = Stroke(2f * ds))
        }
        "WAVE_WARP" -> {
            for (i in 1..3) {
                val y = h * (i / 4f)
                val p = Path().apply {
                    moveTo(0f, y)
                    cubicTo(w * 0.33f, y - 10f * ds * sin(phase + i), w * 0.66f, y + 10f * ds * sin(phase + i), w, y)
                }
                drawPath(p, accent.copy(alpha = 0.65f), style = Stroke(2.5f * ds))
            }
        }
        "SWIRL_RING" -> {
            val r = minOf(w, h) * 0.38f
            drawArc(accent.copy(alpha = 0.85f), (phase * 57f) % 360f, 220f, false, Offset(w / 2f - r, h / 2f - r), Size(r * 2f, r * 2f), style = Stroke(3.5f * ds, cap = StrokeCap.Round))
            drawArc(secondary.copy(alpha = 0.75f), ((phase * 57f) + 180f) % 360f, 160f, false, Offset(w / 2f - r * 0.6f, h / 2f - r * 0.6f), Size(r * 1.2f, r * 1.2f), style = Stroke(2.5f * ds, cap = StrokeCap.Round))
        }
        "KALEIDOSCOPE" -> {
            val cx = w / 2f; val cy = h / 2f
            for (i in 0 until 8) {
                val a = (i * 45.0) * PI / 180.0
                drawLine(accent.copy(alpha = 0.75f), Offset(cx, cy), Offset(cx + (cos(a) * w).toFloat(), cy + (sin(a) * h).toFloat()), 2f * ds)
            }
        }
        "LIQUID_GLASS", "PRISM_SPLIT" -> {
            drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.75f), accent, Color.Transparent)), Offset(0f, h), Offset(w, 0f), 8f * ds)
        }
        "PAW_DECOR" -> {
            val cx = w * 0.5f; val cy = h * 0.56f
            drawCircle(accent.copy(alpha = 0.9f), 7f * ds, Offset(cx, cy))
            drawCircle(accent.copy(alpha = 0.9f), 3.4f * ds, Offset(cx - 8f * ds, cy - 9f * ds))
            drawCircle(accent.copy(alpha = 0.9f), 3.4f * ds, Offset(cx, cy - 12f * ds))
            drawCircle(accent.copy(alpha = 0.9f), 3.4f * ds, Offset(cx + 8f * ds, cy - 9f * ds))
        }
        "NEON_TUNNEL" -> {
            val pulse = ((phase + sOff) % (2f * PI.toFloat())) / (2f * PI.toFloat())
            for (i in 0 until 4) {
                val frac = ((i * 0.25f + pulse) % 1f).coerceIn(0.12f, 0.96f)
                val bw = w * frac; val bh = h * frac
                drawRoundRect(
                    color = (if (i % 2 == 0) accent else secondary).copy(alpha = (1f - frac * 0.5f) * 0.9f),
                    topLeft = Offset((w - bw) / 2f, (h - bh) / 2f),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(10f * frac, 10f * frac),
                    style = Stroke(2.8f * ds)
                )
            }
        }
        "CRYSTAL_SHARDS" -> {
            val count = if (isThumbnail) 5 else 11
            for (i in 0 until count) {
                val cx = ((i * 47f + seed * 19f + sin(phase + i) * 8f + w) % w)
                val cy = ((i * 53f + seed * 23f + cos(phase + i) * 8f + h) % h)
                val r = (7f + (i % 3) * 3.5f) * ds
                val p = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.7f, cy)
                    lineTo(cx, cy + r * 1.1f)
                    lineTo(cx - r * 0.65f, cy - r * 0.15f)
                    close()
                }
                drawPath(p, (if (i % 2 == 0) accent else secondary).copy(alpha = 0.55f))
                drawPath(p, Color.White.copy(alpha = 0.72f), style = Stroke(1.3f * ds))
            }
        }
        "ELECTRIC_WEB" -> {
            val cx = w * (0.45f + sin(sOff) * 0.12f)
            val cy = h * (0.48f + cos(sOff) * 0.12f)
            for (i in 0 until 6) {
                val a = (i * 60.0 + seed * 17.0) * PI / 180.0
                val midX = cx + (cos(a) * w * 0.22f + sin(phase * 4f + i) * 6f * ds).toFloat()
                val midY = cy + (sin(a) * h * 0.22f + cos(phase * 4f + i) * 6f * ds).toFloat()
                val endX = cx + (cos(a) * w * 0.52f).toFloat()
                val endY = cy + (sin(a) * h * 0.52f).toFloat()
                val arc = Path().apply { moveTo(cx, cy); lineTo(midX, midY); lineTo(endX, endY) }
                drawPath(arc, (if (i % 2 == 0) accent else secondary).copy(alpha = 0.88f), style = Stroke(2.4f * ds, cap = StrokeCap.Round))
                drawPath(arc, Color.White.copy(alpha = 0.7f), style = Stroke(1f * ds))
            }
        }
        "FIRE_EMBERS" -> {
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.28f), secondary.copy(alpha = 0.45f))))
            val count = if (isThumbnail) 12 else 28
            for (i in 0 until count) {
                val ex = ((i * 41f + seed * 13f + sin(phase * 2f + i) * 14f + w) % w)
                val ey = h - ((i * 37f + phase * 36f) % h)
                val rad = (2.0f + (i % 3) * 1.4f) * ds
                drawCircle((if (i % 2 == 0) accent else secondary).copy(alpha = 0.9f), rad, Offset(ex, ey))
            }
        }
        "VAPOR_SUN" -> {
            val r = minOf(w, h) * 0.30f
            val cx = w * 0.5f; val cy = h * 0.44f
            drawCircle(
                Brush.verticalGradient(listOf(accent.copy(alpha = 0.78f), secondary.copy(alpha = 0.72f))),
                radius = r,
                center = Offset(cx, cy)
            )
            for (i in 0 until 4) {
                val sy = cy + r * (0.12f + i * 0.21f)
                drawRect(Color(0xFF0A0A12).copy(alpha = 0.75f), Offset(cx - r, sy), Size(r * 2f, (2.2f + i * 0.9f) * ds))
            }
        }
        "AUDIO_RING" -> {
            val cx = w / 2f; val cy = h / 2f
            val baseR = minOf(w, h) * 0.26f
            drawCircle(accent.copy(alpha = 0.85f), baseR, Offset(cx, cy), style = Stroke(2.5f * ds))
            val bars = if (isThumbnail) 16 else 28
            for (i in 0 until bars) {
                val a = (i * (360.0 / bars)) * PI / 180.0
                val amp = (5f + abs(sin(phase * 3f + i * 0.7f + sOff)) * 12f) * ds
                drawLine(
                    if (i % 2 == 0) accent else secondary,
                    Offset(cx + (cos(a) * baseR).toFloat(), cy + (sin(a) * baseR).toFloat()),
                    Offset(cx + (cos(a) * (baseR + amp)).toFloat(), cy + (sin(a) * (baseR + amp)).toFloat()),
                    2.2f * ds,
                    cap = StrokeCap.Round
                )
            }
        }
        "GLITCH_BLOCK" -> {
            val count = if (isThumbnail) 6 else 14
            for (i in 0 until count) {
                val bx = ((i * 53f + seed * 17f + phase * 20f) % (w * 0.82f))
                val by = ((i * 41f + seed * 29f) % (h * 0.86f))
                val bw = (14f + (i % 3) * 10f) * ds
                val bh = (4f + (i % 2) * 5f) * ds
                drawRect((if (i % 2 == 0) accent else secondary).copy(alpha = 0.62f), Offset(bx, by), Size(bw, bh))
            }
        }
        "INK_SPLATTER" -> {
            val count = if (isThumbnail) 7 else 16
            for (i in 0 until count) {
                val ix = ((i * 49f + seed * 21f) % w)
                val iy = ((i * 61f + seed * 13f) % h)
                val r = (4f + (i % 4) * 3.2f) * ds
                drawCircle((if (i % 2 == 0) accent else secondary).copy(alpha = 0.65f), r, Offset(ix, iy))
                drawCircle(Color.Black.copy(alpha = 0.45f), r * 0.45f, Offset(ix + r * 0.5f, iy - r * 0.4f))
            }
        }
        "STAR_WARP" -> {
            val cx = w / 2f; val cy = h / 2f
            val count = if (isThumbnail) 14 else 32
            for (i in 0 until count) {
                val a = ((i * (360.0 / count)) + seed * 11.0) * PI / 180.0
                val p = ((phase / (2f * PI.toFloat()) + i * 0.13f) % 1f)
                val r1 = minOf(w, h) * (0.08f + p * 0.36f)
                val r2 = r1 + (8f + p * 16f) * ds
                drawLine(
                    (if (i % 2 == 0) accent else Color.White).copy(alpha = 0.85f),
                    Offset(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat()),
                    Offset(cx + (cos(a) * r2).toFloat(), cy + (sin(a) * r2).toFloat()),
                    2f * ds,
                    cap = StrokeCap.Round
                )
            }
        }
        "GOLD_LEAVES" -> {
            val count = if (isThumbnail) 8 else 20
            for (i in 0 until count) {
                val lx = ((i * 47f + seed * 19f + sin(phase + i) * 14f + w) % w)
                val ly = ((i * 53f + phase * 22f) % h)
                val p = Path().apply {
                    moveTo(lx, ly - 5f * ds)
                    quadraticTo(lx + 6f * ds, ly, lx, ly + 6f * ds)
                    quadraticTo(lx - 6f * ds, ly, lx, ly - 5f * ds)
                    close()
                }
                drawPath(p, (if (i % 2 == 0) accent else secondary).copy(alpha = 0.88f))
            }
        }
        "PLASMA_ORB" -> {
            val cx = w * (0.5f + sin(phase + sOff) * 0.10f)
            val cy = h * (0.5f + cos(phase + sOff) * 0.08f)
            val r = minOf(w, h) * 0.36f
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.72f), accent.copy(alpha = 0.62f), secondary.copy(alpha = 0.25f), Color.Transparent), Offset(cx, cy), r),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(accent.copy(alpha = 0.85f), r * 0.75f, Offset(cx, cy), style = Stroke(2.2f * ds))
        }
        "LASER_GRID" -> {
            val horizon = h * 0.52f
            drawLine(accent.copy(alpha = 0.9f), Offset(0f, horizon), Offset(w, horizon), 2.2f * ds)
            for (i in 1..4) {
                val y = horizon + (h - horizon) * (i * i / 16f)
                drawLine(accent.copy(alpha = 0.55f), Offset(0f, y), Offset(w, y), 1.4f * ds)
            }
            for (i in -3..3) {
                val bx = w * 0.5f + i * w * 0.28f
                drawLine(secondary.copy(alpha = 0.65f), Offset(w * 0.5f, horizon), Offset(bx, h), 1.4f * ds)
            }
        }
        "DIAMOND_GRID" -> {
            val step = if (isThumbnail) 18f else 34f
            var y = 0f
            while (y < h + step) {
                var x = 0f
                while (x < w + step) {
                    val p = Path().apply {
                        moveTo(x, y - step * 0.45f)
                        lineTo(x + step * 0.45f, y)
                        lineTo(x, y + step * 0.45f)
                        lineTo(x - step * 0.45f, y)
                        close()
                    }
                    drawPath(p, accent.copy(alpha = 0.42f), style = Stroke(1.2f * ds))
                    x += step
                }
                y += step
            }
        }
        "HEART_FRAME" -> {
            val cx = w / 2f; val cy = h / 2f; val r = minOf(w, h) * 0.42f
            val p = Path().apply {
                moveTo(cx, cy + r * 0.65f)
                cubicTo(cx - r * 1.15f, cy, cx - r * 0.62f, cy - r * 0.88f, cx, cy - r * 0.25f)
                cubicTo(cx + r * 0.62f, cy - r * 0.88f, cx + r * 1.15f, cy, cx, cy + r * 0.65f)
                close()
            }
            drawPath(p, accent.copy(alpha = 0.90f), style = Stroke(3.6f * ds))
            drawPath(p, secondary.copy(alpha = 0.35f), style = Stroke(7f * ds))
        }
        "COMIC_BOOM" -> {
            val cx = w / 2f; val cy = h / 2f; val r = minOf(w, h) * 0.44f
            val p = Path().apply {
                for (i in 0 until 20) {
                    val a = (i * 18.0 + seed * 7.0) * PI / 180.0
                    val rad = if (i % 2 == 0) r else r * 0.56f
                    val px = cx + (cos(a) * rad).toFloat()
                    val py = cy + (sin(a) * rad).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(p, accent.copy(alpha = 0.32f))
            drawPath(p, secondary.copy(alpha = 0.92f), style = Stroke(3f * ds))
        }
        "MIRROR_WAVE" -> {
            drawLine(Color.White.copy(alpha = 0.82f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 2.2f * ds)
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.38f), secondary.copy(alpha = 0.30f))),
                Offset(0f, h * 0.5f),
                Size(w, h * 0.5f)
            )
            for (i in 1..3) {
                val y = h * (0.58f + i * 0.11f)
                drawLine(accent.copy(alpha = 0.55f), Offset(w * 0.1f, y), Offset(w * 0.9f, y), 1.6f * ds)
            }
        }
        "FISHEYE" -> {
            val r = minOf(w, h) * 0.45f
            val cx = w / 2f; val cy = h / 2f
            drawCircle(accent.copy(alpha = 0.85f), r, Offset(cx, cy), style = Stroke(3.2f * ds))
            drawCircle(secondary.copy(alpha = 0.45f), r * 0.72f, Offset(cx, cy), style = Stroke(1.8f * ds))
            drawCircle(Color.White.copy(alpha = 0.35f), r * 0.42f, Offset(cx, cy), style = Stroke(1.2f * ds))
        }
        "THERMAL" -> {
            drawRect(
                Brush.radialGradient(
                    listOf(
                        Color(0xFFFFEA00).copy(alpha = 0.58f),
                        Color(0xFFFF3D00).copy(alpha = 0.50f),
                        Color(0xFFD500F9).copy(alpha = 0.45f),
                        Color(0xFF0040FF).copy(alpha = 0.52f)
                    ),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = maxOf(w, h) * 0.62f
                )
            )
        }
        "BASS_PULSE" -> {
            val cx = w / 2f; val cy = h / 2f
            val p = abs(sin(phase * 3f + sOff))
            for (i in 1..3) {
                val r = minOf(w, h) * (0.14f + i * 0.11f + p * 0.06f)
                drawCircle(
                    (if (i % 2 == 0) secondary else accent).copy(alpha = (0.95f - i * 0.22f)),
                    r,
                    Offset(cx, cy),
                    style = Stroke((4.5f - i) * ds)
                )
            }
        }
        "SHAKE_CAM" -> {
            val dx = sin(phase * 8f) * 6f * ds
            val dy = cos(phase * 7f) * 5f * ds
            drawRect(accent.copy(alpha = 0.65f), Offset(dx + 4f, dy + 4f), Size(w - 8f, h - 8f), style = Stroke(3.2f * ds))
            drawRect(secondary.copy(alpha = 0.45f), Offset(-dx + 8f, -dy + 8f), Size(w - 16f, h - 16f), style = Stroke(2f * ds))
        }
        "ZOOM_PULSE_FX" -> {
            val pulse = 0.24f + abs(sin(phase * 2.5f)) * 0.18f
            val bw = w * (1f - pulse); val bh = h * (1f - pulse)
            drawRoundRect(
                accent.copy(alpha = 0.85f),
                Offset((w - bw) / 2f, (h - bh) / 2f),
                Size(bw, bh),
                CornerRadius(12f, 12f),
                style = Stroke(3.2f * ds)
            )
        }
        "HOLO_SPHERE" -> {
            val cx = w / 2f; val cy = h / 2f; val r = minOf(w, h) * 0.36f
            drawCircle(accent.copy(alpha = 0.82f), r, Offset(cx, cy), style = Stroke(2.2f * ds))
            for (i in 1..3) {
                val rx = r * (i / 3.2f)
                drawOval(secondary.copy(alpha = 0.65f), Offset(cx - rx, cy - r), Size(rx * 2f, r * 2f), style = Stroke(1.4f * ds))
                drawOval(accent.copy(alpha = 0.55f), Offset(cx - r, cy - rx), Size(r * 2f, rx * 2f), style = Stroke(1.4f * ds))
            }
        }
        "SONIC_SHOCKWAVE" -> {
            val cx = w / 2f; val cy = h / 2f
            val wave = ((phase + sOff) % (2f * PI.toFloat())) / (2f * PI.toFloat())
            val r = minOf(w, h) * (0.12f + wave * 0.40f)
            drawCircle(accent.copy(alpha = (1f - wave) * 0.95f), r, Offset(cx, cy), style = Stroke(5.5f * ds))
            drawCircle(Color.White.copy(alpha = (1f - wave) * 0.85f), r * 0.82f, Offset(cx, cy), style = Stroke(2f * ds))
            drawCircle(secondary.copy(alpha = (1f - wave) * 0.65f), r * 1.12f, Offset(cx, cy), style = Stroke(1.8f * ds))
        }
        "CYBER_CIRCUIT" -> {
            val nodes = listOf(
                Offset(w * 0.14f, h * 0.22f), Offset(w * 0.42f, h * 0.22f),
                Offset(w * 0.54f, h * 0.48f), Offset(w * 0.86f, h * 0.48f),
                Offset(w * 0.22f, h * 0.78f), Offset(w * 0.66f, h * 0.78f)
            )
            val trace = Path().apply {
                moveTo(nodes[0].x, nodes[0].y); lineTo(nodes[1].x, nodes[1].y)
                lineTo(nodes[2].x, nodes[2].y); lineTo(nodes[3].x, nodes[3].y)
            }
            drawPath(trace, accent.copy(alpha = 0.88f), style = Stroke(2.4f * ds, cap = StrokeCap.Round))
            drawLine(secondary.copy(alpha = 0.85f), nodes[4], nodes[5], 2.4f * ds, cap = StrokeCap.Round)
            drawLine(secondary.copy(alpha = 0.85f), nodes[5], nodes[2], 2.0f * ds)
            nodes.forEach { n ->
                drawCircle(Color.White, 3.2f * ds, n)
                drawCircle(accent, 5.2f * ds, n, style = Stroke(1.4f * ds))
            }
        }
        "LIQUID_CHROME" -> {
            drawRect(
                Brush.linearGradient(
                    listOf(Color(0xFFE0E7FF).copy(alpha = 0.45f), accent.copy(alpha = 0.42f), Color(0xFF1E293B).copy(alpha = 0.55f), secondary.copy(alpha = 0.45f))
                )
            )
            for (i in 0 until 3) {
                val y = h * (0.24f + i * 0.26f)
                val p = Path().apply {
                    moveTo(0f, y)
                    cubicTo(w * 0.3f, y - 16f * ds, w * 0.7f, y + 16f * ds, w, y)
                }
                drawPath(p, Color.White.copy(alpha = 0.75f), style = Stroke(3.2f * ds))
            }
        }
        "DNA_HELIX" -> {
            val steps = 12
            val p1 = Path(); val p2 = Path()
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val y = h * (0.08f + t * 0.84f)
                val x1 = w * 0.5f + sin(t * 6.28f + phase) * w * 0.28f
                val x2 = w * 0.5f - sin(t * 6.28f + phase) * w * 0.28f
                if (i == 0) { p1.moveTo(x1, y); p2.moveTo(x2, y) } else { p1.lineTo(x1, y); p2.lineTo(x2, y) }
                if (i % 2 == 0) {
                    drawLine(Color.White.copy(alpha = 0.55f), Offset(x1, y), Offset(x2, y), 1.5f * ds)
                }
            }
            drawPath(p1, accent.copy(alpha = 0.92f), style = Stroke(2.8f * ds, cap = StrokeCap.Round))
            drawPath(p2, secondary.copy(alpha = 0.92f), style = Stroke(2.8f * ds, cap = StrokeCap.Round))
        }
        "SUNBURST_RADIAL" -> {
            val cx = w / 2f; val cy = h / 2f
            for (i in 0 until 12) {
                val a1 = (i * 30.0 + phase * 14f) * PI / 180.0
                val a2 = (i * 30.0 + 13.0 + phase * 14f) * PI / 180.0
                val wedge = Path().apply {
                    moveTo(cx, cy)
                    lineTo(cx + (cos(a1) * maxOf(w, h)).toFloat(), cy + (sin(a1) * maxOf(w, h)).toFloat())
                    lineTo(cx + (cos(a2) * maxOf(w, h)).toFloat(), cy + (sin(a2) * maxOf(w, h)).toFloat())
                    close()
                }
                drawPath(wedge, (if (i % 2 == 0) accent else secondary).copy(alpha = 0.26f))
            }
        }
        "HEX_HONEYCOMB" -> {
            val r = if (isThumbnail) 13f else 26f
            val dx = r * 1.75f; val dy = r * 1.5f
            var row = 0
            var y = r
            while (y < h + r) {
                var x = if (row % 2 == 0) r else r + dx / 2f
                while (x < w + r) {
                    val hex = Path().apply {
                        for (k in 0 until 6) {
                            val a = (k * 60.0 + 30.0) * PI / 180.0
                            val px = x + (cos(a) * r * 0.85f).toFloat()
                            val py = y + (sin(a) * r * 0.85f).toFloat()
                            if (k == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(hex, accent.copy(alpha = 0.45f), style = Stroke(1.4f * ds))
                    x += dx
                }
                y += dy; row++
            }
        }
        "FILM_BURN_EDGE" -> {
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color(0xFFFF3D00).copy(alpha = 0.72f), Color(0xFFFFAB00).copy(alpha = 0.38f), Color.Transparent, Color(0xFFFF1744).copy(alpha = 0.45f))
                )
            )
            drawCircle(Color(0xFFFFEA00).copy(alpha = 0.55f), minOf(w, h) * 0.24f, Offset(w * 0.12f, h * 0.78f))
        }
        "RADAR_SWEEP" -> {
            val cx = w / 2f; val cy = h / 2f; val r = minOf(w, h) * 0.42f
            drawCircle(accent.copy(alpha = 0.65f), r, Offset(cx, cy), style = Stroke(2f * ds))
            drawCircle(accent.copy(alpha = 0.45f), r * 0.55f, Offset(cx, cy), style = Stroke(1.4f * ds))
            drawLine(accent.copy(alpha = 0.4f), Offset(cx - r, cy), Offset(cx + r, cy), 1.2f * ds)
            drawLine(accent.copy(alpha = 0.4f), Offset(cx, cy - r), Offset(cx, cy + r), 1.2f * ds)
            val ang = (phase * 65f) % 360f
            drawArc(accent.copy(alpha = 0.35f), ang, 52f, true, Offset(cx - r, cy - r), Size(r * 2f, r * 2f))
        }
        "VORTEX_SPIRAL" -> {
            val cx = w / 2f; val cy = h / 2f
            val spiral = Path()
            for (i in 0 until 42) {
                val t = i / 42f
                val a = t * 14f + phase * 2f
                val r = t * minOf(w, h) * 0.48f
                val x = cx + cos(a) * r
                val y = cy + sin(a) * r
                if (i == 0) spiral.moveTo(x, y) else spiral.lineTo(x, y)
            }
            drawPath(spiral, accent.copy(alpha = 0.88f), style = Stroke(2.8f * ds, cap = StrokeCap.Round))
        }
        "NEON_BUTTERFLY" -> {
            val cx = w / 2f; val cy = h / 2f
            val flap = 0.82f + abs(sin(phase * 3f)) * 0.22f
            val wingL = Path().apply {
                moveTo(cx, cy)
                cubicTo(cx - w * 0.42f * flap, cy - h * 0.36f, cx - w * 0.38f * flap, cy + h * 0.26f, cx, cy + h * 0.08f)
            }
            val wingR = Path().apply {
                moveTo(cx, cy)
                cubicTo(cx + w * 0.42f * flap, cy - h * 0.36f, cx + w * 0.38f * flap, cy + h * 0.26f, cx, cy + h * 0.08f)
            }
            drawPath(wingL, accent.copy(alpha = 0.34f))
            drawPath(wingR, secondary.copy(alpha = 0.34f))
            drawPath(wingL, accent.copy(alpha = 0.95f), style = Stroke(3f * ds))
            drawPath(wingR, secondary.copy(alpha = 0.95f), style = Stroke(3f * ds))
        }
        "PIXEL_SHATTER" -> {
            val count = if (isThumbnail) 14 else 30
            for (i in 0 until count) {
                val px = ((i * 47f + seed * 19f) % (w * 0.88f))
                val py = ((i * 39f + seed * 23f + phase * 18f) % (h * 0.88f))
                val sz = (5f + (i % 4) * 3.5f) * ds
                drawRect((if (i % 2 == 0) accent else secondary).copy(alpha = 0.72f), Offset(px, py), Size(sz, sz))
                drawRect(Color.White.copy(alpha = 0.6f), Offset(px, py), Size(sz, sz), style = Stroke(1f))
            }
        }
        "KINETIC_BARS" -> {
            val bars = if (isThumbnail) 7 else 14
            val bw = w / (bars * 1.6f)
            for (i in 0 until bars) {
                val bh = h * (0.20f + abs(sin(phase * 3f + i * 0.6f + sOff)) * 0.56f)
                val x = (i + 0.3f) * (w / bars)
                drawRoundRect(
                    (if (i % 2 == 0) accent else secondary).copy(alpha = 0.78f),
                    Offset(x, h - bh),
                    Size(bw, bh),
                    CornerRadius(4f, 4f)
                )
            }
        }
        "GLASS_SHATTER" -> {
            val cx = w * 0.54f; val cy = h * 0.44f
            for (i in 0 until 9) {
                val a = (i * 40.0 + seed * 13.0) * PI / 180.0
                val ex = cx + (cos(a) * maxOf(w, h) * 0.7f).toFloat()
                val ey = cy + (sin(a) * maxOf(w, h) * 0.7f).toFloat()
                drawLine(Color.White.copy(alpha = 0.82f), Offset(cx, cy), Offset(ex, ey), 1.8f * ds)
            }
            drawCircle(accent.copy(alpha = 0.65f), minOf(w, h) * 0.16f, Offset(cx, cy), style = Stroke(1.6f * ds))
            drawCircle(secondary.copy(alpha = 0.55f), minOf(w, h) * 0.32f, Offset(cx, cy), style = Stroke(1.2f * ds))
        }
        "GALAXY_SWIRL" -> {
            val cx = w / 2f; val cy = h / 2f
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.65f), accent.copy(alpha = 0.48f), secondary.copy(alpha = 0.25f), Color.Transparent), Offset(cx, cy), minOf(w, h) * 0.5f),
                radius = minOf(w, h) * 0.5f,
                center = Offset(cx, cy)
            )
            for (i in 0 until 24) {
                val a = (i * 25f + phase * 30f) * PI / 180.0
                val r = (i / 24f) * minOf(w, h) * 0.45f
                drawCircle(if (i % 3 == 0) Color.White else accent, (1.5f + (i % 3)) * ds, Offset(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat()))
            }
        }
        "LIGHTNING_FRAME" -> {
            val m = w * 0.08f
            val topPath = Path().apply {
                moveTo(m, m); lineTo(w * 0.35f, m + 6f * ds); lineTo(w * 0.62f, m - 4f * ds); lineTo(w - m, m)
            }
            val botPath = Path().apply {
                moveTo(m, h - m); lineTo(w * 0.40f, h - m - 6f * ds); lineTo(w * 0.70f, h - m + 4f * ds); lineTo(w - m, h - m)
            }
            drawPath(topPath, accent, style = Stroke(3.2f * ds))
            drawPath(botPath, secondary, style = Stroke(3.2f * ds))
            drawPath(topPath, Color.White, style = Stroke(1.2f * ds))
        }
        "HOLO_RING_3D" -> {
            val cx = w / 2f; val cy = h / 2f
            drawOval(accent.copy(alpha = 0.90f), Offset(cx - w * 0.42f, cy - h * 0.14f), Size(w * 0.84f, h * 0.28f), style = Stroke(3.4f * ds))
            drawOval(secondary.copy(alpha = 0.78f), Offset(cx - w * 0.34f, cy - h * 0.26f), Size(w * 0.68f, h * 0.52f), style = Stroke(2.2f * ds))
            drawCircle(Color.White.copy(alpha = 0.85f), 4f * ds, Offset(cx + w * 0.42f, cy))
        }
        "COSMIC_DUST" -> {
            val count = if (isThumbnail) 16 else 36
            for (i in 0 until count) {
                val x = ((i * 37f + seed * 17f + phase * 12f) % w)
                val y = ((i * 53f + seed * 29f - phase * 9f + h * 4f) % h)
                val r = (1.4f + (i % 4) * 1.1f) * ds
                drawCircle((if (i % 3 == 0) Color.White else if (i % 2 == 0) accent else secondary).copy(alpha = 0.82f), r, Offset(x, y))
            }
        }
        "CHROME_RIPPLE" -> {
            val cx = w / 2f; val cy = h / 2f
            for (i in 1..4) {
                val r = minOf(w, h) * (0.10f * i + ((phase * 0.08f) % 0.12f))
                drawCircle(
                    if (i % 2 == 0) Color.White.copy(alpha = 0.72f) else accent.copy(alpha = 0.78f),
                    r,
                    Offset(cx, cy),
                    style = Stroke(2.2f * ds)
                )
            }
        }
        "SPLIT_2" -> {
            drawLine(accent, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 2.8f * ds)
        }
        "SPLIT_3" -> {
            drawLine(accent, Offset(w / 3f, 0f), Offset(w / 3f, h), 2.4f * ds)
            drawLine(secondary, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), 2.4f * ds)
        }
        "SPLIT_4" -> {
            drawLine(accent, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 2.4f * ds)
            drawLine(secondary, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 2.4f * ds)
        }
        "SPLIT_9" -> {
            for (i in 1..2) {
                drawLine(accent, Offset(w * i / 3f, 0f), Offset(w * i / 3f, h), 2f * ds)
                drawLine(secondary, Offset(0f, h * i / 3f), Offset(w, h * i / 3f), 2f * ds)
            }
        }
        else -> {
            // Seed-unique geometric signature fallback so no effect ever looks blank
            val cx = w * (0.30f + ((seed * 17) % 40) / 100f)
            val cy = h * (0.30f + ((seed * 29) % 40) / 100f)
            drawCircle(accent.copy(alpha = 0.65f), minOf(w, h) * 0.30f, Offset(cx, cy), style = Stroke(2.6f * ds))
            drawLine(secondary.copy(alpha = 0.75f), Offset(0f, cy), Offset(w, cy), 2f * ds)
        }
    }
}
