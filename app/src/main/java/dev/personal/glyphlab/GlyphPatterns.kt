package dev.personal.glyphlab

import android.content.Context
import kotlin.math.roundToInt

object GlyphPatterns {
    data class Entry(val id: String, val title: String, val category: String)

    // Shared by the basic "cloud" shape and the three weather icons that sit a mark below it.
    // Smaller and scalloped at the top with a flatter base, rather than a big blobby disk that
    // swallows the whole grid and leaves no room for rain/snow/bolt marks underneath.
    private fun cloud(x: Int, y: Int): Boolean =
        (x - 4) * (x - 4) + (y - 5) * (y - 5) <= 5 ||
            (x - 7) * (x - 7) + (y - 3) * (y - 3) <= 6 ||
            (x - 9) * (x - 9) + (y - 5) * (y - 5) <= 5 ||
            (y in 5..6 && x in 3..10)

    val entries = listOf(
        // Basic shapes
        Entry("x", "Cross", "Basic shapes"),
        Entry("heart", "Heart", "Basic shapes"),
        Entry("smile", "Smiley", "Basic shapes"),
        Entry("diamond", "Diamond", "Basic shapes"),
        Entry("border", "Outline", "Basic shapes"),
        Entry("arrow", "Up arrow", "Basic shapes"),
        Entry("checker", "Checkerboard", "Basic shapes"),
        Entry("star", "Star", "Basic shapes"),
        Entry("moon", "Crescent moon", "Basic shapes"),
        Entry("note", "Music note", "Basic shapes"),
        Entry("play", "Play button", "Basic shapes"),
        Entry("wave", "Wave", "Basic shapes"),
        Entry("bolt", "Lightning bolt", "Basic shapes"),
        Entry("square", "Square", "Basic shapes"),
        Entry("triangle", "Triangle", "Basic shapes"),
        Entry("triangle_down", "Triangle (down)", "Basic shapes"),
        Entry("infinity", "Infinity", "Basic shapes"),
        Entry("envelope", "Envelope", "Basic shapes"),
        Entry("flag", "Flag", "Basic shapes"),
        Entry("cloud", "Cloud", "Basic shapes"),
        Entry("key", "Key", "Basic shapes"),

        // Live & dynamic
        Entry("battery", "Battery level", "Live & dynamic"),
        Entry("volume", "Volume level", "Live & dynamic"),
        Entry("day_progress", "Day progress", "Live & dynamic"),

        // Superheroes
        Entry("batman", "Batman", "Superheroes"),
        Entry("spiderman", "Spider-Man", "Superheroes"),
        Entry("ironman", "Iron Man", "Superheroes"),
        Entry("superman", "Superman", "Superheroes"),
        Entry("captain_america", "Captain America", "Superheroes"),
        Entry("flash", "The Flash", "Superheroes"),
        Entry("thor", "Thor", "Superheroes"),
        Entry("spiderman_mask", "Spider-Man mask", "Superheroes"),
        Entry("batman_cowl", "Batman cowl", "Superheroes"),
        Entry("hulk_face", "Hulk face", "Superheroes"),
        Entry("venom_face", "Venom face", "Superheroes"),
        Entry("black_panther_mask", "Black Panther mask", "Superheroes"),
        Entry("deadpool_mask", "Deadpool mask", "Superheroes"),
        Entry("wolverine_claws", "Wolverine claws", "Superheroes"),
        Entry("xmen", "X-Men", "Superheroes"),
        Entry("avengers", "Avengers", "Superheroes"),

        // Festivals & religion
        Entry("chhath", "Chhath", "Festivals & religion"),
        Entry("lotus", "Lotus", "Festivals & religion"),
        Entry("swastika", "Swastika", "Festivals & religion"),
        Entry("latin_cross", "Cross", "Festivals & religion"),
        Entry("dharma_wheel", "Dharma wheel", "Festivals & religion"),

        // Weather
        Entry("weather_sun", "Sunny", "Weather"),
        Entry("weather_rain", "Rain", "Weather"),
        Entry("weather_snow", "Snow", "Weather"),
        Entry("weather_storm", "Storm", "Weather"),

        // Brands & games
        Entry("pokeball", "Pokeball", "Brands & games"),
        Entry("android_head", "Android", "Brands & games"),

        // Mood faces
        Entry("face_angry", "Angry face", "Mood faces"),
        Entry("face_sad", "Sad face", "Mood faces"),
        Entry("face_wink", "Wink face", "Mood faces"),
        Entry("face_crying", "Crying face", "Mood faces"),
        Entry("face_cool", "Cool face", "Mood faces"),

        Entry("custom", "Custom pattern", "Custom"),
    )

