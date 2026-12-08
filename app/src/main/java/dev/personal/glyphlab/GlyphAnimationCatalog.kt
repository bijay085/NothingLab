package dev.personal.glyphlab

import android.content.Context

data class GlyphAnimationEntry(
    val id: String,
    val title: String,
    val assetPath: String,
    val category: String = "Animations",
)

object GlyphAnimationCatalog {
    // Keep this catalog limited to validated Glyph Museum v4 / 137-LED assets.
    val entries = listOf(
        GlyphAnimationEntry(
            id = "spider_man",
            title = "Spider-Man",
            assetPath = "glyph/spider_man.json",
        ),
        GlyphAnimationEntry(
            id = "octopus",
            title = "Octopus",
            assetPath = "glyph/octopus.json",
        ),
        GlyphAnimationEntry(
            id = "custom_animation",
            title = "Custom animation",
            assetPath = "",
            category = "Custom",
        ),
        GlyphAnimationEntry(
            id = "whatsapp_notification",
            title = "WhatsApp notification",
            assetPath = "glyph/whatsapp_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "gmail_notification",
            title = "Gmail notification",
            assetPath = "glyph/gmail_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "instagram_notification",
            title = "Instagram notification",
            assetPath = "glyph/instagram_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "facebook_notification",
            title = "Facebook notification",
            assetPath = "glyph/facebook_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "messenger_notification",
            title = "Messenger notification",
            assetPath = "glyph/messenger_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "discord_notification",
            title = "Discord notification",
            assetPath = "glyph/discord_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "google_notification",
            title = "Google notification",
            assetPath = "glyph/google_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "xbox_notification",
            title = "Xbox notification",
            assetPath = "glyph/xbox_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "youtube_notification",
            title = "YouTube notification",
            assetPath = "glyph/youtube_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "reddit_notification",
            title = "Reddit notification",
            assetPath = "glyph/reddit_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "viber_notification",
            title = "Viber notification",
            assetPath = "glyph/viber_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "outlook_notification",
            title = "Outlook notification",
            assetPath = "glyph/outlook_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "x_notification",
            title = "X notification",
            assetPath = "glyph/x_notification.json",
            category = "Notifications",
        ),
        GlyphAnimationEntry(
            id = "coffee_trigger",
            title = "Coffee/Tea time",
            assetPath = "glyph/coffee_trigger.json",
            category = "Triggers",
        ),
        GlyphAnimationEntry(
            id = "work_notification_trigger",
            title = "Work time",
            assetPath = "glyph/work_notification_trigger.json",
            category = "Triggers",
        ),
        GlyphAnimationEntry(
            id = "cigarette_puff_trigger",
            title = "Cigarette Puff",
            assetPath = "glyph/cigarette_puff_trigger.json",
            category = "Triggers",
        ),
        GlyphAnimationEntry(
            id = "charging_trigger",
            title = "Charging",
            assetPath = "glyph/charging_trigger.json",
            category = "Triggers",
        ),
        GlyphAnimationEntry(
            id = "slime_4a",
            title = "Slime 4a",
            assetPath = "glyph/slime_4a.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "skull_a",
            title = "Skull A",
            assetPath = "glyph/skull_a.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "topside_blackhole",
            title = "Topside Black Hole",
            assetPath = "glyph/topside_blackhole.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "water_ripple",
            title = "Water Ripple",
            assetPath = "glyph/water_ripple.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "matrix",
            title = "Matrix",
            assetPath = "glyph/matrix.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "roaming_cat",
            title = "Roaming Cat",
            assetPath = "glyph/roaming_cat.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "skl_mschf",
            title = "Skl Mschf",
            assetPath = "glyph/skl_mschf.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "looking_eyes_4a_pro",
            title = "Looking Eyes",
            assetPath = "glyph/looking_eyes_4a_pro.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "alien",
            title = "Alien",
            assetPath = "glyph/alien.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "retro_snake",
            title = "Retro Snake",
            assetPath = "glyph/retro_snake.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "cute_term",
            title = "Cute Term",
            assetPath = "glyph/cute_term.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "bouncing_dvd_logo",
            title = "Bouncing DVD Logo",
            assetPath = "glyph/bouncing_dvd_logo.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "electrons",
            title = "Electrons",
            assetPath = "glyph/electrons.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "little_bat",
            title = "Little Bat",
            assetPath = "glyph/little_bat.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "highway",
            title = "Highway",
            assetPath = "glyph/highway.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "skull",
            title = "Skull",
            assetPath = "glyph/skull.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "lucky_block",
            title = "Lucky Block",
            assetPath = "glyph/lucky_block.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "weight_training_trigger",
            title = "Weight Training",
            assetPath = "glyph/weight_training_trigger.json",
            category = "Triggers",
        ),
        GlyphAnimationEntry(
            id = "always_watching",
            title = "Always Watching",
            assetPath = "glyph/always_watching.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "hardware",
            title = "Hardware",
            assetPath = "glyph/hardware.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "hmm_i_tried",
            title = "Hmm, I Tried",
            assetPath = "glyph/hmm_i_tried.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "punisher_skull",
            title = "The Punisher Skull",
            assetPath = "glyph/punisher_skull.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "the_maze",
            title = "The Maze",
            assetPath = "glyph/the_maze.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "breathing_glyph",
            title = "Breathing Glyph",
            assetPath = "glyph/breathing_glyph.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "pacman",
            title = "Pac-Man",
            assetPath = "glyph/pacman.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "straw_hat",
            title = "Straw Hat",
            assetPath = "glyph/straw_hat.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "blinking_deadpool",
            title = "Blinking Deadpool",
            assetPath = "glyph/blinking_deadpool.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "bunni",
            title = "Bunni",
            assetPath = "glyph/bunni.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "snowflakes",
            title = "Snowflakes",
            assetPath = "glyph/snowflakes.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "dark_bat_signal",
            title = "Dark Bat Signal",
            assetPath = "glyph/dark_bat_signal.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "loki",
            title = "Loki",
            assetPath = "glyph/loki.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "pokeball",
            title = "Pokeball",
            assetPath = "glyph/pokeball.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "gameboy",
            title = "Gameboy",
            assetPath = "glyph/gameboy.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "is_typing",
            title = "Is Typing",
            assetPath = "glyph/is_typing.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "mountainside",
            title = "Mountainside",
            assetPath = "glyph/mountainside.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "partic_accelerator",
            title = "Particle Accelerator",
            assetPath = "glyph/partic_accelerator.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "kitten_anim",
            title = "Kitten",
            assetPath = "glyph/kitten_anim.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "mangekyou_itachi",
            title = "Mangekyou Itachi",
            assetPath = "glyph/mangekyou_itachi.json",
            category = "Animations",
        ),
        GlyphAnimationEntry(
            id = "blinking_deadpool_alt",
            title = "Blinking Deadpool (2)",
            assetPath = "glyph/blinking_deadpool_alt.json",
            category = "Animations",
        ),
        GlyphAnimationEntry("cat_remix_4a_pro", "Cat Remix", "glyph/cat_remix_4a_pro.json"),
        GlyphAnimationEntry("night_night_trigger", "Night Night", "glyph/night_night_trigger.json", "Triggers"),
        GlyphAnimationEntry("pokball", "Pokéball", "glyph/pokball.json"),
        GlyphAnimationEntry("racing_heart_fix", "Racing Heart", "glyph/racing_heart_fix.json"),
        GlyphAnimationEntry("plasma", "Plasma", "glyph/plasma.json"),
        GlyphAnimationEntry("wave", "Wave", "glyph/wave.json"),
        GlyphAnimationEntry("radiation_spin_4a", "Radiation Spin", "glyph/radiation_spin_4a.json"),
        GlyphAnimationEntry("neko", "Neko", "glyph/neko.json"),
        GlyphAnimationEntry("minecraft_heart", "Minecraft Heart", "glyph/minecraft_heart.json"),
        GlyphAnimationEntry("glow_beacon", "Glow Beacon", "glyph/glow_beacon.json"),
        GlyphAnimationEntry("heart_beat", "Heart Beat", "glyph/heart_beat.json"),
        GlyphAnimationEntry("little_bat_alt", "Little Bat (2)", "glyph/little_bat_alt.json"),
        GlyphAnimationEntry("pcb_pulse", "PCB Pulse", "glyph/pcb_pulse.json"),
        GlyphAnimationEntry("toad_mario_bros", "Toad Mario Bros", "glyph/toad_mario_bros.json"),
    )

