package com.example.ui.screens

import com.example.engine.SignatureTransition
import com.example.engine.SignatureTransitionRenderer
import com.example.engine.TransitionSpan
import com.example.engine.signatureCuts
import com.example.engine.cutTransitionAmount
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.model.CapCutMediaCatalog
import com.example.data.model.CaptionSegment
import com.example.data.model.CustomLut
import com.example.data.model.KeyframePoint
import com.example.data.model.StudioCatalog
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.AutoReframeEngine
import com.example.engine.ChromaKeyEngine
import com.example.engine.ColorGradingEngine
import com.example.engine.CustomLutEngine
import com.example.engine.EvaluatedAutoReframe
import com.example.engine.EvaluatedMotionTrack
import com.example.engine.EvaluatedStabilizeFrame
import com.example.engine.EvaluatedSubjectMask
import com.example.engine.GyroStabilizerEngine
import com.example.engine.KeyframeCurveEngine
import com.example.engine.MotionTrackingEngine
import com.example.engine.SpeedRampEngine
import com.example.engine.SubjectMaskEngine
import com.example.engine.SuperResolutionEngine
import com.example.engine.VideoExportEngine
import com.example.engine.VoiceChangerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.SubtitleFonts
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class InterpolatedTransform(
    val scale: Float,
    val opacity: Float,
    val rotationDeg: Float,
    val offsetX: Float,
    val offsetY: Float
)

