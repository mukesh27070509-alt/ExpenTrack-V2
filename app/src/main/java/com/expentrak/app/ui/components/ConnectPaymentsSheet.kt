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
import com.expentrak.app.ui.theme.LiquidCyan
import com.expentrak.app.ui.theme.LiquidEmerald
import com.expentrak.app.ui.theme.LiquidIndigo
import com.expentrak.app.ui.theme.LiquidViolet
import com.expentrak.app.ui.theme.LocalGlassPalette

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
    val glass = LocalGlassPalette.current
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
        containerColor = glass.background,
        contentColor = glass.textPrimary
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
                    tint = LiquidEmerald
                )
                Column {
                    Text(
                        text = "UPI & Bank Sync",
                        style = MaterialTheme.typography.headlineMedium,
                        color = glass.textPrimary
                    )
                    Text(
                        text = "100% on-device • No cloud • No INTERNET permission",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.textSecondary
                    )
                }
            }

            // 1. GPay / PhonePe / Paytm Notification Auto-Capture
            LiquidGlassCard(strong = true, accentTint = LiquidCyan) {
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
                            Icon(Icons.Rounded.NotificationsActive, null, tint = LiquidCyan)
                            Column {
                                Text(
                                    text = "GPay / PhonePe / Paytm",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = if (listenerGranted) "Notification listener active" else "Tap below to allow local alert reading",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = autoCaptureUpi,
                            onCheckedChange = onToggleAutoCapture
                        )
                    }

                    LiquidGlassButton(
                        onClick = {
                            UpiIntentHelper.openNotificationListenerSettings(context)
                            listenerGranted = UpiNotificationListenerService.isPermissionGranted(context)
                        },
                        containerColors = listOf(LiquidCyan, LiquidIndigo),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text(
                            text = if (listenerGranted) "Manage Notification Access" else "Enable UPI Auto-Capture",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 2. Pay via GPay / UPI Intent
            LiquidGlassCard(accentTint = LiquidViolet) {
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
                        Icon(Icons.Rounded.QrCode2, null, tint = LiquidViolet)
                        Column {
                            Text(
                                text = "Quick Launch UPI App",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = glass.textPrimary
                            )
                            Text(
                                text = "Opens GPay, PhonePe, Paytm or BHIM directly",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                        }
                    }
                    LiquidGlassChip(
                        selected = true,
                        onClick = { UpiIntentHelper.launchUpiApp(context) },
                        accentColor = LiquidViolet
                    ) {
                        Text("Open", color = glass.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 3. Bank SMS Debit Scanner (On-Device)
            LiquidGlassCard(accentTint = LiquidEmerald) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Sms, null, tint = LiquidEmerald)
                        Column {
                            Text(
                                text = "Bank Debit SMS Scanner",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = glass.textPrimary
                            )
                            Text(
                                text = "Reads last 30 days of bank alerts locally with AI",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                        }
                    }
                    LiquidGlassButton(
                        onClick = {
                            if (BankSmsParserHelper.hasSmsPermission(context)) {
                                onScanBankSms()
                            } else {
                                smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
                            }
                        },
                        containerColors = listOf(LiquidEmerald, LiquidCyan),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text("Scan Bank Alerts (Private)", color = Color(0xFF041421), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 4. Paste Any Bank/UPI Alert (No Permissions Needed)
            LiquidGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Paste a Bank / GPay Alert",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.textPrimary
                        )
                    }
                    OutlinedTextField(
                        value = pastedAlert,
                        onValueChange = { pastedAlert = it },
                        placeholder = { Text("e.g. Debited Rs 480.00 to Swiggy via UPI") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = glass.accent,
                            unfocusedBorderColor = glass.glassBorder,
                            focusedTextColor = glass.textPrimary,
                            unfocusedTextColor = glass.textPrimary
                        )
                    )
                    LiquidGlassButton(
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
                        Text("AI Parse & Save", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 5. Direct Bank Account (RBI Account Aggregator note)
            LiquidGlassCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.AccountBalance, null, tint = glass.textSecondary)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Direct Bank Account Linking",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.textPrimary
                        )
                        Text(
                            text = "Direct live bank API access requires a regulated Account Aggregator (Setu/Finvu/OneMoney) consent server. Expentrak currently keeps zero servers and zero INTERNET permission so your data stays purely on your phone using UPI notification + Bank SMS parsing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = "Status: $lastSyncNote",
                style = MaterialTheme.typography.labelMedium,
                color = glass.textTertiary
            )
        }
    }
}
