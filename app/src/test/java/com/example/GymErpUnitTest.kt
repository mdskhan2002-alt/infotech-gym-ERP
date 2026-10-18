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

    @Test
    fun testMembershipStatusManagerAuthoritativeRules() {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        sdf.timeZone = MembershipStatusManager.DEFAULT_TIME_ZONE

        val todayCal = java.util.Calendar.getInstance(MembershipStatusManager.DEFAULT_TIME_ZONE)
        val todayStr = sdf.format(todayCal.time)

        val yesterdayCal = java.util.Calendar.getInstance(MembershipStatusManager.DEFAULT_TIME_ZONE).apply {
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayStr = sdf.format(yesterdayCal.time)

        val tomorrowCal = java.util.Calendar.getInstance(MembershipStatusManager.DEFAULT_TIME_ZONE).apply {
            add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrowStr = sdf.format(tomorrowCal.time)

        val nextYearCal = java.util.Calendar.getInstance(MembershipStatusManager.DEFAULT_TIME_ZONE).apply {
            add(java.util.Calendar.YEAR, 1)
        }
        val nextYearStr = sdf.format(nextYearCal.time)

        // Scenario A: Membership expired yesterday -> EXPIRED
        val statusYesterday = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2025-01-01",
            expiryDate = yesterdayStr
        )
        assertEquals(MembershipStatus.EXPIRED, statusYesterday)

        // Scenario B: Membership expires today -> ACTIVE through end of today
        val statusToday = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2025-01-01",
            expiryDate = todayStr
        )
        assertEquals(MembershipStatus.ACTIVE, statusToday)

        // Scenario C: Membership starts tomorrow -> UPCOMING
        val statusUpcoming = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = tomorrowStr,
            expiryDate = nextYearStr
        )
        assertEquals(MembershipStatus.UPCOMING, statusUpcoming)

        // Scenario D: Valid membership within range -> ACTIVE
        val statusValid = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = yesterdayStr,
            expiryDate = tomorrowStr
        )
        assertEquals(MembershipStatus.ACTIVE, statusValid)

        // Scenario E: Stored database status is ACTIVE but expired -> evaluates to EXPIRED
        val legacyStoredActive = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2024-01-01",
            expiryDate = "2024-06-01"
        )
        assertEquals(MembershipStatus.EXPIRED, legacyStoredActive)

        // Scenario F: Frozen and Suspended take priority
        val frozen = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.FROZEN,
            startDate = yesterdayStr,
            expiryDate = tomorrowStr
        )
        assertEquals(MembershipStatus.FROZEN, frozen)

        val suspended = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.SUSPENDED,
            startDate = yesterdayStr,
            expiryDate = tomorrowStr
        )
        assertEquals(MembershipStatus.SUSPENDED, suspended)
    }

    @Test
    fun testMembershipStatusManagerCheckInAccessEvaluation() {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        sdf.timeZone = MembershipStatusManager.DEFAULT_TIME_ZONE

        val yesterdayCal = java.util.Calendar.getInstance(MembershipStatusManager.DEFAULT_TIME_ZONE).apply {
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayStr = sdf.format(yesterdayCal.time)

        val tomorrowCal = java.util.Calendar.getInstance(MembershipStatusManager.DEFAULT_TIME_ZONE).apply {
            add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrowStr = sdf.format(tomorrowCal.time)

        val baseMember = Member(
            id = "test_mem",
            orgId = "org_titan",
            branchId = "br_titan_downtown",
            memberCode = "INF-TEST",
            fullName = "Test User",
            phone = "+91 99999 88888",
            email = "test@example.com",
            joinDate = "2026-01-01",
            planId = "plan_1",
            planName = "Plan",
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2026-01-01",
            expiryDate = tomorrowStr,
            balanceDue = 0.0
        )

        // Active with 0 balance -> Allowed
        val validAccess = MembershipStatusManager.evaluateCheckInAccess(baseMember)
        assertTrue(validAccess.isAllowed)
        assertTrue(validAccess.reason.contains("ACCESS GRANTED"))

        // Active but expired yesterday -> Denied
        val expiredMember = baseMember.copy(expiryDate = yesterdayStr)
        val expiredAccess = MembershipStatusManager.evaluateCheckInAccess(expiredMember)
        assertFalse(expiredAccess.isAllowed)
        assertTrue(expiredAccess.reason.contains("ACCESS DENIED") && expiredAccess.reason.contains("EXPIRED"))

        // Active but with outstanding balance -> Denied
        val duesMember = baseMember.copy(balanceDue = 500.0)
        val duesAccess = MembershipStatusManager.evaluateCheckInAccess(duesMember)
        assertFalse(duesAccess.isAllowed)
        assertTrue(duesAccess.reason.contains("Outstanding dues"))

        // Frozen member with default policy -> Denied
        val frozenMember = baseMember.copy(storedStatus = MembershipStatus.FROZEN)
        val frozenAccess = MembershipStatusManager.evaluateCheckInAccess(frozenMember)
        assertFalse(frozenAccess.isAllowed)
        assertTrue(frozenAccess.reason.contains("FROZEN"))

        // Frozen member with allowAccessDuringFreeze = true -> Allowed
        val policyWithAccess = FreezePolicy(allowAccessDuringFreeze = true)
        val frozenAllowedAccess = MembershipStatusManager.evaluateCheckInAccess(frozenMember, freezePolicy = policyWithAccess)
        assertTrue(frozenAllowedAccess.isAllowed)

        // Upcoming member -> Denied
        val upcomingMember = baseMember.copy(startDate = tomorrowStr)
        val upcomingAccess = MembershipStatusManager.evaluateCheckInAccess(upcomingMember)
        assertFalse(upcomingAccess.isAllowed)
        assertTrue(upcomingAccess.reason.contains("not started yet"))
    }

    @Test
    fun testMonthlyMembershipTrendsAndChurnRateVisualization() {
        val viewModel = com.example.ui.screens.GymViewModel(repository)

        // 6-Month Range
        val trends6M = viewModel.getMonthlyMembershipTrends(monthsCount = 6)
        assertEquals(6, trends6M.size)

        // 12-Month Range
        val trends12M = viewModel.getMonthlyMembershipTrends(monthsCount = 12)
        assertEquals(12, trends12M.size)

        trends6M.forEach { trend ->
            assertTrue("Month label should not be blank", trend.monthLabel.isNotBlank())
            assertTrue("Full label should not be blank", trend.fullLabel.isNotBlank())
            assertTrue("Active members should be positive", trend.activeMembers > 0)
            assertTrue("New members should be non-negative", trend.newMembers >= 0)
            assertTrue("Churned members should be non-negative", trend.churnedMembers >= 0)
            assertTrue("Churn rate should be between 0% and 100%", trend.churnRate in 0.0..100.0)
            assertTrue("Retention rate should be between 0% and 100%", trend.retentionRate in 0.0..100.0)
            assertEquals("Net growth must equal new - churned", trend.newMembers - trend.churnedMembers, trend.netGrowth)
        }

        // Branch filtering
        val downtownTrends = viewModel.getMonthlyMembershipTrends(branchId = "br_titan_downtown", monthsCount = 6)
        assertEquals(6, downtownTrends.size)
        // Scoped branch volume should be lower than multi-center total
        assertTrue(downtownTrends.first().activeMembers <= trends6M.first().activeMembers)
    }

    @Test
    fun testSelfServiceQrCheckInValidation() {
        val viewModel = com.example.ui.screens.GymViewModel(repository)

        // Case 1: Active member with valid membership and 0 balance dues
        val activeResult = viewModel.validateAndProcessQrCheckIn("INF-1001")
        assertTrue("Active member must be granted access", activeResult.isAllowed)
        assertTrue(activeResult.reason.contains("ACCESS GRANTED"))
        assertEquals("Rahul Malhotra", activeResult.memberName)

        // Verify attendance record was logged with "Self-Service QR Scan" method
        val latestAttendance = repository.attendance.value.first()
        assertEquals("INF-1001", latestAttendance.memberCode)
        assertEquals("Self-Service QR Scan", latestAttendance.method)

        // Case 2: Expired member (INF-1006 storedStatus=ACTIVE, but expired in 2025)
        val expiredResult = viewModel.validateAndProcessQrCheckIn("INF-1006")
        assertFalse("Expired member must be denied entry", expiredResult.isAllowed)
        assertTrue(expiredResult.reason.contains("ACCESS DENIED") && expiredResult.reason.contains("EXPIRED"))
        assertEquals(MembershipStatus.EXPIRED, expiredResult.effectiveStatus)

        // Case 3: Member with outstanding dues (INF-1002 balanceDue = 1500)
        val duesResult = viewModel.validateAndProcessQrCheckIn("INF-1002")
        assertFalse("Member with dues must be denied access", duesResult.isAllowed)
        assertTrue(duesResult.reason.contains("Outstanding dues"))

        // Case 4: Frozen member (INF-1005)
        val frozenResult = viewModel.validateAndProcessQrCheckIn("INF-1005")
        assertFalse("Frozen member must be denied access", frozenResult.isAllowed)
        assertTrue(frozenResult.reason.contains("FROZEN"))

        // Case 5: Unrecognized / Fake QR pass
        val fakeResult = viewModel.validateAndProcessQrCheckIn("FAKE-QR-TOKEN-999")
        assertFalse("Fake QR code must be rejected", fakeResult.isAllowed)
        assertTrue(fakeResult.reason.contains("Unrecognized QR pass"))
    }

    @Test
    fun testSecureMemberPortalApiServiceAuthorizedAndAuthoritativeStatus() {
        val service: MemberPortalApiService = SecureMemberPortalApiServiceImpl(repository)

        val activeMemberContext = MemberSecurityContext(
            userId = "usr_mem_1",
            memberId = "mem_101",
            role = UserRole.MEMBER,
            orgId = "org_titan",
            authToken = "valid_bearer_token"
        )

        // Authorized member fetches their own status
        val statusResult = kotlinx.coroutines.runBlocking {
            service.getMembershipStatus(activeMemberContext, "mem_101")
        }
        assertTrue("Authorized member request must succeed", statusResult.isSuccess)
        val summary = statusResult.getOrThrow()
        assertEquals("Rahul Malhotra", summary.fullName)
        assertEquals(MembershipStatus.ACTIVE, summary.effectiveStatus)
        assertFalse(summary.isExpired)
        assertTrue(summary.daysUntilExpiry > 0)
        assertTrue(summary.isEligibleForAccess)

        // Authorized member fetches their own history
        val historyResult = kotlinx.coroutines.runBlocking {
            service.getMembershipHistory(activeMemberContext, "mem_101")
        }
        assertTrue(historyResult.isSuccess)
        val history = historyResult.getOrThrow()
        assertEquals("mem_101", history.memberId)
        assertTrue(history.attendanceHistory.all { it.memberId == "mem_101" })
        assertTrue(history.invoiceHistory.all { it.memberId == "mem_101" })
    }

    @Test
    fun testSecureMemberPortalApiServiceExpiredMemberStatus() {
        val service: MemberPortalApiService = SecureMemberPortalApiServiceImpl(repository)

        // Member 106 has storedStatus=ACTIVE in DB, but expiry date was in 2025
        val expiredMemberContext = MemberSecurityContext(
            userId = "usr_mem_6",
            memberId = "mem_106",
            role = UserRole.MEMBER,
            orgId = "org_titan",
            authToken = "valid_bearer_token"
        )

        val statusResult = kotlinx.coroutines.runBlocking {
            service.getMembershipStatus(expiredMemberContext, "mem_106")
        }
        assertTrue(statusResult.isSuccess)
        val summary = statusResult.getOrThrow()

        // Authoritatively evaluated by MembershipStatusManager as EXPIRED
        assertEquals(MembershipStatus.EXPIRED, summary.effectiveStatus)
        assertTrue("isExpired must be true for past expiry", summary.isExpired)
        assertTrue("daysUntilExpiry must be negative", summary.daysUntilExpiry < 0)
        assertFalse("Expired member must not be eligible for turnstile access", summary.isEligibleForAccess)
        assertTrue(summary.accessValidationReason.contains("EXPIRED"))
    }

    @Test
    fun testSecureMemberPortalApiServiceSecurityAndIdorProtection() {
        val service: MemberPortalApiService = SecureMemberPortalApiServiceImpl(repository)

        val memberAContext = MemberSecurityContext(
            userId = "usr_mem_1",
            memberId = "mem_101",
            role = UserRole.MEMBER,
            orgId = "org_titan",
            authToken = "valid_token_a"
        )

        // IDOR Attack: Member A attempting to access Member B's ("mem_106") private data
        val idorStatusResult = kotlinx.coroutines.runBlocking {
            service.getMembershipStatus(memberAContext, "mem_106")
        }
        assertTrue("IDOR request must fail", idorStatusResult.isFailure)
        assertTrue(
            "Exception must be AuthorizationSecurityException",
            idorStatusResult.exceptionOrNull() is AuthorizationSecurityException
        )
        assertTrue(idorStatusResult.exceptionOrNull()?.message?.contains("IDOR") == true)

        val idorHistoryResult = kotlinx.coroutines.runBlocking {
            service.getMembershipHistory(memberAContext, "mem_106")
        }
        assertTrue(idorHistoryResult.isFailure)

        // Missing / Blank Auth Token (401 Unauthorized)
        val unauthenticatedContext = memberAContext.copy(authToken = "")
        val unauthResult = kotlinx.coroutines.runBlocking {
            service.getMembershipStatus(unauthenticatedContext, "mem_101")
        }
        assertTrue(unauthResult.isFailure)
        assertTrue(unauthResult.exceptionOrNull() is AuthenticationSecurityException)

        // Cross-Tenant Access Violation (403 Forbidden)
        val crossTenantContext = memberAContext.copy(orgId = "org_competitor_gym")
        val crossTenantResult = kotlinx.coroutines.runBlocking {
            service.getMembershipStatus(crossTenantContext, "mem_101")
        }
        assertTrue(crossTenantResult.isFailure)
        assertTrue(crossTenantResult.exceptionOrNull() is TenantIsolationSecurityException)
    }
}




