package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Creator",
    val email: String? = null,
    val photoUrl: String? = null,
    val preferredAspectRatio: String = "9:16",
    val defaultExportResolution: String = "4K",
    val defaultExportFps: Long = 60L,
    val autoSaveEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubjectTrackKeyframe(
    val timeMs: Long = 0L,
    val centerX: Double = 0.5,
    val centerY: Double = 0.5,
    val radiusX: Double = 0.28,
    val radiusY: Double = 0.36,
    val rotationDeg: Double = 0.0,
    val scale: Double = 1.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "timeMs" to timeMs,
        "centerX" to centerX.coerceIn(0.05, 0.95),
        "centerY" to centerY.coerceIn(0.05, 0.95),
        "radiusX" to radiusX.coerceIn(0.06, 0.50),
        "radiusY" to radiusY.coerceIn(0.06, 0.50),
        "rotationDeg" to rotationDeg.coerceIn(-180.0, 180.0),
        "scale" to scale.coerceIn(0.4, 2.2)
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): SubjectTrackKeyframe = SubjectTrackKeyframe(
            timeMs = (map["timeMs"] as? Number)?.toLong() ?: 0L,
            centerX = (map["centerX"] as? Number)?.toDouble()?.coerceIn(0.05, 0.95) ?: 0.5,
            centerY = (map["centerY"] as? Number)?.toDouble()?.coerceIn(0.05, 0.95) ?: 0.5,
            radiusX = (map["radiusX"] as? Number)?.toDouble()?.coerceIn(0.06, 0.50) ?: 0.28,
            radiusY = (map["radiusY"] as? Number)?.toDouble()?.coerceIn(0.06, 0.50) ?: 0.36,
            rotationDeg = (map["rotationDeg"] as? Number)?.toDouble()?.coerceIn(-180.0, 180.0) ?: 0.0,
            scale = (map["scale"] as? Number)?.toDouble()?.coerceIn(0.4, 2.2) ?: 1.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class MotionTrackKeyframe(
    val timeMs: Long = 0L,
    val x: Double = 0.5,          // 0.05..0.95 normalized horizontal center
    val y: Double = 0.45,         // 0.05..0.95 normalized vertical center
    val boxW: Double = 0.24,      // 0.08..0.80 normalized bounding box width
    val boxH: Double = 0.28,      // 0.08..0.80 normalized bounding box height
    val scale: Double = 1.0,      // 0.4..2.5 relative scale factor vs anchor frame
    val rotationDeg: Double = 0.0,// -180..180 relative rotation in degrees
    val confidence: Double = 0.92 // 0.0..1.0 tracker lock confidence
) {
    fun toMap(): Map<String, Any> = mapOf(
        "timeMs" to timeMs,
        "x" to x.coerceIn(0.04, 0.96),
        "y" to y.coerceIn(0.04, 0.96),
        "boxW" to boxW.coerceIn(0.08, 0.85),
        "boxH" to boxH.coerceIn(0.08, 0.85),
        "scale" to scale.coerceIn(0.35, 2.8),
        "rotationDeg" to rotationDeg.coerceIn(-180.0, 180.0),
        "confidence" to confidence.coerceIn(0.0, 1.0)
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): MotionTrackKeyframe = MotionTrackKeyframe(
            timeMs = (map["timeMs"] as? Number)?.toLong() ?: 0L,
            x = (map["x"] as? Number)?.toDouble()?.coerceIn(0.04, 0.96) ?: 0.5,
            y = (map["y"] as? Number)?.toDouble()?.coerceIn(0.04, 0.96) ?: 0.45,
            boxW = (map["boxW"] as? Number)?.toDouble()?.coerceIn(0.08, 0.85) ?: 0.24,
            boxH = (map["boxH"] as? Number)?.toDouble()?.coerceIn(0.08, 0.85) ?: 0.28,
            scale = (map["scale"] as? Number)?.toDouble()?.coerceIn(0.35, 2.8) ?: 1.0,
            rotationDeg = (map["rotationDeg"] as? Number)?.toDouble()?.coerceIn(-180.0, 180.0) ?: 0.0,
            confidence = (map["confidence"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.92
        )
    }
}

@Keep
@IgnoreExtraProperties
data class GyroSampleKeyframe(
    val timeMs: Long = 0L,
    val rawDx: Double = 0.0,       // Raw inter-frame horizontal shake (-0.15..0.15)
    val rawDy: Double = 0.0,       // Raw inter-frame vertical shake (-0.15..0.15)
    val rawRollDeg: Double = 0.0,  // Raw camera roll angle (-18..18 deg)
    val corrDx: Double = 0.0,      // Smoothed counter-translation X (-0.15..0.15)
    val corrDy: Double = 0.0,      // Smoothed counter-translation Y (-0.15..0.15)
    val corrRollDeg: Double = 0.0, // Counter-rotation roll correction (-18..18 deg)
    val shearSkew: Double = 0.0    // Rolling shutter horizontal shear correction (-0.12..0.12)
) {
    fun toMap(): Map<String, Any> = mapOf(
        "timeMs" to timeMs,
        "rawDx" to rawDx.coerceIn(-0.20, 0.20),
        "rawDy" to rawDy.coerceIn(-0.20, 0.20),
        "rawRollDeg" to rawRollDeg.coerceIn(-25.0, 25.0),
        "corrDx" to corrDx.coerceIn(-0.20, 0.20),
        "corrDy" to corrDy.coerceIn(-0.20, 0.20),
        "corrRollDeg" to corrRollDeg.coerceIn(-25.0, 25.0),
        "shearSkew" to shearSkew.coerceIn(-0.18, 0.18)
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): GyroSampleKeyframe = GyroSampleKeyframe(
            timeMs = (map["timeMs"] as? Number)?.toLong() ?: 0L,
            rawDx = (map["rawDx"] as? Number)?.toDouble()?.coerceIn(-0.20, 0.20) ?: 0.0,
            rawDy = (map["rawDy"] as? Number)?.toDouble()?.coerceIn(-0.20, 0.20) ?: 0.0,
            rawRollDeg = (map["rawRollDeg"] as? Number)?.toDouble()?.coerceIn(-25.0, 25.0) ?: 0.0,
            corrDx = (map["corrDx"] as? Number)?.toDouble()?.coerceIn(-0.20, 0.20) ?: 0.0,
            corrDy = (map["corrDy"] as? Number)?.toDouble()?.coerceIn(-0.20, 0.20) ?: 0.0,
            corrRollDeg = (map["corrRollDeg"] as? Number)?.toDouble()?.coerceIn(-25.0, 25.0) ?: 0.0,
            shearSkew = (map["shearSkew"] as? Number)?.toDouble()?.coerceIn(-0.18, 0.18) ?: 0.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AutoReframeKeyframe(
    val timeMs: Long = 0L,
    val subjectX: Double = 0.5,    // 0.06..0.94 normalized horizontal subject center
    val subjectY: Double = 0.48,   // 0.06..0.94 normalized vertical subject center
    val subjectW: Double = 0.30,   // 0.10..0.88 normalized subject width
    val subjectH: Double = 0.44,   // 0.12..0.90 normalized subject height
    val zoom: Double = 1.08,       // 1.0..1.75 framing zoom multiplier
    val confidence: Double = 0.92  // 0.0..1.0 detection confidence
) {
    fun toMap(): Map<String, Any> = mapOf(
        "timeMs" to timeMs,
        "subjectX" to subjectX.coerceIn(0.06, 0.94),
        "subjectY" to subjectY.coerceIn(0.06, 0.94),
        "subjectW" to subjectW.coerceIn(0.10, 0.88),
        "subjectH" to subjectH.coerceIn(0.12, 0.90),
        "zoom" to zoom.coerceIn(1.0, 1.75),
        "confidence" to confidence.coerceIn(0.0, 1.0)
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): AutoReframeKeyframe = AutoReframeKeyframe(
            timeMs = (map["timeMs"] as? Number)?.toLong() ?: 0L,
            subjectX = (map["subjectX"] as? Number)?.toDouble()?.coerceIn(0.06, 0.94) ?: 0.5,
            subjectY = (map["subjectY"] as? Number)?.toDouble()?.coerceIn(0.06, 0.94) ?: 0.48,
            subjectW = (map["subjectW"] as? Number)?.toDouble()?.coerceIn(0.10, 0.88) ?: 0.30,
            subjectH = (map["subjectH"] as? Number)?.toDouble()?.coerceIn(0.12, 0.90) ?: 0.44,
            zoom = (map["zoom"] as? Number)?.toDouble()?.coerceIn(1.0, 1.75) ?: 1.08,
            confidence = (map["confidence"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.92
        )
    }
}

@Keep
@IgnoreExtraProperties
data class SpeedRampPoint(
    val pointId: String = "",
    val position: Double = 0.0, // normalized 0.0..1.0 across clip
    val speed: Double = 1.0,    // 0.1x..10.0x playback multiplier
    val easeOut: Double = 0.45, // Bezier tangent tension leaving this node (0.05..0.95)
    val easeIn: Double = 0.55   // Bezier tangent tension entering this node (0.05..0.95)
) {
    fun toMap(): Map<String, Any> = mapOf(
        "pointId" to pointId.take(24),
        "position" to position.coerceIn(0.0, 1.0),
        "speed" to speed.coerceIn(0.1, 10.0),
        "easeOut" to easeOut.coerceIn(0.05, 0.95),
        "easeIn" to easeIn.coerceIn(0.05, 0.95)
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): SpeedRampPoint = SpeedRampPoint(
            pointId = (map["pointId"] as? String).orEmpty(),
            position = (map["position"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.0,
            speed = (map["speed"] as? Number)?.toDouble()?.coerceIn(0.1, 10.0) ?: 1.0,
            easeOut = (map["easeOut"] as? Number)?.toDouble()?.coerceIn(0.05, 0.95) ?: 0.45,
            easeIn = (map["easeIn"] as? Number)?.toDouble()?.coerceIn(0.05, 0.95) ?: 0.55
        )
    }
}

@Keep
@IgnoreExtraProperties
data class TimelineClip(
    val clipId: String = "",
    val label: String = "Clip",
    val mediaUri: String = "",
    val mediaType: String = "VIDEO", // VIDEO, IMAGE, AI_GENERATED
    val trackLayer: String = "MAIN", // MAIN, OVERLAY (PIP)
    val startMs: Long = 0L,
    val endMs: Long = 5000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 5000L,
    val speed: Double = 1.0,
    val speedCurve: String = "NONE", // NONE, MONTAGE, HERO, BULLET, JUMP_CUT, FLASH_IN, FLASH_OUT
    val reversed: Boolean = false,
    val frozen: Boolean = false,
    val rotationDeg: Long = 0L,
    val scale: Double = 1.0,
    val offsetX: Double = 0.0,
    val offsetY: Double = 0.0,
    val flipHorizontal: Boolean = false,
    val opacity: Double = 1.0,
    val blendMode: String = "NORMAL", // NORMAL, SCREEN, OVERLAY, MULTIPLY, LIGHTEN
    val chromaKeyEnabled: Boolean = false,
    val maskShape: String = "NONE", // NONE, CIRCLE, FILMSTRIP, SPLIT, VIGNETTE, RECTANGLE, HEART, STAR
    val animationIn: String = "NONE", // NONE, FADE_IN, ZOOM_IN, SLIDE_UP, SHAKE_IN, SPIN_IN, ROCK_VERT
    val animationOut: String = "NONE", // NONE, FADE_OUT, ZOOM_OUT, SLIDE_DOWN, SPIN_OUT
    val animationCombo: String = "NONE", // NONE, PENDULUM, BOUNCE_BEAT, ZOOM_PULSE, DISTORT_RIGHT, FLOAT_3D
    // Pro Color Adjustments (CapCut Adjust)
    val brightness: Double = 0.0,   // -0.5..0.5
    val contrast: Double = 0.0,     // -0.5..0.5
    val saturation: Double = 0.0,   // -1.0..1.0
    val exposure: Double = 0.0,     // -0.5..0.5
    val warmth: Double = 0.0,       // -0.5..0.5
    val tint: Double = 0.0,         // -0.5..0.5
    val sharpen: Double = 0.0,      // 0.0..1.0
    val vignette: Double = 0.0,     // 0.0..1.0
    val grain: Double = 0.0,        // 0.0..1.0
    val fade: Double = 0.0,         // 0.0..1.0
    // Canvas Background (CapCut Canvas)
    val canvasBgMode: String = "BLACK", // BLACK, BLUR, COLOR, GRADIENT
    val canvasColorHex: Long = 0xFF000000L,
    // Audio Controls & 5-Band Equalizer
    val audioExtracted: Boolean = false,
    val muted: Boolean = false,
    val audioFadeInMs: Long = 0L,
    val audioFadeOutMs: Long = 0L,
    val sfxTag: String = "",
    val eqPreset: String = "FLAT",
    val eqBandsDb: List<Double> = listOf(0.0, 0.0, 0.0, 0.0, 0.0), // 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz (-12..+12 dB)
    val accentHex: Long = 0xFF00D4FFL,
    // Pro Cinema Color Grading (3-Way Color Wheels, Exposure Curves, Vibrance)
    val vibrance: Double = 0.0,       // -1.0..1.0
    val shadowsLift: Double = 0.0,    // -0.5..0.5 (Lift luminance)
    val midtonesGamma: Double = 0.0,  // -0.5..0.5 (Gamma luminance)
    val highlightsGain: Double = 0.0, // -0.5..0.5 (Gain luminance)
    val liftWheelX: Double = 0.0,     // -1.0..1.0 (Shadows color wheel X: Blue <-> Warm/Red)
    val liftWheelY: Double = 0.0,     // -1.0..1.0 (Shadows color wheel Y: Green <-> Magenta)
    val gammaWheelX: Double = 0.0,    // -1.0..1.0 (Midtones color wheel X)
    val gammaWheelY: Double = 0.0,    // -1.0..1.0 (Midtones color wheel Y)
    val gainWheelX: Double = 0.0,     // -1.0..1.0 (Highlights color wheel X)
    val gainWheelY: Double = 0.0,     // -1.0..1.0 (Highlights color wheel Y)
    val curveLuma: List<Double> = listOf(0.0, 0.25, 0.5, 0.75, 1.0),  // 5-pt Exposure curve
    val curveRed: List<Double> = listOf(0.0, 0.25, 0.5, 0.75, 1.0),   // 5-pt Red curve
    val curveGreen: List<Double> = listOf(0.0, 0.25, 0.5, 0.75, 1.0), // 5-pt Green curve
    val curveBlue: List<Double> = listOf(0.0, 0.25, 0.5, 0.75, 1.0),  // 5-pt Blue curve
    // AI Subject Masking, Feathering & Motion Tracking for Isolated BG Grading / FX
    val aiMaskEnabled: Boolean = false,
    val aiMaskLabel: String = "",
    val aiMaskConfidence: Double = 0.0,
    val aiMaskInvert: Boolean = false,           // false = grade/FX isolated BG; true = grade/FX Subject
    val aiMaskFeather: Double = 0.28,            // 0.0..1.0 edge feathering softness
    val aiMaskExpansion: Double = 0.0,           // -0.25..0.25 expand/shrink matte
    val aiMaskTrackingEnabled: Boolean = true,
    val aiMaskBgEffect: String = "BG_BOKEH",     // NONE, BG_BOKEH, BG_NOIR, BG_CYBER, BG_DARK, BG_GOLDEN, BG_TEAL, BG_GLITCH, BG_SPARKLE
    val aiMaskBgIntensity: Double = 0.80,        // 0.0..1.0
    val aiMaskBgSaturation: Double = -0.35,      // -1.0..1.0 isolated BG saturation
    val aiMaskBgExposure: Double = -0.14,        // -0.5..0.5 isolated BG exposure
    val aiMaskBgTemp: Double = 0.0,              // -0.5..0.5 isolated BG warmth/cool
    val aiMaskBgBlur: Double = 0.40,             // 0.0..1.0 isolated BG bokeh blur
    val aiMaskContourX: List<Double> = emptyList(), // 12 normalized contour X coords (0..1)
    val aiMaskContourY: List<Double> = emptyList(), // 12 normalized contour Y coords (0..1)
    val aiMaskTrackPoints: List<SubjectTrackKeyframe> = emptyList(),
    // Professional Bezier Speed Ramping Curve Nodes & Audio/Slow-Mo Options
    val speedRampPoints: List<SpeedRampPoint> = emptyList(),
    val speedRampPitchLock: Boolean = true,
    val speedRampSmoothSlowMo: Boolean = true,
    // AI Super-Resolution 4K Neural Video Upscaler
    val aiUpscaleEnabled: Boolean = false,
    val aiUpscaleTargetRes: String = "4K",         // 1080p, 2K, 4K, 8K
    val aiUpscaleModel: String = "CINEMA_4K",      // CINEMA_4K, PORTRAIT_PRO, LOWLIGHT_DENOISE, ULTRA_DETAIL, RESTORE_VHS
    val aiUpscaleSourceRes: String = "",           // Probed native resolution e.g. 720p, 480p
    val aiUpscaleSharpness: Double = 0.72,         // 0.0..1.0 neural edge sharpness
    val aiUpscaleDetail: Double = 0.78,            // 0.0..1.0 neural micro-texture synthesis
    val aiUpscaleDenoise: Double = 0.44,           // 0.0..1.0 compression & ISO denoise
    val aiUpscaleHdrBoost: Double = 0.48,          // 0.0..1.0 dynamic range & cinema clarity
    val aiUpscaleScoreBefore: Long = 0L,           // 0..100 AI-diagnosed source clarity score
    val aiUpscaleScoreAfter: Long = 0L,            // 0..100 AI-restored 4K clarity score
    val aiUpscaleDiagnosis: String = "",           // Gemini Vision neural quality diagnostic
    val aiUpscalePreviewUri: String = "",          // Local cached URI of real neural-reconstructed high-res keyframe
    // AI Green Screen (Chroma Key) Background Removal, Spill Suppression & Edge Correction
    val chromaKeyColorHex: Long = 0xFF00D856L,     // Default studio green screen key color
    val chromaKeySimilarity: Double = 0.42,        // 0.05..0.95 chroma distance tolerance
    val chromaKeySmoothness: Double = 0.20,        // 0.02..0.60 alpha transition feather ramp
    val chromaKeySpillSuppression: Double = 0.72,  // 0.0..1.0 green/blue bounce light despill
    val chromaKeyEdgeChoke: Double = 0.14,         // -0.5..0.5 shrink/expand matte edge
    val chromaKeyEdgeFeather: Double = 0.24,       // 0.0..1.0 optical edge anti-alias blur
    val chromaKeyBgMode: String = "STUDIO_CYBER",  // TRANSPARENT, STUDIO_CYBER, STUDIO_NEWS, STUDIO_SUNSET, STUDIO_MOUNTAIN, STUDIO_STAGE, SOLID_COLOR, CUSTOM_IMAGE, AI_GENERATED
    val chromaKeyBgColorHex: Long = 0xFF0E1117L,   // Solid replacement background hex
    val chromaKeyBgUri: String = "",               // Custom device photo OR AI-generated virtual backdrop URI
    val chromaKeyAiCompositeUri: String = "",      // Neural AI cutout/relit composite frame URI
    val chromaKeyDiagnosis: String = "",           // Gemini Vision chroma key calibration summary
    // AI Voice Changer & Custom Pitch Modulation
    val voiceChangerEnabled: Boolean = false,
    val voicePresetId: String = "ORIGINAL",        // ORIGINAL, CINEMA_TRAILER, DEEP_NARRATOR, CYBER_ROBOT, MECH_TITAN, RADIO_COMMS, PHANTOM_GHOST, NOIR_DETECTIVE, HYPER_CHIPMUNK, ALIEN_OVERLORD, STADIUM_EPIC, CUSTOM_AI
    val voicePitchSemitones: Double = 0.0,         // -12.0..+12.0 semitones
    val voiceFormantShift: Double = 0.0,           // -1.0..+1.0 vocal tract depth / brightness
    val voiceRobotMod: Double = 0.0,               // 0.0..1.0 metallic ring modulation
    val voiceReverbMix: Double = 0.0,              // 0.0..1.0 cinema hall reverb
    val voiceBassBoost: Double = 0.0,              // 0.0..1.0 sub-bass chest resonance
    val voiceClarityDrive: Double = 0.25,          // 0.0..1.0 studio vocal compression & presence
    val voiceEchoMix: Double = 0.0,                // 0.0..1.0 slapback echo / delay tail
    val voiceProcessedWavUri: String = "",         // Local cached URI of real DSP-rendered transformed voice WAV
    val voiceAiDiagnosis: String = "",             // Gemini AI Voice Director analysis & style summary
    // AI Motion Tracking (Pin Text, Stickers & Masks to Moving Objects)
    val motionTrackEnabled: Boolean = false,
    val motionTrackTargetLabel: String = "",       // Semantic target label e.g. "Runner", "Sports Car"
    val motionTrackTargetX: Double = 0.5,          // Anchor reticle center X (0..1)
    val motionTrackTargetY: Double = 0.45,         // Anchor reticle center Y (0..1)
    val motionTrackBoxW: Double = 0.24,            // Reticle box width (0.08..0.85)
    val motionTrackBoxH: Double = 0.28,            // Reticle box height (0.08..0.85)
    val motionTrackFollowScale: Boolean = true,
    val motionTrackFollowRotation: Boolean = false,
    val motionTrackSmoothing: Double = 0.35,       // 0.0..1.0 Kalman/spline smoothing strength
    val motionTrackAttachMask: Boolean = false,    // Syncs subject/spotlight mask to moving target
    val motionTrackDiagnosis: String = "",         // Gemini Vision motion trajectory report
    val motionTrackPoints: List<MotionTrackKeyframe> = emptyList(),
    // AI Gyroscope Video Stabilization & Rolling Shutter Correction
    val stabilizeEnabled: Boolean = false,
    val stabilizeProfile: String = "CINEMA_GIMBAL", // CINEMA_GIMBAL, MINIMAL_CROP, LOCKED_TRIPOD, ACTION_FPV, HANDHELD_SOFT, CUSTOM_AI
    val stabilizeStrength: Double = 0.75,           // 0.0..1.0 gyro path smoothing intensity
    val stabilizeHorizonLock: Boolean = true,       // Lock & auto-level horizon roll
    val stabilizeHorizonDeg: Double = 0.0,          // -15.0..+15.0 manual/AI horizon tilt correction
    val stabilizeRollingShutter: Double = 0.65,     // 0.0..1.0 CMOS rolling shutter jello/skew compensation
    val stabilizeShutterReadoutMs: Double = 16.5,   // 4.0..33.0 ms sensor readout time calibration
    val stabilizeCropMargin: Double = 0.12,         // 0.02..0.30 dynamic edge crop compensation
    val stabilizeShakeBefore: Long = 0L,            // 0..100 measured raw handheld shake severity
    val stabilizeShakeAfter: Long = 0L,             // 0..100 post-stabilization smoothness score
    val stabilizeDiagnosis: String = "",            // Gemini Vision gyro & rolling shutter assessment
    val stabilizeSamples: List<GyroSampleKeyframe> = emptyList(),
    // AI Auto-Reframe (Automatic Subject Centering across Social Aspect Ratios)
    val autoReframeEnabled: Boolean = false,
    val autoReframePlatform: String = "TIKTOK_REELS", // TIKTOK_REELS, IG_FEED, SQUARE, YOUTUBE, CINEMA
    val autoReframeTargetRatio: String = "9:16",      // 9:16, 4:5, 1:1, 16:9, 2.39:1
    val autoReframeSubjectLabel: String = "",         // Semantic detected subject e.g. "Speaker", "Dancer"
    val autoReframeMotionMode: String = "SMOOTH_FOLLOW", // SMOOTH_FOLLOW, FAST_ACTION, CENTER_LOCK, RULE_OF_THIRDS
    val autoReframeSmoothing: Double = 0.65,          // 0.0..1.0 pan damping strength
    val autoReframeZoomBoost: Double = 1.08,          // 1.0..1.65 dynamic framing zoom boost
    val autoReframeHeadroom: Double = 0.0,            // -0.25..0.25 vertical framing bias
    val autoReframeSafeZones: Boolean = true,         // Show social platform UI safe-zone guides
    val autoReframeDiagnosis: String = "",            // Gemini Vision subject & framing diagnosis
    val autoReframeKeyframes: List<AutoReframeKeyframe> = emptyList()
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(300L)

    fun toMap(): Map<String, Any> = mapOf(
        "clipId" to clipId,
        "label" to label.take(40),
        "mediaUri" to mediaUri.take(512),
        "mediaType" to mediaType,
        "trackLayer" to trackLayer,
        "startMs" to startMs,
        "endMs" to endMs,
        "trimStartMs" to trimStartMs,
        "trimEndMs" to trimEndMs,
        "speed" to speed.coerceIn(0.1, 10.0),
        "speedCurve" to speedCurve,
        "reversed" to reversed,
        "frozen" to frozen,
        "rotationDeg" to rotationDeg,
        "scale" to scale.coerceIn(0.25, 4.0),
        "offsetX" to offsetX.coerceIn(-1.0, 1.0),
        "offsetY" to offsetY.coerceIn(-1.0, 1.0),
        "flipHorizontal" to flipHorizontal,
        "opacity" to opacity.coerceIn(0.0, 1.0),
        "blendMode" to blendMode,
        "chromaKeyEnabled" to chromaKeyEnabled,
        "maskShape" to maskShape,
        "animationIn" to animationIn,
        "animationOut" to animationOut,
        "animationCombo" to animationCombo,
        "brightness" to brightness.coerceIn(-0.5, 0.5),
        "contrast" to contrast.coerceIn(-0.5, 0.5),
        "saturation" to saturation.coerceIn(-1.0, 1.0),
        "exposure" to exposure.coerceIn(-0.5, 0.5),
        "warmth" to warmth.coerceIn(-0.5, 0.5),
        "tint" to tint.coerceIn(-0.5, 0.5),
        "sharpen" to sharpen.coerceIn(0.0, 1.0),
        "vignette" to vignette.coerceIn(0.0, 1.0),
        "grain" to grain.coerceIn(0.0, 1.0),
        "fade" to fade.coerceIn(0.0, 1.0),
        "canvasBgMode" to canvasBgMode,
        "canvasColorHex" to canvasColorHex,
        "audioExtracted" to audioExtracted,
        "muted" to muted,
        "audioFadeInMs" to audioFadeInMs.coerceIn(0L, 5000L),
        "audioFadeOutMs" to audioFadeOutMs.coerceIn(0L, 5000L),
        "sfxTag" to sfxTag.take(32),
        "eqPreset" to eqPreset.take(24),
        "eqBandsDb" to eqBandsDb.take(5).map { it.coerceIn(-12.0, 12.0) },
        "accentHex" to accentHex,
        "vibrance" to vibrance.coerceIn(-1.0, 1.0),
        "shadowsLift" to shadowsLift.coerceIn(-0.5, 0.5),
        "midtonesGamma" to midtonesGamma.coerceIn(-0.5, 0.5),
        "highlightsGain" to highlightsGain.coerceIn(-0.5, 0.5),
        "liftWheelX" to liftWheelX.coerceIn(-1.0, 1.0),
        "liftWheelY" to liftWheelY.coerceIn(-1.0, 1.0),
        "gammaWheelX" to gammaWheelX.coerceIn(-1.0, 1.0),
        "gammaWheelY" to gammaWheelY.coerceIn(-1.0, 1.0),
        "gainWheelX" to gainWheelX.coerceIn(-1.0, 1.0),
        "gainWheelY" to gainWheelY.coerceIn(-1.0, 1.0),
        "curveLuma" to curveLuma.take(5).map { it.coerceIn(0.0, 1.0) },
        "curveRed" to curveRed.take(5).map { it.coerceIn(0.0, 1.0) },
        "curveGreen" to curveGreen.take(5).map { it.coerceIn(0.0, 1.0) },
        "curveBlue" to curveBlue.take(5).map { it.coerceIn(0.0, 1.0) },
        "aiMaskEnabled" to aiMaskEnabled,
        "aiMaskLabel" to aiMaskLabel.take(48),
        "aiMaskConfidence" to aiMaskConfidence.coerceIn(0.0, 1.0),
        "aiMaskInvert" to aiMaskInvert,
        "aiMaskFeather" to aiMaskFeather.coerceIn(0.0, 1.0),
        "aiMaskExpansion" to aiMaskExpansion.coerceIn(-0.25, 0.25),
        "aiMaskTrackingEnabled" to aiMaskTrackingEnabled,
        "aiMaskBgEffect" to aiMaskBgEffect.take(24),
        "aiMaskBgIntensity" to aiMaskBgIntensity.coerceIn(0.0, 1.0),
        "aiMaskBgSaturation" to aiMaskBgSaturation.coerceIn(-1.0, 1.0),
        "aiMaskBgExposure" to aiMaskBgExposure.coerceIn(-0.5, 0.5),
        "aiMaskBgTemp" to aiMaskBgTemp.coerceIn(-0.5, 0.5),
        "aiMaskBgBlur" to aiMaskBgBlur.coerceIn(0.0, 1.0),
        "aiMaskContourX" to aiMaskContourX.take(16).map { it.coerceIn(0.0, 1.0) },
        "aiMaskContourY" to aiMaskContourY.take(16).map { it.coerceIn(0.0, 1.0) },
        "aiMaskTrackPoints" to aiMaskTrackPoints.take(16).map { it.toMap() },
        "speedRampPoints" to speedRampPoints.take(16).map { it.toMap() },
        "speedRampPitchLock" to speedRampPitchLock,
        "speedRampSmoothSlowMo" to speedRampSmoothSlowMo,
        "aiUpscaleEnabled" to aiUpscaleEnabled,
        "aiUpscaleTargetRes" to aiUpscaleTargetRes.take(12),
        "aiUpscaleModel" to aiUpscaleModel.take(24),
        "aiUpscaleSourceRes" to aiUpscaleSourceRes.take(32),
        "aiUpscaleSharpness" to aiUpscaleSharpness.coerceIn(0.0, 1.0),
        "aiUpscaleDetail" to aiUpscaleDetail.coerceIn(0.0, 1.0),
        "aiUpscaleDenoise" to aiUpscaleDenoise.coerceIn(0.0, 1.0),
        "aiUpscaleHdrBoost" to aiUpscaleHdrBoost.coerceIn(0.0, 1.0),
        "aiUpscaleScoreBefore" to aiUpscaleScoreBefore.coerceIn(0L, 100L),
        "aiUpscaleScoreAfter" to aiUpscaleScoreAfter.coerceIn(0L, 100L),
        "aiUpscaleDiagnosis" to aiUpscaleDiagnosis.take(180),
        "aiUpscalePreviewUri" to aiUpscalePreviewUri.take(512),
        "chromaKeyColorHex" to chromaKeyColorHex,
        "chromaKeySimilarity" to chromaKeySimilarity.coerceIn(0.03, 0.95),
        "chromaKeySmoothness" to chromaKeySmoothness.coerceIn(0.01, 0.65),
        "chromaKeySpillSuppression" to chromaKeySpillSuppression.coerceIn(0.0, 1.0),
        "chromaKeyEdgeChoke" to chromaKeyEdgeChoke.coerceIn(-0.5, 0.5),
        "chromaKeyEdgeFeather" to chromaKeyEdgeFeather.coerceIn(0.0, 1.0),
        "chromaKeyBgMode" to chromaKeyBgMode.take(24),
        "chromaKeyBgColorHex" to chromaKeyBgColorHex,
        "chromaKeyBgUri" to chromaKeyBgUri.take(512),
        "chromaKeyAiCompositeUri" to chromaKeyAiCompositeUri.take(512),
        "chromaKeyDiagnosis" to chromaKeyDiagnosis.take(180),
        "voiceChangerEnabled" to voiceChangerEnabled,
        "voicePresetId" to voicePresetId.take(28),
        "voicePitchSemitones" to voicePitchSemitones.coerceIn(-12.0, 12.0),
        "voiceFormantShift" to voiceFormantShift.coerceIn(-1.0, 1.0),
        "voiceRobotMod" to voiceRobotMod.coerceIn(0.0, 1.0),
        "voiceReverbMix" to voiceReverbMix.coerceIn(0.0, 1.0),
        "voiceBassBoost" to voiceBassBoost.coerceIn(0.0, 1.0),
        "voiceClarityDrive" to voiceClarityDrive.coerceIn(0.0, 1.0),
        "voiceEchoMix" to voiceEchoMix.coerceIn(0.0, 1.0),
        "voiceProcessedWavUri" to voiceProcessedWavUri.take(512),
        "voiceAiDiagnosis" to voiceAiDiagnosis.take(180),
        "motionTrackEnabled" to motionTrackEnabled,
        "motionTrackTargetLabel" to motionTrackTargetLabel.take(48),
        "motionTrackTargetX" to motionTrackTargetX.coerceIn(0.04, 0.96),
        "motionTrackTargetY" to motionTrackTargetY.coerceIn(0.04, 0.96),
        "motionTrackBoxW" to motionTrackBoxW.coerceIn(0.08, 0.85),
        "motionTrackBoxH" to motionTrackBoxH.coerceIn(0.08, 0.85),
        "motionTrackFollowScale" to motionTrackFollowScale,
        "motionTrackFollowRotation" to motionTrackFollowRotation,
        "motionTrackSmoothing" to motionTrackSmoothing.coerceIn(0.0, 1.0),
        "motionTrackAttachMask" to motionTrackAttachMask,
        "motionTrackDiagnosis" to motionTrackDiagnosis.take(180),
        "motionTrackPoints" to motionTrackPoints.take(32).map { it.toMap() },
        "stabilizeEnabled" to stabilizeEnabled,
        "stabilizeProfile" to stabilizeProfile.take(24),
        "stabilizeStrength" to stabilizeStrength.coerceIn(0.0, 1.0),
        "stabilizeHorizonLock" to stabilizeHorizonLock,
        "stabilizeHorizonDeg" to stabilizeHorizonDeg.coerceIn(-15.0, 15.0),
        "stabilizeRollingShutter" to stabilizeRollingShutter.coerceIn(0.0, 1.0),
        "stabilizeShutterReadoutMs" to stabilizeShutterReadoutMs.coerceIn(4.0, 33.0),
        "stabilizeCropMargin" to stabilizeCropMargin.coerceIn(0.02, 0.30),
        "stabilizeShakeBefore" to stabilizeShakeBefore.coerceIn(0L, 100L),
        "stabilizeShakeAfter" to stabilizeShakeAfter.coerceIn(0L, 100L),
        "stabilizeDiagnosis" to stabilizeDiagnosis.take(180),
        "stabilizeSamples" to stabilizeSamples.take(32).map { it.toMap() },
        "autoReframeEnabled" to autoReframeEnabled,
        "autoReframePlatform" to autoReframePlatform.take(24),
        "autoReframeTargetRatio" to autoReframeTargetRatio.take(12),
        "autoReframeSubjectLabel" to autoReframeSubjectLabel.take(40),
        "autoReframeMotionMode" to autoReframeMotionMode.take(24),
        "autoReframeSmoothing" to autoReframeSmoothing.coerceIn(0.0, 1.0),
        "autoReframeZoomBoost" to autoReframeZoomBoost.coerceIn(1.0, 1.70),
        "autoReframeHeadroom" to autoReframeHeadroom.coerceIn(-0.25, 0.25),
        "autoReframeSafeZones" to autoReframeSafeZones,
        "autoReframeDiagnosis" to autoReframeDiagnosis.take(180),
        "autoReframeKeyframes" to autoReframeKeyframes.take(24).map { it.toMap() }
    )

    companion object {
        private val defaultCurve = listOf(0.0, 0.25, 0.5, 0.75, 1.0)

        private fun parseCurve(raw: Any?): List<Double> =
            (raw as? List<*>)
                ?.mapNotNull { (it as? Number)?.toDouble()?.coerceIn(0.0, 1.0) }
                ?.takeIf { it.size == 5 }
                ?: defaultCurve

        fun fromMap(map: Map<String, Any?>): TimelineClip = TimelineClip(
            clipId = (map["clipId"] as? String).orEmpty(),
            label = (map["label"] as? String) ?: "Clip",
            mediaUri = (map["mediaUri"] as? String).orEmpty(),
            mediaType = (map["mediaType"] as? String) ?: "VIDEO",
            trackLayer = (map["trackLayer"] as? String) ?: "MAIN",
            startMs = (map["startMs"] as? Number)?.toLong() ?: 0L,
            endMs = (map["endMs"] as? Number)?.toLong() ?: 5000L,
            trimStartMs = (map["trimStartMs"] as? Number)?.toLong() ?: 0L,
            trimEndMs = (map["trimEndMs"] as? Number)?.toLong() ?: 5000L,
            speed = (map["speed"] as? Number)?.toDouble() ?: 1.0,
            speedCurve = (map["speedCurve"] as? String) ?: "NONE",
            reversed = (map["reversed"] as? Boolean) ?: false,
            frozen = (map["frozen"] as? Boolean) ?: false,
            rotationDeg = (map["rotationDeg"] as? Number)?.toLong() ?: 0L,
            scale = (map["scale"] as? Number)?.toDouble() ?: 1.0,
            offsetX = (map["offsetX"] as? Number)?.toDouble() ?: 0.0,
            offsetY = (map["offsetY"] as? Number)?.toDouble() ?: 0.0,
            flipHorizontal = (map["flipHorizontal"] as? Boolean) ?: false,
            opacity = (map["opacity"] as? Number)?.toDouble() ?: 1.0,
            blendMode = (map["blendMode"] as? String) ?: "NORMAL",
            chromaKeyEnabled = (map["chromaKeyEnabled"] as? Boolean) ?: false,
            maskShape = (map["maskShape"] as? String) ?: "NONE",
            animationIn = (map["animationIn"] as? String) ?: "NONE",
            animationOut = (map["animationOut"] as? String) ?: "NONE",
            animationCombo = (map["animationCombo"] as? String) ?: "NONE",
            brightness = (map["brightness"] as? Number)?.toDouble() ?: 0.0,
            contrast = (map["contrast"] as? Number)?.toDouble() ?: 0.0,
            saturation = (map["saturation"] as? Number)?.toDouble() ?: 0.0,
            exposure = (map["exposure"] as? Number)?.toDouble() ?: 0.0,
            warmth = (map["warmth"] as? Number)?.toDouble() ?: 0.0,
            tint = (map["tint"] as? Number)?.toDouble() ?: 0.0,
            sharpen = (map["sharpen"] as? Number)?.toDouble() ?: 0.0,
            vignette = (map["vignette"] as? Number)?.toDouble() ?: 0.0,
            grain = (map["grain"] as? Number)?.toDouble() ?: 0.0,
            fade = (map["fade"] as? Number)?.toDouble() ?: 0.0,
            canvasBgMode = (map["canvasBgMode"] as? String) ?: "BLACK",
            canvasColorHex = (map["canvasColorHex"] as? Number)?.toLong() ?: 0xFF000000L,
            audioExtracted = (map["audioExtracted"] as? Boolean) ?: false,
            muted = (map["muted"] as? Boolean) ?: false,
            audioFadeInMs = (map["audioFadeInMs"] as? Number)?.toLong() ?: 0L,
            audioFadeOutMs = (map["audioFadeOutMs"] as? Number)?.toLong() ?: 0L,
            sfxTag = (map["sfxTag"] as? String).orEmpty(),
            eqPreset = (map["eqPreset"] as? String) ?: "FLAT",
            eqBandsDb = (map["eqBandsDb"] as? List<*>)
                ?.mapNotNull { (it as? Number)?.toDouble()?.coerceIn(-12.0, 12.0) }
                ?.takeIf { it.size == 5 }
                ?: listOf(0.0, 0.0, 0.0, 0.0, 0.0),
            accentHex = (map["accentHex"] as? Number)?.toLong() ?: 0xFF00D4FFL,
            vibrance = (map["vibrance"] as? Number)?.toDouble() ?: 0.0,
            shadowsLift = (map["shadowsLift"] as? Number)?.toDouble() ?: 0.0,
            midtonesGamma = (map["midtonesGamma"] as? Number)?.toDouble() ?: 0.0,
            highlightsGain = (map["highlightsGain"] as? Number)?.toDouble() ?: 0.0,
            liftWheelX = (map["liftWheelX"] as? Number)?.toDouble() ?: 0.0,
            liftWheelY = (map["liftWheelY"] as? Number)?.toDouble() ?: 0.0,
            gammaWheelX = (map["gammaWheelX"] as? Number)?.toDouble() ?: 0.0,
            gammaWheelY = (map["gammaWheelY"] as? Number)?.toDouble() ?: 0.0,
            gainWheelX = (map["gainWheelX"] as? Number)?.toDouble() ?: 0.0,
            gainWheelY = (map["gainWheelY"] as? Number)?.toDouble() ?: 0.0,
            curveLuma = parseCurve(map["curveLuma"]),
            curveRed = parseCurve(map["curveRed"]),
            curveGreen = parseCurve(map["curveGreen"]),
            curveBlue = parseCurve(map["curveBlue"]),
            aiMaskEnabled = (map["aiMaskEnabled"] as? Boolean) ?: false,
            aiMaskLabel = (map["aiMaskLabel"] as? String).orEmpty(),
            aiMaskConfidence = (map["aiMaskConfidence"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.0,
            aiMaskInvert = (map["aiMaskInvert"] as? Boolean) ?: false,
            aiMaskFeather = (map["aiMaskFeather"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.28,
            aiMaskExpansion = (map["aiMaskExpansion"] as? Number)?.toDouble()?.coerceIn(-0.25, 0.25) ?: 0.0,
            aiMaskTrackingEnabled = (map["aiMaskTrackingEnabled"] as? Boolean) ?: true,
            aiMaskBgEffect = (map["aiMaskBgEffect"] as? String) ?: "BG_BOKEH",
            aiMaskBgIntensity = (map["aiMaskBgIntensity"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.80,
            aiMaskBgSaturation = (map["aiMaskBgSaturation"] as? Number)?.toDouble()?.coerceIn(-1.0, 1.0) ?: -0.35,
            aiMaskBgExposure = (map["aiMaskBgExposure"] as? Number)?.toDouble()?.coerceIn(-0.5, 0.5) ?: -0.14,
            aiMaskBgTemp = (map["aiMaskBgTemp"] as? Number)?.toDouble()?.coerceIn(-0.5, 0.5) ?: 0.0,
            aiMaskBgBlur = (map["aiMaskBgBlur"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.40,
            aiMaskContourX = (map["aiMaskContourX"] as? List<*>)
                ?.mapNotNull { (it as? Number)?.toDouble()?.coerceIn(0.0, 1.0) }
                .orEmpty(),
            aiMaskContourY = (map["aiMaskContourY"] as? List<*>)
                ?.mapNotNull { (it as? Number)?.toDouble()?.coerceIn(0.0, 1.0) }
                .orEmpty(),
            aiMaskTrackPoints = (map["aiMaskTrackPoints"] as? List<*>)
                ?.mapNotNull { entry ->
                    @Suppress("UNCHECKED_CAST")
                    (entry as? Map<String, Any?>)?.let { SubjectTrackKeyframe.fromMap(it) }
                }
                .orEmpty(),
            speedRampPoints = (map["speedRampPoints"] as? List<*>)
                ?.mapNotNull { entry ->
                    @Suppress("UNCHECKED_CAST")
                    (entry as? Map<String, Any?>)?.let { SpeedRampPoint.fromMap(it) }
                }
                .orEmpty(),
            speedRampPitchLock = (map["speedRampPitchLock"] as? Boolean) ?: true,
            speedRampSmoothSlowMo = (map["speedRampSmoothSlowMo"] as? Boolean) ?: true,
            aiUpscaleEnabled = (map["aiUpscaleEnabled"] as? Boolean) ?: false,
            aiUpscaleTargetRes = (map["aiUpscaleTargetRes"] as? String) ?: "4K",
            aiUpscaleModel = (map["aiUpscaleModel"] as? String) ?: "CINEMA_4K",
            aiUpscaleSourceRes = (map["aiUpscaleSourceRes"] as? String).orEmpty(),
            aiUpscaleSharpness = (map["aiUpscaleSharpness"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.72,
            aiUpscaleDetail = (map["aiUpscaleDetail"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.78,
            aiUpscaleDenoise = (map["aiUpscaleDenoise"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.44,
            aiUpscaleHdrBoost = (map["aiUpscaleHdrBoost"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.48,
            aiUpscaleScoreBefore = (map["aiUpscaleScoreBefore"] as? Number)?.toLong()?.coerceIn(0L, 100L) ?: 0L,
            aiUpscaleScoreAfter = (map["aiUpscaleScoreAfter"] as? Number)?.toLong()?.coerceIn(0L, 100L) ?: 0L,
            aiUpscaleDiagnosis = (map["aiUpscaleDiagnosis"] as? String).orEmpty(),
            aiUpscalePreviewUri = (map["aiUpscalePreviewUri"] as? String).orEmpty(),
            chromaKeyColorHex = (map["chromaKeyColorHex"] as? Number)?.toLong() ?: 0xFF00D856L,
            chromaKeySimilarity = (map["chromaKeySimilarity"] as? Number)?.toDouble()?.coerceIn(0.03, 0.95) ?: 0.42,
            chromaKeySmoothness = (map["chromaKeySmoothness"] as? Number)?.toDouble()?.coerceIn(0.01, 0.65) ?: 0.20,
            chromaKeySpillSuppression = (map["chromaKeySpillSuppression"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.72,
            chromaKeyEdgeChoke = (map["chromaKeyEdgeChoke"] as? Number)?.toDouble()?.coerceIn(-0.5, 0.5) ?: 0.14,
            chromaKeyEdgeFeather = (map["chromaKeyEdgeFeather"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.24,
            chromaKeyBgMode = (map["chromaKeyBgMode"] as? String) ?: "STUDIO_CYBER",
            chromaKeyBgColorHex = (map["chromaKeyBgColorHex"] as? Number)?.toLong() ?: 0xFF0E1117L,
            chromaKeyBgUri = (map["chromaKeyBgUri"] as? String).orEmpty(),
            chromaKeyAiCompositeUri = (map["chromaKeyAiCompositeUri"] as? String).orEmpty(),
            chromaKeyDiagnosis = (map["chromaKeyDiagnosis"] as? String).orEmpty(),
            voiceChangerEnabled = (map["voiceChangerEnabled"] as? Boolean) ?: false,
            voicePresetId = (map["voicePresetId"] as? String) ?: "ORIGINAL",
            voicePitchSemitones = (map["voicePitchSemitones"] as? Number)?.toDouble()?.coerceIn(-12.0, 12.0) ?: 0.0,
            voiceFormantShift = (map["voiceFormantShift"] as? Number)?.toDouble()?.coerceIn(-1.0, 1.0) ?: 0.0,
            voiceRobotMod = (map["voiceRobotMod"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.0,
            voiceReverbMix = (map["voiceReverbMix"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.0,
            voiceBassBoost = (map["voiceBassBoost"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.0,
            voiceClarityDrive = (map["voiceClarityDrive"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.25,
            voiceEchoMix = (map["voiceEchoMix"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.0,
            voiceProcessedWavUri = (map["voiceProcessedWavUri"] as? String).orEmpty(),
            voiceAiDiagnosis = (map["voiceAiDiagnosis"] as? String).orEmpty(),
            motionTrackEnabled = (map["motionTrackEnabled"] as? Boolean) ?: false,
            motionTrackTargetLabel = (map["motionTrackTargetLabel"] as? String).orEmpty(),
            motionTrackTargetX = (map["motionTrackTargetX"] as? Number)?.toDouble()?.coerceIn(0.04, 0.96) ?: 0.5,
            motionTrackTargetY = (map["motionTrackTargetY"] as? Number)?.toDouble()?.coerceIn(0.04, 0.96) ?: 0.45,
            motionTrackBoxW = (map["motionTrackBoxW"] as? Number)?.toDouble()?.coerceIn(0.08, 0.85) ?: 0.24,
            motionTrackBoxH = (map["motionTrackBoxH"] as? Number)?.toDouble()?.coerceIn(0.08, 0.85) ?: 0.28,
            motionTrackFollowScale = (map["motionTrackFollowScale"] as? Boolean) ?: true,
            motionTrackFollowRotation = (map["motionTrackFollowRotation"] as? Boolean) ?: false,
            motionTrackSmoothing = (map["motionTrackSmoothing"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.35,
            motionTrackAttachMask = (map["motionTrackAttachMask"] as? Boolean) ?: false,
            motionTrackDiagnosis = (map["motionTrackDiagnosis"] as? String).orEmpty(),
            motionTrackPoints = (map["motionTrackPoints"] as? List<*>)
                ?.mapNotNull { entry ->
                    @Suppress("UNCHECKED_CAST")
                    (entry as? Map<String, Any?>)?.let { MotionTrackKeyframe.fromMap(it) }
                }
                .orEmpty(),
            stabilizeEnabled = (map["stabilizeEnabled"] as? Boolean) ?: false,
            stabilizeProfile = (map["stabilizeProfile"] as? String) ?: "CINEMA_GIMBAL",
            stabilizeStrength = (map["stabilizeStrength"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.75,
            stabilizeHorizonLock = (map["stabilizeHorizonLock"] as? Boolean) ?: true,
            stabilizeHorizonDeg = (map["stabilizeHorizonDeg"] as? Number)?.toDouble()?.coerceIn(-15.0, 15.0) ?: 0.0,
            stabilizeRollingShutter = (map["stabilizeRollingShutter"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.65,
            stabilizeShutterReadoutMs = (map["stabilizeShutterReadoutMs"] as? Number)?.toDouble()?.coerceIn(4.0, 33.0) ?: 16.5,
            stabilizeCropMargin = (map["stabilizeCropMargin"] as? Number)?.toDouble()?.coerceIn(0.02, 0.30) ?: 0.12,
            stabilizeShakeBefore = (map["stabilizeShakeBefore"] as? Number)?.toLong()?.coerceIn(0L, 100L) ?: 0L,
            stabilizeShakeAfter = (map["stabilizeShakeAfter"] as? Number)?.toLong()?.coerceIn(0L, 100L) ?: 0L,
            stabilizeDiagnosis = (map["stabilizeDiagnosis"] as? String).orEmpty(),
            stabilizeSamples = (map["stabilizeSamples"] as? List<*>)
                ?.mapNotNull { entry ->
                    @Suppress("UNCHECKED_CAST")
                    (entry as? Map<String, Any?>)?.let { GyroSampleKeyframe.fromMap(it) }
                }
                .orEmpty(),
            autoReframeEnabled = (map["autoReframeEnabled"] as? Boolean) ?: false,
            autoReframePlatform = (map["autoReframePlatform"] as? String) ?: "TIKTOK_REELS",
            autoReframeTargetRatio = (map["autoReframeTargetRatio"] as? String) ?: "9:16",
            autoReframeSubjectLabel = (map["autoReframeSubjectLabel"] as? String).orEmpty(),
            autoReframeMotionMode = (map["autoReframeMotionMode"] as? String) ?: "SMOOTH_FOLLOW",
            autoReframeSmoothing = (map["autoReframeSmoothing"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.65,
            autoReframeZoomBoost = (map["autoReframeZoomBoost"] as? Number)?.toDouble()?.coerceIn(1.0, 1.70) ?: 1.08,
            autoReframeHeadroom = (map["autoReframeHeadroom"] as? Number)?.toDouble()?.coerceIn(-0.25, 0.25) ?: 0.0,
            autoReframeSafeZones = (map["autoReframeSafeZones"] as? Boolean) ?: true,
            autoReframeDiagnosis = (map["autoReframeDiagnosis"] as? String).orEmpty(),
            autoReframeKeyframes = (map["autoReframeKeyframes"] as? List<*>)
                ?.mapNotNull { entry ->
                    @Suppress("UNCHECKED_CAST")
                    (entry as? Map<String, Any?>)?.let { AutoReframeKeyframe.fromMap(it) }
                }
                .orEmpty()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CaptionSegment(
    val captionId: String = "",
    val startMs: Long = 0L,
    val endMs: Long = 2500L,
    val text: String = "",
    val style: String = "NEON_KINETIC", // NEON_KINETIC, CINEMA, BOLD_REELS, MINIMAL_GLASS, YELLOW_POP, GLITCH_TITLE, STROKE_WHITE
    val language: String = "English",
    val itemType: String = "CAPTION", // CAPTION, STICKER
    val animation: String = "NONE", // NONE, TYPEWRITER, BOUNCE, FADE, GLOW_PULSE, ZOOM_POP
    val colorHex: Long = 0xFFFFFFFFL,
    val fontSizeScale: Double = 1.0,
    val posX: Double = 0.0, // -0.45..0.45 normalized
    val posY: Double = 0.34, // -0.45..0.45 normalized (positive = lower)
    val fontFamily: String = "MONTSERRAT",
    // Motion Tracking Attachment (Pin Text or Sticker to a tracked moving object on a clip)
    val trackedClipId: String = "",
    val trackOffsetX: Double = 0.0,      // -0.45..0.45 relative offset from tracked target center
    val trackOffsetY: Double = -0.14,    // -0.45..0.45 relative offset (default slightly above target)
    val trackFollowScale: Boolean = true,
    val trackFollowRotation: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "captionId" to captionId,
        "startMs" to startMs,
        "endMs" to endMs,
        "text" to text.take(180),
        "style" to style,
        "language" to language.take(32),
        "itemType" to itemType,
        "animation" to animation,
        "colorHex" to colorHex,
        "fontSizeScale" to fontSizeScale.coerceIn(0.6, 2.4),
        "posX" to posX.coerceIn(-0.45, 0.45),
        "posY" to posY.coerceIn(-0.45, 0.45),
        "fontFamily" to fontFamily.take(32),
        "trackedClipId" to trackedClipId.take(40),
        "trackOffsetX" to trackOffsetX.coerceIn(-0.45, 0.45),
        "trackOffsetY" to trackOffsetY.coerceIn(-0.45, 0.45),
        "trackFollowScale" to trackFollowScale,
        "trackFollowRotation" to trackFollowRotation
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): CaptionSegment = CaptionSegment(
            captionId = (map["captionId"] as? String).orEmpty(),
            startMs = (map["startMs"] as? Number)?.toLong() ?: 0L,
            endMs = (map["endMs"] as? Number)?.toLong() ?: 2500L,
            text = (map["text"] as? String).orEmpty(),
            style = (map["style"] as? String) ?: "NEON_KINETIC",
            language = (map["language"] as? String) ?: "English",
            itemType = (map["itemType"] as? String) ?: "CAPTION",
            animation = (map["animation"] as? String) ?: "NONE",
            colorHex = (map["colorHex"] as? Number)?.toLong() ?: 0xFFFFFFFFL,
            fontSizeScale = (map["fontSizeScale"] as? Number)?.toDouble() ?: 1.0,
            posX = (map["posX"] as? Number)?.toDouble() ?: 0.0,
            posY = (map["posY"] as? Number)?.toDouble() ?: 0.34,
            fontFamily = (map["fontFamily"] as? String) ?: "MONTSERRAT",
            trackedClipId = (map["trackedClipId"] as? String).orEmpty(),
            trackOffsetX = (map["trackOffsetX"] as? Number)?.toDouble()?.coerceIn(-0.45, 0.45) ?: 0.0,
            trackOffsetY = (map["trackOffsetY"] as? Number)?.toDouble()?.coerceIn(-0.45, 0.45) ?: -0.14,
            trackFollowScale = (map["trackFollowScale"] as? Boolean) ?: true,
            trackFollowRotation = (map["trackFollowRotation"] as? Boolean) ?: false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class KeyframePoint(
    val keyframeId: String = "",
    val timeMs: Long = 0L,
    val scale: Double = 1.0,
    val opacity: Double = 1.0,
    val rotationDeg: Double = 0.0,
    val offsetX: Double = 0.0,
    val offsetY: Double = 0.0,
    val clipId: String = "",
    val easingPreset: String = "LINEAR", // LINEAR, EASE_IN_OUT, EASE_OUT, EASE_IN, EASE_OUT_EXPO, OVERSHOOT, ELASTIC_POP, HOLD, CUSTOM...
    val bezierX1: Double = 0.25,
    val bezierY1: Double = 0.25,
    val bezierX2: Double = 0.75,
    val bezierY2: Double = 0.75
) {
    fun toMap(): Map<String, Any> = mapOf(
        "keyframeId" to keyframeId,
        "clipId" to clipId.take(40),
        "timeMs" to timeMs,
        "scale" to scale.coerceIn(0.25, 4.0),
        "opacity" to opacity.coerceIn(0.0, 1.0),
        "rotationDeg" to rotationDeg.coerceIn(-360.0, 360.0),
        "offsetX" to offsetX.coerceIn(-1.0, 1.0),
        "offsetY" to offsetY.coerceIn(-1.0, 1.0),
        "easingPreset" to easingPreset.take(32),
        "bezierX1" to bezierX1.coerceIn(0.0, 1.0),
        "bezierY1" to bezierY1.coerceIn(-0.8, 1.8),
        "bezierX2" to bezierX2.coerceIn(0.0, 1.0),
        "bezierY2" to bezierY2.coerceIn(-0.8, 1.8)
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): KeyframePoint = KeyframePoint(
            keyframeId = (map["keyframeId"] as? String).orEmpty(),
            clipId = (map["clipId"] as? String).orEmpty(),
            timeMs = (map["timeMs"] as? Number)?.toLong() ?: 0L,
            scale = (map["scale"] as? Number)?.toDouble() ?: 1.0,
            opacity = (map["opacity"] as? Number)?.toDouble() ?: 1.0,
            rotationDeg = (map["rotationDeg"] as? Number)?.toDouble() ?: 0.0,
            offsetX = (map["offsetX"] as? Number)?.toDouble() ?: 0.0,
            offsetY = (map["offsetY"] as? Number)?.toDouble() ?: 0.0,
            easingPreset = (map["easingPreset"] as? String) ?: "LINEAR",
            bezierX1 = (map["bezierX1"] as? Number)?.toDouble() ?: 0.25,
            bezierY1 = (map["bezierY1"] as? Number)?.toDouble() ?: 0.25,
            bezierX2 = (map["bezierX2"] as? Number)?.toDouble() ?: 0.75,
            bezierY2 = (map["bezierY2"] as? Number)?.toDouble() ?: 0.75
        )
    }
}

@Keep
@IgnoreExtraProperties
data class VideoProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Edit",
    val aspectRatio: String = "9:16",
    val durationMs: Long = 15000L,
    val activeLut: String = "none",
    val lutIntensity: Double = 0.85,
    val activeFilter: String = "none",
    val activeEffect: String = "none",
    val activeTransition: String = "none",
    val transitionDurationMs: Long = 0L,
    val playbackSpeed: Double = 1.0,
    val volume: Double = 1.0,
    val aiVoiceClean: Boolean = false,
    val beatSyncEnabled: Boolean = false,
    val stabilizationLevel: Double = 0.0,
    val motionBlurAmount: Double = 0.0,
    val exportResolution: String = "4K",
    val exportFps: Long = 60L,
    val exportFormat: String = "MP4_H264",
    val clips: List<TimelineClip> = emptyList(),
    val captions: List<CaptionSegment> = emptyList(),
    val keyframes: List<KeyframePoint> = emptyList(),
    val beatMarkersMs: List<Long> = emptyList(),
    val versionNumber: Long = 1L,
    val templateId: String? = null,
    val coverPreset: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectVersion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val versionNumber: Long = 1L,
    val label: String = "Checkpoint",
    val activeLut: String = "none",
    val activeEffect: String = "none",
    val clipCount: Long = 0L,
    val captionCount: Long = 0L,
    val clips: List<TimelineClip> = emptyList(),
    val captions: List<CaptionSegment> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class LutPreset(
    val id: String,
    val name: String,
    val category: String,
    val redScale: Float,
    val greenScale: Float,
    val blueScale: Float,
    val contrast: Float,
    val saturation: Float,
    val swatchHex: Long,
    val brightnessOffset: Float = 0f,
    val tintAlpha: Float = 0f,
    val vignetteStrength: Float = 0f
)

@Keep
@IgnoreExtraProperties
data class CustomLut(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Custom 3D LUT",
    val category: String = "Imported",
    val format: String = "CUBE_3D", // CUBE_3D, CUBE_1D, LUT_3DL, STUDIO_GRADE, HOLLYWOOD_PRESET
    val gridSize: Long = 33L,
    val sourceFileName: String = "",
    val redScale: Double = 1.0,
    val greenScale: Double = 1.0,
    val blueScale: Double = 1.0,
    val contrast: Double = 0.0,
    val saturation: Double = 0.0,
    val brightnessOffset: Double = 0.0,
    val swatchHex: Long = 0xFF00D4FFL,
    val shadowHex: Long = 0xFF102030L,
    val midtoneHex: Long = 0xFF7A6A58L,
    val highlightHex: Long = 0xFFFFE4C4L,
    val latticeRgb: List<Double> = emptyList(), // Compact 5x5x5 trilinear 3D lattice (up to 375 floats)
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toLutPreset(): LutPreset = LutPreset(
        id = id.ifBlank { "custom_lut" },
        name = name.ifBlank { "Custom 3D LUT" },
        category = category.ifBlank { "My Cloud LUTs" },
        redScale = redScale.toFloat().coerceIn(0.3f, 2.2f),
        greenScale = greenScale.toFloat().coerceIn(0.3f, 2.2f),
        blueScale = blueScale.toFloat().coerceIn(0.3f, 2.2f),
        contrast = contrast.toFloat().coerceIn(-0.8f, 1.0f),
        saturation = saturation.toFloat().coerceIn(-1.0f, 1.2f),
        swatchHex = swatchHex,
        brightnessOffset = brightnessOffset.toFloat().coerceIn(-80f, 80f),
        tintAlpha = 0.16f,
        vignetteStrength = 0.14f
    )
}

data class VisualEffectPreset(
    val id: String,
    val name: String,
    val category: String,
    val accentHex: Long,
    val badge: String,
    val effectType: String = "VIDEO", // VIDEO, BODY, PHOTO, AI
    val renderStyle: String = "GLOW",
    val secondaryHex: Long = 0xFFFF2D78L,
    val patternSeed: Int = 0
)

data class TransitionPreset(
    val id: String,
    val name: String,
    val category: String,
    val durationMs: Long,
    val transitionStyle: String = "MIX",
    val accentHex: Long = 0xFF00D4FFL
)

data class AudioEffectPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val pitchShift: Float = 1.0f
)

data class StickerPreset(
    val id: String,
    val label: String,
    val glyph: String,
    val category: String,
    val style: String,
    val colorHex: Long
)

data class SpeedCurvePreset(
    val id: String,
    val name: String,
    val points: List<Float>, // Normalized curve heights 0.2..1.0 for mini waveform preview
    val effectiveMultiplier: Double
)

data class AnimationPreset(
    val id: String,
    val name: String,
    val group: String,         // IN, OUT, COMBO
    val category: String = "Basic", // Trending, Basic, Light, Glitch, Mask, 3D, Vibration
    val motionStyle: String = "FADE",
    val accentHex: Long = 0xFF00D4FFL
)

data class SfxPreset(
    val id: String,
    val name: String,
    val category: String,
    val durationLabel: String
)

data class ArixoTemplate(
    val id: String,
    val title: String,
    val category: String, // Reels, Cinematic, Travel, Wedding, Birthday, Cyberpunk
    val aspectRatio: String,
    val durationMs: Long,
    val clipSlots: Int,
    val bpm: Int,
    val activeLut: String,
    val activeEffect: String,
    val activeTransition: String,
    val coverPreset: String,
    @DrawableRes val coverResId: Int,
    val sampleCaptions: List<String>,
    val description: String
)

enum class EditorToolCategory(val label: String) {
    EDIT("Edit"),
    VISUALS("LUTs & FX"),
    AUDIO("Audio"),
    CAPTIONS("Captions"),
    AI_TOOLS("AI Studio")
}

enum class AiEnhanceMode(val label: String, val instruction: String) {
    RETOUCH_RELIGHT(
        "AI Retouch & Relight",
        "Perform cinema-grade portrait retouching with balanced studio key light, subtle rim neon highlight, natural skin texture preservation, and high dynamic range."
    ),
    EYE_CONTACT(
        "AI Eye Contact",
        "Subtly adjust the subject's gaze to make natural, engaging direct eye contact with the camera while preserving exact identity and lighting."
    ),
    BG_REMOVE_CYBER(
        "AI Neon Backdrop",
        "Cleanly isolate the main foreground subject and replace the background with a sleek out-of-focus cyberpunk neon bokeh cinema studio backdrop."
    ),
    BG_REMOVE_STUDIO(
        "AI Clean Studio BG",
        "Cleanly isolate the main subject and replace the background with a refined minimalist dark obsidian cinema studio cyclorama with soft rim light."
    ),
    UPSCALE_4K(
        "AI 4K Enhance",
        "Sharpen fine details, remove compression artifacts and noise, improve micro-contrast, and deliver ultra-crisp 4K cinema-grade image clarity."
    ),
    EXPAND_FRAME(
        "AI Expand Frame",
        "Seamlessly outpaint and expand the surrounding environment with consistent cinematic lighting, depth of field, and atmospheric perspective."
    )
}

data class AiAutoCutPlan(
    val summary: String,
    val recommendedLut: String,
    val recommendedEffect: String,
    val recommendedTransition: String,
    val beatMarkersMs: List<Long>,
    val cuts: List<AiCutSegment>
)

data class AiCutSegment(
    val label: String,
    val startMs: Long,
    val endMs: Long,
    val speed: Double
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
