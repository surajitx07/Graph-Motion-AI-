package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.canvas.GraphCanvas
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.GraphMotionViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                GraphMotionApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraphMotionApp(
    viewModel: GraphMotionViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            if (!uiState.isFullscreen) {
                Surface(
                    color = MathSurface,
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MathSurfaceBorder))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        brush = Brush.linearGradient(
                                            listOf(AccentPrimary, CurveCyan)
                                        ),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timeline,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Text(
                                    text = "GraphMotion AI",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 17.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Turn mathematics into animation",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // Famous Curve Presets button
                            FilledTonalButton(
                                onClick = { viewModel.openPresetsSheet() },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AccentPrimary.copy(alpha = 0.22f),
                                    contentColor = CurveCyan
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("open_presets_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoGraph,
                                    contentDescription = stringResource(R.string.presets_top_bar_desc),
                                    tint = CurveCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.presets_top_bar_button),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // History button
                            IconButton(
                                onClick = { viewModel.openHistoryDialog() },
                                modifier = Modifier.testTag("open_history_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (uiState.history.isNotEmpty()) {
                                            Badge(
                                                containerColor = AccentPrimary,
                                                contentColor = Color.White
                                            ) {
                                                Text("${uiState.history.size}")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = "History",
                                        tint = TextSecondary
                                    )
                                }
                            }

                            // Export button
                            IconButton(
                                onClick = { viewModel.openExportDialog() },
                                modifier = Modifier.testTag("open_export_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Export & Share",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        containerColor = MathBackground,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Input Bar (hidden in fullscreen)
            if (!uiState.isFullscreen) {
                MathInputBar(
                    queryText = uiState.queryInput,
                    onQueryTextChange = { viewModel.onQueryChange(it) },
                    onSubmit = { viewModel.submitQuery() },
                    onSelectExample = { viewModel.selectExample(it) },
                    isLoading = uiState.isLoading
                )
            }

            // Error banner if any
            uiState.errorMessage?.let { error ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRed.copy(alpha = 0.15f),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(ErrorRed.copy(alpha = 0.4f))),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = error,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (uiState.isFullscreen) {
                // Fullscreen Canvas mode
                Box(modifier = Modifier.fillMaxSize()) {
                    GraphCanvas(
                        viewport = uiState.viewport,
                        items = uiState.items,
                        specialPoints = uiState.analysis.roots + uiState.analysis.yIntercepts + uiState.analysis.extrema + uiState.analysis.intersections + listOfNotNull(uiState.analysis.vertex),
                        animationProgress = uiState.animationProgress,
                        showGrid = uiState.showGrid,
                        showAxes = uiState.showAxes,
                        showLabels = uiState.showLabels,
                        showSpecialPoints = uiState.showSpecialPoints,
                        onViewportChange = { viewModel.setViewport(it) },
                        modifier = Modifier.fillMaxSize()
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    ) {
                        AnimationProgressBar(
                            progress = uiState.animationProgress,
                            onProgressChange = { viewModel.setProgress(it) }
                        )

                        FloatingControlBar(
                            isPlaying = uiState.isPlaying,
                            onPlayPauseToggle = { viewModel.togglePlayPause() },
                            onReplay = { viewModel.replay() },
                            animationSpeed = uiState.animationSpeed,
                            onSpeedChange = { viewModel.setSpeed(it) },
                            onZoomIn = { viewModel.zoomIn() },
                            onZoomOut = { viewModel.zoomOut() },
                            onResetView = { viewModel.resetView() },
                            showGrid = uiState.showGrid,
                            onToggleGrid = { viewModel.toggleGrid() },
                            showAxes = uiState.showAxes,
                            onToggleAxes = { viewModel.toggleAxes() },
                            showLabels = uiState.showLabels,
                            onToggleLabels = { viewModel.toggleLabels() },
                            isFullscreen = uiState.isFullscreen,
                            onToggleFullscreen = { viewModel.toggleFullscreen() }
                        )
                    }
                }
            } else {
                // Standard mode: Split view with Canvas on top, scrollable details below
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Fixed Height Canvas Container
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MathSurfaceBorder)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            GraphCanvas(
                                viewport = uiState.viewport,
                                items = uiState.items,
                                specialPoints = uiState.analysis.roots + uiState.analysis.yIntercepts + uiState.analysis.extrema + uiState.analysis.intersections + listOfNotNull(uiState.analysis.vertex),
                                animationProgress = uiState.animationProgress,
                                showGrid = uiState.showGrid,
                                showAxes = uiState.showAxes,
                                showLabels = uiState.showLabels,
                                showSpecialPoints = uiState.showSpecialPoints,
                                onViewportChange = { viewModel.setViewport(it) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Fullscreen quick button
                        IconButton(
                            onClick = { viewModel.toggleFullscreen() },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(32.dp)
                                .background(MathSurfaceElevated.copy(alpha = 0.8f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Fullscreen",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Progress Slider
                    AnimationProgressBar(
                        progress = uiState.animationProgress,
                        onProgressChange = { viewModel.setProgress(it) },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    // Floating Controls
                    FloatingControlBar(
                        isPlaying = uiState.isPlaying,
                        onPlayPauseToggle = { viewModel.togglePlayPause() },
                        onReplay = { viewModel.replay() },
                        animationSpeed = uiState.animationSpeed,
                        onSpeedChange = { viewModel.setSpeed(it) },
                        onZoomIn = { viewModel.zoomIn() },
                        onZoomOut = { viewModel.zoomOut() },
                        onResetView = { viewModel.resetView() },
                        showGrid = uiState.showGrid,
                        onToggleGrid = { viewModel.toggleGrid() },
                        showAxes = uiState.showAxes,
                        onToggleAxes = { viewModel.toggleAxes() },
                        showLabels = uiState.showLabels,
                        onToggleLabels = { viewModel.toggleLabels() },
                        isFullscreen = uiState.isFullscreen,
                        onToggleFullscreen = { viewModel.toggleFullscreen() },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Curated Famous Mathematical Curves Showcase
                    FamousCurvesStrip(
                        activePresetId = uiState.activePresetId,
                        onSelectPreset = { viewModel.loadPreset(it) },
                        onBrowseAllClick = { viewModel.openPresetsSheet() },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Equations List Panel
                    EquationListPanel(
                        items = uiState.items,
                        onToggleVisibility = { viewModel.toggleItemVisibility(it) },
                        onDeleteEquation = { viewModel.deleteItem(it) },
                        onEditEquation = { viewModel.openEditDialog(it) },
                        onAddEquationClick = { viewModel.openAddDialog() },
                        onClearAll = { viewModel.clearAllItems() },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // AI & Mathematical Explanation Card
                    AnalysisExplanationCard(
                        analysis = uiState.analysis,
                        isAiPowered = uiState.isAiPowered,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // Add / Edit Equation Dialog
        if (uiState.isAddEditDialogOpen) {
            AddEditEquationDialog(
                initialItem = uiState.editingItem,
                onDismiss = { viewModel.dismissAddEditDialog() },
                onSave = { viewModel.saveEquation(it) }
            )
        }

        // History Dialog
        if (uiState.isHistoryDialogOpen) {
            HistoryDialog(
                historyList = uiState.history,
                onSelectHistory = { viewModel.restoreHistory(it) },
                onClearHistory = { viewModel.clearHistory() },
                onDismiss = { viewModel.dismissHistoryDialog() }
            )
        }

        // Export Dialog
        if (uiState.isExportDialogOpen) {
            ExportDialog(
                items = uiState.items,
                analysis = uiState.analysis,
                onDismiss = { viewModel.dismissExportDialog() }
            )
        }

        // Famous Mathematical Curve Presets Sheet
        if (uiState.isPresetsSheetOpen) {
            CurvePresetsSheet(
                activePresetId = uiState.activePresetId,
                onSelectPreset = { viewModel.loadPreset(it) },
                onDismiss = { viewModel.dismissPresetsSheet() }
            )
        }
    }
}
