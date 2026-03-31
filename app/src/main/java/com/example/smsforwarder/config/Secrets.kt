package com.example.smsforwarder.config

import com.example.smsforwarder.BuildConfig

object Secrets {
    val apiKey: String
        get() = BuildConfig.SMS_API_KEY
}
