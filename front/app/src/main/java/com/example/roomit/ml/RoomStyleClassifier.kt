package com.example.roomit.ml

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Color
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/** Called off the UI thread. Only the read-only model and label list are shared across photos. */
internal class RoomStyleClassifier(private val assets: AssetManager) {
    private val labels by lazy {
        assets.open("room_style_labels.txt").bufferedReader().useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
        }
    }

    private val model by lazy {
        assets.openFd("room_style_int8.tflite").use { fd ->
            FileInputStream(fd.fileDescriptor).channel.use { channel ->
                channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
            }
        }
    }

    fun classify(photo: Bitmap): List<String> {
        Interpreter(model.duplicate().order(ByteOrder.nativeOrder()), Interpreter.Options().setNumThreads(2)).use { engine ->
            val input = engine.getInputTensor(0)
            val output = engine.getOutputTensor(0)
            check(input.dataType() == DataType.UINT8 && input.shape().contentEquals(intArrayOf(1, 224, 224, 3)))
            check(input.quantizationParams().let { it.scale == 1f && it.zeroPoint == 0 })
            check(output.dataType() == DataType.UINT8 && output.shape().contentEquals(intArrayOf(1, labels.size)))
            check(output.quantizationParams().let { it.scale == 1f / 256 && it.zeroPoint == 0 })

            val scores = Array(1) { ByteArray(labels.size) }
            engine.run(rgbInput(photo), scores)
            if (scores[0].all { it == 0.toByte() }) return emptyList()
            return StyleTopK.top(scores[0], labels, k = 3).map { it.label }
        }
    }

    // The exported model already normalizes pixels. Feed unsigned RGB bytes, without alpha.
    private fun rgbInput(photo: Bitmap): ByteBuffer {
        val size = 224
        val resized = Bitmap.createScaledBitmap(photo, size, size, true)
        val pixels = IntArray(size * size)
        resized.getPixels(pixels, 0, size, 0, 0, size, size)
        if (resized !== photo) resized.recycle()
        return ByteBuffer.allocateDirect(pixels.size * 3).order(ByteOrder.nativeOrder()).apply {
            for (pixel in pixels) {
                put(Color.red(pixel).toByte())
                put(Color.green(pixel).toByte())
                put(Color.blue(pixel).toByte())
            }
            rewind()
        }
    }
}
