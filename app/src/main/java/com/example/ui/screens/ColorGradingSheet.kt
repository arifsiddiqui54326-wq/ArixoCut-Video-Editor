package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StudioCatalog
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.data.model.CustomLut
import com.example.engine.ColorGradingEngine
import com.example.engine.ColorWheelZone
import com.example.engine.CurveChannel
import com.example.engine.CustomLutEngine
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ColorGradingSheetContent(
    state: EditorUiState,
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel,
    customLuts: List<CustomLut> = emptyList(),
    onOpenLutGallery: () -> Unit = {},
    onImportLutFile: () -> Unit = {}
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = remember { listOf("3D LUTs", "Curves", "Wheels", "Sliders") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Pro Header Row: 4 Grading Tabs + Live Before/After Compare + Reset All
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                tabs.forEachIndexed { idx, title ->
                    val sel = activeTab == idx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { activeTab = idx }
                            .testTag("color_grade_tab_${title.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = title,
                            fontSize = 11.5.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = if (sel) NeonCyan else InkMuted
                        )
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(if (sel) 22.dp else 0.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(NeonCyan)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Before / After Live Compare Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (state.colorGradeBypass) StudioAmber.copy(alpha = 0.24f) else ObsidianSurfaceVariant)
                        .border(
                            width = 0.8.dp,
                            color = if (state.colorGradeBypass) StudioAmber else ObsidianOutline,
                            shape = RoundedCornerShape(7.dp)
                        )
                        .clickable { viewModel.toggleColorGradeBypass() }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                        .testTag("color_grade_compare_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = "Compare before and after",
                        tint = if (state.colorGradeBypass) StudioAmber else InkSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (state.colorGradeBypass) "RAW" else "A/B",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.colorGradeBypass) StudioAmber else InkPrimary
                    )
                }

                IconButton(
                    onClick = { viewModel.resetFullColorGrading() },
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(ObsidianSurfaceVariant)
                        .testTag("color_grade_reset_all_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset color grading",
                        tint = InkSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        when (activeTab) {
            0 -> Pro3DLutsTab(
                project = project,
                customLuts = customLuts,
                viewModel = viewModel,
                onOpenLutGallery = onOpenLutGallery,
                onImportLutFile = onImportLutFile
            )
            1 -> ExposureCurvesTab(selectedClip = selectedClip, viewModel = viewModel)
            2 -> ColorWheelsTab(selectedClip = selectedClip, viewModel = viewModel)
            else -> ProSaturationSlidersTab(selectedClip = selectedClip, viewModel = viewModel)
        }
    }
}

@Composable
private fun Pro3DLutsTab(
    project: VideoProject,
    customLuts: List<CustomLut>,
    viewModel: EditorViewModel,
    onOpenLutGallery: () -> Unit,
    onImportLutFile: () -> Unit
) {
    val coverRes = remember(project.coverPreset) { StudioCatalog.coverDrawableFor(project.coverPreset) }
    val activeLutId = project.activeLut
    val activeLutName = remember(activeLutId, customLuts) {
        CustomLutEngine.resolveActiveLutName(activeLutId, customLuts)
    }

    // 3D LUT Strength Slider + Quick Import / Hollywood Gallery Pills
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "LUT ${(project.lutIntensity * 100).toInt()}%",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = NeonCyan,
            modifier = Modifier.width(56.dp)
        )
        Slider(
            value = project.lutIntensity.toFloat().coerceIn(0f, 1f),
            onValueChange = { viewModel.setLutIntensity(it) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = InkPrimary,
                activeTrackColor = NeonCyan,
                inactiveTrackColor = ObsidianOutline
            ),
            modifier = Modifier.weight(1f).height(24.dp)
        )
        Text(
            text = activeLutName,
            fontSize = 10.sp,
            color = InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(68.dp)
        )
    }

    // Quick Action Row: Import .CUBE + Open Hollywood Gallery
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(NeonCyan.copy(alpha = 0.16f))
                .border(0.8.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .clickable { onImportLutFile() }
                .padding(horizontal = 9.dp, vertical = 4.dp)
                .testTag("color_grade_import_cube_btn")
        ) {
            Text("+ Import .CUBE / .3DL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(StudioAmber.copy(alpha = 0.14f))
                .border(0.8.dp, StudioAmber.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                .clickable { onOpenLutGallery() }
                .padding(horizontal = 9.dp, vertical = 4.dp)
                .testTag("color_grade_open_hollywood_gallery_btn")
        ) {
            Text("Hollywood Gallery (${customLuts.size} Cloud)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = StudioAmber)
        }
    }

    // Live-Graded Cinema 3D LUT Presets Carousel (Cloud LUTs first, then Studio 3D LUTs)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(customLuts, key = { "clut_${it.id}" }) { cloudLut ->
            val selected = activeLutId == cloudLut.id
            val preset = remember(cloudLut) { cloudLut.toLutPreset() }
            val filter = remember(preset) { buildPresetColorFilter(preset, 1f) }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clickable { viewModel.setLut(cloudLut.id) }
                    .testTag("lut_3d_cloud_${cloudLut.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 66.dp, height = 66.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianElevated)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) NeonCyan else StudioEmerald.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = coverRes),
                        contentDescription = cloudLut.name,
                        contentScale = ContentScale.Crop,
                        colorFilter = filter,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(3.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${cloudLut.gridSize}³",
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = StudioEmerald
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = cloudLut.name,
                    fontSize = 9.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) NeonCyan else InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        items(ColorGradingEngine.pro3DLuts, key = { it.lutId }) { item ->
            val selected = activeLutId == item.lutId
            val filter = remember(item.lutId) { buildPresetColorFilter(item.preset, 1f) }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clickable { viewModel.setLut(item.lutId) }
                    .testTag("lut_3d_${item.lutId}")
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 66.dp, height = 66.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianElevated)
                        .border(
                            width = if (selected) 2.dp else 0.8.dp,
                            color = if (selected) NeonCyan else ObsidianOutline,
                            shape = RoundedCornerShape(10.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = coverRes),
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        colorFilter = filter,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (item.preset.tintAlpha > 0.02f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(item.preset.swatchHex).copy(alpha = item.preset.tintAlpha * 0.7f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(3.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(ObsidianVoid.copy(alpha = 0.76f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = item.badge,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) NeonCyan else StudioAmber
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.displayName,
                    fontSize = 9.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) NeonCyan else InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ExposureCurvesTab(
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    var activeChannel by remember { mutableStateOf(CurveChannel.LUMA) }
    var selectedNodeIdx by remember { mutableIntStateOf(2) } // Midtones default

    val rawPoints = when (activeChannel) {
        CurveChannel.LUMA -> selectedClip?.curveLuma ?: ColorGradingEngine.defaultCurvePoints
        CurveChannel.RED -> selectedClip?.curveRed ?: ColorGradingEngine.defaultCurvePoints
        CurveChannel.GREEN -> selectedClip?.curveGreen ?: ColorGradingEngine.defaultCurvePoints
        CurveChannel.BLUE -> selectedClip?.curveBlue ?: ColorGradingEngine.defaultCurvePoints
    }
    val currentPoints by rememberUpdatedState(rawPoints)
    val currentChannel by rememberUpdatedState(activeChannel)
    val channelColor = Color(activeChannel.accentHex)

    // Channel Selector Row + Reset Curve
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CurveChannel.entries.forEach { ch ->
                val isSel = activeChannel == ch
                val chColor = Color(ch.accentHex)
                val chPts = when (ch) {
                    CurveChannel.LUMA -> selectedClip?.curveLuma ?: ColorGradingEngine.defaultCurvePoints
                    CurveChannel.RED -> selectedClip?.curveRed ?: ColorGradingEngine.defaultCurvePoints
                    CurveChannel.GREEN -> selectedClip?.curveGreen ?: ColorGradingEngine.defaultCurvePoints
                    CurveChannel.BLUE -> selectedClip?.curveBlue ?: ColorGradingEngine.defaultCurvePoints
                }
                val modified = ColorGradingEngine.isCurveModified(chPts)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (isSel) chColor.copy(alpha = 0.22f) else ObsidianSurfaceVariant)
                        .border(1.dp, if (isSel) chColor else Color.Transparent, RoundedCornerShape(7.dp))
                        .clickable { activeChannel = ch }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("curve_channel_${ch.id.lowercase()}")
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(chColor))
                    Spacer(Modifier.width(4.dp))
                    Text(ch.label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = if (isSel) InkPrimary else InkSecondary)
                    if (modified) {
                        Spacer(Modifier.width(3.dp))
                        Text("•", fontSize = 10.sp, color = chColor)
                    }
                }
            }
        }

        Text(
            text = "Reset",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkSecondary,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(ObsidianSurfaceVariant)
                .clickable { viewModel.resetExposureCurve(activeChannel) }
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }

    // Interactive 5-Point Spline Exposure Curve Canvas with Background Histogram
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0A0B0F))
            .border(1.dp, ObsidianOutline, RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val pad = 16f
                    val gw = (size.width - pad * 2f).coerceAtLeast(1f)
                    val gh = (size.height - pad * 2f).coerceAtLeast(1f)
                    val nx = ((pos.x - pad) / gw).coerceIn(0f, 1f)
                    val ny = (1f - ((pos.y - pad) / gh)).coerceIn(0f, 1f)
                    val idx = (nx * 4f).roundToInt().coerceIn(0, 4)
                    selectedNodeIdx = idx
                    viewModel.updateExposureCurvePoint(currentChannel, idx, ny.toDouble())
                }
            }
            .pointerInput(Unit) {
                var activeDragNode = -1
                detectDragGestures(
                    onDragStart = { start ->
                        val pad = 16f
                        val gw = (size.width - pad * 2f).coerceAtLeast(1f)
                        val nx = ((start.x - pad) / gw).coerceIn(0f, 1f)
                        activeDragNode = (nx * 4f).roundToInt().coerceIn(0, 4)
                        selectedNodeIdx = activeDragNode
                    },
                    onDragEnd = { activeDragNode = -1 },
                    onDragCancel = { activeDragNode = -1 },
                    onDrag = { change, _ ->
                        change.consume()
                        if (activeDragNode in 0..4) {
                            val pad = 16f
                            val gh = (size.height - pad * 2f).coerceAtLeast(1f)
                            val ny = (1f - ((change.position.y - pad) / gh)).coerceIn(0f, 1f)
                            viewModel.updateExposureCurvePoint(currentChannel, activeDragNode, ny.toDouble())
                        }
                    }
                )
            }
            .testTag("exposure_curve_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 16f
            val gw = (size.width - pad * 2f).coerceAtLeast(1f)
            val gh = (size.height - pad * 2f).coerceAtLeast(1f)

            // 1. Subtle 4x4 Grid
            for (i in 0..4) {
                val gx = pad + gw * (i / 4f)
                val gy = pad + gh * (i / 4f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(gx, pad), Offset(gx, pad + gh), 1f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(pad, gy), Offset(pad + gw, gy), 1f)
            }

            // 2. Subtle Luma Histogram Silhouette
            val histPath = Path().apply {
                moveTo(pad, pad + gh)
                val bins = 36
                for (i in 0..bins) {
                    val f = i.toFloat() / bins
                    val bell = sin(f * kotlin.math.PI).toFloat()
                    val harmonic = 0.22f + 0.45f * bell + 0.18f * abs(sin(f * 11f + 0.7f))
                    val hx = pad + f * gw
                    val hy = pad + gh * (1f - harmonic * 0.58f)
                    lineTo(hx, hy)
                }
                lineTo(pad + gw, pad + gh)
                close()
            }
            drawPath(
                path = histPath,
                brush = Brush.verticalGradient(
                    listOf(channelColor.copy(alpha = 0.14f), Color.Transparent)
                )
            )

            // 3. Neutral Linear Reference Diagonal
            drawLine(
                color = Color.White.copy(alpha = 0.22f),
                start = Offset(pad, pad + gh),
                end = Offset(pad + gw, pad),
                strokeWidth = 1.2f
            )

            // 4. Smooth Catmull-Rom Spline Curve
            val splinePath = Path()
            val samples = 48
            for (i in 0..samples) {
                val fx = i.toFloat() / samples
                val fy = ColorGradingEngine.evaluateCurveSpline(currentPoints, fx)
                val px = pad + fx * gw
                val py = pad + (1f - fy) * gh
                if (i == 0) splinePath.moveTo(px, py) else splinePath.lineTo(px, py)
            }
            drawPath(splinePath, color = channelColor.copy(alpha = 0.26f), style = Stroke(width = 7f, cap = StrokeCap.Round))
            drawPath(splinePath, color = channelColor, style = Stroke(width = 2.6f, cap = StrokeCap.Round))

            // 5. 5 Interactive Anchor Control Nodes (Blacks, Shadows, Midtones, Highlights, Whites)
            currentPoints.forEachIndexed { idx, v ->
                val px = pad + (idx / 4f) * gw
                val py = pad + (1f - v.toFloat()) * gh
                val isSel = idx == selectedNodeIdx
                if (isSel) {
                    drawCircle(channelColor.copy(alpha = 0.28f), radius = 12f, center = Offset(px, py))
                }
                drawCircle(ObsidianVoid, radius = 6.5f, center = Offset(px, py))
                drawCircle(channelColor, radius = 5.2f, center = Offset(px, py), style = Stroke(width = 2.4f))
            }
        }

        // Bottom-right readout badge for active anchor node
        val nodeVal = ((currentPoints.getOrElse(selectedNodeIdx) { 0.5 } * 255.0).roundToInt())
        Text(
            text = "${ColorGradingEngine.curveAnchorLabels[selectedNodeIdx]}: $nodeVal",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = channelColor,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianVoid.copy(alpha = 0.78f))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }

    // 1-Tap Pro Film Exposure Curve Presets
    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items(ColorGradingEngine.curvePresets) { preset ->
            val matches = preset.lumaPoints.indices.all { i ->
                abs(currentPoints.getOrElse(i) { 0.5 } - preset.lumaPoints[i]) < 0.03
            }
            CapCutPill(
                text = preset.name,
                selected = matches,
                accent = channelColor
            ) {
                viewModel.applyExposureCurvePreset(activeChannel, preset.lumaPoints)
            }
        }
    }
}

