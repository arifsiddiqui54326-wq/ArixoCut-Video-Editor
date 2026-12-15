package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StudioCatalog
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.BgIsolationPreset
import com.example.engine.SubjectMaskEngine
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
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

private val targetHintOptions = listOf(
    "" to "Auto Subject",
    "person" to "Person",
    "face" to "Face",
    "foreground object" to "Object",
    "mountain peak or skyline" to "Peak/Landmark"
)

@Composable
internal fun SubjectMaskSheetContent(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var selectedTargetHint by remember { mutableStateOf("") }

    val clip = selectedClip ?: project.clips.firstOrNull { it.trackLayer == "MAIN" }
    val maskEnabled = clip?.aiMaskEnabled == true
    val evaluatedMask = remember(clip, state.playheadMs) {
        clip?.let { SubjectMaskEngine.evaluateMaskAt(it, state.playheadMs) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 285.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Hero Action Row: AI Detect & Track + Quick Status Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(NeonCyan, NeonMagenta)
                        )
                    )
                    .clickable(enabled = state.aiBusyMessage == null) {
                        viewModel.runAiDetectAndTrackSubject(context, selectedTargetHint)
                    }
                    .testTag("ai_detect_subject_mask_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "AI Detect and Track Subject",
                        tint = ObsidianVoid,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (maskEnabled) "AI Re-Detect & Track" else "AI Detect & Track Subject",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ObsidianVoid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Matte HUD Toggle
            CompactMaskActionChip(
                icon = if (state.showSubjectMaskMatte) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                label = "Matte",
                active = state.showSubjectMaskMatte,
                accent = StudioAmber,
                tag = "subject_mask_matte_toggle"
            ) { viewModel.toggleSubjectMaskMatte() }

            // Invert BG <-> Subject
            CompactMaskActionChip(
                icon = Icons.Rounded.FlipToBack,
                label = if (clip?.aiMaskInvert == true) "Subj" else "BG",
                active = clip?.aiMaskInvert == true,
                accent = NeonMagenta,
                tag = "subject_mask_invert_toggle"
            ) { viewModel.toggleAiSubjectMaskInvert() }

            // Enable/Pause Toggle
            CompactMaskActionChip(
                icon = Icons.Rounded.CenterFocusStrong,
                label = if (maskEnabled) "ON" else "OFF",
                active = maskEnabled,
                accent = StudioEmerald,
                tag = "subject_mask_enable_toggle"
            ) { viewModel.toggleAiSubjectMask() }
        }

        // Target hint selector strip + detected badge
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(targetHintOptions) { (hintKey, hintLabel) ->
                val isSelected = selectedTargetHint == hintKey
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (isSelected) NeonCyan.copy(alpha = 0.18f) else ObsidianSurfaceVariant)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) NeonCyan.copy(alpha = 0.7f) else ObsidianOutlineSubtle,
                            shape = RoundedCornerShape(7.dp)
                        )
                        .clickable { selectedTargetHint = hintKey }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                        .testTag("mask_hint_${hintLabel.lowercase().replace("/", "_").replace(" ", "_")}")
                ) {
                    Text(
                        text = hintLabel,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) NeonCyan else InkSecondary
                    )
                }
            }
            if (maskEnabled) {
                item {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(StudioError.copy(alpha = 0.14f))
                            .clickable { viewModel.clearAiSubjectMask() }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("subject_mask_clear_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear AI mask", tint = StudioError, modifier = Modifier.size(13.dp))
                            Text("Clear", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = StudioError)
                        }
                    }
                }
            }
        }

        // 2. Section Tabs: Mask & Feather | BG Grade & FX | Motion Track
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(ObsidianVoid)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Mask & Feather", "BG Grade & FX", "Motion Track").forEachIndexed { idx, label ->
                val selected = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (selected) ObsidianElevated else Color.Transparent)
                        .clickable { activeTab = idx }
                        .padding(vertical = 6.dp)
                        .testTag("subject_mask_tab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) NeonCyan else InkSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // 3. Active Tab Content
        when (activeTab) {
            0 -> {
                // Smooth Edge Feathering, Contour Expansion, Subject Scale + Classic Shapes
                val feather = (clip?.aiMaskFeather ?: 0.28).toFloat()
                val expansion = (clip?.aiMaskExpansion ?: 0.0).toFloat()
                val scale = evaluatedMask?.scale ?: 1.0f

                MaskParamSlider(
                    label = "Edge Feather",
                    valueText = "${(feather * 100f).roundToInt()}%",
                    value = feather,
                    valueRange = 0f..1f,
                    accent = NeonCyan,
                    tag = "subject_mask_feather_slider",
                    onValueChange = { viewModel.updateSubjectMaskParams(feather = it.toDouble()) }
                )

                MaskParamSlider(
                    label = "Expand / Shrink",
                    valueText = "${if (expansion >= 0f) "+" else ""}${(expansion * 100f).roundToInt()}%",
                    value = expansion,
                    valueRange = -0.25f..0.25f,
                    accent = NeonCyan,
                    tag = "subject_mask_expansion_slider",
                    onValueChange = { viewModel.updateSubjectMaskParams(expansion = it.toDouble()) }
                )

                MaskParamSlider(
                    label = "Subject Scale",
                    valueText = "${(scale * 100f).roundToInt()}%",
                    value = scale,
                    valueRange = 0.45f..2.0f,
                    accent = StudioAmber,
                    tag = "subject_mask_scale_slider",
                    onValueChange = { viewModel.updateSubjectMaskPositionAtPlayhead(newScale = it.toDouble()) }
                )

                // Classic Geometric Shapes & Auto-Frame preserved neatly
                Text(
                    text = "Classic Shapes & Framing",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkMuted
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { CapCutPill("Auto-Frame", state.autoFrameEnabled) { viewModel.toggleAutoFrame() } }
                    item { CapCutPill("Reset Transform", false) { viewModel.resetSelectedClipTransform() } }
                    items(StudioCatalog.maskShapes) { mask ->
                        CapCutPill(
                            text = mask.lowercase().replaceFirstChar { it.uppercase() },
                            selected = (clip?.maskShape ?: "NONE") == mask
                        ) { viewModel.updateSelectedClip { it.copy(maskShape = mask) } }
                    }
                }
            }

            1 -> {
                // Isolated Background Presets + Independent Background Color Grading Sliders
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(SubjectMaskEngine.bgIsolationPresets) { preset ->
                        BgPresetCard(
                            preset = preset,
                            selected = maskEnabled && (clip?.aiMaskBgEffect == preset.id),
                            onClick = { viewModel.applySubjectBgPreset(preset) }
                        )
                    }
                }

                val bgBlur = (clip?.aiMaskBgBlur ?: 0.55).toFloat()
                val bgSat = (clip?.aiMaskBgSaturation ?: 0.0).toFloat()
                val bgExp = (clip?.aiMaskBgExposure ?: 0.0).toFloat()
                val bgTemp = (clip?.aiMaskBgTemp ?: 0.0).toFloat()
                val bgInt = (clip?.aiMaskBgIntensity ?: 0.78).toFloat()

                MaskParamSlider(
                    label = "BG Blur (Bokeh)",
                    valueText = "${(bgBlur * 100f).roundToInt()}%",
                    value = bgBlur,
                    valueRange = 0f..1f,
                    accent = NeonCyan,
                    tag = "subject_mask_bg_blur_slider",
                    onValueChange = { viewModel.updateSubjectMaskParams(bgBlur = it.toDouble()) }
                )

                MaskParamSlider(
                    label = "BG Saturation",
                    valueText = "${if (bgSat >= 0f) "+" else ""}${(bgSat * 100f).roundToInt()}%",
                    value = bgSat,
                    valueRange = -1f..1f,
                    accent = NeonMagenta,
                    tag = "subject_mask_bg_sat_slider",
                    onValueChange = { viewModel.updateSubjectMaskParams(bgSaturation = it.toDouble()) }
                )

                MaskParamSlider(
                    label = "BG Exposure",
                    valueText = "${if (bgExp >= 0f) "+" else ""}${(bgExp * 100f).roundToInt()}%",
                    value = bgExp,
                    valueRange = -0.5f..0.5f,
                    accent = StudioAmber,
                    tag = "subject_mask_bg_exp_slider",
                    onValueChange = { viewModel.updateSubjectMaskParams(bgExposure = it.toDouble()) }
                )

                MaskParamSlider(
                    label = "BG Temp",
                    valueText = "${if (bgTemp >= 0f) "+" else ""}${(bgTemp * 100f).roundToInt()}%",
                    value = bgTemp,
                    valueRange = -0.5f..0.5f,
                    accent = StudioEmerald,
                    tag = "subject_mask_bg_temp_slider",
                    onValueChange = { viewModel.updateSubjectMaskParams(bgTemp = it.toDouble()) }
                )

                MaskParamSlider(
                    label = "BG FX Mix",
                    valueText = "${(bgInt * 100f).roundToInt()}%",
                    value = bgInt,
                    valueRange = 0f..1f,
                    accent = NeonCyan,
                    tag = "subject_mask_bg_intensity_slider",
                    onValueChange = { viewModel.updateSubjectMaskParams(bgIntensity = it.toDouble()) }
                )
            }

            else -> {
                // Motion Tracking Keyframe Strip + Controls + Stabilize/Motion Blur
                val trackPoints = clip?.aiMaskTrackPoints?.sortedBy { it.timeMs }.orEmpty()
                val clipDur = (clip?.durationMs ?: 1000L).coerceAtLeast(1L)
                val localPlayhead = ((state.playheadMs - (clip?.startMs ?: 0L)).coerceIn(0L, clipDur))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CapCutPill(
                        text = if (clip?.aiMaskTrackingEnabled != false) "Auto-Track ON" else "Track Static",
                        selected = clip?.aiMaskTrackingEnabled != false,
                        accent = StudioEmerald,
                        tag = "subject_mask_track_toggle"
                    ) { viewModel.toggleAiSubjectMaskTracking() }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioAmber.copy(alpha = 0.18f))
                            .border(1.dp, StudioAmber.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .clickable { viewModel.addSubjectTrackKeyframeAtPlayhead() }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("subject_mask_add_kf_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AddLocationAlt, contentDescription = "Lock track keyframe", tint = StudioAmber, modifier = Modifier.size(14.dp))
                            Text("+ Lock KF", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StudioAmber)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianSurfaceVariant)
                            .clickable(enabled = state.aiBusyMessage == null) {
                                viewModel.runAiDetectAndTrackSubject(context, selectedTargetHint)
                            }
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                            .testTag("subject_mask_retrack_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = "Re-track subject with AI", tint = NeonCyan, modifier = Modifier.size(13.dp))
                            Text("Re-Track", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = NeonCyan)
                        }
                    }
                }

                // Live Motion Track Trajectory Strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(ObsidianVoid)
                        .border(1.dp, ObsidianOutlineSubtle, RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val midY = h * 0.5f

                        // Base rail
                        drawLine(
                            color = ObsidianOutline,
                            start = Offset(0f, midY),
                            end = Offset(w, midY),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )

                        // Motion curve across tracked keyframes
                        if (trackPoints.size >= 2) {
                            val curve = Path()
                            trackPoints.forEachIndexed { idx, kf ->
                                val x = (kf.timeMs.toFloat() / clipDur.toFloat()).coerceIn(0f, 1f) * w
                                val y = (kf.centerY.toFloat().coerceIn(0.15f, 0.85f)) * h
                                if (idx == 0) curve.moveTo(x, y) else curve.lineTo(x, y)
                            }
                            drawPath(
                                path = curve,
                                color = StudioAmber.copy(alpha = 0.85f),
                                style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                            )
                        }

                        // Keyframe nodes
                        trackPoints.forEach { kf ->
                            val x = (kf.timeMs.toFloat() / clipDur.toFloat()).coerceIn(0f, 1f) * w
                            val y = (kf.centerY.toFloat().coerceIn(0.15f, 0.85f)) * h
                            drawCircle(color = ObsidianVoid, radius = 5.5f, center = Offset(x, y))
                            drawCircle(color = StudioAmber, radius = 4f, center = Offset(x, y))
                        }

                        // Current Playhead line
                        val phX = (localPlayhead.toFloat() / clipDur.toFloat()).coerceIn(0f, 1f) * w
                        drawLine(
                            color = NeonCyan,
                            start = Offset(phX, 0f),
                            end = Offset(phX, h),
                            strokeWidth = 2.2f
                        )
                    }
                }

                // Tappable Track Keyframe Chips
                if (trackPoints.isNotEmpty() && clip != null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(trackPoints) { idx, kf ->
                            val isNear = kotlin.math.abs(kf.timeMs - localPlayhead) <= 240L
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isNear) StudioAmber.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                                    .border(1.dp, if (isNear) StudioAmber else Color.Transparent, RoundedCornerShape(7.dp))
                                    .clickable { viewModel.seekTo(clip.startMs + kf.timeMs) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("subject_track_kf_chip_$idx")
                            ) {
                                Text(
                                    text = "KF ${idx + 1} · ${EditorViewModel.formatMs(kf.timeMs)}",
                                    fontSize = 10.sp,
                                    fontWeight = if (isNear) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isNear) StudioAmber else InkPrimary
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Tap AI Detect & Track or enable Matte View to drag the subject crosshair directly on the preview.",
                        fontSize = 10.sp,
                        color = InkMuted
                    )
                }

                // Stabilize & Motion Blur (existing tools preserved cleanly)
                MaskParamSlider(
                    label = "Stabilize",
                    valueText = "${(project.stabilizationLevel * 100).roundToInt()}%",
                    value = project.stabilizationLevel.toFloat(),
                    valueRange = 0f..1f,
                    accent = NeonCyan,
                    tag = "subject_mask_stabilize_slider",
                    onValueChange = { viewModel.setStabilization(it) }
                )

                MaskParamSlider(
                    label = "Motion Blur",
                    valueText = "${(project.motionBlurAmount * 100).roundToInt()}%",
                    value = project.motionBlurAmount.toFloat(),
                    valueRange = 0f..1f,
                    accent = NeonCyan,
                    tag = "subject_mask_motion_blur_slider",
                    onValueChange = { viewModel.setMotionBlur(it) }
                )
            }
        }
    }
}

@Composable
private fun CompactMaskActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) accent.copy(alpha = 0.20f) else ObsidianSurfaceVariant)
            .border(1.dp, if (active) accent.copy(alpha = 0.75f) else ObsidianOutlineSubtle, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) accent else InkSecondary, modifier = Modifier.size(14.dp))
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (active) accent else InkSecondary, maxLines = 1)
    }
}

@Composable
private fun BgPresetCard(
    preset: BgIsolationPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(preset.accentHex)
    Column(
        modifier = Modifier
            .width(106.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else ObsidianSurfaceVariant)
            .border(
                width = if (selected) 1.4.dp else 0.8.dp,
                color = if (selected) accent else ObsidianOutlineSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp)
            .testTag("bg_preset_${preset.id.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = preset.label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) accent else InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = preset.subtitle,
            fontSize = 9.sp,
            color = InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MaskParamSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    tag: String,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = InkSecondary,
            modifier = Modifier.width(82.dp),
            maxLines = 1
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = InkPrimary,
                activeTrackColor = accent,
                inactiveTrackColor = ObsidianOutline
            ),
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .testTag(tag)
        )
        Text(
            text = valueText,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.width(40.dp)
        )
    }
}
