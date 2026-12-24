package com.expentrak.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expentrak.app.sync.UpiIntentHelper
import com.expentrak.app.ui.theme.BurnishedGold
import com.expentrak.app.ui.theme.ChampagneGold
import com.expentrak.app.ui.theme.GPayBlue
import com.expentrak.app.ui.theme.GPayGreen
import com.expentrak.app.ui.theme.LocalLuxuryPalette
import com.expentrak.app.ui.theme.MidnightInk

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GPayDirectSheet(
    initialAmount: String = "",
    initialNote: String = "",
    currencySymbol: String = "₹",
    onPayAndLog: (amount: Double, note: String, shouldLog: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLuxuryPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val gpayInstalled = remember { UpiIntentHelper.isGPayInstalled(context) }

    var amountText by remember { mutableStateOf(initialAmount) }
    var upiId by remember { mutableStateOf("") }
    var payeeName by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf(initialNote) }
    var logAutomatically by remember { mutableStateOf(true) }

    val amountVal = amountText.replace(",", "").toDoubleOrNull()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = "Pay with Google Pay",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (gpayInstalled) {
                            "Google Pay detected • Direct handoff with UPI PIN"
                        } else {
                            "Will open your installed UPI app chooser"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                focusedLabelColor = palette.accent,
                unfocusedLabelColor = palette.textSecondary,
                cursorColor = palette.accent
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1) amountText = filtered
                },
                label = { Text("Amount ($currencySymbol)") },
                placeholder = { Text("e.g. 250") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it.trim() },
                label = { Text("Merchant / Payee UPI ID (optional)") },
                placeholder = { Text("example@okaxis or leave blank to open GPay") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = payeeName,
                onValueChange = { payeeName = it },
                label = { Text("Payee Name (optional)") },
                placeholder = { Text("e.g. Saravana Bhavan") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("What is this for?") },
                placeholder = { Text("e.g. Chicken briyani") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            LuxuryCard(
                cornerRadius = 16.dp,
                elevated = true,
                elevation = 0.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-log with Aurelia AI",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Records this expense automatically when GPay opens",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    Switch(
                        checked = logAutomatically,
                        onCheckedChange = { logAutomatically = it }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuxuryButton(
                    onClick = {
                        val note = noteText.ifBlank { "GPay payment" }
                        val launched = UpiIntentHelper.launchGPay(
                            context = context,
                            payeeUpiId = upiId,
                            payeeName = payeeName,
                            amount = amountVal,
                            note = note
                        )
                        if (launched && amountVal != null && amountVal > 0.0) {
                            onPayAndLog(amountVal, note, logAutomatically)
                        }
                        onDismiss()
                    },
                    containerColors = listOf(GPayBlue, GPayGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (amountVal != null && amountVal > 0.0) {
                            "Pay $currencySymbol${amountVal.toInt()} in GPay"
                        } else {
                            "Open Google Pay"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                LuxuryButton(
                    onClick = {
                        UpiIntentHelper.launchUpiApp(
                            context = context,
                            payeeUpiId = upiId,
                            payeeName = payeeName,
                            amount = amountVal,
                            note = noteText.ifBlank { "UPI payment" }
                        )
                        onDismiss()
                    },
                    containerColors = listOf(ChampagneGold, BurnishedGold),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text("Other UPI", color = MidnightInk, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
