package com.example.smsforwarder

import android.app.Application
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.work.Configuration
import com.example.smsforwarder.service.SmsForegroundService
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

class SmsForwarderApp : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setMinimumLoggingLevel(android.util.Log.INFO).build()

    override fun onCreate() {
        super.onCreate()
        installCrashLogger()
        safeStartForegroundService()
    }

    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            writeCrashLog("uncaught", throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun safeStartForegroundService() {
        try {
            ContextCompat.startForegroundService(this, Intent(this, SmsForegroundService::class.java))
        } catch (t: Throwable) {
            // Some managed/OEM devices restrict foreground service start at app launch.
            writeCrashLog("start_foreground_service", t)
            Log.e("SmsForwarderApp", "Foreground service start skipped: ${t.message}", t)
        }
    }

    private fun writeCrashLog(stage: String, throwable: Throwable) {
        try {
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val content = buildString {
                appendLine("stage=$stage")
                appendLine("time=${System.currentTimeMillis()}")
                appendLine("device_api=${Build.VERSION.SDK_INT}")
                appendLine("message=${throwable.message ?: "n/a"}")
                appendLine("stacktrace=")
                appendLine(sw.toString())
            }
            File(filesDir, "last_crash.txt").writeText(content)
        } catch (_: Throwable) {
            // Best-effort only.
        }
    }
}
