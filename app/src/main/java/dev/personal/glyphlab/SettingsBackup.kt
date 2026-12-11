package dev.personal.glyphlab

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream

/**
 * Saves the app's own settings to a JSON file the user picks and restores them from one.
 *
 * Covers the Glyph settings (selected Glyph, favourites, notification and trigger designs, brightness,
 * custom pattern and imported animation) and the wallpaper options. Per-widget settings are not
 * included: they belong to widget ids that change when widgets are re-added, so they can't be restored.
 * The wallpaper picture itself is not included either, only how it is shown.
 */
object SettingsBackup {
    private const val FORMAT = "nothing-lab-backup"
    private const val VERSION = 1

    private val FILES = listOf("personal_glyph_v2", "wallpaper_asset")

    /** Not portable: the revision belongs to the animation file on this phone; the mime type to the stored picture. */
    private val SKIP = setOf(
        PatternStore.KEY_CUSTOM_ANIMATION_REVISION,
        PatternStore.KEY_CUSTOM_ANIMATION_JSON,
        "mime_type",
    )

    /** Writes the backup to [out] and returns how many settings it holds. */
    fun write(context: Context, out: OutputStream): Int {
        var count = 0
        val prefs = JSONObject()
        for (file in FILES) {
            val entries = JSONObject()
            for ((key, value) in context.getSharedPreferences(file, Context.MODE_PRIVATE).all) {
                if (key in SKIP || value == null) continue
                val (type, stored) = when (value) {
                    is Boolean -> "b" to value
                    is Int -> "i" to value
                    is Long -> "l" to value
                    is Float -> "f" to value.toDouble()
                    is String -> "s" to value
                    is Set<*> -> "set" to JSONArray(value.map { it.toString() })
                    else -> continue
                }
                entries.put(key, JSONObject().put("t", type).put("v", stored))
                count++
            }
            prefs.put(file, entries)
        }
        val root = JSONObject().put("format", FORMAT).put("version", VERSION).put("prefs", prefs)
        PatternStore(context).customAnimationJson?.let { root.put("customAnimation", it) }
        out.write(root.toString(1).toByteArray(Charsets.UTF_8))
        out.flush()
        return count
    }

    /** Applies a backup; throws with a readable message when the file is not one of ours. Returns how many settings were restored. */
    fun restore(context: Context, text: String): Int {
        val root = try {
            JSONObject(text)
        } catch (_: Exception) {
            throw IllegalArgumentException("That file is not a Nothing Lab backup.")
        }
        require(root.optString("format") == FORMAT) { "That file is not a Nothing Lab backup." }
        require(root.optInt("version", 0) in 1..VERSION) { "This backup was made by a newer version of the app." }
        val prefs = root.optJSONObject("prefs") ?: throw IllegalArgumentException("The backup holds no settings.")

        // The animation file first: it also marks the animation as selected, which the settings below then overwrite.
        root.optString("customAnimation").takeIf { it.isNotEmpty() }?.let { PatternStore(context).saveCustomAnimation(it) }

        var count = 0
        for (file in FILES) {
            val incoming = prefs.optJSONObject(file) ?: continue
            context.getSharedPreferences(file, Context.MODE_PRIVATE).edit {
                val current = context.getSharedPreferences(file, Context.MODE_PRIVATE).all.keys
                current.filter { it !in SKIP && !incoming.has(it) }.forEach { remove(it) }
                for (key in incoming.keys()) {
                    if (key in SKIP) continue
                    val entry = incoming.optJSONObject(key) ?: continue
                    when (entry.optString("t")) {
                        "b" -> putBoolean(key, entry.getBoolean("v"))
                        "i" -> putInt(key, entry.getInt("v"))
                        "l" -> putLong(key, entry.getLong("v"))
                        "f" -> putFloat(key, entry.getDouble("v").toFloat())
                        "s" -> putString(key, entry.getString("v"))
                        "set" -> putStringSet(key, entry.getJSONArray("v").let { a -> (0 until a.length()).map(a::getString).toSet() })
                        else -> continue
                    }
                    count++
                }
            }
        }
        return count
    }
}
