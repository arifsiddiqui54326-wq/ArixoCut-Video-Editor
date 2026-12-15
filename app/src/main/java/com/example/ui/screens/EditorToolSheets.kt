package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BurstMode
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotationAlt
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiEnhanceMode
import com.example.data.model.CaptionSegment
import com.example.data.model.StudioCatalog
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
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
import com.example.ui.theme.SubtitleFonts
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel

@Composable
internal fun SpeedSheetContent(
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    var tab by remember { mutableIntStateOf(0) }
    SheetTabRow(listOf("Normal", "Curve"), tab) { tab = it }

    if (tab == 0) {
        val speedVal = (selectedClip?.speed ?: project.playbackSpeed).toFloat()
        val presets = listOf(0.25f, 0.5f, 1.0f, 1.5f, 2.0f, 4.0f, 8.0f)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("%.2fx".format(speedVal), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonCyan, modifier = Modifier.width(44.dp))
            Slider(
                value = speedVal.coerceIn(0.1f, 8.0f),
                onValueChange = { spd ->
                    viewModel.updateSelectedClip(recordUndo = false) { it.copy(speed = spd.toDouble(), speedCurve = "NONE") }
                    viewModel.setGlobalSpeed(spd)
                },
                valueRange = 0.1f..8.0f,
                colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = NeonCyan, inactiveTrackColor = ObsidianOutline),
                modifier = Modifier.weight(1f).height(26.dp)
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets) { p ->
                CapCutPill("${p}x", kotlin.math.abs(speedVal - p) < 0.08f) {
                    viewModel.updateSelectedClip { it.copy(speed = p.toDouble(), speedCurve = "NONE") }
                    viewModel.setGlobalSpeed(p)
                }
            }
        }
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioCatalog.speedCurves) { curve ->
                val selected = (selectedClip?.speedCurve ?: "NONE") == curve.id
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(66.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianSurfaceVariant)
                        .border(if (selected) 1.5.dp else 0.dp, if (selected) NeonCyan else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { viewModel.applySpeedCurve(curve) }
                        .padding(6.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                        val pts = curve.points
                        if (pts.size >= 2) {
                            val stepX = size.width / (pts.size - 1)
                            val path = Path().apply {
                                pts.forEachIndexed { idx, v ->
                                    val x = idx * stepX
                                    val y = size.height * (1f - v)
                                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                                }
                            }
                            drawPath(path, color = if (selected) NeonCyan else InkSecondary, style = Stroke(width = 3f, cap = StrokeCap.Round))
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(curve.name, fontSize = 10.sp, color = if (selected) NeonCyan else InkPrimary, maxLines = 1)
                }
            }
        }
    }
}


