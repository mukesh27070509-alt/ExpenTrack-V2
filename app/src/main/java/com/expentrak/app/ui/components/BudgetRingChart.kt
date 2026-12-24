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
import com.expentrak.app.ui.theme.BurnishedGold
import com.expentrak.app.ui.theme.ChampagneGold
import com.expentrak.app.ui.theme.CrimsonRose
import com.expentrak.app.ui.theme.LocalLuxuryPalette
import com.expentrak.app.ui.theme.RoyalEmerald
import com.expentrak.app.ui.theme.VelvetPlum

@Composable
fun BudgetRingChart(
    spent: Double,
    budget: Double,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp
) {
    val palette = LocalLuxuryPalette.current
    val ratio = if (budget > 0.0) (spent / budget).toFloat().coerceIn(0f, 1f) else 0f
    val overBudget = budget > 0.0 && spent > budget
    val animatedSweep by animateFloatAsState(
        targetValue = ratio * 360f,
        animationSpec = LuxurySpring.gentle,
        label = "budgetRingSweep"
    )
    val percent = if (budget > 0.0) ((spent / budget) * 100).toInt() else 0

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = 13.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)

            // Matte hairline ring track
            drawArc(
                color = palette.border,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Champagne Gold / Emerald luxury progress arc
            val arcColors = if (overBudget) {
                listOf(CrimsonRose, VelvetPlum)
            } else {
                listOf(RoyalEmerald, ChampagneGold, BurnishedGold)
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
                color = if (overBudget) palette.danger else palette.textPrimary
            )
            Text(
                text = if (overBudget) "over" else "used",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        }
    }
}
