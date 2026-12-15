package com.example.data.model

/**
 * Extended Pro Filters & Cinema LUTs Library (416+ additional unique, zero-duplicate filters).
 * Combined with CapCutFiltersTransitionsCatalog (112), Arixocut ships 528+ genuinely distinct
 * filters & cinema LUTs across all 12 categories — each with its own unique color grading matrix
 * (redScale, greenScale, blueScale, contrast, saturation, brightnessOffset, tintAlpha, vignetteStrength).
 */
object CapCutFiltersExtendedCatalog {

    private data class FilterCategorySpec(
        val category: String,
        val baseR: Float,
        val baseG: Float,
        val baseB: Float,
        val baseContrast: Float,
        val baseSat: Float,
        val baseBright: Float,
        val baseTint: Float,
        val baseVig: Float,
        val swatches: List<Long>,
        val names: List<String>
    )

    private val specs: List<FilterCategorySpec> = listOf(
        // 1. Featured (36)
        FilterCategorySpec(
            "Featured", 1.08f, 1.02f, 0.98f, 0.16f, 0.14f, 4f, 0.10f, 0.14f,
            listOf(0xFF00D4FFL, 0xFFFFB74DL, 0xFFFF4081L, 0xFF80CBC4L, 0xFFB388FFL, 0xFFFFD54FL),
            listOf(
                "Arixo Prime", "Velvet Clear", "Crisp Viral", "Golden Vogue",
                "Editorial Pop", "Crystal Clean", "Silk Contrast", "Studio Fresh",
                "Luxe Matte", "Hyper Clarity", "Radiant Tone", "Prism Balance",
                "Amber Glow", "Azure Pop", "Coral Vibe", "Ivory Silk",
                "Aura Clean", "Iconic Grade", "Urban Clean", "Pro Natural",
                "Soft Contrast", "Vivid Dream", "Sunlit Crisp", "Cool Editorial",
                "Warm Signature", "Deep Velvet", "Glossy Reel", "Pearl Glow",
                "Platinum Tone", "Bright Studio", "Satin Film", "Chroma Pure",
                "Pure Daylight", "Trend Glow", "Master Look", "Signature 26"
            )
        ),
        // 2. Life (34)
        FilterCategorySpec(
            "Life", 1.06f, 1.04f, 0.96f, 0.08f, 0.08f, 8f, 0.08f, 0.08f,
            listOf(0xFFFFCC80L, 0xFFA5D6A7L, 0xFF90CAF9L, 0xFFF48FB1L, 0xFFFFE082L),
            listOf(
                "Morning Coffee", "Sunday Walk", "Window Light", "Cozy Home",
                "Daily Diary", "Cafe Latte", "Warm Blanket", "Spring Breeze",
                "City Commute", "Park Picnic", "Balcony Sun", "Fresh Linen",
                "Weekend Trip", "Rainy Cafe", "Bookstore", "Oat Milk",
                "Soft Morning", "Afternoon Tea", "Cotton Sky", "Minimal Home",
                "Bakery Glow", "Warm Kitchen", "Breezy Day", "Calm Routine",
                "Vanilla Cream", "Sunny Desk", "Garden Stroll", "Honey Toast",
                "Maple Street", "Quiet Porch", "Summer Bike", "Early Train",
                "Cozy Reading", "Light Breeze"
            )
        ),
        // 3. Food (34)
        FilterCategorySpec(
            "Food", 1.15f, 1.05f, 0.88f, 0.18f, 0.28f, 6f, 0.12f, 0.12f,
            listOf(0xFFFF8A65L, 0xFFFFCA28L, 0xFFEF5350L, 0xFF66BB6AL, 0xFFFF7043L),
            listOf(
                "Espresso Rich", "Matcha Fresh", "Caramel Glaze", "Spicy Chili",
                "Fresh Berry", "Crispy Golden", "Bistro Warm", "Sushi Clean",
                "Ramen Steam", "Citrus Zest", "Honey Drizzle", "Truffle Dark",
                "Gelato Pastel", "Pizza Oven", "Avocado Pop", "Mango Lush",
                "Saffron Spice", "Cocoa Velvet", "Croissant Gold", "Street Food",
                "Dim Sum Soft", "Taco Fiesta", "Smoky BBQ", "Peach Tart",
                "Mint Cooler", "Cinnamon Roll", "Berry Jam", "Waffle Crisp",
                "Olive Grove", "Paprika Pop", "Mocha Swirl", "Gourmet Shine",
                "Chef Table", "Sweet Crumb"
            )
        ),
        // 4. Movies (36)
        FilterCategorySpec(
            "Movies", 0.98f, 1.02f, 1.12f, 0.28f, -0.05f, -6f, 0.16f, 0.34f,
            listOf(0xFF00838FL, 0xFFFF8F00L, 0xFF37474FL, 0xFF5D4037L, 0xFF283593L, 0xFF2E7D32L),
            listOf(
                "Teal Blockbuster", "Dune Amber", "Blade Shadow", "Paris Romance",
                "Tokyo Drift", "Thriller Cold", "Sci-Fi Steel", "Western Dust",
                "Gothic Indigo", "Espionage Grey", "Indie 35mm", "Drama Contrast",
                "Noir Rain", "Heist Emerald", "Ocean Deep", "Space Odyssey",
                "Royal Drama", "Desert Mirage", "Arctic Mission", "Crime Shadow",
                "Festival Film", "Anamorphic Gold", "Midnight Drama", "Action Grit",
                "Heroic Teal", "Suspense Blue", "Classic Epic", "Biopic Warm",
                "Sundance Soft", "Box Office", "Director Cut", "IMAX Depth",
                "Silver Screen II", "Cinema Scope", "Dramatic Sky", "Final Reel"
            )
        ),
        // 5. Night Scene (34)
        FilterCategorySpec(
            "Night Scene", 0.90f, 0.98f, 1.24f, 0.26f, 0.18f, -10f, 0.22f, 0.36f,
            listOf(0xFF1E88E5L, 0xFF7C4DFFL, 0xFF00E5FFL, 0xFFFF2D78L, 0xFF26C6DAL),
            listOf(
                "Midnight Blue", "Neon Rain", "Streetlight Gold", "Skyline Glow",
                "Moonlit Haze", "Subway Cyan", "Afterhours", "Starry Indigo",
                "Club Violet", "Night Market", "Electric Dusk", "Obsidian Glow",
                "Harbor Lights", "Highway Blur", "Twilight Mist", "Dark Sapphire",
                "Downtown Neon", "Lunar Silver", "Blue Hour Pro", "Velvet Night",
                "Urban Pulse", "Lantern Night", "Deep Cosmos", "Cobalt Street",
                "Cyber Alley", "Nightfall Cool", "Dusk Magenta", "Shadow Cyan",
                "Neon Wet Road", "Late Drive", "Aurora Night", "Starlight Deep",
                "Dark Chrome", "Night Pulse"
            )
        ),
        // 6. Scenery (36)
        FilterCategorySpec(
            "Scenery", 1.02f, 1.10f, 1.08f, 0.16f, 0.24f, 4f, 0.10f, 0.12f,
            listOf(0xFF29B6F6L, 0xFF66BB6AL, 0xFFFFA726L, 0xFF26A69AL, 0xFFAB47BCL),
            listOf(
                "Alpine Fresh", "Emerald Forest", "Maldives Aqua", "Canyon Rust",
                "Nordic Fjord", "Sahara Gold", "Tropical Palm", "Glacier Ice",
                "Autumn Maple", "Lavender Field", "Pacific Coast", "Volcano Ash",
                "Savanna Sun", "Misty Highlands", "Cherry Blossom", "Coral Reef",
                "Sunset Ridge", "Meadow Dew", "Redwood Deep", "Horizon Blue",
                "Desert Bloom", "Cliffside Wind", "Lake Mirror", "Tundra Crisp",
                "Golden Valley", "Monsoon Lush", "Island Breeze", "Summit Clear",
                "Bamboo Grove", "Cove Turquoise", "Prairie Warm", "Cloud Peak",
                "Waterfall Mist", "Pine Ridge", "Coastal Gold", "Wildflower"
            )
        ),
        // 7. Retro (36)
        FilterCategorySpec(
            "Retro", 1.16f, 1.04f, 0.80f, 0.12f, -0.18f, 10f, 0.18f, 0.30f,
            listOf(0xFFD4A373L, 0xFFBC6C25L, 0xFF8D6E63L, 0xFFFFB74DL, 0xFFA1887FL),
            listOf(
                "Kodak 1978", "Fuji 400H", "Polaroid 600", "Super8 Warm",
                "VHS 1989", "Sepia Antique", "Faded Cassette", "70s Disco",
                "80s Arcade", "90s Grunge", "Analog Amber", "Dusty Postcard",
                "Lomo Chrome", "Portra Soft", "Cinestill 800", "Ektar Punch",
                "Brownie Cam", "Disposable 98", "Old Vinyl", "Amber Attic",
                "Faded Denim", "Retro Diner", "Rusty Film", "Vintage Motel",
                "Classic Agfa", "Warm Grain 75", "Golden Era", "Nostalgia 92",
                "Sunbleached", "Matte Sepia", "Pastel 80s", "Velvia Vintage",
                "Memory Lane", "Old Cinema", "Warm Scrapbook", "Time Capsule"
            )
        ),
        // 8. Mono (34)
        FilterCategorySpec(
            "Mono", 1.00f, 1.00f, 1.00f, 0.32f, -1.00f, -4f, 0.04f, 0.32f,
            listOf(0xFFE0E0E0L, 0xFF9E9E9EL, 0xFF616161L, 0xFFBDBDBDL, 0xFF424242L),
            listOf(
                "Leica Mono", "Tri-X 400", "Ilford HP5", "Noir Shadows",
                "High Key White", "Charcoal Matte", "Silver Gelatin", "Graphite Crisp",
                "Newspaper Ink", "Platinum B&W", "Dramatic Ash", "Soft Pewter",
                "Velvet Carbon", "Street Mono", "Portrait Silver", "Contrast Noir",
                "Steel Grain", "Moonstone B&W", "Obsidian Mono", "Chalk Matte",
                "Classic 1950", "Deep Ink", "Crisp Slate", "Hazy Silver",
                "Editorial B&W", "Gallery Print", "Smoky Mono", "Hard Punch B&W",
                "Soft Documentary", "Silent Film", "Minimal Grey", "Rich Ebony",
                "Shadow Study", "Pure Monochrome"
            )
        ),
        // 9. Style (34)
        FilterCategorySpec(
            "Style", 1.12f, 0.94f, 1.18f, 0.22f, 0.22f, 2f, 0.20f, 0.18f,
            listOf(0xFFE040FBL, 0xFF00E5FFL, 0xFFFF6D00L, 0xFF7C4DFFL, 0xFF00E676L),
            listOf(
                "Vaporwave Pink", "Pop Art Cyan", "Anime Sky", "Dreamcore Haze",
                "Y2K Chrome", "Acid Lime", "Candy Pop", "Cyber Manga",
                "Pastel Goth", "Duotone Mint", "Infrared Red", "Hologram Tint",
                "Peach Vapor", "Electric Pop", "Comic Vivid", "Synth Sunset",
                "Indigo Dream", "Bubblegum", "Chroma Shift", "Ultraviolet",
                "Graphic Bold", "Hyper Pop", "Lo-Fi Violet", "Retro Wave",
                "Art Deco Gold", "Bauhaus Pop", "Glitch Tint", "Surreal Teal",
                "Magenta Crush", "Prism Art", "Fantasy Mist", "Neon Pastel",
                "Editorial Acid", "Studio Avant"
            )
        ),
        // 10. Portrait (34)
        FilterCategorySpec(
            "Portrait", 1.08f, 1.03f, 0.98f, 0.06f, 0.06f, 10f, 0.08f, 0.12f,
            listOf(0xFFFFCCBCL, 0xFFF8BBD0L, 0xFFFFE0B2L, 0xFFD7CCC8L, 0xFFFFAB91L),
            listOf(
                "Porcelain Skin", "Peach Glow", "Rosewood Soft", "Beauty Studio",
                "Honey Tan", "Creamy Light", "Runway Crisp", "Bridal Glow",
                "Editorial Skin", "Warm Champagne", "Soft Silk", "Natural Blush",
                "Golden Skin", "Fresh Dew", "Pearl Beauty", "Vogue Matte",
                "Velvet Cheek", "Sun Kissed", "Ivory Portrait", "Apricot Soft",
                "Clean Beauty", "Glow Filter", "Fashion Crisp", "Soft Rim",
                "Caramel Skin", "Petal Blush", "Daylight Face", "Studio Softbox",
                "Luminous Skin", "Warm Ivory", "Delicate Rose", "Model Grade",
                "Chiffon Light", "Portrait Luxe"
            )
        ),
        // 11. Neon (34)
        FilterCategorySpec(
            "Neon", 0.96f, 0.94f, 1.28f, 0.30f, 0.42f, -6f, 0.26f, 0.28f,
            listOf(0xFF00E5FFL, 0xFFFF2D78L, 0xFFD500F9L, 0xFF00E676L, 0xFFFFEA00L),
            listOf(
                "Cyberpunk 2099", "Laser Magenta", "Hyper Cyan", "Plasma Violet",
                "Acid Emerald", "Electric Volt", "Tokyo Arcade", "Neon Crimson",
                "Synthwave 84", "Holo Blue", "Ultraviolet Glow", "Rave Pink",
                "Quantum Cyan", "Matrix Green", "Flux Orange", "Neon Indigo",
                "Nightclub Pink", "Laser Lime", "Cyber Coral", "Turbo Violet",
                "Chrome Neon", "Disco Aqua", "Pulse Ruby", "Voltage Yellow",
                "Future Teal", "Spectrum Glow", "Glitch Cyan", "Plasma Rose",
                "Hyper Berry", "Neon Sapphire", "Bio Lime", "Vortex Purple",
                "Arcade Magenta", "Gridline Cyan"
            )
        ),
        // 12. Cinema LUTs (34)
        FilterCategorySpec(
            "Cinema LUTs", 1.04f, 1.01f, 1.06f, 0.26f, 0.08f, -4f, 0.14f, 0.26f,
            listOf(0xFF00ACC1L, 0xFFFFB300L, 0xFF5C6BC0L, 0xFF8D6E63L, 0xFF26A69AL),
            listOf(
                "ARRI LogC Rec709", "RED IPP2 Filmic", "Sony S-Log3 Pro", "Canon C-Log2",
                "Blackmagic Film", "Kodak 2383 Warm", "Kodak 2383 Cool", "Fuji 3513 Print",
                "Deakins Shadow", "Nolan Steel", "Villeneuve Sand", "Fincher Emerald",
                "Wes Pastel LUT", "Tarantino Gold", "A24 Indie Matte", "Dolby Vision Pop",
                "HDR Cinema 10", "Anamorphic Blue", "Commercial Clean", "Music Video Teal",
                "Documentary Raw", "Fashion LUT 01", "Travel LUT 02", "Wedding Filmic",
                "Automotive Dark", "Sports High Dyn", "Aerial Drone LUT", "Night Cinema LUT",
                "Warm Tungsten", "Cool Daylight", "Bleach Bypass", "Cross Process",
                "Technicolor 3", "Master Print 65"
            )
        )
    )

