package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

object StudioCatalog {

    val aspectRatios = listOf("9:16", "16:9", "1:1", "4:5", "2.39:1")
    val exportResolutions = listOf("720p", "1080p", "2K", "4K")
    val exportFpsOptions = listOf(30L, 60L, 120L)
    val exportFormats = listOf(
        "MP4_H264" to "MP4 (H.264 Ultra-Fast)",
        "MP4_HEVC" to "MP4 (H.265 4K Pro)",
        "LOSSLESS" to "Lossless Master",
        "GIF" to "Animated GIF"
    )
    val maskShapes = listOf("NONE", "SPLIT", "FILMSTRIP", "CIRCLE", "RECTANGLE", "VIGNETTE", "HEART", "STAR")
    val blendModes = listOf("NORMAL", "SCREEN", "OVERLAY", "MULTIPLY", "LIGHTEN")
    val canvasBgModes = listOf("BLACK", "BLUR", "COLOR", "GRADIENT")
    val canvasColors = listOf(
        0xFF000000L, 0xFF141418L, 0xFFFFFFFFL, 0xFF00D4FFL,
        0xFFFF2D78L, 0xFF8B5CF6L, 0xFFFFB020L, 0xFF00D68FL, 0xFF1B3B6FL
    )
    val captionStyles = listOf(
        "NEON_KINETIC" to "Neon Kinetic",
        "YELLOW_POP" to "CapCut Yellow",
        "BOLD_REELS" to "Bold Reels",
        "STROKE_WHITE" to "Clean Stroke",
        "CINEMA" to "Cinema Sub",
        "GLITCH_TITLE" to "Glitch Title",
        "MINIMAL_GLASS" to "Glass Pill"
    )
    val textAnimations = listOf(
        "NONE" to "None",
        "TYPEWRITER" to "Typewriter",
        "BOUNCE" to "Bounce In",
        "FADE" to "Fade",
        "GLOW_PULSE" to "Neon Pulse",
        "ZOOM_POP" to "Zoom Pop"
    )
    val textColors = listOf(
        0xFFFFFFFFL, 0xFFFFE600L, 0xFF00D4FFL, 0xFFFF2D78L,
        0xFF00E676L, 0xFFFF9100L, 0xFFB388FFL, 0xFF000000L
    )
    val translationLanguages = listOf(
        "Hindi", "Spanish", "English", "Japanese", "French", "Korean", "Arabic", "German", "Portuguese"
    )

    val speedCurves: List<SpeedCurvePreset> = listOf(
        SpeedCurvePreset("NONE", "None", listOf(0.5f, 0.5f, 0.5f, 0.5f, 0.5f), 1.0),
        SpeedCurvePreset("MONTAGE", "Montage", listOf(0.9f, 0.3f, 0.3f, 0.85f, 0.95f), 1.35),
        SpeedCurvePreset("HERO", "Hero Time", listOf(0.8f, 0.95f, 0.2f, 0.25f, 0.9f), 0.75),
        SpeedCurvePreset("BULLET", "Bullet", listOf(0.95f, 0.25f, 0.2f, 0.25f, 0.95f), 0.65),
        SpeedCurvePreset("JUMP_CUT", "Jump Cut", listOf(0.9f, 0.35f, 0.95f, 0.35f, 0.9f), 1.5),
        SpeedCurvePreset("FLASH_IN", "Flash In", listOf(1.0f, 0.7f, 0.45f, 0.45f, 0.45f), 1.2),
        SpeedCurvePreset("FLASH_OUT", "Flash Out", listOf(0.45f, 0.45f, 0.5f, 0.8f, 1.0f), 1.25)
    )

    val clipAnimations: List<AnimationPreset> get() = CapCutMediaCatalog.clipAnimations

