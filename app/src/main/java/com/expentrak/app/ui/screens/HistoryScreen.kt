package com.expentrak.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expentrak.app.data.Expense
import com.expentrak.app.data.ExpenseCategory
import com.expentrak.app.data.HistoryFilter
import com.expentrak.app.ui.ExpentrakUiState
import com.expentrak.app.ui.ExpentrakViewModel
import com.expentrak.app.ui.components.LiquidGlassCard
import com.expentrak.app.ui.components.LiquidGlassChip
import com.expentrak.app.ui.components.liquidBounceClick
import com.expentrak.app.ui.theme.LiquidCyan
import com.expentrak.app.ui.theme.LiquidViolet
import com.expentrak.app.ui.theme.LocalGlassPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    uiState: ExpentrakUiState,
    viewModel: ExpentrakViewModel,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val searchQuery by viewModel.searchQuery.collectAsState()
    var editingExpense by remember { mutableStateOf<Expense?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = glass.textPrimary
                    )
                    Text(
                        text = "Every expense, organized privately on-device",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary
                    )
                }
            }

            // 4 Period Filter Options: Today, This week, This month, Overall
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryFilter.entries.forEach { filter ->
                        LiquidGlassChip(
                            selected = uiState.historyFilter == filter,
                            accentColor = LiquidCyan,
                            onClick = { viewModel.selectHistoryFilter(filter) },
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Total Spent Hero Glass Card
            item {
                LiquidGlassCard(
                    cornerRadius = 28.dp,
                    strong = true,
                    accentTint = LiquidCyan,
                    elevation = 14.dp,
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "TOTAL SPENT • ${uiState.historyFilter.label.uppercase(Locale.ROOT)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.textSecondary
                        )
                        AnimatedContent(
                            targetState = ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.historyTotal),
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "historyTotal"
                        ) { formatted ->
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                color = glass.textPrimary
                            )
                        }
                        Text(
                            text = "${uiState.filteredHistory.size} transaction${if (uiState.filteredHistory.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.accent
                        )
                    }
                }
            }

            // Search bar
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    elevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = glass.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = glass.textPrimary),
                            cursorBrush = SolidColor(glass.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search merchant, category or UPI app…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glass.textTertiary
                                    )
                                }
                                inner()
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = glass.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .liquidBounceClick(onClick = { viewModel.updateSearchQuery("") })
                            )
                        }
                    }
                }
            }

            // Empty State or Transaction Items
            if (uiState.filteredHistory.isEmpty()) {
                item {
                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(28.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No expenses for ${uiState.historyFilter.label.lowercase(Locale.ROOT)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = glass.textPrimary
                            )
                            Text(
                                text = "Head to Home to log an expense or connect GPay/UPI auto-capture.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(uiState.filteredHistory, key = { it.id }) { expense ->
                    ExpenseHistoryRow(
                        expense = expense,
                        currencySymbol = uiState.currencySymbol,
                        onTap = { editingExpense = expense },
                        onDelete = { viewModel.deleteExpense(expense) }
                    )
                }
            }
        }
    }

    // Re-categorize Dialog (also trains the on-device AI!)
    editingExpense?.let { expense ->
        AlertDialog(
            onDismissRequest = { editingExpense = null },
            containerColor = glass.background,
            title = {
                Column {
                    Text(
                        text = "Change Category",
                        color = glass.textPrimary,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Your on-device AI will learn this choice",
                        color = glass.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        LiquidGlassChip(
                            selected = cat == expense.category,
                            accentColor = cat.color,
                            onClick = {
                                viewModel.updateExpenseCategory(expense, cat)
                                editingExpense = null
                            }
                        ) {
                            Text(
                                text = cat.label,
                                color = glass.textPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingExpense = null }) {
                    Text("Close", color = glass.accent)
                }
            }
        )
    }
}

@Composable
private fun ExpenseHistoryRow(
    expense: Expense,
    currencySymbol: String,
    onTap: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val dateFormat = remember { SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault()) }

    LiquidGlassCard(
        cornerRadius = 22.dp,
        accentTint = expense.category.color,
        elevation = 6.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .liquidBounceClick(pressedScale = 0.97f, onClick = onTap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(expense.category.color.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = expense.category.icon,
                    contentDescription = expense.category.label,
                    tint = expense.category.color,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = expense.note.ifBlank { expense.category.label },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = expense.category.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = expense.category.color
                    )
                    Text(
                        text = "• ${expense.paymentSource.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.textTertiary
                    )
                    if (expense.aiCategorized) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(LiquidViolet.copy(alpha = 0.20f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "AI organized",
                                tint = LiquidViolet,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "AI",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = LiquidViolet
                            )
                        }
                    }
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = dateFormat.format(Date(expense.timestamp)),
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textTertiary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = ExpentrakViewModel.formatCurrency(currencySymbol, expense.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete expense",
                        tint = glass.textTertiary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
