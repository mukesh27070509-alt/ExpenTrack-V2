package com.expentrak.app.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Sms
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
import androidx.compose.ui.unit.dp
import com.expentrak.app.sync.BankSmsParserHelper
import com.expentrak.app.sync.UpiIntentHelper
import com.expentrak.app.sync.UpiNotificationListenerService
import com.expentrak.app.ui.theme.BurnishedGold
import com.expentrak.app.ui.theme.ChampagneGold
import com.expentrak.app.ui.theme.DeepEmerald
import com.expentrak.app.ui.theme.GPayBlue
import com.expentrak.app.ui.theme.GPayGreen
import com.expentrak.app.ui.theme.LocalLuxuryPalette
import com.expentrak.app.ui.theme.MidnightInk
import com.expentrak.app.ui.theme.RoyalEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectPaymentsSheet(
    autoCaptureUpi: Boolean,
    lastSyncNote: String,
    onToggleAutoCapture: (Boolean) -> Unit,
    onScanBankSms: () -> Unit,
    onImportPastedAlert: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLuxuryPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var listenerGranted by remember {
        mutableStateOf(UpiNotificationListenerService.isPermissionGranted(context))
    }
    var pastedAlert by remember { mutableStateOf("") }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onScanBankSms()
    }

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
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = palette.positive
                )
                Column {
                    Text(
                        text = "UPI & Bank Sync",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "100% on-device • No cloud • No INTERNET permission",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                }
            }

            // 1. GPay / PhonePe / Paytm Notification Auto-Capture
            LuxuryCard(elevated = true, accentTint = palette.accent, elevation = 0.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = palette.accent)
                            Column {
                                Text(
                                    text = "GPay / PhonePe / Paytm",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (listenerGranted) "Notification listener active" else "Tap below to allow local alert reading",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = autoCaptureUpi,
                            onCheckedChange = onToggleAutoCapture
                        )
                    }

                    LuxuryButton(
                        onClick = {
                            UpiIntentHelper.openNotificationListenerSettings(context)
                            listenerGranted = UpiNotificationListenerService.isPermissionGranted(context)
                        },
                        containerColors = listOf(ChampagneGold, BurnishedGold),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text(
                            text = if (listenerGranted) "Manage Notification Access" else "Enable UPI Auto-Capture",
                            color = MidnightInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 2. Direct Google Pay Launch
            LuxuryCard(elevated = true, accentTint = GPayGreen, elevation = 0.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.QrCode2, null, tint = GPayGreen)
                        Column {
                            Text(
                                text = "Open Google Pay Directly",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Jump straight into GPay to pay or scan QR",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                    LuxuryChip(
                        selected = true,
                        onClick = { UpiIntentHelper.launchGPay(context) },
                        accentColor = GPayBlue
                    ) {
                        Text("GPay", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 3. Bank SMS Debit Scanner (On-Device)
            LuxuryCard(elevated = true, accentTint = RoyalEmerald, elevation = 0.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Sms, null, tint = palette.positive)
                        Column {
                            Text(
                                text = "Bank Debit SMS Scanner",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Reads last 30 days of bank alerts locally with Aurelia",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                    LuxuryButton(
                        onClick = {
                            if (BankSmsParserHelper.hasSmsPermission(context)) {
                                onScanBankSms()
                            } else {
                                smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
                            }
                        },
                        containerColors = listOf(RoyalEmerald, DeepEmerald),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text("Scan Bank Alerts (Private)", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 4. Paste Any Bank/UPI Alert (No Permissions Needed)
            LuxuryCard(elevated = true, elevation = 0.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Paste a Bank / GPay Alert",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                    }
                    OutlinedTextField(
                        value = pastedAlert,
                        onValueChange = { pastedAlert = it },
                        placeholder = { Text("e.g. Debited Rs 250.00 to Swiggy via UPI") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                    LuxuryButton(
                        onClick = {
                            if (pastedAlert.isNotBlank()) {
                                onImportPastedAlert(pastedAlert)
                                pastedAlert = ""
                            }
                        },
                        enabled = pastedAlert.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text(
                            "Aurelia Parse & Save",
                            color = if (pastedAlert.isNotBlank()) MidnightInk else palette.textTertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 5. Direct Bank Account note
            LuxuryCard(elevated = true, elevation = 0.dp) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.AccountBalance, null, tint = palette.textSecondary)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Direct Bank Account Linking",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Live bank API access requires a regulated Account Aggregator server. Expentrak keeps zero servers and zero INTERNET permission so your financial data stays exclusively on your phone.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = "Status: $lastSyncNote",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textTertiary
            )
        }
    }
}