@OptIn(UnstableApi::class)
@Composable
fun EditorPreviewCanvas(
    project: VideoProject,
    selectedClipId: String?,
    playheadMs: Long,
    playing: Boolean,
    fullScreen: Boolean,
    autoFrameEnabled: Boolean,
    onToggleFullScreen: () -> Unit,
    onTapPreview: () -> Unit = {},
    onTransformSelectedClip: (scaleDelta: Float, panXNorm: Float, panYNorm: Float, rotDelta: Float) -> Unit = { _, _, _, _ -> },
    onDragCaption: (captionId: String, dxNorm: Double, dyNorm: Double) -> Unit = { _, _, _ -> },
    onSelectCaption: (String) -> Unit = {},
    hidePipLayer: Boolean = false,
    hideCaptionsLayer: Boolean = false,
    hideFxLayer: Boolean = false,
    bypassColorGrade: Boolean = false,
    showSubjectMaskMatte: Boolean = false,
    onDragSubjectMask: (dxNorm: Double, dyNorm: Double) -> Unit = { _, _ -> },
    upscaleCompareActive: Boolean = false,
    upscaleSplitRatio: Float = 0.52f,
    onDragUpscaleSplit: (Float) -> Unit = {},
    chromaKeyMatteView: Boolean = false,
    chromaKeyEyedropperActive: Boolean = false,
    onPickChromaKeyPoint: (nx: Float, ny: Float) -> Unit = { _, _ -> },
    motionTrackReticleActive: Boolean = false,
    motionTrackShowPath: Boolean = true,
    onDragMotionTrackReticle: (nx: Float, ny: Float) -> Unit = { _, _ -> },
    stabilizeCompareBypass: Boolean = false,
    stabilizeShowHud: Boolean = false,
    autoReframeShowHud: Boolean = false,
    autoReframeCompareRaw: Boolean = false,
    customLuts: List<CustomLut> = emptyList(),
    modifier: Modifier = Modifier
) {
    val mainClips = remember(project.clips) { project.clips.filter { it.trackLayer == "MAIN" } }
    val previewSources = remember(mainClips) {
        mainClips.filter { it.mediaType == "VIDEO" && it.mediaUri.isNotBlank() && !it.chromaKeyEnabled }
            .map { clip ->
                val start = clip.trimStartMs.coerceAtLeast(0L)
                PreviewSource(clip.clipId, clip.mediaUri, start, clip.trimEndMs.coerceAtLeast(start + 1L))
            }
    }
    val overlayClips = remember(project.clips) { project.clips.filter { it.trackLayer == "OVERLAY" } }

    val activeClip: TimelineClip? = remember(mainClips, playheadMs) {
        mainClips.firstOrNull { playheadMs >= it.startMs && playheadMs < it.endMs }
            ?: mainClips.lastOrNull()?.takeIf { playheadMs >= it.endMs }
    }
    val activeOverlays: List<TimelineClip> = remember(overlayClips, playheadMs) {
        overlayClips.filter { playheadMs in it.startMs..it.endMs }
    }
    val activeCaptionsAndStickers: List<CaptionSegment> = remember(project.captions, playheadMs) {
        project.captions.filter { playheadMs in it.startMs..it.endMs }
    }

    val signature = remember(project.activeTransition) { SignatureTransition.forId(project.activeTransition) }
    val signatureRenderer = remember { SignatureTransitionRenderer() }
    val signatureBoundaries = remember(mainClips, signature, project.transitionDurationMs) {
        if (signature == null) emptyList() else signatureCuts(
            mainClips.filter { it.mediaUri.isNotBlank() }.sortedBy { it.startMs }
                .map { TransitionSpan(it.startMs, it.endMs) },
            project.transitionDurationMs.takeIf { it > 0L } ?: signature.durationMs
        )
    }
    val signatureAmount = cutTransitionAmount(playheadMs, signatureBoundaries)

    // Compute live transition intensity (0f..1f) whenever playhead crosses near a cut between main clips
    val transitionIntensity: Float = remember(mainClips, playheadMs, project.activeTransition) {
        if (signature != null || project.activeTransition == "none" || mainClips.size < 2) 0f
        else {
            val transDur = StudioCatalog.findTransition(project.activeTransition).durationMs.coerceAtLeast(250L).toFloat()
            val halfWindow = transDur / 2f
            var peak = 0f
            for (i in 0 until mainClips.lastIndex) {
                val cutMs = mainClips[i].endMs
                val dist = abs(playheadMs - cutMs).toFloat()
                if (dist < halfWindow) {
                    peak = maxOf(peak, 1f - (dist / halfWindow))
                }
            }
            peak.coerceIn(0f, 1f)
        }
    }

    // Interpolate keyframes smoothly across timeline
    val kfTransform = remember(project.keyframes, playheadMs, activeClip) {
        interpolateKeyframes(project.keyframes, playheadMs, activeClip)
    }

    val lut = remember(project.activeLut, project.activeFilter, customLuts) {
        if (project.activeLut != "none") CustomLutEngine.resolveLutPreset(project.activeLut, customLuts)
        else CustomLutEngine.resolveLutPreset(project.activeFilter, customLuts)
    }

    // Pro Color Grading ColorMatrix: 3D LUT + Exposure/RGB Curves + 3-Way Wheels + Vibrance/Saturation/Primary Adjust
    val colorMatrixFilter = remember(lut, project.lutIntensity, activeClip, bypassColorGrade) {
        ColorGradingEngine.buildProColorFilter(lut, project.lutIntensity.toFloat(), activeClip, bypassColorGrade)
            ?: SuperResolutionEngine.buildRealtimeNeuralClarityFilter(activeClip)
    }
    val neuralClarityFilter = remember(activeClip) {
        SuperResolutionEngine.buildRealtimeNeuralClarityFilter(activeClip)
    }

    val aspectFloat = when (project.aspectRatio) {
        "16:9" -> 16f / 9f
        "1:1" -> 1f
        "4:5" -> 4f / 5f
        "2.39:1" -> 2.39f
        else -> 9f / 16f
    }

    // Use the timeline phase instead of continuously invalidating a paused preview.
    val animPhase = ((playheadMs % 3200L) / 3200f) * (2.0 * PI).toFloat()

    val maskShape = when (activeClip?.maskShape) {
        "CIRCLE" -> CircleShape
        "RECTANGLE" -> RoundedCornerShape(18.dp)
        "FILMSTRIP" -> RoundedCornerShape(2.dp)
        else -> RoundedCornerShape(4.dp)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianVoid)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapPreview
            ),
        contentAlignment = Alignment.Center
    ) {
        // Aspect-Ratio Locked Preview Stage with Canvas Background + Interactive Pinch/Drag
        BoxWithConstraints(
            modifier = Modifier
                .padding(vertical = 4.dp, horizontal = 12.dp)
                .then(
                    if (aspectFloat < 1f) Modifier.fillMaxHeight().aspectRatio(aspectFloat, matchHeightConstraintsFirst = true)
                    else Modifier.fillMaxWidth().aspectRatio(aspectFloat)
                )
                .clip(maskShape)
                .background(
                    when (activeClip?.canvasBgMode) {
                        "COLOR" -> Color(activeClip.canvasColorHex)
                        "GRADIENT" -> Color(0xFF0A1024)
                        else -> Color(0xFF08080A)
                    }
                )
                .pointerInput(selectedClipId) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        val w = size.width.coerceAtLeast(1).toFloat()
                        val h = size.height.coerceAtLeast(1).toFloat()
                        if (abs(zoom - 1f) > 0.005f || abs(pan.x) > 0.5f || abs(pan.y) > 0.5f || abs(rotation) > 0.5f) {
                            onTransformSelectedClip(zoom, pan.x / w, pan.y / h, rotation)
                        }
                    }
                }
        ) {
            val frameW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val frameH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            // 1. Canvas Background Layer (Blur / Gradient)
            if (activeClip?.canvasBgMode == "BLUR") {
                Image(
                    painter = painterResource(id = StudioCatalog.coverDrawableFor(project.coverPreset)),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = 1.25f, scaleY = 1.25f, alpha = 0.65f)
                        .blur(18.dp)
                )
            } else if (activeClip?.canvasBgMode == "GRADIENT") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(activeClip.canvasColorHex).copy(alpha = 0.85f),
                                    Color(0xFF0A0A0E),
                                    NeonViolet.copy(alpha = 0.55f)
                                )
                            )
                        )
                )
            }

            // 2. Compute Live Clip Animation (In / Out / Combo) + Effect + Transition Motion
            val effectPreset = remember(project.activeEffect) { CapCutMediaCatalog.findEffect(project.activeEffect) }
            val transitionPreset = remember(project.activeTransition) { CapCutMediaCatalog.findTransition(project.activeTransition) }
            val clipAnim = remember(activeClip, playheadMs, animPhase, effectPreset, transitionPreset, transitionIntensity) {
                computeClipMotion(activeClip, playheadMs, animPhase, effectPreset.renderStyle, transitionPreset.transitionStyle, transitionIntensity)
            }

            val evaluatedGyro = remember(activeClip, playheadMs, stabilizeCompareBypass) {
                GyroStabilizerEngine.evaluateAtPlayhead(activeClip, playheadMs, stabilizeCompareBypass)
            }
            val evaluatedReframe = remember(activeClip, playheadMs, project.aspectRatio, autoReframeCompareRaw) {
                AutoReframeEngine.evaluateAtPlayhead(activeClip, playheadMs, project.aspectRatio, autoReframeCompareRaw)
            }

            val autoZoom = if (autoFrameEnabled) 1.08f else 1f
            val gyroZoom = if (evaluatedGyro.isActive) evaluatedGyro.zoomScale else 1f
            val reframeZoom = if (evaluatedReframe.isActive) evaluatedReframe.zoomScale else 1f
            val scaleX = kfTransform.scale * clipAnim.scaleX * autoZoom * gyroZoom * reframeZoom * (if (activeClip?.flipHorizontal == true) -1f else 1f)
            val scaleY = kfTransform.scale * clipAnim.scaleY * autoZoom * gyroZoom * reframeZoom
            val totalAlpha = (kfTransform.opacity * clipAnim.alpha * (activeClip?.opacity?.toFloat() ?: 1f)).coerceIn(0f, 1f)
            val transX = (kfTransform.offsetX + clipAnim.offsetX + evaluatedGyro.offsetX + evaluatedReframe.panX) * frameW
            val transY = (kfTransform.offsetY + clipAnim.offsetY + evaluatedGyro.offsetY + evaluatedReframe.panY) * frameH

            val isEffectBlur = effectPreset.renderStyle in setOf("BLUR_HALO", "BLUR_MOTION", "ZOOM_BLUR", "BLUR_EDGE", "DIAMOND_BLUR") ||
                (transitionPreset.transitionStyle == "BLUR_MIX" && transitionIntensity > 0.1f)

            val transformMod = Modifier
                .fillMaxSize()
                .then(if (isEffectBlur) Modifier.blur(4.dp) else Modifier)
                .graphicsLayer(
                    scaleX = scaleX,
                    scaleY = scaleY,
                    translationX = transX,
                    translationY = transY,
                    rotationZ = kfTransform.rotationDeg + clipAnim.rotationZ + evaluatedGyro.rollDeg,
                    rotationX = clipAnim.rotationX,
                    rotationY = clipAnim.rotationY + (evaluatedGyro.shearSkewX * 38f),
                    alpha = totalAlpha,
                    cameraDistance = 14f
                )

            // 3. Main Video / Photo / Studio Frame + Real-Time Feathered AI Subject Masking & Isolated BG Grading
            val hasRealVideo = activeClip != null && activeClip.mediaUri.isNotBlank() && activeClip.mediaType == "VIDEO"
            val hasRealImage = activeClip != null && activeClip.mediaUri.isNotBlank() && activeClip.mediaType != "VIDEO"
            val aiMaskActive = activeClip != null && activeClip.aiMaskEnabled && !bypassColorGrade
            val evaluatedMask = remember(activeClip, playheadMs, aiMaskActive) {
                if (aiMaskActive && activeClip != null) {
                    SubjectMaskEngine.evaluateMaskAt(activeClip, playheadMs)
                } else null
            }

            val liveRampSpeed = remember(activeClip, playheadMs) {
                SpeedRampEngine.evaluateSpeedAt(activeClip, playheadMs)
            }
            val hasSpeedRamp = remember(activeClip) {
                activeClip != null && (activeClip.speedCurve != "NONE" || activeClip.speedRampPoints.size >= 2)
            }
            val chromaActive = activeClip != null && activeClip.chromaKeyEnabled
            val evaluatedMotionTrack = remember(activeClip, playheadMs, motionTrackReticleActive) {
                if (activeClip != null && (activeClip.motionTrackEnabled || motionTrackReticleActive)) {
                    MotionTrackingEngine.evaluateTrackAtClip(activeClip, playheadMs)
                } else null
            }

            if (chromaActive && activeClip != null) {
                // Real-Time VFX Chroma Key Compositor:
                // Bottom Layer = Replacement Studio / Custom / AI Backdrop (or black in Alpha Matte View)
                // Top Layer    = Per-pixel YCbCr Chroma Keyed + Spill-Suppressed + Edge-Corrected Foreground (or AI Neural Composite)
                if (!chromaKeyMatteView) {
                    ChromaReplacementBackdropLayer(
                        clip = activeClip,
                        phase = animPhase
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black))
                }

                if (activeClip.chromaKeyAiCompositeUri.isNotBlank() && !chromaKeyMatteView) {
                    AsyncImage(
                        model = Uri.parse(activeClip.chromaKeyAiCompositeUri),
                        contentDescription = "AI Chroma Key Composite",
                        contentScale = ContentScale.Crop,
                        colorFilter = colorMatrixFilter,
                        modifier = transformMod
                    )
                } else {
                    val context = LocalContext.current
                    val quantizedTimeMs = (playheadMs / 400L) * 400L
                    val rawFrameBmp by produceState<Bitmap?>(
                        initialValue = null,
                        activeClip.clipId,
                        activeClip.mediaUri,
                        activeClip.mediaType,
                        project.coverPreset,
                        if (hasRealVideo) quantizedTimeMs else 0L
                    ) {
                        value = withContext(Dispatchers.IO) {
                            val extracted = if (activeClip.mediaUri.isNotBlank()) {
                                val localMs = (playheadMs - activeClip.startMs).coerceIn(0L, activeClip.durationMs)
                                VideoExportEngine.extractSampleFrame(
                                    context = context,
                                    uriString = activeClip.mediaUri,
                                    timeUs = (activeClip.trimStartMs + localMs) * 1000L
                                )
                            } else null
                            extracted ?: BitmapFactory.decodeResource(
                                context.resources,
                                StudioCatalog.coverDrawableFor(project.coverPreset)
                            )
                        }
                    }

                    val keyedBmp by produceState<Bitmap?>(
                        initialValue = null,
                        rawFrameBmp,
                        activeClip.chromaKeyColorHex,
                        activeClip.chromaKeySimilarity,
                        activeClip.chromaKeySmoothness,
                        activeClip.chromaKeySpillSuppression,
                        activeClip.chromaKeyEdgeChoke,
                        activeClip.chromaKeyEdgeFeather,
                        chromaKeyMatteView
                    ) {
                        val src = rawFrameBmp
                        value = if (src != null) {
                            ChromaKeyEngine.processChromaKeyBitmap(
                                source = src,
                                keyColorHex = activeClip.chromaKeyColorHex,
                                similarity = activeClip.chromaKeySimilarity.toFloat(),
                                smoothness = activeClip.chromaKeySmoothness.toFloat(),
                                spillSuppression = activeClip.chromaKeySpillSuppression.toFloat(),
                                edgeChoke = activeClip.chromaKeyEdgeChoke.toFloat(),
                                edgeFeather = activeClip.chromaKeyEdgeFeather.toFloat(),
                                matteViewOnly = chromaKeyMatteView
                            )
                        } else null
                    }

                    if (keyedBmp != null) {
                        Image(
                            bitmap = keyedBmp!!.asImageBitmap(),
                            contentDescription = "Chroma Keyed Subject",
                            contentScale = ContentScale.Crop,
                            colorFilter = if (chromaKeyMatteView) null else colorMatrixFilter,
                            modifier = transformMod
                        )
                    } else if (hasRealImage) {
                        AsyncImage(
                            model = Uri.parse(activeClip.mediaUri),
                            contentDescription = activeClip.label,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorMatrixFilter,
                            modifier = transformMod
                        )
                    }
                }
            } else if (hasRealVideo) {
                val hasRenderedVoiceWav = activeClip!!.voiceChangerEnabled && activeClip.voiceProcessedWavUri.isNotBlank()
                val liveVoicePitch = if (activeClip.voiceChangerEnabled) {
                    VoiceChangerEngine.semitonesToPitchRatio(activeClip.voicePitchSemitones.toFloat())
                } else 1.0f
                RealExoPlayerSurface(
                    sources = previewSources,
                    clipId = activeClip.clipId,
                    playing = playing && !activeClip.frozen,
                    speed = (project.playbackSpeed.toFloat() * liveRampSpeed).coerceIn(0.1f, 8.0f),
                    pitchLock = activeClip.speedRampPitchLock,
                    voicePitchMultiplier = liveVoicePitch,
                    volume = if (activeClip.muted || hasRenderedVoiceWav) 0f else project.volume.toFloat().coerceIn(0f, 1f),
                    clipLocalPositionMs = (playheadMs - activeClip.startMs).coerceAtLeast(0L),
                    modifier = transformMod
                )
                if (hasRenderedVoiceWav && !activeClip.muted) {
                    VoiceFxAudioHost(
                        wavUri = activeClip.voiceProcessedWavUri,
                        playing = playing && !activeClip.frozen,
                        speed = (project.playbackSpeed.toFloat() * liveRampSpeed).coerceIn(0.25f, 4.0f),
                        volume = project.volume.toFloat().coerceIn(0f, 1f),
                        clipLocalPositionMs = (playheadMs - activeClip.startMs).coerceAtLeast(0L)
                    )
                }
                if (!bypassColorGrade) {
                    if (lut.id != "none" && project.lutIntensity > 0.05) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(lut.swatchHex).copy(alpha = (0.16f * project.lutIntensity.toFloat())))
                        )
                    }
                    val surfaceGradeTint = remember(activeClip) {
                        ColorGradingEngine.buildVideoSurfaceGradeTint(activeClip)
                    }
                    if (surfaceGradeTint.alpha > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(surfaceGradeTint)
                        )
                    }
                    if (aiMaskActive && evaluatedMask != null) {
                        IsolatedVideoMaskBackgroundOverlay(
                            clip = activeClip,
                            mask = evaluatedMask,
                            phase = animPhase
                        )
                    }
                    val neuralTint = remember(activeClip) {
                        SuperResolutionEngine.buildVideoSurfaceClarityOverlayColor(activeClip)
                    }
                    if (neuralTint.alpha > 0.004f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(neuralTint)
                        )
                    }
                }
            } else if (aiMaskActive && activeClip != null && evaluatedMask != null) {
                // Dual-Layer Feathered Compositing:
                // Bottom Layer = Isolated Background (independent BG Blur + BG Color Grade + BG FX)
                // Top Layer    = Protected Subject (Gaussian-feathered DstIn/DstOut organic cutout)
                val bgColorFilter = remember(activeClip) {
                    SubjectMaskEngine.buildIsolatedBgColorFilter(activeClip)
                }
                val bgBlurDp = (activeClip.aiMaskBgBlur.toFloat() * 14f).coerceIn(0f, 16f).dp
                val bgMod = transformMod.then(if (bgBlurDp.value > 0.4f) Modifier.blur(bgBlurDp) else Modifier)

                if (hasRealImage) {
                    AsyncImage(
                        model = Uri.parse(activeClip.mediaUri),
                        contentDescription = activeClip.label,
                        contentScale = ContentScale.Crop,
                        colorFilter = bgColorFilter ?: colorMatrixFilter,
                        modifier = bgMod
                    )
                } else {
                    Image(
                        painter = painterResource(id = StudioCatalog.coverDrawableFor(project.coverPreset)),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = bgColorFilter ?: colorMatrixFilter,
                        modifier = bgMod
                    )
                }

                // Isolated Background FX Layer (sits strictly BEHIND the feathered subject cutout!)
                IsolatedBackgroundEffectsLayer(
                    clip = activeClip,
                    phase = animPhase
                )

                // Protected Feathered Subject Cutout Layer (CompositingStrategy.Offscreen + BlurMaskFilter + DstIn/DstOut)
                val subjectMaskMod = transformMod
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val w = size.width
                        val h = size.height
                        if (w > 2f && h > 2f && evaluatedMask.contourPoints.size >= 3) {
                            val nativePath = SubjectMaskEngine.buildNativeSmoothPath(evaluatedMask.contourPoints, w, h)
                            val featherPx = (evaluatedMask.feather * minOf(w, h) * 0.16f).coerceIn(0f, 64f)
                            val maskPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.WHITE
                                style = AndroidPaint.Style.FILL
                                xfermode = PorterDuffXfermode(
                                    if (evaluatedMask.invert) PorterDuff.Mode.DST_OUT else PorterDuff.Mode.DST_IN
                                )
                                if (featherPx > 0.6f) {
                                    maskFilter = BlurMaskFilter(featherPx, BlurMaskFilter.Blur.NORMAL)
                                }
                            }
                            drawContext.canvas.nativeCanvas.drawPath(nativePath, maskPaint)
                        }
                    }

                if (hasRealImage) {
                    AsyncImage(
                        model = Uri.parse(activeClip.mediaUri),
                        contentDescription = activeClip.label,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorMatrixFilter,
                        modifier = subjectMaskMod
                    )
                } else {
                    Image(
                        painter = painterResource(id = StudioCatalog.coverDrawableFor(project.coverPreset)),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorMatrixFilter,
                        modifier = subjectMaskMod
                    )
                }
            } else if (hasRealImage) {
                AsyncImage(
                    model = Uri.parse(activeClip!!.mediaUri),
                    contentDescription = activeClip.label,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorMatrixFilter,
                    modifier = transformMod
                )
            } else {
                Image(
                    painter = painterResource(id = StudioCatalog.coverDrawableFor(project.coverPreset)),
                    contentDescription = project.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorMatrixFilter,
                    modifier = transformMod
                )
            }

            // 4. PIP / OVERLAY Track Clips (Picture-in-Picture Layer with per-clip Keyframe Curve support!)
            if (!hidePipLayer) activeOverlays.forEach { ovl ->
                val isSelectedOvl = ovl.clipId == selectedClipId
                val ovlHasOwnKfs = remember(project.keyframes, ovl.clipId) {
                    project.keyframes.any { it.clipId == ovl.clipId }
                }
                val ovlKf = remember(project.keyframes, playheadMs, ovl, ovlHasOwnKfs) {
                    if (ovlHasOwnKfs) KeyframeCurveEngine.evaluateTransformAt(project.keyframes, playheadMs, ovl) else null
                }
                val ovlScale = (ovlKf?.scale ?: ovl.scale.toFloat()).coerceIn(0.20f, 2.5f)
                val ovlRawAlpha = ovlKf?.opacity ?: ovl.opacity.toFloat()
                val ovlAlpha = when (ovl.blendMode) {
                    "SCREEN", "LIGHTEN" -> (ovlRawAlpha * 0.78f)
                    "OVERLAY" -> (ovlRawAlpha * 0.72f)
                    "MULTIPLY" -> (ovlRawAlpha * 0.85f)
                    else -> ovlRawAlpha
                }.coerceIn(0f, 1f)
                val ovlOffsetX = ovlKf?.offsetX ?: ovl.offsetX.toFloat()
                val ovlOffsetY = ovlKf?.offsetY ?: ovl.offsetY.toFloat()
                val ovlRot = ovlKf?.rotationDeg ?: ovl.rotationDeg.toFloat()
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxSize(0.55f)
                        .graphicsLayer(
                            scaleX = ovlScale * (if (ovl.flipHorizontal) -1f else 1f),
                            scaleY = ovlScale,
                            translationX = ovlOffsetX * frameW,
                            translationY = ovlOffsetY * frameH,
                            rotationZ = ovlRot,
                            alpha = ovlAlpha
                        )
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (isSelectedOvl) Modifier.border(2.dp, InkPrimary, RoundedCornerShape(8.dp))
                            else Modifier
                        )
                ) {
                    if (ovl.mediaUri.isNotBlank() && ovl.mediaType != "VIDEO") {
                        AsyncImage(
                            model = Uri.parse(ovl.mediaUri),
                            contentDescription = ovl.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = StudioCatalog.coverDrawableFor("neon_reels")),
                            contentDescription = ovl.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // 5. Live Filter Tint/Vignette, Visual FX, Transition Flash/Burn, Animation Flash/Glitch/Mask, Grain, Mask Shapes
            if (!hideFxLayer) {
                VisualEffectOverlay(
                    lut = lut,
                    lutIntensity = if (bypassColorGrade) 0f else project.lutIntensity.toFloat(),
                    effectPreset = effectPreset,
                    transitionPreset = transitionPreset,
                    transitionIntensity = transitionIntensity,
                    animFlashAlpha = clipAnim.flashAlpha,
                    animGlitch = clipAnim.glitchIntensity,
                    animMaskStyle = clipAnim.maskStyle,
                    animMaskAmount = clipAnim.maskAmount,
                    maskShape = activeClip?.maskShape ?: "NONE",
                    phase = animPhase,
                    motionBlurAmount = project.motionBlurAmount.toFloat(),
                    vignetteAmount = if (bypassColorGrade) 0f else (activeClip?.vignette?.toFloat() ?: 0f),
                    grainAmount = if (bypassColorGrade) 0f else (activeClip?.grain?.toFloat() ?: 0f),
                    chromaKeyEnabled = activeClip?.chromaKeyEnabled == true
                )
            }

            if (!hideFxLayer && signature != null && signatureAmount > 0f) {
                Canvas(Modifier.fillMaxSize()) {
                    signatureRenderer.draw(drawContext.canvas.nativeCanvas, size.width, size.height, signature, signatureAmount)
                }
            }

            if (bypassColorGrade) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid.copy(alpha = 0.78f))
                        .border(1.dp, StudioAmber.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("preview_raw_bypass_badge")
                ) {
                    Text(
                        text = "RAW ORIGINAL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StudioAmber
                    )
                }
            }

            // 5B. Live AI Subject Mask Matte Inspector & Interactive Tracking Crosshair
            if (showSubjectMaskMatte && aiMaskActive && activeClip != null && evaluatedMask != null) {
                SubjectMaskTrackingHudOverlay(
                    clip = activeClip,
                    mask = evaluatedMask,
                    frameW = frameW,
                    frameH = frameH,
                    onDragSubjectMask = onDragSubjectMask
                )
            }

            if (aiMaskActive && activeClip != null && !bypassColorGrade) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid.copy(alpha = 0.78f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.80f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("preview_ai_mask_badge")
                ) {
                    val modeTag = if (activeClip.aiMaskInvert) "SUBJECT FX" else "BG ISOLATED"
                    Text(
                        text = "AI MASK · ${activeClip.aiMaskLabel.ifBlank { "Subject" }} · $modeTag",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                }
            }

            if (hasSpeedRamp && activeClip != null) {
                val speedColor = when {
                    liveRampSpeed < 0.92f -> NeonCyan
                    liveRampSpeed > 1.15f -> NeonMagenta
                    else -> StudioAmber
                }
                val rampTitle = SpeedRampEngine.findPreset(activeClip.speedCurve)?.name ?: "Speed Ramp"
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid.copy(alpha = 0.78f))
                        .border(1.dp, speedColor.copy(alpha = 0.80f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("preview_speed_ramp_badge")
                ) {
                    Text(
                        text = "⚡ ${SpeedRampEngine.formatSpeed(liveRampSpeed)} · $rampTitle",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = speedColor
                    )
                }
            }

            // 5B. Interactive Before / After Split-Screen 4K Neural Super-Resolution Comparison Curtain
            if (upscaleCompareActive && activeClip != null) {
                val splitFrac = upscaleSplitRatio.coerceIn(0.06f, 0.94f)
                val neuralPreviewUri = activeClip.aiUpscalePreviewUri
                val rightClipMod = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val splitX = size.width * splitFrac
                        clipRect(left = splitX, top = 0f, right = size.width, bottom = size.height) {
                            this@drawWithContent.drawContent()
                        }
                    }

                // Right side: Neural 4K Super-Resolved Master Frame (real gemini-nano-banana-2.1 output or live neural clarity)
                if (neuralPreviewUri.isNotBlank()) {
                    AsyncImage(
                        model = Uri.parse(neuralPreviewUri),
                        contentDescription = "AI 4K Neural Upscaled Frame",
                        contentScale = ContentScale.Crop,
                        modifier = rightClipMod
                    )
                } else if (hasRealImage) {
                    AsyncImage(
                        model = Uri.parse(activeClip.mediaUri),
                        contentDescription = "AI 4K Enhanced Frame",
                        contentScale = ContentScale.Crop,
                        colorFilter = neuralClarityFilter,
                        modifier = rightClipMod
                    )
                } else {
                    Image(
                        painter = painterResource(id = StudioCatalog.coverDrawableFor(project.coverPreset)),
                        contentDescription = "AI 4K Enhanced Frame",
                        contentScale = ContentScale.Crop,
                        colorFilter = neuralClarityFilter,
                        modifier = rightClipMod
                    )
                }

                // Draggable Split Divider Line + Circular Loupe Handle
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val nextRatio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.06f, 0.94f)
                                onDragUpscaleSplit(nextRatio)
                            }
                        }
                        .testTag("preview_upscale_split_overlay")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sx = size.width * splitFrac
                        drawLine(
                            color = NeonCyan,
                            start = Offset(sx, 0f),
                            end = Offset(sx, size.height),
                            strokeWidth = 3f
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.85f),
                            start = Offset(sx, 0f),
                            end = Offset(sx, size.height),
                            strokeWidth = 1.2f
                        )
                    }

                    // Draggable handle centered on the vertical divider
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (frameW * splitFrac - 16.dp.toPx()).roundToInt(),
                                    y = (frameH * 0.5f - 16.dp.toPx()).roundToInt()
                                )
                            }
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid.copy(alpha = 0.90f))
                            .border(1.8.dp, NeonCyan, CircleShape)
                            .testTag("preview_upscale_split_handle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = "Drag Before After split",
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Floating RAW vs AI 4K Corner Labels
                    val rawLbl = activeClip.aiUpscaleSourceRes.ifBlank { "RAW" }
                    val targetLbl = activeClip.aiUpscaleTargetRes.ifBlank { "4K" }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianVoid.copy(alpha = 0.82f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "BEFORE · $rawLbl",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianVoid.copy(alpha = 0.86f))
                            .border(1.dp, NeonCyan, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "AFTER · AI $targetLbl",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonCyan
                        )
                    }
                }
            } else if (activeClip?.aiUpscaleEnabled == true) {
                val targetLbl = activeClip.aiUpscaleTargetRes.ifBlank { "4K" }
                val scoreTag = if (activeClip.aiUpscaleScoreAfter > 0L) " · ${activeClip.aiUpscaleScoreAfter}" else ""
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid.copy(alpha = 0.80f))
                        .border(1.dp, StudioEmerald.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("preview_ai_upscale_badge")
                ) {
                    Text(
                        text = "✦ AI $targetLbl SR$scoreTag",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StudioEmerald
                    )
                }
            }

            // 5C. Chroma Key Status HUD & Interactive Tap-to-Sample Eyedropper Layer
            if (chromaActive && activeClip != null && !upscaleCompareActive) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid.copy(alpha = 0.82f))
                        .border(1.dp, Color(activeClip.chromaKeyColorHex).copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("preview_chroma_key_badge"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(activeClip.chromaKeyColorHex))
                    )
                    Text(
                        text = if (chromaKeyMatteView) " ALPHA MATTE" else " CHROMA · Despill ${(activeClip.chromaKeySpillSuppression * 100).roundToInt()}%",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StudioEmerald
                    )
                }
            }

            if (activeClip?.voiceChangerEnabled == true) {
                val vPreset = remember(activeClip.voicePresetId) {
                    VoiceChangerEngine.findPreset(activeClip.voicePresetId)
                }
                val stSign = if (activeClip.voicePitchSemitones >= 0.0) "+" else ""
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid.copy(alpha = 0.84f))
                        .border(1.dp, Color(vPreset.accentHex).copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("preview_voice_changer_badge"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(vPreset.accentHex))
                    )
                    Text(
                        text = " VOX · ${vPreset.name} (${stSign}${"%.1f".format(activeClip.voicePitchSemitones)}st)",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(vPreset.accentHex)
                    )
                }
            }

            if (chromaKeyEyedropperActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(2.dp, NeonCyan, maskShape)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onPickChromaKeyPoint(nx, ny)
                            }
                        }
                        .testTag("preview_chroma_eyedropper_overlay"),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianVoid.copy(alpha = 0.88f))
                            .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "TAP SCREEN COLOR TO SAMPLE",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonCyan
                        )
                    }
                }
            }

            // 5D. Interactive AI Motion Tracking Reticle & Trajectory Path HUD
            if (activeClip != null && evaluatedMotionTrack != null && (motionTrackReticleActive || (activeClip.motionTrackEnabled && motionTrackShowPath))) {
                MotionTrackHudOverlay(
                    clip = activeClip,
                    track = evaluatedMotionTrack,
                    interactiveReticle = motionTrackReticleActive,
                    showTrail = motionTrackShowPath,
                    phase = animPhase,
                    onMoveReticle = onDragMotionTrackReticle
                )
            }

            if (activeClip?.motionTrackEnabled == true && !bypassColorGrade) {
                val attachedCount = project.captions.count { it.trackedClipId == activeClip.clipId } +
                    if (activeClip.motionTrackAttachMask) 1 else 0
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = if (activeClip.aiUpscaleEnabled) 32.dp else 8.dp, end = 8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid.copy(alpha = 0.82f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("preview_motion_track_badge"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(NeonCyan)
                    )
                    Text(
                        text = " TRK · ${activeClip.motionTrackTargetLabel.ifBlank { "Target" }}" +
                            if (attachedCount > 0) " · $attachedCount PIN" else "",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeonCyan
                    )
                }
            }

            // 5E. Live Gyroscope Artificial Horizon & Safe-Crop Frame HUD
            if (activeClip != null && stabilizeShowHud && evaluatedGyro.isActive) {
                GyroStabilizerHudOverlay(
                    clip = activeClip,
                    gyro = evaluatedGyro,
                    bypassRaw = stabilizeCompareBypass
                )
            }

            if (activeClip?.stabilizeEnabled == true && !bypassColorGrade) {
                val badgeColor = if (stabilizeCompareBypass) StudioAmber else StudioEmerald
                val smoothLbl = if (activeClip.stabilizeShakeAfter > 0L) " ${activeClip.stabilizeShakeAfter}%" else ""
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = if (aiMaskActive) 32.dp else 8.dp, start = 8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid.copy(alpha = 0.84f))
                        .border(1.dp, badgeColor.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("preview_gyro_stabilize_badge"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                    )
                    Text(
                        text = if (stabilizeCompareBypass) {
                            " RAW SHAKY COMPARE"
                        } else {
                            " GYRO$smoothLbl · RS ${(activeClip.stabilizeRollingShutter * 100).roundToInt()}%"
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeColor
                    )
                }
            }

            // 5F. Live AI Auto-Reframe Subject Lock & Social Platform Safe-Zone HUD
            if (activeClip != null && autoReframeShowHud) {
                AutoReframeHudOverlay(
                    clip = activeClip,
                    projectAspectRatio = project.aspectRatio,
                    reframe = evaluatedReframe,
                    compareRaw = autoReframeCompareRaw
                )
            }

            if (activeClip?.autoReframeEnabled == true && !bypassColorGrade) {
                val platform = remember(activeClip.autoReframePlatform, project.aspectRatio) {
                    AutoReframeEngine.findPlatformByRatio(project.aspectRatio)
                }
                val badgeAccent = if (autoReframeCompareRaw) StudioAmber else Color(platform.accentHex)
                val subjLbl = activeClip.autoReframeSubjectLabel.ifBlank { "Subject" }.take(14)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid.copy(alpha = 0.84f))
                        .border(1.dp, badgeAccent.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("preview_auto_reframe_badge"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(badgeAccent)
                    )
                    Text(
                        text = if (autoReframeCompareRaw) {
                            " RAW ORIGINAL · ${project.aspectRatio}"
                        } else {
                            " AI REFRAME · ${project.aspectRatio} · $subjLbl"
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeAccent
                    )
                }
            }

            // 6. Live Animated & Draggable Text Captions + Stickers (supports Motion Track pinning!)
            if (!hideCaptionsLayer) activeCaptionsAndStickers.forEach { item ->
                val itemDur = (item.endMs - item.startMs).coerceAtLeast(300L).toFloat()
                val localProgress = ((playheadMs - item.startMs) / itemDur).coerceIn(0f, 1f)
                val pinnedClip = remember(item.trackedClipId, mainClips, activeClip) {
                    if (item.trackedClipId.isBlank()) null
                    else if (activeClip?.clipId == item.trackedClipId) activeClip
                    else mainClips.firstOrNull { it.clipId == item.trackedClipId }
                }
                val trackedTransform = remember(item, pinnedClip, playheadMs) {
                    if (pinnedClip != null && pinnedClip.motionTrackEnabled) {
                        val eval = MotionTrackingEngine.evaluateTrackAtClip(pinnedClip, playheadMs)
                        MotionTrackingEngine.computeTrackedOverlayTransform(
                            eval = eval,
                            offsetX = item.trackOffsetX,
                            offsetY = item.trackOffsetY,
                            followScale = item.trackFollowScale,
                            followRotation = item.trackFollowRotation
                        )
                    } else null
                }
                DraggableAnimatedOverlayItem(
                    item = item,
                    localProgress = localProgress,
                    animPhase = animPhase,
                    frameW = frameW,
                    frameH = frameH,
                    trackedPosX = trackedTransform?.normPosX,
                    trackedPosY = trackedTransform?.normPosY,
                    trackedScale = trackedTransform?.scaleMultiplier ?: 1f,
                    trackedRotationDeg = trackedTransform?.rotationDeg ?: 0f,
                    isMotionTracked = trackedTransform != null,
                    onSelect = { onSelectCaption(item.captionId) },
                    onDrag = { dx, dy -> onDragCaption(item.captionId, dx, dy) },
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        if (fullScreen) {
            IconButton(
                onClick = onToggleFullScreen,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(ObsidianVoid.copy(alpha = 0.72f))
                    .testTag("toggle_fullscreen_preview")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FullscreenExit,
                    contentDescription = "Exit full screen preview",
                    tint = InkPrimary
                )
            }
        }
    }
}

