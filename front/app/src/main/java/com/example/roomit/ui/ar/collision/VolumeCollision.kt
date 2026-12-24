package com.example.roomit.ui.ar.collision

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.ceil

internal enum class VolumeStatus { CLEAR, COLLISION, INSUFFICIENT, UNAVAILABLE, UNSUPPORTED, ERROR }

internal data class VolumeResult(val status: VolumeStatus) {
    val allowed get() = status == VolumeStatus.CLEAR
}

// Collision margins, in metres. A depth observation is a surface, not a solid ray.
private const val FLOOR_MARGIN_M = 0.08f
private const val INSET_M = 0.02f
private const val MIN_VALID = 24
private const val MIN_RATIO = 0.5f

internal class VolumeCollision(
    halfWidth: Float, height: Float, halfDepth: Float,
) {
    private val low = floatArrayOf(-halfWidth + INSET_M, FLOOR_MARGIN_M, -halfDepth + INSET_M)
    private val high = floatArrayOf(halfWidth - INSET_M, height - INSET_M, halfDepth - INSET_M)

    // m transforms OpenGL camera coordinates into the bottom-centred furniture frame.
    fun evaluate(
        m: FloatArray, width: Int, height: Int, fx: Float, fy: Float, cx: Float, cy: Float,
        data: ByteBuffer, rowStride: Int, pixelStride: Int,
    ): VolumeResult {
        if ((0..2).any { low[it] >= high[it] }) return VolumeResult(VolumeStatus.INSUFFICIENT)
        val buffer = data.slice().order(ByteOrder.LITTLE_ENDIAN)
        val step = ceil(maxOf(width, height) / 192.0).toInt().coerceAtLeast(1)
        val previous = BooleanArray(width)
        var rays = 0
        var valid = 0
        var foreground = 0
        for (v in 0 until height step step) {
            val y = (cy - v) / fy
            var left = false
            var upperLeft = false
            for (u in 0 until width step step) {
                val x = (u - cx) / fx
                // Slab intersection. The ray parameter is optical-axis depth in metres.
                var near = 0f
                var far = Float.POSITIVE_INFINITY
                for (i in 0..2) {
                    val origin = m[12 + i]
                    val dir = m[i] * x + m[4 + i] * y - m[8 + i]
                    if (abs(dir) < 1e-6f) {
                        if (origin < low[i] || origin > high[i]) { far = -1f; break }
                    } else {
                        val a = (low[i] - origin) / dir
                        val b = (high[i] - origin) / dir
                        near = maxOf(near, minOf(a, b))
                        far = minOf(far, maxOf(a, b))
                        if (near >= far) break
                    }
                }
                var hit = false
                if (near < far) {
                    rays++
                    val mm = buffer.getShort(v * rowStride + u * pixelStride).toInt() and 0xffff
                    if (mm > 0) {
                        valid++
                        val z = mm * 0.001f
                        if (z < near) foreground++
                        hit = z >= near && z <= far
                        if (hit && left && previous[u] && upperLeft) {
                            return VolumeResult(VolumeStatus.COLLISION)
                        }
                    }
                }
                upperLeft = previous[u]
                previous[u] = hit
                left = hit
            }
        }
        val status = when {
            valid - foreground < MIN_VALID || valid - foreground < rays * MIN_RATIO -> VolumeStatus.INSUFFICIENT
            else -> VolumeStatus.CLEAR
        }
        return VolumeResult(status)
    }
}
