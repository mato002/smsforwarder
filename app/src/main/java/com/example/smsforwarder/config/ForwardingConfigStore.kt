package com.example.smsforwarder.config

import android.content.Context
import com.example.smsforwarder.BuildConfig

data class ForwardingConfig(
	val baseUrl: String,
	val headerName: String,
	val headerValue: String,
	val jsonTemplate: String? = null
)

object ForwardingConfigStore {
	private const val PREFS = "forwarding_config"
	private const val KEY_BASE_URL = "base_url"
	private const val KEY_HEADER_NAME = "header_name"
	private const val KEY_HEADER_VALUE = "header_value"
	private const val KEY_JSON_TEMPLATE = "json_template"

	fun load(context: Context): ForwardingConfig {
		val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
		val baseUrl = prefs.getString(KEY_BASE_URL, BuildConfig.SMS_BASE_URL).orEmpty()
		val headerName = prefs.getString(KEY_HEADER_NAME, "X-Property-Sms-Secret").orEmpty()
		val headerValue = prefs.getString(KEY_HEADER_VALUE, BuildConfig.SMS_API_KEY).orEmpty()
		val jsonTemplate = prefs.getString(KEY_JSON_TEMPLATE, null)
		return ForwardingConfig(baseUrl.trim(), headerName.trim(), headerValue.trim(), jsonTemplate)
	}

	fun save(context: Context, config: ForwardingConfig) {
		context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
			.putString(KEY_BASE_URL, config.baseUrl.trim())
			.putString(KEY_HEADER_NAME, config.headerName.trim())
			.putString(KEY_HEADER_VALUE, config.headerValue.trim())
			.putString(KEY_JSON_TEMPLATE, config.jsonTemplate)
			.apply()
	}
}
