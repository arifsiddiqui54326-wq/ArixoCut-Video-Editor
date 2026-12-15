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
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.engine.ChromaBackdropPreset
import com.example.engine.ChromaKeyEngine
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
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
 * Cinema-grade AI Green Screen (Chroma Key) Background Removal & Replacement Studio:
 * - AI Auto-Key Calibration (Gemini Vision auto-detects screen hex, spill & edge parameters)
 * - AI Neural Cutout & Relight + AI Virtual Studio Backdrop Generator (gemini-nano-banana-2.1)
 * - Interactive Tap-on-Preview Color Eyedropper + Green/Blue/Cyan/Magenta Presets
 * - Real-time YCbCr Keyer Sliders: Similarity, Smoothness, Spill Suppression, Edge Choke, Edge Feather
 * - Pure B&W Alpha Matte diagnostic toggle + Replacement Backdrops (Alpha Grid, 5 Studio Plates, Photo Picker)
 */
@Composable
internal fun ChromaKeySheet(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel,
    onPickCustomBackdrop: () -> Unit
) {
    val context = LocalContext.current
    val clip = selectedClip ?: project.clips.firstOrNull { it.trackLayer == "MAIN" }
    val isEnabled = clip?.chromaKeyEnabled == true
    val keyHex = clip?.chromaKeyColorHex ?: 0xFF00D856L
    val activeBgMode = clip?.chromaKeyBgMode ?: "STUDIO_CYBER"

    var backdropPrompt by remember(clip?.clipId) {
        mutableStateOf(
            state.chromaKeySuggestedBgPrompt.ifBlank {
                "Neon Tokyo cyberpunk rooftop studio with soft cinema bokeh"
            }
        )
    }

    LaunchedEffect(state.chromaKeySuggestedBgPrompt) {
        if (state.chromaKeySuggestedBgPrompt.isNotBlank()) {
            backdropPrompt = state.chromaKeySuggestedBgPrompt
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 332.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 1. Top Control Bar: Active Key Swatch + Eyedropper + Alpha Matte View + Toggle + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Active Key Color Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianVoid)
                        .border(0.9.dp, Color(keyHex).copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(Color(keyHex))
                            .border(0.8.dp, Color.White, CircleShape)
                    )
                    Text(
                        text = ChromaKeyEngine.formatHex(keyHex),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary
                    )
                }

                // Interactive Canvas Eyedropper Toggle
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (state.chromaKeyEyedropperActive) NeonCyan.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                        .border(0.8.dp, if (state.chromaKeyEyedropperActive) NeonCyan else ObsidianOutlineSubtle, RoundedCornerShape(8.dp))
                        .clickable { viewModel.toggleChromaKeyEyedropper() }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                        .testTag("chroma_eyedropper_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Colorize,
                        contentDescription = "Sample screen color",
                        tint = if (state.chromaKeyEyedropperActive) NeonCyan else InkSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (state.chromaKeyEyedropperActive) "Tap Frame" else "Pick",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.chromaKeyEyedropperActive) NeonCyan else InkPrimary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // B&W Alpha Matte Diagnostic Toggle
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (state.chromaKeyMatteView) StudioAmber.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                        .border(0.8.dp, if (state.chromaKeyMatteView) StudioAmber else ObsidianOutlineSubtle, RoundedCornerShape(8.dp))
                        .clickable { viewModel.toggleChromaKeyMatteView() }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                        .testTag("chroma_matte_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Contrast,
                        contentDescription = "Alpha matte view",
                        tint = if (state.chromaKeyMatteView) StudioAmber else InkSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Matte",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.chromaKeyMatteView) StudioAmber else InkPrimary
                    )
                }

                // Enable / Bypass Toggle
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isEnabled) StudioEmerald.copy(alpha = 0.20f) else ObsidianSurfaceVariant)
                        .border(0.8.dp, if (isEnabled) StudioEmerald else ObsidianOutlineSubtle, RoundedCornerShape(8.dp))
                        .clickable { viewModel.toggleChromaKey() }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                        .testTag("chroma_enable_toggle")
                ) {
                    Icon(
                        imageVector = if (isEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (isEnabled) "Bypass chroma key" else "Enable chroma key",
                        tint = if (isEnabled) StudioEmerald else InkMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Reset
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianSurfaceVariant)
                        .clickable { viewModel.resetChromaKey() }
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                        .testTag("chroma_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset chroma key", tint = InkSecondary, modifier = Modifier.size(14.dp))
                }
            }
        }

        // 2. Dual AI Chroma Action Strip (AI Auto-Key Calibrate + AI Neural BG Replace) OR Progress Card
        if (state.chromaKeyProcessing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF072115), Color(0xFF0B192B))))
                    .border(1.dp, StudioEmerald.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("chroma_progress_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(color = StudioEmerald, strokeWidth = 2.2.dp, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI VFX Chroma Keyer Working", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkPrimary)
                    Text(
                        text = state.chromaKeyStage.ifBlank { "Analyzing screen & spill..." },
                        fontSize = 9.5.sp,
                        color = StudioEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // AI Auto-Key & Spill Calibration (Gemini Vision)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFF00D856), NeonCyan))
                        )
                        .clickable { viewModel.runAiAutoChromaKey(context) }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                        .testTag("chroma_ai_autokey_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ObsidianVoid, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "AI Auto-Key & Despill",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ObsidianVoid,
                        maxLines = 1
                    )
                }

                // AI Neural Hair-Edge Cutout & Relight
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.horizontalGradient(listOf(NeonViolet, NeonMagenta))
                        )
                        .clickable { viewModel.runAiNeuralRemoveAndReplaceBg(context, backdropPrompt) }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                        .testTag("chroma_ai_neural_replace_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "AI Neural Swap BG",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        // Transparent AI Error Banner
        AnimatedVisibility(visible = state.chromaKeyError != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioError.copy(alpha = 0.14f))
                    .border(0.8.dp, StudioError.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("chroma_error_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StudioError, modifier = Modifier.size(16.dp))
                Text(
                    text = state.chromaKeyError.orEmpty(),
                    fontSize = 10.sp,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Dismiss",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    modifier = Modifier
                        .clickable { viewModel.clearChromaKeyError() }
                        .padding(4.dp)
                )
            }
        }

        // Gemini Vision VFX Diagnosis Card
        val diagnosis = clip?.chromaKeyDiagnosis.orEmpty()
        if (diagnosis.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(ObsidianVoid)
                    .border(0.7.dp, ObsidianOutlineSubtle, RoundedCornerShape(9.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(13.dp).padding(top = 1.dp))
                Text(diagnosis, fontSize = 9.8.sp, color = InkSecondary, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }

        // 3. Key Screen Color Presets (Green, Studio Green, Blue, Cyan, Magenta)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(ChromaKeyEngine.keyColorPresets) { preset ->
                val sel = keyHex == preset.colorHex
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) Color(preset.colorHex).copy(alpha = 0.22f) else ObsidianVoid)
                        .border(if (sel) 1.2.dp else 0.7.dp, if (sel) Color(preset.colorHex) else ObsidianOutlineSubtle, RoundedCornerShape(8.dp))
                        .clickable { viewModel.setChromaKeyColor(preset.colorHex) }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                        .testTag("chroma_color_${preset.id.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(preset.colorHex)))
                    Text(preset.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
            }
        }

        // 4. Precision Keying, Spill Suppression & Edge Correction Sliders
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianVoid)
                .border(0.7.dp, ObsidianOutlineSubtle, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(13.dp))
                Text("Keyer, Spill Suppression & Edge Correction", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChromaSlider(
                    label = "Similarity",
                    value = (clip?.chromaKeySimilarity ?: 0.42).toFloat(),
                    range = 0.03f..0.95f,
                    display = "${((clip?.chromaKeySimilarity ?: 0.42) * 100).roundToInt()}%",
                    accent = StudioEmerald,
                    tag = "chroma_slider_similarity",
                    onChange = { viewModel.updateChromaKeyParams(similarity = it.toDouble()) },
                    modifier = Modifier.weight(1f)
                )
                ChromaSlider(
                    label = "Smoothness",
                    value = (clip?.chromaKeySmoothness ?: 0.20).toFloat(),
                    range = 0.01f..0.65f,
                    display = "${((clip?.chromaKeySmoothness ?: 0.20) * 100).roundToInt()}%",
                    accent = NeonCyan,
                    tag = "chroma_slider_smoothness",
                    onChange = { viewModel.updateChromaKeyParams(smoothness = it.toDouble()) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Highlighted Spill Suppression Slider
            ChromaSlider(
                label = "Spill Suppression (Green/Blue Despill)",
                value = (clip?.chromaKeySpillSuppression ?: 0.72).toFloat(),
                range = 0f..1f,
                display = "${((clip?.chromaKeySpillSuppression ?: 0.72) * 100).roundToInt()}%",
                accent = StudioAmber,
                tag = "chroma_slider_spill",
                onChange = { viewModel.updateChromaKeyParams(spillSuppression = it.toDouble()) },
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val choke = (clip?.chromaKeyEdgeChoke ?: 0.14).toFloat()
                ChromaSlider(
                    label = "Edge Choke",
                    value = choke,
                    range = -0.5f..0.5f,
                    display = "${(choke * 100).roundToInt()}",
                    accent = NeonViolet,
                    tag = "chroma_slider_choke",
                    onChange = { viewModel.updateChromaKeyParams(edgeChoke = it.toDouble()) },
                    modifier = Modifier.weight(1f)
                )
                ChromaSlider(
                    label = "Edge Feather",
                    value = (clip?.chromaKeyEdgeFeather ?: 0.24).toFloat(),
                    range = 0f..1f,
                    display = "${((clip?.chromaKeyEdgeFeather ?: 0.24) * 100).roundToInt()}%",
                    accent = NeonMagenta,
                    tag = "chroma_slider_feather",
                    onChange = { viewModel.updateChromaKeyParams(edgeFeather = it.toDouble()) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Replacement Virtual Studio Backdrops + Device Photo Picker + AI Backdrop Generator
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Replacement Background", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(ObsidianSurfaceVariant)
                        .border(0.7.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                        .clickable(onClick = onPickCustomBackdrop)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("chroma_pick_photo_bg"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(12.dp))
                    Text("My Photo BG", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                contentPadding = PaddingValues(end = 6.dp)
            ) {
                items(ChromaKeyEngine.backdropPresets, key = { it.id }) { preset ->
                    BackdropPresetCard(
                        preset = preset,
                        selected = activeBgMode == preset.id,
                        onClick = { viewModel.setChromaKeyBackdrop(preset.id) }
                    )
                }
            }

            // Inline AI Virtual Backdrop Prompt Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = backdropPrompt,
                    onValueChange = { backdropPrompt = it },
                    placeholder = { Text("Describe AI virtual backdrop...", fontSize = 11.sp, color = InkMuted) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = InkPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedContainerColor = ObsidianVoid,
                        unfocusedContainerColor = ObsidianVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("chroma_ai_bg_prompt")
                )
                Box(
                    modifier = Modifier
                        .height(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NeonCyan)
                        .clickable(enabled = backdropPrompt.isNotBlank() && !state.chromaKeyProcessing) {
                            viewModel.runAiGenerateChromaBackdrop(context, backdropPrompt)
                        }
                        .padding(horizontal = 10.dp)
                        .testTag("chroma_generate_ai_bg_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = ObsidianVoid, modifier = Modifier.size(14.dp))
                        Text("AI BG", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = ObsidianVoid)
                    }
                }
            }
        }
    }
}

@Composable
private fun BackdropPresetCard(
    preset: ChromaBackdropPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(ObsidianVoid)
            .border(
                width = if (selected) 1.4.dp else 0.7.dp,
                color = if (selected) NeonCyan else ObsidianOutlineSubtle,
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(5.dp)
            .testTag("chroma_bg_${preset.id.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(preset.startHex), Color(preset.midHex), Color(preset.endHex))
                    )
                ),
            contentAlignment = Alignment.TopEnd
        ) {
            Box(
                modifier = Modifier
                    .padding(3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(ObsidianVoid.copy(alpha = 0.72f))
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            ) {
                Text(preset.badge, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, color = NeonCyan)
            }
        }
        Text(
            text = preset.label,
            fontSize = 9.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) NeonCyan else InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChromaSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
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
            Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(display, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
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
