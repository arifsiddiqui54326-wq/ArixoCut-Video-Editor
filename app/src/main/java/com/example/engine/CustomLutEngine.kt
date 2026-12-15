package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.CustomLut
import com.example.data.model.LutPreset
import com.example.data.model.StudioCatalog
import com.example.data.model.TimelineClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Curated Hollywood-grade cinematic 3D LUT preset with authentic 3-stop palette metadata
 * and instant zero-latency preview support.
 */
data class HollywoodLutPreset(
    val id: String,
    val name: String,
    val category: String,
    val filmReference: String,
    val gridBadge: String,
    val shadowHex: Long,
    val midtoneHex: Long,
    val highlightHex: Long,
    val preset: LutPreset
) {
    fun toCloudCustomLut(userId: String): CustomLut = CustomLut(
        userId = userId,
        name = name.take(48),
        category = category.take(32),
        format = "HOLLYWOOD_PRESET",
        gridSize = 33L,
        sourceFileName = "${id}_33pt.cube".take(96),
        redScale = preset.redScale.toDouble().coerceIn(0.3, 2.2),
        greenScale = preset.greenScale.toDouble().coerceIn(0.3, 2.2),
        blueScale = preset.blueScale.toDouble().coerceIn(0.3, 2.2),
        contrast = preset.contrast.toDouble().coerceIn(-0.8, 1.0),
        saturation = preset.saturation.toDouble().coerceIn(-1.0, 1.2),
        brightnessOffset = preset.brightnessOffset.toDouble().coerceIn(-80.0, 80.0),
        swatchHex = preset.swatchHex,
        shadowHex = shadowHex,
        midtoneHex = midtoneHex,
        highlightHex = highlightHex,
        latticeRgb = CustomLutEngine.synthesizeLatticeFromPreset(preset),
        favorite = true
    )
}

/**
 * Parsed result from an industry `.cube` (3D / 1D) or `.3dl` file ready for Firestore cloud sync.
 */
data class ParsedCustomLut(
    val name: String,
    val format: String,
    val gridSize: Long,
    val sourceFileName: String,
    val redScale: Double,
    val greenScale: Double,
    val blueScale: Double,
    val contrast: Double,
    val saturation: Double,
    val brightnessOffset: Double,
    val swatchHex: Long,
    val shadowHex: Long,
    val midtoneHex: Long,
    val highlightHex: Long,
    val latticeRgb: List<Double>
) {
    fun toCustomLut(userId: String, category: String = "Imported"): CustomLut = CustomLut(
        userId = userId,
        name = name.trim().ifBlank { "Custom 3D LUT" }.take(48),
        category = category.trim().ifBlank { "Imported" }.take(32),
        format = format,
        gridSize = gridSize.coerceIn(2L, 65L),
        sourceFileName = sourceFileName.take(96),
        redScale = redScale.coerceIn(0.3, 2.2),
        greenScale = greenScale.coerceIn(0.3, 2.2),
        blueScale = blueScale.coerceIn(0.3, 2.2),
        contrast = contrast.coerceIn(-0.8, 1.0),
        saturation = saturation.coerceIn(-1.0, 1.2),
        brightnessOffset = brightnessOffset.coerceIn(-80.0, 80.0),
        swatchHex = swatchHex,
        shadowHex = shadowHex,
        midtoneHex = midtoneHex,
        highlightHex = highlightHex,
        latticeRgb = latticeRgb.take(375),
        favorite = false
    )
}

/**
 * Industry 3D LUT Parser, Trilinear 5x5x5 Lattice Compressor, & Hollywood Cinema Preset Gallery.
 *
 * Supports:
 *  - Adobe / DaVinci Resolve / Premiere `.cube` 3D LUTs (`LUT_3D_SIZE 17/33/65`) & 1D LUTs (`LUT_1D_SIZE`)
 *  - Autodesk / Lustre / Nuke `.3dl` integer 3D lookup tables (10-bit / 12-bit / 16-bit)
 *  - Compact 5x5x5 trilinear RGB lattice serialization (375 floats, ~3 KB) for fast Firestore cloud sync
 *  - Analytical color-science extraction (RGB balance, contrast, saturation, 3-stop shadow/mid/highlight swatches)
 *  - Converting the active timeline Color Grading stack into a reusable cloud-synced 3D LUT
 */
object CustomLutEngine {

    const val COMPACT_LATTICE_DIM = 5 // 5 * 5 * 5 * 3 = 375 floats
    private const val MAX_FILE_BYTES = 8 * 1024 * 1024 // 8 MB guard against accidental binary video selection

    val galleryCategories: List<String> = listOf(
        "All",
        "My Cloud LUTs",
        "Blockbuster",
        "Film Stock",
        "Sci-Fi / Neon",
        "Noir / Drama",
        "Golden / Indie"
    )

