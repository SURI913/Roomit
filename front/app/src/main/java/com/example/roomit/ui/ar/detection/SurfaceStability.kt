package com.example.roomit.ui.ar.detection

import kotlin.math.abs

/** 높이가 5cm 이내로 유지되는 서로 다른 카메라 프레임을 확인한다. */
internal class SurfaceStability {
    private var referenceHeight = 0f
    private var startTimestamp = 0L
    private var lastTimestamp = 0L
    private var frameCount = 0

    fun update(height: Float, timestamp: Long): Boolean {
        if (frameCount == 0 ||
            timestamp < lastTimestamp ||
            timestamp - lastTimestamp > ArDetectionConfig.MAX_FRAME_GAP_MS * 1_000_000L ||
            abs(height - referenceHeight) > ArDetectionConfig.STABLE_HEIGHT_TOLERANCE_M
        ) {
            referenceHeight = height
            startTimestamp = timestamp
            frameCount = 0
        }

        if (frameCount == 0 || timestamp != lastTimestamp) {
            frameCount++
            lastTimestamp = timestamp
        }

        return frameCount >= ArDetectionConfig.REQUIRED_FRAMES &&
            timestamp - startTimestamp >= ArDetectionConfig.STABLE_DURATION_MS * 1_000_000L
    }

    fun reset() {
        frameCount = 0
        lastTimestamp = 0L
    }
}
