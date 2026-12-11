package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiInterpreter
import com.example.math.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class GraphUiState(
    val queryInput: String = "y = sin(x)",
    val items: List<GraphItem> = emptyList(),
    val viewport: Viewport = Viewport(-7.0, 7.0, -2.5, 2.5),
    val defaultViewport: Viewport = Viewport(-7.0, 7.0, -2.5, 2.5),
    val animationProgress: Float = 0f,
    val animationDurationMs: Long = 2400L,
    val isPlaying: Boolean = true,
    val animationSpeed: Float = 1.0f,
    val analysis: GraphAnalysis = GraphAnalysis(),
    val isAiPowered: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val history: List<HistoryEntry> = emptyList(),
    val activePresetId: String? = null,
    val isPresetsSheetOpen: Boolean = false,
    val showGrid: Boolean = true,
    val showAxes: Boolean = true,
    val showLabels: Boolean = true,
    val showSpecialPoints: Boolean = true,
    val isFullscreen: Boolean = false,
    val isAddEditDialogOpen: Boolean = false,
    val editingItem: GraphItem? = null,
    val isHistoryDialogOpen: Boolean = false,
    val isExportDialogOpen: Boolean = false
)

class GraphMotionViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GraphUiState())
    val uiState: StateFlow<GraphUiState> = _uiState.asStateFlow()

    private var animationJob: Job? = null

    init {
        // Initial load with default example
        processQuery("y = sin(x)", autoStartAnimation = true)
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(queryInput = newQuery) }
    }

    fun submitQuery() {
        val query = _uiState.value.queryInput.trim()
        if (query.isNotEmpty()) {
            processQuery(query, autoStartAnimation = true)
        }
    }

    fun selectExample(example: String) {
        _uiState.update { it.copy(queryInput = example) }
        processQuery(example, autoStartAnimation = true)
    }

    fun openPresetsSheet() {
        _uiState.update { it.copy(isPresetsSheetOpen = true) }
    }

    fun dismissPresetsSheet() {
        _uiState.update { it.copy(isPresetsSheetOpen = false) }
    }

    fun loadPreset(preset: CurvePreset, autoStartAnimation: Boolean = true) {
        animationJob?.cancel()

        val items = preset.buildItems()
        val baseAnalysis = MathAnalyzer.analyze(items, preset.viewport)
        val mergedAnalysis = baseAnalysis.copy(
            title = preset.name,
            explanation = buildPresetExplanation(preset, baseAnalysis)
        )

        val newEntry = HistoryEntry(
            id = UUID.randomUUID().toString(),
            query = preset.name,
            equations = items.map { it.label },
            presetId = preset.id
        )
        val updatedHistory = listOf(newEntry) + _uiState.value.history.take(19)

        _uiState.update {
            it.copy(
                queryInput = preset.name,
                items = items,
                viewport = preset.viewport,
                defaultViewport = preset.viewport,
                animationDurationMs = preset.preferredDurationMs,
                analysis = mergedAnalysis,
                isAiPowered = false,
                isLoading = false,
                errorMessage = null,
                history = updatedHistory,
                activePresetId = preset.id,
                isPresetsSheetOpen = false,
                isHistoryDialogOpen = false,
                animationProgress = 0f,
                isPlaying = autoStartAnimation
            )
        }

        if (autoStartAnimation) {
            startAnimation()
        }
    }

    private fun buildPresetExplanation(preset: CurvePreset, analysis: GraphAnalysis): String {
        return buildString {
            append("${preset.name} (${preset.subtitle})\n")
            append("Formula: ${preset.formulaPreview}\n\n")
            append(preset.description)
            if (analysis.roots.isNotEmpty() || analysis.extrema.isNotEmpty()) {
                append("\n\n")
                if (analysis.roots.isNotEmpty()) {
                    val sampleRoots = analysis.roots.take(6).joinToString(", ") { "x = ${MathAnalyzer.formatNum(it.x)}" }
                    append("Sample roots in view: $sampleRoots\n")
                }
            }
        }.trim()
    }

    private fun processQuery(query: String, autoStartAnimation: Boolean = true) {
        // Instantly match curated famous curves by name/keyword when entered in the search bar
        val matchedPreset = CurvePresets.findByQuery(query)
        if (matchedPreset != null) {
            loadPreset(matchedPreset, autoStartAnimation = autoStartAnimation)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val interpretation = GeminiInterpreter.interpretAndExplain(query)

            if (interpretation.items.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "I couldn't understand that mathematical expression.\nTry something like y = x², y = sin(x), or x² + y² = 25."
                    )
                }
                return@launch
            }

            val analysis = MathAnalyzer.analyze(interpretation.items, interpretation.viewport)
            val finalExplanation = interpretation.analysisExplanation ?: analysis.explanation
            val mergedAnalysis = analysis.copy(explanation = finalExplanation)

            // Add to history
            val newEntry = HistoryEntry(
                id = UUID.randomUUID().toString(),
                query = query,
                equations = interpretation.items.map { it.label }
            )
            val updatedHistory = listOf(newEntry) + _uiState.value.history.take(19)

            _uiState.update {
                it.copy(
                    items = interpretation.items,
                    viewport = interpretation.viewport,
                    defaultViewport = interpretation.viewport,
                    animationDurationMs = 2400L,
                    analysis = mergedAnalysis,
                    isAiPowered = interpretation.isAiPowered,
                    isLoading = false,
                    history = updatedHistory,
                    activePresetId = null,
                    animationProgress = 0f,
                    isPlaying = autoStartAnimation
                )
            }

            if (autoStartAnimation) {
                startAnimation()
            }
        }
    }

    fun play() {
        _uiState.update { it.copy(isPlaying = true) }
        startAnimation()
    }

    fun pause() {
        _uiState.update { it.copy(isPlaying = false) }
        animationJob?.cancel()
    }

    fun togglePlayPause() {
        if (_uiState.value.isPlaying) {
            pause()
        } else {
            if (_uiState.value.animationProgress >= 1f) {
                replay()
            } else {
                play()
            }
        }
    }

    fun replay() {
        _uiState.update { it.copy(animationProgress = 0f, isPlaying = true) }
        startAnimation()
    }

    fun setProgress(progress: Float) {
        _uiState.update { it.copy(animationProgress = progress.coerceIn(0f, 1f)) }
    }

    fun setSpeed(speed: Float) {
        _uiState.update { it.copy(animationSpeed = speed) }
    }

    fun setViewport(newViewport: Viewport) {
        _uiState.update { it.copy(viewport = newViewport) }
        refreshAnalysis()
    }

    fun zoomIn() {
        val currentVp = _uiState.value.viewport
        _uiState.update { it.copy(viewport = currentVp.zoom(0.75)) }
        refreshAnalysis()
    }

    fun zoomOut() {
        val currentVp = _uiState.value.viewport
        _uiState.update { it.copy(viewport = currentVp.zoom(1.33)) }
        refreshAnalysis()
    }

    fun resetView() {
        val defaultVp = _uiState.value.defaultViewport
        _uiState.update { it.copy(viewport = defaultVp) }
        refreshAnalysis()
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleAxes() {
        _uiState.update { it.copy(showAxes = !it.showAxes) }
    }

    fun toggleLabels() {
        _uiState.update { it.copy(showLabels = !it.showLabels) }
    }

    fun toggleSpecialPoints() {
        _uiState.update { it.copy(showSpecialPoints = !it.showSpecialPoints) }
    }

    fun toggleFullscreen() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun toggleItemVisibility(id: String) {
        val updated = _uiState.value.items.map { item ->
            if (item.id == id) {
                when (item) {
                    is GraphItem.Explicit -> item.copy(isVisible = !item.isVisible)
                    is GraphItem.Parametric -> item.copy(isVisible = !item.isVisible)
                    is GraphItem.Implicit -> item.copy(isVisible = !item.isVisible)
                    is GraphItem.InequalityPlot -> item.copy(isVisible = !item.isVisible)
                    is GraphItem.Piecewise -> item.copy(isVisible = !item.isVisible)
                    is GraphItem.Point -> item.copy(isVisible = !item.isVisible)
                    is GraphItem.Trajectory -> item.copy(isVisible = !item.isVisible)
                }
            } else item
        }
        _uiState.update { it.copy(items = updated) }
        refreshAnalysis()
    }

    fun deleteItem(id: String) {
        val updated = _uiState.value.items.filter { it.id != id }
        _uiState.update { it.copy(items = updated, activePresetId = if (updated.isEmpty()) null else it.activePresetId) }
        refreshAnalysis()
    }

    fun clearAllItems() {
        _uiState.update { it.copy(items = emptyList(), analysis = GraphAnalysis(), activePresetId = null) }
    }

    fun openAddDialog() {
        _uiState.update { it.copy(isAddEditDialogOpen = true, editingItem = null) }
    }

    fun openEditDialog(item: GraphItem) {
        _uiState.update { it.copy(isAddEditDialogOpen = true, editingItem = item) }
    }

    fun dismissAddEditDialog() {
        _uiState.update { it.copy(isAddEditDialogOpen = false, editingItem = null) }
    }

    fun saveEquation(item: GraphItem) {
        val existing = _uiState.value.items
        val index = existing.indexOfFirst { it.id == item.id }
        val updated = if (index >= 0) {
            existing.toMutableList().apply { set(index, item) }
        } else {
            existing + item
        }
        _uiState.update {
            it.copy(
                items = updated,
                isAddEditDialogOpen = false,
                editingItem = null,
                animationProgress = 0f,
                isPlaying = true
            )
        }
        refreshAnalysis()
        startAnimation()
    }

    fun openHistoryDialog() {
        _uiState.update { it.copy(isHistoryDialogOpen = true) }
    }

    fun dismissHistoryDialog() {
        _uiState.update { it.copy(isHistoryDialogOpen = false) }
    }

    fun restoreHistory(entry: HistoryEntry) {
        val preset = entry.presetId?.let { CurvePresets.findById(it) }
        if (preset != null) {
            loadPreset(preset, autoStartAnimation = true)
            return
        }
        _uiState.update { it.copy(queryInput = entry.query, isHistoryDialogOpen = false) }
        processQuery(entry.query, autoStartAnimation = true)
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
    }

    fun openExportDialog() {
        _uiState.update { it.copy(isExportDialogOpen = true) }
    }

    fun dismissExportDialog() {
        _uiState.update { it.copy(isExportDialogOpen = false) }
    }

    private fun refreshAnalysis() {
        val state = _uiState.value
        val analysis = MathAnalyzer.analyze(state.items, state.viewport)
        val activePreset = state.activePresetId?.let { CurvePresets.findById(it) }
        val finalAnalysis = if (activePreset != null && state.items.isNotEmpty()) {
            analysis.copy(
                title = activePreset.name,
                explanation = buildPresetExplanation(activePreset, analysis)
            )
        } else {
            analysis
        }
        _uiState.update { it.copy(analysis = finalAnalysis) }
    }

    private fun startAnimation() {
        animationJob?.cancel()
        animationJob = viewModelScope.launch {
            val totalDurationMs = _uiState.value.animationDurationMs.coerceAtLeast(800L)
            val frameIntervalMs = 16L
            while (_uiState.value.animationProgress < 1.0f && _uiState.value.isPlaying) {
                val speed = _uiState.value.animationSpeed
                val step = (frameIntervalMs.toFloat() / totalDurationMs.toFloat()) * speed
                val nextProgress = (_uiState.value.animationProgress + step).coerceAtMost(1.0f)
                _uiState.update { it.copy(animationProgress = nextProgress) }
                if (nextProgress >= 1.0f) {
                    _uiState.update { it.copy(isPlaying = false) }
                    break
                }
                delay(frameIntervalMs)
            }
        }
    }
}
