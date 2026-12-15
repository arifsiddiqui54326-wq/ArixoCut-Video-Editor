package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SpeedRampPoint
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.SpeedRampEngine
import com.example.engine.SpeedRampPreset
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
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
internal fun SpeedRampCurveSheet(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    val clip = selectedClip ?: project.clips.firstOrNull { it.trackLayer == "MAIN" }
    // Default to Curve Ramp tab (1) for immediate access to the Bezier Speed Ramping Curve Editor!
    var activeTab by remember { mutableIntStateOf(1) }
    var selectedNodeId by remember(clip?.clipId) { mutableStateOf<String?>(null) }

    val activeNodes = remember(clip?.speedRampPoints, clip?.speedCurve, clip?.speed) {
        val raw = SpeedRampEngine.activePointsFor(clip)
        if (raw.size >= 2) raw else SpeedRampEngine.findPreset("CUSTOM")?.nodes.orEmpty()
    }
    val clipStartMs = clip?.startMs ?: 0L
    val clipDurMs = (clip?.durationMs ?: project.durationMs).coerceAtLeast(500L)
    val localNormPlayhead = ((state.playheadMs - clipStartMs).toFloat() / clipDurMs.toFloat()).coerceIn(0f, 1f)
    val liveSpeed = remember(clip, state.playheadMs) {
        SpeedRampEngine.evaluateSpeedAt(clip, state.playheadMs)
    }
    val estimatedDurMs = remember(clip?.speedRampPoints, clip?.speedCurve, clip?.speed, clip?.durationMs) {
        SpeedRampEngine.estimateRampedDurationMs(clip)
    }

    val selectedNode = remember(activeNodes, selectedNodeId, localNormPlayhead) {
        activeNodes.firstOrNull { it.pointId == selectedNodeId }
            ?: activeNodes.minByOrNull { abs(it.position.toFloat() - localNormPlayhead) }
    }
    val canDeleteSelected = remember(activeNodes, selectedNode) {
        if (activeNodes.size <= 2 || selectedNode == null) false
        else {
            val idx = activeNodes.indexOfFirst { it.pointId == selectedNode.pointId }
            idx in 1 until activeNodes.lastIndex
        }
    }

    val clipBeatNorms = remember(project.beatMarkersMs, clipStartMs, clipDurMs, project.beatSyncEnabled) {
        if (!project.beatSyncEnabled) emptyList()
        else project.beatMarkersMs
            .filter { it in clipStartMs..(clipStartMs + clipDurMs) }
            .map { ((it - clipStartMs).toFloat() / clipDurMs.toFloat()).coerceIn(0f, 1f) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 318.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Mode Switcher (Curve Ramp | Normal) + Live Play & Ramped Duration Telemetry
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(ObsidianVoid)
                    .border(0.6.dp, ObsidianOutlineSubtle, RoundedCornerShape(9.dp))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(1 to "Curve Ramp", 0 to "Normal").forEach { (tabIdx, label) ->
                    val sel = activeTab == tabIdx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (sel) ObsidianElevated else Color.Transparent)
                            .clickable { activeTab = tabIdx }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("speed_tab_${label.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = if (sel) NeonCyan else InkSecondary
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Duration shift badge (Original -> Ramped)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(ObsidianSurfaceVariant)
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "%.1fs → %.1fs".format(clipDurMs / 1000f, estimatedDurMs / 1000f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkSecondary
                    )
                }

                // Inline Play/Pause button for instant live ramp preview
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(NeonCyan)
                        .clickable { viewModel.togglePlayback() }
                        .testTag("speed_ramp_play_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.playing) "Pause preview" else "Play speed ramp",
                        tint = ObsidianVoid,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (activeTab == 0) {
            // NORMAL CONSTANT SPEED TAB
            val speedVal = (clip?.speed ?: project.playbackSpeed).toFloat()
            val presets = listOf(0.1f, 0.25f, 0.5f, 1.0f, 1.5f, 2.0f, 4.0f, 8.0f)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = SpeedRampEngine.formatSpeed(speedVal),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (speedVal < 0.95f) NeonCyan else if (speedVal > 1.05f) NeonMagenta else InkPrimary,
                    modifier = Modifier.width(46.dp)
                )
                Slider(
                    value = speedVal.coerceIn(0.1f, 8.0f),
                    onValueChange = { spd ->
                        viewModel.updateSelectedClip(recordUndo = false) {
                            it.copy(speed = spd.toDouble(), speedCurve = "NONE", speedRampPoints = emptyList())
                        }
                        viewModel.setGlobalSpeed(spd)
                    },
                    valueRange = 0.1f..8.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = InkPrimary,
                        activeTrackColor = NeonCyan,
                        inactiveTrackColor = ObsidianOutline
                    ),
                    modifier = Modifier.weight(1f).height(26.dp).testTag("speed_normal_slider")
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(presets) { p ->
                    CapCutPill("${p}x", abs(speedVal - p) < 0.07f) {
                        viewModel.updateSelectedClip {
                            it.copy(speed = p.toDouble(), speedCurve = "NONE", speedRampPoints = emptyList())
                        }
                        viewModel.setGlobalSpeed(p)
                    }
                }
            }
            SpeedRampOptionsRow(clip = clip, viewModel = viewModel)
        } else {
            // PRO BEZIER SPEED RAMPING CURVE EDITOR TAB
            // 2. Interactive Logarithmic Bezier Speed Graph Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF140D1C), Color(0xFF0B0D16), Color(0xFF08141C))
                        )
                    )
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
            ) {
                InteractiveSpeedRampCanvas(
                    nodes = activeNodes,
                    selectedNodeId = selectedNode?.pointId,
                    playheadNorm = localNormPlayhead,
                    beatNorms = clipBeatNorms,
                    onSelectNode = { pt ->
                        selectedNodeId = pt.pointId
                        viewModel.seekTo(clipStartMs + (pt.position * clipDurMs).toLong())
                    },
                    onDragNode = { ptId, normPos, spd ->
                        selectedNodeId = ptId
                        viewModel.updateSpeedRampPoint(ptId, normPos.toDouble(), spd.toDouble(), recordUndo = false)
                        viewModel.seekTo(clipStartMs + (normPos * clipDurMs).toLong())
                    },
                    onDoubleTapAdd = { normPos, spd ->
                        val created = viewModel.addSpeedRampPointAt(normPos.toDouble(), spd.toDouble())
                        if (created != null) selectedNodeId = created
                    },
                    onScrubNorm = { norm ->
                        viewModel.seekTo(clipStartMs + (norm * clipDurMs).toLong())
                    }
                )

                // Left logarithmic axis scale labels (10x / 3x / 1x / 0.3x / 0.1x)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp, top = 12.dp, bottom = 12.dp)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("10x" to NeonMagenta, "3x" to NeonMagenta.copy(alpha = 0.7f), "1.0x" to StudioAmber, "0.3x" to NeonCyan.copy(alpha = 0.7f), "0.1x" to NeonCyan).forEach { (lbl, clr) ->
                        Text(lbl, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = clr)
                    }
                }

                // Live Telemetry HUD (top-right)
                val hudColor = when {
                    liveSpeed < 0.92f -> NeonCyan
                    liveSpeed > 1.15f -> NeonMagenta
                    else -> StudioAmber
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianVoid.copy(alpha = 0.84f))
                        .border(0.8.dp, hudColor.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = SpeedRampEngine.formatSpeed(liveSpeed),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = hudColor
                    )
                    Text(
                        text = when {
                            liveSpeed < 0.92f -> "SLOW-MO"
                            liveSpeed > 1.15f -> "FAST"
                            else -> "NORMAL"
                        },
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkSecondary
                    )
                }
            }

            // 3. Node Controls + Bezier Curve Smoothness Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // + Add Beat
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeonCyan.copy(alpha = 0.18f))
                        .border(0.8.dp, NeonCyan.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                        .clickable {
                            val newId = viewModel.addSpeedRampPointAtPlayhead()
                            if (newId != null) selectedNodeId = newId
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("speed_ramp_add_point")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add speed beat", tint = NeonCyan, modifier = Modifier.size(13.dp))
                    Text("Add Beat", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                }

                // Bezier Smoothness Slider for selected node
                val tension = (selectedNode?.easeOut ?: 0.45).toFloat()
                Text("Smooth", fontSize = 9.5.sp, color = InkSecondary)
                Slider(
                    value = tension.coerceIn(0.10f, 0.90f),
                    onValueChange = { v ->
                        selectedNode?.let { pt ->
                            viewModel.updateSpeedRampTension(pt.pointId, v.toDouble(), recordUndo = false)
                        }
                    },
                    valueRange = 0.10f..0.90f,
                    colors = SliderDefaults.colors(
                        thumbColor = InkPrimary,
                        activeTrackColor = StudioAmber,
                        inactiveTrackColor = ObsidianOutline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp)
                        .testTag("speed_ramp_smoothness_slider")
                )

                // Delete selected node (if interior node)
                if (canDeleteSelected && selectedNode != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioError.copy(alpha = 0.18f))
                            .clickable {
                                viewModel.deleteSpeedRampPoint(selectedNode.pointId)
                                selectedNodeId = null
                            }
                            .testTag("speed_ramp_delete_point"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete speed point", tint = StudioError, modifier = Modifier.size(15.dp))
                    }
                }

                // Reset Ramp
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianSurfaceVariant)
                        .clickable {
                            viewModel.resetSpeedRamp()
                            selectedNodeId = null
                        }
                        .testTag("speed_ramp_reset_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset speed ramp", tint = InkSecondary, modifier = Modifier.size(15.dp))
                }
            }

            // 4. Preset Bezier Speed Ramp Cards (Montage, Bullet Time, Hero, Jump Cut, Flash In/Out, etc.)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(SpeedRampEngine.presets, key = { it.id }) { preset ->
                    val isSelected = (clip?.speedCurve ?: "NONE") == preset.id
                    SpeedRampPresetCard(
                        preset = preset,
                        selected = isSelected,
                        onClick = {
                            viewModel.applySpeedRampPreset(preset)
                            selectedNodeId = null
                        }
                    )
                }
            }

            // 5. Audio Pitch Lock & Optical Flow Smooth Slow-Mo Options
            SpeedRampOptionsRow(clip = clip, viewModel = viewModel)
        }
    }
}

