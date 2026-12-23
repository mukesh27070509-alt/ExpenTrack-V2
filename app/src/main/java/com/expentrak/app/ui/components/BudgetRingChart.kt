package com.expentrak.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.expentrak.app.ui.theme.LiquidCyan
import com.expentrak.app.ui.theme.LiquidEmerald
import com.expentrak.app.ui.theme.LiquidRose
import com.expentrak.app.ui.theme.LiquidViolet
import com.expentrak.app.ui.theme.LocalGlassPalette

@Composable
fun BudgetRingChart(
    spent: Double,
    budget: Double,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp
) {
    val glass = LocalGlassPalette.current
    val ratio = if (budget > 0.0) (spent / budget).toFloat().coerceIn(0f, 1f) else 0f
    val overBudget = budget > 0.0 && spent > budget
    val animatedSweep by animateFloatAsState(
        targetValue = ratio * 360f,
        animationSpec = LiquidSpring.gentle,
        label = "budgetRingSweep"
    )
    val percent = if (budget > 0.0) ((spent / budget) * 100).toInt() else 0

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)

            // Frosted glass track
            drawArc(
                color = glass.textPrimary.copy(alpha = if (glass.isDark) 0.12f else 0.08f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Liquid gradient progress arc
            val arcColors = if (overBudget) {
                listOf(LiquidRose, LiquidViolet)
            } else {
                listOf(LiquidEmerald, LiquidCyan, LiquidViolet)
            }
            if (animatedSweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(arcColors),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = if (overBudget) glass.danger else glass.textPrimary
            )
            Text(
                text = if (overBudget) "over" else "used",
                style = MaterialTheme.typography.labelMedium,
                color = glass.textSecondary
            )
        }
    }
}
