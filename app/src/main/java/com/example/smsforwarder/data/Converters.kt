package com.example.smsforwarder.data

import androidx.room.TypeConverter
import com.example.smsforwarder.model.DeliveryStatus
import com.example.smsforwarder.model.Provider

class Converters {
    @TypeConverter
    fun providerFromString(value: String): Provider = Provider.valueOf(value)

    @TypeConverter
    fun providerToString(value: Provider): String = value.name

    @TypeConverter
    fun statusFromString(value: String): DeliveryStatus = DeliveryStatus.valueOf(value)

    @TypeConverter
    fun statusToString(value: DeliveryStatus): String = value.name
}
