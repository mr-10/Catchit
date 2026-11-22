package com.mr10.catchit.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

import com.mr10.catchit.ui.theme.ShareMeGreen

@Composable
fun SpeedGraph(
    speeds: List<Float>,
    modifier: Modifier = Modifier
) {
    val color = ShareMeGreen
    val fillGradient = Brush.verticalGradient(
        colors = listOf(color.copy(alpha = 0.4f), Color.Transparent)
    )
    
    Canvas(modifier = modifier.fillMaxWidth().height(120.dp)) {
        if (speeds.size < 2) return@Canvas
        
        val maxSpeed = (speeds.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val width = size.width
        val height = size.height
        val xStep = width / (speeds.size - 1)
        
        val path = Path().apply {
            moveTo(0f, height)
            for (i in speeds.indices) {
                val x = i * xStep
                val y = height - (speeds[i] / maxSpeed) * height
                
                if (i == 0) {
                    lineTo(x, y)
                } else {
                    val prevX = (i - 1) * xStep
                    val prevY = height - (speeds[i - 1] / maxSpeed) * height
                    quadraticTo(prevX, prevY, (x + prevX) / 2, (y + prevY) / 2)
                }
            }
        }
        
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // Close path for gradient fill
        val fillPath = Path().apply {
            addPath(path)
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        drawPath(fillPath, fillGradient)
    }
}