    val hollywoodPresets: List<HollywoodLutPreset> = listOf(
        HollywoodLutPreset(
            id = "holly_teal_orange",
            name = "Blockbuster T&O",
            category = "Blockbuster",
            filmReference = "Summer IMAX Action • Cyan Shadows & Warm Skin",
            gridBadge = "33³",
            shadowHex = 0xFF0E2C3AL,
            midtoneHex = 0xFF6F7A7CL,
            highlightHex = 0xFFFFB870L,
            preset = LutPreset(
                id = "holly_teal_orange",
                name = "Blockbuster T&O",
                category = "Blockbuster",
                redScale = 1.14f,
                greenScale = 1.01f,
                blueScale = 0.90f,
                contrast = 0.24f,
                saturation = 0.18f,
                swatchHex = 0xFFFF8C42L,
                brightnessOffset = -6f,
                tintAlpha = 0.14f,
                vignetteStrength = 0.22f
            )
        ),
        HollywoodLutPreset(
            id = "holly_kodak_2383",
            name = "Kodak 2383 D65",
            category = "Film Stock",
            filmReference = "35mm Motion Picture Print • Rich Blacks & Creamy Roll-off",
            gridBadge = "2383",
            shadowHex = 0xFF142129L,
            midtoneHex = 0xFF8C6D56L,
            highlightHex = 0xFFFFE5BFL,
            preset = LutPreset(
                id = "holly_kodak_2383",
                name = "Kodak 2383 D65",
                category = "Film Stock",
                redScale = 1.10f,
                greenScale = 1.02f,
                blueScale = 0.91f,
                contrast = 0.28f,
                saturation = 0.10f,
                swatchHex = 0xFFE8A44AL,
                brightnessOffset = -5f,
                tintAlpha = 0.12f,
                vignetteStrength = 0.20f
            )
        ),
        HollywoodLutPreset(
            id = "holly_arri_logc709",
            name = "ARRI Alexa 709",
            category = "Film Stock",
            filmReference = "ARRI LogC to Rec.709 • Natural Cinema Skin & Wide Latitude",
            gridBadge = "ARRI",
            shadowHex = 0xFF1A2026L,
            midtoneHex = 0xFF8A837CL,
            highlightHex = 0xFFF7EFE4L,
            preset = LutPreset(
                id = "holly_arri_logc709",
                name = "ARRI Alexa 709",
                category = "Film Stock",
                redScale = 1.04f,
                greenScale = 1.02f,
                blueScale = 0.97f,
                contrast = 0.16f,
                saturation = 0.08f,
                swatchHex = 0xFFD9C3A3L,
                brightnessOffset = 2f,
                tintAlpha = 0.08f,
                vignetteStrength = 0.12f
            )
        ),
        HollywoodLutPreset(
            id = "holly_dune_amber",
            name = "Arrakis Desert Gold",
            category = "Blockbuster",
            filmReference = "Epic Sci-Fi Ochre • Sun-Baked Sand & Desaturated Slate",
            gridBadge = "IMAX",
            shadowHex = 0xFF281D16L,
            midtoneHex = 0xFFB88850L,
            highlightHex = 0xFFFFDF9CL,
            preset = LutPreset(
                id = "holly_dune_amber",
                name = "Arrakis Desert Gold",
                category = "Blockbuster",
                redScale = 1.22f,
                greenScale = 1.04f,
                blueScale = 0.74f,
                contrast = 0.22f,
                saturation = -0.14f,
                swatchHex = 0xFFD99B43L,
                brightnessOffset = -4f,
                tintAlpha = 0.20f,
                vignetteStrength = 0.26f
            )
        ),
        HollywoodLutPreset(
            id = "holly_blade_2049",
            name = "Neo-Noir 2049",
            category = "Sci-Fi / Neon",
            filmReference = "Atmospheric Cyan Haze & Sodium Vapor Amber Highlights",
            gridBadge = "65³",
            shadowHex = 0xFF0A2433L,
            midtoneHex = 0xFF3E788CL,
            highlightHex = 0xFFFF9B4AL,
            preset = LutPreset(
                id = "holly_blade_2049",
                name = "Neo-Noir 2049",
                category = "Sci-Fi / Neon",
                redScale = 0.96f,
                greenScale = 1.07f,
                blueScale = 1.18f,
                contrast = 0.30f,
                saturation = 0.16f,
                swatchHex = 0xFF00C2D1L,
                brightnessOffset = -10f,
                tintAlpha = 0.22f,
                vignetteStrength = 0.32f
            )
        ),
        HollywoodLutPreset(
            id = "holly_oppenheimer",
            name = "70mm Tungsten",
            category = "Noir / Drama",
            filmReference = "65mm IMAX Drama • Cool Steel Shadows & Incandescent Skin",
            gridBadge = "70mm",
            shadowHex = 0xFF121922L,
            midtoneHex = 0xFF7B6B5CL,
            highlightHex = 0xFFFFD4A3L,
            preset = LutPreset(
                id = "holly_oppenheimer",
                name = "70mm Tungsten",
                category = "Noir / Drama",
                redScale = 1.09f,
                greenScale = 0.99f,
                blueScale = 0.89f,
                contrast = 0.34f,
                saturation = -0.12f,
                swatchHex = 0xFFC87D4BL,
                brightnessOffset = -8f,
                tintAlpha = 0.14f,
                vignetteStrength = 0.28f
            )
        ),
        HollywoodLutPreset(
            id = "holly_joker_emerald",
            name = "Gotham Emerald Grit",
            category = "Noir / Drama",
            filmReference = "Fluorescent 70s Urban • Viridian Shadows & Warm Rust",
            gridBadge = "33³",
            shadowHex = 0xFF0D2B24L,
            midtoneHex = 0xFF477A65L,
            highlightHex = 0xFFE8BE78L,
            preset = LutPreset(
                id = "holly_joker_emerald",
                name = "Gotham Emerald Grit",
                category = "Noir / Drama",
                redScale = 0.92f,
                greenScale = 1.12f,
                blueScale = 0.95f,
                contrast = 0.26f,
                saturation = 0.06f,
                swatchHex = 0xFF2E9E78L,
                brightnessOffset = -12f,
                tintAlpha = 0.18f,
                vignetteStrength = 0.30f
            )
        ),
        HollywoodLutPreset(
            id = "holly_cinestill_800t",
            name = "CineStill 800T",
            category = "Film Stock",
            filmReference = "Tungsten Night Film • Electric Halation & Cool Midtones",
            gridBadge = "800T",
            shadowHex = 0xFF0F2036L,
            midtoneHex = 0xFF4D7999L,
            highlightHex = 0xFFFF6B5BL,
            preset = LutPreset(
                id = "holly_cinestill_800t",
                name = "CineStill 800T",
                category = "Film Stock",
                redScale = 1.02f,
                greenScale = 1.04f,
                blueScale = 1.20f,
                contrast = 0.20f,
                saturation = 0.22f,
                swatchHex = 0xFF3E8EDFL,
                brightnessOffset = -6f,
                tintAlpha = 0.18f,
                vignetteStrength = 0.24f
            )
        ),
        HollywoodLutPreset(
            id = "holly_fuji_eterna",
            name = "Fuji Eterna 250D",
            category = "Film Stock",
            filmReference = "Japanese Cinema Emulsion • Soft Mint Highlights & Pastel Skin",
            gridBadge = "250D",
            shadowHex = 0xFF1D2927L,
            midtoneHex = 0xFF7B9189L,
            highlightHex = 0xFFF2ECE0L,
            preset = LutPreset(
                id = "holly_fuji_eterna",
                name = "Fuji Eterna 250D",
                category = "Film Stock",
                redScale = 0.98f,
                greenScale = 1.07f,
                blueScale = 1.02f,
                contrast = 0.06f,
                saturation = -0.06f,
                swatchHex = 0xFF6ABEA7L,
                brightnessOffset = 6f,
                tintAlpha = 0.10f,
                vignetteStrength = 0.10f
            )
        ),
        HollywoodLutPreset(
            id = "holly_cyber_violet",
            name = "Hyperion Cyber Neon",
            category = "Sci-Fi / Neon",
            filmReference = "Night City Synthwave • Ultraviolet Shadows & Hot Magenta",
            gridBadge = "33³",
            shadowHex = 0xFF1E0E3AL,
            midtoneHex = 0xFF8A38C4L,
            highlightHex = 0xFFFF4DA6L,
            preset = LutPreset(
                id = "holly_cyber_violet",
                name = "Hyperion Cyber Neon",
                category = "Sci-Fi / Neon",
                redScale = 1.15f,
                greenScale = 0.88f,
                blueScale = 1.24f,
                contrast = 0.26f,
                saturation = 0.34f,
                swatchHex = 0xFFB84DFFL,
                brightnessOffset = -8f,
                tintAlpha = 0.22f,
                vignetteStrength = 0.28f
            )
        ),
        HollywoodLutPreset(
            id = "holly_matrix_phosphor",
            name = "Matrix Phosphor",
            category = "Sci-Fi / Neon",
            filmReference = "CRT Digital Green • Crushed Charcoal & Emerald Midtones",
            gridBadge = "33³",
            shadowHex = 0xFF071A10L,
            midtoneHex = 0xFF287A46L,
            highlightHex = 0xFFA4F5B8L,
            preset = LutPreset(
                id = "holly_matrix_phosphor",
                name = "Matrix Phosphor",
                category = "Sci-Fi / Neon",
                redScale = 0.82f,
                greenScale = 1.20f,
                blueScale = 0.86f,
                contrast = 0.32f,
                saturation = 0.12f,
                swatchHex = 0xFF00D676L,
                brightnessOffset = -12f,
                tintAlpha = 0.20f,
                vignetteStrength = 0.30f
            )
        ),
        HollywoodLutPreset(
            id = "holly_bleach_bypass",
            name = "Bleach Bypass 35mm",
            category = "Blockbuster",
            filmReference = "Silver-Retention Thriller • Steely High Contrast & Gritty Texture",
            gridBadge = "65³",
            shadowHex = 0xFF11151AL,
            midtoneHex = 0xFF6B737BL,
            highlightHex = 0xFFE6ECEFL,
            preset = LutPreset(
                id = "holly_bleach_bypass",
                name = "Bleach Bypass 35mm",
                category = "Blockbuster",
                redScale = 1.00f,
                greenScale = 1.01f,
                blueScale = 1.04f,
                contrast = 0.44f,
                saturation = -0.46f,
                swatchHex = 0xFF8C9AA8L,
                brightnessOffset = -10f,
                tintAlpha = 0.10f,
                vignetteStrength = 0.34f
            )
        ),
        HollywoodLutPreset(
            id = "holly_silver_noir",
            name = "Silver Gelatin Noir",
            category = "Noir / Drama",
            filmReference = "Double-X Monochrome • Deep Velvet Blacks & Luminous Whites",
            gridBadge = "B&W",
            shadowHex = 0xFF0A0A0CL,
            midtoneHex = 0xFF727278L,
            highlightHex = 0xFFF4F4F6L,
            preset = LutPreset(
                id = "holly_silver_noir",
                name = "Silver Gelatin Noir",
                category = "Noir / Drama",
                redScale = 1.03f,
                greenScale = 1.00f,
                blueScale = 0.96f,
                contrast = 0.42f,
                saturation = -1.0f,
                swatchHex = 0xFFC0C4CCL,
                brightnessOffset = -6f,
                tintAlpha = 0.04f,
                vignetteStrength = 0.36f
            )
        ),
        HollywoodLutPreset(
            id = "holly_moonlight_indigo",
            name = "Moonlight Indigo",
            category = "Noir / Drama",
            filmReference = "Art-House Nocturne • Cobalt Velvet Shadows & Soft Pearl Skin",
            gridBadge = "33³",
            shadowHex = 0xFF0C1638L,
            midtoneHex = 0xFF3A528CL,
            highlightHex = 0xFFD9E6FFL,
            preset = LutPreset(
                id = "holly_moonlight_indigo",
                name = "Moonlight Indigo",
                category = "Noir / Drama",
                redScale = 0.88f,
                greenScale = 0.96f,
                blueScale = 1.22f,
                contrast = 0.22f,
                saturation = 0.14f,
                swatchHex = 0xFF4D7BFFL,
                brightnessOffset = -10f,
                tintAlpha = 0.18f,
                vignetteStrength = 0.28f
            )
        ),
        HollywoodLutPreset(
            id = "holly_wes_pastel",
            name = "Grand Pastel Warm",
            category = "Golden / Indie",
            filmReference = "Storybook Indie Cinema • Buttercream Highlights & Rose Midtones",
            gridBadge = "33³",
            shadowHex = 0xFF3A2824L,
            midtoneHex = 0xFFD9957EL,
            highlightHex = 0xFFFFF0C8L,
            preset = LutPreset(
                id = "holly_wes_pastel",
                name = "Grand Pastel Warm",
                category = "Golden / Indie",
                redScale = 1.14f,
                greenScale = 1.05f,
                blueScale = 0.88f,
                contrast = 0.04f,
                saturation = 0.16f,
                swatchHex = 0xFFFFAE8AL,
                brightnessOffset = 10f,
                tintAlpha = 0.14f,
                vignetteStrength = 0.10f
            )
        ),
        HollywoodLutPreset(
            id = "holly_golden_coast",
            name = "Sunset 16mm Gold",
            category = "Golden / Indie",
            filmReference = "California Magic Hour • Honeyed Flare & Warm Amber Glow",
            gridBadge = "16mm",
            shadowHex = 0xFF2B1C14L,
            midtoneHex = 0xFFC98042L,
            highlightHex = 0xFFFFE7A0L,
            preset = LutPreset(
                id = "holly_golden_coast",
                name = "Sunset 16mm Gold",
                category = "Golden / Indie",
                redScale = 1.18f,
                greenScale = 1.06f,
                blueScale = 0.80f,
                contrast = 0.14f,
                saturation = 0.20f,
                swatchHex = 0xFFFFB838L,
                brightnessOffset = 6f,
                tintAlpha = 0.18f,
                vignetteStrength = 0.16f
            )
        )
    )

