package dev.personal.glyphlab

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class DeviceVideo(
    val uri: Uri,
    val displayName: String,
    val widthPx: Int,
    val heightPx: Int,
    val durationMs: Long,
)

object DeviceVideos {
    /** Queries MediaStore directly, newest first. Requires READ_MEDIA_VIDEO to return anything. */
    fun list(context: Context, limit: Int = 50): List<DeviceVideo> {
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.DURATION,
        )
        val results = mutableListOf<DeviceVideo>()
        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            while (cursor.moveToNext() && results.size < limit) {
                val id = cursor.getLong(idCol)
                results += DeviceVideo(
                    uri = ContentUris.withAppendedId(collection, id),
                    displayName = cursor.getString(nameCol) ?: "Video",
                    widthPx = cursor.getInt(widthCol),
                    heightPx = cursor.getInt(heightCol),
                    durationMs = cursor.getLong(durationCol),
                )
            }
        }
        return results
    }
}
