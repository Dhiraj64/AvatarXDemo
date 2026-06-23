package com.example.avatarxdemo.garment

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap
import kotlin.math.abs

/**
 * Lightweight garment segmentation for the bonus "Garment Scanning" requirement.
 *
 * Approach: rather than pulling in the full OpenCV Android SDK (heavy, slow to
 * set up for a fresher in a 3-5 day window), this implements a flood-fill +
 * color-distance background removal directly on Android's Bitmap API:
 *
 *  1. Sample the four corners of the captured photo (assumed background, since
 *     the garment is laid flat in the center of frame per the assignment spec).
 *  2. Flood-fill outward from the corners, marking any pixel within a color
 *     tolerance of the sampled background as "background".
 *  3. Everything not reached by the flood fill (i.e. the garment in the
 *     middle) is kept; background pixels become transparent.
 *
 * This is intentionally simple but real and functional — it correctly
 * handles the common case described in the brief: a single garment on a
 * mostly uniform surface (table, floor, wall).
 */
object GarmentSegmenter {

    private const val COLOR_TOLERANCE = 35 // 0-255 scale; higher = more aggressive removal

    fun removeBackground(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)

        val isBackground = BooleanArray(width * height)
        val visited = BooleanArray(width * height)

        // Sample background color from the four corners and average them
        val corners = listOf(
            pixels[0],
            pixels[width - 1],
            pixels[(height - 1) * width],
            pixels[(height - 1) * width + width - 1]
        )
        val bgR = corners.map { Color.red(it) }.average().toInt()
        val bgG = corners.map { Color.green(it) }.average().toInt()
        val bgB = corners.map { Color.blue(it) }.average().toInt()

        // BFS flood fill from all four corners outward
        val queue = ArrayDeque<Int>()
        fun idx(x: Int, y: Int) = y * width + x

        val startCoords = listOf(
            0 to 0, (width - 1) to 0, 0 to (height - 1), (width - 1) to (height - 1)
        )
        startCoords.forEach { (x, y) ->
            val i = idx(x, y)
            queue.add(i)
            visited[i] = true
        }

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val cx = current % width
            val cy = current / width
            val pixel = pixels[current]

            val dist = colorDistance(pixel, bgR, bgG, bgB)
            if (dist <= COLOR_TOLERANCE) {
                isBackground[current] = true
                // expand to 4-connected neighbors
                val neighbors = listOf(
                    (cx - 1) to cy, (cx + 1) to cy, cx to (cy - 1), cx to (cy + 1)
                )
                for ((nx, ny) in neighbors) {
                    if (nx in 0 until width && ny in 0 until height) {
                        val ni = idx(nx, ny)
                        if (!visited[ni]) {
                            visited[ni] = true
                            queue.add(ni)
                        }
                    }
                }
            }
        }

        // Build output: background -> transparent, garment -> original color
        val output = IntArray(width * height)
        for (i in pixels.indices) {
            output[i] = if (isBackground[i]) {
                Color.TRANSPARENT
            } else {
                pixels[i]
            }
        }

        val result = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        result.setPixels(output, 0, width, 0, 0, width, height)
        return result
    }

    private fun colorDistance(pixel: Int, r: Int, g: Int, b: Int): Int {
        val pr = Color.red(pixel)
        val pg = Color.green(pixel)
        val pb = Color.blue(pixel)
        // Manhattan distance is sufficient here and much cheaper than Euclidean
        // at this scale (runs per-pixel across the whole bitmap).
        return abs(pr - r) + abs(pg - g) + abs(pb - b)
    }

    /**
     * Crops the bitmap tightly to the non-transparent (garment) region,
     * so the saved asset doesn't carry a huge transparent margin.
     */
    fun cropToContent(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        var minX = width
        var minY = height
        var maxX = 0
        var maxY = 0
        var found = false

        for (y in 0 until height) {
            for (x in 0 until width) {
                val alpha = Color.alpha(pixels[y * width + x])
                if (alpha > 10) {
                    found = true
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (!found) return bitmap
        val cropWidth = (maxX - minX + 1).coerceAtLeast(1)
        val cropHeight = (maxY - minY + 1).coerceAtLeast(1)
        return Bitmap.createBitmap(bitmap, minX, minY, cropWidth, cropHeight)
    }
}