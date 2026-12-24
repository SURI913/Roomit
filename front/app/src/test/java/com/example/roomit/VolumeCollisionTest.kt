package com.example.roomit

import com.example.roomit.ui.ar.collision.VolumeCollision
import com.example.roomit.ui.ar.collision.VolumeStatus
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeCollisionTest {
    private fun scan(y: Float = .5f, turned: Boolean = false, depth: (Int, Int) -> Int) : VolumeStatus {
        val data = ByteBuffer.allocate(48 * 10).order(ByteOrder.LITTLE_ENDIAN)
        for (v in 0..9) for (u in 0..9) data.putShort(v * 48 + u * 4, depth(u, v).toShort())
        val m = if (turned) floatArrayOf(
            0f,0f,-1f,0f, 0f,1f,0f,0f, 1f,0f,0f,0f, 2f,y,0f,1f
        ) else floatArrayOf(
            1f,0f,0f,0f, 0f,1f,0f,0f, 0f,0f,1f,0f, 0f,y,2f,1f
        )
        return VolumeCollision(.6f, 1f, .25f)
            .evaluate(m, 10, 10, 100f, 100f, 5f, 5f, data, 48, 4).status
    }

    @Test fun behind() = assertEquals(VolumeStatus.CLEAR, scan { _, _ -> 3000 })
    @Test fun missing() = assertEquals(VolumeStatus.INSUFFICIENT, scan { _, _ -> 0 })
    @Test fun foreground() = assertEquals(VolumeStatus.INSUFFICIENT, scan { _, _ -> 1000 })
    @Test fun noise() = assertEquals(VolumeStatus.CLEAR, scan { u, v -> if (u == 3 && v == 5) 2000 else 3000 })
    @Test fun obstacle() = assertEquals(VolumeStatus.COLLISION, scan { u, v -> if (u < 2 && v < 2) 2000 else 3000 })
    @Test fun floorMargin() = assertEquals(VolumeStatus.CLEAR, scan(.1f) { _, v -> if (v >= 7) 2000 else 3000 })
    @Test fun rotation() {
        assertEquals(VolumeStatus.CLEAR, scan { _, _ -> 2400 })
        assertEquals(VolumeStatus.COLLISION, scan(turned = true) { _, _ -> 2400 })
    }
}
