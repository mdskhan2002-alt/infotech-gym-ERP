package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Main Room Database configuration class for Infotech Gym ERP.
 * Configures all foundational entities, data access objects (DAOs),
 * type converters, multi-tenant isolation, automated migrations, and schema export.
 */
@Database(
    entities = [
        OrganizationEntity::class,
        MemberEntity::class,
        BranchEntity::class,
        MembershipPlanEntity::class,
        MembershipEntity::class,
        AttendanceEntity::class,
        BackupRecordEntity::class,
        LeadEntity::class
    ],
    version = 4,
    exportSchema = true
)
@TypeConverters(AppTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun organizationDao(): OrganizationDao
    abstract fun memberDao(): MemberDao
    abstract fun branchDao(): BranchDao
    abstract fun membershipPlanDao(): MembershipPlanDao
    abstract fun membershipDao(): MembershipDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun backupDao(): BackupDao
    abstract fun leadDao(): LeadDao

    companion object {
        const val DATABASE_NAME = "infotech_gym_erp.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Schema Migration from v1 to v2:
         * Adds physical attendance records and database backup audit tables.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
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

        /**
         * Schema Migration from v2 to v3:
         * Adds foundational tables for Organizations, Members, Branches, and MembershipPlans,
         * with strict organizationId tenant isolation and performance indices.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Organizations table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `organizations` (
                        `id` TEXT NOT NULL,
                        `organizationId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `slug` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `city` TEXT NOT NULL,
                        `state` TEXT NOT NULL,
                        `pinCode` TEXT NOT NULL,
                        `gstin` TEXT,
                        `status` TEXT NOT NULL,
                        `activeMembers` INTEGER NOT NULL,
                        `maxMembers` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_organizations_organizationId` ON `organizations` (`organizationId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_organizations_slug` ON `organizations` (`slug`)")

                // 2. Members table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `members` (
                        `id` TEXT NOT NULL,
                        `organizationId` TEXT NOT NULL,
                        `branchId` TEXT NOT NULL,
                        `memberCode` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `joinDate` TEXT NOT NULL,
                        `planId` TEXT NOT NULL,
                        `planName` TEXT NOT NULL,
                        `storedStatus` TEXT NOT NULL,
                        `startDate` TEXT NOT NULL,
                        `expiryDate` TEXT NOT NULL,
                        `balanceDue` REAL NOT NULL,
                        `assignedTrainerId` TEXT,
                        `assignedTrainerName` TEXT,
                        `gender` TEXT NOT NULL,
                        `emergencyContact` TEXT NOT NULL,
                        `qrToken` TEXT NOT NULL,
                        `whatsappConsent` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_members_organizationId` ON `members` (`organizationId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_members_organizationId_branchId` ON `members` (`organizationId`, `branchId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_members_organizationId_memberCode` ON `members` (`organizationId`, `memberCode`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_members_organizationId_phone` ON `members` (`organizationId`, `phone`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_members_organizationId_email` ON `members` (`organizationId`, `email`)")

                // 3. Branches table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `branches` (
                        `id` TEXT NOT NULL,
                        `organizationId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `code` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `operatingHours` TEXT NOT NULL,
                        `managerName` TEXT NOT NULL,
                        `memberCount` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_branches_organizationId` ON `branches` (`organizationId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_branches_organizationId_code` ON `branches` (`organizationId`, `code`)")

                // 4. Membership Plans table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `membership_plans` (
                        `id` TEXT NOT NULL,
                        `organizationId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `durationDays` INTEGER NOT NULL,
                        `price` REAL NOT NULL,
                        `registrationFee` REAL NOT NULL,
                        `description` TEXT NOT NULL,
                        `includesPersonalTraining` INTEGER NOT NULL,
                        `includesGroupClasses` INTEGER NOT NULL,
                        `freezeAllowedDays` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_membership_plans_organizationId` ON `membership_plans` (`organizationId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_membership_plans_organizationId_name` ON `membership_plans` (`organizationId`, `name`)")
            }
        }

        /**
         * Schema Migration from v3 to v4:
         * Adds multi-tenant leads table for prospective member tracking,
         * follow-up scheduling, and conversion tracking.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `leads` (
                        `id` TEXT NOT NULL,
                        `organizationId` TEXT NOT NULL,
                        `branchId` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `interestedPlan` TEXT NOT NULL,
                        `nextFollowUp` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `trialDate` TEXT,
                        `estimatedBudget` REAL NOT NULL,
                        `convertedMemberId` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_leads_organizationId` ON `leads` (`organizationId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_leads_organizationId_branchId` ON `leads` (`organizationId`, `branchId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_leads_organizationId_status` ON `leads` (`organizationId`, `status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_leads_organizationId_phone` ON `leads` (`organizationId`, `phone`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_leads_organizationId_fullName` ON `leads` (`organizationId`, `fullName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_leads_organizationId_nextFollowUp` ON `leads` (`organizationId`, `nextFollowUp`)")
            }
        }

        /**
         * Singleton initialization for [AppDatabase].
         */
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * Factory for testing using an in-memory database instance.
         */
        fun createInMemoryDatabase(context: Context): AppDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                AppDatabase::class.java
            )
                .allowMainThreadQueries()
                .build()
        }
    }
}
