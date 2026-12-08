package dev.personal.glyphlab

import android.content.Context
import androidx.core.content.edit
import java.io.File

enum class WallpaperFitMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    SMART_CROP("Smart crop"),
}

/**
 * Stores one selected wallpaper asset privately so the live wallpaper service can access it
 * without depending on a temporary picker permission.
 */
object WallpaperStore {
    private const val ASSET_NAME = "wallpaper_asset"
    private const val MIME_PREFS = "wallpaper_asset"
    private const val MIME_KEY = "mime_type"
    private const val FIT_MODE_KEY = "fit_mode"
    private const val KEEP_RUNNING_WHEN_LOCKED_KEY = "keep_running_when_locked"
    private const val SOUND_ENABLED_KEY = "sound_enabled"
    private const val SOUND_WHILE_LOCKED_KEY = "sound_while_locked"

    fun assetFile(context: Context): File = File(context.filesDir, ASSET_NAME)

    /** Legacy video location kept so existing video wallpapers continue to work. */
    fun videoFile(context: Context): File = File(context.filesDir, "wallpaper_video.mp4")

    fun currentFile(context: Context): File? = when {
        assetFile(context).exists() -> assetFile(context)
        videoFile(context).exists() -> videoFile(context)
        else -> null
    }

    fun mimeType(context: Context): String? =
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .getString(MIME_KEY, null)
            ?: if (videoFile(context).exists()) "video/mp4" else null

    fun setMimeType(context: Context, mimeType: String) {
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .edit {
                putString(MIME_KEY, mimeType)
            }
    }

    fun fitMode(context: Context): WallpaperFitMode =
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .getString(FIT_MODE_KEY, WallpaperFitMode.SMART_CROP.name)
            ?.let { value -> WallpaperFitMode.entries.firstOrNull { it.name == value } }
            ?: WallpaperFitMode.SMART_CROP

    fun setFitMode(context: Context, mode: WallpaperFitMode) {
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .edit {
                putString(FIT_MODE_KEY, mode.name)
            }
    }

    fun keepRunningWhenLocked(context: Context): Boolean =
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEEP_RUNNING_WHEN_LOCKED_KEY, true)

    fun setKeepRunningWhenLocked(context: Context, enabled: Boolean) {
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .edit { putBoolean(KEEP_RUNNING_WHEN_LOCKED_KEY, enabled) }
    }

    fun soundEnabled(context: Context): Boolean =
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .getBoolean(SOUND_ENABLED_KEY, false)

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .edit { putBoolean(SOUND_ENABLED_KEY, enabled) }
    }

    fun soundWhileLocked(context: Context): Boolean =
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .getBoolean(SOUND_WHILE_LOCKED_KEY, false)

    fun setSoundWhileLocked(context: Context, enabled: Boolean) {
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .edit { putBoolean(SOUND_WHILE_LOCKED_KEY, enabled) }
    }

    fun clear(context: Context) {
        assetFile(context).delete()
        videoFile(context).delete()
        context.getSharedPreferences(MIME_PREFS, Context.MODE_PRIVATE)
            .edit {
                remove(MIME_KEY)
                remove(FIT_MODE_KEY)
            }
    }
}
