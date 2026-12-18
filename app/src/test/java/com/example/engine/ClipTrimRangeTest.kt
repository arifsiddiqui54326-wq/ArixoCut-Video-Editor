package com.example.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class ClipTrimRangeTest {
    @Test fun leftMovesOnlyStart() {
        assertEquals(ClipTrimRange(1005, 4500), ClipTrimRange(1000, 4500).drag(true, 5))
    }
    @Test fun rightMovesOnlyEnd() {
        assertEquals(ClipTrimRange(1000, 4495), ClipTrimRange(1000, 4500).drag(false, -5))
    }
    @Test fun keepsMinimumDurationAndKnownSourceBoundaries() {
        val original = ClipTrimRange(1000, 4500)
        assertEquals(ClipTrimRange(4400, 4500), original.drag(true, 8000))
        assertEquals(ClipTrimRange(1000, 1100), original.drag(false, -8000))
        assertEquals(ClipTrimRange(0, 4500), original.drag(true, -8000))
        assertEquals(original, original.drag(false, 8000))
    }
    @Test fun veryShortClipDoesNotInventFrames() {
        val original = ClipTrimRange(0, 50)
        assertEquals(original, original.drag(true, 80))
        assertEquals(original, original.drag(false, -80))
    }
}
