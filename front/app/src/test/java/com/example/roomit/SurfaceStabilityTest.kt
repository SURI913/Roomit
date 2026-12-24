package com.example.roomit

import com.example.roomit.ui.ar.detection.SurfaceStability
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceStabilityTest {
    @Test fun requiresDistinctFramesAndElapsedTime() {
        val stability = SurfaceStability()
        repeat(10) { assertFalse(stability.update(0f, 1_000_000_000L)) }
        for (i in 1L..4L) {
            assertFalse(stability.update(0.02f, 1_000_000_000L + i * 50_000_000L))
        }
        assertTrue(stability.update(0.03f, 1_250_000_000L))
    }

    @Test fun restartsWhenHeightChangesOrTrackingIsLost() {
        val stability = SurfaceStability()
        repeat(5) { stability.update(0f, 1_000_000_000L + it * 70_000_000L) }
        assertTrue(stability.update(0.01f, 1_350_000_000L))
        assertFalse(stability.update(0.1f, 1_420_000_000L))
        repeat(4) { stability.update(0.1f, 1_490_000_000L + it * 70_000_000L) }
        assertTrue(stability.update(0.1f, 1_770_000_000L))
        stability.reset()
        assertFalse(stability.update(0.1f, 1_840_000_000L))
    }

    @Test fun doesNotCountFramesAcrossALongGap() {
        val stability = SurfaceStability()
        repeat(5) { stability.update(0f, 1_000_000_000L + it * 70_000_000L) }
        assertFalse(stability.update(0f, 2_000_000_000L))
    }
}
