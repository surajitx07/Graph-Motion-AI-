package com.example.math

import kotlin.math.*

class MathExpressionParser(rawExpression: String) {
    private val normalized = preprocess(rawExpression)

    companion object {
        fun sanitize(input: String): String {
            return input
                .replace("²", "^2")
                .replace("³", "^3")
                .replace("⁴", "^4")
                .replace("⁵", "^5")
                .replace("⁶", "^6")
                .replace("⁷", "^7")
                .replace("⁸", "^8")
                .replace("⁹", "^9")
                .replace("⁰", "^0")
                .replace("×", "*")
                .replace("÷", "/")
                .replace("–", "-")
                .replace("—", "-")
                .replace("π", "pi")
                .replace("θ", "t")
                .replace("√", "sqrt")
        }

        private fun preprocess(input: String): String {
            var s = sanitize(input).trim().lowercase()

            // Remove spaces around operators
            s = s.replace(Regex("\\s+"), "")

            // Expand implicit multiplications
            // 1. Number followed by variable/letter: 2x -> 2*x, 2pi -> 2*pi, 3sin -> 3*sin
            s = s.replace(Regex("(\\d+(?:\\.\\d+)?)([a-z(])"), "$1*$2")
            // 2. Closing paren followed by opening paren or variable or function: (x+1)(x-1) -> (x+1)*(x-1), )x -> )*x
            s = s.replace(Regex("\\)([a-z0-9(])"), ")*$1")
            // 3. Variable followed by function or paren or variable: x(x+1) -> x*(x+1), xsin(x) -> x*sin(x)
            // Be careful not to break known function names like sin, cos, tan, log, ln, sqrt, etc.
            val functions = listOf(
                "arcsin", "arccos", "arctan", "asin", "acos", "atan",
                "sinh", "cosh", "tanh", "sin", "cos", "tan", "cot", "sec", "csc",
                "log10", "log2", "log", "ln", "sqrt", "cbrt", "exp", "abs",
                "floor", "ceil", "round", "sign", "sgn", "sinc"
            )
            // Replace e.g. xsin -> x*sin
            for (fn in functions) {
                s = s.replace(Regex("([xyt])($fn)"), "$1*$2")
            }
            // Replace e.g. x( -> x*(
            s = s.replace(Regex("([xyt])(\\()"), "$1*$2")
            // Replace double asterisks ** with ^
            s = s.replace("**", "^")

            return s
        }
    }

    private var pos = -1
    private var ch = 0

    fun evaluate(x: Double = 0.0, y: Double = 0.0, t: Double = 0.0): Double {
        pos = -1
        ch = 0
        return try {
            nextChar()
            val result = parseExpression(x, y, t)
            if (pos < normalized.length) Double.NaN else result
        } catch (e: Exception) {
            Double.NaN
        }
    }

    private fun nextChar() {
        pos++
        ch = if (pos < normalized.length) normalized[pos].code else -1
    }

