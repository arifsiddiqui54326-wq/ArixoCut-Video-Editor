package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.ArixoTemplate
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VideoProject
import com.example.data.repository.ArixoAiRepository
import com.example.data.repository.StudioRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STUDIO_VM_TAG = "StudioViewModel"

class StudioViewModel(
    private val repository: StudioRepository,
    private val aiRepository: ArixoAiRepository,
    private val currentUserId: String
) : ViewModel() {

    val projectsState: StateFlow<UiState<List<VideoProject>>> = repository.observeProjects(currentUserId)
        .map<List<VideoProject>, UiState<List<VideoProject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(STUDIO_VM_TAG, "Error observing projects", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load cloud projects"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val profileState: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(STUDIO_VM_TAG, "Error observing profile", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _busyTemplateId = MutableStateFlow<String?>(null)
    val busyTemplateId: StateFlow<String?> = _busyTemplateId.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun createNewProject(
        title: String,
        aspectRatio: String,
        mediaUris: List<String> = emptyList(),
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val prof = profileState.value
            val result = repository.createBlankProject(
                title = title,
                aspectRatio = aspectRatio,
                initialMediaUris = mediaUris,
                exportResolution = prof?.defaultExportResolution ?: "4K",
                exportFps = prof?.defaultExportFps ?: 60L
            )
            result.onSuccess { id ->
                onCreated(id)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to create project."
            }
        }
    }

    fun useTemplate(template: ArixoTemplate, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            _busyTemplateId.value = template.id
            val result = repository.createProjectFromTemplate(template)
            _busyTemplateId.value = null
            result.onSuccess { id ->
                onCreated(id)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to apply template."
            }
        }
    }

    fun aiAutoFillTemplate(
        template: ArixoTemplate,
        userTopic: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busyTemplateId.value = template.id
            try {
                val aiPlan = aiRepository.autoFillTemplate(template, userTopic)
                val result = repository.createProjectFromTemplate(
                    template = template,
                    customTitle = aiPlan.title,
                    customCaptions = aiPlan.captions,
                    customLut = aiPlan.lutId,
                    customEffect = aiPlan.effectId
                )
                result.onSuccess { id ->
                    onCreated(id)
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to save AI template project."
                }
            } catch (e: TimeoutCancellationException) {
                _statusBanner.value = "AI Auto-Fill timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDIO_VM_TAG, "AI Auto-Fill template failed", e)
                _statusBanner.value = e.localizedMessage ?: "AI Auto-Fill failed."
            } finally {
                _busyTemplateId.value = null
            }
        }
    }

    fun renameProject(projectId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameProject(projectId, newTitle).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not rename project."
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not delete project."
            }
        }
    }

    fun updatePreferences(
        aspectRatio: String,
        resolution: String,
        fps: Long,
        autoSave: Boolean
    ) {
        viewModelScope.launch {
            repository.updateUserPreferences(aspectRatio, resolution, fps, autoSave)
                .onSuccess { _statusBanner.value = "Studio preferences synced to Cloud." }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Failed to save preferences." }
        }
    }

    companion object {
        fun provideFactory(currentUserId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                StudioViewModel(
                    repository = StudioRepository(db),
                    aiRepository = ArixoAiRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    }
}
