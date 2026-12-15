package com.example.ui.screens

import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.VoiceChangerEngine
import com.example.engine.VoiceModulationConfig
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
internal fun VoiceChangerSheet(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel,
    onPickVoiceAudio: () -> Unit
) {
    val context = LocalContext.current
    val clip = selectedClip ?: project.clips.firstOrNull { it.trackLayer == "MAIN" }
    val enabled = clip?.voiceChangerEnabled == true
    val activePresetId = clip?.voicePresetId ?: "ORIGINAL"
    val activePreset = remember(activePresetId) { VoiceChangerEngine.findPreset(activePresetId) }
    val accent = Color(activePreset.accentHex)

    val pitch = (clip?.voicePitchSemitones ?: 0.0).toFloat()
    val formant = (clip?.voiceFormantShift ?: 0.0).toFloat()
    val robot = (clip?.voiceRobotMod ?: 0.0).toFloat()
    val reverb = (clip?.voiceReverbMix ?: 0.0).toFloat()
    val bass = (clip?.voiceBassBoost ?: 0.0).toFloat()
    val clarity = (clip?.voiceClarityDrive ?: 0.25).toFloat()
    val echo = (clip?.voiceEchoMix ?: 0.0).toFloat()
    val processedWavUri = clip?.voiceProcessedWavUri.orEmpty()

    var aiPrompt by remember { mutableStateOf("") }
    var auditionPlaying by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopAudition() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        auditionPlaying = false
    }

    fun toggleAudition() {
        if (auditionPlaying) {
            stopAudition()
            return
        }
        if (processedWavUri.isBlank()) {
            viewModel.renderVoiceEffectForSelectedClip(context)
            return
        }
        runCatching {
            stopAudition()
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(processedWavUri))
                setOnCompletionListener {
                    auditionPlaying = false
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            auditionPlaying = true
        }.onFailure {
            stopAudition()
        }
    }

    DisposableEffect(processedWavUri) {
        onDispose { stopAudition() }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "voice_scope")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "voice_phase"
    )

    val config = remember(activePresetId, pitch, formant, robot, reverb, bass, clarity, echo) {
        VoiceModulationConfig(
            presetId = activePresetId,
            pitchSemitones = pitch,
            formantShift = formant,
            robotMod = robot,
            reverbMix = reverb,
            bassBoost = bass,
            clarityDrive = clarity,
            echoMix = echo
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 355.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live Voice Frequency Scope + Status Header
        Surface(
            color = ObsidianVoid,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.55f) else ObsidianOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column {
                            Text(
                                text = state.voiceStyleBadge.ifBlank { "${activePreset.name} · ${activePreset.shortTag}" },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val pitchSign = if (pitch >= 0f) "+" else ""
                            Text(
                                text = "Pitch ${pitchSign}${"%.1f".format(pitch)}st · Robot ${(robot * 100).roundToInt()}% · Hall ${(reverb * 100).roundToInt()}%",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = accent
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (auditionPlaying) NeonMagenta.copy(alpha = 0.22f)
                            else if (processedWavUri.isNotBlank()) StudioEmerald.copy(alpha = 0.20f)
                            else ObsidianElevated,
                            border = BorderStroke(
                                1.dp,
                                if (auditionPlaying) NeonMagenta
                                else if (processedWavUri.isNotBlank()) StudioEmerald
                                else ObsidianOutline
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = !state.voiceChangerProcessing) { toggleAudition() }
                                .testTag("voice_audition_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (auditionPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (auditionPlaying) "Stop audition" else "Audition voice",
                                    tint = if (auditionPlaying) NeonMagenta
                                    else if (processedWavUri.isNotBlank()) StudioEmerald
                                    else InkPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (auditionPlaying) "Stop" else if (processedWavUri.isNotBlank()) "Play" else "Render",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (auditionPlaying) NeonMagenta
                                    else if (processedWavUri.isNotBlank()) StudioEmerald
                                    else InkPrimary
                                )
                            }
                        }

                        Switch(
                            checked = enabled,
                            onCheckedChange = { viewModel.toggleVoiceChanger(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = accent
                            ),
                            modifier = Modifier.testTag("voice_changer_enable_switch")
                        )

                        IconButton(
                            onClick = {
                                stopAudition()
                                viewModel.resetVoiceChanger()
                            },
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("voice_changer_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reset voice changer",
                                tint = InkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Live 28-bar Voice DSP Spectrum Visualizer
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                ) {
                    val bars = VoiceChangerEngine.computeSpectrumCurve(
                        config = config,
                        animPhase = if (auditionPlaying || state.playing || enabled) animPhase else 0f
                    )
                    val gap = 3.dp.toPx()
                    val barW = ((size.width - gap * (bars.size - 1)) / bars.size).coerceAtLeast(2f)
                    val brush = Brush.horizontalGradient(
                        listOf(accent, NeonCyan, NeonViolet, NeonMagenta)
                    )
                    bars.forEachIndexed { idx, amp ->
                        val h = (size.height * (if (enabled) amp else 0.16f)).coerceAtLeast(4f)
                        val x = idx * (barW + gap)
                        val y = (size.height - h) / 2f
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(x, y),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            alpha = if (enabled) 0.92f else 0.35f
                        )
                    }
                }
            }
        }

        // 2. Action Buttons Row: AI Match Voice + Render DSP + Import Voice File
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    stopAudition()
                    viewModel.runAiVoiceDirector(context)
                },
                enabled = !state.voiceChangerProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("voice_ai_auto_match_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("AI Match", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            Button(
                onClick = {
                    stopAudition()
                    viewModel.renderVoiceEffectForSelectedClip(context)
                },
                enabled = !state.voiceChangerProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = InkPrimary),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("voice_render_dsp_button")
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Render DSP", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            Surface(
                color = ObsidianElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !state.voiceChangerProcessing) {
                        stopAudition()
                        onPickVoiceAudio()
                    }
                    .testTag("voice_import_audio_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = "Import voice file", tint = StudioAmber, modifier = Modifier.size(15.dp))
                    Text("Import", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                }
            }
        }

        // Progress / Error / AI Diagnosis banners
        if (state.voiceChangerProcessing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonViolet.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = NeonCyan)
                Text(
                    text = state.voiceChangerStage.ifBlank { "Processing voice..." },
                    fontSize = 11.sp,
                    color = InkPrimary
                )
            }
        }

        if (!state.voiceChangerError.isNullOrBlank()) {
            Surface(
                color = StudioError.copy(alpha = 0.15f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioError.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.clearVoiceChangerError() }
            ) {
                Text(
                    text = state.voiceChangerError,
                    color = StudioError,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (!clip?.voiceAiDiagnosis.isNullOrBlank()) {
            Surface(
                color = ObsidianSurfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                    Text(
                        text = clip?.voiceAiDiagnosis.orEmpty(),
                        fontSize = 11.sp,
                        color = InkSecondary,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // 3. Cinematic Voice Preset Cards (12 Studio Presets)
        Text(
            text = "Cinematic Voice Presets (${VoiceChangerEngine.presets.size})",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkSecondary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(VoiceChangerEngine.presets, key = { it.id }) { preset ->
                val selected = activePresetId == preset.id
                val pColor = Color(preset.accentHex)
                Column(
                    modifier = Modifier
                        .width(106.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) pColor.copy(alpha = 0.18f) else ObsidianSurfaceVariant)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) pColor else ObsidianOutline,
                            shape = RoundedCornerShape(11.dp)
                        )
                        .clickable {
                            stopAudition()
                            viewModel.selectVoicePreset(preset)
                        }
                        .padding(8.dp)
                        .testTag("voice_preset_${preset.id.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(pColor)
                        )
                        Text(
                            text = preset.shortTag,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = pColor
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = preset.name,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = preset.description,
                        fontSize = 9.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 4. Inline AI Custom Voice Designer ("Describe Any Character Voice")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = aiPrompt,
                onValueChange = { if (it.length <= 140) aiPrompt = it },
                placeholder = { Text("Describe AI voice (e.g., Dark villain in cave)", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("voice_ai_custom_prompt")
            )
            Button(
                onClick = {
                    if (aiPrompt.isNotBlank()) {
                        val promptText = aiPrompt
                        aiPrompt = ""
                        stopAudition()
                        viewModel.runAiVoiceDirector(context, promptText)
                    }
                },
                enabled = aiPrompt.isNotBlank() && !state.voiceChangerProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("voice_ai_custom_send")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Apply custom AI voice", modifier = Modifier.size(16.dp))
            }
        }

        // 5. Custom Pitch & DSP Modulation Sliders
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Rounded.Tune, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
            Text(
                text = "Custom Pitch & Modulation",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkSecondary
            )
        }

        val pitchSign = if (pitch >= 0f) "+" else ""
        VoiceModSliderRow(
            label = "Pitch Shift",
            valueText = "${pitchSign}${"%.1f".format(pitch)} st",
            value = pitch,
            range = -12f..12f,
            accent = accent,
            tag = "voice_slider_pitch",
            onValueChange = { viewModel.updateVoiceModulation(pitchSemitones = it.toDouble()) }
        )
        VoiceModSliderRow(
            label = "Formant Depth",
            valueText = "${(formant * 100).roundToInt()}%",
            value = formant,
            range = -1f..1f,
            accent = NeonCyan,
            tag = "voice_slider_formant",
            onValueChange = { viewModel.updateVoiceModulation(formantShift = it.toDouble()) }
        )
        VoiceModSliderRow(
            label = "Robot Ring Mod",
            valueText = "${(robot * 100).roundToInt()}%",
            value = robot,
            range = 0f..1f,
            accent = StudioEmerald,
            tag = "voice_slider_robot",
            onValueChange = { viewModel.updateVoiceModulation(robotMod = it.toDouble()) }
        )
        VoiceModSliderRow(
            label = "Sub-Bass Trailer",
            valueText = "${(bass * 100).roundToInt()}%",
            value = bass,
            range = 0f..1f,
            accent = StudioAmber,
            tag = "voice_slider_bass",
            onValueChange = { viewModel.updateVoiceModulation(bassBoost = it.toDouble()) }
        )
        VoiceModSliderRow(
            label = "Cinema Reverb",
            valueText = "${(reverb * 100).roundToInt()}%",
            value = reverb,
            range = 0f..1f,
            accent = NeonViolet,
            tag = "voice_slider_reverb",
            onValueChange = { viewModel.updateVoiceModulation(reverbMix = it.toDouble()) }
        )
        VoiceModSliderRow(
            label = "Echo Tail",
            valueText = "${(echo * 100).roundToInt()}%",
            value = echo,
            range = 0f..1f,
            accent = NeonMagenta,
            tag = "voice_slider_echo",
            onValueChange = { viewModel.updateVoiceModulation(echoMix = it.toDouble()) }
        )
        VoiceModSliderRow(
            label = "Vocal Clarity",
            valueText = "${(clarity * 100).roundToInt()}%",
            value = clarity,
            range = 0f..1f,
            accent = NeonCyan,
            tag = "voice_slider_clarity",
            onValueChange = { viewModel.updateVoiceModulation(clarityDrive = it.toDouble()) }
        )
    }
}

@Composable
private fun VoiceModSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    tag: String,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = InkPrimary,
            modifier = Modifier.width(96.dp),
            maxLines = 1
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = InkPrimary,
                activeTrackColor = accent,
                inactiveTrackColor = ObsidianOutline
            ),
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .testTag(tag)
        )
        Text(
            text = valueText,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.width(46.dp)
        )
    }
}
