package com.example.smsforwarder.network

import com.example.smsforwarder.BuildConfig
import okhttp3.CertificatePinner
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object ApiFactory {
    fun create(baseUrl: String): ForwardApi {
        val builder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)

        // Optional pin: set SMS_API_CERT_PIN=sha256/<PIN_VALUE> in gradle.properties.
        val certPin = BuildConfig.SMS_API_CERT_PIN
        val host = baseUrl.toHttpUrlOrNull()?.host
        if (certPin.isNotBlank() && host != null) {
            val pinner = CertificatePinner.Builder()
                .add(host, certPin)
                .build()
            builder.certificatePinner(pinner)
        }
        val client = builder.build()

        return Retrofit.Builder()
            .baseUrl("https://example.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(ForwardApi::class.java)
    }
}
