package com.example.avatarxdemo.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.avatarxdemo.pose.PoseLandmark
import com.example.avatarxdemo.pose.PoseResult
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Renders a garment image overlaid on the tracked body, scaled and rotated
 * to match the wearer's shoulder width and torso orientation in real time.
 *
 * Satisfies assignment requirement #5 (Garment / Texture Overlay):
 *  - Loads a garment bitmap (passed in from GarmentRepository)
 *  - Positions it at the torso anchor point (shoulder midpoint)
 *  - Scales it based on estimated shoulder width (live body proportions)
 *  - Rotates it to match shoulder line tilt, so it "moves with the user"
 *    as they shift or turn — this is what makes it feel real-time rather
 *    than a static sticker.
 */
@Composable
fun GarmentOverlay(
    pose: PoseResult?,
    garmentBitmap: ImageBitmap?,
    modifier: Modifier = Modifier,
    // Garment width is drawn as a multiple of shoulder width to allow some
    // draping margin (real clothing is wider than bare shoulders).
    widthMultiplier: Float = 1.8f
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (pose == null || garmentBitmap == null) return@Canvas
        val lm = pose.landmarks
        if (lm.size < 25) return@Canvas

        val w = size.width
        val h = size.height

        val leftShoulder = Offset(lm[PoseLandmark.LEFT_SHOULDER].x * w, lm[PoseLandmark.LEFT_SHOULDER].y * h)
        val rightShoulder = Offset(lm[PoseLandmark.RIGHT_SHOULDER].x * w, lm[PoseLandmark.RIGHT_SHOULDER].y * h)
        val leftHip = Offset(lm[PoseLandmark.LEFT_HIP].x * w, lm[PoseLandmark.LEFT_HIP].y * h)
        val rightHip = Offset(lm[PoseLandmark.RIGHT_HIP].x * w, lm[PoseLandmark.RIGHT_HIP].y * h)

        // Anchor: midpoint between shoulders (where a garment's collar sits)
        val shoulderMid = Offset((leftShoulder.x + rightShoulder.x) / 2f, (leftShoulder.y + rightShoulder.y) / 2f)
        val hipMid = Offset((leftHip.x + rightHip.x) / 2f, (leftHip.y + rightHip.y) / 2f)

        // Live-measured shoulder width drives garment scale — this is the
        // "scale the garment based on estimated body proportions" requirement.
        val shoulderWidthPx = hypot(
            (leftShoulder.x - rightShoulder.x).toDouble(),
            (leftShoulder.y - rightShoulder.y).toDouble()
        ).toFloat()

        val torsoHeightPx = hypot(
            (shoulderMid.x - hipMid.x).toDouble(),
            (shoulderMid.y - hipMid.y).toDouble()
        ).toFloat()

        if (shoulderWidthPx <= 0f || torsoHeightPx <= 0f) return@Canvas

        val garmentWidth = shoulderWidthPx * widthMultiplier
        val aspectRatio = garmentBitmap.height.toFloat() / garmentBitmap.width.toFloat()
        val garmentHeight = (torsoHeightPx * 1.35f).coerceAtLeast(garmentWidth * aspectRatio * 0.6f)

        // Rotation: align garment with the shoulder line tilt so it "moves with the user"
        val tiltRadians = atan2(
            (rightShoulder.y - leftShoulder.y).toDouble(),
            (rightShoulder.x - leftShoulder.x).toDouble()
        )
        val tiltDegrees = Math.toDegrees(tiltRadians).toFloat()

        val topLeft = Offset(
            shoulderMid.x - garmentWidth / 2f,
            shoulderMid.y - garmentHeight * 0.12f // slight upward offset so collar sits above shoulder line
        )

        rotate(degrees = tiltDegrees, pivot = shoulderMid) {
            drawImage(
                image = garmentBitmap,
                dstOffset = androidx.compose.ui.unit.IntOffset(topLeft.x.toInt(), topLeft.y.toInt()),
                dstSize = androidx.compose.ui.unit.IntSize(garmentWidth.toInt(), garmentHeight.toInt())
            )
        }
    }
}