@Composable
private fun SpeedRampOptionsRow(
    clip: TimelineClip?,
    viewModel: EditorViewModel
) {
    val pitchLock = clip?.speedRampPitchLock ?: true
    val smoothSlowMo = clip?.speedRampSmoothSlowMo ?: true
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (pitchLock) StudioEmerald.copy(alpha = 0.16f) else ObsidianSurfaceVariant)
                .border(0.8.dp, if (pitchLock) StudioEmerald.copy(alpha = 0.7f) else ObsidianOutlineSubtle, RoundedCornerShape(8.dp))
                .clickable { viewModel.toggleSpeedRampPitchLock() }
                .padding(horizontal = 9.dp, vertical = 5.dp)
                .testTag("speed_ramp_pitch_toggle")
        ) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = if (pitchLock) StudioEmerald else InkMuted, modifier = Modifier.size(13.dp))
            Text(
                text = if (pitchLock) "Keep Pitch ON" else "Pitch Shift",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (pitchLock) StudioEmerald else InkSecondary
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (smoothSlowMo) NeonCyan.copy(alpha = 0.16f) else ObsidianSurfaceVariant)
                .border(0.8.dp, if (smoothSlowMo) NeonCyan.copy(alpha = 0.7f) else ObsidianOutlineSubtle, RoundedCornerShape(8.dp))
                .clickable { viewModel.toggleSpeedRampSmoothSlowMo() }
                .padding(horizontal = 9.dp, vertical = 5.dp)
                .testTag("speed_ramp_smooth_toggle")
        ) {
            Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, tint = if (smoothSlowMo) NeonCyan else InkMuted, modifier = Modifier.size(13.dp))
            Text(
                text = if (smoothSlowMo) "Optical Flow Slow-Mo" else "Frame Blend",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (smoothSlowMo) NeonCyan else InkSecondary
            )
        }
    }
}