    val extendedFilters: List<LutPreset> by lazy {
        val out = ArrayList<LutPreset>(420)
        specs.forEachIndexed { catIdx, spec ->
            spec.names.forEachIndexed { idx, name ->
                val slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                val catSlug = spec.category.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                // Deterministic micro-variations so every single filter renders a distinctly graded color matrix!
                val wave1 = (((idx * 7 + catIdx * 3) % 11) - 5) * 0.032f
                val wave2 = (((idx * 5 + catIdx * 7) % 9) - 4) * 0.030f
                val wave3 = (((idx * 3 + catIdx * 5) % 7) - 3) * 0.036f
                val r = (spec.baseR + wave1).coerceIn(0.68f, 1.42f)
                val g = (spec.baseG + wave2).coerceIn(0.68f, 1.40f)
                val b = (spec.baseB + wave3).coerceIn(0.68f, 1.48f)
                val contrast = (spec.baseContrast + ((idx % 5) - 2) * 0.055f).coerceIn(-0.15f, 0.58f)
                val sat = if (spec.category == "Mono") {
                    -1.0f
                } else {
                    (spec.baseSat + ((idx % 6) - 2.5f) * 0.07f).coerceIn(-0.75f, 0.85f)
                }
                val bright = (spec.baseBright + ((idx % 7) - 3) * 4.5f).coerceIn(-24f, 26f)
                val tint = (spec.baseTint + (idx % 4) * 0.035f).coerceIn(0f, 0.34f)
                val vig = (spec.baseVig + (idx % 5) * 0.045f).coerceIn(0f, 0.55f)
                val swatch = spec.swatches[idx % spec.swatches.size]

                out.add(
                    LutPreset(
                        id = "flt_pro_${catSlug}_$slug",
                        name = name,
                        category = spec.category,
                        redScale = r,
                        greenScale = g,
                        blueScale = b,
                        contrast = contrast,
                        saturation = sat,
                        swatchHex = swatch,
                        brightnessOffset = bright,
                        tintAlpha = tint,
                        vignetteStrength = vig
                    )
                )
            }
        }
        out
    }
}
