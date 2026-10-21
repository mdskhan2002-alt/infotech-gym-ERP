package com.example.ui.navigation

import com.example.data.CurrentUser
import com.example.data.UserRole
import com.example.ui.screens.GymNavDestination
import com.example.ui.screens.GymViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit and Robolectric tests for Navigation Compose routes and active organization state management.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GymNavigationTest {

    private lateinit var viewModel: GymViewModel

    @Before
    fun setup() {
        viewModel = GymViewModel()
    }

    @Test
    fun testGymNavDestination_RouteMapping() {
        assertEquals(GymNavDestination.DASHBOARD, GymNavDestination.fromRoute("dashboard"))
        assertEquals(GymNavDestination.MEMBERS, GymNavDestination.fromRoute("members"))
        assertEquals(GymNavDestination.ATTENDANCE, GymNavDestination.fromRoute("attendance"))
        assertEquals(GymNavDestination.BILLING, GymNavDestination.fromRoute("billing"))
        assertEquals(GymNavDestination.ORGANIZATIONS, GymNavDestination.fromRoute("organizations"))
        assertEquals(GymNavDestination.REVENUE, GymNavDestination.fromRoute("revenue"))
        assertEquals(GymNavDestination.SAAS_ADMIN, GymNavDestination.fromRoute("saas_admin"))
        assertEquals(GymNavDestination.DASHBOARD, GymNavDestination.fromRoute("unknown_route_fallback"))
    }

    @Test
    fun testActiveOrganization_DefaultInitialization() {
        val activeOrgId = viewModel.activeOrganizationId.value
        assertEquals("org_titan", activeOrgId)

        val activeOrg = viewModel.activeOrganization.value
        assertNotNull("Active organization should not be null", activeOrg)
        assertEquals("org_titan", activeOrg?.id)
        assertEquals("Titan Elite Fitness & Gyms", activeOrg?.name)
    }

    @Test
    fun testActiveOrganization_SwitchOrganization() {
        viewModel.selectOrganization("org_iron")

        assertEquals("org_iron", viewModel.activeOrganizationId.value)
        val activeOrg = viewModel.activeOrganization.value
        assertNotNull(activeOrg)
        assertEquals("Iron Core Crossfit Club", activeOrg?.name)
    }

    @Test
    fun testActiveOrganization_BranchScopingOnSwitch() {
        // Initially on titan branch
        viewModel.selectBranch("br_titan_downtown")
        assertEquals("br_titan_downtown", viewModel.selectedBranchId.value)

        // Switching to org_iron should reset branch because br_titan_downtown doesn't belong to iron
        viewModel.selectOrganization("org_iron")
        assertNull("Selected branch should be reset when switching to a different organization", viewModel.selectedBranchId.value)
    }

    @Test
    fun testSwitchUser_UpdatesActiveOrganizationContext() {
        val ironOwner = CurrentUser(
            id = "usr_iron_owner",
            name = "Iron Coach",
            email = "coach@ironcore.in",
            role = UserRole.GYM_OWNER,
            orgId = "org_iron"
        )
        viewModel.switchRole(ironOwner)

        assertEquals("org_iron", viewModel.activeOrganizationId.value)
        assertEquals("Iron Core Crossfit Club", viewModel.activeOrganization.value?.name)
        assertEquals(GymNavDestination.DASHBOARD, viewModel.currentNav.value)
    }
}
