package com.example.engine

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.example.data.model.CapCutMediaCatalog
import com.example.data.model.LutPreset
import com.example.data.model.TimelineClip
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class CurveChannel(val id: String, val label: String, val accentHex: Long) {
    LUMA("LUMA", "Luma", 0xFFFFFFFFL),
    RED("RED", "Red", 0xFFFF4D6DL),
    GREEN("GREEN", "Green", 0xFF00E676L),
    BLUE("BLUE", "Blue", 0xFF29B6F6L)
}

enum class ColorWheelZone(val id: String, val label: String, val subtitle: String, val accentHex: Long) {
    LIFT("LIFT", "Lift", "Shadows", 0xFF00D4FFL),
    GAMMA("GAMMA", "Gamma", "Midtones", 0xFFFFB020L),
    GAIN("GAIN", "Gain", "Highlights", 0xFFFF2D78L)
}

data class ExposureCurvePreset(
    val id: String,
    val name: String,
    val lumaPoints: List<Double>
)

data class Pro3DLutItem(
    val lutId: String,
    val displayName: String,
    val badge: String, // e.g. "33pt", "ARRI", "LOG", "FILM"
    val preset: LutPreset
)

/**
 * Cinema-grade Color Grading Engine powering:
 *  - Professional 3D LUT presets (Cinema LUTs + Filmic grades)
 *  - 5-point spline Exposure & RGB Tone Curves (Blacks, Shadows, Midtones, Highlights, Whites)
 *  - 3-Way DaVinci-style Color Wheels (Lift / Gamma / Gain + per-zone luminance)
 *  - Saturation, Vibrance, Exposure EV, Contrast, Temperature, Tint, Vignette, Grain & Fade
 */
object ColorGradingEngine {

    val defaultCurvePoints: List<Double> = listOf(0.0, 0.25, 0.5, 0.75, 1.0)
    val curveAnchorLabels: List<String> = listOf("Blk", "Shd", "Mid", "Hlt", "Wht")

    val curvePresets: List<ExposureCurvePreset> = listOf(
        ExposureCurvePreset("LINEAR", "Linear", listOf(0.0, 0.25, 0.50, 0.75, 1.0)),
        ExposureCurvePreset("FILM_S", "Film S", listOf(0.03, 0.19, 0.51, 0.82, 0.98)),
        ExposureCurvePreset("MATTE_FADE", "Matte", listOf(0.11, 0.28, 0.50, 0.74, 0.92)),
        ExposureCurvePreset("HIGH_PUNCH", "Punch", listOf(0.0, 0.14, 0.50, 0.86, 1.0)),
        ExposureCurvePreset("NOIR_LOW", "Low Key", listOf(0.0, 0.12, 0.36, 0.68, 0.94)),
        ExposureCurvePreset("AIRY_BRIGHT", "Airy", listOf(0.06, 0.35, 0.62, 0.85, 1.0)),
        ExposureCurvePreset("CROSS_RETRO", "Vintage", listOf(0.08, 0.22, 0.54, 0.79, 0.94))
    )

    /**
     * Curated Pro 3D LUT deck sourced directly from our Cinema LUTs & Movies/Neon catalogs,
     * guaranteeing valid IDs across Firestore (`<= 48 chars`) and live preview shaders.
     */
    val pro3DLuts: List<Pro3DLutItem> by lazy {
        val all = CapCutMediaCatalog.filters
        val cinema = all.filter { it.id == "none" || it.category == "Cinema LUTs" || it.category == "Movies" || it.category == "Neon" }
        val badges = listOf("RAW", "ARRI", "33pt", "FILM", "LOG3", "HDR", "KODAK", "CINE", "IMAX", "P3")
        cinema.take(44).mapIndexed { idx, lut ->
            val b = when {
                lut.id == "none" -> "OFF"
                lut.name.contains("ARRI", ignoreCase = true) -> "ARRI"
                lut.name.contains("Kodak", ignoreCase = true) -> "KODAK"
                lut.name.contains("Sony", ignoreCase = true) -> "SLOG3"
                lut.name.contains("RED", ignoreCase = true) -> "RED"
                lut.name.contains("HDR", ignoreCase = true) || lut.name.contains("Dolby", ignoreCase = true) -> "HDR10"
                else -> badges[(idx % (badges.size - 1)) + 1]
            }
            Pro3DLutItem(
                lutId = lut.id,
                displayName = lut.name,
                badge = b,
                preset = lut
            )
        }
    }

