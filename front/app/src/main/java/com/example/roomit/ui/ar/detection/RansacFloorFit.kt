package com.example.roomit.ui.ar.detection

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

internal data class FloorPoint(val x: Float, val y: Float, val z: Float) {
    operator fun minus(other: FloorPoint) = FloorPoint(x - other.x, y - other.y, z - other.z)
    operator fun plus(other: FloorPoint) = FloorPoint(x + other.x, y + other.y, z + other.z)
    operator fun times(scale: Float) = FloorPoint(x * scale, y * scale, z * scale)
    fun dot(other: FloorPoint) = x * other.x + y * other.y + z * other.z
    fun cross(other: FloorPoint) = FloorPoint(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)
    fun length() = sqrt(dot(this))
    fun toArray() = floatArrayOf(x, y, z)
}

internal data class FloorPlane(val normal: FloorPoint, val offset: Float) {
    fun distance(point: FloorPoint) = abs(normal.dot(point) + offset)

    fun intersect(origin: FloorPoint, direction: FloorPoint): FloorPoint? {
        val denominator = normal.dot(direction)
        if (abs(denominator) < 0.0001f) return null
        val t = -(normal.dot(origin) + offset) / denominator
        return if (t.isFinite() && t > 0f) origin + direction * t else null
    }
}

internal data class FloorFit(val plane: FloorPlane, val inliers: List<FloorPoint>) {
    val rmsErrorM get() = rms(plane, inliers)

    fun supports(point: FloorPoint): Boolean {
        val margin = ArDetectionConfig.RANSAC_INLIER_DISTANCE_M
        return point.x in (inliers.minOf { it.x } - margin)..(inliers.maxOf { it.x } + margin) &&
            point.z in (inliers.minOf { it.z } - margin)..(inliers.maxOf { it.z } + margin) &&
            inliers.any { (it - point).length() <= ArDetectionConfig.RAW_MAX_TARGET_SUPPORT_DISTANCE_M }
    }
}

/** 세 점에서 가설을 만들고 주변 3D 점들의 수직거리로 바닥 평면을 추정한다. */
internal object RansacFloorFit {
    fun fit(points: List<FloorPoint>, random: Random = Random(0)): FloorFit? {
        if (points.size < ArDetectionConfig.RAW_MIN_POINTS) return null
        var bestInliers = emptyList<FloorPoint>()
        var bestPlane: FloorPlane? = null
        var bestError = Float.POSITIVE_INFINITY

        repeat(ArDetectionConfig.RANSAC_ITERATIONS) {
            val a = points[random.nextInt(points.size)]
            val b = points[random.nextInt(points.size)]
            val c = points[random.nextInt(points.size)]
            val cross = (b - a).cross(c - a)
            val length = cross.length()
            if (length < 2f * ArDetectionConfig.RANSAC_MIN_TRIANGLE_AREA_M2) return@repeat
            val normal = cross * (if (cross.y < 0f) -1f / length else 1f / length)

            val plane = FloorPlane(normal, -normal.dot(a))
            val inliers = points.filter { plane.distance(it) <= ArDetectionConfig.RANSAC_INLIER_DISTANCE_M }
            val error = if (inliers.isEmpty()) Float.POSITIVE_INFINITY else rms(plane, inliers)
            if (inliers.size > bestInliers.size || (inliers.size == bestInliers.size && error < bestError)) {
                bestInliers = inliers
                bestError = error
                bestPlane = plane
            }
        }

        if (bestInliers.size < ArDetectionConfig.RAW_MIN_POINTS) return null
        val hypothesis = bestPlane ?: return null
        // 가파른 평면도 추정 결과에 남겨 실제 기울기 탈락 원인을 기록한다.
        // 거의 수직인 면에는 y=f(x,z) 재피팅이 부적합하므로 원래 가설을 사용한다.
        val plane = if (hypothesis.normal.y >= 0.5f) refit(bestInliers) ?: return null else hypothesis
        val inliers = points.filter { plane.distance(it) <= ArDetectionConfig.RANSAC_INLIER_DISTANCE_M }
        if (inliers.size < ArDetectionConfig.RAW_MIN_POINTS) return null
        return FloorFit(plane, inliers)
    }

    /** 수평면 근처라는 가정 아래 y = ax + bz + c를 최소제곱법으로 다시 구한다. */
    private fun refit(points: List<FloorPoint>): FloorPlane? {
        val center = points.reduce { sum, point -> sum + point } * (1f / points.size)
        var xx = 0.0
        var zz = 0.0
        var xz = 0.0
        var xy = 0.0
        var zy = 0.0
        for (point in points) {
            val p = point - center
            xx += p.x.toDouble() * p.x
            zz += p.z.toDouble() * p.z
            xz += p.x.toDouble() * p.z
            xy += p.x.toDouble() * p.y
            zy += p.z.toDouble() * p.y
        }
        val determinant = xx * zz - xz * xz
        if (determinant <= 1e-10) return null
        val a = ((xy * zz - zy * xz) / determinant).toFloat()
        val b = ((zy * xx - xy * xz) / determinant).toFloat()
        val rawNormal = FloorPoint(-a, 1f, -b)
        val normal = rawNormal * (1f / rawNormal.length())
        return FloorPlane(normal, -normal.dot(center))
    }
}

private fun rms(plane: FloorPlane, points: List<FloorPoint>): Float =
    sqrt(points.sumOf { point -> plane.distance(point).toDouble().let { it * it } } / points.size).toFloat()
