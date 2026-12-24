package com.example.roomit.ui.ar

import com.example.roomit.ui.ar.collision.FurnitureFootprint
import com.example.roomit.ui.ar.collision.SurfaceRejection
import com.example.roomit.ui.ar.collision.VolumeCollision
import com.example.roomit.ui.ar.collision.VolumeResult
import com.example.roomit.ui.ar.collision.VolumeStatus
import com.example.roomit.ui.ar.detection.ArDetectionConfig
import com.example.roomit.ui.ar.detection.ArRayVisibility
import com.example.roomit.ui.ar.detection.RawDepthFloorEstimator
import com.example.roomit.ui.ar.detection.RawFloorCandidate
import com.example.roomit.ui.ar.detection.SurfaceStability
import com.example.roomit.ui.ar.rendering.ArContactShadow
import androidx.compose.runtime.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.google.android.filament.Engine
import com.google.ar.core.*
import io.github.sceneview.ar.node.AnchorNode
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Position
import io.github.sceneview.node.ModelNode
import io.github.sceneview.node.Node
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

internal data class SurfaceScan(
    val volume: VolumeResult? = null,
    val hit: HitResult? = null,
    val stable: Boolean = false,
    val offset: IntOffset = IntOffset.Zero,
    val matchingCount: Int = 0,
    val rawCandidate: RawFloorCandidate? = null,
    val rejection: SurfaceRejection? = null,
    val rejectedSurfacePose: Pose? = null,
) {
    val canPlace get() = stable && hasCandidate && volume?.allowed == true
    val hasCandidate get() = hit != null || rawCandidate != null
    val guidePose get() = rawCandidate?.pose ?: hit?.hitPose ?: rejectedSurfacePose.takeIf { rejection != null }
}

