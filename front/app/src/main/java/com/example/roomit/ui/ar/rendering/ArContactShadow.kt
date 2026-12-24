package com.example.roomit.ui.ar.rendering

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.google.android.filament.Engine
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Texture
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.math.Position
import io.github.sceneview.math.Size
import io.github.sceneview.node.ModelNode
import io.github.sceneview.node.PlaneNode
import io.github.sceneview.safeDestroyTexture
import io.github.sceneview.texture.ImageTexture

/** 가구 하단에 실제 바닥과의 접촉감을 주는 부드러운 그림자를 한 번 생성해 재사용한다. */
internal class ArContactShadow(private val engine: Engine, private val materialLoader: MaterialLoader) {
    private var texture: Texture? = null
    private var material: MaterialInstance? = null
    private var node: PlaneNode? = null

    fun attach(model: ModelNode) {
        if (node != null) return
        val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                64f, 64f, 63f,
                intArrayOf(0x60000000, 0x45000000, 0x24000000, 0x00000000),
                floatArrayOf(0f, 0.30f, 0.65f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        Canvas(bitmap).drawRect(0f, 0f, 128f, 128f, paint)
        val shadowTexture = ImageTexture.Builder().bitmap(bitmap).build(engine).also { texture = it }
        val shadowMaterial = materialLoader.createImageInstance(shadowTexture).also { material = it }
        val extents = model.extents
        val center = model.center
        node = PlaneNode(
            engine = engine,
            size = Size(x = extents.x * 1.10f, y = 0f, z = extents.z * 1.10f),
            // 모델의 실제 하단에 배치하고, z-fighting 방지를 위해 4mm만 띄운다.
            center = Position(center.x, center.y - model.halfExtent.y + 0.004f, center.z),
            materialInstance = shadowMaterial,
            builderApply = { castShadows(false); receiveShadows(false) },
        ).apply {
            isHittable = false
            isTouchable = false
            isRotationEditable = false
            isScaleEditable = false
            parent = model
        }
    }

    fun close() {
        node?.destroy()
        material?.let(materialLoader::destroyMaterialInstance)
        texture?.let(engine::safeDestroyTexture)
        node = null
        material = null
        texture = null
    }
}
