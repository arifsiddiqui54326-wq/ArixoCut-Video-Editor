package com.example.ui.screens

import com.example.engine.SignatureTransition
import kotlin.math.roundToLong
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CapCutMediaCatalog
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.StudioAmber
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel
import kotlin.math.PI

@Composable
private fun rememberSharedPickerPhase(durationMs: Int = 2400): Float {
    val infinite = rememberInfiniteTransition(label = "picker_thumb_anim")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMs, easing = LinearEasing), RepeatMode.Restart),
        label = "picker_phase"
    )
    return phase
}

// =============================================================================
// 1. CAPCUT EFFECTS PICKER (Video / Body / Photo / AI + Search + Saved + 27 Tabs)
// =============================================================================
@Composable
internal fun CapCutEffectsPickerSheet(
    state: EditorUiState,
    project: VideoProject,
    viewModel: EditorViewModel
) {
    val phase = rememberSharedPickerPhase(2600)
    var effectMode by remember { mutableStateOf("VIDEO") }
    var selectedCategory by remember { mutableStateOf("Trending") }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val availableCategories = remember(effectMode) {
        if (effectMode == "VIDEO") {
            listOf("All") + CapCutMediaCatalog.effectCategories
        } else {
            val modeCats = CapCutMediaCatalog.visualEffects
                .filter { it.effectType == effectMode && it.id != "none" }
                .map { it.category }
                .distinct()
            listOf("All") + modeCats
        }
    }

    // Keep category valid when switching Video/Body/Photo/AI modes
    val activeCategory = if (selectedCategory == "Saved" || selectedCategory in availableCategories) {
        selectedCategory
    } else {
        availableCategories.first()
    }

    val filteredEffects = remember(effectMode, activeCategory, searchQuery, state.savedEffectIds) {
        val allNonNone = CapCutMediaCatalog.visualEffects.filter { it.id != "none" }
        when {
            searchQuery.isNotBlank() -> {
                val q = searchQuery.trim().lowercase()
                allNonNone.filter {
                    it.name.lowercase().contains(q) ||
                        it.category.lowercase().contains(q) ||
                        it.effectType.lowercase().contains(q)
                }
            }
            activeCategory == "Saved" -> {
                allNonNone.filter { it.id in state.savedEffectIds }
            }
            activeCategory == "All" -> {
                allNonNone.filter { it.effectType == effectMode }
            }
            else -> {
                allNonNone.filter { it.effectType == effectMode && it.category == activeCategory }
            }
        }
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(effectMode, activeCategory, searchQuery) {
        gridState.scrollToItem(0)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Top Mode Bar: Video effects | Body effects | Photo effects | AI effects (with live counts)
        val modeCounts = remember {
            CapCutMediaCatalog.visualEffects.filter { it.id != "none" }.groupingBy { it.effectType }.eachCount()
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CapCutMediaCatalog.effectModes) { (modeKey, modeLabel) ->
                val isSelected = effectMode == modeKey
                val count = modeCounts[modeKey] ?: 0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) InkPrimary else ObsidianSurfaceVariant)
                        .clickable {
                            effectMode = modeKey
                            selectedCategory = if (modeKey == "VIDEO") "Trending" else "All"
                        }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .testTag("effect_mode_${modeKey.lowercase()}")
                ) {
                    Text(
                        text = "$modeLabel ($count)",
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.Black else InkSecondary
                    )
                }
            }
        }

        // Category Title Strip with Search + Saved ⭐ + 27 CapCut titles
        CapCutCategoryHeaderStrip(
            categories = availableCategories,
            selectedCategory = activeCategory,
            showSearch = showSearch,
            searchQuery = searchQuery,
            savedCount = state.savedEffectIds.size,
            onToggleSearch = {
                showSearch = !showSearch
                if (!showSearch) searchQuery = ""
            },
            onSearchQueryChange = { searchQuery = it },
            onSelectCategory = { selectedCategory = it },
            searchPlaceholder = "Search Video, Body, Photo, AI effects..."
        )

        if (filteredEffects.isEmpty() && activeCategory == "Saved") {
            EmptySavedHint("Tap the ★ star on any effect thumbnail to save it here.")
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
            ) {
                if (searchQuery.isBlank() && activeCategory != "Saved") {
                    item(key = "fx_none") {
                        CapCutNoneTile(
                            label = "None",
                            selected = project.activeEffect == "none",
                            onClick = { viewModel.setVisualEffect("none") }
                        )
                    }
                }
                items(filteredEffects, key = { it.id }) { fx ->
                    EffectLiveThumbnail(
                        preset = fx,
                        phase = phase,
                        selected = project.activeEffect == fx.id,
                        isSaved = fx.id in state.savedEffectIds,
                        onClick = { viewModel.setVisualEffect(fx.id) },
                        onToggleSave = { viewModel.toggleSavedEffect(fx.id) }
                    )
                }
            }
        }
    }
}

