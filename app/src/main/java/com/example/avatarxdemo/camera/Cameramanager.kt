package com.example.avatarxdemo.camera

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Wraps CameraX setup so the rest of the app doesn't need to know about
 * use-case binding, lifecycle management, or image format conversion.
 */
class CameraManager(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner
) {
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var imageCapture: ImageCapture? = null
    private var preview: Preview? = null

    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    var lensFacing: Int = CameraSelector.LENS_FACING_BACK
        private set

    companion object {
        private const val TAG = "CameraManager"
    }

    /**
     * Starts the camera pipeline bound to the given PreviewView and Analyzer.
     */
    fun startCamera(
        previewView: PreviewView,
        analyzer: ImageAnalysis.Analyzer
    ) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            cameraProvider = cameraProviderFuture.get()
            bindUseCases(previewView, analyzer)
        }, ContextCompat.getMainExecutor(context))
    }

    private fun bindUseCases(previewView: PreviewView, analyzer: ImageAnalysis.Analyzer) {
        val provider = cameraProvider ?: return

        preview = Preview.Builder()
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }

        imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
            .also { it.setAnalyzer(analysisExecutor, analyzer) }

        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()

        val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()

        try {
            provider.unbindAll()
            camera = provider.bindToLifecycle(
                lifecycleOwner, 
                selector, 
                preview, 
                imageAnalysis, 
                imageCapture
            )
        } catch (e: Exception) {
            Log.e(TAG, "Use case binding failed", e)
        }
    }

    fun takePhoto(onPhotoCaptured: (Bitmap) -> Unit, onError: (Exception) -> Unit) {
        val capture = imageCapture ?: return
        
        capture.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmap = image.toBitmap()
                    val rotated = BitmapRotator.rotate(
                        bitmap,
                        image.imageInfo.rotationDegrees,
                        mirror = lensFacing == CameraSelector.LENS_FACING_FRONT
                    )
                    onPhotoCaptured(rotated)
                    image.close()
                }

                override fun onError(exception: ImageCaptureException) {
                    onError(exception)
                }
            }
        )
    }

    /** Toggles between front and back camera, rebinding the pipeline live. */
    fun switchCamera(previewView: PreviewView, analyzer: ImageAnalysis.Analyzer) {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
            CameraSelector.LENS_FACING_BACK
        } else {
            CameraSelector.LENS_FACING_FRONT
        }
        bindUseCases(previewView, analyzer)
    }

    fun stopCamera() {
        cameraProvider?.unbindAll()
    }

    fun shutdown() {
        stopCamera()
        analysisExecutor.shutdown()
    }
}
