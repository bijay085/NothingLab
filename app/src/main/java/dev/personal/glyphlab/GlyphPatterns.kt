package dev.personal.glyphlab

import android.content.Context

object GlyphPatterns {
    data class Entry(val id: String, val title: String, val category: String)

    val entries = listOf(
        Entry("spider_man", "Spider-Man", "Animations"),
        Entry("octopus", "Octopus", "Animations"),
        Entry("custom", "Custom pattern", "Custom"),
        Entry("custom_animation", "Custom animation", "Custom"),
        Entry("whatsapp_notification", "WhatsApp notification", "Notifications"),
        Entry("gmail_notification", "Gmail notification", "Notifications"),
        Entry("instagram_notification", "Instagram notification", "Notifications"),
        Entry("facebook_notification", "Facebook notification", "Notifications"),
        Entry("messenger_notification", "Messenger notification", "Notifications"),
        Entry("discord_notification", "Discord notification", "Notifications"),
        Entry("google_notification", "Google notification", "Notifications"),
        Entry("xbox_notification", "Xbox notification", "Notifications"),
        Entry("youtube_notification", "YouTube notification", "Notifications"),
        Entry("reddit_notification", "Reddit notification", "Notifications"),
        Entry("viber_notification", "Viber notification", "Notifications"),
        Entry("outlook_notification", "Outlook notification", "Notifications"),
        Entry("x_notification", "X notification", "Notifications"),
        Entry("coffee_trigger", "Coffee/Tea time", "Triggers"),
        Entry("work_notification_trigger", "Work time", "Triggers"),
        Entry("cigarette_puff_trigger", "Cigarette Puff", "Triggers"),
        Entry("charging_trigger", "Charging", "Triggers"),
        Entry("slime_4a", "Slime 4a", "Animations"),
        Entry("skull_a", "Skull A", "Animations"),
        Entry("topside_blackhole", "Topside Black Hole", "Animations"),
        Entry("water_ripple", "Water Ripple", "Animations"),
        Entry("matrix", "Matrix", "Animations"),
        Entry("roaming_cat", "Roaming Cat", "Animations"),
        Entry("skl_mschf", "Skl Mschf", "Animations"),
        Entry("looking_eyes_4a_pro", "Looking Eyes", "Animations"),
        Entry("alien", "Alien", "Animations"),
        Entry("retro_snake", "Retro Snake", "Animations"),
        Entry("cute_term", "Cute Term", "Animations"),
        Entry("bouncing_dvd_logo", "Bouncing DVD Logo", "Animations"),
        Entry("electrons", "Electrons", "Animations"),
        Entry("little_bat", "Little Bat", "Animations"),
        Entry("highway", "Highway", "Animations"),
        Entry("skull", "Skull", "Animations"),
        Entry("lucky_block", "Lucky Block", "Animations"),
        Entry("weight_training_trigger", "Weight Training", "Triggers"),
        Entry("always_watching", "Always Watching", "Animations"),
        Entry("hardware", "Hardware", "Animations"),
        Entry("hmm_i_tried", "Hmm, I Tried", "Animations"),
        Entry("punisher_skull", "The Punisher Skull", "Animations"),
        Entry("the_maze", "The Maze", "Animations"),
        Entry("breathing_glyph", "Breathing Glyph", "Animations"),
        Entry("pacman", "Pac-Man", "Animations"),
        Entry("straw_hat", "Straw Hat", "Animations"),
        Entry("blinking_deadpool", "Blinking Deadpool", "Animations"),
        Entry("bunni", "Bunni", "Animations"),
        Entry("snowflakes", "Snowflakes", "Animations"),
        Entry("dark_bat_signal", "Dark Bat Signal", "Animations"),
        Entry("loki", "Loki", "Animations"),
        Entry("pokeball", "Pokeball", "Animations"),
        Entry("gameboy", "Gameboy", "Animations"),
        Entry("is_typing", "Is Typing", "Animations"),
        Entry("mountainside", "Mountainside", "Animations"),
        Entry("partic_accelerator", "Particle Accelerator", "Animations"),
        Entry("kitten_anim", "Kitten", "Animations"),
        Entry("mangekyou_itachi", "Mangekyou Itachi", "Animations"),
        Entry("blinking_deadpool_alt", "Blinking Deadpool (2)", "Animations"),
        Entry("cat_remix_4a_pro", "Cat Remix", "Animations"),
        Entry("night_night_trigger", "Night Night", "Triggers"),
        Entry("pokball", "Pokéball", "Animations"),
        Entry("racing_heart_fix", "Racing Heart", "Animations"),
        Entry("plasma", "Plasma", "Animations"),
        Entry("wave", "Wave", "Animations"),
        Entry("radiation_spin_4a", "Radiation Spin", "Animations"),
        Entry("neko", "Neko", "Animations"),
        Entry("minecraft_heart", "Minecraft Heart", "Animations"),
        Entry("glow_beacon", "Glow Beacon", "Animations"),
        Entry("heart_beat", "Heart Beat", "Animations"),
        Entry("little_bat_alt", "Little Bat (2)", "Animations"),
        Entry("pcb_pulse", "PCB Pulse", "Animations"),
        Entry("toad_mario_bros", "Toad Mario Bros", "Animations"),
    )

    fun selectableEntries(): List<Entry> = entries

    fun isSelectable(id: String): Boolean = entries.any { it.id == id }

    /**
     * Builds a real static preview for an animation when a context is available. Unknown or
     * removed legacy IDs intentionally fall back to a blank pattern instead of inventing pixels.
     */
    fun build(id: String, context: Context? = null): PixelPattern {
        if (context == null || GlyphAnimationCatalog.find(id) == null) return PixelPattern.blank()
        val frame = GlyphAnimationCatalog.load(context, id).representativeFrame()
        return PixelPattern.fromPixels { x, y -> frame.brightnessAt(x, y) >= 24 }
    }
}