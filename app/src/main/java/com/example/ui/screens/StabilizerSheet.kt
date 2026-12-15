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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotationAlt
import androidx.compose.material.icons.rounded.ShutterSpeed
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.GyroStabilizerEngine
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioError
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun StabilizerSheet(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    val context = LocalContext.current
    val clip = selectedClip ?: project.clips.firstOrNull { it.trackLayer == "MAIN" }
    val scrollState = rememberScrollState()

    if (clip == null) {
        Text(
            text = "Select a video clip on the timeline to calibrate AI gyroscope stabilization.",
            fontSize = 12.sp,
            color = InkSecondary,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        return
    }

    val activeProfile = remember(clip.stabilizeProfile) {
        GyroStabilizerEngine.findProfile(clip.stabilizeProfile)
    }
    val playFrac = remember(state.playheadMs, clip.startMs, clip.durationMs) {
        ((state.playheadMs - clip.startMs).toFloat() / clip.durationMs.coerceAtLeast(1L).toFloat())
            .coerceIn(0f, 1f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 325.dp)
            .verticalScroll(scrollState)
            .testTag("gyro_stabilizer_sheet"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Gyro Telemetry & Before/After Smoothness Header Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            StudioEmerald.copy(alpha = 0.16f),
                            ObsidianSurfaceVariant
                        )
                    )
                )
                .border(1.dp, StudioEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(StudioEmerald.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenRotationAlt,
                        contentDescription = null,
                        tint = StudioEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = activeProfile.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (clip.stabilizeShakeAfter > 0L) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(StudioEmerald.copy(alpha = 0.24f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "${clip.stabilizeShakeBefore}→${clip.stabilizeShakeAfter}%",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = StudioEmerald
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append(state.stabilizeMotionType.ifBlank { activeProfile.subtitle })
                            if (state.stabilizeShutterRisk.isNotBlank()) {
                                append(" · RS: ${state.stabilizeShutterRisk}")
                            }
                        },
                        fontSize = 10.sp,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.toggleStabilizeCompareBypass() },
                    modifier = Modifier.size(32.dp).testTag("stabilize_compare_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = "Compare Raw vs Stabilized",
                        tint = if (state.stabilizeCompareBypass) StudioAmber else InkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = { viewModel.toggleStabilizeHud() },
                    modifier = Modifier.size(32.dp).testTag("stabilize_hud_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (state.stabilizeShowHud) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = "Toggle Gyro Horizon HUD",
                        tint = if (state.stabilizeShowHud) NeonCyan else InkMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = { viewModel.resetStabilization() },
                    modifier = Modifier.size(30.dp).testTag("stabilize_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset stabilization",
                        tint = InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Switch(
                    checked = clip.stabilizeEnabled,
                    onCheckedChange = { viewModel.toggleStabilize(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = StudioEmerald,
                        uncheckedTrackColor = ObsidianElevated
                    ),
                    modifier = Modifier.testTag("stabilize_enable_switch")
                )
            }
        }

        // 2. Live Gyro Trajectory Waveform (Raw Handheld Shake vs Smoothed Gimbal Path)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianVoid)
                .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("stabilize_gyro_graph")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val midY = h * 0.54f

                // Horizon zero line
                drawLine(
                    color = ObsidianOutline.copy(alpha = 0.55f),
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = 1f
                )

                val samples = clip.stabilizeSamples
                val steps = 36
                val strength = if (clip.stabilizeEnabled) clip.stabilizeStrength.toFloat().coerceIn(0f, 1f) else 0f

                val rawPath = Path()
                val smoothPath = Path()
                for (i in 0..steps) {
                    val f = i / steps.toFloat()
                    val x = f * w
                    val rawVal = if (samples.size >= 2) {
                        val idx = (f * (samples.size - 1)).roundToInt().coerceIn(0, samples.lastIndex)
                        val s = samples[idx]
                        ((s.rawDx * 6.5 + s.rawRollDeg * 0.09).toFloat()).coerceIn(-1f, 1f)
                    } else {
                        (sin(f * PI * 6.0) * 0.65 + sin(f * PI * 13.0) * 0.30).toFloat().coerceIn(-1f, 1f)
                    }
                    val smoothedVal = rawVal * (1f - strength * 0.85f)
                    val ry = midY - rawVal * (h * 0.36f)
                    val sy = midY - smoothedVal * (h * 0.36f)
                    if (i == 0) {
                        rawPath.moveTo(x, ry)
                        smoothPath.moveTo(x, sy)
                    } else {
                        rawPath.lineTo(x, ry)
                        smoothPath.lineTo(x, sy)
                    }
                }

                // Raw handheld shake curve (Amber dashed)
                drawPath(
                    path = rawPath,
                    color = StudioAmber.copy(alpha = 0.72f),
                    style = Stroke(
                        width = 1.8f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                    )
                )

                // Smoothed 3-axis gimbal path (Emerald glowing solid)
                drawPath(
                    path = smoothPath,
                    color = StudioEmerald.copy(alpha = 0.25f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = smoothPath,
                    color = StudioEmerald,
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                )

                // Live playhead cursor
                val phX = playFrac * w
                drawLine(
                    color = NeonCyan,
                    start = Offset(phX, 2f),
                    end = Offset(phX, h - 2f),
                    strokeWidth = 1.6f
                )
                drawCircle(NeonCyan, radius = 3.2f, center = Offset(phX, midY))
            }

            Row(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("--- Raw Shake", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = StudioAmber)
                Text("━━ Gimbal Smooth", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = StudioEmerald)
            }
            Text(
                text = if (state.stabilizeCompareBypass) "RAW PREVIEW" else "RS ${"%.1f".format(clip.stabilizeShutterReadoutMs)}ms",
                fontSize = 8.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (state.stabilizeCompareBypass) StudioAmber else NeonCyan,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }

        // 3. Primary AI Gyro + Local Optical Flow Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { viewModel.runAiGyroStabilization(context) },
                enabled = !state.stabilizeProcessing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioEmerald,
                    contentColor = ObsidianVoid
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1.35f)
                    .height(44.dp)
                    .testTag("stabilize_ai_calibrate_btn")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("AI Gyro & Shutter Fix", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonCyan.copy(alpha = 0.14f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .clickable(enabled = !state.stabilizeProcessing) { viewModel.runLocalOpticalStabilization(context) }
                    .padding(horizontal = 8.dp)
                    .testTag("stabilize_optical_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                    Text("Optical Flow", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeonCyan, maxLines = 1)
                }
            }
        }

        // 4. Processing / Error / Gemini Diagnosis Banner
        if (state.stabilizeProcessing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioEmerald.copy(alpha = 0.12f))
                    .border(1.dp, StudioEmerald.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = StudioEmerald
                )
                Text(
                    text = state.stabilizeStage.ifBlank { "Calibrating 3-axis gyro and rolling shutter..." },
                    fontSize = 11.sp,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!state.stabilizeError.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioError.copy(alpha = 0.14f))
                    .border(1.dp, StudioError.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.stabilizeError,
                    fontSize = 11.sp,
                    color = StudioError,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { viewModel.clearStabilizeError() },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = StudioError, modifier = Modifier.size(14.dp))
                }
            }
        }

        if (clip.stabilizeDiagnosis.isNotBlank() && !state.stabilizeProcessing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianElevated)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(14.dp))
                Text(
                    text = clip.stabilizeDiagnosis,
                    fontSize = 10.5.sp,
                    color = InkSecondary,
                    lineHeight = 14.sp
                )
            }
        }

        // 5. 6 Gimbal Mode Presets
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(GyroStabilizerEngine.profiles, key = { it.id }) { preset ->
                val isSel = clip.stabilizeProfile == preset.id && clip.stabilizeEnabled
                val accent = Color(preset.accentHex)
                Column(
                    modifier = Modifier
                        .width(108.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) accent.copy(alpha = 0.18f) else ObsidianSurfaceVariant)
                        .border(
                            width = if (isSel) 1.4.dp else 0.8.dp,
                            color = if (isSel) accent else ObsidianOutline.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { viewModel.applyStabilizeProfile(preset) }
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                        .testTag("stabilize_preset_${preset.id.lowercase()}")
                ) {
                    Text(
                        text = preset.name,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) accent else InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${(preset.strength * 100).roundToInt()}% · RS ${(preset.rollingShutter * 100).roundToInt()}%",
                        fontSize = 9.5.sp,
                        color = InkSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // 6. Precision Gyro, Rolling Shutter, Horizon Lock & Crop Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianSurfaceVariant)
                .border(1.dp, ObsidianOutline.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StabilizerSliderRow(
                label = "Smoothness",
                valueText = "${(clip.stabilizeStrength * 100).roundToInt()}%",
                value = clip.stabilizeStrength.toFloat(),
                range = 0f..1f,
                accent = StudioEmerald,
                tag = "stabilize_strength_slider"
            ) { v -> viewModel.updateStabilizeParams(strength = v.toDouble()) }

            StabilizerSliderRow(
                label = "Rolling Fix",
                valueText = "${(clip.stabilizeRollingShutter * 100).roundToInt()}%",
                value = clip.stabilizeRollingShutter.toFloat(),
                range = 0f..1f,
                accent = NeonCyan,
                tag = "stabilize_rolling_shutter_slider"
            ) { v -> viewModel.updateStabilizeParams(rollingShutter = v.toDouble()) }

            StabilizerSliderRow(
                label = "CMOS Read",
                valueText = "${"%.1f".format(clip.stabilizeShutterReadoutMs)}ms",
                value = clip.stabilizeShutterReadoutMs.toFloat(),
                range = 4f..33f,
                accent = NeonMagenta,
                tag = "stabilize_readout_ms_slider"
            ) { v -> viewModel.updateStabilizeParams(shutterReadoutMs = v.toDouble()) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (clip.stabilizeHorizonLock) StudioAmber.copy(alpha = 0.22f)
                            else ObsidianElevated
                        )
                        .border(
                            1.dp,
                            if (clip.stabilizeHorizonLock) StudioAmber else ObsidianOutline,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.updateStabilizeParams(horizonLock = !clip.stabilizeHorizonLock) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("stabilize_horizon_lock_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (clip.stabilizeHorizonLock) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = if (clip.stabilizeHorizonLock) StudioAmber else InkMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Horizon",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (clip.stabilizeHorizonLock) StudioAmber else InkSecondary
                    )
                }

                Slider(
                    value = clip.stabilizeHorizonDeg.toFloat().coerceIn(-15f, 15f),
                    onValueChange = { v -> viewModel.updateStabilizeParams(horizonDeg = v.toDouble()) },
                    valueRange = -15f..15f,
                    colors = SliderDefaults.colors(
                        thumbColor = InkPrimary,
                        activeTrackColor = StudioAmber,
                        inactiveTrackColor = ObsidianOutline
                    ),
                    modifier = Modifier.weight(1f).height(24.dp).testTag("stabilize_horizon_deg_slider")
                )
                Text(
                    text = "${if (clip.stabilizeHorizonDeg >= 0.0) "+" else ""}${"%.1f".format(clip.stabilizeHorizonDeg)}°",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioAmber,
                    modifier = Modifier.width(38.dp)
                )
            }

            StabilizerSliderRow(
                label = "Crop Zoom",
                valueText = "${(clip.stabilizeCropMargin * 100).roundToInt()}%",
                value = clip.stabilizeCropMargin.toFloat(),
                range = 0.02f..0.30f,
                accent = StudioEmerald,
                tag = "stabilize_crop_slider"
            ) { v -> viewModel.updateStabilizeParams(cropMargin = v.toDouble()) }
        }
    }
}

@Composable
private fun StabilizerSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    tag: String,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkSecondary,
            modifier = Modifier.width(68.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = InkPrimary,
                activeTrackColor = accent,
                inactiveTrackColor = ObsidianOutline
            ),
            modifier = Modifier.weight(1f).height(24.dp).testTag(tag)
        )
        Text(
            text = valueText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.width(38.dp)
        )
    }
}
