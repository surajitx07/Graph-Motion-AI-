package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.math.*
import com.example.ui.theme.*
import kotlin.math.*

@Composable
fun GraphCanvas(
    viewport: Viewport,
    items: List<GraphItem>,
    specialPoints: List<SpecialPoint>,
    animationProgress: Float, // 0f to 1f
    showGrid: Boolean = true,
    showAxes: Boolean = true,
    showLabels: Boolean = true,
    showSpecialPoints: Boolean = true,
    onViewportChange: (Viewport) -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectorPoint by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb(200, 203, 213, 225)
            textSize = 28f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
    }

    val pointLabelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    val cachedParametricPoints = remember(items) {
        items.filterIsInstance<GraphItem.Parametric>().associate { item ->
            val xParser = MathExpressionParser(item.xExpr)
            val yParser = MathExpressionParser(item.yExpr)
            val totalSamples = item.samples.coerceIn(200, 4000)
            val dt = (item.tMax - item.tMin) / totalSamples
            val pts = ArrayList<Pair<Double, Double>>(totalSamples + 1)
            for (i in 0..totalSamples) {
                val t = item.tMin + i * dt
                pts.add(xParser.evaluate(t = t) to yParser.evaluate(t = t))
            }
            item.id to pts
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MathBackground)
            .testTag("graph_canvas_container")
            .pointerInput(viewport) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val transform = CanvasTransform(viewport, Size(size.width.toFloat(), size.height.toFloat()))
                    val mathCentroid = transform.toMathPoint(centroid)

                    var newVp = viewport
                    if (zoom != 1f) {
                        newVp = newVp.zoom(
                            factor = (1f / zoom).toDouble(),
                            centerX = mathCentroid.first,
                            centerY = mathCentroid.second
                        )
                    }

                    if (pan != Offset.Zero) {
                        val dxMath = (pan.x / size.width.toFloat()) * newVp.width
                        val dyMath = -(pan.y / size.height.toFloat()) * newVp.height
                        newVp = newVp.pan(dxMath, dyMath)
                    }

                    onViewportChange(newVp)
                }
            }
            .pointerInput(viewport) {
                detectTapGestures { tapOffset ->
                    val transform = CanvasTransform(viewport, Size(size.width.toFloat(), size.height.toFloat()))
                    inspectorPoint = transform.toMathPoint(tapOffset)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize().testTag("graph_canvas")) {
            val transform = CanvasTransform(viewport, size)

            // 1. Draw Grid
            if (showGrid) {
                drawGrid(viewport, transform, size, textPaint, showLabels)
            }

            // 2. Draw Axes
            if (showAxes) {
                drawAxes(viewport, transform, size, textPaint, showLabels)
            }

            // 3. Draw Graph Items with Progressive Animation
            items.filter { it.isVisible }.forEachIndexed { index, item ->
                // Staggered progress if multiple equations
                val curveProgress = calculateStaggeredProgress(
                    globalProgress = animationProgress,
                    itemIndex = index,
                    totalItems = items.size
                )

                if (curveProgress > 0f) {
                    when (item) {
                        is GraphItem.Explicit -> drawExplicitCurve(item, viewport, transform, curveProgress)
                        is GraphItem.Parametric -> drawParametricCurve(item, cachedParametricPoints[item.id], transform, curveProgress)
                        is GraphItem.Implicit -> drawImplicitCurve(item, viewport, transform, curveProgress)
                        is GraphItem.InequalityPlot -> drawInequality(item, viewport, transform, curveProgress)
                        is GraphItem.Piecewise -> drawPiecewise(item, viewport, transform, curveProgress)
                        is GraphItem.Point -> drawSinglePoint(item, transform, curveProgress, pointLabelPaint)
                        is GraphItem.Trajectory -> drawTrajectoryCurve(item, transform, curveProgress)
                    }
                }
            }

            // 4. Draw Analysis Special Points (Roots, Intercepts, Extrema, Intersections, Vertex)
            if (showSpecialPoints && animationProgress >= 0.8f) {
                val pointProgress = ((animationProgress - 0.8f) / 0.2f).coerceIn(0f, 1f)
                drawSpecialPoints(specialPoints, transform, pointProgress, pointLabelPaint)
            }

            // 5. Draw Inspector Callout if tapped
            inspectorPoint?.let { (ix, iy) ->
                drawInspector(ix, iy, transform, pointLabelPaint)
            }
        }
    }
}

