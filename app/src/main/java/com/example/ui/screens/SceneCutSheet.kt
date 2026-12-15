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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.DetectedSceneCut
import com.example.engine.SceneCutDetectionEngine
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

@Composable
fun SceneCutSheet(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    val context = LocalContext.current
    val targetClip = remember(project.clips, state.sceneCutTargetClipId, selectedClip?.clipId) {
        project.clips.firstOrNull { it.clipId == state.sceneCutTargetClipId }
            ?: selectedClip
            ?: project.clips.firstOrNull { it.trackLayer == "MAIN" }
    }
    val enabledCuts = remember(state.detectedSceneCuts) {
        state.detectedSceneCuts.filter { it.enabled }
    }
    val threshold = remember(state.sceneCutSensitivity) {
        SceneCutDetectionEngine.thresholdForSensitivity(state.sceneCutSensitivity)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 315.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 1. Target Clip & Shot Summary Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianSurfaceVariant)
                .border(0.8.dp, ObsidianOutlineSubtle, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = targetClip?.label ?: "No clip selected",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val durSec = (targetClip?.durationMs ?: 0L) / 1000f
                val pacingSuffix = if (state.sceneCutPacingSummary.isNotBlank()) " · ${state.sceneCutPacingSummary}" else ""
                Text(
                    text = "%.1fs clip$pacingSuffix".format(durSec),
                    fontSize = 10.sp,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (enabledCuts.isNotEmpty()) NeonMagenta.copy(alpha = 0.22f) else ObsidianElevated
                        )
                        .border(
                            0.8.dp,
                            if (enabledCuts.isNotEmpty()) NeonMagenta else ObsidianOutlineSubtle,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (enabledCuts.isNotEmpty()) {
                            "${enabledCuts.size} cuts → ${enabledCuts.size + 1} shots"
                        } else {
                            "0 cuts"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (enabledCuts.isNotEmpty()) NeonMagenta else InkSecondary
                    )
                }

                if (state.detectedSceneCuts.isNotEmpty() || state.sceneCutSamples.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(ObsidianElevated)
                            .clickable { viewModel.clearSceneCutDetections() }
                            .testTag("scene_cut_clear_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear detected cuts",
                            tint = InkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 2. Interactive Visual Cut-Score Histogram & Sensitivity Threshold Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0C12))
                .border(1.dp, ObsidianOutlineSubtle, RoundedCornerShape(10.dp))
                .pointerInput(targetClip?.clipId, targetClip?.durationMs) {
                    detectTapGestures { offset ->
                        val clip = targetClip ?: return@detectTapGestures
                        if (size.width > 0) {
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val targetMs = clip.startMs + (clip.durationMs * frac).toLong()
                            viewModel.seekTo(targetMs)
                        }
                    }
                }
                .testTag("scene_cut_histogram_canvas")
        ) {
            if (state.sceneCutSamples.isEmpty() && state.detectedSceneCuts.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Visual Cut Energy Graph",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Tap AI Scene Detect to analyze frame transitions & locate camera cuts",
                        fontSize = 9.5.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
                    val w = size.width
                    val h = size.height
                    val clip = targetClip
                    val clipDur = (clip?.durationMs ?: 1000L).coerceAtLeast(1L).toFloat()

                    // Subtle horizontal grid lines
                    for (g in 1..3) {
                        val gy = h * (g / 4f)
                        drawLine(
                            color = ObsidianOutlineSubtle.copy(alpha = 0.35f),
                            start = Offset(0f, gy),
                            end = Offset(w, gy),
                            strokeWidth = 1f
                        )
                    }

                    // Draw sampled RGB + structural change bars
                    val samples = state.sceneCutSamples
                    if (samples.isNotEmpty()) {
                        val barW = (w / (samples.size * 1.45f)).coerceIn(3f, 12f)
                        samples.forEach { sample ->
                            val frac = (sample.localTimeMs / clipDur).coerceIn(0f, 1f)
                            val cx = frac * w
                            val barH = (sample.diffScore.coerceIn(0.05f, 1f) * (h - 6f))
                            val topY = h - barH
                            val aboveThresh = sample.diffScore >= threshold
                            val barColor = when {
                                sample.diffScore >= 0.78f && aboveThresh -> NeonMagenta
                                aboveThresh -> NeonCyan
                                else -> ObsidianOutline.copy(alpha = 0.65f)
                            }
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(cx - barW / 2f, topY),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }

                    // Dashed sensitivity threshold line
                    val threshY = h - (threshold.coerceIn(0.1f, 0.92f) * (h - 6f))
                    drawLine(
                        color = StudioAmber.copy(alpha = 0.85f),
                        start = Offset(0f, threshY),
                        end = Offset(w, threshY),
                        strokeWidth = 1.6f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )

                    // Detected cut vertical razor markers + diamond tops
                    state.detectedSceneCuts.forEach { cut ->
                        val frac = (cut.localTimeMs / clipDur).coerceIn(0.01f, 0.99f)
                        val cx = frac * w
                        val c = when {
                            !cut.enabled -> InkMuted.copy(alpha = 0.38f)
                            cut.cutType == "MANUAL" -> StudioAmber
                            cut.cutType == "HARD_CUT" -> NeonMagenta
                            else -> NeonCyan
                        }
                        drawLine(
                            color = c,
                            start = Offset(cx, 6f),
                            end = Offset(cx, h),
                            strokeWidth = if (cut.enabled) 2.2f else 1.1f
                        )
                        val d = if (cut.enabled) 4.8f else 3.2f
                        val diamond = Path().apply {
                            moveTo(cx, 1f)
                            lineTo(cx + d, 1f + d)
                            lineTo(cx, 1f + d * 2f)
                            lineTo(cx - d, 1f + d)
                            close()
                        }
                        drawPath(diamond, color = c)
                    }

                    // Live Playhead line inside this clip
                    if (clip != null) {
                        val localPh = (state.playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)
                        val phX = (localPh / clipDur).coerceIn(0f, 1f) * w
                        drawLine(
                            color = InkPrimary,
                            start = Offset(phX, 0f),
                            end = Offset(phX, h),
                            strokeWidth = 2f
                        )
                    }
                }
            }

            // Threshold pill corner label
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ObsidianVoid.copy(alpha = 0.78f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "Tap graph to scrub · Sens ${(state.sceneCutSensitivity * 100).roundToInt()}%",
                    fontSize = 8.5.sp,
                    color = StudioAmber
                )
            }
        }

        // 3. Action Buttons Row: AI Scene Detect | Fast Scan | + Cut Here
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1.35f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(NeonMagenta, NeonCyan)
                        )
                    )
                    .clickable(enabled = !state.sceneCutProcessing && targetClip != null) {
                        viewModel.runAiSceneCutDetection(context)
                    }
                    .testTag("scene_cut_ai_detect_btn"),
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
                        text = if (state.sceneCutProcessing) "Detecting..." else "AI Scene Detect",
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
                    .clickable(enabled = !state.sceneCutProcessing && targetClip != null) {
                        viewModel.runFastOpticalSceneCutScan(context)
                    }
                    .testTag("scene_cut_fast_scan_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Fast Scan",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioAmber.copy(alpha = 0.16f))
                    .border(1.dp, StudioAmber.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .clickable(enabled = !state.sceneCutProcessing && targetClip != null) {
                        viewModel.addManualSceneCutAtPlayhead()
                    }
                    .padding(horizontal = 10.dp)
                    .testTag("scene_cut_add_manual_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = "Add manual cut at playhead",
                        tint = StudioAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "+ Cut",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = StudioAmber,
                        maxLines = 1
                    )
                }
            }
        }

        // 4. Live Processing Progress / Error Banner / Gemini Editorial Diagnosis
        if (state.sceneCutProcessing) {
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
                        text = state.sceneCutStage.ifBlank { "Analyzing video frames..." },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${(state.sceneCutProgress * 100).roundToInt()}%",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                }
                LinearProgressIndicator(
                    progress = { state.sceneCutProgress.coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = NeonMagenta,
                    trackColor = ObsidianElevated
                )
            }
        } else if (state.sceneCutError != null) {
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
                    text = state.sceneCutError,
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
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { viewModel.clearSceneCutError() }
                )
            }
        } else if (state.sceneCutDiagnosis.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(NeonCyan.copy(alpha = 0.10f))
                    .border(0.8.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                Text(
                    text = state.sceneCutDiagnosis,
                    fontSize = 10.sp,
                    color = InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 5. Detected Camera Cuts Preview Carousel (Tap to Seek + Toggle Enable/Disable)
        if (state.detectedSceneCuts.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                contentPadding = PaddingValues(vertical = 1.dp)
            ) {
                itemsIndexed(state.detectedSceneCuts, key = { _, cut -> cut.cutId }) { idx, cut ->
                    SceneCutPointCard(
                        index = idx + 1,
                        cut = cut,
                        onJump = { viewModel.jumpToSceneCut(cut) },
                        onToggle = { viewModel.toggleDetectedSceneCut(cut.cutId) }
                    )
                }
            }
        }

        // 6. Precision Threshold Controls: Sensitivity Slider + Min Shot Gap Chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianSurfaceVariant)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Cut Sensitivity", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                Text(
                    text = "${(state.sceneCutSensitivity * 100).roundToInt()}%",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
            }
            Slider(
                value = state.sceneCutSensitivity,
                onValueChange = { viewModel.setSceneCutSensitivity(it) },
                valueRange = 0.15f..0.95f,
                colors = SliderDefaults.colors(
                    thumbColor = NeonCyan,
                    activeTrackColor = NeonCyan,
                    inactiveTrackColor = ObsidianElevated
                ),
                modifier = Modifier.fillMaxWidth().height(26.dp).testTag("scene_cut_sensitivity_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Min Shot", fontSize = 10.sp, color = InkSecondary, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val gapOptions = listOf(500L to "0.5s", 800L to "0.8s", 1500L to "1.5s", 2500L to "2.5s")
                    gapOptions.forEach { (ms, label) ->
                        val active = state.sceneCutMinShotMs == ms
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) NeonCyan.copy(alpha = 0.22f) else ObsidianElevated)
                                .border(
                                    0.8.dp,
                                    if (active) NeonCyan else ObsidianOutlineSubtle,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { viewModel.setSceneCutMinShotMs(ms) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("scene_cut_gap_$ms")
                        ) {
                            Text(
                                text = label,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) NeonCyan else InkSecondary
                            )
                        }
                    }
                }
            }
        }

        // 7. Primary Batch Split CTA Button
        Button(
            onClick = { viewModel.splitClipAtDetectedSceneCuts() },
            enabled = enabledCuts.isNotEmpty() && !state.sceneCutProcessing,
            colors = ButtonDefaults.buttonColors(
                containerColor = StudioEmerald,
                contentColor = ObsidianVoid,
                disabledContainerColor = ObsidianElevated,
                disabledContentColor = InkMuted
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("scene_cut_split_all_btn")
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCut,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = if (enabledCuts.isNotEmpty()) {
                    "Split Into ${enabledCuts.size + 1} Individual Shots"
                } else {
                    "Detect or Add Cuts to Split Timeline"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun SceneCutPointCard(
    index: Int,
    cut: DetectedSceneCut,
    onJump: () -> Unit,
    onToggle: () -> Unit
) {
    val accent = when {
        !cut.enabled -> InkMuted
        cut.cutType == "MANUAL" -> StudioAmber
        cut.cutType == "HARD_CUT" -> NeonMagenta
        else -> NeonCyan
    }
    val typeShort = when (cut.cutType) {
        "HARD_CUT" -> "HARD CUT"
        "ANGLE_CHANGE" -> "ANGLE"
        "MOTION_CUT" -> "MOTION"
        "DISSOLVE" -> "DISSOLVE"
        "MANUAL" -> "MANUAL"
        else -> "CUT"
    }

    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (cut.enabled) ObsidianElevated else ObsidianSurfaceVariant.copy(alpha = 0.65f))
            .border(
                width = if (cut.enabled) 1.dp else 0.7.dp,
                color = if (cut.enabled) accent.copy(alpha = 0.75f) else ObsidianOutlineSubtle,
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onJump)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("scene_cut_card_$index"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatCutTime(cut.localTimeMs),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (cut.enabled) InkPrimary else InkMuted
            )
            Icon(
                imageVector = if (cut.enabled) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (cut.enabled) "Cut enabled" else "Cut disabled",
                tint = accent,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onToggle)
                    .testTag("scene_cut_toggle_$index")
            )
        }

        Text(
            text = cut.shotLabel,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (cut.enabled) InkPrimary else InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = typeShort,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = "${(cut.confidence * 100).roundToInt()}%",
                fontSize = 8.5.sp,
                color = InkSecondary
            )
        }
    }
}

private fun formatCutTime(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val mins = safe / 60_000L
    val secs = (safe % 60_000L) / 1000L
    val tenths = (safe % 1000L) / 100L
    return "%02d:%02d.%d".format(mins, secs, tenths)
}
