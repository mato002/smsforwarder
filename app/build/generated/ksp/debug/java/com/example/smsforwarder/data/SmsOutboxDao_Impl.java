package com.example.smsforwarder.data;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.example.smsforwarder.data.model.OutboxListItem;
import com.example.smsforwarder.model.DeliveryStatus;
import com.example.smsforwarder.model.Provider;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class SmsOutboxDao_Impl implements SmsOutboxDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<SmsOutboxEntity> __insertionAdapterOfSmsOutboxEntity;

  private final Converters __converters = new Converters();

  private final SharedSQLiteStatement __preparedStmtOfUpdateStatus;

  private final SharedSQLiteStatement __preparedStmtOfMarkRetry;

  private final SharedSQLiteStatement __preparedStmtOfMarkSent;

  private final SharedSQLiteStatement __preparedStmtOfMarkSentById;

  private final SharedSQLiteStatement __preparedStmtOfMarkPermanentFailure;

  private final SharedSQLiteStatement __preparedStmtOfMarkRetryById;

  private final SharedSQLiteStatement __preparedStmtOfMarkPermanentFailureById;

  private final SharedSQLiteStatement __preparedStmtOfResetToPending;

  private final SharedSQLiteStatement __preparedStmtOfDeleteByFingerprint;

  public SmsOutboxDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfSmsOutboxEntity = new EntityInsertionAdapter<SmsOutboxEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR IGNORE INTO `sms_outbox` (`id`,`fingerprint`,`provider`,`source_device`,`sender_phone`,`received_at`,`raw_message`,`status`,`attempt_count`,`last_error`,`created_at`,`updated_at`,`sent_at`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SmsOutboxEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getFingerprint());
        final String _tmp = __converters.providerToString(entity.getProvider());
        statement.bindString(3, _tmp);
        statement.bindString(4, entity.getSourceDevice());
        statement.bindString(5, entity.getSenderPhone());
        statement.bindString(6, entity.getReceivedAt());
        statement.bindString(7, entity.getRawMessage());
        final String _tmp_1 = __converters.statusToString(entity.getStatus());
        statement.bindString(8, _tmp_1);
        statement.bindLong(9, entity.getAttemptCount());
        if (entity.getLastError() == null) {
          statement.bindNull(10);
        } else {
          statement.bindString(10, entity.getLastError());
        }
        statement.bindLong(11, entity.getCreatedAt());
        statement.bindLong(12, entity.getUpdatedAt());
        if (entity.getSentAt() == null) {
          statement.bindNull(13);
        } else {
          statement.bindLong(13, entity.getSentAt());
        }
      }
    };
    this.__preparedStmtOfUpdateStatus = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sms_outbox SET status = ?, updated_at = ? WHERE fingerprint = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkRetry = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sms_outbox SET status = ?, attempt_count = ?, last_error = ?, updated_at = ? WHERE fingerprint = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkSent = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sms_outbox SET status = ?, sent_at = ?, updated_at = ? WHERE fingerprint = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkSentById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sms_outbox SET status = ?, sent_at = ?, updated_at = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkPermanentFailure = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sms_outbox SET status = ?, last_error = ?, updated_at = ? WHERE fingerprint = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkRetryById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sms_outbox SET status = ?, attempt_count = ?, last_error = ?, updated_at = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkPermanentFailureById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sms_outbox SET status = ?, last_error = ?, updated_at = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfResetToPending = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sms_outbox SET status = ?, last_error = NULL, updated_at = ? WHERE fingerprint = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteByFingerprint = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM sms_outbox WHERE fingerprint = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final SmsOutboxEntity entity, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfSmsOutboxEntity.insertAndReturnId(entity);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateStatus(final String fingerprint, final DeliveryStatus status,
      final long updatedAt, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateStatus.acquire();
        int _argIndex = 1;
        final String _tmp = __converters.statusToString(status);
        _stmt.bindString(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 3;
        _stmt.bindString(_argIndex, fingerprint);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfUpdateStatus.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markRetry(final String fingerprint, final DeliveryStatus status,
      final int attemptCount, final String lastError, final long updatedAt,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkRetry.acquire();
        int _argIndex = 1;
        final String _tmp = __converters.statusToString(status);
        _stmt.bindString(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, attemptCount);
        _argIndex = 3;
        _stmt.bindString(_argIndex, lastError);
        _argIndex = 4;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 5;
        _stmt.bindString(_argIndex, fingerprint);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkRetry.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markSent(final String fingerprint, final DeliveryStatus status, final long sentAt,
      final long updatedAt, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkSent.acquire();
        int _argIndex = 1;
        final String _tmp = __converters.statusToString(status);
        _stmt.bindString(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, sentAt);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 4;
        _stmt.bindString(_argIndex, fingerprint);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkSent.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markSentById(final long id, final DeliveryStatus status, final long sentAt,
      final long updatedAt, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkSentById.acquire();
        int _argIndex = 1;
        final String _tmp = __converters.statusToString(status);
        _stmt.bindString(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, sentAt);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 4;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkSentById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markPermanentFailure(final String fingerprint, final DeliveryStatus status,
      final String lastError, final long updatedAt, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkPermanentFailure.acquire();
        int _argIndex = 1;
        final String _tmp = __converters.statusToString(status);
        _stmt.bindString(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindString(_argIndex, lastError);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 4;
        _stmt.bindString(_argIndex, fingerprint);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkPermanentFailure.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markRetryById(final long id, final DeliveryStatus status, final int attemptCount,
      final String lastError, final long updatedAt,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkRetryById.acquire();
        int _argIndex = 1;
        final String _tmp = __converters.statusToString(status);
        _stmt.bindString(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, attemptCount);
        _argIndex = 3;
        _stmt.bindString(_argIndex, lastError);
        _argIndex = 4;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 5;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkRetryById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markPermanentFailureById(final long id, final DeliveryStatus status,
      final String lastError, final long updatedAt,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkPermanentFailureById.acquire();
        int _argIndex = 1;
        final String _tmp = __converters.statusToString(status);
        _stmt.bindString(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindString(_argIndex, lastError);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 4;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkPermanentFailureById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object resetToPending(final String fingerprint, final DeliveryStatus newStatus,
      final long updatedAt, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfResetToPending.acquire();
        int _argIndex = 1;
        final String _tmp = __converters.statusToString(newStatus);
        _stmt.bindString(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 3;
        _stmt.bindString(_argIndex, fingerprint);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfResetToPending.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteByFingerprint(final String fingerprint,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteByFingerprint.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, fingerprint);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteByFingerprint.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object getByFingerprint(final String fingerprint,
      final Continuation<? super SmsOutboxEntity> $completion) {
    final String _sql = "SELECT * FROM sms_outbox WHERE fingerprint = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, fingerprint);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<SmsOutboxEntity>() {
      @Override
      @Nullable
      public SmsOutboxEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfFingerprint = CursorUtil.getColumnIndexOrThrow(_cursor, "fingerprint");
          final int _cursorIndexOfProvider = CursorUtil.getColumnIndexOrThrow(_cursor, "provider");
          final int _cursorIndexOfSourceDevice = CursorUtil.getColumnIndexOrThrow(_cursor, "source_device");
          final int _cursorIndexOfSenderPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "sender_phone");
          final int _cursorIndexOfReceivedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "received_at");
          final int _cursorIndexOfRawMessage = CursorUtil.getColumnIndexOrThrow(_cursor, "raw_message");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfAttemptCount = CursorUtil.getColumnIndexOrThrow(_cursor, "attempt_count");
          final int _cursorIndexOfLastError = CursorUtil.getColumnIndexOrThrow(_cursor, "last_error");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "created_at");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updated_at");
          final int _cursorIndexOfSentAt = CursorUtil.getColumnIndexOrThrow(_cursor, "sent_at");
          final SmsOutboxEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpFingerprint;
            _tmpFingerprint = _cursor.getString(_cursorIndexOfFingerprint);
            final Provider _tmpProvider;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfProvider);
            _tmpProvider = __converters.providerFromString(_tmp);
            final String _tmpSourceDevice;
            _tmpSourceDevice = _cursor.getString(_cursorIndexOfSourceDevice);
            final String _tmpSenderPhone;
            _tmpSenderPhone = _cursor.getString(_cursorIndexOfSenderPhone);
            final String _tmpReceivedAt;
            _tmpReceivedAt = _cursor.getString(_cursorIndexOfReceivedAt);
            final String _tmpRawMessage;
            _tmpRawMessage = _cursor.getString(_cursorIndexOfRawMessage);
            final DeliveryStatus _tmpStatus;
            final String _tmp_1;
            _tmp_1 = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.statusFromString(_tmp_1);
            final int _tmpAttemptCount;
            _tmpAttemptCount = _cursor.getInt(_cursorIndexOfAttemptCount);
            final String _tmpLastError;
            if (_cursor.isNull(_cursorIndexOfLastError)) {
              _tmpLastError = null;
            } else {
              _tmpLastError = _cursor.getString(_cursorIndexOfLastError);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final Long _tmpSentAt;
            if (_cursor.isNull(_cursorIndexOfSentAt)) {
              _tmpSentAt = null;
            } else {
              _tmpSentAt = _cursor.getLong(_cursorIndexOfSentAt);
            }
            _result = new SmsOutboxEntity(_tmpId,_tmpFingerprint,_tmpProvider,_tmpSourceDevice,_tmpSenderPhone,_tmpReceivedAt,_tmpRawMessage,_tmpStatus,_tmpAttemptCount,_tmpLastError,_tmpCreatedAt,_tmpUpdatedAt,_tmpSentAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object countByStatus(final DeliveryStatus status,
      final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM sms_outbox WHERE status = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    final String _tmp = __converters.statusToString(status);
    _statement.bindString(_argIndex, _tmp);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(0);
            _result = _tmp_1;
          } else {
            _result = 0;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object listFingerprintsByStatus(final DeliveryStatus status, final int limit,
      final Continuation<? super List<String>> $completion) {
    final String _sql = "SELECT fingerprint FROM sms_outbox WHERE status = ? ORDER BY updated_at DESC LIMIT ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    final String _tmp = __converters.statusToString(status);
    _statement.bindString(_argIndex, _tmp);
    _argIndex = 2;
    _statement.bindLong(_argIndex, limit);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<String>>() {
      @Override
      @NonNull
      public List<String> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final List<String> _result = new ArrayList<String>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final String _item;
            _item = _cursor.getString(0);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object listFailed(final DeliveryStatus status, final int limit,
      final Continuation<? super List<FailedOutboxItem>> $completion) {
    final String _sql = "SELECT id, fingerprint, sender_phone, received_at, raw_message, attempt_count, last_error FROM sms_outbox WHERE status = ? ORDER BY updated_at DESC LIMIT ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    final String _tmp = __converters.statusToString(status);
    _statement.bindString(_argIndex, _tmp);
    _argIndex = 2;
    _statement.bindLong(_argIndex, limit);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<FailedOutboxItem>>() {
      @Override
      @NonNull
      public List<FailedOutboxItem> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = 0;
          final int _cursorIndexOfFingerprint = 1;
          final int _cursorIndexOfSenderPhone = 2;
          final int _cursorIndexOfReceivedAt = 3;
          final int _cursorIndexOfRawMessage = 4;
          final int _cursorIndexOfAttemptCount = 5;
          final int _cursorIndexOfLastError = 6;
          final List<FailedOutboxItem> _result = new ArrayList<FailedOutboxItem>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FailedOutboxItem _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpFingerprint;
            _tmpFingerprint = _cursor.getString(_cursorIndexOfFingerprint);
            final String _tmpSenderPhone;
            _tmpSenderPhone = _cursor.getString(_cursorIndexOfSenderPhone);
            final String _tmpReceivedAt;
            _tmpReceivedAt = _cursor.getString(_cursorIndexOfReceivedAt);
            final String _tmpRawMessage;
            _tmpRawMessage = _cursor.getString(_cursorIndexOfRawMessage);
            final int _tmpAttemptCount;
            _tmpAttemptCount = _cursor.getInt(_cursorIndexOfAttemptCount);
            final String _tmpLastError;
            if (_cursor.isNull(_cursorIndexOfLastError)) {
              _tmpLastError = null;
            } else {
              _tmpLastError = _cursor.getString(_cursorIndexOfLastError);
            }
            _item = new FailedOutboxItem(_tmpId,_tmpFingerprint,_tmpSenderPhone,_tmpReceivedAt,_tmpRawMessage,_tmpAttemptCount,_tmpLastError);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object listOutboxAll(final int limit,
      final Continuation<? super List<OutboxListItem>> $completion) {
    final String _sql = "SELECT id, fingerprint, sender_phone, received_at, raw_message, status, attempt_count, last_error FROM sms_outbox ORDER BY updated_at DESC LIMIT ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, limit);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<OutboxListItem>>() {
      @Override
      @NonNull
      public List<OutboxListItem> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = 0;
          final int _cursorIndexOfFingerprint = 1;
          final int _cursorIndexOfSenderPhone = 2;
          final int _cursorIndexOfReceivedAt = 3;
          final int _cursorIndexOfRawMessage = 4;
          final int _cursorIndexOfStatus = 5;
          final int _cursorIndexOfAttemptCount = 6;
          final int _cursorIndexOfLastError = 7;
          final List<OutboxListItem> _result = new ArrayList<OutboxListItem>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final OutboxListItem _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpFingerprint;
            _tmpFingerprint = _cursor.getString(_cursorIndexOfFingerprint);
            final String _tmpSenderPhone;
            _tmpSenderPhone = _cursor.getString(_cursorIndexOfSenderPhone);
            final String _tmpReceivedAt;
            _tmpReceivedAt = _cursor.getString(_cursorIndexOfReceivedAt);
            final String _tmpRawMessage;
            _tmpRawMessage = _cursor.getString(_cursorIndexOfRawMessage);
            final DeliveryStatus _tmpStatus;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.statusFromString(_tmp);
            final int _tmpAttemptCount;
            _tmpAttemptCount = _cursor.getInt(_cursorIndexOfAttemptCount);
            final String _tmpLastError;
            if (_cursor.isNull(_cursorIndexOfLastError)) {
              _tmpLastError = null;
            } else {
              _tmpLastError = _cursor.getString(_cursorIndexOfLastError);
            }
            _item = new OutboxListItem(_tmpId,_tmpFingerprint,_tmpSenderPhone,_tmpReceivedAt,_tmpRawMessage,_tmpStatus,_tmpAttemptCount,_tmpLastError);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object listOutboxByStatus(final DeliveryStatus status, final int limit,
      final Continuation<? super List<OutboxListItem>> $completion) {
    final String _sql = "SELECT id, fingerprint, sender_phone, received_at, raw_message, status, attempt_count, last_error FROM sms_outbox WHERE status = ? ORDER BY updated_at DESC LIMIT ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    final String _tmp = __converters.statusToString(status);
    _statement.bindString(_argIndex, _tmp);
    _argIndex = 2;
    _statement.bindLong(_argIndex, limit);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<OutboxListItem>>() {
      @Override
      @NonNull
      public List<OutboxListItem> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = 0;
          final int _cursorIndexOfFingerprint = 1;
          final int _cursorIndexOfSenderPhone = 2;
          final int _cursorIndexOfReceivedAt = 3;
          final int _cursorIndexOfRawMessage = 4;
          final int _cursorIndexOfStatus = 5;
          final int _cursorIndexOfAttemptCount = 6;
          final int _cursorIndexOfLastError = 7;
          final List<OutboxListItem> _result = new ArrayList<OutboxListItem>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final OutboxListItem _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpFingerprint;
            _tmpFingerprint = _cursor.getString(_cursorIndexOfFingerprint);
            final String _tmpSenderPhone;
            _tmpSenderPhone = _cursor.getString(_cursorIndexOfSenderPhone);
            final String _tmpReceivedAt;
            _tmpReceivedAt = _cursor.getString(_cursorIndexOfReceivedAt);
            final String _tmpRawMessage;
            _tmpRawMessage = _cursor.getString(_cursorIndexOfRawMessage);
            final DeliveryStatus _tmpStatus;
            final String _tmp_1;
            _tmp_1 = _cursor.getString(_cursorIndexOfStatus);
            _tmpStatus = __converters.statusFromString(_tmp_1);
            final int _tmpAttemptCount;
            _tmpAttemptCount = _cursor.getInt(_cursorIndexOfAttemptCount);
            final String _tmpLastError;
            if (_cursor.isNull(_cursorIndexOfLastError)) {
              _tmpLastError = null;
            } else {
              _tmpLastError = _cursor.getString(_cursorIndexOfLastError);
            }
            _item = new OutboxListItem(_tmpId,_tmpFingerprint,_tmpSenderPhone,_tmpReceivedAt,_tmpRawMessage,_tmpStatus,_tmpAttemptCount,_tmpLastError);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
