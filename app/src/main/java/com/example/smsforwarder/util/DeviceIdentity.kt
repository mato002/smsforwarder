package com.example.smsforwarder.util

import android.content.Context
import java.util.UUID

object DeviceIdentity {
    private const val PREFS = "sms_forwarder_prefs"
    private const val KEY_SOURCE_DEVICE = "source_device"

    fun getOrCreateSourceDevice(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_SOURCE_DEVICE, null)
        if (existing != null) return existing
        val generated = "android-${UUID.randomUUID()}"
        prefs.edit().putString(KEY_SOURCE_DEVICE, generated).apply()
        return generated
    }
}
