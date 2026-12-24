package com.expentrak.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expentrak.app.data.ExpenseCategory
import com.expentrak.app.data.PaymentSource
import com.expentrak.app.ui.ExpentrakUiState
import com.expentrak.app.ui.ExpentrakViewModel
import com.expentrak.app.ui.components.LuxuryButton
import com.expentrak.app.ui.components.LuxuryCard
import com.expentrak.app.ui.components.LuxuryChip
import com.expentrak.app.ui.components.LuxurySpring
import com.expentrak.app.ui.components.luxuryBounceClick
import com.expentrak.app.ui.theme.BurnishedGold
import com.expentrak.app.ui.theme.ChampagneGold
import com.expentrak.app.ui.theme.GPayBlue
import com.expentrak.app.ui.theme.GPayGreen
import com.expentrak.app.ui.theme.LocalLuxuryPalette
import com.expentrak.app.ui.theme.MidnightInk

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: ExpentrakUiState,
    viewModel: ExpentrakViewModel,
    onOpenPaymentsSheet: () -> Unit,
    onOpenGPaySheet: (amount: String, note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuxuryPalette.current
    val focusManager = LocalFocusManager.current

    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ExpenseCategory.FOOD) }
    var manualCategoryOverride by remember { mutableStateOf(false) }
    var selectedSource by remember { mutableStateOf(PaymentSource.MANUAL) }
    var quickAiText by remember { mutableStateOf("") }

    val aiPrediction = remember(noteText, amountText, uiState.learnedPatternsCount) {
        viewModel.predictCategory(noteText, amountText)
    }

    val effectiveCategory = if (!manualCategoryOverride && noteText.isNotBlank() && aiPrediction.confidence >= 0.42f) {
        aiPrediction.category
    } else {
        selectedCategory
    }

    val amountValue = amountText.replace(",", "").toDoubleOrNull() ?: 0.0
    val canSave = amountValue > 0.0

    val savePulse by animateFloatAsState(
        targetValue = if (canSave) 1f else 0.98f,
        animationSpec = LuxurySpring.weighted,
        label = "saveBtnScale"
    )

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
            // Top bar with refined utility buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Expentrak",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Budget Left: ${ExpentrakViewModel.formatCurrency(uiState.currencySymbol, uiState.budgetLeft)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (uiState.budgetLeft < 0) palette.danger else palette.positive
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LuxuryCard(
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(10.dp),
                        elevation = 2.dp,
                        modifier = Modifier.luxuryBounceClick(onClick = onOpenPaymentsSheet)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = "Connect UPI or Bank",
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    LuxuryCard(
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(10.dp),
                        elevation = 2.dp,
                        modifier = Modifier.luxuryBounceClick(onClick = { viewModel.toggleTheme() })
                    ) {
                        Icon(
                            imageVector = if (uiState.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Aurelia Quick Entry Bar
            LuxuryCard(
                cornerRadius = 18.dp,
                accentTint = palette.accent,
                elevation = 4.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    BasicTextField(
                        value = quickAiText,
                        onValueChange = { quickAiText = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val parsed = viewModel.parseQuickNaturalLanguage(quickAiText)
                                if (parsed != null) {
                                    if (parsed.isPaymentIntent) {
                                        onOpenGPaySheet(
                                            if (parsed.amount % 1.0 == 0.0) parsed.amount.toInt().toString() else parsed.amount.toString(),
                                            parsed.note
                                        )
                                    } else {
                                        viewModel.saveExpense(
                                            amount = parsed.amount,
                                            category = parsed.prediction.category,
                                            note = parsed.note,
                                            source = selectedSource,
                                            aiCategorized = true,
                                            aiConfidence = parsed.prediction.confidence
                                        )
                                    }
                                    quickAiText = ""
                                    focusManager.clearFocus()
                                }
                            }
                        ),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (quickAiText.isEmpty()) {
                                Text(
                                    text = "Aurelia quick add: \"250 chicken briyani\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            inner()
                        }
                    )
                    AnimatedVisibility(
                        visible = quickAiText.isNotBlank(),
                        enter = scaleIn() + fadeIn(),
                        exit = scaleOut() + fadeOut()
                    ) {
                        LuxuryChip(
                            selected = true,
                            accentColor = palette.accent,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = {
                                val parsed = viewModel.parseQuickNaturalLanguage(quickAiText)
                                if (parsed != null) {
                                    if (parsed.isPaymentIntent) {
                                        onOpenGPaySheet(
                                            if (parsed.amount % 1.0 == 0.0) parsed.amount.toInt().toString() else parsed.amount.toString(),
                                            parsed.note
                                        )
                                    } else {
                                        viewModel.saveExpense(
                                            amount = parsed.amount,
                                            category = parsed.prediction.category,
                                            note = parsed.note,
                                            source = selectedSource,
                                            aiCategorized = true,
                                            aiConfidence = parsed.prediction.confidence
                                        )
                                    }
                                    quickAiText = ""
                                    focusManager.clearFocus()
                                }
                            }
                        ) {
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            // Hero Amount Input Card
            LuxuryCard(
                cornerRadius = 24.dp,
                elevated = true,
                accentTint = palette.accent,
                elevation = 8.dp,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "HOW MUCH DID YOU SPEND?",
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 1.0.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.textSecondary
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.currencySymbol,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = palette.accent
                            )
                        )
                        Spacer(Modifier.size(6.dp))
                        BasicTextField(
                            value = amountText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1 && filtered.length <= 10) {
                                    amountText = filtered
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.displayLarge.copy(
                                color = palette.textPrimary,
                                fontSize = 46.sp
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.Center) {
                                    if (amountText.isEmpty()) {
                                        Text(
                                            text = "0",
                                            style = MaterialTheme.typography.displayLarge.copy(
                                                color = palette.textTertiary.copy(alpha = 0.45f),
                                                fontSize = 46.sp
                                            )
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    }

                    // Quick amount pills
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("50", "100", "250", "500", "1000").forEach { quick ->
                            LuxuryChip(
                                selected = amountText == quick,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = { amountText = quick }
                            ) {
                                Text(
                                    text = "${uiState.currencySymbol}$quick",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }

                    // Note / merchant field with live Aurelia AI badge
                    LuxuryCard(
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        elevation = 0.dp
                    ) {
                        BasicTextField(
                            value = noteText,
                            onValueChange = {
                                noteText = it
                                if (it.isBlank()) manualCategoryOverride = false
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                            cursorBrush = SolidColor(palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (noteText.isEmpty()) {
                                    Text(
                                        text = "What was it for? (e.g. Fried rice, Dosa, Briyani)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textTertiary
                                    )
                                }
                                inner()
                            }
                        )
                    }

                    // Live Aurelia prediction pill
                    AnimatedVisibility(visible = noteText.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(aiPrediction.category.color.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = aiPrediction.category.color,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Aurelia: ${aiPrediction.category.label} • ${(aiPrediction.confidence * 100).toInt()}% • ${aiPrediction.reason}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Adaptive Category Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Choose Category",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = effectiveCategory.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = effectiveCategory.color
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 380.dp) 4 else 3
                val rows = ExpenseCategory.entries.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { category ->
                                val isSelected = category == effectiveCategory
                                LuxuryCard(
                                    cornerRadius = 16.dp,
                                    elevated = isSelected,
                                    accentTint = if (isSelected) category.color else null,
                                    elevation = if (isSelected) 6.dp else 1.dp,
                                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .luxuryBounceClick(pressedScale = 0.94f) {
                                            selectedCategory = category
                                            manualCategoryOverride = true
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    category.color.copy(
                                                        alpha = if (isSelected) 0.28f else 0.14f
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = category.icon,
                                                contentDescription = category.label,
                                                tint = category.color,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = category.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) palette.textPrimary else palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Payment Source Row
            Text(
                text = "Payment Source",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    PaymentSource.MANUAL,
                    PaymentSource.GPAY,
                    PaymentSource.PHONEPE,
                    PaymentSource.PAYTM,
                    PaymentSource.BHIM
                ).forEach { source ->
                    LuxuryChip(
                        selected = selectedSource == source,
                        accentColor = palette.accent,
                        onClick = { selectedSource = source }
                    ) {
                        Text(
                            text = source.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            // Save Expense + Direct Google Pay Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .graphicsLayer {
                        scaleX = savePulse
                        scaleY = savePulse
                    },
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuxuryButton(
                    onClick = {
                        viewModel.saveExpense(
                            amount = amountValue,
                            category = effectiveCategory,
                            note = noteText.ifBlank { effectiveCategory.label },
                            source = selectedSource,
                            aiCategorized = !manualCategoryOverride && noteText.isNotBlank() && aiPrediction.confidence >= 0.42f,
                            aiConfidence = aiPrediction.confidence
                        )
                        amountText = ""
                        noteText = ""
                        manualCategoryOverride = false
                        focusManager.clearFocus()
                    },
                    enabled = canSave,
                    containerColors = listOf(ChampagneGold, BurnishedGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (canSave) MidnightInk else palette.textTertiary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = if (canSave) "Save Expense" else "Enter Amount",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (canSave) MidnightInk else palette.textTertiary
                    )
                }

                LuxuryButton(
                    onClick = {
                        onOpenGPaySheet(
                            amountText,
                            noteText.ifBlank { effectiveCategory.label }
                        )
                    },
                    containerColors = listOf(GPayBlue, GPayGreen),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = "Pay directly with Google Pay",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "GPay",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}