// =============================================================================
// 2. CAPCUT TRANSITIONS PICKER (Live 2-Image Scene A -> Scene B + Search + Saved)
// =============================================================================
@Composable
internal fun CapCutTransitionsPickerSheet(
    state: EditorUiState,
    project: VideoProject,
    viewModel: EditorViewModel
) {
    val phase = rememberSharedPickerPhase(2200)
    var selectedCategory by remember { mutableStateOf("Arixo Signature") }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val signature = SignatureTransition.forId(project.activeTransition)
    var durationSec by remember(project.activeTransition, project.transitionDurationMs) {
        mutableFloatStateOf((project.transitionDurationMs.takeIf { it > 0L } ?: signature?.durationMs ?: 500L) / 1000f)
    }

    val filtered = remember(selectedCategory, searchQuery, state.savedTransitionIds) {
        val all = CapCutMediaCatalog.transitions.filter { it.id != "none" }
        when {
            searchQuery.isNotBlank() -> {
                val q = searchQuery.trim().lowercase()
                all.filter { it.name.lowercase().contains(q) || it.category.lowercase().contains(q) }
            }
            selectedCategory == "Saved" -> all.filter { it.id in state.savedTransitionIds }
            else -> all.filter { it.category == selectedCategory }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CapCutCategoryHeaderStrip(
            categories = CapCutMediaCatalog.transitionCategories,
            selectedCategory = selectedCategory,
            showSearch = showSearch,
            searchQuery = searchQuery,
            savedCount = state.savedTransitionIds.size,
            onToggleSearch = {
                showSearch = !showSearch
                if (!showSearch) searchQuery = ""
            },
            onSearchQueryChange = { searchQuery = it },
            onSelectCategory = { selectedCategory = it },
            searchPlaceholder = "Search transitions (Pull In, Mix, Glitch...)"
        )

        if (filtered.isEmpty() && selectedCategory == "Saved") {
            EmptySavedHint("Tap the ★ star on any transition to save it here.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp)
            ) {
                if (searchQuery.isBlank() && selectedCategory != "Saved") {
                    item(key = "tr_none") {
                        CapCutNoneTile(
                            label = "None",
                            selected = project.activeTransition == "none",
                            onClick = { viewModel.setTransition("none") }
                        )
                    }
                }
                items(filtered, key = { it.id }) { tr ->
                    TransitionLiveThumbnail(
                        preset = tr,
                        phase = phase,
                        selected = project.activeTransition == tr.id,
                        isSaved = tr.id in state.savedTransitionIds,
                        onClick = { viewModel.setTransition(tr.id) },
                        onToggleSave = { viewModel.toggleSavedTransition(tr.id) }
                    )
                }
            }
        }

        if (signature != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Duration %.2fs".format(durationSec),
                fontSize = 11.sp,
                color = InkSecondary,
                modifier = Modifier.width(74.dp)
            )
            Slider(
                value = durationSec,
                onValueChange = { durationSec = it },
                onValueChangeFinished = { viewModel.setTransitionDuration((durationSec * 1000f).roundToLong()) },
                valueRange = 0.16f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = InkPrimary,
                    activeTrackColor = NeonCyan,
                    inactiveTrackColor = ObsidianOutline
                ),
                modifier = Modifier.weight(1f).height(24.dp)
            )
        }
        Text(
            text = if (selectedCategory == "Arixo Signature")
                "These three play on each cut and are included in MP4 export."
            else "Only Arixo Signature transitions are supported in MP4 export.",
            fontSize = 11.sp,
            color = InkSecondary
        )
    }
}