@Composable
private fun ColorWheelsTab(
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    var activeZone by remember { mutableStateOf(ColorWheelZone.LIFT) }
    val currentZone by rememberUpdatedState(activeZone)

    val (wx, wy, luma) = when (activeZone) {
        ColorWheelZone.LIFT -> Triple(
            (selectedClip?.liftWheelX ?: 0.0).toFloat(),
            (selectedClip?.liftWheelY ?: 0.0).toFloat(),
            (selectedClip?.shadowsLift ?: 0.0).toFloat()
        )
        ColorWheelZone.GAMMA -> Triple(
            (selectedClip?.gammaWheelX ?: 0.0).toFloat(),
            (selectedClip?.gammaWheelY ?: 0.0).toFloat(),
            (selectedClip?.midtonesGamma ?: 0.0).toFloat()
        )
        ColorWheelZone.GAIN -> Triple(
            (selectedClip?.gainWheelX ?: 0.0).toFloat(),
            (selectedClip?.gainWheelY ?: 0.0).toFloat(),
            (selectedClip?.highlightsGain ?: 0.0).toFloat()
        )
    }

    val (rVec, gVec, bVec) = remember(wx, wy) { ColorGradingEngine.wheelXyToRgbVector(wx, wy) }
    val puckPreviewColor = remember(wx, wy) { ColorGradingEngine.wheelXyToPreviewColor(wx, wy) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Interactive DaVinci-Style 360-Degree Spectrum Color Wheel
        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val r = (size.width / 2f).coerceAtLeast(1f)
                        val dx = (pos.x - r) / r
                        val dy = (pos.y - r) / r
                        val d = hypot(dx, dy)
                        val clampedX = if (d > 1f) dx / d else dx
                        val clampedY = if (d > 1f) dy / d else dy
                        viewModel.updateColorWheel(currentZone, clampedX.toDouble(), clampedY.toDouble())
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val r = (size.width / 2f).coerceAtLeast(1f)
                        val dx = (change.position.x - r) / r
                        val dy = (change.position.y - r) / r
                        val d = hypot(dx, dy)
                        val clampedX = if (d > 1f) dx / d else dx
                        val clampedY = if (d > 1f) dy / d else dy
                        viewModel.updateColorWheel(currentZone, clampedX.toDouble(), clampedY.toDouble())
                    }
                }
                .testTag("color_wheel_pad_${activeZone.id.lowercase()}")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Full Spectrum Color Wheel Sweep Gradient
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFFF3B30), // Red (0 deg)
                            Color(0xFFFF2D78), // Magenta
                            Color(0xFF7C4DFF), // Violet
                            Color(0xFF00B0FF), // Blue/Cyan
                            Color(0xFF00E676), // Green
                            Color(0xFFFFEA00), // Yellow
                            Color(0xFFFF6D00), // Orange
                            Color(0xFFFF3B30)
                        ),
                        center = center
                    ),
                    radius = radius,
                    center = center
                )
                // Radial white-to-transparent neutral core
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1A1C24), Color(0xCC1A1C24), Color.Transparent),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
                // Precision Concentric Rings + Crosshair
                drawCircle(Color.White.copy(alpha = 0.25f), radius = radius - 1.5f, center = center, style = Stroke(2f))
                drawCircle(Color.White.copy(alpha = 0.14f), radius = radius * 0.52f, center = center, style = Stroke(1f))
                drawLine(Color.White.copy(alpha = 0.18f), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1f)
                drawLine(Color.White.copy(alpha = 0.18f), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1f)

                // Vector Tether + Draggable Reticle Puck
                val puckCenter = Offset(center.x + wx * (radius - 9f), center.y + wy * (radius - 9f))
                drawLine(puckPreviewColor, center, puckCenter, strokeWidth = 2.2f, cap = StrokeCap.Round)
                drawCircle(ObsidianVoid, radius = 9.5f, center = puckCenter)
                drawCircle(puckPreviewColor, radius = 7.5f, center = puckCenter)
                drawCircle(Color.White, radius = 7.5f, center = puckCenter, style = Stroke(2f))
            }
        }

        // Right: Tri-Wheel Selector (Lift / Gamma / Gain) + Luminance Master Dial + Live RGB Readout
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ColorWheelZone.entries.forEach { zone ->
                    val isSel = activeZone == zone
                    val accent = Color(zone.accentHex)
                    val (zx, zy) = when (zone) {
                        ColorWheelZone.LIFT -> (selectedClip?.liftWheelX ?: 0.0).toFloat() to (selectedClip?.liftWheelY ?: 0.0).toFloat()
                        ColorWheelZone.GAMMA -> (selectedClip?.gammaWheelX ?: 0.0).toFloat() to (selectedClip?.gammaWheelY ?: 0.0).toFloat()
                        ColorWheelZone.GAIN -> (selectedClip?.gainWheelX ?: 0.0).toFloat() to (selectedClip?.gainWheelY ?: 0.0).toFloat()
                    }
                    val dotColor = if (hypot(zx, zy) > 0.05f) ColorGradingEngine.wheelXyToPreviewColor(zx, zy) else InkMuted
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSel) accent.copy(alpha = 0.18f) else ObsidianSurfaceVariant)
                            .border(1.dp, if (isSel) accent else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { activeZone = zone }
                            .padding(vertical = 5.dp, horizontal = 3.dp)
                            .testTag("wheel_zone_${zone.id.lowercase()}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                            Text(zone.label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (isSel) accent else InkPrimary)
                        }
                        Text(zone.subtitle, fontSize = 8.5.sp, color = InkMuted, maxLines = 1)
                    }
                }
            }

            // Per-Zone Luminance Master Slider (Lift / Gamma / Gain)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${activeZone.subtitle} Luma ${(luma * 100).roundToInt()}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(activeZone.accentHex)
                    )
                    Text(
                        text = "Reset ${activeZone.label}",
                        fontSize = 9.5.sp,
                        color = InkSecondary,
                        modifier = Modifier.clickable { viewModel.resetColorWheel(activeZone) }
                    )
                }
                Slider(
                    value = luma.coerceIn(-0.5f, 0.5f),
                    onValueChange = { viewModel.updateColorWheelLuminance(activeZone, it.toDouble()) },
                    valueRange = -0.5f..0.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = InkPrimary,
                        activeTrackColor = Color(activeZone.accentHex),
                        inactiveTrackColor = ObsidianOutline
                    ),
                    modifier = Modifier.fillMaxWidth().height(24.dp)
                )
            }

            // Live RGB Vector Readout Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianVoid)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("R %+d".format((rVec * 100).roundToInt()), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF5252))
                Text("G %+d".format((gVec * 100).roundToInt()), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = StudioEmerald)
                Text("B %+d".format((bVec * 100).roundToInt()), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
            }
        }
    }
}

