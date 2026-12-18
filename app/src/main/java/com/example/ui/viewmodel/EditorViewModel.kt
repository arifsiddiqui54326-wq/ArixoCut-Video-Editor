package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AiEnhanceMode
import com.example.data.model.CaptionSegment
import com.example.data.model.CustomLut
import com.example.data.model.EditorToolCategory
import com.example.data.model.KeyframePoint
import com.example.data.model.MotionTrackKeyframe
import com.example.data.model.ProjectVersion
import com.example.data.model.SfxPreset
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.SpeedRampPoint
import com.example.data.model.StickerPreset
import com.example.data.model.StudioCatalog
import com.example.data.model.SubjectTrackKeyframe
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.data.repository.ArixoAiRepository
import com.example.data.repository.StudioRepository
import com.example.engine.AudioDspEngine
import com.example.engine.AutoReframeEngine
import com.example.engine.BgIsolationPreset
import com.example.engine.ColorGradingEngine
import com.example.engine.ColorWheelZone
import com.example.engine.CurveChannel
import com.example.engine.CustomLutEngine
import com.example.engine.EasingCurvePreset
import com.example.engine.EqPreset
import com.example.engine.ExportUiState
import com.example.engine.GyroStabilizerEngine
import com.example.engine.HollywoodLutPreset
import com.example.engine.KeyframeCurveEngine
import com.example.engine.KeyframeProperty
import com.example.engine.DetectedSceneCut
import com.example.engine.MotionTrackingEngine
import com.example.engine.SceneCutDetectionEngine
import com.example.engine.SceneDiffSample
import com.example.engine.SpeedRampEngine
import com.example.engine.ChromaKeyEngine
import com.example.engine.SpeedRampPreset
import com.example.engine.StabilizerProfilePreset
import com.example.engine.StudioBgmTrack
import com.example.engine.SubjectMaskEngine
import com.example.engine.SuperResolutionEngine
import com.example.engine.ClipTrimRange
import com.example.engine.VideoExportEngine
import com.example.engine.VoiceChangerEngine
import com.example.engine.VoiceModulationConfig
import com.example.engine.VoicePreset
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

private const val EDITOR_TAG = "EditorViewModel"