@Composable
private fun InteractiveSpeedRampCanvas(
    nodes: List<SpeedRampPoint>,
    selectedNodeId: String?,
    playheadNorm: Float,
    beatNorms: List<Float>,
    onSelectNode: (SpeedRampPoint) -> Unit,
    onDragNode: (pointId: String, normPos: Float, speed: Float) -> Unit,
    onDoubleTapAdd: (normPos: Float, speed: Float) -> Unit,
    onScrubNorm: (Float) -> Unit
) {
    val latestNodes by rememberUpdatedState(nodes)
    var draggingNodeId by remember { mutableStateOf<String?>(null) }

    val padL = 34f
    val padR = 16f
    val padT = 18f
    val padB = 18f

    fun normToX(norm: Float, width: Float): Float =
        padL + norm.coerceIn(0f, 1f) * (width - padL - padR).coerceAtLeast(1f)

    fun xToNorm(x: Float, width: Float): Float =
        ((x - padL) / (width - padL - padR).coerceAtLeast(1f)).coerceIn(0f, 1f)

    fun speedToY(speed: Float, height: Float): Float {
        val ny = SpeedRampEngine.speedToNormY(speed)
        return padT + (1f - ny) * (height - padT - padB).coerceAtLeast(1f)
    }

    fun yToSpeed(y: Float, height: Float): Float {
        val ny = (1f - (y - padT) / (height - padT - padB).coerceAtLeast(1f)).coerceIn(0f, 1f)
        return SpeedRampEngine.normYToSpeed(ny)
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val hit = latestNodes.minByOrNull { pt ->
                            hypot(offset.x - normToX(pt.position.toFloat(), w), offset.y - speedToY(pt.speed.toFloat(), h))
                        }
                        if (hit != null) {
                            val d = hypot(offset.x - normToX(hit.position.toFloat(), w), offset.y - speedToY(hit.speed.toFloat(), h))
                            if (d <= 44f) {
                                onSelectNode(hit)
                                return@detectTapGestures
                            }
                        }
                        onScrubNorm(xToNorm(offset.x, w))
                    },
                    onDoubleTap = { offset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        onDoubleTapAdd(xToNorm(offset.x, w), yToSpeed(offset.y, h))
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val hit = latestNodes.minByOrNull { pt ->
                            hypot(start.x - normToX(pt.position.toFloat(), w), start.y - speedToY(pt.speed.toFloat(), h))
                        }
                        if (hit != null) {
                            val d = hypot(start.x - normToX(hit.position.toFloat(), w), start.y - speedToY(hit.speed.toFloat(), h))
                            if (d <= 50f) {
                                draggingNodeId = hit.pointId
                                onSelectNode(hit)
                                return@detectDragGestures
                            }
                        }
                        draggingNodeId = null
                        onScrubNorm(xToNorm(start.x, w))
                    },
                    onDragEnd = { draggingNodeId = null },
                    onDragCancel = { draggingNodeId = null },
                    onDrag = { change, _ ->
                        change.consume()
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val id = draggingNodeId
                        if (id != null) {
                            val np = xToNorm(change.position.x, w)
                            val sp = yToSpeed(change.position.y, h)
                            onDragNode(id, np, sp)
                        } else {
                            onScrubNorm(xToNorm(change.position.x, w))
                        }
                    }
                )
            }
            .testTag("speed_ramp_graph_canvas")
    ) {
        val w = size.width
        val h = size.height
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
        val y1x = speedToY(1.0f, h)

        // Horizontal log-scale guide lines (10x, 3x, 1.0x center, 0.3x, 0.1x)
        listOf(10f, 3f, 1f, 0.3f, 0.1f).forEach { spd ->
            val gy = speedToY(spd, h)
            val isUnit = abs(spd - 1f) < 0.01f
            drawLine(
                color = if (isUnit) StudioAmber.copy(alpha = 0.55f) else ObsidianOutline.copy(alpha = 0.32f),
                start = Offset(padL, gy),
                end = Offset(w - padR, gy),
                strokeWidth = if (isUnit) 1.4f else 0.8f,
                pathEffect = if (isUnit) dash else null
            )
        }

        // Golden beat-sync tick markers along bottom edge
        beatNorms.forEach { bn ->
            val bx = normToX(bn, w)
            drawLine(
                color = StudioAmber.copy(alpha = 0.24f),
                start = Offset(bx, padT),
                end = Offset(bx, h - padB),
                strokeWidth = 1f
            )
            drawCircle(StudioAmber.copy(alpha = 0.85f), radius = 2.6f, center = Offset(bx, h - padB + 4f))
        }

        // Plot smooth logarithmic Cubic-Bezier Speed Curve + dual-tone fast/slow fill
        val curvePath = Path()
        val fastFill = Path()
        val slowFill = Path()
        val steps = 72
        val startX = normToX(0f, w)
        val endX = normToX(1f, w)
        fastFill.moveTo(startX, y1x)
        slowFill.moveTo(startX, y1x)

        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val spd = SpeedRampEngine.evaluateSpeedAtNorm(nodes, t)
            val px = normToX(t, w)
            val py = speedToY(spd, h)
            if (i == 0) curvePath.moveTo(px, py) else curvePath.lineTo(px, py)
            fastFill.lineTo(px, minOf(py, y1x))
            slowFill.lineTo(px, maxOf(py, y1x))
        }
        fastFill.lineTo(endX, y1x)
        fastFill.close()
        slowFill.lineTo(endX, y1x)
        slowFill.close()

        drawPath(
            path = fastFill,
            brush = Brush.verticalGradient(
                listOf(NeonMagenta.copy(alpha = 0.34f), NeonMagenta.copy(alpha = 0.04f)),
                startY = padT,
                endY = y1x
            )
        )
        drawPath(
            path = slowFill,
            brush = Brush.verticalGradient(
                listOf(NeonCyan.copy(alpha = 0.04f), NeonCyan.copy(alpha = 0.34f)),
                startY = y1x,
                endY = h - padB
            )
        )
        drawPath(
            path = curvePath,
            brush = Brush.verticalGradient(
                listOf(NeonMagenta, StudioAmber, NeonCyan),
                startY = padT,
                endY = h - padB
            ),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Live Playhead Scanner Line + Speed Bead
        val phX = normToX(playheadNorm, w)
        val phSpd = SpeedRampEngine.evaluateSpeedAtNorm(nodes, playheadNorm)
        val phY = speedToY(phSpd, h)
        drawLine(
            color = InkPrimary.copy(alpha = 0.65f),
            start = Offset(phX, padT - 4f),
            end = Offset(phX, h - padB + 4f),
            strokeWidth = 1.5f
        )
        drawCircle(InkPrimary.copy(alpha = 0.3f), radius = 8.5f, center = Offset(phX, phY))
        drawCircle(InkPrimary, radius = 3.5f, center = Offset(phX, phY))

        // Draggable Speed Control Nodes
        nodes.forEach { pt ->
            val nx = normToX(pt.position.toFloat(), w)
            val ny = speedToY(pt.speed.toFloat(), h)
            val isSel = pt.pointId == selectedNodeId
            val nodeColor = when {
                pt.speed < 0.92 -> NeonCyan
                pt.speed > 1.15 -> NeonMagenta
                else -> StudioAmber
            }
            if (isSel) {
                drawCircle(nodeColor.copy(alpha = 0.32f), radius = 16f, center = Offset(nx, ny))
            }
            drawCircle(ObsidianVoid, radius = if (isSel) 8.5f else 6.5f, center = Offset(nx, ny))
            drawCircle(
                color = if (isSel) InkPrimary else nodeColor,
                radius = if (isSel) 8.5f else 6.5f,
                center = Offset(nx, ny),
                style = Stroke(width = if (isSel) 2.8f else 2.2f)
            )
            drawCircle(nodeColor, radius = if (isSel) 3.8f else 2.8f, center = Offset(nx, ny))
        }
    }
}

@Composable
private fun SpeedRampPresetCard(
    preset: SpeedRampPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(preset.accentHex)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else ObsidianSurfaceVariant)
            .border(
                width = if (selected) 1.4.dp else 0.7.dp,
                color = if (selected) accent else ObsidianOutlineSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("speed_preset_${preset.id.lowercase()}")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            val pad = 3f
            val bw = (size.width - pad * 2f).coerceAtLeast(1f)
            val bh = (size.height - pad * 2f).coerceAtLeast(1f)
            val midY = pad + bh * 0.5f

            drawLine(
                color = ObsidianOutline.copy(alpha = 0.55f),
                start = Offset(pad, midY),
                end = Offset(pad + bw, midY),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f))
            )

            val path = Path()
            val steps = 22
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val spd = SpeedRampEngine.evaluateSpeedAtNorm(preset.nodes, t)
                val ny = SpeedRampEngine.speedToNormY(spd)
                val px = pad + t * bw
                val py = pad + (1f - ny) * bh
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            drawPath(
                path = path,
                color = if (selected) accent else InkSecondary,
                style = Stroke(width = if (selected) 2.6f else 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = preset.name,
            fontSize = 9.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
