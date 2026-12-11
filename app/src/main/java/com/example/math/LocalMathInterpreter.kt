package com.example.math

import androidx.compose.ui.graphics.Color
import java.util.UUID
import kotlin.math.*

data class InterpretationResult(
    val items: List<GraphItem>,
    val suggestedViewport: Viewport = Viewport(-10.0, 10.0, -10.0, 10.0),
    val message: String? = null,
    val queryType: String = "graph"
)

object LocalMathInterpreter {

    fun interpret(query: String): InterpretationResult {
        val raw = query.trim()
        if (raw.isEmpty()) {
            return InterpretationResult(emptyList())
        }

        // 0. Famous mathematical curve presets (Lissajous, Cardioid, Lorenz, etc.)
        CurvePresets.findByQuery(raw)?.let { preset ->
            return InterpretationResult(
                items = preset.buildItems(),
                suggestedViewport = preset.viewport,
                message = preset.description,
                queryType = "preset"
            )
        }

        val lower = raw.lowercase()

        // 1. Natural Language Pattern matching
        when {
            lower.contains("parabola") || lower.contains("x squared") || lower == "y=x^2" || lower == "y=x²" -> {
                val item = GraphItem.Explicit(
                    id = UUID.randomUUID().toString(),
                    expression = "x^2",
                    label = "y = x²",
                    color = COLOR_PALETTE[0]
                )
                return InterpretationResult(
                    items = listOf(item),
                    suggestedViewport = Viewport(-5.0, 5.0, -2.0, 15.0)
                )
            }

            lower.contains("spiral") -> {
                val item = GraphItem.Parametric(
                    id = UUID.randomUUID().toString(),
                    xExpr = "0.3 * t * cos(t)",
                    yExpr = "0.3 * t * sin(t)",
                    tMin = 0.0,
                    tMax = 8 * Math.PI,
                    label = "Spiral: r = 0.3t",
                    color = COLOR_PALETTE[0]
                )
                return InterpretationResult(
                    items = listOf(item),
                    suggestedViewport = Viewport(-10.0, 10.0, -10.0, 10.0)
                )
            }

            lower.contains("circle") -> {
                val radiusMatch = Regex("""radius\s*(\d+(?:\.\d+)?)""").find(lower)
                val r = radiusMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 5.0
                val r2 = r * r
                val item = GraphItem.Implicit(
                    id = UUID.randomUUID().toString(),
                    equationStr = "x² + y² = ${MathAnalyzer.formatNum(r2)}",
                    lhsExpr = "x^2 + y^2 - $r2",
                    rhsExpr = "0",
                    label = "Circle (r = ${MathAnalyzer.formatNum(r)})",
                    color = COLOR_PALETTE[0]
                )
                val pad = r * 1.4
                return InterpretationResult(
                    items = listOf(item),
                    suggestedViewport = Viewport(-pad, pad, -pad, pad)
                )
            }

            lower.contains("sine and cosine") || (lower.contains("sin") && lower.contains("cos") && lower.contains("and")) -> {
                val item1 = GraphItem.Explicit(
                    id = UUID.randomUUID().toString(),
                    expression = "sin(x)",
                    label = "y = sin(x)",
                    color = COLOR_PALETTE[0]
                )
                val item2 = GraphItem.Explicit(
                    id = UUID.randomUUID().toString(),
                    expression = "cos(x)",
                    label = "y = cos(x)",
                    color = COLOR_PALETTE[1]
                )
                return InterpretationResult(
                    items = listOf(item1, item2),
                    suggestedViewport = Viewport(-7.0, 7.0, -2.0, 2.0)
                )
            }
        }

        // 2. Point plotting parsing: e.g. "plot (2,3)" or "plot points (1,2), (3,5), (-2,4)" or "(2,3)"
        val pointMatches = Regex("""\(\s*([+-]?\d+(?:\.\d+)?)\s*,\s*([+-]?\d+(?:\.\d+)?)\s*\)""").findAll(raw).toList()
        if (pointMatches.isNotEmpty() && (lower.startsWith("plot") || lower.startsWith("point") || pointMatches.size == 1 && raw.startsWith("("))) {
            val pointItems = pointMatches.mapIndexed { idx, m ->
                val x = m.groupValues[1].toDouble()
                val y = m.groupValues[2].toDouble()
                GraphItem.Point(
                    id = UUID.randomUUID().toString(),
                    x = x,
                    y = y,
                    label = "P${idx + 1}(${m.groupValues[1]}, ${m.groupValues[2]})",
                    color = COLOR_PALETTE[idx % COLOR_PALETTE.size]
                )
            }
            val xs = pointItems.map { it.x }
            val ys = pointItems.map { it.y }
            val xMin = (xs.minOrNull() ?: 0.0) - 4.0
            val xMax = (xs.maxOrNull() ?: 0.0) + 4.0
            val yMin = (ys.minOrNull() ?: 0.0) - 4.0
            val yMax = (ys.maxOrNull() ?: 0.0) + 4.0

            return InterpretationResult(
                items = pointItems,
                suggestedViewport = Viewport(xMin, xMax, yMin, yMax)
            )
        }

        // 3. Piecewise function parsing: e.g. "f(x) = x^2 for x < 0 and f(x) = 2x for x >= 0"
        if (lower.contains("for x") || lower.contains("piecewise") || (lower.contains("when x") && lower.contains("f("))) {
            val parsedPiecewise = parsePiecewise(raw)
            if (parsedPiecewise != null) {
                return InterpretationResult(
                    items = listOf(parsedPiecewise),
                    suggestedViewport = Viewport(-8.0, 8.0, -8.0, 8.0)
                )
            }
        }

        // 4. Parametric equations: e.g. "x = cos(t), y = sin(t)" or "x = t*cos(t) and y = t*sin(t)"
        if ((lower.contains("x =") || lower.contains("x=")) && (lower.contains("y =") || lower.contains("y="))) {
            val parametric = parseParametric(raw)
            if (parametric != null) {
                return InterpretationResult(
                    items = listOf(parametric),
                    suggestedViewport = Viewport(-8.0, 8.0, -8.0, 8.0)
                )
            }
        }

        // 5. Inequalities: e.g. "y > x^2", "y <= 2x + 1", "y < sin(x)"
        for (op in listOf(">=", "<=", "≥", "≤", ">", "<")) {
            if (raw.contains(op) && (lower.startsWith("y") || lower.contains(" y "))) {
                val inequality = parseInequality(raw, op)
                if (inequality != null) {
                    return InterpretationResult(
                        items = listOf(inequality),
                        suggestedViewport = Viewport(-8.0, 8.0, -8.0, 8.0)
                    )
                }
            }
        }

        // 6. Split multiple equations by "and", ";", or "," (if not within parens)
        val equationStrings = splitEquations(raw)
        val items = mutableListOf<GraphItem>()

        for (eqStr in equationStrings) {
            val clean = eqStr.trim()
            if (clean.isEmpty()) continue

            val parsed = parseSingleEquation(clean, items.size)
            if (parsed != null) {
                items.add(parsed)
            }
        }

        if (items.isNotEmpty()) {
            val viewport = calculateDefaultViewport(items)
            return InterpretationResult(
                items = items,
                suggestedViewport = viewport
            )
        }

        // Fallback: try parsing as raw expression y = expr
        val singleExpr = parseSingleEquation("y = $raw", 0)
        if (singleExpr != null) {
            return InterpretationResult(
                items = listOf(singleExpr),
                suggestedViewport = Viewport(-10.0, 10.0, -10.0, 10.0)
            )
        }

        return InterpretationResult(
            items = emptyList(),
            message = "I couldn't understand that mathematical expression.\nTry something like y = x², y = sin(x), or x² + y² = 25."
        )
    }

