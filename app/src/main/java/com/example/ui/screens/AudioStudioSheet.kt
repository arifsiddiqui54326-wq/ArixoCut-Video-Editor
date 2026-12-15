package com.example.ui.screens

import android.media.audiofx.Equalizer
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.StudioCatalog
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.AudioDspEngine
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val BGM_PLAYER_TAG = "BackgroundMusicAudioHost"

@Composable
internal fun AudioStudioSheetContent(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel,
    onPickMusicFile: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    val bgmClip = remember(project.clips) { project.clips.firstOrNull { it.trackLayer == "AUDIO" } }

    // Sub-tab bar: Waveform & Beats | 5-Band EQ | Volume & Fade | SFX & Voice
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf("Waveform & Beats", "5-Band EQ", "Mix & Fade", "SFX & Voice").forEachIndexed { idx, label ->
            val isSel = activeTab == idx
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable { activeTab = idx }
                    .testTag("audio_tab_$idx")
            ) {
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSel) InkPrimary else InkMuted
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(2.dp)
                        .background(if (isSel) StudioEmerald else Color.Transparent, CircleShape)
                )
            }
        }
    }

    when (activeTab) {
        0 -> WaveformAndBeatSyncTab(
            state = state,
            project = project,
            bgmClip = bgmClip,
            onPickMusicFile = onPickMusicFile,
            onSelectBuiltIn = { track -> viewModel.selectBuiltInBgmTrack(context, track) },
            onRemoveBgm = { viewModel.removeBackgroundMusic() },
            onAutoDetectBeats = { sens -> viewModel.runAutoBeatSync(context, sens) },
            onToggleBeatAtPlayhead = { viewModel.toggleBeatMarkerAtPlayhead() },
            onJumpBeat = { dir -> viewModel.jumpToAdjacentBeat(dir) },
            onSeek = { ms -> viewModel.seekTo(ms) }
        )
        1 -> MultiBandEqualizerTab(
            state = state,
            playing = state.playing,
            onSelectPreset = { viewModel.applyEqPreset(it) },
            onBandChange = { idx, db -> viewModel.setEqBandGain(idx, db) },
            onReset = { viewModel.resetEq() }
        )
        2 -> MixAndFadeTab(project, selectedClip, viewModel)
        else -> SfxAndVoiceTab(state, project, selectedClip, viewModel)
    }
}

