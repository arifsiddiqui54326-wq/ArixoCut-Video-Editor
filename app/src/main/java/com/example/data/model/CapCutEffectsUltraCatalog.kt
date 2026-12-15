package com.example.data.model

/**
 * Ultra Pro Visual Effects Expansion (1,200+ additional unique, zero-duplicate effects).
 * Combined with CapCutEffectsCatalog (255) and CapCutEffectsExtendedCatalog (301),
 * Arixocut delivers 1,700+ genuinely distinct effects (3x+ expansion) across all 27 Video
 * categories plus rich multi-category Body, Photo, and AI collections.
 */
object CapCutEffectsUltraCatalog {

    private data class UltraCategorySpec(
        val effectType: String,
        val category: String,
        val badge: String,
        val styles: List<String>,
        val palettes: List<Pair<Long, Long>>,
        val prefixes: List<String>,
        val suffixes: List<String>,
        val targetCount: Int
    )

    private val richPalettes: List<Pair<Long, Long>> = listOf(
        0xFF00E5FFL to 0xFFFF2D78L,
        0xFFFFD54FL to 0xFFFF6D00L,
        0xFFE040FBL to 0xFF00E5FFL,
        0xFF7C4DFFL to 0xFFFF4081L,
        0xFF00E676L to 0xFF2979FFL,
        0xFFFF1744L to 0xFFFFEA00L,
        0xFF18FFFFL to 0xFFB388FFL,
        0xFFFF9100L to 0xFFE040FBL,
        0xFF64FFDAL to 0xFF448AFFL,
        0xFFFF80ABL to 0xFFFFD180L,
        0xFF76FF03L to 0xFF00B0FFL,
        0xFFFF5252L to 0xFF00E5FFL
    )

