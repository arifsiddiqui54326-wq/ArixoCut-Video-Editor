package com.example.ui.screens

import androidx.compose.ui.graphics.nativeCanvas
import com.example.engine.SignatureTransition
import com.example.engine.SignatureTransitionRenderer
import com.example.engine.TransitionCut
import com.example.engine.cutTransitionAmount
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AnimationPreset
import com.example.data.model.LutPreset
import com.example.data.model.TransitionPreset
import com.example.data.model.VisualEffectPreset
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@DrawableRes
internal fun sampleImageForCategory(category: String): Int = when (category) {
    "Night Scene", "Neon", "Glitch", "Party", "3D", "Screen", "Graffiti", "Cyberpunk" ->
        R.drawable.img_tpl_neon_reels_1797260553221
    "Scenery", "Movies", "Cinema LUTs", "Mono", "Classic", "Intro & Outro", "Texture", "Edit" ->
        R.drawable.img_tpl_cinematic_travel_1797260555794
    else ->
        R.drawable.img_tpl_wedding_film_1797260552799
}

@Composable
internal fun CapCutNoneTile(
    label: String = "None",
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianSurfaceVariant)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) NeonCyan else ObsidianOutline,
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Block,
                contentDescription = label,
                tint = if (selected) NeonCyan else InkSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (selected) NeonCyan else InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// =============================================================================
