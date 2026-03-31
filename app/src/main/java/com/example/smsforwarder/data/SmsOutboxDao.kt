package com.example.smsforwarder.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.smsforwarder.model.DeliveryStatus
import com.example.smsforwarder.data.model.OutboxListItem

@Dao
interface SmsOutboxDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: SmsOutboxEntity): Long

    @Query("SELECT * FROM sms_outbox WHERE fingerprint = :fingerprint LIMIT 1")
    suspend fun getByFingerprint(fingerprint: String): SmsOutboxEntity?

    @Query("UPDATE sms_outbox SET status = :status, updated_at = :updatedAt WHERE fingerprint = :fingerprint")
    suspend fun updateStatus(fingerprint: String, status: DeliveryStatus, updatedAt: Long)

    @Query(
        "UPDATE sms_outbox SET status = :status, attempt_count = :attemptCount, last_error = :lastError, updated_at = :updatedAt WHERE fingerprint = :fingerprint"
    )
    suspend fun markRetry(
        fingerprint: String,
        status: DeliveryStatus,
        attemptCount: Int,
        lastError: String,
        updatedAt: Long
    )

    @Query(
        "UPDATE sms_outbox SET status = :status, sent_at = :sentAt, updated_at = :updatedAt WHERE fingerprint = :fingerprint"
    )
    suspend fun markSent(
        fingerprint: String,
        status: DeliveryStatus,
        sentAt: Long,
        updatedAt: Long
    )

    @Query(
        "UPDATE sms_outbox SET status = :status, sent_at = :sentAt, updated_at = :updatedAt WHERE id = :id"
    )
    suspend fun markSentById(
        id: Long,
        status: DeliveryStatus,
        sentAt: Long,
        updatedAt: Long
    ): Int

    @Query(
        "UPDATE sms_outbox SET status = :status, last_error = :lastError, updated_at = :updatedAt WHERE fingerprint = :fingerprint"
    )
    suspend fun markPermanentFailure(
        fingerprint: String,
        status: DeliveryStatus,
        lastError: String,
        updatedAt: Long
    )

    @Query(
        "UPDATE sms_outbox SET status = :status, attempt_count = :attemptCount, last_error = :lastError, updated_at = :updatedAt WHERE id = :id"
    )
    suspend fun markRetryById(
        id: Long,
        status: DeliveryStatus,
        attemptCount: Int,
        lastError: String,
        updatedAt: Long
    ): Int

    @Query(
        "UPDATE sms_outbox SET status = :status, last_error = :lastError, updated_at = :updatedAt WHERE id = :id"
    )
    suspend fun markPermanentFailureById(
        id: Long,
        status: DeliveryStatus,
        lastError: String,
        updatedAt: Long
    ): Int

    @Query("SELECT COUNT(*) FROM sms_outbox WHERE status = :status")
    suspend fun countByStatus(status: DeliveryStatus): Int

    @Query("SELECT fingerprint FROM sms_outbox WHERE status = :status ORDER BY updated_at DESC LIMIT :limit")
    suspend fun listFingerprintsByStatus(status: DeliveryStatus, limit: Int = 500): List<String>

    @Query(
        "SELECT id, fingerprint, sender_phone, received_at, raw_message, attempt_count, last_error " +
            "FROM sms_outbox WHERE status = :status ORDER BY updated_at DESC LIMIT :limit"
    )
    suspend fun listFailed(status: DeliveryStatus = DeliveryStatus.FAILED_PERMANENT, limit: Int = 100): List<FailedOutboxItem>

    @Query(
        "SELECT id, fingerprint, sender_phone, received_at, raw_message, status, attempt_count, last_error " +
            "FROM sms_outbox ORDER BY updated_at DESC LIMIT :limit"
    )
    suspend fun listOutboxAll(limit: Int = 200): List<OutboxListItem>

    @Query(
        "SELECT id, fingerprint, sender_phone, received_at, raw_message, status, attempt_count, last_error " +
            "FROM sms_outbox WHERE status = :status ORDER BY updated_at DESC LIMIT :limit"
    )
    suspend fun listOutboxByStatus(status: DeliveryStatus, limit: Int = 200): List<OutboxListItem>
    @Query(
        "UPDATE sms_outbox SET status = :newStatus, last_error = NULL, updated_at = :updatedAt WHERE fingerprint = :fingerprint"
    )
    suspend fun resetToPending(
        fingerprint: String,
        newStatus: DeliveryStatus = DeliveryStatus.PENDING,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM sms_outbox WHERE fingerprint = :fingerprint")
    suspend fun deleteByFingerprint(fingerprint: String): Int
}
