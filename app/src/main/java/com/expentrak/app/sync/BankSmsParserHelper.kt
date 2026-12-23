package com.expentrak.app.sync

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.expentrak.app.ai.LocalAiCategorizer
import com.expentrak.app.data.Expense
import com.expentrak.app.data.PaymentSource

/**
 * Optional, opt-in on-device reader for bank debit SMS alerts (last 30 days).
 * Reads only transactional alerts locally in memory; never uploads anything.
 */
object BankSmsParserHelper {

    fun hasSmsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun scanRecentBankDebits(
        context: Context,
        categorizer: LocalAiCategorizer,
        daysBack: Int = 30
    ): List<Expense> {
        if (!hasSmsPermission(context)) return emptyList()

        val cutoffMs = System.currentTimeMillis() - (daysBack * 24L * 60L * 60L * 1000L)
        val results = mutableListOf<Expense>()

        val projection = arrayOf(
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val selection = "${Telephony.Sms.DATE} >= ?"
        val selectionArgs = arrayOf(cutoffMs.toString())

        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${Telephony.Sms.DATE} DESC"
        )?.use { cursor ->
            val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
            val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
            var count = 0
            while (cursor.moveToNext() && count < 150) {
                count++
                val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else continue
                val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                val expense = TransactionParser.parseNotificationOrSms(
                    rawText = body,
                    source = PaymentSource.BANK_SMS,
                    categorizer = categorizer,
                    timestamp = date
                )
                if (expense != null) {
                    results.add(expense)
                }
            }
        }
        return results
    }
}
