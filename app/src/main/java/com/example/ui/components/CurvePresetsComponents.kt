package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.math.CurveCategory
import com.example.math.CurvePreset
import com.example.math.CurvePresets
import com.example.ui.theme.*

@Composable
fun CurveThumbnailCanvas(
    preset: CurvePreset,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .background(MathBackground)
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Subtle coordinate crosshairs
        drawLine(
            color = MathGridMajor.copy(alpha = 0.7f),
            start = Offset(0f, cy),
            end = Offset(w, cy),
            strokeWidth = 1f
        )
        drawLine(
            color = MathGridMajor.copy(alpha = 0.7f),
            start = Offset(cx, 0f),
            end = Offset(cx, h),
            strokeWidth = 1f
        )

        val pts = preset.previewPoints
        if (pts.size < 2) return@Canvas

        val path = Path()
        pts.forEachIndexed { idx, (nx, ny) ->
            val sx = nx * w
            val sy = ny * h
            if (idx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
        }

        val secondary = preset.secondaryColor
        if (secondary != null) {
            val glowBrush = Brush.linearGradient(
                colors = listOf(preset.accentColor.copy(alpha = 0.30f), secondary.copy(alpha = 0.30f)),
                start = Offset.Zero,
                end = Offset(w, h)
            )
            val strokeBrush = Brush.linearGradient(
                colors = listOf(preset.accentColor, secondary),
                start = Offset.Zero,
                end = Offset(w, h)
            )
            drawPath(
                path = path,
                brush = glowBrush,
                style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = path,
                brush = strokeBrush,
                style = Stroke(width = 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        } else {
            drawPath(
                path = path,
                color = preset.accentColor.copy(alpha = 0.30f),
                style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = path,
                color = preset.accentColor,
                style = Stroke(width = 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Subtle luminous spark at endpoint
        val (lastX, lastY) = pts.last()
        val tip = Offset(lastX * w, lastY * h)
        drawCircle(
            color = (secondary ?: preset.accentColor).copy(alpha = 0.55f),
            radius = 5f,
            center = tip
        )
        drawCircle(
            color = Color.White,
            radius = 2f,
            center = tip
        )
    }
}

@Composable
fun FamousCurvesStrip(
    activePresetId: String?,
    onSelectPreset: (CurvePreset) -> Unit,
    onBrowseAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val featuredPresets = remember { CurvePresets.featured }
    val totalCount = remember { CurvePresets.all.size }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MathSurface),
        border = BorderStroke(1.dp, MathSurfaceBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("famous_curves_strip")
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(
                                brush = Brush.linearGradient(listOf(CurveCyan.copy(alpha = 0.25f), AccentPrimary.copy(alpha = 0.35f))),
                                shape = RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoGraph,
                            contentDescription = null,
                            tint = CurveCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.presets_section_title),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.presets_section_subtitle),
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onBrowseAllClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AccentPrimary.copy(alpha = 0.22f),
                        contentColor = CurveCyan
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("browse_all_presets_button")
                ) {
                    Text(
                        text = stringResource(R.string.presets_browse_all, totalCount),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(featuredPresets, key = { it.id }) { preset ->
                    val isActive = preset.id == activePresetId
                    FeaturedPresetCard(
                        preset = preset,
                        isActive = isActive,
                        onClick = { onSelectPreset(preset) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedPresetCard(
    preset: CurvePreset,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MathSurfaceElevated,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) preset.accentColor else MathSurfaceBorder
        ),
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("preset_quick_card_${preset.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            ) {
                CurveThumbnailCanvas(
                    preset = preset,
                    modifier = Modifier.fillMaxSize()
                )

                // Play / Active badge
                Surface(
                    shape = CircleShape,
                    color = if (isActive) preset.accentColor else MathSurfaceElevated.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isActive) Icons.Default.Replay else Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.presets_animate_curve_desc, preset.name),
                            tint = if (isActive) MathBackground else preset.accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = preset.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = preset.badge,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = preset.accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurvePresetsSheet(
    activePresetId: String?,
    onSelectPreset: (CurvePreset) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf(CurveCategory.ALL) }

    val filteredPresets by remember(selectedCategory) {
        derivedStateOf {
            if (selectedCategory == CurveCategory.ALL) {
                CurvePresets.all
            } else {
                CurvePresets.all.filter { it.category == selectedCategory }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MathSurface,
        contentColor = TextPrimary,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = MathSurfaceBorder)
        },
        modifier = Modifier.testTag("curve_presets_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
        ) {
            // Sheet Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                brush = Brush.linearGradient(listOf(AccentPrimary, CurveCyan)),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoGraph,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.presets_sheet_title),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.presets_sheet_subtitle),
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_presets_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.presets_close_desc),
                        tint = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CurveCategory.entries.forEach { category ->
                    val selected = selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                text = category.displayName,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MathSurfaceElevated,
                            labelColor = TextSecondary,
                            selectedContainerColor = AccentPrimary.copy(alpha = 0.28f),
                            selectedLabelColor = CurveCyan
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MathSurfaceBorder,
                            selectedBorderColor = CurveCyan.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.testTag("preset_category_${category.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Curated Presets List
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredPresets, key = { it.id }) { preset ->
                    PresetGalleryCard(
                        preset = preset,
                        isActive = preset.id == activePresetId,
                        onClick = { onSelectPreset(preset) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetGalleryCard(
    preset: CurvePreset,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MathSurfaceElevated,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) preset.accentColor else MathSurfaceBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("preset_card_${preset.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // Live Vector Preview Thumbnail
            Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MathSurfaceBorder),
                modifier = Modifier.size(82.dp)
            ) {
                CurveThumbnailCanvas(
                    preset = preset,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Curve Details
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = preset.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = preset.accentColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = preset.badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = preset.accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = preset.subtitle,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = preset.formulaPreview,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = preset.category.displayName,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMuted
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isActive) preset.accentColor.copy(alpha = 0.25f) else AccentPrimary.copy(alpha = 0.22f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isActive) Icons.Default.Replay else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = if (isActive) preset.accentColor else CurveCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isActive) {
                                    stringResource(R.string.presets_action_replay)
                                } else {
                                    stringResource(R.string.presets_action_animate)
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) preset.accentColor else CurveCyan
                            )
                        }
                    }
                }
            }
        }
    }
}