    fun build(id: String, context: Context? = null): PixelPattern = when (id) {
        "battery" -> context?.let(DynamicGlyphPatterns::battery) ?: PixelPattern.blank()
        "x" -> PixelPattern.fromPixels { x, y -> x == y || x + y == 12 }
        "heart" -> {
            val rows = listOf(
                ".............", "...###.###...", "..#########..",
                ".###########.", ".###########.", ".###########.",
                "..#########..", "...#######...", "....#####....",
                ".....###.....", "......#......", ".............", "............."
            )
            PixelPattern.fromPixels { x, y -> rows[y][x] == '#' }
        }
        "smile" -> {
            val ring = PixelPattern.circleOutline(6, 6, 5)
            PixelPattern.fromPixels { x, y ->
                (x to y) in ring || (y == 4 && (x == 4 || x == 8)) ||
                    (y == 8 && x in 4..8) || (y == 7 && (x == 3 || x == 9))
            }
        }
        "diamond" -> PixelPattern.fromPixels { x, y -> kotlin.math.abs(x - 6) + kotlin.math.abs(y - 6) == 6 }
        "border" -> PixelPattern.fromPixels { x, y -> x == 0 || y == 0 || x == 12 || y == 12 }
        "arrow" -> PixelPattern.fromPixels { x, y ->
            (y <= 6 && kotlin.math.abs(x - 6) == y) || (x == 6 && y in 4..12)
        }
        "checker" -> PixelPattern.fromPixels { x, y -> (x + y) % 2 == 0 }
        "star" -> PixelPattern.fromPixels { x, y ->
            val dx = x - 6
            val dy = y - 6
            (dx == 0 && kotlin.math.abs(dy) <= 6) || (dy == 0 && kotlin.math.abs(dx) <= 6) ||
                (kotlin.math.abs(dx) == kotlin.math.abs(dy) && kotlin.math.abs(dx) in 1..2)
        }
        "moon" -> PixelPattern.fromPixels { x, y ->
            val big = (x - 5) * (x - 5) + (y - 6) * (y - 6) <= 30
            val cut = (x - 8) * (x - 8) + (y - 6) * (y - 6) <= 20
            big && !cut
        }
        "note" -> PixelPattern.fromPixels { x, y ->
            (x == 8 && y in 2..9) ||
                ((x - 5) * (x - 5) + (y - 10) * (y - 10) <= 4) ||
                (y in 2..4 && x - 8 == y - 2)
        }
        "play" -> PixelPattern.fromPixels { x, y ->
            x in 4..9 && kotlin.math.abs(y - 6).toDouble() <= (9 - x) * 0.8
        }
        "wave" -> {
            fun waveY(x: Int) = kotlin.math.round(6 + 4 * kotlin.math.sin(2 * kotlin.math.PI * x / 12.0)).toInt()
            // Fills both columns across the step between them, so a steep slope can't leave a gap.
            val pixels = mutableSetOf<Pair<Int, Int>>()
            for (x in 0 until PixelPattern.SIDE - 1) {
                val y0 = waveY(x)
                val y1 = waveY(x + 1)
                for (y in kotlin.math.min(y0, y1)..kotlin.math.max(y0, y1)) {
                    pixels += x to y
                    pixels += (x + 1) to y
                }
            }
            PixelPattern.fromPixels { x, y -> (x to y) in pixels }
        }
        "bolt" -> PixelPattern.fromPixels { x, y ->
            val zigzag = setOf(
                7 to 1, 6 to 2, 7 to 2, 5 to 3, 6 to 3, 7 to 3,
                4 to 4, 5 to 4, 6 to 4, 7 to 4, 8 to 4,
                6 to 5, 7 to 5, 8 to 5, 7 to 6, 8 to 6, 8 to 7, 7 to 8, 6 to 9, 5 to 10,
            )
            (x to y) in zigzag
        }
        "square" -> PixelPattern.fromPixels { x, y ->
            x in 2..10 && y in 2..10 && (x == 2 || x == 10 || y == 2 || y == 10)
        }
        "triangle" -> PixelPattern.fromPixels { x, y ->
            y in 2..10 && kotlin.math.abs(x - 6).toDouble() <= (y - 2) * 0.625
        }
        "triangle_down" -> PixelPattern.fromPixels { x, y ->
            y in 2..10 && kotlin.math.abs(x - 6).toDouble() <= (10 - y) * 0.625
        }
        "infinity" -> {
            val rings = PixelPattern.circleOutline(4, 6, 3) + PixelPattern.circleOutline(9, 6, 3)
            PixelPattern.fromPixels { x, y -> (x to y) in rings }
        }
        "envelope" -> PixelPattern.fromPixels { x, y ->
            (x in 1..11 && (y == 3 || y == 9)) || (y in 3..9 && (x == 1 || x == 11)) ||
                (y - 3 == kotlin.math.abs(x - 6) && y <= 6)
        }
        "flag" -> PixelPattern.fromPixels { x, y ->
            (x == 3 && y in 2..11) ||
                (x in 3..9 && y in 2..6 && kotlin.math.abs(y - 4).toDouble() <= (9 - x) * 0.5)
        }
        "cloud" -> PixelPattern.fromPixels { x, y -> cloud(x, y) }
        "key" -> PixelPattern.fromPixels { x, y ->
            (x - 3) * (x - 3) + (y - 3) * (y - 3) <= 5 ||
                (x in 3..10 && x - y == 0) ||
                // Teeth, each touching the diagonal shaft so they don't float as stray pixels.
                (x == 9 && (y == 9 || y == 10)) || (x == 8 && y == 10)
        }
        "volume" -> context?.let(DynamicGlyphPatterns::volume) ?: PixelPattern.blank()
        "day_progress" -> DynamicGlyphPatterns.dayProgress()
        "batman" -> {
            // A winged-bat silhouette: wide wingspan, ear notches, and two splayed points at
            // the bottom instead of one - a single point reads as a heart, not a bat.
            val rows = listOf(
                "....#...#....", "...###.###...", "..#########..",
                ".###########.", "#############", "#############",
                ".###########.", "..#########..", "...##...##...",
                "....#...#....", ".............", ".............", "............."
            )
            PixelPattern.fromPixels { x, y -> rows[y][x] == '#' }
        }
        "spiderman" -> {
            // Round body plus eight splayed legs - an original geometric spider shape, not a
            // trace of the trademarked emblem.
            val pixels = mutableSetOf<Pair<Int, Int>>()
            for (dx in -1..1) for (dy in -1..1) pixels += (6 + dx) to (6 + dy)
            for (i in 0 until 8) {
                val angle = Math.toRadians(22.5 + i * 45.0)
                for (step in 2..6) {
                    pixels += (6 + kotlin.math.cos(angle) * step).roundToInt() to
                        (6 + kotlin.math.sin(angle) * step).roundToInt()
                }
            }
            PixelPattern.fromPixels { x, y -> (x to y) in pixels }
        }
        "ironman" -> {
            // An arc-reactor read: outer casing ring, glowing core - not Stark Industries' art.
            val casing = PixelPattern.circleOutline(6, 6, 5)
            PixelPattern.fromPixels { x, y ->
                (x to y) in casing || (x - 6) * (x - 6) + (y - 6) * (y - 6) <= 4
            }
        }
        "superman" -> {
            // A diamond shield with a simple blocky S inside - an original mark, not the crest.
            // Each down-stroke is 2 rows, not 1, so the zigzag actually reads instead of
            // vanishing into single stray dots next to the diamond's own edge.
            val sMarks = setOf(
                4 to 2, 5 to 2, 6 to 2, 7 to 2, 8 to 2,
                4 to 3, 4 to 4,
                4 to 5, 5 to 5, 6 to 5, 7 to 5, 8 to 5,
                8 to 6, 8 to 7,
                4 to 8, 5 to 8, 6 to 8, 7 to 8, 8 to 8,
            )
            PixelPattern.fromPixels { x, y ->
                kotlin.math.abs(x - 6) + kotlin.math.abs(y - 6) == 6 || (x to y) in sMarks
            }
        }
        "captain_america" -> {
            // Concentric rings with a center mark - a generic "shield target", not the star-and-A.
            val rings = PixelPattern.circleOutline(6, 6, 6) + PixelPattern.circleOutline(6, 6, 4) +
                PixelPattern.circleOutline(6, 6, 2)
            PixelPattern.fromPixels { x, y ->
                (x to y) in rings || (x == 6 && y == 6) ||
                    (x == 6 && (y == 5 || y == 7)) || (y == 6 && (x == 5 || x == 7))
            }
        }
        "flash" -> {
            val ring = PixelPattern.circleOutline(6, 6, 5)
            val zigzag = setOf(
                7 to 1, 6 to 2, 7 to 2, 5 to 3, 6 to 3, 7 to 3,
                4 to 4, 5 to 4, 6 to 4, 7 to 4, 8 to 4,
                6 to 5, 7 to 5, 8 to 5, 7 to 6, 8 to 6, 8 to 7, 7 to 8, 6 to 9, 5 to 10,
            )
            PixelPattern.fromPixels { x, y -> (x to y) in ring || (x to y) in zigzag }
        }
        "thor" -> PixelPattern.fromPixels { x, y ->
            // A square, chunky head reads as a hammer; a wide flat bar just reads as a sign.
            (y in 2..6 && x in 4..8) || (x == 6 && y in 7..11) || (y == 11 && x in 5..7)
        }
        "spiderman_mask" -> {
            // Round mask with a web line down the middle and two eyes pushed out to the sides -
            // no horizontal web bar, since that was swallowing the eyes sitting right on top of it.
            val ring = PixelPattern.circleOutline(6, 6, 5)
            PixelPattern.fromPixels { x, y ->
                val dx = x - 6
                val dy = y - 6
                (x to y) in ring ||
                    (dx == 0 && kotlin.math.abs(dy) <= 3) ||
                    (kotlin.math.abs(dx) == kotlin.math.abs(dy) && kotlin.math.abs(dx) <= 2) ||
                    kotlin.math.abs(x - 3) + kotlin.math.abs(y - 6) <= 1 ||
                    kotlin.math.abs(x - 9) + kotlin.math.abs(y - 6) <= 1
            }
        }
        "batman_cowl" -> {
            // A cowl silhouette with the eyes carved out as unlit notches - that's how a single
            // -color LED shows "eyes" on a mask: a gap in the shape, not a second color. Ends in
            // a flat chin rather than tapering to a point, which reads as a heart tip instead.
            val rows = listOf(
                "....#...#....", "...###.###...", "..#########..",
                ".###########.", "###..###..###", ".###########.",
                "..#########..", "...#######...", "....#####....",
                "....#####....", ".............", ".............", "............."
            )
            PixelPattern.fromPixels { x, y -> rows[y][x] == '#' }
        }
        "hulk_face" -> {
            // Fewer internal lines than before - a thick brow, two small eyes, one mouth line,
            // not a grid of bars that reads as a barcode instead of a face.
            val brow = setOf(3 to 4, 4 to 5, 9 to 4, 8 to 5)
            val eyes = setOf(4 to 7, 8 to 7)
            PixelPattern.fromPixels { x, y ->
                (x in 2..10 && y in 2..10 && (x == 2 || x == 10 || y == 2 || y == 10)) ||
                    (x to y) in brow || (x to y) in eyes || (y == 9 && x in 4..8)
            }
        }
        "venom_face" -> {
            val ring = PixelPattern.circleOutline(6, 6, 5)
            val grin = setOf(3 to 9, 4 to 8, 5 to 9, 6 to 8, 7 to 9, 8 to 8, 9 to 9)
            PixelPattern.fromPixels { x, y ->
                (x to y) in ring ||
                    kotlin.math.abs(x - 4) + kotlin.math.abs(y - 5) <= 2 ||
                    kotlin.math.abs(x - 8) + kotlin.math.abs(y - 5) <= 2 ||
                    (x to y) in grin
            }
        }
        "black_panther_mask" -> {
            // Same carved-eye cowl technique as Batman's, but with narrower, closer-set ears,
            // and the same flat-chin fix so it doesn't taper into a heart shape.
            val rows = listOf(
                "....##.##....", "...#######...", "..#########..",
                ".###########.", "###..###..###", ".###########.",
                "..#########..", "...#######...", "....#####....",
                "....#####....", ".............", ".............", "............."
            )
            PixelPattern.fromPixels { x, y -> rows[y][x] == '#' }
        }
        "deadpool_mask" -> {
            // Round mask with big expressive eyes and a dashed center seam.
            val ring = PixelPattern.circleOutline(6, 6, 5)
            PixelPattern.fromPixels { x, y ->
                (x to y) in ring ||
                    kotlin.math.abs(x - 4) + kotlin.math.abs(y - 6) <= 2 ||
                    kotlin.math.abs(x - 8) + kotlin.math.abs(y - 6) <= 2 ||
                    (x == 6 && y in 2..10 && y % 2 == 0)
            }
        }
        "wolverine_claws" -> PixelPattern.fromPixels { x, y ->
            x in 2..10 && y in 2..10 && (y - x) in setOf(-3, 0, 3)
        }
        "xmen" -> PixelPattern.fromPixels { x, y ->
            kotlin.math.abs(x - y) <= 1 || kotlin.math.abs(x + y - 12) <= 1
        }
        "avengers" -> PixelPattern.fromPixels { x, y ->
            val halfOuter = (y - 2) * 0.55
            val inOuter = y in 2..11 && kotlin.math.abs(x - 6).toDouble() <= halfOuter
            val inInner = y in 2..11 && kotlin.math.abs(x - 6).toDouble() <= halfOuter - 2.2
            val crossbar = y in 7..8 && inOuter
            (inOuter && !inInner) || crossbar
        }
        "chhath" -> {
            // A smaller, properly round sun (not a big ray-studded blob) over the water ripples.
            val sun = PixelPattern.circleOutline(6, 4, 2)
            val rays = setOf(6 to 0, 6 to 1, 2 to 4, 3 to 4, 9 to 4, 10 to 4, 3 to 1, 9 to 1, 3 to 7, 9 to 7)
            PixelPattern.fromPixels { x, y ->
                (x - 6) * (x - 6) + (y - 4) * (y - 4) <= 4 ||
                    (x to y) in sun || (x to y) in rays ||
                    (y == 9 && x % 4 in 0..1) ||
                    (y == 11 && x % 4 in 2..3)
            }
        }
        "lotus" -> {
            // 8 petals at offset angles (never exactly horizontal/vertical, so two opposite
            // petals never line up into one solid bar through the center), starting past a
            // small gap from the center so each petal reads as its own separate mark.
            val pixels = mutableSetOf<Pair<Int, Int>>()
            for (i in 0 until 8) {
                val angle = Math.toRadians(22.5 + i * 45.0)
                for (step in 3..5) {
                    pixels += (6 + kotlin.math.cos(angle) * step).roundToInt() to
                        (6 + kotlin.math.sin(angle) * step).roundToInt()
                }
            }
            PixelPattern.fromPixels { x, y -> (x to y) in pixels || (x - 6) * (x - 6) + (y - 6) * (y - 6) <= 1 }
        }
        "swastika" -> PixelPattern.fromPixels { x, y ->
            (x == 6 && y in 3..9) || (y == 6 && x in 3..9) ||
                (y == 3 && x in 6..8) || (x == 9 && y in 6..8) ||
                (y == 9 && x in 4..6) || (x == 3 && y in 4..6)
        }
        "latin_cross" -> PixelPattern.fromPixels { x, y ->
            (x == 6 && y in 1..11) || (y == 4 && x in 3..9)
        }
        "dharma_wheel" -> {
            val ring = PixelPattern.circleOutline(6, 6, 5)
            val spokes = mutableSetOf<Pair<Int, Int>>()
            for (i in 0 until 8) {
                val angle = Math.toRadians(i * 45.0)
                for (step in 1..5) {
                    spokes += (6 + kotlin.math.cos(angle) * step).roundToInt() to
                        (6 + kotlin.math.sin(angle) * step).roundToInt()
                }
            }
            PixelPattern.fromPixels { x, y ->
                (x to y) in ring || (x to y) in spokes || (x - 6) * (x - 6) + (y - 6) * (y - 6) <= 1
            }
        }
        "weather_sun" -> {
            val ring = PixelPattern.circleOutline(6, 6, 3)
            val rays = mutableSetOf<Pair<Int, Int>>()
            for (i in 0 until 8) {
                val angle = Math.toRadians(i * 45.0)
                for (step in 4..6) {
                    rays += (6 + kotlin.math.cos(angle) * step).roundToInt() to
                        (6 + kotlin.math.sin(angle) * step).roundToInt()
                }
            }
            PixelPattern.fromPixels { x, y -> (x to y) in ring || (x to y) in rays }
        }
        "weather_rain" -> PixelPattern.fromPixels { x, y ->
            cloud(x, y) || setOf(3 to 9, 3 to 10, 6 to 9, 6 to 10, 9 to 9, 9 to 10).contains(x to y)
        }
        "weather_snow" -> {
            val flakes = setOf(3 to 9, 2 to 9, 4 to 9, 3 to 8, 3 to 10, 9 to 9, 8 to 9, 10 to 9, 9 to 8, 9 to 10)
            PixelPattern.fromPixels { x, y -> cloud(x, y) || (x to y) in flakes }
        }
        "weather_storm" -> {
            val bolt = setOf(6 to 7, 5 to 8, 6 to 8, 4 to 9, 5 to 9, 6 to 9, 5 to 10)
            PixelPattern.fromPixels { x, y -> cloud(x, y) || (x to y) in bolt }
        }
        "pokeball" -> {
            val ring = PixelPattern.circleOutline(6, 6, 5)
            val button = PixelPattern.circleOutline(6, 6, 1)
            PixelPattern.fromPixels { x, y -> (x to y) in ring || (x to y) in button || (y == 6 && x in 1..11) }
        }
        "android_head" -> PixelPattern.fromPixels { x, y ->
            // Eyes are carved-out holes, like the cowl masks - adding "on" pixels on top of an
            // already-filled dome does nothing, which is why they never showed up before.
            val eyeHoles = (x == 4 && y == 5) || (x == 8 && y == 5)
            val dome = (x - 6) * (x - 6) + (y - 7) * (y - 7) <= 16 && y <= 7 && !eyeHoles
            val antennas = setOf(4 to 2, 3 to 1, 8 to 2, 9 to 1)
            dome || (x to y) in antennas
        }
        "face_angry" -> {
            val ring = PixelPattern.circleOutline(6, 6, 5)
            val brows = setOf(3 to 4, 4 to 3, 9 to 4, 8 to 3)
            val eyes = setOf(4 to 5, 8 to 5)
            PixelPattern.fromPixels { x, y ->
                (x to y) in ring || (x to y) in brows || (x to y) in eyes || (y == 9 && x in 4..8)
            }
        }
        "face_sad" -> {
            val ring = PixelPattern.circleOutline(6, 6, 5)
            val eyes = setOf(4 to 5, 8 to 5)
            PixelPattern.fromPixels { x, y ->
                (x to y) in ring || (x to y) in eyes ||
                    (y == 7 && x in 4..8) || (y == 8 && (x == 3 || x == 9))
            }
        }
        "face_wink" -> {
            val ring = PixelPattern.circleOutline(6, 6, 5)
            PixelPattern.fromPixels { x, y ->
                (x to y) in ring || (y == 5 && x in 3..5) || (x == 8 && y == 5) ||
                    (y == 8 && x in 4..8) || (y == 7 && (x == 3 || x == 9))
            }
        }
        "face_crying" -> {
            val ring = PixelPattern.circleOutline(6, 6, 5)
            val eyeArcs = setOf(3 to 5, 4 to 4, 5 to 5, 7 to 5, 8 to 4, 9 to 5)
            val tears = setOf(4 to 6, 4 to 7, 4 to 8, 8 to 6, 8 to 7, 8 to 8)
            PixelPattern.fromPixels { x, y ->
                (x to y) in ring || (x to y) in eyeArcs || (x to y) in tears ||
                    (x - 6) * (x - 6) + (y - 9) * (y - 9) <= 2
            }
        }
        "face_cool" -> {
            val ring = PixelPattern.circleOutline(6, 6, 5)
            PixelPattern.fromPixels { x, y ->
                (x to y) in ring || (y in 4..5 && x in 3..9) ||
                    (y == 8 && x in 4..8) || (y == 7 && (x == 3 || x == 9))
            }
        }
        else -> PixelPattern.blank()
    }
}