@Composable
internal fun AdjustColorSheetContent(
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    var activeProp by remember { mutableIntStateOf(0) }
    val props = listOf(
        "Brightness", "Contrast", "Saturation", "Exposure",
        "Warmth", "Tint", "Vignette", "Grain", "Fade", "Opacity"
    )

    val currentValue: Float = when (activeProp) {
        0 -> (selectedClip?.brightness ?: 0.0).toFloat()
        1 -> (selectedClip?.contrast ?: 0.0).toFloat()
        2 -> (selectedClip?.saturation ?: 0.0).toFloat()
        3 -> (selectedClip?.exposure ?: 0.0).toFloat()
        4 -> (selectedClip?.warmth ?: 0.0).toFloat()
        5 -> (selectedClip?.tint ?: 0.0).toFloat()
        6 -> (selectedClip?.vignette ?: 0.0).toFloat()
        7 -> (selectedClip?.grain ?: 0.0).toFloat()
        8 -> (selectedClip?.fade ?: 0.0).toFloat()
        else -> (selectedClip?.opacity ?: 1.0).toFloat()
    }
    val range: ClosedFloatingPointRange<Float> = when (activeProp) {
        0, 1, 3, 4, 5 -> -0.5f..0.5f
        2 -> -1.0f..1.0f
        else -> 0.0f..1.0f
    }
    val displayNumber = when (activeProp) {
        0, 1, 3, 4, 5 -> (currentValue * 100).toInt()
        2 -> (currentValue * 50).toInt()
        else -> (currentValue * 100).toInt()
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "${props[activeProp]} $displayNumber",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = NeonCyan,
            modifier = Modifier.width(88.dp)
        )
        Slider(
            value = currentValue.coerceIn(range.start, range.endInclusive),
            onValueChange = { v ->
                viewModel.updateSelectedClip(recordUndo = false) { c ->
                    when (activeProp) {
                        0 -> c.copy(brightness = v.toDouble())
                        1 -> c.copy(contrast = v.toDouble())
                        2 -> c.copy(saturation = v.toDouble())
                        3 -> c.copy(exposure = v.toDouble())
                        4 -> c.copy(warmth = v.toDouble())
                        5 -> c.copy(tint = v.toDouble())
                        6 -> c.copy(vignette = v.toDouble())
                        7 -> c.copy(grain = v.toDouble())
                        8 -> c.copy(fade = v.toDouble())
                        else -> c.copy(opacity = v.toDouble())
                    }
                }
            },
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = NeonCyan, inactiveTrackColor = ObsidianOutline),
            modifier = Modifier.weight(1f).height(26.dp)
        )
        IconButton(
            onClick = { viewModel.resetColorAdjustments() },
            modifier = Modifier.size(30.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Reset adjustments", tint = InkSecondary, modifier = Modifier.size(16.dp))
        }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items(props.indices.toList()) { idx ->
            CapCutPill(props[idx], activeProp == idx) { activeProp = idx }
        }
    }
}

@Composable
internal fun OverlayPipSheetContent(
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel,
    onPickOverlayMedia: () -> Unit,
    onQuickAddPip: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CapCutPill("+ Gallery PIP", true, accent = NeonCyan, tag = "add_gallery_pip_btn", onClick = onPickOverlayMedia)
        CapCutPill("+ Quick PIP", false, accent = NeonMagenta, tag = "add_quick_pip_btn", onClick = onQuickAddPip)
        CapCutPill(
            text = if (selectedClip?.chromaKeyEnabled == true) "Chroma ON" else "Remove BG",
            selected = selectedClip?.chromaKeyEnabled == true,
            accent = StudioEmerald
        ) {
            viewModel.updateSelectedClip { it.copy(chromaKeyEnabled = !it.chromaKeyEnabled) }
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Opacity ${((selectedClip?.opacity ?: 1.0) * 100).toInt()}%", fontSize = 11.sp, color = InkSecondary, modifier = Modifier.width(76.dp))
        Slider(
            value = (selectedClip?.opacity ?: 1.0).toFloat(),
            onValueChange = { v -> viewModel.updateSelectedClip(recordUndo = false) { it.copy(opacity = v.toDouble()) } },
            valueRange = 0.05f..1f,
            colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = NeonMagenta, inactiveTrackColor = ObsidianOutline),
            modifier = Modifier.weight(1f).height(24.dp)
        )
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items(StudioCatalog.blendModes) { mode ->
            CapCutPill(
                text = mode.lowercase().replaceFirstChar { it.uppercase() },
                selected = (selectedClip?.blendMode ?: "NORMAL") == mode
            ) {
                viewModel.updateSelectedClip { it.copy(blendMode = mode) }
            }
        }
    }
}

@Composable
internal fun StickersSheetContent(
    viewModel: EditorViewModel
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(StudioCatalog.stickers) { stk ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianSurfaceVariant)
                    .clickable { viewModel.addStickerAtPlayhead(stk) }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("sticker_${stk.id}")
            ) {
                Text(
                    text = stk.glyph,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(stk.colorHex)
                )
                Spacer(Modifier.height(3.dp))
                Text(stk.label, fontSize = 9.sp, color = InkSecondary)
            }
        }
    }
}