private fun interpolateKeyframes(
    keyframes: List<KeyframePoint>,
    playheadMs: Long,
    activeClip: TimelineClip?
): InterpolatedTransform {
    val evaluated = KeyframeCurveEngine.evaluateTransformAt(keyframes, playheadMs, activeClip)
    return InterpolatedTransform(
        scale = evaluated.scale,
        opacity = evaluated.opacity,
        rotationDeg = evaluated.rotationDeg,
        offsetX = evaluated.offsetX,
        offsetY = evaluated.offsetY
    )
}

private data class ClipMotionFrame(
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val alpha: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotationZ: Float = 0f,
    val rotationX: Float = 0f,
    val rotationY: Float = 0f,
    val flashAlpha: Float = 0f,
    val glitchIntensity: Float = 0f,
    val maskStyle: String = "NONE",
    val maskAmount: Float = 0f
)

private fun computeClipMotion(
    clip: TimelineClip?,
    playheadMs: Long,
    phase: Float,
    effectRenderStyle: String,
    transitionStyle: String,
    transPeak: Float
): ClipMotionFrame {
    var scaleX = 1f
    var scaleY = 1f
    var alpha = 1f
    var offsetX = 0f
    var offsetY = 0f
    var rotZ = 0f
    var rotX = 0f
    var rotY = 0f
    var flash = 0f
    var glitch = 0f
    var maskStyle = "NONE"
    var maskAmount = 0f

    if (clip != null) {
        val dur = clip.durationMs.coerceAtLeast(400L).toFloat()
        val localMs = (playheadMs - clip.startMs).coerceIn(0L, clip.durationMs).toFloat()
        val inT = (localMs / minOf(750f, dur * 0.42f)).coerceIn(0f, 1f)
        val outProgress = (1f - ((dur - localMs) / minOf(750f, dur * 0.42f))).coerceIn(0f, 1f)

        fun applyAnim(res: AnimationMotionResult) {
            scaleX *= res.scaleX
            scaleY *= res.scaleY
            alpha *= res.alpha
            offsetX += res.offsetX * 0.45f
            offsetY += res.offsetY * 0.45f
            rotZ += res.rotationZ
            rotX += res.rotationX
            rotY += res.rotationY
            flash = maxOf(flash, res.flashAlpha)
            glitch = maxOf(glitch, res.glitchIntensity)
            if (res.maskAmount > maskAmount && res.maskStyle != "NONE") {
                maskStyle = res.maskStyle
                maskAmount = res.maskAmount
            }
        }

        if (clip.animationIn != "NONE") {
            val p = CapCutMediaCatalog.findAnimation(clip.animationIn, "IN")
            if (p != null) applyAnim(computeAnimationMotion(p.motionStyle, "IN", inT, phase))
        }
        if (clip.animationOut != "NONE" && outProgress > 0.01f) {
            val p = CapCutMediaCatalog.findAnimation(clip.animationOut, "OUT")
            if (p != null) applyAnim(computeAnimationMotion(p.motionStyle, "OUT", outProgress, phase))
        }
        if (clip.animationCombo != "NONE") {
            val p = CapCutMediaCatalog.findAnimation(clip.animationCombo, "COMBO")
            if (p != null) applyAnim(computeAnimationMotion(p.motionStyle, "COMBO", 0.5f, phase))
        }
    }

    // Active Visual Effect motion
    when (effectRenderStyle) {
        "PARALLAX_3D" -> {
            rotZ += sin(phase) * 3f
            rotY += cos(phase) * 11f
        }
        "ORBIT_3D" -> {
            val s = 1.06f + sin(phase * 2f) * 0.05f
            scaleX *= s; scaleY *= s
            rotY += sin(phase) * 16f
        }
        "TILT_3D" -> {
            rotX += cos(phase) * 8f
            rotY += sin(phase) * 14f
        }
        "SHAKE_CAM" -> {
            offsetX += sin(phase * 7f) * 0.018f
            offsetY += cos(phase * 9f) * 0.015f
            rotZ += sin(phase * 5f) * 1.6f
        }
        "SHAKE_SOFT" -> {
            offsetX += sin(phase * 3f) * 0.008f
            offsetY += cos(phase * 3.5f) * 0.008f
        }
        "SWING_PENDULUM" -> rotZ += sin(phase * 2f) * 6f
        "ZOOM_PULSE_FX", "BASS_PULSE" -> {
            val s = 1.03f + abs(sin(phase * 3f)) * 0.07f
            scaleX *= s; scaleY *= s
        }
        "FISHEYE", "SWIRL_RING" -> {
            scaleX *= 1.12f; scaleY *= 1.12f
        }
        "WAVE_WARP" -> {
            scaleX *= (1.03f + sin(phase * 2.5f) * 0.05f)
            scaleY *= (1.03f - sin(phase * 2.5f) * 0.05f)
        }
    }

    // Active Transition cut motion
    if (transPeak > 0.01f) {
        when (transitionStyle) {
            "MIX", "BLUR_MIX" -> alpha *= (1f - transPeak * 0.55f)
            "PULL_IN", "ZOOM_WARP", "BOX_ZOOM" -> {
                val s = 1f + transPeak * 0.42f
                scaleX *= s; scaleY *= s
            }
            "PULL_OUT" -> {
                val s = 1f - transPeak * 0.28f
                scaleX *= s; scaleY *= s
            }
            "SLIDE_LEFT" -> offsetX -= transPeak * 0.32f
            "SLIDE_RIGHT", "WIPE_RIGHT" -> offsetX += transPeak * 0.32f
            "SLIDE_UP", "FILM_ROLL" -> offsetY -= transPeak * 0.32f
            "SLIDE_DOWN" -> offsetY += transPeak * 0.32f
            "SPIN_CW" -> rotZ += transPeak * 55f
            "SPIN_CCW" -> rotZ -= transPeak * 55f
            "CUBE_3D", "PAGE_3D" -> rotY += transPeak * 48f
            "FLIP_3D_V" -> rotX += transPeak * 48f
            "STRETCH_CUT" -> {
                scaleX *= (1f + transPeak * 0.55f)
                scaleY *= (1f - transPeak * 0.18f)
            }
            "GLITCH_CUT", "SLICE_GLITCH", "SHAKE_CUT" -> offsetX += sin(transPeak * 30f) * 0.05f
        }
    }

    return ClipMotionFrame(scaleX, scaleY, alpha, offsetX, offsetY, rotZ, rotX, rotY, flash, glitch, maskStyle, maskAmount)
}


