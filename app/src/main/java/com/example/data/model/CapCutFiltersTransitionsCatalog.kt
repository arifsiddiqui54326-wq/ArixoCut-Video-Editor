package com.example.data.model

object CapCutFiltersTransitionsCatalog {

    private fun tr(
        id: String,
        name: String,
        cat: String,
        dur: Long,
        style: String,
        accent: Long
    ) = TransitionPreset(id, name, cat, dur, style, accent)

    private fun an(
        id: String,
        name: String,
        group: String,
        cat: String,
        style: String,
        accent: Long
    ) = AnimationPreset(id, name, group, cat, style, accent)

    private fun flt(
        id: String,
        name: String,
        cat: String,
        r: Float,
        g: Float,
        b: Float,
        c: Float,
        s: Float,
        hex: Long,
        br: Float = 0f,
        tint: Float = 0f,
        vig: Float = 0f
    ) = LutPreset(id, name, cat, r, g, b, c, s, hex, br, tint, vig)

    // =========================================================================
    // 98+ UNIQUE TRANSITIONS ACROSS 12 CAPCUT CATEGORIES
    // =========================================================================
    val allTransitions: List<TransitionPreset> = listOf(
        tr("none", "None", "Trending", 0L, "NONE", 0xFF6B78A1L),

        tr("arixo_iris", "Focus Iris", "Arixo Signature", 520L, "ARIXO_IRIS", 0xFFBCADFFL),
        tr("arixo_flare", "Amber Flare", "Arixo Signature", 380L, "ARIXO_FLARE", 0xFFFFBF83L),
        tr("arixo_shutter", "Cinema Shutter", "Arixo Signature", 420L, "ARIXO_SHUTTER", 0xFF8BD6FFL),

        // Trending (10)
        tr("cross_dissolve", "Mix", "Trending", 450L, "MIX", 0xFF00D4FFL),
        tr("white_flash", "White Flash", "Trending", 350L, "WHITE_FLASH", 0xFFFFFFFFL),
        tr("whip_pan", "Pull In", "Trending", 350L, "PULL_IN", 0xFF00E5FFL),
        tr("zoom_warp", "Hyper Zoom", "Trending", 400L, "ZOOM_WARP", 0xFF8B5CF6L),
        tr("black_fade", "Black Fade", "Trending", 500L, "BLACK_FADE", 0xFF90A4AEL),
        tr("glitch_flash", "Glitch Cut", "Trending", 300L, "GLITCH_CUT", 0xFFFF2D78L),
        tr("tr_trend_spin", "Spin Zoom", "Trending", 400L, "SPIN_CW", 0xFFFFAB40L),
        tr("tr_trend_blur", "Blur Dissolve", "Trending", 420L, "BLUR_MIX", 0xFF80D8FFL),
        tr("tr_trend_burn", "Cinema Burn", "Trending", 450L, "FILM_BURN", 0xFFFF6D00L),
        tr("tr_trend_diag", "Diagonal Slash", "Trending", 380L, "DIAGONAL_WIPE", 0xFF00E676L),

        // Overlay (8)
        tr("tr_dissolve_soft", "Soft Dissolve", "Overlay", 500L, "MIX", 0xFF80D8FFL),
        tr("tr_flash_in", "Flash Exposure", "Overlay", 300L, "WHITE_FLASH", 0xFFFFF59DL),
        tr("tr_fade_gold", "Gold Wash", "Overlay", 450L, "COLOR_FLASH", 0xFFFFD54FL),
        tr("tr_ink_bleed", "Ink Drop", "Overlay", 500L, "INK_BLEED", 0xFF7C4DFFL),
        tr("tr_cyan_wash", "Aqua Flash", "Overlay", 380L, "COLOR_FLASH", 0xFF00E5FFL),
        tr("tr_rose_melt", "Rose Melt", "Overlay", 440L, "COLOR_FLASH", 0xFFFF4081L),
        tr("tr_dream_fade", "Dream Veil", "Overlay", 520L, "BLUR_MIX", 0xFFFFCCBCL),
        tr("tr_spark_flash", "Starburst Cut", "Overlay", 400L, "STAR_WIPE", 0xFFFFEA00L),

        // Camera (9)
        tr("tr_pull_out", "Pull Out", "Camera", 380L, "PULL_OUT", 0xFF00D4FFL),
        tr("tr_whip_left", "Whip Left", "Camera", 320L, "SLIDE_LEFT", 0xFF40C4FFL),
        tr("tr_whip_right", "Whip Right", "Camera", 320L, "SLIDE_RIGHT", 0xFF00E676L),
        tr("tr_spin_cw", "CW Swirl", "Camera", 420L, "SPIN_CW", 0xFFFF9100L),
        tr("tr_spin_ccw", "CCW Spin", "Camera", 420L, "SPIN_CCW", 0xFFE040FBL),
        tr("tr_shutter", "Camera Shutter", "Camera", 300L, "SHUTTER", 0xFFE0E0E0L),
        tr("tr_shake_cut", "Impact Shake", "Camera", 300L, "SHAKE_CUT", 0xFFFF5252L),
        tr("tr_film_roll", "Film Roll Up", "Camera", 400L, "FILM_ROLL", 0xFFFFD54FL),
        tr("tr_crash_zoom", "Crash Zoom", "Camera", 320L, "ZOOM_WARP", 0xFFFF2D78L),

        // Blur (8)
        tr("tr_blur_mix", "Blur Morph", "Blur", 450L, "BLUR_MIX", 0xFF80D8FFL),
        tr("tr_radial_blur", "Radial Zoom", "Blur", 420L, "ZOOM_WARP", 0xFFB388FFL),
        tr("tr_vertical_blur", "Vertical Blur", "Blur", 400L, "SLIDE_UP", 0xFF00D4FFL),
        tr("tr_dream_blur", "Dream Flash", "Blur", 480L, "WHITE_FLASH", 0xFFFFCCBCL),
        tr("tr_horiz_blur", "Motion Pan Blur", "Blur", 380L, "SLIDE_LEFT", 0xFF40C4FFL),
        tr("tr_iris_blur", "Bokeh Iris", "Blur", 460L, "CIRCLE_WIPE", 0xFFFFD54FL),
        tr("tr_spin_blur", "Spin Blur", "Blur", 420L, "SPIN_CW", 0xFFE040FBL),
        tr("tr_defocus_cut", "Rack Defocus", "Blur", 500L, "BLUR_MIX", 0xFF00E676L),

        // Basic (8)
        tr("tr_fade_black", "Dip to Black", "Basic", 500L, "BLACK_FADE", 0xFF78909CL),
        tr("tr_fade_white", "Dip to White", "Basic", 500L, "WHITE_FLASH", 0xFFFFFFFFL),
        tr("tr_cut_wipe", "Linear Wipe", "Basic", 400L, "WIPE_RIGHT", 0xFF00D4FFL),
        tr("tr_wipe_left", "Wipe Left", "Basic", 400L, "WIPE_LEFT", 0xFF00E676L),
        tr("tr_curtain_open", "Curtain Open", "Basic", 450L, "SPLIT_H", 0xFFFFAB40L),
        tr("tr_doors_open", "Door Open", "Basic", 450L, "SPLIT_V", 0xFFFF4081L),
        tr("tr_clock_sweep", "Clock Wipe", "Basic", 460L, "CLOCK_WIPE", 0xFF00E5FFL),
        tr("tr_box_zoom", "Box Pop", "Basic", 420L, "BOX_ZOOM", 0xFF8B5CF6L),

        // Light Effect (8)
        tr("light_sweep", "Light Leak", "Light Effect", 450L, "LIGHT_LEAK", 0xFF00E5FFL),
        tr("film_burn", "Film Burn", "Light Effect", 450L, "FILM_BURN", 0xFFFF6D00L),
        tr("tr_neon_flash", "Neon Flare", "Light Effect", 380L, "COLOR_FLASH", 0xFFFF2D78L),
        tr("tr_prism_sweep", "Rainbow Sweep", "Light Effect", 460L, "PRISM_SWEEP", 0xFFE040FBL),
        tr("tr_sun_flare", "Solar Flare", "Light Effect", 420L, "LIGHT_LEAK", 0xFFFFEA00L),
        tr("tr_laser_wipe", "Laser Beam", "Light Effect", 360L, "LASER_WIPE", 0xFF00E676L),
        tr("tr_strobe_cut", "Club Strobe", "Light Effect", 320L, "WHITE_FLASH", 0xFF00E5FFL),
        tr("tr_amber_glow", "Golden Glow", "Light Effect", 460L, "FILM_BURN", 0xFFFFD54FL),

        // Glitch (8)
        tr("tr_rgb_split", "RGB Split", "Glitch", 320L, "GLITCH_CUT", 0xFFFF2D78L),
        tr("tr_tv_off", "TV Shut Off", "Glitch", 360L, "TV_OFF", 0xFF00E5FFL),
        tr("tr_static_burst", "Static Burst", "Glitch", 300L, "STATIC_CUT", 0xFFE0E0E0L),
        tr("tr_cyber_warp", "Cyber Slice", "Glitch", 340L, "SLICE_GLITCH", 0xFF00E676L),
        tr("tr_pixel_cut", "8-Bit Mosaic", "Glitch", 400L, "MOSAIC_CUT", 0xFF76FF03L),
        tr("tr_vhs_jump", "VHS Tracking", "Glitch", 360L, "FILM_ROLL", 0xFFFF4081L),
        tr("tr_signal_lost", "Signal Drop", "Glitch", 340L, "STATIC_CUT", 0xFF00D4FFL),
        tr("tr_scan_tear", "Scanline Tear", "Glitch", 320L, "SLICE_GLITCH", 0xFFE040FBL),

        // Distortion (8)
        tr("tr_ripple_cut", "Water Ripple", "Distortion", 460L, "RIPPLE_CUT", 0xFF40C4FFL),
        tr("tr_wave_warp", "Wave Melt", "Distortion", 440L, "WAVE_CUT", 0xFF8B5CF6L),
        tr("tr_fisheye_pop", "Fisheye Pop", "Distortion", 400L, "ZOOM_WARP", 0xFFFFAB40L),
        tr("tr_vortex_spin", "Vortex Twist", "Distortion", 450L, "SPIN_CCW", 0xFFE040FBL),
        tr("tr_elastic_pull", "Rubber Stretch", "Distortion", 380L, "STRETCH_CUT", 0xFF00E676L),
        tr("tr_liquid_drop", "Liquid Splash", "Distortion", 460L, "INK_BLEED", 0xFF00E5FFL),
        tr("tr_quake_warp", "Seismic Warp", "Distortion", 340L, "SHAKE_CUT", 0xFFFF5252L),
        tr("tr_prism_bend", "Prism Bend", "Distortion", 440L, "PRISM_SWEEP", 0xFFFFD54FL),

        // Slide (8)
        tr("tr_slide_left", "Slide Left", "Slide", 380L, "SLIDE_LEFT", 0xFF00D4FFL),
        tr("tr_slide_right", "Slide Right", "Slide", 380L, "SLIDE_RIGHT", 0xFF00E676L),
        tr("tr_slide_up", "Slide Up", "Slide", 380L, "SLIDE_UP", 0xFFFF9100L),
        tr("tr_slide_down", "Slide Down", "Slide", 380L, "SLIDE_DOWN", 0xFFFF4081L),
        tr("tr_slide_diag_ne", "Diagonal Up", "Slide", 400L, "DIAGONAL_WIPE", 0xFF8B5CF6L),
        tr("tr_push_left", "Push Left", "Slide", 400L, "WIPE_LEFT", 0xFF40C4FFL),
        tr("tr_push_right", "Push Right", "Slide", 400L, "WIPE_RIGHT", 0xFFFFD54FL),
        tr("tr_film_slide", "Reel Scroll", "Slide", 420L, "FILM_ROLL", 0xFFFFFFFFL),

        // Split (8)
        tr("tr_split_horiz", "Horizontal Split", "Split", 420L, "SPLIT_H", 0xFF00D4FFL),
        tr("tr_split_vert", "Vertical Split", "Split", 420L, "SPLIT_V", 0xFFFF2D78L),
        tr("tr_blinds", "Venetian Blinds", "Split", 460L, "BLINDS", 0xFFFFD54FL),
        tr("tr_quad_split", "4-Tile Split", "Split", 450L, "QUAD_SPLIT", 0xFF8B5CF6L),
        tr("tr_slice_bars", "Vertical Bars", "Split", 440L, "BLINDS", 0xFF00E676L),
        tr("tr_diag_split", "Cross Slash", "Split", 420L, "DIAGONAL_WIPE", 0xFFFF9100L),
        tr("tr_checker_split", "Checker Mosaic", "Split", 460L, "MOSAIC_CUT", 0xFF40C4FFL),
        tr("tr_shutter_split", "Aperture Blades", "Split", 400L, "SHUTTER", 0xFFE040FBL),

        // Mask (8)
        tr("tr_circle_open", "Circle Open", "Mask", 450L, "CIRCLE_WIPE", 0xFF00E5FFL),
        tr("tr_heart_wipe", "Heart Wipe", "Mask", 480L, "HEART_WIPE", 0xFFFF4081L),
        tr("tr_diamond_mask", "Diamond Wipe", "Mask", 450L, "DIAMOND_WIPE", 0xFFB388FFL),
        tr("tr_star_mask", "Star Open", "Mask", 480L, "STAR_WIPE", 0xFFFFEA00L),
        tr("tr_clock_mask", "Clock Reveal", "Mask", 460L, "CLOCK_WIPE", 0xFF00E676L),
        tr("tr_box_mask", "Square Frame", "Mask", 420L, "BOX_ZOOM", 0xFFFF9100L),
        tr("tr_ink_mask", "Ink Reveal", "Mask", 500L, "INK_BLEED", 0xFF7C4DFFL),
        tr("tr_laser_mask", "Laser Cut", "Mask", 400L, "LASER_WIPE", 0xFFFF2D78L),

        // MG / 3D (7)
        tr("3d_cube", "3D Cube Flip", "MG", 500L, "CUBE_3D", 0xFF8B5CF6L),
        tr("tr_page_turn", "3D Page Turn", "MG", 480L, "PAGE_3D", 0xFF00D4FFL),
        tr("tr_3d_flip_v", "3D Vertical Flip", "MG", 480L, "FLIP_3D_V", 0xFFFF2D78L),
        tr("tr_kinetic_box", "Kinetic Bars", "MG", 420L, "BLINDS", 0xFFFFE600L),
        tr("tr_quad_flip", "4-Panel Flip", "MG", 460L, "QUAD_SPLIT", 0xFF00E676L),
        tr("tr_3d_swing", "3D Card Swing", "MG", 480L, "CUBE_3D", 0xFFFFAB40L),
        tr("tr_neon_slash", "MG Neon Slash", "MG", 380L, "LASER_WIPE", 0xFFE040FBL)
    )

