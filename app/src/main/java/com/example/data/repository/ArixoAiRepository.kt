package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiAutoCutPlan
import com.example.data.model.AiCutSegment
import com.example.data.model.AiEnhanceMode
import com.example.data.model.ArixoTemplate
import com.example.data.model.AutoReframeKeyframe
import com.example.data.model.CaptionSegment
import com.example.data.model.MotionTrackKeyframe
import com.example.data.model.StudioCatalog
import com.example.data.model.SubjectTrackKeyframe
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val AI_TAG = "ArixoAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class TemplateAutoFillResult(
    val title: String,
    val captions: List<String>,
    val lutId: String,
    val effectId: String
)

data class AiSubjectMaskResult(
    val subjectLabel: String,
    val confidence: Double,
    val recommendedFeather: Double,
    val recommendedBgEffect: String,
    val contourX: List<Double>,
    val contourY: List<Double>,
    val trackKeyframes: List<SubjectTrackKeyframe>
)

data class AiSuperResAnalysisResult(
    val diagnosis: String,
    val qualityBefore: Int,
    val qualityAfter: Int,
    val sharpness: Double,
    val detail: Double,
    val denoise: Double,
    val hdrBoost: Double,
    val recommendedModel: String,
    val detectedArtifacts: List<String>
)

data class AiChromaKeyAnalysisResult(
    val keyColorHex: Long,
    val screenType: String,
    val similarity: Double,
    val smoothness: Double,
    val spillSuppression: Double,
    val edgeChoke: Double,
    val edgeFeather: Double,
    val recommendedBgPrompt: String,
    val diagnosis: String
)

data class AiVoiceProfileResult(
    val diagnosis: String,
    val voiceStyleBadge: String,
    val recommendedPresetId: String,
    val pitchSemitones: Double,
    val formantShift: Double,
    val robotMod: Double,
    val reverbMix: Double,
    val bassBoost: Double,
    val clarityDrive: Double,
    val echoMix: Double
)

data class AiMotionTrackResult(
    val targetLabel: String,
    val diagnosis: String,
    val motionSummary: String,
    val keyframes: List<MotionTrackKeyframe>
)

data class AiStabilizeAnalysisResult(
    val diagnosis: String,
    val cameraMotionType: String,
    val rollingShutterRisk: String,
    val shakeBefore: Int,
    val smoothnessAfter: Int,
    val recommendedProfile: String,
    val strength: Double,
    val rollingShutter: Double,
    val shutterReadoutMs: Double,
    val horizonOffsetDeg: Double,
    val cropMargin: Double,
    val horizonLock: Boolean
)

data class AiRefinedSceneCut(
    val localTimeMs: Long,
    val cutType: String,
    val shotLabel: String,
    val confidence: Float,
    val isTrueCut: Boolean
)

data class AiSceneCutVerifyResult(
    val diagnosis: String,
    val pacingSummary: String,
    val refinedCuts: List<AiRefinedSceneCut>
)

data class AiAutoReframeResult(
    val subjectLabel: String,
    val diagnosis: String,
    val framingTip: String,
    val recommendedMotionMode: String,
    val recommendedZoomBoost: Double,
    val keyframes: List<AutoReframeKeyframe>
)

