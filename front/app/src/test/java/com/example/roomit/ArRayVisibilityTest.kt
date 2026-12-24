package com.example.roomit

import com.example.roomit.ui.ar.detection.ArRayVisibility
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArRayVisibilityTest {
    @Test fun rejectsFloorBehindNearerSurface() {
        assertTrue(ArRayVisibility.isOccluded(2.5f, 1f))
        assertFalse(ArRayVisibility.isOccluded(2.5f, 2.46f))
        assertFalse(ArRayVisibility.isOccluded(2.5f, null))
    }

    @Test fun reprojectedDepthRequiresMatchingCurrentMeasurement() {
        assertTrue(ArRayVisibility.agreesWithCurrentDepth(2f, 2.04f))
        assertFalse(ArRayVisibility.agreesWithCurrentDepth(2f, 1.1f))
        assertFalse(ArRayVisibility.agreesWithCurrentDepth(2f, null))
    }
}
