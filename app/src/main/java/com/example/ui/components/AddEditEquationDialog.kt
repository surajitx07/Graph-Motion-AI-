package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.*
import com.example.ui.theme.*
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEquationDialog(
    initialItem: GraphItem? = null,
    onDismiss: () -> Unit,
    onSave: (GraphItem) -> Unit
) {
    var selectedType by remember {
        mutableStateOf(
            when (initialItem) {
                is GraphItem.Parametric -> "Parametric"
                is GraphItem.Implicit -> "Implicit"
                is GraphItem.InequalityPlot -> "Inequality"
                is GraphItem.Point -> "Point"
                else -> "Explicit"
            }
        )
    }

    var explicitExpr by remember {
        mutableStateOf(
            if (initialItem is GraphItem.Explicit) initialItem.expression else "sin(x)"
        )
    }

    var parametricX by remember {
        mutableStateOf(
            if (initialItem is GraphItem.Parametric) initialItem.xExpr else "cos(t)"
        )
    }
    var parametricY by remember {
        mutableStateOf(
            if (initialItem is GraphItem.Parametric) initialItem.yExpr else "sin(t)"
        )
    }

    var implicitLhs by remember {
        mutableStateOf(
            if (initialItem is GraphItem.Implicit) initialItem.lhsExpr else "x^2 + y^2 - 25"
        )
    }

    var inequalityExpr by remember {
        mutableStateOf(
            if (initialItem is GraphItem.InequalityPlot) initialItem.expr else "x^2"
        )
    }
    var inequalityOp by remember {
        mutableStateOf(
            if (initialItem is GraphItem.InequalityPlot) initialItem.op else InequalityOp.GREATER_THAN
        )
    }

    var pointXStr by remember {
        mutableStateOf(
            if (initialItem is GraphItem.Point) initialItem.x.toString() else "2.0"
        )
    }
    var pointYStr by remember {
        mutableStateOf(
            if (initialItem is GraphItem.Point) initialItem.y.toString() else "3.0"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialItem != null) "Edit Equation" else "Add Equation",
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Type selector row
                ScrollableTabRow(
                    selectedTabIndex = listOf("Explicit", "Parametric", "Implicit", "Inequality", "Point").indexOf(selectedType),
                    containerColor = MathSurfaceElevated,
                    contentColor = CurveCyan,
                    edgePadding = 0.dp
                ) {
                    listOf("Explicit", "Parametric", "Implicit", "Inequality", "Point").forEach { type ->
                        Tab(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            text = { Text(text = type, fontSize = 12.sp) }
                        )
                    }
                }

                when (selectedType) {
                    "Explicit" -> {
                        OutlinedTextField(
                            value = explicitExpr,
                            onValueChange = { explicitExpr = it },
                            label = { Text("y = f(x)") },
                            placeholder = { Text("e.g. x^2, sin(x), 2x+3") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = CurveCyan,
                                unfocusedBorderColor = MathSurfaceBorder
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("explicit_expr_input")
                        )
                    }
                    "Parametric" -> {
                        OutlinedTextField(
                            value = parametricX,
                            onValueChange = { parametricX = it },
                            label = { Text("x(t) =") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = CurveCyan,
                                unfocusedBorderColor = MathSurfaceBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = parametricY,
                            onValueChange = { parametricY = it },
                            label = { Text("y(t) =") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = CurveCyan,
                                unfocusedBorderColor = MathSurfaceBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "Implicit" -> {
                        OutlinedTextField(
                            value = implicitLhs,
                            onValueChange = { implicitLhs = it },
                            label = { Text("F(x, y) = 0") },
                            placeholder = { Text("e.g. x^2 + y^2 - 25") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = CurveCyan,
                                unfocusedBorderColor = MathSurfaceBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "Inequality" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(InequalityOp.GREATER_THAN, InequalityOp.GREATER_EQUAL, InequalityOp.LESS_THAN, InequalityOp.LESS_EQUAL).forEach { op ->
                                FilterChip(
                                    selected = inequalityOp == op,
                                    onClick = { inequalityOp = op },
                                    label = { Text(op.symbol) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = inequalityExpr,
                            onValueChange = { inequalityExpr = it },
                            label = { Text("y ${inequalityOp.symbol} f(x)") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = CurveCyan,
                                unfocusedBorderColor = MathSurfaceBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "Point" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = pointXStr,
                                onValueChange = { pointXStr = it },
                                label = { Text("X") },
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            OutlinedTextField(
                                value = pointYStr,
                                onValueChange = { pointYStr = it },
                                label = { Text("Y") },
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val id = initialItem?.id ?: UUID.randomUUID().toString()
                    val color = initialItem?.color ?: COLOR_PALETTE[0]
                    val item = when (selectedType) {
                        "Explicit" -> GraphItem.Explicit(
                            id = id,
                            expression = explicitExpr,
                            label = "y = $explicitExpr",
                            color = color
                        )
                        "Parametric" -> GraphItem.Parametric(
                            id = id,
                            xExpr = parametricX,
                            yExpr = parametricY,
                            label = "x=$parametricX, y=$parametricY",
                            color = color
                        )
                        "Implicit" -> GraphItem.Implicit(
                            id = id,
                            equationStr = "$implicitLhs = 0",
                            lhsExpr = implicitLhs,
                            rhsExpr = "0",
                            label = "$implicitLhs = 0",
                            color = color
                        )
                        "Inequality" -> GraphItem.InequalityPlot(
                            id = id,
                            expr = inequalityExpr,
                            op = inequalityOp,
                            label = "y ${inequalityOp.symbol} $inequalityExpr",
                            color = color
                        )
                        "Point" -> {
                            val px = pointXStr.toDoubleOrNull() ?: 0.0
                            val py = pointYStr.toDoubleOrNull() ?: 0.0
                            GraphItem.Point(
                                id = id,
                                x = px,
                                y = py,
                                label = "(${MathAnalyzer.formatNum(px)}, ${MathAnalyzer.formatNum(py)})",
                                color = color
                            )
                        }
                        else -> GraphItem.Explicit(id, explicitExpr, "y = $explicitExpr", color)
                    }
                    onSave(item)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                modifier = Modifier.testTag("dialog_save_button")
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = MathSurfaceElevated
    )
}
