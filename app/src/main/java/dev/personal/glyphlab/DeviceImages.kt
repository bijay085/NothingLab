package dev.personal.glyphlab

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class DeviceImage(
    val uri: Uri,
    val displayName: String,
    val widthPx: Int,
    val heightPx: Int,
    val mimeType: String,
)

object DeviceImages {
    fun list(context: Context, gifOnly: Boolean, limit: Int = 50): List<DeviceImage> {
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.MIME_TYPE,
        )
        val selection = if (gifOnly) {
            "${MediaStore.Images.Media.MIME_TYPE} = ?"
        } else {
            "${MediaStore.Images.Media.MIME_TYPE} != ?"
        }
        val selectionArgs = arrayOf("image/gif")
        val results = mutableListOf<DeviceImage>()
        context.contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            while (cursor.moveToNext() && results.size < limit) {
                val id = cursor.getLong(idCol)
                results += DeviceImage(
                    uri = ContentUris.withAppendedId(collection, id),
                    displayName = cursor.getString(nameCol) ?: if (gifOnly) "GIF" else "Image",
                    widthPx = cursor.getInt(widthCol),
                    heightPx = cursor.getInt(heightCol),
                    mimeType = cursor.getString(mimeCol).orEmpty(),
                )
            }
        }
        return results
    }
}
