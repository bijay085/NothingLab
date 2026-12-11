package dev.personal.glyphlab

import android.content.Context
import android.util.LruCache
import java.util.concurrent.ConcurrentHashMap

data class GlyphAnimationEntry(
    val id: String,
    val title: String,
    val assetPath: String,
    val category: String = "Animations",
    /** Only exists as a Phone (3) file (assets/glyph_phone3); hidden on the 4a Pro. */
    val phone3Only: Boolean = false,
)

/** One of several animations a Phone (3) notification/trigger slot can use. */
data class GlyphVariant(val key: String, val title: String, val assetPath: String)

object GlyphAnimationCatalog {
    // Two separate sets share this list, never mixed: assets/glyph = Phone (4a) Pro (Glyph Museum
    // v4, 137 LEDs); assets/glyph_phone3 = Phone (3) (v1, 489 LEDs), marked phone3Only or listed in
    // PHONE3_VARIANTS. Availability per phone is decided only by isAvailable().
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
        // Static single-frame designs (also listed in STATIC_GLYPH_IDS in GlyphLibraryScreen).
        GlyphAnimationEntry("anchor_4a", "Anchor 4a", "glyph/anchor_4a.json"),
        GlyphAnimationEntry("signal", "Signal", "glyph/signal.json"),
        GlyphAnimationEntry("house", "House", "glyph/house.json"),
        GlyphAnimationEntry("mercedes", "Mercedes", "glyph/mercedes.json"),
        GlyphAnimationEntry("home", "Home", "glyph/home.json"),
        GlyphAnimationEntry("threads", "Threads", "glyph/threads.json"),
        GlyphAnimationEntry("batman_2", "Batman 2", "glyph/batman_2.json"),
        GlyphAnimationEntry("deepseek_whale", "Deepseek Whale", "glyph/deepseek_whale.json"),
        GlyphAnimationEntry("claude_code", "Claude Code", "glyph/claude_code.json"),
        GlyphAnimationEntry("snail", "Snail", "glyph/snail.json"),
        // Generated by Nothing Lab, drawn natively for each phone's matrix (glyph/ and glyph_phone3/).
        GlyphAnimationEntry("gen_rain", "Rain", "glyph/gen_rain.json"),
        GlyphAnimationEntry("gen_ripples", "Ripples", "glyph/gen_ripples.json"),
        GlyphAnimationEntry("gen_spiral", "Spiral", "glyph/gen_spiral.json"),
        GlyphAnimationEntry("gen_bouncing_ball", "Bouncing Ball", "glyph/gen_bouncing_ball.json"),
    GlyphAnimationEntry("gen_radar", "Radar", "glyph/gen_radar.json"),
    GlyphAnimationEntry("gen_heartbeat", "Heartbeat", "glyph/gen_heartbeat.json"),
    GlyphAnimationEntry("gen_waves", "Sea Waves", "glyph/gen_waves.json"),
    GlyphAnimationEntry("gen_twinkle", "Twinkle", "glyph/gen_twinkle.json"),
    GlyphAnimationEntry("gen_snowfall", "Snowfall", "glyph/gen_snowfall.json"),
    GlyphAnimationEntry("gen_breathing", "Breathing", "glyph/gen_breathing.json"),
    GlyphAnimationEntry("gen_pulse_ring", "Pulse Ring", "glyph/gen_pulse_ring.json"),
    GlyphAnimationEntry("gen_scanline", "Scanline", "glyph/gen_scanline.json"),
    GlyphAnimationEntry("gen_equalizer", "Equalizer", "glyph/gen_equalizer.json"),
    GlyphAnimationEntry("gen_plasma_flow", "Plasma Flow", "glyph/gen_plasma_flow.json"),
    GlyphAnimationEntry("gen_fireworks", "Fireworks", "glyph/gen_fireworks.json"),
    GlyphAnimationEntry("gen_orbit", "Orbit", "glyph/gen_orbit.json"),
    GlyphAnimationEntry("gen_checker", "Checkerboard", "glyph/gen_checker.json"),
    GlyphAnimationEntry("gen_digital_rain", "Digital Rain", "glyph/gen_digital_rain.json"),
    GlyphAnimationEntry("gen_lightning", "Lightning", "glyph/gen_lightning.json"),
    GlyphAnimationEntry("gen_dot_loader", "Dot Loader", "glyph/gen_dot_loader.json"),
    GlyphAnimationEntry("gen_clock", "Clock", "glyph/gen_clock.json"),
    GlyphAnimationEntry("gen_fire", "Fire", "glyph/gen_fire.json"),
    GlyphAnimationEntry("gen_diagonal_wipe", "Diagonal Wipe", "glyph/gen_diagonal_wipe.json"),
    GlyphAnimationEntry("gen_tunnel", "Tunnel", "glyph/gen_tunnel.json"),
    GlyphAnimationEntry("gen_pinwheel", "Pinwheel", "glyph/gen_pinwheel.json"),
    GlyphAnimationEntry("gen_eye", "Eye", "glyph/gen_eye.json"),
    GlyphAnimationEntry("gen_diamonds", "Diamonds", "glyph/gen_diamonds.json"),
    GlyphAnimationEntry("gen_comet", "Comet", "glyph/gen_comet.json"),
    GlyphAnimationEntry("gen_spinner", "Spinner", "glyph/gen_spinner.json"),
    GlyphAnimationEntry("gen_bubbles", "Rising Bubbles", "glyph/gen_bubbles.json"),
        GlyphAnimationEntry("fox", "Fox", "glyph/fox.json"),
        GlyphAnimationEntry("paw", "Paw", "glyph/paw.json"),
        GlyphAnimationEntry("among_us", "Among Us", "glyph/among_us.json"),
        // Phone (3) only: Glyph Museum v1 / 489-LED files in their own folder, never mixed with the 4a Pro ones.
        GlyphAnimationEntry("bulb", "Bulb", "glyph_phone3/bulb.json", phone3Only = true),
        GlyphAnimationEntry("glyph_beat", "Glyph Beat", "glyph_phone3/glyph_beat.json", phone3Only = true),
        GlyphAnimationEntry("minecraft_tnt", "Minecraft TNT", "glyph_phone3/minecraft_tnt.json", phone3Only = true),
        GlyphAnimationEntry("nothing_animation", "Nothing Animation", "glyph_phone3/nothing_animation.json", phone3Only = true),
        GlyphAnimationEntry("phonepe_notification", "PhonePe notification", "glyph_phone3/phonepe_p3.json", "Notifications", phone3Only = true),
        GlyphAnimationEntry("waves_p3", "Waves", "glyph_phone3/waves_p3.json", phone3Only = true),
        GlyphAnimationEntry("happy_heart_p3", "Happy Heart", "glyph_phone3/happy_heart_p3.json", phone3Only = true),
        GlyphAnimationEntry("space_invaders_p3", "Space Invaders", "glyph_phone3/space_invaders_p3.json", phone3Only = true),
        GlyphAnimationEntry("mangekyo_swirl_p3", "Mangekyo Swirl", "glyph_phone3/mangekyo_swirl_p3.json", phone3Only = true),
        GlyphAnimationEntry("pokebolita_p3", "Pokebolita", "glyph_phone3/pokebolita_p3.json", phone3Only = true),
        GlyphAnimationEntry("matrix_p3", "Matrix", "glyph_phone3/matrix_p3.json", phone3Only = true),
        GlyphAnimationEntry("spinning_fan_p3", "Spinning Fan", "glyph_phone3/spinning_fan_p3.json", phone3Only = true),
        GlyphAnimationEntry("aquarium_p3", "Aquarium", "glyph_phone3/aquarium_p3.json", phone3Only = true),
        GlyphAnimationEntry("bubbles_p3", "Bubbles", "glyph_phone3/bubbles_p3.json", phone3Only = true),
        GlyphAnimationEntry("glyphy_mad_p3", "Glyphy Mad", "glyph_phone3/glyphy_mad_p3.json", phone3Only = true),
        GlyphAnimationEntry("duck_p3", "Duck", "glyph_phone3/duck_p3.json", phone3Only = true),
        GlyphAnimationEntry("charmander_p3", "Charmander", "glyph_phone3/charmander_p3.json", phone3Only = true),
        GlyphAnimationEntry("kika_p3", "Kika", "glyph_phone3/kika_p3.json", phone3Only = true),
        GlyphAnimationEntry("peaceful_atom_p3", "Peaceful Atom", "glyph_phone3/peaceful_atom_p3.json", phone3Only = true),
        GlyphAnimationEntry("spidey_sense_p3", "Spidey Sense", "glyph_phone3/spidey_sense_p3.json", phone3Only = true),
        GlyphAnimationEntry("nano_cat_p3", "Nano Cat", "glyph_phone3/nano_cat_p3.json", phone3Only = true),
        GlyphAnimationEntry("heavy_rain_p3", "Heavy Rain", "glyph_phone3/heavy_rain_p3.json", phone3Only = true),
        GlyphAnimationEntry("naruto_sharingan_p3", "Naruto Sharingan", "glyph_phone3/naruto_sharingan_p3.json", phone3Only = true),
        GlyphAnimationEntry("the_heart_p3", "The Heart", "glyph_phone3/the_heart_p3.json", phone3Only = true),
        GlyphAnimationEntry("spidey_p3", "Spidey", "glyph_phone3/spidey_p3.json", phone3Only = true),
        GlyphAnimationEntry("locomotive_p3", "Locomotive", "glyph_phone3/locomotive_p3.json", phone3Only = true),
        GlyphAnimationEntry("yin_p3", "Yin", "glyph_phone3/yin_p3.json", phone3Only = true),
        GlyphAnimationEntry("octopus_p3", "Octopus", "glyph_phone3/octopus_p3.json", phone3Only = true),
        GlyphAnimationEntry("pokeball_p3", "Pokeball", "glyph_phone3/pokeball_p3.json", phone3Only = true),
        GlyphAnimationEntry("lava_burnin_p3", "Lava Burnin", "glyph_phone3/lava_burnin_p3.json", phone3Only = true),
        GlyphAnimationEntry("strawhat_flag_p3", "Strawhat Flag", "glyph_phone3/strawhat_flag_p3.json", phone3Only = true),
        GlyphAnimationEntry("steam_p3", "Steam", "glyph_phone3/steam_p3.json", phone3Only = true),
        GlyphAnimationEntry("fire_indeed_hot_p3", "Fire Indeed Hot", "glyph_phone3/fire_indeed_hot_p3.json", phone3Only = true),
        GlyphAnimationEntry("akatsuki_naruto_p3", "Akatsuki", "glyph_phone3/akatsuki_naruto_p3.json", phone3Only = true),
        GlyphAnimationEntry("telegram_notification", "Telegram notification", "glyph_phone3/telegram_message_p3.json", "Notifications", phone3Only = true),
        GlyphAnimationEntry("chip_p3", "Chip", "glyph_phone3/chip_p3.json", phone3Only = true),
        GlyphAnimationEntry("spinning_p3", "Spinning", "glyph_phone3/spinning_p3.json", phone3Only = true),
        GlyphAnimationEntry("jelly_fish_p3", "Jelly Fish", "glyph_phone3/jelly_fish_p3.json", phone3Only = true),
        GlyphAnimationEntry("spotify_notification", "Spotify notification", "glyph_phone3/spotify_p3.json", "Notifications", phone3Only = true),
        GlyphAnimationEntry("ronaldo_siu_p3", "Ronaldo SIU", "glyph_phone3/ronaldo_siu_p3.json", phone3Only = true),
        GlyphAnimationEntry("twitch_notification", "Twitch notification", "glyph_phone3/twitch_p3.json", "Notifications", phone3Only = true),
        GlyphAnimationEntry("thor_mjolnir_p3", "Thor Mjolnir", "glyph_phone3/thor_mjolnir_p3.json", phone3Only = true),
        GlyphAnimationEntry("threads_notification", "Threads notification", "glyph_phone3/threads_p3.json", "Notifications", phone3Only = true),
        GlyphAnimationEntry("tiktok_notification", "TikTok notification", "glyph_phone3/tiktok_p3.json", "Notifications", phone3Only = true),
        GlyphAnimationEntry("linkedin_notification", "LinkedIn notification", "glyph_phone3/linkedin_p3.json", "Notifications", phone3Only = true),
        GlyphAnimationEntry("superman_s_p3", "Superman S", "glyph_phone3/superman_s_p3.json", phone3Only = true),
        GlyphAnimationEntry("deadpool_logo_p3", "Deadpool Logo", "glyph_phone3/deadpool_logo_p3.json", phone3Only = true),
        GlyphAnimationEntry("teams_notification", "Teams notification", "glyph_phone3/teams_animated_p3.json", "Notifications", phone3Only = true),
        GlyphAnimationEntry("water_reminder_trigger", "Water reminder", "glyph_phone3/water_bottle_p3.json", "Triggers", phone3Only = true),
        GlyphAnimationEntry("google_chrome_1_p3", "Google Chrome II", "glyph_phone3/google_chrome_1_p3.json", phone3Only = true),
        GlyphAnimationEntry("google_chrome_p3", "Google Chrome", "glyph_phone3/google_chrome_p3.json", phone3Only = true),
        GlyphAnimationEntry("google_maps_p3", "Google Maps", "glyph_phone3/google_maps_p3.json", phone3Only = true),
        GlyphAnimationEntry("steam_flip_p3", "Steam Flip", "glyph_phone3/steam_flip_p3.json", phone3Only = true),
        GlyphAnimationEntry("redhat_linux_logo_p3", "Red Hat Linux", "glyph_phone3/redhat_linux_logo_p3.json", phone3Only = true),
        GlyphAnimationEntry("archlinux_logo_btw_p3", "Arch Linux", "glyph_phone3/archlinux_logo_btw_p3.json", phone3Only = true),
        GlyphAnimationEntry("debian_linux_logo_p3", "Debian Linux", "glyph_phone3/debian_linux_logo_p3.json", phone3Only = true),
        GlyphAnimationEntry("fedora_linux_logo_p3", "Fedora Linux", "glyph_phone3/fedora_linux_logo_p3.json", phone3Only = true),
        GlyphAnimationEntry("hydra_calling_p3", "Hydra Calling", "glyph_phone3/hydra_calling_p3.json", phone3Only = true),
        GlyphAnimationEntry("onepiece_p3", "One Piece II", "glyph_phone3/onepiece_p3.json", phone3Only = true),
        GlyphAnimationEntry("one_piece_p3", "One Piece", "glyph_phone3/one_piece_p3.json", phone3Only = true),
        GlyphAnimationEntry("snapchat_notification", "Snapchat notification", "glyph_phone3/snapchat_p3.json", "Notifications", phone3Only = true),
        GlyphAnimationEntry("kung_fu_panda_p3", "Kung Fu Panda", "glyph_phone3/kung_fu_panda_p3.json", phone3Only = true),
        GlyphAnimationEntry("halflife_p3", "HalfLife", "glyph_phone3/halflife_p3.json", phone3Only = true),
        GlyphAnimationEntry("circle_loop_p3", "Circle Loop", "glyph_phone3/circle_loop_p3.json", phone3Only = true),
        GlyphAnimationEntry("vroum_salto_p3", "Vroum Salto", "glyph_phone3/vroum_salto_p3.json", phone3Only = true),
        GlyphAnimationEntry("radar_scanner_p3", "Radar Scanner", "glyph_phone3/radar_scanner_p3.json", phone3Only = true),
        GlyphAnimationEntry("matrix_left_p3", "Matrix Left", "glyph_phone3/matrix_left_p3.json", phone3Only = true),
        GlyphAnimationEntry("fish_p3", "Fish", "glyph_phone3/fish_p3.json", phone3Only = true),
        GlyphAnimationEntry("playstation_p3", "PlayStation", "glyph_phone3/playstation_p3.json", phone3Only = true),
        GlyphAnimationEntry("jack_skellington_p3", "Jack Skellington", "glyph_phone3/jack_skellington_p3.json", phone3Only = true),
        GlyphAnimationEntry("ball_p3", "Ball", "glyph_phone3/ball_p3.json", phone3Only = true),
        GlyphAnimationEntry("fidget_toy_p3", "Fidget Toy", "glyph_phone3/fidget_toy_p3.json", phone3Only = true),
        GlyphAnimationEntry("nano_cat_lil_meow_p3", "Nano Cat Lil Meow", "glyph_phone3/nano_cat_lil_meow_p3.json", phone3Only = true),
        GlyphAnimationEntry("bouncy_ball_p3", "Bouncy Ball", "glyph_phone3/bouncy_ball_p3.json", phone3Only = true),
        GlyphAnimationEntry("abstract_p3", "Abstract", "glyph_phone3/abstract_p3.json", phone3Only = true),
        GlyphAnimationEntry("monster_energy_p3", "Monster Energy", "glyph_phone3/monster_energy_p3.json", phone3Only = true),
        GlyphAnimationEntry("cici_p3", "Cici", "glyph_phone3/cici_p3.json", phone3Only = true),
        GlyphAnimationEntry("tamagotchi_p3", "Tamagotchi", "glyph_phone3/tamagotchi_p3.json", phone3Only = true),
        GlyphAnimationEntry("the_atomic_level_p3", "The Atomic Level", "glyph_phone3/the_atomic_level_p3.json", phone3Only = true),
        GlyphAnimationEntry("bat_p3", "Bat", "glyph_phone3/bat_p3.json", phone3Only = true),
        GlyphAnimationEntry("orca_ii_p3", "Orca II", "glyph_phone3/orca_ii_p3.json", phone3Only = true),
        GlyphAnimationEntry("snake_simple_p3", "Snake simple", "glyph_phone3/snake_simple_p3.json", phone3Only = true),
        GlyphAnimationEntry("steam_2_p3", "Steam II", "glyph_phone3/steam_2_p3.json", phone3Only = true),
        GlyphAnimationEntry("glitchy_bolt_p3", "Glitchy Bolt", "glyph_phone3/glitchy_bolt_p3.json", phone3Only = true),
        GlyphAnimationEntry("punisher_p3", "Punisher", "glyph_phone3/punisher_p3.json", phone3Only = true),
        GlyphAnimationEntry("mortal_kombat_p3", "Mortal Kombat", "glyph_phone3/mortal_kombat_p3.json", phone3Only = true),
        GlyphAnimationEntry("owl_p3", "Owl", "glyph_phone3/owl_p3.json", phone3Only = true),
        GlyphAnimationEntry("playstation_frame_p3", "PlayStation Frame", "glyph_phone3/playstation_frame_p3.json", phone3Only = true),
        GlyphAnimationEntry("stirring_boba_p3", "Stirring Boba", "glyph_phone3/stirring_boba_p3.json", phone3Only = true),
        GlyphAnimationEntry("ben_10_omnitrix_p3", "Ben 10 Omnitrix", "glyph_phone3/ben_10_omnitrix_p3.json", phone3Only = true),
        GlyphAnimationEntry("batman_ii_p3", "Batman II", "glyph_phone3/batman_ii_p3.json", phone3Only = true),
        GlyphAnimationEntry("batman_p3", "Batman", "glyph_phone3/batman_p3.json", phone3Only = true),
        GlyphAnimationEntry("mr_p3", "Mr", "glyph_phone3/mr_p3.json", phone3Only = true),
        GlyphAnimationEntry("mercedes_logo_p3", "Mercedes Logo", "glyph_phone3/mercedes_logo_p3.json", phone3Only = true),
        GlyphAnimationEntry("plasma_ball_p3", "Plasma Ball", "glyph_phone3/plasma_ball_p3.json", phone3Only = true),
        GlyphAnimationEntry("plasma_ring_p3", "Plasma Ring", "glyph_phone3/plasma_ring_p3.json", phone3Only = true),
        GlyphAnimationEntry("zigarette_p3", "Zigarette", "glyph_phone3/zigarette_p3.json", phone3Only = true),
        GlyphAnimationEntry("gecko_p3", "Gecko", "glyph_phone3/gecko_p3.json", phone3Only = true),
        GlyphAnimationEntry("avengers_p3", "Avengers", "glyph_phone3/avengers_p3.json", phone3Only = true),
        GlyphAnimationEntry("captain_america_p3", "Captain America", "glyph_phone3/captain_america_p3.json", phone3Only = true),
        GlyphAnimationEntry("axolotl_sitting_p3", "Axolotl Sitting", "glyph_phone3/axolotl_sitting_p3.json", phone3Only = true),
        GlyphAnimationEntry("twitter_x_p3", "Twitter X", "glyph_phone3/twitter_x_p3.json", phone3Only = true),
        GlyphAnimationEntry("crab_p3", "Crab", "glyph_phone3/crab_p3.json", phone3Only = true),
        GlyphAnimationEntry("chatgpt_p3", "ChatGPT", "glyph_phone3/chatgpt_p3.json", phone3Only = true),
        GlyphAnimationEntry("metroid_p3", "Metroid", "glyph_phone3/metroid_p3.json", phone3Only = true),
        GlyphAnimationEntry("omnitrix_p3", "Omnitrix", "glyph_phone3/omnitrix_p3.json", phone3Only = true),
        GlyphAnimationEntry("omnitrix_ii_p3", "Omnitrix II", "glyph_phone3/omnitrix_ii_p3.json", phone3Only = true),
        GlyphAnimationEntry("autobot_p3", "Autobot", "glyph_phone3/autobot_p3.json", phone3Only = true),
        GlyphAnimationEntry("deadpool_p3", "Deadpool", "glyph_phone3/deadpool_p3.json", phone3Only = true),
        GlyphAnimationEntry("iron_man_p3", "Iron Man", "glyph_phone3/iron_man_p3.json", phone3Only = true),
        GlyphAnimationEntry("ringing_phone_p3", "Ringing Phone", "glyph_phone3/ringing_phone_p3.json", phone3Only = true),
        GlyphAnimationEntry("venom_p3", "Venom", "glyph_phone3/venom_p3.json", phone3Only = true),
        GlyphAnimationEntry("monster_energy_ii_p3", "Monster Energy II", "glyph_phone3/monster_energy_ii_p3.json", phone3Only = true),
        GlyphAnimationEntry("fast_charge_p3", "Fast Charge", "glyph_phone3/fast_charge_p3.json", phone3Only = true),
        GlyphAnimationEntry("yin_yang_twins_p3", "Yin Yang Twins", "glyph_phone3/yin_yang_twins_p3.json", phone3Only = true),
        GlyphAnimationEntry("grok_xai_pop_up_p3", "Grok xAI Pop-up", "glyph_phone3/grok_xai_pop_up_p3.json", phone3Only = true),
        GlyphAnimationEntry("halloween_bat_3_p3", "Halloween Bat 3", "glyph_phone3/halloween_bat_3_p3.json", phone3Only = true),
        GlyphAnimationEntry("heartbeat_v2_p3", "Heartbeat V2", "glyph_phone3/heartbeat_v2_p3.json", phone3Only = true),
        GlyphAnimationEntry("outgoing_call_p3", "Outgoing Call", "glyph_phone3/outgoing_call_p3.json", phone3Only = true),
        GlyphAnimationEntry("outgoing_call_ii_p3", "Outgoing Call II", "glyph_phone3/outgoing_call_ii_p3.json", phone3Only = true),
        GlyphAnimationEntry("edgerunners_2_call_p3", "Edgerunners 2 Call", "glyph_phone3/edgerunners_2_call_p3.json", phone3Only = true),
        GlyphAnimationEntry("incoming_call_p3", "Incoming Call", "glyph_phone3/incoming_call_p3.json", phone3Only = true),
        GlyphAnimationEntry("missed_call_p3", "Missed Call", "glyph_phone3/missed_call_p3.json", phone3Only = true),
        GlyphAnimationEntry("battery_style_4v_p3", "Battery Style 4V", "glyph_phone3/battery_style_4v_p3.json", phone3Only = true),
        GlyphAnimationEntry("arc_reactor_p3", "Arc Reactor", "glyph_phone3/arc_reactor_p3.json", phone3Only = true),
        GlyphAnimationEntry("arc_reactor_on_p3", "Arc Reactor On", "glyph_phone3/arc_reactor_on_p3.json", phone3Only = true),
        GlyphAnimationEntry("ikea_alien_p3", "IKEA Alien", "glyph_phone3/ikea_alien_p3.json", phone3Only = true),
        GlyphAnimationEntry("book_p3", "Book", "glyph_phone3/book_p3.json", phone3Only = true),
        GlyphAnimationEntry("take_your_pills_p3", "Take Your Pills", "glyph_phone3/take_your_pills_p3.json", phone3Only = true),
        GlyphAnimationEntry("empty_bowl_p3", "Empty Bowl", "glyph_phone3/empty_bowl_p3.json", phone3Only = true),
        GlyphAnimationEntry("medic_emblem_p3", "Medic Emblem", "glyph_phone3/medic_emblem_p3.json", phone3Only = true),
        GlyphAnimationEntry("duck_ii_p3", "Duck II", "glyph_phone3/duck_ii_p3.json", phone3Only = true),
        GlyphAnimationEntry("netflix", "Netflix", "glyph/netflix.json"),
        GlyphAnimationEntry("deadpool_4a", "Deadpool 4a", "glyph/deadpool_4a.json"),
        GlyphAnimationEntry("the_batman", "The Batman", "glyph/the_batman.json"),
    )

    private val entriesById by lazy(LazyThreadSafetyMode.PUBLICATION) { entries.associateBy { it.id } }

    fun find(id: String): GlyphAnimationEntry? = entriesById[id]

    /**
     * Parsed bundled animations, so thumbnails, previews and the AOD service don't re-read and
     * re-parse the same JSON asset. Bounded because long animations hold many 169-pixel frames.
     * Frames are treated as immutable everywhere, so sharing instances is safe.
     */
    private val animationCache = LruCache<String, GlyphAnimation>(ANIMATION_CACHE_SIZE)

    /** Static thumbnails are tiny, so every bundled preview is kept once computed. */
    private val previewCache = ConcurrentHashMap<String, Preview>()

    /**
     * Phone (3) file for [entry], or null when it has none (a 4a Pro-only design). For a slot with
     * several variants the chosen one is used (the first when none is chosen or the choice is stale).
     */
    fun phone3Asset(entry: GlyphAnimationEntry, variantKey: String? = null): String? {
        val set = PHONE3_VARIANT_SETS[entry.id]
        if (set != null) return (set.firstOrNull { it.key == variantKey } ?: set.first()).assetPath
        return if (entry.phone3Only) entry.assetPath else PHONE3_VARIANTS[entry.id]
    }

    /** The animations a notification/trigger slot can use on that phone; empty or one item = no choice. */
    fun variants(id: String, phone3: Boolean): List<GlyphVariant> =
        (if (phone3) PHONE3_VARIANT_SETS else PHONE4A_VARIANT_SETS)[id].orEmpty()

    /** Variant key actually in effect for [id] (the stored choice, else the first). */
    fun selectedVariantKey(store: PatternStore, id: String, phone3: Boolean): String? {
        val set = variants(id, phone3).ifEmpty { return null }
        val stored = store.variantKey(id)
        return (set.firstOrNull { it.key == stored } ?: set.first()).key
    }

    /** Call after the chosen variant changed so thumbnails are recomputed. */
    fun invalidatePreview(id: String) {
        previewCache.remove(id)
    }

    /**
     * Several Phone (4a) Pro animations for one notification/trigger slot (files in assets/glyph);
     * same rules as [PHONE3_VARIANT_SETS]. Empty until a slot has a second 4a Pro file.
     */
    private val PHONE4A_VARIANT_SETS: Map<String, List<GlyphVariant>> = emptyMap()

    /**
     * Several Phone (3) animations for one notification/trigger slot; the user picks exactly one.
     * The first item is the default. Each file lives in assets/glyph_phone3.
     */
    private val PHONE3_VARIANT_SETS: Map<String, List<GlyphVariant>> = mapOf(
        "whatsapp_notification" to listOf(
            GlyphVariant("animated", "Animated", "glyph_phone3/whatsapp_notification.json"),
            GlyphVariant("static", "Static", "glyph_phone3/whatsapp_p3.json"),
        ),
        "discord_notification" to listOf(
            GlyphVariant("spinner", "Spinner", "glyph_phone3/discord_notification.json"),
            GlyphVariant("logo", "Logo", "glyph_phone3/discord_p3.json"),
        ),
        "messenger_notification" to listOf(
            GlyphVariant("i", "I", "glyph_phone3/messenger_notification.json"),
            GlyphVariant("ii", "II", "glyph_phone3/messenger_p3.json"),
        ),
        "twitch_notification" to listOf(
            GlyphVariant("i", "I", "glyph_phone3/twitch_p3.json"),
            GlyphVariant("ii", "II", "glyph_phone3/twitch_2_p3.json"),
        ),
        "teams_notification" to listOf(
            GlyphVariant("animated", "Animated", "glyph_phone3/teams_animated_p3.json"),
            GlyphVariant("static", "Static", "glyph_phone3/teams_p3.json"),
        ),
        "charging_trigger" to listOf(
            GlyphVariant("i", "Charging", "glyph_phone3/charging_trigger.json"),
            GlyphVariant("phone3", "Charging Phone 3", "glyph_phone3/charging_phone_3_p3.json"),
        ),
    )

    /**
     * The one line between the two phones: a design is available only if it has a file for that
     * phone's matrix. Files never cross over; a 4a Pro animation is never shown on a Phone (3)
     * and the other way round. Designs with no animation file (pixel editor, custom animation)
     * are generated for either matrix.
     */
    fun isAvailable(id: String, phone3: Boolean): Boolean {
        val entry = find(id)
        return when {
            entry == null || entry.assetPath.isEmpty() -> true
            phone3 -> phone3Asset(entry) != null
            else -> !entry.phone3Only
        }
    }

    /**
     * Phone (3) versions of animations that also exist for the 4a Pro (same id, other file), so
     * settings, favourites and schedules carry over. 
     */
    private val PHONE3_VARIANTS = listOf(
        "whatsapp_notification",
        "gmail_notification",
        "instagram_notification",
        "discord_notification",
        "coffee_trigger",
        "charging_trigger",
        "youtube_notification",
        "messenger_notification",
        "facebook_notification",
        "google_notification",
        "gen_rain",
        "gen_ripples",
        "gen_spiral",
        "gen_bouncing_ball",
    "gen_radar",
    "gen_heartbeat",
    "gen_waves",
    "gen_twinkle",
    "gen_snowfall",
    "gen_breathing",
    "gen_pulse_ring",
    "gen_scanline",
    "gen_equalizer",
    "gen_plasma_flow",
    "gen_fireworks",
    "gen_orbit",
    "gen_checker",
    "gen_digital_rain",
    "gen_lightning",
    "gen_dot_loader",
    "gen_clock",
    "gen_fire",
    "gen_diagonal_wipe",
    "gen_tunnel",
    "gen_pinwheel",
    "gen_eye",
    "gen_diamonds",
    "gen_comet",
    "gen_spinner",
    "gen_bubbles",
    ).associateWith { "glyph_phone3/$it.json" }

    fun load(context: Context, id: String): GlyphAnimation {
        val phone3 = GlyphDevice.isPhone3(PatternStore(context.applicationContext))
        if (id == "custom_animation") {
            // User-imported and replaceable at any time, so never cached.
            val json = PatternStore(context.applicationContext).customAnimationJson
                ?: throw IllegalArgumentException("No custom Glyph animation has been imported")
            return GlyphAnimationJson.parseFor(json, phone3)
        }
        require(isAvailable(id, phone3)) { "$id has no file for this phone's Glyph Matrix" }
        val entry = find(id) ?: throw IllegalArgumentException("Unknown Glyph animation: $id")
        val chosen = PatternStore(context.applicationContext).variantKey(id)
        val phone3Path = if (phone3) phone3Asset(entry, chosen) else null
        val path = phone3Path ?: PHONE4A_VARIANT_SETS[id]?.let { set ->
            (set.firstOrNull { it.key == chosen } ?: set.first()).assetPath
        } ?: entry.assetPath
        animationCache.get(path)?.let { return it }
        return loadBundled(context, id, path, phone3Path != null).also { animationCache.put(path, it) }
    }

    private fun loadBundled(context: Context, id: String, path: String, phone3: Boolean): GlyphAnimation {
        val json = context.assets.open(path).bufferedReader().use { it.readText() }
        val animation = GlyphAnimationJson.parseFor(json, phone3)
        // The tweaks below are written for the 13×13 4a Pro frames.
        if (phone3) return animation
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

    /** What a library card needs: a static thumbnail and the frame count, without all frames. */
    class Preview(val pattern: PixelPattern, val frameCount: Int)

    fun previewPattern(context: Context, id: String): PixelPattern = preview(context, id).pattern

    /** Already-computed preview, or null; never touches disk (safe on the main thread). */
    fun cachedPreview(id: String): Preview? = previewCache[id]

    /** Fills the preview cache for every design this phone can show, so thumbnails are ready before the Glyph tab opens. Call off the main thread. */
    fun warmPreviews(context: Context) {
        val phone3 = GlyphDevice.isPhone3(PatternStore(context.applicationContext))
        GlyphPatterns.selectableEntries(phone3).forEach { entry ->
            if (find(entry.id) != null) runCatching { preview(context, entry.id) }
        }
    }

    fun preview(context: Context, id: String): Preview {
        if (id == "custom_animation") return computePreview(context, id)
        previewCache[id]?.let { return it }
        return computePreview(context, id).also { previewCache[id] = it }
    }

    private fun computePreview(context: Context, id: String): Preview {
        val animation = load(context, id)
        val frame = animation.representativeFrame(PREVIEW_THRESHOLD)
        return Preview(
            pattern = PixelPattern.fromPixels { x, y -> frame.brightnessAt(x, y) >= PREVIEW_THRESHOLD },
            frameCount = animation.frames.size,
        )
    }

    private const val PREVIEW_THRESHOLD = 24
    private const val ANIMATION_CACHE_SIZE = 24
}
