package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ChromaKeyColorPreset(
    val id: String,
    val label: String,
    val colorHex: Long
)

data class ChromaBackdropPreset(
    val id: String,
    val label: String,
    val badge: String,
    val startHex: Long,
    val midHex: Long,
    val endHex: Long,
    val coverPreset: String? = null
)

/**
 * Cinema-grade VFX Chroma Keying Engine with:
 * - Luminance-invariant YCbCr chroma distance keying (handles uneven green/blue screen lighting)
 * - Smoothstep alpha ramp (Similarity + Smoothness)
 * - Luminance-preserving Green / Blue / Custom Spill Suppression (eliminates green/blue bounce halo)
 * - Morphological Edge Choke (shrink/expand matte to kill fringe) + Optical Edge Feather smoothing
 * - Pure B&W Alpha Matte Diagnostic mode (like After Effects Keylight / DaVinci Delta Keyer)
 * - Normalized Eyedropper pixel sampler
 */
object ChromaKeyEngine {

    val keyColorPresets: List<ChromaKeyColorPreset> = listOf(
        ChromaKeyColorPreset("GREEN", "Green", 0xFF00D856L),
        ChromaKeyColorPreset("DEEP_GREEN", "Studio G", 0xFF1E9E45L),
        ChromaKeyColorPreset("BLUE", "Blue", 0xFF0057FFL),
        ChromaKeyColorPreset("CYAN", "Cyan", 0xFF00C2DDL),
        ChromaKeyColorPreset("MAGENTA", "Magenta", 0xFFE6007AL)
    )

    val backdropPresets: List<ChromaBackdropPreset> = listOf(
        ChromaBackdropPreset("TRANSPARENT", "Alpha Grid", "PNG", 0xFF1B1E28L, 0xFF12151DL, 0xFF1B1E28L),
        ChromaBackdropPreset("STUDIO_CYBER", "Cyber Tokyo", "NEON", 0xFF0A0D24L, 0xFF2B104EL, 0xFF00B4D8L, "neon_reels"),
        ChromaBackdropPreset("STUDIO_NEWS", "Broadcast", "LIVE", 0xFF091834L, 0xFF143C6EL, 0xFF0A1426L),
        ChromaBackdropPreset("STUDIO_SUNSET", "Golden Hour", "WARM", 0xFF280D2BL, 0xFFB83B35L, 0xFFFFAE42L, "golden_travel"),
        ChromaBackdropPreset("STUDIO_MOUNTAIN", "Alpine Peak", "4K", 0xFF0E1B2AL, 0xFF24435CL, 0xFF709AB5L, "cinema_noir"),
        ChromaBackdropPreset("STUDIO_STAGE", "Noir Stage", "FILM", 0xFF09090DL, 0xFF1E1A2AL, 0xFF0D141EL),
        ChromaBackdropPreset("SOLID_COLOR", "Solid BG", "HEX", 0xFF0E1117L, 0xFF151923L, 0xFF0E1117L)
    )

    fun findBackdrop(id: String): ChromaBackdropPreset =
        backdropPresets.firstOrNull { it.id == id } ?: backdropPresets.first()

