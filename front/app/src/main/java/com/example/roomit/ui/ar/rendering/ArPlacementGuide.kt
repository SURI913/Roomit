package com.example.roomit.ui.ar.rendering

import com.example.roomit.ui.ar.SurfaceScan
import com.example.roomit.ui.ar.collision.FurnitureFootprint
import com.google.android.filament.Engine
import com.google.ar.core.Plane
import com.google.ar.core.Pose
import io.github.sceneview.ar.arcore.transform
import io.github.sceneview.geometries.UvScale
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.math.Size
import io.github.sceneview.node.Node
import io.github.sceneview.node.PlaneNode

/** PlaneRenderer가 표시할 평면이 없는 경우 같은 색상 삼각 격자를 후보 표면에 표시한다. */
internal class ArPlacementGuide(
    private val engine: Engine,
    private val materialLoader: MaterialLoader,
    private val nodes: MutableList<Node>,
    private val gridStyle: ArPlaneGridStyle,
) {
    private var node: PlaneNode? = null

    fun hide() {
        node?.isVisible = false
    }

    fun update(scan: SurfaceScan, footprint: () -> FurnitureFootprint) {
        val pose = scan.guidePose
        if (pose == null || scan.hit?.trackable is Plane || !scan.hasCandidate) {
            // 기존 평면 렌더러가 그리는 격자와 겹치거나 잘못된 면에 격자를 투사하지 않는다.
            node?.isVisible = false
            return
        }
        val texture = gridStyle.texture ?: return
        val guide = node ?: run {
            val size = footprint()
            PlaneNode(
                engine = engine,
                size = Size(x = size.widthM, y = 0f, z = size.depthM),
                uvScale = UvScale(size.widthM * 5f, size.depthM * 5f * texture.getWidth(0) / texture.getHeight(0)),
                materialInstance = materialLoader.createImageInstance(texture),
                builderApply = {
                    castShadows(false)
                    receiveShadows(false)
                },
            ).apply {
                isHittable = false
                isTouchable = false
                isRotationEditable = false
                isScaleEditable = false
            }.also {
                nodes.add(it)
                node = it
            }
        }
        guide.worldTransform = pose.compose(Pose.makeTranslation(0f, 0.01f, 0f)).transform
        guide.isVisible = true
    }
}
