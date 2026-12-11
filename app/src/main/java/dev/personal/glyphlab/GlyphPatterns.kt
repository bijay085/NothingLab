package dev.personal.glyphlab

import android.content.Context

object GlyphPatterns {
    data class Entry(val id: String, val title: String, val category: String)

    val entries = listOf(
        Entry("custom", "Custom pattern", "Custom"),
        Entry("custom_animation", "Custom animation", "Custom"),
        // Drawn in code (DynamicGlyphPatterns.charging), so it needs no animation file.
        Entry("charging_trigger", "Charging", "Triggers"),
        Entry("gen_rain", "Rain", "Animations"),
        Entry("gen_ripples", "Ripples", "Animations"),
        Entry("gen_spiral", "Spiral", "Animations"),
        Entry("gen_bouncing_ball", "Bouncing Ball", "Animations"),
        Entry("gen_radar", "Radar", "Animations"),
        Entry("gen_heartbeat", "Heartbeat", "Animations"),
        Entry("gen_waves", "Sea Waves", "Animations"),
        Entry("gen_twinkle", "Twinkle", "Animations"),
        Entry("gen_snowfall", "Snowfall", "Animations"),
        Entry("gen_breathing", "Breathing", "Animations"),
        Entry("gen_pulse_ring", "Pulse Ring", "Animations"),
        Entry("gen_scanline", "Scanline", "Animations"),
        Entry("gen_equalizer", "Equalizer", "Animations"),
        Entry("gen_plasma_flow", "Plasma Flow", "Animations"),
        Entry("gen_fireworks", "Fireworks", "Animations"),
        Entry("gen_orbit", "Orbit", "Animations"),
        Entry("gen_checker", "Checkerboard", "Animations"),
        Entry("gen_digital_rain", "Digital Rain", "Animations"),
        Entry("gen_lightning", "Lightning", "Animations"),
        Entry("gen_dot_loader", "Dot Loader", "Animations"),
        Entry("gen_clock", "Clock", "Animations"),
        Entry("gen_fire", "Fire", "Animations"),
        Entry("gen_diagonal_wipe", "Diagonal Wipe", "Animations"),
        Entry("gen_tunnel", "Tunnel", "Animations"),
        Entry("gen_pinwheel", "Pinwheel", "Animations"),
        Entry("gen_eye", "Eye", "Animations"),
        Entry("gen_diamonds", "Diamonds", "Animations"),
        Entry("gen_comet", "Comet", "Animations"),
        Entry("gen_spinner", "Spinner", "Animations"),
        Entry("gen_bubbles", "Rising Bubbles", "Animations"),
    )

    /**
     * What the library shows for this phone: Phone (3) sees only animations that have a Phone (3)
     * file (plus designs with no animation file, like the pixel editor); the 4a Pro never sees
     * Phone (3)-only ones.
     */
    fun selectableEntries(phone3: Boolean): List<Entry> =
        entries.filter { GlyphAnimationCatalog.isAvailable(it.id, phone3) }

    private val entriesById by lazy(LazyThreadSafetyMode.PUBLICATION) { entries.associateBy { it.id } }

    fun isSelectable(id: String): Boolean = id in entriesById

    /** Notification Glyph ids (category "Notifications"); the single list the store, service and UI use. */
    val notificationIds: Set<String> by lazy(LazyThreadSafetyMode.PUBLICATION) { idsIn("Notifications") }

    /** Trigger Glyph ids (category "Triggers"). */
    val triggerIds: Set<String> by lazy(LazyThreadSafetyMode.PUBLICATION) { idsIn("Triggers") }

    private fun idsIn(category: String): Set<String> =
        entries.filter { it.category == category }.mapTo(LinkedHashSet()) { it.id }

    /** O(1) lookup; throws for unknown ids, like the `entries.first { }` it replaces. */
    fun entry(id: String): Entry = entriesById[id] ?: throw NoSuchElementException("Unknown pattern: $id")

    /**
     * Builds a real static preview for an animation when a context is available. Unknown or
     * removed legacy IDs intentionally fall back to a blank pattern instead of inventing pixels.
     */
    fun build(id: String, context: Context? = null): PixelPattern {
        if (id == "charging_trigger") return DynamicGlyphPatterns.charging(80)
        if (context == null || GlyphAnimationCatalog.find(id) == null) return PixelPattern.blank()
        // Same representative-frame thumbnail (threshold 24), served from the catalog's cache.
        return GlyphAnimationCatalog.previewPattern(context, id)
    }
}