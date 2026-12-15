package com.example.engine

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

private const val VOICE_DSP_TAG = "VoiceChangerEngine"

data class VoicePreset(
    val id: String,
    val name: String,
    val shortTag: String,
    val description: String,
    val accentHex: Long,
    val pitchSemitones: Float,
    val formantShift: Float,
    val robotMod: Float,
    val carrierHz: Float,
    val fmWarbleHz: Float,
    val reverbMix: Float,
    val bassBoost: Float,
    val clarityDrive: Float,
    val echoMix: Float,
    val highPassHz: Float = 65f,
    val lowPassHz: Float = 7600f
)

data class VoiceModulationConfig(
    val presetId: String = "ORIGINAL",
    val pitchSemitones: Float = 0f,
    val formantShift: Float = 0f,
    val robotMod: Float = 0f,
    val reverbMix: Float = 0f,
    val bassBoost: Float = 0f,
    val clarityDrive: Float = 0.25f,
    val echoMix: Float = 0f
)

data class VoiceRenderResult(
    val wavFileUri: String,
    val durationMs: Long,
    val peakDb: Float
)

/**
 * Pure-Kotlin real-time & offline PCM Voice Changer DSP Engine.
 * Performs OLA pitch/formant shifting, sub-bass trailer harmonics, metallic ring modulation,
 * FM alien modulation, bandpass radio filtering, Schroeder hall reverb, slapback echo, and
 * soft-clipping studio vocal compression.
 */
object VoiceChangerEngine {

