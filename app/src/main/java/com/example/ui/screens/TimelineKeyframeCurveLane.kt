package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.KeyframePoint
import com.example.data.model.TimelineClip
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
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import kotlin.math.abs
import kotlin.math.hypot

private val timelineQuickEasingIds = listOf(
    "LINEAR",
    "EASE_IN",
    "EASE_OUT",
    "EASE_IN_OUT",
    "EASE_OUT_EXPO",
    "OVERSHOOT",
    "HOLD"
)

private sealed interface InlineLaneDragTarget {
    data class KeyframeNode(val keyframeId: String) : InlineLaneDragTarget
    data class BezierP1(val segmentStartId: String) : InlineLaneDragTarget
    data class BezierP2(val segmentStartId: String) : InlineLaneDragTarget
}

/**
 * Compact precision control bar rendered directly above the timeline tracks when
 * the inline Keyframe Animation Curve Editor is expanded.
 */
@Composable
internal fun TimelineCurveControlStrip(
    selectedClip: TimelineClip?,
    clipKeyframes: List<KeyframePoint>,
    playheadMs: Long,
    activeProperty: KeyframeProperty,
    selectedKeyframeId: String?,
    onSelectProperty: (KeyframeProperty) -> Unit,
    onToggleKeyframeAtPlayhead: () -> Unit,
    onNudgeValue: (Int) -> Unit,
    onApplyEasingPreset: (EasingCurvePreset) -> Unit,
    onAutoCreateCurve: () -> Unit,
    onOpenFullCurveSheet: () -> Unit
) {
    val activeKf = remember(clipKeyframes, selectedKeyframeId, playheadMs) {
        clipKeyframes.firstOrNull { it.keyframeId == selectedKeyframeId }
            ?: clipKeyframes.firstOrNull { abs(it.timeMs - playheadMs) <= 220L }
            ?: clipKeyframes.lastOrNull { it.timeMs <= playheadMs }
            ?: clipKeyframes.firstOrNull()
    }
    val activeSegmentStart = remember(clipKeyframes, activeKf, playheadMs) {
        if (clipKeyframes.size < 2) null
        else {
            val idx = activeKf?.let { k -> clipKeyframes.indexOfFirst { it.keyframeId == k.keyframeId } } ?: -1
            when {
                idx in 0 until clipKeyframes.lastIndex -> clipKeyframes[idx]
                idx == clipKeyframes.lastIndex -> clipKeyframes[clipKeyframes.lastIndex - 1]
                else -> {
                    val seg = (0 until clipKeyframes.lastIndex).firstOrNull {
                        playheadMs in clipKeyframes[it].timeMs..clipKeyframes[it + 1].timeMs
                    } ?: 0
                    clipKeyframes[seg]
                }
            }
        }
    }
    val isPlayheadOnKf = remember(clipKeyframes, playheadMs) {
        clipKeyframes.any { abs(it.timeMs - playheadMs) <= 180L }
    }
    val liveVal = remember(clipKeyframes, activeProperty, playheadMs, selectedClip) {
        KeyframeCurveEngine.evaluatePropertyAt(
            sortedClipKeyframes = clipKeyframes,
            property = activeProperty,
            timeMs = playheadMs,
            fallback = activeProperty.readFromClip(selectedClip)
        )
    }
    val quickPresets = remember {
        timelineQuickEasingIds.mapNotNull { KeyframeCurveEngine.findPreset(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0E1018))
            .border(0.5.dp, ObsidianOutlineSubtle)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Row 1: Property Channels + Live Precision Value + Fine -/+ Stepper + KF Toggle + Expand
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(KeyframeProperty.entries) { prop ->
                    val selected = prop == activeProperty
                    val isAnimated = remember(clipKeyframes, prop) {
                        if (clipKeyframes.size < 2) false
                        else {
                            val first = prop.readFrom(clipKeyframes.first())
                            clipKeyframes.any { abs(prop.readFrom(it) - first) > 0.005f }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) prop.accentColor.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                            .border(
                                width = if (selected) 1.dp else 0.5.dp,
                                color = if (selected) prop.accentColor else ObsidianOutlineSubtle,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onSelectProperty(prop) }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                            .testTag("timeline_curve_prop_${prop.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (isAnimated || selected) prop.accentColor else InkMuted.copy(alpha = 0.45f))
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = prop.shortLabel,
                            fontSize = 9.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) InkPrimary else InkSecondary
                        )
                    }
                }
            }

            // Live precision stepper (- | value | +)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianElevated)
                    .border(0.6.dp, ObsidianOutline, RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 22.dp, height = 22.dp)
                        .clickable { onNudgeValue(-1) }
                        .testTag("timeline_kf_step_minus"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease value", tint = InkPrimary, modifier = Modifier.size(12.dp))
                }
                Text(
                    text = activeProperty.formatValue(liveVal),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = activeProperty.accentColor,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Box(
                    modifier = Modifier
                        .size(width = 22.dp, height = 22.dp)
                        .clickable { onNudgeValue(1) }
                        .testTag("timeline_kf_step_plus"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase value", tint = InkPrimary, modifier = Modifier.size(12.dp))
                }
            }

            // Add/Remove Keyframe diamond at playhead
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isPlayheadOnKf) StudioAmber.copy(alpha = 0.28f) else ObsidianElevated)
                    .border(0.7.dp, if (isPlayheadOnKf) StudioAmber else ObsidianOutline, RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleKeyframeAtPlayhead)
                    .testTag("timeline_kf_toggle_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Diamond,
                    contentDescription = if (isPlayheadOnKf) "Remove keyframe" else "Add keyframe",
                    tint = if (isPlayheadOnKf) StudioAmber else InkPrimary,
                    modifier = Modifier.size(12.dp)
                )
            }

            // Open Full Bezier Sheet
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(NeonCyan.copy(alpha = 0.14f))
                    .clickable(onClick = onOpenFullCurveSheet)
                    .testTag("timeline_open_full_curves_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.OpenInFull, contentDescription = "Open full curve editor", tint = NeonCyan, modifier = Modifier.size(12.dp))
            }
        }

        // Row 2: 1-Tap Ease-In / Ease-Out Presets with Mini Spline Previews + Auto Curve
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(activeProperty.accentColor.copy(alpha = 0.18f))
                        .border(0.8.dp, activeProperty.accentColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onAutoCreateCurve)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("timeline_auto_curve_btn")
                ) {
                    Text(
                        text = "+ Animate ${activeProperty.shortLabel}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                }
            }
            items(quickPresets, key = { it.id }) { preset ->
                val isSelected = activeSegmentStart?.easingPreset == preset.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) activeProperty.accentColor.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                        .border(
                            width = if (isSelected) 1.dp else 0.5.dp,
                            color = if (isSelected) activeProperty.accentColor else ObsidianOutlineSubtle,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable { onApplyEasingPreset(preset) }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag("timeline_ease_${preset.id.lowercase()}")
                ) {
                    MiniSplineIcon(
                        preset = preset,
                        color = if (isSelected) activeProperty.accentColor else InkSecondary
                    )
                    Text(
                        text = preset.name,
                        fontSize = 9.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) InkPrimary else InkSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniSplineIcon(preset: EasingCurvePreset, color: Color) {
    Canvas(modifier = Modifier.size(width = 14.dp, height = 11.dp)) {
        val pad = 1.5f
        val w = size.width - pad * 2f
        val h = size.height - pad * 2f
        val path = Path().apply {
            moveTo(pad, pad + h)
            val steps = 12
            for (i in 1..steps) {
                val t = i / steps.toFloat()
                val ey = KeyframeCurveEngine.evaluateCubicBezier(t, preset.x1, preset.y1, preset.x2, preset.y2, preset.isHold)
                    .coerceIn(-0.15f, 1.15f)
                val py = (pad + (1f - ey) * h).coerceIn(1f, size.height - 1f)
                lineTo(pad + t * w, py)
            }
        }
        drawPath(path, color = color, style = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * 1:1 Time-Aligned Inline Keyframe Animation Curve Track sitting directly under V1 on the timeline.
 * Supports direct dragging of keyframe diamonds (time & value), direct Bezier P1/P2 tangent handle
 * sculpting, ghost curves for secondary animated properties, and double-tap to insert keyframes.
 */
@Composable
internal fun TimelineInlineCurveTrack(
    selectedClip: TimelineClip?,
    clipKeyframes: List<KeyframePoint>,
    totalDurationMs: Long,
    trackWidthDp: Dp,
    playheadMs: Long,
    activeProperty: KeyframeProperty,
    selectedKeyframeId: String?,
    onSelectKeyframe: (KeyframePoint) -> Unit,
    onAddKeyframeAt: (timeMs: Long, value: Float) -> Unit,
    onDragKeyframe: (kfId: String, newTimeMs: Long, newValue: Float) -> Unit,
    onDragBezier: (segStartId: String, x1: Float, y1: Float, x2: Float, y2: Float) -> Unit
) {
    val latestKfs by rememberUpdatedState(clipKeyframes)
    val latestProp by rememberUpdatedState(activeProperty)
    val latestTotalDur by rememberUpdatedState(totalDurationMs.coerceAtLeast(1000L))
    val latestClip by rememberUpdatedState(selectedClip)

    val activeKf = remember(clipKeyframes, selectedKeyframeId, playheadMs) {
        clipKeyframes.firstOrNull { it.keyframeId == selectedKeyframeId }
            ?: clipKeyframes.firstOrNull { abs(it.timeMs - playheadMs) <= 220L }
            ?: clipKeyframes.lastOrNull { it.timeMs <= playheadMs }
            ?: clipKeyframes.firstOrNull()
    }
    val activeSegment: Pair<KeyframePoint, KeyframePoint>? = remember(clipKeyframes, activeKf, playheadMs) {
        if (clipKeyframes.size < 2) null
        else {
            val idx = activeKf?.let { k -> clipKeyframes.indexOfFirst { it.keyframeId == k.keyframeId } } ?: -1
            when {
                idx in 0 until clipKeyframes.lastIndex -> clipKeyframes[idx] to clipKeyframes[idx + 1]
                idx == clipKeyframes.lastIndex -> clipKeyframes[clipKeyframes.lastIndex - 1] to clipKeyframes[clipKeyframes.lastIndex]
                else -> {
                    val seg = (0 until clipKeyframes.lastIndex).firstOrNull {
                        playheadMs in clipKeyframes[it].timeMs..clipKeyframes[it + 1].timeMs
                    } ?: 0
                    clipKeyframes[seg] to clipKeyframes[seg + 1]
                }
            }
        }
    }
    val latestSeg by rememberUpdatedState(activeSegment)

    val padV = 16f

    fun timeToX(timeMs: Long, width: Float): Float {
        val frac = (timeMs.toFloat() / latestTotalDur.toFloat()).coerceIn(0f, 1f)
        return frac * width
    }

    fun xToTime(x: Float, width: Float): Long {
        val frac = (x / width.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val raw = (frac * latestTotalDur).toLong()
        val clip = latestClip
        return if (clip != null) raw.coerceIn(clip.startMs, clip.endMs) else raw.coerceIn(0L, latestTotalDur)
    }

    fun valueToY(value: Float, height: Float): Float {
        val norm = latestProp.normalize(value)
        val usable = (height - padV * 2f).coerceAtLeast(1f)
        return (padV + (1f - norm) * usable).coerceIn(5f, height - 5f)
    }

    fun yToValue(y: Float, height: Float): Float {
        val usable = (height - padV * 2f).coerceAtLeast(1f)
        val norm = (1f - (y - padV) / usable).coerceIn(0f, 1f)
        return latestProp.denormalize(norm)
    }

    Box(
        modifier = Modifier
            .width(trackWidthDp)
            .height(104.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF101320), Color(0xFF0A0B12))
                )
            )
            .border(1.dp, activeProperty.accentColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .testTag("timeline_inline_curve_track")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(selectedClip?.clipId, activeProperty) {
                    detectTapGestures(
                        onTap = { offset ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val hit = latestKfs.minByOrNull { kf ->
                                hypot(offset.x - timeToX(kf.timeMs, w), offset.y - valueToY(latestProp.readFrom(kf), h))
                            }
                            if (hit != null) {
                                val dist = hypot(offset.x - timeToX(hit.timeMs, w), offset.y - valueToY(latestProp.readFrom(hit), h))
                                if (dist <= 44f) {
                                    onSelectKeyframe(hit)
                                }
                            }
                        },
                        onDoubleTap = { offset ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            onAddKeyframeAt(xToTime(offset.x, w), yToValue(offset.y, h))
                        }
                    )
                }
                .pointerInput(selectedClip?.clipId, activeProperty) {
                    // Selective drag handler: only claims drags starting near a Bezier handle or Keyframe node
                    // so empty-space horizontal swipes scroll the timeline effortlessly!
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val startPos = down.position

                        var target: InlineLaneDragTarget? = null
                        val seg = latestSeg
                        if (seg != null && seg.first.easingPreset != "HOLD") {
                            val (a, b) = seg
                            val ax = timeToX(a.timeMs, w)
                            val ay = valueToY(latestProp.readFrom(a), h)
                            val bx = timeToX(b.timeMs, w)
                            val by = valueToY(latestProp.readFrom(b), h)
                            val dx = (bx - ax).coerceAtLeast(14f)
                            val dy = by - ay
                            val dyEff = if (abs(dy) < 14f) -32f else dy
                            val p1 = Offset(ax + dx * a.bezierX1.toFloat(), (ay + dyEff * a.bezierY1.toFloat()).coerceIn(8f, h - 8f))
                            val p2 = Offset(ax + dx * a.bezierX2.toFloat(), (ay + dyEff * a.bezierY2.toFloat()).coerceIn(8f, h - 8f))
                            val d1 = hypot(startPos.x - p1.x, startPos.y - p1.y)
                            val d2 = hypot(startPos.x - p2.x, startPos.y - p2.y)
                            if (d1 <= 46f && d1 <= d2) {
                                target = InlineLaneDragTarget.BezierP1(a.keyframeId)
                            } else if (d2 <= 46f) {
                                target = InlineLaneDragTarget.BezierP2(a.keyframeId)
                            }
                        }

                        if (target == null) {
                            val hitKf = latestKfs.minByOrNull { kf ->
                                hypot(startPos.x - timeToX(kf.timeMs, w), startPos.y - valueToY(latestProp.readFrom(kf), h))
                            }
                            if (hitKf != null) {
                                val dist = hypot(startPos.x - timeToX(hitKf.timeMs, w), startPos.y - valueToY(latestProp.readFrom(hitKf), h))
                                if (dist <= 46f) {
                                    target = InlineLaneDragTarget.KeyframeNode(hitKf.keyframeId)
                                    onSelectKeyframe(hitKf)
                                }
                            }
                        }

                        if (target != null) {
                            down.consume()
                            drag(down.id) { change ->
                                if (change.positionChange() != Offset.Zero) {
                                    change.consume()
                                }
                                val pos = change.position
                                when (val t = target) {
                                    is InlineLaneDragTarget.KeyframeNode -> {
                                        onDragKeyframe(t.keyframeId, xToTime(pos.x, w), yToValue(pos.y, h))
                                    }
                                    is InlineLaneDragTarget.BezierP1, is InlineLaneDragTarget.BezierP2 -> {
                                        val s = latestSeg ?: return@drag
                                        val (a, b) = s
                                        val ax = timeToX(a.timeMs, w)
                                        val ay = valueToY(latestProp.readFrom(a), h)
                                        val bx = timeToX(b.timeMs, w)
                                        val by = valueToY(latestProp.readFrom(b), h)
                                        val dx = (bx - ax).coerceAtLeast(14f)
                                        val dy = by - ay
                                        val dyEff = if (abs(dy) < 14f) -32f else dy
                                        val nx = ((pos.x - ax) / dx).coerceIn(0f, 1f)
                                        val ny = ((pos.y - ay) / dyEff).coerceIn(-0.6f, 1.6f)
                                        if (t is InlineLaneDragTarget.BezierP1) {
                                            onDragBezier(a.keyframeId, nx, ny, a.bezierX2.toFloat(), a.bezierY2.toFloat())
                                        } else {
                                            onDragBezier(a.keyframeId, a.bezierX1.toFloat(), a.bezierY1.toFloat(), nx, ny)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val accent = activeProperty.accentColor
            val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))

            // Highlight selected clip's active time span
            selectedClip?.let { clip ->
                val sx = timeToX(clip.startMs, w)
                val ex = timeToX(clip.endMs, w)
                drawRect(
                    color = accent.copy(alpha = 0.06f),
                    topLeft = Offset(sx, 0f),
                    size = Size((ex - sx).coerceAtLeast(2f), h)
                )
            }

            // Reference horizontal grid (Top, Default/Mid, Bottom)
            for (r in 0..2) {
                val gy = padV + (h - padV * 2f) * (r / 2f)
                drawLine(
                    color = if (r == 1) InkMuted.copy(alpha = 0.28f) else ObsidianOutline.copy(alpha = 0.30f),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = if (r == 1) 1.1f else 0.7f,
                    pathEffect = if (r == 1) dash else null
                )
            }

            // Secondary Ghost Curves for other animated properties (full motion choreography view)
            if (clipKeyframes.size >= 2) {
                KeyframeProperty.entries.forEach { otherProp ->
                    if (otherProp != activeProperty) {
                        val firstVal = otherProp.readFrom(clipKeyframes.first())
                        val isAnimated = clipKeyframes.any { abs(otherProp.readFrom(it) - firstVal) > 0.005f }
                        if (isAnimated) {
                            val ghostPath = Path()
                            val usableH = (h - padV * 2f).coerceAtLeast(1f)
                            fun ghostY(v: Float): Float = (padV + (1f - otherProp.normalize(v)) * usableH).coerceIn(5f, h - 5f)
                            val fx = timeToX(clipKeyframes.first().timeMs, w)
                            val fy = ghostY(firstVal)
                            ghostPath.moveTo(fx, fy)
                            for (i in 0 until clipKeyframes.lastIndex) {
                                val a = clipKeyframes[i]
                                val b = clipKeyframes[i + 1]
                                val ax = timeToX(a.timeMs, w)
                                val bx = timeToX(b.timeMs, w)
                                val va = otherProp.readFrom(a)
                                val vb = otherProp.readFrom(b)
                                for (s in 1..16) {
                                    val lt = s / 16f
                                    val et = KeyframeCurveEngine.evaluateSegmentProgress(a, lt)
                                    ghostPath.lineTo(ax + (bx - ax) * lt, ghostY(va + (vb - va) * et))
                                }
                            }
                            drawPath(
                                path = ghostPath,
                                color = otherProp.accentColor.copy(alpha = 0.28f),
                                style = Stroke(width = 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
                            )
                        }
                    }
                }
            }

            // Active Property Evaluated Cubic-Bezier Spline + Area Fill
            val fallbackVal = activeProperty.readFromClip(selectedClip)
            if (clipKeyframes.isEmpty()) {
                val flatY = valueToY(fallbackVal, h)
                drawLine(
                    color = accent.copy(alpha = 0.55f),
                    start = Offset(0f, flatY),
                    end = Offset(w, flatY),
                    strokeWidth = 2.0f,
                    pathEffect = dash
                )
            } else {
                val curvePath = Path()
                val fillPath = Path()
                val baseY = h - padV
                val firstKf = clipKeyframes.first()
                val lastKf = clipKeyframes.last()
                val firstX = timeToX(firstKf.timeMs, w)
                val firstY = valueToY(activeProperty.readFrom(firstKf), h)

                curvePath.moveTo(0f, firstY)
                curvePath.lineTo(firstX, firstY)
                fillPath.moveTo(0f, baseY)
                fillPath.lineTo(0f, firstY)
                fillPath.lineTo(firstX, firstY)

                for (i in 0 until clipKeyframes.lastIndex) {
                    val a = clipKeyframes[i]
                    val b = clipKeyframes[i + 1]
                    val ax = timeToX(a.timeMs, w)
                    val bx = timeToX(b.timeMs, w)
                    val va = activeProperty.readFrom(a)
                    val vb = activeProperty.readFrom(b)
                    val steps = 28
                    for (s in 1..steps) {
                        val lt = s / steps.toFloat()
                        val et = KeyframeCurveEngine.evaluateSegmentProgress(a, lt)
                        val px = ax + (bx - ax) * lt
                        val py = valueToY(va + (vb - va) * et, h)
                        curvePath.lineTo(px, py)
                        fillPath.lineTo(px, py)
                    }
                }

                val lastY = valueToY(activeProperty.readFrom(lastKf), h)
                curvePath.lineTo(w, lastY)
                fillPath.lineTo(w, lastY)
                fillPath.lineTo(w, baseY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.25f), Color.Transparent),
                        startY = padV,
                        endY = baseY
                    )
                )
                drawPath(
                    path = curvePath,
                    color = accent,
                    style = Stroke(width = 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Draggable Bezier Tangent Handles (P1 Ease-Out Cyan, P2 Ease-In Magenta)
            if (activeSegment != null && activeSegment.first.easingPreset != "HOLD") {
                val (a, b) = activeSegment
                val ax = timeToX(a.timeMs, w)
                val ay = valueToY(activeProperty.readFrom(a), h)
                val bx = timeToX(b.timeMs, w)
                val by = valueToY(activeProperty.readFrom(b), h)
                val dx = (bx - ax).coerceAtLeast(14f)
                val dy = by - ay
                val dyEff = if (abs(dy) < 14f) -32f else dy

                val p1 = Offset(ax + dx * a.bezierX1.toFloat(), (ay + dyEff * a.bezierY1.toFloat()).coerceIn(8f, h - 8f))
                val p2 = Offset(ax + dx * a.bezierX2.toFloat(), (ay + dyEff * a.bezierY2.toFloat()).coerceIn(8f, h - 8f))

                drawLine(NeonCyan.copy(alpha = 0.8f), Offset(ax, ay), p1, strokeWidth = 1.6f)
                drawLine(NeonMagenta.copy(alpha = 0.8f), Offset(bx, by), p2, strokeWidth = 1.6f)

                drawCircle(NeonCyan.copy(alpha = 0.25f), radius = 12f, center = p1)
                drawCircle(ObsidianVoid, radius = 6.5f, center = p1)
                drawCircle(NeonCyan, radius = 6.5f, center = p1, style = Stroke(width = 2.2f))

                drawCircle(NeonMagenta.copy(alpha = 0.25f), radius = 12f, center = p2)
                drawCircle(ObsidianVoid, radius = 6.5f, center = p2)
                drawCircle(NeonMagenta, radius = 6.5f, center = p2, style = Stroke(width = 2.2f))
            }

            // Draggable Keyframe Diamonds
            clipKeyframes.forEach { kf ->
                val kx = timeToX(kf.timeMs, w)
                val ky = valueToY(activeProperty.readFrom(kf), h)
                val isSel = kf.keyframeId == activeKf?.keyframeId
                val d = if (isSel) 9.5f else 7.2f
                val diamond = Path().apply {
                    moveTo(kx, ky - d)
                    lineTo(kx + d, ky)
                    lineTo(kx, ky + d)
                    lineTo(kx - d, ky)
                    close()
                }
                if (isSel) {
                    drawCircle(StudioAmber.copy(alpha = 0.28f), radius = 16f, center = Offset(kx, ky))
                }
                drawPath(diamond, color = if (isSel) StudioAmber else accent)
                drawPath(diamond, color = InkPrimary, style = Stroke(width = if (isSel) 2.0f else 1.4f))
            }

            // Live evaluated bead at playhead intersection
            val phX = timeToX(playheadMs, w)
            val liveVal = KeyframeCurveEngine.evaluatePropertyAt(clipKeyframes, activeProperty, playheadMs, fallbackVal)
            val phY = valueToY(liveVal, h)
            drawCircle(accent.copy(alpha = 0.35f), radius = 7.5f, center = Offset(phX, phY))
            drawCircle(InkPrimary, radius = 3.2f, center = Offset(phX, phY))
        }

        // Subtle hint badge when empty
        if (clipKeyframes.isEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(ObsidianVoid.copy(alpha = 0.72f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Double-tap curve lane or tap + Animate ${activeProperty.shortLabel} to add ease-in / ease-out keyframes",
                    fontSize = 8.5.sp,
                    color = InkSecondary
                )
            }
        }
    }
}
