package com.example.data.model

object CapCutMediaCatalog {

    val effectModes: List<Pair<String, String>> = listOf(
        "VIDEO" to "Video effects",
        "BODY" to "Body effects",
        "PHOTO" to "Photo effects",
        "AI" to "AI effects"
    )

    val effectCategories: List<String> = listOf(
        "Trending", "New Year", "Classic", "Magic", "Cutout", "New", "Hits",
        "B.Duck", "Intro & Outro", "Wild Pics", "Party", "Motion", "3D", "Light",
        "Edit", "Retro", "Glitch", "Distortion", "Decor", "Pet", "Screen",
        "Sparkle", "Texture", "Comics", "Split", "Graffiti", "Celebrate"
    )

    val animationCategories: List<String> = listOf(
        "Trending", "Basic", "Light", "Glitch", "Mask", "3D", "Vibration"
    )

    val transitionCategories: List<String> = listOf(
        "Arixo Signature", "Trending", "Overlay", "Camera", "Blur", "Basic", "Light Effect",
        "Glitch", "Distortion", "Slide", "Split", "Mask", "MG"
    )

    val filterCategories: List<String> = listOf(
        "Featured", "Life", "Food", "Movies", "Night Scene", "Scenery",
        "Retro", "Mono", "Style", "Portrait", "Neon", "Cinema LUTs"
    )

    val visualEffects: List<VisualEffectPreset> by lazy {
        val combined = CapCutEffectsCatalog.allEffects +
            CapCutEffectsExtendedCatalog.extendedEffects +
            CapCutEffectsUltraCatalog.ultraEffects
        val seenIds = HashSet<String>(combined.size)
        val seenNames = HashSet<String>(combined.size)
        combined.filter { fx ->
            fx.id == "none" || (seenIds.add(fx.id) && seenNames.add("${fx.effectType}_${fx.name.lowercase()}"))
        }
    }
    val transitions: List<TransitionPreset> by lazy {
        (CapCutFiltersTransitionsCatalog.allTransitions + CapCutTransitionsExtendedCatalog.extendedTransitions)
            .distinctBy { it.id }
    }
    val clipAnimations: List<AnimationPreset> by lazy {
        (CapCutFiltersTransitionsCatalog.allAnimations + CapCutAnimationsExtendedCatalog.extendedAnimations)
            .distinctBy { "${it.group}_${it.id}" }
    }
    val filters: List<LutPreset> by lazy {
        (CapCutFiltersTransitionsCatalog.allFilters + CapCutFiltersExtendedCatalog.extendedFilters)
            .distinctBy { it.id }
    }

    fun findFilter(id: String): LutPreset =
        filters.firstOrNull { it.id == id } ?: filters.first()

    fun findEffect(id: String): VisualEffectPreset =
        visualEffects.firstOrNull { it.id == id } ?: visualEffects.first()

    fun findTransition(id: String): TransitionPreset =
        transitions.firstOrNull { it.id == id } ?: transitions.first()

    fun findAnimation(id: String, group: String? = null): AnimationPreset? =
        clipAnimations.firstOrNull { it.id == id && (group == null || it.group == group) }
            ?: clipAnimations.firstOrNull { it.id == id }
}