/** 가구 모델을 재사용하며 배치 위치와 회전을 관리한다. */
internal class ArPlacementController(
    private val engine: Engine,
    private val nodes: MutableList<Node>,
    private val contactShadow: ArContactShadow,
    val model: ModelNode,
) {
    private val footprint by lazy {
        // 모델의 실제 X/Z 크기를 사용하므로 상품명이나 크기 표시 문자열에 의존하지 않는다.
        FurnitureFootprint(abs(model.size.x), abs(model.size.z))
    }
    val furnitureFootprint get() = footprint
    private var anchorNode: AnchorNode? = null
    private val surfaceStability = SurfaceStability()
    private val rawSurfaceStability = SurfaceStability()
    /** 현재 가구가 앵커에 연결되어 있는지 나타낸다. */
    var placed by mutableStateOf(false)
        private set

    private var degrees = 0f

    private data class SurfaceSample(val hit: HitResult, val offset: IntOffset)

    private class HitDiagnostics {
        var planeDirectionRejected = 0
        var planeNormalRejected = 0
        var depthNormalRejected = 0
        var occluded = 0
        var wallHits = 0
        var tooSmall = 0
        var nearestSurfacePose: Pose? = null

        fun rejection(rawRejection: SurfaceRejection?): SurfaceRejection? = when {
            tooSmall > 0 -> SurfaceRejection.TOO_SMALL
            occluded > 0 || rawRejection == SurfaceRejection.OCCLUDED -> SurfaceRejection.OCCLUDED
            wallHits > 0 || planeDirectionRejected > 0 || planeNormalRejected > 0 || depthNormalRejected > 0 ||
                rawRejection == SurfaceRejection.NON_HORIZONTAL -> SurfaceRejection.NON_HORIZONTAL
            else -> null
        }
    }

    private fun resetSurfaceStability() {
        surfaceStability.reset()
        rawSurfaceStability.reset()
    }

    /** 중앙과 주변 네 점에서 바닥 후보를 비교하고 여러 프레임에 걸쳐 안정성을 검사한다. */
    fun findSurface(frame: Frame, viewport: IntSize, depthEnabled: Boolean): SurfaceScan {
        val scan = scanFloor(frame, viewport, depthEnabled)
        if (!scan.stable || !scan.hasCandidate) return scan
        return scan.copy(volume = checkVolume(frame, targetPose(scan), degrees, depthEnabled))
    }

    private fun targetPose(scan: SurfaceScan) =
        scan.rawCandidate?.pose ?: placementPose(requireNotNull(scan.hit))

    private val volume by lazy {
        VolumeCollision(footprint.widthM / 2, abs(model.size.y), footprint.depthM / 2)
    }

    private fun checkVolume(frame: Frame, anchor: Pose, yaw: Float, enabled: Boolean): VolumeResult {
        if (!enabled) return VolumeResult(VolumeStatus.UNSUPPORTED)
        if (frame.camera.trackingState != TrackingState.TRACKING) return VolumeResult(VolumeStatus.UNAVAILABLE)
        val half = Math.toRadians(yaw.toDouble()).toFloat() / 2
        val box = anchor.compose(Pose.makeTranslation(model.position.x, 0f, model.position.z))
            .compose(Pose.makeRotation(0f, sin(half), 0f, cos(half)))
            .compose(Pose.makeTranslation(model.center.x * model.scale.x, 0f, model.center.z * model.scale.z))
        val matrix = FloatArray(16)
        box.inverse().compose(frame.camera.pose).toMatrix(matrix, 0)
        val intrinsics = frame.camera.textureIntrinsics
        val dimensions = intrinsics.imageDimensions
        val focal = intrinsics.focalLength
        val principal = intrinsics.principalPoint
        return try {
            frame.acquireDepthImage16Bits().use { image ->
                val plane = image.planes[0]
                val sx = image.width.toFloat() / dimensions[0]
                val sy = image.height.toFloat() / dimensions[1]
                volume.evaluate(matrix, image.width, image.height, focal[0] * sx, focal[1] * sy,
                    principal[0] * sx, principal[1] * sy, plane.buffer, plane.rowStride, plane.pixelStride)
            }
        } catch (_: com.google.ar.core.exceptions.NotYetAvailableException) {
            VolumeResult(VolumeStatus.UNAVAILABLE)
        } catch (error: Exception) {
            android.util.Log.w("Roomit", "Volume depth check failed", error)
            VolumeResult(VolumeStatus.ERROR)
        }
    }

    private fun scanFloor(frame: Frame, viewport: IntSize, depthEnabled: Boolean): SurfaceScan {
        if (viewport == IntSize.Zero || frame.camera.trackingState != TrackingState.TRACKING) {
            resetSurfaceStability()
            return SurfaceScan()
        }

        // 화면의 짧은 변을 기준으로 4%만큼 탐색 간격을 설정
        val step = (minOf(viewport.width, viewport.height) * ArDetectionConfig.SAMPLE_SPACING_FRACTION)
            .toInt().coerceAtLeast(1)

        // 화면 중앙과 상하좌우에서 HitTest 들어감
        val diagnostics = HitDiagnostics()
        val offsets = listOf(
            IntOffset.Zero,
            IntOffset(-step, 0),
            IntOffset(step, 0),
            IntOffset(0, -step),
            IntOffset(0, step),
        )
        val samples = sampleSurfaces(frame, viewport, offsets, diagnostics).toMutableList()
        var best = bestSurface(samples)
        val extendedSearch = (best?.second ?: 0) < ArDetectionConfig.REQUIRED_MATCHES

        // 중앙 부근을 먼저 검사하고 결과가 부족할 때만 더 넓은 주변을 탐색한다.
        if (extendedSearch) {
            val outerStep = (minOf(viewport.width, viewport.height) * ArDetectionConfig.EXTENDED_SAMPLE_SPACING_FRACTION)
                .toInt().coerceAtLeast(step + 1)
            val outerOffsets = listOf(
                IntOffset(-outerStep, 0), IntOffset(outerStep, 0),
                IntOffset(0, -outerStep), IntOffset(0, outerStep),
            )
            samples += sampleSurfaces(frame, viewport, outerOffsets, diagnostics)
            best = bestSurface(samples)
        }
        if (best == null || best.second < ArDetectionConfig.REQUIRED_MATCHES) {
            surfaceStability.reset()
            val rawAttempt = if (depthEnabled) RawDepthFloorEstimator.estimate(frame, viewport) else null
            var rawCandidate = rawAttempt?.candidate
            if (rawCandidate != null) {
                val centerHits = frame.hitTest(viewport.width / 2f, viewport.height / 2f)
                val smallPlane = insufficientSupportingPlane(centerHits, rawCandidate.distanceM, rawCandidate.pose.ty())
                if (smallPlane != null) {
                    diagnostics.tooSmall++
                    rawCandidate = null
                }
            }
            if (rawCandidate != null) {
                return SurfaceScan(
                    // 재투영 데이터는 현재 프레임의 깊이로 교차 검증된 경우에만 후보로 반환된다.
                    stable = rawSurfaceStability.update(rawCandidate.pose.ty(), frame.timestamp),
                    matchingCount = best?.second ?: 0,
                    rawCandidate = rawCandidate,
                )
            }
            rawSurfaceStability.reset()
            return SurfaceScan(
                hit = best?.first?.hit,
                offset = best?.first?.offset ?: IntOffset.Zero,
                matchingCount = best?.second ?: 0,
                rejection = diagnostics.rejection(rawAttempt?.rejection),
                rejectedSurfacePose = diagnostics.nearestSurfacePose,
            )
        }

        // 기존 후보가 충분한 프레임은 Raw Depth를 호출하지 않는다.
        rawSurfaceStability.reset()
        val sample = best.first
        return SurfaceScan(
            hit = sample.hit,
            stable = surfaceStability.update(sample.hit.hitPose.ty(), frame.timestamp),
            offset = sample.offset,
            matchingCount = best.second,
        )
    }

    /** 깊이 후보도 같은 위치의 인식된 평면이 작다면 크기 검사를 우회하지 못하도록 한다. */
    private fun insufficientSupportingPlane(hits: List<HitResult>, distanceM: Float, heightM: Float): Plane? {
        val supporting = hits.mapNotNull { hit ->
            val plane = hit.trackable as? Plane
            plane?.takeIf {
                it.trackingState == TrackingState.TRACKING && it.type == Plane.Type.HORIZONTAL_UPWARD_FACING &&
                    abs(hit.distance - distanceM) <= ArDetectionConfig.MAX_SURFACE_DISTANCE_DIFFERENCE_M &&
                    abs(hit.hitPose.ty() - heightM) <= ArDetectionConfig.MATCH_HEIGHT_TOLERANCE_M
            }
        }
        if (supporting.isEmpty() || supporting.any { footprint.fitsPlane(it.extentX, it.extentZ) }) return null
        return supporting.maxBy { it.extentX * it.extentZ }
    }

    private fun sampleSurfaces(frame: Frame, viewport: IntSize, offsets: List<IntOffset>, diagnostics: HitDiagnostics): List<SurfaceSample> =
        offsets.mapNotNull { offset ->
            hitSurface(frame, viewport.width / 2f + offset.x, viewport.height / 2f + offset.y, diagnostics)
                ?.let { SurfaceSample(it, offset) }
        }

    private fun bestSurface(samples: List<SurfaceSample>): Pair<SurfaceSample, Int>? =
        samples.map { sample ->
            sample to samples.count { other -> supportsSameSurface(sample.hit, other.hit) }
        }.maxWithOrNull(
            compareBy<Pair<SurfaceSample, Int>> { it.second }
                .thenBy { it.first.offset == IntOffset.Zero }
                .thenBy { it.first.hit.trackable is Plane }
        )

    private fun supportsSameSurface(first: HitResult, second: HitResult): Boolean {
        val firstPlane = first.trackable as? Plane
        val secondPlane = second.trackable as? Plane
        return abs(first.hitPose.ty() - second.hitPose.ty()) <= ArDetectionConfig.MATCH_HEIGHT_TOLERANCE_M &&
            (firstPlane == null || secondPlane == null || firstPlane == secondPlane)
    }

    /** 각 지점에서는 추적 중인 수평면을 우선 사용하고 깊이 정보로 보완한다. */
    private fun hitSurface(frame: Frame, x: Float, y: Float, diagnostics: HitDiagnostics): HitResult? {
        val hits = frame.hitTest(x, y)
        diagnostics.wallHits += hits.count { hit ->
            val plane = hit.trackable as? Plane
            plane?.type == Plane.Type.VERTICAL && plane.trackingState == TrackingState.TRACKING &&
                plane.isPoseInPolygon(hit.hitPose)
        }
        val cameraHeight = frame.camera.pose.ty()
        val nearestHit = ArRayVisibility.nearestSurfaceHit(hits)
        val nearestSurface = nearestHit?.distance
        if (diagnostics.nearestSurfacePose == null && nearestHit != null &&
            nearestHit.distance in ArDetectionConfig.MIN_DISTANCE_M..ArDetectionConfig.MAX_DISTANCE_M
        ) {
            // 중앙 또는 가장 먼저 확인된 실제 표면에만 실패 가이드를 표시한다.
            diagnostics.nearestSurfacePose = nearestHit.hitPose
        }
        var depthHit: HitResult? = null

        for (hit in hits) {
            val trackable = hit.trackable
            when {
                trackable !is Plane && trackable !is DepthPoint -> continue
                trackable.trackingState != TrackingState.TRACKING -> continue
                trackable is Plane && trackable.type != Plane.Type.HORIZONTAL_UPWARD_FACING -> diagnostics.planeDirectionRejected++
                trackable is Plane && !(hit.hitPose.yAxis[1] >= ArDetectionConfig.MIN_NORMAL_Y) -> diagnostics.planeNormalRejected++
                trackable is DepthPoint && !(hit.hitPose.yAxis[1] >= ArDetectionConfig.MIN_NORMAL_Y) -> diagnostics.depthNormalRejected++
                hit.distance !in ArDetectionConfig.MIN_DISTANCE_M..ArDetectionConfig.MAX_DISTANCE_M -> continue
                !(hit.hitPose.ty() <= cameraHeight - ArDetectionConfig.MIN_CAMERA_HEIGHT_DIFFERENCE_M) -> continue
                trackable is Plane -> {
                    if (!trackable.isPoseInPolygon(hit.hitPose)) {
                        continue
                    } else if (ArRayVisibility.isOccluded(hit.distance, nearestSurface)) {
                        diagnostics.occluded++
                    } else if (!footprint.fitsPlane(trackable.extentX, trackable.extentZ)) {
                        diagnostics.tooSmall++
                    } else {
                        return hit
                    }
                }
                ArRayVisibility.isOccluded(hit.distance, nearestSurface) -> diagnostics.occluded++
                depthHit == null -> depthHit = hit
            }
        }
        val depth = depthHit ?: return null
        val smallPlane = insufficientSupportingPlane(hits, depth.distance, depth.hitPose.ty())
        if (smallPlane != null) {
            diagnostics.tooSmall++
            return null
        }
        return depth
    }

    /** 선택한 지점에 앵커를 만들어 가구를 고정한다. */
    fun place(session: Session, scan: SurfaceScan) {
        check(scan.canPlace)
        val furniture = model
        // GLB의 원점이 하단과 다르더라도 모델의 가장 낮은 지점을 앵커 높이에 맞춘다.
        val bottomY = (furniture.center.y - furniture.halfExtent.y) * furniture.scale.y
        furniture.position = Position(furniture.position.x, -bottomY, furniture.position.z)
        contactShadow.attach(furniture)
        // 배치가 확정되면 특정 Plane/DepthPoint의 추적 상태와 별개인 세션 좌표 앵커를 생성한다.
        val placementPose = targetPose(scan)
        val placementAnchor = session.createAnchor(placementPose)
        val currentNode = anchorNode
        if (currentNode == null) {
            val next = AnchorNode(engine = engine, anchor = placementAnchor).apply {
                isPositionEditable = false
            }
            furniture.parent = next
            nodes.add(next)
            anchorNode = next
        } else {
            // 씬에 연결된 노드와 모델은 유지하고 ARCore 앵커만 교체한다.
            currentNode.isVisible = false
            val previousAnchor = currentNode.anchor
            currentNode.anchor = placementAnchor
            if (placed) previousAnchor.detach()
        }
        anchorNode?.isVisible = false
        furniture.isVisible = true
        anchorNode?.isVisible = true
        placed = true
    }

    private fun placementPose(hit: HitResult): Pose {
        val trackable = hit.trackable
        return if (trackable is DepthPoint) {
            // 추정된 표면이 조금 기울어져도 가구는 중력 방향을 기준으로 똑바로 세운다.
            val pose = hit.hitPose
            val forward = pose.zAxis
            val halfYaw = atan2(forward[0], forward[2]) / 2f
            Pose(pose.translation, floatArrayOf(0f, sin(halfYaw), 0f, cos(halfYaw)))
        } else {
            hit.hitPose
        }
    }

    /** 배치한 가구를 수직축 기준으로 45도씩 회전한다. */
    fun rotate(frame: Frame, enabled: Boolean): VolumeResult {
        val anchor = anchorNode?.anchor
        if (!placed || anchor == null || anchor.trackingState != TrackingState.TRACKING)
            return VolumeResult(VolumeStatus.UNAVAILABLE)
        val next = (degrees + 45f) % 360f
        val result = checkVolume(frame, anchor.pose, next, enabled)
        if (result.allowed) {
            degrees = next
            model.rotation = Rotation(0f, degrees, 0f)
        }
        return result
    }

    /** 배치를 해제하고 가구의 회전 각도를 초기화한다. */
    fun reset() {
        if (!placed) return
        anchorNode?.isVisible = false
        anchorNode?.detachAnchor()
        degrees = 0f
        model.rotation = Rotation(0f, 0f, 0f)
        placed = false
    }
}
