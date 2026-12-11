package dev.personal.glyphlab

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

    /** Device id to pass to `GlyphMatrixManager.register`. */
    fun registerId(store: PatternStore): String =
        if (isPhone3(store)) Glyph.DEVICE_23112 else Glyph.DEVICE_25111p

    /** Side of the SDK frame the phone expects. */
    fun frameSide(store: PatternStore): Int =
        if (isPhone3(store)) GlyphFrame.PHONE3_SIDE else PixelPattern.SIDE
}
