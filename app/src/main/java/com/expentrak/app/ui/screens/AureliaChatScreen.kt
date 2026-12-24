package com.expentrak.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expentrak.app.ai.AureliaAction
import com.expentrak.app.ai.AureliaActionType
import com.expentrak.app.ai.AureliaChatMessage
import com.expentrak.app.sync.UpiIntentHelper
import com.expentrak.app.ui.ExpentrakUiState
import com.expentrak.app.ui.ExpentrakViewModel
import com.expentrak.app.ui.components.LuxuryCard
import com.expentrak.app.ui.components.LuxuryChip
import com.expentrak.app.ui.components.luxuryBounceClick
import com.expentrak.app.ui.theme.BurnishedGold
import com.expentrak.app.ui.theme.ChampagneGold
import com.expentrak.app.ui.theme.GPayBlue
import com.expentrak.app.ui.theme.GPayGreen
import com.expentrak.app.ui.theme.LocalLuxuryPalette
import com.expentrak.app.ui.theme.MidnightInk
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AureliaChatScreen(
    uiState: ExpentrakUiState,
    viewModel: ExpentrakViewModel,
    onOpenGPaySheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuxuryPalette.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val messages by viewModel.chatMessages.collectAsState()
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickPrompts = remember {
        listOf(
            "Spent today",
            "Budget left",
            "250 chicken briyani",
            "Fried rice 180",
            "Pay 150 on GPay",
            "Top category",
            "Last 5 expenses"
        )
    }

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
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 96.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ChampagneGold, BurnishedGold))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Aurelia AI",
                            tint = MidnightInk,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Aurelia",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Private Money Concierge • ${uiState.learnedPatternsCount} learned",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LuxuryChip(
                        selected = true,
                        accentColor = GPayGreen,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                        onClick = onOpenGPaySheet
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "Pay via GPay",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "GPay",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                    }
                    LuxuryCard(
                        cornerRadius = 999.dp,
                        elevated = true,
                        elevation = 0.dp,
                        contentPadding = PaddingValues(9.dp),
                        modifier = Modifier.luxuryBounceClick(onClick = { viewModel.clearChatHistory() })
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Reset chat",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onActionClick = { action ->
                            when (action.type) {
                                AureliaActionType.PAY_GPAY -> {
                                    UpiIntentHelper.launchGPay(
                                        context = context,
                                        payeeUpiId = action.payeeUpiId,
                                        payeeName = action.payeeName,
                                        amount = action.amount.takeIf { it > 0.0 },
                                        note = action.note.ifBlank { "Expentrak payment" }
                                    )
                                    viewModel.markChatActionCompleted(msg.id, action)
                                }
                                AureliaActionType.LOG_EXPENSE -> {
                                    viewModel.executeChatLogAction(msg.id, action)
                                }
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Quick Suggestion Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { prompt ->
                    LuxuryChip(
                        selected = false,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        onClick = { viewModel.sendChatMessage(prompt) }
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // Composer Bar
            LuxuryCard(
                cornerRadius = 22.dp,
                elevated = true,
                accentTint = palette.accent,
                elevation = 8.dp,
                contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank()) {
                                    viewModel.sendChatMessage(inputText)
                                    inputText = ""
                                    focusManager.clearFocus()
                                }
                            }
                        ),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "Ask Aurelia or log \"180 fried rice\"…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textTertiary
                                )
                            }
                            inner()
                        }
                    )

                    val canSend = inputText.isNotBlank()
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) {
                                    Brush.linearGradient(listOf(ChampagneGold, BurnishedGold))
                                } else {
                                    Brush.linearGradient(listOf(palette.border, palette.border))
                                }
                            )
                            .luxuryBounceClick(enabled = canSend, pressedScale = 0.92f) {
                                viewModel.sendChatMessage(inputText)
                                inputText = ""
                                focusManager.clearFocus()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (canSend) MidnightInk else palette.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: AureliaChatMessage,
    onActionClick: (AureliaAction) -> Unit
) {
    val palette = LocalLuxuryPalette.current
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    val bubbleShape = if (message.isUser) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(bubbleShape)
                .background(
                    if (message.isUser) {
                        palette.accent.copy(alpha = if (palette.isDark) 0.22f else 0.16f)
                    } else {
                        palette.surface
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (message.isUser) {
                        palette.accent.copy(alpha = 0.55f)
                    } else {
                        palette.border
                    },
                    shape = bubbleShape
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            message.subtitle?.let { sub ->
                Text(
                    text = sub.uppercase(Locale.ROOT),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        fontSize = 10.sp
                    ),
                    color = palette.accent
                )
            }

            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                color = palette.textPrimary
            )

            if (message.actions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.actions.forEach { action ->
                        val isGPay = action.type == AureliaActionType.PAY_GPAY
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        action.completed -> palette.positive.copy(alpha = 0.16f)
                                        isGPay -> GPayBlue.copy(alpha = if (palette.isDark) 0.24f else 0.12f)
                                        else -> palette.accent.copy(alpha = 0.16f)
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = when {
                                        action.completed -> palette.positive.copy(alpha = 0.5f)
                                        isGPay -> GPayBlue.copy(alpha = 0.6f)
                                        else -> palette.accent.copy(alpha = 0.5f)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .luxuryBounceClick(enabled = !action.completed) {
                                    onActionClick(action)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    action.completed -> Icons.Rounded.CheckCircle
                                    isGPay -> Icons.Rounded.QrCode2
                                    else -> Icons.Rounded.AutoAwesome
                                },
                                contentDescription = null,
                                tint = when {
                                    action.completed -> palette.positive
                                    isGPay -> if (palette.isDark) Color(0xFF7CB2FF) else GPayBlue
                                    else -> palette.accent
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (action.completed) {
                                    if (isGPay) "Opened GPay" else "Logged"
                                } else {
                                    action.label
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = timeFormat.format(Date(message.timestamp)),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = palette.textTertiary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}
