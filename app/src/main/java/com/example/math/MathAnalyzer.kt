package com.example.math

import com.example.ui.theme.*
import java.util.UUID
import kotlin.math.*

object MathAnalyzer {

    fun analyze(items: List<GraphItem>, viewport: Viewport): GraphAnalysis {
        if (items.isEmpty()) {
            return GraphAnalysis(
                title = "Empty Graph",
                explanation = "Enter a mathematical equation or question above to plot curves and view detailed mathematical properties."
            )
        }

        val roots = mutableListOf<SpecialPoint>()
        val yIntercepts = mutableListOf<SpecialPoint>()
        val extrema = mutableListOf<SpecialPoint>()
        val intersections = mutableListOf<SpecialPoint>()
        var vertex: SpecialPoint? = null
        val summaries = mutableListOf<String>()

        val visibleItems = items.filter { it.isVisible }
        val explicitItems = visibleItems.filterIsInstance<GraphItem.Explicit>()

        for (item in visibleItems) {
            when (item) {
                is GraphItem.Explicit -> summaries.add("${item.label}: y = ${item.expression}")
                is GraphItem.Parametric -> summaries.add("${item.label}: x(t) = ${item.xExpr}, y(t) = ${item.yExpr}")
                is GraphItem.Implicit -> summaries.add("${item.label}: ${item.equationStr}")
                is GraphItem.InequalityPlot -> summaries.add("${item.label}: y ${item.op.symbol} ${item.expr}")
                is GraphItem.Piecewise -> summaries.add(item.label)
                is GraphItem.Point -> summaries.add("${item.label} (${formatNum(item.x)}, ${formatNum(item.y)})")
                is GraphItem.Trajectory -> summaries.add("${item.label}: ${item.formulaDisplay}")
            }
        }

        for (item in explicitItems) {
            val parser = MathExpressionParser(item.expression)

            // Y-intercept at x = 0
            val yAt0 = parser.evaluate(x = 0.0)
            if (!yAt0.isNaN() && !yAt0.isInfinite() && yAt0 in viewport.yMin..viewport.yMax) {
                yIntercepts.add(
                    SpecialPoint(
                        id = UUID.randomUUID().toString(),
                        x = 0.0,
                        y = roundTo(yAt0, 4),
                        label = "(0, ${formatNum(yAt0)})",
                        type = SpecialPointType.Y_INTERCEPT,
                        color = item.color
                    )
                )
            }

            // Numerical root finding across viewport x range
            val sampleCount = 200
            val dx = viewport.width / sampleCount
            var prevX = viewport.xMin
            var prevY = parser.evaluate(x = prevX)

            for (i in 1..sampleCount) {
                val currX = viewport.xMin + i * dx
                val currY = parser.evaluate(x = currX)

                if (!prevY.isNaN() && !currY.isNaN()) {
                    // Check sign change (root)
                    if (prevY * currY <= 0 && abs(currY - prevY) < viewport.height * 2) {
                        val rootX = findRootBisection(parser, prevX, currX)
                        if (!rootX.isNaN() && roots.none { abs(it.x - rootX) < 0.01 }) {
                            roots.add(
                                SpecialPoint(
                                    id = UUID.randomUUID().toString(),
                                    x = roundTo(rootX, 4),
                                    y = 0.0,
                                    label = "(${formatNum(rootX)}, 0)",
                                    type = SpecialPointType.ROOT,
                                    color = item.color
                                )
                            )
                        }
                    }

                    // Check numerical derivative sign change (extrema)
                    val derivPrev = numericalDerivative(parser, prevX)
                    val derivCurr = numericalDerivative(parser, currX)
                    if (!derivPrev.isNaN() && !derivCurr.isNaN() && derivPrev * derivCurr < 0) {
                        val extremumX = findExtremum(parser, prevX, currX)
                        if (!extremumX.isNaN()) {
                            val extremumY = parser.evaluate(x = extremumX)
                            if (!extremumY.isNaN() && extrema.none { abs(it.x - extremumX) < 0.01 }) {
                                val isMin = derivPrev < 0
                                val type = if (isMin) SpecialPointType.LOCAL_MIN else SpecialPointType.LOCAL_MAX
                                extrema.add(
                                    SpecialPoint(
                                        id = UUID.randomUUID().toString(),
                                        x = roundTo(extremumX, 4),
                                        y = roundTo(extremumY, 4),
                                        label = "(${formatNum(extremumX)}, ${formatNum(extremumY)})",
                                        type = type,
                                        color = item.color
                                    )
                                )
                            }
                        }
                    }
                }

                prevX = currX
                prevY = currY
            }

            // Check if quadratic for vertex
            checkQuadraticVertex(item.expression)?.let {
                vertex = it
            }
        }

        // Intersections between explicit curves
        if (explicitItems.size >= 2) {
            for (i in 0 until explicitItems.size - 1) {
                for (j in i + 1 until explicitItems.size) {
                    val p1 = MathExpressionParser(explicitItems[i].expression)
                    val p2 = MathExpressionParser(explicitItems[j].expression)
                    val diffParser = object {
                        fun eval(x: Double): Double = p1.evaluate(x = x) - p2.evaluate(x = x)
                    }

                    val sampleCount = 200
                    val dx = viewport.width / sampleCount
                    var prevX = viewport.xMin
                    var prevDiff = diffParser.eval(prevX)

                    for (k in 1..sampleCount) {
                        val currX = viewport.xMin + k * dx
                        val currDiff = diffParser.eval(currX)

                        if (!prevDiff.isNaN() && !currDiff.isNaN() && prevDiff * currDiff <= 0) {
                            val interX = findZeroBisection({ diffParser.eval(it) }, prevX, currX)
                            if (!interX.isNaN() && intersections.none { abs(it.x - interX) < 0.01 }) {
                                val interY = p1.evaluate(x = interX)
                                if (!interY.isNaN() && interY in viewport.yMin..viewport.yMax) {
                                    intersections.add(
                                        SpecialPoint(
                                            id = UUID.randomUUID().toString(),
                                            x = roundTo(interX, 4),
                                            y = roundTo(interY, 4),
                                            label = "(${formatNum(interX)}, ${formatNum(interY)})",
                                            type = SpecialPointType.INTERSECTION,
                                            color = CurveAmber
                                        )
                                    )
                                }
                            }
                        }
                        prevX = currX
                        prevDiff = currDiff
                    }
                }
            }
        }

        // Symmetry detection for single explicit function
        var symmetryText: String? = null
        if (explicitItems.size == 1) {
            val p = MathExpressionParser(explicitItems[0].expression)
            var isEven = true
            var isOdd = true
            for (testVal in listOf(0.5, 1.0, 2.0, 3.14)) {
                val fPos = p.evaluate(x = testVal)
                val fNeg = p.evaluate(x = -testVal)
                if (!fPos.isNaN() && !fNeg.isNaN()) {
                    if (abs(fPos - fNeg) > 1e-4) isEven = false
                    if (abs(fPos + fNeg) > 1e-4) isOdd = false
                }
            }
            symmetryText = when {
                isEven -> "Even function (Symmetric about Y-axis: f(-x) = f(x))"
                isOdd -> "Odd function (Symmetric about Origin: f(-x) = -f(x))"
                else -> "No standard parity symmetry"
            }
        }

        val explanation = buildString {
            if (summaries.isNotEmpty()) {
                append("Active Equations:\n")
                summaries.forEach { append(" • $it\n") }
                append("\n")
            }
            if (roots.isNotEmpty()) {
                append("Roots (x-intercepts): ${roots.joinToString(", ") { "x = ${formatNum(it.x)}" }}\n")
            }
            if (yIntercepts.isNotEmpty()) {
                append("Y-Intercepts: ${yIntercepts.joinToString(", ") { "y = ${formatNum(it.y)}" }}\n")
            }
            if (vertex != null) {
                append("Parabolic Vertex: (${formatNum(vertex!!.x)}, ${formatNum(vertex!!.y)})\n")
            }
            if (extrema.isNotEmpty()) {
                append("Extrema: ${extrema.joinToString(", ") { "${it.type.displayName} at (${formatNum(it.x)}, ${formatNum(it.y)})" }}\n")
            }
            if (intersections.isNotEmpty()) {
                append("Intersections: ${intersections.joinToString(", ") { "(${formatNum(it.x)}, ${formatNum(it.y)})" }}\n")
            }
            if (symmetryText != null) {
                append("\nSymmetry: $symmetryText\n")
            }
        }

        return GraphAnalysis(
            title = if (explicitItems.size == 1) explicitItems[0].label else "Mathematical Analysis",
            equationSummaries = summaries,
            roots = roots,
            yIntercepts = yIntercepts,
            extrema = extrema,
            intersections = intersections,
            vertex = vertex,
            symmetry = symmetryText,
            explanation = explanation
        )
    }

