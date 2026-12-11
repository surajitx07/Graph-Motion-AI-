package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MathInputBar(
    queryText: String,
    onQueryTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSelectExample: (String) -> Unit,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var showMathKeyboard by remember { mutableStateOf(false) }

    val examplePrompts = listOf(
        "y = x²",
        "sin(x) and cos(x)",
        "x² + y² = 25",
        "Plot (2,3)",
        "Find intersection of y=x² and y=2x",
        "Find roots of y=x²-4",
        "y > x²",
        "x = t*cos(t), y = t*sin(t)",
        "y = 1/x",
        "y = e^x",
        "y = |x|",
        "f(x) = x² for x < 0 and 2x for x >= 0",
        "xy = 6"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // Main input container
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MathSurfaceElevated,
            tonalElevation = 6.dp,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = { showMathKeyboard = !showMathKeyboard },
                    modifier = Modifier.testTag("math_keyboard_toggle")
                ) {
                    Icon(
                        imageVector = if (showMathKeyboard) Icons.Default.Functions else Icons.Outlined.Functions,
                        contentDescription = "Math Symbols",
                        tint = if (showMathKeyboard) CurveCyan else TextSecondary
                    )
                }

                TextField(
                    value = queryText,
                    onValueChange = onQueryTextChange,
                    placeholder = {
                        Text(
                            text = "Ask anything about graphs, equations...",
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            keyboardController?.hide()
                            onSubmit()
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("math_input_field")
                )

                if (queryText.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryTextChange("") },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Graph Button
                Button(
                    onClick = {
                        keyboardController?.hide()
                        onSubmit()
                    },
                    enabled = !isLoading && queryText.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("graph_submit_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Graph",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Quick Math Symbols Tray
        if (showMathKeyboard) {
            val symbols = listOf("²", "³", "^", "√", "π", "e", "sin(", "cos(", "tan(", "ln(", "log(", "exp(", "abs(", "≤", "≥", "<", ">", "x", "y", "t", "(", ")")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                symbols.forEach { sym ->
                    SuggestionChip(
                        onClick = { onQueryTextChange(queryText + sym) },
                        label = { Text(text = sym, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CurveCyan) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MathSurface
                        ),
                        border = SuggestionChipDefaults.suggestionChipBorder(
                            enabled = true,
                            borderColor = MathSurfaceBorder
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }

        // Example Prompt Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Try:",
                color = TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            examplePrompts.forEach { ex ->
                SuggestionChip(
                    onClick = { onSelectExample(ex) },
                    label = { Text(text = ex, fontSize = 12.sp, color = TextSecondary) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MathSurface
                    ),
                    border = SuggestionChipDefaults.suggestionChipBorder(
                        enabled = true,
                        borderColor = MathSurfaceBorder
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
    }
}
