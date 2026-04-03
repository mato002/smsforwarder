package com.example.smsforwarder.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.smsforwarder.config.ForwardingHealthStore
import com.example.smsforwarder.config.ForwardingConfigStore
import com.example.smsforwarder.data.AppDatabase
import com.example.smsforwarder.model.DeliveryStatus
import com.example.smsforwarder.model.PayloadDetails
import com.example.smsforwarder.model.SmsPayload
import com.example.smsforwarder.network.ApiFactory
import com.example.smsforwarder.util.SmsRules
import java.io.IOException

class ForwardWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val fingerprint = inputData.getString(KEY_FINGERPRINT) ?: return Result.failure()
        val dao = AppDatabase.get(applicationContext).outboxDao()
        val record = dao.getByFingerprint(fingerprint) ?: return Result.success()
        val parsed = SmsRules.extractMpesaDetails(
            rawMessage = record.rawMessage,
            fallbackSender = record.senderPhone,
            fallbackReceivedAtIso = record.receivedAt
        )
        val payload = SmsPayload(
            provider = record.provider.name.lowercase(),
            sourceDevice = record.sourceDevice,
            providerTxnCode = parsed.providerTxnCode,
            payerPhone = parsed.payerPhone,
            amount = parsed.amount,
            paidAt = parsed.paidAt,
            senderPhone = record.senderPhone,
            receivedAt = record.receivedAt,
            rawMessage = record.rawMessage,
            payload = PayloadDetails(
                accountNumber = parsed.accountNumber,
                reference = parsed.reference
            )
        )

        return try {
            val config = ForwardingConfigStore.load(applicationContext)
            if (config.baseUrl.isBlank() || config.headerName.isBlank() || config.headerValue.isBlank()) {
                dao.markPermanentFailure(
                    fingerprint = fingerprint,
                    status = DeliveryStatus.FAILED_PERMANENT,
                    lastError = "Forwarding config missing: endpoint/header",
                    updatedAt = System.currentTimeMillis()
                )
                ForwardingHealthStore.recordError(applicationContext, "Forwarding config missing: endpoint/header")
                return Result.failure()
            }

            val idempotencyKey = parsed.providerTxnCode
                ?.trim()
                ?.uppercase()
                ?.takeIf { it.isNotBlank() }
                ?.let { "txn-$it" }
                ?: fingerprint

            val headers = mapOf(
                config.headerName to config.headerValue,
                "X-Idempotency-Key" to idempotencyKey
            )

            val response = ApiFactory.create(config.baseUrl).forwardSms(
                url = config.baseUrl,
                headers = headers,
                payload = payload
            )

            when {
                response.isSuccessful -> {
                    dao.markSentById(
                        id = record.id,
                        status = DeliveryStatus.SENT,
                        sentAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                    ForwardingHealthStore.recordSuccess(applicationContext)
                    Result.success()
                }

                response.code() == 429 || response.code() in 500..599 -> {
                    val rawBody = try { response.errorBody()?.string().orEmpty() } catch (_: Throwable) { "" }
                    val snippet = rawBody.replace("\\s+".toRegex(), " ").take(160).ifBlank { "no body" }
                    dao.markRetryById(
                        id = record.id,
                        status = DeliveryStatus.RETRYING,
                        attemptCount = record.attemptCount + 1,
                        lastError = "Retryable HTTP ${response.code()} ($snippet)",
                        updatedAt = System.currentTimeMillis()
                    )
                    ForwardingHealthStore.recordError(applicationContext, "Retryable HTTP ${response.code()} ($snippet)")
                    Result.retry()
                }

                else -> {
                    val rawBody = try { response.errorBody()?.string().orEmpty() } catch (_: Throwable) { "" }
                    val snippet = rawBody.replace("\\s+".toRegex(), " ").take(160).ifBlank { "no body" }
                    dao.markPermanentFailureById(
                        id = record.id,
                        status = DeliveryStatus.FAILED_PERMANENT,
                        lastError = "Permanent HTTP ${response.code()} ($snippet)",
                        updatedAt = System.currentTimeMillis()
                    )
                    ForwardingHealthStore.recordError(applicationContext, "Permanent HTTP ${response.code()} ($snippet)")
                    Result.failure()
                }
            }
        } catch (exception: IOException) {
            dao.markRetryById(
                id = record.id,
                status = DeliveryStatus.RETRYING,
                attemptCount = record.attemptCount + 1,
                lastError = exception.message ?: "Network exception",
                updatedAt = System.currentTimeMillis()
            )
            ForwardingHealthStore.recordError(applicationContext, exception.message ?: "Network exception")
            Result.retry()
        }
    }

    companion object {
        const val KEY_FINGERPRINT = "fingerprint"
    }
}
