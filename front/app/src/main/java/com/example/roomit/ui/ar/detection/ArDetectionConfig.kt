package com.example.roomit.ui.ar.detection

internal object ArDetectionConfig {
    const val MIN_DISTANCE_M = 0.3f
    const val MAX_DISTANCE_M = 5f
    const val MIN_CAMERA_HEIGHT_DIFFERENCE_M = 0.25f
    // cos(약 9.94도): 사용자 요청에 맞춰 거의 수평인 표면만 허용한다.
    const val MIN_NORMAL_Y = 0.985f
    const val SAMPLE_SPACING_FRACTION = 0.04f
    const val EXTENDED_SAMPLE_SPACING_FRACTION = 0.08f
    const val REQUIRED_MATCHES = 2
    const val MATCH_HEIGHT_TOLERANCE_M = 0.08f
    const val STABLE_HEIGHT_TOLERANCE_M = 0.05f
    const val REQUIRED_FRAMES = 5
    const val STABLE_DURATION_MS = 250L
    const val MAX_FRAME_GAP_MS = 500L

    // Raw Depth: 기존 판정은 유지하고 보조 평면에 대해서만 사용한다.
    const val RAW_MIN_CONFIDENCE = 128
    const val RAW_REGION_FRACTION = 0.12f
    const val RAW_MAX_POINTS = 256
    const val RAW_MIN_POINTS = 12
    const val RANSAC_ITERATIONS = 64
    const val RANSAC_MIN_INLIER_RATIO = 0.60f
    const val RANSAC_INLIER_DISTANCE_M = 0.03f
    const val RANSAC_MIN_TRIANGLE_AREA_M2 = 0.00045f
    const val RAW_MAX_TARGET_SUPPORT_DISTANCE_M = 0.15f
    // 재투영 지연을 제한하며, 현재 깊이와의 일치도 함께 요구한다.
    const val RAW_MAX_REPROJECTED_AGE_MS = 7000L
    const val MAX_SURFACE_DISTANCE_DIFFERENCE_M = 0.10f
}
