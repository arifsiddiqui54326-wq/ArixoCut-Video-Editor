package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AiEnhanceMode
import com.example.data.model.CaptionSegment
import com.example.data.repository.ArixoAiRepository
import com.example.engine.AudioDspEngine
import com.example.engine.VideoExportEngine
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val AILAB_TAG = "AiLabViewModel"

enum class AiChatPersona(
    val label: String,
    val subtitle: String,
    val systemInstruction: String
) {
    DIRECTOR(
        label = "Edit Director",
        subtitle = "Pacing, hooks & cuts",
        systemInstruction = "You are Arixocut's Senior Cinema Edit Director. Give crisp, actionable, " +
            "frame-accurate advice on video pacing, transitions, B-roll timing, speed ramps, and retention hooks. " +
            "Remember prior turns in the conversation and build directly on the creator's project."
    ),
    VFX_CHROMA(
        label = "Chroma & VFX",
        subtitle = "Green screen, despill & LUTs",
        systemInstruction = "You are Arixocut's Lead VFX Compositor & Colorist. Help creators dial in " +
            "green/blue screen chroma keying (similarity, smoothness, spill suppression, edge choke & feathering), " +
            "matching virtual backdrop lighting, subject masking, and 3D LUT color grading. Be concise and technical."
    ),
    SOUND_BEAT(
        label = "Sound & Beats",
        subtitle = "EQ, BPM & mix polish",
        systemInstruction = "You are Arixocut's Mastering Audio Engineer & Beat Sync Designer. Advise on " +
            "multi-band EQ curves, voice clarity, BPM beat markers, risers, whooshes, and dynamic loudness for mobile cinema."
    ),
    SCRIPT(
        label = "Viral Script",
        subtitle = "Hooks, VO & captions",
        systemInstruction = "You are Arixocut's Viral Short-Form Scriptwriter. Write punchy 3-second opening hooks, " +
            "voiceover scripts with exact second timestamps, and engaging bilingual/English caption lines."
    )
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface ImageResultState {
    data object Idle : ImageResultState
    data class Loading(val status: String) : ImageResultState
    data class Success(val bitmap: Bitmap, val savedUri: String?) : ImageResultState
    data class Error(val message: String) : ImageResultState
}

sealed interface TextStreamState {
    data object Idle : TextStreamState
    data object Loading : TextStreamState
    data class Streaming(val text: String) : TextStreamState
    data class Success(val text: String) : TextStreamState
    data class Error(val message: String) : TextStreamState
}

sealed interface TranscribeUiState {
    data object Idle : TranscribeUiState
    data class Loading(val stage: String) : TranscribeUiState
    data class Success(
        val fileName: String,
        val durationMs: Long,
        val segments: List<CaptionSegment>
    ) : TranscribeUiState
    data class Error(val message: String) : TranscribeUiState
}

class AiLabViewModel(
    private val aiRepository: ArixoAiRepository
) : ViewModel() {

    private val _genImageState = MutableStateFlow<ImageResultState>(ImageResultState.Idle)
    val genImageState: StateFlow<ImageResultState> = _genImageState.asStateFlow()

    private val _enhanceSourceBitmap = MutableStateFlow<Bitmap?>(null)
    val enhanceSourceBitmap: StateFlow<Bitmap?> = _enhanceSourceBitmap.asStateFlow()

    private val _enhanceResultState = MutableStateFlow<ImageResultState>(ImageResultState.Idle)
    val enhanceResultState: StateFlow<ImageResultState> = _enhanceResultState.asStateFlow()

    private val _directorState = MutableStateFlow<TextStreamState>(TextStreamState.Idle)
    val directorState: StateFlow<TextStreamState> = _directorState.asStateFlow()

    // --- Multi-Turn Gemini AI Chat ---
    private val _chatPersona = MutableStateFlow(AiChatPersona.DIRECTOR)
    val chatPersona: StateFlow<AiChatPersona> = _chatPersona.asStateFlow()

    private val _chatFastMode = MutableStateFlow(false)
    val chatFastMode: StateFlow<Boolean> = _chatFastMode.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _chatStreaming = MutableStateFlow(false)
    val chatStreaming: StateFlow<Boolean> = _chatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    // --- AI Audio Transcription ---
    private val _transcribeState = MutableStateFlow<TranscribeUiState>(TranscribeUiState.Idle)
    val transcribeState: StateFlow<TranscribeUiState> = _transcribeState.asStateFlow()

    // --- AI Deep Creative Research ---
    private val _researchState = MutableStateFlow<TextStreamState>(TextStreamState.Idle)
    val researchState: StateFlow<TextStreamState> = _researchState.asStateFlow()

    fun selectChatPersona(persona: AiChatPersona) {
        if (_chatPersona.value != persona) {
            _chatPersona.value = persona
            _chatError.value = null
        }
    }

    fun toggleChatFastMode() {
        _chatFastMode.value = !_chatFastMode.value
    }

    fun clearChatHistory() {
        if (_chatStreaming.value) return
        _chatMessages.value = emptyList()
        _chatError.value = null
    }

    fun sendChatMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank() || _chatStreaming.value) return

        val historySnapshot = _chatMessages.value
            .filter { it.text.isNotBlank() && !it.isStreaming }
            .takeLast(14)
            .map { msg -> (if (msg.isUser) "user" else "model") to msg.text }

        val userMsg = AiChatMessage(isUser = true, text = prompt)
        val assistantId = UUID.randomUUID().toString()
        val placeholderAssistant = AiChatMessage(
            id = assistantId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _chatMessages.value = _chatMessages.value + userMsg + placeholderAssistant
        _chatStreaming.value = true
        _chatError.value = null

        viewModelScope.launch {
            var latestText = ""
            try {
                aiRepository.streamMultiTurnChat(
                    historyPairs = historySnapshot,
                    userMessage = prompt,
                    personaSystemPrompt = _chatPersona.value.systemInstruction,
                    useFastModel = _chatFastMode.value
                ).collect { accumulated ->
                    latestText = accumulated
                    _chatMessages.value = _chatMessages.value.map { item ->
                        if (item.id == assistantId) item.copy(text = accumulated, isStreaming = true) else item
                    }
                }
                if (latestText.isBlank()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantId }
                    _chatError.value = "Gemini returned an empty response. Please try again."
                } else {
                    _chatMessages.value = _chatMessages.value.map { item ->
                        if (item.id == assistantId) item.copy(text = latestText, isStreaming = false) else item
                    }
                }
            } catch (e: TimeoutCancellationException) {
                if (latestText.isBlank()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantId }
                } else {
                    _chatMessages.value = _chatMessages.value.map { item ->
                        if (item.id == assistantId) item.copy(isStreaming = false) else item
                    }
                }
                _chatError.value = "Response timed out. Try switching to Fast mode or retry."
            } catch (e: QuotaExceededException) {
                _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantId }
                _chatError.value = "Quota exceeded. Check your Firebase Blaze plan or try later."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AILAB_TAG, "Multi-turn chat failed", e)
                if (latestText.isBlank()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantId }
                } else {
                    _chatMessages.value = _chatMessages.value.map { item ->
                        if (item.id == assistantId) item.copy(isStreaming = false) else item
                    }
                }
                _chatError.value = e.localizedMessage ?: "AI Chat failed. Please retry."
            } finally {
                _chatStreaming.value = false
            }
        }
    }

    fun transcribeAudioFile(
        context: Context,
        uri: Uri,
        language: String,
        topicHint: String = ""
    ) {
        viewModelScope.launch {
            _transcribeState.value = TranscribeUiState.Loading("Decoding audio track (16kHz mono PCM)...")
            try {
                val (fileName, durationMs) = resolveMediaMetadata(context, uri)
                val wavBytes = AudioDspEngine.extractSpeechAudioWavBytes(
                    context = context,
                    uri = uri,
                    maxDurationMs = 45_000L
                )
                if (wavBytes == null || wavBytes.isEmpty()) {
                    _transcribeState.value = TranscribeUiState.Error(
                        "No decodable audio track found in \"$fileName\". Select an audio clip or video with speech."
                    )
                    return@launch
                }
                _transcribeState.value = TranscribeUiState.Loading(
                    "Transcribing \"$fileName\" with Gemini AI ($language)..."
                )
                val segments = aiRepository.transcribeTimelineSpeechToCaptions(
                    audioWavBytes = wavBytes,
                    durationMs = durationMs.coerceIn(3_000L, 45_000L),
                    language = language,
                    hintTopic = topicHint.trim()
                )
                if (segments.isEmpty()) {
                    _transcribeState.value = TranscribeUiState.Error(
                        "Gemini could not detect clear speech segments in \"$fileName\"."
                    )
                } else {
                    _transcribeState.value = TranscribeUiState.Success(
                        fileName = fileName,
                        durationMs = durationMs,
                        segments = segments
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _transcribeState.value = TranscribeUiState.Error("Audio transcription timed out. Try a shorter clip.")
            } catch (e: QuotaExceededException) {
                _transcribeState.value = TranscribeUiState.Error("Quota exceeded. Check your Firebase Blaze plan or try later.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AILAB_TAG, "Audio transcription failed", e)
                _transcribeState.value = TranscribeUiState.Error(
                    e.localizedMessage ?: "Audio transcription failed."
                )
            }
        }
    }

    fun runDeepResearch(topic: String) {
        val cleaned = topic.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            _researchState.value = TextStreamState.Loading
            var last = ""
            try {
                aiRepository.streamDeepCreativeResearch(cleaned).collect { chunk ->
                    last = chunk
                    _researchState.value = TextStreamState.Streaming(chunk)
                }
                if (last.isNotBlank()) {
                    _researchState.value = TextStreamState.Success(last)
                } else {
                    _researchState.value = TextStreamState.Error("Deep Research returned an empty brief.")
                }
            } catch (e: TimeoutCancellationException) {
                _researchState.value = TextStreamState.Error("Deep Research timed out. Please try again.")
            } catch (e: QuotaExceededException) {
                _researchState.value = TextStreamState.Error("Quota exceeded. Check your Firebase Blaze plan or try later.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AILAB_TAG, "Deep research failed", e)
                _researchState.value = TextStreamState.Error(e.localizedMessage ?: "Deep Research failed.")
            }
        }
    }

    fun generateVisual(context: Context, prompt: String, aspectRatio: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _genImageState.value = ImageResultState.Loading("Synthesizing 1K cinematic frame (30-60s)...")
            try {
                val bitmap = aiRepository.generateAiVisual(prompt.trim(), aspectRatio)
                val uri = VideoExportEngine.saveBitmapToCacheUri(context, bitmap, "arixo_broll")
                _genImageState.value = ImageResultState.Success(bitmap, uri)
            } catch (e: TimeoutCancellationException) {
                _genImageState.value = ImageResultState.Error("Image generation timed out after 60 seconds.")
            } catch (e: QuotaExceededException) {
                _genImageState.value = ImageResultState.Error("Quota exceeded. Check your Firebase Blaze plan or try later.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AILAB_TAG, "Visual generation failed", e)
                _genImageState.value = ImageResultState.Error(e.localizedMessage ?: "Visual generation failed.")
            }
        }
    }

    fun loadSourcePhotoForEnhance(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bmp = VideoExportEngine.loadBitmapFromUri(context, uri, 1024)
            if (bmp != null) {
                _enhanceSourceBitmap.value = bmp
                _enhanceResultState.value = ImageResultState.Idle
            } else {
                _enhanceResultState.value = ImageResultState.Error("Could not decode selected photo.")
            }
        }
    }

    fun runPhotoEnhance(context: Context, mode: AiEnhanceMode, customNote: String) {
        val source = _enhanceSourceBitmap.value ?: run {
            _enhanceResultState.value = ImageResultState.Error("Pick a photo first using the Photo Picker.")
            return
        }
        viewModelScope.launch {
            _enhanceResultState.value = ImageResultState.Loading("Applying ${mode.label} (30-60s)...")
            try {
                val edited = aiRepository.enhanceOrEditPhoto(source, mode, customNote)
                val uri = VideoExportEngine.saveBitmapToCacheUri(context, edited, "arixo_enh")
                _enhanceResultState.value = ImageResultState.Success(edited, uri)
            } catch (e: TimeoutCancellationException) {
                _enhanceResultState.value = ImageResultState.Error("AI enhancement timed out after 60 seconds.")
            } catch (e: QuotaExceededException) {
                _enhanceResultState.value = ImageResultState.Error("Quota exceeded. Check your Firebase Blaze plan or try later.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AILAB_TAG, "Photo enhancement failed", e)
                _enhanceResultState.value = ImageResultState.Error(e.localizedMessage ?: "AI enhancement failed.")
            }
        }
    }

    fun askDirector(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _directorState.value = TextStreamState.Loading
            var last = ""
            try {
                aiRepository.streamDirectorAdvice(
                    prompt = prompt.trim(),
                    projectContext = "Arixocut 4K 60fps Mobile Cinema Studio"
                ).collect { chunk ->
                    last = chunk
                    _directorState.value = TextStreamState.Streaming(chunk)
                }
                if (last.isNotBlank()) {
                    _directorState.value = TextStreamState.Success(last)
                } else {
                    _directorState.value = TextStreamState.Error("AI Director returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                _directorState.value = TextStreamState.Error("AI Director timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AILAB_TAG, "Director stream failed", e)
                _directorState.value = TextStreamState.Error(e.localizedMessage ?: "AI Director failed.")
            }
        }
    }

    private suspend fun resolveMediaMetadata(context: Context, uri: Uri): Pair<String, Long> =
        withContext(Dispatchers.IO) {
            var displayName = "Selected Audio"
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            c.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                        }
                    }
                }
            }
            var durationMs = 15_000L
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
                    ?.takeIf { it > 0L }
                    ?.let { durationMs = it }
            } catch (_: Exception) {
                // fallback to default window
            } finally {
                runCatching { retriever.release() }
            }
            displayName to durationMs
        }

    companion object {
        fun provideFactory(): ViewModelProvider.Factory = viewModelFactory {
            initializer { AiLabViewModel(ArixoAiRepository()) }
        }
    }
}
