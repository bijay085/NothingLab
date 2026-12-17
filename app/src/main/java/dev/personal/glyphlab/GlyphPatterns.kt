package dev.personal.glyphlab

import android.content.Context

object GlyphPatterns {
    data class Entry(val id: String, val title: String, val category: String)

    val entries = listOf(
        Entry("custom", "Custom pattern", "Custom"),
        Entry("custom_animation", "Custom animation", "Custom"),
        // Drawn in code (DynamicGlyphPatterns.charging), so it needs no animation file.
        Entry("charging_trigger", "Charging", "Triggers"),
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
        Entry("twitch_notification", "Twitch notification", "Notifications"),
        Entry("linkedin_notification", "LinkedIn notification", "Notifications"),
        Entry("tiktok_notification", "TikTok notification", "Notifications"),
        Entry("telegram_notification", "Telegram notification", "Notifications"),
        Entry("teams_notification", "Teams notification", "Notifications"),
        Entry("spotify_notification", "Spotify notification", "Notifications"),
        Entry("threads_notification", "Threads notification", "Notifications"),
        Entry("phonepe_notification", "PhonePe notification", "Notifications"),
        Entry("snapchat_notification", "Snapchat notification", "Notifications"),
        Entry("messages_notification", "Messages notification", "Notifications"),
        Entry("phone_notification", "Phone notification", "Notifications"),
        Entry("calendar_notification", "Calendar notification", "Notifications"),
        Entry("slack_notification", "Slack notification", "Notifications"),
        Entry("signal_notification", "Signal notification", "Notifications"),
        Entry("paytm_notification", "Paytm notification", "Notifications"),
        Entry("amazon_notification", "Amazon notification", "Notifications"),
        Entry("pinterest_notification", "Pinterest notification", "Notifications"),
        Entry("netflix_notification", "Netflix notification", "Notifications"),
        Entry("zoom_notification", "Zoom notification", "Notifications"),
        Entry("skype_notification", "Skype notification", "Notifications"),
        Entry("uber_notification", "Uber notification", "Notifications"),
        Entry("work_notification_trigger", "Work time", "Triggers"),
        Entry("coffee_trigger", "Coffee/Tea time", "Triggers"),
        Entry("cigarette_puff_trigger", "Cigarette Puff", "Triggers"),
        Entry("weight_training_trigger", "Weight Training", "Triggers"),
        Entry("night_night_trigger", "Night Night", "Triggers"),
        Entry("water_reminder_trigger", "Water reminder", "Triggers"),
        Entry("gen_rain", "Rain", "Animations"),
        Entry("gen_ripples", "Ripples", "Animations"),
        Entry("gen_spiral", "Spiral", "Animations"),
        Entry("gen_bouncing_ball", "Bouncing Ball", "Animations"),
        Entry("gen_radar", "Radar", "Animations"),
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
        Entry("gen_lightning", "Lightning", "Animations"),
        Entry("gen_dot_loader", "Dot Loader", "Animations"),
        Entry("gen_fire", "Fire", "Animations"),
        Entry("gen_diagonal_wipe", "Diagonal Wipe", "Animations"),
        Entry("gen_tunnel", "Tunnel", "Animations"),
        Entry("gen_pinwheel", "Pinwheel", "Animations"),
        Entry("gen_eye", "Eye", "Animations"),
        Entry("gen_diamonds", "Diamonds", "Animations"),
        Entry("gen_comet", "Comet", "Animations"),
        Entry("gen_spinner", "Spinner", "Animations"),
        Entry("gen_hourglass", "Hourglass", "Animations"),
        Entry("gen_wifi", "Wi-Fi", "Animations"),
        Entry("gen_sun", "Sun", "Animations"),
        Entry("gen_rainy_cloud", "Rainy Cloud", "Animations"),
        Entry("gen_helix", "Helix", "Animations"),
        Entry("gen_chomper", "Chomper", "Animations"),
        Entry("gen_gear", "Gear", "Animations"),
        Entry("gen_chevrons", "Chevrons", "Animations"),
        Entry("gen_static_heart", "Heart", "Animations"),
        Entry("gen_static_smile", "Smile", "Animations"),
        Entry("gen_static_star", "Star", "Animations"),
        Entry("gen_static_bolt", "Lightning Bolt", "Animations"),
        Entry("gen_static_home", "Home", "Animations"),
        Entry("gen_static_lock", "Lock", "Animations"),
        Entry("gen_static_cloud", "Cloud", "Animations"),
        Entry("gen_static_check", "Check", "Animations"),
        Entry("gen_spin_square", "Spinning Square", "Animations"),
        Entry("gen_dot_wave", "Dot Wave", "Animations"),
        Entry("gen_candle", "Candle Flame", "Animations"),
        Entry("gen_pong", "Pong", "Animations"),
        Entry("gen_ecg", "ECG", "Animations"),
        Entry("gen_typing", "Typing", "Animations"),
        Entry("gen_flower", "Flower", "Animations"),
        Entry("gen_static_crescent", "Crescent", "Animations"),
        Entry("gen_static_sunshine", "Sunshine", "Animations"),
        Entry("gen_static_envelope", "Envelope", "Animations"),
        Entry("gen_static_camera", "Camera", "Animations"),
        Entry("gen_static_key", "Key", "Animations"),
        Entry("gen_rocket", "Rocket", "Animations"),
        Entry("gen_wind", "Wind", "Animations"),
        Entry("gen_drop", "Water Drop", "Animations"),
        Entry("gen_butterfly", "Butterfly", "Animations"),
        Entry("gen_cradle", "Cradle", "Animations"),
        Entry("gen_signal_bars", "Signal Bars", "Animations"),
        Entry("gen_coin_flip", "Coin Flip", "Animations"),
        Entry("gen_snake", "Snake", "Animations"),
        Entry("gen_traffic_light", "Traffic Light", "Animations"),
        Entry("gen_hexagon", "Hexagon", "Animations"),
        Entry("gen_triangle", "Triangle", "Animations"),
        Entry("gen_bounce", "Bounce", "Animations"),
        Entry("live_clock", "Clock", "Animations"),
        Entry("gen_zigzag", "Zigzag", "Animations"),
        Entry("gen_wiper", "Wiper", "Animations"),
        Entry("gen_dice", "Dice", "Animations"),
        Entry("gen_bar_chart", "Bar Chart", "Animations"),
        Entry("gen_dot_ring", "Dot Ring", "Animations"),
        Entry("gen_refresh", "Refresh", "Animations"),
        Entry("gen_static_sparkle", "Sparkle", "Animations"),
        Entry("gen_static_crown", "Crown", "Animations"),
        Entry("gen_static_umbrella", "Umbrella", "Animations"),
        Entry("gen_static_tree", "Tree", "Animations"),
        Entry("gen_static_gamepad", "Gamepad", "Animations"),
        Entry("gen_static_sad", "Sad Face", "Animations"),
        Entry("gen_static_cat", "Cat", "Animations"),
        Entry("gen_static_robot", "Robot", "Animations"),
        Entry("gen_static_alien", "Alien", "Animations"),
        Entry("gen_static_flag", "Flag", "Animations"),
        Entry("gen_hero_spider", "Spider", "Animations"),
        Entry("gen_hero_bat", "Bat", "Animations"),
        Entry("gen_hero_reactor", "Reactor", "Animations"),
        Entry("gen_lighthouse", "Lighthouse", "Animations"),
        Entry("gen_jellyfish", "Jellyfish", "Animations"),
        Entry("gen_night_train", "Night Train", "Animations"),
        Entry("gen_aurora", "Aurora", "Animations"),
        Entry("gen_constellation", "Constellation", "Animations"),
        Entry("gen_meteor_shower", "Meteor Shower", "Animations"),
        Entry("gen_static_paper_boat", "Paper Boat", "Animations"),
        Entry("gen_static_cactus", "Cactus", "Animations"),
        Entry("gen_crab_walk", "Crab Walk", "Animations"),
        Entry("gen_drawbridge", "Drawbridge", "Animations"),
        Entry("gen_static_mushroom", "Mushroom", "Animations"),
        Entry("gen_static_anchor", "Anchor", "Animations"),
        Entry("gen_static_chess_knight", "Chess Knight", "Animations"),
        Entry("gen_owl_blink", "Owl Blink", "Animations"),
        Entry("gen_elevator_doors", "Elevator Doors", "Animations"),
        Entry("gen_windsock", "Windsock", "Animations"),
        Entry("gen_deadpool_4a", "Deadpool", "Animations"),
        Entry("gen_web_mask", "Spider Mask", "Animations"),
        Entry("gen_kite", "Kite", "Animations"),
        Entry("gen_fireflies", "Fireflies", "Animations"),
        Entry("gen_hot_air_balloon", "Hot Air Balloon", "Animations"),
        Entry("gen_snail", "Snail", "Animations"),
        Entry("gen_compass", "Compass", "Animations"),
        Entry("gen_astronaut", "Astronaut", "Animations"),
        Entry("gen_caped_hero", "Caped Hero", "Animations"),
        Entry("gen_potion", "Potion", "Animations"),
        Entry("gen_flamingo", "Flamingo", "Animations"),
        Entry("gen_paper_plane", "Paper Plane", "Animations"),
        Entry("gen_windmill", "Windmill", "Animations"),
        Entry("gen_pixel_portal", "Pixel Portal", "Animations"),
        Entry("gen_morse_signal", "Morse Signal", "Animations"),
        Entry("gen_neon_sign", "Neon Sign", "Animations"),
        Entry("reminder_trigger", "Reminder", "Triggers"),
        Entry("github_notification", "GitHub notification", "Notifications"),
        Entry("meet_notification", "Google Meet notification", "Notifications"),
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

    /** The clock is drawn in code from the real time and redrawn every minute while it is selected. */
    fun isLive(id: String): Boolean = id == "live_clock"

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
        if (isLive(id)) return DynamicGlyphPatterns.clock()
        if (context == null || GlyphAnimationCatalog.find(id) == null) return PixelPattern.blank()
        // Same representative-frame thumbnail (threshold 24), served from the catalog's cache.
        return GlyphAnimationCatalog.previewPattern(context, id)
    }
}