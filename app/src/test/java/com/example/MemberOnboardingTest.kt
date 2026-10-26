package com.example

import com.example.data.MembershipPlan
import com.example.data.MembershipStatus
import com.example.ui.screens.GymNavDestination
import com.example.ui.screens.GymViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit tests for the Member Onboarding Form data entry workflow,
 * contact details, emergency contacts, plan selection, and Room/Repository persistence.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemberOnboardingTest {

    private lateinit var viewModel: GymViewModel

    @Before
    fun setup() {
        viewModel = GymViewModel()
    }

    @Test
    fun testMemberOnboarding_NavRouteMapping() {
        assertEquals(
            GymNavDestination.MEMBER_ONBOARDING,
            GymNavDestination.fromRoute("member_onboarding")
        )
        assertEquals("Member Onboarding", GymNavDestination.MEMBER_ONBOARDING.title)
    }

    @Test
    fun testOnboardNewMember_WithEmergencyContactAndPlanSelection() {
        viewModel.selectOrganization("org_titan")
        val availablePlans = viewModel.membershipPlans.value
        val selectedPlan = availablePlans.find { it.name.contains("Annual", ignoreCase = true) }
            ?: availablePlans.first()

        val initialCount = viewModel.members.value.size

        // Execute comprehensive onboarding with contact info, emergency contacts & plan
        val (success, createdMember) = viewModel.onboardNewMember(
            fullName = "Ananya Sharma",
            phone = "+91 98111 22233",
            email = "ananya.sharma@example.com",
            plan = selectedPlan,
            branchId = "br_titan_downtown",
            gender = "Female",
            emergencyContactName = "Ramesh Sharma",
            emergencyContactPhone = "+91 98222 33344",
            emergencyRelationship = "Parent",
            whatsappConsent = true,
            assignedTrainerId = "trn_2",
            assignedTrainerName = "Priya Sen",
            startDate = "2026-11-01"
        )

        assertTrue("Onboarding operation should succeed", success)
        assertNotNull("Created member should not be null", createdMember)
        assertEquals(initialCount + 1, viewModel.members.value.size)

        // Verify Contact Information
        assertEquals("Ananya Sharma", createdMember?.fullName)
        assertEquals("+91 98111 22233", createdMember?.phone)
        assertEquals("ananya.sharma@example.com", createdMember?.email)
        assertEquals("Female", createdMember?.gender)
        assertTrue("WhatsApp consent must be true", createdMember?.whatsappConsent == true)

        // Verify Emergency Contact Details
        assertNotNull(createdMember?.emergencyContact)
        assertTrue(
            "Emergency contact string must contain emergency name",
            createdMember!!.emergencyContact.contains("Ramesh Sharma")
        )
        assertTrue(
            "Emergency contact string must contain relationship",
            createdMember.emergencyContact.contains("Parent")
        )
        assertTrue(
            "Emergency contact string must contain emergency phone",
            createdMember.emergencyContact.contains("+91 98222 33344")
        )

        // Verify Membership Plan Details
        assertEquals(selectedPlan.id, createdMember.planId)
        assertEquals(selectedPlan.name, createdMember.planName)
        assertEquals("2026-11-01", createdMember.startDate)
        assertTrue("Member should be marked active", createdMember.storedStatus == MembershipStatus.ACTIVE)
        assertTrue("Member code should start with INF-", createdMember.memberCode.startsWith("INF-"))

        // Verify Trainer Assignment & Workload Sync
        assertEquals("trn_2", createdMember.assignedTrainerId)
        assertEquals("Priya Sen", createdMember.assignedTrainerName)
    }

    @Test
    fun testOnboardNewMember_GeneratesRegistrationInvoice() {
        viewModel.selectOrganization("org_titan")
        val plan = viewModel.membershipPlans.value.first()
        val initialInvoicesCount = viewModel.repository.invoices.value.size

        val (success, member) = viewModel.onboardNewMember(
            fullName = "Vikram Aditya",
            phone = "+91 98444 55566",
            email = "vikram.aditya@example.com",
            plan = plan,
            branchId = "br_titan_downtown",
            gender = "Male",
            emergencyContactName = "Kavita Aditya",
            emergencyContactPhone = "+91 98555 66677",
            emergencyRelationship = "Spouse"
        )

        assertTrue(success)
        assertNotNull(member)

        val updatedInvoices = viewModel.repository.invoices.value
        assertEquals(initialInvoicesCount + 1, updatedInvoices.size)

        val generatedInvoice = updatedInvoices.find { it.memberId == member?.id }
        assertNotNull("Generated invoice should exist for onboarded member", generatedInvoice)
        assertEquals("Paid", generatedInvoice?.status)
        assertEquals(plan.price, generatedInvoice!!.amount, 0.01)
    }

    @Test
    fun testOnboardNewMember_BackwardCompatibilityWithAddNewMember() {
        viewModel.selectOrganization("org_titan")
        val plan = viewModel.membershipPlans.value.first()
        val initialCount = viewModel.members.value.size

        viewModel.addNewMember(
            name = "Test Quick Member",
            phone = "+91 98999 00011",
            email = "quick@gym.local",
            plan = plan,
            branchId = "br_titan_downtown",
            gender = "Male"
        )

        assertEquals(initialCount + 1, viewModel.members.value.size)
        val added = viewModel.members.value.find { it.fullName == "Test Quick Member" }
        assertNotNull(added)
        assertEquals(plan.name, added?.planName)
    }
}