private fun calculateStaggeredProgress(globalProgress: Float, itemIndex: Int, totalItems: Int): Float {
    if (totalItems <= 1) return globalProgress
    val step = 0.8f / totalItems.toFloat()
    val start = itemIndex * step
    val end = start + 0.4f
    return ((globalProgress - start) / (end - start)).coerceIn(0f, 1f)
}

private fun DrawScope.drawGrid(
    viewport: Viewport,
    transform: CanvasTransform,
    size: Size,
    textPaint: Paint,
    showLabels: Boolean
) {
    val rawStep = calculateGridStep(viewport.width)
    val minorStep = rawStep / 5.0

    // Minor grid lines
    var minorX = floor(viewport.xMin / minorStep) * minorStep
    while (minorX <= viewport.xMax) {
        val sx = transform.toScreenX(minorX)
        drawLine(
            color = MathGridMinor,
            start = Offset(sx, 0f),
            end = Offset(sx, size.height),
            strokeWidth = 1f
        )
        minorX += minorStep
    }

    var minorY = floor(viewport.yMin / minorStep) * minorStep
    while (minorY <= viewport.yMax) {
        val sy = transform.toScreenY(minorY)
        drawLine(
            color = MathGridMinor,
            start = Offset(0f, sy),
            end = Offset(size.width, sy),
            strokeWidth = 1f
        )
        minorY += minorStep
    }

    // Major grid lines
    var majorX = floor(viewport.xMin / rawStep) * rawStep
    while (majorX <= viewport.xMax) {
        val sx = transform.toScreenX(majorX)
        drawLine(
            color = MathGridMajor,
            start = Offset(sx, 0f),
            end = Offset(sx, size.height),
            strokeWidth = 1.5f
        )
        majorX += rawStep
    }

    var majorY = floor(viewport.yMin / rawStep) * rawStep
    while (majorY <= viewport.yMax) {
        val sy = transform.toScreenY(majorY)
        drawLine(
            color = MathGridMajor,
            start = Offset(0f, sy),
            end = Offset(size.width, sy),
            strokeWidth = 1.5f
        )
        majorY += rawStep
    }
}

private fun DrawScope.drawAxes(
    viewport: Viewport,
    transform: CanvasTransform,
    size: Size,
    textPaint: Paint,
    showLabels: Boolean
) {
    val originX = transform.toScreenX(0.0).coerceIn(0f, size.width)
    val originY = transform.toScreenY(0.0).coerceIn(0f, size.height)

    // X Axis
    drawLine(
        color = MathAxes,
        start = Offset(0f, originY),
        end = Offset(size.width, originY),
        strokeWidth = 2.5f
    )

    // Y Axis
    drawLine(
        color = MathAxes,
        start = Offset(originX, 0f),
        end = Offset(originX, size.height),
        strokeWidth = 2.5f
    )

    // Arrow heads
    // X axis arrow (right)
    drawLine(
        color = MathAxes,
        start = Offset(size.width - 16f, originY - 8f),
        end = Offset(size.width, originY),
        strokeWidth = 2.5f
    )
    drawLine(
        color = MathAxes,
        start = Offset(size.width - 16f, originY + 8f),
        end = Offset(size.width, originY),
        strokeWidth = 2.5f
    )

    // Y axis arrow (top)
    drawLine(
        color = MathAxes,
        start = Offset(originX - 8f, 16f),
        end = Offset(originX, 0f),
        strokeWidth = 2.5f
    )
    drawLine(
        color = MathAxes,
        start = Offset(originX + 8f, 16f),
        end = Offset(originX, 0f),
        strokeWidth = 2.5f
    )

    if (showLabels) {
        val step = calculateGridStep(viewport.width)

        // X tick labels
        var tickX = floor(viewport.xMin / step) * step
        while (tickX <= viewport.xMax) {
            if (abs(tickX) > 1e-6) {
                val sx = transform.toScreenX(tickX)
                // Tick mark
                drawLine(
                    color = MathAxes,
                    start = Offset(sx, originY - 5f),
                    end = Offset(sx, originY + 5f),
                    strokeWidth = 2f
                )
                val label = MathAnalyzer.formatNum(tickX)
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    sx - (label.length * 7f),
                    (originY + 28f).coerceIn(30f, size.height - 10f),
                    textPaint
                )
            }
            tickX += step
        }

        // Y tick labels
        var tickY = floor(viewport.yMin / step) * step
        while (tickY <= viewport.yMax) {
            if (abs(tickY) > 1e-6) {
                val sy = transform.toScreenY(tickY)
                // Tick mark
                drawLine(
                    color = MathAxes,
                    start = Offset(originX - 5f, sy),
                    end = Offset(originX + 5f, sy),
                    strokeWidth = 2f
                )
                val label = MathAnalyzer.formatNum(tickY)
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    (originX + 10f).coerceIn(10f, size.width - 60f),
                    sy + 10f,
                    textPaint
                )
            }
            tickY += step
        }

        // Origin label
        drawContext.canvas.nativeCanvas.drawText(
            "0",
            (originX + 8f).coerceIn(8f, size.width - 24f),
            (originY + 28f).coerceIn(28f, size.height - 8f),
            textPaint
        )
    }
}