    /**
     * Converts a normalized 2D Color Wheel puck coordinate (x, y in -1..1) into an RGB tint offset triplet.
     * Angle 0 (right) = Red/Amber, +120 deg = Green/Emerald, -120 deg = Blue/Cyan.
     */
    fun wheelXyToRgbVector(x: Float, y: Float): Triple<Float, Float, Float> {
        val mag = hypot(x, y).coerceIn(0f, 1f)
        if (mag < 0.01f) return Triple(0f, 0f, 0f)
        val angle = atan2(-y, x) // screen Y down -> math Y up
        val r = cos(angle).toFloat() * mag
        val g = cos(angle - (2.0 * PI / 3.0)).toFloat() * mag
        val b = cos(angle + (2.0 * PI / 3.0)).toFloat() * mag
        return Triple(r, g, b)
    }

    /**
     * Maps a 2D Color Wheel coordinate into a display preview Color for reticle indicators & overlays.
     */
    fun wheelXyToPreviewColor(x: Float, y: Float): Color {
        val (r, g, b) = wheelXyToRgbVector(x, y)
        return Color(
            red = (0.5f + r * 0.5f).coerceIn(0f, 1f),
            green = (0.5f + g * 0.5f).coerceIn(0f, 1f),
            blue = (0.5f + b * 0.5f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    /**
     * Evaluates a smooth Catmull-Rom spline through 5 exposure curve anchor points at x in [0, 1].
     */
    fun evaluateCurveSpline(points: List<Double>, x: Float): Float {
        val pts = if (points.size == 5) points else defaultCurvePoints
        val clamped = x.coerceIn(0f, 1f)
        val scaled = clamped * 4f
        val seg = scaled.toInt().coerceIn(0, 3)
        val t = (scaled - seg).coerceIn(0f, 1f)

        val p0 = pts[(seg - 1).coerceAtLeast(0)].toFloat()
        val p1 = pts[seg].toFloat()
        val p2 = pts[seg + 1].toFloat()
        val p3 = pts[(seg + 2).coerceAtMost(4)].toFloat()

        val t2 = t * t
        val t3 = t2 * t
        val y = 0.5f * (
            (2f * p1) +
                (-p0 + p2) * t +
                (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                (-p0 + 3f * p1 - 3f * p2 + p3) * t3
            )
        return y.coerceIn(0f, 1f)
    }

    fun isCurveModified(points: List<Double>): Boolean {
        if (points.size != 5) return false
        for (i in 0 until 5) {
            if (abs(points[i] - defaultCurvePoints[i]) > 0.015) return true
        }
        return false
    }

    fun hasActiveGrade(lut: LutPreset, lutIntensity: Float, clip: TimelineClip?): Boolean {
        if (lut.id != "none" && lutIntensity >= 0.02f) return true
        if (clip == null) return false
        return abs(clip.brightness) > 0.01 || abs(clip.contrast) > 0.01 || abs(clip.saturation) > 0.01 ||
            abs(clip.exposure) > 0.01 || abs(clip.warmth) > 0.01 || abs(clip.tint) > 0.01 ||
            clip.fade > 0.01 || abs(clip.vibrance) > 0.01 ||
            abs(clip.shadowsLift) > 0.01 || abs(clip.midtonesGamma) > 0.01 || abs(clip.highlightsGain) > 0.01 ||
            abs(clip.liftWheelX) > 0.02 || abs(clip.liftWheelY) > 0.02 ||
            abs(clip.gammaWheelX) > 0.02 || abs(clip.gammaWheelY) > 0.02 ||
            abs(clip.gainWheelX) > 0.02 || abs(clip.gainWheelY) > 0.02 ||
            isCurveModified(clip.curveLuma) || isCurveModified(clip.curveRed) ||
            isCurveModified(clip.curveGreen) || isCurveModified(clip.curveBlue)
    }

    /**
     * Synthesizes a single high-precision 4x5 GPU ColorMatrix combining:
     * 3D LUT + Exposure/RGB Curves + 3-Way Lift/Gamma/Gain Color Wheels + Saturation/Vibrance + White Balance.
     */
    fun buildProColorFilter(
        lut: LutPreset,
        lutIntensity: Float,
        clip: TimelineClip?,
        bypassGrade: Boolean = false
    ): ColorFilter? {
        if (bypassGrade) return null
        val t = lutIntensity.coerceIn(0f, 1f)
        if (!hasActiveGrade(lut, t, clip)) return null

        val hasLut = lut.id != "none" && t >= 0.02f
        val b = (clip?.brightness ?: 0.0).toFloat()
        val c = (clip?.contrast ?: 0.0).toFloat()
        val s = (clip?.saturation ?: 0.0).toFloat()
        val vib = (clip?.vibrance ?: 0.0).toFloat()
        val exp = (clip?.exposure ?: 0.0).toFloat()
        val warm = (clip?.warmth ?: 0.0).toFloat()
        val tint = (clip?.tint ?: 0.0).toFloat()
        val fade = (clip?.fade ?: 0.0).toFloat()

        // 1. Exposure Curve (5-point Luma + RGB channels)
        val lumaPts = clip?.curveLuma ?: defaultCurvePoints
        val redPts = clip?.curveRed ?: defaultCurvePoints
        val greenPts = clip?.curveGreen ?: defaultCurvePoints
        val bluePts = clip?.curveBlue ?: defaultCurvePoints

        val lumaBlackLift = (lumaPts[0].toFloat() - 0f) * 140f
        val lumaSlope = ((lumaPts[4] - lumaPts[0]).toFloat()).coerceIn(0.35f, 1.85f)
        val lumaMidShift = (lumaPts[2].toFloat() - 0.5f) * 115f
        val lumaSContrast = (((lumaPts[3] - lumaPts[1]).toFloat() - 0.5f) * 1.15f).coerceIn(-0.45f, 0.65f)

        val rCurveGain = (1f + (redPts[3] - 0.75).toFloat() * 0.75f + (redPts[4] - 1.0).toFloat() * 0.45f).coerceIn(0.5f, 1.6f)
        val gCurveGain = (1f + (greenPts[3] - 0.75).toFloat() * 0.75f + (greenPts[4] - 1.0).toFloat() * 0.45f).coerceIn(0.5f, 1.6f)
        val bCurveGain = (1f + (bluePts[3] - 0.75).toFloat() * 0.75f + (bluePts[4] - 1.0).toFloat() * 0.45f).coerceIn(0.5f, 1.6f)

        val rCurveOff = (redPts[0].toFloat() * 90f) + ((redPts[2].toFloat() - 0.5f) * 70f)
        val gCurveOff = (greenPts[0].toFloat() * 90f) + ((greenPts[2].toFloat() - 0.5f) * 70f)
        val bCurveOff = (bluePts[0].toFloat() * 90f) + ((bluePts[2].toFloat() - 0.5f) * 70f)

        // 2. 3-Way Color Wheels (Lift = shadow offset, Gamma = midtone tint, Gain = highlight scale)
        val (liftR, liftG, liftB) = wheelXyToRgbVector((clip?.liftWheelX ?: 0.0).toFloat(), (clip?.liftWheelY ?: 0.0).toFloat())
        val (gamR, gamG, gamB) = wheelXyToRgbVector((clip?.gammaWheelX ?: 0.0).toFloat(), (clip?.gammaWheelY ?: 0.0).toFloat())
        val (gainR, gainG, gainB) = wheelXyToRgbVector((clip?.gainWheelX ?: 0.0).toFloat(), (clip?.gainWheelY ?: 0.0).toFloat())

        val liftLuma = (clip?.shadowsLift ?: 0.0).toFloat() * 68f
        val gammaLuma = (clip?.midtonesGamma ?: 0.0).toFloat() * 88f
        val gainLumaScale = (1f + (clip?.highlightsGain ?: 0.0).toFloat() * 0.75f).coerceIn(0.55f, 1.65f)

        // 3. Combined Saturation + Vibrance
        val cm = ColorMatrix()
        val totalSat = (1f + (if (hasLut) lut.saturation * t else 0f) + s + vib * 0.58f).coerceIn(0f, 2.6f)
        cm.setToSaturation(totalSat)

        val contrastScale = (1f + c * 1.15f + lumaSContrast + (if (hasLut) lut.contrast * 0.58f * t else 0f))
            .coerceIn(0.42f, 2.35f)
        val expScale = (1f + exp * 0.95f).coerceIn(0.42f, 2.1f) * lumaSlope * gainLumaScale

        val rScale = (if (hasLut) 1f + (lut.redScale - 1f) * t else 1f) * contrastScale * expScale *
            (1f + warm * 0.35f) * rCurveGain * (1f + gainR * 0.30f + gamR * 0.14f)
        val gScale = (if (hasLut) 1f + (lut.greenScale - 1f) * t else 1f) * contrastScale * expScale *
            (1f + tint * 0.30f) * gCurveGain * (1f + gainG * 0.30f + gamG * 0.14f)
        val bScale = (if (hasLut) 1f + (lut.blueScale - 1f) * t else 1f) * contrastScale * expScale *
            (1f - warm * 0.35f) * bCurveGain * (1f + gainB * 0.30f + gamB * 0.14f)

        val baseOffset = (b * 165f) + (fade * 38f) + ((1f - contrastScale) * 44f) +
            (if (hasLut) lut.brightnessOffset * t else 0f) + lumaBlackLift + lumaMidShift + liftLuma + gammaLuma

        val rOff = baseOffset + rCurveOff + liftR * 46f + gamR * 28f
        val gOff = baseOffset + gCurveOff + liftG * 46f + gamG * 28f
        val bOff = baseOffset + bCurveOff + liftB * 46f + gamB * 28f

        val gradeMat = ColorMatrix(
            floatArrayOf(
                rScale.coerceIn(0.25f, 3.0f), 0f, 0f, 0f, rOff.coerceIn(-160f, 160f),
                0f, gScale.coerceIn(0.25f, 3.0f), 0f, 0f, gOff.coerceIn(-160f, 160f),
                0f, 0f, bScale.coerceIn(0.25f, 3.0f), 0f, bOff.coerceIn(-160f, 160f),
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.timesAssign(gradeMat)
        return ColorFilter.colorMatrix(cm)
    }

    /**
     * Computes subtle video-surface tint color for ExoPlayer TextureView/SurfaceView overlay
     * so imported video playback also reflects Color Wheels + Exposure + Temperature live!
     */
    fun buildVideoSurfaceGradeTint(clip: TimelineClip?): Color {
        if (clip == null) return Color.Transparent
        val (liftR, liftG, liftB) = wheelXyToRgbVector(clip.liftWheelX.toFloat(), clip.liftWheelY.toFloat())
        val (gamR, gamG, gamB) = wheelXyToRgbVector(clip.gammaWheelX.toFloat(), clip.gammaWheelY.toFloat())
        val (gainR, gainG, gainB) = wheelXyToRgbVector(clip.gainWheelX.toFloat(), clip.gainWheelY.toFloat())
        val avgR = (liftR + gamR + gainR) / 3f + clip.warmth.toFloat() * 0.5f
        val avgG = (liftG + gamG + gainG) / 3f + clip.tint.toFloat() * 0.4f
        val avgB = (liftB + gamB + gainB) / 3f - clip.warmth.toFloat() * 0.5f
        val strength = (abs(avgR) + abs(avgG) + abs(avgB)).coerceIn(0f, 1f)
        if (strength < 0.04f) return Color.Transparent
        return Color(
            red = (0.5f + avgR * 0.5f).coerceIn(0f, 1f),
            green = (0.5f + avgG * 0.5f).coerceIn(0f, 1f),
            blue = (0.5f + avgB * 0.5f).coerceIn(0f, 1f),
            alpha = (strength * 0.24f).coerceIn(0f, 0.28f)
        )
    }
}
