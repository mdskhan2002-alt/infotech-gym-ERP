package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.GymRepository
import com.example.data.local.*
import com.example.ui.screens.AuthViewModel
import com.example.ui.screens.GymViewModel

/**
 * [ViewModelProvider.Factory] implementation to handle dependency injection
 * for ViewModels that require Room Database DAOs and repositories.
 * Enables proper decoupling, testability, and state-preserving navigation
 * between multi-tenant gym management screens.
 */
class GymViewModelFactory(
    private val appDatabase: AppDatabase,
    private val repository: GymRepository = GymRepository()
) : ViewModelProvider.Factory {

    /**
     * Convenience constructor using Application / Activity Context.
     */
    constructor(
        context: Context,
        repository: GymRepository = GymRepository()
    ) : this(
        appDatabase = AppDatabase.getDatabase(context.applicationContext),
        repository = repository
    )

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            GymViewModel::class.java.isAssignableFrom(modelClass) -> {
                val orgDao = appDatabase.organizationDao()
                val memberDao = appDatabase.memberDao()
                val branchDao = appDatabase.branchDao()
                val planDao = appDatabase.membershipPlanDao()
                val membershipDao = appDatabase.membershipDao()
                val leadDao = appDatabase.leadDao()

                val foundationalRoomRepository = FoundationalRoomRepository(
                    organizationDao = orgDao,
                    memberDao = memberDao,
                    branchDao = branchDao,
                    membershipPlanDao = planDao,
                    leadDao = leadDao
                )
                val localMembershipRepository = LocalMembershipRepository(
                    membershipDao = membershipDao
                )
                val databaseBackupManager = DatabaseBackupManager(appDatabase)

                GymViewModel(
                    repository = repository,
                    localMembershipRepository = localMembershipRepository,
                    databaseBackupManager = databaseBackupManager,
                    foundationalRoomRepository = foundationalRoomRepository,
                    organizationDao = orgDao,
                    memberDao = memberDao,
                    branchDao = branchDao,
                    membershipPlanDao = planDao,
                    leadDao = leadDao
                ) as T
            }
            AuthViewModel::class.java.isAssignableFrom(modelClass) -> {
                AuthViewModel() as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}. GymViewModelFactory supports GymViewModel and AuthViewModel.")
        }
    }

    companion object {
        /**
         * Static helper method to obtain a [GymViewModelFactory] using Context.
         */
        fun provideFactory(context: Context): GymViewModelFactory {
            return GymViewModelFactory(context.applicationContext)
        }

        /**
         * Static helper method to obtain a [GymViewModelFactory] using an existing [AppDatabase].
         */
        fun provideFactory(database: AppDatabase): GymViewModelFactory {
            return GymViewModelFactory(database)
        }
    }
}

/**
 * Type alias for standard Room architecture naming convention.
 */
typealias AppViewModelFactory = GymViewModelFactory
typealias RoomViewModelFactory = GymViewModelFactory