    val presets: List<VoicePreset> = listOf(
        VoicePreset(
            id = "ORIGINAL",
            name = "Original",
            shortTag = "Clean",
            description = "Unprocessed source vocal track",
            accentHex = 0xFF9A9AA3L,
            pitchSemitones = 0f,
            formantShift = 0f,
            robotMod = 0f,
            carrierHz = 80f,
            fmWarbleHz = 0f,
            reverbMix = 0f,
            bassBoost = 0f,
            clarityDrive = 0.15f,
            echoMix = 0f
        ),
        VoicePreset(
            id = "CINEMA_TRAILER",
            name = "Cinematic Trailer",
            shortTag = "IMAX",
            description = "Epic Hollywood trailer baritone with sub-bass & hall",
            accentHex = 0xFFFFB020L,
            pitchSemitones = -5.5f,
            formantShift = -0.45f,
            robotMod = 0f,
            carrierHz = 60f,
            fmWarbleHz = 0f,
            reverbMix = 0.42f,
            bassBoost = 0.88f,
            clarityDrive = 0.62f,
            echoMix = 0.22f,
            highPassHz = 50f,
            lowPassHz = 7200f
        ),
        VoicePreset(
            id = "DEEP_NARRATOR",
            name = "Deep Narrator",
            shortTag = "Booth",
            description = "Rich documentary baritone with warm chest resonance",
            accentHex = 0xFF00D4FFL,
            pitchSemitones = -3.8f,
            formantShift = -0.35f,
            robotMod = 0f,
            carrierHz = 60f,
            fmWarbleHz = 0f,
            reverbMix = 0.16f,
            bassBoost = 0.72f,
            clarityDrive = 0.54f,
            echoMix = 0.05f,
            highPassHz = 55f,
            lowPassHz = 6800f
        ),
        VoicePreset(
            id = "CYBER_ROBOT",
            name = "Cyber Robot",
            shortTag = "Synth",
            description = "Metallic android vocoder ring-modulation",
            accentHex = 0xFF00D68FL,
            pitchSemitones = -1.0f,
            formantShift = 0.10f,
            robotMod = 0.84f,
            carrierHz = 96f,
            fmWarbleHz = 0f,
            reverbMix = 0.22f,
            bassBoost = 0.28f,
            clarityDrive = 0.74f,
            echoMix = 0.18f,
            highPassHz = 120f,
            lowPassHz = 6500f
        ),
        VoicePreset(
            id = "MECH_TITAN",
            name = "Mech Titan",
            shortTag = "Colossus",
            description = "Colossal -8st kaiju mech with 54Hz steel carrier",
            accentHex = 0xFFFF2D78L,
            pitchSemitones = -8.0f,
            formantShift = -0.68f,
            robotMod = 0.60f,
            carrierHz = 54f,
            fmWarbleHz = 0f,
            reverbMix = 0.50f,
            bassBoost = 0.94f,
            clarityDrive = 0.78f,
            echoMix = 0.34f,
            highPassHz = 45f,
            lowPassHz = 5800f
        ),
        VoicePreset(
            id = "RADIO_COMMS",
            name = "Tactical Radio",
            shortTag = "Comms",
            description = "Band-limited cockpit walkie-talkie with tube grit",
            accentHex = 0xFFFF8A3DL,
            pitchSemitones = 0.0f,
            formantShift = 0.15f,
            robotMod = 0.12f,
            carrierHz = 180f,
            fmWarbleHz = 0f,
            reverbMix = 0.08f,
            bassBoost = 0.05f,
            clarityDrive = 0.88f,
            echoMix = 0.06f,
            highPassHz = 380f,
            lowPassHz = 3100f
        ),
        VoicePreset(
            id = "PHANTOM_GHOST",
            name = "Ethereal Ghost",
            shortTag = "Haunt",
            description = "Haunting cathedral echo & airy horror whisper",
            accentHex = 0xFF8B5CF6L,
            pitchSemitones = -2.5f,
            formantShift = -0.25f,
            robotMod = 0.18f,
            carrierHz = 32f,
            fmWarbleHz = 4.5f,
            reverbMix = 0.84f,
            bassBoost = 0.30f,
            clarityDrive = 0.42f,
            echoMix = 0.68f,
            highPassHz = 180f,
            lowPassHz = 6200f
        ),
        VoicePreset(
            id = "NOIR_DETECTIVE",
            name = "Noir Detective",
            shortTag = "1940s",
            description = "Smoky vintage cinema monologue with vinyl warmth",
            accentHex = 0xFFD4A373L,
            pitchSemitones = -2.2f,
            formantShift = -0.22f,
            robotMod = 0f,
            carrierHz = 60f,
            fmWarbleHz = 0f,
            reverbMix = 0.18f,
            bassBoost = 0.48f,
            clarityDrive = 0.56f,
            echoMix = 0.08f,
            highPassHz = 160f,
            lowPassHz = 3900f
        ),
        VoicePreset(
            id = "HYPER_CHIPMUNK",
            name = "Hyper Chipmunk",
            shortTag = "+7.5st",
            description = "High-energy cartoon helium pitch shift",
            accentHex = 0xFF33E8FFL,
            pitchSemitones = 7.5f,
            formantShift = 0.58f,
            robotMod = 0f,
            carrierHz = 110f,
            fmWarbleHz = 0f,
            reverbMix = 0.08f,
            bassBoost = 0.05f,
            clarityDrive = 0.46f,
            echoMix = 0.06f,
            highPassHz = 140f,
            lowPassHz = 7600f
        ),
        VoicePreset(
            id = "ALIEN_OVERLORD",
            name = "Alien Overlord",
            shortTag = "Sci-Fi",
            description = "Warbling FM cosmic modulator with cavernous tail",
            accentHex = 0xFF00F5A0L,
            pitchSemitones = -4.5f,
            formantShift = -0.40f,
            robotMod = 0.68f,
            carrierHz = 72f,
            fmWarbleHz = 8.5f,
            reverbMix = 0.48f,
            bassBoost = 0.65f,
            clarityDrive = 0.60f,
            echoMix = 0.36f,
            highPassHz = 75f,
            lowPassHz = 6400f
        ),
        VoicePreset(
            id = "STADIUM_EPIC",
            name = "Arena Announcer",
            shortTag = "PA Live",
            description = "Booming stadium PA broadcast with slapback echo",
            accentHex = 0xFF38BDF8L,
            pitchSemitones = -1.5f,
            formantShift = -0.10f,
            robotMod = 0f,
            carrierHz = 80f,
            fmWarbleHz = 0f,
            reverbMix = 0.62f,
            bassBoost = 0.52f,
            clarityDrive = 0.72f,
            echoMix = 0.54f,
            highPassHz = 190f,
            lowPassHz = 5400f
        ),
        VoicePreset(
            id = "CUSTOM_AI",
            name = "AI Custom Voice",
            shortTag = "Gemini",
            description = "Custom Gemini-tuned or manual vocal modulation",
            accentHex = 0xFFFF2D78L,
            pitchSemitones = -3.0f,
            formantShift = -0.20f,
            robotMod = 0.15f,
            carrierHz = 84f,
            fmWarbleHz = 2.0f,
            reverbMix = 0.28f,
            bassBoost = 0.55f,
            clarityDrive = 0.55f,
            echoMix = 0.16f
        )
    )