@Composable
private fun ProSaturationSlidersTab(
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel
) {
    var activeProp by remember { mutableIntStateOf(0) }
    val primaryProps = remember {
        listOf("Temp", "Tint", "Exposure", "Contrast", "Fade", "Vignette", "Grain")
    }

    val sat = (selectedClip?.saturation ?: 0.0).toFloat()
    val vib = (selectedClip?.vibrance ?: 0.0).toFloat()

    // Dedicated Saturation Slider with Subtle Rainbow Track Accent
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Sat %+d".format((sat * 100).roundToInt()),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = NeonMagenta,
            modifier = Modifier.width(60.dp)
        )
        Slider(
            value = sat.coerceIn(-1f, 1f),
            onValueChange = { v -> viewModel.updateSelectedClip(recordUndo = false) { it.copy(saturation = v.toDouble()) } },
            valueRange = -1f..1f,
            colors = SliderDefaults.colors(
                thumbColor = InkPrimary,
                activeTrackColor = NeonMagenta,
                inactiveTrackColor = ObsidianOutline
            ),
            modifier = Modifier.weight(1f).height(24.dp).testTag("color_grade_saturation_slider")
        )
    }

    // Dedicated Vibrance Slider
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Vib %+d".format((vib * 100).roundToInt()),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = NeonCyan,
            modifier = Modifier.width(60.dp)
        )
        Slider(
            value = vib.coerceIn(-1f, 1f),
            onValueChange = { v -> viewModel.updateSelectedClip(recordUndo = false) { it.copy(vibrance = v.toDouble()) } },
            valueRange = -1f..1f,
            colors = SliderDefaults.colors(
                thumbColor = InkPrimary,
                activeTrackColor = NeonCyan,
                inactiveTrackColor = ObsidianOutline
            ),
            modifier = Modifier.weight(1f).height(24.dp).testTag("color_grade_vibrance_slider")
        )
    }

    // Secondary Precision Primary Slider (Temp / Tint / Exposure / Contrast / Fade / Vignette / Grain)
    val secVal = when (activeProp) {
        0 -> (selectedClip?.warmth ?: 0.0).toFloat()
        1 -> (selectedClip?.tint ?: 0.0).toFloat()
        2 -> (selectedClip?.exposure ?: 0.0).toFloat()
        3 -> (selectedClip?.contrast ?: 0.0).toFloat()
        4 -> (selectedClip?.fade ?: 0.0).toFloat()
        5 -> (selectedClip?.vignette ?: 0.0).toFloat()
        else -> (selectedClip?.grain ?: 0.0).toFloat()
    }
    val secRange = if (activeProp <= 3) -0.5f..0.5f else 0f..1f
    val secAccent = when (activeProp) {
        0 -> StudioAmber
        1 -> NeonViolet
        2, 3 -> NeonCyan
        else -> StudioEmerald
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "${primaryProps[activeProp]} ${(secVal * 100).roundToInt()}",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = secAccent,
            modifier = Modifier.width(74.dp)
        )
        Slider(
            value = secVal.coerceIn(secRange.start, secRange.endInclusive),
            onValueChange = { v ->
                viewModel.updateSelectedClip(recordUndo = false) { c ->
                    when (activeProp) {
                        0 -> c.copy(warmth = v.toDouble())
                        1 -> c.copy(tint = v.toDouble())
                        2 -> c.copy(exposure = v.toDouble())
                        3 -> c.copy(contrast = v.toDouble())
                        4 -> c.copy(fade = v.toDouble())
                        5 -> c.copy(vignette = v.toDouble())
                        else -> c.copy(grain = v.toDouble())
                    }
                }
            },
            valueRange = secRange,
            colors = SliderDefaults.colors(
                thumbColor = InkPrimary,
                activeTrackColor = secAccent,
                inactiveTrackColor = ObsidianOutline
            ),
            modifier = Modifier.weight(1f).height(24.dp)
        )
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(primaryProps.indices.toList()) { idx ->
            CapCutPill(
                text = primaryProps[idx],
                selected = activeProp == idx,
                accent = secAccent
            ) { activeProp = idx }
        }
    }
}
