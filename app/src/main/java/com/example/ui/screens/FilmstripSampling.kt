package com.example.ui.screens

/** One evenly spaced sample per tile, inside the source's trimmed interval. */
internal fun filmstripSampleTimes(startMs: Long, endMs: Long, tileCount: Int): List<Long> {
    if (tileCount <= 0 || endMs <= startMs || startMs < 0L) return emptyList()
    val span = endMs - startMs
    return List(tileCount) { tile ->
        startMs + (span * ((tile + 0.5) / tileCount)).toLong().coerceIn(0L, span - 1L)
    }
}