    private fun parseSingleEquation(eq: String, index: Int): GraphItem? {
        val color = COLOR_PALETTE[index % COLOR_PALETTE.size]
        var s = eq.trim()

        // Clean natural language prefixes
        s = s.replace(Regex("""^(?:plot|graph|show|draw|find the (?:intersection|roots|vertex) of)\s+""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""^the\s+graph\s+of\s+""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""^equation\s+""", RegexOption.IGNORE_CASE), "")

        // Explicit vertical line: x = 3
        val vertMatch = Regex("""^x\s*=\s*([+-]?\d+(?:\.\d+)?)$""", RegexOption.IGNORE_CASE).find(s)
        if (vertMatch != null) {
            val xVal = vertMatch.groupValues[1]
            return GraphItem.Implicit(
                id = UUID.randomUUID().toString(),
                equationStr = "x = $xVal",
                lhsExpr = "x - $xVal",
                rhsExpr = "0",
                label = "x = $xVal",
                color = color
            )
        }

        // Implicit equation: contains 'x' and 'y' with '=' e.g. x^2 + y^2 = 25 or xy = 6
        if (s.contains("=") && (s.contains("x") || s.contains("X")) && (s.contains("y") || s.contains("Y"))) {
            val parts = s.split("=")
            if (parts.size == 2) {
                val lhs = parts[0].trim()
                val rhs = parts[1].trim()

                // Check if simple explicit y = f(x)
                if (lhs.lowercase() == "y" && !rhs.lowercase().contains("y")) {
                    return GraphItem.Explicit(
                        id = UUID.randomUUID().toString(),
                        expression = rhs,
                        label = "y = $rhs",
                        color = color
                    )
                }

                // Check if simple explicit x = f(y) or implicit
                val diffExpr = "($lhs) - ($rhs)"
                return GraphItem.Implicit(
                    id = UUID.randomUUID().toString(),
                    equationStr = s,
                    lhsExpr = diffExpr,
                    rhsExpr = "0",
                    label = s,
                    color = color
                )
            }
        }

        // Explicit functions: y = ... or f(x) = ...
        if (s.contains("=")) {
            val parts = s.split("=")
            val rhs = parts[1].trim()
            return GraphItem.Explicit(
                id = UUID.randomUUID().toString(),
                expression = rhs,
                label = "y = $rhs",
                color = color
            )
        }

        // If no '=', treat as expression y = expr
        val testParser = MathExpressionParser(s)
        val testVal = testParser.evaluate(x = 1.0)
        if (!testVal.isNaN() || !testParser.evaluate(x = 0.0).isNaN() || !testParser.evaluate(x = 2.0).isNaN()) {
            return GraphItem.Explicit(
                id = UUID.randomUUID().toString(),
                expression = s,
                label = "y = $s",
                color = color
            )
        }

        return null
    }

