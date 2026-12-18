package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilmstripSamplingTest {
    @Test fun evenlySpacedInsideTrim() {
        assertEquals(listOf(1500L, 2500L, 3500L, 4500L), filmstripSampleTimes(1000, 5000, 4))
    }

    @Test fun identicalSourceWithDifferentTrimsUsesDifferentTimes() {
        assertEquals(listOf(250L, 750L), filmstripSampleTimes(0, 1000, 2))
        assertEquals(listOf(4250L, 4750L), filmstripSampleTimes(4000, 5000, 2))
    }

    @Test fun veryShortClipNeverSamplesAtEnd() {
        assertTrue(filmstripSampleTimes(80, 81, 16).all { it == 80L })
    }

    @Test fun invalidRangesAndEmptyStripHaveNoSamples() {
        assertTrue(filmstripSampleTimes(20, 10, 2).isEmpty())
        assertTrue(filmstripSampleTimes(0, 1000, 0).isEmpty())
        assertTrue(filmstripSampleTimes(-10, 1000, 2).isEmpty())
    }
}
