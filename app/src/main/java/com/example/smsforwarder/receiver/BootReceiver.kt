package com.example.smsforwarder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.smsforwarder.service.SmsForegroundService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED -> {
                try {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, SmsForegroundService::class.java)
                    )
                } catch (t: Throwable) {
                    Log.e("BootReceiver", "Failed to start foreground service at boot: ${t.message}", t)
                }
            }
        }
    }
}
