package com.example.roomit.ui.ar.rendering

import com.example.roomit.ui.ar.SurfaceScan
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import com.google.android.filament.Engine
import com.google.android.filament.Texture
import io.github.sceneview.ar.scene.PlaneRenderer
import io.github.sceneview.texture.setBitmap

/** 동일한 투명 삼각 격자 텍스처를 바닥 상태에 따라 흰색, 초록색, 빨간색으로 바꾼다. */
internal class ArPlaneGridStyle(private val engine: Engine) {
    private enum class State(val rgb: Int) {
        SEARCHING(0xFFFFFF), READY(0x38D56A), BLOCKED(0xFF5252),
    }

    private var renderer: PlaneRenderer? = null
    private var currentState: State? = null
    private val tiles = mutableMapOf<State, Bitmap>()
    val texture: Texture? get() = renderer?.planeTexture

    fun attach(renderer: PlaneRenderer) {
        this.renderer = renderer
        currentState = null
        tiles.clear()
        // 검은색 평면 그림자 패스와 색상 가이드의 중첩을 없앤다.
        renderer.isShadowReceiver = false
        val texture = renderer.planeTexture
        val width = texture.getWidth(0)
        val height = texture.getHeight(0)
        val mask = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(mask)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        val w = width.toFloat()
        val rowHeight = height / 2f

        // 매 타일의 변에서 선과 꼭짓점이 연결되도록 인접 타일까지 그린 뒤 잘라낸다.
        for (row in -1..2) {
            val y = row * rowHeight
            val shift = if (row % 2 == 0) 0f else w / 2f
            for (column in -1..1) {
                val x = column * w + shift
                canvas.drawLine(x, y, x + w, y, paint)
                canvas.drawLine(x, y, x - w / 2f, y + rowHeight, paint)
                canvas.drawLine(x, y, x + w / 2f, y + rowHeight, paint)
                canvas.drawCircle(x, y, 5.5f, paint)
            }
        }

        val pixels = IntArray(width * height)
        mask.getPixels(pixels, 0, width, 0, 0, width, height)
        for (state in State.entries) {
            // Filament의 투명 혼합에 맞게 알파를 미리 곱한 상태로 업로드한다.
            // 투명한 영역에 RGB가 남으면 바닥 전체가 격자 색으로 덮여 보일 수 있다.
            val tinted = IntArray(pixels.size) { index -> (pixels[index] and 0xff000000.toInt()) or state.rgb }
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(tinted, 0, width, 0, 0, width, height)
            }
            tiles[state] = bitmap
        }
        mask.recycle()
        renderer.planeMaterial.defaultInstance.setParameter(
            PlaneRenderer.MATERIAL_UV_SCALE, 5f, 5f * width / height,
        )
        setState(State.SEARCHING)
    }

    fun update(scan: SurfaceScan) {
        setState(when {
            scan.canPlace -> State.READY
            scan.volume != null -> State.BLOCKED
            scan.rejection != null || !scan.hasCandidate -> State.BLOCKED
            else -> State.SEARCHING
        })
    }

    private fun setState(state: State) {
        val planeTexture = texture ?: return
        if (currentState == state) return
        val tile = tiles[state] ?: return
        // 현재 표시 중인 모든 평면 머티리얼이 참조하는 같은 텍스처 객체에 색을 반영한다.
        planeTexture.setBitmap(engine, tile)
        planeTexture.generateMipmaps(engine)
        currentState = state
    }
}
