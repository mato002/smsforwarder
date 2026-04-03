package com.example.smsforwarder.util

import com.example.smsforwarder.model.Provider
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object SmsRules {
    private val allowedSenderHints = listOf("mpesa", "equity bank", "equity")

    // Include patterns that strongly indicate an incoming payment confirmation.
    private val includeAnyKeywords = listOf(
        "you have received",
        "confirmed. you have received",
        "confirmed.",
        "received ref.",
        "received via m-pesa ref."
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
        val hasAmountHint = Regex("""\b(?:kes|ksh)\.?\s*[0-9]""").containsMatchIn(normalized)
        val hasInclude = includeKeywords.any { keyword -> keyword.isNotBlank() && normalized.contains(keyword.trim().lowercase(Locale.ROOT)) }
        val hasExclude = excludeKeywords.any { keyword -> keyword.isNotBlank() && normalized.contains(keyword.trim().lowercase(Locale.ROOT)) }
        val hasReceivedSignal = Regex("""\breceived\b""").containsMatchIn(normalized)
        val hasReferenceSignal = Regex("""\bref\.?\s*[a-z0-9]{6,14}\b""").containsMatchIn(normalized)

        // Support provider formats like:
        // "Confirmed. KES. 2,000.00 ... received Ref. UXXXX..."
        val hasStructuredPaymentSignals = hasReceivedSignal && hasReferenceSignal
        val looksLikeOutgoingEquity = looksLikeOutgoingEquity(message)

        return hasAmountHint &&
            (hasInclude || hasStructuredPaymentSignals) &&
            !hasExclude &&
            !looksLikeOutgoingEquity
    }

    /**
     * Equity "money out" (debit/outgoing) patterns we must never forward.
     * Example: "Payment of KES ... to <merchant> ... has been received"
     */
    fun looksLikeOutgoingEquity(message: String): Boolean {
        val normalized = message.lowercase(Locale.ROOT)
        val hasPaymentOfTo = Regex("""(?i)\bpayment of\s+(?:kes|ksh)[^\.]{0,120}\s+to\s+""").containsMatchIn(normalized)
        val hasSentTo = Regex("""(?i)\b(?:sent to|you have sent)\b""").containsMatchIn(normalized)
        val hasPaidTo = Regex("""(?i)\bpaid to\b""").containsMatchIn(normalized)
        val hasTillOrPaybill = Regex("""(?i)\b(?:till\s*no\.?|paybill)\b""").containsMatchIn(normalized)
        val hasHasBeenReceived = Regex("""(?i)\bhas been received\b""").containsMatchIn(normalized)
        // Common outgoing shape: "Payment of KES ... to <merchant> (Till No/Paybill) has been received"
        val equityDebitShape = hasPaymentOfTo && (hasTillOrPaybill || hasHasBeenReceived)
        // Extra safeguard per user rule: if message mentions Till/Paybill AND "has been received", treat as outgoing.
        val tillAndReceived = hasTillOrPaybill && hasHasBeenReceived
        return hasPaymentOfTo || hasSentTo || hasPaidTo || equityDebitShape || tillAndReceived
    }

    /**
     * Equity "money in" (credit/incoming) patterns we want to forward.
     * Examples from user:
     * - "Confirmed. KES. 2,000.00 from <NAME> Phone No. <PHONE> received Ref. <CODE> ..."
     * - "Confirmed. KES. 6,300.00 from <NAME> Phone No. <PHONE> received via M-Pesa Ref. <CODE> ..."
     */
    fun looksLikeIncomingEquity(message: String): Boolean {
        val normalized = message.lowercase(Locale.ROOT)
        if (looksLikeOutgoingEquity(normalized)) return false

        val hasKesAmount = Regex("""(?i)\b(?:kes|ksh)\.?\s*[0-9]""").containsMatchIn(normalized)
        val hasReceived = Regex("""(?i)\breceived\b""").containsMatchIn(normalized)
        val hasRef = Regex("""(?i)\bref\.?\s*[a-z0-9]{6,14}\b""").containsMatchIn(normalized)
        // Keep this tolerant because Equity SMS templates can vary by branch/product.
        // Require amount + received + ref, and at least one origin hint.
        val hasFromClause = Regex("""(?i)\bfrom\s+""").containsMatchIn(normalized)
        val hasPhoneClause = Regex("""(?i)\bphone\s+no\.?\s*[0-9+]{6,}""").containsMatchIn(normalized)
        val hasViaMpesa = Regex("""(?i)\bvia\s+m-?pesa\b""").containsMatchIn(normalized)
        val hasOriginHint = hasFromClause || hasPhoneClause || hasViaMpesa
        return hasKesAmount && hasReceived && hasRef && hasOriginHint
    }

    fun detectProvider(senderPhone: String, message: String): Provider {
        val normalizedSender = senderPhone.lowercase(Locale.ROOT)
        val normalizedBody = message.lowercase(Locale.ROOT)
        return when {
            normalizedSender.contains("equity") -> Provider.EQUITY

            normalizedBody.contains("m-pesa") ||
                normalizedBody.contains("mpesa") ||
                normalizedSender.contains("mpesa") -> Provider.MPESA

            normalizedBody.contains("equity") ||
                normalizedSender.contains("equity") -> Provider.EQUITY

            else -> Provider.UNKNOWN
        }
    }

    fun isAllowedSender(senderId: String, allowedHints: List<String> = allowedSenderHints): Boolean {
        val normalizedSender = senderId.trim().lowercase(Locale.ROOT)
        if (normalizedSender.isBlank()) return false
        return allowedHints.any { hint ->
            val normalizedHint = hint.trim().lowercase(Locale.ROOT)
            normalizedHint.isNotBlank() && normalizedSender.contains(normalizedHint)
        }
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

        val amount = Regex("""(?i)\b(?:Ksh|KES)\.?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)\b""")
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
