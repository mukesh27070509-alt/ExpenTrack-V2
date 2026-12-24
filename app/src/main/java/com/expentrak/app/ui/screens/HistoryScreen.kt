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
import com.expentrak.app.ui.components.LuxuryCard
import com.expentrak.app.ui.components.LuxuryChip
import com.expentrak.app.ui.components.luxuryBounceClick
import com.expentrak.app.ui.theme.LocalLuxuryPalette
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
    val palette = LocalLuxuryPalette.current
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
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Every expense, organized privately by Aurelia",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }

            // 4 Period Filter Options
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryFilter.entries.forEach { filter ->
                        LuxuryChip(
                            selected = uiState.historyFilter == filter,
                            accentColor = palette.accent,
                            onClick = { viewModel.selectHistoryFilter(filter) },
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Total Spent Hero Card
            item {
                LuxuryCard(
                    cornerRadius = 24.dp,
                    elevated = true,
                    accentTint = palette.accent,
                    elevation = 8.dp,
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "TOTAL SPENT • ${uiState.historyFilter.label.uppercase(Locale.ROOT)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textSecondary
                        )
                        AnimatedContent(
                            targetState = ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.historyTotal),
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "historyTotal"
                        ) { formatted ->
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = "${uiState.filteredHistory.size} transaction${if (uiState.filteredHistory.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.accent
                        )
                    }
                }
            }

            // Search bar
            item {
                LuxuryCard(
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    elevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search meal, merchant, category or UPI…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textTertiary
                                    )
                                }
                                inner()
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = palette.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .luxuryBounceClick(onClick = { viewModel.updateSearchQuery("") })
                            )
                        }
                    }
                }
            }

            // Empty State or Transaction Items
            if (uiState.filteredHistory.isEmpty()) {
                item {
                    LuxuryCard(
                        cornerRadius = 20.dp,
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
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Log an expense on Home or tell Aurelia in chat.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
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

    // Re-categorize Dialog (also teaches Aurelia!)
    editingExpense?.let { expense ->
        AlertDialog(
            onDismissRequest = { editingExpense = null },
            containerColor = palette.surface,
            title = {
                Column {
                    Text(
                        text = "Change Category",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Aurelia will remember your preference",
                        color = palette.textSecondary,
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
                        LuxuryChip(
                            selected = cat == expense.category,
                            accentColor = cat.color,
                            onClick = {
                                viewModel.updateExpenseCategory(expense, cat)
                                editingExpense = null
                            }
                        ) {
                            Text(
                                text = cat.label,
                                color = palette.textPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingExpense = null }) {
                    Text("Close", color = palette.accent)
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
    val palette = LocalLuxuryPalette.current
    val dateFormat = remember { SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault()) }

    LuxuryCard(
        cornerRadius = 18.dp,
        accentTint = expense.category.color,
        elevation = 3.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .luxuryBounceClick(pressedScale = 0.98f, onClick = onTap)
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
                    .background(expense.category.color.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = expense.category.icon,
                    contentDescription = expense.category.label,
                    tint = expense.category.color,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = expense.note.ifBlank { expense.category.label },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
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
                        color = palette.textTertiary
                    )
                    if (expense.aiCategorized) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accent.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Aurelia organized",
                                tint = palette.accent,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "Aurelia",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent
                            )
                        }
                    }
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = dateFormat.format(Date(expense.timestamp)),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textTertiary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = ExpentrakViewModel.formatCurrency(currencySymbol, expense.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete expense",
                        tint = palette.textTertiary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