@Composable
private fun WaveformAndBeatSyncTab(
    state: EditorUiState,
    project: VideoProject,
    bgmClip: TimelineClip?,
    onPickMusicFile: () -> Unit,
    onSelectBuiltIn: (com.example.engine.StudioBgmTrack) -> Unit,
    onRemoveBgm: () -> Unit,
    onAutoDetectBeats: (Float) -> Unit,
    onToggleBeatAtPlayhead: () -> Unit,
    onJumpBeat: (Int) -> Unit,
    onSeek: (Long) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "wave_pulse")
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )

    val peaks = remember(state.audioWaveformPeaks, project.durationMs) {
        if (state.audioWaveformPeaks.isNotEmpty()) state.audioWaveformPeaks
        else AudioDspEngine.fallbackAnalysis(project.durationMs, state.audioBpm).waveformPeaks
    }
    val eqVisualMult = remember(state.eqBandsDb) { AudioDspEngine.eqVisualGainMultiplier(state.eqBandsDb) }
    val isPlayheadNearBeat = remember(project.beatMarkersMs, state.playheadMs) {
        project.beatMarkersMs.any { abs(it - state.playheadMs) <= 160L }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1. Background Music Picker Strip (Import Audio + 4 Synthesized Studio BGM Tracks)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "import_audio_btn") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioEmerald.copy(alpha = 0.20f))
                        .border(1.dp, StudioEmerald, RoundedCornerShape(10.dp))
                        .clickable(onClick = onPickMusicFile)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("audio_import_bgm_button")
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Import Music", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
            }

            items(AudioDspEngine.builtInBgmTracks, key = { it.id }) { track ->
                val isLoaded = bgmClip?.label == track.title
                val accent = Color(track.accentHex)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isLoaded) accent.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                        .border(
                            width = if (isLoaded) 1.2.dp else 0.6.dp,
                            color = if (isLoaded) accent else ObsidianOutline,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectBuiltIn(track) }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                        .testTag("audio_bgm_${track.id}")
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${track.title} · ${track.bpm}",
                        fontSize = 10.5.sp,
                        fontWeight = if (isLoaded) FontWeight.Bold else FontWeight.Medium,
                        color = if (isLoaded) InkPrimary else InkSecondary
                    )
                }
            }

            if (bgmClip != null) {
                item(key = "remove_bgm") {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(StudioError.copy(alpha = 0.16f))
                            .clickable(onClick = onRemoveBgm)
                            .testTag("audio_remove_bgm_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove music", tint = StudioError, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        // 2. High-Resolution Interactive Waveform Visualizer + Auto-Beat Sync Markers
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0A1418), Color(0xFF07090E))))
                .border(1.dp, StudioEmerald.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
        ) {
            val latestDur by rememberUpdatedState(project.durationMs.coerceAtLeast(3000L))

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onSeek((frac * latestDur).toLong())
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onSeek((frac * latestDur).toLong())
                        }
                    }
                    .testTag("audio_waveform_visualizer_canvas")
            ) {
                val w = size.width
                val h = size.height
                val midY = h * 0.56f
                val maxBarHalfH = h * 0.36f
                val totalDur = project.durationMs.coerceAtLeast(3000L).toFloat()
                val playFrac = (state.playheadMs / totalDur).coerceIn(0f, 1f)

                // Center zero-crossing reference line
                drawLine(
                    color = ObsidianOutline.copy(alpha = 0.45f),
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = 1f
                )

                // Mirrored High-Res Waveform Bars
                val barCount = peaks.size.coerceAtLeast(1)
                val slotW = w / barCount
                val barW = (slotW * 0.62f).coerceIn(1.6f, 5.5f)
                for (i in 0 until barCount) {
                    val xFrac = (i + 0.5f) / barCount
                    val isPlayed = xFrac <= playFrac
                    val livePulse = if (state.playing && abs(xFrac - playFrac) < 0.08f) {
                        1f + 0.16f * abs(sin(pulsePhase * 2.5f + i * 0.5f))
                    } else 1f
                    // Shape bass/mid/high dynamics subtly using EQ bands
                    val bandIdx = ((i * 5) / barCount).coerceIn(0, 4)
                    val bandBoost = 1f + (state.eqBandsDb.getOrElse(bandIdx) { 0f } / 28f)
                    val amp = (peaks[i] * eqVisualMult * bandBoost * livePulse).coerceIn(0.08f, 1f)
                    val halfH = amp * maxBarHalfH
                    val bx = i * slotW + (slotW - barW) / 2f

                    val barColor = when {
                        isPlayed -> if (amp > 0.72f) NeonCyan else StudioEmerald
                        else -> if (amp > 0.72f) NeonCyan.copy(alpha = 0.36f) else StudioEmerald.copy(alpha = 0.32f)
                    }

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(bx, midY - halfH),
                        size = Size(barW, halfH * 2f),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }

                // Auto-Beat Sync Markers (Golden vertical sync guides + diamond caps)
                if (project.beatSyncEnabled && project.beatMarkersMs.isNotEmpty()) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    project.beatMarkersMs.forEach { beatMs ->
                        val bx = (beatMs / totalDur).coerceIn(0f, 1f) * w
                        val isNearPlayhead = abs(beatMs - state.playheadMs) <= 120L
                        val markerColor = if (isNearPlayhead) NeonMagenta else StudioAmber
                        drawLine(
                            color = markerColor.copy(alpha = if (isNearPlayhead) 0.90f else 0.55f),
                            start = Offset(bx, 22f),
                            end = Offset(bx, h - 6f),
                            strokeWidth = if (isNearPlayhead) 2f else 1.2f,
                            pathEffect = if (isNearPlayhead) null else dash
                        )
                        val d = if (isNearPlayhead) 5.5f else 4f
                        val cy = 19f
                        val diamond = Path().apply {
                            moveTo(bx, cy - d)
                            lineTo(bx + d, cy)
                            lineTo(bx, cy + d)
                            lineTo(bx - d, cy)
                            close()
                        }
                        drawPath(diamond, color = markerColor)
                    }
                }

                // Live White Playhead Scanner Line
                val px = playFrac * w
                drawLine(InkPrimary, Offset(px, 6f), Offset(px, h - 4f), strokeWidth = 2f)
                drawCircle(InkPrimary, radius = 4f, center = Offset(px, 8f))
            }

            // Top-left Track & BPM HUD badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianVoid.copy(alpha = 0.80f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(12.dp))
                Text(
                    text = bgmClip?.label ?: "Timeline Audio",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "• ${state.audioBpm} BPM • ${project.beatMarkersMs.size} Beats",
                    fontSize = 9.5.sp,
                    color = StudioAmber
                )
            }

            if (state.audioAnalyzing) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianVoid.copy(alpha = 0.88f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(11.dp), color = NeonCyan, strokeWidth = 1.6.dp)
                    Spacer(Modifier.width(5.dp))
                    Text("Analyzing PCM...", fontSize = 9.5.sp, color = NeonCyan)
                }
            }
        }

        // 3. Auto-Beat Sync Action Controls + Sensitivity + < Beat / + Beat / Beat >
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Auto-Detect Beats CTA
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonMagenta.copy(alpha = 0.22f))
                    .border(1.dp, NeonMagenta, RoundedCornerShape(10.dp))
                    .clickable { onAutoDetectBeats(state.beatSensitivity) }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .testTag("audio_auto_beat_sync_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("Auto-Beats", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            }

            // Sensitivity Pills: Low / Med / High
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianElevated)
                    .border(0.6.dp, ObsidianOutline, RoundedCornerShape(10.dp))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf("Low" to 0.65f, "Med" to 1.0f, "High" to 1.38f).forEach { (label, sens) ->
                    val active = abs(state.beatSensitivity - sens) < 0.18f
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (active) StudioAmber.copy(alpha = 0.28f) else Color.Transparent)
                            .clickable { onAutoDetectBeats(sens) }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                            .testTag("beat_sens_${label.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) StudioAmber else InkSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // < Prev Beat | +/- Beat | Next Beat >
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
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onJumpBeat(-1) }
                        .testTag("audio_prev_beat_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous beat", tint = InkPrimary, modifier = Modifier.size(16.dp))
                }
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isPlayheadNearBeat) StudioAmber.copy(alpha = 0.28f) else Color.Transparent)
                        .clickable(onClick = onToggleBeatAtPlayhead)
                        .padding(horizontal = 6.dp)
                        .testTag("audio_toggle_beat_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPlayheadNearBeat) "− Beat" else "+ Beat",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPlayheadNearBeat) StudioAmber else InkPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onJumpBeat(1) }
                        .testTag("audio_next_beat_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next beat", tint = InkPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MultiBandEqualizerTab(
    state: EditorUiState,
    playing: Boolean,
    onSelectPreset: (com.example.engine.EqPreset) -> Unit,
    onBandChange: (bandIdx: Int, gainDb: Float) -> Unit,
    onReset: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "eq_meter")
    val meterPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "eq_phase"
    )

    val bands = remember(state.eqBandsDb) {
        if (state.eqBandsDb.size == 5) state.eqBandsDb else listOf(0f, 0f, 0f, 0f, 0f)
    }
    val bandColors = remember { listOf(NeonMagenta, StudioAmber, StudioEmerald, NeonCyan, NeonViolet) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1. 8 Pro EQ Presets + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(AudioDspEngine.eqPresets, key = { it.id }) { preset ->
                    val selected = state.eqPresetId == preset.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) NeonCyan.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                            .border(
                                width = if (selected) 1.dp else 0.5.dp,
                                color = if (selected) NeonCyan else ObsidianOutline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectPreset(preset) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("eq_preset_${preset.id.lowercase()}")
                    ) {
                        Text(
                            text = preset.name,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) NeonCyan else InkSecondary
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianElevated)
                    .clickable(onClick = onReset)
                    .testTag("eq_reset_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset EQ", tint = InkSecondary, modifier = Modifier.size(15.dp))
            }
        }

        // 2. 5-Band Studio Graphic Equalizer Board with Smooth Frequency Response Spline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0E1019), Color(0xFF07080D))))
                .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            // Smooth Frequency Response Curve + 0dB Reference Grid behind faders
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 14.dp, bottom = 18.dp)
            ) {
                val w = size.width
                val h = size.height
                val midY = h / 2f
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))

                // +12dB, 0dB, -12dB guide lines
                drawLine(ObsidianOutline.copy(alpha = 0.35f), Offset(0f, 4f), Offset(w, 4f), strokeWidth = 0.8f)
                drawLine(InkMuted.copy(alpha = 0.40f), Offset(0f, midY), Offset(w, midY), strokeWidth = 1.1f, pathEffect = dash)
                drawLine(ObsidianOutline.copy(alpha = 0.35f), Offset(0f, h - 4f), Offset(w, h - 4f), strokeWidth = 0.8f)

                // Compute smooth spline points across the 5 bands
                val pts = bands.mapIndexed { idx, db ->
                    val x = (idx + 0.5f) * (w / 5f)
                    val norm = ((db + 12f) / 24f).coerceIn(0f, 1f)
                    val y = (1f - norm) * (h - 12f) + 6f
                    Offset(x, y)
                }

                val curvePath = Path().apply {
                    moveTo(0f, pts.first().y)
                    lineTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.lastIndex) {
                        val p0 = pts[i]
                        val p1 = pts[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                    lineTo(w, pts.last().y)
                }

                val fillPath = Path().apply {
                    addPath(curvePath)
                    lineTo(w, midY)
                    lineTo(0f, midY)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.horizontalGradient(
                        listOf(
                            NeonMagenta.copy(alpha = 0.18f),
                            StudioEmerald.copy(alpha = 0.18f),
                            NeonCyan.copy(alpha = 0.22f),
                            NeonViolet.copy(alpha = 0.18f)
                        )
                    )
                )
                drawPath(
                    path = curvePath,
                    brush = Brush.horizontalGradient(listOf(NeonMagenta, StudioAmber, StudioEmerald, NeonCyan, NeonViolet)),
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 5 Interactive Vertical Band Faders
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AudioDspEngine.eqBands.forEachIndexed { idx, spec ->
                    val db = bands[idx]
                    val color = bandColors[idx]
                    val liveMeter = if (playing) {
                        (0.32f + 0.50f * abs(sin(meterPhase * (1.2f + idx * 0.35f) + idx)) + (db / 30f)).coerceIn(0.12f, 1f)
                    } else 0f

                    VerticalEqBandFader(
                        label = spec.label,
                        gainDb = db,
                        liveMeterLevel = liveMeter,
                        accent = color,
                        onGainChange = { newDb -> onBandChange(idx, newDb) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("eq_band_$idx")
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalEqBandFader(
    label: String,
    gainDb: Float,
    liveMeterLevel: Float,
    accent: Color,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "%+.0fdB".format(gainDb),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (abs(gainDb) > 0.4f) accent else InkMuted
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val norm = (1f - (offset.y / size.height.coerceAtLeast(1))).coerceIn(0f, 1f)
                        onGainChange((norm * 24f) - 12f)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val norm = (1f - (change.position.y / size.height.coerceAtLeast(1))).coerceIn(0f, 1f)
                        onGainChange((norm * 24f) - 12f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val trackTop = 8f
                val trackBot = size.height - 8f
                val trackH = (trackBot - trackTop).coerceAtLeast(1f)
                val midY = trackTop + trackH / 2f
                val norm = ((gainDb + 12f) / 24f).coerceIn(0f, 1f)
                val thumbY = trackTop + (1f - norm) * trackH

                // Background rail
                drawRoundRect(
                    color = ObsidianSurfaceVariant.copy(alpha = 0.85f),
                    topLeft = Offset(cx - 3.5f, trackTop),
                    size = Size(7f, trackH),
                    cornerRadius = CornerRadius(4f, 4f)
                )

                // Live animated spectrum meter glow when playing
                if (liveMeterLevel > 0.05f) {
                    val meterH = liveMeterLevel * trackH
                    drawRoundRect(
                        color = accent.copy(alpha = 0.24f),
                        topLeft = Offset(cx - 7f, trackBot - meterH),
                        size = Size(14f, meterH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }

                // Active dB bar from 0dB center to thumb
                val topY = minOf(midY, thumbY)
                val barH = abs(thumbY - midY).coerceAtLeast(2f)
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(cx - 3.5f, topY),
                    size = Size(7f, barH),
                    cornerRadius = CornerRadius(4f, 4f)
                )

                // Glowing tactile fader cap
                drawCircle(accent.copy(alpha = 0.28f), radius = 14f, center = Offset(cx, thumbY))
                drawCircle(ObsidianVoid, radius = 8f, center = Offset(cx, thumbY))
                drawCircle(InkPrimary, radius = 8f, center = Offset(cx, thumbY), style = Stroke(width = 2.4f))
                drawCircle(accent, radius = 3.5f, center = Offset(cx, thumbY))
            }
        }

        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkSecondary
        )
    }
}

@Composable
private fun MixAndFadeTab(
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Text("Master ${(project.volume * 100).toInt()}%", fontSize = 11.sp, color = InkPrimary, modifier = Modifier.width(74.dp))
            Slider(
                value = project.volume.toFloat(),
                onValueChange = { viewModel.setVolume(it) },
                valueRange = 0f..2f,
                colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = StudioEmerald, inactiveTrackColor = ObsidianOutline),
                modifier = Modifier.weight(1f).height(24.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Fade In %.1fs".format((selectedClip?.audioFadeInMs ?: 0L) / 1000f), fontSize = 10.sp, color = InkSecondary, modifier = Modifier.width(74.dp))
            Slider(
                value = (selectedClip?.audioFadeInMs ?: 0L).toFloat(),
                onValueChange = { v -> viewModel.updateSelectedClip(recordUndo = false) { it.copy(audioFadeInMs = v.toLong()) } },
                valueRange = 0f..3000f,
                colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = NeonCyan, inactiveTrackColor = ObsidianOutline),
                modifier = Modifier.weight(1f).height(22.dp)
            )
            Text("Out %.1fs".format((selectedClip?.audioFadeOutMs ?: 0L) / 1000f), fontSize = 10.sp, color = InkSecondary)
            Slider(
                value = (selectedClip?.audioFadeOutMs ?: 0L).toFloat(),
                onValueChange = { v -> viewModel.updateSelectedClip(recordUndo = false) { it.copy(audioFadeOutMs = v.toLong()) } },
                valueRange = 0f..3000f,
                colors = SliderDefaults.colors(thumbColor = InkPrimary, activeTrackColor = NeonCyan, inactiveTrackColor = ObsidianOutline),
                modifier = Modifier.weight(1f).height(22.dp)
            )
        }
    }
}

@Composable
private fun SfxAndVoiceTab(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(StudioCatalog.soundEffects) { sfx ->
                CapCutPill(
                    text = "${sfx.name} (${sfx.durationLabel})",
                    selected = selectedClip?.sfxTag == sfx.name,
                    accent = StudioEmerald
                ) { viewModel.applySoundEffect(sfx) }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            item { CapCutPill("AI Voice Clean", project.aiVoiceClean) { viewModel.toggleAiVoiceClean() } }
            item { CapCutPill("Reduce Noise", state.voiceReduction) { viewModel.toggleVoiceReduction() } }
            item { CapCutPill("Extract Audio", selectedClip?.audioExtracted == true) { viewModel.updateSelectedClip { it.copy(audioExtracted = !it.audioExtracted) } } }
            items(StudioCatalog.audioEffects) { fx ->
                CapCutPill(fx.name, state.activeAudioFx == fx.id) { viewModel.setAudioFx(fx.id) }
            }
        }
    }
}

