package com.example

import com.example.data.BillingCycle
import com.example.data.Member
import com.example.data.MembershipPlan
import com.example.data.MembershipStatus
import com.example.data.Trainer
import com.example.ui.screens.GymNavDestination
import com.example.ui.screens.GymViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit tests for Trainer-Member Assignment,
 * branch-scoped relationships, workload synchronization, and navigation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrainerAssignmentTest {

    private lateinit var viewModel: GymViewModel

    @Before
    fun setup() {
        viewModel = GymViewModel()
    }

    @Test
    fun testTrainerAssignment_RouteMapping() {
        assertEquals(
            GymNavDestination.TRAINER_ASSIGNMENTS,
            GymNavDestination.fromRoute("trainer_assignments")
        )
        assertEquals("Trainer Assignments", GymNavDestination.TRAINER_ASSIGNMENTS.title)
    }

    @Test
    fun testActiveTrainerRelationships_ScopedToOrganization() {
        viewModel.selectOrganization("org_titan")
        val titanRelationships = viewModel.getTrainerMemberRelationships()
        assertTrue("Titan gym should have active trainer-member pairings", titanRelationships.isNotEmpty())

        titanRelationships.forEach { pairing ->
            assertNotNull("Member code should not be empty", pairing.memberCode)
            assertTrue("Trainer ID should not be empty", pairing.trainerId.isNotBlank())
            assertTrue("Trainer name should not be empty", pairing.trainerName.isNotBlank())
        }
    }

    @Test
    fun testActiveTrainerRelationships_FilteredByBranch() {
        viewModel.selectOrganization("org_titan")
        val allTitanRelationships = viewModel.getTrainerMemberRelationships()

        val downtownPairings = viewModel.getTrainerMemberRelationships(branchId = "br_titan_downtown")
        val uptownPairings = viewModel.getTrainerMemberRelationships(branchId = "br_titan_uptown")

        assertTrue("Downtown branch pairings should be <= total org pairings",
            downtownPairings.size <= allTitanRelationships.size)

        downtownPairings.forEach { pairing ->
            assertEquals("br_titan_downtown", pairing.branchId)
        }

        uptownPairings.forEach { pairing ->
            assertEquals("br_titan_uptown", pairing.branchId)
        }
    }

    @Test
    fun testAssignTrainerToMember_UpdatesMemberAndTrainerClientCount() {
        viewModel.selectOrganization("org_titan")

        // Find an unassigned member or take mem_108
        val membersBefore = viewModel.members.value
        val memberToAssign = membersBefore.find { it.assignedTrainerId.isNullOrBlank() }
            ?: membersBefore.first()

        val trainerToAssign = viewModel.trainers.value.find { it.id == "trn_1" }
        assertNotNull("Trainer trn_1 should exist", trainerToAssign)

        val initialTrainerClientCount = viewModel.trainers.value.find { it.id == "trn_1" }?.assignedMembersCount ?: 0

        // Assign trainer
        val (success, message) = viewModel.assignTrainerToMember(
            memberId = memberToAssign.id,
            trainerId = "trn_1",
            trainerName = "Rohit Verma",
            ptFocusGoal = "Hypertrophy & Strength"
        )

        assertTrue("Assignment operation should succeed", success)
        assertTrue("Message should indicate coach assigned", message.contains("Assigned coach"))

        // Verify member state
        val updatedMember = viewModel.members.value.find { it.id == memberToAssign.id }
        assertNotNull(updatedMember)
        assertEquals("trn_1", updatedMember?.assignedTrainerId)
        assertEquals("Rohit Verma", updatedMember?.assignedTrainerName)

        // Verify trainer workload synchronization
        val updatedTrainer = viewModel.trainers.value.find { it.id == "trn_1" }
        assertNotNull(updatedTrainer)
        val expectedCount = viewModel.members.value.count { it.assignedTrainerId == "trn_1" }
        assertEquals(expectedCount, updatedTrainer?.assignedMembersCount)
    }

    @Test
    fun testUnassignTrainerFromMember() {
        viewModel.selectOrganization("org_titan")

        // First ensure a member is assigned
        val member = viewModel.members.value.first()
        viewModel.assignTrainerToMember(member.id, "trn_2", "Priya Sen")

        assertEquals("trn_2", viewModel.members.value.find { it.id == member.id }?.assignedTrainerId)

        // Now unassign
        val (success, message) = viewModel.assignTrainerToMember(member.id, null, null)
        assertTrue("Unassign operation should succeed", success)
        assertTrue("Message should indicate unassigned", message.contains("Unassigned coach"))

        val unassignedMember = viewModel.members.value.find { it.id == member.id }
        assertNull(unassignedMember?.assignedTrainerId)
        assertNull(unassignedMember?.assignedTrainerName)
    }

    @Test
    fun testGetUnassignedMembers_FiltersCorrectly() {
        viewModel.selectOrganization("org_titan")
        val unassigned = viewModel.getUnassignedMembers()
        unassigned.forEach {
            assertTrue("Unassigned member must have null or empty assignedTrainerId",
                it.assignedTrainerId.isNullOrBlank())
        }
    }
}
