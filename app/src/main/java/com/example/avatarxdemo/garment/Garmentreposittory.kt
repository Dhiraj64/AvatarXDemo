package com.example.avatarxdemo.garment

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import java.io.File
import java.io.FileOutputStream

data class GarmentItem(
    val id: String,
    val file: File,
    val name: String,
    val isSample: Boolean = false
)

/**
 * Manages garment assets: bundled sample garments (assets/garments/) plus
 * any garments the user scans and saves locally (files dir), so they persist
 * between app launches without needing a backend (Firebase/Supabase are
 * suggested in the brief but not required — local storage satisfies the
 * "Save or update avatars"/asset persistence requirement for this scope).
 */
class GarmentRepository(private val context: Context) {

    private val garmentsDir: File by lazy {
        File(context.filesDir, "garments").apply { if (!exists()) mkdirs() }
    }

    /** Sample garments bundled in assets/garments/ for quick demo without scanning. */
    fun listSampleGarments(): List<GarmentItem> {
        return try {
            context.assets.list("garments")?.map { fileName ->
                GarmentItem(
                    id = "sample_$fileName",
                    file = File(fileName), // placeholder path; loaded via assets directly
                    name = fileName.substringBeforeLast("."),
                    isSample = true
                )
            } ?: emptyList()
        } catch (e: Exception) {
            Log.e("GarmentRepository", "Error listing sample garments", e)
            emptyList()
        }
    }

    fun loadSampleGarmentBitmap(fileName: String): Bitmap? {
        return try {
            context.assets.open("garments/$fileName").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (e: Exception) {
            Log.e("GarmentRepository", "Error loading sample garment: $fileName", e)
            null
        }
    }

    /** Saved garments captured by the user via the scanning flow. */
    fun listSavedGarments(): List<GarmentItem> {
        return garmentsDir.listFiles { f -> f.extension == "png" }
            ?.sortedByDescending { it.lastModified() }
            ?.map { GarmentItem(id = it.name, file = it, name = it.nameWithoutExtension) }
            ?: emptyList()
    }

    fun saveGarment(bitmap: Bitmap, name: String = "garment_${System.currentTimeMillis()}"): GarmentItem {
        val file = File(garmentsDir, "$name.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return GarmentItem(id = file.name, file = file, name = name)
    }

    fun loadBitmap(item: GarmentItem): Bitmap? {
        return if (item.isSample) {
            loadSampleGarmentBitmap(item.file.name)
        } else {
            if (item.file.exists()) BitmapFactory.decodeFile(item.file.absolutePath) else null
        }
    }


    fun deleteGarment(item: GarmentItem) {
        if (!item.isSample && item.file.exists()) item.file.delete()
    }
}