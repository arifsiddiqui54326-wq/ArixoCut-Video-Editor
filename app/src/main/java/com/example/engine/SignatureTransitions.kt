package com.example.engine

import kotlin.math.abs

internal enum class SignatureTransition(val id: String, val durationMs: Long) {
    IRIS("arixo_iris", 520),
    FLARE("arixo_flare", 380),
    SHUTTER("arixo_shutter", 420);

    companion object {
        fun forId(id: String) = entries.firstOrNull { it.id == id }
    }
}

internal data class TransitionCut(val timeMs: Long, val halfWindowMs: Long)

internal data class TransitionSpan(val startMs: Long, val endMs: Long)

internal fun signatureCuts(clips: List<TransitionSpan>, durationMs: Long): List<TransitionCut> =
    clips.zipWithNext().mapNotNull { (outgoing, incoming) ->
        if (outgoing.endMs != incoming.startMs) return@mapNotNull null
        val halfWindow = minOf(
            durationMs.coerceIn(160L, 1000L) / 2,
            (outgoing.endMs - outgoing.startMs) / 2,
            (incoming.endMs - incoming.startMs) / 2
        )
        if (halfWindow > 0L) TransitionCut(outgoing.endMs, halfWindow) else null
    }

/** Smoothstep, with zero slope at both the resting frame and the cut. */
internal fun cutTransitionAmount(timeMs: Long, cuts: List<TransitionCut>): Float {
    val right = cuts.binarySearchBy(timeMs) { it.timeMs }
    if (right >= 0) return 1f
    val insertion = -right - 1
    fun amount(cut: TransitionCut?): Float {
        if (cut == null) return 0f
        val x = (1f - abs(timeMs - cut.timeMs).toFloat() / cut.halfWindowMs).coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }
    return maxOf(amount(cuts.getOrNull(insertion - 1)), amount(cuts.getOrNull(insertion)))
}
