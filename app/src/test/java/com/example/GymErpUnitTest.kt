package com.example

import com.example.data.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class GymErpUnitTest {

    private lateinit var repository: GymRepository

    @Before
    fun setup() {
        repository = GymRepository()
    }

    @Test
    fun testInitialOrganizationsAndBranches() {
        val orgs = repository.organizations.value
        assertEquals(2, orgs.size)
        assertEquals("Titan Elite Fitness & Gyms", orgs[0].name)

        val branches = repository.branches.value
        assertTrue(branches.any { it.code == "TITAN-DT" })
    }

    @Test
    fun testMemberRegistrationGeneratesInvoice() {
        val plan = repository.membershipPlans.value.first()
        val initialMembersCount = repository.members.value.size
        val initialInvoicesCount = repository.invoices.value.size

        val result = repository.addMember(
            fullName = "Kavita Rao",
            phone = "+91 98000 11122",
            email = "kavita.rao@example.com",
            plan = plan,
            branchId = "br_titan_downtown",
            gender = "Female"
        )

        assertTrue(result.first)
        assertEquals(initialMembersCount + 1, repository.members.value.size)
        assertEquals(initialInvoicesCount + 1, repository.invoices.value.size)

        val newMember = repository.members.value.first { it.fullName == "Kavita Rao" }
        assertEquals("Kavita Rao", newMember.fullName)

        val generatedInvoice = repository.invoices.value.first()
        assertEquals(newMember.fullName, generatedInvoice.memberName)
        assertEquals("Paid", generatedInvoice.status)
    }

    @Test
    fun testCheckInAccessControlAndAuthoritativeExpiry() {
        // Active member with 0 dues
        val activeResult = repository.recordCheckIn("INF-1001")
        assertTrue(activeResult.first)
        assertTrue(activeResult.second.contains("ACCESS GRANTED"))

        // Expired member
        val expiredResult = repository.recordCheckIn("INF-1003")
        assertFalse(expiredResult.first)
        assertTrue(expiredResult.second.contains("ACCESS DENIED") && expiredResult.second.contains("EXPIRED"))

        // Frozen member
        val frozenResult = repository.recordCheckIn("INF-1005")
        assertFalse(frozenResult.first)
        assertTrue(frozenResult.second.contains("ACCESS DENIED") && frozenResult.second.contains("FROZEN"))

        // Active member with outstanding dues (> 0)
        val duesResult = repository.recordCheckIn("INF-1002")
        assertFalse(duesResult.first)
        assertTrue(duesResult.second.contains("Outstanding dues"))

        // Legacy record marked storedStatus=ACTIVE but expiryDate is in the past
        // Must evaluate to EXPIRED authoritatively!
        val legacyExpired = repository.recordCheckIn("INF-1006")
        assertFalse(legacyExpired.first)
        assertTrue(legacyExpired.second.contains("EXPIRED"))
    }

    @Test
    fun testDuplicateCheckInPrevention() {
        // First check in
        val firstCheckIn = repository.recordCheckIn("INF-1001")
        assertTrue(firstCheckIn.first)

        // Immediate second check in (double tap within 3 minutes)
        val duplicateAttempt = repository.recordCheckIn("INF-1001")
        assertFalse(duplicateAttempt.first)
        assertTrue(duplicateAttempt.second.contains("CHECK-IN ALREADY LOGGED"))
    }

    @Test
    fun testLeadStageUpdate() {
        val newLead = repository.addLead(
            fullName = "Anand Mehra",
            phone = "+91 97777 66666",
            email = "anand@test.com",
            source = "Google Ads",
            plan = "Annual All-Access Platinum",
            notes = "Wants trial session"
        )
        assertEquals(LeadStage.NEW, newLead.stage)

        repository.updateLeadStage(newLead.id, LeadStage.TRIAL_BOOKED)
        val updated = repository.leads.value.find { it.id == newLead.id }
        assertNotNull(updated)
        assertEquals(LeadStage.TRIAL_BOOKED, updated?.stage)
    }

    @Test
    fun testClassBookingCapacityGuard() {
        val cls = repository.classes.value.first()
        val initialCount = cls.bookedCount

        val res = repository.bookClass(cls.id, "Test User")
        assertTrue(res.first)

        val updated = repository.classes.value.find { it.id == cls.id }
        assertEquals(initialCount + 1, updated?.bookedCount)
    }

    @Test
    fun testAudioTranscriptionModelSpec() {
        val audioService = AudioTranscriptionService()
        assertEquals("gemini-3.5-transcribe", AudioTranscriptionService.MODEL_NAME)

        val record = TranscriptionRecord(
            durationSeconds = 5,
            transcribedText = "Check in member Vikram Singh",
            modelUsed = AudioTranscriptionService.MODEL_NAME,
            isSuccess = true
        )

        assertEquals("gemini-3.5-transcribe", record.modelUsed)
        assertTrue(record.isSuccess)
        assertEquals("Check in member Vikram Singh", record.transcribedText)
        assertEquals(5, record.durationSeconds)
    }

    @Test
    fun testViewModelAudioTranscriptionWorkflow() {
        val viewModel = com.example.ui.screens.GymViewModel(repository)
        assertEquals(2, viewModel.transcriptionHistory.value.size)

        var resultText = ""
        viewModel.transcribeSampleAudioPrompt("Give me a revenue summary") { transcribed ->
            resultText = transcribed
        }

        assertEquals("gemini-3.5-transcribe", viewModel.lastTranscription.value?.modelUsed)
        assertEquals(3, viewModel.transcriptionHistory.value.size)
        assertEquals("Give me a revenue summary", viewModel.lastTranscription.value?.transcribedText)
    }

    @Test
    fun testRoomMembershipEntityStatusCalculation() {
        val activeEntity = com.example.data.local.MembershipEntity(
            id = "test_mem_1",
            orgId = "org_titan",
            branchId = "br_titan_downtown",
            memberCode = "INF-2001",
            fullName = "Ananya Sharma",
            phone = "+91 98765 00000",
            email = "ananya@test.com",
            joinDate = "2026-01-01",
            planId = "plan_quarterly",
            planName = "Quarterly Fitness Pass",
            storedStatus = "ACTIVE",
            startDate = "2026-01-01",
            expiryDate = "2027-01-01",
            balanceDue = 0.0
        )
        // With future expiry, effective status must be ACTIVE
        assertEquals(MembershipStatus.ACTIVE, activeEntity.calculateEffectiveStatus())
        assertTrue(activeEntity.isEligibleForCheckIn())

        val expiredEntity = com.example.data.local.MembershipEntity(
            id = "test_mem_2",
            orgId = "org_titan",
            branchId = "br_titan_downtown",
            memberCode = "INF-2002",
            fullName = "Rohan Varma",
            phone = "+91 98765 11111",
            email = "rohan@test.com",
            joinDate = "2025-01-01",
            planId = "plan_quarterly",
            planName = "Quarterly Fitness Pass",
            storedStatus = "ACTIVE", // Stored status claims ACTIVE
            startDate = "2025-01-01",
            expiryDate = "2025-04-01", // But expired in past!
            balanceDue = 0.0
        )
        // Must calculate as EXPIRED authoritatively!
        assertEquals(MembershipStatus.EXPIRED, expiredEntity.calculateEffectiveStatus())
        assertFalse(expiredEntity.isEligibleForCheckIn())

        val frozenEntity = activeEntity.copy(storedStatus = "FROZEN")
        assertEquals(MembershipStatus.FROZEN, frozenEntity.calculateEffectiveStatus())
        assertFalse(frozenEntity.isEligibleForCheckIn())

        val suspendedEntity = activeEntity.copy(storedStatus = "SUSPENDED")
        assertEquals(MembershipStatus.SUSPENDED, suspendedEntity.calculateEffectiveStatus())
        assertFalse(suspendedEntity.isEligibleForCheckIn())
    }

    @Test
    fun testViewModelAuthoritativeMembershipStatusCalculation() {
        val viewModel = com.example.ui.screens.GymViewModel(repository)

        // Case 1: Stored ACTIVE but expired in the past
        val statusExpired = viewModel.calculateMembershipStatus(
            storedStatus = MembershipStatus.ACTIVE,
            expiryDate = "2025-10-01"
        )
        assertEquals(MembershipStatus.EXPIRED, statusExpired)

        // Case 2: Stored ACTIVE with future expiry
        val statusActive = viewModel.calculateMembershipStatus(
            storedStatus = MembershipStatus.ACTIVE,
            expiryDate = "2027-10-01"
        )
        assertEquals(MembershipStatus.ACTIVE, statusActive)

        // Case 3: Stored FROZEN with future expiry
        val statusFrozen = viewModel.calculateMembershipStatus(
            storedStatus = MembershipStatus.FROZEN,
            expiryDate = "2027-10-01"
        )
        assertEquals(MembershipStatus.FROZEN, statusFrozen)

        // Case 4: Stored SUSPENDED
        val statusSuspended = viewModel.calculateMembershipStatus(
            storedStatus = MembershipStatus.SUSPENDED,
            expiryDate = "2027-10-01"
        )
        assertEquals(MembershipStatus.SUSPENDED, statusSuspended)

        // Access evaluation for active member with 0 dues
        val activeMember = repository.members.value.first { it.memberCode == "INF-1001" }
        val accessResultActive = viewModel.evaluateMembershipAccess(activeMember)
        assertTrue(accessResultActive.first)
        assertTrue(accessResultActive.second.contains("ACCESS GRANTED"))

        // Access evaluation for legacy expired member INF-1006 (storedStatus=ACTIVE, expiry in past)
        val legacyExpiredMember = repository.members.value.first { it.memberCode == "INF-1006" }
        val accessResultExpired = viewModel.evaluateMembershipAccess(legacyExpiredMember)
        assertFalse(accessResultExpired.first)
        assertTrue(accessResultExpired.second.contains("ACCESS DENIED") && accessResultExpired.second.contains("EXPIRED"))
    }
}

