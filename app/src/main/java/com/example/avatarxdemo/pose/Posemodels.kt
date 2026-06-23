package com.example.avatarxdemo.pose

/**
 * A single normalized body landmark point (0..1 range relative to image dimensions),
 * as produced by MediaPipe's Pose Landmarker.
 */
data class BodyPoint(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val visibility: Float = 1f
)

/**
 * Full set of 33 MediaPipe pose landmarks for one detected person, plus the
 * source image dimensions needed to convert normalized coords to pixels.
 */
data class PoseResult(
    val landmarks: List<BodyPoint>,
    val imageWidth: Int,
    val imageHeight: Int,
    val inferenceTimeMs: Long
)

/**
 * MediaPipe BlazePose landmark indices we care about for garment overlay
 * and body measurement. Full list has 33 points; these are the ones used
 * for shoulder/hip/torso calculations.
 */
object PoseLandmark {
    const val NOSE = 0
    const val LEFT_SHOULDER = 11
    const val RIGHT_SHOULDER = 12
    const val LEFT_ELBOW = 13
    const val RIGHT_ELBOW = 14
    const val LEFT_WRIST = 15
    const val RIGHT_WRIST = 16
    const val LEFT_HIP = 23
    const val RIGHT_HIP = 24
    const val LEFT_KNEE = 25
    const val RIGHT_KNEE = 26
    const val LEFT_ANKLE = 27
    const val RIGHT_ANKLE = 28
    const val LEFT_EYE = 2
    const val RIGHT_EYE = 5
    const val LEFT_EAR = 7
    const val RIGHT_EAR = 8

    // Pairs of indices defining the skeleton "bones" to draw between joints
    val SKELETON_CONNECTIONS = listOf(
        LEFT_SHOULDER to RIGHT_SHOULDER,
        LEFT_SHOULDER to LEFT_ELBOW,
        LEFT_ELBOW to LEFT_WRIST,
        RIGHT_SHOULDER to RIGHT_ELBOW,
        RIGHT_ELBOW to RIGHT_WRIST,
        LEFT_SHOULDER to LEFT_HIP,
        RIGHT_SHOULDER to RIGHT_HIP,
        LEFT_HIP to RIGHT_HIP,
        LEFT_HIP to LEFT_KNEE,
        LEFT_KNEE to LEFT_ANKLE,
        RIGHT_HIP to RIGHT_KNEE,
        RIGHT_KNEE to RIGHT_ANKLE,
        NOSE to LEFT_SHOULDER,
        NOSE to RIGHT_SHOULDER
    )
}

/**
 * Estimated real-world body proportions derived from normalized pose landmarks.
 * These are relative/pixel-based estimates (not calibrated to centimeters since
 * we have no reference object), but are consistent enough to scale garments
 * and to compare against typical body-type ratios.
 */
data class BodyProportions(
    val shoulderWidthPx: Float,
    val hipWidthPx: Float,
    val torsoHeightPx: Float,
    val approxFullHeightPx: Float,
    val shoulderToHipRatio: Float
) {
    companion object {
        val EMPTY = BodyProportions(0f, 0f, 0f, 0f, 1f)
    }
}