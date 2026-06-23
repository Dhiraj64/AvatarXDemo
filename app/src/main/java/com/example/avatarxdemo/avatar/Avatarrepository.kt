package com.example.avatarxdemo.avatar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import java.io.File
import java.io.FileOutputStream

data class AvatarItem(
    val id: String,
    val file: File,
    val createdAt: Long
)

/**
 * Persists captured avatar snapshots locally (assignment requirement:
 * "Save or update avatars"). Uses internal app storage rather than
 * MediaStore since these are app-private working assets, not gallery photos.
 */
class AvatarRepository(private val context: Context) {

    private val avatarsDir: File by lazy {
        File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
    }

    fun saveAvatar(bitmap: Bitmap): AvatarItem {
        val timestamp = System.currentTimeMillis()
        val file = File(avatarsDir, "avatar_$timestamp.png")
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        } catch (e: Exception) {
            Log.e("AvatarRepository", "Error saving avatar", e)
        }
        return AvatarItem(id = file.name, file = file, createdAt = timestamp)
    }

    fun listAvatars(): List<AvatarItem> {
        return avatarsDir.listFiles { f -> f.extension == "png" }
            ?.sortedByDescending { it.lastModified() }
            ?.map { AvatarItem(id = it.name, file = it, createdAt = it.lastModified()) }
            ?: emptyList()
    }

    fun loadBitmap(item: AvatarItem): Bitmap? {
        return try {
            if (item.file.exists()) BitmapFactory.decodeFile(item.file.absolutePath) else null
        } catch (e: Exception) {
            Log.e("AvatarRepository", "Error loading avatar bitmap", e)
            null
        }
    }

    fun latestAvatar(): AvatarItem? = listAvatars().firstOrNull()

    fun deleteAvatar(item: AvatarItem) {
        try {
            if (item.file.exists()) item.file.delete()
        } catch (e: Exception) {
            Log.e("AvatarRepository", "Error deleting avatar", e)
        }
    }
}
