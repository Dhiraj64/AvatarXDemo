package com.example.avatarxdemo.camera

import android.graphics.Bitmap
import android.util.Log
import androidx.camera.core.ImageProxy
import androidx.core.graphics.createBitmap

private const val TAG = "ImageProxyExt"

/**
 * Converts a CameraX ImageProxy (RGBA_8888 format, as configured in CameraManager)
 * directly into a Bitmap. RGBA_8888 output format means we can read the single
 * plane directly without YUV->RGB conversion math, which keeps this fast enough
 * for real-time per-frame use.
 */
fun ImageProxy.toBitmap(): Bitmap? {
    return try {
        val plane = planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * width

        val bitmap = createBitmap(width + rowPadding / pixelStride, height)
        buffer.rewind()
        bitmap.copyPixelsFromBuffer(buffer)

        // Crop off row padding if present, so downstream consumers get exact dimensions
        if (rowPadding == 0) {
            bitmap
        } else {
            Bitmap.createBitmap(bitmap, 0, 0, width, height)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error converting ImageProxy to Bitmap", e)
        null
    } finally {
        close()
    }
}
