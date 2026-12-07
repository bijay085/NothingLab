package dev.personal.glyphlab

import android.content.Context
import java.io.File

/**
 * The chosen wallpaper video lives as a plain file in app-private storage - copied there once,
 * at pick time - so the live wallpaper service can always read it without holding a content://
 * permission that might not survive a reboot or the picker's own process dying.
 */
object WallpaperStore {
    fun videoFile(context: Context): File = File(context.filesDir, "wallpaper_video.mp4")
}
