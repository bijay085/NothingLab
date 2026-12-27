package dev.personal.glyphlab

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Saves the app's own settings to a JSON file the user picks and restores them from one.
 *
 * Covers the Glyph settings (selected Glyph, favourites, notification and trigger designs, brightness,
 * custom pattern and imported animation library), the Essential Key remapper and the wallpaper
 * options. Per-widget settings are not included: they belong to widget ids that change when widgets
 * are re-added, so they can't be restored.
 * The wallpaper picture itself is not included either, only how it is shown.
 */
object SettingsBackup {
    private const val FORMAT = "nothing-lab-backup"
    private const val VERSION = 2
    private const val SETTINGS_ENTRY = "settings.json"

    // Also accommodates the escaped 2 MiB animation included by version 1 backups.
    private const val MAX_BACKUP_BYTES = 16 * 1024 * 1024
    private const val MAX_RESTORE_GLYPHS = 64
    private const val MAX_RESTORE_TOTAL_BYTES = MAX_BACKUP_BYTES

    private val FILES = listOf("personal_glyph_v2", "wallpaper_asset", EssentialKeyStore.FILE_NAME)

    /** Not portable: the revision belongs to the animation file on this phone; the mime type to the stored picture. */
    private val SKIP = setOf(
        PatternStore.KEY_CUSTOM_ANIMATION_REVISION,
        PatternStore.KEY_CUSTOM_ANIMATION_JSON,
        PatternStore.KEY_PERSONAL_ANIMATION,
        PatternStore.KEY_PERSONAL_PHONE3,
        PatternStore.KEY_MATRIX_MODEL,
        PatternStore.KEY_FOREGROUND_PREVIEW,
        PatternStore.KEY_FOREGROUND_PREVIEW_PID,
        PatternStore.KEY_CAROUSEL_REDISPLAY,
        PatternStore.KEY_CAROUSEL_OWNER,
        PatternStore.KEY_CAROUSEL_SESSION,
        PatternStore.KEY_NOTIFICATION_ID,
        PatternStore.KEY_NOTIFICATION_UNTIL,
        "mime_type",
    )

    data class Summary(val settings: Int, val glyphs: Int)

    fun write(context: Context, out: OutputStream): Summary {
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
        val store = PatternStore(context)
        val entries = store.personalAnimations()
        val glyphs = JSONObject()
        entries.forEach { entry -> glyphs.put(entry.id, entry.name) }
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("prefs", prefs)
            .put("glyphs", glyphs)
            .put("selectedGlyph", store.activePersonalAnimationId?.takeIf(glyphs::has))
        val settings = root.toString().toByteArray(Charsets.UTF_8)
        require(settings.size <= MAX_BACKUP_BYTES) { "Backup settings are too large." }

        ZipOutputStream(out.buffered()).use { archive ->
            archive.putNextEntry(ZipEntry(SETTINGS_ENTRY))
            archive.write(settings)
            archive.closeEntry()
            for (entry in entries) {
                val json = checkNotNull(store.personalAnimationJson(entry.id)) { "Could not read ${entry.name}." }
                val bytes = json.toByteArray(Charsets.UTF_8)
                require(bytes.size <= GlyphAnimationJson.MAX_IMPORT_BYTES) { "${entry.name} is too large." }
                archive.putNextEntry(ZipEntry(glyphPath(entry.id)))
                archive.write(bytes)
                archive.closeEntry()
            }
        }
        return Summary(count, entries.size)
    }

