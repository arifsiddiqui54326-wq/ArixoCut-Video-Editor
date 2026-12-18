package com.example.engine

internal data class ClipTrimRange(val startMs: Long, val endMs: Long) {
    /** Delta is measured from the start of the gesture; the opposite edge stays fixed. */
    fun drag(fromStart: Boolean, deltaMs: Long): ClipTrimRange {
        require(startMs >= 0L && endMs > startMs)
        val minimum = minOf(100L, endMs - startMs)
        return if (fromStart) {
            copy(startMs = (startMs + deltaMs).coerceIn(0L, endMs - minimum))
        } else {
            // A right drag can restore the original edge, not go past the known source range.
            copy(endMs = (endMs + deltaMs).coerceIn(startMs + minimum, endMs))
        }
    }
}