// 1. FILTER LIVE IMAGE THUMBNAIL (Bold ColorMatrix + Tint Wash + Vignette)
// =============================================================================
@Composable
internal fun FilterLiveThumbnail(
    preset: LutPreset,
    selected: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorFilter = remember(preset) { buildPresetColorFilter(preset, 1f) }
    val imgRes = remember(preset.category) { sampleImageForCategory(preset.category) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("filter_tile_${preset.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianElevated)
                .border(
                    width = if (selected) 2.dp else 0.8.dp,
                    color = if (selected) NeonCyan else ObsidianOutline.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            Image(
                painter = painterResource(id = imgRes),
                contentDescription = preset.name,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
            // Signature mood tint & vignette so every filter tile is unmistakably distinct
            if (preset.tintAlpha > 0.01f || preset.vignetteStrength > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (preset.tintAlpha > 0.01f) {
                        drawRect(Color(preset.swatchHex).copy(alpha = preset.tintAlpha))
                    }
                    if (preset.vignetteStrength > 0.01f) {
                        drawRect(
                            Brush.radialGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = preset.vignetteStrength)),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.minDimension * 0.68f
                            )
                        )
                    }
                }
            }
            SaveStarCorner(
                isSaved = isSaved,
                onClick = onToggleSave,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = preset.name,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) NeonCyan else InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// =============================================================================
// 2. EFFECT LIVE IMAGE THUMBNAIL (45+ Unique Live Shaders + Splits + Motion)
// =============================================================================
@Composable
internal fun EffectLiveThumbnail(
    preset: VisualEffectPreset,
    phase: Float,
    selected: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val imgRes = remember(preset.id, preset.category, preset.effectType, preset.patternSeed) {
        val pool = listOf(
            R.drawable.img_tpl_neon_reels_1797260553221,
            R.drawable.img_tpl_cinematic_travel_1797260555794,
            R.drawable.img_studio_hero_1797260550803,
            R.drawable.img_tpl_wedding_film_1797260552799
        )
        val idx = ((preset.id.hashCode() and 0x7FFFFFFF) + preset.patternSeed) % pool.size
        pool[idx]
    }

    val style = preset.renderStyle
    val isBlur = style in setOf("BLUR_HALO", "BLUR_MOTION", "ZOOM_BLUR", "BLUR_EDGE", "DIAMOND_BLUR")
    val shakeX = when (style) {
        "SHAKE_CAM" -> sin(phase * 7f) * 5f
        "SHAKE_SOFT" -> sin(phase * 3f) * 2.8f
        "GLITCH_RGB", "GLITCH_SLICE", "PIXEL_SHATTER" -> if (sin(phase * 5f) > 0.6f) 4.5f else 0f
        else -> 0f
    }
    val shakeY = when (style) {
        "SHAKE_CAM" -> cos(phase * 8f) * 4.5f
        "BASS_PULSE", "SONIC_SHOCKWAVE" -> abs(sin(phase * 4f)) * 3.5f
        else -> 0f
    }
    val scale = when (style) {
        "ZOOM_PULSE_FX", "BASS_PULSE", "SONIC_SHOCKWAVE" -> 1.06f + abs(sin(phase * 3f)) * 0.16f
        "ORBIT_3D", "PARALLAX_3D", "HOLO_SPHERE", "HOLO_RING_3D" -> 1.14f
        "FISHEYE", "VORTEX_SPIRAL" -> 1.24f
        else -> 1.03f
    }
    val rotZ = when (style) {
        "SWING_PENDULUM" -> sin(phase * 2f) * 12f
        "PARALLAX_3D", "VORTEX_SPIRAL" -> sin(phase) * 7f
        "SHAKE_CAM" -> sin(phase * 5f) * 3.5f
        else -> 0f
    }
    val rotY = when (style) {
        "ORBIT_3D", "HOLO_SPHERE" -> sin(phase * 2f) * 30f
        "PARALLAX_3D", "HOLO_RING_3D" -> cos(phase) * 22f
        "TILT_3D" -> sin(phase) * 26f
        else -> 0f
    }
    val tintFilter = remember(style, preset.accentHex) {
        when (style) {
            "THERMAL" -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                1.7f, 0f, 0f, 0f, 22f,
                0f, 0.6f, 0.6f, 0f, 0f,
                0.5f, 0f, 1.6f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )))
            "COMIC_HALFTONE", "COMIC_INK", "COMIC_STAR", "COMIC_BOOM" ->
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.85f) })
            "VHS_RETRO", "SUPER8_FILM", "FILM_BURN_EDGE", "HALATION" -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                1.24f, 0f, 0f, 0f, 14f,
                0f, 1.04f, 0f, 0f, 4f,
                0f, 0f, 0.74f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )))
            "CCTV_HUD", "MATRIX_RAIN", "RADAR_SWEEP", "CYBER_CIRCUIT" -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                0.62f, 0f, 0f, 0f, 0f,
                0f, 1.38f, 0f, 0f, 12f,
                0f, 0f, 0.88f, 0f, 4f,
                0f, 0f, 0f, 1f, 0f
            )))
            "LIQUID_CHROME", "CHROME_RIPPLE", "GLASS_SHATTER", "FILM_GRAIN" -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                0.85f, 0.15f, 0.15f, 0f, 8f,
                0.15f, 0.90f, 0.15f, 0f, 8f,
                0.18f, 0.18f, 1.05f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f
            )))
            "GALAXY_SWIRL", "DNA_HELIX", "HOLO_SPHERE", "NEON_BUTTERFLY", "PLASMA_ORB" -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                1.10f, 0f, 0.25f, 0f, 6f,
                0f, 0.86f, 0.12f, 0f, 0f,
                0.22f, 0f, 1.32f, 0f, 16f,
                0f, 0f, 0f, 1f, 0f
            )))
            else -> null
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("effect_tile_${preset.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianVoid)
                .border(
                    width = if (selected) 2.dp else 0.8.dp,
                    color = if (selected) NeonCyan else ObsidianOutline.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            when (style) {
                "SPLIT_2" -> {
                    Row(Modifier.fillMaxSize()) {
                        Image(painterResource(imgRes), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                        Spacer(Modifier.size(1.5.dp).background(Color.White))
                        Image(painterResource(imgRes), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight().graphicsLayer(scaleX = -1f))
                    }
                }
                "SPLIT_2H" -> {
                    Column(Modifier.fillMaxSize()) {
                        Image(painterResource(imgRes), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxWidth())
                        Spacer(Modifier.height(1.5.dp).fillMaxWidth().background(Color.White))
                        Image(painterResource(imgRes), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxWidth().graphicsLayer(scaleY = -1f))
                    }
                }
                "SPLIT_3" -> {
                    Column(Modifier.fillMaxSize()) {
                        repeat(3) {
                            Image(painterResource(imgRes), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxWidth())
                            if (it < 2) Spacer(Modifier.height(1.dp).fillMaxWidth().background(Color.Black))
                        }
                    }
                }
                "SPLIT_4" -> {
                    Column(Modifier.fillMaxSize()) {
                        repeat(2) {
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                repeat(2) { c ->
                                    Image(painterResource(imgRes), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight().graphicsLayer(scaleX = if (c == 1) -1f else 1f))
                                }
                            }
                        }
                    }
                }
                "SPLIT_6" -> {
                    Column(Modifier.fillMaxSize()) {
                        repeat(2) {
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                repeat(3) {
                                    Image(painterResource(imgRes), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight().border(0.5.dp, Color.Black))
                                }
                            }
                        }
                    }
                }
                "SPLIT_9" -> {
                    Column(Modifier.fillMaxSize()) {
                        repeat(3) {
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                repeat(3) {
                                    Image(painterResource(imgRes), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight().border(0.5.dp, Color.Black))
                                }
                            }
                        }
                    }
                }
                else -> {
                    Image(
                        painter = painterResource(id = imgRes),
                        contentDescription = preset.name,
                        contentScale = ContentScale.Crop,
                        colorFilter = tintFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isBlur) Modifier.blur(3.dp) else Modifier)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = shakeX,
                                translationY = shakeY,
                                rotationZ = rotZ,
                                rotationY = rotY,
                                cameraDistance = 10f
                            )
                    )
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                drawEffectVisualStyle(
                    renderStyle = style,
                    accent = Color(preset.accentHex),
                    secondary = Color(preset.secondaryHex),
                    phase = phase,
                    isThumbnail = true,
                    seed = preset.patternSeed
                )
            }

            SaveStarCorner(
                isSaved = isSaved,
                onClick = onToggleSave,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = preset.name,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) NeonCyan else InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// =============================================================================