    val stickers: List<StickerPreset> = listOf(
        StickerPreset("stk_rec", "REC Frame", "● REC 4K", "Cinema", "STROKE_WHITE", 0xFFFF3B30L),
        StickerPreset("stk_sub", "Subscribe", "▶ SUBSCRIBE", "Social", "BOLD_REELS", 0xFFFF2D78L),
        StickerPreset("stk_like", "Like & Follow", "♥ FOLLOW", "Social", "NEON_KINETIC", 0xFF00D4FFL),
        StickerPreset("stk_fire", "Fire", "🔥 LIT", "Trending", "YELLOW_POP", 0xFFFF9100L),
        StickerPreset("stk_sparkle", "Sparkle", "✦ MAGIC ✦", "Trending", "NEON_KINETIC", 0xFF00D4FFL),
        StickerPreset("stk_100", "100%", "💯 100%", "Trending", "YELLOW_POP", 0xFFFFE600L),
        StickerPreset("stk_new", "NEW Drop", "★ NEW ★", "Promo", "BOLD_REELS", 0xFFFF2D78L),
        StickerPreset("stk_arrow", "Swipe Up", "⬆ WATCH THIS", "Social", "MINIMAL_GLASS", 0xFFFFFFFFL),
        StickerPreset("stk_vhs", "VHS Date", "PLAY ▶ 1998", "Retro", "CINEMA", 0xFF00E676L),
        StickerPreset("stk_crown", "VIP Crown", "👑 PRO", "Trending", "YELLOW_POP", 0xFFFFB020L)
    )

    val soundEffects: List<SfxPreset> = listOf(
        SfxPreset("sfx_whoosh", "Hyper Whoosh", "Transition", "0.6s"),
        SfxPreset("sfx_bass", "808 Bass Drop", "Beat", "1.4s"),
        SfxPreset("sfx_riser", "Cinema Riser", "Tension", "2.0s"),
        SfxPreset("sfx_glitch", "Cyber Glitch", "Tech", "0.5s"),
        SfxPreset("sfx_shutter", "Camera Click", "Snap", "0.3s"),
        SfxPreset("sfx_pop", "Bubble Pop", "UI", "0.2s"),
        SfxPreset("sfx_boom", "Trailer Boom", "Cinema", "1.8s"),
        SfxPreset("sfx_vinyl", "Tape Rewind", "Retro", "0.8s")
    )

    val luts: List<LutPreset> get() = CapCutMediaCatalog.filters
    val filterCategories: List<String> get() = CapCutMediaCatalog.filterCategories
    val filters: List<LutPreset> get() = CapCutMediaCatalog.filters
    val visualEffects: List<VisualEffectPreset> get() = CapCutMediaCatalog.visualEffects
    val transitions: List<TransitionPreset> get() = CapCutMediaCatalog.transitions

    val audioEffects: List<AudioEffectPreset> = listOf(
        AudioEffectPreset("studio_clean", "Normal", "Original studio tone", 1.0f),
        AudioEffectPreset("deep_voice", "Deep", "Rich cinematic bass voice", 0.84f),
        AudioEffectPreset("chipmunk", "High", "Playful high pitch", 1.32f),
        AudioEffectPreset("podcast_crisp", "Mic Hog", "Crisp broadcast vocal", 1.0f),
        AudioEffectPreset("lofi_vinyl", "Vinyl", "Warm lo-fi analog", 0.97f),
        AudioEffectPreset("hall_reverb", "Echo", "Concert hall reverb", 1.0f),
        AudioEffectPreset("robot_synth", "Synth", "Futuristic vocoder", 1.05f)
    )

