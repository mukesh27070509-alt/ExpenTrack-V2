package com.expentrak.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expentrak.app.ui.CategoryBreakdown
import com.expentrak.app.ui.DaySpend
import com.expentrak.app.ui.ExpentrakViewModel
import com.expentrak.app.ui.theme.BurnishedGold
import com.expentrak.app.ui.theme.ChampagneGold
import com.expentrak.app.ui.theme.LocalLuxuryPalette

@Composable
fun CategoryDonutSection(
    breakdown: List<CategoryBreakdown>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuxuryPalette.current
    if (breakdown.isEmpty()) {
        Text(
            text = "No spending recorded this month yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(modifier = Modifier.size(128.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(128.dp)) {
                val stroke = 17.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                var startAngle = -90f
                breakdown.take(6).forEach { item ->
                    val sweep = (item.share * 360f).coerceAtLeast(3f)
                    drawArc(
                        color = item.category.color,
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2.5f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Text(
                text = "${breakdown.size} cat",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            breakdown.take(5).forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(item.category.color)
                        )
                        Text(
                            text = item.category.label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = ExpentrakViewModel.formatCurrency(currencySymbol, item.total),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklySpendBarChart(
    days: List<DaySpend>,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuxuryPalette.current
    val maxVal = days.maxOfOrNull { it.amount }?.coerceAtLeast(1.0) ?: 1.0

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEachIndexed { index, day ->
            val targetFraction = (day.amount / maxVal).toFloat().coerceIn(0f, 1f)
            val animatedFraction by animateFloatAsState(
                targetValue = if (day.amount > 0) targetFraction.coerceAtLeast(0.08f) else 0.04f,
                animationSpec = LuxurySpring.weighted,
                label = "barHeight$index"
            )
            val isToday = index == days.lastIndex

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .fillMaxHeight(animatedFraction)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                brush = if (isToday) {
                                    Brush.verticalGradient(listOf(ChampagneGold, BurnishedGold))
                                } else {
                                    Brush.verticalGradient(
                                        listOf(
                                            palette.textSecondary.copy(alpha = if (day.amount > 0) 0.50f else 0.16f),
                                            palette.textSecondary.copy(alpha = if (day.amount > 0) 0.18f else 0.08f)
                                        )
                                    )
                                }
                            )
                    )
                }
                Text(
                    text = day.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isToday) palette.accent else palette.textTertiary
                )
            }
        }
    }
}
