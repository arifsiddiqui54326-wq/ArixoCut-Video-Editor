package com.example.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val AUDIO_DSP_TAG = "AudioDspEngine"

data class EqBandSpec(
    val index: Int,
    val label: String,
    val centerFreqHz: Int
)

data class EqPreset(
    val id: String,
    val name: String,
    val bandsDb: List<Float> // 5 bands: 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz (-12..+12 dB)
)

data class StudioBgmTrack(
    val id: String,
    val title: String,
    val genre: String,
    val bpm: Int,
    val accentHex: Long
)

data class AudioAnalysisResult(
    val waveformPeaks: List<Float>, // Normalized 0.08..1.0 across full track
    val beatMarkersMs: List<Long>,  // Detected onset beat timestamps (capped at 96 for Firestore)
    val estimatedBpm: Int,
    val durationMs: Long
)

object AudioDspEngine {

    val eqBands: List<EqBandSpec> = listOf(
        EqBandSpec(0, "60Hz", 60),
        EqBandSpec(1, "230Hz", 230),
        EqBandSpec(2, "910Hz", 910),
        EqBandSpec(3, "3.6kHz", 3600),
        EqBandSpec(4, "14kHz", 14000)
    )

    val eqPresets: List<EqPreset> = listOf(
        EqPreset("FLAT", "Flat", listOf(0f, 0f, 0f, 0f, 0f)),
        EqPreset("BASS_BOOST", "Bass Boost", listOf(9f, 6f, 0f, 1.5f, 2f)),
        EqPreset("VOCAL_CRISP", "Vocal Crisp", listOf(-3f, -1f, 4.5f, 7.5f, 4f)),
        EqPreset("CINEMA_SUB", "Cinema Sub", listOf(8f, 4f, -2f, 3f, 5.5f)),
        EqPreset("CLUB_EDM", "Club EDM", listOf(10f, 5f, -3f, 4.5f, 7.5f)),
        EqPreset("LOFI_WARM", "Lo-Fi Warm", listOf(4f, 5.5f, 2f, -5f, -8f)),
        EqPreset("PODCAST", "Podcast", listOf(-5.5f, 1f, 5f, 6.5f, 2f)),
        EqPreset("AIRY_TREBLE", "Airy Hi", listOf(-2f, -1f, 1f, 6f, 10f))
    )

    val builtInBgmTracks: List<StudioBgmTrack> = listOf(
        StudioBgmTrack("bgm_neon_synth", "Neon Synthwave", "Synth", 124, 0xFF00D4FFL),
        StudioBgmTrack("bgm_lofi_chill", "Midnight Lo-Fi", "Lo-Fi", 92, 0xFF8B5CF6L),
        StudioBgmTrack("bgm_trap_drop", "Hyper Trap Drop", "Trap", 140, 0xFFFF2D78L),
        StudioBgmTrack("bgm_cinema_pulse", "Cinema Trailer", "Epic", 110, 0xFFFFB020L)
    )