data class EditorUiState(
    val loading: Boolean = true,
    val project: VideoProject? = null,
    val selectedClipId: String? = null,
    val selectedCaptionId: String? = null,
    val activeCategory: EditorToolCategory = EditorToolCategory.EDIT,
    val playheadMs: Long = 0L,
    val playing: Boolean = false,
    val fullScreenPreview: Boolean = false,
    val timelineZoom: Float = 1.0f,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val syncStatus: String = "Synced",
    val activeAudioFx: String = "studio_clean",
    val voiceReduction: Boolean = false,
    val audioStretch: Float = 1.0f,
    val autoFrameEnabled: Boolean = false,
    val savedEffectIds: Set<String> = emptySet(),
    val savedFilterIds: Set<String> = emptySet(),
    val savedTransitionIds: Set<String> = emptySet(),
    val savedAnimationIds: Set<String> = emptySet(),
    val audioWaveformPeaks: List<Float> = emptyList(),
    val audioBpm: Int = 124,
    val beatSensitivity: Float = 1.0f,
    val audioAnalyzing: Boolean = false,
    val eqPresetId: String = "FLAT",
    val eqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val defaultCaptionFont: String = "MONTSERRAT",
    val captionLanguage: String = "English",
    val hidePipLayer: Boolean = false,
    val hideCaptionsLayer: Boolean = false,
    val hideFxLayer: Boolean = false,
    val lockedTracks: Set<String> = emptySet(),
    val colorGradeBypass: Boolean = false,
    val showSubjectMaskMatte: Boolean = false,
    val timelineCurveEditorExpanded: Boolean = false,
    val activeCurveProperty: KeyframeProperty = KeyframeProperty.SCALE,
    val selectedKeyframeId: String? = null,
    val upscaleProcessing: Boolean = false,
    val upscaleStage: String = "",
    val upscaleProgress: Float = 0f,
    val upscaleError: String? = null,
    val upscaleCompareActive: Boolean = false,
    val upscaleSplitRatio: Float = 0.52f,
    val upscaleArtifacts: List<String> = emptyList(),
    val chromaKeyProcessing: Boolean = false,
    val chromaKeyStage: String = "",
    val chromaKeyError: String? = null,
    val chromaKeyMatteView: Boolean = false,
    val chromaKeyEyedropperActive: Boolean = false,
    val chromaKeySuggestedBgPrompt: String = "",
    val voiceChangerProcessing: Boolean = false,
    val voiceChangerStage: String = "",
    val voiceChangerError: String? = null,
    val voiceStyleBadge: String = "",
    val voiceSourceLabel: String = "",
    val motionTrackProcessing: Boolean = false,
    val motionTrackStage: String = "",
    val motionTrackError: String? = null,
    val motionTrackMotionSummary: String = "",
    val motionTrackReticleActive: Boolean = false,
    val motionTrackShowPath: Boolean = true,
    val stabilizeProcessing: Boolean = false,
    val stabilizeStage: String = "",
    val stabilizeError: String? = null,
    val stabilizeCompareBypass: Boolean = false,
    val stabilizeShowHud: Boolean = false,
    val stabilizeMotionType: String = "",
    val stabilizeShutterRisk: String = "",
    val sceneCutProcessing: Boolean = false,
    val sceneCutStage: String = "",
    val sceneCutProgress: Float = 0f,
    val sceneCutError: String? = null,
    val sceneCutSensitivity: Float = 0.60f,
    val sceneCutMinShotMs: Long = 800L,
    val sceneCutTargetClipId: String? = null,
    val sceneCutSamples: List<SceneDiffSample> = emptyList(),
    val detectedSceneCuts: List<DetectedSceneCut> = emptyList(),
    val sceneCutDiagnosis: String = "",
    val sceneCutPacingSummary: String = "",
    val autoReframeProcessing: Boolean = false,
    val autoReframeProgress: Float = 0f,
    val autoReframeStage: String = "",
    val autoReframeError: String? = null,
    val autoReframeShowHud: Boolean = false,
    val autoReframeCompareRaw: Boolean = false,
    val autoReframeFramingTip: String = "",
    val lutImportBusy: Boolean = false,
    val lutImportError: String? = null,
    val selectedLutCategory: String = "All",
    val aiBusyMessage: String? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class EditorViewModel(
    private val repository: StudioRepository,
    private val aiRepository: ArixoAiRepository,
    private val currentUserId: String,
    private val projectId: String,
    private val prefs: android.content.SharedPreferences? = null
) : ViewModel() {

    private val _state = MutableStateFlow(
        EditorUiState(
            savedEffectIds = prefs?.getStringSet("saved_effects", emptySet())?.toSet().orEmpty(),
            savedFilterIds = prefs?.getStringSet("saved_filters", emptySet())?.toSet().orEmpty(),
            savedTransitionIds = prefs?.getStringSet("saved_transitions", emptySet())?.toSet().orEmpty(),
            savedAnimationIds = prefs?.getStringSet("saved_animations", emptySet())?.toSet().orEmpty()
        )
    )
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    val versions: StateFlow<List<ProjectVersion>> = repository.observeVersions(currentUserId, projectId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(EDITOR_TAG, "Error observing versions", fsErr ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val customLuts: StateFlow<List<CustomLut>> = repository.observeCustomLuts(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(EDITOR_TAG, "Error observing custom LUTs", fsErr ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val undoStack = ArrayDeque<VideoProject>()
    private val redoStack = ArrayDeque<VideoProject>()
    private var autoSaveJob: Job? = null
    private var playbackJob: Job? = null
    private var exportEngine: VideoExportEngine? = null

    init {
        loadProject()
    }

    private fun loadProject() {
        viewModelScope.launch {
            try {
                val loaded = repository.observeProject(currentUserId, projectId).firstOrNull()
                if (loaded != null) {
                    val audioClip = loaded.clips.firstOrNull { it.trackLayer == "AUDIO" }
                        ?: loaded.clips.firstOrNull { it.trackLayer == "MAIN" }
                    val restoredEq = audioClip?.eqBandsDb?.map { it.toFloat() }?.takeIf { it.size == 5 }
                        ?: listOf(0f, 0f, 0f, 0f, 0f)
                    val initialWave = AudioDspEngine.fallbackAnalysis(loaded.durationMs, 124).waveformPeaks
                    _state.value = _state.value.copy(
                        loading = false,
                        project = loaded,
                        selectedClipId = loaded.clips.firstOrNull { it.trackLayer == "MAIN" }?.clipId
                            ?: loaded.clips.firstOrNull()?.clipId,
                        audioWaveformPeaks = initialWave,
                        eqPresetId = audioClip?.eqPreset ?: "FLAT",
                        eqBandsDb = restoredEq,
                        errorMessage = null
                    )
                } else {
                    _state.value = _state.value.copy(
                        loading = false,
                        errorMessage = "Project not found in Cloud."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "Failed loading project", e)
                _state.value = _state.value.copy(
                    loading = false,
                    errorMessage = e.localizedMessage ?: "Failed to load project."
                )
            }
        }
    }

    fun selectCategory(category: EditorToolCategory) {
        _state.value = _state.value.copy(activeCategory = category)
    }

    fun selectClip(clipId: String?) {
        _state.value = _state.value.copy(selectedClipId = clipId)
    }

    fun selectCaption(captionId: String?) {
        _state.value = _state.value.copy(selectedCaptionId = captionId)
    }

    fun toggleFullScreenPreview() {
        _state.value = _state.value.copy(fullScreenPreview = !_state.value.fullScreenPreview)
    }

    fun setTimelineZoom(zoom: Float) {
        _state.value = _state.value.copy(timelineZoom = zoom.coerceIn(0.5f, 2.8f))
    }

    fun toggleLayerVisibility(layer: String) {
        val s = _state.value
        _state.value = when (layer) {
            "PIP" -> s.copy(hidePipLayer = !s.hidePipLayer, feedbackMessage = if (!s.hidePipLayer) "PIP layer hidden" else "PIP layer visible")
            "TEXT" -> s.copy(hideCaptionsLayer = !s.hideCaptionsLayer, feedbackMessage = if (!s.hideCaptionsLayer) "Subtitles hidden" else "Subtitles visible")
            "FX" -> s.copy(hideFxLayer = !s.hideFxLayer, feedbackMessage = if (!s.hideFxLayer) "FX layer hidden" else "FX layer visible")
            else -> s
        }
    }

    fun toggleTrackLock(layer: String) {
        val curr = _state.value.lockedTracks
        val next = if (layer in curr) curr - layer else curr + layer
        _state.value = _state.value.copy(
            lockedTracks = next,
            feedbackMessage = if (layer in next) "$layer track locked" else "$layer track unlocked"
        )
    }

    fun setCaptionLanguage(language: String) {
        _state.value = _state.value.copy(captionLanguage = language)
    }

    fun seekTo(ms: Long) {
        val dur = _state.value.project?.durationMs ?: 12000L
        _state.value = _state.value.copy(playheadMs = ms.coerceIn(0L, dur))
    }

    fun togglePlayback() {
        val nowPlaying = !_state.value.playing
        _state.value = _state.value.copy(playing = nowPlaying)
        playbackJob?.cancel()
        if (nowPlaying) {
            playbackJob = viewModelScope.launch {
                var lastTickMs = android.os.SystemClock.elapsedRealtime()
                while (true) {
                    delay(16L)
                    val now = android.os.SystemClock.elapsedRealtime()
                    val elapsed = (now - lastTickMs).coerceIn(1L, 100L)
                    lastTickMs = now
                    val s = _state.value
                    val proj = s.project ?: break
                    val activeClip = proj.clips.firstOrNull {
                        it.trackLayer == "MAIN" && s.playheadMs >= it.startMs && s.playheadMs < it.endMs
                    }
                    val clipSpeed = SpeedRampEngine.evaluateSpeedAt(activeClip, s.playheadMs).toDouble()
                    val effectiveSpeed = (proj.playbackSpeed * clipSpeed).coerceIn(0.1, 10.0)
                    val step = (elapsed * effectiveSpeed).toLong().coerceAtLeast(1L)
                    val next = s.playheadMs + step
                    if (next >= proj.durationMs) {
                        _state.value = s.copy(playheadMs = 0L)
                    } else {
                        _state.value = s.copy(playheadMs = next)
                    }
                }
            }
        }
    }

    fun pausePlayback() {
        playbackJob?.cancel()
        _state.value = _state.value.copy(playing = false)
    }

    fun clearFeedback() {
        _state.value = _state.value.copy(feedbackMessage = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    private fun mutateProject(
        recordUndo: Boolean = true,
        transform: (VideoProject) -> VideoProject
    ) {
        val current = _state.value.project ?: return
        if (recordUndo) {
            undoStack.addLast(current)
            if (undoStack.size > 35) undoStack.removeFirst()
            redoStack.clear()
        }
        val updated = recalculateTimeline(transform(current))
        _state.value = _state.value.copy(
            project = updated,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            syncStatus = "Saving..."
        )
        scheduleAutoSave(updated)
    }

    private fun recalculateTimeline(project: VideoProject): VideoProject {
        var cursor = 0L
        val mainNormalized = mutableListOf<TimelineClip>()
        val overlays = mutableListOf<TimelineClip>()
        val audioTracks = mutableListOf<TimelineClip>()

        project.clips.forEach { clip ->
            when (clip.trackLayer) {
                "OVERLAY" -> overlays.add(clip)
                "AUDIO" -> audioTracks.add(clip)
                else -> {
                    val len = clip.durationMs
                    mainNormalized.add(clip.copy(startMs = cursor, endMs = cursor + len))
                    cursor += len
                }
            }
        }
        val totalDuration = maxOf(
            cursor,
            overlays.maxOfOrNull { it.endMs } ?: 0L,
            3000L
        )
        val normalizedAudio = audioTracks.map { a ->
            a.copy(startMs = 0L, endMs = totalDuration)
        }
        return project.copy(clips = mainNormalized + overlays + normalizedAudio, durationMs = totalDuration)
    }

    private fun scheduleAutoSave(project: VideoProject) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(850L)
            val result = repository.saveProject(project)
            _state.value = _state.value.copy(
                syncStatus = if (result.isSuccess) "Synced" else "Save failed"
            )
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        _state.value.project?.let { redoStack.addLast(it) }
        _state.value = _state.value.copy(
            project = prev,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            syncStatus = "Saving..."
        )
        scheduleAutoSave(prev)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        _state.value.project?.let { undoStack.addLast(it) }
        _state.value = _state.value.copy(
            project = next,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            syncStatus = "Saving..."
        )
        scheduleAutoSave(next)
    }

    // --- Main Track & PIP Overlay Media Operations ---
    fun addMediaClip(context: Context, uri: Uri, mediaType: String = "VIDEO") {
        viewModelScope.launch {
            val dur = if (mediaType == "VIDEO") {
                VideoExportEngine.probeMediaDurationMs(context, uri)
            } else 4000L
            val accents = listOf(0xFF00D4FFL, 0xFFFF2D78L, 0xFF8B5CF6L, 0xFF00D68FL)
            mutateProject { proj ->
                val mainCount = proj.clips.count { it.trackLayer == "MAIN" }
                val newClip = TimelineClip(
                    clipId = "clip_${UUID.randomUUID().toString().take(8)}",
                    label = if (mediaType == "VIDEO") "Video ${mainCount + 1}" else "Photo ${mainCount + 1}",
                    mediaUri = uri.toString(),
                    mediaType = mediaType,
                    trackLayer = "MAIN",
                    startMs = proj.durationMs,
                    endMs = proj.durationMs + dur,
                    trimStartMs = 0L,
                    trimEndMs = dur,
                    accentHex = accents[mainCount % accents.size]
                )
                proj.copy(clips = proj.clips + newClip)
            }
            val latest = _state.value.project?.clips?.lastOrNull { it.trackLayer == "MAIN" }
            _state.value = _state.value.copy(
                selectedClipId = latest?.clipId,
                feedbackMessage = "Added clip to main track"
            )
        }
    }

    fun addOverlayClip(context: Context, uri: Uri?, mediaType: String = "IMAGE") {
        viewModelScope.launch {
            val ph = _state.value.playheadMs
            val dur = if (uri != null && mediaType == "VIDEO") {
                VideoExportEngine.probeMediaDurationMs(context, uri).coerceAtMost(8000L)
            } else 4000L
            val newId = "ovl_${UUID.randomUUID().toString().take(8)}"
            mutateProject { proj ->
                val count = proj.clips.count { it.trackLayer == "OVERLAY" }
                val overlay = TimelineClip(
                    clipId = newId,
                    label = "PIP ${count + 1}",
                    mediaUri = uri?.toString().orEmpty(),
                    mediaType = mediaType,
                    trackLayer = "OVERLAY",
                    startMs = ph,
                    endMs = (ph + dur).coerceAtMost(proj.durationMs.coerceAtLeast(ph + dur)),
                    trimStartMs = 0L,
                    trimEndMs = dur,
                    scale = 0.48,
                    offsetX = 0.22,
                    offsetY = -0.20,
                    opacity = 0.95,
                    accentHex = 0xFFFF2D78L
                )
                proj.copy(clips = proj.clips + overlay)
            }
            _state.value = _state.value.copy(
                selectedClipId = newId,
                feedbackMessage = "PIP Overlay added (drag on preview to move)"
            )
        }
    }

    fun replaceSelectedClipMedia(context: Context, uri: Uri) {
        val clipId = _state.value.selectedClipId ?: return
        viewModelScope.launch {
            val dur = VideoExportEngine.probeMediaDurationMs(context, uri)
            mutateProject { proj ->
                proj.copy(
                    clips = proj.clips.map { clip ->
                        if (clip.clipId == clipId) {
                            clip.copy(
                                mediaUri = uri.toString(),
                                mediaType = "VIDEO",
                                endMs = clip.startMs + dur,
                                trimStartMs = 0L,
                                trimEndMs = dur
                            )
                        } else clip
                    }
                )
            }
            _state.value = _state.value.copy(feedbackMessage = "Clip media replaced")
        }
    }

    fun splitClipAtPlayhead() {
        val proj = _state.value.project ?: return
        val ph = _state.value.playheadMs
        val target = proj.clips.firstOrNull {
            it.clipId == _state.value.selectedClipId && ph > it.startMs + 350L && ph < it.endMs - 350L
        } ?: proj.clips.firstOrNull {
            it.trackLayer == "MAIN" && ph > it.startMs + 350L && ph < it.endMs - 350L
        } ?: proj.clips.firstOrNull { it.clipId == _state.value.selectedClipId }
            ?: return

        val splitPoint = if (ph > target.startMs + 350L && ph < target.endMs - 350L) {
            ph
        } else {
            (target.startMs + target.endMs) / 2L
        }
        val firstDur = (splitPoint - target.startMs).coerceAtLeast(350L)
        val secondDur = (target.endMs - splitPoint).coerceAtLeast(350L)
        val firstHalf = target.copy(
            endMs = target.startMs + firstDur,
            trimEndMs = target.trimStartMs + firstDur
        )
        val secondHalf = target.copy(
            clipId = "clip_${UUID.randomUUID().toString().take(8)}",
            label = "${target.label} B",
            startMs = target.startMs + firstDur,
            endMs = target.startMs + firstDur + secondDur,
            trimStartMs = target.trimStartMs + firstDur,
            trimEndMs = target.trimStartMs + firstDur + secondDur
        )
        mutateProject { p ->
            val idx = p.clips.indexOfFirst { it.clipId == target.clipId }
            if (idx < 0) p else {
                val mutable = p.clips.toMutableList()
                mutable[idx] = firstHalf
                mutable.add(idx + 1, secondHalf)
                p.copy(clips = mutable)
            }
        }
        _state.value = _state.value.copy(
            selectedClipId = secondHalf.clipId,
            feedbackMessage = "Split at ${formatMs(splitPoint)}"
        )
    }

    fun trimSelectedClip(trimDeltaMs: Long) {
        val clipId = _state.value.selectedClipId ?: return
        mutateProject(recordUndo = true) { proj ->
            proj.copy(
                clips = proj.clips.map { clip ->
                    if (clip.clipId == clipId) {
                        val newDur = (clip.durationMs + trimDeltaMs).coerceIn(700L, 60_000L)
                        clip.copy(
                            endMs = clip.startMs + newDur,
                            trimEndMs = clip.trimStartMs + newDur
                        )
                    } else clip
                }
            )
        }
    }

    private data class ClipTrim(val project: VideoProject, val clip: TimelineClip)
    private var clipTrim: ClipTrim? = null

    fun beginClipTrim(clipId: String) {
        val project = _state.value.project ?: return
        val clip = project.clips.firstOrNull { it.clipId == clipId && it.trackLayer == "MAIN" } ?: return
        if (clip.trimEndMs <= clip.trimStartMs) return
        pausePlayback()
        clipTrim = ClipTrim(project, clip)
    }

    fun previewClipTrim(fromStart: Boolean, deltaMs: Long) {
        val (original, clip) = clipTrim ?: return
        val (newStart, newEnd) = ClipTrimRange(clip.trimStartMs, clip.trimEndMs).drag(fromStart, deltaMs)
        val current = _state.value.project ?: return
        val existing = current.clips.firstOrNull { it.clipId == clip.clipId } ?: return
        if (existing.trimStartMs == newStart && existing.trimEndMs == newEnd) return
        val updated = recalculateTimeline(original.copy(clips = original.clips.map {
            if (it.clipId == clip.clipId) {
                it.copy(trimStartMs = newStart, trimEndMs = newEnd, endMs = it.startMs + newEnd - newStart)
            } else it
        }))
        _state.value = _state.value.copy(project = updated, playheadMs = _state.value.playheadMs.coerceAtMost(updated.durationMs))
    }

    fun finishClipTrim(cancelled: Boolean) {
        val trim = clipTrim ?: return
        clipTrim = null
        val current = _state.value.project ?: return
        if (current == trim.project) return
        if (cancelled) {
            _state.value = _state.value.copy(project = trim.project)
            return
        }
        undoStack.addLast(trim.project)
        if (undoStack.size > 35) undoStack.removeFirst()
        redoStack.clear()
        _state.value = _state.value.copy(canUndo = true, canRedo = false, syncStatus = "Saving...")
        scheduleAutoSave(current)
    }

    fun duplicateSelectedClip() {
        val clipId = _state.value.selectedClipId ?: return
        mutateProject { proj ->
            val idx = proj.clips.indexOfFirst { it.clipId == clipId }
            if (idx < 0 || proj.clips.size >= 40) proj else {
                val orig = proj.clips[idx]
                val copy = orig.copy(
                    clipId = "clip_${UUID.randomUUID().toString().take(8)}",
                    label = "${orig.label} Copy",
                    startMs = if (orig.trackLayer == "OVERLAY") orig.endMs else orig.startMs,
                    endMs = if (orig.trackLayer == "OVERLAY") orig.endMs + orig.durationMs else orig.endMs
                )
                val list = proj.clips.toMutableList()
                list.add(idx + 1, copy)
                proj.copy(clips = list)
            }
        }
        _state.value = _state.value.copy(feedbackMessage = "Clip duplicated")
    }

    fun deleteSelectedClip() {
        val clipId = _state.value.selectedClipId ?: return
        val proj = _state.value.project ?: return
        val target = proj.clips.firstOrNull { it.clipId == clipId } ?: return
        val mainCount = proj.clips.count { it.trackLayer == "MAIN" }
        if (target.trackLayer == "MAIN" && mainCount <= 1) {
            _state.value = _state.value.copy(feedbackMessage = "Keep at least 1 clip on main track")
            return
        }
        mutateProject { p -> p.copy(clips = p.clips.filterNot { it.clipId == clipId }) }
        _state.value = _state.value.copy(
            selectedClipId = _state.value.project?.clips?.firstOrNull()?.clipId,
            feedbackMessage = "Deleted"
        )
    }

    fun moveSelectedClip(direction: Int) {
        val clipId = _state.value.selectedClipId ?: return
        mutateProject { proj ->
            val mainClips = proj.clips.filter { it.trackLayer == "MAIN" }.toMutableList()
            val overlays = proj.clips.filter { it.trackLayer == "OVERLAY" }
            val idx = mainClips.indexOfFirst { it.clipId == clipId }
            val targetIdx = idx + direction
            if (idx < 0 || targetIdx !in mainClips.indices) proj else {
                val item = mainClips.removeAt(idx)
                mainClips.add(targetIdx, item)
                proj.copy(clips = mainClips + overlays)
            }
        }
    }

    fun updateSelectedClip(recordUndo: Boolean = true, transform: (TimelineClip) -> TimelineClip) {
        val clipId = _state.value.selectedClipId ?: _state.value.project?.clips?.firstOrNull()?.clipId ?: return
        mutateProject(recordUndo = recordUndo) { proj ->
            proj.copy(clips = proj.clips.map { if (it.clipId == clipId) transform(it) else it })
        }
    }

    fun updateSelectedClipTransform(scaleDelta: Float, panXNorm: Float, panYNorm: Float, rotDelta: Float) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: return
        val ph = _state.value.playheadMs
        val clipKfs = KeyframeCurveEngine.keyframesForClip(proj.keyframes, clip)
        val nearKf = clipKfs.firstOrNull { abs(it.timeMs - ph) <= 180L }
        if (nearKf != null) {
            mutateProject(recordUndo = false) { p ->
                p.copy(
                    keyframes = p.keyframes.map { kf ->
                        if (kf.keyframeId == nearKf.keyframeId) {
                            kf.copy(
                                scale = (kf.scale * scaleDelta).coerceIn(0.25, 3.0),
                                offsetX = (kf.offsetX + panXNorm).coerceIn(-0.85, 0.85),
                                offsetY = (kf.offsetY + panYNorm).coerceIn(-0.85, 0.85),
                                rotationDeg = (kf.rotationDeg + rotDelta).coerceIn(-180.0, 180.0)
                            )
                        } else kf
                    }
                )
            }
            _state.value = _state.value.copy(selectedKeyframeId = nearKf.keyframeId)
        } else if (clipKfs.isNotEmpty() || _state.value.timelineCurveEditorExpanded) {
            // Auto-keyframe at current playhead when animating a clip on the curve timeline
            val sampled = KeyframeCurveEngine.evaluateTransformAt(proj.keyframes, ph, clip)
            val newId = "kf_${UUID.randomUUID().toString().take(6)}"
            val clampedTime = ph.coerceIn(clip.startMs, clip.endMs)
            val newKf = KeyframePoint(
                keyframeId = newId,
                clipId = clip.clipId,
                timeMs = clampedTime,
                scale = (sampled.scale * scaleDelta).toDouble().coerceIn(0.25, 3.0),
                opacity = sampled.opacity.toDouble().coerceIn(0.0, 1.0),
                rotationDeg = (sampled.rotationDeg + rotDelta).toDouble().coerceIn(-180.0, 180.0),
                offsetX = (sampled.offsetX + panXNorm).toDouble().coerceIn(-0.85, 0.85),
                offsetY = (sampled.offsetY + panYNorm).toDouble().coerceIn(-0.85, 0.85),
                easingPreset = "EASE_IN_OUT",
                bezierX1 = 0.42,
                bezierY1 = 0.0,
                bezierX2 = 0.58,
                bezierY2 = 1.0
            )
            mutateProject(recordUndo = false) { p ->
                p.copy(keyframes = (p.keyframes + newKf).sortedBy { it.timeMs }.take(80))
            }
            _state.value = _state.value.copy(selectedKeyframeId = newId)
        } else {
            updateSelectedClip(recordUndo = false) { c ->
                c.copy(
                    scale = (c.scale * scaleDelta).coerceIn(0.25, 3.5),
                    offsetX = (c.offsetX + panXNorm).coerceIn(-0.85, 0.85),
                    offsetY = (c.offsetY + panYNorm).coerceIn(-0.85, 0.85),
                    rotationDeg = ((c.rotationDeg + rotDelta.toLong()) % 360L)
                )
            }
        }
    }

    fun resetSelectedClipTransform() {
        updateSelectedClip { it.copy(scale = 1.0, offsetX = 0.0, offsetY = 0.0, rotationDeg = 0L, flipHorizontal = false) }
        _state.value = _state.value.copy(feedbackMessage = "Transform reset")
    }

    fun applySpeedCurve(preset: SpeedCurvePreset) {
        val mapped = SpeedRampEngine.findPreset(preset.id)
        if (mapped != null) {
            applySpeedRampPreset(mapped)
        } else {
            updateSelectedClip { it.copy(speedCurve = preset.id, speed = preset.effectiveMultiplier) }
            _state.value = _state.value.copy(feedbackMessage = "Speed curve: ${preset.name}")
        }
    }

    fun applySpeedRampPreset(preset: SpeedRampPreset) {
        val avg = SpeedRampEngine.averageEffectiveSpeed(preset.nodes)
        val cloned = preset.nodes.mapIndexed { idx, pt ->
            pt.copy(pointId = "${preset.id.lowercase()}_${idx}_${UUID.randomUUID().toString().take(4)}")
        }
        updateSelectedClip { c ->
            c.copy(
                speedCurve = preset.id,
                speed = avg,
                speedRampPoints = cloned
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Speed ramp: ${preset.name}")
    }

    fun addSpeedRampPointAt(position: Double, speed: Double): String? {
        val clip = selectedClip() ?: return null
        val clampedPos = position.coerceIn(0.02, 0.98)
        val clampedSpd = speed.coerceIn(0.1, 10.0)
        val newId = "sr_${UUID.randomUUID().toString().take(6)}"
        updateSelectedClip(recordUndo = true) { c ->
            val base = SpeedRampEngine.activePointsFor(c).ifEmpty {
                listOf(
                    SpeedRampPoint("sr_start", 0.0, c.speed.coerceIn(0.1, 10.0), 0.45, 0.55),
                    SpeedRampPoint("sr_end", 1.0, c.speed.coerceIn(0.1, 10.0), 0.45, 0.55)
                )
            }
            val merged = (base + SpeedRampPoint(newId, clampedPos, clampedSpd, 0.45, 0.55))
                .sortedBy { it.position }
                .take(12)
            c.copy(
                speedCurve = "CUSTOM",
                speed = SpeedRampEngine.averageEffectiveSpeed(merged),
                speedRampPoints = merged
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Speed beat added (${SpeedRampEngine.formatSpeed(clampedSpd.toFloat())})")
        return newId
    }

    fun addSpeedRampPointAtPlayhead(): String? {
        val clip = selectedClip() ?: return null
        val dur = clip.durationMs.coerceAtLeast(1L).toDouble()
        val normPos = ((_state.value.playheadMs - clip.startMs) / dur).coerceIn(0.04, 0.96)
        val liveSpd = SpeedRampEngine.evaluateSpeedAt(clip, _state.value.playheadMs).toDouble()
        return addSpeedRampPointAt(normPos, liveSpd)
    }

    fun updateSpeedRampPoint(
        pointId: String,
        newPos: Double,
        newSpeed: Double,
        recordUndo: Boolean = false
    ) {
        val clampedSpd = newSpeed.coerceIn(0.1, 10.0)
        updateSelectedClip(recordUndo = recordUndo) { c ->
            val current = SpeedRampEngine.activePointsFor(c)
                .ifEmpty { SpeedRampEngine.findPreset("CUSTOM")?.nodes.orEmpty() }
            if (current.isEmpty()) c else {
                val sorted = current.sortedBy { it.position }
                val idx = sorted.indexOfFirst { it.pointId == pointId }
                if (idx < 0) c else {
                    val isFirst = idx == 0
                    val isLast = idx == sorted.lastIndex
                    val minPos = if (isFirst) 0.0 else (sorted[idx - 1].position + 0.03).coerceAtMost(0.96)
                    val maxPos = if (isLast) 1.0 else (sorted[idx + 1].position - 0.03).coerceAtLeast(0.04)
                    val finalPos = when {
                        isFirst -> 0.0
                        isLast -> 1.0
                        else -> newPos.coerceIn(minPos, maxPos)
                    }
                    val updated = sorted.map { pt ->
                        if (pt.pointId == pointId) pt.copy(position = finalPos, speed = clampedSpd) else pt
                    }
                    c.copy(
                        speedCurve = if (c.speedCurve == "NONE") "CUSTOM" else c.speedCurve,
                        speed = SpeedRampEngine.averageEffectiveSpeed(updated),
                        speedRampPoints = updated
                    )
                }
            }
        }
    }

    fun updateSpeedRampTension(pointId: String, smoothness: Double, recordUndo: Boolean = false) {
        val s = smoothness.coerceIn(0.10, 0.90)
        updateSelectedClip(recordUndo = recordUndo) { c ->
            val current = SpeedRampEngine.activePointsFor(c)
                .ifEmpty { SpeedRampEngine.findPreset("CUSTOM")?.nodes.orEmpty() }
            if (current.isEmpty()) c else {
                val updated = current.map { pt ->
                    if (pt.pointId == pointId) pt.copy(easeOut = s, easeIn = (1.0 - s).coerceIn(0.10, 0.90)) else pt
                }
                c.copy(
                    speedCurve = if (c.speedCurve == "NONE") "CUSTOM" else c.speedCurve,
                    speedRampPoints = updated
                )
            }
        }
    }

    fun deleteSpeedRampPoint(pointId: String) {
        updateSelectedClip(recordUndo = true) { c ->
            val current = SpeedRampEngine.activePointsFor(c).sortedBy { it.position }
            if (current.size <= 2) c else {
                val idx = current.indexOfFirst { it.pointId == pointId }
                if (idx <= 0 || idx >= current.lastIndex) c else {
                    val next = current.filterNot { it.pointId == pointId }
                    c.copy(
                        speedCurve = "CUSTOM",
                        speed = SpeedRampEngine.averageEffectiveSpeed(next),
                        speedRampPoints = next
                    )
                }
            }
        }
        _state.value = _state.value.copy(feedbackMessage = "Speed point removed")
    }

    fun resetSpeedRamp() {
        updateSelectedClip(recordUndo = true) { c ->
            c.copy(
                speed = 1.0,
                speedCurve = "NONE",
                speedRampPoints = emptyList()
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Speed ramp reset to 1.0x")
    }

    fun toggleSpeedRampPitchLock() {
        updateSelectedClip { it.copy(speedRampPitchLock = !it.speedRampPitchLock) }
    }

    fun toggleSpeedRampSmoothSlowMo() {
        updateSelectedClip { it.copy(speedRampSmoothSlowMo = !it.speedRampSmoothSlowMo) }
    }

    fun setClipAnimation(group: String, animId: String) {
        updateSelectedClip { clip ->
            when (group) {
                "IN" -> clip.copy(animationIn = animId)
                "OUT" -> clip.copy(animationOut = animId)
                else -> clip.copy(animationCombo = animId)
            }
        }
    }

    fun resetColorAdjustments() {
        updateSelectedClip {
            it.copy(
                brightness = 0.0,
                contrast = 0.0,
                saturation = 0.0,
                exposure = 0.0,
                warmth = 0.0,
                tint = 0.0,
                sharpen = 0.0,
                vignette = 0.0,
                grain = 0.0,
                fade = 0.0
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Adjustments reset")
    }

    // --- Pro Cinema Color Grading (3D LUTs, Exposure Curves, 3-Way Color Wheels, Saturation/Vibrance) ---
    fun toggleColorGradeBypass() {
        val next = !_state.value.colorGradeBypass
        _state.value = _state.value.copy(
            colorGradeBypass = next,
            feedbackMessage = if (next) "Compare: Raw Original" else "Compare: Graded Look"
        )
    }

    fun updateExposureCurvePoint(channel: CurveChannel, pointIndex: Int, newY: Double) {
        if (pointIndex !in 0..4) return
        val clamped = newY.coerceIn(0.0, 1.0)
        updateSelectedClip(recordUndo = false) { c ->
            fun updated(src: List<Double>): List<Double> {
                val base = if (src.size == 5) src.toMutableList() else ColorGradingEngine.defaultCurvePoints.toMutableList()
                base[pointIndex] = clamped
                return base
            }
            when (channel) {
                CurveChannel.LUMA -> c.copy(curveLuma = updated(c.curveLuma))
                CurveChannel.RED -> c.copy(curveRed = updated(c.curveRed))
                CurveChannel.GREEN -> c.copy(curveGreen = updated(c.curveGreen))
                CurveChannel.BLUE -> c.copy(curveBlue = updated(c.curveBlue))
            }
        }
    }

    fun applyExposureCurvePreset(channel: CurveChannel, points: List<Double>) {
        if (points.size != 5) return
        updateSelectedClip { c ->
            when (channel) {
                CurveChannel.LUMA -> c.copy(curveLuma = points)
                CurveChannel.RED -> c.copy(curveRed = points)
                CurveChannel.GREEN -> c.copy(curveGreen = points)
                CurveChannel.BLUE -> c.copy(curveBlue = points)
            }
        }
    }

    fun resetExposureCurve(channel: CurveChannel) {
        applyExposureCurvePreset(channel, ColorGradingEngine.defaultCurvePoints)
        _state.value = _state.value.copy(feedbackMessage = "${channel.label} curve reset")
    }

    fun updateColorWheel(zone: ColorWheelZone, x: Double, y: Double) {
        val cx = x.coerceIn(-1.0, 1.0)
        val cy = y.coerceIn(-1.0, 1.0)
        updateSelectedClip(recordUndo = false) { c ->
            when (zone) {
                ColorWheelZone.LIFT -> c.copy(liftWheelX = cx, liftWheelY = cy)
                ColorWheelZone.GAMMA -> c.copy(gammaWheelX = cx, gammaWheelY = cy)
                ColorWheelZone.GAIN -> c.copy(gainWheelX = cx, gainWheelY = cy)
            }
        }
    }

    fun updateColorWheelLuminance(zone: ColorWheelZone, value: Double) {
        val clamped = value.coerceIn(-0.5, 0.5)
        updateSelectedClip(recordUndo = false) { c ->
            when (zone) {
                ColorWheelZone.LIFT -> c.copy(shadowsLift = clamped)
                ColorWheelZone.GAMMA -> c.copy(midtonesGamma = clamped)
                ColorWheelZone.GAIN -> c.copy(highlightsGain = clamped)
            }
        }
    }

    fun resetColorWheel(zone: ColorWheelZone) {
        updateSelectedClip { c ->
            when (zone) {
                ColorWheelZone.LIFT -> c.copy(liftWheelX = 0.0, liftWheelY = 0.0, shadowsLift = 0.0)
                ColorWheelZone.GAMMA -> c.copy(gammaWheelX = 0.0, gammaWheelY = 0.0, midtonesGamma = 0.0)
                ColorWheelZone.GAIN -> c.copy(gainWheelX = 0.0, gainWheelY = 0.0, highlightsGain = 0.0)
            }
        }
        _state.value = _state.value.copy(feedbackMessage = "${zone.label} wheel reset")
    }

    fun resetFullColorGrading() {
        mutateProject { proj ->
            val targetId = _state.value.selectedClipId ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" }?.clipId
            proj.copy(
                activeLut = "none",
                lutIntensity = 0.85,
                clips = proj.clips.map { c ->
                    if (c.clipId == targetId) {
                        c.copy(
                            brightness = 0.0,
                            contrast = 0.0,
                            saturation = 0.0,
                            vibrance = 0.0,
                            exposure = 0.0,
                            warmth = 0.0,
                            tint = 0.0,
                            vignette = 0.0,
                            grain = 0.0,
                            fade = 0.0,
                            shadowsLift = 0.0,
                            midtonesGamma = 0.0,
                            highlightsGain = 0.0,
                            liftWheelX = 0.0,
                            liftWheelY = 0.0,
                            gammaWheelX = 0.0,
                            gammaWheelY = 0.0,
                            gainWheelX = 0.0,
                            gainWheelY = 0.0,
                            curveLuma = ColorGradingEngine.defaultCurvePoints,
                            curveRed = ColorGradingEngine.defaultCurvePoints,
                            curveGreen = ColorGradingEngine.defaultCurvePoints,
                            curveBlue = ColorGradingEngine.defaultCurvePoints
                        )
                    } else c
                }
            )
        }
        _state.value = _state.value.copy(colorGradeBypass = false, feedbackMessage = "Color grade reset")
    }

    fun setCanvasBackground(mode: String, colorHex: Long? = null) {
        mutateProject { proj ->
            proj.copy(
                clips = proj.clips.map { clip ->
                    if (clip.trackLayer == "MAIN") {
                        clip.copy(
                            canvasBgMode = mode,
                            canvasColorHex = colorHex ?: clip.canvasColorHex
                        )
                    } else clip
                }
            )
        }
    }

    fun applySoundEffect(sfx: SfxPreset) {
        updateSelectedClip { it.copy(sfxTag = sfx.name) }
        _state.value = _state.value.copy(feedbackMessage = "SFX added: ${sfx.name}")
    }

    fun addKeyframeAtPlayhead() {
        val ph = _state.value.playheadMs
        val proj = _state.value.project ?: return
        val clip = selectedClip()
        val clipKfs = KeyframeCurveEngine.keyframesForClip(proj.keyframes, clip)
        val existingNear = clipKfs.firstOrNull { abs(it.timeMs - ph) <= 180L }
        if (existingNear != null) {
            mutateProject { p ->
                p.copy(keyframes = p.keyframes.filterNot { it.keyframeId == existingNear.keyframeId })
            }
            _state.value = _state.value.copy(feedbackMessage = "Keyframe removed")
            return
        }

        // Sample exact interpolated state at playhead so inserting a keyframe never snaps/jumps
        val sampled = KeyframeCurveEngine.evaluateTransformAt(proj.keyframes, ph, clip)
        mutateProject { p ->
            val kf = KeyframePoint(
                keyframeId = "kf_${UUID.randomUUID().toString().take(6)}",
                clipId = clip?.clipId.orEmpty(),
                timeMs = ph,
                scale = sampled.scale.toDouble().coerceIn(0.25, 3.0),
                opacity = sampled.opacity.toDouble().coerceIn(0.0, 1.0),
                rotationDeg = sampled.rotationDeg.toDouble().coerceIn(-180.0, 180.0),
                offsetX = sampled.offsetX.toDouble().coerceIn(-0.85, 0.85),
                offsetY = sampled.offsetY.toDouble().coerceIn(-0.85, 0.85),
                easingPreset = "EASE_IN_OUT",
                bezierX1 = 0.42,
                bezierY1 = 0.0,
                bezierX2 = 0.58,
                bezierY2 = 1.0
            )
            p.copy(keyframes = (p.keyframes + kf).sortedBy { it.timeMs }.take(80))
        }
        _state.value = _state.value.copy(feedbackMessage = "Keyframe added at ${formatMs(ph)}")
    }

    fun addKeyframeAtTime(timeMs: Long, property: KeyframeProperty? = null, value: Float? = null): String? {
        val proj = _state.value.project ?: return null
        val clip = selectedClip()
        val clampedTime = if (clip != null) {
            timeMs.coerceIn(clip.startMs, clip.endMs)
        } else {
            timeMs.coerceIn(0L, proj.durationMs)
        }
        val sampled = KeyframeCurveEngine.evaluateTransformAt(proj.keyframes, clampedTime, clip)
        val newId = "kf_${UUID.randomUUID().toString().take(6)}"
        var kf = KeyframePoint(
            keyframeId = newId,
            clipId = clip?.clipId.orEmpty(),
            timeMs = clampedTime,
            scale = sampled.scale.toDouble().coerceIn(0.25, 3.0),
            opacity = sampled.opacity.toDouble().coerceIn(0.0, 1.0),
            rotationDeg = sampled.rotationDeg.toDouble().coerceIn(-180.0, 180.0),
            offsetX = sampled.offsetX.toDouble().coerceIn(-0.85, 0.85),
            offsetY = sampled.offsetY.toDouble().coerceIn(-0.85, 0.85),
            easingPreset = "EASE_IN_OUT",
            bezierX1 = 0.42,
            bezierY1 = 0.0,
            bezierX2 = 0.58,
            bezierY2 = 1.0
        )
        if (property != null && value != null) {
            kf = property.writeTo(kf, value)
        }
        mutateProject { p ->
            p.copy(keyframes = (p.keyframes + kf).sortedBy { it.timeMs }.take(80))
        }
        seekTo(clampedTime)
        _state.value = _state.value.copy(feedbackMessage = "Keyframe added at ${formatMs(clampedTime)}")
        return newId
    }

    fun createStarterKeyframeRamp(property: KeyframeProperty) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: return
        val existingClipKfs = KeyframeCurveEngine.keyframesForClip(proj.keyframes, clip)
        val (startVal, endVal) = when (property) {
            KeyframeProperty.SCALE -> 1.0f to 1.45f
            KeyframeProperty.POSITION_X -> -0.22f to 0.22f
            KeyframeProperty.POSITION_Y -> 0.20f to -0.15f
            KeyframeProperty.ROTATION -> -14f to 14f
            KeyframeProperty.OPACITY -> 0.15f to 1.0f
        }

        // Preserve existing clip keyframes if >=2 exist so multi-property animation stays intact!
        if (existingClipKfs.size >= 2) {
            val firstId = existingClipKfs.first().keyframeId
            val lastId = existingClipKfs.last().keyframeId
            mutateProject { p ->
                p.copy(
                    keyframes = p.keyframes.map { kf ->
                        when (kf.keyframeId) {
                            firstId -> property.writeTo(kf, startVal)
                            lastId -> property.writeTo(kf, endVal)
                            else -> kf
                        }
                    }
                )
            }
            _state.value = _state.value.copy(
                activeCurveProperty = property,
                selectedKeyframeId = firstId,
                feedbackMessage = "Animated ${property.label} across existing keyframes"
            )
            seekTo(existingClipKfs.first().timeMs)
            return
        }

        val startT = clip.startMs + (clip.durationMs * 0.12f).toLong()
        val endT = clip.startMs + (clip.durationMs * 0.88f).toLong()
        val base = KeyframeCurveEngine.evaluateTransformAt(proj.keyframes, startT, clip)
        val kfStartId = "kf_${UUID.randomUUID().toString().take(6)}"
        val kfStartBase = KeyframePoint(
            keyframeId = kfStartId,
            clipId = clip.clipId,
            timeMs = startT,
            scale = base.scale.toDouble().coerceIn(0.25, 3.0),
            opacity = base.opacity.toDouble().coerceIn(0.0, 1.0),
            rotationDeg = base.rotationDeg.toDouble().coerceIn(-180.0, 180.0),
            offsetX = base.offsetX.toDouble().coerceIn(-0.85, 0.85),
            offsetY = base.offsetY.toDouble().coerceIn(-0.85, 0.85),
            easingPreset = "EASE_IN_OUT",
            bezierX1 = 0.42,
            bezierY1 = 0.0,
            bezierX2 = 0.58,
            bezierY2 = 1.0
        )
        val kfEndBase = kfStartBase.copy(
            keyframeId = "kf_${UUID.randomUUID().toString().take(6)}",
            timeMs = endT
        )
        val kf1 = property.writeTo(kfStartBase, startVal)
        val kf2 = property.writeTo(kfEndBase, endVal)
        mutateProject { p ->
            val kept = p.keyframes.filterNot { it.clipId == clip.clipId }
            p.copy(keyframes = (kept + kf1 + kf2).sortedBy { it.timeMs }.take(80))
        }
        _state.value = _state.value.copy(
            activeCurveProperty = property,
            selectedKeyframeId = kfStartId,
            feedbackMessage = "Created smooth ${property.label} curve"
        )
        seekTo(startT)
    }

    fun toggleTimelineCurveEditor() {
        val next = !_state.value.timelineCurveEditorExpanded
        _state.value = _state.value.copy(timelineCurveEditorExpanded = next)
    }

    fun setTimelineCurveEditorExpanded(expanded: Boolean) {
        _state.value = _state.value.copy(timelineCurveEditorExpanded = expanded)
    }

    fun setActiveCurveProperty(property: KeyframeProperty) {
        _state.value = _state.value.copy(activeCurveProperty = property)
    }

    fun selectKeyframe(keyframeId: String?) {
        _state.value = _state.value.copy(selectedKeyframeId = keyframeId)
    }

    fun nudgeKeyframeValue(keyframeId: String?, property: KeyframeProperty, direction: Int) {
        val proj = _state.value.project ?: return
        val clip = selectedClip()
        val clipKfs = KeyframeCurveEngine.keyframesForClip(proj.keyframes, clip)
        val target = clipKfs.firstOrNull { it.keyframeId == keyframeId }
            ?: clipKfs.firstOrNull { abs(it.timeMs - _state.value.playheadMs) <= 220L }
        val delta = property.stepSize * direction
        if (target != null) {
            val nextVal = (property.readFrom(target) + delta).coerceIn(property.minValue, property.maxValue)
            updateKeyframeProperty(target.keyframeId, property, nextVal, recordUndo = true)
            _state.value = _state.value.copy(selectedKeyframeId = target.keyframeId)
        } else {
            val currentVal = KeyframeCurveEngine.evaluatePropertyAt(
                sortedClipKeyframes = clipKfs,
                property = property,
                timeMs = _state.value.playheadMs,
                fallback = property.readFromClip(clip)
            )
            val nextVal = (currentVal + delta).coerceIn(property.minValue, property.maxValue)
            val createdId = addKeyframeAtTime(_state.value.playheadMs, property, nextVal)
            if (createdId != null) {
                _state.value = _state.value.copy(selectedKeyframeId = createdId)
            }
        }
    }

    fun nudgeKeyframeTime(keyframeId: String, deltaMs: Long) {
        val proj = _state.value.project ?: return
        val target = proj.keyframes.firstOrNull { it.keyframeId == keyframeId } ?: return
        moveKeyframeTime(keyframeId, target.timeMs + deltaMs, recordUndo = true)
    }

    fun applyEasingPresetToActiveSegment(preset: EasingCurvePreset) {
        val proj = _state.value.project ?: return
        val clip = selectedClip()
        val clipKfs = KeyframeCurveEngine.keyframesForClip(proj.keyframes, clip)
        if (clipKfs.size < 2) {
            createStarterKeyframeRamp(_state.value.activeCurveProperty)
            val refreshed = KeyframeCurveEngine.keyframesForClip(
                _state.value.project?.keyframes.orEmpty(),
                selectedClip()
            )
            val first = refreshed.firstOrNull() ?: return
            updateKeyframeBezierCurve(
                keyframeId = first.keyframeId,
                presetId = preset.id,
                x1 = preset.x1.toDouble(),
                y1 = preset.y1.toDouble(),
                x2 = preset.x2.toDouble(),
                y2 = preset.y2.toDouble(),
                recordUndo = false
            )
            _state.value = _state.value.copy(
                selectedKeyframeId = first.keyframeId,
                feedbackMessage = "Curve: ${preset.name}"
            )
            return
        }
        val selId = _state.value.selectedKeyframeId
        val activeIdx = selId?.let { id -> clipKfs.indexOfFirst { it.keyframeId == id } } ?: -1
        val segStart = when {
            activeIdx in 0 until clipKfs.lastIndex -> clipKfs[activeIdx]
            activeIdx == clipKfs.lastIndex -> clipKfs[clipKfs.lastIndex - 1]
            else -> {
                val ph = _state.value.playheadMs
                val idx = (0 until clipKfs.lastIndex).firstOrNull { ph in clipKfs[it].timeMs..clipKfs[it + 1].timeMs } ?: 0
                clipKfs[idx]
            }
        }
        updateKeyframeBezierCurve(
            keyframeId = segStart.keyframeId,
            presetId = preset.id,
            x1 = preset.x1.toDouble(),
            y1 = preset.y1.toDouble(),
            x2 = preset.x2.toDouble(),
            y2 = preset.y2.toDouble(),
            recordUndo = true
        )
        _state.value = _state.value.copy(
            selectedKeyframeId = segStart.keyframeId,
            feedbackMessage = "Easing: ${preset.name}"
        )
    }

    fun applyEasingPresetToAllClipSegments(preset: EasingCurvePreset) {
        val proj = _state.value.project ?: return
        val clip = selectedClip()
        val clipKfIds = KeyframeCurveEngine.keyframesForClip(proj.keyframes, clip).map { it.keyframeId }.toSet()
        if (clipKfIds.isEmpty()) return
        mutateProject(recordUndo = true) { p ->
            p.copy(
                keyframes = p.keyframes.map { kf ->
                    if (kf.keyframeId in clipKfIds) {
                        kf.copy(
                            easingPreset = preset.id,
                            bezierX1 = preset.x1.toDouble(),
                            bezierY1 = preset.y1.toDouble(),
                            bezierX2 = preset.x2.toDouble(),
                            bezierY2 = preset.y2.toDouble()
                        )
                    } else kf
                }
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Applied ${preset.name} to all clip curves")
    }

    fun updateKeyframeProperty(
        keyframeId: String,
        property: KeyframeProperty,
        value: Float,
        recordUndo: Boolean = false
    ) {
        mutateProject(recordUndo = recordUndo) { proj ->
            proj.copy(
                keyframes = proj.keyframes.map { kf ->
                    if (kf.keyframeId == keyframeId) property.writeTo(kf, value) else kf
                }
            )
        }
    }

    fun moveKeyframeTime(
        keyframeId: String,
        newTimeMs: Long,
        recordUndo: Boolean = false
    ) {
        val clip = selectedClip()
        val maxDur = _state.value.project?.durationMs ?: 12000L
        val clamped = if (clip != null) {
            newTimeMs.coerceIn(clip.startMs, clip.endMs)
        } else {
            newTimeMs.coerceIn(0L, maxDur)
        }
        mutateProject(recordUndo = recordUndo) { proj ->
            proj.copy(
                keyframes = proj.keyframes.map { kf ->
                    if (kf.keyframeId == keyframeId) kf.copy(timeMs = clamped) else kf
                }.sortedBy { it.timeMs }
            )
        }
        seekTo(clamped)
    }

    fun updateKeyframeBezierCurve(
        keyframeId: String,
        presetId: String,
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double,
        recordUndo: Boolean = false
    ) {
        mutateProject(recordUndo = recordUndo) { proj ->
            proj.copy(
                keyframes = proj.keyframes.map { kf ->
                    if (kf.keyframeId == keyframeId) {
                        kf.copy(
                            easingPreset = presetId,
                            bezierX1 = x1.coerceIn(0.0, 1.0),
                            bezierY1 = y1.coerceIn(-0.8, 1.8),
                            bezierX2 = x2.coerceIn(0.0, 1.0),
                            bezierY2 = y2.coerceIn(-0.8, 1.8)
                        )
                    } else kf
                }
            )
        }
    }

    fun deleteKeyframe(keyframeId: String) {
        mutateProject(recordUndo = true) { proj ->
            proj.copy(keyframes = proj.keyframes.filterNot { it.keyframeId == keyframeId })
        }
        _state.value = _state.value.copy(feedbackMessage = "Keyframe deleted")
    }

    fun clearClipKeyframes() {
        val clip = selectedClip()
        val cid = clip?.clipId.orEmpty()
        mutateProject(recordUndo = true) { proj ->
            proj.copy(keyframes = proj.keyframes.filterNot { it.clipId.isEmpty() || it.clipId == cid })
        }
        _state.value = _state.value.copy(feedbackMessage = "Cleared clip keyframes")
    }

    fun jumpToAdjacentKeyframe(direction: Int): KeyframePoint? {
        val proj = _state.value.project ?: return null
        val clip = selectedClip()
        val kfs = KeyframeCurveEngine.keyframesForClip(proj.keyframes, clip)
        if (kfs.isEmpty()) return null
        val ph = _state.value.playheadMs
        val target = if (direction < 0) {
            kfs.lastOrNull { it.timeMs < ph - 40L } ?: kfs.first()
        } else {
            kfs.firstOrNull { it.timeMs > ph + 40L } ?: kfs.last()
        }
        seekTo(target.timeMs)
        return target
    }

    fun selectedClip(): TimelineClip? {
        val p = _state.value.project ?: return null
        return p.clips.firstOrNull { it.clipId == _state.value.selectedClipId }
            ?: p.clips.firstOrNull { it.trackLayer == "MAIN" }
            ?: p.clips.firstOrNull()
    }

    // --- Visual, Audio, Speed, Project Settings ---
    fun setTitle(newTitle: String) = mutateProject { it.copy(title = newTitle.take(80)) }
    fun setAspectRatio(ratio: String) = mutateProject { it.copy(aspectRatio = ratio) }
    fun setLut(lutId: String) = mutateProject { it.copy(activeLut = lutId) }
    fun setLutIntensity(intensity: Float) = mutateProject(recordUndo = false) {
        it.copy(lutIntensity = intensity.toDouble().coerceIn(0.0, 1.0))
    }
    fun setFilter(filterId: String) = mutateProject { it.copy(activeFilter = filterId) }
    fun setVisualEffect(effectId: String) = mutateProject { it.copy(activeEffect = effectId) }
    fun setTransition(transitionId: String) = mutateProject {
        it.copy(activeTransition = transitionId, transitionDurationMs = 0L)
    }

    fun setTransitionDuration(durationMs: Long) = mutateProject {
        it.copy(transitionDurationMs = durationMs.coerceIn(160L, 1000L))
    }

    fun toggleSavedEffect(id: String) {
        val next = _state.value.savedEffectIds.let { if (id in it) it - id else it + id }
        prefs?.edit()?.putStringSet("saved_effects", next)?.apply()
        _state.value = _state.value.copy(
            savedEffectIds = next,
            feedbackMessage = if (id in next) "Saved to Favorites" else "Removed from Saved"
        )
    }

    fun toggleSavedFilter(id: String) {
        val next = _state.value.savedFilterIds.let { if (id in it) it - id else it + id }
        prefs?.edit()?.putStringSet("saved_filters", next)?.apply()
        _state.value = _state.value.copy(
            savedFilterIds = next,
            feedbackMessage = if (id in next) "Filter saved" else "Filter removed"
        )
    }

    fun toggleSavedTransition(id: String) {
        val next = _state.value.savedTransitionIds.let { if (id in it) it - id else it + id }
        prefs?.edit()?.putStringSet("saved_transitions", next)?.apply()
        _state.value = _state.value.copy(
            savedTransitionIds = next,
            feedbackMessage = if (id in next) "Transition saved" else "Transition removed"
        )
    }

    fun toggleSavedAnimation(id: String) {
        val next = _state.value.savedAnimationIds.let { if (id in it) it - id else it + id }
        prefs?.edit()?.putStringSet("saved_animations", next)?.apply()
        _state.value = _state.value.copy(
            savedAnimationIds = next,
            feedbackMessage = if (id in next) "Animation saved" else "Animation removed"
        )
    }
    fun setGlobalSpeed(speed: Float) = mutateProject {
        it.copy(playbackSpeed = speed.toDouble().coerceIn(0.1, 10.0))
    }
    fun setVolume(vol: Float) = mutateProject(recordUndo = false) {
        it.copy(volume = vol.toDouble().coerceIn(0.0, 2.0))
    }
    fun setStabilization(level: Float) = mutateProject(recordUndo = false) {
        it.copy(stabilizationLevel = level.toDouble().coerceIn(0.0, 1.0))
    }
    fun setMotionBlur(amount: Float) = mutateProject(recordUndo = false) {
        it.copy(motionBlurAmount = amount.toDouble().coerceIn(0.0, 1.0))
    }
    fun toggleAiVoiceClean() = mutateProject { it.copy(aiVoiceClean = !it.aiVoiceClean) }
    fun toggleVoiceReduction() {
        _state.value = _state.value.copy(voiceReduction = !_state.value.voiceReduction)
    }
    fun toggleAutoFrame() {
        _state.value = _state.value.copy(autoFrameEnabled = !_state.value.autoFrameEnabled)
    }
    fun setAudioFx(fxId: String) {
        _state.value = _state.value.copy(activeAudioFx = fxId, feedbackMessage = "Voice effect applied")
    }
    fun setAudioStretch(stretch: Float) {
        _state.value = _state.value.copy(audioStretch = stretch.coerceIn(0.5f, 2.0f))
    }

    fun activeAudioClip(): TimelineClip? {
        return _state.value.project?.clips?.firstOrNull { it.trackLayer == "AUDIO" }
    }

    fun importBackgroundMusic(context: Context, uri: Uri, displayName: String? = null) {
        val proj = _state.value.project ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(audioAnalyzing = true)
            val resolvedName = displayName?.takeIf { it.isNotBlank() } ?: run {
                var name = "Background Music"
                try {
                    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            val raw = c.getString(0).orEmpty()
                            if (raw.isNotBlank()) name = raw.substringBeforeLast('.').take(30)
                        }
                    }
                } catch (_: Exception) {}
                name
            }
            val sensitivity = _state.value.beatSensitivity
            val analysis = AudioDspEngine.analyzeAudioUri(context, uri, proj.durationMs, sensitivity)
            val currentEq = _state.value.eqBandsDb.map { it.toDouble() }
            val currentEqPreset = _state.value.eqPresetId
            mutateProject { p ->
                val withoutOldAudio = p.clips.filterNot { it.trackLayer == "AUDIO" }
                val bgmClip = TimelineClip(
                    clipId = "bgm_${UUID.randomUUID().toString().take(8)}",
                    label = resolvedName.take(36),
                    mediaUri = uri.toString(),
                    mediaType = "AUDIO",
                    trackLayer = "AUDIO",
                    startMs = 0L,
                    endMs = p.durationMs,
                    trimStartMs = 0L,
                    trimEndMs = p.durationMs,
                    eqPreset = currentEqPreset,
                    eqBandsDb = currentEq,
                    accentHex = 0xFF00D68FL
                )
                p.copy(
                    clips = withoutOldAudio + bgmClip,
                    beatSyncEnabled = true,
                    beatMarkersMs = analysis.beatMarkersMs
                )
            }
            _state.value = _state.value.copy(
                audioAnalyzing = false,
                audioWaveformPeaks = analysis.waveformPeaks,
                audioBpm = analysis.estimatedBpm,
                feedbackMessage = "Loaded '$resolvedName' • ${analysis.beatMarkersMs.size} beats (${analysis.estimatedBpm} BPM)"
            )
        }
    }

    fun selectBuiltInBgmTrack(context: Context, track: StudioBgmTrack) {
        val proj = _state.value.project ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(audioAnalyzing = true)
            val wavUri = AudioDspEngine.getOrSynthesizeStudioTrackUri(context, track, proj.durationMs)
            val analysis = AudioDspEngine.analyzeAudioUri(context, wavUri, proj.durationMs, _state.value.beatSensitivity)
            val currentEq = _state.value.eqBandsDb.map { it.toDouble() }
            val currentEqPreset = _state.value.eqPresetId
            mutateProject { p ->
                val withoutOldAudio = p.clips.filterNot { it.trackLayer == "AUDIO" }
                val bgmClip = TimelineClip(
                    clipId = "bgm_${track.id.takeLast(8)}",
                    label = track.title,
                    mediaUri = wavUri.toString(),
                    mediaType = "AUDIO",
                    trackLayer = "AUDIO",
                    startMs = 0L,
                    endMs = p.durationMs,
                    trimStartMs = 0L,
                    trimEndMs = p.durationMs,
                    eqPreset = currentEqPreset,
                    eqBandsDb = currentEq,
                    accentHex = track.accentHex
                )
                p.copy(
                    clips = withoutOldAudio + bgmClip,
                    beatSyncEnabled = true,
                    beatMarkersMs = analysis.beatMarkersMs
                )
            }
            _state.value = _state.value.copy(
                audioAnalyzing = false,
                audioWaveformPeaks = analysis.waveformPeaks,
                audioBpm = track.bpm,
                feedbackMessage = "Music: ${track.title} • ${analysis.beatMarkersMs.size} auto-beats"
            )
        }
    }

    fun removeBackgroundMusic() {
        mutateProject { p ->
            p.copy(
                clips = p.clips.filterNot { it.trackLayer == "AUDIO" },
                beatSyncEnabled = false,
                beatMarkersMs = emptyList()
            )
        }
        val dur = _state.value.project?.durationMs ?: 12000L
        _state.value = _state.value.copy(
            audioWaveformPeaks = AudioDspEngine.fallbackAnalysis(dur, 124).waveformPeaks,
            feedbackMessage = "Background music removed"
        )
    }

    fun setBeatSensitivity(sensitivity: Float) {
        _state.value = _state.value.copy(beatSensitivity = sensitivity.coerceIn(0.5f, 1.5f))
    }

    fun runAutoBeatSync(context: Context, sensitivity: Float = _state.value.beatSensitivity) {
        val proj = _state.value.project ?: return
        val clampedSens = sensitivity.coerceIn(0.5f, 1.5f)
        _state.value = _state.value.copy(beatSensitivity = clampedSens, audioAnalyzing = true)
        viewModelScope.launch {
            val audioUriStr = activeAudioClip()?.mediaUri?.takeIf { it.isNotBlank() }
                ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" && it.mediaUri.isNotBlank() && it.mediaType == "VIDEO" }?.mediaUri
            val analysis = if (!audioUriStr.isNullOrBlank()) {
                AudioDspEngine.analyzeAudioUri(context, Uri.parse(audioUriStr), proj.durationMs, clampedSens)
            } else {
                AudioDspEngine.fallbackAnalysis(proj.durationMs, _state.value.audioBpm, clampedSens)
            }
            mutateProject { it.copy(beatSyncEnabled = true, beatMarkersMs = analysis.beatMarkersMs) }
            _state.value = _state.value.copy(
                audioAnalyzing = false,
                audioWaveformPeaks = analysis.waveformPeaks,
                audioBpm = analysis.estimatedBpm,
                feedbackMessage = "Auto-Beat Sync: ${analysis.beatMarkersMs.size} markers (${analysis.estimatedBpm} BPM)"
            )
        }
    }

    fun toggleBeatMarkerAtPlayhead() {
        val proj = _state.value.project ?: return
        val ph = _state.value.playheadMs
        val near = proj.beatMarkersMs.firstOrNull { abs(it - ph) <= 160L }
        if (near != null) {
            mutateProject { p ->
                val updated = p.beatMarkersMs.filterNot { it == near }
                p.copy(beatMarkersMs = updated, beatSyncEnabled = updated.isNotEmpty())
            }
            _state.value = _state.value.copy(feedbackMessage = "Beat marker removed")
        } else {
            mutateProject { p ->
                val updated = (p.beatMarkersMs + ph).distinct().sorted().take(98)
                p.copy(beatMarkersMs = updated, beatSyncEnabled = true)
            }
            _state.value = _state.value.copy(feedbackMessage = "Beat marker added at ${formatMs(ph)}")
        }
    }

    fun jumpToAdjacentBeat(direction: Int) {
        val beats = _state.value.project?.beatMarkersMs?.sorted().orEmpty()
        if (beats.isEmpty()) return
        val ph = _state.value.playheadMs
        val target = if (direction < 0) {
            beats.lastOrNull { it < ph - 40L } ?: beats.first()
        } else {
            beats.firstOrNull { it > ph + 40L } ?: beats.last()
        }
        seekTo(target)
    }

    fun setEqBandGain(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in 0..4) return
        val clamped = gainDb.coerceIn(-12f, 12f)
        val updated = _state.value.eqBandsDb.toMutableList().apply {
            while (size < 5) add(0f)
            this[bandIndex] = clamped
        }
        _state.value = _state.value.copy(eqPresetId = "CUSTOM", eqBandsDb = updated)
        persistEqToProject("CUSTOM", updated)
    }

    fun applyEqPreset(preset: EqPreset) {
        val bands = preset.bandsDb.take(5).let { if (it.size == 5) it else listOf(0f, 0f, 0f, 0f, 0f) }
        _state.value = _state.value.copy(eqPresetId = preset.id, eqBandsDb = bands)
        persistEqToProject(preset.id, bands)
        _state.value = _state.value.copy(feedbackMessage = "EQ: ${preset.name}")
    }

    fun resetEq() {
        applyEqPreset(AudioDspEngine.eqPresets.first())
    }

    private fun persistEqToProject(presetId: String, bands: List<Float>) {
        val asDouble = bands.map { it.toDouble() }
        mutateProject(recordUndo = false) { proj ->
            val hasAudioClip = proj.clips.any { it.trackLayer == "AUDIO" }
            val targetId = if (hasAudioClip) {
                proj.clips.first { it.trackLayer == "AUDIO" }.clipId
            } else {
                proj.clips.firstOrNull { it.trackLayer == "MAIN" }?.clipId
            }
            if (targetId == null) proj else {
                proj.copy(
                    clips = proj.clips.map { c ->
                        if (c.clipId == targetId) c.copy(eqPreset = presetId, eqBandsDb = asDouble) else c
                    }
                )
            }
        }
    }

    fun runBeatDetection(bpm: Int = 128) {
        val dur = _state.value.project?.durationMs ?: 12000L
        val analysis = AudioDspEngine.fallbackAnalysis(dur, bpm, _state.value.beatSensitivity)
        mutateProject { it.copy(beatSyncEnabled = true, beatMarkersMs = analysis.beatMarkersMs) }
        _state.value = _state.value.copy(
            audioWaveformPeaks = analysis.waveformPeaks,
            audioBpm = bpm,
            feedbackMessage = "Detected ${analysis.beatMarkersMs.size} beats ($bpm BPM)"
        )
    }

    fun setExportConfig(resolution: String, fps: Long, format: String) {
        mutateProject {
            it.copy(exportResolution = resolution, exportFps = fps, exportFormat = format)
        }
    }

    // --- Text, Captions & Stickers ---
    fun addManualCaption(
        text: String,
        style: String = "YELLOW_POP",
        animation: String = "BOUNCE",
        colorHex: Long = 0xFFFFE600L
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val ph = _state.value.playheadMs
        val dur = _state.value.project?.durationMs ?: 12000L
        val newId = "cap_${UUID.randomUUID().toString().take(8)}"
        val cap = CaptionSegment(
            captionId = newId,
            startMs = ph,
            endMs = (ph + 3000L).coerceAtMost(dur),
            text = clean.take(180),
            style = style,
            language = _state.value.captionLanguage,
            itemType = "CAPTION",
            animation = animation,
            colorHex = colorHex,
            fontFamily = _state.value.defaultCaptionFont
        )
        mutateProject { it.copy(captions = (it.captions + cap).sortedBy { c -> c.startMs }.take(80)) }
        _state.value = _state.value.copy(selectedCaptionId = newId)
    }

    fun addStickerAtPlayhead(preset: StickerPreset) {
        val ph = _state.value.playheadMs
        val dur = _state.value.project?.durationMs ?: 12000L
        val newId = "stk_${UUID.randomUUID().toString().take(8)}"
        val sticker = CaptionSegment(
            captionId = newId,
            startMs = ph,
            endMs = (ph + 3500L).coerceAtMost(dur),
            text = preset.glyph,
            style = preset.style,
            itemType = "STICKER",
            animation = "ZOOM_POP",
            colorHex = preset.colorHex,
            fontSizeScale = 1.25,
            posX = 0.0,
            posY = -0.22
        )
        mutateProject { it.copy(captions = (it.captions + sticker).sortedBy { c -> c.startMs }.take(80)) }
        _state.value = _state.value.copy(
            selectedCaptionId = newId,
            feedbackMessage = "Sticker '${preset.label}' added"
        )
    }

    fun updateCaptionText(captionId: String, newText: String) {
        val clean = newText.trim()
        if (clean.isEmpty()) return
        mutateProject { proj ->
            proj.copy(captions = proj.captions.map { if (it.captionId == captionId) it.copy(text = clean.take(180)) else it })
        }
    }

    fun updateCaptionColor(colorHex: Long) {
        val targetId = _state.value.selectedCaptionId
        mutateProject { proj ->
            proj.copy(
                captions = proj.captions.map { c ->
                    if (targetId == null || c.captionId == targetId) c.copy(colorHex = colorHex) else c
                }
            )
        }
    }

    fun updateCaptionAnimation(animation: String) {
        val targetId = _state.value.selectedCaptionId
        mutateProject { proj ->
            proj.copy(
                captions = proj.captions.map { c ->
                    if (targetId == null || c.captionId == targetId) c.copy(animation = animation) else c
                }
            )
        }
    }

    fun updateCaptionPosition(captionId: String, dxNorm: Double, dyNorm: Double) {
        mutateProject(recordUndo = false) { proj ->
            proj.copy(
                captions = proj.captions.map { c ->
                    if (c.captionId == captionId) {
                        if (c.trackedClipId.isNotBlank()) {
                            c.copy(
                                trackOffsetX = (c.trackOffsetX + dxNorm).coerceIn(-0.44, 0.44),
                                trackOffsetY = (c.trackOffsetY + dyNorm).coerceIn(-0.44, 0.44)
                            )
                        } else {
                            c.copy(
                                posX = (c.posX + dxNorm).coerceIn(-0.42, 0.42),
                                posY = (c.posY + dyNorm).coerceIn(-0.42, 0.42)
                            )
                        }
                    } else c
                }
            )
        }
    }

    fun deleteCaption(captionId: String) {
        mutateProject { it.copy(captions = it.captions.filterNot { c -> c.captionId == captionId }) }
    }

    fun updateCaptionStyle(style: String) {
        mutateProject { proj ->
            proj.copy(captions = proj.captions.map { if (it.itemType == "CAPTION") it.copy(style = style) else it })
        }
    }

    fun updateCaptionFont(fontFamily: String, applyToAll: Boolean = true) {
        _state.value = _state.value.copy(defaultCaptionFont = fontFamily)
        val targetId = _state.value.selectedCaptionId
        mutateProject { proj ->
            proj.copy(
                captions = proj.captions.map { c ->
                    if (c.itemType == "CAPTION" && (applyToAll || targetId == null || c.captionId == targetId)) {
                        c.copy(fontFamily = fontFamily)
                    } else c
                }
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Subtitle font updated")
    }

    fun updateCaptionSize(sizeScale: Float) {
        val clamped = sizeScale.toDouble().coerceIn(0.65, 2.2)
        val targetId = _state.value.selectedCaptionId
        mutateProject(recordUndo = false) { proj ->
            proj.copy(
                captions = proj.captions.map { c ->
                    if (c.itemType == "CAPTION" && (targetId == null || c.captionId == targetId)) {
                        c.copy(fontSizeScale = clamped)
                    } else c
                }
            )
        }
    }

    // --- Version History Checkpoints ---
    fun saveVersionCheckpoint(label: String) {
        val proj = _state.value.project ?: return
        viewModelScope.launch {
            val nextProj = proj.copy(versionNumber = proj.versionNumber + 1L)
            repository.saveProject(nextProj)
            val result = repository.createVersionSnapshot(nextProj, label)
            result.onSuccess {
                _state.value = _state.value.copy(
                    project = nextProj,
                    syncStatus = "v${nextProj.versionNumber}",
                    feedbackMessage = "Saved checkpoint v${nextProj.versionNumber}"
                )
            }.onFailure { err ->
                _state.value = _state.value.copy(errorMessage = err.localizedMessage ?: "Failed to save checkpoint.")
            }
        }
    }

    fun restoreVersion(version: ProjectVersion) {
        mutateProject { proj ->
            proj.copy(
                activeLut = version.activeLut,
                activeEffect = version.activeEffect,
                clips = if (version.clips.isNotEmpty()) version.clips else proj.clips,
                captions = version.captions,
                versionNumber = proj.versionNumber + 1L
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Restored v${version.versionNumber}")
    }

    // --- Firebase AI Logic Tools inside Editor ---
    fun runAiTranscribeTimelineSpeech(
        context: Context,
        language: String = _state.value.captionLanguage,
        fontFamily: String = _state.value.defaultCaptionFont,
        hintTopic: String = ""
    ) {
        val proj = _state.value.project ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                captionLanguage = language,
                defaultCaptionFont = fontFamily,
                aiBusyMessage = "Extracting speech & AI transcribing ($language)...",
                errorMessage = null
            )
            try {
                // Prioritize real video track speech, fallback to audio track
                val speechSourceUriStr = proj.clips
                    .firstOrNull { it.trackLayer == "MAIN" && it.mediaUri.isNotBlank() && it.mediaType == "VIDEO" }
                    ?.mediaUri
                    ?: proj.clips.firstOrNull { it.trackLayer == "AUDIO" && it.mediaUri.isNotBlank() }?.mediaUri

                val audioWavBytes = if (!speechSourceUriStr.isNullOrBlank()) {
                    AudioDspEngine.extractSpeechAudioWavBytes(
                        context = context,
                        uri = Uri.parse(speechSourceUriStr),
                        maxDurationMs = proj.durationMs.coerceAtMost(45_000L)
                    )
                } else null

                val mediaUri = selectedClip()?.mediaUri.orEmpty()
                val frame = VideoExportEngine.extractSampleFrame(context, mediaUri, _state.value.playheadMs * 1000L)
                val generated = aiRepository.transcribeTimelineSpeechToCaptions(
                    audioWavBytes = audioWavBytes,
                    durationMs = proj.durationMs,
                    language = language,
                    hintTopic = hintTopic.ifBlank { proj.title },
                    fontFamily = fontFamily,
                    frameBitmap = frame
                )
                mutateProject { p ->
                    val stickersOnly = p.captions.filter { it.itemType == "STICKER" }
                    p.copy(captions = generated + stickersOnly)
                }
                val firstCap = generated.firstOrNull()
                if (firstCap != null) {
                    seekTo(firstCap.startMs)
                }
                _state.value = _state.value.copy(
                    aiBusyMessage = null,
                    selectedCaptionId = firstCap?.captionId,
                    feedbackMessage = if (audioWavBytes != null) {
                        "Transcribed ${generated.size} speech subtitles ($language)"
                    } else {
                        "Generated ${generated.size} synced AI subtitles ($language)"
                    }
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = "AI Speech Transcription timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Speech Transcription failed", e)
                _state.value = _state.value.copy(
                    aiBusyMessage = null,
                    errorMessage = e.localizedMessage ?: "AI Speech Transcription failed."
                )
            }
        }
    }

    fun runAiAutoCaptions(context: Context, topicOrTranscript: String, language: String = _state.value.captionLanguage) {
        val proj = _state.value.project ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(aiBusyMessage = "AI generating synced captions...", errorMessage = null)
            try {
                val mediaUri = selectedClip()?.mediaUri.orEmpty()
                val frame = VideoExportEngine.extractSampleFrame(context, mediaUri, _state.value.playheadMs * 1000L)
                val generated = aiRepository.generateAutoCaptions(
                    scriptOrTopic = topicOrTranscript.ifBlank { proj.title },
                    durationMs = proj.durationMs,
                    language = language,
                    frameBitmap = frame,
                    fontFamily = _state.value.defaultCaptionFont
                )
                mutateProject { p ->
                    val stickersOnly = p.captions.filter { it.itemType == "STICKER" }
                    p.copy(captions = generated + stickersOnly)
                }
                _state.value = _state.value.copy(
                    aiBusyMessage = null,
                    selectedCaptionId = generated.firstOrNull()?.captionId,
                    feedbackMessage = "Generated ${generated.size} AI captions"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = "AI Auto-Caption timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Auto-Caption failed", e)
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = e.localizedMessage ?: "AI Auto-Caption failed.")
            }
        }
    }

    fun runAiTranslateCaptions(targetLanguage: String) {
        val captions = _state.value.project?.captions?.filter { it.itemType == "CAPTION" }.orEmpty()
        if (captions.isEmpty()) {
            _state.value = _state.value.copy(feedbackMessage = "Add captions first before translating.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(aiBusyMessage = "Translating captions to $targetLanguage...", errorMessage = null)
            try {
                val translated = aiRepository.translateCaptions(captions, targetLanguage)
                mutateProject { p ->
                    val stickersOnly = p.captions.filter { it.itemType == "STICKER" }
                    p.copy(captions = translated + stickersOnly)
                }
                _state.value = _state.value.copy(aiBusyMessage = null, feedbackMessage = "Translated to $targetLanguage")
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = "Translation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Translate failed", e)
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = e.localizedMessage ?: "AI translation failed.")
            }
        }
    }

    fun runAiSceneAutoCut(context: Context, brief: String, bpm: Int = 128) {
        val proj = _state.value.project ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(aiBusyMessage = "AI Auto-Cut planning beats & LUT...", errorMessage = null)
            try {
                val mediaUri = selectedClip()?.mediaUri.orEmpty()
                val frame = VideoExportEngine.extractSampleFrame(context, mediaUri)
                val plan = aiRepository.generateSceneAutoCut(
                    moodOrBrief = brief.ifBlank { proj.title },
                    durationMs = proj.durationMs,
                    bpm = bpm,
                    frameBitmap = frame
                )
                val accents = listOf(0xFF00D4FFL, 0xFFFF2D78L, 0xFF8B5CF6L, 0xFFFFB020L)
                val baseUri = proj.clips.firstOrNull { it.trackLayer == "MAIN" && it.mediaUri.isNotBlank() }?.mediaUri.orEmpty()
                val newClips = plan.cuts.mapIndexed { idx, seg ->
                    TimelineClip(
                        clipId = "clip_ai_${UUID.randomUUID().toString().take(6)}",
                        label = seg.label,
                        mediaUri = baseUri,
                        mediaType = "VIDEO",
                        trackLayer = "MAIN",
                        startMs = seg.startMs,
                        endMs = seg.endMs,
                        trimStartMs = seg.startMs,
                        trimEndMs = seg.endMs,
                        speed = seg.speed,
                        animationIn = if (idx % 2 == 0) "ZOOM_IN" else "SHAKE_IN",
                        accentHex = accents[idx % accents.size]
                    )
                }
                mutateProject { p ->
                    val overlays = p.clips.filter { it.trackLayer == "OVERLAY" }
                    p.copy(
                        activeLut = plan.recommendedLut,
                        activeEffect = plan.recommendedEffect,
                        activeTransition = plan.recommendedTransition,
                        beatSyncEnabled = true,
                        beatMarkersMs = plan.beatMarkersMs,
                        clips = (if (newClips.isNotEmpty()) newClips else p.clips.filter { it.trackLayer == "MAIN" }) + overlays
                    )
                }
                _state.value = _state.value.copy(aiBusyMessage = null, feedbackMessage = "AI Auto-Cut applied: ${plan.summary}")
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = "AI Auto-Cut timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Scene Auto-Cut failed", e)
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = e.localizedMessage ?: "AI Auto-Cut failed.")
            }
        }
    }

    fun runAiGenerateOverlayClip(context: Context, prompt: String) {
        val proj = _state.value.project ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(aiBusyMessage = "Generating AI B-Roll (30-60s)...", errorMessage = null)
            try {
                val bitmap: Bitmap = aiRepository.generateAiVisual(prompt, proj.aspectRatio)
                val savedUri = VideoExportEngine.saveBitmapToCacheUri(context, bitmap, "ai_broll")
                mutateProject { p ->
                    val newClip = TimelineClip(
                        clipId = "clip_ai_${UUID.randomUUID().toString().take(6)}",
                        label = "AI B-Roll",
                        mediaUri = savedUri,
                        mediaType = "AI_GENERATED",
                        trackLayer = "MAIN",
                        startMs = p.durationMs,
                        endMs = p.durationMs + 4000L,
                        trimStartMs = 0L,
                        trimEndMs = 4000L,
                        accentHex = 0xFF8B5CF6L
                    )
                    p.copy(clips = p.clips + newClip)
                }
                _state.value = _state.value.copy(
                    aiBusyMessage = null,
                    selectedClipId = _state.value.project?.clips?.lastOrNull { it.trackLayer == "MAIN" }?.clipId,
                    feedbackMessage = "AI B-Roll clip added!"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = "AI B-Roll timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Visual generation failed", e)
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = e.localizedMessage ?: "AI B-Roll failed.")
            }
        }
    }

    fun runAiEnhanceSelectedFrame(context: Context, mode: AiEnhanceMode) {
        val clip = selectedClip()
        viewModelScope.launch {
            _state.value = _state.value.copy(aiBusyMessage = "Running ${mode.label} (30-60s)...", errorMessage = null)
            try {
                val frame = VideoExportEngine.extractSampleFrame(
                    context,
                    clip?.mediaUri.orEmpty(),
                    _state.value.playheadMs * 1000L
                ) ?: error("Select a video or photo clip first so AI can enhance its frame.")
                val enhanced = aiRepository.enhanceOrEditPhoto(frame, mode)
                val savedUri = VideoExportEngine.saveBitmapToCacheUri(context, enhanced, "ai_enhanced")
                mutateProject { p ->
                    val newClip = TimelineClip(
                        clipId = "clip_enh_${UUID.randomUUID().toString().take(6)}",
                        label = mode.label.take(18),
                        mediaUri = savedUri,
                        mediaType = "AI_GENERATED",
                        trackLayer = "MAIN",
                        startMs = p.durationMs,
                        endMs = p.durationMs + 4000L,
                        trimStartMs = 0L,
                        trimEndMs = 4000L,
                        accentHex = 0xFFFF2D78L
                    )
                    p.copy(clips = p.clips + newClip)
                }
                _state.value = _state.value.copy(aiBusyMessage = null, feedbackMessage = "${mode.label} applied!")
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = "${mode.label} timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Enhance failed", e)
                _state.value = _state.value.copy(aiBusyMessage = null, errorMessage = e.localizedMessage ?: "AI enhancement failed.")
            }
        }
    }

    // --- AI Subject Masking, Feathering & Motion Tracking ---
    fun toggleSubjectMaskMatte() {
        _state.value = _state.value.copy(showSubjectMaskMatte = !_state.value.showSubjectMaskMatte)
    }

    fun toggleAiSubjectMask() {
        val clip = selectedClip() ?: return
        val next = !clip.aiMaskEnabled
        updateSelectedClip { c ->
            val ensureTracks = if (c.aiMaskTrackPoints.isEmpty()) {
                listOf(
                    SubjectTrackKeyframe(0L, 0.5, 0.5, 0.27, 0.36, 0.0, 1.0),
                    SubjectTrackKeyframe(c.durationMs, 0.5, 0.5, 0.27, 0.36, 0.0, 1.0)
                )
            } else c.aiMaskTrackPoints
            c.copy(
                aiMaskEnabled = next,
                aiMaskLabel = c.aiMaskLabel.ifBlank { "Manual Subject Mask" },
                aiMaskTrackPoints = ensureTracks
            )
        }
        _state.value = _state.value.copy(
            feedbackMessage = if (next) "Subject Mask enabled" else "Subject Mask paused"
        )
    }

    fun toggleAiSubjectMaskInvert() {
        updateSelectedClip { it.copy(aiMaskInvert = !it.aiMaskInvert, aiMaskEnabled = true) }
        val inv = selectedClip()?.aiMaskInvert == true
        _state.value = _state.value.copy(
            feedbackMessage = if (inv) "Mask inverted: Grading Subject" else "Mask normal: Grading Background"
        )
    }

    fun toggleAiSubjectMaskTracking() {
        updateSelectedClip { it.copy(aiMaskTrackingEnabled = !it.aiMaskTrackingEnabled) }
    }

    fun applySubjectBgPreset(preset: BgIsolationPreset) {
        updateSelectedClip { c ->
            val ensureTracks = if (c.aiMaskTrackPoints.isEmpty()) {
                listOf(
                    SubjectTrackKeyframe(0L, 0.5, 0.5, 0.27, 0.36, 0.0, 1.0),
                    SubjectTrackKeyframe(c.durationMs, 0.5, 0.5, 0.27, 0.36, 0.0, 1.0)
                )
            } else c.aiMaskTrackPoints
            c.copy(
                aiMaskEnabled = true,
                aiMaskBgEffect = preset.id,
                aiMaskBgBlur = preset.bgBlur,
                aiMaskBgSaturation = preset.bgSaturation,
                aiMaskBgExposure = preset.bgExposure,
                aiMaskBgTemp = preset.bgTemp,
                aiMaskBgIntensity = preset.bgIntensity,
                aiMaskTrackPoints = ensureTracks
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Isolated BG: ${preset.label}")
    }

    fun updateSubjectMaskParams(
        feather: Double? = null,
        expansion: Double? = null,
        bgBlur: Double? = null,
        bgSaturation: Double? = null,
        bgExposure: Double? = null,
        bgTemp: Double? = null,
        bgIntensity: Double? = null
    ) {
        updateSelectedClip(recordUndo = false) { c ->
            c.copy(
                aiMaskEnabled = true,
                aiMaskFeather = feather?.coerceIn(0.0, 1.0) ?: c.aiMaskFeather,
                aiMaskExpansion = expansion?.coerceIn(-0.25, 0.25) ?: c.aiMaskExpansion,
                aiMaskBgBlur = bgBlur?.coerceIn(0.0, 1.0) ?: c.aiMaskBgBlur,
                aiMaskBgSaturation = bgSaturation?.coerceIn(-1.0, 1.0) ?: c.aiMaskBgSaturation,
                aiMaskBgExposure = bgExposure?.coerceIn(-0.5, 0.5) ?: c.aiMaskBgExposure,
                aiMaskBgTemp = bgTemp?.coerceIn(-0.5, 0.5) ?: c.aiMaskBgTemp,
                aiMaskBgIntensity = bgIntensity?.coerceIn(0.0, 1.0) ?: c.aiMaskBgIntensity
            )
        }
    }

    fun updateSubjectMaskPositionAtPlayhead(
        dxNorm: Double = 0.0,
        dyNorm: Double = 0.0,
        newCenterX: Double? = null,
        newCenterY: Double? = null,
        newScale: Double? = null,
        recordUndo: Boolean = false
    ) {
        val clip = selectedClip() ?: return
        val localMs = (_state.value.playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)
        val evaluated = SubjectMaskEngine.evaluateMaskAt(clip, _state.value.playheadMs)
        val targetX = (newCenterX ?: (evaluated.centerX + dxNorm)).coerceIn(0.08, 0.92)
        val targetY = (newCenterY ?: (evaluated.centerY + dyNorm)).coerceIn(0.08, 0.92)
        val targetScale = (newScale ?: evaluated.scale.toDouble()).coerceIn(0.45, 2.0)

        updateSelectedClip(recordUndo = recordUndo) { c ->
            val existing = c.aiMaskTrackPoints.toMutableList()
            val nearIdx = existing.indexOfFirst { abs(it.timeMs - localMs) <= 220L }
            val updatedNode = SubjectTrackKeyframe(
                timeMs = localMs,
                centerX = targetX,
                centerY = targetY,
                radiusX = evaluated.radiusX.toDouble(),
                radiusY = evaluated.radiusY.toDouble(),
                rotationDeg = evaluated.rotationDeg.toDouble(),
                scale = targetScale
            )
            if (nearIdx >= 0) {
                existing[nearIdx] = updatedNode
            } else {
                existing.add(updatedNode)
            }
            c.copy(
                aiMaskEnabled = true,
                aiMaskTrackPoints = existing.sortedBy { it.timeMs }.take(16)
            )
        }
    }

    fun addSubjectTrackKeyframeAtPlayhead() {
        val clip = selectedClip() ?: return
        val localMs = (_state.value.playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)
        val evaluated = SubjectMaskEngine.evaluateMaskAt(clip, _state.value.playheadMs)
        updateSubjectMaskPositionAtPlayhead(
            newCenterX = evaluated.centerX.toDouble(),
            newCenterY = evaluated.centerY.toDouble(),
            newScale = evaluated.scale.toDouble(),
            recordUndo = true
        )
        _state.value = _state.value.copy(feedbackMessage = "Track keyframe locked at ${formatMs(clip.startMs + localMs)}")
    }

    fun clearAiSubjectMask() {
        updateSelectedClip { c ->
            c.copy(
                aiMaskEnabled = false,
                aiMaskLabel = "",
                aiMaskConfidence = 0.0,
                aiMaskInvert = false,
                aiMaskContourX = emptyList(),
                aiMaskContourY = emptyList(),
                aiMaskTrackPoints = emptyList()
            )
        }
        _state.value = _state.value.copy(showSubjectMaskMatte = false, feedbackMessage = "AI Subject Mask cleared")
    }

    fun runAiDetectAndTrackSubject(context: Context, targetHint: String = "") {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                aiBusyMessage = "AI detecting subject contour & motion track...",
                errorMessage = null
            )
            try {
                val dur = clip.durationMs.coerceAtLeast(1000L)
                val sampleFrames = withContext(Dispatchers.IO) {
                    val frames = mutableListOf<Pair<Long, Bitmap>>()
                    if (clip.mediaUri.isNotBlank()) {
                        val sampleFractions = if (clip.mediaType == "VIDEO") listOf(0.10, 0.50, 0.88) else listOf(0.0)
                        for (frac in sampleFractions) {
                            val localMs = (dur * frac).toLong()
                            val bmp = VideoExportEngine.extractSampleFrame(
                                context = context,
                                uriString = clip.mediaUri,
                                timeUs = (clip.trimStartMs + localMs) * 1000L
                            )
                            if (bmp != null) {
                                frames.add(localMs to downscaleForVision(bmp))
                            }
                        }
                    }
                    if (frames.isEmpty()) {
                        val resId = StudioCatalog.coverDrawableFor(proj.coverPreset)
                        val decoded = BitmapFactory.decodeResource(context.resources, resId)
                        if (decoded != null) {
                            frames.add(0L to downscaleForVision(decoded))
                        }
                    }
                    frames
                }
                if (sampleFrames.isEmpty()) {
                    error("Unable to sample a frame from the selected clip.")
                }

                val result = aiRepository.detectAndTrackSubjectMask(
                    frames = sampleFrames,
                    clipDurationMs = dur,
                    targetHint = targetHint
                )
                val recommendedPreset = SubjectMaskEngine.findPreset(result.recommendedBgEffect)

                updateSelectedClip { c ->
                    c.copy(
                        aiMaskEnabled = true,
                        aiMaskLabel = result.subjectLabel,
                        aiMaskConfidence = result.confidence,
                        aiMaskFeather = result.recommendedFeather,
                        aiMaskTrackingEnabled = true,
                        aiMaskBgEffect = recommendedPreset.id,
                        aiMaskBgBlur = recommendedPreset.bgBlur,
                        aiMaskBgSaturation = recommendedPreset.bgSaturation,
                        aiMaskBgExposure = recommendedPreset.bgExposure,
                        aiMaskBgTemp = recommendedPreset.bgTemp,
                        aiMaskBgIntensity = recommendedPreset.bgIntensity,
                        aiMaskContourX = result.contourX,
                        aiMaskContourY = result.contourY,
                        aiMaskTrackPoints = result.trackKeyframes
                    )
                }

                val pct = (result.confidence * 100).toInt()
                _state.value = _state.value.copy(
                    aiBusyMessage = null,
                    showSubjectMaskMatte = true,
                    feedbackMessage = "AI masked \"${result.subjectLabel}\" ($pct% · ${result.trackKeyframes.size} track KF)"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(
                    aiBusyMessage = null,
                    errorMessage = "AI Subject Masking timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Subject Masking failed", e)
                _state.value = _state.value.copy(
                    aiBusyMessage = null,
                    errorMessage = e.localizedMessage ?: "AI Subject Masking failed."
                )
            }
        }
    }

    // --- AI Super-Resolution 4K Video Upscaler ---
    fun toggleUpscaleEnabled() {
        val clip = selectedClip() ?: return
        val next = !clip.aiUpscaleEnabled
        val tier = SuperResolutionEngine.findTier(clip.aiUpscaleTargetRes)
        mutateProject { proj ->
            val targetId = clip.clipId
            proj.copy(
                exportResolution = if (next) tier.exportResKey else proj.exportResolution,
                clips = proj.clips.map { c ->
                    if (c.clipId == targetId) c.copy(aiUpscaleEnabled = next) else c
                }
            )
        }
        _state.value = _state.value.copy(
            upscaleCompareActive = if (!next) false else _state.value.upscaleCompareActive,
            feedbackMessage = if (next) "AI ${tier.label} Upscaler enabled" else "AI Upscaler bypassed"
        )
    }

    fun selectUpscaleTargetRes(targetResId: String) {
        val tier = SuperResolutionEngine.findTier(targetResId)
        mutateProject { proj ->
            val targetId = _state.value.selectedClipId ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" }?.clipId
            proj.copy(
                exportResolution = tier.exportResKey,
                clips = proj.clips.map { c ->
                    if (c.clipId == targetId) c.copy(aiUpscaleTargetRes = tier.id) else c
                }
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Target upscale set to ${tier.label} (${tier.dimensions})")
    }

    fun selectUpscaleModel(modelId: String) {
        val model = SuperResolutionEngine.findModel(modelId)
        updateSelectedClip { c ->
            c.copy(
                aiUpscaleModel = model.id,
                aiUpscaleSharpness = model.defaultSharpness,
                aiUpscaleDetail = model.defaultDetail,
                aiUpscaleDenoise = model.defaultDenoise,
                aiUpscaleHdrBoost = model.defaultHdrBoost
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Neural model: ${model.name}")
    }

    fun updateUpscaleParams(
        sharpness: Double? = null,
        detail: Double? = null,
        denoise: Double? = null,
        hdrBoost: Double? = null
    ) {
        updateSelectedClip(recordUndo = false) { c ->
            c.copy(
                aiUpscaleEnabled = true,
                aiUpscaleSharpness = sharpness?.coerceIn(0.0, 1.0) ?: c.aiUpscaleSharpness,
                aiUpscaleDetail = detail?.coerceIn(0.0, 1.0) ?: c.aiUpscaleDetail,
                aiUpscaleDenoise = denoise?.coerceIn(0.0, 1.0) ?: c.aiUpscaleDenoise,
                aiUpscaleHdrBoost = hdrBoost?.coerceIn(0.0, 1.0) ?: c.aiUpscaleHdrBoost
            )
        }
    }

    fun toggleUpscaleCompare() {
        _state.value = _state.value.copy(upscaleCompareActive = !_state.value.upscaleCompareActive)
    }

    fun setUpscaleSplitRatio(ratio: Float) {
        _state.value = _state.value.copy(upscaleSplitRatio = ratio.coerceIn(0.06f, 0.94f))
    }

    fun clearUpscaleError() {
        _state.value = _state.value.copy(upscaleError = null)
    }

    fun resetClipUpscale() {
        updateSelectedClip { c ->
            c.copy(
                aiUpscaleEnabled = false,
                aiUpscaleScoreBefore = 0L,
                aiUpscaleScoreAfter = 0L,
                aiUpscaleDiagnosis = "",
                aiUpscalePreviewUri = "",
                aiUpscaleSharpness = 0.72,
                aiUpscaleDetail = 0.78,
                aiUpscaleDenoise = 0.44,
                aiUpscaleHdrBoost = 0.48
            )
        }
        _state.value = _state.value.copy(
            upscaleCompareActive = false,
            upscaleArtifacts = emptyList(),
            upscaleError = null,
            feedbackMessage = "AI 4K Upscaler reset"
        )
    }

    /**
     * Replaces a photo/AI clip's source frame directly with the neural-reconstructed 4K frame,
     * or locks the 4K neural enhancement profile for video clips ready for 4K Media3 export.
     */
    fun applyUpscaledMasterToClip() {
        val clip = selectedClip() ?: return
        val tier = SuperResolutionEngine.findTier(clip.aiUpscaleTargetRes)
        if (clip.mediaType != "VIDEO" && clip.aiUpscalePreviewUri.isNotBlank()) {
            mutateProject { proj ->
                proj.copy(
                    exportResolution = tier.exportResKey,
                    clips = proj.clips.map { c ->
                        if (c.clipId == clip.clipId) {
                            c.copy(
                                mediaUri = c.aiUpscalePreviewUri,
                                aiUpscaleEnabled = true,
                                aiUpscaleSourceRes = tier.id
                            )
                        } else c
                    }
                )
            }
            _state.value = _state.value.copy(
                upscaleCompareActive = false,
                feedbackMessage = "Clip upgraded to Neural ${tier.label} master!"
            )
        } else {
            mutateProject { proj ->
                proj.copy(
                    exportResolution = tier.exportResKey,
                    clips = proj.clips.map { c ->
                        if (c.clipId == clip.clipId) c.copy(aiUpscaleEnabled = true) else c
                    }
                )
            }
            _state.value = _state.value.copy(
                feedbackMessage = "Neural ${tier.label} enhancement locked for live playback & 4K export!"
            )
        }
    }

    /**
     * Dual-Stage Firebase AI Logic Neural Super-Resolution Upscaler:
     * Stage 1: Probes native clip resolution + extracts current playhead frame.
     * Stage 2: Runs Gemini Vision (`gemini-4-hydrogen` + `gemini-3.5-flash-lite` failover)
     *          to diagnose artifacts, score clarity, and synthesize optimal neural enhancement weights.
     * Stage 3: Runs Neural 4K Frame Reconstruction (`gemini-nano-banana-2.1`) to produce a genuine
     *          super-resolved keyframe for interactive Before/After split-screen inspection & 4K upgrade.
     */
    fun runAiSuperResolutionUpscale(
        context: Context,
        targetResId: String? = null,
        modelId: String? = null
    ) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.upscaleProcessing) return

        val tier = SuperResolutionEngine.findTier(targetResId ?: clip.aiUpscaleTargetRes)
        val neuralModel = SuperResolutionEngine.findModel(modelId ?: clip.aiUpscaleModel)
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                upscaleProcessing = true,
                upscaleStage = "Probing native clip resolution & sampling frame...",
                upscaleProgress = 0.14f,
                upscaleError = null,
                errorMessage = null
            )
            try {
                // 1. Probe authentic resolution + decode current frame (device media OR studio preset cover)
                val probed = SuperResolutionEngine.probeMediaResolution(context, clip.mediaUri)
                val localTimeMs = (_state.value.playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)
                val sampleBitmap = withContext(Dispatchers.IO) {
                    val extracted = if (clip.mediaUri.isNotBlank()) {
                        VideoExportEngine.extractSampleFrame(
                            context = context,
                            uriString = clip.mediaUri,
                            timeUs = (clip.trimStartMs + localTimeMs) * 1000L
                        )
                    } else null
                    extracted ?: BitmapFactory.decodeResource(
                        context.resources,
                        StudioCatalog.coverDrawableFor(proj.coverPreset)
                    )?.let { downscaleForVision(it, 768) }
                } ?: error("Unable to extract a frame from the selected clip.")

                // 2. Stage 1 AI: Gemini Vision Neural Quality Diagnostics & Parameter Calibration
                _state.value = _state.value.copy(
                    upscaleStage = "Gemini Vision diagnosing ${probed.shortLabel} artifacts & sharpness...",
                    upscaleProgress = 0.36f
                )
                val analysis = aiRepository.analyzeClipForSuperResolution(
                    frameBitmap = downscaleForVision(sampleBitmap, 720),
                    sourceResLabel = probed.fullLabel,
                    targetRes = tier.label,
                    selectedModelId = neuralModel.id
                )

                // Apply diagnosed parameters immediately so the live clip updates even while 4K reconstruction streams
                mutateProject { p ->
                    p.copy(
                        exportResolution = tier.exportResKey,
                        clips = p.clips.map { c ->
                            if (c.clipId == clip.clipId) {
                                c.copy(
                                    aiUpscaleEnabled = true,
                                    aiUpscaleTargetRes = tier.id,
                                    aiUpscaleModel = neuralModel.id,
                                    aiUpscaleSourceRes = probed.shortLabel,
                                    aiUpscaleSharpness = analysis.sharpness,
                                    aiUpscaleDetail = analysis.detail,
                                    aiUpscaleDenoise = analysis.denoise,
                                    aiUpscaleHdrBoost = analysis.hdrBoost,
                                    aiUpscaleScoreBefore = analysis.qualityBefore.toLong(),
                                    aiUpscaleScoreAfter = analysis.qualityAfter.toLong(),
                                    aiUpscaleDiagnosis = analysis.diagnosis
                                )
                            } else c
                        }
                    )
                }

                // 3. Stage 2 AI: Neural Super-Resolution Frame Reconstruction via gemini-nano-banana-2.1
                _state.value = _state.value.copy(
                    upscaleStage = "Neural ${tier.label} super-resolution frame synthesis (30–50s)...",
                    upscaleProgress = 0.68f,
                    upscaleArtifacts = analysis.detectedArtifacts
                )
                val upscaledBitmap = aiRepository.reconstructNeural4KFrame(
                    inputBitmap = sampleBitmap,
                    targetRes = tier.label,
                    modelDirective = neuralModel.promptDirective,
                    sharpness = analysis.sharpness,
                    detail = analysis.detail,
                    denoise = analysis.denoise,
                    hdrBoost = analysis.hdrBoost,
                    aspectRatio = proj.aspectRatio
                )

                _state.value = _state.value.copy(
                    upscaleStage = "Caching neural ${tier.label} master & enabling Split Compare...",
                    upscaleProgress = 0.94f
                )
                val savedUpscaledUri = VideoExportEngine.saveBitmapToCacheUri(
                    context = context,
                    bitmap = upscaledBitmap,
                    prefix = "ai_4k_${clip.clipId}"
                )

                updateSelectedClip(recordUndo = false) { c ->
                    c.copy(
                        aiUpscaleEnabled = true,
                        aiUpscalePreviewUri = savedUpscaledUri
                    )
                }

                _state.value = _state.value.copy(
                    upscaleProcessing = false,
                    upscaleStage = "",
                    upscaleProgress = 1f,
                    upscaleCompareActive = true,
                    upscaleSplitRatio = 0.50f,
                    feedbackMessage = "AI Upscaled ${probed.shortLabel} → ${tier.label} (Clarity ${analysis.qualityBefore} → ${analysis.qualityAfter})"
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(EDITOR_TAG, "AI Super-Resolution timed out", e)
                _state.value = _state.value.copy(
                    upscaleProcessing = false,
                    upscaleStage = "",
                    upscaleProgress = 0f,
                    upscaleError = "Neural 4K upscaling timed out. Please check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Super-Resolution failed", e)
                _state.value = _state.value.copy(
                    upscaleProcessing = false,
                    upscaleStage = "",
                    upscaleProgress = 0f,
                    upscaleError = e.localizedMessage ?: "AI 4K super-resolution failed."
                )
            }
        }
    }

    // --- AI Green Screen (Chroma Key) Background Removal, Spill Suppression & Edge Correction ---
    fun toggleChromaKey() {
        val clip = selectedClip() ?: return
        val next = !clip.chromaKeyEnabled
        updateSelectedClip { it.copy(chromaKeyEnabled = next) }
        _state.value = _state.value.copy(
            chromaKeyMatteView = if (!next) false else _state.value.chromaKeyMatteView,
            chromaKeyEyedropperActive = if (!next) false else _state.value.chromaKeyEyedropperActive,
            feedbackMessage = if (next) "Chroma Key enabled" else "Chroma Key bypassed"
        )
    }

    fun setChromaKeyColor(colorHex: Long) {
        updateSelectedClip {
            it.copy(
                chromaKeyEnabled = true,
                chromaKeyColorHex = colorHex,
                chromaKeyAiCompositeUri = ""
            )
        }
        _state.value = _state.value.copy(
            chromaKeyEyedropperActive = false,
            feedbackMessage = "Key color set to ${ChromaKeyEngine.formatHex(colorHex)}"
        )
    }

    fun updateChromaKeyParams(
        similarity: Double? = null,
        smoothness: Double? = null,
        spillSuppression: Double? = null,
        edgeChoke: Double? = null,
        edgeFeather: Double? = null
    ) {
        updateSelectedClip(recordUndo = false) { c ->
            c.copy(
                chromaKeyEnabled = true,
                chromaKeyAiCompositeUri = "",
                chromaKeySimilarity = similarity?.coerceIn(0.03, 0.95) ?: c.chromaKeySimilarity,
                chromaKeySmoothness = smoothness?.coerceIn(0.01, 0.65) ?: c.chromaKeySmoothness,
                chromaKeySpillSuppression = spillSuppression?.coerceIn(0.0, 1.0) ?: c.chromaKeySpillSuppression,
                chromaKeyEdgeChoke = edgeChoke?.coerceIn(-0.5, 0.5) ?: c.chromaKeyEdgeChoke,
                chromaKeyEdgeFeather = edgeFeather?.coerceIn(0.0, 1.0) ?: c.chromaKeyEdgeFeather
            )
        }
    }

    fun setChromaKeyBackdrop(
        bgMode: String,
        solidColorHex: Long? = null,
        customUri: String? = null
    ) {
        updateSelectedClip { c ->
            c.copy(
                chromaKeyEnabled = true,
                chromaKeyAiCompositeUri = "",
                chromaKeyBgMode = bgMode,
                chromaKeyBgColorHex = solidColorHex ?: c.chromaKeyBgColorHex,
                chromaKeyBgUri = customUri ?: c.chromaKeyBgUri
            )
        }
        val label = when (bgMode) {
            "CUSTOM_IMAGE" -> "Custom Photo Backdrop"
            "AI_GENERATED" -> "AI Studio Backdrop"
            else -> ChromaKeyEngine.findBackdrop(bgMode).label
        }
        _state.value = _state.value.copy(feedbackMessage = "Backdrop: $label")
    }

    fun importCustomChromaBackdrop(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        setChromaKeyBackdrop("CUSTOM_IMAGE", customUri = uri.toString())
    }

    fun toggleChromaKeyMatteView() {
        _state.value = _state.value.copy(chromaKeyMatteView = !_state.value.chromaKeyMatteView)
    }

    fun toggleChromaKeyEyedropper() {
        val next = !_state.value.chromaKeyEyedropperActive
        _state.value = _state.value.copy(
            chromaKeyEyedropperActive = next,
            feedbackMessage = if (next) "Tap anywhere on the preview to sample key color" else null
        )
    }

    fun clearChromaKeyError() {
        _state.value = _state.value.copy(chromaKeyError = null)
    }

    fun resetChromaKey() {
        updateSelectedClip { c ->
            c.copy(
                chromaKeyEnabled = false,
                chromaKeyColorHex = 0xFF00D856L,
                chromaKeySimilarity = 0.42,
                chromaKeySmoothness = 0.20,
                chromaKeySpillSuppression = 0.72,
                chromaKeyEdgeChoke = 0.14,
                chromaKeyEdgeFeather = 0.24,
                chromaKeyBgMode = "STUDIO_CYBER",
                chromaKeyBgUri = "",
                chromaKeyAiCompositeUri = "",
                chromaKeyDiagnosis = ""
            )
        }
        _state.value = _state.value.copy(
            chromaKeyMatteView = false,
            chromaKeyEyedropperActive = false,
            chromaKeyError = null,
            feedbackMessage = "Chroma Key reset"
        )
    }

    fun pickChromaKeyColorFromCanvas(context: Context, nx: Float, ny: Float) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        viewModelScope.launch {
            val bmp = extractCurrentClipBitmap(context, proj, clip)
            if (bmp != null) {
                val sampled = ChromaKeyEngine.sampleColorAtNormalizedPoint(bmp, nx, ny)
                setChromaKeyColor(sampled)
            }
        }
    }

    private suspend fun extractCurrentClipBitmap(
        context: Context,
        proj: VideoProject,
        clip: TimelineClip
    ): Bitmap? = withContext(Dispatchers.IO) {
        val localTimeMs = (_state.value.playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)
        val extracted = if (clip.mediaUri.isNotBlank()) {
            VideoExportEngine.extractSampleFrame(
                context = context,
                uriString = clip.mediaUri,
                timeUs = (clip.trimStartMs + localTimeMs) * 1000L
            )
        } else null
        extracted ?: BitmapFactory.decodeResource(
            context.resources,
            StudioCatalog.coverDrawableFor(proj.coverPreset)
        )?.let { downscaleForVision(it, 768) }
    }

    fun runAiAutoChromaKey(context: Context) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.chromaKeyProcessing) return
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                chromaKeyProcessing = true,
                chromaKeyStage = "Gemini Vision analyzing screen color, spill & hair edges...",
                chromaKeyError = null
            )
            try {
                val frame = extractCurrentClipBitmap(context, proj, clip)
                    ?: error("Unable to sample a frame from the selected clip.")
                val res = aiRepository.analyzeChromaKeyFrame(downscaleForVision(frame, 720))

                updateSelectedClip { c ->
                    c.copy(
                        chromaKeyEnabled = true,
                        chromaKeyAiCompositeUri = "",
                        chromaKeyColorHex = res.keyColorHex,
                        chromaKeySimilarity = res.similarity,
                        chromaKeySmoothness = res.smoothness,
                        chromaKeySpillSuppression = res.spillSuppression,
                        chromaKeyEdgeChoke = res.edgeChoke,
                        chromaKeyEdgeFeather = res.edgeFeather,
                        chromaKeyDiagnosis = res.diagnosis
                    )
                }
                _state.value = _state.value.copy(
                    chromaKeyProcessing = false,
                    chromaKeyStage = "",
                    chromaKeySuggestedBgPrompt = res.recommendedBgPrompt,
                    feedbackMessage = "AI Auto-Key calibrated (${ChromaKeyEngine.formatHex(res.keyColorHex)} · Spill ${(res.spillSuppression * 100).toInt()}%)"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(
                    chromaKeyProcessing = false,
                    chromaKeyStage = "",
                    chromaKeyError = "AI Auto-Key timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Auto Chroma Key failed", e)
                _state.value = _state.value.copy(
                    chromaKeyProcessing = false,
                    chromaKeyStage = "",
                    chromaKeyError = e.localizedMessage ?: "AI Auto-Key failed."
                )
            }
        }
    }

    fun runAiGenerateChromaBackdrop(context: Context, prompt: String) {
        val proj = _state.value.project ?: return
        if (prompt.isBlank() || _state.value.chromaKeyProcessing) return
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                chromaKeyProcessing = true,
                chromaKeyStage = "Generating virtual studio backdrop (30–55s)...",
                chromaKeyError = null
            )
            try {
                val bmp = aiRepository.generateVirtualStudioBackdrop(prompt.trim(), proj.aspectRatio)
                val uri = VideoExportEngine.saveBitmapToCacheUri(context, bmp, "chroma_bg")
                updateSelectedClip { c ->
                    c.copy(
                        chromaKeyEnabled = true,
                        chromaKeyAiCompositeUri = "",
                        chromaKeyBgMode = "AI_GENERATED",
                        chromaKeyBgUri = uri
                    )
                }
                _state.value = _state.value.copy(
                    chromaKeyProcessing = false,
                    chromaKeyStage = "",
                    feedbackMessage = "AI Virtual Studio Backdrop applied!"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(
                    chromaKeyProcessing = false,
                    chromaKeyStage = "",
                    chromaKeyError = "AI Backdrop generation timed out after 60s."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Chroma Backdrop generation failed", e)
                _state.value = _state.value.copy(
                    chromaKeyProcessing = false,
                    chromaKeyStage = "",
                    chromaKeyError = e.localizedMessage ?: "Failed to generate virtual backdrop."
                )
            }
        }
    }

    fun runAiNeuralRemoveAndReplaceBg(context: Context, backdropPrompt: String) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.chromaKeyProcessing) return
        val effectivePrompt = backdropPrompt.trim().ifBlank {
            _state.value.chromaKeySuggestedBgPrompt.ifBlank {
                "Cinematic neon cyberpunk studio skyline with soft bokeh rim lighting"
            }
        }
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                chromaKeyProcessing = true,
                chromaKeyStage = "Neural matting, spill removal & relighting backdrop (30–55s)...",
                chromaKeyError = null
            )
            try {
                val frame = extractCurrentClipBitmap(context, proj, clip)
                    ?: error("Unable to sample a frame from the selected clip.")
                val composited = aiRepository.neuralRemoveAndReplaceBackground(
                    inputBitmap = frame,
                    backdropPrompt = effectivePrompt,
                    spillSuppression = clip.chromaKeySpillSuppression,
                    aspectRatio = proj.aspectRatio
                )
                val uri = VideoExportEngine.saveBitmapToCacheUri(context, composited, "chroma_neural")
                updateSelectedClip { c ->
                    c.copy(
                        chromaKeyEnabled = true,
                        chromaKeyBgMode = "AI_GENERATED",
                        chromaKeyAiCompositeUri = uri,
                        chromaKeyDiagnosis = "AI Neural cutout & spill-free relighting applied: ${effectivePrompt.take(70)}"
                    )
                }
                _state.value = _state.value.copy(
                    chromaKeyProcessing = false,
                    chromaKeyStage = "",
                    chromaKeyMatteView = false,
                    feedbackMessage = "AI Neural Green Screen Replacement complete!"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(
                    chromaKeyProcessing = false,
                    chromaKeyStage = "",
                    chromaKeyError = "AI Neural BG replacement timed out after 60s."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Neural BG replace failed", e)
                _state.value = _state.value.copy(
                    chromaKeyProcessing = false,
                    chromaKeyStage = "",
                    chromaKeyError = e.localizedMessage ?: "AI Neural BG replacement failed."
                )
            }
        }
    }

    private fun downscaleForVision(src: Bitmap, maxDim: Int = 720): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    // --- Media3 Hardware Export ---
    fun startExport(context: Context) {
        val proj = _state.value.project ?: return
        pausePlayback()
        val engine = exportEngine ?: VideoExportEngine(context.applicationContext).also { exportEngine = it }
        engine.exportProject(proj, customLuts.value) { newState ->
            _exportState.value = newState
        }
    }

    fun cancelExport() {
        exportEngine?.cancelExport()
        _exportState.value = ExportUiState.Idle
    }

    fun resetExportState() {
        _exportState.value = ExportUiState.Idle
    }

    // --- AI Voice Changer & Custom Pitch Modulation ---
    fun toggleVoiceChanger(enabled: Boolean) {
        updateSelectedClip { c ->
            c.copy(
                voiceChangerEnabled = enabled,
                voicePresetId = if (enabled && c.voicePresetId == "ORIGINAL") "CINEMA_TRAILER" else c.voicePresetId,
                voicePitchSemitones = if (enabled && c.voicePresetId == "ORIGINAL") -5.5 else c.voicePitchSemitones,
                voiceFormantShift = if (enabled && c.voicePresetId == "ORIGINAL") -0.45 else c.voiceFormantShift,
                voiceReverbMix = if (enabled && c.voicePresetId == "ORIGINAL") 0.42 else c.voiceReverbMix,
                voiceBassBoost = if (enabled && c.voicePresetId == "ORIGINAL") 0.88 else c.voiceBassBoost,
                voiceClarityDrive = if (enabled && c.voicePresetId == "ORIGINAL") 0.62 else c.voiceClarityDrive,
                voiceEchoMix = if (enabled && c.voicePresetId == "ORIGINAL") 0.22 else c.voiceEchoMix
            )
        }
        _state.value = _state.value.copy(
            voiceChangerError = null,
            feedbackMessage = if (enabled) "Voice Changer ON" else "Voice Changer bypassed"
        )
    }

    fun selectVoicePreset(preset: VoicePreset) {
        val enabled = preset.id != "ORIGINAL"
        updateSelectedClip { c ->
            c.copy(
                voiceChangerEnabled = enabled,
                voicePresetId = preset.id,
                voicePitchSemitones = preset.pitchSemitones.toDouble(),
                voiceFormantShift = preset.formantShift.toDouble(),
                voiceRobotMod = preset.robotMod.toDouble(),
                voiceReverbMix = preset.reverbMix.toDouble(),
                voiceBassBoost = preset.bassBoost.toDouble(),
                voiceClarityDrive = preset.clarityDrive.toDouble(),
                voiceEchoMix = preset.echoMix.toDouble(),
                voiceProcessedWavUri = "" // invalidated until rendered with new preset
            )
        }
        _state.value = _state.value.copy(
            voiceChangerError = null,
            voiceStyleBadge = "${preset.name} · ${preset.shortTag}",
            feedbackMessage = "Voice preset: ${preset.name}"
        )
    }

    fun updateVoiceModulation(
        pitchSemitones: Double? = null,
        formantShift: Double? = null,
        robotMod: Double? = null,
        reverbMix: Double? = null,
        bassBoost: Double? = null,
        clarityDrive: Double? = null,
        echoMix: Double? = null,
        recordUndo: Boolean = false
    ) {
        updateSelectedClip(recordUndo = recordUndo) { c ->
            c.copy(
                voiceChangerEnabled = true,
                voicePresetId = if (c.voicePresetId == "ORIGINAL") "CUSTOM_AI" else c.voicePresetId,
                voicePitchSemitones = (pitchSemitones ?: c.voicePitchSemitones).coerceIn(-12.0, 12.0),
                voiceFormantShift = (formantShift ?: c.voiceFormantShift).coerceIn(-1.0, 1.0),
                voiceRobotMod = (robotMod ?: c.voiceRobotMod).coerceIn(0.0, 1.0),
                voiceReverbMix = (reverbMix ?: c.voiceReverbMix).coerceIn(0.0, 1.0),
                voiceBassBoost = (bassBoost ?: c.voiceBassBoost).coerceIn(0.0, 1.0),
                voiceClarityDrive = (clarityDrive ?: c.voiceClarityDrive).coerceIn(0.0, 1.0),
                voiceEchoMix = (echoMix ?: c.voiceEchoMix).coerceIn(0.0, 1.0),
                voiceProcessedWavUri = "" // mark stale so Render DSP updates audio
            )
        }
    }

    fun clearVoiceChangerError() {
        _state.value = _state.value.copy(voiceChangerError = null)
    }

    fun resetVoiceChanger() {
        updateSelectedClip { c ->
            c.copy(
                voiceChangerEnabled = false,
                voicePresetId = "ORIGINAL",
                voicePitchSemitones = 0.0,
                voiceFormantShift = 0.0,
                voiceRobotMod = 0.0,
                voiceReverbMix = 0.0,
                voiceBassBoost = 0.0,
                voiceClarityDrive = 0.25,
                voiceEchoMix = 0.0,
                voiceProcessedWavUri = "",
                voiceAiDiagnosis = ""
            )
        }
        _state.value = _state.value.copy(
            voiceChangerError = null,
            voiceStyleBadge = "",
            voiceSourceLabel = "",
            feedbackMessage = "Voice Changer reset to original"
        )
    }

    private fun resolveAudioSourceUriForClip(proj: VideoProject, clip: TimelineClip): Pair<Uri?, String> {
        if (clip.mediaUri.isNotBlank() && clip.mediaType != "IMAGE") {
            return Uri.parse(clip.mediaUri) to clip.label
        }
        val audioTrack = proj.clips.firstOrNull { it.trackLayer == "AUDIO" && it.mediaUri.isNotBlank() }
        if (audioTrack != null) {
            return Uri.parse(audioTrack.mediaUri) to audioTrack.label
        }
        val anyVideo = proj.clips.firstOrNull { it.mediaUri.isNotBlank() && it.mediaType == "VIDEO" }
        if (anyVideo != null) {
            return Uri.parse(anyVideo.mediaUri) to anyVideo.label
        }
        return null to ""
    }

    fun renderVoiceEffectForSelectedClip(context: Context) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.voiceChangerProcessing) return

        val (sourceUri, sourceLabel) = resolveAudioSourceUriForClip(proj, clip)
        if (sourceUri == null) {
            _state.value = _state.value.copy(
                voiceChangerError = "No audio track found on this clip. Tap \"Import Voice\" to pick a voice recording or video with dialogue."
            )
            return
        }

        val config = VoiceModulationConfig(
            presetId = if (clip.voicePresetId == "ORIGINAL") "CINEMA_TRAILER" else clip.voicePresetId,
            pitchSemitones = clip.voicePitchSemitones.toFloat(),
            formantShift = clip.voiceFormantShift.toFloat(),
            robotMod = clip.voiceRobotMod.toFloat(),
            reverbMix = clip.voiceReverbMix.toFloat(),
            bassBoost = clip.voiceBassBoost.toFloat(),
            clarityDrive = clip.voiceClarityDrive.toFloat(),
            echoMix = clip.voiceEchoMix.toFloat()
        )

        viewModelScope.launch {
            _state.value = _state.value.copy(
                voiceChangerProcessing = true,
                voiceChangerStage = "Rendering DSP voice (${VoiceChangerEngine.findPreset(config.presetId).name})...",
                voiceChangerError = null
            )
            try {
                val rendered = VoiceChangerEngine.renderTransformedVoiceWav(
                    context = context,
                    sourceUri = sourceUri,
                    config = config,
                    outputTag = clip.clipId.ifBlank { "clip" }
                )
                if (rendered == null) {
                    _state.value = _state.value.copy(
                        voiceChangerProcessing = false,
                        voiceChangerStage = "",
                        voiceChangerError = "Could not extract speech audio from \"$sourceLabel\". Pick an audio recording or video with sound."
                    )
                    return@launch
                }
                updateSelectedClip { c ->
                    c.copy(
                        voiceChangerEnabled = true,
                        voicePresetId = config.presetId,
                        voiceProcessedWavUri = rendered.wavFileUri
                    )
                }
                _state.value = _state.value.copy(
                    voiceChangerProcessing = false,
                    voiceChangerStage = "",
                    voiceSourceLabel = sourceLabel,
                    feedbackMessage = "DSP voice rendered (${VoiceChangerEngine.findPreset(config.presetId).name}) · Ready to play"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "Voice DSP render failed", e)
                _state.value = _state.value.copy(
                    voiceChangerProcessing = false,
                    voiceChangerStage = "",
                    voiceChangerError = e.localizedMessage ?: "Voice DSP render failed."
                )
            }
        }
    }

    fun importAndTransformVoiceFile(context: Context, uri: Uri) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.voiceChangerProcessing) return

        val activePresetId = if (clip.voicePresetId == "ORIGINAL") "CINEMA_TRAILER" else clip.voicePresetId
        val preset = VoiceChangerEngine.findPreset(activePresetId)
        val config = if (clip.voiceChangerEnabled) {
            VoiceModulationConfig(
                presetId = activePresetId,
                pitchSemitones = clip.voicePitchSemitones.toFloat(),
                formantShift = clip.voiceFormantShift.toFloat(),
                robotMod = clip.voiceRobotMod.toFloat(),
                reverbMix = clip.voiceReverbMix.toFloat(),
                bassBoost = clip.voiceBassBoost.toFloat(),
                clarityDrive = clip.voiceClarityDrive.toFloat(),
                echoMix = clip.voiceEchoMix.toFloat()
            )
        } else {
            VoiceModulationConfig(
                presetId = preset.id,
                pitchSemitones = preset.pitchSemitones,
                formantShift = preset.formantShift,
                robotMod = preset.robotMod,
                reverbMix = preset.reverbMix,
                bassBoost = preset.bassBoost,
                clarityDrive = preset.clarityDrive,
                echoMix = preset.echoMix
            )
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(
                voiceChangerProcessing = true,
                voiceChangerStage = "Importing & transforming voice audio (${preset.name})...",
                voiceChangerError = null
            )
            try {
                val rendered = VoiceChangerEngine.renderTransformedVoiceWav(
                    context = context,
                    sourceUri = uri,
                    config = config,
                    outputTag = "imported_vox"
                )
                if (rendered == null) {
                    _state.value = _state.value.copy(
                        voiceChangerProcessing = false,
                        voiceChangerStage = "",
                        voiceChangerError = "Selected file has no decodable audio track."
                    )
                    return@launch
                }
                updateSelectedClip { c ->
                    c.copy(
                        voiceChangerEnabled = true,
                        voicePresetId = config.presetId,
                        voicePitchSemitones = config.pitchSemitones.toDouble(),
                        voiceFormantShift = config.formantShift.toDouble(),
                        voiceRobotMod = config.robotMod.toDouble(),
                        voiceReverbMix = config.reverbMix.toDouble(),
                        voiceBassBoost = config.bassBoost.toDouble(),
                        voiceClarityDrive = config.clarityDrive.toDouble(),
                        voiceEchoMix = config.echoMix.toDouble(),
                        voiceProcessedWavUri = rendered.wavFileUri
                    )
                }
                _state.value = _state.value.copy(
                    voiceChangerProcessing = false,
                    voiceChangerStage = "",
                    voiceSourceLabel = "Imported Voice Track",
                    feedbackMessage = "Voice transformed with ${preset.name} · Tap Audition"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "Import & transform voice failed", e)
                _state.value = _state.value.copy(
                    voiceChangerProcessing = false,
                    voiceChangerStage = "",
                    voiceChangerError = e.localizedMessage ?: "Could not transform imported audio."
                )
            }
        }
    }

    fun runAiVoiceDirector(context: Context, customPrompt: String = "") {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.voiceChangerProcessing) return
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                voiceChangerProcessing = true,
                voiceChangerStage = if (customPrompt.isBlank()) {
                    "Gemini AI analyzing vocal tone & scene acoustics..."
                } else {
                    "Gemini AI sculpting \"$customPrompt\" voice profile..."
                },
                voiceChangerError = null
            )
            try {
                val (sourceUri, sourceLabel) = resolveAudioSourceUriForClip(proj, clip)
                val audioBytes = if (sourceUri != null) {
                    AudioDspEngine.extractSpeechAudioWavBytes(context, sourceUri, maxDurationMs = 15_000L)
                } else null
                val frame = extractCurrentClipBitmap(context, proj, clip)?.let { downscaleForVision(it, 512) }

                val aiProfile = aiRepository.analyzeClipForVoiceDesign(
                    audioWavBytes = audioBytes,
                    frameBitmap = frame,
                    customPrompt = customPrompt.trim()
                )

                val dspConfig = VoiceModulationConfig(
                    presetId = aiProfile.recommendedPresetId,
                    pitchSemitones = aiProfile.pitchSemitones.toFloat(),
                    formantShift = aiProfile.formantShift.toFloat(),
                    robotMod = aiProfile.robotMod.toFloat(),
                    reverbMix = aiProfile.reverbMix.toFloat(),
                    bassBoost = aiProfile.bassBoost.toFloat(),
                    clarityDrive = aiProfile.clarityDrive.toFloat(),
                    echoMix = aiProfile.echoMix.toFloat()
                )

                var renderedUri = ""
                if (sourceUri != null) {
                    _state.value = _state.value.copy(
                        voiceChangerStage = "Applying Gemini DSP profile (${aiProfile.voiceStyleBadge})..."
                    )
                    renderedUri = VoiceChangerEngine.renderTransformedVoiceWav(
                        context = context,
                        sourceUri = sourceUri,
                        config = dspConfig,
                        outputTag = "ai_vox"
                    )?.wavFileUri.orEmpty()
                }

                updateSelectedClip { c ->
                    c.copy(
                        voiceChangerEnabled = true,
                        voicePresetId = aiProfile.recommendedPresetId,
                        voicePitchSemitones = aiProfile.pitchSemitones,
                        voiceFormantShift = aiProfile.formantShift,
                        voiceRobotMod = aiProfile.robotMod,
                        voiceReverbMix = aiProfile.reverbMix,
                        voiceBassBoost = aiProfile.bassBoost,
                        voiceClarityDrive = aiProfile.clarityDrive,
                        voiceEchoMix = aiProfile.echoMix,
                        voiceProcessedWavUri = renderedUri,
                        voiceAiDiagnosis = aiProfile.diagnosis
                    )
                }

                _state.value = _state.value.copy(
                    voiceChangerProcessing = false,
                    voiceChangerStage = "",
                    voiceStyleBadge = aiProfile.voiceStyleBadge,
                    voiceSourceLabel = sourceLabel,
                    feedbackMessage = "AI Voice calibrated: ${aiProfile.voiceStyleBadge}"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(
                    voiceChangerProcessing = false,
                    voiceChangerStage = "",
                    voiceChangerError = "AI Voice Director timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Voice Director failed", e)
                _state.value = _state.value.copy(
                    voiceChangerProcessing = false,
                    voiceChangerStage = "",
                    voiceChangerError = e.localizedMessage ?: "AI Voice Director failed."
                )
            }
        }
    }

    // --- AI Motion Tracking (Pin Text, Stickers & Masks to Moving Objects across Multi-Layer Timeline) ---
    fun toggleMotionTrack(enabled: Boolean) {
        updateSelectedClip { clip ->
            clip.copy(motionTrackEnabled = enabled)
        }
        _state.value = _state.value.copy(
            motionTrackError = null,
            feedbackMessage = if (enabled) "Motion tracking active" else "Motion tracking paused"
        )
    }

    fun setMotionTrackReticlePosition(nx: Float, ny: Float) {
        val cx = nx.toDouble().coerceIn(0.05, 0.95)
        val cy = ny.toDouble().coerceIn(0.05, 0.95)
        val ph = _state.value.playheadMs
        updateSelectedClip(recordUndo = false) { clip ->
            val localMs = (ph - clip.startMs).coerceIn(0L, clip.durationMs)
            val existing = clip.motionTrackPoints
            val updatedPts = if (existing.isNotEmpty()) {
                val nearIdx = existing.indexOfFirst { abs(it.timeMs - localMs) <= 220L }
                if (nearIdx >= 0) {
                    existing.mapIndexed { i, pt ->
                        if (i == nearIdx) pt.copy(x = cx, y = cy) else pt
                    }
                } else existing
            } else existing
            clip.copy(
                motionTrackTargetX = cx,
                motionTrackTargetY = cy,
                motionTrackPoints = updatedPts,
                aiMaskTrackPoints = if (clip.motionTrackAttachMask && updatedPts.isNotEmpty()) {
                    MotionTrackingEngine.toSubjectTrackKeyframes(updatedPts)
                } else clip.aiMaskTrackPoints
            )
        }
    }

    fun toggleMotionTrackReticleActive() {
        val next = !_state.value.motionTrackReticleActive
        _state.value = _state.value.copy(motionTrackReticleActive = next)
    }

    fun toggleMotionTrackShowPath() {
        val next = !_state.value.motionTrackShowPath
        _state.value = _state.value.copy(motionTrackShowPath = next)
    }

    fun updateMotionTrackSettings(
        followScale: Boolean? = null,
        followRotation: Boolean? = null,
        smoothing: Double? = null,
        boxScale: Double? = null
    ) {
        val clip = selectedClip() ?: return
        val newFollowScale = followScale ?: clip.motionTrackFollowScale
        val newFollowRot = followRotation ?: clip.motionTrackFollowRotation
        val newSmooth = smoothing?.coerceIn(0.0, 1.0) ?: clip.motionTrackSmoothing
        val newBoxW = boxScale?.coerceIn(0.10, 0.72) ?: clip.motionTrackBoxW
        val newBoxH = boxScale?.let { (it * 1.15).coerceIn(0.10, 0.78) } ?: clip.motionTrackBoxH

        mutateProject(recordUndo = false) { proj ->
            proj.copy(
                clips = proj.clips.map { c ->
                    if (c.clipId == clip.clipId) {
                        c.copy(
                            motionTrackFollowScale = newFollowScale,
                            motionTrackFollowRotation = newFollowRot,
                            motionTrackSmoothing = newSmooth,
                            motionTrackBoxW = newBoxW,
                            motionTrackBoxH = newBoxH
                        )
                    } else c
                },
                captions = proj.captions.map { cap ->
                    if (cap.trackedClipId == clip.clipId) {
                        cap.copy(
                            trackFollowScale = newFollowScale,
                            trackFollowRotation = newFollowRot
                        )
                    } else cap
                }
            )
        }
    }

    fun addManualMotionTrackKeyframe() {
        val ph = _state.value.playheadMs
        updateSelectedClip { clip ->
            val localMs = (ph - clip.startMs).coerceIn(0L, clip.durationMs)
            val newPt = MotionTrackKeyframe(
                timeMs = localMs,
                x = clip.motionTrackTargetX.coerceIn(0.05, 0.95),
                y = clip.motionTrackTargetY.coerceIn(0.05, 0.95),
                boxW = clip.motionTrackBoxW,
                boxH = clip.motionTrackBoxH,
                scale = 1.0,
                rotationDeg = 0.0,
                confidence = 1.0
            )
            val filtered = clip.motionTrackPoints.filterNot { abs(it.timeMs - localMs) <= 180L }
            val merged = (filtered + newPt).sortedBy { it.timeMs }.take(32)
            clip.copy(
                motionTrackEnabled = true,
                motionTrackTargetLabel = clip.motionTrackTargetLabel.ifBlank { "Manual Target" },
                motionTrackPoints = merged,
                aiMaskTrackPoints = if (clip.motionTrackAttachMask) {
                    MotionTrackingEngine.toSubjectTrackKeyframes(merged)
                } else clip.aiMaskTrackPoints
            )
        }
        _state.value = _state.value.copy(
            feedbackMessage = "Track keyframe locked at ${formatMs(ph)}"
        )
    }

    fun attachCaptionToMotionTrack(captionId: String) {
        val clip = selectedClip() ?: _state.value.project?.clips?.firstOrNull { it.trackLayer == "MAIN" } ?: return
        mutateProject { proj ->
            val updatedClips = proj.clips.map { c ->
                if (c.clipId == clip.clipId) c.copy(motionTrackEnabled = true) else c
            }
            val updatedCaps = proj.captions.map { cap ->
                if (cap.captionId == captionId) {
                    cap.copy(
                        startMs = cap.startMs.coerceIn(clip.startMs, (clip.endMs - 300L).coerceAtLeast(clip.startMs)),
                        endMs = cap.endMs.coerceIn((clip.startMs + 600L).coerceAtMost(clip.endMs), clip.endMs),
                        trackedClipId = clip.clipId,
                        trackOffsetX = 0.0,
                        trackOffsetY = if (cap.itemType == "STICKER") -0.10 else -0.16,
                        trackFollowScale = clip.motionTrackFollowScale,
                        trackFollowRotation = clip.motionTrackFollowRotation
                    )
                } else cap
            }
            proj.copy(clips = updatedClips, captions = updatedCaps)
        }
        _state.value = _state.value.copy(
            selectedCaptionId = captionId,
            feedbackMessage = "Pinned layer to ${clip.motionTrackTargetLabel.ifBlank { "tracked target" }}"
        )
    }

    fun detachCaptionFromMotionTrack(captionId: String) {
        mutateProject { proj ->
            proj.copy(
                captions = proj.captions.map { cap ->
                    if (cap.captionId == captionId) cap.copy(trackedClipId = "") else cap
                }
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Layer detached from motion track")
    }

    fun createTrackedText(labelText: String = "TRACKED") {
        val clip = selectedClip() ?: _state.value.project?.clips?.firstOrNull { it.trackLayer == "MAIN" } ?: return
        val clean = labelText.trim().ifBlank { clip.motionTrackTargetLabel.ifBlank { "TARGET" }.uppercase() }
        val newId = "cap_${UUID.randomUUID().toString().take(8)}"
        val cap = CaptionSegment(
            captionId = newId,
            startMs = clip.startMs,
            endMs = clip.endMs,
            text = clean.take(64),
            style = "NEON_KINETIC",
            language = _state.value.captionLanguage,
            itemType = "CAPTION",
            animation = "NONE",
            colorHex = 0xFF00E5FFL,
            fontSizeScale = 1.05,
            posX = 0.0,
            posY = 0.0,
            fontFamily = _state.value.defaultCaptionFont,
            trackedClipId = clip.clipId,
            trackOffsetX = 0.0,
            trackOffsetY = -0.16,
            trackFollowScale = clip.motionTrackFollowScale,
            trackFollowRotation = clip.motionTrackFollowRotation
        )
        mutateProject { proj ->
            proj.copy(
                clips = proj.clips.map { c -> if (c.clipId == clip.clipId) c.copy(motionTrackEnabled = true) else c },
                captions = (proj.captions + cap).sortedBy { it.startMs }.take(80)
            )
        }
        _state.value = _state.value.copy(
            selectedCaptionId = newId,
            feedbackMessage = "Pinned text '$clean' to motion track"
        )
    }

    fun createTrackedSticker(preset: StickerPreset) {
        val clip = selectedClip() ?: _state.value.project?.clips?.firstOrNull { it.trackLayer == "MAIN" } ?: return
        val newId = "stk_${UUID.randomUUID().toString().take(8)}"
        val sticker = CaptionSegment(
            captionId = newId,
            startMs = clip.startMs,
            endMs = clip.endMs,
            text = preset.glyph,
            style = preset.style,
            itemType = "STICKER",
            animation = "ZOOM_POP",
            colorHex = preset.colorHex,
            fontSizeScale = 1.35,
            posX = 0.0,
            posY = 0.0,
            trackedClipId = clip.clipId,
            trackOffsetX = 0.06,
            trackOffsetY = -0.14,
            trackFollowScale = clip.motionTrackFollowScale,
            trackFollowRotation = clip.motionTrackFollowRotation
        )
        mutateProject { proj ->
            proj.copy(
                clips = proj.clips.map { c -> if (c.clipId == clip.clipId) c.copy(motionTrackEnabled = true) else c },
                captions = (proj.captions + sticker).sortedBy { it.startMs }.take(80)
            )
        }
        _state.value = _state.value.copy(
            selectedCaptionId = newId,
            feedbackMessage = "Pinned sticker '${preset.label}' to motion track"
        )
    }

    fun toggleAttachMaskToMotionTrack(attach: Boolean) {
        updateSelectedClip { clip ->
            val syncedTracks = if (attach && clip.motionTrackPoints.isNotEmpty()) {
                MotionTrackingEngine.toSubjectTrackKeyframes(clip.motionTrackPoints)
            } else if (attach) {
                listOf(
                    SubjectTrackKeyframe(
                        timeMs = 0L,
                        centerX = clip.motionTrackTargetX,
                        centerY = clip.motionTrackTargetY,
                        radiusX = (clip.motionTrackBoxW * 0.54).coerceIn(0.08, 0.45),
                        radiusY = (clip.motionTrackBoxH * 0.56).coerceIn(0.08, 0.45),
                        rotationDeg = 0.0,
                        scale = 1.0
                    )
                )
            } else {
                clip.aiMaskTrackPoints
            }
            clip.copy(
                motionTrackEnabled = if (attach) true else clip.motionTrackEnabled,
                motionTrackAttachMask = attach,
                aiMaskEnabled = if (attach) true else clip.aiMaskEnabled,
                aiMaskTrackingEnabled = if (attach) true else clip.aiMaskTrackingEnabled,
                aiMaskLabel = if (attach) clip.motionTrackTargetLabel.ifBlank { "Tracked Mask" } else clip.aiMaskLabel,
                aiMaskTrackPoints = syncedTracks
            )
        }
        _state.value = _state.value.copy(
            feedbackMessage = if (attach) "Mask locked to moving object track" else "Mask detached from motion track"
        )
    }

    fun runAiMotionTrack(context: Context, targetHint: String = "") {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.motionTrackProcessing) return
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                motionTrackProcessing = true,
                motionTrackStage = "Sampling video keyframes for Gemini Vision...",
                motionTrackError = null
            )
            try {
                val sampledFrames = mutableListOf<Pair<Long, Bitmap>>()
                val sampleCount = 5
                val safeDur = clip.durationMs.coerceAtLeast(1000L)
                if (clip.mediaUri.isNotBlank() && clip.mediaType == "VIDEO") {
                    for (i in 0 until sampleCount) {
                        val frac = i.toDouble() / (sampleCount - 1)
                        val localMs = (safeDur * frac).toLong()
                        val sourceUs = (clip.trimStartMs + localMs).coerceAtLeast(0L) * 1000L
                        val bmp = VideoExportEngine.extractSampleFrame(context, clip.mediaUri, sourceUs)
                        if (bmp != null) {
                            sampledFrames.add(localMs to downscaleForVision(bmp, 480))
                        }
                    }
                }
                if (sampledFrames.isEmpty()) {
                    val single = extractCurrentClipBitmap(context, proj, clip)?.let { downscaleForVision(it, 512) }
                    if (single != null) {
                        sampledFrames.add(0L to single)
                    }
                }
                if (sampledFrames.isEmpty()) {
                    _state.value = _state.value.copy(
                        motionTrackProcessing = false,
                        motionTrackStage = "",
                        motionTrackError = "Unable to decode clip frame for AI motion tracking."
                    )
                    return@launch
                }

                _state.value = _state.value.copy(
                    motionTrackStage = "Gemini Vision locking onto ${targetHint.ifBlank { "target object" }} across ${sampledFrames.size} frames..."
                )

                val aiResult = aiRepository.analyzeMultiFrameMotionTrack(
                    frames = sampledFrames,
                    durationMs = safeDur,
                    anchorX = clip.motionTrackTargetX,
                    anchorY = clip.motionTrackTargetY,
                    boxW = clip.motionTrackBoxW,
                    boxH = clip.motionTrackBoxH,
                    targetHint = targetHint.trim()
                )

                val firstKf = aiResult.keyframes.firstOrNull()
                updateSelectedClip { c ->
                    c.copy(
                        motionTrackEnabled = true,
                        motionTrackTargetLabel = aiResult.targetLabel,
                        motionTrackTargetX = firstKf?.x ?: c.motionTrackTargetX,
                        motionTrackTargetY = firstKf?.y ?: c.motionTrackTargetY,
                        motionTrackBoxW = firstKf?.boxW ?: c.motionTrackBoxW,
                        motionTrackBoxH = firstKf?.boxH ?: c.motionTrackBoxH,
                        motionTrackDiagnosis = aiResult.diagnosis,
                        motionTrackPoints = aiResult.keyframes,
                        aiMaskTrackPoints = if (c.motionTrackAttachMask) {
                            MotionTrackingEngine.toSubjectTrackKeyframes(aiResult.keyframes)
                        } else c.aiMaskTrackPoints,
                        aiMaskLabel = if (c.motionTrackAttachMask) aiResult.targetLabel else c.aiMaskLabel
                    )
                }

                _state.value = _state.value.copy(
                    motionTrackProcessing = false,
                    motionTrackStage = "",
                    motionTrackMotionSummary = aiResult.motionSummary,
                    motionTrackShowPath = true,
                    feedbackMessage = "AI locked '${aiResult.targetLabel}' (${aiResult.keyframes.size} keyframes)"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(
                    motionTrackProcessing = false,
                    motionTrackStage = "",
                    motionTrackError = "Gemini AI motion tracking timed out. Try Optical Track or retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Motion Tracking failed", e)
                _state.value = _state.value.copy(
                    motionTrackProcessing = false,
                    motionTrackStage = "",
                    motionTrackError = e.localizedMessage ?: "AI Motion Tracking failed."
                )
            }
        }
    }

    fun runOpticalMotionTrack(context: Context) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.motionTrackProcessing) return
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                motionTrackProcessing = true,
                motionTrackStage = "Running local optical patch tracker across clip frames...",
                motionTrackError = null
            )
            try {
                val res = MotionTrackingEngine.runOpticalPatchTracker(
                    context = context,
                    mediaUri = clip.mediaUri,
                    trimStartMs = clip.trimStartMs,
                    durationMs = clip.durationMs,
                    anchorX = clip.motionTrackTargetX,
                    anchorY = clip.motionTrackTargetY,
                    boxW = clip.motionTrackBoxW,
                    boxH = clip.motionTrackBoxH,
                    sampleCount = 9
                )
                updateSelectedClip { c ->
                    c.copy(
                        motionTrackEnabled = true,
                        motionTrackTargetLabel = c.motionTrackTargetLabel.ifBlank { "Optical Target" },
                        motionTrackDiagnosis = res.summary,
                        motionTrackPoints = res.keyframes,
                        aiMaskTrackPoints = if (c.motionTrackAttachMask) {
                            MotionTrackingEngine.toSubjectTrackKeyframes(res.keyframes)
                        } else c.aiMaskTrackPoints
                    )
                }
                _state.value = _state.value.copy(
                    motionTrackProcessing = false,
                    motionTrackStage = "",
                    motionTrackMotionSummary = "${(res.avgConfidence * 100).toInt()}% Optical Lock",
                    motionTrackShowPath = true,
                    feedbackMessage = "Optical tracker locked ${res.keyframes.size} keyframes"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "Optical motion track failed", e)
                _state.value = _state.value.copy(
                    motionTrackProcessing = false,
                    motionTrackStage = "",
                    motionTrackError = e.localizedMessage ?: "Optical motion tracker failed."
                )
            }
        }
    }

    fun resetMotionTrack() {
        val clip = selectedClip() ?: return
        mutateProject { proj ->
            proj.copy(
                clips = proj.clips.map { c ->
                    if (c.clipId == clip.clipId) {
                        c.copy(
                            motionTrackEnabled = false,
                            motionTrackTargetLabel = "",
                            motionTrackTargetX = 0.5,
                            motionTrackTargetY = 0.45,
                            motionTrackBoxW = 0.24,
                            motionTrackBoxH = 0.28,
                            motionTrackFollowScale = true,
                            motionTrackFollowRotation = false,
                            motionTrackSmoothing = 0.35,
                            motionTrackAttachMask = false,
                            motionTrackDiagnosis = "",
                            motionTrackPoints = emptyList()
                        )
                    } else c
                },
                captions = proj.captions.map { cap ->
                    if (cap.trackedClipId == clip.clipId) cap.copy(trackedClipId = "") else cap
                }
            )
        }
        _state.value = _state.value.copy(
            motionTrackError = null,
            motionTrackMotionSummary = "",
            feedbackMessage = "Motion track cleared"
        )
    }

    fun clearMotionTrackError() {
        _state.value = _state.value.copy(motionTrackError = null)
    }

    // --- AI Gyroscope Video Stabilization & Rolling Shutter Correction ---
    fun toggleStabilize(enabled: Boolean) {
        updateSelectedClip { clip ->
            clip.copy(stabilizeEnabled = enabled)
        }
        mutateProject(recordUndo = false) { proj ->
            val level = if (enabled) (selectedClip()?.stabilizeStrength ?: 0.75) else 0.0
            proj.copy(stabilizationLevel = level)
        }
        _state.value = _state.value.copy(
            stabilizeError = null,
            feedbackMessage = if (enabled) "Gyro stabilization enabled" else "Gyro stabilization bypassed"
        )
    }

    fun applyStabilizeProfile(preset: StabilizerProfilePreset) {
        updateSelectedClip { clip ->
            clip.copy(
                stabilizeEnabled = true,
                stabilizeProfile = preset.id,
                stabilizeStrength = preset.strength,
                stabilizeRollingShutter = preset.rollingShutter,
                stabilizeCropMargin = preset.cropMargin,
                stabilizeHorizonLock = preset.horizonLock
            )
        }
        mutateProject(recordUndo = false) { it.copy(stabilizationLevel = preset.strength) }
        _state.value = _state.value.copy(
            stabilizeCompareBypass = false,
            feedbackMessage = "Stabilizer: ${preset.name}"
        )
    }

    fun updateStabilizeParams(
        strength: Double? = null,
        rollingShutter: Double? = null,
        shutterReadoutMs: Double? = null,
        horizonDeg: Double? = null,
        cropMargin: Double? = null,
        horizonLock: Boolean? = null
    ) {
        updateSelectedClip(recordUndo = false) { clip ->
            clip.copy(
                stabilizeEnabled = true,
                stabilizeStrength = strength?.coerceIn(0.0, 1.0) ?: clip.stabilizeStrength,
                stabilizeRollingShutter = rollingShutter?.coerceIn(0.0, 1.0) ?: clip.stabilizeRollingShutter,
                stabilizeShutterReadoutMs = shutterReadoutMs?.coerceIn(4.0, 33.0) ?: clip.stabilizeShutterReadoutMs,
                stabilizeHorizonDeg = horizonDeg?.coerceIn(-15.0, 15.0) ?: clip.stabilizeHorizonDeg,
                stabilizeCropMargin = cropMargin?.coerceIn(0.02, 0.30) ?: clip.stabilizeCropMargin,
                stabilizeHorizonLock = horizonLock ?: clip.stabilizeHorizonLock
            )
        }
        if (strength != null) {
            mutateProject(recordUndo = false) { it.copy(stabilizationLevel = strength.coerceIn(0.0, 1.0)) }
        }
    }

    fun toggleStabilizeCompareBypass() {
        val next = !_state.value.stabilizeCompareBypass
        _state.value = _state.value.copy(
            stabilizeCompareBypass = next,
            feedbackMessage = if (next) "Previewing RAW shaky footage" else "Previewing Stabilized footage"
        )
    }

    fun toggleStabilizeHud() {
        _state.value = _state.value.copy(stabilizeShowHud = !_state.value.stabilizeShowHud)
    }

    fun runLocalOpticalStabilization(context: Context) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.stabilizeProcessing) return
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                stabilizeProcessing = true,
                stabilizeStage = "Measuring 3-band scanline shake & rolling shutter skew...",
                stabilizeError = null
            )
            try {
                val optical = GyroStabilizerEngine.analyzeClipShakeAndRollingShutter(
                    context = context,
                    mediaUri = clip.mediaUri,
                    trimStartMs = clip.trimStartMs,
                    durationMs = clip.durationMs,
                    strength = clip.stabilizeStrength,
                    rollingShutter = clip.stabilizeRollingShutter,
                    sampleCount = 12
                )
                updateSelectedClip { c ->
                    c.copy(
                        stabilizeEnabled = true,
                        stabilizeCropMargin = optical.recommendedCropMargin,
                        stabilizeShakeBefore = optical.shakeBeforeScore.toLong(),
                        stabilizeShakeAfter = optical.smoothnessAfterScore.toLong(),
                        stabilizeDiagnosis = optical.summary,
                        stabilizeSamples = optical.samples
                    )
                }
                mutateProject(recordUndo = false) { it.copy(stabilizationLevel = clip.stabilizeStrength) }
                _state.value = _state.value.copy(
                    stabilizeProcessing = false,
                    stabilizeStage = "",
                    stabilizeCompareBypass = false,
                    stabilizeShowHud = true,
                    stabilizeMotionType = "3-Axis Optical Flow",
                    stabilizeShutterRisk = if (optical.avgRollingSkewDeg > 3.5) "HIGH" else "MODERATE",
                    feedbackMessage = "Stabilized ${optical.analyzedFrames.coerceAtLeast(optical.samples.size)} points (${optical.smoothnessAfterScore}% smooth)"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "Optical stabilization failed", e)
                _state.value = _state.value.copy(
                    stabilizeProcessing = false,
                    stabilizeStage = "",
                    stabilizeError = e.localizedMessage ?: "Optical stabilization failed."
                )
            }
        }
    }

    fun runAiGyroStabilization(context: Context) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.stabilizeProcessing) return
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                stabilizeProcessing = true,
                stabilizeStage = "Extracting handheld motion & CMOS rolling shutter vectors...",
                stabilizeError = null
            )
            try {
                // 1. Real 3-band optical flow & rolling-shutter scanline measurement
                val optical = GyroStabilizerEngine.analyzeClipShakeAndRollingShutter(
                    context = context,
                    mediaUri = clip.mediaUri,
                    trimStartMs = clip.trimStartMs,
                    durationMs = clip.durationMs,
                    strength = clip.stabilizeStrength,
                    rollingShutter = clip.stabilizeRollingShutter,
                    sampleCount = 12
                )

                // 2. Sample sequential bitmaps for Gemini Vision horizon & jello diagnosis
                val sampledFrames = mutableListOf<Pair<Long, Bitmap>>()
                val safeDur = clip.durationMs.coerceAtLeast(1000L)
                if (clip.mediaUri.isNotBlank() && clip.mediaType == "VIDEO") {
                    for (i in 0 until 4) {
                        val localMs = (safeDur * i) / 3L
                        val srcUs = (clip.trimStartMs + localMs).coerceAtLeast(0L) * 1000L
                        val bmp = VideoExportEngine.extractSampleFrame(context, clip.mediaUri, srcUs)
                        if (bmp != null) {
                            sampledFrames.add(localMs to downscaleForVision(bmp, 480))
                        }
                    }
                }
                if (sampledFrames.isEmpty()) {
                    val single = extractCurrentClipBitmap(context, proj, clip)?.let { downscaleForVision(it, 512) }
                    if (single != null) sampledFrames.add(0L to single)
                }
                if (sampledFrames.isEmpty()) {
                    _state.value = _state.value.copy(
                        stabilizeProcessing = false,
                        stabilizeStage = "",
                        stabilizeError = "Unable to decode video frame for AI stabilization."
                    )
                    return@launch
                }

                _state.value = _state.value.copy(
                    stabilizeStage = "Gemini Vision calibrating gyro horizon & rolling shutter..."
                )

                val aiResult = aiRepository.analyzeMultiFrameStabilization(
                    frames = sampledFrames,
                    opticalShakeScore = optical.shakeBeforeScore,
                    opticalSkewDeg = optical.avgRollingSkewDeg
                )

                updateSelectedClip { c ->
                    c.copy(
                        stabilizeEnabled = true,
                        stabilizeProfile = aiResult.recommendedProfile,
                        stabilizeStrength = aiResult.strength,
                        stabilizeRollingShutter = aiResult.rollingShutter,
                        stabilizeShutterReadoutMs = aiResult.shutterReadoutMs,
                        stabilizeHorizonDeg = aiResult.horizonOffsetDeg,
                        stabilizeCropMargin = aiResult.cropMargin,
                        stabilizeHorizonLock = aiResult.horizonLock,
                        stabilizeShakeBefore = aiResult.shakeBefore.toLong(),
                        stabilizeShakeAfter = aiResult.smoothnessAfter.toLong(),
                        stabilizeDiagnosis = aiResult.diagnosis,
                        stabilizeSamples = optical.samples
                    )
                }
                mutateProject(recordUndo = false) { it.copy(stabilizationLevel = aiResult.strength) }

                _state.value = _state.value.copy(
                    stabilizeProcessing = false,
                    stabilizeStage = "",
                    stabilizeCompareBypass = false,
                    stabilizeShowHud = true,
                    stabilizeMotionType = aiResult.cameraMotionType,
                    stabilizeShutterRisk = aiResult.rollingShutterRisk,
                    feedbackMessage = "AI Gyro locked · ${aiResult.smoothnessAfter}% smooth (${aiResult.cameraMotionType})"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(
                    stabilizeProcessing = false,
                    stabilizeStage = "",
                    stabilizeError = "Gemini Vision stabilizer timed out. Try Optical Stabilize or retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Gyro Stabilization failed", e)
                _state.value = _state.value.copy(
                    stabilizeProcessing = false,
                    stabilizeStage = "",
                    stabilizeError = e.localizedMessage ?: "AI Gyro Stabilization failed."
                )
            }
        }
    }

    fun resetStabilization() {
        updateSelectedClip { c ->
            c.copy(
                stabilizeEnabled = false,
                stabilizeProfile = "CINEMA_GIMBAL",
                stabilizeStrength = 0.75,
                stabilizeHorizonLock = true,
                stabilizeHorizonDeg = 0.0,
                stabilizeRollingShutter = 0.65,
                stabilizeShutterReadoutMs = 16.5,
                stabilizeCropMargin = 0.12,
                stabilizeShakeBefore = 0L,
                stabilizeShakeAfter = 0L,
                stabilizeDiagnosis = "",
                stabilizeSamples = emptyList()
            )
        }
        mutateProject(recordUndo = false) { it.copy(stabilizationLevel = 0.0) }
        _state.value = _state.value.copy(
            stabilizeError = null,
            stabilizeCompareBypass = false,
            stabilizeShowHud = false,
            stabilizeMotionType = "",
            stabilizeShutterRisk = "",
            feedbackMessage = "Gyro stabilization reset"
        )
    }

    fun clearStabilizeError() {
        _state.value = _state.value.copy(stabilizeError = null)
    }

    // --- 13. AI Scene Cut Detection & Automatic Multi-Shot Splitter ---
    fun setSceneCutSensitivity(value: Float) {
        val clamped = value.coerceIn(0.15f, 0.95f)
        val cur = _state.value
        val targetClip = resolveSceneCutTargetClip()
        val updatedCuts = if (targetClip != null && cur.sceneCutSamples.isNotEmpty()) {
            val manualCuts = cur.detectedSceneCuts.filter { it.cutType == "MANUAL" }
            val autoCuts = SceneCutDetectionEngine.extractCutsFromSamples(
                clip = targetClip,
                samples = cur.sceneCutSamples,
                sensitivity = clamped,
                minShotMs = cur.sceneCutMinShotMs
            )
            mergeManualAndAutoCuts(autoCuts, manualCuts, targetClip)
        } else {
            cur.detectedSceneCuts
        }
        _state.value = cur.copy(
            sceneCutSensitivity = clamped,
            detectedSceneCuts = updatedCuts
        )
    }

    fun setSceneCutMinShotMs(ms: Long) {
        val clamped = ms.coerceIn(400L, 4000L)
        val cur = _state.value
        val targetClip = resolveSceneCutTargetClip()
        val updatedCuts = if (targetClip != null && cur.sceneCutSamples.isNotEmpty()) {
            val manualCuts = cur.detectedSceneCuts.filter { it.cutType == "MANUAL" }
            val autoCuts = SceneCutDetectionEngine.extractCutsFromSamples(
                clip = targetClip,
                samples = cur.sceneCutSamples,
                sensitivity = cur.sceneCutSensitivity,
                minShotMs = clamped
            )
            mergeManualAndAutoCuts(autoCuts, manualCuts, targetClip)
        } else {
            cur.detectedSceneCuts
        }
        _state.value = cur.copy(
            sceneCutMinShotMs = clamped,
            detectedSceneCuts = updatedCuts
        )
    }

    fun toggleDetectedSceneCut(cutId: String) {
        _state.value = _state.value.copy(
            detectedSceneCuts = _state.value.detectedSceneCuts.map { c ->
                if (c.cutId == cutId) c.copy(enabled = !c.enabled) else c
            }
        )
    }

    fun addManualSceneCutAtPlayhead() {
        val proj = _state.value.project ?: return
        val clip = resolveSceneCutTargetClip() ?: selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        val ph = _state.value.playheadMs
        val localMs = (ph - clip.startMs).coerceIn(0L, clip.durationMs)
        if (localMs < 350L || (clip.durationMs - localMs) < 350L) {
            _state.value = _state.value.copy(
                feedbackMessage = "Move playhead inside '${clip.label}' to place a cut marker"
            )
            return
        }
        val existing = _state.value.detectedSceneCuts
        val nearby = existing.firstOrNull { abs(it.localTimeMs - localMs) <= 260L }
        val nextList = if (nearby != null) {
            existing.filterNot { it.cutId == nearby.cutId }
        } else {
            val newCut = DetectedSceneCut(
                localTimeMs = localMs,
                timelineTimeMs = clip.startMs + localMs,
                confidence = 1.0f,
                cutType = "MANUAL",
                shotLabel = "Manual Cut",
                diffScore = 1.0f,
                enabled = true
            )
            (existing + newCut).sortedBy { it.localTimeMs }
        }
        _state.value = _state.value.copy(
            sceneCutTargetClipId = clip.clipId,
            detectedSceneCuts = nextList,
            feedbackMessage = if (nearby != null) "Removed cut marker at ${formatMs(ph)}" else "Added cut marker at ${formatMs(ph)}"
        )
    }

    fun jumpToSceneCut(cut: DetectedSceneCut) {
        seekTo(cut.timelineTimeMs)
    }

    fun runFastOpticalSceneCutScan(context: Context) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.sceneCutProcessing) return
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                sceneCutProcessing = true,
                sceneCutProgress = 0.05f,
                sceneCutStage = "Scanning clip frames for optical camera cuts...",
                sceneCutError = null,
                sceneCutTargetClipId = clip.clipId
            )
            try {
                val cur = _state.value
                val scan = SceneCutDetectionEngine.scanClipForSceneCuts(
                    context = context,
                    clip = clip,
                    sensitivity = cur.sceneCutSensitivity,
                    minShotMs = cur.sceneCutMinShotMs,
                    onProgress = { pct, stage ->
                        _state.value = _state.value.copy(
                            sceneCutProgress = pct.coerceIn(0f, 1f),
                            sceneCutStage = stage
                        )
                    }
                )
                _state.value = _state.value.copy(
                    sceneCutProcessing = false,
                    sceneCutProgress = 1f,
                    sceneCutStage = "",
                    sceneCutTargetClipId = clip.clipId,
                    sceneCutSamples = scan.samples,
                    detectedSceneCuts = scan.cuts,
                    sceneCutDiagnosis = scan.summary,
                    sceneCutPacingSummary = if (scan.cuts.size >= 4) "Fast Montage" else if (scan.cuts.size >= 2) "Multi-Shot" else "Steady Shot",
                    feedbackMessage = "Fast Scan found ${scan.cuts.size} cuts (${scan.cuts.size + 1} shots)"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "Optical scene cut scan failed", e)
                _state.value = _state.value.copy(
                    sceneCutProcessing = false,
                    sceneCutStage = "",
                    sceneCutError = e.localizedMessage ?: "Optical scene cut scan failed."
                )
            }
        }
    }

    fun runAiSceneCutDetection(context: Context) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.sceneCutProcessing) return
        pausePlayback()

        viewModelScope.launch {
            _state.value = _state.value.copy(
                sceneCutProcessing = true,
                sceneCutProgress = 0.05f,
                sceneCutStage = "Extracting video keyframes & computing scene cut curve...",
                sceneCutError = null,
                sceneCutTargetClipId = clip.clipId
            )
            try {
                val cur = _state.value
                val scan = SceneCutDetectionEngine.scanClipForSceneCuts(
                    context = context,
                    clip = clip,
                    sensitivity = cur.sceneCutSensitivity,
                    minShotMs = cur.sceneCutMinShotMs,
                    onProgress = { pct, stage ->
                        _state.value = _state.value.copy(
                            sceneCutProgress = (pct * 0.68f).coerceIn(0.05f, 0.72f),
                            sceneCutStage = stage
                        )
                    }
                )

                val visionFrames = mutableListOf<Pair<Long, Bitmap>>()
                scan.peakFrames.forEach { (tMs, bmp) ->
                    visionFrames.add(tMs to downscaleForVision(bmp, 480))
                }
                if (visionFrames.isEmpty()) {
                    val single = extractCurrentClipBitmap(context, proj, clip)?.let { downscaleForVision(it, 512) }
                    if (single != null) visionFrames.add(0L to single)
                }

                if (visionFrames.isEmpty()) {
                    _state.value = _state.value.copy(
                        sceneCutProcessing = false,
                        sceneCutProgress = 1f,
                        sceneCutStage = "",
                        sceneCutTargetClipId = clip.clipId,
                        sceneCutSamples = scan.samples,
                        detectedSceneCuts = scan.cuts,
                        sceneCutDiagnosis = scan.summary,
                        sceneCutError = "No video frame could be decoded for Gemini Vision verification."
                    )
                    return@launch
                }

                _state.value = _state.value.copy(
                    sceneCutProgress = 0.78f,
                    sceneCutStage = "Gemini Vision verifying true camera cuts & labeling shots..."
                )

                val aiResult = aiRepository.verifyAndLabelSceneCuts(
                    sampledFrames = visionFrames,
                    clipDurationMs = clip.durationMs,
                    candidateCutMs = scan.cuts.map { it.localTimeMs },
                    sensitivity = cur.sceneCutSensitivity
                )

                // Merge Gemini Vision cut verification & semantic shot labels with optical peaks
                val mergedCuts = mutableListOf<DetectedSceneCut>()
                val usedAiIndices = mutableSetOf<Int>()

                for (opt in scan.cuts) {
                    val matchIdx = aiResult.refinedCuts.indexOfFirst { ai ->
                        abs(ai.localTimeMs - opt.localTimeMs) <= 750L
                    }
                    if (matchIdx >= 0) {
                        usedAiIndices.add(matchIdx)
                        val ai = aiResult.refinedCuts[matchIdx]
                        mergedCuts.add(
                            opt.copy(
                                cutType = ai.cutType,
                                shotLabel = ai.shotLabel,
                                confidence = ai.confidence,
                                enabled = ai.isTrueCut
                            )
                        )
                    } else {
                        mergedCuts.add(opt)
                    }
                }

                // Append any additional true camera cuts Gemini Vision spotted between optical samples
                aiResult.refinedCuts.forEachIndexed { idx, ai ->
                    if (idx !in usedAiIndices && ai.isTrueCut) {
                        val tooClose = mergedCuts.any { abs(it.localTimeMs - ai.localTimeMs) < cur.sceneCutMinShotMs }
                        if (!tooClose && ai.localTimeMs in 350L..(clip.durationMs - 350L)) {
                            mergedCuts.add(
                                DetectedSceneCut(
                                    localTimeMs = ai.localTimeMs,
                                    timelineTimeMs = clip.startMs + ai.localTimeMs,
                                    confidence = ai.confidence,
                                    cutType = ai.cutType,
                                    shotLabel = ai.shotLabel,
                                    diffScore = ai.confidence,
                                    enabled = true
                                )
                            )
                        }
                    }
                }

                val finalCuts = mergedCuts.sortedBy { it.localTimeMs }
                val activeCount = finalCuts.count { it.enabled }

                _state.value = _state.value.copy(
                    sceneCutProcessing = false,
                    sceneCutProgress = 1f,
                    sceneCutStage = "",
                    sceneCutTargetClipId = clip.clipId,
                    sceneCutSamples = scan.samples,
                    detectedSceneCuts = finalCuts,
                    sceneCutDiagnosis = aiResult.diagnosis,
                    sceneCutPacingSummary = aiResult.pacingSummary,
                    feedbackMessage = "AI Scene Cut verified $activeCount camera cuts (${activeCount + 1} shots)"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(
                    sceneCutProcessing = false,
                    sceneCutStage = "",
                    sceneCutError = "Gemini Vision scene cut detector timed out. Try Fast Scan or retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Scene Cut Detection failed", e)
                _state.value = _state.value.copy(
                    sceneCutProcessing = false,
                    sceneCutStage = "",
                    sceneCutError = e.localizedMessage ?: "AI Scene Cut Detection failed."
                )
            }
        }
    }

    fun splitClipAtDetectedSceneCuts() {
        val proj = _state.value.project ?: return
        val targetClip = resolveSceneCutTargetClip() ?: selectedClip() ?: return
        val enabledCuts = _state.value.detectedSceneCuts.filter { it.enabled }
        if (enabledCuts.isEmpty()) {
            _state.value = _state.value.copy(feedbackMessage = "Enable at least 1 camera cut before splitting.")
            return
        }
        val shots = SceneCutDetectionEngine.buildSplitShots(targetClip, enabledCuts)
        if (shots.size <= 1) {
            _state.value = _state.value.copy(feedbackMessage = "Clip is too short to split at these cut points.")
            return
        }

        mutateProject { p ->
            val idx = p.clips.indexOfFirst { it.clipId == targetClip.clipId }
            if (idx < 0) return@mutateProject p
            val mutable = p.clips.toMutableList()
            mutable.removeAt(idx)
            mutable.addAll(idx, shots)
            p.copy(clips = mutable)
        }

        val firstShot = shots.first()
        _state.value = _state.value.copy(
            selectedClipId = firstShot.clipId,
            sceneCutTargetClipId = null,
            sceneCutSamples = emptyList(),
            detectedSceneCuts = emptyList(),
            sceneCutDiagnosis = "",
            sceneCutPacingSummary = "",
            sceneCutError = null,
            feedbackMessage = "Split '${targetClip.label}' into ${shots.size} individual shots"
        )
        seekTo(firstShot.startMs)
    }

    fun clearSceneCutDetections() {
        _state.value = _state.value.copy(
            sceneCutTargetClipId = null,
            sceneCutSamples = emptyList(),
            detectedSceneCuts = emptyList(),
            sceneCutDiagnosis = "",
            sceneCutPacingSummary = "",
            sceneCutError = null
        )
    }

    fun clearSceneCutError() {
        _state.value = _state.value.copy(sceneCutError = null)
    }

    private fun resolveSceneCutTargetClip(): TimelineClip? {
        val proj = _state.value.project ?: return null
        val targetId = _state.value.sceneCutTargetClipId
        return proj.clips.firstOrNull { it.clipId == targetId }
            ?: selectedClip()
            ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" }
    }

    private fun mergeManualAndAutoCuts(
        autoCuts: List<DetectedSceneCut>,
        manualCuts: List<DetectedSceneCut>,
        clip: TimelineClip
    ): List<DetectedSceneCut> {
        val combined = autoCuts.toMutableList()
        for (m in manualCuts) {
            if (m.localTimeMs in 350L..(clip.durationMs - 350L) && combined.none { abs(it.localTimeMs - m.localTimeMs) < 250L }) {
                combined.add(m.copy(timelineTimeMs = clip.startMs + m.localTimeMs))
            }
        }
        return combined.sortedBy { it.localTimeMs }
    }

    // --- 14. AI Auto-Reframe (Automatic Subject Tracking Across Social Aspect Ratios) ---
    fun selectAutoReframePlatform(platformId: String) {
        val preset = AutoReframeEngine.findPlatform(platformId)
        setAspectRatio(preset.aspectRatio)
        updateSelectedClip { c ->
            c.copy(
                autoReframePlatform = preset.id,
                autoReframeTargetRatio = preset.aspectRatio
            )
        }
        _state.value = _state.value.copy(
            autoReframeShowHud = true,
            feedbackMessage = "Canvas reframed for ${preset.name} (${preset.aspectRatio})"
        )
    }

    fun setAutoReframeMotionMode(modeId: String) {
        val profile = AutoReframeEngine.findMotionProfile(modeId)
        updateSelectedClip { c ->
            val nextKfs = if (c.autoReframeKeyframes.size >= 3) {
                AutoReframeEngine.smoothKeyframes(c.autoReframeKeyframes, profile.defaultSmoothing)
            } else {
                c.autoReframeKeyframes
            }
            c.copy(
                autoReframeMotionMode = profile.id,
                autoReframeSmoothing = profile.defaultSmoothing,
                autoReframeKeyframes = nextKfs
            )
        }
        _state.value = _state.value.copy(feedbackMessage = "Auto-Reframe mode: ${profile.name}")
    }

    fun setAutoReframeSmoothing(value: Float) {
        val clamped = value.toDouble().coerceIn(0.0, 1.0)
        updateSelectedClip(recordUndo = false) { c ->
            val smoothed = if (c.autoReframeKeyframes.size >= 3) {
                AutoReframeEngine.smoothKeyframes(c.autoReframeKeyframes, clamped)
            } else {
                c.autoReframeKeyframes
            }
            c.copy(
                autoReframeSmoothing = clamped,
                autoReframeKeyframes = smoothed
            )
        }
    }

    fun setAutoReframeZoomBoost(value: Float) {
        val clamped = value.toDouble().coerceIn(1.0, 1.65)
        updateSelectedClip(recordUndo = false) { c ->
            c.copy(autoReframeZoomBoost = clamped)
        }
    }

    fun setAutoReframeHeadroom(value: Float) {
        val clamped = value.toDouble().coerceIn(-0.25, 0.25)
        updateSelectedClip(recordUndo = false) { c ->
            c.copy(autoReframeHeadroom = clamped)
        }
    }

    fun toggleAutoReframeSafeZones() {
        updateSelectedClip(recordUndo = false) { c ->
            c.copy(autoReframeSafeZones = !c.autoReframeSafeZones)
        }
    }

    fun toggleAutoReframeCompareRaw() {
        _state.value = _state.value.copy(
            autoReframeCompareRaw = !_state.value.autoReframeCompareRaw
        )
    }

    fun runFastAutoReframe(context: Context) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.autoReframeProcessing) return
        pausePlayback()

        viewModelScope.launch {
            val platform = AutoReframeEngine.findPlatformByRatio(proj.aspectRatio)
            _state.value = _state.value.copy(
                autoReframeProcessing = true,
                autoReframeProgress = 0.08f,
                autoReframeStage = "Scanning subject motion for ${platform.name} (${platform.aspectRatio})...",
                autoReframeError = null
            )
            try {
                val scan = AutoReframeEngine.scanClipSubjectTrajectory(
                    context = context,
                    clip = clip,
                    smoothing = clip.autoReframeSmoothing,
                    onProgress = { pct, stage ->
                        _state.value = _state.value.copy(
                            autoReframeProgress = pct.coerceIn(0.08f, 1f),
                            autoReframeStage = stage
                        )
                    }
                )
                updateSelectedClip { c ->
                    c.copy(
                        autoReframeEnabled = true,
                        autoReframePlatform = platform.id,
                        autoReframeTargetRatio = platform.aspectRatio,
                        autoReframeSubjectLabel = c.autoReframeSubjectLabel.ifBlank { "Primary Subject" },
                        autoReframeDiagnosis = scan.summary,
                        autoReframeKeyframes = scan.keyframes
                    )
                }
                _state.value = _state.value.copy(
                    autoReframeProcessing = false,
                    autoReframeProgress = 1f,
                    autoReframeStage = "",
                    autoReframeShowHud = true,
                    autoReframeCompareRaw = false,
                    autoReframeFramingTip = "Saliency Locked · ${platform.aspectRatio}",
                    feedbackMessage = "Fast Auto-Reframe centered subject for ${platform.name} (${platform.aspectRatio})"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "Fast Auto-Reframe failed", e)
                _state.value = _state.value.copy(
                    autoReframeProcessing = false,
                    autoReframeStage = "",
                    autoReframeError = e.localizedMessage ?: "Fast Auto-Reframe failed."
                )
            }
        }
    }

    fun runAiAutoReframe(context: Context) {
        val proj = _state.value.project ?: return
        val clip = selectedClip() ?: proj.clips.firstOrNull { it.trackLayer == "MAIN" } ?: return
        if (_state.value.autoReframeProcessing) return
        pausePlayback()

        viewModelScope.launch {
            val platform = AutoReframeEngine.findPlatformByRatio(proj.aspectRatio)
            _state.value = _state.value.copy(
                autoReframeProcessing = true,
                autoReframeProgress = 0.06f,
                autoReframeStage = "Sampling clip frames for ${platform.name} (${platform.aspectRatio})...",
                autoReframeError = null
            )
            try {
                val scan = AutoReframeEngine.scanClipSubjectTrajectory(
                    context = context,
                    clip = clip,
                    smoothing = clip.autoReframeSmoothing,
                    onProgress = { pct, stage ->
                        _state.value = _state.value.copy(
                            autoReframeProgress = (pct * 0.62f).coerceIn(0.06f, 0.68f),
                            autoReframeStage = stage
                        )
                    }
                )

                val visionFrames = mutableListOf<Pair<Long, Bitmap>>()
                scan.sampledFrames.forEach { (tMs, bmp) ->
                    visionFrames.add(tMs to downscaleForVision(bmp, 480))
                }
                if (visionFrames.isEmpty()) {
                    val single = extractCurrentClipBitmap(context, proj, clip)?.let { downscaleForVision(it, 512) }
                    if (single != null) visionFrames.add(0L to single)
                }

                if (visionFrames.isEmpty()) {
                    _state.value = _state.value.copy(
                        autoReframeProcessing = false,
                        autoReframeStage = "",
                        autoReframeError = "Unable to decode video frame for Gemini Vision auto-reframe."
                    )
                    return@launch
                }

                _state.value = _state.value.copy(
                    autoReframeProgress = 0.76f,
                    autoReframeStage = "Gemini Vision locking onto subject & centering for ${platform.aspectRatio}..."
                )

                val aiResult = aiRepository.analyzeAutoReframeSubjects(
                    sampledFrames = visionFrames,
                    clipDurationMs = clip.durationMs,
                    platformName = platform.name,
                    targetAspectRatio = platform.aspectRatio,
                    motionModeHint = clip.autoReframeMotionMode
                )

                val profile = AutoReframeEngine.findMotionProfile(aiResult.recommendedMotionMode)
                val smoothKfs = AutoReframeEngine.smoothKeyframes(aiResult.keyframes, profile.defaultSmoothing)

                updateSelectedClip { c ->
                    c.copy(
                        autoReframeEnabled = true,
                        autoReframePlatform = platform.id,
                        autoReframeTargetRatio = platform.aspectRatio,
                        autoReframeSubjectLabel = aiResult.subjectLabel,
                        autoReframeMotionMode = profile.id,
                        autoReframeSmoothing = profile.defaultSmoothing,
                        autoReframeZoomBoost = aiResult.recommendedZoomBoost,
                        autoReframeDiagnosis = aiResult.diagnosis,
                        autoReframeKeyframes = smoothKfs
                    )
                }

                _state.value = _state.value.copy(
                    autoReframeProcessing = false,
                    autoReframeProgress = 1f,
                    autoReframeStage = "",
                    autoReframeShowHud = true,
                    autoReframeCompareRaw = false,
                    autoReframeFramingTip = aiResult.framingTip,
                    feedbackMessage = "AI Auto-Reframe locked '${aiResult.subjectLabel}' for ${platform.name} (${platform.aspectRatio})"
                )
            } catch (e: TimeoutCancellationException) {
                _state.value = _state.value.copy(
                    autoReframeProcessing = false,
                    autoReframeStage = "",
                    autoReframeError = "Gemini Vision Auto-Reframe timed out. Try Fast Center or retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EDITOR_TAG, "AI Auto-Reframe failed", e)
                _state.value = _state.value.copy(
                    autoReframeProcessing = false,
                    autoReframeStage = "",
                    autoReframeError = e.localizedMessage ?: "AI Auto-Reframe failed."
                )
            }
        }
    }

    fun applyAutoReframeToAllClips() {
        val src = selectedClip() ?: return
        if (!src.autoReframeEnabled) return
        mutateProject { p ->
            p.copy(
                clips = p.clips.map { c ->
                    if (c.trackLayer == "MAIN") {
                        c.copy(
                            autoReframeEnabled = true,
                            autoReframePlatform = src.autoReframePlatform,
                            autoReframeTargetRatio = src.autoReframeTargetRatio,
                            autoReframeMotionMode = src.autoReframeMotionMode,
                            autoReframeSmoothing = src.autoReframeSmoothing,
                            autoReframeZoomBoost = src.autoReframeZoomBoost,
                            autoReframeHeadroom = src.autoReframeHeadroom,
                            autoReframeSafeZones = src.autoReframeSafeZones,
                            autoReframeSubjectLabel = c.autoReframeSubjectLabel.ifBlank { src.autoReframeSubjectLabel },
                            autoReframeKeyframes = if (c.autoReframeKeyframes.isNotEmpty()) c.autoReframeKeyframes else src.autoReframeKeyframes
                        )
                    } else c
                }
            )
        }
        _state.value = _state.value.copy(
            feedbackMessage = "Applied ${src.autoReframeTargetRatio} Auto-Reframe settings to all main clips"
        )
    }

    fun resetAutoReframe() {
        updateSelectedClip { c ->
            c.copy(
                autoReframeEnabled = false,
                autoReframeSubjectLabel = "",
                autoReframeMotionMode = "SMOOTH_FOLLOW",
                autoReframeSmoothing = 0.65,
                autoReframeZoomBoost = 1.08,
                autoReframeHeadroom = 0.0,
                autoReframeDiagnosis = "",
                autoReframeKeyframes = emptyList()
            )
        }
        _state.value = _state.value.copy(
            autoReframeCompareRaw = false,
            autoReframeFramingTip = "",
            autoReframeError = null,
            feedbackMessage = "Auto-Reframe reset"
        )
    }

    fun clearAutoReframeError() {
        _state.value = _state.value.copy(autoReframeError = null)
    }

    // --- Cloud-Synced Custom 3D LUT Importer & Hollywood Gallery ---

    fun selectLutCategory(category: String) {
        _state.value = _state.value.copy(selectedLutCategory = category)
    }

    fun clearLutImportError() {
        _state.value = _state.value.copy(lutImportError = null)
    }

    fun importCustomLutFromUri(context: Context, uri: Uri) {
        if (_state.value.lutImportBusy) return
        viewModelScope.launch {
            _state.value = _state.value.copy(lutImportBusy = true, lutImportError = null)
            val parsedResult = CustomLutEngine.parseLutFromUri(context.applicationContext, uri)
            val parsed = parsedResult.getOrElse { err ->
                _state.value = _state.value.copy(
                    lutImportBusy = false,
                    lutImportError = err.localizedMessage ?: "Unable to parse .cube or .3dl LUT file."
                )
                return@launch
            }
            val customLut = parsed.toCustomLut(userId = currentUserId, category = "Imported")
            val saveRes = repository.saveCustomLut(customLut)
            saveRes.onSuccess { docId ->
                mutateProject { p ->
                    p.copy(
                        activeLut = docId,
                        lutIntensity = if (p.lutIntensity < 0.15) 0.90 else p.lutIntensity
                    )
                }
                _state.value = _state.value.copy(
                    lutImportBusy = false,
                    lutImportError = null,
                    selectedLutCategory = "My Cloud LUTs",
                    feedbackMessage = "Imported '${customLut.name}' (${customLut.gridSize}³) & synced to Cloud"
                )
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    lutImportBusy = false,
                    lutImportError = err.localizedMessage ?: "Failed to sync custom LUT to Cloud."
                )
            }
        }
    }

    fun saveCurrentGradeAsCloudLut(customName: String) {
        val proj = _state.value.project ?: return
        if (_state.value.lutImportBusy) return
        viewModelScope.launch {
            _state.value = _state.value.copy(lutImportBusy = true, lutImportError = null)
            val baseLut = CustomLutEngine.resolveLutPreset(proj.activeLut, customLuts.value)
            val newLut = CustomLutEngine.createLutFromCurrentGrade(
                userId = currentUserId,
                name = customName.trim().ifBlank { "${proj.title.take(22)} LUT" },
                baseLut = baseLut,
                lutIntensity = proj.lutIntensity.toFloat(),
                clip = selectedClip()
            )
            repository.saveCustomLut(newLut).onSuccess { docId ->
                mutateProject { it.copy(activeLut = docId, lutIntensity = 0.92) }
                _state.value = _state.value.copy(
                    lutImportBusy = false,
                    selectedLutCategory = "My Cloud LUTs",
                    feedbackMessage = "Saved '${newLut.name}' to your Cloud LUT library"
                )
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    lutImportBusy = false,
                    lutImportError = err.localizedMessage ?: "Could not save custom LUT."
                )
            }
        }
    }

    fun pinHollywoodPresetToCloud(preset: HollywoodLutPreset) {
        if (_state.value.lutImportBusy) return
        viewModelScope.launch {
            _state.value = _state.value.copy(lutImportBusy = true, lutImportError = null)
            val cloudCopy = preset.toCloudCustomLut(userId = currentUserId)
            repository.saveCustomLut(cloudCopy).onSuccess { docId ->
                mutateProject { it.copy(activeLut = docId, lutIntensity = 0.90) }
                _state.value = _state.value.copy(
                    lutImportBusy = false,
                    feedbackMessage = "Pinned '${preset.name}' to My Cloud LUTs"
                )
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    lutImportBusy = false,
                    lutImportError = err.localizedMessage ?: "Failed to pin LUT to Cloud."
                )
            }
        }
    }

    fun toggleCustomLutFavorite(lut: CustomLut) {
        if (lut.id.isBlank()) return
        viewModelScope.launch {
            repository.toggleCustomLutFavorite(lut.id, !lut.favorite).onFailure { err ->
                _state.value = _state.value.copy(
                    lutImportError = err.localizedMessage ?: "Could not update favorite state."
                )
            }
        }
    }

    fun deleteCustomLut(lut: CustomLut) {
        if (lut.id.isBlank()) return
        viewModelScope.launch {
            repository.deleteCustomLut(lut.id).onSuccess {
                val activeId = _state.value.project?.activeLut
                if (activeId == lut.id) {
                    mutateProject { it.copy(activeLut = "none") }
                }
                _state.value = _state.value.copy(
                    feedbackMessage = "Removed '${lut.name}' from Cloud LUTs"
                )
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    lutImportError = err.localizedMessage ?: "Could not delete custom LUT."
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
        exportEngine?.cancelExport()
    }

    companion object {
        fun formatMs(ms: Long): String {
            val totalSec = (ms / 1000L).coerceAtLeast(0L)
            val mins = totalSec / 60L
            val secs = totalSec % 60L
            return "%02d:%02d".format(mins, secs)
        }

        fun provideFactory(currentUserId: String, projectId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                EditorViewModel(
                    repository = StudioRepository(db),
                    aiRepository = ArixoAiRepository(),
                    currentUserId = currentUserId,
                    projectId = projectId,
                    prefs = app.getSharedPreferences("arixocut_favorites", Context.MODE_PRIVATE)
                )
            }
        }
    }
}
