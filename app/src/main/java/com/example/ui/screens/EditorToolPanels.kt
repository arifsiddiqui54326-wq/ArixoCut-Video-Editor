package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BurstMode
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.ScreenRotationAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CapCutMediaCatalog
import com.example.data.model.CaptionSegment
import com.example.data.model.CustomLut
import com.example.data.model.StudioCatalog
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.GyroStabilizerEngine
import com.example.engine.KeyframeCurveEngine
import com.example.engine.SpeedRampEngine
import com.example.engine.SuperResolutionEngine
import com.example.engine.VoiceChangerEngine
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
import com.example.ui.theme.StudioError
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel

enum class CapCutToolMode {
    ROOT,
    CLIP_EDIT,
    SPEED,
    ANIMATION,
    KEYFRAME_GRAPH,
    ADJUST_COLOR,
    COLOR_GRADING,
    LUT_GALLERY,
    MASK_STABILIZE,
    CHROMA_KEY,
    AI_UPSCALE,
    VOICE_CHANGER,
    MOTION_TRACK,
    STABILIZE,
    SCENE_CUT,
    AUTO_REFRAME,
    AUDIO,
    TEXT,
    STICKERS,
    OVERLAY,
    EFFECTS,
    TRANSITIONS,
    FILTERS,
    CANVAS,
    AI_STUDIO
}