    /**
     * Synthesizes a genuine 16-bit 22.05kHz mono PCM WAV file into app cache for the requested
     * built-in studio track so ExoPlayer + Android hardware Equalizer + PCM beat detection
     * operate on real playable audio with crisp kicks, snares, hats, bass, and chords.
     */
    suspend fun getOrSynthesizeStudioTrackUri(
        context: Context,
        track: StudioBgmTrack,
        durationMs: Long = 16_000L
    ): Uri = withContext(Dispatchers.IO) {
        val safeDurMs = durationMs.coerceIn(8_000L, 24_000L)
        val outDir = File(context.cacheDir, "studio_bgm").apply { mkdirs() }
        val outFile = File(outDir, "${track.id}_${safeDurMs / 1000}s.wav")
        if (outFile.exists() && outFile.length() > 44L) {
            return@withContext Uri.fromFile(outFile)
        }

        val sampleRate = 22050
        val totalSamples = ((safeDurMs / 1000.0) * sampleRate).toInt()
        val pcm = ShortArray(totalSamples)
        val beatSec = 60.0 / track.bpm
        val chordRoots = when (track.id) {
            "bgm_neon_synth" -> doubleArrayOf(110.0, 87.31, 130.81, 98.0) // Am - F - C - G
            "bgm_lofi_chill" -> doubleArrayOf(146.83, 130.81, 116.54, 110.0) // Dm - C - Bb - A
            "bgm_trap_drop" -> doubleArrayOf(73.42, 73.42, 82.41, 65.41) // D2 - D2 - E2 - C2
            else -> doubleArrayOf(65.41, 77.78, 87.31, 98.0) // Cm - Eb - F - G
        }

        var noiseSeed = 13371337
        fun nextNoise(): Double {
            noiseSeed = noiseSeed * 1103515245 + 12345
            return (((noiseSeed ushr 16) and 0x7FFF) / 16384.0) - 1.0
        }

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val beatFloat = t / beatSec
            val beatIdx = beatFloat.toInt()
            val beatPhase = beatFloat - beatIdx // 0..1 within beat
            val beatTime = beatPhase * beatSec
            val barIdx = (beatIdx / 4) % chordRoots.size
            val rootHz = chordRoots[barIdx]

            // 1. Punchy Pitch-Swept Kick Drum on strong beats
            val isKick = when (track.id) {
                "bgm_trap_drop" -> (beatIdx % 4 == 0) || (beatIdx % 4 == 2 && beatPhase < 0.5)
                "bgm_lofi_chill" -> (beatIdx % 4 == 0) || (beatIdx % 4 == 2)
                else -> true
            }
            val kick = if (isKick && beatTime < 0.19) {
                val freq = 46.0 + 130.0 * exp(-beatTime * 28.0)
                val env = exp(-beatTime * 15.0)
                sin(2.0 * PI * freq * beatTime) * env * 0.52
            } else 0.0

            // 2. Crisp Snare / Clap on beats 2 & 4
            val snare = if ((beatIdx % 2 == 1) && beatTime < 0.14) {
                val env = exp(-beatTime * 22.0)
                (nextNoise() * 0.28 + sin(2.0 * PI * 190.0 * beatTime) * 0.18) * env
            } else 0.0

            // 3. Hi-hat 8th-note shimmer
            val halfBeatTime = (beatPhase % 0.5) * beatSec
            val hat = if (halfBeatTime < 0.035) {
                nextNoise() * exp(-halfBeatTime * 90.0) * 0.11
            } else 0.0

            // 4. Warm Sub-Bass & Sidechained Synth Pad
            val sidechain = (1.0 - 0.55 * exp(-beatTime * 14.0)).coerceIn(0.35, 1.0)
            val bass = sin(2.0 * PI * rootHz * t) * 0.22 * sidechain
            val fifth = sin(2.0 * PI * (rootHz * 1.498) * t) * 0.10 * sidechain
            val octave = sin(2.0 * PI * (rootHz * 2.0) * t) * (if (track.id == "bgm_neon_synth") 0.12 else 0.06) * sidechain

            // Gentle master fade-in/out at boundaries
            val edgeEnv = when {
                t < 0.08 -> t / 0.08
                i > totalSamples - 2000 -> (totalSamples - i) / 2000.0
                else -> 1.0
            }

            val mixed = ((kick + snare + hat + bass + fifth + octave) * edgeEnv).coerceIn(-0.96, 0.96)
            pcm[i] = (mixed * Short.MAX_VALUE).roundToInt().toShort()
        }

