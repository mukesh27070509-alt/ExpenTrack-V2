package com.expentrak.app.sync

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Helper to open installed UPI apps (GPay, PhonePe, Paytm, BHIM) via Android's standard
 * `upi://pay` intent and to open Notification Access settings for automatic capture.
 */
object UpiIntentHelper {

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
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
            uriBuilder.appendQueryParameter("am", "%.2f".format(amount))
        }

        val intent = Intent(Intent.ACTION_VIEW, uriBuilder.build())
        val chooser = Intent.createChooser(intent, "Pay with UPI app")
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
