package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.KeyframePoint
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.EasingCurvePreset
import com.example.engine.KeyframeCurveEngine
import com.example.engine.KeyframeProperty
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
import com.example.ui.theme.StudioError
import com.example.ui.theme.TimecodeTextStyle
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel
import kotlin.math.abs
import kotlin.math.hypot

private enum class CurveGraphViewMode { TIMELINE_GRAPH, BEZIER_PAD }

private sealed interface GraphDragTarget {
    data class KeyframeNode(val keyframeId: String) : GraphDragTarget
    data class BezierP1(val segmentStartId: String) : GraphDragTarget
    data class BezierP2(val segmentStartId: String) : GraphDragTarget
    data object ScrubPlayhead : GraphDragTarget
}

@Composable
internal fun KeyframeCurveEditorSheet(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    val selectedProperty = state.activeCurveProperty
    var graphMode by remember { mutableStateOf(CurveGraphViewMode.TIMELINE_GRAPH) }
    var showVelocityCurve by remember { mutableStateOf(true) }
    val selectedKfId = state.selectedKeyframeId

    val clipStartMs = selectedClip?.startMs ?: 0L
    val clipEndMs = (selectedClip?.endMs ?: project.durationMs).coerceAtLeast(clipStartMs + 500L)
    val clipKfs = remember(project.keyframes, selectedClip?.clipId) {
        KeyframeCurveEngine.keyframesForClip(project.keyframes, selectedClip)
    }

    // Active keyframe: explicitly selected, or nearest to playhead
    val activeKf: KeyframePoint? = remember(clipKfs, selectedKfId, state.playheadMs) {
        clipKfs.firstOrNull { it.keyframeId == selectedKfId }
            ?: clipKfs.firstOrNull { abs(it.timeMs - state.playheadMs) <= 220L }
            ?: clipKfs.lastOrNull { it.timeMs <= state.playheadMs }
            ?: clipKfs.firstOrNull()
    }

    // Active curve segment [segmentStart -> segmentEnd] (for Bezier handles and preset selection)
    val activeSegmentPair: Pair<KeyframePoint, KeyframePoint>? = remember(clipKfs, activeKf, state.playheadMs) {
        if (clipKfs.size < 2) null
        else {
            val activeIdx = activeKf?.let { k -> clipKfs.indexOfFirst { it.keyframeId == k.keyframeId } } ?: -1
            when {
                activeIdx in 0 until clipKfs.lastIndex -> clipKfs[activeIdx] to clipKfs[activeIdx + 1]
                activeIdx == clipKfs.lastIndex -> clipKfs[clipKfs.lastIndex - 1] to clipKfs[clipKfs.lastIndex]
                else -> {
                    val segIdx = (0 until clipKfs.lastIndex).firstOrNull {
                        state.playheadMs in clipKfs[it].timeMs..clipKfs[it + 1].timeMs
                    } ?: 0
                    clipKfs[segIdx] to clipKfs[segIdx + 1]
                }
            }
        }
    }

    val isPlayheadOnKf = remember(clipKfs, state.playheadMs) {
        clipKfs.any { abs(it.timeMs - state.playheadMs) <= 180L }
    }

    val liveEvalValue = remember(clipKfs, selectedProperty, state.playheadMs, selectedClip) {
        KeyframeCurveEngine.evaluatePropertyAt(
            sortedClipKeyframes = clipKfs,
            property = selectedProperty,
            timeMs = state.playheadMs,
            fallback = selectedProperty.readFromClip(selectedClip)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1. Property Channel Selector + Graph Mode Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(KeyframeProperty.entries) { prop ->
                    val isSel = prop == selectedProperty
                    val isAnimated = remember(clipKfs, prop) {
                        if (clipKfs.size < 2) false
                        else {
                            val first = prop.readFrom(clipKfs.first())
                            clipKfs.any { abs(prop.readFrom(it) - first) > 0.005f }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSel) prop.accentColor.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                            .border(
                                width = if (isSel) 1.dp else 0.5.dp,
                                color = if (isSel) prop.accentColor else ObsidianOutline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { viewModel.setActiveCurveProperty(prop) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("kf_prop_${prop.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isAnimated || isSel) prop.accentColor else InkMuted.copy(alpha = 0.4f))
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = prop.shortLabel,
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) InkPrimary else InkSecondary
                        )
                    }
                }
            }

            // Velocity overlay toggle (shows ease-in/out acceleration curve)
            if (graphMode == CurveGraphViewMode.TIMELINE_GRAPH) {
                Box(
                    modifier = Modifier
                        .size(width = 28.dp, height = 28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (showVelocityCurve) StudioAmber.copy(alpha = 0.22f) else ObsidianElevated)
                        .border(0.6.dp, if (showVelocityCurve) StudioAmber else ObsidianOutline, RoundedCornerShape(9.dp))
                        .clickable { showVelocityCurve = !showVelocityCurve }
                        .testTag("kf_velocity_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = "Toggle easing velocity curve",
                        tint = if (showVelocityCurve) StudioAmber else InkSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // View Mode Pill Toggle: Timeline Graph vs Focus Bezier Pad
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianElevated)
                    .border(0.6.dp, ObsidianOutline, RoundedCornerShape(12.dp))
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 24.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (graphMode == CurveGraphViewMode.TIMELINE_GRAPH) NeonCyan else Color.Transparent)
                        .clickable { graphMode = CurveGraphViewMode.TIMELINE_GRAPH }
                        .testTag("kf_mode_timeline"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timeline,
                        contentDescription = "Value timeline graph",
                        tint = if (graphMode == CurveGraphViewMode.TIMELINE_GRAPH) ObsidianVoid else InkSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 24.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (graphMode == CurveGraphViewMode.BEZIER_PAD) NeonCyan else Color.Transparent)
                        .clickable { graphMode = CurveGraphViewMode.BEZIER_PAD }
                        .testTag("kf_mode_bezier"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoGraph,
                        contentDescription = "Bezier easing pad",
                        tint = if (graphMode == CurveGraphViewMode.BEZIER_PAD) ObsidianVoid else InkSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // 2. Interactive Graph Canvas (Timeline Value Graph OR Dedicated Bezier Pad)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(166.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0E1018), Color(0xFF08090F))
                    )
                )
                .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
        ) {
            if (graphMode == CurveGraphViewMode.TIMELINE_GRAPH) {
                InteractiveValueCurveCanvas(
                    clipStartMs = clipStartMs,
                    clipEndMs = clipEndMs,
                    playheadMs = state.playheadMs,
                    property = selectedProperty,
                    clipKeyframes = clipKfs,
                    activeKf = activeKf,
                    activeSegment = activeSegmentPair,
                    fallbackValue = selectedProperty.readFromClip(selectedClip),
                    showVelocityCurve = showVelocityCurve,
                    onSelectKeyframe = { kf ->
                        viewModel.selectKeyframe(kf.keyframeId)
                        viewModel.seekTo(kf.timeMs)
                    },
                    onDragKeyframe = { kfId, newTime, newVal ->
                        viewModel.selectKeyframe(kfId)
                        viewModel.moveKeyframeTime(kfId, newTime, recordUndo = false)
                        viewModel.updateKeyframeProperty(kfId, selectedProperty, newVal, recordUndo = false)
                    },
                    onDragBezier = { segStartId, x1, y1, x2, y2 ->
                        viewModel.updateKeyframeBezierCurve(
                            keyframeId = segStartId,
                            presetId = "CUSTOM",
                            x1 = x1.toDouble(),
                            y1 = y1.toDouble(),
                            x2 = x2.toDouble(),
                            y2 = y2.toDouble(),
                            recordUndo = false
                        )
                    },
                    onScrubTime = { tMs -> viewModel.seekTo(tMs) }
                )
            } else {
                InteractiveBezierFocusPad(
                    property = selectedProperty,
                    activeSegment = activeSegmentPair,
                    onUpdateBezier = { segStartId, x1, y1, x2, y2 ->
                        viewModel.updateKeyframeBezierCurve(
                            keyframeId = segStartId,
                            presetId = "CUSTOM",
                            x1 = x1.toDouble(),
                            y1 = y1.toDouble(),
                            x2 = x2.toDouble(),
                            y2 = y2.toDouble(),
                            recordUndo = false
                        )
                    }
                )
            }

            // Live property & easing telemetry HUD badge (top-left)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianVoid.copy(alpha = 0.80f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${selectedProperty.shortLabel}: ${selectedProperty.formatValue(liveEvalValue)}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = selectedProperty.accentColor
                )
                activeSegmentPair?.let { (segStart, _) ->
                    val presetName = KeyframeCurveEngine.findPreset(segStart.easingPreset)?.name ?: "Custom"
                    Text(
                        text = "• $presetName (%.2f, %.2f, %.2f, %.2f)".format(
                            segStart.bezierX1, segStart.bezierY1, segStart.bezierX2, segStart.bezierY2
                        ),
                        fontSize = 9.sp,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 1-Tap Auto Starter Curve helper when clip has fewer than 2 keyframes
            if (clipKfs.size < 2) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(selectedProperty.accentColor.copy(alpha = 0.20f))
                        .border(1.dp, selectedProperty.accentColor.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                        .clickable {
                            viewModel.createStarterKeyframeRamp(selectedProperty)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("kf_auto_ramp_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = selectedProperty.accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Auto Curve",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                }
            }
        }

        // 3. Keyframe Jump Controls + Precision Value Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // < Prev KF | ◆ Toggle KF | > Next KF
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianElevated)
                    .border(0.6.dp, ObsidianOutline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .clickable {
                            viewModel.jumpToAdjacentKeyframe(-1)?.let { viewModel.selectKeyframe(it.keyframeId) }
                        }
                        .testTag("kf_prev_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous keyframe", tint = InkPrimary, modifier = Modifier.size(17.dp))
                }

                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (isPlayheadOnKf) StudioAmber.copy(alpha = 0.25f) else Color.Transparent)
                        .clickable {
                            viewModel.addKeyframeAtPlayhead()
                            viewModel.selectKeyframe(null)
                        }
                        .testTag("kf_toggle_playhead_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Diamond,
                        contentDescription = if (isPlayheadOnKf) "Remove keyframe" else "Add keyframe",
                        tint = if (isPlayheadOnKf) StudioAmber else InkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .clickable {
                            viewModel.jumpToAdjacentKeyframe(1)?.let { viewModel.selectKeyframe(it.keyframeId) }
                        }
                        .testTag("kf_next_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next keyframe", tint = InkPrimary, modifier = Modifier.size(17.dp))
                }
            }

            // Fine Value Step -
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(ObsidianSurfaceVariant)
                    .clickable { viewModel.nudgeKeyframeValue(activeKf?.keyframeId, selectedProperty, -1) }
                    .testTag("kf_val_minus_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease keyframe value", tint = InkPrimary, modifier = Modifier.size(14.dp))
            }

            // Precision Value Slider for selected keyframe (or live clip property)
            val sliderVal = activeKf?.let { selectedProperty.readFrom(it) } ?: liveEvalValue
            Slider(
                value = sliderVal.coerceIn(selectedProperty.minValue, selectedProperty.maxValue),
                onValueChange = { newVal ->
                    val target = activeKf
                    if (target != null) {
                        viewModel.updateKeyframeProperty(target.keyframeId, selectedProperty, newVal, recordUndo = false)
                    } else {
                        val createdId = viewModel.addKeyframeAtTime(state.playheadMs, selectedProperty, newVal)
                        if (createdId != null) viewModel.selectKeyframe(createdId)
                    }
                },
                valueRange = selectedProperty.minValue..selectedProperty.maxValue,
                colors = SliderDefaults.colors(
                    thumbColor = InkPrimary,
                    activeTrackColor = selectedProperty.accentColor,
                    inactiveTrackColor = ObsidianOutline
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .testTag("kf_value_slider")
            )

            // Fine Value Step +
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(ObsidianSurfaceVariant)
                    .clickable { viewModel.nudgeKeyframeValue(activeKf?.keyframeId, selectedProperty, 1) }
                    .testTag("kf_val_plus_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase keyframe value", tint = InkPrimary, modifier = Modifier.size(14.dp))
            }

            // Reset value to default
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianSurfaceVariant)
                    .clickable {
                        activeKf?.let {
                            viewModel.updateKeyframeProperty(it.keyframeId, selectedProperty, selectedProperty.defaultValue, recordUndo = true)
                        }
                    }
                    .testTag("kf_reset_val_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset value", tint = InkSecondary, modifier = Modifier.size(15.dp))
            }

            // Delete selected keyframe
            if (activeKf != null) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioError.copy(alpha = 0.16f))
                        .clickable {
                            viewModel.deleteKeyframe(activeKf.keyframeId)
                            viewModel.selectKeyframe(null)
                        }
                        .testTag("kf_delete_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete keyframe", tint = StudioError, modifier = Modifier.size(15.dp))
                }
            }
        }

        // 3B. Precision Frame-Step (-1f / +1f) & Apply Curve to All Segments Row
        if (activeKf != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "KF @ ${EditorViewModel.formatMs(activeKf.timeMs)}",
                        style = TimecodeTextStyle,
                        fontSize = 10.sp,
                        color = StudioAmber,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianSurfaceVariant)
                            .clickable { viewModel.nudgeKeyframeTime(activeKf.keyframeId, -33L) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("kf_nudge_time_prev")
                    ) {
                        Text("-1f", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianSurfaceVariant)
                            .clickable { viewModel.nudgeKeyframeTime(activeKf.keyframeId, 33L) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("kf_nudge_time_next")
                    ) {
                        Text("+1f", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    }
                }

                activeSegmentPair?.first?.let { segStart ->
                    val activePreset = KeyframeCurveEngine.findPreset(segStart.easingPreset)
                    if (activePreset != null && clipKfs.size >= 3) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(selectedProperty.accentColor.copy(alpha = 0.16f))
                                .clickable { viewModel.applyEasingPresetToAllClipSegments(activePreset) }
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                .testTag("kf_apply_easing_all")
                        ) {
                            Text(
                                text = "Apply ${activePreset.name} to All",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = selectedProperty.accentColor
                            )
                        }
                    }
                }
            }
        }

        // 4. Visual Cubic Bezier Curve Presets Strip (14 Cinema Presets with Live Mini-Graphs)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(KeyframeCurveEngine.easingPresets, key = { it.id }) { preset ->
                val activePresetId = activeSegmentPair?.first?.easingPreset
                val isSelected = activePresetId == preset.id
                EasingPresetCard(
                    preset = preset,
                    accent = selectedProperty.accentColor,
                    selected = isSelected,
                    onClick = {
                        viewModel.applyEasingPresetToActiveSegment(preset)
                    }
                )
            }
        }
    }
}

