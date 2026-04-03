package com.example.smsforwarder.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.smsforwarder.R
import com.example.smsforwarder.config.ForwardingConfig
import com.example.smsforwarder.config.ForwardingConfigStore
import com.example.smsforwarder.config.SmsFilterRules
import com.example.smsforwarder.config.SmsFilterRulesStore
import com.example.smsforwarder.ui.MainActivity.Companion.GLOBAL_PREFS
import com.example.smsforwarder.ui.MainActivity.Companion.KEY_DEFAULT_ANNOUNCEMENTS
import com.example.smsforwarder.ui.MainActivity.Companion.KEY_DEFAULT_AUTO_REFRESH
import com.example.smsforwarder.ui.MainActivity.Companion.KEY_DEFAULT_PAGE_SIZE
import com.example.smsforwarder.ui.MainActivity.Companion.RECOMMENDED_ANNOUNCEMENTS
import com.example.smsforwarder.ui.MainActivity.Companion.RECOMMENDED_AUTO_REFRESH
import com.example.smsforwarder.ui.MainActivity.Companion.RECOMMENDED_PAGE_SIZE
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class SettingsActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(R.layout.activity_settings)

		findViewById<MaterialToolbar>(R.id.topAppBarSettings).apply {
			title = getString(R.string.settings_title)
			setNavigationIcon(android.R.drawable.ic_menu_close_clear_cancel)
			setNavigationOnClickListener { finish() }
		}

		val inputLayoutEndpoint = findViewById<TextInputLayout>(R.id.inputLayoutEndpoint)
		val inputLayoutHeaderName = findViewById<TextInputLayout>(R.id.inputLayoutHeaderName)
		val inputLayoutHeaderValue = findViewById<TextInputLayout>(R.id.inputLayoutHeaderValue)
		val editEndpoint = findViewById<TextInputEditText>(R.id.editEndpoint)
		val editHeaderName = findViewById<TextInputEditText>(R.id.editHeaderName)
		val editHeaderValue = findViewById<TextInputEditText>(R.id.editHeaderValue)
		val editJsonTemplatePreview = findViewById<TextInputEditText>(R.id.editJsonTemplatePreview)
		val txtApiKey = findViewById<TextView>(R.id.txtApiKey)
		val btnSaveWebhookConfig = findViewById<MaterialButton>(R.id.btnSaveWebhookConfig)
		val btnCopyKey = findViewById<MaterialButton>(R.id.btnCopyKey)
		val btnCopyJsonTemplate = findViewById<MaterialButton>(R.id.btnCopyJsonTemplate)
		val btnSaveJsonTemplate = findViewById<MaterialButton>(R.id.btnSaveJsonTemplate)
		val inputLayoutPageSize = findViewById<TextInputLayout>(R.id.inputLayoutPageSize)
		val editDefaultPageSize = findViewById<TextInputEditText>(R.id.editDefaultPageSize)
		val switchDefaultAutoRefresh = findViewById<MaterialSwitch>(R.id.switchDefaultAutoRefresh)
		val switchDefaultFreshnessAnnouncement = findViewById<MaterialSwitch>(R.id.switchDefaultFreshnessAnnouncement)
		val btnSaveDefaults = findViewById<MaterialButton>(R.id.btnSaveDefaults)
		val btnResetDefaults = findViewById<MaterialButton>(R.id.btnResetDefaults)
		val editIncludeKeywords = findViewById<TextInputEditText>(R.id.editIncludeKeywords)
		val editExcludeKeywords = findViewById<TextInputEditText>(R.id.editExcludeKeywords)
		val editAllowedSenderIds = findViewById<TextInputEditText>(R.id.editAllowedSenderIds)
		val btnSaveFilterRules = findViewById<MaterialButton>(R.id.btnSaveFilterRules)

		val forwardingConfig = ForwardingConfigStore.load(this)
		editEndpoint.setText(forwardingConfig.baseUrl)
		editHeaderName.setText(forwardingConfig.headerName)
		editHeaderValue.setText(forwardingConfig.headerValue)
		val maskedKey = maskKey(forwardingConfig.headerValue)
		editJsonTemplatePreview.setText(forwardingConfig.jsonTemplate ?: buildJsonTemplate())

		txtApiKey.text = maskedKey

		val filterRules = SmsFilterRulesStore.load(this)
		editIncludeKeywords.setText(filterRules.includeCsv)
		editExcludeKeywords.setText(filterRules.excludeCsv)
		editAllowedSenderIds.setText(filterRules.allowedSendersCsv)

		btnSaveWebhookConfig.setOnClickListener {
			val endpoint = editEndpoint.text?.toString()?.trim().orEmpty()
			val headerName = editHeaderName.text?.toString()?.trim().orEmpty()
			val headerValue = editHeaderValue.text?.toString()?.trim().orEmpty()

			var hasError = false
			if (endpoint.isBlank()) {
				inputLayoutEndpoint.error = getString(R.string.endpoint_label)
				hasError = true
			} else inputLayoutEndpoint.error = null

			if (headerName.isBlank()) {
				inputLayoutHeaderName.error = getString(R.string.header_name_label)
				hasError = true
			} else inputLayoutHeaderName.error = null

			if (headerValue.isBlank()) {
				inputLayoutHeaderValue.error = getString(R.string.header_value_label)
				hasError = true
			} else inputLayoutHeaderValue.error = null

			if (hasError) return@setOnClickListener

			ForwardingConfigStore.save(
				this,
				ForwardingConfig(
					baseUrl = endpoint,
					headerName = headerName,
					headerValue = headerValue
				)
			)
			txtApiKey.text = maskKey(headerValue)
			Toast.makeText(this, R.string.save_webhook_config_success, Toast.LENGTH_SHORT).show()
		}
		btnCopyKey.setOnClickListener { copyToClipboard("header_value", editHeaderValue.text?.toString().orEmpty()) }
		btnCopyJsonTemplate.setOnClickListener {
			copyToClipboard("json_template", editJsonTemplatePreview.text?.toString().orEmpty())
		}
		btnSaveJsonTemplate.setOnClickListener {
			ForwardingConfigStore.save(
				this,
				ForwardingConfig(
					baseUrl = editEndpoint.text?.toString().orEmpty(),
					headerName = editHeaderName.text?.toString().orEmpty(),
					headerValue = editHeaderValue.text?.toString().orEmpty(),
					jsonTemplate = editJsonTemplatePreview.text?.toString().orEmpty()
				)
			)
			Toast.makeText(this, R.string.json_template_saved, Toast.LENGTH_SHORT).show()
		}
		btnSaveFilterRules.setOnClickListener {
			SmsFilterRulesStore.save(
				this,
				SmsFilterRules(
					includeCsv = editIncludeKeywords.text?.toString().orEmpty(),
					excludeCsv = editExcludeKeywords.text?.toString().orEmpty(),
					allowedSendersCsv = editAllowedSenderIds.text?.toString().orEmpty()
				)
			)
			Toast.makeText(this, R.string.filter_rules_saved, Toast.LENGTH_SHORT).show()
		}

		// Load defaults
		val prefs = getSharedPreferences(GLOBAL_PREFS, MODE_PRIVATE)
		val pageSize = prefs.getInt(KEY_DEFAULT_PAGE_SIZE, RECOMMENDED_PAGE_SIZE)
		val autoRefresh = prefs.getBoolean(KEY_DEFAULT_AUTO_REFRESH, RECOMMENDED_AUTO_REFRESH)
		val announcements = prefs.getBoolean(KEY_DEFAULT_ANNOUNCEMENTS, RECOMMENDED_ANNOUNCEMENTS)
		editDefaultPageSize.setText(pageSize.toString())
		switchDefaultAutoRefresh.isChecked = autoRefresh
		switchDefaultFreshnessAnnouncement.isChecked = announcements

		btnSaveDefaults.setOnClickListener {
			val requestedPageSize = editDefaultPageSize.text?.toString()?.toIntOrNull()
			if (requestedPageSize == null || requestedPageSize < 5 || requestedPageSize > 100) {
				inputLayoutPageSize.error = getString(R.string.default_page_size_hint)
				return@setOnClickListener
			} else {
				inputLayoutPageSize.error = null
			}
			val normalizedPageSize = requestedPageSize.coerceIn(5, 100)
			getSharedPreferences(GLOBAL_PREFS, MODE_PRIVATE).edit()
				.putInt(KEY_DEFAULT_PAGE_SIZE, normalizedPageSize)
				.putBoolean(KEY_DEFAULT_AUTO_REFRESH, switchDefaultAutoRefresh.isChecked)
				.putBoolean(KEY_DEFAULT_ANNOUNCEMENTS, switchDefaultFreshnessAnnouncement.isChecked)
				.apply()
			editDefaultPageSize.setText(normalizedPageSize.toString())
			Toast.makeText(this, R.string.defaults_saved, Toast.LENGTH_SHORT).show()
		}

		btnResetDefaults.setOnClickListener {
			getSharedPreferences(GLOBAL_PREFS, MODE_PRIVATE).edit()
				.putInt(KEY_DEFAULT_PAGE_SIZE, RECOMMENDED_PAGE_SIZE)
				.putBoolean(KEY_DEFAULT_AUTO_REFRESH, RECOMMENDED_AUTO_REFRESH)
				.putBoolean(KEY_DEFAULT_ANNOUNCEMENTS, RECOMMENDED_ANNOUNCEMENTS)
				.apply()
			editDefaultPageSize.setText(RECOMMENDED_PAGE_SIZE.toString())
			switchDefaultAutoRefresh.isChecked = RECOMMENDED_AUTO_REFRESH
			switchDefaultFreshnessAnnouncement.isChecked = RECOMMENDED_ANNOUNCEMENTS
			Toast.makeText(this, R.string.defaults_reset, Toast.LENGTH_SHORT).show()
		}
	}

	private fun maskKey(key: String): String {
		if (key.isBlank() || key.startsWith("REPLACE_")) return getString(R.string.api_status_not_set)
		return "****" + key.takeLast(4)
	}

	private fun copyToClipboard(label: String, value: String) {
		val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
		cm.setPrimaryClip(ClipData.newPlainText(label, value))
		Toast.makeText(this, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
	}

	private fun buildJsonTemplate(): String {
		return """
			{
			  "provider": "mpesa",
			  "source_device": "sms-forwarder",
			  "provider_txn_code": "{transaction_code}",
			  "payer_phone": "{sender}",
			  "amount": "{amount}",
			  "paid_at": "{timestamp}",
			  "raw_message": "{message}",
			  "payload": {
			    "account_number": "{account}",
			    "reference": "{reference}"
			  }
			}
		""".trimIndent()
	}
}
