package com.example.smsforwarder.util

import com.example.smsforwarder.model.Provider
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object SmsRules {
    private val allowedSenderHints = listOf("mpesa", "equity")

    // Include patterns that strongly indicate an incoming payment confirmation.
    private val includeAnyKeywords = listOf(
        "you have received",
        "confirmed. you have received"
    )
    // Exclude patterns for non-incoming events (outgoing, loans, airtime, etc.).
    private val excludeAnyKeywords = listOf(
        "sent to",
        "you have sent",
        "fuliza",
        "airtime",
        "buy goods",
        "withdraw",
        "withdrawn",
        "paid to"
    )
    private val isoFormatter: DateTimeFormatter = DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC)

    fun isPaymentMessage(message: String): Boolean {
        return isPaymentMessageWithRules(
            message = message,
            includeKeywords = includeAnyKeywords,
            excludeKeywords = excludeAnyKeywords
        )
    }

    fun isPaymentMessageWithRules(
        message: String,
        includeKeywords: List<String>,
        excludeKeywords: List<String>
    ): Boolean {
        val normalized = message.lowercase(Locale.ROOT)
        val hasAmountHint = normalized.contains("kes") || normalized.contains("ksh")
        val hasInclude = includeKeywords.any { keyword -> keyword.isNotBlank() && normalized.contains(keyword.trim().lowercase(Locale.ROOT)) }
        val hasExclude = excludeKeywords.any { keyword -> keyword.isNotBlank() && normalized.contains(keyword.trim().lowercase(Locale.ROOT)) }
        return hasAmountHint && hasInclude && !hasExclude
    }

    fun detectProvider(senderPhone: String, message: String): Provider {
        val normalizedSender = senderPhone.lowercase(Locale.ROOT)
        val normalizedBody = message.lowercase(Locale.ROOT)
        return when {
            normalizedBody.contains("m-pesa") ||
                normalizedBody.contains("mpesa") ||
                normalizedSender.contains("mpesa") -> Provider.MPESA

            normalizedBody.contains("equity") ||
                normalizedSender.contains("equity") -> Provider.EQUITY

            else -> Provider.UNKNOWN
        }
    }

    fun isAllowedSender(senderId: String): Boolean {
        val normalizedSender = senderId.trim().lowercase(Locale.ROOT)
        if (normalizedSender.isBlank()) return false
        return allowedSenderHints.any { hint -> normalizedSender.contains(hint) }
    }

    fun toIsoUtc(timestampMillis: Long): String = isoFormatter.format(Instant.ofEpochMilli(timestampMillis))

    fun buildFingerprint(senderPhone: String, receivedAt: String, rawMessage: String): String {
        val normalized = "${senderPhone.trim()}|$receivedAt|${rawMessage.trim().replace("\\s+".toRegex(), " ")}"
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    data class ParsedPaymentDetails(
        val providerTxnCode: String?,
        val payerPhone: String?,
        val amount: Double?,
        val paidAt: String?,
        val accountNumber: String?,
        val reference: String?
    )

    fun extractMpesaDetails(rawMessage: String, fallbackSender: String, fallbackReceivedAtIso: String): ParsedPaymentDetails {
        val msg = rawMessage.replace("\n", " ")

        val txnCode = Regex("""\b([A-Z0-9]{8,12})\b""")
            .find(msg)
            ?.groupValues
            ?.getOrNull(1)

        val amount = Regex("""(?i)\b(?:Ksh|KES)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)\b""")
            .find(msg)
            ?.groupValues
            ?.getOrNull(1)
            ?.replace(",", "")
            ?.toDoubleOrNull()

        val payerPhoneFromText = Regex("""\b(0[17]\d{8}|254[17]\d{8})\b""")
            .find(msg)
            ?.groupValues
            ?.getOrNull(1)

        val accountNo = Regex("""(?i)\b(?:Account(?:\s*No\.?)?|A\/C)\s*[:\-]?\s*([A-Za-z0-9\-\/]+)\b""")
            .find(msg)
            ?.groupValues
            ?.getOrNull(1)

        val reference = Regex("""(?i)\b(?:for|Ref(?:erence)?|Bill|Paybill)\s*[:\-]?\s*([A-Za-z0-9\-\/ ]{3,30})""")
            .find(msg)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()

        // Keep current received_at as canonical timestamp unless specific parsing is added per SMS format.
        val paidAt = fallbackReceivedAtIso

        return ParsedPaymentDetails(
            providerTxnCode = txnCode,
            payerPhone = payerPhoneFromText ?: fallbackSender,
            amount = amount,
            paidAt = paidAt,
            accountNumber = accountNo,
            reference = reference
        )
    }
}
