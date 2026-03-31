package com.example.smsforwarder.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SmsPayload(
    @Json(name = "provider")
    val provider: String,
    @Json(name = "source_device")
    val sourceDevice: String,
    @Json(name = "provider_txn_code")
    val providerTxnCode: String? = null,
    @Json(name = "payer_phone")
    val payerPhone: String? = null,
    @Json(name = "amount")
    val amount: Double? = null,
    @Json(name = "paid_at")
    val paidAt: String? = null,
    @Json(name = "sender_phone")
    val senderPhone: String,
    @Json(name = "received_at")
    val receivedAt: String,
    @Json(name = "raw_message")
    val rawMessage: String,
    @Json(name = "payload")
    val payload: PayloadDetails? = null
)

@JsonClass(generateAdapter = true)
data class PayloadDetails(
    @Json(name = "account_number")
    val accountNumber: String? = null,
    @Json(name = "reference")
    val reference: String? = null
)