    fun restore(context: Context, input: InputStream): Summary {
        val buffered = input.buffered()
        buffered.mark(2)
        val first = buffered.read()
        val second = buffered.read()
        buffered.reset()
        if (first != 'P'.code || second != 'K'.code) {
            val root = readObject(buffered, MAX_BACKUP_BYTES)
            require(root.opt("version") == 1) { "Choose a supported Nothing Lab backup." }
            val legacy = (root.opt("customAnimation") as? String)?.takeIf { it.isNotEmpty() }
            return applySettings(context, root, legacy)
        }

        ZipInputStream(buffered).use { archive ->
            require(archive.nextEntry?.name == SETTINGS_ENTRY) { "Backup settings are missing." }
            val root = readObject(archive, MAX_BACKUP_BYTES)
            require(root.opt("format") == FORMAT && root.opt("version") == VERSION) {
                "Choose a supported Nothing Lab backup."
            }
            archive.closeEntry()
            val glyphs = root.getJSONObject("glyphs")
            val names = glyphs.keys().asSequence().associateWith { id ->
                require(id == "legacy" || id.matches(GLYPH_ID)) { "Invalid Glyph ID in backup." }
                val name = glyphs.opt(id) as? String
                require(!name.isNullOrBlank() && name.length <= PatternStore.PERSONAL_ANIMATION_NAME_LIMIT) {
                    "Invalid Glyph name in backup."
                }
                name
            }
            val selectedGlyph = root.opt("selectedGlyph") as? String
            require(selectedGlyph == null || selectedGlyph in names) { "The selected Glyph is missing from the backup." }
            require(names.size <= MAX_RESTORE_GLYPHS) { "The backup contains too many Glyphs." }
            val staged = mutableMapOf<String, File>()
            var stagedBytes = 0
            try {
                val idsByPath = names.keys.associateBy(::glyphPath)
                while (true) {
                    val member = archive.nextEntry ?: break
                    val id = idsByPath[member.name]
                    require(id != null && !member.isDirectory && id !in staged) { "Unexpected file in backup." }
                    val bytes = archive.readNBytes(GlyphAnimationJson.MAX_IMPORT_BYTES + 1)
                    require(bytes.size <= GlyphAnimationJson.MAX_IMPORT_BYTES) { "A Glyph in the backup is too large." }
                    stagedBytes += bytes.size
                    require(stagedBytes <= MAX_RESTORE_TOTAL_BYTES) { "The backup is too large." }
                    GlyphAnimationJson.parseImport(bytes.toString(Charsets.UTF_8))
                    archive.closeEntry()
                    val file = File.createTempFile("glyph-restore-", ".json", context.cacheDir)
                    staged[id] = file
                    file.writeBytes(bytes)
                }
                require(staged.keys == names.keys) { "A Glyph file is missing from the backup." }
                return applySettings(context, root) { store ->
                    var selected: PersonalGlyphAnimation? = null
                    for ((id, file) in staged.entries.sortedBy { it.key == selectedGlyph }) {
                        val json = file.readText()
                        val saved = store.saveCustomAnimation(
                            json, GlyphAnimationJson.parseImport(json), selectIfCompatible = false,
                        ).entry
                        store.renamePersonalAnimation(saved.id, names.getValue(id))
                        if (id == selectedGlyph) selected = saved
                    }
                    selected to staged.size
                }
            } finally {
                staged.values.forEach { it.delete() }
            }
        }
    }

    private fun glyphPath(id: String) = "glyphs/$id.json"

    private val GLYPH_ID = Regex("[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}")

    private fun readObject(input: InputStream, limit: Int): JSONObject {
        val bytes = input.readNBytes(limit + 1)
        require(bytes.size <= limit) { "Backup settings are too large." }
        return try {
            JSONObject(bytes.toString(Charsets.UTF_8))
        } catch (_: Exception) {
            throw IllegalArgumentException("That file is not a Nothing Lab backup.")
        }
    }

    private fun applySettings(
        context: Context,
        root: JSONObject,
        legacy: String? = null,
        restoreLibrary: (PatternStore) -> Pair<PersonalGlyphAnimation?, Int> = { store ->
            val entry = legacy?.let {
                store.saveCustomAnimation(it, GlyphAnimationJson.parseImport(it), selectIfCompatible = false).entry
            }
            entry to if (entry == null) 0 else 1
        },
    ): Summary {
        require(root.opt("format") == FORMAT) { "That file is not a Nothing Lab backup." }
        val prefs = root.optJSONObject("prefs") ?: throw IllegalArgumentException("The backup holds no settings.")

        val restoredSelection = prefs.optJSONObject(FILES.first())
            ?.optJSONObject(PatternStore.KEY_SELECTED)?.optString("v")
        val pendingEdits = mutableListOf<SharedPreferences.Editor>()
        var count = 0
        for (file in FILES) {
            val incoming = prefs.optJSONObject(file) ?: continue
            val target = context.getSharedPreferences(file, Context.MODE_PRIVATE)
            pendingEdits += target.edit().apply {
                val current = target.all.keys
                current.filter { it !in SKIP && !incoming.has(it) }.forEach { remove(it) }
                for (key in incoming.keys()) {
                    if (key in SKIP) continue
                    if (file == FILES.first() && key == PatternStore.KEY_SELECTED && restoredSelection == "custom_animation") {
                        // Only publish the custom slot once its matching library pointer is set.
                        putString(key, "custom")
                        count++
                        continue
                    }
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
        // Parse all preference values before changing the imported animation or applying any edits.
        val store = PatternStore(context)
        val (restoredAnimation, glyphCount) = restoreLibrary(store)
        store.releaseCarousel()
        pendingEdits.forEach { it.apply() }
        if (restoredSelection == "custom_animation" || (legacy != null && restoredSelection == null)) {
            if (restoredAnimation != null && restoredAnimation.phone3 == GlyphDevice.isPhone3(store)) {
                store.selectPersonalAnimation(restoredAnimation.id)
            } else {
                store.selectedId = "custom"
            }
        }
        return Summary(count, glyphCount)
    }
}