    // =========================================================================
    // 150+ UNIQUE ANIMATIONS (IN / OUT / COMBO x 7 CAPCUT CATEGORIES)
    // =========================================================================
    val allAnimations: List<AnimationPreset> = listOf(
        // === IN (52) ===
        an("NONE", "None", "IN", "Trending", "NONE", 0xFF6B78A1L),
        // IN - Trending (8)
        an("ZOOM_IN", "Zoom In", "IN", "Trending", "ZOOM_IN", 0xFF00D4FFL),
        an("ROCK_VERT", "Rock Vertically", "IN", "Trending", "ROCK_VERT", 0xFFFF4081L),
        an("SHAKE_IN", "Shake 1", "IN", "Trending", "SHAKE_IN", 0xFFFF9100L),
        an("IN_SWING_TOP", "Swing Top", "IN", "Trending", "SWING_IN", 0xFF00E676L),
        an("IN_ELASTIC_POP", "Elastic Pop", "IN", "Trending", "ELASTIC_IN", 0xFFE040FBL),
        an("IN_DROP_BOUNCE", "Drop Bounce", "IN", "Trending", "DROP_IN", 0xFFFFEA00L),
        an("IN_WHIP_ZOOM", "Hyper Push", "IN", "Trending", "CRASH_ZOOM_IN", 0xFF8B5CF6L),
        an("IN_SPIN_POP", "Vortex In", "IN", "Trending", "SPIRAL_IN", 0xFF40C4FFL),
        // IN - Basic (8)
        an("FADE_IN", "Fade In", "IN", "Basic", "FADE_IN", 0xFF80D8FFL),
        an("SLIDE_UP", "Slide Up", "IN", "Basic", "SLIDE_UP", 0xFF00D4FFL),
        an("IN_SLIDE_DOWN", "Slide Down", "IN", "Basic", "SLIDE_DOWN_IN", 0xFFFFAB40L),
        an("IN_SLIDE_LEFT", "Slide Left", "IN", "Basic", "SLIDE_LEFT_IN", 0xFF40C4FFL),
        an("IN_SLIDE_RIGHT", "Slide Right", "IN", "Basic", "SLIDE_RIGHT_IN", 0xFF00E676L),
        an("SPIN_IN", "Spin In", "IN", "Basic", "SPIN_IN", 0xFFFF9100L),
        an("IN_RUBBER_IN", "Rubber Stretch", "IN", "Basic", "STRETCH_IN", 0xFFFF4081L),
        an("IN_MINI_ZOOM", "Mini Zoom", "IN", "Basic", "ZOOM_IN", 0xFFB388FFL),
        // IN - Light (7)
        an("IN_FLASH_LIGHT", "Flash Light", "IN", "Light", "LIGHT_FLASH_IN", 0xFFFFFFFFL),
        an("IN_NEON_BLINK", "Neon Flicker", "IN", "Light", "NEON_FLICKER", 0xFF00E5FFL),
        an("IN_SUN_REVEAL", "Warm Exposure", "IN", "Light", "WARM_FLASH", 0xFFFFD54FL),
        an("IN_STROBE_ON", "Club Flash In", "IN", "Light", "LIGHT_STROBE", 0xFFFF2D78L),
        an("IN_PRISM_GLOW", "Prism Glow In", "IN", "Light", "PRISM_FLASH", 0xFFE040FBL),
        an("IN_LASER_SCAN", "Laser Reveal", "IN", "Light", "LASER_SCAN_IN", 0xFF00E676L),
        an("IN_GLOW_RISE", "Soft Glow In", "IN", "Light", "FADE_IN", 0xFFFFF59DL),
        // IN - Glitch (7)
        an("IN_GLITCH_POP", "Glitch Pop", "IN", "Glitch", "GLITCH_IN", 0xFFFF2D78L),
        an("IN_SIGNAL_DROP", "Signal In", "IN", "Glitch", "GLITCH_SLICE_IN", 0xFF00E5FFL),
        an("IN_RGB_SNAP", "RGB Snap", "IN", "Glitch", "RGB_SNAP", 0xFFE040FBL),
        an("IN_TV_ON", "TV Turn On", "IN", "Glitch", "TV_ON_IN", 0xFFFFFFFFL),
        an("IN_PIXEL_POP", "8-Bit Jump", "IN", "Glitch", "PIXEL_POP", 0xFF76FF03L),
        an("IN_CYBER_TEAR", "Cyber Tear", "IN", "Glitch", "GLITCH_SLICE_IN", 0xFF00E676L),
        an("IN_STATIC_IN", "Static Tune", "IN", "Glitch", "GLITCH_IN", 0xFFFFAB40L),
        // IN - Mask (7)
        an("IN_WIPE_UP", "Wipe Reveal", "IN", "Mask", "MASK_WIPE_IN", 0xFF00D4FFL),
        an("IN_IRIS_IN", "Circle Open", "IN", "Mask", "MASK_CIRCLE_IN", 0xFFB388FFL),
        an("IN_CURTAIN", "Split Open", "IN", "Mask", "MASK_SPLIT_IN", 0xFFFFAB40L),
        an("IN_HEART_OPEN", "Heart Reveal", "IN", "Mask", "MASK_HEART_IN", 0xFFFF4081L),
        an("IN_DIAMOND_IN", "Diamond Open", "IN", "Mask", "MASK_DIAMOND_IN", 0xFF00E676L),
        an("IN_BLINDS_IN", "Blinds Open", "IN", "Mask", "MASK_BLINDS_IN", 0xFFFFEA00L),
        an("IN_DIAG_REVEAL", "Diagonal Open", "IN", "Mask", "MASK_DIAG_IN", 0xFFE040FBL),
        // IN - 3D (7)
        an("IN_3D_FLIP", "3D Flip Y", "IN", "3D", "FLIP_3D_IN", 0xFF8B5CF6L),
        an("IN_3D_FLIP_X", "3D Flip X", "IN", "3D", "FLIP_3D_X_IN", 0xFFFF4081L),
        an("IN_3D_DOOR", "3D Door Swing", "IN", "3D", "DOOR_3D_IN", 0xFF00E5FFL),
        an("IN_3D_TILT", "3D Tilt Rise", "IN", "3D", "TILT_3D_IN", 0xFFFFAB40L),
        an("IN_3D_CUBE_IN", "3D Cube Turn", "IN", "3D", "FLIP_3D_IN", 0xFF00E676L),
        an("IN_3D_DROP", "3D Perspective", "IN", "3D", "TILT_3D_IN", 0xFFE040FBL),
        an("IN_3D_SPIRAL", "3D Vortex In", "IN", "3D", "SPIRAL_IN", 0xFF40C4FFL),
        // IN - Vibration (7)
        an("IN_VIB_HARD", "Shake Hard", "IN", "Vibration", "VIBRATE_HARD", 0xFFFF5252L),
        an("IN_VIB_MICRO", "Micro Jitter", "IN", "Vibration", "VIBRATE_MICRO", 0xFFFFD54FL),
        an("IN_VIB_HEART", "Heartbeat Pop", "IN", "Vibration", "HEARTBEAT", 0xFFFF2D78L),
        an("IN_VIB_SEISMIC", "Seismic Drop", "IN", "Vibration", "SHAKE_IN", 0xFFFF9100L),
        an("IN_VIB_JELLY", "Jelly Wobble", "IN", "Vibration", "STRETCH_IN", 0xFF00E676L),
        an("IN_VIB_BUZZ", "Electric Buzz", "IN", "Vibration", "VIBRATE_MICRO", 0xFF00E5FFL),
        an("IN_VIB_THUMP", "Bass Thump", "IN", "Vibration", "HEARTBEAT", 0xFF8B5CF6L),

        // === OUT (49) ===
        an("NONE", "None", "OUT", "Trending", "NONE", 0xFF6B78A1L),
        // OUT - Trending (7)
        an("FADE_OUT", "Fade Out", "OUT", "Trending", "FADE_OUT", 0xFF80D8FFL),
        an("ZOOM_OUT", "Zoom Out", "OUT", "Trending", "ZOOM_OUT", 0xFF00D4FFL),
        an("OUT_FLASH_OUT", "Flash Out", "OUT", "Trending", "LIGHT_FLASH_OUT", 0xFFFFFFFFL),
        an("SPIN_OUT", "Spin Out", "OUT", "Trending", "SPIN_OUT", 0xFFFF9100L),
        an("OUT_SWING_OUT", "Swing Away", "OUT", "Trending", "SWING_OUT", 0xFFFF4081L),
        an("OUT_DROP_OUT", "Drop Out", "OUT", "Trending", "SLIDE_DOWN", 0xFF00E676L),
        an("OUT_SPIRAL_OUT", "Vortex Out", "OUT", "Trending", "SPIRAL_OUT", 0xFFE040FBL),
        // OUT - Basic (7)
        an("SLIDE_DOWN", "Slide Down", "OUT", "Basic", "SLIDE_DOWN", 0xFF40C4FFL),
        an("OUT_SLIDE_UP", "Slide Up", "OUT", "Basic", "SLIDE_UP_OUT", 0xFFFFAB40L),
        an("OUT_SLIDE_LEFT", "Slide Left", "OUT", "Basic", "SLIDE_LEFT_OUT", 0xFF00E676L),
        an("OUT_SLIDE_RIGHT", "Slide Right", "OUT", "Basic", "SLIDE_RIGHT_OUT", 0xFFFF4081L),
        an("OUT_SHRINK", "Shrink Away", "OUT", "Basic", "SHRINK_OUT", 0xFF8B5CF6L),
        an("OUT_RUBBER_OUT", "Squash Out", "OUT", "Basic", "STRETCH_OUT", 0xFFFFEA00L),
        an("OUT_ZOOM_BIG", "Blow Up Out", "OUT", "Basic", "CRASH_ZOOM_OUT", 0xFF00D4FFL),
        // OUT - Light (7)
        an("OUT_WHITE_BURN", "White Burn", "OUT", "Light", "LIGHT_FLASH_OUT", 0xFFFFF59DL),
        an("OUT_FLICKER_OFF", "Lamp Flicker", "OUT", "Light", "NEON_FLICKER", 0xFF00E5FFL),
        an("OUT_STROBE_OUT", "Strobe Exit", "OUT", "Light", "LIGHT_STROBE", 0xFFFF2D78L),
        an("OUT_PRISM_OUT", "Prism Fade", "OUT", "Light", "PRISM_FLASH", 0xFFE040FBL),
        an("OUT_SUN_BURN", "Solar Overexpose", "OUT", "Light", "WARM_FLASH", 0xFFFF9100L),
        an("OUT_LASER_OUT", "Laser Dissolve", "OUT", "Light", "LASER_SCAN_IN", 0xFF00E676L),
        an("OUT_DARK_FADE", "Cinema Dip", "OUT", "Light", "FADE_OUT", 0xFF90A4AEL),
        // OUT - Glitch (7)
        an("OUT_GLITCH_OFF", "TV Glitch Off", "OUT", "Glitch", "GLITCH_OUT", 0xFFFF2D78L),
        an("OUT_RGB_TEAR", "RGB Tear", "OUT", "Glitch", "GLITCH_SLICE_IN", 0xFF00E5FFL),
        an("OUT_TV_SHUT", "CRT Shut Down", "OUT", "Glitch", "TV_OFF_OUT", 0xFFFFFFFFL),
        an("OUT_PIXEL_OUT", "8-Bit Break", "OUT", "Glitch", "PIXEL_POP", 0xFF76FF03L),
        an("OUT_RGB_SNAP", "Chroma Snap", "OUT", "Glitch", "RGB_SNAP", 0xFFE040FBL),
        an("OUT_STATIC_OUT", "Signal Lost", "OUT", "Glitch", "GLITCH_OUT", 0xFFFFAB40L),
        an("OUT_SLICE_OUT", "Data Shred", "OUT", "Glitch", "GLITCH_SLICE_IN", 0xFF00E676L),
        // OUT - Mask (7)
        an("OUT_CIRCLE_CLOSE", "Iris Close", "OUT", "Mask", "MASK_CIRCLE_OUT", 0xFFB388FFL),
        an("OUT_SPLIT_CLOSE", "Curtain Close", "OUT", "Mask", "MASK_SPLIT_OUT", 0xFFFFAB40L),
        an("OUT_HEART_CLOSE", "Heart Close", "OUT", "Mask", "MASK_HEART_OUT", 0xFFFF4081L),
        an("OUT_DIAMOND_OUT", "Diamond Close", "OUT", "Mask", "MASK_DIAMOND_OUT", 0xFF00E676L),
        an("OUT_BLINDS_OUT", "Blinds Shut", "OUT", "Mask", "MASK_BLINDS_OUT", 0xFFFFEA00L),
        an("OUT_DIAG_CLOSE", "Diagonal Shut", "OUT", "Mask", "MASK_DIAG_OUT", 0xFF00D4FFL),
        an("OUT_WIPE_CLOSE", "Wipe Out", "OUT", "Mask", "MASK_SPLIT_OUT", 0xFFE040FBL),
        // OUT - 3D (7)
        an("OUT_3D_FLIP", "3D Flip Y", "OUT", "3D", "FLIP_3D_OUT", 0xFF8B5CF6L),
        an("OUT_3D_FLIP_X", "3D Flip X", "OUT", "3D", "FLIP_3D_X_OUT", 0xFFFF4081L),
        an("OUT_3D_FALL", "3D Fall Back", "OUT", "3D", "TILT_3D_OUT", 0xFFFFAB40L),
        an("OUT_3D_DOOR", "3D Door Shut", "OUT", "3D", "FLIP_3D_OUT", 0xFF00E5FFL),
        an("OUT_3D_SPIN", "3D Spin Away", "OUT", "3D", "SPIRAL_OUT", 0xFF00E676L),
        an("OUT_3D_SHRINK", "3D Fly Back", "OUT", "3D", "SHRINK_OUT", 0xFFE040FBL),
        an("OUT_3D_CARD", "3D Card Toss", "OUT", "3D", "TILT_3D_OUT", 0xFFFF5252L),
        // OUT - Vibration (7)
        an("OUT_SHAKE_EXIT", "Shake Out", "OUT", "Vibration", "VIBRATE_HARD", 0xFFFF5252L),
        an("OUT_QUIVER", "Quiver Fade", "OUT", "Vibration", "VIBRATE_MICRO", 0xFFFFD54FL),
        an("OUT_BASS_EXIT", "Bass Drop Out", "OUT", "Vibration", "HEARTBEAT", 0xFFFF2D78L),
        an("OUT_JELLY_OUT", "Jelly Exit", "OUT", "Vibration", "STRETCH_OUT", 0xFF00E676L),
        an("OUT_TREMOR", "Tremor Out", "OUT", "Vibration", "VIBRATE_HARD", 0xFFFF9100L),
        an("OUT_BUZZ_OFF", "Buzz Off", "OUT", "Vibration", "VIBRATE_MICRO", 0xFF00E5FFL),
        an("OUT_SNAP_EXIT", "Pulse Exit", "OUT", "Vibration", "HEARTBEAT", 0xFF8B5CF6L),

        // === COMBO (50) ===
        an("NONE", "None", "COMBO", "Trending", "NONE", 0xFF6B78A1L),
        // COMBO - Trending (8)
        an("PENDULUM", "Pendulum 1", "COMBO", "Trending", "PENDULUM", 0xFFFF2D78L),
        an("BOUNCE_BEAT", "Bounce Beat", "COMBO", "Trending", "BOUNCE_BEAT", 0xFF00D4FFL),
        an("DISTORT_RIGHT", "Wobble 3D", "COMBO", "Trending", "DISTORT_RIGHT", 0xFF8B5CF6L),
        an("ZOOM_PULSE", "Zoom Pulse", "COMBO", "Trending", "ZOOM_PULSE", 0xFF00E676L),
        an("COMBO_PEND2", "Pendulum 2", "COMBO", "Trending", "PENDULUM_FAST", 0xFFFFAB40L),
        an("COMBO_JELLY_LOOP", "Elastic Jelly", "COMBO", "Trending", "JELLY_LOOP", 0xFFE040FBL),
        an("COMBO_WAVE_BEAT", "Wave Flow", "COMBO", "Trending", "WAVE_LOOP", 0xFF40C4FFL),
        an("COMBO_SPIN_BEAT", "Orbit Spin", "COMBO", "Trending", "SPIN_3D_LOOP", 0xFFFFEA00L),
        // COMBO - Basic (7)
        an("COMBO_SWAY", "Gentle Sway", "COMBO", "Basic", "SWAY_BASIC", 0xFF40C4FFL),
        an("COMBO_BREATHE", "Cinema Breathe", "COMBO", "Basic", "BREATHE", 0xFF80D8FFL),
        an("COMBO_SLIDE_LOOP", "Slide Bounce", "COMBO", "Basic", "SLIDE_BOUNCE", 0xFFFFAB40L),
        an("COMBO_FLOAT_UP", "Levitate", "COMBO", "Basic", "LEVITATE", 0xFF00E676L),
        an("COMBO_TILT_SWAY", "Tilt Rock", "COMBO", "Basic", "PENDULUM", 0xFFFF4081L),
        an("COMBO_PULSE_SOFT", "Slow Pulse", "COMBO", "Basic", "ZOOM_PULSE", 0xFFB388FFL),
        an("COMBO_DRIFT_CAM", "Drift Pan", "COMBO", "Basic", "SWAY_BASIC", 0xFFFFD54FL),
        // COMBO - Light (7)
        an("COMBO_STROBE", "Disco Pulse", "COMBO", "Light", "LIGHT_STROBE", 0xFFFFFFFFL),
        an("COMBO_GLOW_WAVE", "Neon Breath", "COMBO", "Light", "NEON_FLICKER", 0xFF00E5FFL),
        an("COMBO_PRISM_LOOP", "Prism Cycle", "COMBO", "Light", "PRISM_FLASH", 0xFFE040FBL),
        an("COMBO_WARM_PULSE", "Solar Pulse", "COMBO", "Light", "WARM_FLASH", 0xFFFFD54FL),
        an("COMBO_LASER_BEAT", "Laser Scan", "COMBO", "Light", "LASER_SCAN_IN", 0xFF00E676L),
        an("COMBO_FLASH_BEAT", "Beat Strobe", "COMBO", "Light", "LIGHT_STROBE", 0xFFFF2D78L),
        an("COMBO_FLICKER_TV", "Lamp Buzz", "COMBO", "Light", "NEON_FLICKER", 0xFFFFAB40L),
        // COMBO - Glitch (7)
        an("COMBO_GLITCH_BEAT", "Glitch Beat", "COMBO", "Glitch", "GLITCH_COMBO", 0xFFFF2D78L),
        an("COMBO_CYBER_JOLT", "Cyber Jolt", "COMBO", "Glitch", "RGB_SNAP", 0xFF00E5FFL),
        an("COMBO_PIXEL_BEAT", "8-Bit Pulse", "COMBO", "Glitch", "PIXEL_POP", 0xFF76FF03L),
        an("COMBO_SLICE_LOOP", "Slice Glitch", "COMBO", "Glitch", "GLITCH_SLICE_IN", 0xFFE040FBL),
        an("COMBO_RGB_SHAKE", "RGB Tremor", "COMBO", "Glitch", "GLITCH_COMBO", 0xFFFF9100L),
        an("COMBO_DATA_WARP", "Data Warp", "COMBO", "Glitch", "RGB_SNAP", 0xFF00E676L),
        an("COMBO_CRT_LOOP", "CRT Flicker", "COMBO", "Glitch", "GLITCH_SLICE_IN", 0xFF40C4FFL),
        // COMBO - Mask (7)
        an("COMBO_FRAME_PULSE", "Window Pulse", "COMBO", "Mask", "MASK_PULSE", 0xFFB388FFL),
        an("COMBO_SPLIT_BEAT", "Cinema Split", "COMBO", "Mask", "MASK_SPLIT_PULSE", 0xFFFFD54FL),
        an("COMBO_HEART_BEAT", "Heart Frame", "COMBO", "Mask", "MASK_HEART_PULSE", 0xFFFF4081L),
        an("COMBO_DIAMOND_LOOP", "Diamond Beat", "COMBO", "Mask", "MASK_DIAMOND_PULSE", 0xFF00E5FFL),
        an("COMBO_BLINDS_LOOP", "Blinds Wave", "COMBO", "Mask", "MASK_BLINDS_PULSE", 0xFF00E676L),
        an("COMBO_IRIS_BEAT", "Iris Breath", "COMBO", "Mask", "MASK_PULSE", 0xFFFF9100L),
        an("COMBO_DIAG_LOOP", "Diagonal Cut", "COMBO", "Mask", "MASK_DIAG_PULSE", 0xFFE040FBL),
        // COMBO - 3D (7)
        an("FLOAT_3D", "3D Float", "COMBO", "3D", "FLOAT_3D", 0xFF8B5CF6L),
        an("COMBO_3D_SPIN", "3D Carousel", "COMBO", "3D", "SPIN_3D_LOOP", 0xFF00D4FFL),
        an("COMBO_3D_CUBE", "3D Rock Cube", "COMBO", "3D", "ROCK_3D", 0xFFFF4081L),
        an("COMBO_3D_FLIP_X", "3D Seesaw X", "COMBO", "3D", "ROCK_3D_X", 0xFF00E676L),
        an("COMBO_3D_ORBIT", "3D Gyro", "COMBO", "3D", "DISTORT_RIGHT", 0xFFFFAB40L),
        an("COMBO_3D_SWING", "3D Hinge", "COMBO", "3D", "ROCK_3D", 0xFFE040FBL),
        an("COMBO_3D_LEVITATE", "3D Hover", "COMBO", "3D", "FLOAT_3D", 0xFF40C4FFL),
        // COMBO - Vibration (7)
        an("COMBO_EARTHQUAKE", "Earthquake", "COMBO", "Vibration", "VIBRATE_HARD", 0xFFFF5252L),
        an("COMBO_BASS_VIB", "Bass Vibrate", "COMBO", "Vibration", "HEARTBEAT", 0xFFFF9100L),
        an("COMBO_MICRO_SHAKE", "Camera Buzz", "COMBO", "Vibration", "VIBRATE_MICRO", 0xFFFFEA00L),
        an("COMBO_JELLY_VIB", "Jelly Shake", "COMBO", "Vibration", "JELLY_LOOP", 0xFF00E676L),
        an("COMBO_SHOCKWAVE", "Shockwave", "COMBO", "Vibration", "BOUNCE_BEAT", 0xFF00E5FFL),
        an("COMBO_ROCK_VIB", "Heavy Metal", "COMBO", "Vibration", "PENDULUM_FAST", 0xFFFF2D78L),
        an("COMBO_TURBO_BUZZ", "Turbo Shake", "COMBO", "Vibration", "VIBRATE_HARD", 0xFFB388FFL)
    )

