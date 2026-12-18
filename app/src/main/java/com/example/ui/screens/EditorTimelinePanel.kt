package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.roundToLong
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.KeyframePoint
import com.example.data.model.StudioCatalog
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.DetectedSceneCut
import com.example.engine.EasingCurvePreset
import com.example.engine.KeyframeCurveEngine
import com.example.engine.KeyframeProperty
import com.example.engine.SpeedRampEngine
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.SubtitleFonts
import com.example.ui.theme.TrackAudioBg
import com.example.ui.theme.TrackCaptionBg
import com.example.ui.theme.TrackFxBg
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun EditorTimelinePanel(
    project: VideoProject,
    selectedClipId: String?,
    selectedCaptionId: String? = null,
    playheadMs: Long,
    playing: Boolean,
    zoom: Float,
    allMuted: Boolean,
    audioWaveformPeaks: List<Float> = emptyList(),
    audioBpm: Int = 124,
    eqPresetId: String = "FLAT",
    hidePipLayer: Boolean = false,
    hideCaptionsLayer: Boolean = false,
    hideFxLayer: Boolean = false,
    lockedTracks: Set<String> = emptySet(),
    onSelectClip: (String) -> Unit,
    onSelectCaption: (String, Long) -> Unit = { _, _ -> },
    onTrimStart: (String) -> Unit,
    onTrimClip: (Boolean, Long) -> Unit,
    onTrimFinish: (Boolean) -> Unit,
    onSeek: (Long) -> Unit,
    onZoomChange: (Float) -> Unit = {},
    onToggleMuteAll: () -> Unit,
    onToggleLayerVisibility: (String) -> Unit = {},
    onToggleTrackLock: (String) -> Unit = {},
    onAddMediaClick: () -> Unit,
    onTransitionClick: () -> Unit,
    onOverlayTrackClick: () -> Unit,
    onAddAudioClick: () -> Unit,
    onCaptionsTrackClick: () -> Unit,
    onStickersTrackClick: () -> Unit,
    onFxTrackClick: () -> Unit,
    timelineCurveEditorExpanded: Boolean = false,
    activeCurveProperty: KeyframeProperty = KeyframeProperty.SCALE,
    selectedKeyframeId: String? = null,
    onToggleTimelineCurveEditor: () -> Unit = {},
    onSelectCurveProperty: (KeyframeProperty) -> Unit = {},
    onSelectKeyframe: (KeyframePoint) -> Unit = {},
    onToggleKeyframeAtPlayhead: () -> Unit = {},
    onAddKeyframeAt: (timeMs: Long, value: Float) -> Unit = { _, _ -> },
    onDragKeyframe: (kfId: String, newTimeMs: Long, newValue: Float) -> Unit = { _, _, _ -> },
    onDragKeyframeBezier: (segStartId: String, x1: Float, y1: Float, x2: Float, y2: Float) -> Unit = { _, _, _, _, _ -> },
    onNudgeKeyframeValue: (Int) -> Unit = {},
    onApplyEasingPreset: (EasingCurvePreset) -> Unit = {},
    onAutoCreateCurve: () -> Unit = {},
    onOpenFullCurveSheet: () -> Unit = {},
    detectedSceneCuts: List<DetectedSceneCut> = emptyList(),
    sceneCutTargetClipId: String? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val pxPerSecDp: Dp = (58f * zoom).dp
    val pxPerSecPx = with(density) { pxPerSecDp.toPx() }.coerceAtLeast(1f)
    val totalDurationMs = project.durationMs.coerceAtLeast(3000L)
    val totalSec = totalDurationMs / 1000f
    val trackWidthDp: Dp = (pxPerSecDp * totalSec).coerceAtLeast(180.dp)

    val mainClips = remember(project.clips) { project.clips.filter { it.trackLayer == "MAIN" } }
    val overlayClips = remember(project.clips) { project.clips.filter { it.trackLayer == "OVERLAY" } }
    val captions = remember(project.captions) { project.captions.filter { it.itemType == "CAPTION" } }
    val stickers = remember(project.captions) { project.captions.filter { it.itemType == "STICKER" } }
    val bgmClip = remember(project.clips) { project.clips.firstOrNull { it.trackLayer == "AUDIO" } }
    val selectedClipObj = remember(project.clips, selectedClipId) {
        project.clips.firstOrNull { it.clipId == selectedClipId } ?: mainClips.firstOrNull()
    }
    val selectedClipKeyframes = remember(project.keyframes, selectedClipObj?.clipId) {
        KeyframeCurveEngine.keyframesForClip(project.keyframes, selectedClipObj)
    }

    val onBeatNow = remember(project.beatMarkersMs, playheadMs, project.beatSyncEnabled) {
        project.beatSyncEnabled && project.beatMarkersMs.any { abs(it - playheadMs) <= 125L }
    }
    val mainLocked = "V1" in lockedTracks

    val horizontalScrollState = rememberScrollState()
    val verticalScrollState = rememberScrollState()
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    LaunchedEffect(playheadMs, playing, pxPerSecPx) {
        val targetScrollPx = ((playheadMs / 1000f) * pxPerSecPx).roundToInt()
            .coerceIn(0, horizontalScrollState.maxValue)
        if (!horizontalScrollState.isScrollInProgress && horizontalScrollState.value != targetScrollPx) {
            isProgrammaticScroll = true
            try {
                horizontalScrollState.scrollTo(targetScrollPx)
            } finally {
                isProgrammaticScroll = false
            }
        }
    }

    LaunchedEffect(horizontalScrollState.value, horizontalScrollState.isScrollInProgress) {
        if (!isProgrammaticScroll && horizontalScrollState.isScrollInProgress) {
            val ms = ((horizontalScrollState.value / pxPerSecPx) * 1000f).toLong()
                .coerceIn(0L, totalDurationMs)
            onSeek(ms)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianVoid)
    ) {
        // PRO MULTI-LAYER TIMELINE UTILITY BAR (Beat Snap + Layer Status + Quick Zoom + AI Sub Shortcut)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(Color(0xFF0C0D12))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (onBeatNow) NeonMagenta.copy(alpha = 0.28f) else ObsidianElevated)
                        .border(0.7.dp, if (onBeatNow) NeonMagenta else ObsidianOutlineSubtle, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (onBeatNow) "◆ BEAT SNAP" else "PRO 5-LAYER",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (onBeatNow) NeonMagenta else NeonCyan
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioAmber.copy(alpha = 0.14f))
                        .clickable(onClick = onCaptionsTrackClick)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("timeline_quick_ai_sub_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(10.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("AI Sub", fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold, color = StudioAmber)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (timelineCurveEditorExpanded) activeCurveProperty.accentColor.copy(alpha = 0.24f)
                            else ObsidianElevated
                        )
                        .border(
                            width = 0.7.dp,
                            color = if (timelineCurveEditorExpanded || selectedClipKeyframes.isNotEmpty()) activeCurveProperty.accentColor else ObsidianOutlineSubtle,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable(onClick = onToggleTimelineCurveEditor)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("timeline_curves_toggle_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.AutoGraph,
                            contentDescription = "Toggle keyframe curves on timeline",
                            tint = if (timelineCurveEditorExpanded || selectedClipKeyframes.isNotEmpty()) activeCurveProperty.accentColor else InkSecondary,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (selectedClipKeyframes.isNotEmpty()) "Curves · ${selectedClipKeyframes.size}" else "Curves",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (timelineCurveEditorExpanded || selectedClipKeyframes.isNotEmpty()) activeCurveProperty.accentColor else InkSecondary
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(0.6f to "0.6x", 1.0f to "1x", 2.0f to "2x").forEach { (zVal, label) ->
                    val active = abs(zoom - zVal) < 0.22f
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (active) NeonCyan.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                            .clickable { onZoomChange(zVal) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 8.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) NeonCyan else InkMuted
                        )
                    }
                }
            }
        }

        // INLINE PRECISION KEYFRAME CURVE CONTROLS (Directly on Timeline!)
        AnimatedVisibility(visible = timelineCurveEditorExpanded) {
            TimelineCurveControlStrip(
                selectedClip = selectedClipObj,
                clipKeyframes = selectedClipKeyframes,
                playheadMs = playheadMs,
                activeProperty = activeCurveProperty,
                selectedKeyframeId = selectedKeyframeId,
                onSelectProperty = onSelectCurveProperty,
                onToggleKeyframeAtPlayhead = onToggleKeyframeAtPlayhead,
                onNudgeValue = onNudgeKeyframeValue,
                onApplyEasingPreset = onApplyEasingPreset,
                onAutoCreateCurve = onAutoCreateCurve,
                onOpenFullCurveSheet = onOpenFullCurveSheet
            )
        }

        // MAIN TIMELINE AREA: STICKY LEFT TRACK CONTROL RAIL + HORIZONTAL SCROLLING TRACKS
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val railWidth = 52.dp
            val timelineViewportWidth = (maxWidth - railWidth).coerceAtLeast(120.dp)
            val halfViewport = timelineViewportWidth / 2
            val playheadCenterX = railWidth + halfViewport

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(verticalScrollState)
            ) {
                // 1. STICKY LEFT PRO TRACK CONTROL RAIL (V1, PIP, A1, T1, FX)
                Column(
                    modifier = Modifier
                        .width(railWidth)
                        .background(Color(0xFF0E1016))
                        .padding(top = 4.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Ruler header slot
                    Box(
                        modifier = Modifier.fillMaxWidth().height(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("LAYERS", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = InkMuted)
                    }

                    // V1 Video Track Header (Mute + Lock)
                    TrackHeaderCell(
                        label = "V1",
                        accent = NeonCyan,
                        height = 54.dp,
                        primaryIcon = if (allMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        primaryActive = !allMuted,
                        primaryTag = "timeline_mute_audio_btn",
                        onPrimaryClick = onToggleMuteAll,
                        secondaryIcon = if (mainLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        secondaryActive = !mainLocked,
                        onSecondaryClick = { onToggleTrackLock("V1") }
                    )

                    // Inline Keyframe Animation Curve Track Header (aligned with TimelineInlineCurveTrack)
                    if (timelineCurveEditorExpanded) {
                        TrackHeaderCell(
                            label = activeCurveProperty.shortLabel,
                            accent = activeCurveProperty.accentColor,
                            height = 104.dp,
                            primaryIcon = Icons.Rounded.Diamond,
                            primaryActive = true,
                            primaryTag = "track_ctrl_kf_add",
                            onPrimaryClick = onToggleKeyframeAtPlayhead
                        )
                    }

                    // PIP Overlay Track Header (Visibility Eye)
                    TrackHeaderCell(
                        label = "PIP",
                        accent = NeonMagenta,
                        height = 28.dp,
                        primaryIcon = if (hidePipLayer) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        primaryActive = !hidePipLayer,
                        primaryTag = "track_vis_pip",
                        onPrimaryClick = { onToggleLayerVisibility("PIP") }
                    )

                    // A1 Audio Track Header (Tap opens Audio Studio)
                    TrackHeaderCell(
                        label = "A1",
                        accent = StudioEmerald,
                        height = 38.dp,
                        primaryIcon = if (allMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.Rounded.MusicNote,
                        primaryActive = !allMuted && bgmClip != null,
                        primaryTag = "track_ctrl_audio",
                        onPrimaryClick = onAddAudioClick
                    )

                    // T1 Subtitles & Stickers Track Header (Visibility Eye)
                    TrackHeaderCell(
                        label = "T1",
                        accent = StudioAmber,
                        height = 28.dp,
                        primaryIcon = if (hideCaptionsLayer) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        primaryActive = !hideCaptionsLayer,
                        primaryTag = "track_vis_text",
                        onPrimaryClick = { onToggleLayerVisibility("TEXT") }
                    )

                    // FX & Curves Track Header (Visibility Eye)
                    TrackHeaderCell(
                        label = "FX",
                        accent = NeonViolet,
                        height = 25.dp,
                        primaryIcon = if (hideFxLayer) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        primaryActive = !hideFxLayer,
                        primaryTag = "track_vis_fx",
                        onPrimaryClick = { onToggleLayerVisibility("FX") }
                    )
                }

                // 2. HORIZONTAL SCROLLING MULTI-LAYER TRACKS
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                        .padding(top = 4.dp, bottom = 14.dp)
                ) {
                    Row {
                        Spacer(Modifier.width(halfViewport))

                        Box {
                            // Subtle vertical beat-sync snap guide lines running across all 5 tracks!
                            if (project.beatSyncEnabled && project.beatMarkersMs.isNotEmpty()) {
                                Canvas(
                                    modifier = Modifier
                                        .width(trackWidthDp)
                                        .height(if (timelineCurveEditorExpanded) 326.dp else 216.dp)
                                ) {
                                    val total = totalDurationMs.toFloat()
                                    project.beatMarkersMs.forEach { beatMs ->
                                        val bx = (beatMs / total).coerceIn(0f, 1f) * size.width
                                        drawLine(
                                            color = StudioAmber.copy(alpha = 0.14f),
                                            start = Offset(bx, 18f),
                                            end = Offset(bx, size.height),
                                            strokeWidth = 1f
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                // 1. PRO TIME RULER WITH HALF-SECOND SUB-TICKS + GOLDEN BEAT PINS
                                Box(
                                    modifier = Modifier
                                        .width(trackWidthDp + 44.dp)
                                        .height(18.dp)
                                ) {
                                    Row {
                                        val totalSteps = totalSec.toInt().coerceAtLeast(4)
                                        for (sec in 0..totalSteps) {
                                            Box(
                                                modifier = Modifier
                                                    .width(pxPerSecDp)
                                                    .height(18.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                if (sec % 2 == 0) {
                                                    Text(
                                                        text = "00:%02d".format(sec),
                                                        fontSize = 9.5.sp,
                                                        color = InkMuted,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(1.dp)
                                                            .height(5.dp)
                                                            .background(InkMuted.copy(alpha = 0.55f))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (project.beatSyncEnabled && project.beatMarkersMs.isNotEmpty()) {
                                        Canvas(modifier = Modifier.width(trackWidthDp).height(18.dp)) {
                                            val total = totalDurationMs.toFloat()
                                            project.beatMarkersMs.forEach { beatMs ->
                                                val bx = (beatMs / total).coerceIn(0f, 1f) * size.width
                                                drawCircle(StudioAmber, radius = 2.6f, center = Offset(bx, size.height - 3f))
                                            }
                                        }
                                    }
                                }

                                // 2. V1 MAIN VIDEO FILMSTRIP TRACK + TRANSITION BADGES + [+]
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    var filmstripOffsetDp = halfViewport
                                    mainClips.forEachIndexed { idx, clip ->
                                        val isSelected = clip.clipId == selectedClipId
                                        val clipWidth = (pxPerSecDp * (clip.durationMs / 1000f)).coerceAtLeast(64.dp)
                                        val leftPx = with(density) { filmstripOffsetDp.toPx() }
                                        val rightPx = leftPx + with(density) { clipWidth.toPx() }
                                        val overscanPx = with(density) { 64.dp.toPx() }
                                        val thumbnailsVisible by remember(horizontalScrollState, leftPx, rightPx, overscanPx) {
                                            derivedStateOf {
                                                val from = horizontalScrollState.value
                                                val viewport = horizontalScrollState.viewportSize
                                                viewport > 0 && rightPx >= from - overscanPx &&
                                                    leftPx <= from.toFloat() + viewport + overscanPx
                                            }
                                        }
                                        filmstripOffsetDp += clipWidth + 26.dp // 22dp badge plus horizontal padding
                                        val clipKeyframes = remember(project.keyframes, clip) {
                                            KeyframeCurveEngine.keyframesForClip(project.keyframes, clip)
                                                .filter { it.timeMs in clip.startMs..clip.endMs }
                                        }

                                        val clipSceneCuts = remember(detectedSceneCuts, sceneCutTargetClipId, clip.clipId) {
                                            if (sceneCutTargetClipId == clip.clipId) detectedSceneCuts else emptyList()
                                        }

                                        CapCutFilmstripClip(
                                            clip = clip,
                                            clipKeyframes = clipKeyframes,
                                            sceneCuts = clipSceneCuts,
                                            fallbackCoverRes = StudioCatalog.coverDrawableFor(project.coverPreset),
                                            width = clipWidth,
                                            thumbnailsVisible = thumbnailsVisible,
                                            selected = isSelected,
                                            locked = mainLocked,
                                            pxPerSecPx = pxPerSecPx,
                                            onClick = { onSelectClip(clip.clipId) },
                                            onTrimStart = { onTrimStart(clip.clipId) },
                                            onTrimDeltaMs = onTrimClip,
                                            onTrimFinish = onTrimFinish
                                        )

                                        if (idx < mainClips.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 2.dp)
                                                    .size(22.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (project.activeTransition != "none") NeonCyan else InkPrimary)
                                                    .clickable(onClick = onTransitionClick)
                                                    .testTag("timeline_transition_$idx"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Compare,
                                                    contentDescription = "Transition",
                                                    tint = ObsidianVoid,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.width(10.dp))

                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(InkPrimary)
                                            .clickable(onClick = onAddMediaClick)
                                            .testTag("timeline_add_media_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add clip",
                                            tint = ObsidianVoid,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                // 2B. INLINE 1:1 TIME-ALIGNED KEYFRAME ANIMATION CURVE EDITOR LANE
                                if (timelineCurveEditorExpanded) {
                                    TimelineInlineCurveTrack(
                                        selectedClip = selectedClipObj,
                                        clipKeyframes = selectedClipKeyframes,
                                        totalDurationMs = totalDurationMs,
                                        trackWidthDp = trackWidthDp,
                                        playheadMs = playheadMs,
                                        activeProperty = activeCurveProperty,
                                        selectedKeyframeId = selectedKeyframeId,
                                        onSelectKeyframe = onSelectKeyframe,
                                        onAddKeyframeAt = onAddKeyframeAt,
                                        onDragKeyframe = onDragKeyframe,
                                        onDragBezier = onDragKeyframeBezier
                                    )
                                }

                                // 3. PIP / OVERLAY TRACK
                                Box(
                                    modifier = Modifier
                                        .width(trackWidthDp)
                                        .height(28.dp)
                                        .alpha(if (hidePipLayer) 0.35f else 1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (overlayClips.isEmpty()) ObsidianSurfaceVariant else Color(0xFF2B1222))
                                        .clickable(onClick = onOverlayTrackClick)
                                        .testTag("timeline_overlay_track")
                                ) {
                                    if (overlayClips.isEmpty()) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Layers, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(12.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("+ Add PIP overlay layer", fontSize = 10.sp, color = InkSecondary)
                                        }
                                    } else {
                                        val total = totalDurationMs.toFloat()
                                        overlayClips.forEach { ovl ->
                                            val startFrac = (ovl.startMs / total).coerceIn(0f, 0.94f)
                                            val durFrac = (ovl.durationMs / total).coerceIn(0.08f, 1f - startFrac)
                                            val isSel = ovl.clipId == selectedClipId
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = trackWidthDp * startFrac)
                                                    .width((trackWidthDp * durFrac).coerceAtLeast(52.dp))
                                                    .fillMaxHeight()
                                                    .padding(vertical = 2.dp, horizontal = 1.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(NeonMagenta.copy(alpha = 0.42f))
                                                    .border(
                                                        width = if (isSel) 1.6.dp else 0.8.dp,
                                                        color = if (isSel) InkPrimary else NeonMagenta,
                                                        shape = RoundedCornerShape(5.dp)
                                                    )
                                                    .clickable { onSelectClip(ovl.clipId) }
                                                    .padding(horizontal = 6.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(ovl.label, fontSize = 10.sp, color = InkPrimary, maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                // 4. A1 REAL AUDIO WAVEFORM VISUALIZER, 5-BAND EQ & AUTO-BEAT SYNC TRACK
                                Box(
                                    modifier = Modifier
                                        .width(trackWidthDp)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(TrackAudioBg)
                                        .border(
                                            width = if (bgmClip != null) 1.dp else 0.8.dp,
                                            color = if (bgmClip != null) NeonCyan.copy(alpha = 0.65f) else StudioEmerald.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(7.dp)
                                        )
                                        .clickable(onClick = onAddAudioClick)
                                        .testTag("timeline_audio_track")
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 3.dp)) {
                                        val w = size.width
                                        val h = size.height
                                        val total = totalDurationMs.toFloat()
                                        val playFrac = (playheadMs / total).coerceIn(0f, 1f)
                                        val mid = h * 0.56f
                                        val bars = (w / 4f).toInt().coerceIn(32, 220)
                                        val step = w / bars
                                        val volScale = if (allMuted) 0.12f else project.volume.toFloat().coerceIn(0.18f, 1.35f)

                                        for (i in 0 until bars) {
                                            val frac = (i + 0.5f) / bars
                                            val rawPeak = if (audioWaveformPeaks.isNotEmpty()) {
                                                val pIdx = (frac * audioWaveformPeaks.size).toInt().coerceIn(0, audioWaveformPeaks.lastIndex)
                                                audioWaveformPeaks[pIdx]
                                            } else {
                                                (0.22f + 0.68f * abs(sin(i * 0.42f + 0.5f)))
                                            }
                                            val amp = (rawPeak * volScale).coerceIn(0.08f, 1.0f)
                                            val halfH = (amp * (h * 0.36f)).coerceAtMost(h * 0.40f)
                                            val x = i * step + step / 2f
                                            val isPlayed = frac <= playFrac
                                            val color = when {
                                                project.aiVoiceClean && isPlayed -> NeonCyan
                                                isPlayed -> StudioEmerald
                                                project.aiVoiceClean -> NeonCyan.copy(alpha = 0.36f)
                                                else -> StudioEmerald.copy(alpha = 0.38f)
                                            }
                                            drawLine(
                                                color = color,
                                                start = Offset(x, mid - halfH),
                                                end = Offset(x, mid + halfH),
                                                strokeWidth = 2.2f
                                            )
                                        }

                                        if (project.beatSyncEnabled && project.beatMarkersMs.isNotEmpty()) {
                                            project.beatMarkersMs.forEach { beatMs ->
                                                val bx = (beatMs / total).coerceIn(0f, 1f) * w
                                                val nearPh = abs(beatMs - playheadMs) <= 130L
                                                val c = if (nearPh) NeonMagenta else StudioAmber
                                                drawLine(
                                                    color = c.copy(alpha = if (nearPh) 0.92f else 0.52f),
                                                    start = Offset(bx, 6f),
                                                    end = Offset(bx, h - 2f),
                                                    strokeWidth = if (nearPh) 1.8f else 1.1f
                                                )
                                                val d = if (nearPh) 4.5f else 3.4f
                                                val cy = h - 5.5f
                                                val diamond = Path().apply {
                                                    moveTo(bx, cy - d)
                                                    lineTo(bx + d, cy)
                                                    lineTo(bx, cy + d)
                                                    lineTo(bx - d, cy)
                                                    close()
                                                }
                                                drawPath(diamond, color = c)
                                            }
                                        }
                                    }
                                    val activeSfx = mainClips.firstOrNull { it.sfxTag.isNotBlank() }?.sfxTag
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = if (bgmClip != null) NeonCyan else StudioEmerald, modifier = Modifier.size(11.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = buildString {
                                                append(bgmClip?.label ?: if (allMuted) "Audio muted" else "Add Music / EQ")
                                                if (eqPresetId != "FLAT") append(" • EQ:$eqPresetId")
                                                if (project.beatSyncEnabled && project.beatMarkersMs.isNotEmpty()) {
                                                    append(" • ${audioBpm}BPM (${project.beatMarkersMs.size} Beats)")
                                                }
                                                if (project.aiVoiceClean) append(" • AI Clean")
                                                if (!activeSfx.isNullOrBlank()) append(" • SFX:$activeSfx")
                                            },
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // 5. T1 INTERACTIVE SUBTITLES / AI CAPTIONS & STICKERS LAYER
                                Box(
                                    modifier = Modifier
                                        .width(trackWidthDp)
                                        .height(28.dp)
                                        .alpha(if (hideCaptionsLayer) 0.35f else 1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (captions.isEmpty() && stickers.isEmpty()) ObsidianSurfaceVariant else TrackCaptionBg)
                                        .clickable(onClick = if (stickers.isNotEmpty() && captions.isEmpty()) onStickersTrackClick else onCaptionsTrackClick)
                                        .testTag("timeline_captions_track")
                                ) {
                                    if (captions.isEmpty() && stickers.isEmpty()) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(12.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("+ Tap to AI Transcribe Speech or add subtitles", fontSize = 10.sp, color = InkSecondary)
                                        }
                                    } else {
                                        val total = totalDurationMs.toFloat()
                                        (captions + stickers).forEach { cap ->
                                            val isSticker = cap.itemType == "STICKER"
                                            val isSelCap = cap.captionId == selectedCaptionId
                                            val startFrac = (cap.startMs / total).coerceIn(0f, 0.94f)
                                            val durFrac = ((cap.endMs - cap.startMs) / total).coerceIn(0.08f, 1f - startFrac)
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = trackWidthDp * startFrac)
                                                    .width((trackWidthDp * durFrac).coerceAtLeast(54.dp))
                                                    .fillMaxHeight()
                                                    .padding(vertical = 2.dp, horizontal = 1.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(
                                                        when {
                                                            isSelCap -> NeonCyan.copy(alpha = 0.34f)
                                                            isSticker -> Color(0xFF0E4759)
                                                            else -> Color(0xFF7A4419)
                                                        }
                                                    )
                                                    .border(
                                                        width = if (isSelCap) 1.5.dp else 0.8.dp,
                                                        color = when {
                                                            isSelCap -> NeonCyan
                                                            isSticker -> NeonCyan.copy(alpha = 0.75f)
                                                            else -> StudioAmber.copy(alpha = 0.78f)
                                                        },
                                                        shape = RoundedCornerShape(5.dp)
                                                    )
                                                    .clickable { onSelectCaption(cap.captionId, cap.startMs) }
                                                    .padding(horizontal = 5.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                    val isPinned = cap.trackedClipId.isNotBlank()
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        if (isPinned) {
                                                            Text(
                                                                text = "TRK ",
                                                                fontSize = 8.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = NeonCyan
                                                            )
                                                        }
                                                        if (isSticker) {
                                                            Icon(Icons.Rounded.EmojiEmotions, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(10.dp))
                                                            Spacer(Modifier.width(3.dp))
                                                        }
                                                        Text(
                                                            text = cap.text,
                                                            fontFamily = if (isSticker) androidx.compose.ui.text.font.FontFamily.SansSerif else SubtitleFonts.fontFamilyFor(cap.fontFamily),
                                                            fontSize = 10.sp,
                                                            color = InkPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                            }
                                        }
                                    }
                                }

                                // 6. FX, LUT & KEYFRAME CURVES LAYER
                                Box(
                                    modifier = Modifier
                                        .width(trackWidthDp)
                                        .height(25.dp)
                                        .alpha(if (hideFxLayer) 0.35f else 1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(TrackFxBg)
                                        .border(0.8.dp, NeonViolet.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                        .clickable(onClick = onFxTrackClick)
                                        .testTag("timeline_fx_track")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(11.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "${StudioCatalog.findLut(project.activeLut).name} • ${StudioCatalog.findEffect(project.activeEffect).name} • ${project.keyframes.size} KF",
                                            fontSize = 10.sp,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val total = totalDurationMs.toFloat()
                                        project.keyframes.forEach { kf ->
                                            val x = (kf.timeMs / total).coerceIn(0f, 1f) * size.width
                                            val cy = size.height / 2f
                                            val d = 5.5f
                                            val path = Path().apply {
                                                moveTo(x, cy - d)
                                                lineTo(x + d, cy)
                                                lineTo(x, cy + d)
                                                lineTo(x - d, cy)
                                                close()
                                            }
                                            val kfColor = when (kf.easingPreset) {
                                                "LINEAR" -> StudioAmber
                                                "CUSTOM", "OVERSHOOT", "ELASTIC_POP", "ANTICIPATE" -> NeonMagenta
                                                else -> NeonCyan
                                            }
                                            drawPath(path, color = kfColor)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.width(halfViewport))
                    }
                }
            }

            // PRO MAGNETIC PLAYHEAD CENTERED IN TIMELINE VIEWPORT (Glows Magenta on Beat Snap!)
            Column(
                modifier = Modifier
                    .offset(x = playheadCenterX - 4.dp)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (onBeatNow) NeonMagenta else InkPrimary)
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(if (onBeatNow) NeonMagenta else InkPrimary)
                )
            }
        }
    }
}

@Composable
private fun TrackHeaderCell(
    label: String,
    accent: Color,
    height: Dp,
    primaryIcon: androidx.compose.ui.graphics.vector.ImageVector,
    primaryActive: Boolean,
    primaryTag: String,
    onPrimaryClick: () -> Unit,
    secondaryIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    secondaryActive: Boolean = true,
    onSecondaryClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 3.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(ObsidianSurfaceVariant.copy(alpha = 0.72f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accent)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = primaryIcon,
                    contentDescription = "$label control",
                    tint = if (primaryActive) InkPrimary else InkMuted,
                    modifier = Modifier
                        .size(14.dp)
                        .clickable(onClick = onPrimaryClick)
                        .testTag(primaryTag)
                )
                if (secondaryIcon != null && onSecondaryClick != null) {
                    Icon(
                        imageVector = secondaryIcon,
                        contentDescription = "$label lock",
                        tint = if (secondaryActive) InkSecondary else StudioAmber,
                        modifier = Modifier
                            .size(13.dp)
                            .clickable(onClick = onSecondaryClick)
                    )
                }
            }
        }
    }
}

@Composable
private fun CapCutFilmstripClip(
    clip: TimelineClip,
    clipKeyframes: List<KeyframePoint>,
    sceneCuts: List<DetectedSceneCut> = emptyList(),
    fallbackCoverRes: Int,
    width: Dp,
    thumbnailsVisible: Boolean,
    selected: Boolean,
    locked: Boolean,
    pxPerSecPx: Float,
    onClick: () -> Unit,
    onTrimStart: () -> Unit,
    onTrimDeltaMs: (Boolean, Long) -> Unit,
    onTrimFinish: (Boolean) -> Unit
) {
    val beginTrim by rememberUpdatedState(onTrimStart)
    val moveTrim by rememberUpdatedState(onTrimDeltaMs)
    val endTrim by rememberUpdatedState(onTrimFinish)
    val context = LocalContext.current
    val frameCount = (width.value / 42f).toInt().coerceIn(2, 16)
    val shape = RoundedCornerShape(7.dp)

    val thumbTimes = remember(clip.trimStartMs, clip.trimEndMs, frameCount) {
        filmstripSampleTimes(clip.trimStartMs.coerceAtLeast(0L), clip.trimEndMs, frameCount)
    }
    val requestKey = clip.mediaUri to thumbTimes
    val thumbs by produceState<Pair<Pair<String, List<Long>>, List<Bitmap?>>?>(
        null, context, requestKey, clip.mediaType, thumbnailsVisible
    ) {
        value = null
        if (thumbnailsVisible && clip.mediaUri.isNotBlank() && clip.mediaType == "VIDEO") {
            delay(120L) // Avoid queues of obsolete decodes during continuous trimming/scrolling.
            value = requestKey to loadTimelineThumbnails(context, clip.mediaUri, thumbTimes)
        }
    }

    Box(
        modifier = Modifier
            .width(width)
            .height(54.dp)
            .clip(shape)
            .background(ObsidianSurface)
            .clickable(onClick = onClick)
            .testTag("timeline_clip_${clip.clipId}")
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            repeat(frameCount) { tile ->
                val frame = thumbs?.takeIf { thumbnailsVisible && it.first == requestKey }?.second?.getOrNull(tile)
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        frame != null -> {
                            Image(
                                bitmap = frame.asImageBitmap(),
                                contentDescription = clip.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        thumbnailsVisible && clip.mediaUri.isNotBlank() && clip.mediaType != "VIDEO" -> {
                            AsyncImage(
                                model = Uri.parse(clip.mediaUri),
                                contentDescription = clip.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Image(
                                painter = painterResource(id = fallbackCoverRes),
                                contentDescription = clip.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(clip.accentHex).copy(alpha = 0.12f))
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = if (selected && !locked) 16.dp else 5.dp, top = 4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianVoid.copy(alpha = 0.72f))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = buildString {
                    if (locked) append("🔒 ")
                    append(clip.label)
                    if (clip.aiUpscaleEnabled) append(" · ${clip.aiUpscaleTargetRes} AI")
                    if (clip.speedCurve != "NONE") append(" ⚡${clip.speedCurve}")
                    else if (clip.speed != 1.0) append(" %.1fx".format(clip.speed))
                    if (clip.animationIn != "NONE" || clip.animationCombo != "NONE") append(" ✦")
                    if (clip.reversed) append(" REV")
                    if (clip.frozen) append(" ❄")
                },
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (clip.aiUpscaleEnabled || clip.chromaKeyEnabled || clip.voiceChangerEnabled || clip.motionTrackEnabled || clip.stabilizeEnabled || clip.autoReframeEnabled) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = if (selected && !locked) 16.dp else 5.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (clip.autoReframeEnabled) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(NeonMagenta.copy(alpha = 0.92f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = clip.autoReframeTargetRatio.ifBlank { "RF" },
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkPrimary
                        )
                    }
                }
                if (clip.stabilizeEnabled) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(StudioEmerald.copy(alpha = 0.92f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "GYRO",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ObsidianVoid
                        )
                    }
                }
                if (clip.motionTrackEnabled) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(NeonCyan.copy(alpha = 0.92f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "TRK",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ObsidianVoid
                        )
                    }
                }
                if (clip.voiceChangerEnabled) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(NeonViolet.copy(alpha = 0.92f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "VOX",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkPrimary
                        )
                    }
                }
                if (clip.chromaKeyEnabled) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF00D856).copy(alpha = 0.90f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "KEY",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ObsidianVoid
                        )
                    }
                }
                if (clip.aiUpscaleEnabled) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(StudioEmerald.copy(alpha = 0.88f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${clip.aiUpscaleTargetRes} AI",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ObsidianVoid
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = if (selected && !locked) 16.dp else 5.dp, bottom = 4.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(ObsidianVoid.copy(alpha = 0.70f))
                .padding(horizontal = 4.dp, vertical = 1.dp)
        ) {
            Text(
                text = "%.1fs".format(clip.durationMs / 1000f),
                fontSize = 9.sp,
                color = InkSecondary
            )
        }

        val speedRampPts = remember(clip.speedRampPoints, clip.speedCurve) {
            SpeedRampEngine.activePointsFor(clip)
        }
        if (speedRampPts.size >= 2) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val bandTop = h * 0.62f
                val bandBot = h - 3f
                val bandH = (bandBot - bandTop).coerceAtLeast(4f)
                val path = Path()
                val steps = 28
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val spd = SpeedRampEngine.evaluateSpeedAtNorm(speedRampPts, t, clip.speed.toFloat())
                    val ny = SpeedRampEngine.speedToNormY(spd)
                    val x = t * w
                    val y = bandBot - ny * bandH
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(NeonMagenta, StudioAmber, NeonCyan),
                        startY = bandTop,
                        endY = bandBot
                    ),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f)
                )
            }
        }

        if (clipKeyframes.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dur = clip.durationMs.coerceAtLeast(1L).toFloat()
                val cy = size.height * 0.72f
                if (clipKeyframes.size >= 2) {
                    val connectorPath = Path()
                    val firstX = ((clipKeyframes.first().timeMs - clip.startMs) / dur).coerceIn(0.03f, 0.97f) * size.width
                    connectorPath.moveTo(firstX, cy)
                    for (i in 0 until clipKeyframes.lastIndex) {
                        val a = clipKeyframes[i]
                        val b = clipKeyframes[i + 1]
                        val ax = ((a.timeMs - clip.startMs) / dur).coerceIn(0.03f, 0.97f) * size.width
                        val bx = ((b.timeMs - clip.startMs) / dur).coerceIn(0.03f, 0.97f) * size.width
                        for (s in 1..10) {
                            val lt = s / 10f
                            val et = KeyframeCurveEngine.evaluateSegmentProgress(a, lt)
                            val arcY = cy - (et - lt) * 14f
                            connectorPath.lineTo(ax + (bx - ax) * lt, arcY)
                        }
                    }
                    drawPath(
                        path = connectorPath,
                        color = NeonCyan.copy(alpha = 0.85f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8f)
                    )
                }
                clipKeyframes.forEach { kf ->
                    val frac = ((kf.timeMs - clip.startMs) / dur).coerceIn(0.03f, 0.97f)
                    val x = frac * size.width
                    val d = 6f
                    val diamond = Path().apply {
                        moveTo(x, cy - d)
                        lineTo(x + d, cy)
                        lineTo(x, cy + d)
                        lineTo(x - d, cy)
                        close()
                    }
                    val kfColor = when (kf.easingPreset) {
                        "LINEAR" -> StudioAmber
                        "CUSTOM", "OVERSHOOT", "ELASTIC_POP", "ANTICIPATE" -> NeonMagenta
                        else -> NeonCyan
                    }
                    drawPath(diamond, color = kfColor)
                }
            }
        }

        // AI Scene Cut vertical razor preview markers
        if (sceneCuts.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dur = clip.durationMs.coerceAtLeast(1L).toFloat()
                val dashEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                sceneCuts.forEach { cut ->
                    val frac = (cut.localTimeMs / dur).coerceIn(0.02f, 0.98f)
                    val x = frac * size.width
                    val cutColor = when {
                        !cut.enabled -> InkMuted.copy(alpha = 0.40f)
                        cut.cutType == "MANUAL" -> StudioAmber
                        cut.cutType == "HARD_CUT" -> NeonMagenta
                        else -> NeonCyan
                    }
                    // Soft glow halo for active cuts
                    if (cut.enabled) {
                        drawLine(
                            color = cutColor.copy(alpha = 0.28f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 6f
                        )
                    }
                    drawLine(
                        color = cutColor,
                        start = Offset(x, 4f),
                        end = Offset(x, size.height - 4f),
                        strokeWidth = if (cut.enabled) 2.2f else 1.2f,
                        pathEffect = dashEffect
                    )
                    // Top & bottom scissor notch triangles
                    val notch = if (cut.enabled) 5.5f else 3.5f
                    val topTri = Path().apply {
                        moveTo(x - notch, 0f)
                        lineTo(x + notch, 0f)
                        lineTo(x, notch * 1.25f)
                        close()
                    }
                    val botTri = Path().apply {
                        moveTo(x - notch, size.height)
                        lineTo(x + notch, size.height)
                        lineTo(x, size.height - notch * 1.25f)
                        close()
                    }
                    drawPath(topTri, color = cutColor)
                    drawPath(botTri, color = cutColor)
                }
            }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(2.5.dp, if (locked) StudioAmber else InkPrimary, shape)
            )
            if (!locked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(14.dp)
                        .fillMaxHeight()
                        .background(InkPrimary)
                        .pointerInput(clip.clipId, pxPerSecPx) {
                            var draggedPx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { draggedPx = 0f; beginTrim() },
                                onDragEnd = { endTrim(false) },
                                onDragCancel = { endTrim(true) }
                            ) { change, dragAmount ->
                                change.consume()
                                draggedPx += dragAmount
                                moveTrim(true, (draggedPx / pxPerSecPx * 1000f).roundToLong())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(18.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(14.dp)
                        .fillMaxHeight()
                        .background(InkPrimary)
                        .pointerInput(clip.clipId, pxPerSecPx) {
                            var draggedPx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { draggedPx = 0f; beginTrim() },
                                onDragEnd = { endTrim(false) },
                                onDragCancel = { endTrim(true) }
                            ) { change, dragAmount ->
                                change.consume()
                                draggedPx += dragAmount
                                moveTrim(false, (draggedPx / pxPerSecPx * 1000f).roundToLong())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(18.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid)
                    )
                }
            }
        }
    }
}
