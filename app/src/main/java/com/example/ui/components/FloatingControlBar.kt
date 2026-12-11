package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun FloatingControlBar(
    isPlaying: Boolean,
    onPlayPauseToggle: () -> Unit,
    onReplay: () -> Unit,
    animationSpeed: Float,
    onSpeedChange: (Float) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetView: () -> Unit,
    showGrid: Boolean,
    onToggleGrid: () -> Unit,
    showAxes: Boolean,
    onToggleAxes: () -> Unit,
    showLabels: Boolean,
    onToggleLabels: () -> Unit,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSpeedMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MathSurfaceElevated.copy(alpha = 0.95f),
        tonalElevation = 8.dp,
        shadowElevation = 6.dp,
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MathSurfaceBorder)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("floating_control_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Play / Pause
            IconButton(
                onClick = onPlayPauseToggle,
                modifier = Modifier
                    .size(38.dp)
                    .background(if (isPlaying) CurveCyan.copy(alpha = 0.2f) else AccentPrimary.copy(alpha = 0.3f), CircleShape)
                    .testTag("play_pause_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = if (isPlaying) CurveCyan else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Replay
            IconButton(
                onClick = onReplay,
                modifier = Modifier.size(36.dp).testTag("replay_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = "Replay",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            VerticalDivider(
                color = MathSurfaceBorder,
                modifier = Modifier.height(20.dp).padding(horizontal = 2.dp)
            )

            // Speed Selector
            Box {
                OutlinedButton(
                    onClick = { showSpeedMenu = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = androidx.compose.ui.graphics.SolidColor(MathSurfaceBorder)),
                    modifier = Modifier.height(32.dp).testTag("speed_selector")
                ) {
                    Text(
                        text = "${Math.round(animationSpeed * 10) / 10.0}×",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CurveCyan
                    )
                }

                DropdownMenu(
                    expanded = showSpeedMenu,
                    onDismissRequest = { showSpeedMenu = false },
                    modifier = Modifier.background(MathSurfaceElevated)
                ) {
                    listOf(0.5f, 1.0f, 1.5f, 2.0f, 3.0f).forEach { speed ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${speed}×",
                                    color = if (animationSpeed == speed) CurveCyan else TextPrimary,
                                    fontWeight = if (animationSpeed == speed) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                onSpeedChange(speed)
                                showSpeedMenu = false
                            }
                        )
                    }
                }
            }

            VerticalDivider(
                color = MathSurfaceBorder,
                modifier = Modifier.height(20.dp).padding(horizontal = 2.dp)
            )

            // Zoom In
            IconButton(
                onClick = onZoomIn,
                modifier = Modifier.size(36.dp).testTag("zoom_in_button")
            ) {
                Icon(
                    imageVector = Icons.Default.ZoomIn,
                    contentDescription = "Zoom In",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Zoom Out
            IconButton(
                onClick = onZoomOut,
                modifier = Modifier.size(36.dp).testTag("zoom_out_button")
            ) {
                Icon(
                    imageVector = Icons.Default.ZoomOut,
                    contentDescription = "Zoom Out",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Reset View
            IconButton(
                onClick = onResetView,
                modifier = Modifier.size(36.dp).testTag("reset_view_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CenterFocusStrong,
                    contentDescription = "Reset View",
                    tint = CurveAmber,
                    modifier = Modifier.size(20.dp)
                )
            }

            VerticalDivider(
                color = MathSurfaceBorder,
                modifier = Modifier.height(20.dp).padding(horizontal = 2.dp)
            )

            // Grid Toggle
            IconToggleButton(
                checked = showGrid,
                onCheckedChange = { onToggleGrid() },
                modifier = Modifier.size(36.dp).testTag("grid_toggle")
            ) {
                Icon(
                    imageVector = Icons.Default.Grid4x4,
                    contentDescription = "Grid",
                    tint = if (showGrid) CurveCyan else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Axes Toggle
            IconToggleButton(
                checked = showAxes,
                onCheckedChange = { onToggleAxes() },
                modifier = Modifier.size(36.dp).testTag("axes_toggle")
            ) {
                Icon(
                    imageVector = Icons.Default.Straighten,
                    contentDescription = "Axes",
                    tint = if (showAxes) CurveCyan else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Labels Toggle
            IconToggleButton(
                checked = showLabels,
                onCheckedChange = { onToggleLabels() },
                modifier = Modifier.size(36.dp).testTag("labels_toggle")
            ) {
                Icon(
                    imageVector = Icons.Default.Label,
                    contentDescription = "Labels",
                    tint = if (showLabels) CurveCyan else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Fullscreen Toggle
            IconButton(
                onClick = onToggleFullscreen,
                modifier = Modifier.size(36.dp).testTag("fullscreen_toggle")
            ) {
                Icon(
                    imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription = "Fullscreen",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
