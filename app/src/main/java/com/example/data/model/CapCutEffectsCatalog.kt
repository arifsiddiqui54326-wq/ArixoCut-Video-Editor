package com.example.data.model

object CapCutEffectsCatalog {

    private fun fx(
        id: String,
        name: String,
        cat: String,
        accent: Long,
        style: String,
        sec: Long,
        type: String = "VIDEO",
        seed: Int = 0
    ) = VisualEffectPreset(
        id = id,
        name = name,
        category = cat,
        accentHex = accent,
        badge = style.take(6),
        effectType = type,
        renderStyle = style,
        secondaryHex = sec,
        patternSeed = seed
    )

    val allEffects: List<VisualEffectPreset> = listOf(
        fx("none", "None", "Trending", 0xFF6B78A1L, "NONE", 0xFF6B78A1L),

        // === VIDEO: TRENDING (12) ===
        fx("halo_blur", "Halo Blur", "Trending", 0xFF80D8FFL, "BLUR_HALO", 0xFF00D4FFL, seed = 1),
        fx("camera_shake", "Camera Shake", "Trending", 0xFFFF9100L, "SHAKE_CAM", 0xFFFFD180L, seed = 2),
        fx("diamond_zoom", "Diamond Zoom", "Trending", 0xFF00E5FFL, "DIAMOND_BLUR", 0xFFE040FBL, seed = 3),
        fx("flash_vibe", "Flash Vibe", "Trending", 0xFFFFFFFFL, "STROBE", 0xFF00D4FFL, seed = 4),
        fx("chrome_rgb", "Chromatic Pulse", "Trending", 0xFFFF2D78L, "GLITCH_RGB", 0xFF00E5FFL, seed = 5),
        fx("oblique_blur", "Oblique Blur", "Trending", 0xFF8B5CF6L, "BLUR_MOTION", 0xFF00D4FFL, seed = 6),
        fx("trend_velvet_glow", "Velvet Aura", "Trending", 0xFFFF4081L, "SOFT_BLOOM", 0xFFFFD54FL, seed = 7),
        fx("trend_mini_zoom", "Mini Zoom", "Trending", 0xFF00E676L, "ZOOM_PULSE_FX", 0xFF00D4FFL, seed = 8),
        fx("trend_fuzzy_focus", "Fuzzy Focus", "Trending", 0xFFB388FFL, "BLUR_EDGE", 0xFFFF80ABL, seed = 9),
        fx("trend_rebound_vibe", "Rebound Swing", "Trending", 0xFFFFAB40L, "SWING_PENDULUM", 0xFFFF2D78L, seed = 10),
        fx("trend_star_shine", "Star Shine", "Trending", 0xFFFFF59DL, "STAR_CROSS", 0xFF00E5FFL, seed = 11),
        fx("trend_neon_frame", "Cyber Border", "Trending", 0xFF00E5FFL, "CUTOUT_NEON", 0xFFFF2D78L, seed = 12),

        // === VIDEO: NEW YEAR (8) ===
        fx("ny_fireworks", "Fireworks 2026", "New Year", 0xFFFFD54FL, "FIREWORKS", 0xFFFF2D78L, seed = 1),
        fx("ny_gold_spark", "Gold Countdown", "New Year", 0xFFFFB300L, "SPARKLE_GOLD", 0xFFFFF59DL, seed = 2),
        fx("ny_confetti", "Midnight Drop", "New Year", 0xFF00E5FFL, "CONFETTI", 0xFFFF4081L, seed = 3),
        fx("ny_lantern", "Sky Lanterns", "New Year", 0xFFFF6E40L, "LANTERNS", 0xFFFFD54FL, seed = 4),
        fx("ny_champagne", "Champagne Fizz", "New Year", 0xFFFFF59DL, "BOKEH_WARM", 0xFFFFAB40L, seed = 5),
        fx("ny_crimson_burst", "Crimson Burst", "New Year", 0xFFFF1744L, "FIREWORKS", 0xFFFFEA00L, seed = 6),
        fx("ny_snow_gala", "Winter Gala", "New Year", 0xFFE1F5FEL, "SNOWFALL", 0xFF80D8FFL, seed = 7),
        fx("ny_gold_rays", "Golden Dawn", "New Year", 0xFFFFD740L, "GOD_RAYS", 0xFFFFFFFFL, seed = 8),

        // === VIDEO: CLASSIC (8) ===
        fx("film_halation", "35mm Cinema", "Classic", 0xFFFFB300L, "HALATION", 0xFFFF6D00L, seed = 1),
        fx("classic_vignette", "Dark Vignette", "Classic", 0xFF78909CL, "VIGNETTE_DARK", 0xFF000000L, seed = 2),
        fx("classic_grain", "Kodak Grain", "Classic", 0xFFD4A373L, "FILM_GRAIN", 0xFFFFE0B2L, seed = 3),
        fx("classic_soft", "Dreamy Haze", "Classic", 0xFFFFCCBCL, "SOFT_BLOOM", 0xFFFF80ABL, seed = 4),
        fx("classic_sepia_dust", "Old Projector", "Classic", 0xFFBCAAA4L, "FILM_SCRATCH", 0xFFFFE0B2L, seed = 5),
        fx("classic_focus_iris", "Iris Vignette", "Classic", 0xFF90A4AEL, "IRIS_SPOT", 0xFF000000L, seed = 6),
        fx("classic_letterbox", "Anamorphic 2.39", "Classic", 0xFFCFD8DCL, "CINEMA_BARS", 0xFF000000L, seed = 7),
        fx("classic_warm_flare", "Sunset Flare", "Classic", 0xFFFF8A65L, "LIGHT_LEAK_WARM", 0xFFFFD54FL, seed = 8),

        // === VIDEO: MAGIC (8) ===
        fx("magic_prism", "Prism Aura", "Magic", 0xFFE040FBL, "PRISM_RAINBOW", 0xFF00E5FFL, seed = 1),
        fx("magic_portal", "Arcane Ring", "Magic", 0xFFFFAB00L, "MAGIC_RING", 0xFFFF3D00L, seed = 2),
        fx("magic_fairy", "Fairy Dust", "Magic", 0xFF69F0AEL, "SPARKLE_CYAN", 0xFFB388FFL, seed = 3),
        fx("magic_galaxy", "Nebula Mist", "Magic", 0xFF7C4DFFL, "NEBULA_GLOW", 0xFF18FFFFL, seed = 4),
        fx("magic_lightning", "Mystic Bolt", "Magic", 0xFF40C4FFL, "BODY_LIGHTNING", 0xFFE040FBL, seed = 5),
        fx("magic_aurora", "Aurora Curtain", "Magic", 0xFF00E676L, "AURORA_WAVE", 0xFF7C4DFFL, seed = 6),
        fx("magic_rune_halo", "Celestial Halo", "Magic", 0xFFFFF59DL, "CUTE_HALO", 0xFF00E5FFL, seed = 7),
        fx("magic_stardust", "Cosmic Orbs", "Magic", 0xFFB388FFL, "BOKEH_MULTI", 0xFF00E5FFL, seed = 8),

        // === VIDEO: CUTOUT (8) ===
        fx("cutout_neon", "Neon Stroke", "Cutout", 0xFF00E5FFL, "CUTOUT_NEON", 0xFFFF2D78L, seed = 1),
        fx("cutout_paper", "Paper Sticker", "Cutout", 0xFFFFFFFFL, "CUTOUT_WHITE", 0xFFFFE600L, seed = 2),
        fx("cutout_shadow", "Clone Echo", "Cutout", 0xFFB388FFL, "CLONE_ECHO", 0xFF00D4FFL, seed = 3),
        fx("cutout_laser", "Laser Outline", "Cutout", 0xFF00E676L, "CUTOUT_LASER", 0xFF00B0FFL, seed = 4),
        fx("cutout_dashed", "Dotted Sticker", "Cutout", 0xFFFFEA00L, "CUTOUT_DASHED", 0xFFFF2D78L, seed = 5),
        fx("cutout_double_rgb", "RGB Ghost Cut", "Cutout", 0xFFFF1744L, "ANAGLYPH_3D", 0xFF00E5FFL, seed = 6),
        fx("cutout_glow_box", "Electric Frame", "Cutout", 0xFFE040FBL, "CUTOUT_NEON", 0xFF00E676L, seed = 7),
        fx("cutout_polaroid", "Tape Cutout", "Cutout", 0xFFFFF8E1L, "POLAROID_FRAME", 0xFF00D4FFL, seed = 8),

        // === VIDEO: NEW (8) ===
        fx("new_liquid_glass", "Liquid Glass", "New", 0xFF40C4FFL, "LIQUID_GLASS", 0xFFE0F7FAL, seed = 1),
        fx("new_prism_split", "Crystal Split", "New", 0xFFFF4081L, "PRISM_SPLIT", 0xFF40C4FFL, seed = 2),
        fx("new_heatwave", "Thermal Vision", "New", 0xFFFF5252L, "THERMAL", 0xFFFFD740L, seed = 3),
        fx("new_holo_grid", "Holo Wireframe", "New", 0xFF00E5FFL, "CYBER_GRID", 0xFF7C4DFFL, seed = 4),
        fx("new_chrome_mirror", "Chrome Kaleido", "New", 0xFFB388FFL, "KALEIDOSCOPE", 0xFF00E5FFL, seed = 5),
        fx("new_aurora_glass", "Aurora Prism", "New", 0xFF69F0AEL, "AURORA_WAVE", 0xFF00B0FFL, seed = 6),
        fx("new_scan_pro", "LiDAR Sweep", "New", 0xFF00E676L, "CYBER_SCAN", 0xFF18FFFFL, seed = 7),
        fx("new_neon_drip", "Hyper Drip", "New", 0xFFFF2D78L, "GRAFFITI_DRIP", 0xFFFFEA00L, seed = 8),

        // === VIDEO: HITS (8) ===
        fx("hits_rebound", "Rebound Bounce", "Hits", 0xFFFFAB40L, "SWING_PENDULUM", 0xFFFF2D78L, seed = 1),
        fx("hits_flash_cut", "Beat Flash", "Hits", 0xFFFFFFFFL, "BEAT_STROBE", 0xFF00D4FFL, seed = 2),
        fx("hits_blur_in", "Zoom Blur Pro", "Hits", 0xFF448AFFL, "ZOOM_BLUR", 0xFF82B1FFL, seed = 3),
        fx("hits_star_glow", "Angel Glow", "Hits", 0xFFFFF59DL, "STAR_CROSS", 0xFFFFFFFFL, seed = 4),
        fx("hits_bass_drop", "808 Bass Hit", "Hits", 0xFFFF5252L, "BASS_PULSE", 0xFFFFEA00L, seed = 5),
        fx("hits_speed_rush", "Hyper Speed", "Hits", 0xFF00D4FFL, "SPEED_LINES", 0xFFFFFFFFL, seed = 6),
        fx("hits_disco_pop", "Club Laser", "Hits", 0xFFE040FBL, "LASER_BEAMS", 0xFF00E5FFL, seed = 7),
        fx("hits_glitch_beat", "Glitch Drop", "Hits", 0xFFFF2D78L, "GLITCH_SLICE", 0xFF00E5FFL, seed = 8),

        // === VIDEO: B.DUCK (7) ===
        fx("bduck_pop", "B.Duck Pop", "B.Duck", 0xFFFFD600L, "BDUCK_FRAME", 0xFFFF6D00L, seed = 1),
        fx("bduck_bubble", "Duck Bubbles", "B.Duck", 0xFFFFEA00L, "BUBBLES_YELLOW", 0xFF40C4FFL, seed = 2),
        fx("bduck_party", "Duck Confetti", "B.Duck", 0xFFFFC400L, "CONFETTI_DUCK", 0xFFFF2D78L, seed = 3),
        fx("bduck_sticker", "Duck Doodle", "B.Duck", 0xFFFFAB00L, "DOODLE_FRAME", 0xFF00E676L, seed = 4),
        fx("bduck_sunny", "Sunny Rays", "B.Duck", 0xFFFFEA00L, "GOD_RAYS", 0xFFFF9100L, seed = 5),
        fx("bduck_hearts", "Duck Love", "B.Duck", 0xFFFF80ABL, "HEARTS_FLOAT", 0xFFFFD600L, seed = 6),
        fx("bduck_spark", "Golden Duck", "B.Duck", 0xFFFFD600L, "SPARKLE_GOLD", 0xFFFFFFFFL, seed = 7),

        // === VIDEO: INTRO & OUTRO (8) ===
        fx("io_curtain", "Cinema Bars", "Intro & Outro", 0xFFCFD8DCL, "CINEMA_BARS", 0xFF000000L, seed = 1),
        fx("io_blur_open", "Soft Focus In", "Intro & Outro", 0xFF80D8FFL, "BLUR_HALO", 0xFFFFFFFFL, seed = 2),
        fx("io_iris_close", "Iris Spotlight", "Intro & Outro", 0xFFFFD54FL, "IRIS_SPOT", 0xFF000000L, seed = 3),
        fx("io_rec_cam", "REC Viewfinder", "Intro & Outro", 0xFFFF3B30L, "REC_FRAME", 0xFFFFFFFFL, seed = 4),
        fx("io_tv_static", "Signal Intro", "Intro & Outro", 0xFFE0E0E0L, "TV_STATIC", 0xFF00E5FFL, seed = 5),
        fx("io_lens_open", "Anamorphic Open", "Intro & Outro", 0xFF00D4FFL, "LENS_FLARE", 0xFFFFFFFFL, seed = 6),
        fx("io_vignette_fade", "Dark Curtain", "Intro & Outro", 0xFF607D8BL, "VIGNETTE_DARK", 0xFF000000L, seed = 7),
        fx("io_super8", "8mm Film Start", "Intro & Outro", 0xFFD4A373L, "SUPER8_FILM", 0xFFFF8A65L, seed = 8),

        // === VIDEO: WILD PICS (8) ===
        fx("wild_kaleido", "Kaleidoscope", "Wild Pics", 0xFFE040FBL, "KALEIDOSCOPE", 0xFF00E5FFL, seed = 1),
        fx("wild_mirror", "Mirror Flip 4X", "Wild Pics", 0xFF00E676L, "SPLIT_4", 0xFF1DE9B6L, seed = 2),
        fx("wild_fish", "Fisheye Warp", "Wild Pics", 0xFFFF9100L, "FISHEYE", 0xFFFFD180L, seed = 3),
        fx("wild_acid", "Acid Thermal", "Wild Pics", 0xFF76FF03L, "THERMAL", 0xFFE040FBL, seed = 4),
        fx("wild_swirl", "Vortex Spiral", "Wild Pics", 0xFFB388FFL, "SWIRL_RING", 0xFFFF2D78L, seed = 5),
        fx("wild_grid9", "Mosaic 9X", "Wild Pics", 0xFFFFD54FL, "SPLIT_9", 0xFF00D4FFL, seed = 6),
        fx("wild_anaglyph", "Trippy 3D", "Wild Pics", 0xFFFF1744L, "ANAGLYPH_3D", 0xFF00E5FFL, seed = 7),
        fx("wild_wave", "Liquid Melt", "Wild Pics", 0xFF00E5FFL, "WAVE_WARP", 0xFFE040FBL, seed = 8),

        // === VIDEO: PARTY (8) ===
        fx("strobe_flash", "Club Strobe", "Party", 0xFFFFFFFFL, "STROBE", 0xFFFF2D78L, seed = 1),
        fx("party_disco", "Disco Spotlights", "Party", 0xFFFF4081L, "DISCO_BEAMS", 0xFF00E5FFL, seed = 2),
        fx("party_neon_rave", "Rave Lasers", "Party", 0xFF00E676L, "LASER_BEAMS", 0xFFE040FBL, seed = 3),
        fx("party_bass_pump", "Bass Shake", "Party", 0xFFFF6D00L, "BASS_PULSE", 0xFFFFEA00L, seed = 4),
        fx("party_confetti_pop", "Neon Confetti", "Party", 0xFFFF2D78L, "CONFETTI", 0xFF00E5FFL, seed = 5),
        fx("party_dj_flash", "DJ Beat Flash", "Party", 0xFF00E5FFL, "BEAT_STROBE", 0xFFFF4081L, seed = 6),
        fx("party_glitter_ball", "Mirror Ball", "Party", 0xFFE0E0E0L, "SPARKLE_DIAMOND", 0xFF00E5FFL, seed = 7),
        fx("party_fire_stage", "Stage Pyro", "Party", 0xFFFF5722L, "BODY_FLAME", 0xFFFFD54FL, seed = 8),

        // === VIDEO: MOTION (8) ===
        fx("motion_whip", "Speed Lines", "Motion", 0xFF00D4FFL, "SPEED_LINES", 0xFFFFFFFFL, seed = 1),
        fx("motion_trail", "Ghost Trail", "Motion", 0xFFB388FFL, "CLONE_ECHO", 0xFF00E5FFL, seed = 2),
        fx("motion_zoom_in", "Hyper Push", "Motion", 0xFFFF4081L, "ZOOM_PULSE_FX", 0xFFFFAB40L, seed = 3),
        fx("motion_drift", "Handheld Drift", "Motion", 0xFF69F0AEL, "SHAKE_SOFT", 0xFF00D4FFL, seed = 4),
        fx("motion_blur_dir", "Velocity Blur", "Motion", 0xFF40C4FFL, "BLUR_MOTION", 0xFF7C4DFFL, seed = 5),
        fx("motion_pendulum", "Swinging Cam", "Motion", 0xFFFFAB40L, "SWING_PENDULUM", 0xFF00D4FFL, seed = 6),
        fx("motion_quake", "Impact Quake", "Motion", 0xFFFF5252L, "SHAKE_CAM", 0xFFFFEA00L, seed = 7),
        fx("motion_orbit", "Dynamic Orbit", "Motion", 0xFF8B5CF6L, "ORBIT_3D", 0xFF00E5FFL, seed = 8),

        // === VIDEO: 3D (8) ===
        fx("3d_parallax", "3D Zoom Pro", "3D", 0xFF8A5CFFL, "PARALLAX_3D", 0xFF00E5FFL, seed = 1),
        fx("3d_orbit_zoom", "3D Orbit", "3D", 0xFF7C4DFFL, "ORBIT_3D", 0xFFFF2D78L, seed = 2),
        fx("3d_anaglyph", "3D Red-Cyan", "3D", 0xFFFF1744L, "ANAGLYPH_3D", 0xFF00E5FFL, seed = 3),
        fx("3d_flip_card", "3D Tilt Glass", "3D", 0xFF40C4FFL, "TILT_3D", 0xFFB388FFL, seed = 4),
        fx("3d_holo_cube", "3D Holo Grid", "3D", 0xFF00E5FFL, "CYBER_GRID", 0xFFFF2D78L, seed = 5),
        fx("3d_depth_blur", "3D Depth Focus", "3D", 0xFF80D8FFL, "DIAMOND_BLUR", 0xFF7C4DFFL, seed = 6),
        fx("3d_prism_shift", "3D Prism Split", "3D", 0xFFE040FBL, "PRISM_SPLIT", 0xFF00E5FFL, seed = 7),
        fx("3d_floating_card", "3D Swing Card", "3D", 0xFF00E676L, "SWING_PENDULUM", 0xFF00D4FFL, seed = 8),

        // === VIDEO: LIGHT (8) ===
        fx("anamorphic_flare", "Anamorphic Flare", "Light", 0xFF40C4FFL, "LENS_FLARE", 0xFFFFFFFFL, seed = 1),
        fx("light_rainbow", "Sun Prism", "Light", 0xFFFFAB40L, "PRISM_RAINBOW", 0xFFFF2D78L, seed = 2),
        fx("light_bokeh", "City Bokeh", "Light", 0xFFFFD54FL, "BOKEH_MULTI", 0xFF00E5FFL, seed = 3),
        fx("light_angel", "Heaven Rays", "Light", 0xFFFFF9C4L, "GOD_RAYS", 0xFFFFFFFFL, seed = 4),
        fx("light_amber_leak", "Amber Leak", "Light", 0xFFFF6D00L, "LIGHT_LEAK_WARM", 0xFFFFD54FL, seed = 5),
        fx("light_neon_glow", "Neon Wash", "Light", 0xFF00E5FFL, "AURORA_WAVE", 0xFFFF2D78L, seed = 6),
        fx("light_soft_bloom", "Milky Bloom", "Light", 0xFFFFCCBCL, "SOFT_BLOOM", 0xFFFFFFFFL, seed = 7),
        fx("light_spot_beam", "Stage Beams", "Light", 0xFF80D8FFL, "DISCO_BEAMS", 0xFFFFFFFFL, seed = 8),

        // === VIDEO: EDIT (7) ===
        fx("edit_grid_rule", "Rule of Thirds", "Edit", 0xFFFFFFFFL, "EDIT_GRID", 0xFF00D4FFL, seed = 1),
        fx("edit_letterbox", "2.39 Widescreen", "Edit", 0xFFB0BEC5L, "CINEMA_BARS", 0xFF000000L, seed = 2),
        fx("edit_polaroid", "Instant Frame", "Edit", 0xFFFFF8E1L, "POLAROID_FRAME", 0xFF212121L, seed = 3),
        fx("edit_focus_rack", "Rack Focus", "Edit", 0xFF00D4FFL, "BLUR_EDGE", 0xFFFFFFFFL, seed = 4),
        fx("edit_cam_safe", "Viewfinder Safe", "Edit", 0xFF00E676L, "REC_FRAME", 0xFFFFFFFFL, seed = 5),
        fx("edit_vignette_pro", "Pro Vignette", "Edit", 0xFF90A4AEL, "VIGNETTE_DARK", 0xFF000000L, seed = 6),
        fx("edit_split_ref", "Compare Split", "Edit", 0xFF00D4FFL, "SPLIT_2", 0xFFFFFFFFL, seed = 7),

        // === VIDEO: RETRO (8) ===
        fx("vhs_scanline", "Retro DV 1998", "Retro", 0xFF00E676L, "VHS_RETRO", 0xFFFF3B30L, seed = 1),
        fx("retro_crt", "CRT TV Tube", "Retro", 0xFF40C4FFL, "CRT_LINES", 0xFFE040FBL, seed = 2),
        fx("retro_super8", "Super 8mm", "Retro", 0xFFD4A373L, "SUPER8_FILM", 0xFFFF8A65L, seed = 3),
        fx("retro_camcorder", "Camcorder Hi8", "Retro", 0xFFFFAB40L, "REC_FRAME", 0xFF00E676L, seed = 4),
        fx("retro_film_dust", "Dusty 16mm", "Retro", 0xFFBCAAA4L, "FILM_SCRATCH", 0xFFFFE0B2L, seed = 5),
        fx("retro_polaroid90", "90s Polaroid", "Retro", 0xFFFFF8E1L, "POLAROID_FRAME", 0xFFFFAB40L, seed = 6),
        fx("retro_halation", "Warm Halation", "Retro", 0xFFFF8A65L, "HALATION", 0xFFFFD54FL, seed = 7),
        fx("retro_grain_heavy", "Analog Grain", "Retro", 0xFFE0E0E0L, "FILM_GRAIN", 0xFF9E9E9EL, seed = 8),

        // === VIDEO: GLITCH (8) ===
        fx("glitch_rgb", "RGB Signal", "Glitch", 0xFFFF4081L, "GLITCH_RGB", 0xFF00E5FFL, seed = 1),
        fx("glitch_slice", "Horizontal Slice", "Glitch", 0xFF00E5FFL, "GLITCH_SLICE", 0xFFFF2D78L, seed = 2),
        fx("glitch_static", "TV Snow Noise", "Glitch", 0xFFE0E0E0L, "TV_STATIC", 0xFF9E9E9EL, seed = 3),
        fx("glitch_pixel", "Bitcrush 8-Bit", "Glitch", 0xFF76FF03L, "PIXEL_GRID", 0xFFFF00E5L, seed = 4),
        fx("glitch_anaglyph", "Chroma Split", "Glitch", 0xFFFF1744L, "ANAGLYPH_3D", 0xFF00E5FFL, seed = 5),
        fx("glitch_crt_bad", "Bad Reception", "Glitch", 0xFF00E676L, "CRT_LINES", 0xFFFF2D78L, seed = 6),
        fx("glitch_matrix", "Code Corruption", "Glitch", 0xFF00E676L, "MATRIX_RAIN", 0xFF69F0AEL, seed = 7),
        fx("glitch_strobe", "Cyber Strobe", "Glitch", 0xFF00E5FFL, "BEAT_STROBE", 0xFFE040FBL, seed = 8),

        // === VIDEO: DISTORTION (7) ===
        fx("dist_ripple", "Water Ripple", "Distortion", 0xFF40C4FFL, "WATER_RIPPLE", 0xFF00E5FFL, seed = 1),
        fx("dist_heat", "Mirage Wave", "Distortion", 0xFFFFAB40L, "WAVE_WARP", 0xFFFF5252L, seed = 2),
        fx("dist_swirl", "Vortex Swirl", "Distortion", 0xFFB388FFL, "SWIRL_RING", 0xFF00D4FFL, seed = 3),
        fx("dist_stretch", "Fisheye Lens", "Distortion", 0xFFFF4081L, "FISHEYE", 0xFFFFEA00L, seed = 4),
        fx("dist_liquid", "Liquid Glass", "Distortion", 0xFF80D8FFL, "LIQUID_GLASS", 0xFFFFFFFFL, seed = 5),
        fx("dist_kaleido", "Mirror Prism", "Distortion", 0xFFE040FBL, "KALEIDOSCOPE", 0xFF00E5FFL, seed = 6),
        fx("dist_prism", "Refraction Cut", "Distortion", 0xFF00E5FFL, "PRISM_SPLIT", 0xFFFF4081L, seed = 7),

        // === VIDEO: DECOR (8) ===
        fx("decor_hearts", "Floating Hearts", "Decor", 0xFFFF4081L, "HEARTS_FLOAT", 0xFFFF80ABL, seed = 1),
        fx("decor_petals", "Sakura Petals", "Decor", 0xFFFFB2C8L, "PETALS", 0xFFFF4081L, seed = 2),
        fx("decor_snow", "Winter Snow", "Decor", 0xFFE1F5FEL, "SNOWFALL", 0xFFFFFFFFL, seed = 3),
        fx("decor_rain", "Neon Rain", "Decor", 0xFF00E5FFL, "RAIN_STREAKS", 0xFF80D8FFL, seed = 4),
        fx("decor_lanterns", "Warm Lanterns", "Decor", 0xFFFF9100L, "LANTERNS", 0xFFFFD54FL, seed = 5),
        fx("decor_bubbles", "Soap Bubbles", "Decor", 0xFF80D8FFL, "BUBBLES_YELLOW", 0xFFE040FBL, seed = 6),
        fx("decor_butterflies", "Sparkle Dust", "Decor", 0xFFFFF59DL, "SPARKLE_CYAN", 0xFFFF80ABL, seed = 7),
        fx("decor_doodle", "Cute Border", "Decor", 0xFFFFEA00L, "DOODLE_FRAME", 0xFFFF4081L, seed = 8),

        // === VIDEO: PET (6) ===
        fx("pet_paw", "Paw Prints", "Pet", 0xFFFFAB40L, "PAW_DECOR", 0xFFFFD54FL, seed = 1),
        fx("pet_cute_spark", "Cute Halo", "Pet", 0xFFFF80ABL, "CUTE_HALO", 0xFFFFEA00L, seed = 2),
        fx("pet_ears", "Fluffy Frame", "Pet", 0xFFFFCC80L, "DOODLE_FRAME", 0xFFFF80ABL, seed = 3),
        fx("pet_hearts", "Puppy Love", "Pet", 0xFFFF4081L, "HEARTS_FLOAT", 0xFFFFCC80L, seed = 4),
        fx("pet_bubbles", "Play Bubbles", "Pet", 0xFF40C4FFL, "BUBBLES_YELLOW", 0xFFFFD600L, seed = 5),
        fx("pet_stars", "Star Pet", "Pet", 0xFFFFF59DL, "STAR_CROSS", 0xFFFFAB40L, seed = 6),

        // === VIDEO: SCREEN (7) ===
        fx("screen_monitor", "Security CCTV", "Screen", 0xFF00E676L, "CCTV_HUD", 0xFFFFFFFFL, seed = 1),
        fx("screen_phone", "Live Stream UI", "Screen", 0xFFFF2D78L, "LIVE_HUD", 0xFF00D4FFL, seed = 2),
        fx("screen_matrix", "Digital Rain", "Screen", 0xFF00E676L, "MATRIX_RAIN", 0xFF69F0AEL, seed = 3),
        fx("screen_scanner", "Target HUD", "Screen", 0xFF00D4FFL, "CYBER_SCAN", 0xFFFF2D78L, seed = 4),
        fx("screen_crt", "Retro Monitor", "Screen", 0xFF80D8FFL, "CRT_LINES", 0xFF00E5FFL, seed = 5),
        fx("screen_rec", "Cinema Camera", "Screen", 0xFFFF3B30L, "REC_FRAME", 0xFFFFFFFFL, seed = 6),
        fx("screen_pixel", "Arcade LCD", "Screen", 0xFF76FF03L, "PIXEL_GRID", 0xFF00E5FFL, seed = 7),

        // === VIDEO: SPARKLE (8) ===
        fx("stardust_bloom", "Diamond Dust", "Sparkle", 0xFFE040FBL, "SPARKLE_DIAMOND", 0xFFFFFFFFL, seed = 1),
        fx("cyber_particles", "Cyber Sparks", "Sparkle", 0xFFFF2E93L, "PARTICLES_CYBER", 0xFF00E5FFL, seed = 2),
        fx("sparkle_glitter", "Gold Glitter", "Sparkle", 0xFFFFD54FL, "SPARKLE_GOLD", 0xFFFFFFFFL, seed = 3),
        fx("sparkle_bling", "Bling Cross", "Sparkle", 0xFF80D8FFL, "STAR_CROSS", 0xFFE040FBL, seed = 4),
        fx("sparkle_fairy", "Mint Twinkle", "Sparkle", 0xFF69F0AEL, "SPARKLE_CYAN", 0xFFFFFFFFL, seed = 5),
        fx("sparkle_bokeh", "Bokeh Lights", "Sparkle", 0xFFFFAB40L, "BOKEH_WARM", 0xFFFFD54FL, seed = 6),
        fx("sparkle_prism", "Prism Glitter", "Sparkle", 0xFFE040FBL, "BOKEH_MULTI", 0xFF00E5FFL, seed = 7),
        fx("sparkle_firework", "Star Burst", "Sparkle", 0xFFFFEA00L, "FIREWORKS", 0xFFFFFFFFL, seed = 8),

        // === VIDEO: TEXTURE (7) ===
        fx("tex_paper", "Crumpled Paper", "Texture", 0xFFEFEBE9L, "PAPER_GRAIN", 0xFFBCAAA4L, seed = 1),
        fx("tex_canvas", "Oil Canvas", "Texture", 0xFFFFCC80L, "CANVAS_WEAVE", 0xFFFF8A65L, seed = 2),
        fx("tex_scratch", "Film Scratches", "Texture", 0xFFB0BEC5L, "FILM_SCRATCH", 0xFFFFFFFFL, seed = 3),
        fx("tex_grain", "Fine Grain", "Texture", 0xFFD7CCC8L, "FILM_GRAIN", 0xFF8D6E63L, seed = 4),
        fx("tex_halftone", "Print Dots", "Texture", 0xFFFFE082L, "COMIC_HALFTONE", 0xFFFF8A65L, seed = 5),
        fx("tex_crt_mesh", "Mesh Screen", "Texture", 0xFF90A4AEL, "CRT_LINES", 0xFFCFD8DCL, seed = 6),
        fx("tex_glass", "Frosted Glass", "Texture", 0xFFE0F7FAL, "LIQUID_GLASS", 0xFF80D8FFL, seed = 7),

        // === VIDEO: COMICS (8) ===
        fx("comic_manga", "Manga Speed", "Comics", 0xFFFFFFFFL, "COMIC_SPEED", 0xFF000000L, seed = 1),
        fx("comic_halftone", "Pop Halftone", "Comics", 0xFFFFE600L, "COMIC_HALFTONE", 0xFFFF2D78L, seed = 2),
        fx("comic_ink", "Ink Outline", "Comics", 0xFF00E5FFL, "COMIC_INK", 0xFFFF2D78L, seed = 3),
        fx("comic_anime", "Anime Starburst", "Comics", 0xFFFF4081L, "COMIC_STAR", 0xFFFFEA00L, seed = 4),
        fx("comic_pixel", "Retro Arcade", "Comics", 0xFF76FF03L, "PIXEL_GRID", 0xFFFF00E5L, seed = 5),
        fx("comic_action", "Action Zoom", "Comics", 0xFFFF5252L, "SPEED_LINES", 0xFFFFEA00L, seed = 6),
        fx("comic_neon_pop", "Cyber Manga", "Comics", 0xFFE040FBL, "CUTOUT_NEON", 0xFF00E5FFL, seed = 7),
        fx("comic_doodle", "Sketch Frame", "Comics", 0xFFFFD600L, "DOODLE_FRAME", 0xFF000000L, seed = 8),

        // === VIDEO: SPLIT (7) ===
        fx("split_2_vert", "Two Screen", "Split", 0xFF00D4FFL, "SPLIT_2", 0xFFFFFFFFL, seed = 1),
        fx("split_2_horiz", "Top & Bottom", "Split", 0xFF00E676L, "SPLIT_2H", 0xFFFFFFFFL, seed = 2),
        fx("split_3_cinema", "Three Screen", "Split", 0xFFFF2D78L, "SPLIT_3", 0xFF00D4FFL, seed = 3),
        fx("split_4_grid", "Four Screen", "Split", 0xFF8B5CF6L, "SPLIT_4", 0xFF00E5FFL, seed = 4),
        fx("split_6_grid", "Six Screen", "Split", 0xFFFF4081L, "SPLIT_6", 0xFFFFEA00L, seed = 5),
        fx("split_9_wall", "Nine Screen", "Split", 0xFFFFB020L, "SPLIT_9", 0xFFFFFFFFL, seed = 6),
        fx("split_kaleido", "Mirror Prism", "Split", 0xFFE040FBL, "KALEIDOSCOPE", 0xFF00E5FFL, seed = 7),

        // === VIDEO: GRAFFITI (7) ===
        fx("graf_neon_tag", "Neon Spray", "Graffiti", 0xFFFF2D78L, "GRAFFITI_NEON", 0xFF00E5FFL, seed = 1),
        fx("graf_scribble", "Scribble Glow", "Graffiti", 0xFFFFEA00L, "GRAFFITI_SCRIBBLE", 0xFF00E676L, seed = 2),
        fx("graf_drip", "Cyber Drip", "Graffiti", 0xFFE040FBL, "GRAFFITI_DRIP", 0xFF00D4FFL, seed = 3),
        fx("graf_crown", "Street Crown", "Graffiti", 0xFFFFD600L, "CUTE_HALO", 0xFFFF2D78L, seed = 4),
        fx("graf_lightning", "Tag Bolt", "Graffiti", 0xFF00E5FFL, "BODY_LIGHTNING", 0xFFFFEA00L, seed = 5),
        fx("graf_outline", "Spray Border", "Graffiti", 0xFF76FF03L, "CUTOUT_DASHED", 0xFFFF2D78L, seed = 6),
        fx("graf_pop", "Urban Halftone", "Graffiti", 0xFFFF5252L, "COMIC_HALFTONE", 0xFFFFEA00L, seed = 7),

        // === VIDEO: CELEBRATE (7) ===
        fx("cel_confetti", "Party Confetti", "Celebrate", 0xFFFF4081L, "CONFETTI", 0xFFFFEA00L, seed = 1),
        fx("cel_champagne", "Gold Bubbles", "Celebrate", 0xFFFFD54FL, "BOKEH_WARM", 0xFFFFFFFFL, seed = 2),
        fx("cel_balloons", "Festive Fireworks", "Celebrate", 0xFF00E676L, "FIREWORKS", 0xFF40C4FFL, seed = 3),
        fx("cel_hearts", "Love Shower", "Celebrate", 0xFFFF4081L, "HEARTS_FLOAT", 0xFFFF80ABL, seed = 4),
        fx("cel_lanterns", "Festival Lights", "Celebrate", 0xFFFF9100L, "LANTERNS", 0xFFFFD54FL, seed = 5),
        fx("cel_glitter", "VIP Glitter", "Celebrate", 0xFFFFD54FL, "SPARKLE_GOLD", 0xFFE040FBL, seed = 6),
        fx("cel_petals", "Rose Petals", "Celebrate", 0xFFFF80ABL, "PETALS", 0xFFFF1744L, seed = 7),

        // =====================================================================
        // BODY EFFECTS (20 unique CapCut Body Effects)
        // =====================================================================
        fx("neon_glow", "Electric Aura", "Trending", 0xFF00E5FFL, "BODY_AURA", 0xFFFF2D78L, type = "BODY", seed = 1),
        fx("body_lightning", "Thunder Strikes", "Magic", 0xFF40C4FFL, "BODY_LIGHTNING", 0xFFFFFFFFL, type = "BODY", seed = 2),
        fx("body_superpower", "Super Saiyan", "Hits", 0xFFFFD600L, "BODY_FLAME", 0xFFFF6D00L, type = "BODY", seed = 3),
        fx("body_clone_walk", "Shadow Clone", "Cutout", 0xFFB388FFL, "CLONE_ECHO", 0xFF00E5FFL, type = "BODY", seed = 4),
        fx("body_angel_wings", "Neon Wings", "Sparkle", 0xFFFF80ABL, "BODY_WINGS", 0xFF00E5FFL, type = "BODY", seed = 5),
        fx("body_cyber_scan", "Biometric Scan", "Screen", 0xFF00E676L, "CYBER_SCAN", 0xFF00D4FFL, type = "BODY", seed = 6),
        fx("body_halo_crown", "Angel Halo", "Decor", 0xFFFFF59DL, "CUTE_HALO", 0xFFFFFFFFL, type = "BODY", seed = 7),
        fx("body_glitch_limb", "Glitch Phantom", "Glitch", 0xFFFF2D78L, "GLITCH_SLICE", 0xFF00E5FFL, type = "BODY", seed = 8),
        fx("body_fire_hands", "Fire Trail", "Party", 0xFFFF5722L, "BODY_FLAME", 0xFFFFD54FL, type = "BODY", seed = 9),
        fx("body_graffiti_halo", "Street Scribble", "Graffiti", 0xFFFFEA00L, "GRAFFITI_SCRIBBLE", 0xFFFF2D78L, type = "BODY", seed = 10),
        fx("body_laser_ring", "Energy Ring", "Magic", 0xFF00E5FFL, "MAGIC_RING", 0xFFE040FBL, type = "BODY", seed = 11),
        fx("body_outline_cyan", "Cyber Stroke", "Cutout", 0xFF00D4FFL, "CUTOUT_NEON", 0xFF00E676L, type = "BODY", seed = 12),
        fx("body_thermal", "Heat Silhouette", "Wild Pics", 0xFFFF5252L, "THERMAL", 0xFFFFD740L, type = "BODY", seed = 13),
        fx("body_diamond_aura", "Diamond Glow", "Sparkle", 0xFFE040FBL, "SPARKLE_DIAMOND", 0xFFFFFFFFL, type = "BODY", seed = 14),
        fx("body_laser_wings", "Cyber Wings", "3D", 0xFF00E5FFL, "BODY_WINGS", 0xFF7C4DFFL, type = "BODY", seed = 15),
        fx("body_hearts_orbit", "Heart Orbit", "Decor", 0xFFFF4081L, "HEARTS_FLOAT", 0xFFFF80ABL, type = "BODY", seed = 16),
        fx("body_comic_power", "Anime Power", "Comics", 0xFFFFEA00L, "COMIC_SPEED", 0xFFFF2D78L, type = "BODY", seed = 17),
        fx("body_matrix_body", "Matrix Code", "Screen", 0xFF00E676L, "MATRIX_RAIN", 0xFF00B0FFL, type = "BODY", seed = 18),
        fx("body_rgb_echo", "RGB Clone", "Glitch", 0xFFFF1744L, "ANAGLYPH_3D", 0xFF00E5FFL, type = "BODY", seed = 19),
        fx("body_disco_aura", "Disco Silhouette", "Party", 0xFFFF2D78L, "DISCO_BEAMS", 0xFF00E5FFL, type = "BODY", seed = 20),

        // =====================================================================
        // PHOTO EFFECTS (18 unique CapCut Photo Effects)
        // =====================================================================
        fx("photo_3d_zoom", "3D Photo Depth", "3D", 0xFF00D4FFL, "PARALLAX_3D", 0xFF8B5CF6L, type = "PHOTO", seed = 1),
        fx("photo_polaroid_pop", "Polaroid Card", "Retro", 0xFFFFF8E1L, "POLAROID_FRAME", 0xFFFFAB40L, type = "PHOTO", seed = 2),
        fx("photo_manga_hero", "Comic Portrait", "Comics", 0xFFFFE600L, "COMIC_HALFTONE", 0xFFFF2D78L, type = "PHOTO", seed = 3),
        fx("photo_prism_shot", "Prism Lens", "Light", 0xFFE040FBL, "PRISM_RAINBOW", 0xFF00E5FFL, type = "PHOTO", seed = 4),
        fx("photo_cutout_pop", "Sticker Cutout", "Cutout", 0xFFFFFFFFL, "CUTOUT_WHITE", 0xFF00D4FFL, type = "PHOTO", seed = 5),
        fx("photo_glitter_frame", "Glitter Bokeh", "Sparkle", 0xFFFFD54FL, "SPARKLE_DIAMOND", 0xFFFF80ABL, type = "PHOTO", seed = 6),
        fx("photo_split_duo", "Mirror Duo", "Split", 0xFF40C4FFL, "SPLIT_2", 0xFFE040FBL, type = "PHOTO", seed = 7),
        fx("photo_oil_paint", "Fine Art Oil", "Texture", 0xFFFFAB40L, "CANVAS_WEAVE", 0xFFFF5252L, type = "PHOTO", seed = 8),
        fx("photo_3d_orbit", "3D Orbit Shot", "3D", 0xFF7C4DFFL, "ORBIT_3D", 0xFF00E5FFL, type = "PHOTO", seed = 9),
        fx("photo_paper_tear", "Paper Texture", "Texture", 0xFFEFEBE9L, "PAPER_GRAIN", 0xFFBCAAA4L, type = "PHOTO", seed = 10),
        fx("photo_quad_grid", "4-Shot Booth", "Split", 0xFFFF2D78L, "SPLIT_4", 0xFF00D4FFL, type = "PHOTO", seed = 11),
        fx("photo_vintage_8mm", "Vintage Print", "Retro", 0xFFD4A373L, "SUPER8_FILM", 0xFFFF8A65L, type = "PHOTO", seed = 12),
        fx("photo_neon_frame", "Neon Poster", "Graffiti", 0xFFFF2D78L, "GRAFFITI_NEON", 0xFF00E5FFL, type = "PHOTO", seed = 13),
        fx("photo_blur_dream", "Dream Blur", "Classic", 0xFFFFCCBCL, "BLUR_HALO", 0xFFFF80ABL, type = "PHOTO", seed = 14),
        fx("photo_fisheye_fun", "Fisheye Pop", "Wild Pics", 0xFFFF9100L, "FISHEYE", 0xFF00D4FFL, type = "PHOTO", seed = 15),
        fx("photo_anime_ink", "Manga Ink", "Comics", 0xFF00E5FFL, "COMIC_INK", 0xFFFFEA00L, type = "PHOTO", seed = 16),
        fx("photo_sakura", "Sakura Frame", "Decor", 0xFFFFB2C8L, "PETALS", 0xFFFF4081L, type = "PHOTO", seed = 17),
        fx("photo_lens_sun", "Golden Flare", "Light", 0xFFFFD54FL, "LENS_FLARE", 0xFFFF6D00L, type = "PHOTO", seed = 18),

        // =====================================================================
        // AI EFFECTS (16 unique CapCut AI Effects)
        // =====================================================================
        fx("ai_cyber_anime", "AI Cyber Anime", "Trending", 0xFF00E5FFL, "COMIC_INK", 0xFFE040FBL, type = "AI", seed = 1),
        fx("ai_neon_relight", "AI Neon Relight", "Light", 0xFFFF2D78L, "BODY_AURA", 0xFF00D4FFL, type = "AI", seed = 2),
        fx("ai_3d_cartoon", "AI 3D Sculpt", "3D", 0xFF8B5CF6L, "TILT_3D", 0xFF00E5FFL, type = "AI", seed = 3),
        fx("ai_magic_dream", "AI Dreamscape", "Magic", 0xFFB388FFL, "NEBULA_GLOW", 0xFFFF80ABL, type = "AI", seed = 4),
        fx("ai_depth_bokeh", "AI Depth Blur", "Classic", 0xFF80D8FFL, "BLUR_EDGE", 0xFFFFD54FL, type = "AI", seed = 5),
        fx("ai_holo_clone", "AI Holo Matrix", "Glitch", 0xFF00E676L, "CYBER_GRID", 0xFF00D4FFL, type = "AI", seed = 6),
        fx("ai_anime_spark", "AI Manga Hero", "Comics", 0xFFFFEA00L, "COMIC_STAR", 0xFFFF2D78L, type = "AI", seed = 7),
        fx("ai_aurora_sky", "AI Aurora Sky", "Magic", 0xFF69F0AEL, "AURORA_WAVE", 0xFF7C4DFFL, type = "AI", seed = 8),
        fx("ai_thermal_scan", "AI Predator Cam", "Screen", 0xFFFF5252L, "THERMAL", 0xFFFFEA00L, type = "AI", seed = 9),
        fx("ai_prism_glass", "AI Crystal Lens", "New", 0xFF40C4FFL, "LIQUID_GLASS", 0xFFE040FBL, type = "AI", seed = 10),
        fx("ai_thunder_god", "AI Thunder Aura", "Magic", 0xFF00E5FFL, "BODY_LIGHTNING", 0xFFFFFFFFL, type = "AI", seed = 11),
        fx("ai_fire_phoenix", "AI Phoenix Flame", "Party", 0xFFFF5722L, "BODY_FLAME", 0xFFFFEA00L, type = "AI", seed = 12),
        fx("ai_kaleido_mind", "AI Kaleidoscope", "Wild Pics", 0xFFE040FBL, "KALEIDOSCOPE", 0xFF00E5FFL, type = "AI", seed = 13),
        fx("ai_laser_cutout", "AI Smart Cutout", "Cutout", 0xFF00E676L, "CUTOUT_LASER", 0xFF00D4FFL, type = "AI", seed = 14),
        fx("ai_gold_cinema", "AI 4K Film", "Classic", 0xFFFFD54FL, "HALATION", 0xFFFF8A65L, type = "AI", seed = 15),
        fx("ai_cyber_wings", "AI Angel Wings", "Sparkle", 0xFFFF80ABL, "BODY_WINGS", 0xFF00E5FFL, type = "AI", seed = 16)
    )
}
