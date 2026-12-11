package com.example

import com.example.math.LocalMathInterpreter
import com.example.math.MathAnalyzer
import com.example.math.MathExpressionParser
import com.example.math.Viewport
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class ExampleUnitTest {

  @Test
  fun testMathExpressionEvaluator() {
    val parser1 = MathExpressionParser("x^2 + 2x + 1")
    assertEquals(9.0, parser1.evaluate(x = 2.0), 1e-6)
    assertEquals(4.0, parser1.evaluate(x = 1.0), 1e-6)

    val parserSin = MathExpressionParser("sin(pi / 2)")
    assertEquals(1.0, parserSin.evaluate(), 1e-6)

    val parserImplicitMult = MathExpressionParser("3sin(x) + 2x")
    val res = parserImplicitMult.evaluate(x = Math.PI / 2)
    assertEquals(3.0 + Math.PI, res, 1e-6)
  }

  @Test
  fun testLocalInterpreterExplicit() {
    val result = LocalMathInterpreter.interpret("y = x²")
    assertTrue(result.items.isNotEmpty())
    assertEquals("y = x²", result.items[0].label)
  }

  @Test
  fun testLocalInterpreterMultipleEquations() {
    val result = LocalMathInterpreter.interpret("y = sin(x) and y = cos(x)")
    assertEquals(2, result.items.size)
  }

  @Test
  fun testMathAnalyzerRoots() {
    val result = LocalMathInterpreter.interpret("y = x^2 - 4")
    val analysis = MathAnalyzer.analyze(result.items, Viewport(-5.0, 5.0, -5.0, 5.0))
    val rootXValues = analysis.roots.map { it.x }
    assertTrue(rootXValues.any { abs(it - 2.0) < 0.1 })
    assertTrue(rootXValues.any { abs(it - (-2.0)) < 0.1 })
  }
}