@Composable
internal fun MaskStabilizeSheetContent(
    project: VideoProject,
    selectedClip: TimelineClip?,
    autoFrame: Boolean,
    viewModel: EditorViewModel
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        item { CapCutPill("Auto-Frame", autoFrame) { viewModel.toggleAutoFrame() } }
        item { CapCutPill("Reset Transform", false) { viewModel.resetSelectedClipTransform() } }
        items(StudioCatalog.maskShapes) { mask ->
            CapCutPill(
                text = mask.lowercase().replaceFirstChar { it.uppercase() },
                selected = (selectedClip?.maskShape ?: "NONE") == mask
            ) { viewModel.updateSelectedClip { it.copy(maskShape = mask) } }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Stabilize ${(project.stabilizationLevel * 100).toInt()}%", fontSize = 11.sp, color = InkSecondary, modifier = Modifier.width(78.dp))
        Slider(
            value = project.stabilizationLevel.toFloat(),
            onValueChange = { viewModel.setStabilization(it) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = NeonCyan, inactiveTrackColor = ObsidianOutline),
            modifier = Modifier.weight(1f).height(24.dp)
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Motion blur ${(project.motionBlurAmount * 100).toInt()}%", fontSize = 11.sp, color = InkSecondary, modifier = Modifier.width(78.dp))
        Slider(
            value = project.motionBlurAmount.toFloat(),
            onValueChange = { viewModel.setMotionBlur(it) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = NeonCyan, inactiveTrackColor = ObsidianOutline),
            modifier = Modifier.weight(1f).height(24.dp)
        )
    }
}

@Composable
internal fun AudioSheetContent(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    var tab by remember { mutableIntStateOf(0) }
    SheetTabRow(listOf("Volume & Fade", "Sound FX", "Voice FX", "Enhance"), tab) { tab = it }

    when (tab) {
        0 -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.updateSelectedClip { it.copy(muted = !it.muted) } },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (selectedClip?.muted == true) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Mute clip",
                        tint = if (selectedClip?.muted == true) StudioError else InkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text("${(project.volume * 100).toInt()}%", fontSize = 11.sp, color = InkPrimary, modifier = Modifier.width(38.dp))
                Slider(
                    value = project.volume.toFloat(),
                    onValueChange = { viewModel.setVolume(it) },
                    valueRange = 0f..2f,
                    colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = StudioEmerald, inactiveTrackColor = ObsidianOutline),
                    modifier = Modifier.weight(1f).height(24.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Fade In ${((selectedClip?.audioFadeInMs ?: 0L) / 1000f)}s", fontSize = 10.sp, color = InkSecondary, modifier = Modifier.width(74.dp))
                Slider(
                    value = (selectedClip?.audioFadeInMs ?: 0L).toFloat(),
                    onValueChange = { v -> viewModel.updateSelectedClip(recordUndo = false) { it.copy(audioFadeInMs = v.toLong()) } },
                    valueRange = 0f..3000f,
                    colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = NeonCyan, inactiveTrackColor = ObsidianOutline),
                    modifier = Modifier.weight(1f).height(22.dp)
                )
                Text("Out ${((selectedClip?.audioFadeOutMs ?: 0L) / 1000f)}s", fontSize = 10.sp, color = InkSecondary)
                Slider(
                    value = (selectedClip?.audioFadeOutMs ?: 0L).toFloat(),
                    onValueChange = { v -> viewModel.updateSelectedClip(recordUndo = false) { it.copy(audioFadeOutMs = v.toLong()) } },
                    valueRange = 0f..3000f,
                    colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = NeonCyan, inactiveTrackColor = ObsidianOutline),
                    modifier = Modifier.weight(1f).height(22.dp)
                )
            }
        }
        1 -> {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioCatalog.soundEffects) { sfx ->
                    CapCutPill(
                        text = "${sfx.name} (${sfx.durationLabel})",
                        selected = selectedClip?.sfxTag == sfx.name,
                        accent = StudioEmerald
                    ) { viewModel.applySoundEffect(sfx) }
                }
            }
        }
        2 -> {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioCatalog.audioEffects) { fx ->
                    CapCutPill(fx.name, state.activeAudioFx == fx.id) { viewModel.setAudioFx(fx.id) }
                }
            }
        }
        else -> {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { CapCutPill("AI Voice Clean", project.aiVoiceClean) { viewModel.toggleAiVoiceClean() } }
                item { CapCutPill("Reduce Noise", state.voiceReduction) { viewModel.toggleVoiceReduction() } }
                item { CapCutPill("Extract Audio", selectedClip?.audioExtracted == true) { viewModel.updateSelectedClip { it.copy(audioExtracted = !it.audioExtracted) } } }
                item { CapCutPill("Detect Beats (128 BPM)", project.beatSyncEnabled, accent = NeonMagenta) { viewModel.runBeatDetection(128) } }
            }
        }
    }
}

