package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun AnimationProgressBar(
    progress: Float,
    onProgressChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        Text(
            text = "Draw Progress",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary,
            modifier = Modifier.padding(end = 8.dp)
        )

        Slider(
            value = progress,
            onValueChange = onProgressChange,
            colors = SliderDefaults.colors(
                thumbColor = CurveCyan,
                activeTrackColor = CurveCyan,
                inactiveTrackColor = MathSurfaceBorder
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("animation_progress_slider")
        )

        Text(
            text = "${(progress * 100).roundToInt()}%",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CurveCyan,
            modifier = Modifier
                .padding(start = 8.dp)
                .width(36.dp)
        )
    }
}
