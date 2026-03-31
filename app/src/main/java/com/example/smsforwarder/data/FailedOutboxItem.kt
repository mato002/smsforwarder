package com.example.smsforwarder.data

import androidx.room.ColumnInfo

data class FailedOutboxItem(
    @ColumnInfo(name = "id")
    val id: Long,
    @ColumnInfo(name = "fingerprint")
    val fingerprint: String,
    @ColumnInfo(name = "sender_phone")
    val senderPhone: String,
    @ColumnInfo(name = "received_at")
    val receivedAt: String,
    @ColumnInfo(name = "raw_message")
    val rawMessage: String,
    @ColumnInfo(name = "attempt_count")
    val attemptCount: Int,
    @ColumnInfo(name = "last_error")
    val lastError: String?
)