@Composable
internal fun TextCaptionsSheetContent(
    state: EditorUiState,
    project: VideoProject,
    viewModel: EditorViewModel,
    onOpenManualAdd: () -> Unit,
    onOpenAiCaptions: () -> Unit,
    onOpenTranslate: () -> Unit,
    onEditCaption: (CaptionSegment) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val activeCap = remember(project.captions, state.selectedCaptionId) {
        project.captions.firstOrNull { it.captionId == state.selectedCaptionId && it.itemType == "CAPTION" }
            ?: project.captions.firstOrNull { it.itemType == "CAPTION" }
    }
    val currentFontId = activeCap?.fontFamily ?: state.defaultCaptionFont
    val hasTrackAudio = remember(project.clips) {
        project.clips.any { (it.trackLayer == "MAIN" && it.mediaType == "VIDEO" && it.mediaUri.isNotBlank()) || (it.trackLayer == "AUDIO" && it.mediaUri.isNotBlank()) }
    }
    val languages = remember { listOf("English", "Hindi", "Hinglish", "Spanish", "Japanese", "Korean", "French", "Arabic") }

    SheetTabRow(listOf("AI Speech", "Fonts", "Style", "Animation", "Color & Size"), tab) { tab = it }

    when (tab) {
        0 -> {
            // Primary AI Speech-to-Subtitle CTA + Quick Actions
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(NeonCyan.copy(alpha = 0.22f))
                            .border(1.2.dp, NeonCyan, RoundedCornerShape(10.dp))
                            .clickable {
                                viewModel.runAiTranscribeTimelineSpeech(
                                    context = context,
                                    language = state.captionLanguage,
                                    fontFamily = currentFontId
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("editor_ai_transcribe_speech_btn")
                    ) {
                        Icon(
                            imageVector = if (hasTrackAudio) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                            contentDescription = "AI Transcribe Speech",
                            tint = NeonCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (hasTrackAudio) "AI Transcribe Video Speech" else "AI Auto-Subtitles",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }
                }
                item { CapCutPill("+ Text", false, accent = InkPrimary, tag = "add_manual_text_btn", onClick = onOpenManualAdd) }
                item { CapCutPill("From Script", false, accent = StudioAmber, tag = "editor_ai_autocaption_btn", onClick = onOpenAiCaptions) }
                item { CapCutPill("AI Translate", false, accent = NeonMagenta, tag = "editor_ai_translate_btn", onClick = onOpenTranslate) }
            }

            // Speech Language Selector Strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                item {
                    Text("Lang:", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                }
                items(languages) { lang ->
                    CapCutPill(
                        text = lang,
                        selected = state.captionLanguage == lang,
                        accent = NeonViolet
                    ) { viewModel.setCaptionLanguage(lang) }
                }
            }

            // Synchronized Subtitle Clips Strip
            val caps = project.captions.filter { it.itemType == "CAPTION" }
            if (caps.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(caps.take(14)) { cap ->
                        val isSel = cap.captionId == state.selectedCaptionId
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) NeonCyan.copy(alpha = 0.16f) else ObsidianElevated)
                                .border(
                                    width = if (isSel) 1.dp else 0.5.dp,
                                    color = if (isSel) NeonCyan else ObsidianOutline,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    viewModel.selectCaption(cap.captionId)
                                    viewModel.seekTo(cap.startMs)
                                    onEditCaption(cap)
                                }
                                .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = cap.text.take(22),
                                    fontSize = 11.sp,
                                    fontFamily = SubtitleFonts.fontFamilyFor(cap.fontFamily),
                                    color = InkPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${EditorViewModel.formatMs(cap.startMs)} • ${SubtitleFonts.displayNameFor(cap.fontFamily)}",
                                    fontSize = 9.sp,
                                    color = InkMuted,
                                    maxLines = 1
                                )
                            }
                            IconButton(onClick = { viewModel.deleteCaption(cap.captionId) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = StudioError, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
        }
        1 -> {
            // Custom Google Fonts Picker rendered live in each font's .ttf FontFamily
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SubtitleFonts.options) { opt ->
                    val selected = currentFontId.equals(opt.id, ignoreCase = true)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(96.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) NeonCyan.copy(alpha = 0.18f) else ObsidianSurfaceVariant)
                            .border(
                                width = if (selected) 1.5.dp else 0.8.dp,
                                color = if (selected) NeonCyan else ObsidianOutline,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { viewModel.updateCaptionFont(opt.id, applyToAll = true) }
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                            .testTag("subtitle_font_${opt.id.lowercase()}")
                    ) {
                        Text(
                            text = opt.sampleText,
                            fontFamily = opt.fontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) NeonCyan else InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "${opt.displayName} · ${opt.tag}",
                            fontSize = 9.sp,
                            color = if (selected) InkPrimary else InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        2 -> {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioCatalog.captionStyles) { (id, label) ->
                    CapCutPill(label, activeCap?.style == id) {
                        viewModel.updateCaptionStyle(id)
                    }
                }
            }
        }
        3 -> {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioCatalog.textAnimations) { (id, label) ->
                    CapCutPill(label, activeCap?.animation == id) {
                        viewModel.updateCaptionAnimation(id)
                    }
                }
            }
        }
        else -> {
            val sizeScale = (activeCap?.fontSizeScale ?: 1.0).toFloat()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Size ${(sizeScale * 100).toInt()}%", fontSize = 11.sp, color = NeonCyan, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(64.dp))
                Slider(
                    value = sizeScale.coerceIn(0.65f, 2.0f),
                    onValueChange = { viewModel.updateCaptionSize(it) },
                    valueRange = 0.65f..2.0f,
                    colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = NeonCyan, inactiveTrackColor = ObsidianOutline),
                    modifier = Modifier.weight(1f).height(24.dp)
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(StudioCatalog.textColors) { hex ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (activeCap?.colorHex == hex) 2.dp else 1.5.dp,
                                color = if (activeCap?.colorHex == hex) NeonCyan else ObsidianOutline,
                                shape = CircleShape
                            )
                            .clickable { viewModel.updateCaptionColor(hex) }
                    )
                }
            }
        }
    }
}


