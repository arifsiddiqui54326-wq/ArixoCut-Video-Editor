package com.example.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SignatureTransitionsTest {
    @Test fun smoothPeakAtCutAndRestOutside() {
        val cuts = signatureCuts(listOf(TransitionSpan(0, 1200), TransitionSpan(1200, 2400)), 400)
        assertEquals(listOf(TransitionCut(1200, 200)), cuts)
        assertEquals(0f, cutTransitionAmount(1000, cuts), 0f)
        assertEquals(.5f, cutTransitionAmount(1100, cuts), 0f)
        assertEquals(1f, cutTransitionAmount(1200, cuts), 0f)
        assertEquals(.5f, cutTransitionAmount(1300, cuts), 0f)
        assertEquals(0f, cutTransitionAmount(1400, cuts), 0f)
    }

    @Test fun shortMiddleClipDoesNotStackTwoTransitions() {
        val cuts = signatureCuts(
            listOf(TransitionSpan(0, 1000), TransitionSpan(1000, 1100), TransitionSpan(1100, 2100)), 600
        )
        assertEquals(listOf(TransitionCut(1000, 50), TransitionCut(1100, 50)), cuts)
        assertEquals(0f, cutTransitionAmount(1050, cuts), 0f)
        assertEquals(1f, cutTransitionAmount(1100, cuts), 0f)
    }

    @Test fun gapsAndSingleClipsHaveNoTransition() {
        assertTrue(signatureCuts(listOf(TransitionSpan(0, 1000), TransitionSpan(1200, 2000)), 500).isEmpty())
        assertTrue(signatureCuts(listOf(TransitionSpan(0, 1200)), 500).isEmpty())
        assertEquals(0f, cutTransitionAmount(123L, emptyList()), 0f)
    }

    @Test fun registryAndDurationBounds() {
        assertEquals(SignatureTransition.FLARE, SignatureTransition.forId("arixo_flare"))
        assertNull(SignatureTransition.forId("cross_dissolve"))
        val spans = listOf(TransitionSpan(0, 2500), TransitionSpan(2500, 5000))
        assertEquals(80L, signatureCuts(spans, 0).single().halfWindowMs)
        assertEquals(500L, signatureCuts(spans, 5000).single().halfWindowMs)
    }
}
