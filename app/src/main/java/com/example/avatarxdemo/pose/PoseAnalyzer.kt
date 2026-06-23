package com.example.avatarxdemo.pose

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.avatarxdemo.camera.BitmapRotator
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult

/**
 * Connects CameraX ImageAnalysis to MediaPipe Pose Landmarker.
 * Converts raw camera frames to [PoseResult] data.
 */
class PoseAnalyzer(
    private val context: Context,
    private val isFrontCamera: () -> Boolean,
    private val onResults: (PoseResult) -> Unit,
    private val onError: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private var poseLandmarker: PoseLandmarker? = null

    init {
        setupPoseLandmarker()
    }

    private fun setupPoseLandmarker() {
        val baseOptionsBuilder = BaseOptions.builder()
            .setModelAssetPath("pose_landmarker_lite.task") // Expects model in assets

        try {
            val optionsBuilder = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(baseOptionsBuilder.build())
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setResultListener { result, inputImage ->
                    processResult(result, inputImage.width, inputImage.height, result.timestampMs())
                }
                .setErrorListener { error ->
                    onError(error.message ?: "Unknown MediaPipe error")
                }
            
            poseLandmarker = PoseLandmarker.createFromOptions(context, optionsBuilder.build())
        } catch (e: Exception) {
            onError("Failed to initialize Pose Landmarker: ${e.message}")
        }
    }

    override fun analyze(image: ImageProxy) {
        val startTime = SystemClock.uptimeMillis()
        
        val bitmap = image.toBitmap()
        val rotatedBitmap = BitmapRotator.rotate(
            bitmap, 
            image.imageInfo.rotationDegrees,
            mirror = isFrontCamera()
        )
        
        val mpImage = BitmapImageBuilder(rotatedBitmap).build()
        
        poseLandmarker?.detectAsync(mpImage, startTime)
        
        image.close()
    }

    private fun processResult(result: PoseLandmarkerResult, inputWidth: Int, inputHeight: Int, startTime: Long) {
        val landmarks = result.landmarks().firstOrNull() ?: return
        val inferenceTime = SystemClock.uptimeMillis() - startTime
        
        val bodyPoints = landmarks.map { landmark ->
            BodyPoint(
                x = landmark.x(),
                y = landmark.y(),
                z = landmark.z(),
                visibility = landmark.visibility().orElse(1f)
            )
        }

        val poseResult = PoseResult(
            landmarks = bodyPoints,
            imageWidth = inputWidth,
            imageHeight = inputHeight,
            inferenceTimeMs = inferenceTime
        )
        
        onResults(poseResult)
    }


    fun close() {
        poseLandmarker?.close()
    }
}
