package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Main Room Database for Infotech Gym ERP.
 */
@Database(
    entities = [MembershipEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GymAppDatabase : RoomDatabase() {

    abstract fun membershipDao(): MembershipDao

    companion object {
        @Volatile
        private var INSTANCE: GymAppDatabase? = null

        fun getDatabase(context: Context): GymAppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GymAppDatabase::class.java,
                    "infotech_gym_erp.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
