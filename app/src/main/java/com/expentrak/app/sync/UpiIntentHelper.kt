package com.expentrak.app.sync

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import java.util.Locale

/**
 * Helper for direct Google Pay (GPay) launching and UPI app intents.
 *
 * Uses Android's official `upi://pay` URI targeted straight to Google Pay's package
 * (`com.google.android.apps.nbu.paisa.user`) so users can jump straight into GPay
 * with the amount, payee UPI ID, and note prefilled. For security (NPCI & Android policy),
 * the user always confirms the final UPI PIN inside Google Pay.
 */
object UpiIntentHelper {

    const val GPAY_PACKAGE = "com.google.android.apps.nbu.paisa.user"

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun isGPayInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(GPAY_PACKAGE, PackageManager.GET_ACTIVITIES)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Launches Google Pay directly.
     * - If `payeeUpiId` is supplied, opens GPay's exact payment screen with amount & note prefilled.
     * - If `payeeUpiId` is blank, attempts `upi://pay` targeted at GPay; if GPay declines it,
     *   falls back cleanly to opening the Google Pay app itself so the user can scan/pay immediately.
     * - If GPay is not installed, falls back to the system UPI app chooser.
     */
    fun launchGPay(
        context: Context,
        payeeUpiId: String = "",
        payeeName: String = "",
        amount: Double? = null,
        note: String = "Expentrak payment"
    ): Boolean {
        val gpayInstalled = isGPayInstalled(context)

        if (gpayInstalled) {
            // If user gave a UPI ID (or amount), attempt direct upi://pay inside GPay
            if (payeeUpiId.isNotBlank() || (amount != null && amount > 0.0)) {
                val intent = Intent(Intent.ACTION_VIEW, buildUpiUri(payeeUpiId, payeeName, amount, note)).apply {
                    setPackage(GPAY_PACKAGE)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(intent)
                    return true
                } catch (_: Exception) {
                    // Fall through to opening GPay directly below
                }
            }

            // Fallback: open Google Pay directly so the user can scan QR or pick contact
            val launchIntent = context.packageManager.getLaunchIntentForPackage(GPAY_PACKAGE)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return try {
                    context.startActivity(launchIntent)
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }

        // If GPay isn't installed, fall back to the general UPI chooser
        return launchUpiApp(context, payeeUpiId, payeeName, amount, note)
    }

    /**
     * Launches the user's preferred UPI app chooser with optional amount & note prefilled.
     * Returns true if a UPI app handled the intent.
     */
    fun launchUpiApp(
        context: Context,
        payeeUpiId: String = "",
        payeeName: String = "",
        amount: Double? = null,
        note: String = "Expentrak payment"
    ): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, buildUpiUri(payeeUpiId, payeeName, amount, note))
        val chooser = Intent.createChooser(intent, "Pay with UPI app").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun buildUpiUri(
        payeeUpiId: String,
        payeeName: String,
        amount: Double?,
        note: String
    ): Uri {
        val uriBuilder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("cu", "INR")
            .appendQueryParameter("tn", note.ifBlank { "Expentrak payment" })

        if (payeeUpiId.isNotBlank()) {
            uriBuilder.appendQueryParameter("pa", payeeUpiId.trim())
        }
        if (payeeName.isNotBlank()) {
            uriBuilder.appendQueryParameter("pn", payeeName.trim())
        }
        if (amount != null && amount > 0.0) {
            uriBuilder.appendQueryParameter("am", String.format(Locale.US, "%.2f", amount))
        }
        return uriBuilder.build()
    }
}
