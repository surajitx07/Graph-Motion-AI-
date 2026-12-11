package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.GraphAnalysis
import com.example.math.GraphItem
import com.example.ui.theme.*

@Composable
fun ExportDialog(
    items: List<GraphItem>,
    analysis: GraphAnalysis,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val exportText = buildString {
        append("GraphMotion AI - Mathematical Graph\n")
        append("====================================\n\n")
        append("EQUATIONS:\n")
        items.forEach { item ->
            append(" • ${item.label}\n")
        }
        append("\nANALYSIS:\n")
        append(analysis.explanation)
    }

    val latexText = buildString {
        items.forEach { item ->
            when (item) {
                is GraphItem.Explicit -> append("y = ${item.expression.replace("*", " \\cdot ").replace("^", "^")}\n")
                is GraphItem.Parametric -> append("x(t) = ${item.xExpr}, \\quad y(t) = ${item.yExpr}\n")
                is GraphItem.Implicit -> append("${item.equationStr}\n")
                is GraphItem.InequalityPlot -> append("y ${item.op.symbol} ${item.expr}\n")
                is GraphItem.Point -> append("(${item.x}, ${item.y})\n")
                is GraphItem.Piecewise -> append("Piecewise\n")
                is GraphItem.Trajectory -> append("${item.label}: ${item.formulaDisplay}\n")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = null,
                    tint = CurveCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Export & Share", fontWeight = FontWeight.Bold, color = TextPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Share summary
                FilledTonalButton(
                    onClick = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, exportText)
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Share Graph")
                        context.startActivity(shareIntent)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("export_share_button"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AccentPrimary.copy(alpha = 0.2f),
                        contentColor = CurveCyan
                    )
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Graph & Analysis", fontSize = 13.sp)
                }

                // Copy LaTeX
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("LaTeX Equations", latexText)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "LaTeX equations copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("copy_latex_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = androidx.compose.ui.graphics.SolidColor(MathSurfaceBorder))
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy LaTeX Code", fontSize = 13.sp)
                }

                // Copy Plain Text Report
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Graph Report", exportText)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Full graph analysis copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("copy_report_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = androidx.compose.ui.graphics.SolidColor(MathSurfaceBorder))
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy Text Summary", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = CurveCyan)
            }
        },
        containerColor = MathSurfaceElevated
    )
}
