package com.example.smsforwarder.config

import android.content.Context

data class SmsFilterRules(
    val includeCsv: String,
    val excludeCsv: String,
    val allowedSendersCsv: String
)

object SmsFilterRulesStore {
    private const val PREFS = "sms_filter_rules"
    private const val KEY_INCLUDE = "include_csv"
    private const val KEY_EXCLUDE = "exclude_csv"
    private const val KEY_ALLOWED_SENDERS = "allowed_senders_csv"

    private const val DEFAULT_INCLUDE = "you have received,confirmed. you have received"
    private const val DEFAULT_EXCLUDE = "sent to,you have sent,fuliza,airtime,buy goods,withdraw,withdrawn,paid to"
    private const val DEFAULT_ALLOWED_SENDERS = "MPESA,EQUITY"

    fun load(context: Context): SmsFilterRules {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return SmsFilterRules(
            includeCsv = prefs.getString(KEY_INCLUDE, DEFAULT_INCLUDE).orEmpty(),
            excludeCsv = prefs.getString(KEY_EXCLUDE, DEFAULT_EXCLUDE).orEmpty(),
            allowedSendersCsv = prefs.getString(KEY_ALLOWED_SENDERS, DEFAULT_ALLOWED_SENDERS).orEmpty()
        )
    }

    fun save(context: Context, rules: SmsFilterRules) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_INCLUDE, rules.includeCsv)
            .putString(KEY_EXCLUDE, rules.excludeCsv)
            .putString(KEY_ALLOWED_SENDERS, rules.allowedSendersCsv)
            .apply()
    }
}
