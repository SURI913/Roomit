package com.example.roomit

import com.example.roomit.ui.ar.detection.ArDetectionConfig
import com.example.roomit.ui.ar.detection.FloorPoint
import com.example.roomit.ui.ar.detection.RansacFloorFit
import kotlin.math.abs
import kotlin.math.tan
import org.junit.Assert.*
import org.junit.Test

class RansacFloorFitTest {
    @Test fun recoversFloorFromNoisyPointsAndOutliers() {
        val floor = (-3..3).flatMap { x ->
            (-3..3).map { z -> FloorPoint(x * .1f, -1f + ((x + z) % 3) * .005f, z * .1f - 2f) }
        }
        val outliers = (0..14).map { i -> FloorPoint((i % 5) * .1f, -.4f, (i / 5) * .1f - 2f) }
        val fit = requireNotNull(RansacFloorFit.fit(floor + outliers))
        assertEquals(floor.size, fit.inliers.size)
        assertTrue(fit.plane.normal.y > .99f)
        assertTrue(fit.rmsErrorM < .01f)
        val target = requireNotNull(fit.plane.intersect(FloorPoint(0f, 0f, 0f), FloorPoint(0f, -1f, -2f)))
        assertTrue(abs(target.y + 1f) < .02f)
        assertTrue(fit.supports(target))
        assertFalse(fit.supports(FloorPoint(1f, -1f, -2f)))
    }

    @Test fun returnsSteepPlaneForSlopeRejection() {
        val rise = tan(Math.toRadians(35.0)).toFloat()
        val points = (-3..3).flatMap { x ->
            (-3..3).map { z -> FloorPoint(x * .1f, -1f + x * .1f * rise, z * .1f - 2f) }
        }
        val fit = requireNotNull(RansacFloorFit.fit(points))
        assertTrue(fit.plane.normal.y < ArDetectionConfig.MIN_NORMAL_Y)
        assertEquals(points.size, fit.inliers.size)
    }

    @Test fun rejectsTooFewOrCollinearSamples() {
        assertNull(RansacFloorFit.fit(List(11) { FloorPoint(it * .1f, 0f, 0f) }))
        assertNull(RansacFloorFit.fit(List(30) { FloorPoint(it * .1f, 0f, -1f) }))
    }
}
