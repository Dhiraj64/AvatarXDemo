package com.example.avatarxdemo.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.avatarxdemo.pose.PoseLandmark
import com.example.avatarxdemo.pose.PoseResult


/**
 * Renders the real-time body-tracking skeleton on top of the camera preview.
 *
 * Satisfies assignment requirement #3 (Full Body Recognition / Tracking):
 * draws joints + connecting "bones" so the user can visually confirm the
 * app is tracking shoulders, hips, limbs, etc. in real time.
 *
 * Coordinates from MediaPipe are normalized (0..1); we scale them to the
 * actual composable size here so the overlay lines up with the live preview
 * regardless of screen size.
 */
@Composable
fun SkeletonOverlay(
    pose: PoseResult?,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (pose == null || pose.landmarks.isEmpty()) return@Canvas

        val w = size.width
        val h = size.height

        fun point(index: Int): Offset {
            val lm = pose.landmarks[index]
            return Offset(lm.x * w, lm.y * h)
        }

        // Draw bones (connections) first, joints on top
        PoseLandmark.SKELETON_CONNECTIONS.forEach { (startIdx, endIdx) ->
            if (startIdx < pose.landmarks.size && endIdx < pose.landmarks.size) {
                val start = pose.landmarks[startIdx]
                val end = pose.landmarks[endIdx]
                // Only draw if MediaPipe is reasonably confident both points are visible
                if (start.visibility > 0.4f && end.visibility > 0.4f) {
                    drawLine(
                        color = Color(0xFF00E5C7),
                        start = point(startIdx),
                        end = point(endIdx),
                        strokeWidth = 6f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }
            }
        }

        // Draw joints
        val keyJoints = listOf(
            PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER,
            PoseLandmark.LEFT_ELBOW, PoseLandmark.RIGHT_ELBOW,
            PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST,
            PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP,
            PoseLandmark.LEFT_KNEE, PoseLandmark.RIGHT_KNEE,
            PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE,
            PoseLandmark.NOSE
        )
        keyJoints.forEach { idx ->
            if (idx < pose.landmarks.size && pose.landmarks[idx].visibility > 0.4f) {
                drawCircle(
                    color = Color(0xFF7C5CFF),
                    radius = 10f,
                    center = point(idx)
                )
                drawCircle(
                    color = Color.White,
                    radius = 4f,
                    center = point(idx)
                )
            }
        }
    }
}