package com.example.smsforwarder.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.smsforwarder.data.SmsOutboxEntity
import com.example.smsforwarder.R
import com.example.smsforwarder.data.AppDatabase
import com.example.smsforwarder.data.model.OutboxListItem
import com.example.smsforwarder.model.DeliveryStatus
import com.example.smsforwarder.worker.WorkScheduler
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OutboxActivity : ComponentActivity() {
	private lateinit var topBar: MaterialToolbar
	private lateinit var swipeRefresh: SwipeRefreshLayout
	private lateinit var recycler: androidx.recyclerview.widget.RecyclerView
	private lateinit var txtCount: TextView
	private lateinit var editSearch: EditText
	private lateinit var spinnerStatus: Spinner

	private val allItems = mutableListOf<OutboxListItem>()
	private val filtered = mutableListOf<OutboxListItem>()
	private lateinit var adapter: OutboxAdapter

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(R.layout.activity_outbox)

		topBar = findViewById(R.id.topAppBarOutbox)
		swipeRefresh = findViewById(R.id.swipeRefreshOutbox)
		recycler = findViewById(R.id.recyclerOutbox)
		txtCount = findViewById(R.id.txtOutboxCount)
		editSearch = findViewById(R.id.editSearchOutbox)
		spinnerStatus = findViewById(R.id.spinnerStatus)

		topBar.setNavigationIcon(android.R.drawable.ic_menu_close_clear_cancel)
		topBar.setNavigationOnClickListener { finish() }

		spinnerStatus.adapter = ArrayAdapter(
			this,
			android.R.layout.simple_spinner_dropdown_item,
			listOf("All", "Pending", "Retrying", "Sent", "Failed")
		)

		recycler.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
		adapter = OutboxAdapter(
			mutableListOf(),
			onDetails = { item -> showDetails(item) },
			onRetry = { item -> retry(item) },
			onCopy = { item -> copyRaw(item) },
			onDelete = { item -> confirmDelete(item) }
		)
		recycler.adapter = adapter

		swipeRefresh.setOnRefreshListener { refresh() }
		editSearch.addTextChangedListener(object : TextWatcher {
			override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
			override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
			override fun afterTextChanged(s: Editable?) { applyFilter() }
		})
		spinnerStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
			override fun onItemSelected(parent: AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
				refresh()
			}
			override fun onNothingSelected(parent: AdapterView<*>) = Unit
		}

		refresh()
	}

	private fun refresh() {
		lifecycleScope.launch {
			swipeRefresh.isRefreshing = true
			try {
				val items = withContext(Dispatchers.IO) {
					val dao = AppDatabase.get(applicationContext).outboxDao()
					when (spinnerStatus.selectedItemPosition) {
						1 -> dao.listOutboxByStatus(DeliveryStatus.PENDING)
						2 -> dao.listOutboxByStatus(DeliveryStatus.RETRYING)
						3 -> dao.listOutboxByStatus(DeliveryStatus.SENT)
						4 -> dao.listOutboxByStatus(DeliveryStatus.FAILED_PERMANENT)
						else -> dao.listOutboxAll()
					}
				}
				allItems.clear()
				allItems.addAll(items)
				applyFilter()
			} finally {
				swipeRefresh.isRefreshing = false
			}
		}
	}

	private fun applyFilter() {
		val q = editSearch.text?.toString()?.trim()?.lowercase().orEmpty()
		filtered.clear()
		filtered.addAll(
			if (q.isEmpty()) allItems else allItems.filter {
				it.senderPhone.lowercase().contains(q) ||
					it.receivedAt.lowercase().contains(q) ||
					(it.lastError?.lowercase()?.contains(q) == true) ||
					it.rawMessage.lowercase().contains(q) ||
					it.fingerprint.lowercase().contains(q) ||
					it.status.name.lowercase().contains(q)
			}
		)
		adapter.replaceAll(filtered)
		txtCount.text = getString(R.string.failed_count_value, filtered.size)
	}

	private fun showDetails(item: OutboxListItem) {
		val msg = buildString {
			appendLine("From: ${item.senderPhone}")
			appendLine("At: ${item.receivedAt}")
			appendLine("Status: ${item.status}")
			appendLine("Attempts: ${item.attemptCount}")
			if (!item.lastError.isNullOrBlank()) appendLine("Error: ${item.lastError}")
			appendLine("Fingerprint: ${item.fingerprint}")
			appendLine()
			appendLine("Raw message:")
			append(item.rawMessage)
		}
		val builder = androidx.appcompat.app.AlertDialog.Builder(this)
			.setTitle("Message details")
			.setMessage(msg)
			.setNegativeButton(R.string.dialog_cancel, null)

		if (item.status == DeliveryStatus.FAILED_PERMANENT) {
			builder.setPositiveButton(R.string.dialog_requeue) { _, _ -> requeue(item) }
		} else {
			builder.setPositiveButton(android.R.string.ok, null)
		}
		builder.show()
	}

	private fun retry(item: OutboxListItem) {
		lifecycleScope.launch {
			withContext(Dispatchers.IO) {
				val dao = AppDatabase.get(applicationContext).outboxDao()
				dao.resetToPending(item.fingerprint)
				WorkScheduler.forceRescheduleForward(applicationContext, item.fingerprint)
			}
			Toast.makeText(this@OutboxActivity, R.string.requeue_all, Toast.LENGTH_SHORT).show()
			refresh()
		}
	}

	private fun copyRaw(item: OutboxListItem) {
		val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
		cm.setPrimaryClip(android.content.ClipData.newPlainText("raw_message", item.rawMessage))
		Toast.makeText(this, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
	}

	private fun confirmDelete(item: OutboxListItem) {
		androidx.appcompat.app.AlertDialog.Builder(this)
			.setTitle(R.string.delete)
			.setMessage(R.string.delete_confirm)
			.setNegativeButton(R.string.dialog_cancel, null)
			.setPositiveButton(R.string.delete) { _, _ -> delete(item) }
			.show()
	}

	private fun delete(item: OutboxListItem) {
		lifecycleScope.launch {
			withContext(Dispatchers.IO) {
				AppDatabase.get(applicationContext).outboxDao().deleteByFingerprint(item.fingerprint)
			}
			Toast.makeText(this@OutboxActivity, R.string.deleted, Toast.LENGTH_SHORT).show()
			refresh()
		}
	}

	private fun requeue(item: OutboxListItem) {
		lifecycleScope.launch {
			withContext(Dispatchers.IO) {
				val dao = AppDatabase.get(applicationContext).outboxDao()
				dao.resetToPending(item.fingerprint)
				WorkScheduler.scheduleForward(applicationContext, item.fingerprint)
			}
			Toast.makeText(this@OutboxActivity, R.string.requeued_one, Toast.LENGTH_SHORT).show()
			refresh()
		}
	}
}
