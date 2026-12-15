package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiEnhanceMode
import com.example.data.model.StudioCatalog
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioError
import com.example.ui.viewmodel.AiLabViewModel
import com.example.ui.viewmodel.ImageResultState
import com.example.ui.viewmodel.StudioViewModel

@Composable
fun AiLabScreen(
    aiLabViewModel: AiLabViewModel,
    studioViewModel: StudioViewModel,
    onOpenProject: (String) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("AI Chat", "Transcribe", "Research", "AI B-Roll", "AI Retouch")

    val chatPersona by aiLabViewModel.chatPersona.collectAsStateWithLifecycle()
    val chatFastMode by aiLabViewModel.chatFastMode.collectAsStateWithLifecycle()
    val chatMessages by aiLabViewModel.chatMessages.collectAsStateWithLifecycle()
    val chatStreaming by aiLabViewModel.chatStreaming.collectAsStateWithLifecycle()
    val chatError by aiLabViewModel.chatError.collectAsStateWithLifecycle()

    val transcribeState by aiLabViewModel.transcribeState.collectAsStateWithLifecycle()
    val researchState by aiLabViewModel.researchState.collectAsStateWithLifecycle()

    val genState by aiLabViewModel.genImageState.collectAsStateWithLifecycle()
    val enhanceSource by aiLabViewModel.enhanceSourceBitmap.collectAsStateWithLifecycle()
    val enhanceState by aiLabViewModel.enhanceResultState.collectAsStateWithLifecycle()

    var chatInput by remember { mutableStateOf("") }
    var transcribeLang by remember { mutableStateOf("English") }
    var transcribeHint by remember { mutableStateOf("") }
    var researchTopic by remember { mutableStateOf("") }

    var brollPrompt by remember { mutableStateOf("") }
    var brollRatio by remember { mutableStateOf("9:16") }

    var selectedEnhanceMode by remember { mutableStateOf(AiEnhanceMode.RETOUCH_RELIGHT) }
    var enhanceNote by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            aiLabViewModel.loadSourcePhotoForEnhance(context, uri)
        }
    }

    val audioTranscribePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            aiLabViewModel.transcribeAudioFile(
                context = context,
                uri = uri,
                language = transcribeLang,
                topicHint = transcribeHint
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(tabs) { idx, label ->
                    val selected = activeTab == idx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { activeTab = idx }
                            .padding(vertical = 4.dp)
                            .testTag("ailab_tab_$idx")
                    ) {
                        Text(
                            text = label,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) InkPrimary else InkMuted
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .width(if (selected) 24.dp else 0.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(if (selected) NeonCyan else Color.Transparent)
                        )
                    }
                }
            }
        }

        when (activeTab) {
            0 -> aiMultiTurnChatItems(
                persona = chatPersona,
                fastMode = chatFastMode,
                messages = chatMessages,
                streaming = chatStreaming,
                error = chatError,
                input = chatInput,
                onInputChange = { chatInput = it },
                onSelectPersona = aiLabViewModel::selectChatPersona,
                onToggleFastMode = aiLabViewModel::toggleChatFastMode,
                onClearChat = aiLabViewModel::clearChatHistory,
                onSendMessage = aiLabViewModel::sendChatMessage
            )

            1 -> aiAudioTranscribeItems(
                context = context,
                state = transcribeState,
                selectedLanguage = transcribeLang,
                topicHint = transcribeHint,
                onLanguageChange = { transcribeLang = it },
                onTopicHintChange = { transcribeHint = it },
                onLaunchAudioPicker = {
                    audioTranscribePicker.launch(arrayOf("audio/*", "video/*"))
                }
            )

            2 -> aiDeepResearchItems(
                topic = researchTopic,
                state = researchState,
                onTopicChange = { researchTopic = it },
                onRunResearch = aiLabViewModel::runDeepResearch
            )

            3 -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Generate Cinema B-Roll", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                            OutlinedTextField(
                                value = brollPrompt,
                                onValueChange = { brollPrompt = it },
                                label = { Text("Describe scene (e.g., Neon sports car in rain)") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ailab_broll_prompt")
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StudioCatalog.aspectRatios) { ratio ->
                                    FilterChip(
                                        selected = brollRatio == ratio,
                                        onClick = { brollRatio = ratio },
                                        label = { Text(ratio) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ObsidianElevated,
                                            selectedLabelColor = NeonCyan
                                        )
                                    )
                                }
                            }
                            Button(
                                onClick = { aiLabViewModel.generateVisual(context, brollPrompt, brollRatio) },
                                enabled = brollPrompt.isNotBlank() && genState !is ImageResultState.Loading,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("ailab_generate_broll_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate Visual", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    ImageResultCard(
                        state = genState,
                        emptyHint = "Enter a prompt to generate an AI visual layer for your timeline.",
                        onCreateProjectWithUri = { uri ->
                            studioViewModel.createNewProject(
                                title = brollPrompt.take(28).ifBlank { "AI Visual Edit" },
                                aspectRatio = brollRatio,
                                mediaUris = listOf(uri),
                                onCreated = onOpenProject
                            )
                        }
                    )
                }
            }

            4 -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("AI Retouch, Relight & BG Replace", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InkPrimary)

                            Surface(
                                color = ObsidianSurfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("ailab_pick_photo_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (enhanceSource == null) "Select photo from gallery" else "Change photo",
                                        color = InkPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            enhanceSource?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Selected photo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianVoid)
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AiEnhanceMode.entries) { mode ->
                                    FilterChip(
                                        selected = selectedEnhanceMode == mode,
                                        onClick = { selectedEnhanceMode = mode },
                                        label = { Text(mode.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ObsidianElevated,
                                            selectedLabelColor = NeonCyan
                                        )
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = enhanceNote,
                                onValueChange = { enhanceNote = it },
                                label = { Text("Optional style direction") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = { aiLabViewModel.runPhotoEnhance(context, selectedEnhanceMode, enhanceNote) },
                                enabled = enhanceSource != null && enhanceState !is ImageResultState.Loading,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("ailab_apply_enhance_button")
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Apply ${selectedEnhanceMode.label}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    ImageResultCard(
                        state = enhanceState,
                        emptyHint = "Select a photo and pick an AI mode to retouch, relight, fix eye contact, or upscale.",
                        onCreateProjectWithUri = { uri ->
                            studioViewModel.createNewProject(
                                title = selectedEnhanceMode.label,
                                aspectRatio = "9:16",
                                mediaUris = listOf(uri),
                                onCreated = onOpenProject
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ImageResultCard(
    state: ImageResultState,
    emptyHint: String,
    onCreateProjectWithUri: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            when (state) {
                is ImageResultState.Idle -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 22.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = InkMuted, modifier = Modifier.size(32.dp))
                        Text(emptyHint, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                }
                is ImageResultState.Loading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 28.dp)
                    ) {
                        CircularProgressIndicator(color = NeonCyan, strokeWidth = 2.5.dp)
                        Text(state.status, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                    }
                }
                is ImageResultState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(
                            bitmap = state.bitmap.asImageBitmap(),
                            contentDescription = "AI output",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(270.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianVoid)
                        )
                        state.savedUri?.let { uri ->
                            Button(
                                onClick = { onCreateProjectWithUri(uri) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Edit in Timeline", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                is ImageResultState.Error -> {
                    Text(state.message, color = StudioError, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
