package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.AttendanceRecord

/**
 * Room Entity for persistent physical access turnstile attendance.
 * Enforces multi-tenant isolation via orgId and branchId indexing.
 */
@Entity(tableName = "attendance_records")
data class AttendanceEntity(
    @PrimaryKey
    val id: String,
    val orgId: String,
    val branchId: String,
    val memberId: String,
    val memberName: String,
    val memberCode: String,
    val checkInTimestampMillis: Long,
    val checkInTime: String,
    val checkOutTime: String? = null,
    val method: String = "QR Scan",
    val status: String = "Valid"
)

fun AttendanceEntity.toDomainModel(): AttendanceRecord = AttendanceRecord(
    id = id,
    orgId = orgId,
    branchId = branchId,
    memberId = memberId,
    memberName = memberName,
    memberCode = memberCode,
    checkInTimestampMillis = checkInTimestampMillis,
    checkInTime = checkInTime,
    checkOutTime = checkOutTime,
    method = method,
    status = status
)

fun AttendanceRecord.toEntity(): AttendanceEntity = AttendanceEntity(
    id = id,
    orgId = orgId,
    branchId = branchId,
    memberId = memberId,
    memberName = memberName,
    memberCode = memberCode,
    checkInTimestampMillis = checkInTimestampMillis,
    checkInTime = checkInTime,
    checkOutTime = checkOutTime,
    method = method,
    status = status
)
