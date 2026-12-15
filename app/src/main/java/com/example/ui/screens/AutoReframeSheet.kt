package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.AutoReframeEngine
import com.example.engine.SocialPlatformPreset
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioError
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel
import kotlin.math.roundToInt

@Composable
fun AutoReframeSheet(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    val context = LocalContext.current
    val clip = selectedClip ?: project.clips.firstOrNull { it.trackLayer == "MAIN" }
    val activePlatform = remember(project.aspectRatio, clip?.autoReframePlatform) {
        AutoReframeEngine.findPlatformByRatio(project.aspectRatio)
    }
    val platformAccent = Color(activePlatform.accentHex)
    val reframeActive = clip?.autoReframeEnabled == true
    val motionMode = clip?.autoReframeMotionMode ?: "SMOOTH_FOLLOW"
    val smoothing = (clip?.autoReframeSmoothing ?: 0.65).toFloat()
    val zoomBoost = (clip?.autoReframeZoomBoost ?: 1.08).toFloat()
    val headroom = (clip?.autoReframeHeadroom ?: 0.0).toFloat()
    val safeZones = clip?.autoReframeSafeZones ?: true
    val keyframes = clip?.autoReframeKeyframes.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 1. Social Media Platform Aspect Ratio Selector Carousel
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(vertical = 1.dp)
        ) {
            items(AutoReframeEngine.platformPresets, key = { it.id }) { preset ->
                SocialPlatformCard(
                    preset = preset,
                    selected = project.aspectRatio == preset.aspectRatio,
                    onClick = { viewModel.selectAutoReframePlatform(preset.id) }
                )
            }
        }

        // 2. Primary Action Row: AI Auto-Reframe | Fast Center | Compare Raw | Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1.45f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(listOf(NeonCyan, platformAccent))
                    )
                    .clickable(enabled = !state.autoReframeProcessing && clip != null) {
                        viewModel.runAiAutoReframe(context)
                    }
                    .testTag("auto_reframe_ai_run_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ObsidianVoid,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (state.autoReframeProcessing) "Reframing..." else "AI Auto-Reframe",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ObsidianVoid,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .clickable(enabled = !state.autoReframeProcessing && clip != null) {
                        viewModel.runFastAutoReframe(context)
                    }
                    .testTag("auto_reframe_fast_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Fast Center",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (state.autoReframeCompareRaw) StudioAmber.copy(alpha = 0.22f) else ObsidianElevated)
                    .border(
                        1.dp,
                        if (state.autoReframeCompareRaw) StudioAmber else ObsidianOutlineSubtle,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable(enabled = reframeActive) { viewModel.toggleAutoReframeCompareRaw() }
                    .testTag("auto_reframe_compare_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Compare,
                    contentDescription = "Compare Original vs Auto-Reframe",
                    tint = if (state.autoReframeCompareRaw) StudioAmber else if (reframeActive) InkPrimary else InkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianElevated)
                    .border(0.8.dp, ObsidianOutlineSubtle, RoundedCornerShape(10.dp))
                    .clickable(enabled = reframeActive) { viewModel.resetAutoReframe() }
                    .testTag("auto_reframe_reset_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reset Auto-Reframe",
                    tint = if (reframeActive) InkSecondary else InkMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // 3. Processing Progress / Error Banner / Gemini Subject Diagnosis
        if (state.autoReframeProcessing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianSurfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.autoReframeStage.ifBlank { "Detecting subjects across frames..." },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${(state.autoReframeProgress * 100).roundToInt()}%",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                }
                LinearProgressIndicator(
                    progress = { state.autoReframeProgress.coerceIn(0.06f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = platformAccent,
                    trackColor = ObsidianElevated
                )
            }
        } else if (state.autoReframeError != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioError.copy(alpha = 0.16f))
                    .border(0.8.dp, StudioError.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StudioError, modifier = Modifier.size(16.dp))
                Text(
                    text = state.autoReframeError,
                    fontSize = 10.5.sp,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss error",
                    tint = InkSecondary,
                    modifier = Modifier.size(18.dp).clickable { viewModel.clearAutoReframeError() }
                )
            }
        } else if (clip != null && clip.autoReframeDiagnosis.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(platformAccent.copy(alpha = 0.11f))
                    .border(0.8.dp, platformAccent.copy(alpha = 0.38f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = platformAccent, modifier = Modifier.size(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val subjectHeader = buildString {
                        append(clip.autoReframeSubjectLabel.ifBlank { "Subject Locked" })
                        if (state.autoReframeFramingTip.isNotBlank()) append(" · ${state.autoReframeFramingTip}")
                    }
                    Text(
                        text = subjectHeader,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = platformAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = clip.autoReframeDiagnosis,
                        fontSize = 9.5.sp,
                        color = InkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 4. Interactive Subject Pan Trajectory Graph (Horizontal & Vertical Center Path)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF0A0C12))
                .border(0.8.dp, ObsidianOutlineSubtle, RoundedCornerShape(9.dp))
                .pointerInput(clip?.clipId, clip?.durationMs) {
                    detectTapGestures { offset ->
                        val c = clip ?: return@detectTapGestures
                        if (size.width > 0) {
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            viewModel.seekTo(c.startMs + (c.durationMs * frac).toLong())
                        }
                    }
                }
                .testTag("auto_reframe_trajectory_graph")
        ) {
            if (keyframes.size < 2) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Subject Pan Curve · Run AI Auto-Reframe to track subject across ${project.aspectRatio}",
                        fontSize = 9.5.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
                    val w = size.width
                    val h = size.height
                    val clipDur = (clip?.durationMs ?: 1000L).coerceAtLeast(1L).toFloat()
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)

                    // Center 50% reference line
                    drawLine(
                        color = ObsidianOutlineSubtle.copy(alpha = 0.65f),
                        start = Offset(0f, h * 0.5f),
                        end = Offset(w, h * 0.5f),
                        strokeWidth = 1f,
                        pathEffect = dash
                    )

                    // Horizontal subject X path (NeonCyan)
                    val pathX = Path()
                    val pathY = Path()
                    keyframes.forEachIndexed { idx, kf ->
                        val x = (kf.timeMs / clipDur).coerceIn(0f, 1f) * w
                        val yForX = ((1.0 - kf.subjectX).toFloat().coerceIn(0.06f, 0.94f)) * h
                        val yForY = ((kf.subjectY).toFloat().coerceIn(0.06f, 0.94f)) * h
                        if (idx == 0) {
                            pathX.moveTo(x, yForX)
                            pathY.moveTo(x, yForY)
                        } else {
                            pathX.lineTo(x, yForX)
                            pathY.lineTo(x, yForY)
                        }
                    }
                    drawPath(pathY, color = NeonMagenta.copy(alpha = 0.55f), style = Stroke(width = 1.6f, cap = StrokeCap.Round))
                    drawPath(pathX, color = NeonCyan, style = Stroke(width = 2.4f, cap = StrokeCap.Round))

                    keyframes.forEach { kf ->
                        val x = (kf.timeMs / clipDur).coerceIn(0f, 1f) * w
                        val yForX = ((1.0 - kf.subjectX).toFloat().coerceIn(0.06f, 0.94f)) * h
                        drawCircle(NeonCyan, radius = 3.2f, center = Offset(x, yForX))
                    }

                    // Live playhead line
                    if (clip != null) {
                        val localPh = (state.playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)
                        val px = (localPh / clipDur).coerceIn(0f, 1f) * w
                        drawLine(InkPrimary, Offset(px, 0f), Offset(px, h), strokeWidth = 1.8f)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ObsidianVoid.copy(alpha = 0.78f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "${keyframes.size} KF · X-Pan / Y-Tilt",
                    fontSize = 8.sp,
                    color = NeonCyan
                )
            }
        }

        // 5. Tracking Motion Style Chips (Smooth Pan | Fast Action | Center Lock | Rule of 3rds)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AutoReframeEngine.motionProfiles, key = { it.id }) { prof ->
                val active = motionMode == prof.id
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) platformAccent.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                        .border(
                            0.9.dp,
                            if (active) platformAccent else ObsidianOutlineSubtle,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.setAutoReframeMotionMode(prof.id) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("auto_reframe_mode_${prof.id.lowercase()}")
                ) {
                    Text(
                        text = prof.name,
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) platformAccent else InkPrimary
                    )
                }
            }
        }

        // 6. Precision Sliders + Safe Zone & Apply-All Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianSurfaceVariant)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            ReframeSliderRow(
                label = "Pan Smoothing",
                valueLabel = "${(smoothing * 100).roundToInt()}%",
                value = smoothing,
                range = 0f..1f,
                accent = NeonCyan,
                tag = "auto_reframe_smoothing_slider",
                onChange = { viewModel.setAutoReframeSmoothing(it) }
            )
            ReframeSliderRow(
                label = "Subject Fill Zoom",
                valueLabel = "${"%.2f".format(zoomBoost)}x",
                value = zoomBoost,
                range = 1.0f..1.65f,
                accent = platformAccent,
                tag = "auto_reframe_zoom_slider",
                onChange = { viewModel.setAutoReframeZoomBoost(it) }
            )
            ReframeSliderRow(
                label = "Headroom Bias",
                valueLabel = "${if (headroom >= 0f) "+" else ""}${(headroom * 100).roundToInt()}%",
                value = headroom,
                range = -0.25f..0.25f,
                accent = StudioEmerald,
                tag = "auto_reframe_headroom_slider",
                onChange = { viewModel.setAutoReframeHeadroom(it) }
            )

            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (safeZones) platformAccent.copy(alpha = 0.18f) else ObsidianElevated)
                        .border(
                            0.8.dp,
                            if (safeZones) platformAccent else ObsidianOutlineSubtle,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.toggleAutoReframeSafeZones() }
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                        .testTag("auto_reframe_safe_zones_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridOn,
                        contentDescription = null,
                        tint = if (safeZones) platformAccent else InkSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (safeZones) "Safe Zones ON" else "Safe Zones OFF",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (safeZones) platformAccent else InkSecondary
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianElevated)
                        .border(0.8.dp, StudioEmerald.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .clickable(enabled = reframeActive && project.clips.count { it.trackLayer == "MAIN" } > 1) {
                            viewModel.applyAutoReframeToAllClips()
                        }
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                        .testTag("auto_reframe_apply_all_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = if (reframeActive) StudioEmerald else InkMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Apply All Clips",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (reframeActive) StudioEmerald else InkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SocialPlatformCard(
    preset: SocialPlatformPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(preset.accentHex)
    val boxW = when (preset.aspectRatio) {
        "9:16" -> 12.dp
        "4:5" -> 14.dp
        "1:1" -> 16.dp
        "16:9" -> 22.dp
        else -> 25.dp
    }
    val boxH = when (preset.aspectRatio) {
        "9:16" -> 20.dp
        "4:5" -> 18.dp
        "1:1" -> 16.dp
        "16:9" -> 13.dp
        else -> 11.dp
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else ObsidianSurfaceVariant)
            .border(
                width = if (selected) 1.3.dp else 0.8.dp,
                color = if (selected) accent else ObsidianOutlineSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("auto_reframe_platform_${preset.id.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 26.dp, height = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = boxW, height = boxH)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (selected) accent.copy(alpha = 0.28f) else ObsidianElevated)
                    .border(1.3.dp, if (selected) accent else InkSecondary, RoundedCornerShape(3.dp))
            )
        }

        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = preset.name,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) accent else InkPrimary
                )
                Text(
                    text = preset.aspectRatio,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) InkPrimary else InkSecondary
                )
            }
            Text(
                text = preset.subtitle,
                fontSize = 8.5.sp,
                color = InkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReframeSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    tag: String,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
            Text(valueLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ObsidianElevated
            ),
            modifier = Modifier.fillMaxWidth().height(24.dp).testTag(tag)
        )
    }
}