/**
 * Real Media3 ExoPlayer + Android hardware 5-band Equalizer host for timeline background music.
 * Syncs with the timeline playhead, applies real Fade-In/Fade-Out volume envelopes, and routes
 * all 5 user-tuned EQ bands directly into android.media.audiofx.Equalizer in real time.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun BackgroundMusicAudioHost(
    bgmUri: String,
    playing: Boolean,
    playheadMs: Long,
    durationMs: Long,
    volume: Float,
    playbackSpeed: Float,
    fadeInMs: Long,
    fadeOutMs: Long,
    eqBandsDb: List<Float>
) {
    if (bgmUri.isBlank()) return
    val context = LocalContext.current

    val player = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    val equalizer = remember(player) {
        try {
            val sessionId = player.audioSessionId
            if (sessionId != 0) {
                Equalizer(0, sessionId).apply { enabled = true }
            } else null
        } catch (e: Exception) {
            Log.w(BGM_PLAYER_TAG, "Hardware Equalizer unavailable on this device: ${e.message}")
            null
        }
    }

    LaunchedEffect(bgmUri) {
        try {
            player.setMediaItem(MediaItem.fromUri(Uri.parse(bgmUri)))
            player.prepare()
        } catch (e: Exception) {
            Log.w(BGM_PLAYER_TAG, "Failed preparing BGM URI: ${e.message}")
        }
    }

    LaunchedEffect(playing) {
        player.playWhenReady = playing
    }

    LaunchedEffect(playheadMs, playing) {
        if (!playing && abs(player.currentPosition - playheadMs) > 220L) {
            player.seekTo(playheadMs.coerceAtLeast(0L))
        }
    }

    LaunchedEffect(volume, playbackSpeed, playheadMs, durationMs, fadeInMs, fadeOutMs) {
        val fadeInFactor = if (fadeInMs > 50L) (playheadMs.toFloat() / fadeInMs).coerceIn(0f, 1f) else 1f
        val remainingMs = (durationMs - playheadMs).coerceAtLeast(0L)
        val fadeOutFactor = if (fadeOutMs > 50L) (remainingMs.toFloat() / fadeOutMs).coerceIn(0f, 1f) else 1f
        val effectiveVol = (volume * fadeInFactor * fadeOutFactor).coerceIn(0f, 1f)
        player.volume = effectiveVol
        player.playbackParameters = PlaybackParameters(playbackSpeed.coerceIn(0.25f, 4f))
    }

    LaunchedEffect(eqBandsDb, equalizer) {
        val eq = equalizer ?: return@LaunchedEffect
        try {
            val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            for (b in 0 until numBands) {
                val srcIdx = ((b.toFloat() / numBands) * eqBandsDb.size).toInt().coerceIn(0, eqBandsDb.lastIndex)
                // Convert -12..+12 dB to hardware millibels clamped to supported range
                val targetMb = (eqBandsDb[srcIdx] * 100f).toInt().coerceIn(minMb, maxMb).toShort()
                eq.setBandLevel(b.toShort(), targetMb)
            }
        } catch (e: Exception) {
            Log.w(BGM_PLAYER_TAG, "Error applying EQ bands: ${e.message}")
        }
    }

    DisposableEffect(player, equalizer) {
        onDispose {
            try { equalizer?.release() } catch (_: Exception) {}
            try { player.release() } catch (_: Exception) {}
        }
    }
}