    /**
     * Samples the average 3x3 pixel color at normalized coordinates (nx, ny in 0..1)
     * for stable Eyedropper color picking on noisy video frames.
     */
    fun sampleColorAtNormalizedPoint(bitmap: Bitmap, nx: Float, ny: Float): Long {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        val cx = (nx.coerceIn(0f, 1f) * (w - 1)).roundToInt()
        val cy = (ny.coerceIn(0f, 1f) * (h - 1)).roundToInt()
        var rSum = 0
        var gSum = 0
        var bSum = 0
        var count = 0
        for (dy in -1..1) {
            for (dx in -1..1) {
                val px = (cx + dx).coerceIn(0, w - 1)
                val py = (cy + dy).coerceIn(0, h - 1)
                val c = bitmap.getPixel(px, py)
                rSum += AndroidColor.red(c)
                gSum += AndroidColor.green(c)
                bSum += AndroidColor.blue(c)
                count++
            }
        }
        val r = (rSum / count).coerceIn(0, 255)
        val g = (gSum / count).coerceIn(0, 255)
        val b = (bSum / count).coerceIn(0, 255)
        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    /**
     * Runs real per-pixel YCbCr chroma keying + spill suppression + edge choke + edge feathering
     * on a background coroutine thread for silky-smooth interactive VFX previews.
     */
    suspend fun processChromaKeyBitmap(
        source: Bitmap,
        keyColorHex: Long,
        similarity: Float,
        smoothness: Float,
        spillSuppression: Float,
        edgeChoke: Float,
        edgeFeather: Float,
        matteViewOnly: Boolean = false,
        maxWorkDim: Int = 540
    ): Bitmap = withContext(Dispatchers.Default) {
        val working = downscaleIfNeeded(source, maxWorkDim)
        val w = working.width
        val h = working.height
        val total = w * h
        val srcPixels = IntArray(total)
        working.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val keyInt = keyColorHex.toInt()
        val kr = AndroidColor.red(keyInt) / 255f
        val kg = AndroidColor.green(keyInt) / 255f
        val kb = AndroidColor.blue(keyInt) / 255f

        val keyCb = -0.168736f * kr - 0.331264f * kg + 0.500000f * kb
        val keyCr = 0.500000f * kr - 0.418688f * kg - 0.081312f * kb

        val isGreenDominant = kg >= kr && kg >= kb
        val isBlueDominant = kb > kr && kb > kg

        val sim = similarity.coerceIn(0.03f, 0.92f) * 0.52f
        val smooth = smoothness.coerceIn(0.01f, 0.65f) * 0.38f
        val spillAmt = spillSuppression.coerceIn(0f, 1f)
        val chokeVal = edgeChoke.coerceIn(-0.5f, 0.5f)
        val featherVal = edgeFeather.coerceIn(0f, 1f)

        val alphaBuf = FloatArray(total)
        val rBuf = FloatArray(total)
        val gBuf = FloatArray(total)
        val bBuf = FloatArray(total)

        // Pass 1: YCbCr Chroma Distance Keying + Luminance-Preserving Spill Suppression
        for (i in 0 until total) {
            val px = srcPixels[i]
            val srcA = ((px ushr 24) and 0xFF) / 255f
            var r = ((px ushr 16) and 0xFF) / 255f
            var g = ((px ushr 8) and 0xFF) / 255f
            var b = (px and 0xFF) / 255f

            val cb = -0.168736f * r - 0.331264f * g + 0.500000f * b
            val cr = 0.500000f * r - 0.418688f * g - 0.081312f * b
            val chromaDist = hypot(cb - keyCb, cr - keyCr)

            val rawMask = ((chromaDist - sim) / smooth).coerceIn(0f, 1f)
            // Cubic smoothstep for natural hair & shoulder falloff
            val smoothAlpha = rawMask * rawMask * (3f - 2f * rawMask)
            alphaBuf[i] = (smoothAlpha * srcA).coerceIn(0f, 1f)

            // Spill Suppression: neutralize reflected green/blue screen bounce light while preserving luminance
            if (spillAmt > 0.01f) {
                if (isGreenDominant) {
                    val rbRef = max(r, b) * 0.62f + ((r + b) * 0.5f) * 0.38f
                    val excess = (g - rbRef).coerceAtLeast(0f)
                    if (excess > 0f) {
                        val drop = excess * spillAmt
                        g = (g - drop).coerceIn(0f, 1f)
                        // Compensate slight luma dip so skin stays warm & clean
                        val lumaLift = drop * 0.14f
                        r = (r + lumaLift).coerceIn(0f, 1f)
                        b = (b + lumaLift * 0.7f).coerceIn(0f, 1f)
                    }
                } else if (isBlueDominant) {
                    val rgRef = max(r, g) * 0.62f + ((r + g) * 0.5f) * 0.38f
                    val excess = (b - rgRef).coerceAtLeast(0f)
                    if (excess > 0f) {
                        val drop = excess * spillAmt
                        b = (b - drop).coerceIn(0f, 1f)
                        val lumaLift = drop * 0.12f
                        r = (r + lumaLift).coerceIn(0f, 1f)
                        g = (g + lumaLift * 0.8f).coerceIn(0f, 1f)
                    }
                } else {
                    val spillZone = (1f - (chromaDist / (sim + smooth + 0.18f)).coerceIn(0f, 1f)) * spillAmt
                    if (spillZone > 0.01f) {
                        val luma = 0.299f * r + 0.587f * g + 0.114f * b
                        r = r + (luma - r) * spillZone * 0.65f
                        g = g + (luma - g) * spillZone * 0.65f
                        b = b + (luma - b) * spillZone * 0.65f
                    }
                }
            }

            rBuf[i] = r
            gBuf[i] = g
            bBuf[i] = b
        }

        // Pass 2: Edge Correction — Morphological Edge Choke (shrink matte inward to eliminate green fringes)
        var refinedAlpha = alphaBuf
        if (abs(chokeVal) > 0.02f && w > 2 && h > 2) {
            val choked = FloatArray(total)
            val blend = abs(chokeVal) * 2f // 0..1
            val erode = chokeVal > 0f
            for (y in 0 until h) {
                val yPrev = max(0, y - 1) * w
                val yCur = y * w
                val yNext = min(h - 1, y + 1) * w
                for (x in 0 until w) {
                    val xPrev = max(0, x - 1)
                    val xNext = min(w - 1, x + 1)
                    val c = refinedAlpha[yCur + x]
                    val n1 = refinedAlpha[yPrev + x]
                    val n2 = refinedAlpha[yNext + x]
                    val n3 = refinedAlpha[yCur + xPrev]
                    val n4 = refinedAlpha[yCur + xNext]
                    val extreme = if (erode) {
                        min(c, min(min(n1, n2), min(n3, n4)))
                    } else {
                        max(c, max(max(n1, n2), max(n3, n4)))
                    }
                    choked[yCur + x] = c + (extreme - c) * blend
                }
            }
            refinedAlpha = choked
        }

        // Pass 3: Edge Correction — Optical Edge Feather (3x3 Gaussian-like alpha smoothing on transition edges)
        if (featherVal > 0.04f && w > 2 && h > 2) {
            val feathered = FloatArray(total)
            val fMix = (featherVal * 0.92f).coerceIn(0f, 0.92f)
            for (y in 0 until h) {
                val yPrev = max(0, y - 1) * w
                val yCur = y * w
                val yNext = min(h - 1, y + 1) * w
                for (x in 0 until w) {
                    val xPrev = max(0, x - 1)
                    val xNext = min(w - 1, x + 1)
                    val center = refinedAlpha[yCur + x]
                    val avg = (
                        refinedAlpha[yPrev + xPrev] + refinedAlpha[yPrev + x] * 2f + refinedAlpha[yPrev + xNext] +
                            refinedAlpha[yCur + xPrev] * 2f + center * 4f + refinedAlpha[yCur + xNext] * 2f +
                            refinedAlpha[yNext + xPrev] + refinedAlpha[yNext + x] * 2f + refinedAlpha[yNext + xNext]
                        ) / 16f
                    feathered[yCur + x] = (center + (avg - center) * fMix).coerceIn(0f, 1f)
                }
            }
            refinedAlpha = feathered
        }

        // Compose final ARGB output (or pure B&W Alpha Matte diagnostic view)
        val outPixels = IntArray(total)
        for (i in 0 until total) {
            val aInt = (refinedAlpha[i] * 255f).roundToInt().coerceIn(0, 255)
            outPixels[i] = if (matteViewOnly) {
                (0xFF shl 24) or (aInt shl 16) or (aInt shl 8) or aInt
            } else {
                val rInt = (rBuf[i] * 255f).roundToInt().coerceIn(0, 255)
                val gInt = (gBuf[i] * 255f).roundToInt().coerceIn(0, 255)
                val bInt = (bBuf[i] * 255f).roundToInt().coerceIn(0, 255)
                (aInt shl 24) or (rInt shl 16) or (gInt shl 8) or bInt
            }
        }

        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPixels, 0, w, 0, 0, w, h)
        }
    }

    private fun downscaleIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (w * ratio).roundToInt().coerceAtLeast(1),
            (h * ratio).roundToInt().coerceAtLeast(1),
            true
        )
    }

    fun formatHex(colorHex: Long): String =
        "#%06X".format(colorHex and 0xFFFFFFL)
}
