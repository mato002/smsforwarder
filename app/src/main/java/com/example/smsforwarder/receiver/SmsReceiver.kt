package com.example.smsforwarder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.smsforwarder.data.AppDatabase
import com.example.smsforwarder.data.SmsOutboxEntity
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

        ContextCompat.startForegroundService(context, Intent(context, SmsForegroundService::class.java))
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val body = buildString {
            messages.forEach { append(it.messageBody ?: "") }
        }
        val sender = messages.first().originatingAddress ?: "unknown"
        val timestamp = messages.first().timestampMillis

        if (!SmsRules.isAllowedSender(sender)) return
        if (!SmsRules.isPaymentMessage(body)) return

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