private class PreviewPlaylistState {
    var items: List<MediaItem>? = null
    var clipId: String? = null
    var playing: Boolean? = null
}

private data class PreviewSource(val id: String, val uri: String, val startMs: Long, val endMs: Long)

@OptIn(UnstableApi::class)
@Composable
private fun RealExoPlayerSurface(
    sources: List<PreviewSource>,
    clipId: String,
    playing: Boolean,
    speed: Float,
    pitchLock: Boolean = true,
    voicePitchMultiplier: Float = 1.0f,
    volume: Float,
    clipLocalPositionMs: Long,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember(context) {
        ExoPlayer.Builder(context).setPauseAtEndOfMediaItems(true).build().apply {
            setPreloadConfiguration(ExoPlayer.PreloadConfiguration(1_500_000L))
        }
    }
    val items = remember(sources) {
        sources.map { source ->
            MediaItem.Builder()
                .setMediaId(source.id)
                .setUri(Uri.parse(source.uri))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(source.startMs)
                        .setEndPositionMs(source.endMs)
                        .build()
                )
                .build()
        }
    }
    val index = remember(sources, clipId) { sources.indexOfFirst { it.id == clipId } }
    val loaded = remember(player) { PreviewPlaylistState() }

    LaunchedEffect(items, index, clipLocalPositionMs, playing, speed, pitchLock, voicePitchMultiplier, volume) {
        if (index < 0) return@LaunchedEffect
        val source = sources[index]
        val target = clipLocalPositionMs.coerceIn(0L, source.endMs - source.startMs - 1L)
        val playlistChanged = loaded.items != items
        val clipChanged = loaded.clipId != clipId
        val playChanged = loaded.playing != playing
        val basePitch = if (pitchLock) 1.0f else speed.coerceIn(0.5f, 2.0f)
        val combinedPitch = (basePitch * voicePitchMultiplier).coerceIn(0.45f, 2.2f)
        val params = PlaybackParameters(speed.coerceIn(0.1f, 8.0f), combinedPitch)
        if (player.playbackParameters != params) player.playbackParameters = params
        if (player.volume != volume) player.volume = volume
        when {
            playlistChanged -> {
                player.setMediaItems(items, index, target)
                player.prepare()
                loaded.items = items
            }
            clipChanged || player.currentMediaItemIndex != index -> player.seekTo(index, target)
            abs(player.currentPosition - target) > (if (playing) 180L else 0L) &&
                !(playing && !player.playWhenReady && !playChanged) -> player.seekTo(index, target)
        }
        // Only re-arm at a play/pause or clip change; a frame tick must not override
        // ExoPlayer's pause at a trimmed end before the timeline reaches the cut.
        if (playlistChanged || clipChanged || playChanged) player.playWhenReady = playing
        loaded.clipId = clipId
        loaded.playing = playing
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                this.player = player
            }
        },
        update = { view ->
            if (view.player != player) view.player = player
        },
        modifier = modifier
    )
}

