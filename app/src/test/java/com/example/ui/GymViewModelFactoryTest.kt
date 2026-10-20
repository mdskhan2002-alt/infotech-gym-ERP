package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.ui.screens.AuthViewModel
import com.example.ui.screens.GymViewModel
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit and Robolectric tests for [GymViewModelFactory].
 * Verifies dependency injection of Room Database DAOs and repositories
 * into ViewModels for multi-tenant gym management.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GymViewModelFactoryTest {

    private lateinit var database: AppDatabase
    private lateinit var factory: GymViewModelFactory

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = AppDatabase.createInMemoryDatabase(context)
        factory = GymViewModelFactory(database)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun testFactory_CreatesGymViewModelWithRoomDaos() {
        val viewModel = factory.create(GymViewModel::class.java)
        assertNotNull("GymViewModel should be instantiated", viewModel)
        assertNotNull("LocalMembershipRepository should be injected", viewModel.localMembershipRepository)
        assertNotNull("DatabaseBackupManager should be injected", viewModel.databaseBackupManager)
        assertNotNull("FoundationalRoomRepository should be injected", viewModel.foundationalRoomRepository)
        assertNotNull("OrganizationDao should be injected", viewModel.organizationDao)
        assertNotNull("MemberDao should be injected", viewModel.memberDao)
        assertNotNull("BranchDao should be injected", viewModel.branchDao)
        assertNotNull("MembershipPlanDao should be injected", viewModel.membershipPlanDao)
    }

    @Test
    fun testFactory_CreatesAuthViewModel() {
        val authViewModel = factory.create(AuthViewModel::class.java)
        assertNotNull("AuthViewModel should be instantiated", authViewModel)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testFactory_UnknownViewModel_ThrowsIllegalArgumentException() {
        class UnknownViewModel : ViewModel()
        factory.create(UnknownViewModel::class.java)
    }

    @Test
    fun testFactory_ContextConstructorAndHelper() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helperFactory = GymViewModelFactory.provideFactory(context)
        val viewModel = helperFactory.create(GymViewModel::class.java)
        assertNotNull(viewModel)
    }
}