    fun findHollywoodLutPreset(id: String): LutPreset? =
        hollywoodPresets.firstOrNull { it.id == id }?.preset

    fun findHollywoodItem(id: String): HollywoodLutPreset? =
        hollywoodPresets.firstOrNull { it.id == id }

    /**
     * Unified LUT resolver checking:
     * 1. User's cloud-synced Custom 3D LUTs
     * 2. Curated Hollywood Cinema Gallery presets
     * 3. Built-in StudioCatalog filters/LUTs
     */
    fun resolveLutPreset(lutId: String, customLuts: List<CustomLut> = emptyList()): LutPreset {
        if (lutId.isBlank() || lutId == "none") return StudioCatalog.findLut("none")
        customLuts.firstOrNull { it.id == lutId }?.let { return it.toLutPreset() }
        findHollywoodLutPreset(lutId)?.let { return it }
        return StudioCatalog.findLut(lutId)
    }

    fun resolveActiveLutName(lutId: String, customLuts: List<CustomLut> = emptyList()): String {
        if (lutId.isBlank() || lutId == "none") return "Original"
        return resolveLutPreset(lutId, customLuts).name
    }

    /**
     * Parses a real `.cube` (3D or 1D) or `.3dl` file from a zero-permission Storage Access Framework Uri.
     */
    suspend fun parseLutFromUri(context: Context, uri: Uri): Result<ParsedCustomLut> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = resolveFileName(context, uri)
                val lower = fileName.lowercase()
                val rawText = readTextBounded(context, uri)
                require(rawText.isNotBlank()) { "The selected LUT file is empty." }

