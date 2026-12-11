package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.GraphAnalysis
import com.example.math.MathAnalyzer
import com.example.ui.theme.*

@Composable
fun AnalysisExplanationCard(
    analysis: GraphAnalysis,
    isAiPowered: Boolean,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(true) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MathSurface),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MathSurfaceBorder)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("analysis_explanation_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isAiPowered) Icons.Default.AutoAwesome else Icons.Default.Calculate,
                        contentDescription = null,
                        tint = if (isAiPowered) CurveMagenta else CurveCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isAiPowered) "AI Analysis & Insights" else "Mathematical Analysis",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = TextSecondary
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    // Overview Text
                    if (analysis.explanation.isNotBlank()) {
                        Text(
                            text = analysis.explanation,
                            fontSize = 13.sp,
                            color = TextSecondary,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    // Properties Grid
                    val badges = mutableListOf<Pair<String, String>>()

                    if (analysis.roots.isNotEmpty()) {
                        badges.add("Roots (x-intercepts)" to analysis.roots.joinToString(", ") { "(${MathAnalyzer.formatNum(it.x)}, 0)" })
                    }
                    if (analysis.yIntercepts.isNotEmpty()) {
                        badges.add("Y-Intercepts" to analysis.yIntercepts.joinToString(", ") { "(0, ${MathAnalyzer.formatNum(it.y)})" })
                    }
                    if (analysis.vertex != null) {
                        badges.add("Vertex" to "(${MathAnalyzer.formatNum(analysis.vertex.x)}, ${MathAnalyzer.formatNum(analysis.vertex.y)})")
                    }
                    if (analysis.extrema.isNotEmpty()) {
                        badges.add("Extrema" to analysis.extrema.joinToString("; ") { "${it.type.displayName}: (${MathAnalyzer.formatNum(it.x)}, ${MathAnalyzer.formatNum(it.y)})" })
                    }
                    if (analysis.intersections.isNotEmpty()) {
                        badges.add("Intersections" to analysis.intersections.joinToString(", ") { "(${MathAnalyzer.formatNum(it.x)}, ${MathAnalyzer.formatNum(it.y)})" })
                    }
                    if (analysis.symmetry != null) {
                        badges.add("Symmetry" to analysis.symmetry)
                    }

                    if (badges.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            badges.forEach { (label, value) ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MathSurfaceElevated,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$label: ",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CurveCyan
                                        )
                                        Text(
                                            text = value,
                                            fontSize = 12.sp,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