@Composable
private fun VisualEffectOverlay(
    lut: com.example.data.model.LutPreset,
    lutIntensity: Float,
    effectPreset: com.example.data.model.VisualEffectPreset,
    transitionPreset: com.example.data.model.TransitionPreset,
    transitionIntensity: Float,
    animFlashAlpha: Float,
    animGlitch: Float,
    animMaskStyle: String,
    animMaskAmount: Float,
    maskShape: String,
    phase: Float,
    motionBlurAmount: Float,
    vignetteAmount: Float,
    grainAmount: Float,
    chromaKeyEnabled: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 0. Live Filter/LUT Mood Wash + Signature Vignette (matches thumbnail look!)
        if (lut.id != "none" && lutIntensity > 0.03f) {
            if (lut.tintAlpha > 0.01f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(lut.swatchHex).copy(alpha = (lut.tintAlpha * lutIntensity).coerceAtMost(0.42f)),
                            Color.Transparent,
                            Color(lut.swatchHex).copy(alpha = (lut.tintAlpha * 0.55f * lutIntensity).coerceAtMost(0.28f))
                        )
                    )
                )
            }
            if (lut.vignetteStrength > 0.02f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = (lut.vignetteStrength * lutIntensity).coerceAtMost(0.85f))),
                        center = Offset(w / 2f, h / 2f),
                        radius = maxOf(w, h) * 0.65f
                    )
                )
            }
        }

        // 1. Live CapCut Visual Effect Engine (all 250+ unique effects!)
        if (effectPreset.id != "none") {
            drawEffectVisualStyle(
                renderStyle = effectPreset.renderStyle,
                accent = Color(effectPreset.accentHex),
                secondary = Color(effectPreset.secondaryHex),
                phase = phase,
                isThumbnail = false,
                seed = effectPreset.patternSeed
            )
            // Split-screen grid dividers on main preview
            when (effectPreset.renderStyle) {
                "SPLIT_2" -> drawLine(Color.White.copy(alpha = 0.85f), Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 3f)
                "SPLIT_2H" -> drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 3f)
                "SPLIT_3" -> {
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 3f)
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 3f)
                }
                "SPLIT_4" -> {
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 3f)
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 3f)
                }
                "SPLIT_6" -> {
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 3f)
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 3f)
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 3f)
                }
                "SPLIT_9" -> {
                    for (i in 1..2) {
                        drawLine(Color.White.copy(alpha = 0.8f), Offset(w * i / 3f, 0f), Offset(w * i / 3f, h), strokeWidth = 2.5f)
                        drawLine(Color.White.copy(alpha = 0.8f), Offset(0f, h * i / 3f), Offset(w, h * i / 3f), strokeWidth = 2.5f)
                    }
                }
            }
        }

        // 2. Live Transition Overlay at Cut Boundary (all 98+ transitions!)
        if (transitionIntensity > 0.02f && transitionPreset.id != "none") {
            drawTransitionPeakOverlay(
                style = transitionPreset.transitionStyle,
                accent = Color(transitionPreset.accentHex),
                peak = transitionIntensity,
                t = transitionIntensity
            )
        }

        // 3. Live Animation Light / Glitch / Distinct Mask overlays
        if (animFlashAlpha > 0.02f) {
            drawRect(Color.White.copy(alpha = animFlashAlpha.coerceIn(0f, 0.75f)))
        }
        if (animGlitch > 0.02f) {
            val band = ((phase * 0.25f) % 0.85f) * h
            drawRect(NeonCyan.copy(alpha = 0.30f * animGlitch), Offset(0f, band), Size(w, 10f))
            drawRect(NeonMagenta.copy(alpha = 0.30f * animGlitch), Offset(0f, (band + 18f) % h), Size(w, 7f))
        }
        if (animMaskAmount > 0.02f && animMaskStyle != "NONE") {
            drawAnimationMaskOverlay(animMaskStyle, animMaskAmount, NeonCyan)
        }

        // Mask Shapes
        when (maskShape) {
            "VIGNETTE" -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                        center = Offset(w / 2f, h / 2f),
                        radius = maxOf(w, h) * 0.58f
                    )
                )
            }
            "SPLIT" -> {
                drawRect(color = Color.Black.copy(alpha = 0.92f), topLeft = Offset(0f, 0f), size = Size(w, h * 0.14f))
                drawRect(color = Color.Black.copy(alpha = 0.92f), topLeft = Offset(0f, h * 0.86f), size = Size(w, h * 0.14f))
            }
            "HEART", "STAR" -> {
                // Stylized center spotlight cutout frame
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.88f)),
                        center = Offset(w / 2f, h / 2f),
                        radius = minOf(w, h) * 0.48f
                    )
                )
                val cx = w / 2f
                val cy = h / 2f
                val r = minOf(w, h) * 0.36f
                val path = Path().apply {
                    if (maskShape == "STAR") {
                        for (i in 0 until 10) {
                            val angle = (i * 36.0 - 90.0) * PI / 180.0
                            val rad = if (i % 2 == 0) r else r * 0.45f
                            val px = cx + (cos(angle) * rad).toFloat()
                            val py = cy + (sin(angle) * rad).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    } else {
                        moveTo(cx, cy + r * 0.65f)
                        cubicTo(cx - r * 1.1f, cy, cx - r * 0.6f, cy - r * 0.85f, cx, cy - r * 0.25f)
                        cubicTo(cx + r * 0.6f, cy - r * 0.85f, cx + r * 1.1f, cy, cx, cy + r * 0.65f)
                        close()
                    }
                }
                drawPath(path, color = NeonCyan.copy(alpha = 0.45f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
            }
        }

        // Pro Adjust: Vignette Slider
        if (vignetteAmount > 0.02f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = (vignetteAmount * 0.88f).coerceAtMost(0.92f))),
                    center = Offset(w / 2f, h / 2f),
                    radius = maxOf(w, h) * 0.62f
                )
            )
        }

        // Pro Adjust: Film Grain
        if (grainAmount > 0.05f) {
            val dots = (grainAmount * 90).toInt().coerceIn(8, 90)
            for (i in 0 until dots) {
                val gx = ((i * 131f + phase * 89f) % w)
                val gy = ((i * 197f + phase * 53f) % h)
                drawCircle(
                    color = if (i % 2 == 0) Color.White.copy(alpha = grainAmount * 0.28f) else Color.Black.copy(alpha = grainAmount * 0.28f),
                    radius = 1.6f,
                    center = Offset(gx, gy)
                )
            }
        }

        if (chromaKeyEnabled) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF00E676).copy(alpha = 0.12f), Color.Transparent, Color(0xFF00D4FF).copy(alpha = 0.14f))
                )
            )
        }

        if (motionBlurAmount > 0.15f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(
                        NeonViolet.copy(alpha = motionBlurAmount * 0.18f),
                        Color.Transparent,
                        NeonCyan.copy(alpha = motionBlurAmount * 0.18f)
                    )
                )
            )
        }
    }
}