// =============================================================================
// 3. CAPCUT ANIMATIONS PICKER (In / Out / Combo + Search + Saved + 7 Categories)
// =============================================================================
@Composable
internal fun CapCutAnimationsPickerSheet(
    state: EditorUiState,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    val phase = rememberSharedPickerPhase(2000)
    var activeGroup by remember { mutableStateOf("IN") }
    var selectedCategory by remember { mutableStateOf("Trending") }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var durationSec by remember { mutableFloatStateOf(0.7f) }

    val activeId = when (activeGroup) {
        "IN" -> selectedClip?.animationIn ?: "NONE"
        "OUT" -> selectedClip?.animationOut ?: "NONE"
        else -> selectedClip?.animationCombo ?: "NONE"
    }

    val filtered = remember(activeGroup, selectedCategory, searchQuery, state.savedAnimationIds) {
        val groupItems = CapCutMediaCatalog.clipAnimations.filter { it.group == activeGroup && it.id != "NONE" }
        when {
            searchQuery.isNotBlank() -> {
                val q = searchQuery.trim().lowercase()
                groupItems.filter { it.name.lowercase().contains(q) || it.category.lowercase().contains(q) }
            }
            selectedCategory == "Saved" -> groupItems.filter { it.id in state.savedAnimationIds }
            else -> groupItems.filter { it.category == selectedCategory }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Top In / Out / Combo Mode Selector with live counts
        val groupCounts = remember {
            CapCutMediaCatalog.clipAnimations.filter { it.id != "NONE" }.groupingBy { it.group }.eachCount()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("IN" to "In", "OUT" to "Out", "COMBO" to "Combo").forEach { (key, label) ->
                val isSelected = activeGroup == key
                val count = groupCounts[key] ?: 0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) InkPrimary else ObsidianSurfaceVariant)
                        .clickable { activeGroup = key }
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                        .testTag("anim_group_${key.lowercase()}")
                ) {
                    Text(
                        text = "$label ($count)",
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.Black else InkSecondary
                    )
                }
            }
        }

        // Category Title Strip: Search + Saved ⭐ + Trending, Basic, Light, Glitch, Mask, 3D, Vibration
        CapCutCategoryHeaderStrip(
            categories = CapCutMediaCatalog.animationCategories,
            selectedCategory = selectedCategory,
            showSearch = showSearch,
            searchQuery = searchQuery,
            savedCount = state.savedAnimationIds.size,
            onToggleSearch = {
                showSearch = !showSearch
                if (!showSearch) searchQuery = ""
            },
            onSearchQueryChange = { searchQuery = it },
            onSelectCategory = { selectedCategory = it },
            searchPlaceholder = "Search In, Out, Combo animations..."
        )

        if (filtered.isEmpty() && selectedCategory == "Saved") {
            EmptySavedHint("Tap the ★ star on any animation to save it here.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                if (searchQuery.isBlank() && selectedCategory != "Saved") {
                    item(key = "anim_none_$activeGroup") {
                        CapCutNoneTile(
                            label = "None",
                            selected = activeId == "NONE",
                            onClick = { viewModel.setClipAnimation(activeGroup, "NONE") }
                        )
                    }
                }
                items(filtered, key = { "${it.group}_${it.id}" }) { anim ->
                    AnimationLiveThumbnail(
                        preset = anim,
                        phase = phase,
                        selected = activeId == anim.id,
                        isSaved = anim.id in state.savedAnimationIds,
                        onClick = { viewModel.setClipAnimation(activeGroup, anim.id) },
                        onToggleSave = { viewModel.toggleSavedAnimation(anim.id) }
                    )
                }
            }
        }

        // CapCut Animation Duration Slider
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Duration %.1fs".format(durationSec),
                fontSize = 11.sp,
                color = InkSecondary,
                modifier = Modifier.width(74.dp)
            )
            Slider(
                value = durationSec,
                onValueChange = { durationSec = it },
                valueRange = 0.1f..3.0f,
                colors = SliderDefaults.colors(
                    thumbColor = InkPrimary,
                    activeTrackColor = NeonCyan,
                    inactiveTrackColor = ObsidianOutline
                ),
                modifier = Modifier.weight(1f).height(24.dp)
            )
        }
    }
}

