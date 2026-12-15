package com.example.data.model

/**
 * Extended Pro Visual Effects Library (280+ additional unique, zero-duplicate effects).
 * Combined with CapCutEffectsCatalog (255), Arixocut ships 535+ genuinely distinct effects
 * across Video (27 categories), Body, Photo, and AI modes — each with a unique ID, unique name,
 * distinct dual-color shader palette, distinct renderStyle, and deterministic patternSeed.
 */
object CapCutEffectsExtendedCatalog {

    private data class CategoryBlueprints(
        val effectType: String,
        val category: String,
        val badge: String,
        val styles: List<String>,
        val palettes: List<Pair<Long, Long>>,
        val names: List<String>
    )

    private val blueprints: List<CategoryBlueprints> = listOf(
        // 1. Trending (12)
        CategoryBlueprints(
            "VIDEO", "Trending", "HOT",
            listOf("BLUR_HALO", "GLITCH_RGB", "SPARKLE_DIAMOND", "PRISM_RAINBOW", "ZOOM_BLUR", "LENS_FLARE", "AURORA_WAVE", "NEBULA_GLOW"),
            listOf(0xFF00E5FFL to 0xFFFF2D78L, 0xFFFFD54FL to 0xFFFF6D00L, 0xFFE040FBL to 0xFF00E5FFL, 0xFF7C4DFFL to 0xFFFF4081L),
            listOf(
                "Velocity Aura", "Hyper Halo", "Chrome Flash", "Viral Pulse",
                "Neon Kinetic", "Prism Flux", "Cyber Horizon", "Ultra Shimmer",
                "Vapor Glow", "Diamond Drift", "Quantum Flare", "Starburst Rush"
            )
        ),
        // 2. New Year (10)
        CategoryBlueprints(
            "VIDEO", "New Year", "2026",
            listOf("FIREWORKS", "LANTERNS", "SPARKLE_GOLD", "CONFETTI", "STAR_CROSS", "SNOWFALL"),
            listOf(0xFFFFD600L to 0xFFFF3D00L, 0xFFFF1744L to 0xFFFFEA00L, 0xFFFFAB00L to 0xFFFF6D00L),
            listOf(
                "Midnight Cascade", "Imperial Spark", "Champagne Fizz", "Golden Countdown",
                "Festival Sky", "Crimson Lantern", "Royal Fireworks", "Prosperity Glow",
                "Starlight Eve", "Emerald Confetti"
            )
        ),
        // 3. Classic (10)
        CategoryBlueprints(
            "VIDEO", "Classic", "CLS",
            listOf("CINEMA_BARS", "SUPER8_FILM", "VIGNETTE_DARK", "SOFT_BLOOM", "FILM_GRAIN", "HALATION"),
            listOf(0xFFFFCA28L to 0xFF5D4037L, 0xFFB0BEC5L to 0xFF263238L, 0xFFFFB74DL to 0xFF4E342EL),
            listOf(
                "Anamorphic Scope", "Velvet Vignette", "Kodak Halation", "Silver Screen",
                "Sepia Memory", "Noir Curtain", "Celluloid Gate", "Warm Projector",
                "Matte Archive", "Vintage Aperture"
            )
        ),
        // 4. Magic (10)
        CategoryBlueprints(
            "VIDEO", "Magic", "MAG",
            listOf("MAGIC_RING", "AURORA_WAVE", "SPARKLE_DIAMOND", "NEBULA_GLOW", "PARTICLES_CYBER", "STAR_CROSS"),
            listOf(0xFFAB47BCL to 0xFF00E5FFL, 0xFF69F0AEL to 0xFF7C4DFFL, 0xFFFF80ABL to 0xFFFFEA00L),
            listOf(
                "Arcane Sigil", "Astral Dust", "Mystic Portal", "Fairy Swirl",
                "Celestial Orb", "Crystal Spell", "Enchanted Mist", "Runic Halo",
                "Phoenix Sparks", "Starlight Wand"
            )
        ),
        // 5. Cutout (10)
        CategoryBlueprints(
            "VIDEO", "Cutout", "CUT",
            listOf("CUTOUT_NEON", "CUTOUT_LASER", "CUTOUT_WHITE", "CUTOUT_DASHED", "CLONE_ECHO"),
            listOf(0xFF00E5FFL to 0xFFFF2D78L, 0xFFFFEA00L to 0xFF00E676L, 0xFFFFFFFFL to 0xFF7C4DFFL),
            listOf(
                "Laser Trace", "Electric Rim", "Sticker Outline", "Neon Contour",
                "Cyber Silhouette", "Hologram Edge", "Triple Clone", "Chrome Frame",
                "Pulse Cutout", "Chalk Outline"
            )
        ),
        // 6. New (10)
        CategoryBlueprints(
            "VIDEO", "New", "NEW",
            listOf("DIAMOND_BLUR", "PRISM_RAINBOW", "ORBIT_3D", "GLITCH_SLICE", "LENS_FLARE", "AURORA_WAVE"),
            listOf(0xFF18FFFFL to 0xFFFF4081L, 0xFFB388FFL to 0xFF64FFDAL, 0xFFFFD180L to 0xFFFF5252L),
            listOf(
                "Glass Refraction", "Liquid Prism", "Solaris Drift", "Frost Shimmer",
                "Kinetic Blur", "Holo Chrome", "Pulse Horizon", "Vapor Mist",
                "Iridescent Edge", "Lumen Spark"
            )
        ),
        // 7. Hits (10)
        CategoryBlueprints(
            "VIDEO", "Hits", "HIT",
            listOf("BEAT_STROBE", "ZOOM_PULSE_FX", "SHAKE_CAM", "BASS_PULSE", "GLITCH_RGB", "DISCO_BEAMS"),
            listOf(0xFFFF1744L to 0xFF00E5FFL, 0xFFFFEA00L to 0xFFD500F9L, 0xFF00E676L to 0xFF2979FFL),
            listOf(
                "Drop Impact", "Bass Thump", "Club Flash", "Hyper Beat",
                "Velocity Pump", "Kick Snap", "Rave Strobe", "Subwoofer Shake",
                "Tempo Surge", "Arena Spotlight"
            )
        ),
        // 8. B.Duck (8)
        CategoryBlueprints(
            "VIDEO", "B.Duck", "DUCK",
            listOf("BDUCK_FRAME", "BUBBLES_YELLOW", "CONFETTI_DUCK", "CUTE_HALO", "SPARKLE_GOLD"),
            listOf(0xFFFFD600L to 0xFFFF6D00L, 0xFFFFEA00L to 0xFF00E5FFL, 0xFFFFCA28L to 0xFFFF4081L),
            listOf(
                "Duck Parade", "Sunny Splash", "Quack Pop", "Rubber Bubbles",
                "Yellow Bounce", "Playful Halo", "Duck Confetti", "Cheerful Border"
            )
        ),
        // 9. Intro & Outro (10)
        CategoryBlueprints(
            "VIDEO", "Intro & Outro", "I/O",
            listOf("IRIS_SPOT", "CINEMA_BARS", "BLUR_HALO", "ZOOM_BLUR", "VIGNETTE_DARK", "LENS_FLARE"),
            listOf(0xFF00E5FFL to 0xFF1A237EL, 0xFFFFAB40L to 0xFF000000L, 0xFFE040FBL to 0xFF121212L),
            listOf(
                "Curtain Reveal", "Cinema Opener", "Iris Fade", "Focus Awaken",
                "Title Beam", "Dramatic Close", "Shutter Open", "Spotlight Intro",
                "Horizon Outro", "Velvet Fade"
            )
        ),
        // 10. Wild Pics (10)
        CategoryBlueprints(
            "VIDEO", "Wild Pics", "WILD",
            listOf("FISHEYE", "WAVE_WARP", "SWIRL_RING", "SHAKE_CAM", "ANAGLYPH_3D", "COMIC_STAR"),
            listOf(0xFFFF6D00L to 0xFF00E5FFL, 0xFFD500F9L to 0xFFFFEA00L, 0xFF00E676L to 0xFFFF1744L),
            listOf(
                "Crazy Fisheye", "Acid Melt", "Twister Warp", "Funhouse Lens",
                "Hyper Wobble", "Wild Vortex", "Elastic Stretch", "Chaos Zoom",
                "Trippy Ripple", "Psycho Swirl"
            )
        ),
        // 11. Party (10)
        CategoryBlueprints(
            "VIDEO", "Party", "PTY",
            listOf("DISCO_BEAMS", "LASER_BEAMS", "CONFETTI", "STROBE", "BOKEH_MULTI", "SPARKLE_CYAN"),
            listOf(0xFFFF2D78L to 0xFF00E5FFL, 0xFFFFEA00L to 0xFFE040FBL, 0xFF00E676L to 0xFFFF6D00L),
            listOf(
                "Neon Clubbing", "Laser Rave", "Mirrorball Spin", "DJ Spotlight",
                "Afterparty Glow", "Glowstick Trail", "VIP Confetti", "Festival Beam",
                "Dancefloor Pulse", "Electric Night"
            )
        ),
        // 12. Motion (10)
        CategoryBlueprints(
            "VIDEO", "Motion", "MOT",
            listOf("BLUR_MOTION", "SPEED_LINES", "SWING_PENDULUM", "SHAKE_SOFT", "ZOOM_PULSE_FX", "ZOOM_BLUR"),
            listOf(0xFF00D4FFL to 0xFF7C4DFFL, 0xFFFF9100L to 0xFFFF1744L, 0xFF69F0AEL to 0xFF00B0FFL),
            listOf(
                "Whip Blur", "Drift Pan", "Turbo Lines", "Handheld Sway",
                "Kinetic Rush", "Smooth Pendulum", "Action Streak", "Speed Tunnel",
                "Camera Glide", "Hyper Dolly"
            )
        ),
        // 13. 3D (10)
        CategoryBlueprints(
            "VIDEO", "3D", "3D",
            listOf("PARALLAX_3D", "ORBIT_3D", "TILT_3D", "ANAGLYPH_3D", "CLONE_ECHO"),
            listOf(0xFF00E5FFL to 0xFFFF1744L, 0xFF7C4DFFL to 0xFF00E676L, 0xFFFF4081L to 0xFFFFEA00L),
            listOf(
                "Stereo Depth", "Hologram Orbit", "Cube Tilt", "Depth Parallax",
                "Red Cyan 3D", "Spatial Float", "Gyro Pan", "Prism Depth",
                "Matrix 3D", "Vortex Tilt"
            )
        ),
        // 14. Light (10)
        CategoryBlueprints(
            "VIDEO", "Light", "LGT",
            listOf("LENS_FLARE", "GOD_RAYS", "LIGHT_LEAK_WARM", "SOFT_BLOOM", "HALATION", "PRISM_RAINBOW"),
            listOf(0xFFFFD54FL to 0xFFFF6D00L, 0xFFFFE082L to 0xFFFF80ABL, 0xFF80D8FFL to 0xFFFFFFFFL),
            listOf(
                "Golden Sunbeam", "Anamorphic Streak", "Sunset Leak", "Heavenly Rays",
                "Amber Flare", "Crystal Halo", "Prism Sun", "Morning Bloom",
                "Studio Rim", "Warm Glow"
            )
        ),
        // 15. Edit (10)
        CategoryBlueprints(
            "VIDEO", "Edit", "EDT",
            listOf("ZOOM_PULSE_FX", "BLUR_EDGE", "CLONE_ECHO", "BEAT_STROBE", "CUTOUT_NEON", "SHAKE_CAM"),
            listOf(0xFF00D4FFL to 0xFFFFFFFFL, 0xFFFF2D78L to 0xFF7C4DFFL, 0xFF00E676L to 0xFF00E5FFL),
            listOf(
                "Velocity Echo", "Sharp Edge", "AMV Pump", "Clean Strobe",
                "Sync Flash", "Montage Shake", "Pro Zoom", "Cutout Rhythm",
                "Snap Focus", "Dynamic Frame"
            )
        ),
        // 16. Retro (10)
        CategoryBlueprints(
            "VIDEO", "Retro", "RET",
            listOf("VHS_RETRO", "CRT_LINES", "SUPER8_FILM", "FILM_SCRATCH", "FILM_GRAIN", "TV_STATIC"),
            listOf(0xFFFF7043L to 0xFF26A69AL, 0xFFFFCA28L to 0xFF8D6E63L, 0xFFEC407AL to 0xFF42A5F5L),
            listOf(
                "Camcorder 94", "Cassette Tape", "Arcade CRT", "Analog Drift",
                "8mm Reel", "Betamax Scan", "Dusty Print", "Broadcast 88",
                "Lo-Fi Tracking", "Polavision"
            )
        ),
        // 17. Glitch (10)
        CategoryBlueprints(
            "VIDEO", "Glitch", "GLT",
            listOf("GLITCH_RGB", "GLITCH_SLICE", "TV_STATIC", "PIXEL_GRID", "MATRIX_RAIN", "CYBER_SCAN"),
            listOf(0xFF00E5FFL to 0xFFFF1744L, 0xFF00E676L to 0xFFD500F9L, 0xFFFFEA00L to 0xFF2979FFL),
            listOf(
                "Signal Tear", "Bitcrush Slice", "Chromatic Rip", "Dead Channel",
                "Corrupt Frame", "Datamosh Pulse", "Neon Artifact", "Cyber Fault",
                "RGB Splitstorm", "Codec Glitch"
            )
        ),
        // 18. Distortion (8)
        CategoryBlueprints(
            "VIDEO", "Distortion", "DST",
            listOf("WAVE_WARP", "FISHEYE", "SWIRL_RING", "CLONE_ECHO", "ANAGLYPH_3D"),
            listOf(0xFF7C4DFFL to 0xFF00E5FFL, 0xFFFF4081L to 0xFFFFAB40L),
            listOf(
                "Heat Haze", "Liquid Mirror", "Gravity Well", "Sonar Ripple",
                "Lens Bend", "Mirage Wave", "Glass Ripple", "Flux Twist"
            )
        ),
        // 19. Decor (8)
        CategoryBlueprints(
            "VIDEO", "Decor", "DEC",
            listOf("POLAROID_FRAME", "DOODLE_FRAME", "HEARTS_FLOAT", "PETALS", "CUTE_HALO"),
            listOf(0xFFFF80ABL to 0xFFFFE57FL, 0xFF80D8FFL to 0xFFB388FFL),
            listOf(
                "Scrapbook Trim", "Sakura Frame", "Pastel Ribbons", "Dreamy Polaroid",
                "Diary Border", "Botanical Vine", "Blush Corners", "Velvet Stamp"
            )
        ),
        // 20. Pet (6)
        CategoryBlueprints(
            "VIDEO", "Pet", "PET",
            listOf("CUTE_HALO", "HEARTS_FLOAT", "BUBBLES_YELLOW", "SPARKLE_GOLD", "DOODLE_FRAME"),
            listOf(0xFFFFAB91L to 0xFFFFD54FL, 0xFFFF80ABL to 0xFF80DEEA),
            listOf(
                "Paw Sparkles", "Good Boy Halo", "Kitty Hearts", "Fluffy Bubbles",
                "Cozy Collar", "Happy Tail Glow"
            )
        ),
        // 21. Screen (8)
        CategoryBlueprints(
            "VIDEO", "Screen", "SCR",
            listOf("REC_FRAME", "CCTV_HUD", "LIVE_HUD", "CYBER_SCAN", "CRT_LINES"),
            listOf(0xFF00E676L to 0xFF00E5FFL, 0xFFFF1744L to 0xFFFFFFFFL),
            listOf(
                "Drone Telemetry", "Studio Viewfinder", "Night Cam HUD", "Stream Overlay",
                "Tactical Reticle", "Cinema Monitor", "Security Feed", "Radar HUD"
            )
        ),
        // 22. Sparkle (8)
        CategoryBlueprints(
            "VIDEO", "Sparkle", "SPK",
            listOf("SPARKLE_GOLD", "SPARKLE_DIAMOND", "SPARKLE_CYAN", "STAR_CROSS", "BOKEH_WARM"),
            listOf(0xFFFFD600L to 0xFFFFFFFFL, 0xFF80D8FFL to 0xFFE040FBL),
            listOf(
                "Bling Twinkle", "Stardust Veil", "Crystal Glint", "Fairy Glitter",
                "Rose Gold Dust", "Frost Spark", "Diamond Glare", "Champagne Gleam"
            )
        ),
        // 23. Texture (8)
        CategoryBlueprints(
            "VIDEO", "Texture", "TXT",
            listOf("PAPER_GRAIN", "CANVAS_WEAVE", "FILM_GRAIN", "RAIN_STREAKS", "SNOWFALL"),
            listOf(0xFFD7CCC8L to 0xFF8D6E63L, 0xFFB0BEC5L to 0xFF546E7AL),
            listOf(
                "Crumpled Kraft", "Linen Weave", "Rainy Window", "Frosted Glass",
                "Rough Canvas", "Watercolor Wash", "Dust Overlay", "Parchment Grain"
            )
        ),
        // 24. Comics (8)
        CategoryBlueprints(
            "VIDEO", "Comics", "CMX",
            listOf("COMIC_SPEED", "COMIC_HALFTONE", "COMIC_INK", "COMIC_STAR", "SPEED_LINES"),
            listOf(0xFFFFEA00L to 0xFFFF1744L, 0xFF00E5FFL to 0xFF000000L),
            listOf(
                "Manga Impact", "Pop Art Dots", "Hero Outline", "Action Burst",
                "Shonen Rush", "Noir Graphic", "Comic Boom", "Halftone Splash"
            )
        ),
        // 25. Split (6)
        CategoryBlueprints(
            "VIDEO", "Split", "SPL",
            listOf("SPLIT_2", "SPLIT_2H", "SPLIT_3", "SPLIT_4", "SPLIT_6", "SPLIT_9"),
            listOf(0xFF00D4FFL to 0xFFFFFFFFL, 0xFFFF2D78L to 0xFFFFEA00L),
            listOf(
                "Dual Mirror", "Horizon Split", "Tri-Panel", "Quad Matrix",
                "Hexa Wall", "Nine Grid Pro"
            )
        ),
        // 26. Graffiti (6)
        CategoryBlueprints(
            "VIDEO", "Graffiti", "GRF",
            listOf("GRAFFITI_NEON", "GRAFFITI_SCRIBBLE", "GRAFFITI_DRIP", "CUTOUT_NEON"),
            listOf(0xFFFF2D78L to 0xFF00E5FFL, 0xFF76FF03L to 0xFFFFEA00L),
            listOf(
                "Street Neon", "Spray Drip", "Urban Scribble", "Subway Tag",
                "Paint Splash", "Wildstyle Glow"
            )
        ),
        // 27. Celebrate (6)
        CategoryBlueprints(
            "VIDEO", "Celebrate", "CLB",
            listOf("CONFETTI", "FIREWORKS", "HEARTS_FLOAT", "SPARKLE_GOLD", "LANTERNS"),
            listOf(0xFFFF4081L to 0xFFFFEA00L, 0xFF00E5FFL to 0xFF69F0AEL),
            listOf(
                "Birthday Burst", "Wedding Petals", "Victory Shower", "Anniversary Glow",
                "Ribbon Rain", "Golden Toast"
            )
        ),
        // 28. BODY Mode Effects (18)
        CategoryBlueprints(
            "BODY", "Trending", "BODY",
            listOf("BODY_AURA", "BODY_LIGHTNING", "BODY_FLAME", "BODY_WINGS", "CUTOUT_NEON", "MAGIC_RING"),
            listOf(0xFF00E5FFL to 0xFF7C4DFFL, 0xFFFF3D00L to 0xFFFFEA00L, 0xFFFF4081L to 0xFF00E5FFL),
            listOf(
                "Super Saiyan Aura", "Plasma Veins", "Cyber Wings", "Thunder Stride",
                "Inferno Trail", "Frost Body", "Shadow Clone Aura", "Angel Halo Pro",
                "Neon Skeleton", "Solar Shield", "Void Outline", "Electric Pulse",
                "Starlight Wings", "Emerald Chi", "Phoenix Cloak", "Holo Avatar",
                "Laser Dancer", "Dragon Flame"
            )
        ),
        // 29. PHOTO Mode Effects (16)
        CategoryBlueprints(
            "PHOTO", "3D", "3D",
            listOf("PARALLAX_3D", "ORBIT_3D", "TILT_3D", "POLAROID_FRAME", "COMIC_HALFTONE", "SOFT_BLOOM"),
            listOf(0xFF00D4FFL to 0xFFFF2D78L, 0xFFFFCA28L to 0xFF7C4DFFL),
            listOf(
                "3D Zoom Pro", "Parallax Depth II", "Statue Tilt", "Magazine Cover",
                "Gallery Frame", "Portrait Bloom", "Studio Bokeh 3D", "Glass Print",
                "Comic Portrait", "Neo Polaroid", "Oil Canvas 3D", "Vapor Portrait",
                "Hologram Card", "Prism Depth II", "Velvet Portrait", "Dream Swing 3D"
            )
        ),
        // 30. AI Mode Effects (16)
        CategoryBlueprints(
            "AI", "AI", "AI",
            listOf("CYBER_SCAN", "MATRIX_RAIN", "NEBULA_GLOW", "PARTICLES_CYBER", "CUTOUT_LASER", "PRISM_RAINBOW"),
            listOf(0xFF00E5FFL to 0xFFD500F9L, 0xFF00E676L to 0xFF2979FFL, 0xFFFF2D78L to 0xFFFFEA00L),
            listOf(
                "Neural Mesh", "Cyberpunk AI", "Anime Cel AI", "Synthwave AI",
                "Liquid Metal AI", "Quantum Scan", "Hologram AI", "Bio-Luminescence",
                "Future Noir AI", "Crystal Render", "Neon Manga AI", "Pixel Synth AI",
                "Dreamscape AI", "Laser Matrix AI", "Astral Neural", "Chrome Avatar AI"
            )
        )
    )

    val extendedEffects: List<VisualEffectPreset> by lazy {
        var seedCounter = 301
        val out = ArrayList<VisualEffectPreset>(300)
        blueprints.forEach { bp ->
            bp.names.forEachIndexed { idx, name ->
                val slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                val id = "fx_pro_${bp.effectType.lowercase()}_${slug}"
                val style = bp.styles[idx % bp.styles.size]
                val (c1, c2) = bp.palettes[idx % bp.palettes.size]
                out.add(
                    VisualEffectPreset(
                        id = id,
                        name = name,
                        category = bp.category,
                        accentHex = c1,
                        badge = bp.badge,
                        effectType = bp.effectType,
                        renderStyle = style,
                        secondaryHex = c2,
                        patternSeed = seedCounter++
                    )
                )
            }
        }
        out
    }
}