    fun findPreset(id: String): VoicePreset =
        presets.firstOrNull { it.id == id } ?: presets.first()

    /**
     * Converts semitones (-12..+12) to a safe real-time ExoPlayer PlaybackParameters pitch multiplier.
     */
    fun semitonesToPitchRatio(semitones: Float): Float =
        2.0.pow(semitones.coerceIn(-12f, 12f) / 12.0).toFloat().coerceIn(0.45f, 2.15f)

    /**
     * Computes 28 live frequency-response spectrum bars for the Voice Changer visual scope.
     */
    fun computeSpectrumCurve(config: VoiceModulationConfig, animPhase: Float): List<Float> {
        val bars = 28
        val pitchBias = (-config.pitchSemitones / 12f).coerceIn(-1f, 1f)
        val bass = config.bassBoost.coerceIn(0f, 1f)
        val robot = config.robotMod.coerceIn(0f, 1f)
        val reverb = config.reverbMix.coerceIn(0f, 1f)
        val drive = config.clarityDrive.coerceIn(0f, 1f)
        return List(bars) { idx ->
            val norm = idx.toFloat() / (bars - 1) // 0 = sub-bass, 1 = air
            val lowWeight = exp(-((norm - 0.14f) * (norm - 0.14f)) / 0.045f) * (0.35f + bass * 0.65f + (pitchBias.coerceAtLeast(0f) * 0.3f))
            val midWeight = exp(-((norm - (0.48f - pitchBias * 0.16f)) * (norm - (0.48f - pitchBias * 0.16f))) / 0.06f) * (0.42f + drive * 0.45f)
            val highWeight = exp(-((norm - 0.80f) * (norm - 0.80f)) / 0.05f) * (0.20f + reverb * 0.55f + (-pitchBias).coerceAtLeast(0f) * 0.4f)
            val robotRipple = if (robot > 0.05f) {
                (0.5f + 0.5f * sin(idx * 1.45f + animPhase * 6f)) * robot * 0.35f
            } else 0f
            val liveMotion = 0.07f * sin(animPhase * 4.2f + idx * 0.45f)
            (lowWeight + midWeight + highWeight + robotRipple + liveMotion).coerceIn(0.10f, 1.0f)
        }
    }

    /**
     * Extracts real audio from [sourceUri], runs the full Voice Changer DSP pipeline in PCM float space,
     * and writes a playable 16kHz 16-bit mono WAV file in cacheDir/voice_fx/.
     * Returns null if [sourceUri] has no decodable audio track.
     */
    suspend fun renderTransformedVoiceWav(
        context: Context,
        sourceUri: Uri,
        config: VoiceModulationConfig,
        outputTag: String = "voice"
    ): VoiceRenderResult? = withContext(Dispatchers.IO) {
        try {
            val rawWav = AudioDspEngine.extractSpeechAudioWavBytes(
                context = context,
                uri = sourceUri,
                maxDurationMs = 45_000L
            ) ?: return@withContext null

            if (rawWav.size <= 44) return@withContext null
            val sampleRate = 16000
            val sampleCount = (rawWav.size - 44) / 2
            if (sampleCount < 1600) return@withContext null

            val input = FloatArray(sampleCount)
            val bb = ByteBuffer.wrap(rawWav, 44, sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until sampleCount) {
                input[i] = bb.short.toFloat() / 32768f
            }

            val processed = applyVoiceDspChain(input, sampleRate, config)
            val peak = processed.maxOfOrNull { abs(it) }?.coerceAtLeast(1e-5f) ?: 0.5f
            val peakDb = (20.0 * kotlin.math.log10(peak.toDouble())).toFloat().coerceIn(-48f, 0f)

            val outDir = File(context.cacheDir, "voice_fx").apply { mkdirs() }
            val safeTag = outputTag.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
            val outFile = File(outDir, "${safeTag}_${config.presetId.lowercase()}_${System.currentTimeMillis()}.wav")
            writePcm16Wav(outFile, processed, sampleRate)

            val durationMs = (processed.size * 1000L) / sampleRate
            VoiceRenderResult(
                wavFileUri = Uri.fromFile(outFile).toString(),
                durationMs = durationMs,
                peakDb = peakDb
            )
        } catch (e: Exception) {
            Log.e(VOICE_DSP_TAG, "Voice DSP rendering failed", e)
            null
        }
    }

