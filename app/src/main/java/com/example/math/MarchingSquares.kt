package com.example.math

import kotlin.math.abs

data class LineSegment(
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double
)

object MarchingSquares {

    fun generateContours(
        parser: MathExpressionParser,
        viewport: Viewport,
        gridResolution: Int = 100
    ): List<List<Pair<Double, Double>>> {
        val nx = gridResolution
        val ny = gridResolution

        val dx = viewport.width / nx
        val dy = viewport.height / ny

        val values = Array(nx + 1) { DoubleArray(ny + 1) }

        for (i in 0..nx) {
            val x = viewport.xMin + i * dx
            for (j in 0..ny) {
                val y = viewport.yMin + j * dy
                values[i][j] = parser.evaluate(x = x, y = y)
            }
        }

        val segments = mutableListOf<LineSegment>()

        for (i in 0 until nx) {
            val x0 = viewport.xMin + i * dx
            val x1 = x0 + dx
            for (j in 0 until ny) {
                val y0 = viewport.yMin + j * dy
                val y1 = y0 + dy

                val v0 = values[i][j]       // bottom-left (x0, y0)
                val v1 = values[i + 1][j]   // bottom-right (x1, y0)
                val v2 = values[i + 1][j + 1] // top-right (x1, y1)
                val v3 = values[i][j + 1]   // top-left (x0, y1)

                if (v0.isNaN() || v1.isNaN() || v2.isNaN() || v3.isNaN()) continue

                // 4-bit state
                var state = 0
                if (v0 > 0) state = state or 1
                if (v1 > 0) state = state or 2
                if (v2 > 0) state = state or 4
                if (v3 > 0) state = state or 8

                if (state == 0 || state == 15) continue

                // Linear interpolation on edges
                fun interp(valA: Double, valB: Double): Double {
                    val diff = valB - valA
                    return if (abs(diff) < 1e-12) 0.5 else (-valA / diff).coerceIn(0.0, 1.0)
                }

                // Bottom edge (v0 to v1, y0)
                val bottom = Pair(x0 + interp(v0, v1) * dx, y0)
                // Right edge (v1 to v2, x1)
                val right = Pair(x1, y0 + interp(v1, v2) * dy)
                // Top edge (v3 to v2, y1)
                val top = Pair(x0 + interp(v3, v2) * dx, y1)
                // Left edge (v0 to v3, x0)
                val left = Pair(x0, y0 + interp(v0, v3) * dy)

                when (state) {
                    1, 14 -> segments.add(LineSegment(left.first, left.second, bottom.first, bottom.second))
                    2, 13 -> segments.add(LineSegment(bottom.first, bottom.second, right.first, right.second))
                    3, 12 -> segments.add(LineSegment(left.first, left.second, right.first, right.second))
                    4, 11 -> segments.add(LineSegment(top.first, top.second, right.first, right.second))
                    5 -> {
                        segments.add(LineSegment(left.first, left.second, top.first, top.second))
                        segments.add(LineSegment(bottom.first, bottom.second, right.first, right.second))
                    }
                    6, 9 -> segments.add(LineSegment(bottom.first, bottom.second, top.first, top.second))
                    7, 8 -> segments.add(LineSegment(left.first, left.second, top.first, top.second))
                    10 -> {
                        segments.add(LineSegment(left.first, left.second, bottom.first, bottom.second))
                        segments.add(LineSegment(top.first, top.second, right.first, right.second))
                    }
                }
            }
        }

        return connectSegmentsIntoPaths(segments)
    }

    private fun connectSegmentsIntoPaths(segments: List<LineSegment>): List<List<Pair<Double, Double>>> {
        if (segments.isEmpty()) return emptyList()

        val remaining = segments.toMutableList()
        val paths = mutableListOf<List<Pair<Double, Double>>>()
        val tolerance = 0.05

        while (remaining.isNotEmpty()) {
            val currentPath = mutableListOf<Pair<Double, Double>>()
            val first = remaining.removeAt(0)
            currentPath.add(Pair(first.x1, first.y1))
            currentPath.add(Pair(first.x2, first.y2))

            var extended = true
            while (extended) {
                extended = false
                val end = currentPath.last()
                val start = currentPath.first()

                var bestIdx = -1
                var attachToEnd = true
                var flip = false

                for (idx in remaining.indices) {
                    val seg = remaining[idx]
                    // Check attaching to end
                    val dEndP1 = dist(end.first, end.second, seg.x1, seg.y1)
                    val dEndP2 = dist(end.first, end.second, seg.x2, seg.y2)
                    if (dEndP1 < tolerance) {
                        bestIdx = idx
                        attachToEnd = true
                        flip = false
                        break
                    } else if (dEndP2 < tolerance) {
                        bestIdx = idx
                        attachToEnd = true
                        flip = true
                        break
                    }

                    // Check attaching to start
                    val dStartP1 = dist(start.first, start.second, seg.x1, seg.y1)
                    val dStartP2 = dist(start.first, start.second, seg.x2, seg.y2)
                    if (dStartP1 < tolerance) {
                        bestIdx = idx
                        attachToEnd = false
                        flip = true
                        break
                    } else if (dStartP2 < tolerance) {
                        bestIdx = idx
                        attachToEnd = false
                        flip = false
                        break
                    }
                }

                if (bestIdx != -1) {
                    val seg = remaining.removeAt(bestIdx)
                    extended = true
                    if (attachToEnd) {
                        if (flip) currentPath.add(Pair(seg.x1, seg.y1))
                        else currentPath.add(Pair(seg.x2, seg.y2))
                    } else {
                        if (flip) currentPath.add(0, Pair(seg.x2, seg.y2))
                        else currentPath.add(0, Pair(seg.x1, seg.y1))
                    }
                }
            }
            paths.add(currentPath)
        }

        return paths
    }

    private fun dist(x1: Double, y1: Double, x2: Double, y2: Double): Double {
        val dx = x1 - x2
        val dy = y1 - y2
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }
}
