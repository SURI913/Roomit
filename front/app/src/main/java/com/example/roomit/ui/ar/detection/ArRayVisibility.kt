package com.example.roomit.ui.ar.detection

import com.google.ar.core.DepthPoint
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.TrackingState
import kotlin.math.abs

/** 카메라 바로 앞의 실제 표면이 의자 배치 후보를 가로막는지 확인한다. */
internal object ArRayVisibility {
    fun nearestSurfaceHit(hits: List<HitResult>): HitResult? = hits
        .filter { hit ->
            val trackable = hit.trackable
            trackable.trackingState == TrackingState.TRACKING && hit.distance.isFinite() && hit.distance > 0f &&
                (trackable is DepthPoint || (trackable is Plane && trackable.isPoseInPolygon(hit.hitPose)))
        }.minByOrNull { it.distance }

    fun nearestSurfaceDistance(hits: List<HitResult>): Float? = nearestSurfaceHit(hits)?.distance

    fun nearestDepthDistance(hits: List<HitResult>): Float? = hits
        .filter { it.trackable is DepthPoint && it.trackable.trackingState == TrackingState.TRACKING &&
            it.distance.isFinite() && it.distance > 0f }
        .minOfOrNull { it.distance }

    fun isOccluded(candidateDistance: Float, nearestSurface: Float?): Boolean =
        nearestSurface != null && candidateDistance - nearestSurface > ArDetectionConfig.MAX_SURFACE_DISTANCE_DIFFERENCE_M

    fun agreesWithCurrentDepth(candidateDistance: Float, depthDistance: Float?): Boolean =
        depthDistance != null && abs(candidateDistance - depthDistance) <= ArDetectionConfig.MAX_SURFACE_DISTANCE_DIFFERENCE_M
}
