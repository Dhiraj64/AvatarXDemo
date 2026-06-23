package com.example.avatarxdemo.camera

import android.graphics.Bitmap
import android.graphics.Matrix

object BitmapRotator {
    /**
     * Rotates a bitmap by the specified degrees and optionally mirrors it.
     * Used for aligning CameraX ImageAnalysis frames with the display.
     */
    fun rotate(bitmap: Bitmap, degrees: Int, mirror: Boolean): Bitmap {
        val matrix = Matrix()
        matrix.postRotate(degrees.toFloat())
        if (mirror) {
            matrix.postScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f)
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