private fun calculateGridStep(range: Double): Double {
    val roughStep = range / 8.0
    val power = floor(log10(roughStep))
    val base = 10.0.pow(power)
    val normalized = roughStep / base

    return when {
        normalized < 1.5 -> 1.0 * base
        normalized < 3.5 -> 2.0 * base
        normalized < 7.5 -> 5.0 * base
        else -> 10.0 * base
    }
}

private fun DrawScope.drawExplicitCurve(
    item: GraphItem.Explicit,
    viewport: Viewport,
    transform: CanvasTransform,
    progress: Float
) {
    val parser = MathExpressionParser(item.expression)
    val path = Path()
    var isFirstPoint = true
    var lastScreenPos: Offset? = null

    val totalSamples = (size.width * 1.5f).toInt().coerceIn(200, 1500)
    val maxSampleIndex = (totalSamples * progress).toInt()
    val dx = viewport.width / totalSamples

    var prevY = Double.NaN
    var prevMathX = viewport.xMin

    for (i in 0..maxSampleIndex) {
        val mathX = viewport.xMin + i * dx
        if (mathX < item.domainMin || mathX > item.domainMax) {
            isFirstPoint = true
            continue
        }

        val mathY = parser.evaluate(x = mathX)

        if (mathY.isNaN() || mathY.isInfinite()) {
            isFirstPoint = true
            prevY = Double.NaN
            continue
        }

        // Asymptote discontinuity check (e.g., tan(x), 1/x)
        if (!prevY.isNaN()) {
            val yDiff = abs(mathY - prevY)
            if (yDiff > viewport.height * 0.8 && (mathY * prevY < 0 || yDiff > viewport.height * 2)) {
                isFirstPoint = true
            }
        }

        val sx = transform.toScreenX(mathX)
        val sy = transform.toScreenY(mathY)
        val screenPos = Offset(sx, sy)

        if (isFirstPoint) {
            path.moveTo(sx, sy)
            isFirstPoint = false
        } else {
            path.lineTo(sx, sy)
        }

        lastScreenPos = screenPos
        prevY = mathY
        prevMathX = mathX
    }

    // Draw glow layer
    drawPath(
        path = path,
        color = item.color.copy(alpha = 0.35f),
        style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Draw main sharp curve
    drawPath(
        path = path,
        color = item.color,
        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Draw Luminous Pen Head at leading edge
    if (progress < 1.0f && lastScreenPos != null) {
        drawLuminousHead(lastScreenPos, item.color)
    }
}

private fun DrawScope.drawParametricCurve(
    item: GraphItem.Parametric,
    cachedPoints: List<Pair<Double, Double>>?,
    transform: CanvasTransform,
    progress: Float
) {
    val points = cachedPoints ?: run {
        val xParser = MathExpressionParser(item.xExpr)
        val yParser = MathExpressionParser(item.yExpr)
        val totalSamples = item.samples.coerceIn(200, 4000)
        val dt = (item.tMax - item.tMin) / totalSamples
        List(totalSamples + 1) { i ->
            val t = item.tMin + i * dt
            xParser.evaluate(t = t) to yParser.evaluate(t = t)
        }
    }
    if (points.isEmpty()) return

    val path = Path()
    var isFirstPoint = true
    var lastScreenPos: Offset? = null
    val maxSampleIndex = ((points.size - 1) * progress).toInt().coerceIn(0, points.lastIndex)

    for (i in 0..maxSampleIndex) {
        val (mx, my) = points[i]
        if (mx.isNaN() || my.isNaN() || mx.isInfinite() || my.isInfinite()) {
            isFirstPoint = true
            continue
        }

        val sx = transform.toScreenX(mx)
        val sy = transform.toScreenY(my)
        val screenPos = Offset(sx, sy)

        if (isFirstPoint) {
            path.moveTo(sx, sy)
            isFirstPoint = false
        } else {
            path.lineTo(sx, sy)
        }
        lastScreenPos = screenPos
    }

    drawPath(
        path = path,
        color = item.color.copy(alpha = 0.35f),
        style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = item.color,
        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    if (progress < 1.0f && lastScreenPos != null) {
        drawLuminousHead(lastScreenPos, item.color)
    }
}

private fun DrawScope.drawTrajectoryCurve(
    item: GraphItem.Trajectory,
    transform: CanvasTransform,
    progress: Float
) {
    val points = item.points
    if (points.size < 2) return

    val maxIndex = ((points.size - 1) * progress).toInt().coerceIn(0, points.lastIndex)
    val path = Path()
    var isFirstPoint = true
    var lastScreenPos: Offset? = null

    for (i in 0..maxIndex) {
        val (mx, my) = points[i]
        if (mx.isNaN() || my.isNaN() || mx.isInfinite() || my.isInfinite()) {
            isFirstPoint = true
            continue
        }

        val sx = transform.toScreenX(mx)
        val sy = transform.toScreenY(my)
        val screenPos = Offset(sx, sy)

        if (isFirstPoint) {
            path.moveTo(sx, sy)
            isFirstPoint = false
        } else {
            path.lineTo(sx, sy)
        }
        lastScreenPos = screenPos
    }

    val secondary = item.secondaryColor
    if (secondary != null) {
        val glowBrush = Brush.linearGradient(
            colors = listOf(item.color.copy(alpha = 0.32f), secondary.copy(alpha = 0.32f)),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        val strokeBrush = Brush.linearGradient(
            colors = listOf(item.color, secondary),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        drawPath(
            path = path,
            brush = glowBrush,
            style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            brush = strokeBrush,
            style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    } else {
        drawPath(
            path = path,
            color = item.color.copy(alpha = 0.32f),
            style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = item.color,
            style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    if (progress < 1.0f && lastScreenPos != null) {
        drawLuminousHead(lastScreenPos, secondary ?: item.color)
    }
}

private fun DrawScope.drawImplicitCurve(
    item: GraphItem.Implicit,
    viewport: Viewport,
    transform: CanvasTransform,
    progress: Float
) {
    val parser = MathExpressionParser(item.lhsExpr)
    val contours = MarchingSquares.generateContours(parser, viewport, gridResolution = 90)
    var lastScreenPos: Offset? = null

    for (contour in contours) {
        if (contour.isEmpty()) continue
        val maxPoints = (contour.size * progress).toInt().coerceAtLeast(1)
        val path = Path()
        for (i in 0 until maxPoints) {
            val (mx, my) = contour[i]
            val sx = transform.toScreenX(mx)
            val sy = transform.toScreenY(my)
            val offset = Offset(sx, sy)
            if (i == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
            lastScreenPos = offset
        }

        drawPath(
            path = path,
            color = item.color.copy(alpha = 0.35f),
            style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = item.color,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    if (progress < 1.0f && lastScreenPos != null) {
        drawLuminousHead(lastScreenPos, item.color)
    }
}

private fun DrawScope.drawInequality(
    item: GraphItem.InequalityPlot,
    viewport: Viewport,
    transform: CanvasTransform,
    progress: Float
) {
    val parser = MathExpressionParser(item.expr)
    val boundaryPath = Path()
    val regionPath = Path()
    var isFirst = true

    val totalSamples = 400
    val maxSamples = (totalSamples * progress).toInt()
    val dx = viewport.width / totalSamples

    val startScreenX = transform.toScreenX(viewport.xMin)
    val endMathX = viewport.xMin + maxSamples * dx
    val endScreenX = transform.toScreenX(endMathX)

    val isTopShaded = item.op == InequalityOp.GREATER_THAN || item.op == InequalityOp.GREATER_EQUAL

    if (isTopShaded) {
        regionPath.moveTo(startScreenX, 0f)
    } else {
        regionPath.moveTo(startScreenX, size.height)
    }

    for (i in 0..maxSamples) {
        val mathX = viewport.xMin + i * dx
        val mathY = parser.evaluate(x = mathX)
        if (mathY.isNaN()) continue

        val sx = transform.toScreenX(mathX)
        val sy = transform.toScreenY(mathY).coerceIn(-100f, size.height + 100f)

        if (isFirst) {
            boundaryPath.moveTo(sx, sy)
            isFirst = false
        } else {
            boundaryPath.lineTo(sx, sy)
        }
        regionPath.lineTo(sx, sy)
    }

    if (isTopShaded) {
        regionPath.lineTo(endScreenX, 0f)
    } else {
        regionPath.lineTo(endScreenX, size.height)
    }
    regionPath.close()

    // Draw shaded region
    drawPath(
        path = regionPath,
        color = item.color.copy(alpha = 0.20f * progress)
    )

    // Draw boundary line
    val isStrict = item.op == InequalityOp.GREATER_THAN || item.op == InequalityOp.LESS_THAN
    val strokeStyle = if (isStrict) {
        Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f))
    } else {
        Stroke(width = 3.5f)
    }

    drawPath(path = boundaryPath, color = item.color, style = strokeStyle)
}

private fun DrawScope.drawPiecewise(
    item: GraphItem.Piecewise,
    viewport: Viewport,
    transform: CanvasTransform,
    progress: Float
) {
    item.pieces.forEach { piece ->
        val explicit = GraphItem.Explicit(
            id = item.id,
            expression = piece.exprStr,
            label = item.label,
            color = item.color,
            domainMin = piece.xMin,
            domainMax = piece.xMax
        )
        drawExplicitCurve(explicit, viewport, transform, progress)
    }
}

private fun DrawScope.drawSinglePoint(
    item: GraphItem.Point,
    transform: CanvasTransform,
    progress: Float,
    textPaint: Paint
) {
    val sx = transform.toScreenX(item.x)
    val sy = transform.toScreenY(item.y)
    val radius = 9f * progress

    // Outer glow
    drawCircle(
        color = item.color.copy(alpha = 0.4f * progress),
        radius = radius * 2.2f,
        center = Offset(sx, sy)
    )
    // Core dot
    drawCircle(
        color = item.color,
        radius = radius,
        center = Offset(sx, sy)
    )
    drawCircle(
        color = Color.White,
        radius = radius * 0.45f,
        center = Offset(sx, sy)
    )

    if (progress >= 0.7f) {
        val label = "${item.label} (${MathAnalyzer.formatNum(item.x)}, ${MathAnalyzer.formatNum(item.y)})"
        drawContext.canvas.nativeCanvas.drawText(
            label,
            sx + 14f,
            sy - 14f,
            textPaint
        )
    }
}

private fun DrawScope.drawSpecialPoints(
    points: List<SpecialPoint>,
    transform: CanvasTransform,
    progress: Float,
    textPaint: Paint
) {
    for (pt in points) {
        val sx = transform.toScreenX(pt.x)
        val sy = transform.toScreenY(pt.y)

        val radius = 8f * progress

        // Ring
        drawCircle(
            color = pt.color.copy(alpha = 0.5f * progress),
            radius = radius * 2f,
            center = Offset(sx, sy),
            style = Stroke(width = 2.5f)
        )
        // Center
        drawCircle(
            color = pt.color,
            radius = radius,
            center = Offset(sx, sy)
        )
        drawCircle(
            color = Color.White,
            radius = radius * 0.4f,
            center = Offset(sx, sy)
        )

        // Badge / Label
        val label = "${pt.type.displayName}: ${pt.label}"
        drawContext.canvas.nativeCanvas.drawText(
            label,
            sx + 12f,
            sy - 12f,
            textPaint
        )
    }
}

private fun DrawScope.drawLuminousHead(pos: Offset, color: Color) {
    // Outer atmospheric glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.9f), color.copy(alpha = 0.3f), Color.Transparent),
            center = pos,
            radius = 24f
        ),
        radius = 24f,
        center = pos
    )
    // Mid glow ring
    drawCircle(
        color = color,
        radius = 6f,
        center = pos
    )
    // White hot spark center
    drawCircle(
        color = Color.White,
        radius = 3.5f,
        center = pos
    )
}

private fun DrawScope.drawInspector(
    x: Double,
    y: Double,
    transform: CanvasTransform,
    textPaint: Paint
) {
    val sx = transform.toScreenX(x)
    val sy = transform.toScreenY(y)

    // Crosshairs
    drawLine(
        color = CurveCyan.copy(alpha = 0.6f),
        start = Offset(sx - 16f, sy),
        end = Offset(sx + 16f, sy),
        strokeWidth = 2f
    )
    drawLine(
        color = CurveCyan.copy(alpha = 0.6f),
        start = Offset(sx, sy - 16f),
        end = Offset(sx, sy + 16f),
        strokeWidth = 2f
    )

    // Coordinate tag box
    val label = "(${MathAnalyzer.formatNum(x)}, ${MathAnalyzer.formatNum(y)})"
    drawContext.canvas.nativeCanvas.drawText(
        label,
        sx + 14f,
        sy - 14f,
        textPaint
    )
}
