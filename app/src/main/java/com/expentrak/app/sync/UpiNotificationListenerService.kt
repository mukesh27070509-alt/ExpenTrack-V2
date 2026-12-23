package com.expentrak.app.sync

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.expentrak.app.ExpentrakApplication
import com.expentrak.app.data.PaymentSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Listens locally on the device for payment notifications from:
 * - Google Pay (GPay)
 * - PhonePe
 * - Paytm
 * - BHIM UPI
 * Zero data ever leaves the phone. Requires explicit user opt-in in Android Notification Access.
 */
class UpiNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val source = supportedPackages[sbn.packageName] ?: return
        val app = application as? ExpentrakApplication ?: return
        if (!app.preferences.isAutoCaptureUpiEnabled()) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val combined = listOf(title, bigText.ifBlank { text }).filter { it.isNotBlank() }.joinToString(" ")
        if (combined.isBlank()) return

        val parsed = TransactionParser.parseNotificationOrSms(
            rawText = combined,
            source = source,
            categorizer = app.aiCategorizer,
            timestamp = sbn.postTime
        ) ?: return

        serviceScope.launch {
            val savedId = app.repository.saveExpense(parsed, learnFromChoice = false)
            if (savedId > 0L) {
                app.preferences.setLastSyncNote("Auto-saved ${parsed.amount} from ${source.label}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private val supportedPackages = mapOf(
            "com.google.android.apps.nbu.paisa.user" to PaymentSource.GPAY,
            "com.phonepe.app" to PaymentSource.PHONEPE,
            "net.one97.paytm" to PaymentSource.PAYTM,
            "in.org.npci.upiapp" to PaymentSource.BHIM
        )

        fun isPermissionGranted(context: Context): Boolean {
            val cn = ComponentName(context, UpiNotificationListenerService::class.java)
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            return flat != null && flat.contains(cn.flattenToString())
        }
    }
}
