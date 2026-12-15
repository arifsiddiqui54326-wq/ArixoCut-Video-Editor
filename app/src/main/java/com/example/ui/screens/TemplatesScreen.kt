package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArixoTemplate
import com.example.data.model.StudioCatalog
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ObsidianVoid
import com.example.ui.viewmodel.StudioViewModel

@Composable
fun TemplatesScreen(
    studioViewModel: StudioViewModel,
    onOpenProject: (String) -> Unit
) {
    val categories = listOf("For You", "Reels", "Cinematic", "Travel", "Wedding", "Birthday", "Cyberpunk")
    var selectedCategory by remember { mutableStateOf("For You") }
    var aiFillTarget by remember { mutableStateOf<ArixoTemplate?>(null) }
    val busyTemplateId by studioViewModel.busyTemplateId.collectAsStateWithLifecycle()

    val filtered = remember(selectedCategory) {
        if (selectedCategory == "For You") StudioCatalog.templates
        else StudioCatalog.templates.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // CapCut Minimal Horizontal Underline Category Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            items(categories) { cat ->
                val selected = selectedCategory == cat
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { selectedCategory = cat }
                        .testTag("template_cat_$cat")
                ) {
                    Text(
                        text = cat,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) InkPrimary else InkMuted
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .width(if (selected) 20.dp else 0.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(if (selected) InkPrimary else Color.Transparent)
                    )
                }
            }
        }

        // CapCut 2-Column Vertical Reels Template Grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 162.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { template ->
                val isBusy = busyTemplateId == template.id
                CapCutTemplateCard(
                    template = template,
                    isBusy = isBusy,
                    onUse = { studioViewModel.useTemplate(template, onOpenProject) },
                    onAiAutoFill = { aiFillTarget = template }
                )
            }
        }
    }

    aiFillTarget?.let { tpl ->
        AiAutoFillDialog(
            template = tpl,
            onDismiss = { aiFillTarget = null },
            onConfirm = { topic ->
                aiFillTarget = null
                studioViewModel.aiAutoFillTemplate(tpl, topic, onOpenProject)
            }
        )
    }
}

@Composable
private fun CapCutTemplateCard(
    template: ArixoTemplate,
    isBusy: Boolean,
    onUse: () -> Unit,
    onAiAutoFill: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .clickable(enabled = !isBusy, onClick = onUse)
        ) {
            Image(
                painter = painterResource(id = template.coverResId),
                contentDescription = template.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color.Transparent,
                                ObsidianVoid.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            // Top-left subtle aspect badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(ObsidianVoid.copy(alpha = 0.65f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${template.durationMs / 1000}s • ${template.clipSlots} clips",
                    fontSize = 10.sp,
                    color = InkPrimary
                )
            }

            // Bottom overlay title
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = template.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${template.bpm} BPM • ${template.aspectRatio}",
                    fontSize = 10.sp,
                    color = InkSecondary
                )
            }
        }

        // Sleek CapCut Action Row: Use template + AI Auto-Fill icon pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(NeonCyan)
                    .clickable(enabled = !isBusy, onClick = onUse)
                    .testTag("use_template_${template.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = ObsidianVoid, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = "Use template",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianVoid
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianSurfaceVariant)
                    .clickable(enabled = !isBusy, onClick = onAiAutoFill)
                    .testTag("ai_fill_template_${template.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AI Auto-Fill template",
                    tint = NeonCyan,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun AiAutoFillDialog(
    template: ArixoTemplate,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var topic by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("AI Auto-Fill: ${template.title}", color = InkPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Describe your video vibe. AI will write synced captions and tune the LUT & FX automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { if (it.length <= 200) topic = it },
                    label = { Text("e.g., Night drive in Mumbai") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_autofill_topic_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (topic.isNotBlank()) onConfirm(topic) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("confirm_ai_autofill_button")
            ) {
                Text("Generate", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkSecondary)
            }
        }
    )
}
