package com.example.smsforwarder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.smsforwarder.data.AppDatabase
import com.example.smsforwarder.data.SmsOutboxEntity
import com.example.smsforwarder.config.SmsFilterRulesStore
import com.example.smsforwarder.model.DeliveryStatus
import com.example.smsforwarder.service.SmsForegroundService
import com.example.smsforwarder.util.DeviceIdentity
import com.example.smsforwarder.util.SmsRules
import com.example.smsforwarder.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        try {
            ContextCompat.startForegroundService(context, Intent(context, SmsForegroundService::class.java))
        } catch (t: Throwable) {
            Log.e("SmsReceiver", "Failed to start foreground service on SMS receive: ${t.message}", t)
        }
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val body = buildString {
            messages.forEach { append(it.messageBody ?: "") }
        }
        val sender = messages.first().originatingAddress ?: "unknown"
        val timestamp = messages.first().timestampMillis

        val filterRules = SmsFilterRulesStore.load(context)
        val includeKeywords = filterRules.includeCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val excludeKeywords = filterRules.excludeCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val allowedSenders = filterRules.allowedSendersCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }

        // If user hasn't configured allowed sender IDs, fall back to built-in defaults.
        val senderAllowed = if (allowedSenders.isEmpty()) {
            SmsRules.isAllowedSender(sender)
        } else {
            SmsRules.isAllowedSender(sender, allowedSenders)
        }
        if (!senderAllowed) return
        val isEquity = sender.lowercase().contains("equity")
        val isIncoming = if (isEquity) {
            when {
                SmsRules.looksLikeOutgoingEquity(body) -> false
                SmsRules.looksLikeIncomingEquity(body) -> true
                else -> SmsRules.isPaymentMessageWithRules(body, includeKeywords, excludeKeywords)
            }
        } else {
            SmsRules.isPaymentMessageWithRules(body, includeKeywords, excludeKeywords)
        }
        if (!isIncoming) return

        val receivedAtIso = SmsRules.toIsoUtc(timestamp)
        val fingerprint = SmsRules.buildFingerprint(sender, receivedAtIso, body)
        val provider = SmsRules.detectProvider(sender, body)
        val sourceDevice = DeviceIdentity.getOrCreateSourceDevice(context)
        val appContext = context.applicationContext
        val dao = AppDatabase.get(appContext).outboxDao()
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val insertResult = dao.insert(
                    SmsOutboxEntity(
                        fingerprint = fingerprint,
                        provider = provider,
                        sourceDevice = sourceDevice,
                        senderPhone = sender,
                        receivedAt = receivedAtIso,
                        rawMessage = body,
                        status = DeliveryStatus.PENDING
                    )
                )
                if (insertResult != -1L) {
                    WorkScheduler.scheduleForward(appContext, fingerprint)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
