package com.example.smsforwarder.model

enum class Provider {
    EQUITY,
    MPESA,
    UNKNOWN
}

enum class DeliveryStatus {
    PENDING,
    RETRYING,
    SENT,
    FAILED_PERMANENT
}