    /**
     * Core DSP processing chain:
     * 1. Synchronized Overlap-Add (OLA) Pitch & Formant Shifter (preserves clip duration!)
     * 2. Bandpass Filter (High-pass + Low-pass sculpted by preset & formant shift)
     * 3. Sub-Bass Cinema Trailer Resonance & Harmonic Chest Warmth
     * 4. Metallic Ring Modulation & Alien FM Warble
     * 5. Soft-Clipping Vocal Compression & Presence Drive
     * 6. Multi-Tap Schroeder Hall Reverb + Slapback Echo
     * 7. Safe Peak Normalization (-1 dBFS)
     */
    private fun applyVoiceDspChain(
        input: FloatArray,
        sampleRate: Int,
        config: VoiceModulationConfig
    ): FloatArray {
        val preset = findPreset(config.presetId)
        val n = input.size

        // Step 1: Duration-preserving OLA Pitch Shift
        val effectiveSemitones = (config.pitchSemitones + config.formantShift * 1.4f).coerceIn(-12f, 12f)
        val pitchRatio = semitonesToPitchRatio(effectiveSemitones)
        val pitched = if (abs(effectiveSemitones) > 0.15f) {
            olaPitchShift(input, pitchRatio)
        } else {
            input.copyOf()
        }

        // Step 2: Bandpass Filtering (preset + formant tonal tilt)
        val hpHz = (preset.highPassHz * (1f + config.formantShift * 0.25f)).coerceIn(40f, 650f)
        val lpHz = (preset.lowPassHz * (1f + config.formantShift * 0.30f)).coerceIn(2200f, 7700f)
        val hpAlpha = exp(-2.0 * PI * hpHz / sampleRate).toFloat()
        val lpAlpha = (1.0 - exp(-2.0 * PI * lpHz / sampleRate)).toFloat()

        // Sub-bass low-pass tracker @ 165Hz for chest boost & trailer octave rumble
        val subAlpha = (1.0 - exp(-2.0 * PI * 165.0 / sampleRate)).toFloat()
        val bassGain = config.bassBoost.coerceIn(0f, 1f) * 1.65f
        val robotAmt = config.robotMod.coerceIn(0f, 1f)
        val carrierHz = preset.carrierHz.coerceIn(30f, 220f)
        val fmHz = preset.fmWarbleHz
        val driveGain = 1.0f + config.clarityDrive.coerceIn(0f, 1f) * 2.4f

        val stage2 = FloatArray(n)
        var prevIn = 0f
        var hpState = 0f
        var lpState = 0f
        var subState = 0f
        var subPhase = 0.0
        var carrierPhase = 0.0

        for (i in 0 until n) {
            val x = pitched[i]

            // High-pass DC / rumble sculpting
            hpState = hpAlpha * (hpState + x - prevIn)
            prevIn = x

            // Low-pass air / vintage / radio filter
            lpState += lpAlpha * (hpState - lpState)
            var s = lpState

            // Step 3: Cinematic Sub-Bass Chest Resonance + subtle sub-octave harmonic
            if (bassGain > 0.02f) {
                subState += subAlpha * (s - subState)
                val env = abs(subState)
                subPhase += (2.0 * PI * 68.0) / sampleRate
                val subHarmonic = (sin(subPhase).toFloat() * env * 0.22f * config.bassBoost)
                s += subState * bassGain + subHarmonic
            }

            // Step 4: Metallic Ring Modulation (Robot / Mech / Alien)
            if (robotAmt > 0.02f) {
                val instCarrier = if (fmHz > 0.1f) {
                    carrierHz + 24f * sin(2.0 * PI * fmHz * i / sampleRate).toFloat()
                } else {
                    carrierHz
                }
                carrierPhase += (2.0 * PI * instCarrier) / sampleRate
                val carrier = sin(carrierPhase).toFloat()
                val ring = s * carrier * 1.45f
                // Subtle metallic comb quantization for robotic sheen
                val quant = ((ring * 24f).roundToInt() / 24f)
                val robo = ring * 0.72f + quant * 0.28f
                s = s * (1f - robotAmt * 0.82f) + robo * (robotAmt * 0.95f)
            }

            // Step 5: Soft-clipping studio vocal compression & warmth
            s = tanh((s * driveGain).toDouble()).toFloat()
            stage2[i] = s
        }

        // Step 6: Multi-Tap Schroeder Hall Reverb + Slapback Echo
        val reverbMix = config.reverbMix.coerceIn(0f, 1f)
        val echoMix = config.echoMix.coerceIn(0f, 1f)
        val out = FloatArray(n)
        if (reverbMix > 0.02f || echoMix > 0.02f) {
            val combDelays = intArrayOf(
                (0.0297f * sampleRate).toInt(),
                (0.0371f * sampleRate).toInt(),
                (0.0411f * sampleRate).toInt(),
                (0.0437f * sampleRate).toInt()
            )
            val combBuffers = Array(combDelays.size) { FloatArray(combDelays[it]) }
            val combIdx = IntArray(combDelays.size)
            val combFeedback = (0.48f + reverbMix * 0.34f).coerceIn(0.45f, 0.84f)

            val echoDelaySamples = (0.215f * sampleRate).toInt().coerceAtLeast(1)
            val echoBuffer = FloatArray(echoDelaySamples)
            var echoIdx = 0
            val echoFeedback = (0.25f + echoMix * 0.35f).coerceIn(0.2f, 0.62f)

            for (i in 0 until n) {
                val dry = stage2[i]
                var wetRev = 0f
                if (reverbMix > 0.02f) {
                    for (c in combDelays.indices) {
                        val buf = combBuffers[c]
                        val idx = combIdx[c]
                        val delayed = buf[idx]
                        buf[idx] = dry + delayed * combFeedback
                        combIdx[c] = (idx + 1) % buf.size
                        wetRev += delayed
                    }
                    wetRev *= 0.28f
                }

                var wetEcho = 0f
                if (echoMix > 0.02f) {
                    wetEcho = echoBuffer[echoIdx]
                    echoBuffer[echoIdx] = dry + wetEcho * echoFeedback
                    echoIdx = (echoIdx + 1) % echoDelaySamples
                }

                out[i] = dry * (1f - reverbMix * 0.32f) + wetRev * (reverbMix * 0.92f) + wetEcho * (echoMix * 0.65f)
            }
        } else {
            System.arraycopy(stage2, 0, out, 0, n)
        }

        // Step 7: Peak Normalization to -1 dBFS (~0.89)
        var maxAbs = 0f
        for (v in out) {
            val a = abs(v)
            if (a > maxAbs) maxAbs = a
        }
        if (maxAbs > 1e-4f) {
            val scale = (0.89f / maxAbs).coerceAtMost(3.2f)
            for (i in out.indices) {
                out[i] = (out[i] * scale).coerceIn(-0.98f, 0.98f)
            }
        }
        return out
    }

