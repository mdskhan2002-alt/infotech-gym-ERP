package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Entity tracking local database backup operations, snapshots, and disaster recovery history.
 */
@Entity(tableName = "backup_records")
data class BackupRecordEntity(
    @PrimaryKey
    val id: String,
    val orgId: String,
    val timestamp: Long,
    val formattedDate: String,
    val recordCount: Int,
    val checksumSha256: String,
    val backupType: String = "MANUAL", // "MANUAL", "SCHEDULED"
    val status: String = "SUCCESS",     // "SUCCESS", "RESTORED", "FAILED"
    val sizeBytes: Long = 0L
)

@Dao
interface BackupDao {

    @Query("SELECT * FROM backup_records WHERE orgId = :orgId ORDER BY timestamp DESC")
    fun getBackupsByOrg(orgId: String): Flow<List<BackupRecordEntity>>

    @Query("SELECT * FROM backup_records WHERE orgId = :orgId ORDER BY timestamp DESC")
    suspend fun getBackupsListByOrg(orgId: String): List<BackupRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupRecord(record: BackupRecordEntity)

    @Query("DELETE FROM backup_records WHERE id = :id")
    suspend fun deleteById(id: String)
}
