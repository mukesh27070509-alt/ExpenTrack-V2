package com.expentrak.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expentrak.app.ai.InsightTone
import com.expentrak.app.ui.ExpentrakUiState
import com.expentrak.app.ui.ExpentrakViewModel
import com.expentrak.app.ui.components.BudgetRingChart
import com.expentrak.app.ui.components.CategoryDonutSection
import com.expentrak.app.ui.components.LiquidGlassButton
import com.expentrak.app.ui.components.LiquidGlassCard
import com.expentrak.app.ui.components.LiquidGlassChip
import com.expentrak.app.ui.components.WeeklySpendBarChart
import com.expentrak.app.ui.theme.LiquidAmber
import com.expentrak.app.ui.theme.LiquidCyan
import com.expentrak.app.ui.theme.LiquidEmerald
import com.expentrak.app.ui.theme.LiquidIndigo
import com.expentrak.app.ui.theme.LiquidRose
import com.expentrak.app.ui.theme.LiquidViolet
import com.expentrak.app.ui.theme.LocalGlassPalette

@Composable
fun AnalysisScreen(
    uiState: ExpentrakUiState,
    viewModel: ExpentrakViewModel,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    var showBudgetDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Analysis",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = glass.textPrimary
                    )
                    Text(
                        text = "Your monthly balance & on-device AI",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary
                    )
                }
                LiquidGlassChip(
                    selected = true,
                    accentColor = LiquidCyan,
                    onClick = { showBudgetDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Budget",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.textPrimary
                    )
                }
            }

            // Hero "Budget Left" + Total Spent Card
            LiquidGlassCard(
                cornerRadius = 30.dp,
                strong = true,
                accentTint = if (uiState.budgetLeft < 0) LiquidRose else LiquidEmerald,
                elevation = 16.dp,
                contentPadding = PaddingValues(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "BUDGET LEFT",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (uiState.budgetLeft < 0) glass.danger else glass.positive
                        )
                        Text(
                            text = ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.budgetLeft),
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (uiState.budgetLeft < 0) glass.danger else glass.textPrimary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Spent this month: ${ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.monthSpent)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                            Text(
                                text = "Monthly budget: ${ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.monthlyBudget)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textTertiary
                            )
                        }
                    }

                    BudgetRingChart(
                        spent = uiState.monthSpent,
                        budget = uiState.monthlyBudget,
                        size = 128.dp
                    )
                }
            }

            // Total Spent Overall + Month Mini Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassCard(
                    cornerRadius = 22.dp,
                    accentTint = LiquidCyan,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "This Month",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.textSecondary
                        )
                        Text(
                            text = ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.monthSpent),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary
                        )
                    }
                }
                LiquidGlassCard(
                    cornerRadius = 22.dp,
                    accentTint = LiquidViolet,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Overall Spent",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.textSecondary
                        )
                        Text(
                            text = ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.overallSpent),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary
                        )
                    }
                }
            }

            // Category Breakdown Donut Chart
            LiquidGlassCard(cornerRadius = 26.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Category Breakdown",
                        style = MaterialTheme.typography.titleLarge,
                        color = glass.textPrimary
                    )
                    CategoryDonutSection(
                        breakdown = uiState.categoryBreakdown,
                        currencySymbol = uiState.currencySymbol
                    )
                }
            }

            // 7-Day Spending Rhythm
            LiquidGlassCard(cornerRadius = 26.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Last 7 Days",
                        style = MaterialTheme.typography.titleLarge,
                        color = glass.textPrimary
                    )
                    WeeklySpendBarChart(days = uiState.last7DaysSpend)
                }
            }

            // On-Device AI Insights
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = LiquidViolet,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "On-Device AI Insights",
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary
                )
            }

            uiState.aiInsights.forEach { insight ->
                val toneColor = when (insight.tone) {
                    InsightTone.POSITIVE -> LiquidEmerald
                    InsightTone.INFO -> LiquidCyan
                    InsightTone.WARNING -> LiquidAmber
                    InsightTone.ALERT -> LiquidRose
                }
                LiquidGlassCard(cornerRadius = 22.dp, accentTint = toneColor) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = insight.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = glass.textPrimary
                            )
                            insight.metricBadge?.let { badge ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(toneColor.copy(alpha = 0.22f))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = toneColor
                                    )
                                }
                            }
                        }
                        Text(
                            text = insight.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                    }
                }
            }

            // Privacy Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = glass.textTertiary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "  ${uiState.learnedPatternsCount} patterns learned locally • Zero cloud",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textTertiary
                )
            }
        }
    }

    if (showBudgetDialog) {
        var inputBudget by remember {
            mutableStateOf(
                if (uiState.monthlyBudget % 1.0 == 0.0) uiState.monthlyBudget.toInt().toString()
                else uiState.monthlyBudget.toString()
            )
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            containerColor = glass.background,
            title = {
                Text(
                    text = "Set Monthly Budget",
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = inputBudget,
                    onValueChange = { raw -> inputBudget = raw.filter { it.isDigit() || it == '.' } },
                    label = { Text("Budget (${uiState.currencySymbol})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = glass.accent,
                        unfocusedBorderColor = glass.glassBorder,
                        focusedTextColor = glass.textPrimary,
                        unfocusedTextColor = glass.textPrimary
                    )
                )
            },
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        val parsed = inputBudget.toDoubleOrNull()
                        if (parsed != null && parsed >= 0.0) {
                            viewModel.setMonthlyBudget(parsed)
                        }
                        showBudgetDialog = false
                    },
                    containerColors = listOf(LiquidCyan, LiquidIndigo),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("Cancel", color = glass.textSecondary)
                }
            }
        )
    }
}
