package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ArixoTemplate
import com.example.data.model.CaptionSegment
import com.example.data.model.CustomLut
import com.example.data.model.KeyframePoint
import com.example.data.model.ProjectVersion
import com.example.data.model.TimelineClip
import com.example.data.model.UserProfile
import com.example.data.model.VideoProject
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val uid = currentUser.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to (currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Arixo Creator").take(80),
                    "email" to currentUser.email?.take(160),
                    "photoUrl" to currentUser.photoUrl?.toString()?.take(500),
                    "preferredAspectRatio" to "9:16",
                    "defaultExportResolution" to "4K",
                    "defaultExportFps" to 60L,
                    "autoSaveEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        preferredAspectRatio: String,
        defaultExportResolution: String,
        defaultExportFps: Long,
        autoSaveEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredAspectRatio" to preferredAspectRatio,
                    "defaultExportResolution" to defaultExportResolution,
                    "defaultExportFps" to defaultExportFps,
                    "autoSaveEnabled" to autoSaveEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeProjects(userId: String): Flow<List<VideoProject>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users").document(userId).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> parseVideoProject(doc) }
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProject(userId: String, projectId: String): Flow<VideoProject?> = flow {
        require(userId.isNotBlank() && projectId.isNotBlank())
        val path = "users/$userId/projects/$projectId"
        emitAll(
            db.collection("users").document(userId)
                .collection("projects").document(projectId)
                .snapshots()
                .map { doc -> if (doc.exists()) parseVideoProject(doc) else null }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeVersions(userId: String, projectId: String): Flow<List<ProjectVersion>> = flow {
        require(userId.isNotBlank() && projectId.isNotBlank())
        val path = "users/$userId/projects/$projectId/versions"
        emitAll(
            db.collection("users").document(userId)
                .collection("projects").document(projectId)
                .collection("versions")
                .orderBy("versionNumber", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull { parseProjectVersion(it) } }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createBlankProject(
        title: String,
        aspectRatio: String = "9:16",
        initialMediaUris: List<String> = emptyList(),
        exportResolution: String = "4K",
        exportFps: Long = 60L
    ): Result<String> {
        var docPath = "users/unknown/projects"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifBlank { "Untitled Edit" }.take(80)
            val docRef = db.collection("users").document(uid).collection("projects").document()
            docPath = docRef.path

            val clips = if (initialMediaUris.isEmpty()) {
                listOf(
                    TimelineClip(
                        clipId = "clip_${UUID.randomUUID().toString().take(8)}",
                        label = "Scene 01",
                        mediaUri = "",
                        mediaType = "VIDEO",
                        startMs = 0L,
                        endMs = 6000L,
                        trimStartMs = 0L,
                        trimEndMs = 6000L,
                        accentHex = 0xFF00E5FFL
                    ),
                    TimelineClip(
                        clipId = "clip_${UUID.randomUUID().toString().take(8)}",
                        label = "Scene 02",
                        mediaUri = "",
                        mediaType = "VIDEO",
                        startMs = 6000L,
                        endMs = 12000L,
                        trimStartMs = 0L,
                        trimEndMs = 6000L,
                        accentHex = 0xFFFF2E93L
                    )
                )
            } else {
                var cursor = 0L
                val accents = listOf(0xFF00E5FFL, 0xFFFF2E93L, 0xFF8A5CFFL, 0xFF00E676L)
                initialMediaUris.take(20).mapIndexed { index, uri ->
                    val clipDur = 6000L
                    val clip = TimelineClip(
                        clipId = "clip_${UUID.randomUUID().toString().take(8)}",
                        label = "Clip ${index + 1}",
                        mediaUri = uri,
                        mediaType = "VIDEO",
                        startMs = cursor,
                        endMs = cursor + clipDur,
                        trimStartMs = 0L,
                        trimEndMs = clipDur,
                        accentHex = accents[index % accents.size]
                    )
                    cursor += clipDur
                    clip
                }
            }

            val totalDur = clips.maxOfOrNull { it.endMs } ?: 12000L
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "aspectRatio" to aspectRatio,
                "durationMs" to totalDur,
                "activeLut" to "cyberpunk_neon",
                "lutIntensity" to 0.80,
                "activeFilter" to "none",
                "activeEffect" to "none",
                "activeTransition" to "none",
                "playbackSpeed" to 1.0,
                "volume" to 1.0,
                "aiVoiceClean" to false,
                "beatSyncEnabled" to false,
                "stabilizationLevel" to 0.35,
                "motionBlurAmount" to 0.15,
                "exportResolution" to exportResolution,
                "exportFps" to exportFps,
                "exportFormat" to "MP4_H264",
                "clips" to clips.map { it.toMap() },
                "captions" to emptyList<Map<String, Any>>(),
                "keyframes" to listOf(
                    KeyframePoint("kf_init", 0L, 1.0, 1.0, 0.0).toMap()
                ),
                "beatMarkersMs" to listOf(500L, 1500L, 2500L, 3500L, 4500L, 5500L),
                "versionNumber" to 1L,
                "coverPreset" to "studio_hero",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createProjectFromTemplate(
        template: ArixoTemplate,
        customTitle: String? = null,
        customCaptions: List<String>? = null,
        customLut: String? = null,
        customEffect: String? = null
    ): Result<String> {
        var docPath = "users/unknown/projects"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("projects").document()
            docPath = docRef.path

            val slotDuration = (template.durationMs / template.clipSlots.coerceAtLeast(1)).coerceAtLeast(1500L)
            val accents = listOf(0xFF00E5FFL, 0xFFFF2E93L, 0xFF8A5CFFL, 0xFFFFB300L, 0xFF00E676L)
            val clips = (0 until template.clipSlots).map { idx ->
                TimelineClip(
                    clipId = "clip_${idx + 1}_${UUID.randomUUID().toString().take(4)}",
                    label = "${template.category} Slot ${idx + 1}",
                    mediaUri = "",
                    mediaType = "VIDEO",
                    startMs = idx * slotDuration,
                    endMs = (idx + 1) * slotDuration,
                    trimStartMs = 0L,
                    trimEndMs = slotDuration,
                    speed = if (idx % 2 == 1) 1.25 else 1.0,
                    accentHex = accents[idx % accents.size]
                )
            }

            val captionLines = (customCaptions ?: template.sampleCaptions).take(12)
            val capSlot = (template.durationMs / captionLines.size.coerceAtLeast(1)).coerceAtLeast(1200L)
            val captions = captionLines.mapIndexed { idx, line ->
                CaptionSegment(
                    captionId = "cap_${idx + 1}",
                    startMs = idx * capSlot + 200L,
                    endMs = ((idx + 1) * capSlot - 200L).coerceAtLeast(idx * capSlot + 800L),
                    text = line.take(180),
                    style = "NEON_KINETIC"
                )
            }

            val beatIntervalMs = (60_000L / template.bpm.coerceIn(60, 200))
            val beats = mutableListOf<Long>()
            var t = beatIntervalMs
            while (t < template.durationMs && beats.size < 40) {
                beats.add(t)
                t += beatIntervalMs * 2
            }

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to (customTitle?.trim()?.ifBlank { null } ?: template.title).take(80),
                "aspectRatio" to template.aspectRatio,
                "durationMs" to template.durationMs,
                "activeLut" to (customLut ?: template.activeLut),
                "lutIntensity" to 0.88,
                "activeFilter" to "none",
                "activeEffect" to (customEffect ?: template.activeEffect),
                "activeTransition" to template.activeTransition,
                "playbackSpeed" to 1.0,
                "volume" to 1.0,
                "aiVoiceClean" to true,
                "beatSyncEnabled" to true,
                "stabilizationLevel" to 0.5,
                "motionBlurAmount" to 0.3,
                "exportResolution" to "4K",
                "exportFps" to 60L,
                "exportFormat" to "MP4_H264",
                "clips" to clips.map { it.toMap() },
                "captions" to captions.map { it.toMap() },
                "keyframes" to listOf(
                    KeyframePoint("kf_0", 0L, 1.0, 1.0, 0.0).toMap(),
                    KeyframePoint("kf_1", template.durationMs / 2, 1.08, 1.0, 1.5).toMap()
                ),
                "beatMarkersMs" to beats,
                "versionNumber" to 1L,
                "templateId" to template.id,
                "coverPreset" to template.coverPreset,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProject(project: VideoProject): Result<Unit> {
        var docPath = "users/unknown/projects/${project.id}"
        return try {
            val uid = requireUserId()
            require(project.id.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("projects").document(project.id)
            docPath = docRef.path

            val safeDuration = project.durationMs.coerceIn(0L, 36_000_000L)
            val updates = mapOf<String, Any?>(
                "title" to project.title.trim().ifBlank { "Untitled Edit" }.take(80),
                "aspectRatio" to project.aspectRatio,
                "durationMs" to safeDuration,
                "activeLut" to project.activeLut.take(48),
                "lutIntensity" to project.lutIntensity.coerceIn(0.0, 1.0),
                "activeFilter" to project.activeFilter.take(48),
                "activeEffect" to project.activeEffect.take(48),
                "activeTransition" to project.activeTransition.take(48),
                "transitionDurationMs" to project.transitionDurationMs.coerceIn(0L, 1000L),
                "playbackSpeed" to project.playbackSpeed.coerceIn(0.1, 10.0),
                "volume" to project.volume.coerceIn(0.0, 2.0),
                "aiVoiceClean" to project.aiVoiceClean,
                "beatSyncEnabled" to project.beatSyncEnabled,
                "stabilizationLevel" to project.stabilizationLevel.coerceIn(0.0, 1.0),
                "motionBlurAmount" to project.motionBlurAmount.coerceIn(0.0, 1.0),
                "exportResolution" to project.exportResolution,
                "exportFps" to project.exportFps,
                "exportFormat" to project.exportFormat,
                "clips" to project.clips.take(40).map { it.toMap() },
                "captions" to project.captions.take(80).map { it.toMap() },
                "keyframes" to project.keyframes.take(80).map { it.toMap() },
                "beatMarkersMs" to project.beatMarkersMs.take(100),
                "versionNumber" to project.versionNumber.coerceIn(1L, 10000L),
                "coverPreset" to project.coverPreset?.take(64),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renameProject(projectId: String, newTitle: String): Result<Unit> {
        var docPath = "users/unknown/projects/$projectId"
        return try {
            val uid = requireUserId()
            val clean = newTitle.trim().take(80)
            require(clean.isNotEmpty()) { "Project name cannot be empty" }
            val docRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/unknown/projects/$projectId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createVersionSnapshot(project: VideoProject, label: String): Result<Unit> {
        var docPath = "users/unknown/projects/${project.id}/versions"
        return try {
            val uid = requireUserId()
            require(project.id.isNotBlank())
            val versionRef = db.collection("users").document(uid)
                .collection("projects").document(project.id)
                .collection("versions").document()
            docPath = versionRef.path

            val safeClips = project.clips.take(40)
            val safeCaptions = project.captions.take(80)
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "projectId" to project.id,
                "versionNumber" to project.versionNumber.coerceIn(1L, 10000L),
                "label" to label.trim().ifBlank { "Snapshot v${project.versionNumber}" }.take(80),
                "activeLut" to project.activeLut.take(48),
                "activeEffect" to project.activeEffect.take(48),
                "clipCount" to safeClips.size.toLong(),
                "captionCount" to safeCaptions.size.toLong(),
                "clips" to safeClips.map { it.toMap() },
                "captions" to safeCaptions.map { it.toMap() },
                "createdAt" to FieldValue.serverTimestamp()
            )
            versionRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseVideoProject(doc: DocumentSnapshot): VideoProject? {
        val data = doc.data ?: return null
        val clipsRaw = (data["clips"] as? List<*>)?.mapNotNull {
            (it as? Map<String, Any?>)?.let { m -> TimelineClip.fromMap(m) }
        } ?: emptyList()
        val captionsRaw = (data["captions"] as? List<*>)?.mapNotNull {
            (it as? Map<String, Any?>)?.let { m -> CaptionSegment.fromMap(m) }
        } ?: emptyList()
        val keyframesRaw = (data["keyframes"] as? List<*>)?.mapNotNull {
            (it as? Map<String, Any?>)?.let { m -> KeyframePoint.fromMap(m) }
        } ?: emptyList()
        val beatsRaw = (data["beatMarkersMs"] as? List<*>)?.mapNotNull {
            (it as? Number)?.toLong()
        } ?: emptyList()

        return VideoProject(
            id = doc.id,
            userId = (data["userId"] as? String).orEmpty(),
            title = (data["title"] as? String) ?: "Untitled Edit",
            aspectRatio = (data["aspectRatio"] as? String) ?: "9:16",
            durationMs = (data["durationMs"] as? Number)?.toLong() ?: 12000L,
            activeLut = (data["activeLut"] as? String) ?: "none",
            lutIntensity = (data["lutIntensity"] as? Number)?.toDouble() ?: 0.85,
            activeFilter = (data["activeFilter"] as? String) ?: "none",
            activeEffect = (data["activeEffect"] as? String) ?: "none",
            activeTransition = (data["activeTransition"] as? String) ?: "none",
            transitionDurationMs = (data["transitionDurationMs"] as? Number)?.toLong() ?: 0L,
            playbackSpeed = (data["playbackSpeed"] as? Number)?.toDouble() ?: 1.0,
            volume = (data["volume"] as? Number)?.toDouble() ?: 1.0,
            aiVoiceClean = (data["aiVoiceClean"] as? Boolean) ?: false,
            beatSyncEnabled = (data["beatSyncEnabled"] as? Boolean) ?: false,
            stabilizationLevel = (data["stabilizationLevel"] as? Number)?.toDouble() ?: 0.0,
            motionBlurAmount = (data["motionBlurAmount"] as? Number)?.toDouble() ?: 0.0,
            exportResolution = (data["exportResolution"] as? String) ?: "4K",
            exportFps = (data["exportFps"] as? Number)?.toLong() ?: 60L,
            exportFormat = (data["exportFormat"] as? String) ?: "MP4_H264",
            clips = clipsRaw,
            captions = captionsRaw,
            keyframes = keyframesRaw,
            beatMarkersMs = beatsRaw,
            versionNumber = (data["versionNumber"] as? Number)?.toLong() ?: 1L,
            templateId = data["templateId"] as? String,
            coverPreset = data["coverPreset"] as? String,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseProjectVersion(doc: DocumentSnapshot): ProjectVersion? {
        val data = doc.data ?: return null
        val clipsRaw = (data["clips"] as? List<*>)?.mapNotNull {
            (it as? Map<String, Any?>)?.let { m -> TimelineClip.fromMap(m) }
        } ?: emptyList()
        val captionsRaw = (data["captions"] as? List<*>)?.mapNotNull {
            (it as? Map<String, Any?>)?.let { m -> CaptionSegment.fromMap(m) }
        } ?: emptyList()
        return ProjectVersion(
            id = doc.id,
            userId = (data["userId"] as? String).orEmpty(),
            projectId = (data["projectId"] as? String).orEmpty(),
            versionNumber = (data["versionNumber"] as? Number)?.toLong() ?: 1L,
            label = (data["label"] as? String) ?: "Snapshot",
            activeLut = (data["activeLut"] as? String) ?: "none",
            activeEffect = (data["activeEffect"] as? String) ?: "none",
            clipCount = (data["clipCount"] as? Number)?.toLong() ?: clipsRaw.size.toLong(),
            captionCount = (data["captionCount"] as? Number)?.toLong() ?: captionsRaw.size.toLong(),
            clips = clipsRaw,
            captions = captionsRaw,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    // --- Cloud-Synced Custom 3D LUT Library (/users/{userId}/customLuts/{lutId}) ---

    fun observeCustomLuts(userId: String): Flow<List<CustomLut>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/customLuts"
        emitAll(
            db.collection("users").document(userId).collection("customLuts")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> parseCustomLut(doc) }
                        .sortedWith(
                            compareByDescending<CustomLut> { it.favorite }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCustomLut(lut: CustomLut): Result<String> {
        var docPath = "users/unknown/customLuts"
        return try {
            val uid = requireUserId()
            val docId = lut.id.takeIf { it.isNotBlank() && it.length <= 48 && it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) }
                ?: "clut_${UUID.randomUUID().toString().replace("-", "").take(8)}"
            val docRef = db.collection("users").document(uid)
                .collection("customLuts").document(docId)
            docPath = docRef.path

            val allowedFormats = setOf("CUBE_3D", "CUBE_1D", "LUT_3DL", "STUDIO_GRADE", "HOLLYWOOD_PRESET")
            val safeFormat = lut.format.takeIf { it in allowedFormats } ?: "CUBE_3D"
            val safeLattice = lut.latticeRgb.take(375).map { it.coerceIn(0.0, 1.0) }

            val payload = mapOf<String, Any>(
                "userId" to uid,
                "name" to lut.name.trim().ifBlank { "Custom 3D LUT" }.take(48),
                "category" to lut.category.trim().ifBlank { "Imported" }.take(32),
                "format" to safeFormat,
                "gridSize" to lut.gridSize.coerceIn(2L, 65L),
                "sourceFileName" to lut.sourceFileName.trim().take(96),
                "redScale" to lut.redScale.coerceIn(0.3, 2.2),
                "greenScale" to lut.greenScale.coerceIn(0.3, 2.2),
                "blueScale" to lut.blueScale.coerceIn(0.3, 2.2),
                "contrast" to lut.contrast.coerceIn(-0.8, 1.0),
                "saturation" to lut.saturation.coerceIn(-1.0, 1.2),
                "brightnessOffset" to lut.brightnessOffset.coerceIn(-80.0, 80.0),
                "swatchHex" to (lut.swatchHex and 0xFFFFFFFFL),
                "shadowHex" to (lut.shadowHex and 0xFFFFFFFFL),
                "midtoneHex" to (lut.midtoneHex and 0xFFFFFFFFL),
                "highlightHex" to (lut.highlightHex and 0xFFFFFFFFL),
                "latticeRgb" to safeLattice,
                "favorite" to lut.favorite,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCustomLutFavorite(lutId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/unknown/customLuts/$lutId"
        return try {
            val uid = requireUserId()
            require(lutId.isNotBlank()) { "LUT ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("customLuts").document(lutId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomLut(lutId: String): Result<Unit> {
        var docPath = "users/unknown/customLuts/$lutId"
        return try {
            val uid = requireUserId()
            require(lutId.isNotBlank()) { "LUT ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("customLuts").document(lutId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun parseCustomLut(doc: DocumentSnapshot): CustomLut? {
        val data = doc.data ?: return null
        val lattice = (data["latticeRgb"] as? List<*>)?.mapNotNull {
            (it as? Number)?.toDouble()
        } ?: emptyList()

        return CustomLut(
            id = doc.id,
            userId = (data["userId"] as? String).orEmpty(),
            name = (data["name"] as? String) ?: "Custom 3D LUT",
            category = (data["category"] as? String) ?: "Imported",
            format = (data["format"] as? String) ?: "CUBE_3D",
            gridSize = (data["gridSize"] as? Number)?.toLong() ?: 33L,
            sourceFileName = (data["sourceFileName"] as? String).orEmpty(),
            redScale = (data["redScale"] as? Number)?.toDouble() ?: 1.0,
            greenScale = (data["greenScale"] as? Number)?.toDouble() ?: 1.0,
            blueScale = (data["blueScale"] as? Number)?.toDouble() ?: 1.0,
            contrast = (data["contrast"] as? Number)?.toDouble() ?: 0.0,
            saturation = (data["saturation"] as? Number)?.toDouble() ?: 0.0,
            brightnessOffset = (data["brightnessOffset"] as? Number)?.toDouble() ?: 0.0,
            swatchHex = ((data["swatchHex"] as? Number)?.toLong() ?: 0xFF00D4FFL) and 0xFFFFFFFFL,
            shadowHex = ((data["shadowHex"] as? Number)?.toLong() ?: 0xFF102030L) and 0xFFFFFFFFL,
            midtoneHex = ((data["midtoneHex"] as? Number)?.toLong() ?: 0xFF7A6A58L) and 0xFFFFFFFFL,
            highlightHex = ((data["highlightHex"] as? Number)?.toLong() ?: 0xFFFFE4C4L) and 0xFFFFFFFFL,
            latticeRgb = lattice,
            favorite = (data["favorite"] as? Boolean) ?: false,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }
}
