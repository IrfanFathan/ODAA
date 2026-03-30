package com.odaa.app.ml

import android.graphics.Bitmap
import androidx.camera.core.ImageProxy
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Handles image preprocessing for TFLite inference.
 * Converts CameraX ImageProxy (YUV_420_888) to a normalized float ByteBuffer.
 */
object ImageProcessor {

    private const val INPUT_SIZE = 224
    private const val PIXEL_SIZE = 3 // RGB
    private const val FLOAT_BYTES = 4

    /**
     * Converts an ImageProxy to a normalized float ByteBuffer suitable for TFLite inference.
     * Shape: [1, 224, 224, 3], values normalized to [0.0, 1.0]
     */
    fun imageProxyToByteBuffer(imageProxy: ImageProxy): ByteBuffer {
        val bitmap = imageProxyToBitmap(imageProxy)
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)
        bitmap.recycle()
        return bitmapToByteBuffer(scaledBitmap).also {
            scaledBitmap.recycle()
        }
    }

    /**
     * Converts an ImageProxy (YUV_420_888) to an ARGB_8888 Bitmap.
     *
     * Performs direct YUV → RGB conversion without a JPEG encode/decode roundtrip.
     * Correctly handles pixelStride (1 for planar, 2 for semi-planar) and rowStride.
     */
    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        val width = imageProxy.width
        val height = imageProxy.height

        val yPlane = imageProxy.planes[0]
        val uPlane = imageProxy.planes[1]
        val vPlane = imageProxy.planes[2]

        val yBuffer = yPlane.buffer
        val uBuffer = uPlane.buffer
        val vBuffer = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val uvRowStride = uPlane.rowStride
        val uvPixelStride = uPlane.pixelStride

        val argbArray = IntArray(width * height)

        for (row in 0 until height) {
            for (col in 0 until width) {
                val yIndex = row * yRowStride + col
                val uvRow = row / 2
                val uvCol = col / 2
                val uvIndex = uvRow * uvRowStride + uvCol * uvPixelStride

                val y = (yBuffer.get(yIndex).toInt() and 0xFF)
                val u = (uBuffer.get(uvIndex).toInt() and 0xFF) - 128
                val v = (vBuffer.get(uvIndex).toInt() and 0xFF) - 128

                // YUV to RGB conversion (BT.601)
                var r = y + (1.370705f * v)
                var g = y - (0.337633f * u) - (0.698001f * v)
                var b = y + (1.732446f * u)

                // Clamp to [0, 255]
                r = r.coerceIn(0f, 255f)
                g = g.coerceIn(0f, 255f)
                b = b.coerceIn(0f, 255f)

                argbArray[row * width + col] =
                    (0xFF shl 24) or
                    (r.toInt() shl 16) or
                    (g.toInt() shl 8) or
                    b.toInt()
            }
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(argbArray, 0, width, 0, 0, width, height)
        return bitmap
    }

    /**
     * Converts a Bitmap to a normalized float ByteBuffer.
     * Pixel values are normalized from [0, 255] to [0.0, 1.0].
     */
    private fun bitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {
        val byteBuffer = ByteBuffer.allocateDirect(
            1 * INPUT_SIZE * INPUT_SIZE * PIXEL_SIZE * FLOAT_BYTES
        )
        byteBuffer.order(ByteOrder.nativeOrder())
        byteBuffer.rewind()

        val intValues = IntArray(INPUT_SIZE * INPUT_SIZE)
        bitmap.getPixels(intValues, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

        for (pixelValue in intValues) {
            // Extract RGB and normalize to [0.0, 1.0]
            byteBuffer.putFloat(((pixelValue shr 16) and 0xFF) / 255.0f) // R
            byteBuffer.putFloat(((pixelValue shr 8) and 0xFF) / 255.0f)  // G
            byteBuffer.putFloat((pixelValue and 0xFF) / 255.0f)          // B
        }

        return byteBuffer
    }
}
