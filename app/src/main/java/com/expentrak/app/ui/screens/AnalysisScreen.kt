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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expentrak.app.ai.InsightTone
import com.expentrak.app.ui.ExpentrakUiState
import com.expentrak.app.ui.ExpentrakViewModel
import com.expentrak.app.ui.components.BudgetRingChart
import com.expentrak.app.ui.components.CategoryDonutSection
import com.expentrak.app.ui.components.LuxuryButton
import com.expentrak.app.ui.components.LuxuryCard
import com.expentrak.app.ui.components.LuxuryChip
import com.expentrak.app.ui.components.WeeklySpendBarChart
import com.expentrak.app.ui.theme.BurnishedGold
import com.expentrak.app.ui.theme.ChampagneGold
import com.expentrak.app.ui.theme.CrimsonRose
import com.expentrak.app.ui.theme.LocalLuxuryPalette
import com.expentrak.app.ui.theme.MidnightInk
import com.expentrak.app.ui.theme.RoyalEmerald
import com.expentrak.app.ui.theme.SapphireTeal
import com.expentrak.app.ui.theme.WarmAmber

@Composable
fun AnalysisScreen(
    uiState: ExpentrakUiState,
    viewModel: ExpentrakViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuxuryPalette.current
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
                .padding(top = 12.dp, bottom = 120.dp),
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
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Your monthly balance & Aurelia insights",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
                LuxuryChip(
                    selected = true,
                    accentColor = palette.accent,
                    onClick = { showBudgetDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Budget",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                }
            }

            // Hero "Budget Left" Card
            LuxuryCard(
                cornerRadius = 24.dp,
                elevated = true,
                accentTint = if (uiState.budgetLeft < 0) CrimsonRose else palette.accent,
                elevation = 8.dp,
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
                            color = if (uiState.budgetLeft < 0) palette.danger else palette.positive
                        )
                        Text(
                            text = ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.budgetLeft),
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (uiState.budgetLeft < 0) palette.danger else palette.textPrimary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Spent this month: ${ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.monthSpent)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                            Text(
                                text = "Monthly budget: ${ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.monthlyBudget)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textTertiary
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
                LuxuryCard(
                    cornerRadius = 18.dp,
                    accentTint = palette.accent,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "This Month",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Text(
                            text = ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.monthSpent),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }
                }
                LuxuryCard(
                    cornerRadius = 18.dp,
                    accentTint = palette.accentSecondary,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Overall Spent",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Text(
                            text = ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.overallSpent),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }
                }
            }

            // Category Breakdown Donut Chart
            LuxuryCard(cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Category Breakdown",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    CategoryDonutSection(
                        breakdown = uiState.categoryBreakdown,
                        currencySymbol = uiState.currencySymbol
                    )
                }
            }

            // 7-Day Spending Rhythm
            LuxuryCard(cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Last 7 Days",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    WeeklySpendBarChart(days = uiState.last7DaysSpend)
                }
            }

            // Aurelia AI Insights
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Aurelia Insights",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
            }

            uiState.aiInsights.forEach { insight ->
                val toneColor = when (insight.tone) {
                    InsightTone.POSITIVE -> RoyalEmerald
                    InsightTone.INFO -> SapphireTeal
                    InsightTone.WARNING -> WarmAmber
                    InsightTone.ALERT -> CrimsonRose
                }
                LuxuryCard(cornerRadius = 18.dp, accentTint = toneColor) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = insight.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            insight.metricBadge?.let { badge ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(toneColor.copy(alpha = 0.18f))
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
                            color = palette.textSecondary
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
                    tint = palette.textTertiary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "  ${uiState.learnedPatternsCount} patterns learned by Aurelia • Zero cloud",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textTertiary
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
            containerColor = palette.surface,
            title = {
                Text(
                    text = "Set Monthly Budget",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = inputBudget,
                    onValueChange = { raw -> inputBudget = raw.filter { it.isDigit() || it == '.' } },
                    label = { Text("Budget (${uiState.currencySymbol})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    )
                )
            },
            confirmButton = {
                LuxuryButton(
                    onClick = {
                        val parsed = inputBudget.toDoubleOrNull()
                        if (parsed != null && parsed >= 0.0) {
                            viewModel.setMonthlyBudget(parsed)
                        }
                        showBudgetDialog = false
                    },
                    containerColors = listOf(ChampagneGold, BurnishedGold),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text("Save", color = MidnightInk, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}