@Composable
internal fun CanvasBgSheetContent(
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    var tab by remember { mutableIntStateOf(0) }
    SheetTabRow(listOf("Aspect Ratio", "Background"), tab) { tab = it }

    if (tab == 0) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioCatalog.aspectRatios) { ratio ->
                CapCutPill(ratio, project.aspectRatio == ratio) { viewModel.setAspectRatio(ratio) }
            }
        }
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioCatalog.canvasBgModes) { mode ->
                CapCutPill(
                    text = mode.lowercase().replaceFirstChar { it.uppercase() },
                    selected = (selectedClip?.canvasBgMode ?: "BLACK") == mode
                ) { viewModel.setCanvasBackground(mode) }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(StudioCatalog.canvasColors) { hex ->
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (selectedClip?.canvasColorHex == hex) 2.dp else 1.dp,
                            color = if (selectedClip?.canvasColorHex == hex) NeonCyan else ObsidianOutline,
                            shape = CircleShape
                        )
                        .clickable { viewModel.setCanvasBackground("COLOR", hex) }
                )
            }
        }
    }
}

@Composable
internal fun AiStudioSheetContent(
    onOpenAutoReframe: () -> Unit = {},
    onOpenSceneCut: () -> Unit = {},
    onOpenStabilize: () -> Unit = {},
    onOpenMotionTrack: () -> Unit = {},
    onOpenVoiceChanger: () -> Unit = {},
    onOpenChromaKey: () -> Unit = {},
    onOpenUpscaler: () -> Unit = {},
    onOpenSubjectMask: () -> Unit = {},
    onOpenAutoCut: () -> Unit,
    onOpenBrollGen: () -> Unit,
    onOpenAutoCaptions: () -> Unit,
    onOpenTranslate: () -> Unit,
    onRunEnhance: (AiEnhanceMode) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { CapCutAiActionTile(Icons.Rounded.CropFree, "Reframe", NeonCyan, "ai_tool_auto_reframe", onOpenAutoReframe) }
        item { CapCutAiActionTile(Icons.Rounded.BurstMode, "Scene Cut", NeonMagenta, "ai_tool_scene_cut", onOpenSceneCut) }
        item { CapCutAiActionTile(Icons.Rounded.ScreenRotationAlt, "Gyro Stab", StudioEmerald, "ai_tool_stabilize", onOpenStabilize) }
        item { CapCutAiActionTile(Icons.Rounded.TrackChanges, "Motion Trk", NeonCyan, "ai_tool_motion_track", onOpenMotionTrack) }
        item { CapCutAiActionTile(Icons.Rounded.RecordVoiceOver, "Voice AI", NeonViolet, "ai_tool_voice_changer", onOpenVoiceChanger) }
        item { CapCutAiActionTile(Icons.Rounded.Colorize, "Chroma Key", Color(0xFF00D856), "ai_tool_chroma_key", onOpenChromaKey) }
        item { CapCutAiActionTile(Icons.Rounded.Hd, "4K Upscale", StudioEmerald, "ai_tool_upscale_4k", onOpenUpscaler) }
        item { CapCutAiActionTile(Icons.Rounded.CenterFocusStrong, "AI Mask", NeonCyan, "ai_tool_subject_mask", onOpenSubjectMask) }
        item { CapCutAiActionTile(Icons.Rounded.AutoAwesome, "Auto-Cut", NeonCyan, "ai_tool_autocut", onOpenAutoCut) }
        item { CapCutAiActionTile(Icons.Rounded.Image, "AI B-Roll", NeonMagenta, "ai_tool_broll", onOpenBrollGen) }
        item { CapCutAiActionTile(Icons.Rounded.ClosedCaption, "Auto-Cap", StudioAmber, "ai_tool_cap", onOpenAutoCaptions) }
        item { CapCutAiActionTile(Icons.Rounded.Translate, "Translate", NeonViolet, "ai_tool_trans", onOpenTranslate) }
        items(AiEnhanceMode.entries) { mode ->
            CapCutAiActionTile(
                icon = Icons.Rounded.AutoFixHigh,
                label = mode.label.removePrefix("AI "),
                accent = StudioEmerald,
                tag = "ai_enh_${mode.name.lowercase()}"
            ) { onRunEnhance(mode) }
        }
    }
}

@Composable
private fun SheetTabRow(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        tabs.forEachIndexed { idx, label ->
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected == idx) FontWeight.Bold else FontWeight.Normal,
                color = if (selected == idx) InkPrimary else InkMuted,
                modifier = Modifier.clickable { onSelect(idx) }
            )
        }
    }
}

@Composable
internal fun CapCutPill(
    text: String,
    selected: Boolean,
    accent: Color = NeonCyan,
    tag: String = "",
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.20f) else ObsidianSurfaceVariant)
            .border(1.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) accent else InkPrimary
        )
    }
}


@Composable
internal fun CapCutAiActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianSurfaceVariant)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 10.sp, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
