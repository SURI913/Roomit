package com.example.roomit.ui.ar.detection

import com.example.roomit.ui.ar.collision.SurfaceRejection
import android.media.Image
import androidx.compose.ui.unit.IntSize
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import com.google.ar.core.Pose
import java.nio.ByteOrder
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal data class RawFloorCandidate(val pose: Pose, val distanceM: Float)

internal data class RawDepthAttempt(
    val rejection: SurfaceRejection? = null,
    val candidate: RawFloorCandidate? = null,
)

/** 기존 Hit Test 후보가 부족할 때만 중앙 주변의 Raw Depth를 3D 평면으로 만든다. */
internal object RawDepthFloorEstimator {

    fun estimate(frame: Frame, viewport: IntSize): RawDepthAttempt = try {
        frame.acquireRawDepthImage16Bits().use { depth ->
            frame.acquireRawDepthConfidenceImage().use { confidence ->
                estimate(frame, viewport, depth, confidence)
            }
        }
    } catch (_: Exception) {
        RawDepthAttempt()
    }

    private fun estimate(frame: Frame, viewport: IntSize, depth: Image, confidence: Image): RawDepthAttempt {
        val timestamp = depth.timestamp
        val ageNs = frame.timestamp - timestamp
        val fresh = timestamp == frame.timestamp
        if (timestamp <= 0L || timestamp > frame.timestamp ||
            ageNs > ArDetectionConfig.RAW_MAX_REPROJECTED_AGE_MS * 1_000_000L
        ) {
            return RawDepthAttempt()
        }
        // 같은 Frame에서 획득한 confidence와 재투영 depth의 원본 타임스탬프는 다를 수 있다.
        if (depth.width != confidence.width || depth.height != confidence.height) {
            return RawDepthAttempt()
        }

        val width = depth.width
        val height = depth.height
        val cameraPose = frame.camera.pose
        val intrinsics = frame.camera.textureIntrinsics
        val dimensions = intrinsics.imageDimensions
        val focal = intrinsics.focalLength
        val principal = intrinsics.principalPoint
        val fx = focal[0] * width / dimensions[0]
        val fy = focal[1] * height / dimensions[1]
        val cx = principal[0] * width / dimensions[0]
        val cy = principal[1] * height / dimensions[1]
        if (!fx.isFinite() || !fy.isFinite() || fx <= 0f || fy <= 0f) return RawDepthAttempt()

        val centerX = viewport.width / 2f
        val centerY = viewport.height / 2f
        val currentHits = frame.hitTest(centerX, centerY)
        val currentDepth = ArRayVisibility.nearestDepthDistance(currentHits)
        val foreground = ArRayVisibility.nearestSurfaceDistance(currentHits)
        if (!fresh && currentDepth == null) return RawDepthAttempt()
        val radius = minOf(viewport.width, viewport.height) * ArDetectionConfig.RAW_REGION_FRACTION
        val viewCoordinates = floatArrayOf(
            centerX, centerY,
            centerX - radius, centerY - radius, centerX + radius, centerY - radius,
            centerX - radius, centerY + radius, centerX + radius, centerY + radius,
        )
        val textureCoordinates = FloatArray(viewCoordinates.size)
        frame.transformCoordinates2d(Coordinates2d.VIEW, viewCoordinates, Coordinates2d.TEXTURE_NORMALIZED, textureCoordinates)
        if (textureCoordinates.any { !it.isFinite() }) return RawDepthAttempt()

        val xCoordinates = textureCoordinates.filterIndexed { index, _ -> index % 2 == 0 }.map { it * width }
        val yCoordinates = textureCoordinates.filterIndexed { index, _ -> index % 2 != 0 }.map { it * height }
        val xMin = xCoordinates.min().toInt().coerceIn(0, width - 1)
        val xMax = ceil(xCoordinates.max()).toInt().coerceIn(0, width - 1)
        val yMin = yCoordinates.min().toInt().coerceIn(0, height - 1)
        val yMax = ceil(yCoordinates.max()).toInt().coerceIn(0, height - 1)

        val depthPlane = depth.planes[0]
        val confidencePlane = confidence.planes[0]
        val depthBuffer = depthPlane.buffer.order(ByteOrder.nativeOrder())
        val confidenceBuffer = confidencePlane.buffer
        val depthBase = depthBuffer.position()
        val confidenceBase = confidenceBuffer.position()
        val cameraOrigin = cameraPose.translation.toFloorPoint()

        fun sampleAt(x: Int, y: Int, requireBelowCamera: Boolean = true): FloorPoint? {
            val confidenceIndex = confidenceBase + y * confidencePlane.rowStride + x * confidencePlane.pixelStride
            val depthIndex = depthBase + y * depthPlane.rowStride + x * depthPlane.pixelStride
            if (confidenceIndex >= confidenceBuffer.limit() || depthIndex + 1 >= depthBuffer.limit()) return null
            val certainty = confidenceBuffer.get(confidenceIndex).toInt() and 0xff
            val millimeters = depthBuffer.getShort(depthIndex).toInt() and 0xffff
            if (certainty < ArDetectionConfig.RAW_MIN_CONFIDENCE || millimeters == 0) return null
            val z = millimeters / 1000f
            val point = cameraPose.transformPoint(floatArrayOf(z * (x - cx) / fx, z * (cy - y) / fy, -z)).toFloorPoint()
            if ((point - cameraOrigin).length() !in ArDetectionConfig.MIN_DISTANCE_M..ArDetectionConfig.MAX_DISTANCE_M) return null
            if (requireBelowCamera && point.y > cameraOrigin.y - ArDetectionConfig.MIN_CAMERA_HEIGHT_DIFFERENCE_M) return null
            return point
        }

        val points = mutableListOf<FloorPoint>()
        val area = (xMax - xMin + 1) * (yMax - yMin + 1)
        val step = ceil(sqrt(area / (ArDetectionConfig.RAW_MAX_POINTS * 4f))).toInt().coerceAtLeast(1)
        for (y in yMin..yMax step step) {
            for (x in xMin..xMax step step) {
                sampleAt(x, y)?.let(points::add)
            }
        }
        val sampled = if (points.size <= ArDetectionConfig.RAW_MAX_POINTS) points else {
            List(ArDetectionConfig.RAW_MAX_POINTS) { i -> points[i * points.size / ArDetectionConfig.RAW_MAX_POINTS] }
        }
        if (sampled.size < ArDetectionConfig.RAW_MIN_POINTS) return RawDepthAttempt()

        val fit = RansacFloorFit.fit(sampled) ?: return RawDepthAttempt()
        val ratio = fit.inliers.size.toFloat() / sampled.size
        if (ratio < ArDetectionConfig.RANSAC_MIN_INLIER_RATIO) return RawDepthAttempt()
        if (fit.plane.normal.y < ArDetectionConfig.MIN_NORMAL_Y) return RawDepthAttempt(SurfaceRejection.NON_HORIZONTAL)

        val u = xCoordinates[0]
        val v = yCoordinates[0]
        val ray = cameraPose.rotateVector(floatArrayOf((u - cx) / fx, (cy - v) / fy, -1f)).toFloorPoint()
        val target = fit.plane.intersect(cameraOrigin, ray) ?: return RawDepthAttempt()
        val distance = (target - cameraOrigin).length()
        if (distance !in ArDetectionConfig.MIN_DISTANCE_M..ArDetectionConfig.MAX_DISTANCE_M ||
            target.y > cameraOrigin.y - ArDetectionConfig.MIN_CAMERA_HEIGHT_DIFFERENCE_M
        ) return RawDepthAttempt()
        if (ArRayVisibility.isOccluded(distance, foreground)) return RawDepthAttempt(SurfaceRejection.OCCLUDED)
        if (!fresh && !ArRayVisibility.agreesWithCurrentDepth(distance, currentDepth)) {
            return RawDepthAttempt()
        }
        if (!fit.supports(target)) return RawDepthAttempt()

        // 중앙에 신뢰도 높은 다른 표면이 확인되면 그 뒤로 가구를 배치하지 않는다.
        val centerSample = sampleAt(
            u.roundToInt().coerceIn(0, width - 1), v.roundToInt().coerceIn(0, height - 1),
            requireBelowCamera = false,
        )
        if (centerSample != null && fit.plane.distance(centerSample) > ArDetectionConfig.MATCH_HEIGHT_TOLERANCE_M) {
            return RawDepthAttempt(SurfaceRejection.OCCLUDED)
        }

        val facing = cameraOrigin - target
        val halfYaw = atan2(facing.x, facing.z) / 2f
        val uprightPose = Pose(target.toArray(), floatArrayOf(0f, sin(halfYaw), 0f, cos(halfYaw)))
        return RawDepthAttempt(
            candidate = RawFloorCandidate(uprightPose, distance),
        )
    }

    private fun FloatArray.toFloorPoint() = FloorPoint(this[0], this[1], this[2])
}