@Composable
private fun InteractiveValueCurveCanvas(
    clipStartMs: Long,
    clipEndMs: Long,
    playheadMs: Long,
    property: KeyframeProperty,
    clipKeyframes: List<KeyframePoint>,
    activeKf: KeyframePoint?,
    activeSegment: Pair<KeyframePoint, KeyframePoint>?,
    fallbackValue: Float,
    showVelocityCurve: Boolean,
    onSelectKeyframe: (KeyframePoint) -> Unit,
    onDragKeyframe: (kfId: String, newTimeMs: Long, newValue: Float) -> Unit,
    onDragBezier: (segStartId: String, x1: Float, y1: Float, x2: Float, y2: Float) -> Unit,
    onScrubTime: (Long) -> Unit
) {
    val latestKfs by rememberUpdatedState(clipKeyframes)
    val latestSeg by rememberUpdatedState(activeSegment)
    val latestProp by rememberUpdatedState(property)
    val latestStart by rememberUpdatedState(clipStartMs)
    val latestEnd by rememberUpdatedState(clipEndMs)

    var dragTarget by remember { mutableStateOf<GraphDragTarget?>(null) }

    val padL = 22f
    val padR = 22f
    val padT = 32f
    val padB = 22f

    fun timeToX(timeMs: Long, width: Float): Float {
        val span = (latestEnd - latestStart).coerceAtLeast(1L).toFloat()
        val frac = ((timeMs - latestStart) / span).coerceIn(0f, 1f)
        return padL + frac * (width - padL - padR)
    }

    fun xToTime(x: Float, width: Float): Long {
        val usable = (width - padL - padR).coerceAtLeast(1f)
        val frac = ((x - padL) / usable).coerceIn(0f, 1f)
        return latestStart + (frac * (latestEnd - latestStart)).toLong()
    }

    fun valueToY(value: Float, height: Float): Float {
        val norm = latestProp.normalize(value) // allows overshoot outside 0..1
        val usable = (height - padT - padB).coerceAtLeast(1f)
        return (padT + (1f - norm) * usable).coerceIn(6f, height - 6f)
    }

    fun yToValue(y: Float, height: Float): Float {
        val usable = (height - padT - padB).coerceAtLeast(1f)
        val norm = (1f - (y - padT) / usable).coerceIn(0f, 1f)
        return latestProp.denormalize(norm)
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val hitKf = latestKfs.minByOrNull { kf ->
                        val kx = timeToX(kf.timeMs, w)
                        val ky = valueToY(latestProp.readFrom(kf), h)
                        hypot(offset.x - kx, offset.y - ky)
                    }
                    if (hitKf != null) {
                        val kx = timeToX(hitKf.timeMs, w)
                        val ky = valueToY(latestProp.readFrom(hitKf), h)
                        if (hypot(offset.x - kx, offset.y - ky) <= 44f) {
                            onSelectKeyframe(hitKf)
                            return@detectTapGestures
                        }
                    }
                    onScrubTime(xToTime(offset.x, w))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()

                        // 1. Check Bezier handles P1 & P2 first so curving is effortless
                        val seg = latestSeg
                        if (seg != null) {
                            val (a, b) = seg
                            val ax = timeToX(a.timeMs, w)
                            val ay = valueToY(latestProp.readFrom(a), h)
                            val bx = timeToX(b.timeMs, w)
                            val by = valueToY(latestProp.readFrom(b), h)
                            val dx = (bx - ax).coerceAtLeast(12f)
                            val dy = by - ay
                            val dyEff = if (abs(dy) < 16f) -40f else dy
                            val p1 = Offset(ax + dx * a.bezierX1.toFloat(), (ay + dyEff * a.bezierY1.toFloat()).coerceIn(10f, h - 10f))
                            val p2 = Offset(ax + dx * a.bezierX2.toFloat(), (ay + dyEff * a.bezierY2.toFloat()).coerceIn(10f, h - 10f))

                            val d1 = hypot(startOffset.x - p1.x, startOffset.y - p1.y)
                            val d2 = hypot(startOffset.x - p2.x, startOffset.y - p2.y)
                            if (d1 <= 48f && d1 <= d2) {
                                dragTarget = GraphDragTarget.BezierP1(a.keyframeId)
                                return@detectDragGestures
                            }
                            if (d2 <= 48f) {
                                dragTarget = GraphDragTarget.BezierP2(a.keyframeId)
                                return@detectDragGestures
                            }
                        }

                        // 2. Check Keyframe Diamonds
                        val hitKf = latestKfs.minByOrNull { kf ->
                            val kx = timeToX(kf.timeMs, w)
                            val ky = valueToY(latestProp.readFrom(kf), h)
                            hypot(startOffset.x - kx, startOffset.y - ky)
                        }
                        if (hitKf != null) {
                            val kx = timeToX(hitKf.timeMs, w)
                            val ky = valueToY(latestProp.readFrom(hitKf), h)
                            if (hypot(startOffset.x - kx, startOffset.y - ky) <= 46f) {
                                dragTarget = GraphDragTarget.KeyframeNode(hitKf.keyframeId)
                                onSelectKeyframe(hitKf)
                                return@detectDragGestures
                            }
                        }

                        // 3. Fallback: Scrub playhead horizontally
                        dragTarget = GraphDragTarget.ScrubPlayhead
                        onScrubTime(xToTime(startOffset.x, w))
                    },
                    onDragEnd = { dragTarget = null },
                    onDragCancel = { dragTarget = null },
                    onDrag = { change, _ ->
                        change.consume()
                        val pos = change.position
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        when (val target = dragTarget) {
                            is GraphDragTarget.KeyframeNode -> {
                                onDragKeyframe(
                                    target.keyframeId,
                                    xToTime(pos.x, w),
                                    yToValue(pos.y, h)
                                )
                            }
                            is GraphDragTarget.BezierP1, is GraphDragTarget.BezierP2 -> {
                                val seg = latestSeg ?: return@detectDragGestures
                                val (a, b) = seg
                                val ax = timeToX(a.timeMs, w)
                                val ay = valueToY(latestProp.readFrom(a), h)
                                val bx = timeToX(b.timeMs, w)
                                val by = valueToY(latestProp.readFrom(b), h)
                                val dx = (bx - ax).coerceAtLeast(12f)
                                val dy = by - ay
                                val dyEff = if (abs(dy) < 16f) -40f else dy
                                val nx = ((pos.x - ax) / dx).coerceIn(0f, 1f)
                                val ny = ((pos.y - ay) / dyEff).coerceIn(-0.6f, 1.6f)
                                if (target is GraphDragTarget.BezierP1) {
                                    onDragBezier(a.keyframeId, nx, ny, a.bezierX2.toFloat(), a.bezierY2.toFloat())
                                } else {
                                    onDragBezier(a.keyframeId, a.bezierX1.toFloat(), a.bezierY1.toFloat(), nx, ny)
                                }
                            }
                            GraphDragTarget.ScrubPlayhead -> onScrubTime(xToTime(pos.x, w))
                            null -> Unit
                        }
                    }
                )
            }
            .testTag("kf_value_graph_canvas")
    ) {
        val w = size.width
        val h = size.height
        val accent = property.accentColor

        // Subtle Studio Reference Grid
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        for (row in 0..4) {
            val gy = padT + (h - padT - padB) * (row / 4f)
            drawLine(
                color = if (row == 2) InkMuted.copy(alpha = 0.25f) else ObsidianOutline.copy(alpha = 0.35f),
                start = Offset(padL, gy),
                end = Offset(w - padR, gy),
                strokeWidth = if (row == 2) 1.2f else 0.8f,
                pathEffect = if (row == 2) dash else null
            )
        }
        for (col in 0..4) {
            val gx = padL + (w - padL - padR) * (col / 4f)
            drawLine(
                color = ObsidianOutline.copy(alpha = 0.28f),
                start = Offset(gx, padT),
                end = Offset(gx, h - padB),
                strokeWidth = 0.8f
            )
        }

        // Draw Evaluated Curve Spline across entire clip
        val curvePath = Path()
        val fillPath = Path()
        val baseY = h - padB

        if (clipKeyframes.isEmpty()) {
            val flatY = valueToY(fallbackValue, h)
            drawLine(
                color = accent.copy(alpha = 0.55f),
                start = Offset(padL, flatY),
                end = Offset(w - padR, flatY),
                strokeWidth = 2.4f,
                pathEffect = dash
            )
        } else {
            val firstKf = clipKeyframes.first()
            val lastKf = clipKeyframes.last()
            val firstX = timeToX(firstKf.timeMs, w)
            val firstY = valueToY(property.readFrom(firstKf), h)

            curvePath.moveTo(padL, firstY)
            curvePath.lineTo(firstX, firstY)
            fillPath.moveTo(padL, baseY)
            fillPath.lineTo(padL, firstY)
            fillPath.lineTo(firstX, firstY)

            for (i in 0 until clipKeyframes.lastIndex) {
                val a = clipKeyframes[i]
                val b = clipKeyframes[i + 1]
                val ax = timeToX(a.timeMs, w)
                val bx = timeToX(b.timeMs, w)
                val va = property.readFrom(a)
                val vb = property.readFrom(b)
                val steps = 32
                for (s in 1..steps) {
                    val lt = s / steps.toFloat()
                    val et = KeyframeCurveEngine.evaluateSegmentProgress(a, lt)
                    val px = ax + (bx - ax) * lt
                    val py = valueToY(va + (vb - va) * et, h)
                    curvePath.lineTo(px, py)
                    fillPath.lineTo(px, py)
                }
            }

            val lastY = valueToY(property.readFrom(lastKf), h)
            curvePath.lineTo(w - padR, lastY)
            fillPath.lineTo(w - padR, lastY)
            fillPath.lineTo(w - padR, baseY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                    startY = padT,
                    endY = baseY
                )
            )
            drawPath(
                path = curvePath,
                color = accent,
                style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Optional Velocity Bell Curve (instantaneous acceleration d(easedT)/dt)
            if (showVelocityCurve && clipKeyframes.size >= 2) {
                val velHeight = (h - padT - padB) * 0.45f
                for (i in 0 until clipKeyframes.lastIndex) {
                    val a = clipKeyframes[i]
                    val b = clipKeyframes[i + 1]
                    val ax = timeToX(a.timeMs, w)
                    val bx = timeToX(b.timeMs, w)
                    val velPath = Path()
                    val steps = 24
                    for (s in 0..steps) {
                        val lt = s / steps.toFloat()
                        val vNorm = KeyframeCurveEngine.evaluateSegmentVelocity(a, lt)
                        val vx = ax + (bx - ax) * lt
                        val vy = baseY - vNorm * velHeight
                        if (s == 0) velPath.moveTo(vx, vy) else velPath.lineTo(vx, vy)
                    }
                    drawPath(
                        path = velPath,
                        color = StudioAmber.copy(alpha = 0.55f),
                        style = Stroke(
                            width = 1.6f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
                        )
                    )
                }
            }
        }

        // Draw Interactive Bezier Tangent Handles for Active Segment
        if (activeSegment != null && activeSegment.first.easingPreset != "HOLD") {
            val (a, b) = activeSegment
            val ax = timeToX(a.timeMs, w)
            val ay = valueToY(property.readFrom(a), h)
            val bx = timeToX(b.timeMs, w)
            val by = valueToY(property.readFrom(b), h)
            val dx = (bx - ax).coerceAtLeast(12f)
            val dy = by - ay
            val dyEff = if (abs(dy) < 16f) -40f else dy

            val p1 = Offset(ax + dx * a.bezierX1.toFloat(), (ay + dyEff * a.bezierY1.toFloat()).coerceIn(10f, h - 10f))
            val p2 = Offset(ax + dx * a.bezierX2.toFloat(), (ay + dyEff * a.bezierY2.toFloat()).coerceIn(10f, h - 10f))

            // Tangent arms
            drawLine(NeonCyan.copy(alpha = 0.72f), Offset(ax, ay), p1, strokeWidth = 1.8f)
            drawLine(NeonMagenta.copy(alpha = 0.72f), Offset(bx, by), p2, strokeWidth = 1.8f)

            // P1 Handle
            drawCircle(NeonCyan.copy(alpha = 0.25f), radius = 15f, center = p1)
            drawCircle(ObsidianVoid, radius = 8f, center = p1)
            drawCircle(NeonCyan, radius = 8f, center = p1, style = Stroke(width = 2.6f))

            // P2 Handle
            drawCircle(NeonMagenta.copy(alpha = 0.25f), radius = 15f, center = p2)
            drawCircle(ObsidianVoid, radius = 8f, center = p2)
            drawCircle(NeonMagenta, radius = 8f, center = p2, style = Stroke(width = 2.6f))
        }

        // Live Playhead Vertical Scanner Line + Value Bead
        val phX = timeToX(playheadMs, w)
        val liveVal = KeyframeCurveEngine.evaluatePropertyAt(clipKeyframes, property, playheadMs, fallbackValue)
        val phY = valueToY(liveVal, h)
        drawLine(
            color = InkPrimary.copy(alpha = 0.65f),
            start = Offset(phX, padT - 6f),
            end = Offset(phX, h - padB + 4f),
            strokeWidth = 1.5f
        )
        drawCircle(accent.copy(alpha = 0.35f), radius = 9f, center = Offset(phX, phY))
        drawCircle(InkPrimary, radius = 4f, center = Offset(phX, phY))

        // Keyframe Diamond Nodes
        clipKeyframes.forEach { kf ->
            val kx = timeToX(kf.timeMs, w)
            val ky = valueToY(property.readFrom(kf), h)
            val isSel = kf.keyframeId == activeKf?.keyframeId
            val d = if (isSel) 10.5f else 8f
            val diamond = Path().apply {
                moveTo(kx, ky - d)
                lineTo(kx + d, ky)
                lineTo(kx, ky + d)
                lineTo(kx - d, ky)
                close()
            }
            if (isSel) {
                drawCircle(StudioAmber.copy(alpha = 0.28f), radius = 18f, center = Offset(kx, ky))
            }
            drawPath(diamond, color = if (isSel) StudioAmber else accent)
            drawPath(diamond, color = InkPrimary, style = Stroke(width = if (isSel) 2.2f else 1.5f))
        }
    }
}

