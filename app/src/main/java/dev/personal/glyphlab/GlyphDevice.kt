package dev.personal.glyphlab

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.core.net.toUri
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph

/**
 * Which Glyph Matrix the app drives. The user's choice in Settings ([PatternStore.glyphMatrixModel])
 * wins; "auto" asks the SDK which phone this is. Phone (4a) Pro (13×13, v4 files) and Phone (3)
 * (25×25, v1 files) are kept apart everywhere: separate asset folders, parsers and lists.
 */
object GlyphDevice {
    private val detectedPhone3: Boolean by lazy { runCatching { Common.is23112() }.getOrDefault(false) }

    /** What the SDK says this phone is, for the Settings note. */
    val detectedLabel: String by lazy {
        runCatching {
            when {
                Common.is23112() -> "Phone (3)"
                Common.is25111p() -> "Phone (4a) Pro"
                else -> "no supported Glyph Matrix"
            }
        }.getOrDefault("unknown")
    }

    fun isPhone3(store: PatternStore): Boolean = when (store.glyphMatrixModel) {
        PatternStore.MODEL_PHONE3 -> true
        PatternStore.MODEL_4A_PRO -> false
        else -> detectedPhone3
    }

    const val GLYPH_ENABLED_SETTING = "led_effect_enable"

    /** Nothing's Glyph page, where Glyph Interface is switched on. */
    fun glyphPage(): Intent =
        Intent().setComponent(ComponentName("com.nothing.glyph", "com.nothing.glyph.MainActivity"))

    /** Always-on Glyph Toy pickers, best first; which one exists depends on the Nothing OS build. */
    fun toyPages(): List<Intent> = listOf("AodToySelectActivity", "ToysManagerActivity").map {
        Intent().setComponent(
            ComponentName("com.nothing.thirdparty", "com.nothing.thirdparty.matrix.toys.manager.$it"),
        )
    }

    fun isInterfaceEnabled(context: Context): Boolean? =
        runCatching { Settings.Global.getInt(context.contentResolver, GLYPH_ENABLED_SETTING) != 0 }.getOrNull()

    fun isAlwaysOnToyActive(context: Context): Boolean? {
        val selected = try {
            context.contentResolver.query(
                "content://com.nothing.glyphtoyprovider/active_aod_toy_name".toUri(),
                null,
                null,
                null,
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst() || cursor.columnCount == 0) return@use false
                // Nothing OS exposes the active toy's label here, not its package name.
                // Match both forms because the provider varies by Nothing OS version.
                val packageMarker = context.packageName
                val labelMarkers = listOf("Personal Glyph Lab", "Nothing Lab")
                (0 until cursor.columnCount).any { column ->
                    val value = cursor.getString(column).orEmpty()
                    value.contains(packageMarker, ignoreCase = true) ||
                        labelMarkers.any { marker -> value.contains(marker, ignoreCase = true) }
                }
            }
        } catch (e: Exception) {
            Log.w("GlyphDevice", "Could not read active Always-on Glyph Toy", e)
            return null
        } ?: return null

        val enabled = try {
            Settings.System.getInt(context.contentResolver, "toy_aod_switch") != 0
        } catch (e: Exception) {
            Log.w("GlyphDevice", "Could not read Always-on Glyph Toy switch", e)
            return null
        }
        return selected && enabled
    }

    /** Device id to pass to `GlyphMatrixManager.register`. */
    fun registerId(phone3: Boolean): String =
        if (phone3) Glyph.DEVICE_23112 else Glyph.DEVICE_25111p

    /** Side of the SDK frame the phone expects. */
    fun frameSide(store: PatternStore): Int =
        if (isPhone3(store)) GlyphFrame.PHONE3_SIDE else PixelPattern.SIDE
}