    private fun parseParametric(input: String): GraphItem? {
        val s = input.replace("and", ",").trim()
        val xMatch = Regex("""x\s*=\s*([^,;]+)""", RegexOption.IGNORE_CASE).find(s)
        val yMatch = Regex("""y\s*=\s*([^,;]+)""", RegexOption.IGNORE_CASE).find(s)

        if (xMatch != null && yMatch != null) {
            val xExpr = xMatch.groupValues[1].trim()
            val yExpr = yMatch.groupValues[1].trim()
            return GraphItem.Parametric(
                id = UUID.randomUUID().toString(),
                xExpr = xExpr,
                yExpr = yExpr,
                tMin = -2 * Math.PI,
                tMax = 2 * Math.PI,
                label = "x(t) = $xExpr, y(t) = $yExpr",
                color = COLOR_PALETTE[0]
            )
        }
        return null
    }

    private fun parseInequality(input: String, opStr: String): GraphItem? {
        val op = InequalityOp.fromString(opStr) ?: return null
        val parts = input.split(opStr)
        if (parts.size == 2) {
            val lhs = parts[0].trim()
            val rhs = parts[1].trim()
            if (lhs.lowercase() == "y") {
                return GraphItem.InequalityPlot(
                    id = UUID.randomUUID().toString(),
                    expr = rhs,
                    op = op,
                    label = "y ${op.symbol} $rhs",
                    color = COLOR_PALETTE[0]
                )
            }
        }
        return null
    }

