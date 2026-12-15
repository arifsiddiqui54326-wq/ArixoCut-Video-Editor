package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioError
import com.example.ui.viewmodel.AiChatMessage
import com.example.ui.viewmodel.AiChatPersona
import com.example.ui.viewmodel.TextStreamState
import com.example.ui.viewmodel.TranscribeUiState

internal fun LazyListScope.aiMultiTurnChatItems(
    persona: AiChatPersona,
    fastMode: Boolean,
    messages: List<AiChatMessage>,
    streaming: Boolean,
    error: String?,
    input: String,
    onInputChange: (String) -> Unit,
    onSelectPersona: (AiChatPersona) -> Unit,
    onToggleFastMode: () -> Unit,
    onClearChat: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    item(key = "chat_controls") {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Gemini Studio Assistant",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Text(
                            text = "${persona.label} · ${if (fastMode) "Flash-Lite Fast" else "Hydrogen Pro"}",
                            fontSize = 11.sp,
                            color = NeonCyan
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (fastMode) StudioAmber.copy(alpha = 0.2f) else ObsidianElevated,
                            border = BorderStroke(
                                1.dp,
                                if (fastMode) StudioAmber else NeonCyan.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleFastMode)
                                .testTag("ailab_chat_model_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (fastMode) Icons.Rounded.Bolt else Icons.Rounded.Psychology,
                                    contentDescription = "Toggle model speed",
                                    tint = if (fastMode) StudioAmber else NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (fastMode) "Fast" else "Pro",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (fastMode) StudioAmber else NeonCyan
                                )
                            }
                        }
                        IconButton(
                            onClick = onClearChat,
                            enabled = messages.isNotEmpty() && !streaming,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("ailab_chat_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear conversation",
                                tint = if (messages.isNotEmpty() && !streaming) InkSecondary else InkMuted
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AiChatPersona.entries) { p ->
                        FilterChip(
                            selected = persona == p,
                            onClick = { onSelectPersona(p) },
                            label = { Text(p.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianElevated,
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier.testTag("ailab_persona_${p.name.lowercase()}")
                        )
                    }
                }

                if (messages.isEmpty()) {
                    val starterPrompts = when (persona) {
                        AiChatPersona.DIRECTOR -> listOf(
                            "Plan a 20s travel reel with speed ramps",
                            "Best hook + cut rhythm for product reveal",
                            "How to build tension before a beat drop"
                        )
                        AiChatPersona.VFX_CHROMA -> listOf(
                            "Fix green spill on curly hair in Chroma Key",
                            "Match foreground lighting to Cyber Tokyo BG",
                            "Edge choke vs feathering recipe for 4K footage"
                        )
                        AiChatPersona.SOUND_BEAT -> listOf(
                            "EQ curve for crisp dialogue over 128 BPM music",
                            "Layer whoosh & sub-bass hit on montage cuts"
                        )
                        AiChatPersona.SCRIPT -> listOf(
                            "Write a 15s Hinglish viral Reel script",
                            "3 scroll-stopping opening hooks for filmmakers"
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(starterPrompts) { prompt ->
                            FilterChip(
                                selected = false,
                                onClick = { onSendMessage(prompt) },
                                label = { Text(prompt, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (messages.isEmpty()) {
        item(key = "chat_empty_hint") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Multi-turn Studio Chat",
                        color = InkPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Start a conversation with Gemini — it remembers your previous messages so you can iterate on green screen fixes, color grades, beat timing, or scripts.",
                        color = InkSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    } else {
        items(messages, key = { it.id }) { msg ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (msg.isUser) 16.dp else 4.dp,
                        bottomEnd = if (msg.isUser) 4.dp else 16.dp
                    ),
                    color = if (msg.isUser) NeonCyan.copy(alpha = 0.18f) else ObsidianSurface,
                    border = BorderStroke(
                        1.dp,
                        if (msg.isUser) NeonCyan.copy(alpha = 0.45f) else ObsidianElevated
                    ),
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (msg.isUser) "You" else persona.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (msg.isUser) NeonCyan else StudioAmber
                        )
                        if (msg.isStreaming && msg.text.isBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = NeonCyan
                                )
                                Text("Thinking...", color = InkSecondary, fontSize = 13.sp)
                            }
                        } else {
                            Text(
                                text = msg.text,
                                color = InkPrimary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (!error.isNullOrBlank()) {
        item(key = "chat_error") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioError.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StudioError.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = error,
                    color = StudioError,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    item(key = "chat_composer") {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    placeholder = { Text("Ask follow-up or describe your edit...", fontSize = 13.sp) },
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ailab_chat_input")
                )
                Button(
                    onClick = {
                        if (input.isNotBlank()) {
                            val toSend = input
                            onInputChange("")
                            onSendMessage(toSend)
                        }
                    },
                    enabled = input.isNotBlank() && !streaming,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("ailab_chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send chat message"
                    )
                }
            }
        }
    }
}

internal fun LazyListScope.aiAudioTranscribeItems(
    context: Context,
    state: TranscribeUiState,
    selectedLanguage: String,
    topicHint: String,
    onLanguageChange: (String) -> Unit,
    onTopicHintChange: (String) -> Unit,
    onLaunchAudioPicker: () -> Unit
) {
    val languages = listOf("English", "Hindi", "Hinglish", "Spanish", "Japanese", "Arabic")

    item(key = "transcribe_controls") {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(NeonCyan.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "AI Audio Speech Transcription",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Text(
                            text = "Decode real audio or video speech into timestamped captions",
                            fontSize = 11.sp,
                            color = InkSecondary
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(languages) { lang ->
                        FilterChip(
                            selected = selectedLanguage == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianElevated,
                                selectedLabelColor = NeonCyan
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = topicHint,
                    onValueChange = onTopicHintChange,
                    label = { Text("Optional speaker/topic context") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ailab_transcribe_hint_input")
                )

                Button(
                    onClick = onLaunchAudioPicker,
                    enabled = state !is TranscribeUiState.Loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ailab_pick_audio_transcribe_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Select Audio / Video & Transcribe", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    item(key = "transcribe_result") {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (state) {
                    is TranscribeUiState.Idle -> {
                        Text(
                            text = "Pick any voice memo, MP3/WAV audio file, or video clip with spoken dialogue. Arixocut extracts real 16kHz PCM audio and transcribes synchronized timestamps with Gemini.",
                            color = InkSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 19.sp
                        )
                    }
                    is TranscribeUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = NeonCyan
                            )
                            Text(state.stage, color = InkPrimary, fontSize = 13.sp)
                        }
                    }
                    is TranscribeUiState.Error -> {
                        Text(
                            text = state.message,
                            color = StudioError,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    is TranscribeUiState.Success -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.fileName,
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "${state.segments.size} timed segments · ${formatTimestampMs(state.durationMs)}",
                                    color = NeonCyan,
                                    fontSize = 11.sp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val fullText = state.segments.joinToString("\n") { seg ->
                                            "[${formatTimestampMs(seg.startMs)} - ${formatTimestampMs(seg.endMs)}] ${seg.text}"
                                        }
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Transcript", fullText))
                                        Toast.makeText(context, "Transcript copied", Toast.LENGTH_SHORT).show()
                                    }
                                    .testTag("ailab_copy_transcript_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy transcript",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text("Copy", color = InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        state.segments.forEach { seg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = formatTimestampMs(seg.startMs),
                                        color = StudioAmber,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = seg.text,
                                        color = InkPrimary,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.aiDeepResearchItems(
    topic: String,
    state: TextStreamState,
    onTopicChange: (String) -> Unit,
    onRunResearch: (String) -> Unit
) {
    val quickTopics = listOf(
        "Cinematic green screen sci-fi short film",
        "High-retention 30s luxury watch commercial",
        "Cyberpunk neon night street hyperlapse edit",
        "Documentary color grading & sound design"
    )

    item(key = "research_controls") {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TravelExplore,
                        contentDescription = null,
                        tint = StudioAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Deep Production Research",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Text(
                            text = "Multi-angle creative brief, shot list, LUT & VFX blueprint",
                            fontSize = 11.sp,
                            color = InkSecondary
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickTopics) { preset ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                onTopicChange(preset)
                                onRunResearch(preset)
                            },
                            label = { Text(preset, fontSize = 12.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = topic,
                    onValueChange = onTopicChange,
                    label = { Text("Video concept, genre, or campaign topic") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ailab_research_topic_input")
                )

                Button(
                    onClick = { onRunResearch(topic) },
                    enabled = topic.isNotBlank() && state !is TextStreamState.Loading && state !is TextStreamState.Streaming,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioAmber,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ailab_research_run_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Research Brief", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    item(key = "research_output") {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(14.dp)) {
                when (state) {
                    is TextStreamState.Idle -> Text(
                        text = "Enter any video theme to generate a deep production brief covering hook architecture, lighting & chroma key setup, color LUTs, audio BPM, and shot checklist.",
                        color = InkSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 19.sp
                    )
                    is TextStreamState.Loading -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = StudioAmber,
                            strokeWidth = 2.dp
                        )
                        Text("Synthesizing deep production brief...", color = InkPrimary, fontSize = 13.sp)
                    }
                    is TextStreamState.Streaming -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                color = StudioAmber,
                                strokeWidth = 2.dp
                            )
                            Text("Streaming brief...", color = StudioAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = state.text,
                            color = InkPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 20.sp
                        )
                    }
                    is TextStreamState.Success -> Text(
                        text = state.text,
                        color = InkPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 20.sp
                    )
                    is TextStreamState.Error -> Text(
                        text = state.message,
                        color = StudioError,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private fun formatTimestampMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}
