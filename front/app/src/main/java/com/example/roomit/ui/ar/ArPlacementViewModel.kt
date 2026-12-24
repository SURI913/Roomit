package com.example.roomit.ui.ar

import androidx.lifecycle.ViewModel
import com.example.roomit.data.ProductRepository

/** AR 배치용 상품과 3D 모델을 조회한다. */
internal class ArPlacementViewModel(
    private val catalog: ProductRepository,
) : ViewModel() {
    /** 3D 모델이 있는 첫 번째 상품을 반환한다. */
    val featured
        get() = catalog.products.firstOrNull { it.modelAsset != null }

    suspend fun loadModel(id: Long) = catalog.getModel(id)

}
