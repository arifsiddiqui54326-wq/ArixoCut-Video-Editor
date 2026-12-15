package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.NeuralUpscaleModel
import com.example.engine.SuperResolutionEngine
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioError
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel
import kotlin.math.roundToInt

/**
 * Cinema-grade AI Super-Resolution 4K Video Upscaler Sheet:
 * - Native resolution probe & target resolution tier selector (1080p -> 4K UHD -> 8K Master)
 * - Dual-stage Firebase AI Logic neural analysis + 4K super-resolution frame reconstruction
 * - Live interactive Before/After split-screen curtain toggle
 * - 5 Neural enhancement models + 4 fine-tune optical clarity sliders
 */
@Composable
internal fun SuperResolutionSheet(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    val context = LocalContext.current
    val clip = selectedClip ?: project.clips.firstOrNull { it.trackLayer == "MAIN" }
    val activeTier = remember(clip?.aiUpscaleTargetRes) {
        SuperResolutionEngine.findTier(clip?.aiUpscaleTargetRes ?: "4K")
    }
    val activeModel = remember(clip?.aiUpscaleModel) {
        SuperResolutionEngine.findModel(clip?.aiUpscaleModel ?: "CINEMA_4K")
    }
    val sourceResLabel = clip?.aiUpscaleSourceRes?.ifBlank { "720p" } ?: "720p"
    val isEnabled = clip?.aiUpscaleEnabled == true
    val hasScores = (clip?.aiUpscaleScoreBefore ?: 0L) > 0L && (clip?.aiUpscaleScoreAfter ?: 0L) > 0L
    val hasReconstructedPreview = !clip?.aiUpscalePreviewUri.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 326.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 1. Top Telemetry & Quick Controls Strip (Source -> Target, Score Delta, Split Compare, Toggle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Resolution pipeline pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianVoid)
                        .border(0.8.dp, if (isEnabled) NeonCyan.copy(alpha = 0.65f) else ObsidianOutlineSubtle, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hd,
                        contentDescription = null,
                        tint = if (isEnabled) NeonCyan else InkSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "$sourceResLabel → ${activeTier.id}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isEnabled) NeonCyan else InkPrimary
                    )
                }

                // Clarity score uplift badge
                if (hasScores && clip != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioEmerald.copy(alpha = 0.14f))
                            .border(0.8.dp, StudioEmerald.copy(alpha = 0.50f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Clarity ${clip.aiUpscaleScoreBefore}→${clip.aiUpscaleScoreAfter}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = StudioEmerald
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Interactive Before / After Split Compare Toggle
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (state.upscaleCompareActive) NeonCyan.copy(alpha = 0.20f)
                            else ObsidianSurfaceVariant
                        )
                        .border(
                            0.8.dp,
                            if (state.upscaleCompareActive) NeonCyan else ObsidianOutlineSubtle,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.toggleUpscaleCompare() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("upscale_compare_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = "Toggle split comparison",
                        tint = if (state.upscaleCompareActive) NeonCyan else InkSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (state.upscaleCompareActive) "Split ON" else "Compare",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.upscaleCompareActive) NeonCyan else InkPrimary
                    )
                }

                // Enable / Bypass Upscale Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isEnabled) StudioEmerald.copy(alpha = 0.18f) else ObsidianSurfaceVariant)
                        .border(0.8.dp, if (isEnabled) StudioEmerald else ObsidianOutlineSubtle, RoundedCornerShape(8.dp))
                        .clickable { viewModel.toggleUpscaleEnabled() }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                        .testTag("upscale_bypass_toggle")
                ) {
                    Icon(
                        imageVector = if (isEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (isEnabled) "Bypass upscaler" else "Enable upscaler",
                        tint = if (isEnabled) StudioEmerald else InkMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // 2. Primary Neural Super-Resolution CTA OR Active Neural Pipeline Progress Card
        if (state.upscaleProcessing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0A1D29), Color(0xFF1A112C))
                        )
                    )
                    .border(1.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("upscale_progress_card"),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    CircularProgressIndicator(
                        color = NeonCyan,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Neural ${activeTier.label} Upscaling Active",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkPrimary
                        )
                        Text(
                            text = state.upscaleStage.ifBlank { "Enhancing frame via neural network..." },
                            fontSize = 10.sp,
                            color = NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${(state.upscaleProgress * 100).roundToInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StudioAmber
                    )
                }
                LinearProgressIndicator(
                    progress = { state.upscaleProgress.coerceIn(0.05f, 1f) },
                    color = NeonCyan,
                    trackColor = ObsidianVoid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Main Neural 4K Upscale CTA
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(NeonCyan, Color(0xFF3E8BFF), NeonViolet)
                            )
                        )
                        .clickable {
                            viewModel.runAiSuperResolutionUpscale(
                                context = context,
                                targetResId = activeTier.id,
                                modelId = activeModel.id
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("upscale_run_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = ObsidianVoid,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text(
                            text = if (hasReconstructedPreview) "Re-Enhance to ${activeTier.label} (${activeModel.name})"
                            else "AI Neural Upscale to ${activeTier.label}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ObsidianVoid,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeTier.dimensions} · Gemini Vision + Neural Super-Res",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ObsidianVoid.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                }

                // Lock / Apply Master Button (visible once enhanced)
                if (isEnabled) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioEmerald.copy(alpha = 0.16f))
                            .border(1.dp, StudioEmerald.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .clickable { viewModel.applyUpscaledMasterToClip() }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("upscale_apply_master_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Apply 4K master",
                                tint = StudioEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Apply 4K",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = StudioEmerald
                            )
                        }
                    }
                }
            }
        }

        // 3. Real Error Banner (transparent error propagation, zero mock fallbacks)
        AnimatedVisibility(visible = state.upscaleError != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioError.copy(alpha = 0.14f))
                    .border(0.8.dp, StudioError.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("upscale_error_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = StudioError,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = state.upscaleError.orEmpty(),
                    fontSize = 10.sp,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Retry",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeonCyan,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid)
                        .clickable {
                            viewModel.clearUpscaleError()
                            viewModel.runAiSuperResolutionUpscale(context, activeTier.id, activeModel.id)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // 4. Gemini Vision Neural Diagnosis & Artifact Detection Card
        val diagnosisText = clip?.aiUpscaleDiagnosis.orEmpty()
        if (diagnosisText.isNotBlank() || state.upscaleArtifacts.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianVoid)
                    .border(0.7.dp, ObsidianOutlineSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (diagnosisText.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(13.dp).padding(top = 1.dp)
                        )
                        Text(
                            text = diagnosisText,
                            fontSize = 10.sp,
                            color = InkSecondary,
                            lineHeight = 13.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (state.upscaleArtifacts.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(state.upscaleArtifacts) { artifact ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(NeonViolet.copy(alpha = 0.16f))
                                    .border(0.6.dp, NeonViolet.copy(alpha = 0.50f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "✓ Fixed: $artifact",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Target Output Resolution Tier Picker (1080p -> 2K -> 4K UHD -> 8K Master)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SuperResolutionEngine.resolutionTiers.forEach { tier ->
                val sel = activeTier.id.equals(tier.id, ignoreCase = true)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (sel) NeonCyan.copy(alpha = 0.16f) else ObsidianVoid)
                        .border(
                            width = if (sel) 1.2.dp else 0.7.dp,
                            color = if (sel) NeonCyan else ObsidianOutlineSubtle,
                            shape = RoundedCornerShape(9.dp)
                        )
                        .clickable { viewModel.selectUpscaleTargetRes(tier.id) }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .testTag("upscale_res_${tier.id.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tier.id,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (sel) NeonCyan else InkPrimary
                    )
                    Text(
                        text = tier.multiplierHint,
                        fontSize = 8.5.sp,
                        color = if (sel) InkPrimary else InkMuted,
                        maxLines = 1
                    )
                }
            }
        }

        // 6. Neural Enhancement Models Deck (5 Cinema Models)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(end = 6.dp)
        ) {
            items(SuperResolutionEngine.neuralModels, key = { it.id }) { model ->
                NeuralModelCard(
                    model = model,
                    selected = activeModel.id == model.id,
                    onClick = { viewModel.selectUpscaleModel(model.id) }
                )
            }
        }

        // 7. Precision Neural Fine-Tuning Sliders (Sharpness, Detail, De-Noise, HDR Clarity) + Reset
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianVoid)
                .border(0.7.dp, ObsidianOutlineSubtle, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(13.dp))
                    Text("Neural Restoration Weights", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianSurfaceVariant)
                        .clickable { viewModel.resetClipUpscale() }
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("upscale_reset_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset upscaler", tint = InkSecondary, modifier = Modifier.size(11.dp))
                    Text("Reset", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeuralParamSlider(
                    label = "Edge Sharp",
                    value = (clip?.aiUpscaleSharpness ?: 0.72).toFloat(),
                    accent = NeonCyan,
                    tag = "upscale_slider_sharpness",
                    onChange = { viewModel.updateUpscaleParams(sharpness = it.toDouble()) },
                    modifier = Modifier.weight(1f)
                )
                NeuralParamSlider(
                    label = "Detail Gen",
                    value = (clip?.aiUpscaleDetail ?: 0.78).toFloat(),
                    accent = StudioAmber,
                    tag = "upscale_slider_detail",
                    onChange = { viewModel.updateUpscaleParams(detail = it.toDouble()) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeuralParamSlider(
                    label = "De-Noise",
                    value = (clip?.aiUpscaleDenoise ?: 0.44).toFloat(),
                    accent = NeonViolet,
                    tag = "upscale_slider_denoise",
                    onChange = { viewModel.updateUpscaleParams(denoise = it.toDouble()) },
                    modifier = Modifier.weight(1f)
                )
                NeuralParamSlider(
                    label = "HDR Clarity",
                    value = (clip?.aiUpscaleHdrBoost ?: 0.48).toFloat(),
                    accent = NeonMagenta,
                    tag = "upscale_slider_hdr",
                    onChange = { viewModel.updateUpscaleParams(hdrBoost = it.toDouble()) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NeuralModelCard(
    model: NeuralUpscaleModel,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(model.accentHex)
    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.14f) else ObsidianVoid)
            .border(
                width = if (selected) 1.3.dp else 0.7.dp,
                color = if (selected) accent else ObsidianOutlineSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .testTag("upscale_model_${model.id.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent.copy(alpha = 0.22f))
                    .padding(horizontal = 5.dp, vertical = 1.5.dp)
            ) {
                Text(
                    text = model.badge,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }
            if (selected) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
            }
        }
        Text(
            text = model.name,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = model.subtitle,
            fontSize = 8.5.sp,
            color = InkMuted,
            lineHeight = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NeuralParamSlider(
    label: String,
    value: Float,
    accent: Color,
    tag: String,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
            Text("${(value * 100).roundToInt()}%", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = accent)
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ObsidianOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .testTag(tag)
        )
    }
}