class ArixoAiRepository {

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // --- 1. General Streaming Director Copilot ---
    private fun createDirectorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Arixocut's cinema-grade AI Video Director. Give crisp, actionable " +
                        "video editing advice on pacing, LUT color grading, kinetic captions, speed ramps, " +
                        "sound design, and viral hooks. Keep responses concise and well-structured."
                )
            }
        )

    private val primaryDirectorModel by lazy {
        createDirectorModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackDirectorModel by lazy {
        createDirectorModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    fun streamDirectorAdvice(prompt: String, projectContext: String): Flow<String> = flow {
        val fullPrompt = "Project Context: $projectContext\n\nCreator Request: $prompt"
        val accumulated = StringBuilder()
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryDirectorModel.generateContentStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (accumulated.isEmpty()) {
                streamFallbackDirector(fullPrompt, accumulated) { emit(it) }
            } else {
                throw e
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (accumulated.isEmpty() && isTransientFailure(e)) {
                streamFallbackDirector(fullPrompt, accumulated) { emit(it) }
            } else {
                throw e
            }
        }
    }

    private suspend fun streamFallbackDirector(
        prompt: String,
        accumulated: StringBuilder,
        emitChunk: suspend (String) -> Unit
    ) {
        withTimeout(FALLBACK_TIMEOUT_MS) {
            fallbackDirectorModel.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emitChunk(accumulated.toString())
                }
            }
        }
    }

    // --- 2. Structured Auto-Caption & Translation ---
    private val captionsSchema = Schema.obj(
        properties = mapOf(
            "captions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startMs" to Schema.integer(description = "Caption start timestamp in milliseconds"),
                        "endMs" to Schema.integer(description = "Caption end timestamp in milliseconds"),
                        "text" to Schema.string(description = "Punchy, readable caption phrase under 60 chars"),
                        "style" to Schema.enumeration(
                            values = listOf("NEON_KINETIC", "CINEMA", "BOLD_REELS", "MINIMAL_GLASS"),
                            description = "Visual caption style"
                        )
                    )
                ),
                description = "Chronological caption segments fitting within timeline duration"
            )
        )
    )

    private fun captionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = captionsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCaptionModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", captionConfig(ThinkingLevel.LOW))
    }
    private val fallbackCaptionModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", captionConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun transcribeTimelineSpeechToCaptions(
        audioWavBytes: ByteArray?,
        durationMs: Long,
        language: String = "English",
        hintTopic: String = "",
        fontFamily: String = "MONTSERRAT",
        frameBitmap: Bitmap? = null
    ): List<CaptionSegment> {
        val promptContent = content {
            if (audioWavBytes != null && audioWavBytes.isNotEmpty()) {
                inlineData(audioWavBytes, "audio/wav")
            }
            if (frameBitmap != null) {
                image(frameBitmap)
            }
            val instruction = if (audioWavBytes != null && audioWavBytes.isNotEmpty()) {
                "Transcribe the spoken audio track into synchronized subtitle clips in $language " +
                    "for a ${durationMs}ms video timeline. Split into crisp 3-to-7 word subtitle segments " +
                    "with accurate startMs and endMs timestamps aligned to the spoken timing. " +
                    "If the audio contains mostly music or ambient sound without clear speech, generate " +
                    "context-appropriate punchy subtitles matching the mood/visuals" +
                    (if (hintTopic.isNotBlank()) " (context hint: \"$hintTopic\")" else "") +
                    ". Ensure startMs >= 0, endMs <= $durationMs, endMs > startMs, non-overlapping."
            } else {
                "Generate 4 to 8 synchronized video subtitle clips in $language for a ${durationMs}ms timeline " +
                    "based on the visual frame and context: \"${hintTopic.ifBlank { "Cinematic video edit" }}\". " +
                    "Ensure startMs >= 0, endMs <= $durationMs, endMs > startMs, non-overlapping."
            }
            text(instruction)
        }
        val jsonText = runWithFallback(primaryCaptionModel, fallbackCaptionModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonText.isBlank()) error("AI returned an empty transcription response.")
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("captions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val start = obj.optLong("startMs", i * 2000L).coerceIn(0L, durationMs)
            val end = obj.optLong("endMs", start + 2000L).coerceIn(start + 400L, durationMs.coerceAtLeast(start + 400L))
            CaptionSegment(
                captionId = "cap_${UUID.randomUUID().toString().take(8)}",
                startMs = start,
                endMs = end,
                text = obj.getString("text").take(180),
                style = obj.optString("style", "NEON_KINETIC"),
                language = language,
                fontFamily = fontFamily
            )
        }
    }

    suspend fun generateAutoCaptions(
        scriptOrTopic: String,
        durationMs: Long,
        language: String = "English",
        frameBitmap: Bitmap? = null,
        fontFamily: String = "MONTSERRAT"
    ): List<CaptionSegment> {
        val promptContent = content {
            if (frameBitmap != null) {
                image(frameBitmap)
            }
            text(
                "Generate 4 to 8 synchronized video captions in $language for a ${durationMs}ms timeline. " +
                    "Topic or transcript: \"$scriptOrTopic\". " +
                    "Ensure startMs >= 0, endMs <= $durationMs, endMs > startMs, non-overlapping."
            )
        }
        val jsonText = runWithFallback(primaryCaptionModel, fallbackCaptionModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonText.isBlank()) error("AI returned an empty caption response.")
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("captions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val start = obj.optLong("startMs", i * 2000L).coerceIn(0L, durationMs)
            val end = obj.optLong("endMs", start + 2000L).coerceIn(start + 400L, durationMs.coerceAtLeast(start + 400L))
            CaptionSegment(
                captionId = "cap_${UUID.randomUUID().toString().take(8)}",
                startMs = start,
                endMs = end,
                text = obj.getString("text").take(180),
                style = obj.optString("style", "NEON_KINETIC"),
                language = language,
                fontFamily = fontFamily
            )
        }
    }

    suspend fun translateCaptions(
        captions: List<CaptionSegment>,
        targetLanguage: String
    ): List<CaptionSegment> {
        val serialized = captions.joinToString("\n") {
            "[${it.startMs}-${it.endMs}] (${it.style}): ${it.text}"
        }
        val prompt = "Translate every caption below accurately into $targetLanguage while preserving the exact " +
            "startMs, endMs, and style values. Keep captions concise for mobile video readability.\n\n$serialized"

        val jsonText = runWithFallback(primaryCaptionModel, fallbackCaptionModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonText.isBlank()) error("AI returned an empty translation response.")
        val arr = JSONObject(jsonText).getJSONArray("captions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val fallbackOrig = captions.getOrNull(i)
            val start = obj.optLong("startMs", fallbackOrig?.startMs ?: (i * 2000L))
            val end = obj.optLong("endMs", fallbackOrig?.endMs ?: (start + 2000L))
            CaptionSegment(
                captionId = fallbackOrig?.captionId ?: "cap_${UUID.randomUUID().toString().take(8)}",
                startMs = start,
                endMs = end.coerceAtLeast(start + 400L),
                text = obj.getString("text").take(180),
                style = obj.optString("style", fallbackOrig?.style ?: "NEON_KINETIC"),
                language = targetLanguage,
                animation = fallbackOrig?.animation ?: "NONE",
                colorHex = fallbackOrig?.colorHex ?: 0xFFFFFFFFL,
                fontSizeScale = fallbackOrig?.fontSizeScale ?: 1.0,
                posX = fallbackOrig?.posX ?: 0.0,
                posY = fallbackOrig?.posY ?: 0.34,
                fontFamily = fallbackOrig?.fontFamily ?: "MONTSERRAT"
            )
        }
    }

    // --- 3. Structured AI Scene Auto-Cut & Beat Sync Director ---
    private val autoCutSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "One-sentence summary of the edit plan"),
            "recommendedLut" to Schema.enumeration(
                values = StudioCatalog.luts.map { it.id }.take(36),
                description = "Best matching LUT preset ID"
            ),
            "recommendedEffect" to Schema.enumeration(
                values = StudioCatalog.visualEffects.map { it.id }.take(36),
                description = "Best matching visual effect preset ID"
            ),
            "recommendedTransition" to Schema.enumeration(
                values = StudioCatalog.transitions.map { it.id }.take(36),
                description = "Best matching transition preset ID"
            ),
            "beatMarkersMs" to Schema.array(
                items = Schema.integer(),
                description = "Beat hit timestamps in milliseconds"
            ),
            "cuts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Short shot label"),
                        "startMs" to Schema.integer(),
                        "endMs" to Schema.integer(),
                        "speed" to Schema.double(description = "Speed ramp multiplier between 0.25 and 4.0")
                    )
                ),
                description = "3 to 6 dynamic scene cuts covering the timeline"
            )
        )
    )

    private fun autoCutConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = autoCutSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryAutoCutModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", autoCutConfig(ThinkingLevel.LOW))
    }
    private val fallbackAutoCutModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", autoCutConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun generateSceneAutoCut(
        moodOrBrief: String,
        durationMs: Long,
        bpm: Int = 124,
        frameBitmap: Bitmap? = null
    ): AiAutoCutPlan {
        val promptContent = content {
            if (frameBitmap != null) {
                image(frameBitmap)
            }
            text(
                "Create a pro CapCut-style AI Scene Auto-Cut plan for a ${durationMs}ms video at $bpm BPM. " +
                    "Creative brief: \"$moodOrBrief\". Include speed ramps (0.5x slow-mo to 2.5x velocity), " +
                    "beat markers, and best LUT/FX/Transition."
            )
        }
        val jsonText = runWithFallback(primaryAutoCutModel, fallbackAutoCutModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonText.isBlank()) error("AI returned an empty auto-cut plan.")
        val root = JSONObject(jsonText)
        val beatsArr = root.getJSONArray("beatMarkersMs")
        val beats = (0 until beatsArr.length()).map { beatsArr.getLong(it).coerceIn(0L, durationMs) }
        val cutsArr = root.getJSONArray("cuts")
        val cuts = (0 until cutsArr.length()).map { i ->
            val c = cutsArr.getJSONObject(i)
            val s = c.optLong("startMs", 0L).coerceIn(0L, durationMs)
            val e = c.optLong("endMs", s + 2500L).coerceIn(s + 500L, durationMs.coerceAtLeast(s + 500L))
            AiCutSegment(
                label = c.optString("label", "Cut ${i + 1}").take(32),
                startMs = s,
                endMs = e,
                speed = c.optDouble("speed", 1.0).coerceIn(0.25, 4.0)
            )
        }
        return AiAutoCutPlan(
            summary = root.optString("summary", "Dynamic beat-synced edit applied."),
            recommendedLut = root.optString("recommendedLut", "cyberpunk_neon"),
            recommendedEffect = root.optString("recommendedEffect", "neon_glow"),
            recommendedTransition = root.optString("recommendedTransition", "whip_pan"),
            beatMarkersMs = beats,
            cuts = cuts
        )
    }

    // --- 4. AI Auto-Fill Template ---
    private val templateAutoFillSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy project title under 40 chars"),
            "captions" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 punchy kinetic caption lines tailored to the user topic"
            ),
            "lutId" to Schema.enumeration(values = StudioCatalog.luts.map { it.id }.take(36)),
            "effectId" to Schema.enumeration(values = StudioCatalog.visualEffects.map { it.id }.take(36))
        )
    )

    private fun templateFillConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = templateAutoFillSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryTemplateModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", templateFillConfig(ThinkingLevel.LOW))
    }
    private val fallbackTemplateModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", templateFillConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun autoFillTemplate(
        template: ArixoTemplate,
        userTopic: String
    ): TemplateAutoFillResult {
        val prompt = "Auto-fill the Arixocut video template \"${template.title}\" (${template.category}, " +
            "${template.aspectRatio}) for the user's topic: \"$userTopic\". Generate a compelling title, " +
            "3-4 punchy kinetic video captions, and pick the ideal LUT and visual FX."
        val jsonText = runWithFallback(primaryTemplateModel, fallbackTemplateModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        if (jsonText.isBlank()) error("AI returned an empty template auto-fill response.")
        val obj = JSONObject(jsonText)
        val capsArr = obj.getJSONArray("captions")
        val caps = (0 until capsArr.length()).map { capsArr.getString(it) }
        return TemplateAutoFillResult(
            title = obj.optString("title", template.title).take(80),
            captions = caps.ifEmpty { template.sampleCaptions },
            lutId = obj.optString("lutId", template.activeLut),
            effectId = obj.optString("effectId", template.activeEffect)
        )
    }

    // --- 4B. Multimodal AI Subject Masking, Contour Extraction & Motion Tracking ---
    private val subjectMaskSchema = Schema.obj(
        properties = mapOf(
            "subjectLabel" to Schema.string(description = "Short descriptive name of the detected primary subject (2-4 words)"),
            "confidence" to Schema.double(description = "Detection confidence from 0.5 to 0.99"),
            "recommendedFeather" to Schema.double(description = "Recommended edge feather softness from 0.08 to 0.55"),
            "recommendedBgEffect" to Schema.enumeration(
                values = listOf("BG_BOKEH", "BG_NOIR", "BG_CYBER", "BG_DARK", "BG_GOLDEN", "BG_TEAL", "BG_GLITCH", "BG_SPARKLE"),
                description = "Best cinematic isolated background treatment for this scene"
            ),
            "contourPoints" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "x" to Schema.double(description = "Normalized X coordinate 0.0 (left) to 1.0 (right)"),
                        "y" to Schema.double(description = "Normalized Y coordinate 0.0 (top) to 1.0 (bottom)")
                    )
                ),
                description = "Exactly 12 clockwise normalized polygon vertices outlining the main subject silhouette"
            ),
            "trackKeyframes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timeMs" to Schema.integer(description = "Local clip timestamp in milliseconds"),
                        "centerX" to Schema.double(description = "Tracked subject center X (0.1..0.9)"),
                        "centerY" to Schema.double(description = "Tracked subject center Y (0.1..0.9)"),
                        "radiusX" to Schema.double(description = "Tracked subject half-width (0.08..0.46)"),
                        "radiusY" to Schema.double(description = "Tracked subject half-height (0.08..0.46)"),
                        "rotationDeg" to Schema.double(description = "Subject tilt angle in degrees (-35..35)"),
                        "scale" to Schema.double(description = "Relative scale factor (0.7..1.4)")
                    )
                ),
                description = "3 to 5 chronological motion tracking keyframes spanning 0ms to clipDurationMs"
            )
        )
    )

    private fun subjectMaskConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = subjectMaskSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primarySubjectMaskModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", subjectMaskConfig(ThinkingLevel.LOW))
    }
    private val fallbackSubjectMaskModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", subjectMaskConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun detectAndTrackSubjectMask(
        frames: List<Pair<Long, Bitmap>>,
        clipDurationMs: Long,
        targetHint: String = ""
    ): AiSubjectMaskResult {
        if (frames.isEmpty()) error("No video or image frame available to analyze for subject masking.")
        val safeDur = clipDurationMs.coerceAtLeast(500L)
        val promptContent = content {
            frames.take(3).forEach { (timeMs, bmp) ->
                text("Frame at local time ${timeMs}ms:")
                image(bmp)
            }
            val focusPrompt = if (targetHint.isNotBlank()) {
                "Focus specifically on detecting and masking the subject described as: \"${targetHint.trim()}\"."
            } else {
                "Automatically detect the most prominent foreground subject (person, face, landmark, vehicle, or central hero object)."
            }
            text(
                "You are a cinema VFX roto-masking and optical-flow tracking engine. $focusPrompt " +
                    "Analyze the visual frame(s) spanning 0ms to ${safeDur}ms. " +
                    "1) Return 12 clockwise normalized polygon contour points (x, y in 0.0..1.0) tightly tracing the subject's organic silhouette. " +
                    "2) Return 3 to 5 chronological motion tracking keyframes from 0ms to ${safeDur}ms capturing the subject's position (centerX, centerY), half-extents (radiusX, radiusY), rotationDeg, and scale across the clip. " +
                    "3) Recommend an ideal edge feather softness and isolated background effect."
            )
        }

        val jsonText = runWithFallback(primarySubjectMaskModel, fallbackSubjectMaskModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonText.isBlank()) error("AI returned an empty subject mask response.")

        val root = JSONObject(jsonText)
        val label = root.optString("subjectLabel", "Hero Subject").ifBlank { "Hero Subject" }.take(44)
        val confidence = root.optDouble("confidence", 0.92).coerceIn(0.5, 0.99)
        val feather = root.optDouble("recommendedFeather", 0.26).coerceIn(0.05, 0.70)
        val bgEffect = root.optString("recommendedBgEffect", "BG_BOKEH")

        val contourArr = root.optJSONArray("contourPoints")
        val cxList = ArrayList<Double>(12)
        val cyList = ArrayList<Double>(12)
        if (contourArr != null) {
            for (i in 0 until minOf(contourArr.length(), 16)) {
                val pt = contourArr.getJSONObject(i)
                cxList.add(pt.optDouble("x", 0.5).coerceIn(0.02, 0.98))
                cyList.add(pt.optDouble("y", 0.5).coerceIn(0.02, 0.98))
            }
        }

        val trackArr = root.optJSONArray("trackKeyframes")
        val tracks = mutableListOf<SubjectTrackKeyframe>()
        if (trackArr != null) {
            for (i in 0 until minOf(trackArr.length(), 12)) {
                val t = trackArr.getJSONObject(i)
                tracks.add(
                    SubjectTrackKeyframe(
                        timeMs = t.optLong("timeMs", (i * safeDur) / maxOf(1, trackArr.length() - 1)).coerceIn(0L, safeDur),
                        centerX = t.optDouble("centerX", 0.5).coerceIn(0.08, 0.92),
                        centerY = t.optDouble("centerY", 0.5).coerceIn(0.08, 0.92),
                        radiusX = t.optDouble("radiusX", 0.26).coerceIn(0.08, 0.46),
                        radiusY = t.optDouble("radiusY", 0.34).coerceIn(0.08, 0.46),
                        rotationDeg = t.optDouble("rotationDeg", 0.0).coerceIn(-45.0, 45.0),
                        scale = t.optDouble("scale", 1.0).coerceIn(0.55, 1.8)
                    )
                )
            }
        }

        val sortedTracks = tracks.sortedBy { it.timeMs }.ifEmpty {
            val avgX = if (cxList.isNotEmpty()) cxList.average() else 0.5
            val avgY = if (cyList.isNotEmpty()) cyList.average() else 0.5
            listOf(
                SubjectTrackKeyframe(0L, avgX, avgY, 0.26, 0.34, 0.0, 1.0),
                SubjectTrackKeyframe(safeDur, avgX, avgY, 0.26, 0.34, 0.0, 1.0)
            )
        }

        return AiSubjectMaskResult(
            subjectLabel = label,
            confidence = confidence,
            recommendedFeather = feather,
            recommendedBgEffect = bgEffect,
            contourX = cxList,
            contourY = cyList,
            trackKeyframes = sortedTracks
        )
    }

    // --- 5. Runtime AI Image Generation & AI Photo Retouch / Relight / BG Replace ---
    // Uses gemini-nano-banana-2.1 with realistic 60s timeout and strict error propagation (no mock fallback)
    private fun createImageModel(aspectRatio: String): GenerativeModel {
        val mappedRatio = when (aspectRatio) {
            "16:9", "2.39:1" -> AspectRatio.LANDSCAPE_16x9
            "9:16" -> AspectRatio.PORTRAIT_9x16
            "4:5" -> AspectRatio.PORTRAIT_3x4
            else -> AspectRatio.SQUARE_1x1
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(mappedRatio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        return Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
    }

    private val defaultImageEditModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun generateAiVisual(prompt: String, aspectRatio: String = "9:16"): Bitmap {
        val model = createImageModel(aspectRatio)
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(
                "Cinematic 4K film frame for video editor B-roll overlay: $prompt. " +
                    "Dramatic studio lighting, ultra-sharp detail, no watermarks, no text unless requested."
            )
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("The AI model did not return an image. Please refine your prompt.")
        }
    }

    suspend fun enhanceOrEditPhoto(
        inputBitmap: Bitmap,
        mode: AiEnhanceMode,
        customInstruction: String = ""
    ): Bitmap {
        val fullInstruction = buildString {
            append(mode.instruction)
            if (customInstruction.isNotBlank()) {
                append(" Additional user styling: ")
                append(customInstruction.trim())
            }
        }
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = defaultImageEditModel.generateContent(
                content {
                    image(inputBitmap)
                    text(fullInstruction)
                }
            )
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("The AI image model did not return an enhanced image.")
        }
    }

    // --- 6. AI Super-Resolution 4K Video Upscaler (Multimodal Vision Diagnostic + Neural 4K Frame Reconstruction) ---
    private val superResSchema = Schema.obj(
        properties = mapOf(
            "diagnosis" to Schema.string(description = "Concise 1-sentence cinema lab assessment of the clip's sharpness, noise, and 4K restoration strategy"),
            "qualityBefore" to Schema.integer(description = "Estimated raw source frame clarity score from 28 to 82"),
            "qualityAfter" to Schema.integer(description = "Projected 4K neural restored clarity score from 86 to 99"),
            "sharpness" to Schema.double(description = "Optimal neural edge reconstruction strength from 0.35 to 0.95"),
            "detail" to Schema.double(description = "Optimal neural micro-texture synthesis strength from 0.40 to 0.95"),
            "denoise" to Schema.double(description = "Optimal compression deblocking & noise reduction from 0.15 to 0.90"),
            "hdrBoost" to Schema.double(description = "Optimal dynamic range & cinematic contrast lift from 0.20 to 0.85"),
            "recommendedModel" to Schema.enumeration(
                values = listOf("CINEMA_4K", "PORTRAIT_PRO", "LOWLIGHT_DENOISE", "ULTRA_DETAIL", "RESTORE_VHS"),
                description = "Best matching neural super-resolution model for this footage"
            ),
            "detectedArtifacts" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 short artifact tags detected in the source frame (e.g. Soft Edges, Shadow Noise, Compression Block, Low Contrast)"
            )
        )
    )

    private fun superResConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = superResSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primarySuperResModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", superResConfig(ThinkingLevel.LOW))
    }
    private val fallbackSuperResModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", superResConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun analyzeClipForSuperResolution(
        frameBitmap: Bitmap,
        sourceResLabel: String,
        targetRes: String,
        selectedModelId: String
    ): AiSuperResAnalysisResult {
        val promptContent = content {
            image(frameBitmap)
            text(
                "You are a broadcast cinema DI & neural super-resolution engineer. Inspect this video clip frame " +
                    "(native resolution: $sourceResLabel, target upscale: $targetRes, user profile: $selectedModelId). " +
                    "Diagnose optical softness, compression artifacts, ISO grain, and contrast flatness. " +
                    "Return structured neural restoration parameters, before/after clarity scores, detected artifact tags, " +
                    "and a crisp 1-sentence technical diagnosis."
            )
        }
        val jsonText = runWithFallback(primarySuperResModel, fallbackSuperResModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonText.isBlank()) error("AI super-resolution analyzer returned an empty response.")
        val root = JSONObject(jsonText)
        val before = root.optInt("qualityBefore", 58).coerceIn(25, 86)
        val after = root.optInt("qualityAfter", 95).coerceIn((before + 10).coerceAtMost(99), 99)
        val artifactsArr = root.optJSONArray("detectedArtifacts")
        val artifacts = mutableListOf<String>()
        if (artifactsArr != null) {
            for (i in 0 until minOf(artifactsArr.length(), 4)) {
                val tag = artifactsArr.optString(i).trim()
                if (tag.isNotBlank()) artifacts.add(tag.take(26))
            }
        }
        return AiSuperResAnalysisResult(
            diagnosis = root.optString("diagnosis", "Neural 4K edge reconstruction, deblocking, and HDR micro-contrast calibrated.")
                .ifBlank { "Neural 4K edge reconstruction and HDR micro-contrast calibrated." }
                .take(175),
            qualityBefore = before,
            qualityAfter = after,
            sharpness = root.optDouble("sharpness", 0.72).coerceIn(0.20, 1.0),
            detail = root.optDouble("detail", 0.78).coerceIn(0.20, 1.0),
            denoise = root.optDouble("denoise", 0.44).coerceIn(0.05, 1.0),
            hdrBoost = root.optDouble("hdrBoost", 0.48).coerceIn(0.10, 1.0),
            recommendedModel = root.optString("recommendedModel", selectedModelId),
            detectedArtifacts = artifacts.ifEmpty { listOf("Soft Edges", "Compression Haze", "Low Micro-Contrast") }
        )
    }

    private fun createNeuralUpscaleImageModel(targetRes: String, aspectRatio: String): GenerativeModel {
        val mappedRatio = when (aspectRatio) {
            "16:9", "2.39:1" -> AspectRatio.LANDSCAPE_16x9
            "9:16" -> AspectRatio.PORTRAIT_9x16
            "4:5" -> AspectRatio.PORTRAIT_3x4
            else -> AspectRatio.SQUARE_1x1
        }
        val targetSize = when (targetRes.uppercase()) {
            "4K", "8K" -> ImageSize.SIZE_2K // Crisp 2K high-resolution neural frame synthesis within mobile memory & 60s timeout
            "2K" -> ImageSize.SIZE_2K
            else -> ImageSize.SIZE_1K
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(mappedRatio)
                .setImageSize(targetSize)
                .build()
        }
        return Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
    }

    suspend fun reconstructNeural4KFrame(
        inputBitmap: Bitmap,
        targetRes: String,
        modelDirective: String,
        sharpness: Double,
        detail: Double,
        denoise: Double,
        hdrBoost: Double,
        aspectRatio: String
    ): Bitmap {
        val sharpPct = (sharpness * 100).toInt()
        val detailPct = (detail * 100).toInt()
        val denoisePct = (denoise * 100).toInt()
        val hdrPct = (hdrBoost * 100).toInt()

        val prompt = "$modelDirective " +
            "Upscale and neural-restore this exact video frame to crisp $targetRes cinematic mastering quality. " +
            "Strictly preserve the exact subject, faces, framing, objects, colors, and camera composition—do NOT add or remove objects. " +
            "Calibration: edge sharpness $sharpPct%, micro-texture detail $detailPct%, de-noise & de-blocking $denoisePct%, " +
            "HDR dynamic clarity $hdrPct%. Produce clean, razor-sharp 4K cinema film clarity with zero artifacts."

        val model = createNeuralUpscaleImageModel(targetRes, aspectRatio)
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(
                content {
                    image(inputBitmap)
                    text(prompt)
                }
            )
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("The neural super-resolution model did not return a reconstructed frame.")
        }
    }

    // --- 7. AI Green Screen (Chroma Key) Auto-Calibration, Spill Suppression & Virtual Studio Backdrop ---
    private val chromaKeySchema = Schema.obj(
        properties = mapOf(
            "keyColorHex" to Schema.string(description = "6-digit RGB hex color of the dominant screen/background to key out, e.g. #00D856 or #0057FF"),
            "screenType" to Schema.enumeration(
                values = listOf("GREEN_SCREEN", "BLUE_SCREEN", "STUDIO_WALL", "NATURAL_BG"),
                description = "Detected background type"
            ),
            "similarity" to Schema.double(description = "Recommended YCbCr chroma similarity threshold from 0.18 to 0.72"),
            "smoothness" to Schema.double(description = "Recommended matte smoothness feather ramp from 0.08 to 0.42"),
            "spillSuppression" to Schema.double(description = "Recommended green/blue spill suppression strength from 0.35 to 0.95"),
            "edgeChoke" to Schema.double(description = "Recommended matte edge choke from 0.0 to 0.35 to eliminate colored fringe"),
            "edgeFeather" to Schema.double(description = "Recommended optical edge feather from 0.10 to 0.55"),
            "recommendedBgPrompt" to Schema.string(description = "Short vivid 6-to-12 word virtual studio background prompt matching this subject's lighting"),
            "diagnosis" to Schema.string(description = "Concise 1-sentence VFX compositor assessment of screen uniformity, edge hair detail, and spill")
        )
    )

    private fun chromaKeyConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = chromaKeySchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryChromaKeyModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", chromaKeyConfig(ThinkingLevel.LOW))
    }
    private val fallbackChromaKeyModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", chromaKeyConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun analyzeChromaKeyFrame(frameBitmap: Bitmap): AiChromaKeyAnalysisResult {
        val promptContent = content {
            image(frameBitmap)
            text(
                "You are a senior Hollywood VFX compositing & Delta Keyer engineer. Inspect this video frame for " +
                    "green screen / blue screen / chroma key background removal. Identify the dominant backdrop hex color " +
                    "to key out, estimate green/blue bounce light spill on skin/hair/shoulders, and calibrate optimal " +
                    "similarity, smoothness, spillSuppression, edgeChoke, and edgeFeather values. Also suggest a " +
                    "matching virtual studio replacement background prompt."
            )
        }
        val jsonText = runWithFallback(primaryChromaKeyModel, fallbackChromaKeyModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonText.isBlank()) error("AI Chroma Key analyzer returned an empty response.")
        val root = JSONObject(jsonText)
        val rawHex = root.optString("keyColorHex", "#00D856").trim().removePrefix("#")
        val parsedHex = try {
            val rgb = rawHex.take(6).toLong(16)
            0xFF000000L or rgb
        } catch (_: Exception) {
            0xFF00D856L
        }
        return AiChromaKeyAnalysisResult(
            keyColorHex = parsedHex,
            screenType = root.optString("screenType", "GREEN_SCREEN"),
            similarity = root.optDouble("similarity", 0.44).coerceIn(0.10, 0.85),
            smoothness = root.optDouble("smoothness", 0.22).coerceIn(0.04, 0.55),
            spillSuppression = root.optDouble("spillSuppression", 0.78).coerceIn(0.15, 1.0),
            edgeChoke = root.optDouble("edgeChoke", 0.16).coerceIn(-0.35, 0.45),
            edgeFeather = root.optDouble("edgeFeather", 0.24).coerceIn(0.05, 0.85),
            recommendedBgPrompt = root.optString("recommendedBgPrompt", "Neon Tokyo cyberpunk rooftop skyline at night with cinematic bokeh")
                .ifBlank { "Modern broadcast cinema studio with warm rim lighting" }
                .take(120),
            diagnosis = root.optString("diagnosis", "Screen key color calibrated with balanced despill and clean hair edge choke.")
                .ifBlank { "Chroma key color, spill suppression, and edge correction calibrated." }
                .take(175)
        )
    }

    suspend fun generateVirtualStudioBackdrop(
        prompt: String,
        aspectRatio: String = "9:16"
    ): Bitmap {
        val model = createImageModel(aspectRatio)
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(
                "Photorealistic virtual film studio replacement background plate ONLY (no foreground people): $prompt. " +
                    "Shallow depth of field cinema lens bokeh, balanced studio key lighting, ultra-sharp 4K clean plate, no text."
            )
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("The AI backdrop generator did not return an image.")
        }
    }

    suspend fun neuralRemoveAndReplaceBackground(
        inputBitmap: Bitmap,
        backdropPrompt: String,
        spillSuppression: Double,
        aspectRatio: String = "9:16"
    ): Bitmap {
        val spillPct = (spillSuppression * 100).toInt()
        val model = createImageModel(aspectRatio)
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(
                content {
                    image(inputBitmap)
                    text(
                        "Cinema VFX AI green-screen background removal and studio replacement: " +
                            "Cleanly extract the exact foreground subject (preserving identical face, pose, clothing, and fine hair edges) " +
                            "with $spillPct% green/blue color spill suppression and zero edge halos. " +
                            "Composite the subject seamlessly with realistic rim-light matching into this replacement background: " +
                            "$backdropPrompt."
                    )
                }
            )
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("The AI neural chroma compositor did not return a composited image.")
        }
    }

    // --- 8. Multi-Turn Gemini Chatbot (Persistent History + Role Personas + Fast/Pro Model Switch) ---
    fun streamMultiTurnChat(
        historyPairs: List<Pair<String, String>>, // ("user" or "model", text)
        userMessage: String,
        personaSystemPrompt: String,
        useFastModel: Boolean = false
    ): Flow<String> = flow {
        val primaryName = if (useFastModel) "gemini-3.5-flash-lite" else "gemini-4-hydrogen"
        val primaryLevel = if (useFastModel) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val primary = Firebase.ai.generativeModel(
            modelName = primaryName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = primaryLevel }
            },
            systemInstruction = content { text(personaSystemPrompt) }
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content { text(personaSystemPrompt) }
        )
        val sdkHistory = historyPairs.map { (role, text) ->
            content(role) { text(text) }
        }
        val accumulated = StringBuilder()
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primary.startChat(history = sdkHistory)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (accumulated.isEmpty()) {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val chat = fallback.startChat(history = sdkHistory)
                    chat.sendMessageStream(userMessage).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            emit(accumulated.toString())
                        }
                    }
                }
            } else throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (accumulated.isEmpty() && isTransientFailure(e)) {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val chat = fallback.startChat(history = sdkHistory)
                    chat.sendMessageStream(userMessage).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            emit(accumulated.toString())
                        }
                    }
                }
            } else throw e
        }
    }

    // --- 9. Deep Creative Production Research Brief (Streaming Multi-Angle Cinema Synthesis) ---
    private fun createResearchModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "You are Arixocut's Deep Creative Research Specialist. Produce thorough, structured, " +
                        "production-ready video research briefs covering: 1) Executive Creative Thesis, " +
                        "2) Viral Pacing & Hook Architecture (with exact timestamps), 3) Visual, Lighting & Color LUT Direction, " +
                        "4) VFX / Chroma Key & Sound Design Notes, and 5) Actionable Shot List Checklist."
                )
            }
        )

    private val primaryResearchModel by lazy {
        createResearchModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackResearchModel by lazy {
        createResearchModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    fun streamDeepCreativeResearch(topic: String): Flow<String> = flow {
        val prompt = "Conduct a deep creative production & visual trend research brief for a mobile cinema creator " +
            "making a high-retention video about: \"$topic\". Provide concrete pacing metrics, color/VFX recipes, " +
            "camera setups, audio BPM targets, and a step-by-step shot blueprint."
        val accumulated = StringBuilder()
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryResearchModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (accumulated.isEmpty()) {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    fallbackResearchModel.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            emit(accumulated.toString())
                        }
                    }
                }
            } else throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (accumulated.isEmpty() && isTransientFailure(e)) {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    fallbackResearchModel.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            emit(accumulated.toString())
                        }
                    }
                }
            } else throw e
        }
    }

    // --- 10. AI Voice Changer Director (Multimodal Audio/Scene Analysis + Natural-Language Voice Profile Synthesis) ---
    private val voiceProfileSchema = Schema.obj(
        properties = mapOf(
            "diagnosis" to Schema.string(description = "Concise 1-sentence sound designer assessment explaining the chosen vocal tone, pitch shift, and cinematic acoustics"),
            "voiceStyleBadge" to Schema.string(description = "Short 2-4 word vocal character badge (e.g. IMAX Baritone Hall, Cyber Android Synth, Smoky Noir Radio)"),
            "recommendedPresetId" to Schema.enumeration(
                values = listOf(
                    "CINEMA_TRAILER", "DEEP_NARRATOR", "CYBER_ROBOT", "MECH_TITAN",
                    "RADIO_COMMS", "PHANTOM_GHOST", "NOIR_DETECTIVE", "HYPER_CHIPMUNK",
                    "ALIEN_OVERLORD", "STADIUM_EPIC", "CUSTOM_AI"
                ),
                description = "Closest matching studio voice preset ID"
            ),
            "pitchSemitones" to Schema.double(description = "Vocal pitch shift in semitones from -12.0 (deep colossal bass) to +12.0 (high chipmunk)"),
            "formantShift" to Schema.double(description = "Vocal tract depth / timbre tilt from -1.0 (deep chest resonance) to +1.0 (bright high formant)"),
            "robotMod" to Schema.double(description = "Metallic ring-modulation robotics intensity from 0.0 (natural human) to 1.0 (heavy android/robot)"),
            "reverbMix" to Schema.double(description = "Cinema hall / cathedral reverb wet mix from 0.0 (dry booth) to 1.0 (cavernous hall)"),
            "bassBoost" to Schema.double(description = "Sub-bass trailer chest resonance boost from 0.0 to 1.0"),
            "clarityDrive" to Schema.double(description = "Vocal compression, grit, and presence drive from 0.0 to 1.0"),
            "echoMix" to Schema.double(description = "Slapback arena / phantom echo mix from 0.0 to 1.0")
        )
    )

    private fun voiceDirectorConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = voiceProfileSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryVoiceDirectorModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", voiceDirectorConfig(ThinkingLevel.LOW))
    }

    private val fallbackVoiceDirectorModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", voiceDirectorConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun analyzeClipForVoiceDesign(
        audioWavBytes: ByteArray?,
        frameBitmap: Bitmap?,
        customPrompt: String = ""
    ): AiVoiceProfileResult {
        val promptContent = content {
            if (audioWavBytes != null && audioWavBytes.isNotEmpty()) {
                inlineData(audioWavBytes, "audio/wav")
            }
            if (frameBitmap != null) {
                image(frameBitmap)
            }
            val directive = if (customPrompt.isNotBlank()) {
                "You are a Hollywood ADR & Voice Modulation Sound Designer. Design exact DSP voice changer " +
                    "parameters to transform a speaker's voice into this requested character/style: \"$customPrompt\". " +
                    "Set recommendedPresetId to the closest matching preset (or CUSTOM_AI for bespoke voices), and dial " +
                    "precise pitchSemitones (-12..+12), formantShift (-1..+1), robotMod (0..1), reverbMix (0..1), " +
                    "bassBoost (0..1), clarityDrive (0..1), and echoMix (0..1)."
            } else {
                "You are a Hollywood Trailer & Cinema Voice Designer. Analyze the attached vocal audio and/or " +
                    "video scene atmosphere. Recommend the most impactful cinematic voice changer preset and exact " +
                    "pitch/formant/robot/reverb/sub-bass/clarity/echo DSP parameters to elevate this clip to cinema quality."
            }
            text(directive)
        }

        val jsonText = runWithFallback(primaryVoiceDirectorModel, fallbackVoiceDirectorModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        if (jsonText.isBlank()) {
            error("Gemini Voice Director returned an empty response.")
        }

        val obj = JSONObject(jsonText)
        return AiVoiceProfileResult(
            diagnosis = obj.optString("diagnosis", "Calibrated cinematic voice profile for studio clarity and depth.")
                .take(180),
            voiceStyleBadge = obj.optString("voiceStyleBadge", "Cinema Voice Profile").take(36),
            recommendedPresetId = obj.optString("recommendedPresetId", "CINEMA_TRAILER"),
            pitchSemitones = obj.optDouble("pitchSemitones", -4.0).coerceIn(-12.0, 12.0),
            formantShift = obj.optDouble("formantShift", -0.3).coerceIn(-1.0, 1.0),
            robotMod = obj.optDouble("robotMod", 0.0).coerceIn(0.0, 1.0),
            reverbMix = obj.optDouble("reverbMix", 0.3).coerceIn(0.0, 1.0),
            bassBoost = obj.optDouble("bassBoost", 0.65).coerceIn(0.0, 1.0),
            clarityDrive = obj.optDouble("clarityDrive", 0.55).coerceIn(0.0, 1.0),
            echoMix = obj.optDouble("echoMix", 0.15).coerceIn(0.0, 1.0)
        )
    }

    // --- 11. AI Multi-Frame Object Motion Tracking (Pin Text, Stickers & Masks) ---
    private val motionTrackSchema = Schema.obj(
        properties = mapOf(
            "targetLabel" to Schema.string(description = "Short 1-3 word semantic name of the tracked object at the anchor reticle (e.g. Runner, Sports Car, Lead Singer, Coffee Cup)"),
            "diagnosis" to Schema.string(description = "Concise 1-sentence VFX motion tracking assessment describing movement direction, speed, scale drift, and lock stability"),
            "motionSummary" to Schema.string(description = "Short 2-4 word movement badge (e.g. Left-to-Right Pan, Zoom Approach, Arc Orbit, Stable Hover)"),
            "keyframes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "progress" to Schema.double(description = "Normalized clip timeline position from 0.0 to 1.0"),
                        "x" to Schema.double(description = "Tracked object horizontal center normalized 0.05 to 0.95"),
                        "y" to Schema.double(description = "Tracked object vertical center normalized 0.05 to 0.95"),
                        "boxW" to Schema.double(description = "Tracked bounding box width normalized 0.10 to 0.72"),
                        "boxH" to Schema.double(description = "Tracked bounding box height normalized 0.10 to 0.75"),
                        "scale" to Schema.double(description = "Relative scale factor vs frame 0 from 0.55 to 1.85"),
                        "rotationDeg" to Schema.double(description = "Object tilt/rotation in degrees from -45.0 to 45.0"),
                        "confidence" to Schema.double(description = "Tracking confidence from 0.50 to 1.0")
                    )
                ),
                description = "Chronological tracked bounding-box keyframes spanning progress 0.0 to 1.0"
            )
        )
    )

    private fun motionTrackConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = motionTrackSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryMotionTrackModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", motionTrackConfig(ThinkingLevel.LOW))
    }
    private val fallbackMotionTrackModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", motionTrackConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun analyzeMultiFrameMotionTrack(
        frames: List<Pair<Long, Bitmap>>,
        durationMs: Long,
        anchorX: Double,
        anchorY: Double,
        boxW: Double,
        boxH: Double,
        targetHint: String = ""
    ): AiMotionTrackResult {
        val safeDur = durationMs.coerceAtLeast(1000L)
        val sampled = frames.take(6)
        val anchorPctX = (anchorX * 100).toInt()
        val anchorPctY = (anchorY * 100).toInt()
        val hintClause = if (targetHint.isNotBlank()) {
            "The creator specifically wants to track: \"${targetHint.trim()}\"."
        } else {
            "Identify the most prominent moving object or focal subject located near normalized coordinates ($anchorPctX%, $anchorPctY%) in the first frame."
        }

        val promptContent = content {
            sampled.forEachIndexed { idx, (tMs, bmp) ->
                val pct = ((tMs.toDouble() / safeDur) * 100).toInt().coerceIn(0, 100)
                text("Frame ${idx + 1}/${sampled.size} at ${pct}% (${tMs}ms):")
                image(bmp)
            }
            text(
                "You are a senior Hollywood VFX Matchmover & Planar Motion Tracker. $hintClause " +
                    "Initial reticle box at frame 1 is centered at x=${"%.2f".format(anchorX)}, y=${"%.2f".format(anchorY)}, " +
                    "boxW=${"%.2f".format(boxW)}, boxH=${"%.2f".format(boxH)}. " +
                    "Track that exact same object accurately across every frame from progress=0.0 to progress=1.0 " +
                    "(return 6 to 8 chronological keyframes spanning 0.0..1.0 so attached text, stickers, and masks stay glued smoothly). " +
                    "If only 1 frame is provided, identify the object at the reticle and estimate a natural subtle cinematic camera/object track path."
            )
        }

        val jsonText = runWithFallback(primaryMotionTrackModel, fallbackMotionTrackModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonText.isBlank()) {
            error("Gemini Vision motion tracker returned an empty response.")
        }

        val root = JSONObject(jsonText)
        val targetLabel = root.optString("targetLabel", targetHint.ifBlank { "Tracked Subject" })
            .trim()
            .ifBlank { "Tracked Subject" }
            .take(40)
        val diagnosis = root.optString("diagnosis", "AI Vision locked onto $targetLabel with smooth multi-frame tracking.")
            .trim()
            .ifBlank { "AI Vision locked onto $targetLabel with smooth multi-frame tracking." }
            .take(180)
        val motionSummary = root.optString("motionSummary", "Smooth Track Lock").trim().take(36)

        val arr = root.optJSONArray("keyframes")
        val parsedPoints = mutableListOf<MotionTrackKeyframe>()
        if (arr != null && arr.length() > 0) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val defaultProg = if (arr.length() > 1) i.toDouble() / (arr.length() - 1) else 0.0
                val prog = item.optDouble("progress", defaultProg).coerceIn(0.0, 1.0)
                parsedPoints.add(
                    MotionTrackKeyframe(
                        timeMs = (safeDur * prog).toLong(),
                        x = item.optDouble("x", anchorX).coerceIn(0.05, 0.95),
                        y = item.optDouble("y", anchorY).coerceIn(0.05, 0.95),
                        boxW = item.optDouble("boxW", boxW).coerceIn(0.08, 0.80),
                        boxH = item.optDouble("boxH", boxH).coerceIn(0.08, 0.80),
                        scale = item.optDouble("scale", 1.0).coerceIn(0.45, 2.2),
                        rotationDeg = item.optDouble("rotationDeg", 0.0).coerceIn(-60.0, 60.0),
                        confidence = item.optDouble("confidence", 0.93).coerceIn(0.4, 1.0)
                    )
                )
            }
        }

        val sorted = parsedPoints.sortedBy { it.timeMs }.ifEmpty {
            listOf(
                MotionTrackKeyframe(0L, anchorX, anchorY, boxW, boxH, 1.0, 0.0, 0.92),
                MotionTrackKeyframe(safeDur, anchorX, anchorY, boxW, boxH, 1.0, 0.0, 0.92)
            )
        }

        return AiMotionTrackResult(
            targetLabel = targetLabel,
            diagnosis = diagnosis,
            motionSummary = motionSummary,
            keyframes = sorted
        )
    }

    // --- 12. AI Gyroscope Video Stabilization & Rolling Shutter Correction Analyzer ---
    private val stabilizeSchema = Schema.obj(
        properties = mapOf(
            "diagnosis" to Schema.string(description = "Concise 1-sentence cinema camera engineer diagnosis of handheld shake, horizon tilt, and CMOS rolling-shutter jello skew"),
            "cameraMotionType" to Schema.string(description = "Short 2-3 word camera movement classification (e.g. Handheld Walk, Action Run, Micro Jitter, Vehicle Pan, Static Handheld)"),
            "rollingShutterRisk" to Schema.enumeration(
                values = listOf("LOW", "MODERATE", "HIGH", "SEVERE"),
                description = "Detected rolling shutter jello/slant severity on vertical edges"
            ),
            "shakeBefore" to Schema.integer(description = "Measured raw handheld instability index from 20 (mild) to 95 (very shaky)"),
            "smoothnessAfter" to Schema.integer(description = "Projected gimbal smoothness score after correction from 82 to 99"),
            "recommendedProfile" to Schema.enumeration(
                values = listOf("CINEMA_GIMBAL", "MINIMAL_CROP", "LOCKED_TRIPOD", "ACTION_FPV", "HANDHELD_SOFT", "CUSTOM_AI"),
                description = "Best matching stabilization profile for this footage"
            ),
            "strength" to Schema.double(description = "Recommended gyro smoothing strength from 0.35 to 0.98"),
            "rollingShutter" to Schema.double(description = "Recommended CMOS rolling-shutter skew correction strength from 0.25 to 0.96"),
            "shutterReadoutMs" to Schema.double(description = "Estimated CMOS sensor readout time in milliseconds from 8.0 to 28.0"),
            "horizonOffsetDeg" to Schema.double(description = "Detected horizon tilt correction angle in degrees from -10.0 to +10.0"),
            "cropMargin" to Schema.double(description = "Optimal safe-border dynamic crop margin from 0.05 to 0.24"),
            "horizonLock" to Schema.boolean(description = "Whether 3-axis horizon leveling should be locked on")
        )
    )

    private fun stabilizeConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = stabilizeSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryStabilizeModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", stabilizeConfig(ThinkingLevel.LOW))
    }
    private val fallbackStabilizeModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", stabilizeConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun analyzeMultiFrameStabilization(
        frames: List<Pair<Long, Bitmap>>,
        opticalShakeScore: Int,
        opticalSkewDeg: Double
    ): AiStabilizeAnalysisResult {
        val sampled = frames.take(4)
        val promptContent = content {
            sampled.forEachIndexed { idx, (tMs, bmp) ->
                text("Frame ${idx + 1}/${sampled.size} at ${tMs}ms:")
                image(bmp)
            }
            text(
                "You are a senior Hollywood Steadicam & Optical-Flow Gyro Stabilization Engineer. " +
                    "Inspect these sequential frames from a handheld video clip. Local 3-band optical flow measured " +
                    "shake index=$opticalShakeScore/100 and top-to-bottom scanline skew=${"%.1f".format(opticalSkewDeg)} deg. " +
                    "Evaluate horizon slant, vertical architecture/subject rolling-shutter jello distortion, and handheld vibration. " +
                    "Calibrate optimal stabilization strength, rollingShutter correction, shutterReadoutMs, horizonOffsetDeg, " +
                    "cropMargin, and horizonLock so the footage plays back like a rock-steady 3-axis cinema gimbal."
            )
        }

        val jsonText = runWithFallback(primaryStabilizeModel, fallbackStabilizeModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonText.isBlank()) {
            error("Gemini Vision stabilizer analyzer returned an empty response.")
        }

        val root = JSONObject(jsonText)
        val before = root.optInt("shakeBefore", opticalShakeScore).coerceIn(18, 96)
        val after = root.optInt("smoothnessAfter", 94).coerceIn(80, 99)
        return AiStabilizeAnalysisResult(
            diagnosis = root.optString(
                "diagnosis",
                "Calibrated 3-axis gyro damping, horizon lock, and CMOS rolling-shutter skew compensation."
            ).trim().take(180),
            cameraMotionType = root.optString("cameraMotionType", "Handheld Motion").trim().take(28),
            rollingShutterRisk = root.optString("rollingShutterRisk", "MODERATE").uppercase(),
            shakeBefore = before,
            smoothnessAfter = after,
            recommendedProfile = root.optString("recommendedProfile", "CINEMA_GIMBAL"),
            strength = root.optDouble("strength", 0.78).coerceIn(0.25, 1.0),
            rollingShutter = root.optDouble("rollingShutter", 0.70).coerceIn(0.15, 1.0),
            shutterReadoutMs = root.optDouble("shutterReadoutMs", 16.5).coerceIn(6.0, 32.0),
            horizonOffsetDeg = root.optDouble("horizonOffsetDeg", 0.0).coerceIn(-12.0, 12.0),
            cropMargin = root.optDouble("cropMargin", 0.12).coerceIn(0.04, 0.26),
            horizonLock = root.optBoolean("horizonLock", true)
        )
    }

    // --- 13. AI Scene Cut Detection & Shot Labeling Verifier ---
    private val sceneCutSchema = Schema.obj(
        properties = mapOf(
            "diagnosis" to Schema.string(description = "Concise 1-sentence editorial summary of detected camera cuts, shot transitions, and visual rhythm"),
            "pacingSummary" to Schema.string(description = "Short 2-3 word pacing badge (e.g. Fast Montage, Steady Narrative, Action Sequence, Interview Cuts, Slow Cinema)"),
            "cuts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timeMs" to Schema.integer(description = "Cut timestamp in milliseconds within the clip"),
                        "cutType" to Schema.enumeration(
                            values = listOf("HARD_CUT", "ANGLE_CHANGE", "MOTION_CUT", "DISSOLVE"),
                            description = "Type of camera or scene transition"
                        ),
                        "shotLabel" to Schema.string(description = "Short 2-3 word semantic shot label (e.g. Wide Establishing, Close-Up Action, Overhead Reveal, Reaction Shot, B-Roll Detail)"),
                        "confidence" to Schema.double(description = "Confidence score from 0.50 to 0.99"),
                        "isTrueCut" to Schema.boolean(description = "True if this is a genuine camera cut or distinct shot boundary, false if it is just camera shake or lighting flicker")
                    )
                ),
                description = "Verified and labeled camera cut timestamps sorted chronologically"
            )
        )
    )

    private fun sceneCutConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sceneCutSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primarySceneCutModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", sceneCutConfig(ThinkingLevel.LOW))
    }
    private val fallbackSceneCutModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", sceneCutConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun verifyAndLabelSceneCuts(
        sampledFrames: List<Pair<Long, Bitmap>>,
        clipDurationMs: Long,
        candidateCutMs: List<Long>,
        sensitivity: Float
    ): AiSceneCutVerifyResult {
        val safeDur = clipDurationMs.coerceAtLeast(1000L)
        val framesToSend = sampledFrames.take(6)
        val candidatesText = if (candidateCutMs.isEmpty()) {
            "none detected optically"
        } else {
            candidateCutMs.joinToString(", ") { "${it}ms" }
        }

        val promptContent = content {
            framesToSend.forEachIndexed { idx, (tMs, bmp) ->
                text("Clip keyframe ${idx + 1}/${framesToSend.size} at ${tMs}ms:")
                image(bmp)
            }
            text(
                "You are an expert film editor & AI Scene Cut Detection engine. " +
                    "Analyze these chronological frames from a ${safeDur}ms video clip (sensitivity=${(sensitivity * 100).toInt()}%). " +
                    "Optical histogram/structure scanning proposed candidate camera cuts at: [$candidatesText]. " +
                    "Verify which candidate timestamps represent true camera cuts, angle changes, scene switches, or distinct narrative beats " +
                    "(reject false positives caused only by brief motion blur or exposure flicker by setting isTrueCut=false). " +
                    "If optical candidates are empty or missed an obvious scene change visible between keyframes, propose the exact cut timeMs. " +
                    "Give every cut a crisp cinematic 2-3 word shotLabel describing the incoming shot (e.g. 'Wide Street', 'Close-Up Subject', 'Reverse Angle', 'Action Pan'). " +
                    "Keep all timeMs strictly inside 400..${(safeDur - 400L).coerceAtLeast(400L)}."
            )
        }

        val jsonText = runWithFallback(primarySceneCutModel, fallbackSceneCutModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonText.isBlank()) {
            error("Gemini Vision scene cut detector returned an empty response.")
        }

        val root = JSONObject(jsonText)
        val diagnosis = root.optString(
            "diagnosis",
            "Verified camera cut boundaries and labeled individual shots across the clip."
        ).trim().take(190)
        val pacingSummary = root.optString("pacingSummary", "Dynamic Cuts").trim().take(28)

        val refined = mutableListOf<AiRefinedSceneCut>()
        val arr = root.optJSONArray("cuts")
        if (arr != null) {
            val minBound = 350L
            val maxBound = (safeDur - 350L).coerceAtLeast(minBound)
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val tMs = item.optLong("timeMs", -1L)
                if (tMs !in minBound..maxBound) continue
                val rawType = item.optString("cutType", "HARD_CUT").uppercase()
                val cutType = if (rawType in setOf("HARD_CUT", "ANGLE_CHANGE", "MOTION_CUT", "DISSOLVE")) {
                    rawType
                } else {
                    "HARD_CUT"
                }
                val shotLabel = item.optString("shotLabel", "Shot ${i + 2}").trim().take(26).ifBlank { "Shot ${i + 2}" }
                val confidence = item.optDouble("confidence", 0.88).toFloat().coerceIn(0.45f, 0.99f)
                val isTrueCut = item.optBoolean("isTrueCut", true)
                refined.add(
                    AiRefinedSceneCut(
                        localTimeMs = tMs,
                        cutType = cutType,
                        shotLabel = shotLabel,
                        confidence = confidence,
                        isTrueCut = isTrueCut
                    )
                )
            }
        }

        return AiSceneCutVerifyResult(
            diagnosis = diagnosis,
            pacingSummary = pacingSummary,
            refinedCuts = refined.sortedBy { it.localTimeMs }
        )
    }

    // --- 14. AI Auto-Reframe Multi-Frame Subject Detector & Social Aspect Framing ---
    private val autoReframeSchema = Schema.obj(
        properties = mapOf(
            "subjectLabel" to Schema.string(description = "Short 2-3 word label of the primary detected subject (e.g. 'Presenter Face', 'Skater', 'Sports Car', 'Dancer', 'Product Box')"),
            "diagnosis" to Schema.string(description = "Concise 1-sentence cinematography summary of subject movement and how auto-reframe keeps them centered in the target aspect ratio"),
            "framingTip" to Schema.string(description = "Short 3-6 word composition badge (e.g. 'Eye-Line Locked 9:16', 'Dynamic Horizontal Pan', 'Center Hero Lock')"),
            "recommendedMotionMode" to Schema.enumeration(
                values = listOf("SMOOTH_FOLLOW", "FAST_ACTION", "CENTER_LOCK", "RULE_OF_THIRDS"),
                description = "Optimal tracking behavior for this footage"
            ),
            "recommendedZoomBoost" to Schema.double(description = "Recommended framing fill zoom between 1.04 and 1.48 to smoothly pan without black borders"),
            "keyframes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timeMs" to Schema.integer(description = "Timestamp in milliseconds within the clip"),
                        "subjectX" to Schema.double(description = "Normalized horizontal center X of the primary subject from 0.08 (far left) to 0.92 (far right)"),
                        "subjectY" to Schema.double(description = "Normalized vertical center Y of the primary subject (prefer eye/head/torso center) from 0.10 (top) to 0.90 (bottom)"),
                        "subjectW" to Schema.double(description = "Normalized bounding box width of subject from 0.12 to 0.85"),
                        "subjectH" to Schema.double(description = "Normalized bounding box height of subject from 0.14 to 0.88"),
                        "zoom" to Schema.double(description = "Recommended zoom scale at this moment from 1.02 to 1.55"),
                        "confidence" to Schema.double(description = "Subject lock confidence from 0.55 to 0.99")
                    )
                ),
                description = "Chronological subject coordinates matching the sampled frames"
            )
        )
    )

    private fun autoReframeConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = autoReframeSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryAutoReframeModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", autoReframeConfig(ThinkingLevel.LOW))
    }
    private val fallbackAutoReframeModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", autoReframeConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun analyzeAutoReframeSubjects(
        sampledFrames: List<Pair<Long, Bitmap>>,
        clipDurationMs: Long,
        platformName: String,
        targetAspectRatio: String,
        motionModeHint: String
    ): AiAutoReframeResult {
        val safeDur = clipDurationMs.coerceAtLeast(1000L)
        val framesToSend = sampledFrames.take(6)

        val promptContent = content {
            framesToSend.forEachIndexed { idx, (tMs, bmp) ->
                text("Frame ${idx + 1}/${framesToSend.size} at ${tMs}ms:")
                image(bmp)
            }
            text(
                "You are a senior social-media cinematographer & AI Auto-Reframe tracking engine. " +
                    "We are reframing this ${safeDur}ms clip for $platformName ($targetAspectRatio aspect ratio, mode hint=$motionModeHint). " +
                    "Detect the primary human speaker, face, actor, vehicle, animal, or focal hero object in each frame and return its exact normalized " +
                    "center (subjectX, subjectY in 0.08..0.92) and bounding box (subjectW, subjectH) at each frame's timeMs so the virtual camera " +
                    "pans smoothly to keep the subject dead-center (or eyes on the upper third for portraits) when cropping to $targetAspectRatio. " +
                    "Always emit at least 2 chronological keyframes spanning 0ms to ${safeDur}ms."
            )
        }

        val jsonText = runWithFallback(primaryAutoReframeModel, fallbackAutoReframeModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonText.isBlank()) {
            error("Gemini Vision auto-reframe detector returned an empty response.")
        }

        val root = JSONObject(jsonText)
        val subjectLabel = root.optString("subjectLabel", "Primary Subject").trim().take(36).ifBlank { "Primary Subject" }
        val diagnosis = root.optString(
            "diagnosis",
            "Detected primary subject and locked dynamic pan/zoom framing for $platformName ($targetAspectRatio)."
        ).trim().take(180)
        val framingTip = root.optString("framingTip", "Subject Locked · $targetAspectRatio").trim().take(34)
        val rawMode = root.optString("recommendedMotionMode", motionModeHint).uppercase()
        val motionMode = if (rawMode in setOf("SMOOTH_FOLLOW", "FAST_ACTION", "CENTER_LOCK", "RULE_OF_THIRDS")) {
            rawMode
        } else {
            "SMOOTH_FOLLOW"
        }
        val zoomBoost = root.optDouble("recommendedZoomBoost", 1.12).coerceIn(1.02, 1.55)

        val kfs = mutableListOf<AutoReframeKeyframe>()
        val arr = root.optJSONArray("keyframes")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                kfs.add(
                    AutoReframeKeyframe(
                        timeMs = item.optLong("timeMs", (safeDur * i) / arr.length().coerceAtLeast(1)).coerceIn(0L, safeDur),
                        subjectX = item.optDouble("subjectX", 0.50).coerceIn(0.08, 0.92),
                        subjectY = item.optDouble("subjectY", 0.46).coerceIn(0.10, 0.90),
                        subjectW = item.optDouble("subjectW", 0.30).coerceIn(0.12, 0.85),
                        subjectH = item.optDouble("subjectH", 0.44).coerceIn(0.14, 0.88),
                        zoom = item.optDouble("zoom", zoomBoost).coerceIn(1.02, 1.65),
                        confidence = item.optDouble("confidence", 0.92).coerceIn(0.50, 0.99)
                    )
                )
            }
        }

        val sortedKfs = kfs.sortedBy { it.timeMs }.ifEmpty {
            listOf(
                AutoReframeKeyframe(0L, 0.50, 0.46, 0.32, 0.46, zoomBoost, 0.90),
                AutoReframeKeyframe(safeDur, 0.50, 0.46, 0.32, 0.46, zoomBoost, 0.90)
            )
        }

        return AiAutoReframeResult(
            subjectLabel = subjectLabel,
            diagnosis = diagnosis,
            framingTip = framingTip,
            recommendedMotionMode = motionMode,
            recommendedZoomBoost = zoomBoost,
            keyframes = sortedKfs
        )
    }
}
