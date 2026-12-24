package com.example.roomit.ui.ar.collision

/** GLB 바운딩 박스의 바닥 가로(X)와 깊이(Z), 단위는 미터다. */
internal data class FurnitureFootprint(val widthM: Float, val depthM: Float) {
    fun fitsPlane(extentX: Float, extentZ: Float): Boolean {
        val direct = extentX >= widthM && extentZ >= depthM
        val rotated = extentX >= depthM && extentZ >= widthM
        return direct || rotated
    }
}

internal enum class SurfaceRejection {
    NON_HORIZONTAL,
    TOO_SMALL,
    OCCLUDED,
}
