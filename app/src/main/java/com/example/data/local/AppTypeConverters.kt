package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.MembershipStatus
import java.util.Date
import java.util.UUID

/**
 * Room Type Converters for Infotech Gym ERP.
 * Handles conversion of rich data types (Date, UUID, List<String>, MembershipStatus)
 * to SQLite-compatible primitive storage types and back.
 */
class AppTypeConverters {

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }

    @TypeConverter
    fun fromUuid(uuid: UUID?): String? {
        return uuid?.toString()
    }

    @TypeConverter
    fun toUuid(value: String?): UUID? {
        return value?.let {
            try {
                UUID.fromString(it)
            } catch (e: Exception) {
                null
            }
        }
    }

    @TypeConverter
    fun fromMembershipStatus(status: MembershipStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toMembershipStatus(value: String?): MembershipStatus? {
        return value?.let {
            try {
                MembershipStatus.valueOf(it)
            } catch (e: Exception) {
                MembershipStatus.ACTIVE
            }
        }
    }

    @TypeConverter
    fun fromStringList(list: List<String>?): String? {
        return list?.joinToString(separator = ",")
    }

    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        return value?.let {
            if (it.isBlank()) {
                emptyList()
            } else {
                it.split(",").map { item -> item.trim() }
            }
        }
    }
}

/**
 * Type alias for standard Room convention.
 */
typealias Converters = AppTypeConverters
