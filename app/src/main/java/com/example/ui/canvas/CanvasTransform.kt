package com.example.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.math.Viewport

class CanvasTransform(
    val viewport: Viewport,
    val canvasSize: Size
) {
    fun toScreenX(mathX: Double): Float {
        return ((mathX - viewport.xMin) / viewport.width * canvasSize.width).toFloat()
    }

    fun toScreenY(mathY: Double): Float {
        // Mathematical Y goes up, canvas Y goes down
        return ((viewport.yMax - mathY) / viewport.height * canvasSize.height).toFloat()
    }

    fun toScreenOffset(mathX: Double, mathY: Double): Offset {
        return Offset(toScreenX(mathX), toScreenY(mathY))
    }

    fun toMathX(screenX: Float): Double {
        return viewport.xMin + (screenX / canvasSize.width) * viewport.width
    }

    fun toMathY(screenY: Float): Double {
        return viewport.yMax - (screenY / canvasSize.height) * viewport.height
    }

    fun toMathPoint(offset: Offset): Pair<Double, Double> {
        return Pair(toMathX(offset.x), toMathY(offset.y))
    }
}