    // =========================================================================
    // 112+ DISTINCT FILTERS & CINEMA LUTS ACROSS 12 CAPCUT CATEGORIES
    // Bold, visibly distinct RGB curves, tint washes, contrast & vignette!
    // =========================================================================
    val allFilters: List<LutPreset> = listOf(
        flt("none", "Original", "Featured", 1.0f, 1.0f, 1.0f, 0f, 0f, 0xFF6B78A1L),

        // Featured (10)
        flt("vivid_cyan", "Clear Sky", "Featured", 0.80f, 1.15f, 1.38f, 0.22f, 0.45f, 0xFF00E5FFL, tint = 0.14f),
        flt("teal_orange", "Teal & Amber", "Featured", 1.34f, 1.02f, 0.78f, 0.32f, 0.35f, 0xFFFF8A00L, tint = 0.14f, vig = 0.25f),
        flt("velvet_rose", "Rosy Cream", "Featured", 1.28f, 0.92f, 1.14f, 0.12f, 0.22f, 0xFFFF4081L, br = 12f, tint = 0.16f),
        flt("kodak_2383", "Kodak 2383", "Featured", 1.24f, 1.06f, 0.80f, 0.38f, 0.24f, 0xFFFFB300L, vig = 0.32f),
        flt("hyper_pop", "Vivid Pop", "Featured", 1.22f, 1.20f, 1.24f, 0.36f, 0.75f, 0xFF00E676L),
        flt("feat_ice_blue", "Glacier Blue", "Featured", 0.72f, 1.04f, 1.44f, 0.26f, 0.18f, 0xFF29B6F6L, tint = 0.18f),
        flt("feat_velvet_violet", "Ultra Violet", "Featured", 1.18f, 0.78f, 1.42f, 0.28f, 0.42f, 0xFF8B5CF6L, tint = 0.18f),
        flt("feat_gold_rush", "Sun Gold", "Featured", 1.38f, 1.16f, 0.68f, 0.24f, 0.34f, 0xFFFFD54FL, tint = 0.16f),
        flt("feat_emerald_lux", "Emerald Lux", "Featured", 0.76f, 1.30f, 0.96f, 0.30f, 0.26f, 0xFF00BFA5L, tint = 0.15f, vig = 0.24f),
        flt("feat_dramatic_bw", "Drama Noir", "Featured", 1.0f, 1.0f, 1.0f, 0.72f, -1.0f, 0xFF9E9E9EL, vig = 0.45f),

        // Life (9)
        flt("life_morning", "Morning Dew", "Life", 0.92f, 1.14f, 1.24f, 0.08f, 0.20f, 0xFF81D4FAL, br = 18f, tint = 0.12f),
        flt("life_cozy", "Cozy Latte", "Life", 1.28f, 1.10f, 0.82f, 0.14f, -0.14f, 0xFFD7CCC8L, br = 10f, tint = 0.15f),
        flt("life_fresh", "Fresh Mint", "Life", 0.82f, 1.28f, 1.08f, 0.14f, 0.28f, 0xFF69F0AEL, tint = 0.14f),
        flt("life_sunbeam", "Sunday Sun", "Life", 1.36f, 1.16f, 0.72f, 0.18f, 0.30f, 0xFFFFE082L, br = 14f, tint = 0.16f),
        flt("life_clean", "Clean Vlog", "Life", 1.04f, 1.08f, 1.12f, 0.22f, 0.25f, 0xFFB3E5FCL, br = 14f),
        flt("life_sakura", "Spring Sakura", "Life", 1.30f, 0.96f, 1.18f, 0.08f, 0.24f, 0xFFFFB2C8L, br = 16f, tint = 0.18f),
        flt("life_ocean", "Beach Breeze", "Life", 0.80f, 1.18f, 1.34f, 0.16f, 0.34f, 0xFF00BCD4L, tint = 0.14f),
        flt("life_autumn", "Maple Fall", "Life", 1.38f, 0.96f, 0.68f, 0.28f, 0.32f, 0xFFE65100L, tint = 0.16f, vig = 0.22f),
        flt("life_cream", "Warm Milk", "Life", 1.18f, 1.12f, 0.96f, -0.06f, -0.12f, 0xFFFFF8E1L, br = 22f, tint = 0.14f),

        // Food (9)
        flt("food_tasty", "Tasty Warm", "Food", 1.34f, 1.12f, 0.76f, 0.28f, 0.50f, 0xFFFF9100L, tint = 0.12f),
        flt("food_espresso", "Espresso Rich", "Food", 1.22f, 0.98f, 0.72f, 0.46f, 0.15f, 0xFF6D4C41L, vig = 0.40f),
        flt("food_matcha", "Matcha Crisp", "Food", 0.88f, 1.32f, 0.84f, 0.22f, 0.38f, 0xFF8BC34AL, tint = 0.14f),
        flt("food_berry", "Berry Sweet", "Food", 1.34f, 0.86f, 1.22f, 0.20f, 0.44f, 0xFFE91E63L, tint = 0.16f),
        flt("food_citrus", "Citrus Pop", "Food", 1.36f, 1.24f, 0.66f, 0.26f, 0.55f, 0xFFFFD600L, tint = 0.14f),
        flt("food_bistro", "Paris Bistro", "Food", 1.24f, 1.04f, 0.86f, 0.32f, -0.10f, 0xFFA1887FL, vig = 0.32f),
        flt("food_sushi", "Tokyo Fresh", "Food", 0.94f, 1.12f, 1.22f, 0.24f, 0.36f, 0xFF4DD0E1L),
        flt("food_honey", "Honey Glaze", "Food", 1.40f, 1.14f, 0.70f, 0.18f, 0.38f, 0xFFFFB300L, br = 12f, tint = 0.18f),
        flt("food_chili", "Spicy Red", "Food", 1.44f, 0.88f, 0.78f, 0.34f, 0.48f, 0xFFFF3D00L, tint = 0.14f),

        // Movies (10)
        flt("anamorphic_blue", "Oppenheimer", "Movies", 0.80f, 1.02f, 1.36f, 0.34f, 0.16f, 0xFF40C4FFL, tint = 0.14f, vig = 0.30f),
        flt("blockbuster", "Dune Amber", "Movies", 1.42f, 1.06f, 0.66f, 0.40f, 0.28f, 0xFFFF6E40L, tint = 0.18f, vig = 0.32f),
        flt("movie_joker", "Emerald Grit", "Movies", 0.78f, 1.28f, 0.88f, 0.44f, 0.24f, 0xFF00897BL, tint = 0.18f, vig = 0.38f),
        flt("movie_interstellar", "Deep Space", "Movies", 0.74f, 0.92f, 1.40f, 0.42f, -0.22f, 0xFF304FFEL, tint = 0.18f, vig = 0.42f),
        flt("movie_la_la", "Dreamland", "Movies", 1.22f, 0.86f, 1.42f, 0.24f, 0.48f, 0xFF9C27B0L, tint = 0.20f),
        flt("movie_matrix", "Matrix Green", "Movies", 0.70f, 1.38f, 0.76f, 0.42f, 0.22f, 0xFF00E676L, tint = 0.22f, vig = 0.35f),
        flt("movie_madmax", "Fury Chrome", "Movies", 1.38f, 0.94f, 0.64f, 0.50f, 0.45f, 0xFFFF5722L, tint = 0.16f),
        flt("movie_gotham", "Gotham Slate", "Movies", 0.82f, 0.90f, 1.18f, 0.48f, -0.45f, 0xFF37474FL, vig = 0.48f),
        flt("movie_wes", "Grand Pastel", "Movies", 1.26f, 1.10f, 1.04f, 0.10f, 0.36f, 0xFFFF8A80L, br = 16f, tint = 0.15f),
        flt("movie_crimson", "Crimson Peak", "Movies", 1.38f, 0.78f, 0.84f, 0.42f, 0.22f, 0xFFD50000L, tint = 0.18f, vig = 0.40f),

        // Night Scene (9)
        flt("tokyo_rain", "Tokyo Rain", "Night Scene", 0.78f, 1.14f, 1.42f, 0.36f, 0.40f, 0xFF7C4DFFL, tint = 0.18f, vig = 0.30f),
        flt("night_indigo", "Midnight Blue", "Night Scene", 0.70f, 0.88f, 1.48f, 0.44f, 0.14f, 0xFF2962FFL, tint = 0.22f, vig = 0.38f),
        flt("night_street", "Street Sodium", "Night Scene", 1.42f, 1.04f, 0.66f, 0.38f, 0.32f, 0xFFFFAB00L, tint = 0.18f, vig = 0.35f),
        flt("night_emerald", "After Hours", "Night Scene", 0.72f, 1.32f, 1.18f, 0.40f, 0.30f, 0xFF00BFA5L, tint = 0.18f, vig = 0.32f),
        flt("night_violet", "Club Violet", "Night Scene", 1.26f, 0.72f, 1.46f, 0.38f, 0.45f, 0xFFAA00FFL, tint = 0.22f),
        flt("night_cyber_red", "Red District", "Night Scene", 1.46f, 0.74f, 0.88f, 0.42f, 0.36f, 0xFFFF1744L, tint = 0.20f, vig = 0.38f),
        flt("night_moon", "Moonlight", "Night Scene", 0.80f, 1.00f, 1.38f, 0.28f, -0.30f, 0xFF90CAF9L, tint = 0.16f),
        flt("night_amber", "Late Diner", "Night Scene", 1.34f, 0.96f, 0.72f, 0.36f, 0.20f, 0xFFFF6D00L, tint = 0.16f, vig = 0.36f),
        flt("night_obsidian", "Shadow Club", "Night Scene", 0.86f, 0.90f, 1.06f, 0.52f, -0.35f, 0xFF263238L, vig = 0.50f),

        // Scenery (9)
        flt("scene_alpine", "Alpine Crisp", "Scenery", 0.84f, 1.12f, 1.34f, 0.28f, 0.34f, 0xFF29B6F6L, tint = 0.10f),
        flt("golden_hour", "Golden Bloom", "Scenery", 1.38f, 1.14f, 0.68f, 0.20f, 0.32f, 0xFFFFD54FL, br = 10f, tint = 0.18f),
        flt("scene_forest", "Nordic Pine", "Scenery", 0.78f, 1.26f, 0.92f, 0.30f, -0.06f, 0xFF2E7D32L, tint = 0.16f, vig = 0.26f),
        flt("scene_desert", "Sahara Heat", "Scenery", 1.44f, 1.10f, 0.64f, 0.30f, 0.38f, 0xFFFF7043L, tint = 0.18f),
        flt("scene_iceland", "Iceland Mist", "Scenery", 0.78f, 1.06f, 1.36f, 0.16f, -0.22f, 0xFF80DEEAL, br = 12f, tint = 0.15f),
        flt("scene_tropical", "Bali Lagoon", "Scenery", 0.82f, 1.28f, 1.24f, 0.24f, 0.52f, 0xFF00E5FFL, tint = 0.12f),
        flt("scene_sunset", "Malibu Sunset", "Scenery", 1.40f, 0.92f, 1.12f, 0.24f, 0.42f, 0xFFFF4081L, tint = 0.18f),
        flt("scene_meadow", "Swiss Meadow", "Scenery", 0.96f, 1.28f, 0.84f, 0.22f, 0.36f, 0xFF66BB6AL),
        flt("scene_volcano", "Lava Horizon", "Scenery", 1.44f, 0.86f, 0.70f, 0.40f, 0.36f, 0xFFD84315L, vig = 0.35f),

        // Retro (9)
        flt("chrome_90s", "90s Film", "Retro", 1.18f, 1.08f, 0.82f, 0.26f, -0.16f, 0xFFFFAB40L, tint = 0.14f, vig = 0.26f),
        flt("sunset_vhs", "VHS Sunset", "Retro", 1.38f, 0.90f, 0.94f, 0.22f, 0.34f, 0xFFFF5252L, tint = 0.18f, vig = 0.28f),
        flt("vintage_16mm", "16mm Warm", "Retro", 1.28f, 1.10f, 0.74f, 0.24f, -0.22f, 0xFFD4A373L, tint = 0.18f, vig = 0.34f),
        flt("retro_sepia", "Antique Sepia", "Retro", 1.34f, 1.08f, 0.62f, 0.24f, -0.68f, 0xFF8D6E63L, tint = 0.22f, vig = 0.40f),
        flt("retro_polaroid", "Faded Instant", "Retro", 1.14f, 1.16f, 0.96f, -0.08f, -0.28f, 0xFFBCAAA4L, br = 20f, tint = 0.14f),
        flt("retro_lomo", "Lomo 1984", "Retro", 1.28f, 0.92f, 1.24f, 0.40f, 0.38f, 0xFFAB47BCL, vig = 0.48f),
        flt("retro_kodachrome", "Kodachrome 64", "Retro", 1.32f, 1.04f, 0.78f, 0.38f, 0.40f, 0xFFFF7043L, vig = 0.30f),
        flt("retro_teal70", "70s Disco", "Retro", 0.88f, 1.22f, 1.14f, 0.20f, -0.10f, 0xFF26A69AL, tint = 0.18f, vig = 0.28f),
        flt("retro_aged", "Old Photo", "Retro", 1.24f, 1.14f, 0.72f, 0.14f, -0.45f, 0xFFA1887FL, br = 12f, tint = 0.20f, vig = 0.42f),

        // Mono (9)
        flt("mono_leica", "Leica Mono", "Mono", 1.0f, 1.0f, 1.0f, 0.48f, -1.0f, 0xFFE0E0E0L, vig = 0.24f),
        flt("mono_noir", "High Contrast B&W", "Mono", 1.0f, 1.0f, 1.0f, 0.78f, -1.0f, 0xFF9E9E9EL, vig = 0.48f),
        flt("mono_silver", "Silver Matte", "Mono", 0.98f, 1.00f, 1.04f, 0.14f, -0.98f, 0xFFCFD8DCL, br = 22f),
        flt("mono_carbon", "Carbon Ink", "Mono", 0.96f, 0.98f, 1.00f, 0.62f, -1.0f, 0xFF424242L, br = -14f, vig = 0.42f),
        flt("mono_selenium", "Blue Steel B&W", "Mono", 0.82f, 0.96f, 1.24f, 0.44f, -0.88f, 0xFF78909CL, tint = 0.16f),
        flt("mono_warm_bw", "Warm Platinum", "Mono", 1.16f, 1.04f, 0.84f, 0.36f, -0.86f, 0xFFBCAAA4L, tint = 0.14f),
        flt("mono_newspaper", "Press Print", "Mono", 1.0f, 1.0f, 1.0f, 0.56f, -1.0f, 0xFFB0BEC5L, br = 10f),
        flt("mono_infrared", "Infrared Glow", "Mono", 1.32f, 0.84f, 0.94f, 0.50f, -0.82f, 0xFFFF8A80L, br = 14f, tint = 0.12f),
        flt("mono_charcoal", "Charcoal", "Mono", 0.94f, 0.94f, 0.94f, 0.68f, -1.0f, 0xFF616161L, vig = 0.54f),

        // Style (9)
        flt("deep_slate", "Dark Forest", "Style", 0.78f, 0.98f, 1.18f, 0.40f, -0.36f, 0xFF455A64L, tint = 0.16f, vig = 0.36f),
        flt("shadow_matte", "Matte Noir", "Style", 0.92f, 0.92f, 1.02f, 0.22f, -0.44f, 0xFF78909CL, br = 14f, vig = 0.34f),
        flt("style_pastel", "Pastel Dream", "Style", 1.22f, 1.12f, 1.28f, -0.06f, 0.26f, 0xFFF48FB1L, br = 24f, tint = 0.18f),
        flt("style_teal_pop", "Aqua Editorial", "Style", 0.72f, 1.28f, 1.32f, 0.32f, 0.42f, 0xFF00ACC1L, tint = 0.18f),
        flt("style_infrared", "Infrared Pink", "Style", 1.48f, 0.72f, 1.24f, 0.30f, 0.52f, 0xFFFF4081L, tint = 0.24f),
        flt("style_duotone_cy", "Duo Cyan-Gold", "Style", 1.16f, 1.26f, 1.36f, 0.38f, 0.48f, 0xFF00E5FFL, tint = 0.20f),
        flt("style_bleach", "Bleach Bypass", "Style", 1.02f, 1.00f, 0.96f, 0.58f, -0.60f, 0xFFB0BEC5L, vig = 0.36f),
        flt("style_royal", "Royal Indigo", "Style", 0.84f, 0.80f, 1.48f, 0.34f, 0.30f, 0xFF536DFEL, tint = 0.22f),
        flt("style_terracotta", "Terracotta", "Style", 1.40f, 0.94f, 0.72f, 0.28f, 0.18f, 0xFFD84315L, tint = 0.18f),

        // Portrait (9)
        flt("silk_skin", "Soft Glow", "Portrait", 1.14f, 1.06f, 1.00f, 0.04f, 0.12f, 0xFFFFCCBCL, br = 18f, tint = 0.10f),
        flt("port_peach", "Peach Milk", "Portrait", 1.28f, 1.06f, 0.96f, 0.08f, 0.22f, 0xFFFFAB91L, br = 16f, tint = 0.16f),
        flt("port_porcelain", "Porcelain", "Portrait", 1.02f, 1.08f, 1.18f, 0.06f, -0.14f, 0xFFECEFF1L, br = 24f, tint = 0.10f),
        flt("port_bronze", "Golden Tan", "Portrait", 1.34f, 1.08f, 0.78f, 0.24f, 0.28f, 0xFFFFB74DL, tint = 0.16f),
        flt("port_fashion", "Vogue Studio", "Portrait", 1.10f, 1.02f, 1.06f, 0.36f, -0.18f, 0xFFCFD8DCL, vig = 0.30f),
        flt("port_rose", "Blush Pink", "Portrait", 1.30f, 0.92f, 1.14f, 0.10f, 0.24f, 0xFFF06292L, br = 12f, tint = 0.16f),
        flt("port_sunny", "Sunlit Skin", "Portrait", 1.32f, 1.14f, 0.82f, 0.16f, 0.26f, 0xFFFFE082L, br = 12f, tint = 0.14f),
        flt("port_cool_studio", "Cool Editorial", "Portrait", 0.88f, 1.06f, 1.24f, 0.24f, -0.06f, 0xFF80D8FFL, tint = 0.12f),
        flt("port_velvet", "Velvet Mood", "Portrait", 1.18f, 0.94f, 1.12f, 0.32f, -0.12f, 0xFF9575CDL, vig = 0.36f),

        // Neon (10)
        flt("cyberpunk_neon", "Cyber Neon", "Neon", 0.78f, 1.14f, 1.46f, 0.34f, 0.56f, 0xFF00E5FFL, tint = 0.20f),
        flt("magenta_pulse", "Magenta Pulse", "Neon", 1.42f, 0.72f, 1.36f, 0.32f, 0.54f, 0xFFFF2E93L, tint = 0.22f),
        flt("vapor_wave", "Miami Neon", "Neon", 1.32f, 0.78f, 1.46f, 0.30f, 0.62f, 0xFFE040FBL, tint = 0.22f),
        flt("neon_acid", "Acid Lime", "Neon", 0.84f, 1.46f, 0.74f, 0.36f, 0.58f, 0xFF76FF03L, tint = 0.20f),
        flt("neon_laser_blue", "Laser Blue", "Neon", 0.66f, 1.06f, 1.54f, 0.38f, 0.48f, 0xFF00B0FFL, tint = 0.24f),
        flt("neon_plasma", "Plasma Orange", "Neon", 1.50f, 0.96f, 0.64f, 0.38f, 0.56f, 0xFFFF6D00L, tint = 0.20f),
        flt("neon_toxic", "Toxic Mint", "Neon", 0.68f, 1.42f, 1.16f, 0.34f, 0.50f, 0xFF1DE9B6L, tint = 0.20f),
        flt("neon_hot_pink", "Hyper Pink", "Neon", 1.48f, 0.70f, 1.18f, 0.34f, 0.58f, 0xFFFF1744L, tint = 0.22f),
        flt("neon_ultraviolet", "UV Blacklight", "Neon", 1.06f, 0.68f, 1.54f, 0.42f, 0.52f, 0xFF651FFFL, tint = 0.26f),
        flt("neon_electric_gold", "Volt Yellow", "Neon", 1.44f, 1.36f, 0.58f, 0.34f, 0.55f, 0xFFFFEA00L, tint = 0.18f),

        // Cinema LUTs (10)
        flt("fuji_eterna", "Fuji Eterna", "Cinema LUTs", 0.92f, 1.12f, 1.08f, 0.18f, -0.14f, 0xFF26A69AL, tint = 0.10f),
        flt("blade_noir", "Blade Noir", "Cinema LUTs", 0.74f, 0.92f, 1.38f, 0.46f, -0.28f, 0xFF536DFEL, tint = 0.18f, vig = 0.40f),
        flt("arctic_glass", "Arctic Glass", "Cinema LUTs", 0.76f, 1.10f, 1.40f, 0.22f, 0.10f, 0xFF80D8FFL, tint = 0.16f),
        flt("lut_arri_log", "ARRI Alexa", "Cinema LUTs", 1.12f, 1.06f, 0.96f, 0.28f, 0.14f, 0xFF90CAF9L, vig = 0.22f),
        flt("lut_red_dragon", "RED Dragon", "Cinema LUTs", 1.28f, 0.98f, 0.86f, 0.42f, 0.26f, 0xFFE53935L, vig = 0.30f),
        flt("lut_sony_slog3", "Sony S-Log3", "Cinema LUTs", 0.94f, 1.08f, 1.18f, 0.30f, 0.18f, 0xFF42A5F5L),
        flt("lut_imax70", "IMAX 70mm", "Cinema LUTs", 1.22f, 1.06f, 0.84f, 0.44f, 0.30f, 0xFFFFB300L, vig = 0.34f),
        flt("lut_panavision", "Panavision", "Cinema LUTs", 0.86f, 1.06f, 1.26f, 0.36f, -0.08f, 0xFF26C6DAL, tint = 0.14f, vig = 0.28f),
        flt("lut_cinestill", "CineStill 800T", "Cinema LUTs", 0.84f, 1.14f, 1.34f, 0.34f, 0.28f, 0xFF00E5FFL, tint = 0.16f, vig = 0.32f),
        flt("lut_kodak_vision", "Vision3 500T", "Cinema LUTs", 1.18f, 1.02f, 1.16f, 0.32f, 0.16f, 0xFF7E57C2L, tint = 0.14f, vig = 0.28f)
    )
}