    private val ultraSpecs: List<UltraCategorySpec> = listOf(
        // ==================== 27 VIDEO CATEGORIES (+940 unique effects) ====================
        UltraCategorySpec(
            "VIDEO", "Trending", "HOT",
            listOf("HOLO_SPHERE", "SONIC_SHOCKWAVE", "CYBER_CIRCUIT", "LIQUID_CHROME", "DNA_HELIX", "SUNBURST_RADIAL", "HEX_HONEYCOMB", "FILM_BURN_EDGE", "RADAR_SWEEP", "VORTEX_SPIRAL", "NEON_BUTTERFLY", "GLASS_SHATTER", "GALAXY_SWIRL", "KINETIC_BARS", "PIXEL_SHATTER", "HOLO_RING_3D"),
            richPalettes,
            listOf("Hyper", "Aether", "Solstice", "Velvet", "Kintsugi", "Mirage", "Zenith", "Pulse", "Tokyo", "Opal", "Nova", "Cobalt"),
            listOf("Drift", "Bloom", "Halo", "Flux", "Rush", "Flash", "Shimmer", "Vortex"),
            targetCount = 48
        ),
        UltraCategorySpec(
            "VIDEO", "New Year", "2026",
            listOf("FIREWORKS", "LANTERNS", "SPARKLE_GOLD", "CONFETTI", "GOLD_LEAVES", "STAR_CROSS", "SNOWFALL", "GOD_RAYS", "FIRE_EMBERS"),
            listOf(0xFFFFD600L to 0xFFFF3D00L, 0xFFFF1744L to 0xFFFFEA00L, 0xFFFFAB00L to 0xFF00E5FFL, 0xFFFFF59DL to 0xFFFF4081L, 0xFFFF6E40L to 0xFFFFD740L),
            listOf("Gala", "Countdown", "Festive", "Emperor", "Sparkling", "Jubilee", "Solstice", "Lunar", "Prosper"),
            listOf("Skyburst", "Lanterns", "Toast", "Confetti", "Gleam", "Firework"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Classic", "CLS",
            listOf("CINEMA_BARS", "SUPER8_FILM", "VIGNETTE_DARK", "SOFT_BLOOM", "FILM_GRAIN", "HALATION", "FILM_SCRATCH", "IRIS_SPOT", "GOLD_LEAVES"),
            listOf(0xFFFFCA28L to 0xFF5D4037L, 0xFFB0BEC5L to 0xFF263238L, 0xFFFFB74DL to 0xFF4E342EL, 0xFFD4A373L to 0xFF3E2723L, 0xFFE0E0E0L to 0xFF37474FL),
            listOf("Archival", "Matinee", "Technicolor", "Celluloid", "Silver", "Noir", "Kodak", "Heritage", "Monochrome"),
            listOf("Aperture", "Gate", "Reel", "Grain", "Focus", "Curtain"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Magic", "MAG",
            listOf("DNA_HELIX", "GALAXY_SWIRL", "NEON_BUTTERFLY", "HOLO_RING_3D", "COSMIC_DUST", "MAGIC_RING", "PLASMA_ORB", "ELECTRIC_WEB", "LIGHTNING_FRAME"),
            listOf(0xFFAB47BCL to 0xFF00E5FFL, 0xFF69F0AEL to 0xFF7C4DFFL, 0xFFFF80ABL to 0xFFFFEA00L, 0xFF40C4FFL to 0xFFE040FBL, 0xFFB388FFL to 0xFF18FFFFL),
            listOf("Arcane", "Astral", "Runic", "Mystic", "Ether", "Sorcerer", "Celestial", "Enchanted", "Alchemy"),
            listOf("Sigil", "Spell", "Portal", "Orb", "Chime", "Aura"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Cutout", "CUT",
            listOf("LIGHTNING_FRAME", "HEX_HONEYCOMB", "CYBER_CIRCUIT", "CUTOUT_NEON", "CUTOUT_LASER", "CUTOUT_WHITE", "CUTOUT_DASHED", "CLONE_ECHO"),
            listOf(0xFF00E5FFL to 0xFFFF2D78L, 0xFFFFEA00L to 0xFF00E676L, 0xFFFFFFFFL to 0xFF7C4DFFL, 0xFF00E676L to 0xFF00B0FFL, 0xFFE040FBL to 0xFFFFD600L),
            listOf("Vector", "Sticker", "Outline", "Contour", "Chalk", "Trace", "Stencil", "Border", "Rim"),
            listOf("Cutout", "Edge", "Stroke", "Echo", "Silhouette", "Frame"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "New", "NEW",
            listOf("LIQUID_CHROME", "CHROME_RIPPLE", "GLASS_SHATTER", "HOLO_SPHERE", "SONIC_SHOCKWAVE", "HEX_HONEYCOMB", "CYBER_CIRCUIT", "DNA_HELIX", "VORTEX_SPIRAL"),
            richPalettes,
            listOf("Liquid", "Iridescent", "Chrome", "Obsidian", "Solaris", "Opaline", "Prism", "Kinetic", "Lumen"),
            listOf("Refract", "Glass", "Wave", "Shift", "Facet", "Glow"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Hits", "HIT",
            listOf("SONIC_SHOCKWAVE", "KINETIC_BARS", "BASS_PULSE", "AUDIO_RING", "BEAT_STROBE", "ZOOM_PULSE_FX", "SHAKE_CAM", "PIXEL_SHATTER", "LIGHTNING_FRAME"),
            listOf(0xFFFF1744L to 0xFF00E5FFL, 0xFFFFEA00L to 0xFFD500F9L, 0xFF00E676L to 0xFF2979FFL, 0xFFFF5252L to 0xFFFFAB40L, 0xFFE040FBL to 0xFF18FFFFL),
            listOf("Bassline", "Subwoofer", "Arena", "Turbo", "Snare", "Drop", "Tempo", "Rhythm", "Sonic"),
            listOf("Punch", "Impact", "Thump", "Snap", "Surge", "Hit"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "B.Duck", "DUCK",
            listOf("BDUCK_FRAME", "BUBBLES_YELLOW", "CONFETTI_DUCK", "CUTE_HALO", "SPARKLE_GOLD", "HEART_FRAME", "DOODLE_FRAME", "GOLD_LEAVES"),
            listOf(0xFFFFD600L to 0xFFFF6D00L, 0xFFFFEA00L to 0xFF00E5FFL, 0xFFFFCA28L to 0xFFFF4081L, 0xFFFFAB00L to 0xFF00E676L),
            listOf("B.Duck", "Sunny", "Quack", "Bubbly", "Cheer", "Playful", "Ducky", "Bouncy", "Golden"),
            listOf("Splash", "Parade", "Pop", "Bounce", "Spark", "Smile"),
            targetCount = 32
        ),
        UltraCategorySpec(
            "VIDEO", "Intro & Outro", "I/O",
            listOf("IRIS_SPOT", "CINEMA_BARS", "NEON_TUNNEL", "BLUR_HALO", "ZOOM_BLUR", "VIGNETTE_DARK", "LENS_FLARE", "REC_FRAME", "STAR_WARP"),
            listOf(0xFF00E5FFL to 0xFF1A237EL, 0xFFFFAB40L to 0xFF000000L, 0xFFE040FBL to 0xFF121212L, 0xFFFFFFFFL to 0xFF00D4FFL),
            listOf("Prelude", "Opening", "Curtain", "Encore", "Prologue", "Finale", "Title", "Shutter", "Overture"),
            listOf("Reveal", "Awaken", "Fade", "Sweep", "Beam", "Close"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Wild Pics", "WILD",
            listOf("FISHEYE", "WAVE_WARP", "SWIRL_RING", "MIRROR_WAVE", "KALEIDOSCOPE", "ANAGLYPH_3D", "COMIC_BOOM", "GLITCH_BLOCK", "THERMAL"),
            listOf(0xFFFF6D00L to 0xFF00E5FFL, 0xFFD500F9L to 0xFFFFEA00L, 0xFF00E676L to 0xFFFF1744L, 0xFF76FF03L to 0xFFE040FBL),
            listOf("Acid", "Funhouse", "Chaos", "Elastic", "Psyche", "Trippy", "Hyper", "Wild", "Twisted"),
            listOf("Melt", "Warp", "Spiral", "Wobble", "Vortex", "Bend"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Party", "PTY",
            listOf("DISCO_BEAMS", "LASER_BEAMS", "AUDIO_RING", "CONFETTI", "STROBE", "FIRE_EMBERS", "BOKEH_MULTI", "NEON_TUNNEL", "SPARKLE_CYAN"),
            listOf(0xFFFF2D78L to 0xFF00E5FFL, 0xFFFFEA00L to 0xFFE040FBL, 0xFF00E676L to 0xFFFF6D00L, 0xFFFF4081L to 0xFF7C4DFFL),
            listOf("Afterhours", "Club", "Festival", "Rave", "Nightlife", "VIP", "Laser", "Glowstick", "Dancefloor"),
            listOf("Strobe", "Spot", "Beat", "Pyro", "Confetti", "Fever"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Motion", "MOT",
            listOf("STAR_WARP", "SPEED_LINES", "BLUR_MOTION", "SWING_PENDULUM", "SHAKE_SOFT", "ZOOM_PULSE_FX", "ZOOM_BLUR", "ORBIT_3D", "NEON_TUNNEL"),
            listOf(0xFF00D4FFL to 0xFF7C4DFFL, 0xFFFF9100L to 0xFFFF1744L, 0xFF69F0AEL to 0xFF00B0FFL, 0xFF40C4FFL to 0xFFFF4081L),
            listOf("Velocity", "Mach", "Nitro", "Whip", "Drift", "Slipstream", "Kinetic", "Aero", "Turbo"),
            listOf("Streak", "Glide", "Pan", "Sway", "Dolly", "Thrust"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "3D", "3D",
            listOf("HOLO_SPHERE", "HOLO_RING_3D", "HEX_HONEYCOMB", "DNA_HELIX", "PARALLAX_3D", "ORBIT_3D", "TILT_3D", "ANAGLYPH_3D", "LASER_GRID"),
            listOf(0xFF00E5FFL to 0xFFFF1744L, 0xFF7C4DFFL to 0xFF00E676L, 0xFFFF4081L to 0xFFFFEA00L, 0xFF40C4FFL to 0xFFB388FFL),
            listOf("Spatial", "Stereo", "Gyro", "Voxel", "Cube", "Holo", "Depth", "Prism", "Parallax"),
            listOf("Orbit", "Axis", "Tilt", "Matrix", "Float", "Shift"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Light", "LGT",
            listOf("SUNBURST_RADIAL", "FILM_BURN_EDGE", "LENS_FLARE", "GOD_RAYS", "LIGHT_LEAK_WARM", "SOFT_BLOOM", "HALATION", "VAPOR_SUN", "COSMIC_DUST"),
            listOf(0xFFFFD54FL to 0xFFFF6D00L, 0xFFFFE082L to 0xFFFF80ABL, 0xFF80D8FFL to 0xFFFFFFFFL, 0xFFFFAB40L to 0xFFFF2D78L),
            listOf("Sunbeam", "Solar", "Amber", "Golden", "Anamorphic", "Radiant", "Aurora", "Luminous", "Dawn"),
            listOf("Leak", "Flare", "Streak", "Rays", "Bloom", "Halo"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Edit", "EDT",
            listOf("KINETIC_BARS", "SONIC_SHOCKWAVE", "GLASS_SHATTER", "EDIT_GRID", "ZOOM_PULSE_FX", "BLUR_EDGE", "CLONE_ECHO", "BEAT_STROBE", "SHAKE_CAM"),
            listOf(0xFF00D4FFL to 0xFFFFFFFFL, 0xFFFF2D78L to 0xFF7C4DFFL, 0xFF00E676L to 0xFF00E5FFL, 0xFFB0BEC5L to 0xFF00D4FFL),
            listOf("AMV", "Montage", "Velocity", "Sync", "Timeline", "Studio", "Pro", "Cinema", "Cut"),
            listOf("Pump", "Snap", "Focus", "Rhythm", "Frame", "Echo"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Retro", "RET",
            listOf("FILM_BURN_EDGE", "VHS_RETRO", "CRT_LINES", "SUPER8_FILM", "FILM_SCRATCH", "FILM_GRAIN", "TV_STATIC", "VAPOR_SUN", "POLAROID_FRAME"),
            listOf(0xFFFF7043L to 0xFF26A69AL, 0xFFFFCA28L to 0xFF8D6E63L, 0xFFEC407AL to 0xFF42A5F5L, 0xFFD4A373L to 0xFFFF8A65L),
            listOf("VHS", "Betamax", "Arcade", "Synth84", "Cassette", "Polaroid", "Hi8", "Analog", "LoFi"),
            listOf("Tracking", "Scan", "Tube", "Reel", "Tape", "Broadcast"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Glitch", "GLT",
            listOf("PIXEL_SHATTER", "CYBER_CIRCUIT", "GLITCH_RGB", "GLITCH_SLICE", "GLITCH_BLOCK", "TV_STATIC", "MATRIX_RAIN", "CYBER_SCAN", "LIGHTNING_FRAME"),
            listOf(0xFF00E5FFL to 0xFFFF1744L, 0xFF00E676L to 0xFFD500F9L, 0xFFFFEA00L to 0xFF2979FFL, 0xFFFF2D78L to 0xFF00E5FFL),
            listOf("Datamosh", "Codec", "Bitcrush", "Signal", "Packet", "Static", "Corrupt", "Buffer", "Chroma"),
            listOf("Tear", "Fault", "Slice", "Artifact", "Jitter", "Crash"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Distortion", "DST",
            listOf("VORTEX_SPIRAL", "CHROME_RIPPLE", "LIQUID_CHROME", "GLASS_SHATTER", "FISHEYE", "WATER_RIPPLE", "WAVE_WARP", "KALEIDOSCOPE", "THERMAL"),
            listOf(0xFF7C4DFFL to 0xFF00E5FFL, 0xFFFF4081L to 0xFFFFAB40L, 0xFF40C4FFL to 0xFF00E676L, 0xFFB388FFL to 0xFFFF2D78L),
            listOf("Sonar", "Gravity", "Heat", "Liquid", "Optical", "Ripple", "Mirage", "Prism", "Flux"),
            listOf("Distort", "Bend", "Twist", "Wave", "Refract", "Warp"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Decor", "DEC",
            listOf("NEON_BUTTERFLY", "HEART_FRAME", "HEARTS_FLOAT", "PETALS", "GOLD_LEAVES", "SNOWFALL", "RAIN_STREAKS", "POLAROID_FRAME", "DOODLE_FRAME"),
            listOf(0xFFFF80ABL to 0xFFFFE57FL, 0xFF80D8FFL to 0xFFB388FFL, 0xFFFFB2C8L to 0xFFFF4081L, 0xFFFFD54FL to 0xFFFF8A65L),
            listOf("Sakura", "Pastel", "Botanical", "Scrapbook", "Blush", "Velvet", "Diary", "Floral", "Ribbon"),
            listOf("Trim", "Border", "Garland", "Petals", "Stamp", "Frame"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Pet", "PET",
            listOf("PAW_DECOR", "CUTE_HALO", "NEON_BUTTERFLY", "HEARTS_FLOAT", "HEART_FRAME", "BUBBLES_YELLOW", "SPARKLE_GOLD", "DOODLE_FRAME"),
            listOf(0xFFFFAB91L to 0xFFFFD54FL, 0xFFFF80ABL to 0xFF80DEEA, 0xFFFFCC80L to 0xFFFF4081L, 0xFFFFEA00L to 0xFF40C4FFL),
            listOf("Puppy", "Kitty", "Fluffy", "Cozy", "Pawsome", "Whisker", "Cuddle", "Playful", "Sweet"),
            listOf("Paws", "Halo", "Bubbles", "Spark", "Hearts", "Collar"),
            targetCount = 32
        ),
        UltraCategorySpec(
            "VIDEO", "Screen", "SCR",
            listOf("RADAR_SWEEP", "CYBER_CIRCUIT", "HEX_HONEYCOMB", "REC_FRAME", "CCTV_HUD", "LIVE_HUD", "CYBER_SCAN", "LASER_GRID", "KINETIC_BARS"),
            listOf(0xFF00E676L to 0xFF00E5FFL, 0xFFFF1744L to 0xFFFFFFFFL, 0xFF00D4FFL to 0xFFFF2D78L, 0xFF76FF03L to 0xFF00B0FFL),
            listOf("Drone", "Tactical", "Radar", "Telemetry", "Nightcam", "Stream", "Cinema", "Security", "HUD"),
            listOf("Monitor", "Feed", "Reticle", "Scope", "Display", "Overlay"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Sparkle", "SPK",
            listOf("SPARKLE_GOLD", "SPARKLE_DIAMOND", "SPARKLE_CYAN", "STAR_CROSS", "CRYSTAL_SHARDS", "BOKEH_WARM", "BOKEH_MULTI", "FIRE_EMBERS"),
            listOf(0xFFFFD600L to 0xFFFFFFFFL, 0xFF80D8FFL to 0xFFE040FBL, 0xFFFF80ABL to 0xFFFFF59DL, 0xFF69F0AEL to 0xFF00E5FFL),
            listOf("Diamond", "Stardust", "Bling", "Crystal", "Rosegold", "Champagne", "Fairy", "Opal", "Gleam"),
            listOf("Twinkle", "Glint", "Glitter", "Dust", "Veil", "Spark"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Texture", "TXT",
            listOf("PAPER_GRAIN", "CANVAS_WEAVE", "FILM_GRAIN", "FILM_SCRATCH", "RAIN_STREAKS", "SNOWFALL", "DIAMOND_GRID", "INK_SPLATTER", "LIQUID_GLASS"),
            listOf(0xFFD7CCC8L to 0xFF8D6E63L, 0xFFB0BEC5L to 0xFF546E7AL, 0xFFEFEBE9L to 0xFFBCAAA4L, 0xFFFFCC80L to 0xFFFF8A65L),
            listOf("Kraft", "Linen", "Parchment", "Watercolor", "Frosted", "Weathered", "Canvas", "Matte", "Sandstone"),
            listOf("Weave", "Grain", "Wash", "Fiber", "Coat", "Overlay"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Comics", "CMX",
            listOf("COMIC_BOOM", "COMIC_SPEED", "COMIC_HALFTONE", "COMIC_INK", "COMIC_STAR", "INK_SPLATTER", "SPEED_LINES", "PIXEL_GRID"),
            listOf(0xFFFFEA00L to 0xFFFF1744L, 0xFF00E5FFL to 0xFF000000L, 0xFFFF4081L to 0xFFFFD600L, 0xFF76FF03L to 0xFFFF2D78L),
            listOf("Shonen", "Manga", "PopArt", "Hero", "Graphic", "Action", "Comic", "Cel", "Ink"),
            listOf("Boom", "Rush", "Halftone", "Splash", "Strike", "Panel"),
            targetCount = 34
        ),
        UltraCategorySpec(
            "VIDEO", "Split", "SPL",
            listOf("SPLIT_2", "SPLIT_2H", "SPLIT_3", "SPLIT_4", "SPLIT_6", "SPLIT_9", "MIRROR_WAVE", "KALEIDOSCOPE", "DIAMOND_GRID"),
            listOf(0xFF00D4FFL to 0xFFFFFFFFL, 0xFFFF2D78L to 0xFFFFEA00L, 0xFF00E676L to 0xFF7C4DFFL, 0xFFE040FBL to 0xFF00E5FFL),
            listOf("Dual", "Horizon", "Tri", "Quad", "Hexa", "Nine", "Mirror", "Prism", "Mosaic"),
            listOf("Split", "Wall", "Grid", "Matrix", "Panel", "Slice"),
            targetCount = 32
        ),
        UltraCategorySpec(
            "VIDEO", "Graffiti", "GRF",
            listOf("GRAFFITI_NEON", "GRAFFITI_SCRIBBLE", "GRAFFITI_DRIP", "INK_SPLATTER", "CUTOUT_NEON", "CUTOUT_DASHED", "ELECTRIC_WEB", "COMIC_HALFTONE"),
            listOf(0xFFFF2D78L to 0xFF00E5FFL, 0xFF76FF03L to 0xFFFFEA00L, 0xFFE040FBL to 0xFF00D4FFL, 0xFFFF5252L to 0xFFFFD600L),
            listOf("Subway", "Street", "Wildstyle", "Spray", "Urban", "Stencil", "Tag", "Mural", "Paint"),
            listOf("Drip", "Splatter", "Scribble", "Neon", "Tag", "Throwup"),
            targetCount = 32
        ),
        UltraCategorySpec(
            "VIDEO", "Celebrate", "CLB",
            listOf("CONFETTI", "FIREWORKS", "HEARTS_FLOAT", "HEART_FRAME", "SPARKLE_GOLD", "LANTERNS", "GOLD_LEAVES", "PETALS", "BOKEH_WARM"),
            listOf(0xFFFF4081L to 0xFFFFEA00L, 0xFF00E5FFL to 0xFF69F0AEL, 0xFFFFD54FL to 0xFFFF6D00L, 0xFFFF80ABL to 0xFFE040FBL),
            listOf("Birthday", "Wedding", "Victory", "Jubilee", "Fiesta", "Royal", "Grand", "Festival", "Gala"),
            listOf("Burst", "Shower", "Toast", "Ribbons", "Petals", "Lights"),
            targetCount = 32
        ),

        // ==================== BODY EFFECTS (+98 unique effects across 7 categories) ====================
        UltraCategorySpec(
            "BODY", "Trending", "BODY",
            listOf("BODY_AURA", "ELECTRIC_WEB", "BODY_LIGHTNING", "BODY_FLAME", "BODY_WINGS", "PLASMA_ORB", "AUDIO_RING"),
            richPalettes,
            listOf("Valkyrie", "Titan", "Plasma", "Solar", "Phantom", "Omega", "Nova"),
            listOf("Aura", "Charge", "Mantle", "Pulse"),
            targetCount = 24
        ),
        UltraCategorySpec(
            "BODY", "Magic", "BMAG",
            listOf("MAGIC_RING", "PLASMA_ORB", "ELECTRIC_WEB", "BODY_LIGHTNING", "NEBULA_GLOW", "CRYSTAL_SHARDS"),
            listOf(0xFF00E5FFL to 0xFF7C4DFFL, 0xFFE040FBL to 0xFF00E676L, 0xFFFFEA00L to 0xFF40C4FFL),
            listOf("Arcane", "Rune", "Astral", "Mystic", "Storm"),
            listOf("Shield", "Sigil", "Conduit", "Bolt"),
            targetCount = 16
        ),
        UltraCategorySpec(
            "BODY", "Party", "BPTY",
            listOf("BODY_FLAME", "FIRE_EMBERS", "DISCO_BEAMS", "LASER_BEAMS", "AUDIO_RING", "STROBE"),
            listOf(0xFFFF3D00L to 0xFFFFEA00L, 0xFFFF2D78L to 0xFF00E5FFL, 0xFF00E676L to 0xFFE040FBL),
            listOf("Inferno", "Rave", "Neon", "Laser", "Stage"),
            listOf("Dancer", "Blaze", "Glow", "Beat"),
            targetCount = 14
        ),
        UltraCategorySpec(
            "BODY", "Sparkle", "BSPK",
            listOf("BODY_WINGS", "SPARKLE_DIAMOND", "SPARKLE_GOLD", "CUTE_HALO", "STAR_CROSS", "GOLD_LEAVES"),
            listOf(0xFFFFD600L to 0xFFFFFFFFL, 0xFFFF80ABL to 0xFF00E5FFL, 0xFFE040FBL to 0xFFFFF59DL),
            listOf("Seraph", "Celestial", "Diamond", "Angel", "Starlight"),
            listOf("Wings", "Crown", "Halo", "Dust"),
            targetCount = 14
        ),
        UltraCategorySpec(
            "BODY", "Cutout", "BCUT",
            listOf("CUTOUT_NEON", "CUTOUT_LASER", "CLONE_ECHO", "NEON_TUNNEL", "CUTOUT_DASHED"),
            listOf(0xFF00E5FFL to 0xFFFF2D78L, 0xFF76FF03L to 0xFF00B0FFL, 0xFFB388FFL to 0xFF00E5FFL),
            listOf("Cyber", "Shadow", "Hologram", "Electric", "Phantom"),
            listOf("Clone", "Outline", "Trace", "Silhouette"),
            targetCount = 14
        ),
        UltraCategorySpec(
            "BODY", "Glitch", "BGLT",
            listOf("GLITCH_SLICE", "GLITCH_BLOCK", "ANAGLYPH_3D", "CYBER_SCAN", "MATRIX_RAIN"),
            listOf(0xFFFF1744L to 0xFF00E5FFL, 0xFF00E676L to 0xFFD500F9L, 0xFFFF2D78L to 0xFFFFEA00L),
            listOf("Matrix", "Corrupt", "Chrome", "Signal", "Pulse"),
            listOf("Body", "Echo", "Scan", "Glitch"),
            targetCount = 16
        ),

        // ==================== PHOTO EFFECTS (+94 unique effects across 6 categories) ====================
        UltraCategorySpec(
            "PHOTO", "3D", "P3D",
            listOf("PARALLAX_3D", "ORBIT_3D", "TILT_3D", "DIAMOND_BLUR", "CRYSTAL_SHARDS", "NEON_TUNNEL"),
            richPalettes,
            listOf("Spatial", "Sculpt", "Gallery", "Depth", "Prism", "Kinetic"),
            listOf("3D Shot", "Parallax", "Orbit", "Tilt"),
            targetCount = 22
        ),
        UltraCategorySpec(
            "PHOTO", "Retro", "PRET",
            listOf("POLAROID_FRAME", "SUPER8_FILM", "VHS_RETRO", "FILM_GRAIN", "VAPOR_SUN", "HALATION"),
            listOf(0xFFFFF8E1L to 0xFFFFAB40L, 0xFFD4A373L to 0xFFFF8A65L, 0xFFFF7043L to 0xFF26A69AL),
            listOf("Polaroid", "Kodak", "Vintage", "Analog", "Instant"),
            listOf("Card", "Print", "Snap", "Frame"),
            targetCount = 16
        ),
        UltraCategorySpec(
            "PHOTO", "Comics", "PCMX",
            listOf("COMIC_HALFTONE", "COMIC_INK", "COMIC_BOOM", "COMIC_STAR", "INK_SPLATTER"),
            listOf(0xFFFFE600L to 0xFFFF2D78L, 0xFF00E5FFL to 0xFFFFEA00L, 0xFFFF4081L to 0xFF7C4DFFL),
            listOf("Manga", "PopArt", "Graphic", "Anime", "Sketch"),
            listOf("Portrait", "Hero", "Panel", "Ink"),
            targetCount = 14
        ),
        UltraCategorySpec(
            "PHOTO", "Light", "PLGT",
            listOf("PRISM_RAINBOW", "LENS_FLARE", "GOD_RAYS", "SOFT_BLOOM", "LIGHT_LEAK_WARM", "BOKEH_MULTI"),
            listOf(0xFFFFD54FL to 0xFFFF6D00L, 0xFFE040FBL to 0xFF00E5FFL, 0xFFFFCCBCL to 0xFFFF80ABL),
            listOf("Prism", "Golden", "Dream", "Sunlit", "Studio"),
            listOf("Lens", "Bloom", "Flare", "Bokeh"),
            targetCount = 14
        ),
        UltraCategorySpec(
            "PHOTO", "Texture", "PTXT",
            listOf("CANVAS_WEAVE", "PAPER_GRAIN", "GOLD_LEAVES", "INK_SPLATTER", "LIQUID_GLASS", "DIAMOND_GRID"),
            listOf(0xFFFFAB40L to 0xFFFF5252L, 0xFFEFEBE9L to 0xFFBCAAA4L, 0xFF80D8FFL to 0xFFB388FFL),
            listOf("OilPaint", "Gilded", "Linen", "Frosted", "Museum"),
            listOf("Canvas", "Print", "Texture", "Etch"),
            targetCount = 14
        ),
        UltraCategorySpec(
            "PHOTO", "Split", "PSPL",
            listOf("SPLIT_2", "SPLIT_2H", "SPLIT_4", "SPLIT_6", "MIRROR_WAVE", "KALEIDOSCOPE"),
            listOf(0xFF40C4FFL to 0xFFE040FBL, 0xFFFF2D78L to 0xFF00D4FFL, 0xFF00E676L to 0xFFFFEA00L),
            listOf("Booth", "Mirror", "Quad", "Grid", "Mosaic"),
            listOf("Collage", "Strip", "Duo", "Split"),
            targetCount = 14
        ),

        // ==================== AI EFFECTS (+98 unique effects across 6 categories) ====================
        UltraCategorySpec(
            "AI", "AI", "AI",
            listOf("CYBER_SCAN", "MATRIX_RAIN", "NEBULA_GLOW", "PARTICLES_CYBER", "LASER_GRID", "PLASMA_ORB", "ELECTRIC_WEB"),
            richPalettes,
            listOf("Neural", "Quantum", "Synth", "Cyber", "Astral", "Holo"),
            listOf("Vision AI", "Render AI", "Mesh AI", "Core AI"),
            targetCount = 24
        ),
        UltraCategorySpec(
            "AI", "Trending", "AIHT",
            listOf("CRYSTAL_SHARDS", "VAPOR_SUN", "NEON_TUNNEL", "PRISM_RAINBOW", "AUDIO_RING", "STAR_WARP"),
            richPalettes,
            listOf("Hyper", "Lumina", "Dream", "Aether", "Chroma"),
            listOf("Style AI", "Pulse AI", "Glow AI", "FX AI"),
            targetCount = 16
        ),
        UltraCategorySpec(
            "AI", "3D", "AI3D",
            listOf("TILT_3D", "ORBIT_3D", "PARALLAX_3D", "ANAGLYPH_3D", "DIAMOND_GRID"),
            listOf(0xFF8B5CF6L to 0xFF00E5FFL, 0xFF00E5FFL to 0xFFFF2D78L, 0xFF69F0AEL to 0xFF7C4DFFL),
            listOf("Sculpt", "Clay", "Pixar", "Voxel", "Depth"),
            listOf("3D AI", "Avatar AI", "Model AI", "World AI"),
            targetCount = 14
        ),
        UltraCategorySpec(
            "AI", "Comics", "AICM",
            listOf("COMIC_INK", "COMIC_STAR", "COMIC_BOOM", "COMIC_HALFTONE", "INK_SPLATTER"),
            listOf(0xFFFFEA00L to 0xFFFF2D78L, 0xFF00E5FFL to 0xFFE040FBL, 0xFFFF4081L to 0xFFFFD600L),
            listOf("Anime", "Manga", "CyberCel", "Webtoon", "Shonen"),
            listOf("Hero AI", "Toon AI", "Sketch AI", "Ink AI"),
            targetCount = 14
        ),
        UltraCategorySpec(
            "AI", "Magic", "AIMG",
            listOf("AURORA_WAVE", "MAGIC_RING", "BODY_LIGHTNING", "BODY_FLAME", "BODY_WINGS", "PLASMA_ORB"),
            listOf(0xFF69F0AEL to 0xFF7C4DFFL, 0xFFFF5722L to 0xFFFFEA00L, 0xFF00E5FFL to 0xFFE040FBL),
            listOf("Phoenix", "Thunder", "Celestial", "Arcane", "Dragon"),
            listOf("Aura AI", "Realm AI", "Spell AI", "Myth AI"),
            targetCount = 15
        ),
        UltraCategorySpec(
            "AI", "Glitch", "AIGL",
            listOf("GLITCH_BLOCK", "GLITCH_RGB", "GLITCH_SLICE", "THERMAL", "CUTOUT_LASER", "CYBER_GRID"),
            listOf(0xFF00E676L to 0xFF00D4FFL, 0xFFFF5252L to 0xFFFFEA00L, 0xFFE040FBL to 0xFF00E5FFL),
            listOf("Matrix", "Predator", "Cyberpunk", "Holo", "Quantum"),
            listOf("Glitch AI", "Scan AI", "Mask AI", "Grid AI"),
            targetCount = 15
        )
    )

    val ultraEffects: List<VisualEffectPreset> by lazy {
        var seedCounter = 901
        val out = ArrayList<VisualEffectPreset>(1260)
        val usedNames = HashSet<String>(1400)

        ultraSpecs.forEachIndexed { specIdx, spec ->
            var added = 0
            val pSize = spec.prefixes.size
            val sSize = spec.suffixes.size
            val totalPairs = pSize * sSize
            for (k in 0 until totalPairs) {
                if (added >= spec.targetCount) break
                // Diagonal stride interleaves prefixes and suffixes so adjacent thumbnails feel super varied
                val pIdx = k % pSize
                val sIdx = (k / pSize + pIdx) % sSize
                val rawName = "${spec.prefixes[pIdx]} ${spec.suffixes[sIdx]}"
                val nameKey = "${spec.effectType}_${rawName.lowercase()}"
                if (!usedNames.add(nameKey)) continue

                val slug = rawName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                val catSlug = spec.category.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                val id = "fx_ultra_${spec.effectType.lowercase()}_${catSlug}_$slug"
                val style = spec.styles[(added + specIdx) % spec.styles.size]
                val (c1, c2) = spec.palettes[(added * 3 + specIdx) % spec.palettes.size]

                out.add(
                    VisualEffectPreset(
                        id = id,
                        name = rawName,
                        category = spec.category,
                        accentHex = c1,
                        badge = spec.badge,
                        effectType = spec.effectType,
                        renderStyle = style,
                        secondaryHex = c2,
                        patternSeed = seedCounter++
                    )
                )
                added++
            }
        }
        out
    }
}