    /**
     * Hann-windowed Overlap-Add (OLA) pitch shifter that keeps exact output duration == input duration.
     */
    private fun olaPitchShift(input: FloatArray, pitchRatio: Float): FloatArray {
        val n = input.size
        val out = FloatArray(n)
        val norm = FloatArray(n)
        val grainSize = 1024
        val hop = grainSize / 4 // 75% overlap for smooth vocal continuity

        val window = FloatArray(grainSize) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / (grainSize - 1)))).toFloat()
        }

        var pos = 0
        while (pos < n) {
            for (i in 0 until grainSize) {
                val outIdx = pos + i
                if (outIdx >= n) break
                val srcPos = pos + i * pitchRatio
                val i0 = srcPos.toInt()
                if (i0 in 0 until (n - 1)) {
                    val frac = srcPos - i0
                    val sample = input[i0] * (1f - frac) + input[i0 + 1] * frac
                    val w = window[i]
                    out[outIdx] += sample * w
                    norm[outIdx] += w
                }
            }
            pos += hop
        }

        for (i in 0 until n) {
            if (norm[i] > 1e-4f) {
                out[i] /= norm[i]
            }
        }
        return out
    }

    private fun writePcm16Wav(file: File, samples: FloatArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }.array()

        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (v in samples) {
            val s = (v.coerceIn(-1f, 1f) * 32767f).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            pcmBytes.putShort(s)
        }

        file.outputStream().use { fos ->
            fos.write(header)
            fos.write(pcmBytes.array())
        }
    }
}
