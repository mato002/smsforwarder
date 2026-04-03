package com.example.smsforwarder.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import java.text.DateFormat
import java.util.Date
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.appbar.MaterialToolbar
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import com.example.smsforwarder.R
import com.example.smsforwarder.config.ForwardingConfigStore
import com.example.smsforwarder.config.ForwardingHealthStore
import com.example.smsforwarder.data.AppDatabase
import com.example.smsforwarder.model.DeliveryStatus
import com.example.smsforwarder.model.PayloadDetails
import com.example.smsforwarder.model.SmsPayload
import com.example.smsforwarder.network.ApiFactory
import com.example.smsforwarder.service.SmsForegroundService
import com.example.smsforwarder.util.DeviceIdentity
import com.example.smsforwarder.worker.WorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var txtPermissionStatus: TextView
    private lateinit var txtSourceDevice: TextView
    private lateinit var txtStats: TextView
    private lateinit var txtMonitoringState: TextView
    private lateinit var txtWebhookConfigState: TextView
    private lateinit var txtLastForward: TextView
    private lateinit var txtLastError: TextView
    private lateinit var topAppBar: MaterialToolbar
    // Defaults moved to Settings screen

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        updatePermissionStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        topAppBar = findViewById(R.id.topAppBar)
        topAppBar.apply {
            inflateMenu(R.menu.menu_main)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_settings -> {
                        startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
                        true
                    }
                    R.id.action_outbox -> {
                        startActivity(Intent(this@MainActivity, OutboxActivity::class.java))
                        true
                    }
                    R.id.action_start -> {
                        Toast.makeText(this@MainActivity, "Starting monitoring…", Toast.LENGTH_SHORT).show()
                        startMonitoringSafely()
                        lifecycleScope.launch {
                            delay(300)
                            updateMonitoringUi()
                        }
                        true
                    }
                    R.id.action_stop -> {
                        Toast.makeText(this@MainActivity, "Stopping monitoring…", Toast.LENGTH_SHORT).show()
                        stopService(Intent(this@MainActivity, SmsForegroundService::class.java))
                        lifecycleScope.launch {
                            delay(300)
                            updateMonitoringUi()
                        }
                        true
                    }
                    else -> false
                }
            }
        }

        txtPermissionStatus = findViewById(R.id.txtPermissionStatus)
        txtSourceDevice = findViewById(R.id.txtSourceDevice)
        txtStats = findViewById(R.id.txtStats)
        txtMonitoringState = findViewById(R.id.txtMonitoringState)
        txtWebhookConfigState = findViewById(R.id.txtWebhookConfigState)
        txtLastForward = findViewById(R.id.txtLastForward)
        txtLastError = findViewById(R.id.txtLastError)
        // Defaults controls removed from main

        findViewById<Button>(R.id.btnRequestPermissions).setOnClickListener {
            Toast.makeText(this, "Requesting permissions…", Toast.LENGTH_SHORT).show()
            Log.d(TAG, "btnRequestPermissions clicked")
            requestNeededPermissions()
        }
        findViewById<Button>(R.id.btnStartMonitoring).setOnClickListener {
            Toast.makeText(this, "Starting monitoring…", Toast.LENGTH_SHORT).show()
            Log.d(TAG, "btnStartMonitoring clicked")
            startMonitoringSafely()
            lifecycleScope.launch {
                delay(300)
                updateMonitoringUi()
            }
        }
        findViewById<Button>(R.id.btnStopMonitoring).setOnClickListener {
            Toast.makeText(this, "Stopping monitoring…", Toast.LENGTH_SHORT).show()
            Log.d(TAG, "btnStopMonitoring clicked")
            stopService(Intent(this, SmsForegroundService::class.java))
            lifecycleScope.launch {
                delay(300)
                updateMonitoringUi()
            }
        }
        findViewById<Button>(R.id.btnRefreshStats).setOnClickListener {
            Toast.makeText(this, "Refreshing stats…", Toast.LENGTH_SHORT).show()
            Log.d(TAG, "btnRefreshStats clicked")
            refreshStats()
            updatePermissionStatus()
        }
        findViewById<Button>(R.id.btnRetryPendingNow).setOnClickListener {
            retryPendingNow()
        }
        findViewById<Button>(R.id.btnTestWebhook).setOnClickListener {
            testWebhook()
        }
        findViewById<Button>(R.id.btnOpenOutbox).setOnClickListener {
            Toast.makeText(this, "Opening outbox…", Toast.LENGTH_SHORT).show()
            Log.d(TAG, "btnOpenOutbox clicked")
            startActivity(Intent(this, OutboxActivity::class.java))
        }
        findViewById<Button>(R.id.btnOpenFailedQueue).setOnClickListener {
            Toast.makeText(this, "Opening failed queue…", Toast.LENGTH_SHORT).show()
            Log.d(TAG, "btnOpenFailedQueue clicked")
            startActivity(Intent(this, FailedQueueActivity::class.java))
        }
        // Defaults actions handled in Settings screen

        // Do not show identifiers/secrets on the home screen
        txtSourceDevice.text = getString(R.string.source_device_masked)

        updatePermissionStatus()
        refreshStats()
        // Defaults loaded/managed in Settings screen
        updateMonitoringUi()
        refreshForwardingHealth()
    }

    override fun onResume() {
        super.onResume()
        updateMonitoringUi()
        refreshForwardingHealth()
    }

    private fun updateMonitoringUi() {
        val running = SmsForegroundService.isRunning
        txtMonitoringState.text = if (running) getString(R.string.monitoring_on) else getString(R.string.monitoring_off)

        val startBtn = findViewById<Button>(R.id.btnStartMonitoring)
        val stopBtn = findViewById<Button>(R.id.btnStopMonitoring)
        startBtn.isEnabled = !running
        stopBtn.isEnabled = running

        topAppBar.menu.findItem(R.id.action_start)?.isEnabled = !running
        topAppBar.menu.findItem(R.id.action_stop)?.isEnabled = running
    }

    private fun refreshForwardingHealth() {
        val config = ForwardingConfigStore.load(this)
        val configured = config.baseUrl.isNotBlank() && config.headerName.isNotBlank() && config.headerValue.isNotBlank()
        txtWebhookConfigState.text = getString(if (configured) R.string.webhook_configured else R.string.webhook_not_configured)

        val lastSuccess = ForwardingHealthStore.lastSuccessAt(this)
        txtLastForward.text = if (lastSuccess > 0) {
            val formatted = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(lastSuccess))
            getString(R.string.last_forward_value, formatted)
        } else {
            getString(R.string.last_forward_none)
        }

        val err = ForwardingHealthStore.lastError(this)
        txtLastError.text = if (err.isNotBlank()) getString(R.string.last_error_value, err) else getString(R.string.last_error_none)
    }

    private fun requestNeededPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    private fun updatePermissionStatus() {
        val smsGranted = hasPermission(Manifest.permission.RECEIVE_SMS)
        val readGranted = hasPermission(Manifest.permission.READ_SMS)
        val notifGranted = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            true
        } else {
            hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        }

        val grantedText = getString(R.string.permission_granted)
        val deniedText = getString(R.string.permission_denied)
        val status = getString(
            R.string.permission_compact_value,
            if (smsGranted) grantedText else deniedText,
            if (readGranted) grantedText else deniedText,
            if (notifGranted) grantedText else deniedText
        )
        txtPermissionStatus.text = getString(R.string.permission_status_value, status)
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun startMonitoringSafely() {
        try {
            ContextCompat.startForegroundService(this, Intent(this, SmsForegroundService::class.java))
        } catch (e: SecurityException) {
            val message = "Cannot start monitoring: ${e.message ?: "permission denied"}"
            Log.e(TAG, message, e)
            ForwardingHealthStore.recordError(applicationContext, message)
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        } catch (e: IllegalStateException) {
            val message = "Cannot start monitoring now: ${e.message ?: "background start restricted"}"
            Log.e(TAG, message, e)
            ForwardingHealthStore.recordError(applicationContext, message)
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        } catch (t: Throwable) {
            val message = "Start monitoring failed: ${t.message ?: "unknown error"}"
            Log.e(TAG, message, t)
            ForwardingHealthStore.recordError(applicationContext, message)
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun refreshStats() {
        lifecycleScope.launch {
            val stats = withContext(Dispatchers.IO) {
                val dao = AppDatabase.get(applicationContext).outboxDao()
                val pending = dao.countByStatus(DeliveryStatus.PENDING)
                val retrying = dao.countByStatus(DeliveryStatus.RETRYING)
                val sent = dao.countByStatus(DeliveryStatus.SENT)
                val failed = dao.countByStatus(DeliveryStatus.FAILED_PERMANENT)
                OutboxStats(pending, retrying, sent, failed)
            }
            txtStats.text = getString(
                R.string.stats_value,
                stats.pending,
                stats.retrying,
                stats.sent,
                stats.failedPermanent
            )
        }
    }

    private fun retryPendingNow() {
        lifecycleScope.launch {
            val count = withContext(Dispatchers.IO) {
                val dao = AppDatabase.get(applicationContext).outboxDao()
                val fingerprints = dao.listFingerprintsByStatus(DeliveryStatus.PENDING, 500)
                fingerprints.forEach { fingerprint ->
                    WorkScheduler.forceRescheduleForward(applicationContext, fingerprint)
                }
                fingerprints.size
            }
            Toast.makeText(this@MainActivity, "Requeued $count pending item(s)", Toast.LENGTH_SHORT).show()
            refreshStats()
        }
    }

    private fun testWebhook() {
        lifecycleScope.launch {
            val message = withContext(Dispatchers.IO) {
                try {
                    val config = ForwardingConfigStore.load(applicationContext)
                    if (config.baseUrl.isBlank() || config.headerName.isBlank() || config.headerValue.isBlank()) {
                        return@withContext getString(R.string.webhook_test_fail, "missing endpoint/header config")
                    }

                    val payload = SmsPayload(
                        provider = "mpesa",
                        sourceDevice = "sms-forwarder-test",
                        providerTxnCode = "TESTTXN1234",
                        payerPhone = "254700000000",
                        amount = 1.0,
                        paidAt = java.time.Instant.now().toString(),
                        senderPhone = "MPESA",
                        receivedAt = java.time.Instant.now().toString(),
                        rawMessage = "TEST webhook message",
                        payload = PayloadDetails(
                            accountNumber = "TEST-ACC",
                            reference = "TEST-REF"
                        )
                    )

                    val headers = mapOf(
                        config.headerName to config.headerValue,
                        "X-Idempotency-Key" to "test-${System.currentTimeMillis()}"
                    )

                    val response = ApiFactory.create(config.baseUrl).forwardSms(
                        url = config.baseUrl,
                        headers = headers,
                        payload = payload
                    )
                    if (response.isSuccessful) {
                        ForwardingHealthStore.recordSuccess(applicationContext)
                        getString(R.string.webhook_test_ok)
                    } else {
                        val errorBody = runCatching { response.errorBody()?.string().orEmpty() }.getOrDefault("")
                        val details = errorBody.take(140).ifBlank { "no response body" }
                        val msg = "HTTP ${response.code()} at ${config.baseUrl} ($details)"
                        ForwardingHealthStore.recordError(applicationContext, msg)
                        getString(R.string.webhook_test_fail, msg)
                    }
                } catch (e: Exception) {
                    ForwardingHealthStore.recordError(applicationContext, e.message ?: "unknown")
                    getString(R.string.webhook_test_fail, e.message ?: "unknown")
                }
            }
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
            refreshForwardingHealth()
        }
    }

    // Defaults logic moved to SettingsActivity

    private data class OutboxStats(
        val pending: Int,
        val retrying: Int,
        val sent: Int,
        val failedPermanent: Int
    )

    companion object {
        private const val TAG = "MainActivity"
        const val GLOBAL_PREFS = "sms_forwarder_global_prefs"
        const val KEY_DEFAULT_PAGE_SIZE = "default_page_size"
        const val KEY_DEFAULT_AUTO_REFRESH = "default_auto_refresh"
        const val KEY_DEFAULT_ANNOUNCEMENTS = "default_freshness_announcements"
        const val RECOMMENDED_PAGE_SIZE = 20
        const val RECOMMENDED_AUTO_REFRESH = false
        const val RECOMMENDED_ANNOUNCEMENTS = true
    }
}