    private fun findRootBisection(parser: MathExpressionParser, x0: Double, x1: Double): Double {
        var a = x0
        var b = x1
        for (i in 0..40) {
            val mid = (a + b) / 2.0
            val fa = parser.evaluate(x = a)
            val fm = parser.evaluate(x = mid)
            if (abs(fm) < 1e-8 || (b - a) < 1e-7) return mid
            if (fa * fm <= 0) b = mid else a = mid
        }
        return (a + b) / 2.0
    }

    private fun findZeroBisection(fn: (Double) -> Double, x0: Double, x1: Double): Double {
        var a = x0
        var b = x1
        for (i in 0..40) {
            val mid = (a + b) / 2.0
            val fa = fn(a)
            val fm = fn(mid)
            if (abs(fm) < 1e-8 || (b - a) < 1e-7) return mid
            if (fa * fm <= 0) b = mid else a = mid
        }
        return (a + b) / 2.0
    }

    private fun numericalDerivative(parser: MathExpressionParser, x: Double, h: Double = 1e-5): Double {
        val y1 = parser.evaluate(x = x + h)
        val y0 = parser.evaluate(x = x - h)
        return if (y1.isNaN() || y0.isNaN()) Double.NaN else (y1 - y0) / (2 * h)
    }

    private fun findExtremum(parser: MathExpressionParser, x0: Double, x1: Double): Double {
        return findZeroBisection({ numericalDerivative(parser, it) }, x0, x1)
    }

