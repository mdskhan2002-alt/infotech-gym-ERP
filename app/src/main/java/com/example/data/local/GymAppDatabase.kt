package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Main Room Database for Infotech Gym ERP.
 * Supports multi-tenant isolation, automated schema migrations, and backup/restore.
 */
@Database(
    entities = [
        MembershipEntity::class,
        AttendanceEntity::class,
        BackupRecordEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class GymAppDatabase : RoomDatabase() {

    abstract fun membershipDao(): MembershipDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun backupDao(): BackupDao

    companion object {
        @Volatile
        private var INSTANCE: GymAppDatabase? = null

        /**
         * Schema Migration from v1 to v2:
         * Adds physical attendance records and database backup audit tables.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Create attendance_records table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `attendance_records` (
                        `id` TEXT NOT NULL,
                        `orgId` TEXT NOT NULL,
                        `branchId` TEXT NOT NULL,
                        `memberId` TEXT NOT NULL,
                        `memberName` TEXT NOT NULL,
                        `memberCode` TEXT NOT NULL,
                        `checkInTimestampMillis` INTEGER NOT NULL,
                        `checkInTime` TEXT NOT NULL,
                        `checkOutTime` TEXT,
                        `method` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                // Create backup_records table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `backup_records` (
                        `id` TEXT NOT NULL,
                        `orgId` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `formattedDate` TEXT NOT NULL,
                        `recordCount` INTEGER NOT NULL,
                        `checksumSha256` TEXT NOT NULL,
                        `backupType` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): GymAppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GymAppDatabase::class.java,
                    "infotech_gym_erp.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
