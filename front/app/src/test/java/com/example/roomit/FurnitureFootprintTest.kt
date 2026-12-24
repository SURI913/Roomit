package com.example.roomit

import com.example.roomit.ui.ar.detection.ArDetectionConfig
import com.example.roomit.ui.ar.collision.FurnitureFootprint
import kotlin.math.cos
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FurnitureFootprintTest {
    @Test fun requiresBothDimensionsEvenWhenTotalAreaIsLargeEnough() {
        val chair = FurnitureFootprint(1.01f, 1.19f)
        assertTrue(chair.fitsPlane(1.1f, 1.3f))
        assertTrue(chair.fitsPlane(1.3f, 1.1f))
        assertFalse(chair.fitsPlane(2f, .7f))
        assertFalse(chair.fitsPlane(1f, 1.5f))
    }

    @Test fun narrowerNormalThresholdAcceptsNearlyHorizontalSurfaces() {
        assertTrue(cos(Math.toRadians(9.0)) >= ArDetectionConfig.MIN_NORMAL_Y)
        assertFalse(cos(Math.toRadians(15.0)) >= ArDetectionConfig.MIN_NORMAL_Y)
    }
}
