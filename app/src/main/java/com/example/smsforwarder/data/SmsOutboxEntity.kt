package com.example.smsforwarder.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.smsforwarder.model.DeliveryStatus
import com.example.smsforwarder.model.Provider

@Entity(
    tableName = "sms_outbox",
    indices = [Index(value = ["fingerprint"], unique = true)]
)
data class SmsOutboxEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "fingerprint")
    val fingerprint: String,
    @ColumnInfo(name = "provider")
    val provider: Provider,
    @ColumnInfo(name = "source_device")
    val sourceDevice: String,
    @ColumnInfo(name = "sender_phone")
    val senderPhone: String,
    @ColumnInfo(name = "received_at")
    val receivedAt: String,
    @ColumnInfo(name = "raw_message")
    val rawMessage: String,
    @ColumnInfo(name = "status")
    val status: DeliveryStatus,
    @ColumnInfo(name = "attempt_count")
    val attemptCount: Int = 0,
    @ColumnInfo(name = "last_error")
    val lastError: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "sent_at")
    val sentAt: Long? = null
)
