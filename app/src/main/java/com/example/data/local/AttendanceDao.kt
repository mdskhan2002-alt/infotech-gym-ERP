package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Attendance table.
 * Enforces tenant isolation on all queries.
 */
@Dao
interface AttendanceDao {

    @Query("SELECT * FROM attendance_records WHERE orgId = :orgId ORDER BY checkInTimestampMillis DESC")
    fun getAttendanceByOrg(orgId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records WHERE orgId = :orgId AND branchId = :branchId ORDER BY checkInTimestampMillis DESC")
    fun getAttendanceByBranch(orgId: String, branchId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records WHERE orgId = :orgId AND memberId = :memberId ORDER BY checkInTimestampMillis DESC")
    fun getAttendanceByMember(orgId: String, memberId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records WHERE orgId = :orgId")
    suspend fun getAttendanceListByOrg(orgId: String): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(record: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<AttendanceEntity>)

    @Query("DELETE FROM attendance_records WHERE orgId = :orgId")
    suspend fun clearByOrg(orgId: String)
}
