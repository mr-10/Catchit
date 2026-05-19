package com.mr10.catchit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.mr10.catchit.ui.theme.ElectricBlue

@Composable
fun LiveTransferGraph(
    dataPoints: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
    ) {
        if (dataPoints.size < 2) return@Canvas

        val width = size.width
        val height = size.height
        val maxPoints = dataPoints.size
        val xStep = width / (maxPoints - 1)
        val maxValue = (dataPoints.maxOrNull() ?: 1f).coerceAtLeast(10f)

        val path = Path().apply {
            moveTo(0f, height - (dataPoints[0] / maxValue) * height)
            dataPoints.forEachIndexed { index, point ->
                if (index > 0) {
                    lineTo(index * xStep, height - (point / maxValue) * height)
                }
            }
        }

        val fillPath = Path().apply {
            addPath(path)
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }

        // Draw Area Fill
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(ElectricBlue.copy(alpha = 0.3f), Color.Transparent)
            )
        )

        // Draw Line
        drawPath(
            path = path,
            color = ElectricBlue,
            style = Stroke(width = 3.dp.toPx())
        )
    }
}