        writePcm16MonoWav(outFile, pcm, sampleRate)
        Uri.fromFile(outFile)
    }

    private fun writePcm16MonoWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray())
            putInt(dataSize)
        }.array()

        FileOutputStream(file).use { fos ->
            fos.write(header)
            val chunk = ByteBuffer.allocate(8192).order(ByteOrder.LITTLE_ENDIAN)
            var idx = 0
            while (idx < pcm.size) {
                chunk.clear()
                val count = minOf(4096, pcm.size - idx)
                for (j in 0 until count) {
                    chunk.putShort(pcm[idx + j])
                }
                fos.write(chunk.array(), 0, count * 2)
                idx += count
            }
        }
    }

    /**
     * Decodes any real audio/video URI via MediaExtractor + MediaCodec into PCM energy buckets,
     * generating a real 120-bar waveform envelope AND running adaptive energy-onset beat detection.
     */
    suspend fun analyzeAudioUri(
        context: Context,
        uri: Uri,
        timelineDurationMs: Long,
        sensitivity: Float = 1.0f // 0.6 (few strong beats) .. 1.4 (dense beats)
    ): AudioAnalysisResult = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) {
                return@withContext fallbackAnalysis(timelineDurationMs, 124, sensitivity)
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1
            val mediaDurUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else timelineDurationMs * 1000L
            val maxDecodeUs = minOf(mediaDurUs.coerceAtLeast(3_000_000L), maxOf(timelineDurationMs * 1000L, 30_000_000L))

            // ~25ms energy frames for onset detection + waveform bucketing
            val windowMs = 25L
            val samplesPerWindow = ((sampleRate * windowMs) / 1000L).toInt().coerceAtLeast(128)
            val energyFrames = ArrayList<Float>(1024)
            var accumSq = 0.0
            var accumCount = 0

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEOS = false
            var sawOutputEOS = false
            var iterations = 0

            while (!sawOutputEOS && iterations < 6000) {
                iterations++
                if (!sawInputEOS) {
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            val pts = extractor.sampleTime
                            if (sampleSize < 0 || pts > maxDecodeUs) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEOS = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 8_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val step = (channelCount * 2).coerceAtLeast(1) // fast downsample
                        var pos = 0
                        val limit = shortBuf.remaining()
                        while (pos < limit) {
                            val s = shortBuf.get(pos) / 32768.0
                            accumSq += s * s
                            accumCount++
                            if (accumCount >= samplesPerWindow / 2) {
                                val rms = sqrt(accumSq / accumCount).toFloat()
                                energyFrames.add(rms)
                                accumSq = 0.0
                                accumCount = 0
                            }
                            pos += step
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        sawOutputEOS = true
                    }
                }
            }

            if (energyFrames.size < 16) {
                return@withContext fallbackAnalysis(timelineDurationMs, 124, sensitivity)
            }

            val analyzedDurMs = (energyFrames.size * windowMs).coerceAtLeast(timelineDurationMs.coerceAtLeast(3000L))
            val peaks = resampleToWaveformBars(energyFrames, 120)
            val (beats, bpm) = detectOnsetBeats(energyFrames, windowMs, timelineDurationMs, sensitivity)
            AudioAnalysisResult(
                waveformPeaks = peaks,
                beatMarkersMs = beats,
                estimatedBpm = bpm,
                durationMs = analyzedDurMs
            )
        } catch (e: Exception) {
            Log.w(AUDIO_DSP_TAG, "PCM analysis fallback triggered: ${e.message}")
            fallbackAnalysis(timelineDurationMs, 124, sensitivity)
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    private fun resampleToWaveformBars(frames: List<Float>, targetBars: Int): List<Float> {
        val maxVal = frames.maxOrNull()?.coerceAtLeast(0.02f) ?: 1f
        val result = ArrayList<Float>(targetBars)
        for (i in 0 until targetBars) {
            val startIdx = ((i.toFloat() / targetBars) * frames.size).toInt().coerceIn(0, frames.lastIndex)
            val endIdx = (((i + 1).toFloat() / targetBars) * frames.size).toInt().coerceIn(startIdx + 1, frames.size)
            var peak = 0f
            for (j in startIdx until endIdx) {
                if (frames[j] > peak) peak = frames[j]
            }
            // Mild perceptual log boost so quiet dynamics still read cleanly on mobile screens
            val norm = (peak / maxVal).coerceIn(0f, 1f)
            val shaped = (0.10f + 0.90f * (ln(1f + norm * 3.8f) / ln(4.8f))).coerceIn(0.08f, 1.0f)
            result.add(shaped)
        }
        return result
    }

    /**
     * Spectral-flux style adaptive local-energy peak detector.
     * Detects sudden energy jumps (kicks/snares/transients) above a sliding local mean.
     */
    private fun detectOnsetBeats(
        frames: List<Float>,
        windowMs: Long,
        timelineDurationMs: Long,
        sensitivity: Float
    ): Pair<List<Long>, Int> {
        val halfWin = 9 // ~450ms local energy window
        // Higher sensitivity -> lower threshold multiplier -> more beats detected
        val thresholdMult = (1.68f - (sensitivity.coerceIn(0.5f, 1.5f) - 0.5f) * 0.45f).coerceIn(1.15f, 1.75f)
        val minSpacingMs = when {
            sensitivity >= 1.25f -> 240L
            sensitivity <= 0.75f -> 460L
            else -> 330L
        }

        val maxE = frames.maxOrNull()?.coerceAtLeast(0.01f) ?: 1f
        val floorEnergy = maxE * 0.14f
        val beats = mutableListOf<Long>()
        var lastBeatMs = -minSpacingMs

        for (i in 1 until frames.lastIndex) {
            val e = frames[i]
            if (e < floorEnergy) continue
            // Local peak check
            if (e < frames[i - 1] || e < frames[i + 1]) continue

            val lo = (i - halfWin).coerceAtLeast(0)
            val hi = (i + halfWin).coerceAtMost(frames.lastIndex)
            var sum = 0f
            for (k in lo..hi) sum += frames[k]
            val localMean = sum / (hi - lo + 1)

            // Positive onset delta boost
            val onsetFlux = (e - frames[i - 1]).coerceAtLeast(0f)
            if (e > localMean * thresholdMult || (e > localMean * (thresholdMult - 0.14f) && onsetFlux > localMean * 0.32f)) {
                val timeMs = i * windowMs
                if (timeMs <= timelineDurationMs && timeMs - lastBeatMs >= minSpacingMs) {
                    beats.add(timeMs)
                    lastBeatMs = timeMs
                    if (beats.size >= 96) break
                }
            }
        }

        // Estimate BPM from median inter-beat interval
        val estimatedBpm = if (beats.size >= 3) {
            val intervals = (1 until beats.size).map { beats[it] - beats[it - 1] }.sorted()
            val medianMs = intervals[intervals.size / 2].coerceIn(260L, 1200L)
            var bpm = (60_000.0 / medianMs).roundToInt()
            while (bpm < 72) bpm *= 2
            while (bpm > 176) bpm /= 2
            bpm.coerceIn(68, 180)
        } else 124

        return beats to estimatedBpm
    }

    fun fallbackAnalysis(durationMs: Long, bpm: Int = 124, sensitivity: Float = 1.0f): AudioAnalysisResult {
        val safeDur = durationMs.coerceAtLeast(4000L)
        val intervalMs = (60_000L / bpm.coerceIn(60, 190)) * (if (sensitivity < 0.75f) 2L else 1L)
        val beats = mutableListOf<Long>()
        var t = 250L
        while (t < safeDur && beats.size < 96) {
            beats.add(t)
            t += intervalMs
        }
        val peaks = List(120) { i ->
            val posMs = (i / 120f) * safeDur
            val nearBeat = beats.any { abs(it - posMs) < 110f }
            val base = 0.24f + 0.42f * abs(sin(i * 0.37f + 0.4f))
            (if (nearBeat) (base + 0.34f) else base).coerceIn(0.10f, 1.0f)
        }
        return AudioAnalysisResult(peaks, beats, bpm, safeDur)
    }

    /**
     * Computes visual waveform energy scale factor at normalized frequency index (0..1)
     * given the active 5-band Equalizer gains (-12..+12 dB), so the waveform & spectrum
     * visually react immediately as the user drags EQ faders!
     */
    fun eqVisualGainMultiplier(eqBandsDb: List<Float>): Float {
        if (eqBandsDb.isEmpty()) return 1f
        val avgDb = eqBandsDb.average().toFloat()
        return (1f + (avgDb / 24f)).coerceIn(0.55f, 1.55f)
    }

    /**
     * Decodes real speech audio from a timeline video or audio URI into a compact 16kHz mono
     * 16-bit PCM WAV byte array (always under ~2MB for up to 45s) for direct multimodal Gemini
     * speech-to-subtitle transcription. Returns null if the URI has no audio track.
     */
    suspend fun extractSpeechAudioWavBytes(
        context: Context,
        uri: Uri,
        maxDurationMs: Long = 45_000L
    ): ByteArray? = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return@withContext null

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext null
            val srcSampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            } else 44100
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 1

            val targetRate = 16000
            val maxDecodeUs = maxDurationMs.coerceIn(3_000L, 45_000L) * 1000L
            val maxTargetSamples = ((maxDurationMs / 1000.0) * targetRate).toInt().coerceAtMost(targetRate * 45)
            val ratio = srcSampleRate.toDouble() / targetRate.toDouble()
            val outSamples = ShortArray(maxTargetSamples)
            var outCount = 0
            var srcFrameCursor = 0.0
            var nextEmitFrame = 0.0

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEOS = false
            var sawOutputEOS = false
            var loops = 0

            while (!sawOutputEOS && outCount < maxTargetSamples && loops < 8000) {
                loops++
                if (!sawInputEOS) {
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val size = extractor.readSampleData(inBuf, 0)
                            val pts = extractor.sampleTime
                            if (size < 0 || pts > maxDecodeUs) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEOS = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, pts, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 8_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val totalShorts = shortBuf.remaining()
                        var idx = 0
                        while (idx + channels <= totalShorts && outCount < maxTargetSamples) {
                            if (srcFrameCursor >= nextEmitFrame) {
                                var mono = 0
                                for (ch in 0 until channels) {
                                    mono += shortBuf.get(idx + ch).toInt()
                                }
                                outSamples[outCount++] = (mono / channels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                nextEmitFrame += ratio
                            }
                            srcFrameCursor += 1.0
                            idx += channels
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        sawOutputEOS = true
                    }
                }
            }

            if (outCount < targetRate / 4) return@withContext null

            val dataSize = outCount * 2
            val wav = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray())
                putInt(36 + dataSize)
                put("WAVE".toByteArray())
                put("fmt ".toByteArray())
                putInt(16)
                putShort(1) // PCM
                putShort(1) // Mono
                putInt(targetRate)
                putInt(targetRate * 2)
                putShort(2)
                putShort(16)
                put("data".toByteArray())
                putInt(dataSize)
                for (i in 0 until outCount) {
                    putShort(outSamples[i])
                }
            }
            wav.array()
        } catch (e: Exception) {
            Log.w(AUDIO_DSP_TAG, "Speech WAV extraction failed: ${e.message}")
            null
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }
}