    private fun checkQuadraticVertex(expr: String): SpecialPoint? {
        val s = expr.replace(" ", "").lowercase()
        // Match standard ax^2 + bx + c forms
        val match = Regex("""^([+-]?\d*(?:\.\d+)?)x(?:\^2|²)(?:([+-]\d*(?:\.\d+)?)x)?(?:([+-]\d+(?:\.\d+)?))?$""").find(s)
        if (match != null) {
            val aStr = match.groupValues[1]
            val bStr = match.groupValues[2]
            val cStr = match.groupValues[3]

            val a = when (aStr) {
                "", "+" -> 1.0
                "-" -> -1.0
                else -> aStr.toDoubleOrNull() ?: 1.0
            }
            val b = when (bStr) {
                "", "+" -> 1.0
                "-" -> -1.0
                else -> bStr.toDoubleOrNull() ?: 0.0
            }
            val c = cStr.toDoubleOrNull() ?: 0.0

            if (a != 0.0) {
                val vx = -b / (2 * a)
                val vy = a * vx * vx + b * vx + c
                return SpecialPoint(
                    id = UUID.randomUUID().toString(),
                    x = roundTo(vx, 4),
                    y = roundTo(vy, 4),
                    label = "Vertex (${formatNum(vx)}, ${formatNum(vy)})",
                    type = SpecialPointType.VERTEX,
                    color = CurveAmber
                )
            }
        }
        return null
    }

    private fun roundTo(value: Double, decimals: Int): Double {
        var multiplier = 1.0
        repeat(decimals) { multiplier *= 10 }
        return round(value * multiplier) / multiplier
    }

    fun formatNum(value: Double): String {
        return if (abs(value - round(value)) < 1e-5) {
            round(value).toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", value)
        }
    }
}
