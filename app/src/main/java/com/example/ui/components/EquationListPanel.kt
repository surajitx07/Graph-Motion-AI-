package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.GraphItem
import com.example.ui.theme.*

@Composable
fun EquationListPanel(
    items: List<GraphItem>,
    onToggleVisibility: (String) -> Unit,
    onDeleteEquation: (String) -> Unit,
    onEditEquation: (GraphItem) -> Unit,
    onAddEquationClick: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MathSurface),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MathSurfaceBorder)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("equation_list_panel")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Equations",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MathSurfaceElevated
                    ) {
                        Text(
                            text = "${items.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CurveCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (items.isNotEmpty()) {
                        TextButton(
                            onClick = onClearAll,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Clear All",
                                fontSize = 12.sp,
                                color = ErrorRed
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onAddEquationClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AccentPrimary.copy(alpha = 0.2f),
                            contentColor = CurveCyan
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("add_equation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (items.isEmpty()) {
                Text(
                    text = "No active equations. Enter one above or click + Add.",
                    fontSize = 13.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { item ->
                        EquationRow(
                            item = item,
                            onToggleVisibility = { onToggleVisibility(item.id) },
                            onDelete = { onDeleteEquation(item.id) },
                            onEdit = { onEditEquation(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EquationRow(
    item: GraphItem,
    onToggleVisibility: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MathSurfaceElevated,
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MathSurfaceBorder)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("equation_item_${item.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            // Color indicator dot
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(item.color)
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Equation label
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (item.isVisible) TextPrimary else TextMuted
                )
                val typeDesc = when (item) {
                    is GraphItem.Explicit -> "Explicit Function y=f(x)"
                    is GraphItem.Parametric -> "Parametric Curve (x(t), y(t))"
                    is GraphItem.Implicit -> "Implicit Relation"
                    is GraphItem.InequalityPlot -> "Inequality Region"
                    is GraphItem.Piecewise -> "Piecewise Function"
                    is GraphItem.Point -> "Coordinate Point"
                    is GraphItem.Trajectory -> item.systemType
                }
                Text(
                    text = typeDesc,
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }

            // Edit button (omitted for numerically integrated ODE trajectories)
            if (item !is GraphItem.Trajectory) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(32.dp).testTag("edit_equation_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Visibility toggle
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier.size(32.dp).testTag("visibility_toggle_${item.id}")
            ) {
                Icon(
                    imageVector = if (item.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = if (item.isVisible) "Hide" else "Show",
                    tint = if (item.isVisible) CurveCyan else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Delete button
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp).testTag("delete_equation_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete",
                    tint = ErrorRed.copy(alpha = 0.8f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