    private fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) {
            nextChar()
            return true
        }
        return false
    }

    // Grammar:
    // expression = term | expression `+` term | expression `-` term
    // term = factor | term `*` factor | term `/` factor | term `%` factor
    // factor = `+` factor | `-` factor | primary `^` factor
    // primary = `(` expression `)` | number | variable | function `(` expression `)`

    private fun parseExpression(x: Double, y: Double, t: Double): Double {
        var v = parseTerm(x, y, t)
        while (true) {
            when {
                eat('+'.code) -> v += parseTerm(x, y, t)
                eat('-'.code) -> v -= parseTerm(x, y, t)
                else -> return v
            }
        }
    }

    private fun parseTerm(x: Double, y: Double, t: Double): Double {
        var v = parseFactor(x, y, t)
        while (true) {
            when {
                eat('*'.code) -> v *= parseFactor(x, y, t)
                eat('/'.code) -> {
                    val divisor = parseFactor(x, y, t)
                    v = if (divisor == 0.0) Double.NaN else v / divisor
                }
                eat('%'.code) -> {
                    val divisor = parseFactor(x, y, t)
                    v = if (divisor == 0.0) Double.NaN else v % divisor
                }
                else -> return v
            }
        }
    }

    private fun parseFactor(x: Double, y: Double, t: Double): Double {
        if (eat('+'.code)) return parseFactor(x, y, t)
        if (eat('-'.code)) return -parseFactor(x, y, t)

        var v = parsePrimary(x, y, t)
        if (eat('^'.code)) {
            val exponent = parseFactor(x, y, t) // Right associative
            v = when {
                v < 0 && (exponent != exponent.toLong().toDouble()) -> {
                    // Try odd root check like x^(1/3)
                    val denom = 1.0 / exponent
                    if (abs(denom - round(denom)) < 1e-6 && round(denom).toInt() % 2 != 0) {
                        -((-v).pow(exponent))
                    } else {
                        Double.NaN
                    }
                }
                else -> v.pow(exponent)
            }
        }
        return v
    }

    private fun parsePrimary(x: Double, y: Double, t: Double): Double {
        val startPos = pos
        if (eat('('.code)) {
            val v = parseExpression(x, y, t)
            eat(')'.code)
            return v
        }

        if (eat('|'.code)) {
            val v = parseExpression(x, y, t)
            eat('|'.code)
            return abs(v)
        }

        if (ch in '0'.code..'9'.code || ch == '.'.code) {
            while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
            val numStr = normalized.substring(startPos, pos)
            return numStr.toDoubleOrNull() ?: Double.NaN
        }

        if (ch in 'a'.code..'z'.code) {
            while (ch in 'a'.code..'z'.code || ch in '0'.code..'9'.code) nextChar()
            val name = normalized.substring(startPos, pos)

            return when (name) {
                "x" -> x
                "y" -> y
                "t" -> t
                "pi" -> Math.PI
                "e" -> Math.E
                else -> {
                    // Check if it's a function
                    var arg = if (eat('('.code)) {
                        val inner = parseExpression(x, y, t)
                        eat(')'.code)
                        inner
                    } else {
                        parseFactor(x, y, t)
                    }

                    evalFunction(name, arg)
                }
            }
        }

        return Double.NaN
    }

    private fun evalFunction(func: String, arg: Double): Double {
        if (arg.isNaN()) return Double.NaN
        return when (func) {
            "sin" -> sin(arg)
            "cos" -> cos(arg)
            "tan" -> {
                val mod = (arg - Math.PI / 2.0) % Math.PI
                if (abs(mod) < 1e-9) Double.NaN else tan(arg)
            }
            "cot" -> {
                val t = tan(arg)
                if (t == 0.0 || t.isNaN()) Double.NaN else 1.0 / t
            }
            "sec" -> {
                val c = cos(arg)
                if (c == 0.0) Double.NaN else 1.0 / c
            }
            "csc" -> {
                val s = sin(arg)
                if (s == 0.0) Double.NaN else 1.0 / s
            }
            "asin", "arcsin" -> if (arg in -1.0..1.0) asin(arg) else Double.NaN
            "acos", "arccos" -> if (arg in -1.0..1.0) acos(arg) else Double.NaN
            "atan", "arctan" -> atan(arg)
            "sinh" -> sinh(arg)
            "cosh" -> cosh(arg)
            "tanh" -> tanh(arg)
            "ln" -> if (arg > 0) ln(arg) else Double.NaN
            "log", "log10" -> if (arg > 0) log10(arg) else Double.NaN
            "log2" -> if (arg > 0) ln(arg) / ln(2.0) else Double.NaN
            "sqrt" -> if (arg >= 0) sqrt(arg) else Double.NaN
            "cbrt" -> if (arg >= 0) arg.pow(1.0 / 3.0) else -((-arg).pow(1.0 / 3.0))
            "exp" -> exp(arg)
            "abs" -> abs(arg)
            "floor" -> floor(arg)
            "ceil" -> ceil(arg)
            "round" -> round(arg)
            "sign", "sgn" -> sign(arg)
            "sinc" -> if (arg == 0.0) 1.0 else sin(arg) / arg
            else -> Double.NaN
        }
    }
}
