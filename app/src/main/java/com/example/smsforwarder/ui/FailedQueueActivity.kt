package com.example.smsforwarder.ui

import android.app.AlertDialog
import android.graphics.Color
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.AdapterView
import android.os.Bundle
import android.provider.Telephony
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.smsforwarder.R
import com.example.smsforwarder.config.SmsFilterRulesStore
import com.example.smsforwarder.data.AppDatabase
import com.example.smsforwarder.data.FailedOutboxItem
import com.example.smsforwarder.model.DeliveryStatus
import com.example.smsforwarder.util.DeviceIdentity
import com.example.smsforwarder.util.SmsRules
import com.example.smsforwarder.worker.WorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class FailedQueueActivity : ComponentActivity() {
    private lateinit var txtFailedCount: TextView
    private lateinit var txtLastRefresh: TextView
    private lateinit var txtFreshnessStatus: TextView
    private lateinit var txtEffectiveSettings: TextView
    private lateinit var txtPageIndicator: TextView
    private lateinit var editSearchFailed: EditText
    private lateinit var switchFreshnessAnnouncements: Switch
    private lateinit var spinnerSortOrder: Spinner
    private lateinit var swipeRefreshFailed: SwipeRefreshLayout
    private lateinit var listFailed: ListView
    private val allFailedItems = mutableListOf<FailedOutboxItem>()
    private val filteredFailedItems = mutableListOf<FailedOutboxItem>()
    private val displayedFailedItems = mutableListOf<FailedOutboxItem>()
    private var currentPage = 0
    private var pageSize = 20
    private var autoRefreshEnabled = false
    private var autoRefreshJob: Job? = null
    private var freshnessTickerJob: Job? = null
    private var selectedSortOrder = SortOrder.NEWEST
    private var lastRefreshMillis: Long? = null
    private var previousFreshnessState: FreshnessState? = null
    private var freshnessAnnouncementsEnabled = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_failed_queue)

        txtFailedCount = findViewById(R.id.txtFailedCount)
        txtLastRefresh = findViewById(R.id.txtLastRefresh)
        txtFreshnessStatus = findViewById(R.id.txtFreshnessStatus)
        txtEffectiveSettings = findViewById(R.id.txtEffectiveSettings)
        txtPageIndicator = findViewById(R.id.txtPageIndicator)
        editSearchFailed = findViewById(R.id.editSearchFailed)
        switchFreshnessAnnouncements = findViewById(R.id.switchFreshnessAnnouncements)
        spinnerSortOrder = findViewById(R.id.spinnerSortOrder)
        swipeRefreshFailed = findViewById(R.id.swipeRefreshFailed)
        listFailed = findViewById(R.id.listFailedItems)

        setupSortSpinner()
        restoreUiState()

        findViewById<Button>(R.id.btnRefreshFailed).setOnClickListener { refreshFailedItems() }
        findViewById<Button>(R.id.btnRequeueAll).setOnClickListener { confirmRequeueAll() }
        findViewById<Button>(R.id.btnSyncExistingSms)?.setOnClickListener { syncExistingSms() }
        findViewById<Button>(R.id.btnPrevPage).setOnClickListener {
            if (currentPage > 0) {
                currentPage--
                renderCurrentPage()
            }
        }
        findViewById<Button>(R.id.btnNextPage).setOnClickListener {
            val totalPages = computeTotalPages()
            if (currentPage < totalPages - 1) {
                currentPage++
                renderCurrentPage()
            }
        }
        findViewById<Button>(R.id.btnToggleAutoRefresh).setOnClickListener { toggleAutoRefresh() }
        findViewById<Button>(R.id.btnApplyDefaultsNow).setOnClickListener { applyGlobalDefaultsNow() }
        swipeRefreshFailed.setOnRefreshListener { refreshFailedItems() }
        txtFreshnessStatus.setOnClickListener { showFreshnessLegendDialog() }
        switchFreshnessAnnouncements.setOnCheckedChangeListener { _, isChecked ->
            freshnessAnnouncementsEnabled = isChecked
            renderEffectiveSettingsSummary()
        }

        listFailed.setOnItemClickListener { _, _, position, _ ->
            displayedFailedItems.getOrNull(position)?.let { item -> showItemDetailsDialog(item) }
        }
        editSearchFailed.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                applyFilter(s?.toString().orEmpty())
            }
        })

        refreshFailedItems()
    }

    override fun onStop() {
        super.onStop()
        persistUiState()
        autoRefreshJob?.cancel()
        autoRefreshJob = null
        freshnessTickerJob?.cancel()
        freshnessTickerJob = null
    }

    override fun onStart() {
        super.onStart()
        if (autoRefreshEnabled) startAutoRefresh()
        startFreshnessTicker()
    }

    private fun refreshFailedItems() {
        lifecycleScope.launch {
            swipeRefreshFailed.isRefreshing = true
            try {
                val items = withContext(Dispatchers.IO) {
                    AppDatabase.get(applicationContext).outboxDao().listFailed(limit = 100)
                }
                allFailedItems.clear()
                allFailedItems.addAll(items)
                applyFilter(editSearchFailed.text?.toString().orEmpty())
                lastRefreshMillis = System.currentTimeMillis()
                txtLastRefresh.text = getString(
                    R.string.last_refresh_value,
                    formatEpochMillis(lastRefreshMillis ?: System.currentTimeMillis())
                )
                updateFreshnessBadge()
            } finally {
                swipeRefreshFailed.isRefreshing = false
            }
        }
    }

    private fun requeueSingle(item: FailedOutboxItem) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val dao = AppDatabase.get(applicationContext).outboxDao()
                dao.resetToPending(item.fingerprint)
                WorkScheduler.scheduleForward(applicationContext, item.fingerprint)
            }
            Toast.makeText(this@FailedQueueActivity, R.string.requeued_one, Toast.LENGTH_SHORT).show()
            refreshFailedItems()
        }
    }

    private fun showItemDetailsDialog(item: FailedOutboxItem) {
        val detailMessage = getString(
            R.string.failed_item_details_template,
            item.senderPhone,
            item.receivedAt,
            item.attemptCount,
            item.lastError ?: "unknown",
            item.rawMessage
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.failed_item_details_title)
            .setMessage(detailMessage)
            .setNeutralButton(R.string.dialog_copy_message) { _, _ ->
                copyRawMessage(item.rawMessage)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.dialog_requeue) { _, _ ->
                requeueSingle(item)
            }
            .show()
    }

    private fun confirmRequeueAll() {
        if (filteredFailedItems.isEmpty()) {
            Toast.makeText(this, R.string.no_failed_items, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.requeue_all)
            .setMessage(getString(R.string.requeue_all_confirm_value, filteredFailedItems.size))
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.dialog_requeue) { _, _ ->
                requeueAll()
            }
            .show()
    }

    private fun requeueAll() {
        lifecycleScope.launch {
            val count = withContext(Dispatchers.IO) {
                val dao = AppDatabase.get(applicationContext).outboxDao()
                filteredFailedItems.forEach { item ->
                    dao.resetToPending(item.fingerprint)
                    WorkScheduler.scheduleForward(applicationContext, item.fingerprint)
                }
                filteredFailedItems.size
            }
            Toast.makeText(
                this@FailedQueueActivity,
                getString(R.string.requeued_all_value, count),
                Toast.LENGTH_SHORT
            ).show()
            refreshFailedItems()
        }
    }

    private fun syncExistingSms() {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, R.string.sync_requires_sms_permission, Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            swipeRefreshFailed.isRefreshing = true
            try {
                val inserted = withContext(Dispatchers.IO) {
                    val appContext = applicationContext
                    val dao = AppDatabase.get(appContext).outboxDao()
                    val filterRules = SmsFilterRulesStore.load(appContext)
                    val includeKeywords = filterRules.includeCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    val excludeKeywords = filterRules.excludeCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    val allowedSenders = filterRules.allowedSendersCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    val sourceDevice = DeviceIdentity.getOrCreateSourceDevice(appContext)
                    var insertedCount = 0

                    val projection = arrayOf(
                        Telephony.Sms.ADDRESS,
                        Telephony.Sms.BODY,
                        Telephony.Sms.DATE
                    )
                    val sortOrder = "${Telephony.Sms.DATE} DESC LIMIT 500"
                    appContext.contentResolver.query(
                        Telephony.Sms.Inbox.CONTENT_URI,
                        projection,
                        null,
                        null,
                        sortOrder
                    )?.use { cursor ->
                        val idxAddress = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                        val idxBody = cursor.getColumnIndex(Telephony.Sms.BODY)
                        val idxDate = cursor.getColumnIndex(Telephony.Sms.DATE)
                        while (cursor.moveToNext()) {
                            if (idxAddress < 0 || idxBody < 0 || idxDate < 0) continue
                            val sender = cursor.getString(idxAddress).orEmpty()
                            val body = cursor.getString(idxBody).orEmpty()
                            val dateMillis = cursor.getLong(idxDate)
                            if (sender.isBlank() || body.isBlank()) continue

                            val senderAllowed = if (allowedSenders.isEmpty()) {
                                SmsRules.isAllowedSender(sender)
                            } else {
                                SmsRules.isAllowedSender(sender, allowedSenders)
                            }
                            if (!senderAllowed) continue

                            val isEquity = sender.lowercase().contains("equity")
                            val isIncoming = if (isEquity) {
                                when {
                                    SmsRules.looksLikeOutgoingEquity(body) -> false
                                    SmsRules.looksLikeIncomingEquity(body) -> true
                                    else -> SmsRules.isPaymentMessageWithRules(body, includeKeywords, excludeKeywords)
                                }
                            } else {
                                SmsRules.isPaymentMessageWithRules(body, includeKeywords, excludeKeywords)
                            }
                            if (!isIncoming) continue

                            val receivedAtIso = SmsRules.toIsoUtc(dateMillis)
                            val fingerprint = SmsRules.buildFingerprint(sender, receivedAtIso, body)
                            val insertResult = dao.insert(
                                com.example.smsforwarder.data.SmsOutboxEntity(
                                    fingerprint = fingerprint,
                                    provider = SmsRules.detectProvider(sender, body),
                                    sourceDevice = sourceDevice,
                                    senderPhone = sender,
                                    receivedAt = receivedAtIso,
                                    rawMessage = body,
                                    status = DeliveryStatus.PENDING
                                )
                            )
                            if (insertResult != -1L) {
                                WorkScheduler.scheduleForward(appContext, fingerprint)
                                insertedCount++;
                            }
                        }
                    }
                    insertedCount
                }
                Toast.makeText(this@FailedQueueActivity, getString(R.string.sync_existing_sms_result, inserted), Toast.LENGTH_LONG).show()
                refreshFailedItems()
            } finally {
                swipeRefreshFailed.isRefreshing = false
            }
        }
    }

    private fun applyFilter(query: String) {
        val normalized = query.trim().lowercase()
        filteredFailedItems.clear()
        if (normalized.isEmpty()) {
            filteredFailedItems.addAll(allFailedItems)
        } else {
            filteredFailedItems.addAll(
                allFailedItems.filter { item ->
                    item.senderPhone.lowercase().contains(normalized) ||
                        item.receivedAt.lowercase().contains(normalized) ||
                        (item.lastError?.lowercase()?.contains(normalized) == true) ||
                        item.rawMessage.lowercase().contains(normalized)
                }
            )
        }
        applySort()
        renderCurrentPage()
    }

    private fun renderCurrentPage() {
        displayedFailedItems.clear()
        val totalPages = computeTotalPages()
        if (currentPage >= totalPages) currentPage = totalPages - 1
        if (currentPage < 0) currentPage = 0

        val fromIndex = (currentPage * pageSize).coerceAtMost(filteredFailedItems.size)
        val toIndex = (fromIndex + pageSize).coerceAtMost(filteredFailedItems.size)
        displayedFailedItems.addAll(filteredFailedItems.subList(fromIndex, toIndex))

        txtFailedCount.text = getString(
            R.string.failed_count_value,
            filteredFailedItems.size
        )
        txtPageIndicator.text = getString(
            R.string.page_indicator_value,
            currentPage + 1,
            totalPages
        )

        val displayRows = displayedFailedItems.map {
            "Sender: ${it.senderPhone}\nAt: ${it.receivedAt}\nAttempts: ${it.attemptCount}\nError: ${it.lastError ?: "unknown"}"
        }
        listFailed.adapter = ArrayAdapter(
            this@FailedQueueActivity,
            android.R.layout.simple_list_item_1,
            displayRows
        )
    }

    private fun computeTotalPages(): Int {
        return maxOf(1, (filteredFailedItems.size + pageSize - 1) / pageSize)
    }

    private fun toggleAutoRefresh() {
        autoRefreshEnabled = !autoRefreshEnabled
        val button = findViewById<Button>(R.id.btnToggleAutoRefresh)
        if (!autoRefreshEnabled) {
            autoRefreshJob?.cancel()
            autoRefreshJob = null
            button.setText(R.string.auto_refresh_off)
            renderEffectiveSettingsSummary()
            return
        }
        startAutoRefresh()
        renderEffectiveSettingsSummary()
    }

    private fun startAutoRefresh() {
        val button = findViewById<Button>(R.id.btnToggleAutoRefresh)
        button.setText(R.string.auto_refresh_on)
        autoRefreshJob?.cancel()
        autoRefreshJob = lifecycleScope.launch {
            while (isActive && autoRefreshEnabled) {
                refreshFailedItems()
                delay(15_000)
            }
        }
    }

    private fun setupSortSpinner() {
        val labels = listOf(
            getString(R.string.sort_newest),
            getString(R.string.sort_oldest),
            getString(R.string.sort_attempts)
        )
        spinnerSortOrder.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            labels
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerSortOrder.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val newSort = when (position) {
                    1 -> SortOrder.OLDEST
                    2 -> SortOrder.MOST_ATTEMPTS
                    else -> SortOrder.NEWEST
                }
                if (newSort != selectedSortOrder) {
                    selectedSortOrder = newSort
                    currentPage = 0
                    applyFilter(editSearchFailed.text?.toString().orEmpty())
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun applySort() {
        when (selectedSortOrder) {
            SortOrder.NEWEST -> filteredFailedItems.sortByDescending { it.receivedAt }
            SortOrder.OLDEST -> filteredFailedItems.sortBy { it.receivedAt }
            SortOrder.MOST_ATTEMPTS -> filteredFailedItems.sortByDescending { it.attemptCount }
        }
    }

    private fun persistUiState() {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QUERY, editSearchFailed.text?.toString().orEmpty())
            .putInt(KEY_PAGE, currentPage)
            .putBoolean(KEY_AUTO_REFRESH, autoRefreshEnabled)
            .putString(KEY_SORT, selectedSortOrder.name)
            .putInt(KEY_PAGE_SIZE, pageSize)
            .putLong(KEY_LAST_REFRESH_MS, lastRefreshMillis ?: -1L)
            .putBoolean(KEY_FRESHNESS_ANNOUNCEMENTS, freshnessAnnouncementsEnabled)
            .apply()
    }

    private fun restoreUiState() {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val globalPrefs = getSharedPreferences(MainActivity.GLOBAL_PREFS, Context.MODE_PRIVATE)
        val query = prefs.getString(KEY_QUERY, "") ?: ""
        currentPage = if (prefs.contains(KEY_PAGE)) prefs.getInt(KEY_PAGE, 0) else 0
        pageSize = if (prefs.contains(KEY_PAGE_SIZE)) {
            prefs.getInt(KEY_PAGE_SIZE, 20)
        } else {
            globalPrefs.getInt(MainActivity.KEY_DEFAULT_PAGE_SIZE, 20)
        }.coerceIn(5, 100)
        autoRefreshEnabled = if (prefs.contains(KEY_AUTO_REFRESH)) {
            prefs.getBoolean(KEY_AUTO_REFRESH, false)
        } else {
            globalPrefs.getBoolean(MainActivity.KEY_DEFAULT_AUTO_REFRESH, false)
        }
        val lastRefresh = prefs.getLong(KEY_LAST_REFRESH_MS, -1L)
        lastRefreshMillis = if (lastRefresh > 0L) lastRefresh else null
        freshnessAnnouncementsEnabled = if (prefs.contains(KEY_FRESHNESS_ANNOUNCEMENTS)) {
            prefs.getBoolean(KEY_FRESHNESS_ANNOUNCEMENTS, true)
        } else {
            globalPrefs.getBoolean(MainActivity.KEY_DEFAULT_ANNOUNCEMENTS, true)
        }
        selectedSortOrder = runCatching {
            SortOrder.valueOf(prefs.getString(KEY_SORT, SortOrder.NEWEST.name) ?: SortOrder.NEWEST.name)
        }.getOrDefault(SortOrder.NEWEST)

        val sortIndex = when (selectedSortOrder) {
            SortOrder.NEWEST -> 0
            SortOrder.OLDEST -> 1
            SortOrder.MOST_ATTEMPTS -> 2
        }
        spinnerSortOrder.setSelection(sortIndex, false)
        editSearchFailed.setText(query)
        switchFreshnessAnnouncements.isChecked = freshnessAnnouncementsEnabled
        findViewById<Button>(R.id.btnToggleAutoRefresh).setText(
            if (autoRefreshEnabled) R.string.auto_refresh_on else R.string.auto_refresh_off
        )
        if (lastRefreshMillis != null) {
            txtLastRefresh.text = getString(
                R.string.last_refresh_value,
                formatEpochMillis(lastRefreshMillis ?: System.currentTimeMillis())
            )
        }
        updateFreshnessBadge()
        renderEffectiveSettingsSummary()
    }

    private fun copyRawMessage(rawMessage: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("raw_message", rawMessage))
        Toast.makeText(this, R.string.copied_raw_message, Toast.LENGTH_SHORT).show()
    }

    private fun startFreshnessTicker() {
        freshnessTickerJob?.cancel()
        freshnessTickerJob = lifecycleScope.launch {
            while (isActive) {
                updateFreshnessBadge()
                delay(10_000)
            }
        }
    }

    private fun updateFreshnessBadge() {
        val currentState: FreshnessState
        val last = lastRefreshMillis
        if (last == null) {
            currentState = FreshnessState.UNKNOWN
            setFreshnessBadge(
                textRes = R.string.freshness_unknown,
                backgroundHex = "#616161",
                textColor = Color.WHITE,
                contentDescRes = R.string.freshness_unknown_desc
            )
        } else {
            val ageMillis = System.currentTimeMillis() - last
            currentState = when {
                ageMillis <= 30_000 -> {
                    setFreshnessBadge(
                        textRes = R.string.freshness_fresh,
                        backgroundHex = "#2E7D32",
                        textColor = Color.WHITE,
                        contentDescRes = R.string.freshness_fresh_desc
                    )
                    FreshnessState.FRESH
                }

                ageMillis <= 120_000 -> {
                    setFreshnessBadge(
                        textRes = R.string.freshness_stale,
                        backgroundHex = "#EF6C00",
                        textColor = Color.WHITE,
                        contentDescRes = R.string.freshness_stale_desc
                    )
                    FreshnessState.STALE
                }

                else -> {
                    setFreshnessBadge(
                        textRes = R.string.freshness_old,
                        backgroundHex = "#C62828",
                        textColor = Color.WHITE,
                        contentDescRes = R.string.freshness_old_desc
                    )
                    FreshnessState.OLD
                }
            }
        }
        maybeAnnounceFreshnessChange(currentState)
        previousFreshnessState = currentState
    }

    private fun setFreshnessBadge(
        textRes: Int,
        backgroundHex: String,
        textColor: Int,
        contentDescRes: Int
    ) {
        txtFreshnessStatus.setText(textRes)
        txtFreshnessStatus.setBackgroundColor(Color.parseColor(backgroundHex))
        txtFreshnessStatus.setTextColor(textColor)
        txtFreshnessStatus.contentDescription = getString(contentDescRes)
    }

    private fun maybeAnnounceFreshnessChange(currentState: FreshnessState) {
        if (!freshnessAnnouncementsEnabled) return
        val previous = previousFreshnessState ?: return
        if (previous == currentState) return
        txtFreshnessStatus.announceForAccessibility(txtFreshnessStatus.contentDescription)
    }

    private fun showFreshnessLegendDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.freshness_legend_title)
            .setMessage(getString(R.string.freshness_legend_message))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun formatEpochMillis(epochMillis: Long): String {
        return lastRefreshFormatter.format(
            LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault())
        )
    }

    private fun applyGlobalDefaultsNow() {
        val globalPrefs = getSharedPreferences(MainActivity.GLOBAL_PREFS, Context.MODE_PRIVATE)
        pageSize = globalPrefs.getInt(MainActivity.KEY_DEFAULT_PAGE_SIZE, MainActivity.RECOMMENDED_PAGE_SIZE)
            .coerceIn(5, 100)
        autoRefreshEnabled = globalPrefs.getBoolean(
            MainActivity.KEY_DEFAULT_AUTO_REFRESH,
            MainActivity.RECOMMENDED_AUTO_REFRESH
        )
        freshnessAnnouncementsEnabled = globalPrefs.getBoolean(
            MainActivity.KEY_DEFAULT_ANNOUNCEMENTS,
            MainActivity.RECOMMENDED_ANNOUNCEMENTS
        )
        switchFreshnessAnnouncements.isChecked = freshnessAnnouncementsEnabled
        val autoRefreshButton = findViewById<Button>(R.id.btnToggleAutoRefresh)
        autoRefreshButton.setText(
            if (autoRefreshEnabled) R.string.auto_refresh_on else R.string.auto_refresh_off
        )
        if (autoRefreshEnabled) {
            startAutoRefresh()
        } else {
            autoRefreshJob?.cancel()
            autoRefreshJob = null
        }
        currentPage = 0
        renderCurrentPage()
        renderEffectiveSettingsSummary()
        Toast.makeText(this, R.string.defaults_saved, Toast.LENGTH_SHORT).show()
    }

    private fun renderEffectiveSettingsSummary() {
        txtEffectiveSettings.text = getString(
            R.string.effective_settings_value,
            pageSize,
            getString(if (autoRefreshEnabled) R.string.state_on else R.string.state_off),
            getString(if (freshnessAnnouncementsEnabled) R.string.state_on else R.string.state_off)
        )
    }

    private enum class SortOrder {
        NEWEST,
        OLDEST,
        MOST_ATTEMPTS
    }

    private enum class FreshnessState {
        UNKNOWN,
        FRESH,
        STALE,
        OLD
    }

    companion object {
        private const val PREFS = "failed_queue_ui_prefs"
        private const val KEY_QUERY = "query"
        private const val KEY_PAGE = "page"
        private const val KEY_PAGE_SIZE = "page_size"
        private const val KEY_AUTO_REFRESH = "auto_refresh"
        private const val KEY_SORT = "sort"
        private const val KEY_LAST_REFRESH_MS = "last_refresh_ms"
        private const val KEY_FRESHNESS_ANNOUNCEMENTS = "freshness_announcements"
        private val lastRefreshFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    }
}