                val parsed = if (lower.endsWith(".3dl")) {
                    parse3dlContent(rawText, fileName)
                } else {
                    parseCubeContent(rawText, fileName)
                }
                parsed
            }
        }

    private fun resolveFileName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0)
                        if (!name.isNullOrBlank()) return name.take(96)
                    }
                }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.take(96) ?: "custom_grade.cube"
    }

    private fun readTextBounded(context: Context, uri: Uri): String {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open the selected LUT file.")
        stream.use { input ->
            val sb = StringBuilder()
            val reader = BufferedReader(InputStreamReader(input, Charsets.UTF_8))
            var totalChars = 0
            var line: String? = reader.readLine()
            while (line != null) {
                totalChars += line.length + 1
                if (totalChars > MAX_FILE_BYTES) {
                    throw IllegalArgumentException("File is too large. Please pick a standard .cube or .3dl LUT file.")
                }
                sb.append(line).append('\n')
                line = reader.readLine()
            }
            return sb.toString()
        }
    }

    internal fun parseCubeContent(content: String, fileName: String): ParsedCustomLut {
        var title: String? = null
        var size3D = 0
        var size1D = 0
        val domainMin = floatArrayOf(0f, 0f, 0f)
        val domainMax = floatArrayOf(1f, 1f, 1f)
        val triplets = ArrayList<Float>(33 * 33 * 33 * 3)

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.substringBefore('#').trim()
            if (line.isEmpty()) return@forEach

            val upper = line.uppercase()
            when {
                upper.startsWith("TITLE") -> {
                    val extracted = line.substringAfter("TITLE", "").trim().trim('"', '\'')
                    if (extracted.isNotBlank()) title = extracted
                }
                upper.startsWith("LUT_3D_SIZE") -> {
                    size3D = line.split(Regex("\\s+")).getOrNull(1)?.toIntOrNull() ?: 0
                }
                upper.startsWith("LUT_1D_SIZE") -> {
                    size1D = line.split(Regex("\\s+")).getOrNull(1)?.toIntOrNull() ?: 0
                }
                upper.startsWith("DOMAIN_MIN") -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 4) {
                        domainMin[0] = parts[1].toFloatOrNull() ?: 0f
                        domainMin[1] = parts[2].toFloatOrNull() ?: 0f
                        domainMin[2] = parts[3].toFloatOrNull() ?: 0f
                    }
                }
                upper.startsWith("DOMAIN_MAX") -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 4) {
                        domainMax[0] = parts[1].toFloatOrNull() ?: 1f
                        domainMax[1] = parts[2].toFloatOrNull() ?: 1f
                        domainMax[2] = parts[3].toFloatOrNull() ?: 1f
                    }
                }
                else -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 3) {
                        val r = parts[0].toFloatOrNull()
                        val g = parts[1].toFloatOrNull()
                        val b = parts[2].toFloatOrNull()
                        if (r != null && g != null && b != null) {
                            triplets.add(normalizeChannel(r, domainMin[0], domainMax[0]))
                            triplets.add(normalizeChannel(g, domainMin[1], domainMax[1]))
                            triplets.add(normalizeChannel(b, domainMin[2], domainMax[2]))
                        }
                    }
                }
            }
        }

        val totalEntries = triplets.size / 3
        require(totalEntries >= 8) {
            "No valid RGB LUT entries found. Please select a valid .cube or .3dl color grading file."
        }

        // Determine if 3D or 1D
        val is1D = size3D == 0 && size1D > 0
        val cleanName = (title ?: fileName.substringBeforeLast('.'))
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { "Imported 3D LUT" }
            .take(48)

        return if (is1D) {
            val lattice = buildCompactLatticeFrom1D(triplets, totalEntries)
            analyzeCompactLattice(
                name = cleanName,
                format = "CUBE_1D",
                gridSize = size1D.coerceIn(2, 65).toLong(),
                sourceFileName = fileName,
                compactLattice = lattice
            )
        } else {
            val detectedDim = if (size3D >= 2) {
                size3D
            } else {
                val root = cbrt(totalEntries.toDouble()).roundToInt()
                require(root >= 2) { "Unsupported 3D LUT cube size ($totalEntries entries)." }
                root
            }
            val expectedEntries = detectedDim * detectedDim * detectedDim
            require(totalEntries >= expectedEntries) {
                "Incomplete ${detectedDim}x${detectedDim}x${detectedDim} LUT file ($totalEntries/$expectedEntries rows)."
            }
            // Standard .cube order: Red varies fastest, then Green, then Blue (idx = r + g*N + b*N*N)
            val compactLattice = downsample3DToCompactLattice(
                triplets = triplets,
                dim = detectedDim,
                blueFastest = false
            )
            analyzeCompactLattice(
                name = cleanName,
                format = "CUBE_3D",
                gridSize = detectedDim.coerceIn(2, 65).toLong(),
                sourceFileName = fileName,
                compactLattice = compactLattice
            )
        }
    }

    internal fun parse3dlContent(content: String, fileName: String): ParsedCustomLut {
        val rawTriplets = ArrayList<Float>(17 * 17 * 17 * 3)
        var maxVal = 0f

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.substringBefore('#').trim()
            if (line.isEmpty()) return@forEach
            val parts = line.split(Regex("\\s+"))
            // Skip shaper header rows (typically 17 or 33 integers on one line) and metadata lines
            if (parts.size == 3) {
                val r = parts[0].toFloatOrNull()
                val g = parts[1].toFloatOrNull()
                val b = parts[2].toFloatOrNull()
                if (r != null && g != null && b != null) {
                    rawTriplets.add(r)
                    rawTriplets.add(g)
                    rawTriplets.add(b)
                    maxVal = max(maxVal, max(r, max(g, b)))
                }
            }
        }

        val totalEntries = rawTriplets.size / 3
        require(totalEntries >= 8) {
            "No valid 3D LUT triplets found in .3dl file."
        }

        val scaleDivisor = when {
            maxVal <= 1.05f -> 1f
            maxVal <= 1024f -> 1023f
            maxVal <= 4096f -> 4095f
            else -> 65535f
        }

        val normalized = ArrayList<Float>(rawTriplets.size)
        for (v in rawTriplets) {
            normalized.add((v / scaleDivisor).coerceIn(0f, 1f))
        }

        val dim = cbrt(totalEntries.toDouble()).roundToInt().coerceAtLeast(2)
        require(totalEntries >= dim * dim * dim) {
            "Incomplete .3dl cube table ($totalEntries entries)."
        }

        // Autodesk .3dl order: Blue varies fastest, then Green, then Red (idx = b + g*N + r*N*N)
        val compactLattice = downsample3DToCompactLattice(
            triplets = normalized,
            dim = dim,
            blueFastest = true
        )

        val cleanName = fileName.substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { "Imported 3DL LUT" }
            .take(48)

        return analyzeCompactLattice(
            name = cleanName,
            format = "LUT_3DL",
            gridSize = dim.coerceIn(2, 65).toLong(),
            sourceFileName = fileName,
            compactLattice = compactLattice
        )
    }

    private fun normalizeChannel(value: Float, minV: Float, maxV: Float): Float {
        val span = (maxV - minV).takeIf { abs(it) > 1e-4f } ?: 1f
        return ((value - minV) / span).coerceIn(0f, 1f)
    }

    private fun downsample3DToCompactLattice(
        triplets: List<Float>,
        dim: Int,
        blueFastest: Boolean
    ): List<Double> {
        val out = ArrayList<Double>(COMPACT_LATTICE_DIM * COMPACT_LATTICE_DIM * COMPACT_LATTICE_DIM * 3)
        val last = COMPACT_LATTICE_DIM - 1
        // Always store compact lattice in standard .cube layout: b outer, g middle, r inner
        for (bi in 0..last) {
            val b = bi.toFloat() / last
            for (gi in 0..last) {
                val g = gi.toFloat() / last
                for (ri in 0..last) {
                    val r = ri.toFloat() / last
                    val (sr, sg, sb) = sampleFullCube(triplets, dim, r, g, b, blueFastest)
                    out.add(round4(sr))
                    out.add(round4(sg))
                    out.add(round4(sb))
                }
            }
        }
        return out
    }

    private fun buildCompactLatticeFrom1D(triplets: List<Float>, entries: Int): List<Double> {
        fun sample1D(t: Float, channelOffset: Int): Float {
            val pos = t.coerceIn(0f, 1f) * (entries - 1)
            val lo = floor(pos).toInt().coerceIn(0, entries - 1)
            val hi = min(lo + 1, entries - 1)
            val frac = pos - lo
            val v0 = triplets[lo * 3 + channelOffset]
            val v1 = triplets[hi * 3 + channelOffset]
            return (v0 + (v1 - v0) * frac).coerceIn(0f, 1f)
        }

        val out = ArrayList<Double>(COMPACT_LATTICE_DIM * COMPACT_LATTICE_DIM * COMPACT_LATTICE_DIM * 3)
        val last = COMPACT_LATTICE_DIM - 1
        for (bi in 0..last) {
            val sb = sample1D(bi.toFloat() / last, 2)
            for (gi in 0..last) {
                val sg = sample1D(gi.toFloat() / last, 1)
                for (ri in 0..last) {
                    val sr = sample1D(ri.toFloat() / last, 0)
                    out.add(round4(sr))
                    out.add(round4(sg))
                    out.add(round4(sb))
                }
            }
        }
        return out
    }

    private fun sampleFullCube(
        triplets: List<Float>,
        dim: Int,
        r: Float,
        g: Float,
        b: Float,
        blueFastest: Boolean
    ): Triple<Float, Float, Float> {
        val rx = r.coerceIn(0f, 1f) * (dim - 1)
        val gx = g.coerceIn(0f, 1f) * (dim - 1)
        val bx = b.coerceIn(0f, 1f) * (dim - 1)

        val r0 = floor(rx).toInt().coerceIn(0, dim - 1)
        val g0 = floor(gx).toInt().coerceIn(0, dim - 1)
        val b0 = floor(bx).toInt().coerceIn(0, dim - 1)
        val r1 = min(r0 + 1, dim - 1)
        val g1 = min(g0 + 1, dim - 1)
        val b1 = min(b0 + 1, dim - 1)

        val fr = rx - r0
        val fg = gx - g0
        val fb = bx - b0

        fun fetch(ri: Int, gi: Int, bi: Int, ch: Int): Float {
            val idx = if (blueFastest) {
                ((ri * dim + gi) * dim + bi) * 3 + ch
            } else {
                ((bi * dim + gi) * dim + ri) * 3 + ch
            }
            return triplets.getOrElse(idx) { 0f }
        }

        fun trilinear(ch: Int): Float {
            val c000 = fetch(r0, g0, b0, ch)
            val c100 = fetch(r1, g0, b0, ch)
            val c010 = fetch(r0, g1, b0, ch)
            val c110 = fetch(r1, g1, b0, ch)
            val c001 = fetch(r0, g0, b1, ch)
            val c101 = fetch(r1, g0, b1, ch)
            val c011 = fetch(r0, g1, b1, ch)
            val c111 = fetch(r1, g1, b1, ch)

            val c00 = c000 + (c100 - c000) * fr
            val c10 = c010 + (c110 - c010) * fr
            val c01 = c001 + (c101 - c001) * fr
            val c11 = c011 + (c111 - c011) * fr

            val c0 = c00 + (c10 - c00) * fg
            val c1 = c01 + (c11 - c01) * fg

            return (c0 + (c1 - c0) * fb).coerceIn(0f, 1f)
        }

        return Triple(trilinear(0), trilinear(1), trilinear(2))
    }

    /**
     * Evaluates a compact 5x5x5 lattice stored in Firestore using trilinear interpolation.
     */
    fun evaluateCompactLattice(
        latticeRgb: List<Double>,
        r: Float,
        g: Float,
        b: Float
    ): Triple<Float, Float, Float> {
        val expected = COMPACT_LATTICE_DIM * COMPACT_LATTICE_DIM * COMPACT_LATTICE_DIM * 3
        if (latticeRgb.size < expected) return Triple(r, g, b)

        val dim = COMPACT_LATTICE_DIM
        val rx = r.coerceIn(0f, 1f) * (dim - 1)
        val gx = g.coerceIn(0f, 1f) * (dim - 1)
        val bx = b.coerceIn(0f, 1f) * (dim - 1)

        val r0 = floor(rx).toInt().coerceIn(0, dim - 1)
        val g0 = floor(gx).toInt().coerceIn(0, dim - 1)
        val b0 = floor(bx).toInt().coerceIn(0, dim - 1)
        val r1 = min(r0 + 1, dim - 1)
        val g1 = min(g0 + 1, dim - 1)
        val b1 = min(b0 + 1, dim - 1)

        val fr = rx - r0
        val fg = gx - g0
        val fb = bx - b0

        fun fetch(ri: Int, gi: Int, bi: Int, ch: Int): Float =
            latticeRgb[((bi * dim + gi) * dim + ri) * 3 + ch].toFloat()

        fun trilinear(ch: Int): Float {
            val c000 = fetch(r0, g0, b0, ch)
            val c100 = fetch(r1, g0, b0, ch)
            val c010 = fetch(r0, g1, b0, ch)
            val c110 = fetch(r1, g1, b0, ch)
            val c001 = fetch(r0, g0, b1, ch)
            val c101 = fetch(r1, g0, b1, ch)
            val c011 = fetch(r0, g1, b1, ch)
            val c111 = fetch(r1, g1, b1, ch)

            val c00 = c000 + (c100 - c000) * fr
            val c10 = c010 + (c110 - c010) * fr
            val c01 = c001 + (c101 - c001) * fr
            val c11 = c011 + (c111 - c011) * fr

            val c0 = c00 + (c10 - c00) * fg
            val c1 = c01 + (c11 - c01) * fg
            return (c0 + (c1 - c0) * fb).coerceIn(0f, 1f)
        }

        return Triple(trilinear(0), trilinear(1), trilinear(2))
    }

    /**
     * Applies a true 3D trilinear LUT lattice directly to a preview thumbnail Bitmap.
     */
    fun apply3DLutToBitmap(source: Bitmap, latticeRgb: List<Double>, intensity: Float = 1f): Bitmap {
        val t = intensity.coerceIn(0f, 1f)
        if (t < 0.02f || latticeRgb.size < COMPACT_LATTICE_DIM * COMPACT_LATTICE_DIM * COMPACT_LATTICE_DIM * 3) {
            return source
        }
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            val r = ((px ushr 16) and 0xFF) / 255f
            val g = ((px ushr 8) and 0xFF) / 255f
            val b = (px and 0xFF) / 255f
            val (lr, lg, lb) = evaluateCompactLattice(latticeRgb, r, g, b)
            val outR = ((r + (lr - r) * t) * 255f).roundToInt().coerceIn(0, 255)
            val outG = ((g + (lg - g) * t) * 255f).roundToInt().coerceIn(0, 255)
            val outB = ((b + (lb - b) * t) * 255f).roundToInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Synthesizes a compact 5x5x5 3D LUT lattice from a LutPreset + optional TimelineClip grade stack
     * so creators can save their own timeline grade as a real cloud-synced 3D LUT!
     */
    fun synthesizeLatticeFromPreset(preset: LutPreset, clip: TimelineClip? = null): List<Double> {
        val out = ArrayList<Double>(COMPACT_LATTICE_DIM * COMPACT_LATTICE_DIM * COMPACT_LATTICE_DIM * 3)
        val last = COMPACT_LATTICE_DIM - 1

        val c = (clip?.contrast ?: 0.0).toFloat()
        val s = (clip?.saturation ?: 0.0).toFloat()
        val b = (clip?.brightness ?: 0.0).toFloat()
        val warm = (clip?.warmth ?: 0.0).toFloat()
        val tint = (clip?.tint ?: 0.0).toFloat()
        val exp = (clip?.exposure ?: 0.0).toFloat()
        val totalSat = (1f + preset.saturation + s).coerceIn(0f, 2.2f)
        val contrastScale = (1f + preset.contrast * 0.6f + c * 1.1f).coerceIn(0.45f, 2.2f)
        val expScale = (1f + exp * 0.85f).coerceIn(0.5f, 2.0f)
        val offset = (b * 0.45f) + (preset.brightnessOffset / 255f)

        for (bi in 0..last) {
            val bv = bi.toFloat() / last
            for (gi in 0..last) {
                val gv = gi.toFloat() / last
                for (ri in 0..last) {
                    val rv = ri.toFloat() / last
                    val luma = 0.2126f * rv + 0.7152f * gv + 0.0722f * bv
                    val sr = luma + (rv - luma) * totalSat
                    val sg = luma + (gv - luma) * totalSat
                    val sb = luma + (bv - luma) * totalSat

                    val or = (((sr - 0.5f) * contrastScale + 0.5f) * preset.redScale * expScale * (1f + warm * 0.3f) + offset)
                        .coerceIn(0f, 1f)
                    val og = (((sg - 0.5f) * contrastScale + 0.5f) * preset.greenScale * expScale * (1f + tint * 0.25f) + offset)
                        .coerceIn(0f, 1f)
                    val ob = (((sb - 0.5f) * contrastScale + 0.5f) * preset.blueScale * expScale * (1f - warm * 0.3f) + offset)
                        .coerceIn(0f, 1f)

                    out.add(round4(or))
                    out.add(round4(og))
                    out.add(round4(ob))
                }
            }
        }
        return out
    }

    /**
     * Converts the user's current active LUT + timeline Color Grading adjustments into a cloud-syncable 3D LUT.
     */
    fun createLutFromCurrentGrade(
        userId: String,
        name: String,
        baseLut: LutPreset,
        lutIntensity: Float,
        clip: TimelineClip?
    ): CustomLut {
        val t = lutIntensity.coerceIn(0f, 1f)
        val blendedPreset = LutPreset(
            id = "grade_tmp",
            name = name,
            category = "Studio Grade",
            redScale = (1f + (baseLut.redScale - 1f) * t).coerceIn(0.4f, 2.0f),
            greenScale = (1f + (baseLut.greenScale - 1f) * t).coerceIn(0.4f, 2.0f),
            blueScale = (1f + (baseLut.blueScale - 1f) * t).coerceIn(0.4f, 2.0f),
            contrast = (baseLut.contrast * t).coerceIn(-0.6f, 0.9f),
            saturation = (baseLut.saturation * t).coerceIn(-0.95f, 1.0f),
            swatchHex = baseLut.swatchHex,
            brightnessOffset = (baseLut.brightnessOffset * t).coerceIn(-60f, 60f)
        )
        val lattice = synthesizeLatticeFromPreset(blendedPreset, clip)
        val analyzed = analyzeCompactLattice(
            name = name.trim().ifBlank { "My Cinema Grade" }.take(48),
            format = "STUDIO_GRADE",
            gridSize = 17L,
            sourceFileName = "${name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").take(36)}.cube",
            compactLattice = lattice
        )
        return analyzed.toCustomLut(userId = userId, category = "Studio Grade")
    }

    private fun analyzeCompactLattice(
        name: String,
        format: String,
        gridSize: Long,
        sourceFileName: String,
        compactLattice: List<Double>
    ): ParsedCustomLut {
        // Probe neutral ramp stops
        val (shR, shG, shB) = evaluateCompactLattice(compactLattice, 0.16f, 0.16f, 0.16f)
        val (midR, midG, midB) = evaluateCompactLattice(compactLattice, 0.50f, 0.50f, 0.50f)
        val (hiR, hiG, hiB) = evaluateCompactLattice(compactLattice, 0.86f, 0.86f, 0.86f)

        val lumaShadow = 0.2126f * shR + 0.7152f * shG + 0.0722f * shB
        val lumaMid = 0.2126f * midR + 0.7152f * midG + 0.0722f * midB
        val lumaHi = 0.2126f * hiR + 0.7152f * hiG + 0.0722f * hiB

        // Derive RGB channel balance relative to neutral gray mid-high average
        val avgR = (midR + hiR) * 0.5f
        val avgG = (midG + hiG) * 0.5f
        val avgB = (midB + hiB) * 0.5f
        val avgNeutral = ((avgR + avgG + avgB) / 3f).coerceAtLeast(0.08f)

        val redScale = (avgR / avgNeutral).coerceIn(0.45f, 1.85f)
        val greenScale = (avgG / avgNeutral).coerceIn(0.45f, 1.85f)
        val blueScale = (avgB / avgNeutral).coerceIn(0.45f, 1.85f)

        // Contrast from slope between highlight (0.86) and shadow (0.16) vs neutral span 0.70
        val slope = (lumaHi - lumaShadow) / 0.70f
        val contrast = ((slope - 1f) * 0.75f).coerceIn(-0.6f, 0.85f)

        // Brightness offset from midtone luma shift
        val brightnessOffset = ((lumaMid - 0.50f) * 95f).coerceIn(-60f, 60f)

        // Saturation from probing RGB primaries at (0.85, 0.15, 0.15), (0.15, 0.85, 0.15), (0.15, 0.15, 0.85)
        val (prR, prG, prB) = evaluateCompactLattice(compactLattice, 0.85f, 0.15f, 0.15f)
        val (pgR, pgG, pgB) = evaluateCompactLattice(compactLattice, 0.15f, 0.85f, 0.15f)
        val (pbR, pbG, pbB) = evaluateCompactLattice(compactLattice, 0.15f, 0.15f, 0.85f)

        val chromaR = max(prR, max(prG, prB)) - min(prR, min(prG, prB))
        val chromaG = max(pgR, max(pgG, pgB)) - min(pgR, min(pgG, pgB))
        val chromaB = max(pbR, max(pbG, pbB)) - min(pbR, min(pbG, pbB))
        val avgChroma = (chromaR + chromaG + chromaB) / 3f
        // Neutral input chroma is 0.70
        val saturation = ((avgChroma / 0.70f) - 1f).coerceIn(-0.98f, 0.95f)

        val shadowHex = rgbToArgbHex(shR, shG, shB)
        val midtoneHex = rgbToArgbHex(midR, midG, midB)
        val highlightHex = rgbToArgbHex(hiR, hiG, hiB)

        // Vivid accent swatch reflecting dominant hue signature
        val swatchR = (0.35f + (redScale - 0.75f) * 0.7f + (hiR - 0.5f) * 0.35f).coerceIn(0.15f, 1f)
        val swatchG = (0.35f + (greenScale - 0.75f) * 0.7f + (hiG - 0.5f) * 0.35f).coerceIn(0.15f, 1f)
        val swatchB = (0.35f + (blueScale - 0.75f) * 0.7f + (hiB - 0.5f) * 0.35f).coerceIn(0.15f, 1f)
        val swatchHex = rgbToArgbHex(swatchR, swatchG, swatchB)

        return ParsedCustomLut(
            name = name,
            format = format,
            gridSize = gridSize,
            sourceFileName = sourceFileName,
            redScale = round4(redScale),
            greenScale = round4(greenScale),
            blueScale = round4(blueScale),
            contrast = round4(contrast),
            saturation = round4(saturation),
            brightnessOffset = round4(brightnessOffset),
            swatchHex = swatchHex,
            shadowHex = shadowHex,
            midtoneHex = midtoneHex,
            highlightHex = highlightHex,
            latticeRgb = compactLattice
        )
    }

    private fun rgbToArgbHex(r: Float, g: Float, b: Float): Long {
        val ri = (r.coerceIn(0f, 1f) * 255f).roundToInt()
        val gi = (g.coerceIn(0f, 1f) * 255f).roundToInt()
        val bi = (b.coerceIn(0f, 1f) * 255f).roundToInt()
        return (0xFFL shl 24) or (ri.toLong() shl 16) or (gi.toLong() shl 8) or bi.toLong()
    }

    private fun round4(v: Float): Double = (v * 10000.0).roundToInt() / 10000.0
}