    val templates: List<ArixoTemplate> = listOf(
        ArixoTemplate(
            id = "tpl_neon_reels",
            title = "Neon Tokyo Velocity",
            category = "Reels",
            aspectRatio = "9:16",
            durationMs = 15000L,
            clipSlots = 4,
            bpm = 128,
            activeLut = "cyberpunk_neon",
            activeEffect = "neon_glow",
            activeTransition = "whip_pan",
            coverPreset = "neon_reels",
            coverResId = R.drawable.img_tpl_neon_reels_1797260553221,
            sampleCaptions = listOf(
                "NIGHTFALL IN MOTION",
                "SYNCHRONIZED TO EVERY BEAT",
                "BUILT IN ARIXOCUT 4K"
            ),
            description = "Beat-synced velocity speed ramps with Cyber Neon LUT, whip-pan transitions, and glowing kinetic typography."
        ),
        ArixoTemplate(
            id = "tpl_alpine_cinema",
            title = "Alpine Horizon 2.39:1",
            category = "Travel",
            aspectRatio = "16:9",
            durationMs = 20000L,
            clipSlots = 3,
            bpm = 96,
            activeLut = "teal_orange",
            activeEffect = "anamorphic_flare",
            activeTransition = "cross_dissolve",
            coverPreset = "cinematic_travel",
            coverResId = R.drawable.img_tpl_cinematic_travel_1797260555794,
            sampleCaptions = listOf(
                "ABOVE THE CLOUDS",
                "CHASING GOLDEN TWILIGHT",
                "EXPEDITION 2026"
            ),
            description = "Theatrical teal-and-amber travel film grade with anamorphic flare, smooth 0.5x slow-motion, and cinema subtitles."
        ),
        ArixoTemplate(
            id = "tpl_wedding_bloom",
            title = "Golden Hour Vows",
            category = "Wedding",
            aspectRatio = "9:16",
            durationMs = 18000L,
            clipSlots = 4,
            bpm = 84,
            activeLut = "golden_hour",
            activeEffect = "film_halation",
            activeTransition = "light_sweep",
            coverPreset = "wedding_film",
            coverResId = R.drawable.img_tpl_wedding_film_1797260552799,
            sampleCaptions = listOf(
                "FOREVER BEGINS TODAY",
                "GOLDEN SUNSET MEMORIES",
                "A TIMELESS FILM"
            ),
            description = "Dreamy warm film halation with golden bloom LUT, light-sweep transitions, and romantic slow-motion pacing."
        ),
        ArixoTemplate(
            id = "tpl_cyber_glitch",
            title = "Glitch Pulse Promo",
            category = "Cyberpunk",
            aspectRatio = "9:16",
            durationMs = 12000L,
            clipSlots = 5,
            bpm = 140,
            activeLut = "magenta_pulse",
            activeEffect = "glitch_rgb",
            activeTransition = "glitch_flash",
            coverPreset = "neon_reels",
            coverResId = R.drawable.img_tpl_neon_reels_1797260553221,
            sampleCaptions = listOf(
                "NEXT-GEN DROP",
                "ULTRA 120FPS RENDER",
                "EXPERIENCE THE FUTURE"
            ),
            description = "High-energy 140 BPM promo edit with RGB chromatic glitch, flash transitions, and magenta pulse grading."
        ),
        ArixoTemplate(
            id = "tpl_birthday_spark",
            title = "Stardust Celebration",
            category = "Birthday",
            aspectRatio = "9:16",
            durationMs = 15000L,
            clipSlots = 4,
            bpm = 118,
            activeLut = "kodak_2383",
            activeEffect = "stardust_bloom",
            activeTransition = "zoom_warp",
            coverPreset = "wedding_film",
            coverResId = R.drawable.img_tpl_wedding_film_1797260552799,
            sampleCaptions = listOf(
                "CHEERS TO ANOTHER CHAPTER",
                "UNFORGETTABLE MOMENTS",
                "HAPPY BIRTHDAY!"
            ),
            description = "Warm Kodak 2383 film look paired with stardust particle bloom and upbeat zoom-warp transitions."
        ),
        ArixoTemplate(
            id = "tpl_director_reel",
            title = "Blade Noir Trailer",
            category = "Cinematic",
            aspectRatio = "2.39:1",
            durationMs = 24000L,
            clipSlots = 4,
            bpm = 104,
            activeLut = "blade_noir",
            activeEffect = "3d_parallax",
            activeTransition = "film_burn",
            coverPreset = "cinematic_travel",
            coverResId = R.drawable.img_tpl_cinematic_travel_1797260555794,
            sampleCaptions = listOf(
                "IN A WORLD OF LIGHT",
                "EVERY FRAME COUNTS",
                "DIRECTED ON MOBILE"
            ),
            description = "Widescreen anamorphic cinema trailer with Blade Noir LUT, 3D parallax keyframes, and 35mm film burns."
        )
    )

    fun findLut(id: String): LutPreset =
        com.example.engine.CustomLutEngine.findHollywoodLutPreset(id)
            ?: luts.firstOrNull { it.id == id }
            ?: filters.firstOrNull { it.id == id }
            ?: luts.first()

    fun findEffect(id: String): VisualEffectPreset =
        visualEffects.firstOrNull { it.id == id } ?: visualEffects.first()

    fun findTransition(id: String): TransitionPreset =
        transitions.firstOrNull { it.id == id } ?: transitions.first()

    @DrawableRes
    fun coverDrawableFor(preset: String?): Int = when (preset) {
        "neon_reels" -> R.drawable.img_tpl_neon_reels_1797260553221
        "cinematic_travel" -> R.drawable.img_tpl_cinematic_travel_1797260555794
        "wedding_film" -> R.drawable.img_tpl_wedding_film_1797260552799
        else -> R.drawable.img_studio_hero_1797260550803
    }
}
