package com.example.avatarxdemo.pose

import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Estimates real-world body proportions from normalized pose landmarks.
 */
object BodyMeasurementEstimator {

    fun estimate(pose: PoseResult): BodyProportions {
        val landmarks = pose.landmarks
        if (landmarks.size < 33) return BodyProportions.EMPTY

        // Get key points
        val leftShoulder = landmarks[PoseLandmark.LEFT_SHOULDER]
        val rightShoulder = landmarks[PoseLandmark.RIGHT_SHOULDER]
        val leftHip = landmarks[PoseLandmark.LEFT_HIP]
        val rightHip = landmarks[PoseLandmark.RIGHT_HIP]
        val leftAnkle = landmarks[PoseLandmark.LEFT_ANKLE]
        val rightAnkle = landmarks[PoseLandmark.RIGHT_ANKLE]

        // Use image dimensions to convert normalized to "pixel-like" units
        val width = pose.imageWidth.toFloat().coerceAtLeast(1f)
        val height = pose.imageHeight.toFloat().coerceAtLeast(1f)

        // Shoulder width
        val shoulderWidth = dist(leftShoulder, rightShoulder, width, height)
        
        // Hip width
        val hipWidth = dist(leftHip, rightHip, width, height)
        
        // Torso height (average of left/right shoulder to hip)
        val leftTorso = dist(leftShoulder, leftHip, width, height)
        val rightTorso = dist(rightShoulder, rightHip, width, height)
        val torsoHeight = (leftTorso + rightTorso) / 2f
        
        // Approximate full height (top of head to floor)
        // We use shoulder to ankle as a proxy + some padding for head
        val leftLeg = dist(leftHip, leftAnkle, width, height)
        val rightLeg = dist(rightHip, rightAnkle, width, height)
        val approxHeight = torsoHeight + (leftLeg + rightLeg) / 2f + (shoulderWidth * 0.5f)

        return BodyProportions(
            shoulderWidthPx = shoulderWidth,
            hipWidthPx = hipWidth,
            torsoHeightPx = torsoHeight,
            approxFullHeightPx = approxHeight,
            shoulderToHipRatio = if (hipWidth > 0) shoulderWidth / hipWidth else 0f
        )
    }

    private fun dist(p1: BodyPoint, p2: BodyPoint, w: Float, h: Float): Float {
        return sqrt(((p1.x - p2.x) * w).pow(2) + ((p1.y - p2.y) * h).pow(2))
    }
}
