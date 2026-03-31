package com.example.smsforwarder.data.model

import androidx.room.ColumnInfo
import com.example.smsforwarder.model.DeliveryStatus

data class OutboxListItem(
	val id: Long,
	val fingerprint: String,
	@ColumnInfo(name = "sender_phone")
	val senderPhone: String,
	@ColumnInfo(name = "received_at")
	val receivedAt: String,
	@ColumnInfo(name = "raw_message")
	val rawMessage: String,
	val status: DeliveryStatus,
	@ColumnInfo(name = "attempt_count")
	val attemptCount: Int,
	@ColumnInfo(name = "last_error")
	val lastError: String?
)
