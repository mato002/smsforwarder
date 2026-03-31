package com.example.smsforwarder

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.Configuration
import com.example.smsforwarder.service.SmsForegroundService

class SmsForwarderApp : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setMinimumLoggingLevel(android.util.Log.INFO).build()

    override fun onCreate() {
        super.onCreate()
        ContextCompat.startForegroundService(this, Intent(this, SmsForegroundService::class.java))
    }
}
