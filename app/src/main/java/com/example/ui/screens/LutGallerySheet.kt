package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomLut
import com.example.data.model.LutPreset
import com.example.data.model.StudioCatalog
import com.example.data.model.VideoProject
import com.example.engine.ColorGradingEngine
import com.example.engine.CustomLutEngine
import com.example.engine.HollywoodLutPreset
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioError
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel

@Composable
fun LutGallerySheet(
    state: EditorUiState,
    project: VideoProject,
    customLuts: List<CustomLut>,
    viewModel: EditorViewModel,
    onImportLutFile: () -> Unit
) {
    var showSaveGradeDialog by remember { mutableStateOf(false) }
    var saveLutName by remember { mutableStateOf("") }
    var pendingDeleteLut by remember { mutableStateOf<CustomLut?>(null) }

    val activeLutId = project.activeLut
    val activePreset = remember(activeLutId, customLuts) {
        CustomLutEngine.resolveLutPreset(activeLutId, customLuts)
    }
    val coverRes = remember(project.coverPreset) { StudioCatalog.coverDrawableFor(project.coverPreset) }
    val selectedCategory = state.selectedLutCategory

    val filteredHollywood = remember(selectedCategory) {
        when (selectedCategory) {
            "All" -> CustomLutEngine.hollywoodPresets
            "My Cloud LUTs" -> emptyList()
            else -> CustomLutEngine.hollywoodPresets.filter { it.category == selectedCategory }
        }
    }

    val showCloudSection = selectedCategory == "All" || selectedCategory == "My Cloud LUTs"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Top Cloud Sync + Import .CUBE / .3DL + Save Current Grade + A/B Compare bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Primary Import .CUBE / .3DL File button
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NeonCyan,
                modifier = Modifier
                    .weight(1.25f)
                    .height(36.dp)
                    .clickable(enabled = !state.lutImportBusy) { onImportLutFile() }
                    .testTag("lut_import_file_btn")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.lutImportBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = ObsidianVoid,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = "Import .cube or .3dl LUT",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (state.lutImportBusy) "Syncing..." else "Import .CUBE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianVoid,
                        maxLines = 1
                    )
                }
            }

            // Bake current timeline grade into a reusable cloud LUT
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianSurfaceVariant,
                border = BorderStroke(1.dp, ObsidianOutlineSubtle),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clickable(enabled = !state.lutImportBusy) {
                        saveLutName = "${project.title.take(18)} Grade"
                        showSaveGradeDialog = true
                    }
                    .testTag("lut_save_grade_btn")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Save current grade as LUT",
                        tint = StudioAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Save Grade",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary,
                        maxLines = 1
                    )
                }
            }

            // Before / After A/B Compare Toggle
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (state.colorGradeBypass) NeonMagenta.copy(alpha = 0.22f) else ObsidianSurfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (state.colorGradeBypass) NeonMagenta else ObsidianOutlineSubtle
                ),
                modifier = Modifier
                    .height(36.dp)
                    .clickable { viewModel.toggleColorGradeBypass() }
                    .testTag("lut_compare_ab_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = "Compare before and after",
                        tint = if (state.colorGradeBypass) NeonMagenta else InkSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (state.colorGradeBypass) "Raw" else "A/B",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.colorGradeBypass) NeonMagenta else InkPrimary
                    )
                }
            }
        }

        // 2. Cloud Sync Status + Active LUT Intensity Control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianElevated)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudDone,
                contentDescription = "Cloud synced",
                tint = StudioEmerald,
                modifier = Modifier.size(14.dp)
            )
            Column(modifier = Modifier.width(88.dp)) {
                Text(
                    text = if (activeLutId == "none") "Original" else activePreset.name,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (activeLutId == "none") InkSecondary else NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${customLuts.size} Cloud • ${(project.lutIntensity * 100).toInt()}%",
                    fontSize = 9.sp,
                    color = InkMuted,
                    maxLines = 1
                )
            }
            Slider(
                value = project.lutIntensity.toFloat().coerceIn(0f, 1f),
                onValueChange = { viewModel.setLutIntensity(it) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = NeonCyan,
                    activeTrackColor = NeonCyan,
                    inactiveTrackColor = ObsidianSurfaceVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .testTag("lut_intensity_slider")
            )
            if (activeLutId != "none") {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianSurfaceVariant,
                    modifier = Modifier
                        .clickable { viewModel.setLut("none") }
                        .testTag("lut_reset_none_btn")
                ) {
                    Text(
                        text = "Off",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Inline error alert if LUT parsing or sync failed
        state.lutImportError?.let { errMsg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StudioError.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, StudioError.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = errMsg,
                        fontSize = 11.sp,
                        color = InkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss LUT error",
                        tint = InkSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { viewModel.clearLutImportError() }
                    )
                }
            }
        }

        // 3. Hollywood & Cloud Category Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(end = 6.dp)
        ) {
            items(CustomLutEngine.galleryCategories) { category ->
                val selected = selectedCategory == category
                val chipLabel = if (category == "My Cloud LUTs") {
                    "My Cloud (${customLuts.size})"
                } else {
                    category
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) NeonCyan.copy(alpha = 0.18f) else ObsidianSurfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (selected) NeonCyan else ObsidianOutlineSubtle
                    ),
                    modifier = Modifier
                        .clickable { viewModel.selectLutCategory(category) }
                        .testTag("lut_cat_${category.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
                ) {
                    Text(
                        text = chipLabel,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) NeonCyan else InkSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // 4. Instant Visual Preset Gallery Strip (Original + Cloud LUTs + Hollywood Presets)
        if (selectedCategory == "My Cloud LUTs" && customLuts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, ObsidianOutlineSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onImportLutFile() }
                    .testTag("lut_cloud_empty_import")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(NeonCyan.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = "Import LUT",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No Cloud 3D LUTs yet",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Text(
                            text = "Import any .cube or .3dl file from your device, pin a Hollywood preset, or tap Save Grade to sync across devices.",
                            fontSize = 10.sp,
                            color = InkSecondary,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                // "Original" (No LUT) reset card
                if (selectedCategory == "All") {
                    item(key = "lut_none") {
                        OriginalLutCard(
                            selected = activeLutId == "none",
                            coverRes = coverRes,
                            onClick = { viewModel.setLut("none") }
                        )
                    }
                }

                // User's Cloud-Synced Custom 3D LUTs
                if (showCloudSection && customLuts.isNotEmpty()) {
                    items(customLuts, key = { "cloud_${it.id}" }) { customLut ->
                        CloudCustomLutCard(
                            lut = customLut,
                            selected = activeLutId == customLut.id,
                            coverRes = coverRes,
                            onApply = { viewModel.setLut(customLut.id) },
                            onToggleFavorite = { viewModel.toggleCustomLutFavorite(customLut) },
                            onRequestDelete = { pendingDeleteLut = customLut }
                        )
                    }
                }

                // Hollywood Cinema Preset Gallery
                items(filteredHollywood, key = { it.id }) { hollywood ->
                    val alreadyPinned = remember(customLuts, hollywood.name) {
                        customLuts.any { it.name.equals(hollywood.name, ignoreCase = true) }
                    }
                    HollywoodLutCard(
                        item = hollywood,
                        selected = activeLutId == hollywood.id,
                        pinned = alreadyPinned,
                        coverRes = coverRes,
                        onApply = { viewModel.setLut(hollywood.id) },
                        onPinToCloud = { viewModel.pinHollywoodPresetToCloud(hollywood) }
                    )
                }
            }
        }
    }

    // Save Current Grade as Cloud 3D LUT Dialog
    if (showSaveGradeDialog) {
        AlertDialog(
            onDismissRequest = { showSaveGradeDialog = false },
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = "Save Grade as Cloud 3D LUT",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Bakes your active LUT, curves, color wheels, and adjustments into a reusable 3D LUT synced to your account.",
                        fontSize = 12.sp,
                        color = InkSecondary
                    )
                    OutlinedTextField(
                        value = saveLutName,
                        onValueChange = { if (it.length <= 48) saveLutName = it },
                        singleLine = true,
                        label = { Text("LUT Name") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lut_save_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentGradeAsCloudLut(saveLutName)
                        showSaveGradeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                    modifier = Modifier.testTag("lut_save_confirm_btn")
                ) {
                    Text("Sync to Cloud", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveGradeDialog = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }

    // Delete Cloud LUT Confirmation Dialog
    pendingDeleteLut?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLut = null },
            containerColor = ObsidianSurface,
            title = {
                Text("Delete Cloud LUT?", color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Text(
                    "Remove '${target.name}' (${target.gridSize}³) from your cloud LUT library? Projects using it will revert to Original.",
                    color = InkSecondary,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCustomLut(target)
                        pendingDeleteLut = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioError, contentColor = InkPrimary)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteLut = null }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun OriginalLutCard(
    selected: Boolean,
    coverRes: Int,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(88.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianElevated)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) NeonCyan else ObsidianOutlineSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .testTag("lut_card_original")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            Image(
                painter = painterResource(coverRes),
                contentDescription = "Original ungraded preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FilterNone,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(NeonCyan),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ObsidianVoid, modifier = Modifier.size(12.dp))
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)) {
            Text(
                text = "Original",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) NeonCyan else InkPrimary,
                maxLines = 1
            )
            Text(
                text = "Rec.709 Raw",
                fontSize = 9.sp,
                color = InkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CloudCustomLutCard(
    lut: CustomLut,
    selected: Boolean,
    coverRes: Int,
    onApply: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val preset: LutPreset = remember(lut) { lut.toLutPreset() }
    val previewFilter = remember(preset) {
        ColorGradingEngine.buildProColorFilter(preset, 1f, null)
    }

    Column(
        modifier = Modifier
            .width(114.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianElevated)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) NeonCyan else StudioEmerald.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onApply)
            .testTag("lut_cloud_card_${lut.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            Image(
                painter = painterResource(coverRes),
                contentDescription = "${lut.name} custom 3D LUT preview",
                contentScale = ContentScale.Crop,
                colorFilter = previewFilter,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle bottom gradient for badge legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
            )

            // Cloud + Cube size badge
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = StudioEmerald,
                        modifier = Modifier.size(9.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${lut.gridSize}³",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = StudioEmerald
                    )
                }
            }

            // Star & Delete action pills
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .clickable { onToggleFavorite() }
                        .testTag("lut_fav_${lut.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (lut.favorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Favorite custom LUT",
                        tint = if (lut.favorite) StudioAmber else Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .clickable { onRequestDelete() }
                        .testTag("lut_del_${lut.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete custom LUT",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        // 3-Stop Tonal Palette Ribbon (Shadows | Midtones | Highlights)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
        ) {
            Box(Modifier.weight(1f).fillMaxSize().background(Color(lut.shadowHex)))
            Box(Modifier.weight(1f).fillMaxSize().background(Color(lut.midtoneHex)))
            Box(Modifier.weight(1f).fillMaxSize().background(Color(lut.highlightHex)))
        }

        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
            Text(
                text = lut.name,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) NeonCyan else InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = lut.sourceFileName.ifBlank { lut.category },
                fontSize = 9.sp,
                color = StudioEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HollywoodLutCard(
    item: HollywoodLutPreset,
    selected: Boolean,
    pinned: Boolean,
    coverRes: Int,
    onApply: () -> Unit,
    onPinToCloud: () -> Unit
) {
    val previewFilter = remember(item) {
        ColorGradingEngine.buildProColorFilter(item.preset, 1f, null)
    }

    Column(
        modifier = Modifier
            .width(114.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianElevated)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) NeonCyan else ObsidianOutlineSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onApply)
            .testTag("lut_hollywood_card_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            Image(
                painter = painterResource(coverRes),
                contentDescription = "${item.name} Hollywood color grade preview",
                contentScale = ContentScale.Crop,
                colorFilter = previewFilter,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
            )

            // Cinema Grid Badge (33³, 65³, ARRI, 2383, IMAX)
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
            ) {
                Text(
                    text = item.gridBadge,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = StudioAmber,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }

            // Pin Hollywood Preset to My Cloud LUTs OR Selected Check
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) NeonCyan else Color.Black.copy(alpha = 0.65f)
                    )
                    .clickable(enabled = !pinned) { onPinToCloud() }
                    .testTag("lut_pin_${item.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        selected -> Icons.Rounded.Check
                        pinned -> Icons.Rounded.CloudDone
                        else -> Icons.Rounded.CloudUpload
                    },
                    contentDescription = if (pinned) "Saved to Cloud" else "Save preset to My Cloud LUTs",
                    tint = when {
                        selected -> ObsidianVoid
                        pinned -> StudioEmerald
                        else -> Color.White
                    },
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        // 3-Stop Color Science Bar (Shadows | Midtones | Highlights)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
        ) {
            Box(Modifier.weight(1f).fillMaxSize().background(Color(item.shadowHex)))
            Box(Modifier.weight(1f).fillMaxSize().background(Color(item.midtoneHex)))
            Box(Modifier.weight(1f).fillMaxSize().background(Color(item.highlightHex)))
        }

        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
            Text(
                text = item.name,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) NeonCyan else InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.category,
                fontSize = 9.sp,
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
