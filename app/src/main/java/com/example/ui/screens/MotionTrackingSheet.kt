package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StudioCatalog
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.MotionTrackingEngine
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioError
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel
import kotlin.math.roundToInt

@Composable
internal fun MotionTrackingSheet(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    val context = LocalContext.current
    val clip = selectedClip ?: project.clips.firstOrNull { it.trackLayer == "MAIN" }
    val scrollState = rememberScrollState()
    var targetHint by remember(clip?.clipId) { mutableStateOf(clip?.motionTrackTargetLabel.orEmpty()) }
    var quickTextInput by remember { mutableStateOf("") }
    var showStickerQuickRow by remember { mutableStateOf(false) }

    if (clip == null) {
        Text(
            text = "Select a video or photo clip on the timeline to start AI motion tracking.",
            fontSize = 12.sp,
            color = InkSecondary,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        return
    }

    val liveTrack = remember(clip, state.playheadMs) {
        MotionTrackingEngine.evaluateTrackAtClip(clip, state.playheadMs)
    }
    val pinnedCaptions = remember(project.captions, clip.clipId) {
        project.captions.filter { it.trackedClipId == clip.clipId }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 315.dp)
            .verticalScroll(scrollState)
            .testTag("motion_tracking_sheet"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Target Lock Header Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            NeonCyan.copy(alpha = 0.14f),
                            ObsidianSurfaceVariant
                        )
                    )
                )
                .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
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
                        .background(NeonCyan.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrackChanges,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = clip.motionTrackTargetLabel.ifBlank { "Tap preview to place target" },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (clip.motionTrackPoints.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(StudioAmber.copy(alpha = 0.22f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "${clip.motionTrackPoints.size} KF",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = StudioAmber
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append("X ${(liveTrack.x * 100).roundToInt()}% · Y ${(liveTrack.y * 100).roundToInt()}%")
                            if (state.motionTrackMotionSummary.isNotBlank()) {
                                append(" · ${state.motionTrackMotionSummary}")
                            } else {
                                append(" · Drag cyan box on preview")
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
                    onClick = { viewModel.toggleMotionTrackShowPath() },
                    modifier = Modifier.size(32.dp).testTag("motion_track_toggle_path_btn")
                ) {
                    Icon(
                        imageVector = if (state.motionTrackShowPath) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = "Toggle trajectory path",
                        tint = if (state.motionTrackShowPath) NeonCyan else InkMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = { viewModel.resetMotionTrack() },
                    modifier = Modifier.size(32.dp).testTag("motion_track_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset motion track",
                        tint = InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Switch(
                    checked = clip.motionTrackEnabled,
                    onCheckedChange = { viewModel.toggleMotionTrack(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = NeonCyan,
                        uncheckedTrackColor = ObsidianElevated
                    ),
                    modifier = Modifier.testTag("motion_track_enable_switch")
                )
            }
        }

        // 2. Semantic Target Input + AI / Optical / Manual Keyframe Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = targetHint,
                onValueChange = { targetHint = it.take(40) },
                placeholder = {
                    Text(
                        "Object to track (e.g. Car, Face, Ball)...",
                        fontSize = 11.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                textStyle = TextStyle(fontSize = 12.sp, color = InkPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedContainerColor = ObsidianVoid,
                    unfocusedContainerColor = ObsidianVoid
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("motion_track_hint_input")
            )
            Button(
                onClick = { viewModel.runAiMotionTrack(context, targetHint) },
                enabled = !state.motionTrackProcessing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCyan,
                    contentColor = ObsidianVoid
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("motion_track_ai_run_btn")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("AI Track", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(StudioEmerald.copy(alpha = 0.16f))
                    .border(1.dp, StudioEmerald.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                    .clickable(enabled = !state.motionTrackProcessing) { viewModel.runOpticalMotionTrack(context) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("motion_track_optical_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(14.dp))
                    Text("Optical Track", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StudioEmerald)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(StudioAmber.copy(alpha = 0.15f))
                    .border(1.dp, StudioAmber.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                    .clickable { viewModel.addManualMotionTrackKeyframe() }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("motion_track_add_kf_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Timeline, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(14.dp))
                    Text("+ Lock Keyframe", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StudioAmber)
                }
            }
        }

        // 3. Processing / Error / AI Vision Diagnosis Banner
        if (state.motionTrackProcessing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonCyan.copy(alpha = 0.12f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = NeonCyan
                )
                Text(
                    text = state.motionTrackStage.ifBlank { "Analyzing motion across clip frames..." },
                    fontSize = 11.sp,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!state.motionTrackError.isNullOrBlank()) {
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
                    text = state.motionTrackError,
                    fontSize = 11.sp,
                    color = StudioError,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { viewModel.clearMotionTrackError() },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = StudioError, modifier = Modifier.size(14.dp))
                }
            }
        }

        if (clip.motionTrackDiagnosis.isNotBlank() && !state.motionTrackProcessing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianElevated)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                Text(
                    text = clip.motionTrackDiagnosis,
                    fontSize = 10.5.sp,
                    color = InkSecondary,
                    lineHeight = 14.sp
                )
            }
        }

        // 4. Attach Text, Stickers & Masks Across Multi-Layer Timeline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianSurfaceVariant)
                .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ATTACH LAYERS TO MOVING OBJECT",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeonCyan,
                    letterSpacing = 0.6.sp
                )
                val totalPinned = pinnedCaptions.size + if (clip.motionTrackAttachMask) 1 else 0
                Text(
                    text = "$totalPinned pinned",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (totalPinned > 0) StudioEmerald else InkMuted
                )
            }

            // Quick Create Tracked Text + Sticker + Mask Lock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeonCyan.copy(alpha = 0.16f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .clickable {
                            viewModel.createTrackedText(quickTextInput)
                            quickTextInput = ""
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("motion_track_add_text_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.TextFields, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                        Text("+ Track Text", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = NeonCyan, maxLines = 1)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeonMagenta.copy(alpha = if (showStickerQuickRow) 0.28f else 0.16f))
                        .border(1.dp, NeonMagenta.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .clickable { showStickerQuickRow = !showStickerQuickRow }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("motion_track_add_sticker_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.EmojiEmotions, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(14.dp))
                        Text("+ Sticker", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = NeonMagenta, maxLines = 1)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (clip.motionTrackAttachMask) NeonViolet.copy(alpha = 0.30f)
                            else ObsidianElevated
                        )
                        .border(
                            1.dp,
                            if (clip.motionTrackAttachMask) NeonViolet else ObsidianOutline,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.toggleAttachMaskToMotionTrack(!clip.motionTrackAttachMask) }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("motion_track_lock_mask_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Rounded.Crop,
                            contentDescription = null,
                            tint = if (clip.motionTrackAttachMask) NeonViolet else InkSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (clip.motionTrackAttachMask) "Mask ON" else "Pin Mask",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (clip.motionTrackAttachMask) NeonViolet else InkPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            if (showStickerQuickRow) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudioCatalog.stickers.take(10)) { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianElevated)
                                .border(1.dp, Color(preset.colorHex).copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.createTrackedSticker(preset)
                                    showStickerQuickRow = false
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("motion_track_sticker_${preset.id}")
                        ) {
                            Text(
                                text = preset.glyph,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(preset.colorHex)
                            )
                        }
                    }
                }
            }

            // Existing Multi-Layer Text & Sticker Attachments (1-Tap Pin / Unpin)
            if (project.captions.isNotEmpty()) {
                Text(
                    text = "Timeline Text & Sticker Layers (tap to pin/unpin):",
                    fontSize = 10.sp,
                    color = InkSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(project.captions, key = { it.captionId }) { seg ->
                        val isPinnedToThis = seg.trackedClipId == clip.clipId
                        val isSticker = seg.itemType == "STICKER"
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isPinnedToThis) NeonCyan.copy(alpha = 0.22f)
                                    else ObsidianElevated
                                )
                                .border(
                                    1.dp,
                                    if (isPinnedToThis) NeonCyan else ObsidianOutline,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    if (isPinnedToThis) viewModel.detachCaptionFromMotionTrack(seg.captionId)
                                    else viewModel.attachCaptionToMotionTrack(seg.captionId)
                                }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                .testTag("motion_track_layer_chip_${seg.captionId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPinnedToThis) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                                contentDescription = null,
                                tint = if (isPinnedToThis) NeonCyan else InkMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = (if (isSticker) "Sticker: " else "") + seg.text.take(18),
                                fontSize = 10.5.sp,
                                fontWeight = if (isPinnedToThis) FontWeight.Bold else FontWeight.Medium,
                                color = if (isPinnedToThis) NeonCyan else InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Tap '+ Track Text' or '+ Sticker' above to create a moving layer, or drag pinned text directly on the preview to fine-tune its offset.",
                    fontSize = 10.sp,
                    color = InkMuted,
                    lineHeight = 13.sp
                )
            }
        }

        // 5. Tracking Behavior Toggles & Precision Sliders
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CapCutPill(
                text = if (clip.motionTrackFollowScale) "Scale: Follow" else "Scale: Fixed",
                selected = clip.motionTrackFollowScale,
                accent = NeonCyan,
                tag = "motion_track_follow_scale"
            ) {
                viewModel.updateMotionTrackSettings(followScale = !clip.motionTrackFollowScale)
            }
            CapCutPill(
                text = if (clip.motionTrackFollowRotation) "Rotation: Follow" else "Rotation: Lock",
                selected = clip.motionTrackFollowRotation,
                accent = StudioAmber,
                tag = "motion_track_follow_rot"
            ) {
                viewModel.updateMotionTrackSettings(followRotation = !clip.motionTrackFollowRotation)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Smooth ${(clip.motionTrackSmoothing * 100).roundToInt()}%",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = NeonCyan,
                modifier = Modifier.width(74.dp)
            )
            Slider(
                value = clip.motionTrackSmoothing.toFloat().coerceIn(0f, 1f),
                onValueChange = { v -> viewModel.updateMotionTrackSettings(smoothing = v.toDouble()) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = InkPrimary,
                    activeTrackColor = NeonCyan,
                    inactiveTrackColor = ObsidianOutline
                ),
                modifier = Modifier.weight(1f).height(24.dp).testTag("motion_track_smoothing_slider")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Target ${(clip.motionTrackBoxW * 100).roundToInt()}%",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = StudioAmber,
                modifier = Modifier.width(74.dp)
            )
            Slider(
                value = clip.motionTrackBoxW.toFloat().coerceIn(0.10f, 0.70f),
                onValueChange = { v -> viewModel.updateMotionTrackSettings(boxScale = v.toDouble()) },
                valueRange = 0.10f..0.70f,
                colors = SliderDefaults.colors(
                    thumbColor = InkPrimary,
                    activeTrackColor = StudioAmber,
                    inactiveTrackColor = ObsidianOutline
                ),
                modifier = Modifier.weight(1f).height(24.dp).testTag("motion_track_boxsize_slider")
            )
        }
    }
}