@Composable
fun EditorToolPanels(
    toolMode: CapCutToolMode,
    onToolModeChange: (CapCutToolMode) -> Unit,
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel,
    onReplaceClipMedia: () -> Unit,
    onPickOverlayMedia: () -> Unit,
    onPickMusicFile: () -> Unit = {},
    onPickChromaBackdrop: () -> Unit = {},
    onPickVoiceAudio: () -> Unit = {},
    customLuts: List<CustomLut> = emptyList(),
    onImportLutFile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAiCaptionDialog by remember { mutableStateOf(false) }
    var showAiAutoCutDialog by remember { mutableStateOf(false) }
    var showAiBrollDialog by remember { mutableStateOf(false) }
    var showManualCaptionDialog by remember { mutableStateOf(false) }
    var editCaptionTarget by remember { mutableStateOf<CaptionSegment?>(null) }
    var showTranslateDialog by remember { mutableStateOf(false) }

    val hasFloatingSheet = toolMode != CapCutToolMode.ROOT && toolMode != CapCutToolMode.CLIP_EDIT
    val isClipSubMenu = toolMode == CapCutToolMode.CLIP_EDIT ||
        toolMode == CapCutToolMode.ANIMATION ||
        toolMode == CapCutToolMode.KEYFRAME_GRAPH

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0A0C))
            .navigationBarsPadding()
    ) {
        // 1. Sleek Collapsible CapCut Floating Adjustment Sheet
        AnimatedVisibility(
            visible = hasFloatingSheet,
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
        ) {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (toolMode) {
                                CapCutToolMode.SPEED -> {
                                    val rampName = selectedClip?.speedCurve?.let { SpeedRampEngine.findPreset(it)?.name }
                                    if (rampName != null) "Speed Ramp · $rampName" else "Speed Ramp · Bezier Curves"
                                }
                                CapCutToolMode.ANIMATION -> "Animation · ${CapCutMediaCatalog.clipAnimations.count { it.id != "NONE" }}"
                                CapCutToolMode.KEYFRAME_GRAPH -> {
                                    val kfCount = KeyframeCurveEngine.keyframesForClip(project.keyframes, selectedClip).size
                                    "Keyframe Curves · $kfCount KF"
                                }
                                CapCutToolMode.ADJUST_COLOR -> "Adjust Color"
                                CapCutToolMode.COLOR_GRADING -> "Color Grading · LUTs, Curves & Wheels"
                                CapCutToolMode.LUT_GALLERY -> "3D LUTs · Hollywood & Cloud (${customLuts.size})"
                                CapCutToolMode.MASK_STABILIZE -> {
                                    if (selectedClip?.aiMaskEnabled == true) {
                                        val lbl = selectedClip.aiMaskLabel.ifBlank { "Active" }
                                        val kfCnt = selectedClip.aiMaskTrackPoints.size
                                        "AI Subject Mask · $lbl ($kfCnt KF)"
                                    } else {
                                        "AI Subject Mask · Feather & Track"
                                    }
                                }
                                CapCutToolMode.CHROMA_KEY -> {
                                    if (selectedClip?.chromaKeyEnabled == true) {
                                        "AI Chroma Key · Despill ${(selectedClip.chromaKeySpillSuppression * 100).toInt()}%"
                                    } else {
                                        "AI Green Screen · Chroma Keyer"
                                    }
                                }
                                CapCutToolMode.AI_UPSCALE -> {
                                    val tier = SuperResolutionEngine.findTier(selectedClip?.aiUpscaleTargetRes ?: "4K")
                                    val model = SuperResolutionEngine.findModel(selectedClip?.aiUpscaleModel ?: "CINEMA_4K")
                                    "AI ${tier.id} Upscaler · ${model.name}"
                                }
                                CapCutToolMode.VOICE_CHANGER -> {
                                    val vPreset = VoiceChangerEngine.findPreset(selectedClip?.voicePresetId ?: "ORIGINAL")
                                    if (selectedClip?.voiceChangerEnabled == true) {
                                        "AI Voice Changer · ${vPreset.name}"
                                    } else {
                                        "AI Voice Changer · Presets & Pitch"
                                    }
                                }
                                CapCutToolMode.MOTION_TRACK -> {
                                    if (selectedClip?.motionTrackEnabled == true) {
                                        val lbl = selectedClip.motionTrackTargetLabel.ifBlank { "Target" }
                                        "AI Motion Track · $lbl (${selectedClip.motionTrackPoints.size} KF)"
                                    } else {
                                        "AI Motion Tracking · Pin Text, Stickers & Mask"
                                    }
                                }
                                CapCutToolMode.STABILIZE -> {
                                    if (selectedClip?.stabilizeEnabled == true) {
                                        val pName = GyroStabilizerEngine.findProfile(selectedClip.stabilizeProfile).name
                                        "AI Gyro Stabilizer · $pName"
                                    } else {
                                        "AI Gyro Stabilizer · Rolling Shutter Fix"
                                    }
                                }
                                CapCutToolMode.SCENE_CUT -> {
                                    val activeCuts = state.detectedSceneCuts.count { it.enabled }
                                    if (activeCuts > 0) {
                                        "AI Scene Cut · $activeCuts cuts (${activeCuts + 1} shots)"
                                    } else {
                                        "AI Scene Cut · Auto Split Shots"
                                    }
                                }
                                CapCutToolMode.AUTO_REFRAME -> {
                                    val subj = selectedClip?.autoReframeSubjectLabel?.takeIf { it.isNotBlank() }
                                    if (selectedClip?.autoReframeEnabled == true && subj != null) {
                                        "AI Auto-Reframe · ${project.aspectRatio} · $subj"
                                    } else {
                                        "AI Auto-Reframe · ${project.aspectRatio} Social Framing"
                                    }
                                }
                                CapCutToolMode.AUDIO -> "Audio · Waveform, EQ & Beats"
                                CapCutToolMode.TEXT -> "Text & Auto-Captions"
                                CapCutToolMode.STICKERS -> "Stickers"
                                CapCutToolMode.OVERLAY -> "Overlay (PIP) & Blend"
                                CapCutToolMode.EFFECTS -> "Effects · ${CapCutMediaCatalog.visualEffects.count { it.id != "none" }}"
                                CapCutToolMode.TRANSITIONS -> "Transitions · ${CapCutMediaCatalog.transitions.count { it.id != "none" }}"
                                CapCutToolMode.FILTERS -> "Filters & LUTs · ${CapCutMediaCatalog.filters.count { it.id != "none" }}"
                                CapCutToolMode.CANVAS -> "Canvas & Aspect Ratio"
                                CapCutToolMode.AI_STUDIO -> "Arixocut AI Studio"
                                else -> ""
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        IconButton(
                            onClick = {
                                val backMode = if (toolMode == CapCutToolMode.ANIMATION ||
                                    toolMode == CapCutToolMode.KEYFRAME_GRAPH
                                ) CapCutToolMode.CLIP_EDIT else CapCutToolMode.ROOT
                                onToolModeChange(backMode)
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(ObsidianElevated)
                                .testTag("sheet_done_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "Done", tint = InkPrimary, modifier = Modifier.size(17.dp))
                        }
                    }

                    when (toolMode) {
                        CapCutToolMode.SPEED -> SpeedRampCurveSheet(state, project, selectedClip, viewModel)
                        CapCutToolMode.ANIMATION -> CapCutAnimationsPickerSheet(state, selectedClip, viewModel)
                        CapCutToolMode.KEYFRAME_GRAPH -> KeyframeCurveEditorSheet(state, project, selectedClip, viewModel)
                        CapCutToolMode.ADJUST_COLOR -> AdjustColorSheetContent(selectedClip, viewModel)
                        CapCutToolMode.COLOR_GRADING -> ColorGradingSheetContent(
                            state = state,
                            project = project,
                            selectedClip = selectedClip,
                            viewModel = viewModel,
                            customLuts = customLuts,
                            onOpenLutGallery = { onToolModeChange(CapCutToolMode.LUT_GALLERY) },
                            onImportLutFile = onImportLutFile
                        )
                        CapCutToolMode.LUT_GALLERY -> LutGallerySheet(
                            state = state,
                            project = project,
                            customLuts = customLuts,
                            viewModel = viewModel,
                            onImportLutFile = onImportLutFile
                        )
                        CapCutToolMode.MASK_STABILIZE -> SubjectMaskSheetContent(state, project, selectedClip, viewModel)
                        CapCutToolMode.CHROMA_KEY -> ChromaKeySheet(state, project, selectedClip, viewModel, onPickChromaBackdrop)
                        CapCutToolMode.AI_UPSCALE -> SuperResolutionSheet(state, project, selectedClip, viewModel)
                        CapCutToolMode.VOICE_CHANGER -> VoiceChangerSheet(state, project, selectedClip, viewModel, onPickVoiceAudio)
                        CapCutToolMode.MOTION_TRACK -> MotionTrackingSheet(state, project, selectedClip, viewModel)
                        CapCutToolMode.STABILIZE -> StabilizerSheet(state, project, selectedClip, viewModel)
                        CapCutToolMode.SCENE_CUT -> SceneCutSheet(state, project, selectedClip, viewModel)
                        CapCutToolMode.AUTO_REFRAME -> AutoReframeSheet(state, project, selectedClip, viewModel)
                        CapCutToolMode.AUDIO -> AudioStudioSheetContent(state, project, selectedClip, viewModel, onPickMusicFile)
                        CapCutToolMode.TEXT -> TextCaptionsSheetContent(
                            state = state,
                            project = project,
                            viewModel = viewModel,
                            onOpenManualAdd = { showManualCaptionDialog = true },
                            onOpenAiCaptions = { showAiCaptionDialog = true },
                            onOpenTranslate = { showTranslateDialog = true },
                            onEditCaption = { editCaptionTarget = it }
                        )
                        CapCutToolMode.STICKERS -> StickersSheetContent(viewModel)
                        CapCutToolMode.OVERLAY -> OverlayPipSheetContent(
                            selectedClip = selectedClip,
                            viewModel = viewModel,
                            onPickOverlayMedia = onPickOverlayMedia,
                            onQuickAddPip = { viewModel.addOverlayClip(context, null, "IMAGE") }
                        )
                        CapCutToolMode.FILTERS -> CapCutFiltersPickerSheet(state, project, viewModel)
                        CapCutToolMode.EFFECTS -> CapCutEffectsPickerSheet(state, project, viewModel)
                        CapCutToolMode.TRANSITIONS -> CapCutTransitionsPickerSheet(state, project, viewModel)
                        CapCutToolMode.CANVAS -> CanvasBgSheetContent(project, selectedClip, viewModel)
                        CapCutToolMode.AI_STUDIO -> AiStudioSheetContent(
                            onOpenAutoReframe = { onToolModeChange(CapCutToolMode.AUTO_REFRAME) },
                            onOpenSceneCut = { onToolModeChange(CapCutToolMode.SCENE_CUT) },
                            onOpenStabilize = { onToolModeChange(CapCutToolMode.STABILIZE) },
                            onOpenMotionTrack = { onToolModeChange(CapCutToolMode.MOTION_TRACK) },
                            onOpenVoiceChanger = { onToolModeChange(CapCutToolMode.VOICE_CHANGER) },
                            onOpenChromaKey = { onToolModeChange(CapCutToolMode.CHROMA_KEY) },
                            onOpenUpscaler = { onToolModeChange(CapCutToolMode.AI_UPSCALE) },
                            onOpenSubjectMask = { onToolModeChange(CapCutToolMode.MASK_STABILIZE) },
                            onOpenAutoCut = { showAiAutoCutDialog = true },
                            onOpenBrollGen = { showAiBrollDialog = true },
                            onOpenAutoCaptions = { showAiCaptionDialog = true },
                            onOpenTranslate = { showTranslateDialog = true },
                            onRunEnhance = { mode -> viewModel.runAiEnhanceSelectedFrame(context, mode) }
                        )
                        else -> Unit
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = ObsidianOutlineSubtle)

        // 2. CapCut Bottom Icon Bar: Complete 10-Tool Main Dock OR Clip Secondary Sub-Bar
        if (isClipSubMenu) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianSurfaceVariant)
                        .clickable { onToolModeChange(CapCutToolMode.ROOT) }
                        .testTag("editor_toolbar_back"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = InkPrimary, modifier = Modifier.size(22.dp))
                }

                Spacer(Modifier.width(6.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    contentPadding = PaddingValues(end = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item { CapCutDockIcon(Icons.Rounded.ContentCut, "Split", InkPrimary, "tool_split") { viewModel.splitClipAtPlayhead() } }
                    item {
                        CapCutDockIcon(
                            Icons.Rounded.BurstMode,
                            "Scene Cut",
                            if (toolMode == CapCutToolMode.SCENE_CUT || state.detectedSceneCuts.isNotEmpty()) NeonMagenta else InkPrimary,
                            "tool_scene_cut"
                        ) {
                            onToolModeChange(CapCutToolMode.SCENE_CUT)
                        }
                    }
                    item {
                        CapCutDockIcon(
                            Icons.Rounded.CropFree,
                            "Reframe",
                            if (toolMode == CapCutToolMode.AUTO_REFRAME || selectedClip?.autoReframeEnabled == true) NeonCyan else InkPrimary,
                            "tool_auto_reframe"
                        ) {
                            onToolModeChange(CapCutToolMode.AUTO_REFRAME)
                        }
                    }
                    item {
                        CapCutDockIcon(Icons.Rounded.Speed, "Speed", if (toolMode == CapCutToolMode.SPEED) NeonCyan else InkPrimary, "tool_speed") {
                            onToolModeChange(CapCutToolMode.SPEED)
                        }
                    }
                    item {
                        CapCutDockIcon(Icons.Rounded.Animation, "Animation", if (toolMode == CapCutToolMode.ANIMATION) NeonCyan else InkPrimary, "tool_animation") {
                            onToolModeChange(CapCutToolMode.ANIMATION)
                        }
                    }
                    item {
                        CapCutDockIcon(Icons.Rounded.AutoGraph, "Graphs", if (toolMode == CapCutToolMode.KEYFRAME_GRAPH) NeonCyan else InkPrimary, "tool_keyframe_graphs") {
                            onToolModeChange(CapCutToolMode.KEYFRAME_GRAPH)
                        }
                    }
                    item { CapCutDockIcon(Icons.Rounded.DeleteOutline, "Delete", StudioError, "tool_delete") { viewModel.deleteSelectedClip() } }
                    item { CapCutDockIcon(Icons.Rounded.Opacity, "Opacity", InkPrimary, "tool_opacity") { onToolModeChange(CapCutToolMode.OVERLAY) } }
                    item {
                        CapCutDockIcon(
                            Icons.Rounded.MovieFilter,
                            "3D LUTs",
                            if (toolMode == CapCutToolMode.LUT_GALLERY || project.activeLut != "none") Color(0xFFFFB020) else InkPrimary,
                            "tool_lut_gallery"
                        ) {
                            onToolModeChange(CapCutToolMode.LUT_GALLERY)
                        }
                    }
                    item {
                        CapCutDockIcon(Icons.Rounded.Palette, "Grade", if (toolMode == CapCutToolMode.COLOR_GRADING) NeonCyan else InkPrimary, "tool_color_grading") {
                            onToolModeChange(CapCutToolMode.COLOR_GRADING)
                        }
                    }
                    item { CapCutDockIcon(Icons.Rounded.Tune, "Adjust", InkPrimary, "tool_adjust") { onToolModeChange(CapCutToolMode.ADJUST_COLOR) } }
                    item {
                        CapCutDockIcon(Icons.Rounded.Crop, "Mask", if (toolMode == CapCutToolMode.MASK_STABILIZE) NeonCyan else InkPrimary, "tool_mask") {
                            onToolModeChange(CapCutToolMode.MASK_STABILIZE)
                        }
                    }
                    item {
                        CapCutDockIcon(
                            Icons.Rounded.Colorize,
                            "Chroma",
                            if (toolMode == CapCutToolMode.CHROMA_KEY || selectedClip?.chromaKeyEnabled == true) Color(0xFF00D856) else InkPrimary,
                            "tool_chroma_key"
                        ) {
                            onToolModeChange(CapCutToolMode.CHROMA_KEY)
                        }
                    }
                    item {
                        CapCutDockIcon(
                            Icons.Rounded.Hd,
                            "4K AI",
                            if (toolMode == CapCutToolMode.AI_UPSCALE || selectedClip?.aiUpscaleEnabled == true) NeonCyan else InkPrimary,
                            "tool_ai_upscale"
                        ) {
                            onToolModeChange(CapCutToolMode.AI_UPSCALE)
                        }
                    }
                    item {
                        CapCutDockIcon(
                            Icons.Rounded.RecordVoiceOver,
                            "Voice",
                            if (toolMode == CapCutToolMode.VOICE_CHANGER || selectedClip?.voiceChangerEnabled == true) NeonViolet else InkPrimary,
                            "tool_voice_changer"
                        ) {
                            onToolModeChange(CapCutToolMode.VOICE_CHANGER)
                        }
                    }
                    item {
                        CapCutDockIcon(
                            Icons.Rounded.TrackChanges,
                            "Track",
                            if (toolMode == CapCutToolMode.MOTION_TRACK || selectedClip?.motionTrackEnabled == true) NeonCyan else InkPrimary,
                            "tool_motion_track"
                        ) {
                            onToolModeChange(CapCutToolMode.MOTION_TRACK)
                        }
                    }
                    item {
                        CapCutDockIcon(
                            Icons.Rounded.ScreenRotationAlt,
                            "Stabilize",
                            if (toolMode == CapCutToolMode.STABILIZE || selectedClip?.stabilizeEnabled == true) Color(0xFF00E676) else InkPrimary,
                            "tool_stabilize"
                        ) {
                            onToolModeChange(CapCutToolMode.STABILIZE)
                        }
                    }
                    item { CapCutDockIcon(Icons.Rounded.ContentCopy, "Copy", InkPrimary, "tool_dup") { viewModel.duplicateSelectedClip() } }
                    item { CapCutDockIcon(Icons.Rounded.SwapHoriz, "Replace", InkPrimary, "tool_replace", onReplaceClipMedia) }
                    item {
                        CapCutDockIcon(
                            Icons.Rounded.History,
                            if (selectedClip?.reversed == true) "Rev ON" else "Reverse",
                            if (selectedClip?.reversed == true) NeonCyan else InkPrimary,
                            "tool_reverse"
                        ) { viewModel.updateSelectedClip { it.copy(reversed = !it.reversed) } }
                    }
                    item {
                        CapCutDockIcon(
                            Icons.Rounded.AcUnit,
                            if (selectedClip?.frozen == true) "Frozen" else "Freeze",
                            if (selectedClip?.frozen == true) NeonCyan else InkPrimary,
                            "tool_freeze"
                        ) { viewModel.updateSelectedClip { it.copy(frozen = !it.frozen) } }
                    }
                    item {
                        CapCutDockIcon(Icons.Rounded.RotateRight, "Rotate", InkPrimary, "tool_rotate") {
                            viewModel.updateSelectedClip { it.copy(rotationDeg = (it.rotationDeg + 90L) % 360L) }
                        }
                    }
                    item {
                        CapCutDockIcon(Icons.Rounded.Flip, "Mirror", InkPrimary, "tool_flip") {
                            viewModel.updateSelectedClip { it.copy(flipHorizontal = !it.flipHorizontal) }
                        }
                    }
                    item { CapCutDockIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Move L", InkSecondary, "tool_move_l") { viewModel.moveSelectedClip(-1) } }
                    item { CapCutDockIcon(Icons.AutoMirrored.Rounded.ArrowForward, "Move R", InkSecondary, "tool_move_r") { viewModel.moveSelectedClip(1) } }
                }
            }
        } else {
            // COMPLETE 10-TOOL CAPCUT MAIN BOTTOM DOCK
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item { CapCutDockIcon(Icons.Rounded.ContentCut, "Edit", InkPrimary, "editor_dock_edit") { onToolModeChange(CapCutToolMode.CLIP_EDIT) } }
                item {
                    CapCutDockIcon(
                        Icons.Rounded.MovieFilter,
                        "3D LUTs",
                        if (toolMode == CapCutToolMode.LUT_GALLERY || project.activeLut != "none") Color(0xFFFFB020) else InkPrimary,
                        "editor_dock_lut_gallery"
                    ) {
                        onToolModeChange(if (toolMode == CapCutToolMode.LUT_GALLERY) CapCutToolMode.ROOT else CapCutToolMode.LUT_GALLERY)
                    }
                }
                item {
                    CapCutDockIcon(
                        Icons.Rounded.BurstMode,
                        "Scene Cut",
                        if (toolMode == CapCutToolMode.SCENE_CUT || state.detectedSceneCuts.isNotEmpty()) NeonMagenta else InkPrimary,
                        "editor_dock_scene_cut"
                    ) {
                        onToolModeChange(if (toolMode == CapCutToolMode.SCENE_CUT) CapCutToolMode.ROOT else CapCutToolMode.SCENE_CUT)
                    }
                }
                item {
                    CapCutDockIcon(
                        Icons.Rounded.CropFree,
                        "Reframe",
                        if (toolMode == CapCutToolMode.AUTO_REFRAME || selectedClip?.autoReframeEnabled == true) NeonCyan else InkPrimary,
                        "editor_dock_auto_reframe"
                    ) {
                        onToolModeChange(if (toolMode == CapCutToolMode.AUTO_REFRAME) CapCutToolMode.ROOT else CapCutToolMode.AUTO_REFRAME)
                    }
                }
                item {
                    val hasSpeedRamp = selectedClip != null && (selectedClip.speedCurve != "NONE" || selectedClip.speedRampPoints.size >= 2)
                    CapCutDockIcon(
                        Icons.Rounded.Speed,
                        "Speed",
                        if (toolMode == CapCutToolMode.SPEED || hasSpeedRamp) NeonCyan else InkPrimary,
                        "editor_dock_speed"
                    ) {
                        onToolModeChange(if (toolMode == CapCutToolMode.SPEED) CapCutToolMode.ROOT else CapCutToolMode.SPEED)
                    }
                }
                item {
                    CapCutDockIcon(
                        Icons.Rounded.Colorize,
                        "Chroma",
                        if (toolMode == CapCutToolMode.CHROMA_KEY || selectedClip?.chromaKeyEnabled == true) Color(0xFF00D856) else InkPrimary,
                        "editor_dock_chroma_key"
                    ) {
                        onToolModeChange(if (toolMode == CapCutToolMode.CHROMA_KEY) CapCutToolMode.ROOT else CapCutToolMode.CHROMA_KEY)
                    }
                }
                item {
                    CapCutDockIcon(
                        Icons.Rounded.Hd,
                        "4K AI",
                        if (toolMode == CapCutToolMode.AI_UPSCALE || selectedClip?.aiUpscaleEnabled == true) NeonCyan else InkPrimary,
                        "editor_dock_ai_upscale"
                    ) {
                        onToolModeChange(if (toolMode == CapCutToolMode.AI_UPSCALE) CapCutToolMode.ROOT else CapCutToolMode.AI_UPSCALE)
                    }
                }
                item {
                    CapCutDockIcon(
                        Icons.Rounded.ScreenRotationAlt,
                        "Stabilize",
                        if (toolMode == CapCutToolMode.STABILIZE || selectedClip?.stabilizeEnabled == true) Color(0xFF00E676) else InkPrimary,
                        "editor_dock_stabilize"
                    ) {
                        onToolModeChange(if (toolMode == CapCutToolMode.STABILIZE) CapCutToolMode.ROOT else CapCutToolMode.STABILIZE)
                    }
                }
                item {
                    CapCutDockIcon(
                        Icons.Rounded.TrackChanges,
                        "Track",
                        if (toolMode == CapCutToolMode.MOTION_TRACK || selectedClip?.motionTrackEnabled == true) NeonCyan else InkPrimary,
                        "editor_dock_motion_track"
                    ) {
                        onToolModeChange(if (toolMode == CapCutToolMode.MOTION_TRACK) CapCutToolMode.ROOT else CapCutToolMode.MOTION_TRACK)
                    }
                }
                item {
                    CapCutDockIcon(
                        Icons.Rounded.RecordVoiceOver,
                        "Voice",
                        if (toolMode == CapCutToolMode.VOICE_CHANGER || selectedClip?.voiceChangerEnabled == true) NeonViolet else InkPrimary,
                        "editor_dock_voice_changer"
                    ) {
                        onToolModeChange(if (toolMode == CapCutToolMode.VOICE_CHANGER) CapCutToolMode.ROOT else CapCutToolMode.VOICE_CHANGER)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.MusicNote, "Audio", if (toolMode == CapCutToolMode.AUDIO) NeonCyan else InkPrimary, "editor_dock_audio") {
                        onToolModeChange(if (toolMode == CapCutToolMode.AUDIO) CapCutToolMode.ROOT else CapCutToolMode.AUDIO)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.TextFields, "Text", if (toolMode == CapCutToolMode.TEXT) NeonCyan else InkPrimary, "editor_dock_captions") {
                        onToolModeChange(if (toolMode == CapCutToolMode.TEXT) CapCutToolMode.ROOT else CapCutToolMode.TEXT)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.EmojiEmotions, "Stickers", if (toolMode == CapCutToolMode.STICKERS) NeonCyan else InkPrimary, "editor_dock_stickers") {
                        onToolModeChange(if (toolMode == CapCutToolMode.STICKERS) CapCutToolMode.ROOT else CapCutToolMode.STICKERS)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.Layers, "Overlay", if (toolMode == CapCutToolMode.OVERLAY) NeonCyan else InkPrimary, "editor_dock_overlay") {
                        onToolModeChange(if (toolMode == CapCutToolMode.OVERLAY) CapCutToolMode.ROOT else CapCutToolMode.OVERLAY)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.AutoAwesome, "Effects", if (toolMode == CapCutToolMode.EFFECTS) NeonCyan else InkPrimary, "editor_dock_effects") {
                        onToolModeChange(if (toolMode == CapCutToolMode.EFFECTS) CapCutToolMode.ROOT else CapCutToolMode.EFFECTS)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.Compare, "Transition", if (toolMode == CapCutToolMode.TRANSITIONS) NeonCyan else InkPrimary, "editor_dock_transitions") {
                        onToolModeChange(if (toolMode == CapCutToolMode.TRANSITIONS) CapCutToolMode.ROOT else CapCutToolMode.TRANSITIONS)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.FilterVintage, "Filters", if (toolMode == CapCutToolMode.FILTERS) NeonCyan else InkPrimary, "editor_dock_visuals") {
                        onToolModeChange(if (toolMode == CapCutToolMode.FILTERS) CapCutToolMode.ROOT else CapCutToolMode.FILTERS)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.Palette, "Grade", if (toolMode == CapCutToolMode.COLOR_GRADING) NeonCyan else InkPrimary, "editor_dock_color_grading") {
                        onToolModeChange(if (toolMode == CapCutToolMode.COLOR_GRADING) CapCutToolMode.ROOT else CapCutToolMode.COLOR_GRADING)
                    }
                }
                item {
                    CapCutDockIcon(
                        Icons.Rounded.CenterFocusStrong,
                        "AI Mask",
                        if (toolMode == CapCutToolMode.MASK_STABILIZE || selectedClip?.aiMaskEnabled == true) NeonCyan else InkPrimary,
                        "editor_dock_ai_mask"
                    ) {
                        onToolModeChange(if (toolMode == CapCutToolMode.MASK_STABILIZE) CapCutToolMode.ROOT else CapCutToolMode.MASK_STABILIZE)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.Tune, "Adjust", if (toolMode == CapCutToolMode.ADJUST_COLOR) NeonCyan else InkPrimary, "editor_dock_adjust") {
                        onToolModeChange(if (toolMode == CapCutToolMode.ADJUST_COLOR) CapCutToolMode.ROOT else CapCutToolMode.ADJUST_COLOR)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.AspectRatio, "Canvas", if (toolMode == CapCutToolMode.CANVAS) NeonCyan else InkPrimary, "editor_dock_canvas") {
                        onToolModeChange(if (toolMode == CapCutToolMode.CANVAS) CapCutToolMode.ROOT else CapCutToolMode.CANVAS)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.AutoGraph, "Curves", if (toolMode == CapCutToolMode.KEYFRAME_GRAPH) NeonCyan else InkPrimary, "editor_dock_keyframe_curves") {
                        onToolModeChange(if (toolMode == CapCutToolMode.KEYFRAME_GRAPH) CapCutToolMode.ROOT else CapCutToolMode.KEYFRAME_GRAPH)
                    }
                }
                item {
                    CapCutDockIcon(Icons.Rounded.AutoFixHigh, "AI Studio", if (toolMode == CapCutToolMode.AI_STUDIO) NeonMagenta else NeonCyan, "editor_dock_ai_tools") {
                        onToolModeChange(if (toolMode == CapCutToolMode.AI_STUDIO) CapCutToolMode.ROOT else CapCutToolMode.AI_STUDIO)
                    }
                }
            }
        }
    }

    // --- Interactive Dialogs ---
    if (showManualCaptionDialog) {
        SinglePromptDialog(
            title = "Add text at playhead",
            hint = "Enter text or subtitle...",
            confirmLabel = "Add",
            accent = NeonCyan,
            onDismiss = { showManualCaptionDialog = false },
            onConfirm = { text ->
                viewModel.addManualCaption(text)
                showManualCaptionDialog = false
            }
        )
    }

    editCaptionTarget?.let { target ->
        SinglePromptDialog(
            title = "Edit caption",
            hint = "Caption text",
            initialValue = target.text,
            confirmLabel = "Save",
            accent = NeonCyan,
            onDismiss = { editCaptionTarget = null },
            onConfirm = { newText ->
                viewModel.updateCaptionText(target.captionId, newText)
                editCaptionTarget = null
            }
        )
    }

    if (showAiCaptionDialog) {
        SinglePromptDialog(
            title = "AI Auto-Captions",
            hint = "Dialogue, topic, or voiceover script...",
            confirmLabel = "Generate",
            accent = NeonCyan,
            onDismiss = { showAiCaptionDialog = false },
            onConfirm = { prompt ->
                showAiCaptionDialog = false
                viewModel.runAiAutoCaptions(context, prompt)
            }
        )
    }

    if (showAiAutoCutDialog) {
        SinglePromptDialog(
            title = "AI Auto-Cut & Beat Sync",
            hint = "Describe edit style (e.g., Fast neon street reel)",
            confirmLabel = "Auto-Cut",
            accent = NeonCyan,
            onDismiss = { showAiAutoCutDialog = false },
            onConfirm = { brief ->
                showAiAutoCutDialog = false
                viewModel.runAiSceneAutoCut(context, brief)
            }
        )
    }

    if (showAiBrollDialog) {
        SinglePromptDialog(
            title = "AI B-Roll Layer",
            hint = "Describe visual frame to insert on timeline...",
            confirmLabel = "Generate",
            accent = NeonCyan,
            onDismiss = { showAiBrollDialog = false },
            onConfirm = { prompt ->
                showAiBrollDialog = false
                viewModel.runAiGenerateOverlayClip(context, prompt)
            }
        )
    }

    if (showTranslateDialog) {
        AlertDialog(
            onDismissRequest = { showTranslateDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Translate Captions", color = InkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select target language:", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioCatalog.translationLanguages) { lang ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    showTranslateDialog = false
                                    viewModel.runAiTranslateCaptions(lang)
                                },
                                label = { Text(lang) }
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTranslateDialog = false }) { Text("Close", color = InkSecondary) }
            }
        )
    }
}

@Composable
private fun CapCutDockIcon(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .width(60.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 10.sp, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SinglePromptDialog(
    title: String,
    hint: String,
    confirmLabel: String,
    accent: Color,
    initialValue: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var input by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text(title, color = InkPrimary) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { if (it.length <= 240) input = it },
                label = { Text(hint) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (input.isNotBlank()) onConfirm(input) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianVoid)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSecondary) }
        }
    )
}
