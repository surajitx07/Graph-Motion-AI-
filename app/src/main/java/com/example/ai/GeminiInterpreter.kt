package com.example.ai

import com.example.BuildConfig
import com.example.math.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class GeminiInterpretation(
    val items: List<GraphItem>,
    val viewport: Viewport,
    val analysisExplanation: String?,
    val isAiPowered: Boolean
)

object GeminiInterpreter {

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    suspend fun interpretAndExplain(query: String): GeminiInterpretation = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        // Always calculate deterministic local math interpretation first as foundation
        val localResult = LocalMathInterpreter.interpret(query)
        val localAnalysis = MathAnalyzer.analyze(localResult.items, localResult.suggestedViewport)

        if (apiKey.isNullOrBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext GeminiInterpretation(
                items = localResult.items,
                viewport = localResult.suggestedViewport,
                analysisExplanation = localAnalysis.explanation,
                isAiPowered = false
            )
        }

        try {
            val systemPrompt = """
                You are a mathematical graphing AI expert for GraphMotion AI.
                Interpret the user's natural language question or math input.
                Return ONLY valid JSON matching this schema:
                {
                  "equations": [
                    {
                      "type": "EXPLICIT" | "IMPLICIT" | "PARAMETRIC" | "INEQUALITY" | "POINT",
                      "expression": "x^2",
                      "label": "y = x²",
                      "xExpr": "cos(t)",
                      "yExpr": "sin(t)",
                      "lhs": "x^2+y^2",
                      "rhs": "25",
                      "inequalityOp": ">" | ">=" | "<" | "<=",
                      "pointX": 2.0,
                      "pointY": 3.0
                    }
                  ],
                  "viewport": { "xMin": -10.0, "xMax": 10.0, "yMin": -10.0, "yMax": 10.0 },
                  "explanation": "Brief mathematical explanation of behavior, domain, range, roots, intercepts, and geometry."
                }
                Do not include markdown code fences or other text.
            """.trimIndent()

            val requestJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().put("text", "Interpret and graph: $query"))
                        })
                    })
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", systemPrompt))
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.1)
                })
            }

            val body = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
                .post(body)
                .build()

            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext GeminiInterpretation(
                    items = localResult.items,
                    viewport = localResult.suggestedViewport,
                    analysisExplanation = localAnalysis.explanation,
                    isAiPowered = false
                )
            }

            val responseBody = response.body?.string() ?: ""
            val jsonRoot = JSONObject(responseBody)
            val candidates = jsonRoot.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            var text = parts?.optJSONObject(0)?.optString("text") ?: ""

            // Strip markdown fences if any
            text = text.replace(Regex("""^```(?:json)?\s*"""), "").replace(Regex("""\s*```$"""), "").trim()

            val aiObj = JSONObject(text)
            val eqArray = aiObj.optJSONArray("equations")
            val parsedItems = mutableListOf<GraphItem>()

            if (eqArray != null && eqArray.length() > 0) {
                for (i in 0 until eqArray.length()) {
                    val eq = eqArray.getJSONObject(i)
                    val color = COLOR_PALETTE[i % COLOR_PALETTE.size]
                    val type = eq.optString("type", "EXPLICIT")

                    when (type) {
                        "EXPLICIT" -> {
                            val expr = eq.optString("expression", "x")
                            val label = eq.optString("label", "y = $expr")
                            parsedItems.add(
                                GraphItem.Explicit(
                                    id = UUID.randomUUID().toString(),
                                    expression = expr,
                                    label = label,
                                    color = color
                                )
                            )
                        }
                        "PARAMETRIC" -> {
                            val xExpr = eq.optString("xExpr", "cos(t)")
                            val yExpr = eq.optString("yExpr", "sin(t)")
                            parsedItems.add(
                                GraphItem.Parametric(
                                    id = UUID.randomUUID().toString(),
                                    xExpr = xExpr,
                                    yExpr = yExpr,
                                    label = "x=$xExpr, y=$yExpr",
                                    color = color
                                )
                            )
                        }
                        "IMPLICIT" -> {
                            val lhs = eq.optString("lhs", "x^2 + y^2")
                            val rhs = eq.optString("rhs", "25")
                            val label = eq.optString("label", "$lhs = $rhs")
                            parsedItems.add(
                                GraphItem.Implicit(
                                    id = UUID.randomUUID().toString(),
                                    equationStr = "$lhs = $rhs",
                                    lhsExpr = "($lhs) - ($rhs)",
                                    rhsExpr = "0",
                                    label = label,
                                    color = color
                                )
                            )
                        }
                        "INEQUALITY" -> {
                            val expr = eq.optString("expression", "x^2")
                            val opStr = eq.optString("inequalityOp", ">")
                            val op = InequalityOp.fromString(opStr) ?: InequalityOp.GREATER_THAN
                            parsedItems.add(
                                GraphItem.InequalityPlot(
                                    id = UUID.randomUUID().toString(),
                                    expr = expr,
                                    op = op,
                                    label = "y ${op.symbol} $expr",
                                    color = color
                                )
                            )
                        }
                        "POINT" -> {
                            val px = eq.optDouble("pointX", 0.0)
                            val py = eq.optDouble("pointY", 0.0)
                            parsedItems.add(
                                GraphItem.Point(
                                    id = UUID.randomUUID().toString(),
                                    x = px,
                                    y = py,
                                    label = "(${MathAnalyzer.formatNum(px)}, ${MathAnalyzer.formatNum(py)})",
                                    color = color
                                )
                            )
                        }
                    }
                }
            }

            val vpObj = aiObj.optJSONObject("viewport")
            val customViewport = if (vpObj != null) {
                Viewport(
                    xMin = vpObj.optDouble("xMin", -10.0),
                    xMax = vpObj.optDouble("xMax", 10.0),
                    yMin = vpObj.optDouble("yMin", -10.0),
                    yMax = vpObj.optDouble("yMax", 10.0)
                )
            } else {
                localResult.suggestedViewport
            }

            val aiExplanation = aiObj.optString("explanation", "").takeIf { it.isNotBlank() }
                ?: localAnalysis.explanation

            val finalItems = if (parsedItems.isNotEmpty()) parsedItems else localResult.items

            return@withContext GeminiInterpretation(
                items = finalItems,
                viewport = customViewport,
                analysisExplanation = aiExplanation,
                isAiPowered = true
            )
        } catch (e: Exception) {
            return@withContext GeminiInterpretation(
                items = localResult.items,
                viewport = localResult.suggestedViewport,
                analysisExplanation = localAnalysis.explanation,
                isAiPowered = false
            )
        }
    }
}