@Composable
private fun InteractiveBezierFocusPad(
    property: KeyframeProperty,
    activeSegment: Pair<KeyframePoint, KeyframePoint>?,
    onUpdateBezier: (segStartId: String, x1: Float, y1: Float, x2: Float, y2: Float) -> Unit
) {
    val latestSeg by rememberUpdatedState(activeSegment)
    var activeHandle by remember { mutableStateOf(0) } // 1 = P1, 2 = P2

    val infinite = rememberInfiniteTransition(label = "bezier_bead")
    val animT by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "bead_t"
    )

    if (activeSegment == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Add at least 2 keyframes (or tap Auto Curve) to sculpt Bezier easing handles",
                fontSize = 11.sp,
                color = InkMuted
            )
        }
        return
    }

    val startKf = activeSegment.first
    val x1 = startKf.bezierX1.toFloat()
    val y1 = startKf.bezierY1.toFloat()
    val x2 = startKf.bezierX2.toFloat()
    val y2 = startKf.bezierY2.toFloat()
    val isHold = startKf.easingPreset == "HOLD"

    val padX = 48f
    val padTop = 36f
    val padBot = 28f

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startPos ->
                        val seg = latestSeg?.first ?: return@detectDragGestures
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val boxW = (w - padX * 2f).coerceAtLeast(1f)
                        val boxH = (h - padTop - padBot).coerceAtLeast(1f)
                        fun mapPt(nx: Float, ny: Float): Offset {
                            val mx = padX + nx * boxW
                            val normY = (ny + 0.35f) / 1.7f // displays [-0.35 .. +1.35] smoothly
                            val my = padTop + (1f - normY) * boxH
                            return Offset(mx, my)
                        }
                        val p1 = mapPt(seg.bezierX1.toFloat(), seg.bezierY1.toFloat())
                        val p2 = mapPt(seg.bezierX2.toFloat(), seg.bezierY2.toFloat())
                        val d1 = hypot(startPos.x - p1.x, startPos.y - p1.y)
                        val d2 = hypot(startPos.x - p2.x, startPos.y - p2.y)
                        activeHandle = if (d1 <= d2) 1 else 2
                    },
                    onDragEnd = { activeHandle = 0 },
                    onDragCancel = { activeHandle = 0 },
                    onDrag = { change, _ ->
                        change.consume()
                        val seg = latestSeg?.first ?: return@detectDragGestures
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val boxW = (w - padX * 2f).coerceAtLeast(1f)
                        val boxH = (h - padTop - padBot).coerceAtLeast(1f)
                        val nx = ((change.position.x - padX) / boxW).coerceIn(0f, 1f)
                        val normY = 1f - ((change.position.y - padTop) / boxH)
                        val ny = (normY * 1.7f - 0.35f).coerceIn(-0.65f, 1.65f)
                        if (activeHandle == 1) {
                            onUpdateBezier(seg.keyframeId, nx, ny, seg.bezierX2.toFloat(), seg.bezierY2.toFloat())
                        } else if (activeHandle == 2) {
                            onUpdateBezier(seg.keyframeId, seg.bezierX1.toFloat(), seg.bezierY1.toFloat(), nx, ny)
                        }
                    }
                )
            }
            .testTag("kf_bezier_pad_canvas")
    ) {
        val w = size.width
        val h = size.height
        val boxW = (w - padX * 2f).coerceAtLeast(1f)
        val boxH = (h - padTop - padBot).coerceAtLeast(1f)

        fun mapPt(nx: Float, ny: Float): Offset {
            val mx = padX + nx * boxW
            val normY = (ny + 0.35f) / 1.7f
            val my = padTop + (1f - normY) * boxH
            return Offset(mx, my)
        }

        val p0 = mapPt(0f, 0f)
        val p3 = mapPt(1f, 1f)
        val p1 = mapPt(x1, y1)
        val p2 = mapPt(x2, y2)

        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        // Unit square bounds (0..1) inside overshoot headroom
        drawLine(ObsidianOutline.copy(alpha = 0.55f), mapPt(0f, 1f), mapPt(1f, 1f), strokeWidth = 1f, pathEffect = dash)
        drawLine(ObsidianOutline.copy(alpha = 0.55f), mapPt(0f, 0f), mapPt(1f, 0f), strokeWidth = 1f, pathEffect = dash)
        drawLine(ObsidianOutline.copy(alpha = 0.4f), p0, p3, strokeWidth = 1f, pathEffect = dash)

        // Exact Bezier Curve Path
        val path = Path().apply {
            moveTo(p0.x, p0.y)
            val steps = 48
            for (s in 1..steps) {
                val t = s / steps.toFloat()
                val ey = KeyframeCurveEngine.evaluateCubicBezier(t, x1, y1, x2, y2, isHold)
                val pt = mapPt(t, ey)
                lineTo(pt.x, pt.y)
            }
        }
        drawPath(path, color = property.accentColor, style = Stroke(width = 3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Live animated preview bead moving at eased velocity
        val easedBeadY = KeyframeCurveEngine.evaluateCubicBezier(animT, x1, y1, x2, y2, isHold)
        val beadPt = mapPt(animT, easedBeadY)
        drawCircle(property.accentColor.copy(alpha = 0.32f), radius = 12f, center = beadPt)
        drawCircle(InkPrimary, radius = 4.5f, center = beadPt)

        // Tangent lines & large draggable P1/P2 handles
        if (!isHold) {
            drawLine(NeonCyan.copy(alpha = 0.8f), p0, p1, strokeWidth = 2f)
            drawLine(NeonMagenta.copy(alpha = 0.8f), p3, p2, strokeWidth = 2f)

            drawCircle(NeonCyan.copy(alpha = 0.28f), radius = 18f, center = p1)
            drawCircle(ObsidianVoid, radius = 9.5f, center = p1)
            drawCircle(NeonCyan, radius = 9.5f, center = p1, style = Stroke(width = 3f))

            drawCircle(NeonMagenta.copy(alpha = 0.28f), radius = 18f, center = p2)
            drawCircle(ObsidianVoid, radius = 9.5f, center = p2)
            drawCircle(NeonMagenta, radius = 9.5f, center = p2, style = Stroke(width = 3f))
        }

        // Endpoints P0 & P3
        drawCircle(StudioAmber, radius = 6f, center = p0)
        drawCircle(StudioAmber, radius = 6f, center = p3)
    }
}

@Composable
private fun EasingPresetCard(
    preset: EasingCurvePreset,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else ObsidianElevated)
            .border(
                width = if (selected) 1.4.dp else 0.7.dp,
                color = if (selected) accent else ObsidianOutline,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("kf_preset_${preset.id.lowercase()}")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
        ) {
            val pad = 4f
            val bw = (size.width - pad * 2f).coerceAtLeast(1f)
            val bh = (size.height - pad * 2f).coerceAtLeast(1f)
            fun pt(nx: Float, ny: Float): Offset {
                val normY = (ny + 0.35f) / 1.7f
                return Offset(pad + nx * bw, pad + (1f - normY) * bh)
            }
            val path = Path().apply {
                val start = pt(0f, 0f)
                moveTo(start.x, start.y)
                for (i in 1..20) {
                    val t = i / 20f
                    val ey = KeyframeCurveEngine.evaluateCubicBezier(t, preset.x1, preset.y1, preset.x2, preset.y2, preset.isHold)
                    val p = pt(t, ey)
                    lineTo(p.x, p.y)
                }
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
            color = if (selected) InkPrimary else InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
