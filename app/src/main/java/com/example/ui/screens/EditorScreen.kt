package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ProjectVersion
import com.example.data.model.StudioCatalog
import com.example.data.model.VideoProject
import com.example.engine.ExportUiState
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioError
import com.example.ui.theme.TimecodeTextStyle
import com.example.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.delay

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val versions by viewModel.versions.collectAsStateWithLifecycle()
    val customLuts by viewModel.customLuts.collectAsStateWithLifecycle()

    var showExportDialog by remember { mutableStateOf(false) }
    var showVersionsDialog by remember { mutableStateOf(false) }
    var toolMode by remember { mutableStateOf(CapCutToolMode.ROOT) }
    var muteAllAudio by remember { mutableStateOf(false) }

    BackHandler {
        if (toolMode != CapCutToolMode.ROOT) {
            toolMode = CapCutToolMode.ROOT
        } else {
            viewModel.pausePlayback()
            onNavigateBack()
        }
    }

    LaunchedEffect(state.feedbackMessage) {
        if (state.feedbackMessage != null) {
            delay(2500L)
            viewModel.clearFeedback()
        }
    }

    val addMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val mediaType = if (mime.startsWith("image/")) "IMAGE" else "VIDEO"
            viewModel.addMediaClip(context, uri, mediaType)
        }
    }

    val addOverlayPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val mediaType = if (mime.startsWith("image/")) "IMAGE" else "VIDEO"
            viewModel.addOverlayClip(context, uri, mediaType)
        }
    }

    val replaceMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.replaceSelectedClipMedia(context, uri)
        }
    }

    val pickAudioFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackgroundMusic(context, uri)
        }
    }

    val pickChromaBgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomChromaBackdrop(context, uri)
        }
    }

    val pickVoiceAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importAndTransformVoiceFile(context, uri)
        }
    }

    val pickLutFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomLutFromUri(context, uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val project = state.project
        if (state.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonCyan, strokeWidth = 2.5.dp)
            }
        } else if (project == null) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(state.errorMessage ?: "Unable to load project", color = StudioError)
                Button(onClick = onNavigateBack) { Text("Back") }
            }
        } else {
            // Headless Media3 ExoPlayer + Android Hardware 5-Band Equalizer for Timeline Background Music
            val bgmClip = remember(project.clips) { project.clips.firstOrNull { it.trackLayer == "AUDIO" } }
            val activeSelectedClip = viewModel.selectedClip()
            if (bgmClip != null && bgmClip.mediaUri.isNotBlank()) {
                BackgroundMusicAudioHost(
                    bgmUri = bgmClip.mediaUri,
                    playing = state.playing,
                    playheadMs = state.playheadMs,
                    durationMs = project.durationMs,
                    volume = if (muteAllAudio || bgmClip.muted) 0f else project.volume.toFloat(),
                    playbackSpeed = project.playbackSpeed.toFloat(),
                    fadeInMs = activeSelectedClip?.audioFadeInMs ?: bgmClip.audioFadeInMs,
                    fadeOutMs = activeSelectedClip?.audioFadeOutMs ?: bgmClip.audioFadeOutMs,
                    eqBandsDb = state.eqBandsDb
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // 1. CAPCUT TOP BAR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(ObsidianVoid)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            viewModel.pausePlayback()
                            onNavigateBack()
                        },
                        modifier = Modifier.size(40.dp).testTag("editor_back_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close editor", tint = InkPrimary, modifier = Modifier.size(22.dp))
                    }

                    Row(
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(StudioEmerald))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = project.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { showVersionsDialog = true },
                        modifier = Modifier.size(38.dp).testTag("editor_versions_button")
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "Version history", tint = InkSecondary, modifier = Modifier.size(20.dp))
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianSurfaceVariant)
                            .clickable { showExportDialog = true }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(project.exportResolution, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Resolution", tint = InkSecondary, modifier = Modifier.size(16.dp))
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonCyan)
                            .clickable { showExportDialog = true }
                            .testTag("editor_export_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Export video", tint = ObsidianVoid, modifier = Modifier.size(18.dp))
                    }
                }

                // 2. INTERACTIVE LIVE VIDEO PREVIEW STAGE
                EditorPreviewCanvas(
                    project = project,
                    selectedClipId = state.selectedClipId,
                    playheadMs = state.playheadMs,
                    playing = state.playing,
                    fullScreen = state.fullScreenPreview,
                    autoFrameEnabled = state.autoFrameEnabled,
                    onToggleFullScreen = { viewModel.toggleFullScreenPreview() },
                    onTapPreview = { viewModel.togglePlayback() },
                    onTransformSelectedClip = { zoom, panX, panY, rot ->
                        viewModel.updateSelectedClipTransform(zoom, panX, panY, rot)
                    },
                    onDragCaption = { id, dx, dy -> viewModel.updateCaptionPosition(id, dx, dy) },
                    onSelectCaption = { id -> viewModel.selectCaption(id) },
                    hidePipLayer = state.hidePipLayer,
                    hideCaptionsLayer = state.hideCaptionsLayer,
                    hideFxLayer = state.hideFxLayer,
                    bypassColorGrade = state.colorGradeBypass,
                    showSubjectMaskMatte = state.showSubjectMaskMatte,
                    onDragSubjectMask = { dx, dy ->
                        viewModel.updateSubjectMaskPositionAtPlayhead(dxNorm = dx, dyNorm = dy)
                    },
                    upscaleCompareActive = state.upscaleCompareActive,
                    upscaleSplitRatio = state.upscaleSplitRatio,
                    onDragUpscaleSplit = { ratio -> viewModel.setUpscaleSplitRatio(ratio) },
                    chromaKeyMatteView = state.chromaKeyMatteView,
                    chromaKeyEyedropperActive = state.chromaKeyEyedropperActive,
                    onPickChromaKeyPoint = { nx, ny -> viewModel.pickChromaKeyColorFromCanvas(context, nx, ny) },
                    motionTrackReticleActive = state.motionTrackReticleActive || toolMode == CapCutToolMode.MOTION_TRACK,
                    motionTrackShowPath = state.motionTrackShowPath,
                    onDragMotionTrackReticle = { nx, ny -> viewModel.setMotionTrackReticlePosition(nx, ny) },
                    stabilizeCompareBypass = state.stabilizeCompareBypass,
                    stabilizeShowHud = state.stabilizeShowHud || toolMode == CapCutToolMode.STABILIZE,
                    autoReframeShowHud = state.autoReframeShowHud || toolMode == CapCutToolMode.AUTO_REFRAME,
                    autoReframeCompareRaw = state.autoReframeCompareRaw,
                    customLuts = customLuts,
                    modifier = Modifier.weight(if (state.fullScreenPreview) 1f else 0.48f)
                )

                // 3. CAPCUT TRANSPORT BAR (Timecode | Play | Undo, Redo, Keyframe, Zoom, Fullscreen)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(ObsidianVoid)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = EditorViewModel.formatMs(state.playheadMs),
                            style = TimecodeTextStyle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkPrimary
                        )
                        Text(
                            text = " / ${EditorViewModel.formatMs(project.durationMs)}",
                            style = TimecodeTextStyle,
                            fontSize = 11.sp,
                            color = InkMuted
                        )
                    }

                    IconButton(
                        onClick = { viewModel.togglePlayback() },
                        modifier = Modifier.size(40.dp).testTag("editor_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.playing) "Pause" else "Play",
                            tint = InkPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.undo() },
                            enabled = state.canUndo,
                            modifier = Modifier.size(32.dp).testTag("editor_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = if (state.canUndo) InkPrimary else InkMuted, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { viewModel.redo() },
                            enabled = state.canRedo,
                            modifier = Modifier.size(32.dp).testTag("editor_redo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = if (state.canRedo) InkPrimary else InkMuted, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { viewModel.addKeyframeAtPlayhead() },
                            modifier = Modifier.size(32.dp).testTag("editor_add_keyframe_button")
                        ) {
                            Icon(Icons.Rounded.Diamond, contentDescription = "Toggle Keyframe", tint = StudioAmber, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                toolMode = if (toolMode == CapCutToolMode.KEYFRAME_GRAPH) CapCutToolMode.ROOT else CapCutToolMode.KEYFRAME_GRAPH
                            },
                            modifier = Modifier.size(32.dp).testTag("editor_keyframe_graph_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoGraph,
                                contentDescription = "Keyframe Curve Editor",
                                tint = if (toolMode == CapCutToolMode.KEYFRAME_GRAPH || project.keyframes.isNotEmpty()) NeonCyan else InkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = if (state.timelineZoom >= 2.2f) 0.7f else state.timelineZoom + 0.5f
                                viewModel.setTimelineZoom(next)
                            },
                            modifier = Modifier.size(32.dp).testTag("editor_zoom_timeline_button")
                        ) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom Timeline", tint = InkSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { viewModel.toggleFullScreenPreview() },
                            modifier = Modifier.size(32.dp).testTag("toggle_fullscreen_preview")
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "Full screen", tint = InkPrimary, modifier = Modifier.size(19.dp))
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = ObsidianOutlineSubtle)

                // 4. CAPCUT CENTER-PLAYHEAD MULTI-LAYER TIMELINE + COMPLETE 10-TOOL DOCK
                if (!state.fullScreenPreview) {
                    EditorTimelinePanel(
                        project = project,
                        selectedClipId = state.selectedClipId,
                        selectedCaptionId = state.selectedCaptionId,
                        playheadMs = state.playheadMs,
                        playing = state.playing,
                        zoom = state.timelineZoom,
                        allMuted = muteAllAudio,
                        audioWaveformPeaks = state.audioWaveformPeaks,
                        audioBpm = state.audioBpm,
                        eqPresetId = state.eqPresetId,
                        hidePipLayer = state.hidePipLayer,
                        hideCaptionsLayer = state.hideCaptionsLayer,
                        hideFxLayer = state.hideFxLayer,
                        lockedTracks = state.lockedTracks,
                        onSelectClip = { clipId ->
                            viewModel.selectClip(clipId)
                            val isOvl = project.clips.firstOrNull { it.clipId == clipId }?.trackLayer == "OVERLAY"
                            if (isOvl) {
                                toolMode = CapCutToolMode.OVERLAY
                            } else if (toolMode == CapCutToolMode.ROOT) {
                                toolMode = CapCutToolMode.CLIP_EDIT
                            }
                        },
                        onSelectCaption = { capId, startMs ->
                            viewModel.selectCaption(capId)
                            viewModel.seekTo(startMs)
                            toolMode = CapCutToolMode.TEXT
                        },
                        onTrimStart = viewModel::beginClipTrim,
                        onTrimClip = viewModel::previewClipTrim,
                        onTrimFinish = viewModel::finishClipTrim,
                        onSeek = {
                            if (state.playing) viewModel.pausePlayback()
                            viewModel.seekTo(it)
                        },
                        onZoomChange = { viewModel.setTimelineZoom(it) },
                        onToggleMuteAll = {
                            muteAllAudio = !muteAllAudio
                            viewModel.setVolume(if (muteAllAudio) 0f else 1f)
                        },
                        onToggleLayerVisibility = { layer -> viewModel.toggleLayerVisibility(layer) },
                        onToggleTrackLock = { layer -> viewModel.toggleTrackLock(layer) },
                        onAddMediaClick = {
                            addMediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        onTransitionClick = { toolMode = CapCutToolMode.TRANSITIONS },
                        onOverlayTrackClick = { toolMode = CapCutToolMode.OVERLAY },
                        onAddAudioClick = { toolMode = CapCutToolMode.AUDIO },
                        onCaptionsTrackClick = { toolMode = CapCutToolMode.TEXT },
                        onStickersTrackClick = { toolMode = CapCutToolMode.STICKERS },
                        onFxTrackClick = { toolMode = CapCutToolMode.EFFECTS },
                        timelineCurveEditorExpanded = state.timelineCurveEditorExpanded,
                        activeCurveProperty = state.activeCurveProperty,
                        selectedKeyframeId = state.selectedKeyframeId,
                        onToggleTimelineCurveEditor = { viewModel.toggleTimelineCurveEditor() },
                        onSelectCurveProperty = { prop -> viewModel.setActiveCurveProperty(prop) },
                        onSelectKeyframe = { kf ->
                            viewModel.selectKeyframe(kf.keyframeId)
                            viewModel.seekTo(kf.timeMs)
                        },
                        onToggleKeyframeAtPlayhead = { viewModel.addKeyframeAtPlayhead() },
                        onAddKeyframeAt = { timeMs, value ->
                            val newId = viewModel.addKeyframeAtTime(timeMs, state.activeCurveProperty, value)
                            if (newId != null) viewModel.selectKeyframe(newId)
                        },
                        onDragKeyframe = { kfId, newTime, newVal ->
                            viewModel.selectKeyframe(kfId)
                            viewModel.moveKeyframeTime(kfId, newTime, recordUndo = false)
                            viewModel.updateKeyframeProperty(kfId, state.activeCurveProperty, newVal, recordUndo = false)
                        },
                        onDragKeyframeBezier = { segStartId, x1, y1, x2, y2 ->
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
                        onNudgeKeyframeValue = { dir ->
                            viewModel.nudgeKeyframeValue(state.selectedKeyframeId, state.activeCurveProperty, dir)
                        },
                        onApplyEasingPreset = { preset ->
                            viewModel.applyEasingPresetToActiveSegment(preset)
                        },
                        onAutoCreateCurve = {
                            viewModel.createStarterKeyframeRamp(state.activeCurveProperty)
                        },
                        onOpenFullCurveSheet = {
                            toolMode = CapCutToolMode.KEYFRAME_GRAPH
                        },
                        detectedSceneCuts = state.detectedSceneCuts,
                        sceneCutTargetClipId = state.sceneCutTargetClipId,
                        modifier = Modifier.weight(0.52f)
                    )

                    EditorToolPanels(
                        toolMode = toolMode,
                        onToolModeChange = { toolMode = it },
                        state = state,
                        project = project,
                        selectedClip = viewModel.selectedClip(),
                        viewModel = viewModel,
                        onReplaceClipMedia = {
                            replaceMediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onPickOverlayMedia = {
                            addOverlayPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        onPickChromaBackdrop = {
                            pickChromaBgPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickVoiceAudio = {
                            pickVoiceAudioLauncher.launch(arrayOf("audio/*", "video/*"))
                        },
                        onPickMusicFile = {
                            pickAudioFileLauncher.launch(arrayOf("audio/*"))
                        },
                        customLuts = customLuts,
                        onImportLutFile = {
                            pickLutFileLauncher.launch(arrayOf("*/*"))
                        }
                    )
                }
            }

            // AI Processing Overlay Pill
            state.aiBusyMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianElevated,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 56.dp, start = 20.dp, end = 20.dp)
                        .border(1.dp, NeonCyan, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NeonCyan, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                    }
                }
            }

            // Subtle CapCut Feedback Pill
            val bannerText = state.errorMessage ?: state.feedbackMessage
            if (bannerText != null && state.aiBusyMessage == null) {
                val isErr = state.errorMessage != null
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isErr) StudioError.copy(alpha = 0.92f) else ObsidianElevated.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 54.dp, start = 20.dp, end = 20.dp)
                        .clickable { if (isErr) viewModel.clearError() else viewModel.clearFeedback() }
                ) {
                    Text(
                        text = bannerText,
                        fontSize = 12.sp,
                        color = InkPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            if (showVersionsDialog) {
                VersionHistoryDialog(
                    project = project,
                    versions = versions,
                    onSaveCheckpoint = { label -> viewModel.saveVersionCheckpoint(label) },
                    onRestore = { ver ->
                        viewModel.restoreVersion(ver)
                        showVersionsDialog = false
                    },
                    onDismiss = { showVersionsDialog = false }
                )
            }

            if (showExportDialog) {
                ExportRenderDialog(
                    project = project,
                    exportState = exportState,
                    onConfigChange = { res, fps, fmt -> viewModel.setExportConfig(res, fps, fmt) },
                    onStartExport = { viewModel.startExport(context) },
                    onCancelExport = { viewModel.cancelExport() },
                    onImportVideoFirst = {
                        showExportDialog = false
                        addMediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onDismiss = {
                        if (exportState !is ExportUiState.Exporting) {
                            viewModel.resetExportState()
                            showExportDialog = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun VersionHistoryDialog(
    project: VideoProject,
    versions: List<ProjectVersion>,
    onSaveCheckpoint: (String) -> Unit,
    onRestore: (ProjectVersion) -> Unit,
    onDismiss: () -> Unit
) {
    var checkpointLabel by remember { mutableStateOf("Cut v${project.versionNumber + 1}") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Version History", color = InkPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = checkpointLabel,
                        onValueChange = { if (it.length <= 60) checkpointLabel = it },
                        label = { Text("Checkpoint name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onSaveCheckpoint(checkpointLabel) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NeonCyan)
                            .testTag("save_checkpoint_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save checkpoint", tint = ObsidianVoid)
                    }
                }

                if (versions.isEmpty()) {
                    Text(
                        "Save a checkpoint before trying major edits so you can roll back anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                } else {
                    versions.take(6).forEach { ver ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("v${ver.versionNumber} • ${ver.label}", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                    Text(
                                        "${ver.clipCount} clips • ${ver.captionCount} captions • ${StudioCatalog.findLut(ver.activeLut).name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                }
                                TextButton(onClick = { onRestore(ver) }) {
                                    Text("Restore", color = NeonCyan)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = InkSecondary) }
        }
    )
}

@Composable
private fun ExportRenderDialog(
    project: VideoProject,
    exportState: ExportUiState,
    onConfigChange: (String, Long, String) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onImportVideoFirst: () -> Unit,
    onDismiss: () -> Unit
) {
    val hasRealVideo = project.clips.any { it.mediaUri.isNotBlank() && it.mediaType == "VIDEO" }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Export Settings", color = InkPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (exportState) {
                    is ExportUiState.Exporting -> {
                        Text(exportState.stage, style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                        LinearProgressIndicator(
                            progress = { exportState.progressPercent / 100f },
                            color = NeonCyan,
                            trackColor = ObsidianOutline,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                        )
                        Text(
                            "${exportState.progressPercent}% • Exporting video...",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                    is ExportUiState.Completed -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Saved to device", style = MaterialTheme.typography.titleMedium, color = StudioEmerald)
                        }
                        val mb = exportState.fileSizeBytes / (1024.0 * 1024.0)
                        Text(
                            "${exportState.resolution} · avg ${exportState.fps} fps (${"%.2f".format(mb)} MB) saved to Movies/Arixocut.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                    is ExportUiState.Failed -> {
                        Text(exportState.message, style = MaterialTheme.typography.bodySmall, color = StudioError)
                        if (!hasRealVideo) {
                            OutlinedButton(onClick = onImportVideoFirst, modifier = Modifier.fillMaxWidth()) {
                                Text("Add video clip", color = NeonCyan)
                            }
                        }
                    }
                    is ExportUiState.Idle -> {
                        Text("Resolution", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StudioCatalog.exportResolutions) { res ->
                                FilterChip(
                                    selected = project.exportResolution == res,
                                    onClick = { onConfigChange(res, project.exportFps, project.exportFormat) },
                                    label = { Text(res) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ObsidianElevated,
                                        selectedLabelColor = NeonCyan
                                    )
                                )
                            }
                        }

                        Text("FPS limit (does not add frames)", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StudioCatalog.exportFpsOptions) { fps ->
                                FilterChip(
                                    selected = project.exportFps == fps,
                                    onClick = { onConfigChange(project.exportResolution, fps, project.exportFormat) },
                                    label = { Text("${fps}fps") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ObsidianElevated,
                                        selectedLabelColor = NeonCyan
                                    )
                                )
                            }
                        }

                        Text("Format", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StudioCatalog.exportFormats.filter { it.first == "MP4_H264" || it.first == "MP4_HEVC" }) { (code, label) ->
                                FilterChip(
                                    selected = project.exportFormat == code,
                                    onClick = { onConfigChange(project.exportResolution, project.exportFps, code) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ObsidianElevated,
                                        selectedLabelColor = NeonCyan
                                    )
                                )
                            }
                        }

                        Text("Basic MP4: hard cuts, plain captions, and one music track.", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        if (!hasRealVideo) {
                            Text(
                                "Tip: Tap '+' on the timeline to import a video clip for MP4 export.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioAmber
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (exportState) {
                is ExportUiState.Idle, is ExportUiState.Failed -> {
                    Button(
                        onClick = onStartExport,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                        modifier = Modifier.testTag("start_export_render_button")
                    ) {
                        Text("Export", fontWeight = FontWeight.Bold)
                    }
                }
                is ExportUiState.Exporting -> {
                    TextButton(onClick = onCancelExport) { Text("Cancel", color = StudioError) }
                }
                is ExportUiState.Completed -> {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = ObsidianVoid)
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            if (exportState !is ExportUiState.Exporting) {
                TextButton(onClick = onDismiss) { Text("Close", color = InkSecondary) }
            }
        }
    )
}