    private fun parsePiecewise(input: String): GraphItem? {
        // e.g. f(x) = x^2 for x < 0 and f(x) = 2x for x >= 0
        val parts = input.split(Regex("""(?i)\band\b|;"""))
        val pieces = mutableListOf<PiecewisePiece>()

        for (p in parts) {
            val forMatch = Regex("""(?:f\(x\)\s*=\s*)?([^f]+?)\s+(?:for|when|if)\s+x\s*([<>]=?|≤|≥)\s*([+-]?\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE).find(p.trim())
            if (forMatch != null) {
                val expr = forMatch.groupValues[1].trim()
                val op = forMatch.groupValues[2].trim()
                val bound = forMatch.groupValues[3].toDoubleOrNull() ?: 0.0

                val piece = when (op) {
                    "<" -> PiecewisePiece(expr, xMin = -100.0, minInclusive = false, xMax = bound, maxInclusive = false)
                    "<=", "≤" -> PiecewisePiece(expr, xMin = -100.0, minInclusive = false, xMax = bound, maxInclusive = true)
                    ">" -> PiecewisePiece(expr, xMin = bound, minInclusive = false, xMax = 100.0, maxInclusive = false)
                    ">=", "≥" -> PiecewisePiece(expr, xMin = bound, minInclusive = true, xMax = 100.0, maxInclusive = false)
                    else -> PiecewisePiece(expr)
                }
                pieces.add(piece)
            }
        }

        if (pieces.isNotEmpty()) {
            return GraphItem.Piecewise(
                id = UUID.randomUUID().toString(),
                pieces = pieces,
                label = "Piecewise Function",
                color = COLOR_PALETTE[0]
            )
        }
        return null
    }

    private fun splitEquations(query: String): List<String> {
        val s = query
            .replace(Regex("""(?i)\bplot\b"""), "")
            .replace(Regex("""(?i)\bgraph\b"""), "")
            .trim()

        val results = mutableListOf<String>()
        val parts = s.split(Regex("""(?i)\band\b|;"""))
        for (part in parts) {
            val commaParts = part.split(",")
            for (cp in commaParts) {
                val trimmed = cp.trim()
                if (trimmed.isNotEmpty()) {
                    results.add(trimmed)
                }
            }
        }
        return results
    }

    private fun calculateDefaultViewport(items: List<GraphItem>): Viewport {
        for (item in items) {
            if (item is GraphItem.Implicit) {
                val matchCircle = Regex("""x\^2\s*\+\s*y\^2\s*=\s*(\d+(?:\.\d+)?)""").find(item.equationStr)
                if (matchCircle != null) {
                    val r2 = matchCircle.groupValues[1].toDoubleOrNull() ?: 25.0
                    val r = sqrt(r2)
                    val pad = r * 1.3
                    return Viewport(-pad, pad, -pad, pad)
                }
            }
            if (item is GraphItem.Explicit) {
                val expr = item.expression.lowercase()
                if (expr.contains("sin") || expr.contains("cos") || expr.contains("tan")) {
                    return Viewport(-7.0, 7.0, -2.5, 2.5)
                }
                if (expr == "x^2" || expr == "x²") {
                    return Viewport(-5.0, 5.0, -2.0, 15.0)
                }
                if (expr.contains("e^x") || expr.contains("exp")) {
                    return Viewport(-4.0, 4.0, -1.0, 10.0)
                }
                if (expr.contains("ln") || expr.contains("log")) {
                    return Viewport(-1.0, 10.0, -4.0, 4.0)
                }
            }
        }
        return Viewport(-10.0, 10.0, -10.0, 10.0)
    }
}