// 3. TRANSITION LIVE 2-IMAGE THUMBNAIL (Scene A -> Scene B Animated!)
// =============================================================================
@Composable
internal fun TransitionLiveThumbnail(
    preset: TransitionPreset,
    phase: Float,
    selected: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cycle = (phase / (2.0 * PI).toFloat()).coerceIn(0f, 1f)
    val t = when {
        cycle < 0.18f -> 0f
        cycle < 0.74f -> ((cycle - 0.18f) / 0.56f).coerceIn(0f, 1f)
        else -> 1f
    }
    val peak = sin(t * PI.toFloat()).coerceIn(0f, 1f)
    val signature = remember(preset.id) { SignatureTransition.forId(preset.id) }
    val signatureRenderer = remember { SignatureTransitionRenderer() }
    val demoCut = remember { listOf(TransitionCut(500L, 500L)) }
    val style = preset.transitionStyle
    val accent = Color(preset.accentHex)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("transition_tile_${preset.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianVoid)
                .border(
                    width = if (selected) 2.dp else 0.8.dp,
                    color = if (selected) NeonCyan else ObsidianOutline.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            val isMidSwap = signature != null || style in setOf(
                "WHITE_FLASH", "BLACK_FADE", "COLOR_FLASH", "LIGHT_LEAK", "FILM_BURN",
                "PRISM_SWEEP", "GLITCH_CUT", "STATIC_CUT", "TV_OFF", "SHUTTER", "SHAKE_CUT",
                "MOSAIC_CUT", "INK_BLEED"
            )
            val aAlpha = when {
                style == "MIX" || style == "BLUR_MIX" -> 1f - t
                isMidSwap -> if (t < 0.5f) 1f else 0f
                else -> 1f
            }
            val aScale = when (style) {
                "PULL_IN", "ZOOM_WARP" -> 1f + t * 0.85f
                "PULL_OUT" -> 1f - t * 0.38f
                "SPIN_CW", "SPIN_CCW" -> 1f + peak * 0.32f
                else -> 1f
            }

            Image(
                painter = painterResource(id = R.drawable.img_tpl_neon_reels_1797260553221),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (style == "BLUR_MIX" && peak > 0.1f) Modifier.blur((peak * 5f).dp) else Modifier)
                    .graphicsLayer(
                        alpha = aAlpha.coerceIn(0f, 1f),
                        scaleX = if (style == "STRETCH_CUT") 1f + peak * 0.8f else aScale,
                        scaleY = if (style == "STRETCH_CUT") 1f - peak * 0.4f else aScale,
                        rotationZ = when (style) {
                            "SPIN_CW" -> t * 110f
                            "SPIN_CCW" -> -t * 110f
                            else -> 0f
                        },
                        rotationY = if (style == "CUBE_3D" || style == "PAGE_3D") -t * 90f else 0f,
                        rotationX = if (style == "FLIP_3D_V") -t * 90f else 0f,
                        translationX = when (style) {
                            "SLIDE_LEFT", "WIPE_LEFT" -> -t * 145f
                            "SLIDE_RIGHT" -> t * 145f
                            "SHAKE_CUT" -> sin(peak * 24f) * 14f
                            else -> 0f
                        },
                        translationY = when (style) {
                            "SLIDE_UP", "FILM_ROLL" -> -t * 145f
                            "SLIDE_DOWN" -> t * 145f
                            else -> 0f
                        },
                        cameraDistance = 10f
                    )
            )

            val bAlpha = when {
                style == "MIX" || style == "BLUR_MIX" -> t
                isMidSwap -> if (t >= 0.5f) 1f else 0f
                else -> if (t > 0.02f) 1f else 0f
            }
            val bScale = when (style) {
                "PULL_IN", "ZOOM_WARP" -> 0.50f + t * 0.50f
                "PULL_OUT" -> 1.50f - t * 0.50f
                "CIRCLE_WIPE", "HEART_WIPE", "DIAMOND_WIPE", "STAR_WIPE", "BOX_ZOOM", "QUAD_SPLIT" -> t.coerceAtLeast(0.01f)
                else -> 1f
            }
            val bShape = when (style) {
                "CIRCLE_WIPE" -> CircleShape
                "DIAMOND_WIPE" -> RoundedCornerShape(4.dp)
                else -> RoundedCornerShape(0.dp)
            }

            Image(
                painter = painterResource(id = R.drawable.img_tpl_cinematic_travel_1797260555794),
                contentDescription = preset.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(bShape)
                    .then(if (style == "BLUR_MIX" && peak > 0.1f) Modifier.blur((peak * 5f).dp) else Modifier)
                    .graphicsLayer(
                        alpha = bAlpha.coerceIn(0f, 1f),
                        scaleX = when (style) {
                            "WIPE_RIGHT", "WIPE_LEFT", "SPLIT_V", "LASER_WIPE" -> t.coerceAtLeast(0.01f)
                            "STRETCH_CUT" -> 1f + (1f - t) * 0.6f
                            else -> bScale
                        },
                        scaleY = when (style) {
                            "SPLIT_H" -> t.coerceAtLeast(0.01f)
                            else -> bScale
                        },
                        rotationZ = when (style) {
                            "SPIN_CW" -> (1f - t) * -110f
                            "SPIN_CCW" -> (1f - t) * 110f
                            "DIAMOND_WIPE" -> (1f - t) * 45f
                            else -> 0f
                        },
                        rotationY = if (style == "CUBE_3D" || style == "PAGE_3D") (1f - t) * 90f else 0f,
                        rotationX = if (style == "FLIP_3D_V") (1f - t) * 90f else 0f,
                        translationX = when (style) {
                            "SLIDE_LEFT" -> (1f - t) * 145f
                            "SLIDE_RIGHT" -> -(1f - t) * 145f
                            "SHAKE_CUT" -> cos(peak * 24f) * 14f
                            else -> 0f
                        },
                        translationY = when (style) {
                            "SLIDE_UP", "FILM_ROLL" -> (1f - t) * 145f
                            "SLIDE_DOWN" -> -(1f - t) * 145f
                            else -> 0f
                        },
                        cameraDistance = 10f
                    )
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                if (signature != null) {
                    signatureRenderer.draw(drawContext.canvas.nativeCanvas, size.width, size.height,
                        signature, cutTransitionAmount((t * 1000f).toLong(), demoCut))
                } else drawTransitionPeakOverlay(style, accent, peak, t)
            }

            SaveStarCorner(
                isSaved = isSaved,
                onClick = onToggleSave,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = preset.name,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) NeonCyan else InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// =============================================================================
// 4. ANIMATION LIVE IMAGE THUMBNAIL (In / Out / Combo Animated Motion!)
// =============================================================================
@Composable
internal fun AnimationLiveThumbnail(
    preset: AnimationPreset,
    phase: Float,
    selected: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cycle = (phase / (2.0 * PI).toFloat()).coerceIn(0f, 1f)
    val t = (cycle * 1.35f).coerceIn(0f, 1f)
    val motion = computeAnimationMotion(preset.motionStyle, preset.group, t, phase)
    val accent = Color(preset.accentHex)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("anim_tile_${preset.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianVoid)
                .border(
                    width = if (selected) 2.dp else 0.8.dp,
                    color = if (selected) NeonCyan else ObsidianOutline.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_tpl_wedding_film_1797260552799),
                contentDescription = preset.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = motion.scaleX,
                        scaleY = motion.scaleY,
                        alpha = motion.alpha,
                        translationX = motion.offsetX * 120f,
                        translationY = motion.offsetY * 120f,
                        rotationZ = motion.rotationZ,
                        rotationX = motion.rotationX,
                        rotationY = motion.rotationY,
                        cameraDistance = 10f
                    )
            )

            if (motion.flashAlpha > 0.02f || motion.glitchIntensity > 0.02f || motion.maskAmount > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (motion.flashAlpha > 0.02f) {
                        drawRect(color = accent.copy(alpha = motion.flashAlpha.coerceIn(0f, 0.78f)))
                    }
                    if (motion.glitchIntensity > 0.02f) {
                        val band = size.height * ((phase * 0.23f) % 0.8f)
                        drawRect(Color(0xFF00E5FF).copy(alpha = 0.4f * motion.glitchIntensity), Offset(0f, band), Size(size.width, 6f))
                        drawRect(Color(0xFFFF2D78).copy(alpha = 0.4f * motion.glitchIntensity), Offset(0f, (band + 12f) % size.height), Size(size.width, 5f))
                    }
                    drawAnimationMaskOverlay(motion.maskStyle, motion.maskAmount, accent)
                }
            }

            SaveStarCorner(
                isSaved = isSaved,
                onClick = onToggleSave,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = preset.name,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) NeonCyan else InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SaveStarCorner(
    isSaved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(3.dp)
            .size(20.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isSaved) Icons.Rounded.Star else Icons.Rounded.StarOutline,
            contentDescription = if (isSaved) "Remove from saved" else "Save",
            tint = if (isSaved) StudioAmber else InkPrimary.copy(alpha = 0.78f),
            modifier = Modifier.size(12.dp)
        )
    }
}