// =============================================================================
// 4. CAPCUT FILTERS PICKER (Live Filtered Photo Thumbnails + Search + Saved)
// =============================================================================
@Composable
internal fun CapCutFiltersPickerSheet(
    state: EditorUiState,
    project: VideoProject,
    viewModel: EditorViewModel
) {
    var selectedCategory by remember { mutableStateOf("Featured") }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val activeFilterId = if (project.activeLut != "none") project.activeLut else project.activeFilter

    val filtered = remember(selectedCategory, searchQuery, state.savedFilterIds) {
        val all = CapCutMediaCatalog.filters.filter { it.id != "none" }
        when {
            searchQuery.isNotBlank() -> {
                val q = searchQuery.trim().lowercase()
                all.filter { it.name.lowercase().contains(q) || it.category.lowercase().contains(q) }
            }
            selectedCategory == "Saved" -> all.filter { it.id in state.savedFilterIds }
            else -> all.filter { it.category == selectedCategory }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CapCutCategoryHeaderStrip(
            categories = CapCutMediaCatalog.filterCategories,
            selectedCategory = selectedCategory,
            showSearch = showSearch,
            searchQuery = searchQuery,
            savedCount = state.savedFilterIds.size,
            onToggleSearch = {
                showSearch = !showSearch
                if (!showSearch) searchQuery = ""
            },
            onSearchQueryChange = { searchQuery = it },
            onSelectCategory = { selectedCategory = it },
            searchPlaceholder = "Search filters & cinema LUTs..."
        )

        if (filtered.isEmpty() && selectedCategory == "Saved") {
            EmptySavedHint("Tap the ★ star on any filter thumbnail to save it here.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
            ) {
                if (searchQuery.isBlank() && selectedCategory != "Saved") {
                    item(key = "flt_none") {
                        CapCutNoneTile(
                            label = "Original",
                            selected = activeFilterId == "none",
                            onClick = {
                                viewModel.setLut("none")
                                viewModel.setFilter("none")
                            }
                        )
                    }
                }
                items(filtered, key = { it.id }) { preset ->
                    FilterLiveThumbnail(
                        preset = preset,
                        selected = activeFilterId == preset.id,
                        isSaved = preset.id in state.savedFilterIds,
                        onClick = {
                            viewModel.setLut(preset.id)
                            viewModel.setFilter(preset.id)
                        },
                        onToggleSave = { viewModel.toggleSavedFilter(preset.id) }
                    )
                }
            }
        }

        // Strength slider (0..100)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Strength ${(project.lutIntensity * 100).toInt()}",
                fontSize = 11.sp,
                color = InkSecondary,
                modifier = Modifier.width(68.dp)
            )
            Slider(
                value = project.lutIntensity.toFloat(),
                onValueChange = { viewModel.setLutIntensity(it) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = InkPrimary,
                    activeTrackColor = NeonCyan,
                    inactiveTrackColor = ObsidianOutline
                ),
                modifier = Modifier.weight(1f).height(24.dp)
            )
        }
    }
}

// =============================================================================
// SHARED CAPCUT CATEGORY TITLE BAR (Search + Saved ⭐ + Scrollable Titles)
// =============================================================================
@Composable
private fun CapCutCategoryHeaderStrip(
    categories: List<String>,
    selectedCategory: String,
    showSearch: Boolean,
    searchQuery: String,
    savedCount: Int,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    searchPlaceholder: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Search Toggle Button
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (showSearch) NeonCyan.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                    .clickable(onClick = onToggleSearch)
                    .testTag("picker_search_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = if (showSearch) NeonCyan else InkPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }

            Spacer(Modifier.width(8.dp))

            // Saved ⭐ Tab + All Category Titles
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                item(key = "cat_saved") {
                    val isSavedSelected = selectedCategory == "Saved" && searchQuery.isBlank()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onSelectCategory("Saved") }
                            .testTag("picker_tab_saved")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Saved",
                                tint = if (isSavedSelected) StudioAmber else InkMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (savedCount > 0) "Saved ($savedCount)" else "Saved",
                                fontSize = 12.sp,
                                fontWeight = if (isSavedSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSavedSelected) InkPrimary else InkMuted
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(2.dp)
                                .background(if (isSavedSelected) StudioAmber else Color.Transparent, CircleShape)
                        )
                    }
                }

                items(categories, key = { it }) { cat ->
                    val isSelected = selectedCategory == cat && searchQuery.isBlank()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onSelectCategory(cat) }
                            .testTag("picker_tab_${cat.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = cat,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) InkPrimary else InkMuted
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(2.dp)
                                .background(if (isSelected) InkPrimary else Color.Transparent, CircleShape)
                        )
                    }
                }
            }
        }

        // Collapsible sleek CapCut inline search bar
        AnimatedVisibility(visible = showSearch) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = InkMuted, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(searchPlaceholder, fontSize = 12.sp, color = InkMuted)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = InkPrimary, fontSize = 12.sp),
                        cursorBrush = SolidColor(NeonCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("picker_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = InkSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onSearchQueryChange("") }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptySavedHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = InkMuted
        )
    }
}