@Composable
private fun DraggableAnimatedOverlayItem(
    item: CaptionSegment,
    localProgress: Float,
    animPhase: Float,
    frameW: Float,
    frameH: Float,
    trackedPosX: Float? = null,
    trackedPosY: Float? = null,
    trackedScale: Float = 1f,
    trackedRotationDeg: Float = 0f,
    isMotionTracked: Boolean = false,
    onSelect: () -> Unit,
    onDrag: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayText = if (item.animation == "TYPEWRITER") {
        val count = ((localProgress * 1.4f).coerceIn(0.15f, 1f) * item.text.length).roundToInt().coerceAtLeast(1)
        item.text.take(count)
    } else item.text

    val animScale = when (item.animation) {
        "BOUNCE" -> if (localProgress < 0.22f) 0.65f + (localProgress / 0.22f) * 0.45f else 1f
        "ZOOM_POP" -> 0.94f + abs(sin(animPhase * 2f)) * 0.12f
        else -> 1f
    }
    val animAlpha = when (item.animation) {
        "FADE" -> (localProgress * 3.5f).coerceIn(0f, 1f)
        "GLOW_PULSE" -> 0.72f + abs(sin(animPhase * 2.5f)) * 0.28f
        else -> 1f
    }

    val bgColor = when (item.style) {
        "NEON_KINETIC" -> ObsidianVoid.copy(alpha = 0.84f)
        "BOLD_REELS" -> NeonMagenta.copy(alpha = 0.92f)
        "YELLOW_POP" -> Color(0xFFFFE600).copy(alpha = 0.95f)
        "MINIMAL_GLASS" -> Color.White.copy(alpha = 0.24f)
        "STROKE_WHITE" -> Color.Black.copy(alpha = 0.45f)
        "GLITCH_TITLE" -> Color(0xFF140826).copy(alpha = 0.90f)
        else -> Color.Black.copy(alpha = 0.76f)
    }
    val textColor = when (item.style) {
        "YELLOW_POP" -> Color.Black
        "NEON_KINETIC" -> Color(item.colorHex)
        "CINEMA" -> StudioAmber
        else -> Color(item.colorHex)
    }

    val effectiveX = trackedPosX?.toDouble() ?: item.posX
    val effectiveY = trackedPosY?.toDouble() ?: item.posY
    val xPx = (effectiveX * frameW).roundToInt()
    val yPx = (effectiveY * frameH).roundToInt()
    val finalScale = (animScale * trackedScale).coerceIn(0.35f, 2.8f)

    Box(
        modifier = modifier
            .offset { IntOffset(xPx, yPx) }
            .graphicsLayer(
                scaleX = finalScale,
                scaleY = finalScale,
                rotationZ = trackedRotationDeg,
                alpha = animAlpha
            )
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .then(
                when {
                    isMotionTracked -> Modifier.border(1.4.dp, NeonCyan.copy(alpha = 0.92f), RoundedCornerShape(8.dp))
                    item.style == "NEON_KINETIC" || item.style == "GLITCH_TITLE" -> Modifier.border(1.2.dp, NeonCyan.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                    item.style == "STROKE_WHITE" -> Modifier.border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                    else -> Modifier
                }
            )
            .pointerInput(item.captionId) {
                detectDragGestures(
                    onDragStart = { onSelect() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(
                            (dragAmount.x / frameW).toDouble(),
                            (dragAmount.y / frameH).toDouble()
                        )
                    }
                )
            }
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = displayText,
            color = textColor,
            fontFamily = if (item.itemType == "STICKER") androidx.compose.ui.text.font.FontFamily.SansSerif else SubtitleFonts.fontFamilyFor(item.fontFamily),
            fontSize = ((if (item.itemType == "STICKER") 15f else 14f) * item.fontSizeScale.toFloat()).sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MotionTrackHudOverlay(
    clip: TimelineClip,
    track: EvaluatedMotionTrack,
    interactiveReticle: Boolean,
    showTrail: Boolean,
    phase: Float,
    onMoveReticle: (nx: Float, ny: Float) -> Unit
) {
    val dragMod = if (interactiveReticle) {
        Modifier
            .pointerInput(clip.clipId) {
                detectTapGestures { pos ->
                    val nx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                    val ny = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                    onMoveReticle(nx, ny)
                }
            }
            .pointerInput(clip.clipId, "drag") {
                detectDragGestures { change, _ ->
                    change.consume()
                    val pos = change.position
                    val nx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                    val ny = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                    onMoveReticle(nx, ny)
                }
            }
    } else Modifier

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .then(dragMod)
            .testTag("preview_motion_track_hud")
    ) {
        val w = size.width
        val h = size.height
        val cx = track.x * w
        val cy = track.y * h
        val bw = (track.boxW * w).coerceIn(44f, w * 0.85f)
        val bh = (track.boxH * h).coerceIn(44f, h * 0.85f)

        // 1. Glowing Trajectory Path + Keyframe Nodes
        if (showTrail && track.trailPoints.size >= 2) {
            val trailPath = Path().apply {
                track.trailPoints.forEachIndexed { idx, (tx, ty) ->
                    val px = tx * w
                    val py = ty * h
                    if (idx == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            drawPath(
                path = trailPath,
                color = NeonCyan.copy(alpha = 0.25f),
                style = Stroke(width = 7f, cap = StrokeCap.Round)
            )
            drawPath(
                path = trailPath,
                color = NeonCyan.copy(alpha = 0.88f),
                style = Stroke(
                    width = 2.4f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), phase * 18f)
                )
            )
            track.keyframeMarkers.forEach { (kx, ky) ->
                val px = kx * w
                val py = ky * h
                drawCircle(ObsidianVoid, radius = 5.5f, center = Offset(px, py))
                drawCircle(StudioAmber, radius = 3.5f, center = Offset(px, py))
            }
        }

        // 2. Sci-Fi Corner-Bracket Target Reticle Box
        val left = (cx - bw * 0.5f).coerceIn(4f, w - 20f)
        val top = (cy - bh * 0.5f).coerceIn(4f, h - 20f)
        val right = (cx + bw * 0.5f).coerceIn(left + 16f, w - 4f)
        val bottom = (cy + bh * 0.5f).coerceIn(top + 16f, h - 4f)
        val corner = minOf(bw, bh) * 0.24f
        val reticleColor = if (interactiveReticle) NeonCyan else StudioAmber
        val pulse = 0.72f + 0.28f * sin(phase * 2.2f)

        // Soft fill
        drawRect(
            color = reticleColor.copy(alpha = if (interactiveReticle) 0.11f else 0.06f),
            topLeft = Offset(left, top),
            size = Size(right - left, bottom - top)
        )
        // Thin inner dashed box
        drawRect(
            color = reticleColor.copy(alpha = 0.45f * pulse),
            topLeft = Offset(left, top),
            size = Size(right - left, bottom - top),
            style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        )

        // 4 Bright Corner L-Brackets
        val strokeW = if (interactiveReticle) 3.4f else 2.6f
        // Top-Left
        drawLine(reticleColor, Offset(left, top), Offset(left + corner, top), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(reticleColor, Offset(left, top), Offset(left, top + corner), strokeWidth = strokeW, cap = StrokeCap.Round)
        // Top-Right
        drawLine(reticleColor, Offset(right, top), Offset(right - corner, top), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(reticleColor, Offset(right, top), Offset(right, top + corner), strokeWidth = strokeW, cap = StrokeCap.Round)
        // Bottom-Left
        drawLine(reticleColor, Offset(left, bottom), Offset(left + corner, bottom), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(reticleColor, Offset(left, bottom), Offset(left, bottom - corner), strokeWidth = strokeW, cap = StrokeCap.Round)
        // Bottom-Right
        drawLine(reticleColor, Offset(right, bottom), Offset(right - corner, bottom), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(reticleColor, Offset(right, bottom), Offset(right, bottom - corner), strokeWidth = strokeW, cap = StrokeCap.Round)

        // Center Crosshair Lock
        drawCircle(reticleColor.copy(alpha = 0.28f * pulse), radius = 15f, center = Offset(cx, cy))
        drawCircle(reticleColor, radius = 9f, center = Offset(cx, cy), style = Stroke(width = 2f))
        drawLine(Color.White, Offset(cx - 13f, cy), Offset(cx + 13f, cy), strokeWidth = 1.5f)
        drawLine(Color.White, Offset(cx, cy - 13f), Offset(cx, cy + 13f), strokeWidth = 1.5f)
        drawCircle(Color.White, radius = 2.6f, center = Offset(cx, cy))
    }
}

@Composable
private fun GyroStabilizerHudOverlay(
    clip: TimelineClip,
    gyro: EvaluatedStabilizeFrame,
    bypassRaw: Boolean
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .testTag("preview_gyro_hud_overlay")
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val accent = if (bypassRaw) StudioAmber else StudioEmerald

        // 1. Safe-Crop Dynamic Margin Border
        val insetFrac = (clip.stabilizeCropMargin.toFloat() * 0.42f).coerceIn(0.02f, 0.14f)
        val padX = w * insetFrac
        val padY = h * insetFrac
        drawRect(
            color = accent.copy(alpha = 0.55f),
            topLeft = Offset(padX, padY),
            size = Size(w - padX * 2f, h - padY * 2f),
            style = Stroke(width = 1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        )

        // 2. Artificial Horizon Level Bar (tilts with residual roll)
        val rollRad = (gyro.horizonDeg * PI.toFloat()) / 180f
        val halfBar = minOf(w, h) * 0.28f
        val dx = cos(rollRad) * halfBar
        val dy = sin(rollRad) * halfBar

        // Reference true-zero tick marks
        drawLine(Color.White.copy(alpha = 0.45f), Offset(cx - halfBar - 14f, cy), Offset(cx - halfBar - 4f, cy), strokeWidth = 2f)
        drawLine(Color.White.copy(alpha = 0.45f), Offset(cx + halfBar + 4f, cy), Offset(cx + halfBar + 14f, cy), strokeWidth = 2f)

        // Live horizon gimbal bar
        drawLine(
            color = accent.copy(alpha = 0.90f),
            start = Offset(cx - dx, cy - dy),
            end = Offset(cx - dx * 0.24f, cy - dy * 0.24f),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent.copy(alpha = 0.90f),
            start = Offset(cx + dx * 0.24f, cy + dy * 0.24f),
            end = Offset(cx + dx, cy + dy),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
        // Center gimbal reticle ring
        drawCircle(accent.copy(alpha = 0.85f), radius = 10f, center = Offset(cx, cy), style = Stroke(width = 1.8f))
        drawCircle(Color.White, radius = 2.4f, center = Offset(cx, cy))

        // 3. Rolling-Shutter Vertical Plumb Lines (show CMOS skew compensation)
        val skewPx = gyro.shearSkewX * w * 1.4f
        val vTop = h * 0.22f
        val vBot = h * 0.78f
        drawLine(
            color = NeonCyan.copy(alpha = 0.50f),
            start = Offset(w * 0.22f - skewPx, vTop),
            end = Offset(w * 0.22f + skewPx, vBot),
            strokeWidth = 1.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
        )
        drawLine(
            color = NeonCyan.copy(alpha = 0.50f),
            start = Offset(w * 0.78f - skewPx, vTop),
            end = Offset(w * 0.78f + skewPx, vBot),
            strokeWidth = 1.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
        )
    }
}

@Composable
private fun IsolatedBackgroundEffectsLayer(
    clip: TimelineClip,
    phase: Float
) {
    val bgTint = remember(clip.aiMaskBgEffect, clip.aiMaskBgIntensity) {
        SubjectMaskEngine.buildBgEffectTintColor(clip)
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val intensity = clip.aiMaskBgIntensity.toFloat().coerceIn(0f, 1f)
        if (bgTint.alpha > 0.005f) {
            drawRect(bgTint)
        }
        when (clip.aiMaskBgEffect) {
            "BG_CYBER" -> {
                drawRect(
                    Brush.linearGradient(
                        listOf(
                            NeonCyan.copy(alpha = 0.28f * intensity),
                            Color.Transparent,
                            NeonMagenta.copy(alpha = 0.34f * intensity)
                        )
                    )
                )
                for (i in 0 until 4) {
                    val y = h * (0.18f + i * 0.22f)
                    drawLine(
                        if (i % 2 == 0) NeonCyan.copy(alpha = 0.45f * intensity) else NeonMagenta.copy(alpha = 0.45f * intensity),
                        Offset(0f, y),
                        Offset(w, y + sin(phase + i) * 14f),
                        strokeWidth = 3f
                    )
                }
            }
            "BG_GLITCH" -> {
                val band = ((phase / (2f * PI.toFloat())) * h) % h
                drawRect(NeonCyan.copy(alpha = 0.38f * intensity), Offset(0f, band), Size(w, 12f))
                drawRect(NeonMagenta.copy(alpha = 0.38f * intensity), Offset(0f, (band + 26f) % h), Size(w, 9f))
                drawRect(Color.White.copy(alpha = 0.24f * intensity), Offset(w * 0.15f, (band + 54f) % h), Size(w * 0.7f, 4f))
            }
            "BG_SPARKLE" -> {
                for (i in 0 until 18) {
                    val sx = ((i * 53f + phase * 18f) % w)
                    val sy = ((i * 71f + cos(phase + i) * 16f + h) % h)
                    val r = 4f + (i % 4) * 3.5f
                    drawCircle(
                        color = (if (i % 2 == 0) StudioAmber else NeonCyan).copy(alpha = 0.45f * intensity),
                        radius = r,
                        center = Offset(sx, sy)
                    )
                }
            }
            "BG_DARK" -> {
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = (0.72f * intensity).coerceAtMost(0.84f))),
                        center = Offset(w / 2f, h / 2f),
                        radius = maxOf(w, h) * 0.62f
                    )
                )
            }
        }
    }
}

@Composable
private fun IsolatedVideoMaskBackgroundOverlay(
    clip: TimelineClip,
    mask: EvaluatedSubjectMask,
    phase: Float
) {
    // For hardware SurfaceView ExoPlayer frames, apply a Gaussian-feathered radial/contour
    // isolated atmospheric grade & FX around the tracked subject (or inside when inverted).
    val bgTint = remember(clip.aiMaskBgEffect, clip.aiMaskBgIntensity, clip.aiMaskBgExposure, clip.aiMaskBgTemp) {
        val base = SubjectMaskEngine.buildBgEffectTintColor(clip)
        if (base.alpha > 0.01f) base
        else {
            val expDark = (-clip.aiMaskBgExposure.toFloat()).coerceIn(0f, 0.5f)
            if (expDark > 0.02f) Color.Black.copy(alpha = expDark * 0.85f)
            else Color(0xFF0A101E).copy(alpha = 0.24f * clip.aiMaskBgIntensity.toFloat())
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val w = size.width
                val h = size.height
                if (w > 2f && h > 2f && mask.contourPoints.size >= 3) {
                    val nativePath = SubjectMaskEngine.buildNativeSmoothPath(mask.contourPoints, w, h)
                    val featherPx = (mask.feather * minOf(w, h) * 0.16f).coerceIn(0f, 64f)
                    val punchPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        style = AndroidPaint.Style.FILL
                        xfermode = PorterDuffXfermode(
                            if (mask.invert) PorterDuff.Mode.DST_IN else PorterDuff.Mode.DST_OUT
                        )
                        if (featherPx > 0.6f) {
                            maskFilter = BlurMaskFilter(featherPx, BlurMaskFilter.Blur.NORMAL)
                        }
                    }
                    drawContext.canvas.nativeCanvas.drawPath(nativePath, punchPaint)
                }
            }
    ) {
        IsolatedBackgroundEffectsLayer(clip = clip, phase = phase)
        if (bgTint.alpha > 0.005f) {
            Box(modifier = Modifier.fillMaxSize().background(bgTint))
        }
    }
}

@Composable
private fun SubjectMaskTrackingHudOverlay(
    clip: TimelineClip,
    mask: EvaluatedSubjectMask,
    frameW: Float,
    frameH: Float,
    onDragSubjectMask: (Double, Double) -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(clip.clipId, frameW, frameH) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragSubjectMask(
                        (dragAmount.x / frameW).toDouble(),
                        (dragAmount.y / frameH).toDouble()
                    )
                }
            }
    ) {
        val w = size.width
        val h = size.height
        if (mask.contourPoints.size < 3) return@Canvas

        // Smooth closed Compose Path for visual matte inspection
        val path = Path().apply {
            val pts = mask.contourPoints.map { Offset(it.x * w, it.y * h) }
            val startMid = Offset((pts.last().x + pts.first().x) * 0.5f, (pts.last().y + pts.first().y) * 0.5f)
            moveTo(startMid.x, startMid.y)
            for (i in pts.indices) {
                val next = pts[(i + 1) % pts.size]
                val mid = Offset((pts[i].x + next.x) * 0.5f, (pts[i].y + next.y) * 0.5f)
                quadraticTo(pts[i].x, pts[i].y, mid.x, mid.y)
            }
            close()
        }

        val matteAccent = if (mask.invert) NeonMagenta else NeonCyan
        drawPath(path, color = matteAccent.copy(alpha = 0.16f))
        drawPath(
            path = path,
            color = matteAccent.copy(alpha = 0.92f),
            style = Stroke(
                width = 2.6f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
            )
        )

        // Draw AI motion tracking trajectory trail across keyframes
        val tracks = clip.aiMaskTrackPoints.sortedBy { it.timeMs }
        if (tracks.size >= 2) {
            val trail = Path().apply {
                tracks.forEachIndexed { idx, kf ->
                    val px = kf.centerX.toFloat() * w
                    val py = kf.centerY.toFloat() * h
                    if (idx == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            drawPath(
                path = trail,
                color = StudioAmber.copy(alpha = 0.80f),
                style = Stroke(
                    width = 2f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )
            )
            tracks.forEach { kf ->
                val px = kf.centerX.toFloat() * w
                val py = kf.centerY.toFloat() * h
                drawCircle(ObsidianVoid, radius = 5f, center = Offset(px, py))
                drawCircle(StudioAmber, radius = 3.5f, center = Offset(px, py))
            }
        }

        // Live interpolated tracking crosshair at current playhead
        val cx = mask.centerX * w
        val cy = mask.centerY * h
        drawCircle(matteAccent.copy(alpha = 0.30f), radius = 18f, center = Offset(cx, cy))
        drawCircle(matteAccent, radius = 12f, center = Offset(cx, cy), style = Stroke(width = 2.2f))
        drawLine(Color.White, Offset(cx - 16f, cy), Offset(cx + 16f, cy), strokeWidth = 1.6f)
        drawLine(Color.White, Offset(cx, cy - 16f), Offset(cx, cy + 16f), strokeWidth = 1.6f)
        drawCircle(Color.White, radius = 3f, center = Offset(cx, cy))
    }
}

@Composable
private fun ChromaReplacementBackdropLayer(
    clip: TimelineClip,
    phase: Float
) {
    when (clip.chromaKeyBgMode) {
        "TRANSPARENT" -> {
            // Pro VFX Alpha Checkerboard Grid
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cell = 24f
                val cols = (size.width / cell).toInt() + 1
                val rows = (size.height / cell).toInt() + 1
                val dark = Color(0xFF1A1D24)
                val light = Color(0xFF282D38)
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        drawRect(
                            color = if ((r + c) % 2 == 0) dark else light,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
            }
        }
        "SOLID_COLOR" -> {
            Box(modifier = Modifier.fillMaxSize().background(Color(clip.chromaKeyBgColorHex)))
        }
        "CUSTOM_IMAGE", "AI_GENERATED" -> {
            if (clip.chromaKeyBgUri.isNotBlank()) {
                AsyncImage(
                    model = Uri.parse(clip.chromaKeyBgUri),
                    contentDescription = "Chroma Key Replacement Background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val fallback = ChromaKeyEngine.findBackdrop("STUDIO_CYBER")
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(fallback.startHex), Color(fallback.midHex), Color(fallback.endHex))
                            )
                        )
                )
            }
        }
        else -> {
            val preset = ChromaKeyEngine.findBackdrop(clip.chromaKeyBgMode)
            Box(modifier = Modifier.fillMaxSize()) {
                if (preset.coverPreset != null) {
                    Image(
                        painter = painterResource(id = StudioCatalog.coverDrawableFor(preset.coverPreset)),
                        contentDescription = preset.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(preset.startHex).copy(alpha = 0.30f),
                                        Color.Transparent,
                                        Color(preset.endHex).copy(alpha = 0.25f)
                                    )
                                )
                            )
                    )
                } else {
                    // Animated virtual studio broadcast/stage lighting gradient
                    val shift = (sin(phase.toDouble()).toFloat() * 0.14f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(preset.startHex),
                                        Color(preset.midHex),
                                        Color(preset.endHex)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(900f * (1f + shift), 1200f)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceFxAudioHost(
    wavUri: String,
    playing: Boolean,
    speed: Float,
    volume: Float,
    clipLocalPositionMs: Long
) {
    val context = LocalContext.current
    val player = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    LaunchedEffect(wavUri) {
        player.setMediaItem(MediaItem.fromUri(Uri.parse(wavUri)))
        player.prepare()
    }

    LaunchedEffect(playing) {
        player.playWhenReady = playing
    }

    LaunchedEffect(speed, volume) {
        player.playbackParameters = PlaybackParameters(speed.coerceIn(0.25f, 4.0f), 1.0f)
        player.volume = volume.coerceIn(0f, 1f)
    }

    LaunchedEffect(clipLocalPositionMs, playing) {
        if (!playing && abs(player.currentPosition - clipLocalPositionMs) > 250L) {
            player.seekTo(clipLocalPositionMs.coerceAtLeast(0L))
        }
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }
}

@Composable
private fun AutoReframeHudOverlay(
    clip: TimelineClip,
    projectAspectRatio: String,
    reframe: EvaluatedAutoReframe,
    compareRaw: Boolean
) {
    val platform = remember(projectAspectRatio) {
        AutoReframeEngine.findPlatformByRatio(projectAspectRatio)
    }
    val platformAccent = Color(platform.accentHex)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .testTag("preview_auto_reframe_hud")
    ) {
        val w = size.width
        val h = size.height
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

        // 1. Rule-of-Thirds Composition Grid
        val gridColor = Color.White.copy(alpha = 0.16f)
        for (i in 1..2) {
            val gx = w * (i / 3f)
            val gy = h * (i / 3f)
            drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
        }

        // 2. Social Platform Safe-Zone Overlay (protects captions/buttons on TikTok, Reels, IG, YouTube)
        if (clip.autoReframeSafeZones) {
            val safeL = w * platform.safeLeftFrac
            val safeR = w * (1f - platform.safeRightFrac)
            val safeT = h * platform.safeTopFrac
            val safeB = h * (1f - platform.safeBottomFrac)

            // Subtle tinted UI obstruction zones (especially visible on 9:16 TikTok/Reels)
            val shade = platformAccent.copy(alpha = 0.10f)
            drawRect(shade, topLeft = Offset(0f, 0f), size = Size(w, safeT))
            drawRect(shade, topLeft = Offset(0f, safeB), size = Size(w, h - safeB))
            if (platform.safeRightFrac >= 0.12f) {
                drawRect(shade, topLeft = Offset(safeR, safeT), size = Size(w - safeR, safeB - safeT))
            }

            // Dashed Safe Frame Rectangle
            drawRect(
                color = platformAccent.copy(alpha = 0.65f),
                topLeft = Offset(safeL, safeT),
                size = Size((safeR - safeL).coerceAtLeast(10f), (safeB - safeT).coerceAtLeast(10f)),
                style = Stroke(width = 1.6f, pathEffect = dash)
            )
        }

        // 3. Center Reference Crosshair
        val centerTargetY = if (clip.autoReframeMotionMode == "RULE_OF_THIRDS") h * 0.40f else h * 0.50f
        val cx = w * 0.50f
        drawLine(NeonCyan.copy(alpha = 0.55f), Offset(cx - 12f, centerTargetY), Offset(cx + 12f, centerTargetY), strokeWidth = 1.5f)
        drawLine(NeonCyan.copy(alpha = 0.55f), Offset(cx, centerTargetY - 12f), Offset(cx, centerTargetY + 12f), strokeWidth = 1.5f)

        // 4. Detected Subject Lock Reticle (shows subject centered when active, or raw off-center position when comparing)
        if (clip.autoReframeEnabled) {
            val boxColor = if (compareRaw) StudioAmber else NeonCyan
            val subjScreenX = if (compareRaw) {
                reframe.subjectX * w
            } else {
                (0.5f + (reframe.subjectX - 0.5f) * reframe.zoomScale + reframe.panX).coerceIn(0.12f, 0.88f) * w
            }
            val subjScreenY = if (compareRaw) {
                reframe.subjectY * h
            } else {
                (0.5f + (reframe.subjectY - 0.5f) * reframe.zoomScale + reframe.panY).coerceIn(0.12f, 0.88f) * h
            }
            val bw = (reframe.subjectW * w * 0.72f).coerceIn(48f, w * 0.78f)
            val bh = (reframe.subjectH * h * 0.72f).coerceIn(58f, h * 0.78f)
            val left = subjScreenX - bw / 2f
            val top = subjScreenY - bh / 2f
            val right = subjScreenX + bw / 2f
            val bottom = subjScreenY + bh / 2f
            val corner = minOf(bw, bh) * 0.24f

            // Corner viewfinder brackets
            val sw = 2.8f
            // Top-Left
            drawLine(boxColor, Offset(left, top), Offset(left + corner, top), sw, StrokeCap.Round)
            drawLine(boxColor, Offset(left, top), Offset(left, top + corner), sw, StrokeCap.Round)
            // Top-Right
            drawLine(boxColor, Offset(right, top), Offset(right - corner, top), sw, StrokeCap.Round)
            drawLine(boxColor, Offset(right, top), Offset(right, top + corner), sw, StrokeCap.Round)
            // Bottom-Left
            drawLine(boxColor, Offset(left, bottom), Offset(left + corner, bottom), sw, StrokeCap.Round)
            drawLine(boxColor, Offset(left, bottom), Offset(left, bottom - corner), sw, StrokeCap.Round)
            // Bottom-Right
            drawLine(boxColor, Offset(right, bottom), Offset(right - corner, bottom), sw, StrokeCap.Round)
            drawLine(boxColor, Offset(right, bottom), Offset(right, bottom - corner), sw, StrokeCap.Round)

            // Center subject lock dot
            drawCircle(color = boxColor.copy(alpha = 0.28f), radius = 10f, center = Offset(subjScreenX, subjScreenY))
            drawCircle(color = boxColor, radius = 4f, center = Offset(subjScreenX, subjScreenY))
        }
    }
}