    fun find(id: String): GlyphAnimationEntry? = entries.firstOrNull { it.id == id }

    fun load(context: Context, id: String): GlyphAnimation {
        if (id == "custom_animation") {
            val json = PatternStore(context.applicationContext).customAnimationJson
                ?: throw IllegalArgumentException("No custom Glyph animation has been imported")
            return GlyphAnimationJson.parse(json)
        }
        val entry = find(id) ?: throw IllegalArgumentException("Unknown Glyph animation: $id")
        val json = context.assets.open(entry.assetPath).bufferedReader().use { it.readText() }
        val animation = GlyphAnimationJson.parse(json)
        if (id == "work_notification_trigger") {
            return animation.copy(
                frames = animation.frames.map { frame ->
                    frame.copy(
                        pixels = IntArray(frame.pixels.size) { index ->
                            if (frame.pixels[index] > 0) 255 else 0
                        },
                    )
                },
            )
        }
        if (id == "coffee_trigger") {
            val firstVisibleFrame = animation.frames.indexOfFirst { frame ->
                frame.pixels.any { it > 0 }
            }
            if (firstVisibleFrame > 0) {
                return animation.copy(
                    frames = animation.frames.drop(firstVisibleFrame).mapIndexed(::addThreeSteamLines),
                )
            }
            return animation.copy(frames = animation.frames.mapIndexed(::addThreeSteamLines))
        }
        return animation
    }

    private fun addThreeSteamLines(index: Int, frame: GlyphFrame): GlyphFrame {
        val pixels = frame.pixels.copyOf()
        // Keep the cup body from the supplied v4 animation and replace only the steam area.
        for (y in 0..4) {
            for (x in 0 until PixelPattern.SIDE) pixels[y * PixelPattern.SIDE + x] = 0
        }
        val phase = index % 4
        intArrayOf(3, 5, 7).forEachIndexed { line, x ->
            val offset = (phase + line) % 4
            for (segment in 0..1) {
                val y = 1 + ((offset + segment) % 4)
                pixels[y * PixelPattern.SIDE + x] = 96
            }
        }
        return GlyphFrame(pixels, frame.durationMs)
    }

    fun previewPattern(context: Context, id: String): PixelPattern {
        val frame = load(context, id).representativeFrame(PREVIEW_THRESHOLD)
        return PixelPattern.fromPixels { x, y -> frame.brightnessAt(x, y) >= PREVIEW_THRESHOLD }
    }

    private const val PREVIEW_THRESHOLD = 24
}
