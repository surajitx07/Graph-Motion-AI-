package com.example.math

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class InequalityOp(val symbol: String) {
    GREATER_THAN(">"),
    GREATER_EQUAL("≥"),
    LESS_THAN("<"),
    LESS_EQUAL("≤");

    companion object {
        fun fromString(s: String): InequalityOp? = when (s.trim()) {
            ">" -> GREATER_THAN
            ">=", "≥" -> GREATER_EQUAL
            "<" -> LESS_THAN
            "<=", "≤" -> LESS_EQUAL
            else -> null
        }
    }
}

enum class SpecialPointType(val displayName: String) {
    ROOT("Root / X-Intercept"),
    Y_INTERCEPT("Y-Intercept"),
    VERTEX("Vertex"),
    LOCAL_MIN("Local Min"),
    LOCAL_MAX("Local Max"),
    INTERSECTION("Intersection"),
    PLOT_POINT("Point")
}

data class SpecialPoint(
    val id: String,
    val x: Double,
    val y: Double,
    val label: String,
    val type: SpecialPointType,
    val color: Color = CurveAmber
)

data class PiecewisePiece(
    val exprStr: String,
    val xMin: Double = -100.0,
    val minInclusive: Boolean = false,
    val xMax: Double = 100.0,
    val maxInclusive: Boolean = false
)

sealed class GraphItem {
    abstract val id: String
    abstract val label: String
    abstract val color: Color
    abstract val isVisible: Boolean

    data class Explicit(
        override val id: String,
        val expression: String,
        override val label: String,
        override val color: Color,
        override val isVisible: Boolean = true,
        val domainMin: Double = Double.NEGATIVE_INFINITY,
        val domainMax: Double = Double.POSITIVE_INFINITY
    ) : GraphItem()

    data class Parametric(
        override val id: String,
        val xExpr: String,
        val yExpr: String,
        val tMin: Double = -6.283185307179586,
        val tMax: Double = 6.283185307179586,
        override val label: String,
        override val color: Color,
        override val isVisible: Boolean = true,
        val samples: Int = 1000
    ) : GraphItem()

    data class Implicit(
        override val id: String,
        val equationStr: String, // e.g. "x^2 + y^2 = 25"
        val lhsExpr: String,     // e.g. "x^2 + y^2"
        val rhsExpr: String,     // e.g. "25"
        override val label: String,
        override val color: Color,
        override val isVisible: Boolean = true
    ) : GraphItem()

    data class InequalityPlot(
        override val id: String,
        val expr: String,
        val op: InequalityOp,
        override val label: String,
        override val color: Color,
        override val isVisible: Boolean = true
    ) : GraphItem()

    data class Piecewise(
        override val id: String,
        val pieces: List<PiecewisePiece>,
        override val label: String,
        override val color: Color,
        override val isVisible: Boolean = true
    ) : GraphItem()

    data class Point(
        override val id: String,
        val x: Double,
        val y: Double,
        override val label: String,
        override val color: Color,
        override val isVisible: Boolean = true
    ) : GraphItem()

    data class Trajectory(
        override val id: String,
        val points: List<Pair<Double, Double>>,
        val formulaDisplay: String,
        val systemType: String = "Dynamical System (RK4)",
        override val label: String,
        override val color: Color,
        val secondaryColor: Color? = null,
        override val isVisible: Boolean = true
    ) : GraphItem()
}

data class Viewport(
    val xMin: Double = -10.0,
    val xMax: Double = 10.0,
    val yMin: Double = -10.0,
    val yMax: Double = 10.0
) {
    val width: Double get() = xMax - xMin
    val height: Double get() = yMax - yMin

    fun zoom(factor: Double, centerX: Double = (xMin + xMax) / 2.0, centerY: Double = (yMin + yMax) / 2.0): Viewport {
        val newWidth = width * factor
        val newHeight = height * factor
        val clampedWidth = newWidth.coerceIn(0.1, 1000.0)
        val clampedHeight = newHeight.coerceIn(0.1, 1000.0)
        return Viewport(
            xMin = centerX - clampedWidth / 2.0,
            xMax = centerX + clampedWidth / 2.0,
            yMin = centerY - clampedHeight / 2.0,
            yMax = centerY + clampedHeight / 2.0
        )
    }

    fun pan(dxMath: Double, dyMath: Double): Viewport {
        return Viewport(
            xMin = xMin - dxMath,
            xMax = xMax - dxMath,
            yMin = yMin - dyMath,
            yMax = yMax - dyMath
        )
    }
}

data class GraphAnalysis(
    val title: String = "",
    val equationSummaries: List<String> = emptyList(),
    val domain: String? = null,
    val range: String? = null,
    val roots: List<SpecialPoint> = emptyList(),
    val yIntercepts: List<SpecialPoint> = emptyList(),
    val extrema: List<SpecialPoint> = emptyList(),
    val intersections: List<SpecialPoint> = emptyList(),
    val vertex: SpecialPoint? = null,
    val symmetry: String? = null,
    val explanation: String = ""
)

data class HistoryEntry(
    val id: String,
    val query: String,
    val timestamp: Long = System.currentTimeMillis(),
    val equations: List<String>,
    val presetId: String? = null
)

// Pre-defined color cycle for multiple equations
val COLOR_PALETTE = listOf(
    CurveCyan,
    CurveMagenta,
    CurvePurple,
    CurveEmerald,
    CurveAmber,
    CurveOrange,
    CurveIndigo,
    CurveTeal
)
