package com.example.domain

import com.example.data.FreezePolicy
import com.example.data.Member
import com.example.data.MembershipPlan
import com.example.data.MembershipStatus
import com.example.data.MembershipStatusManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Authoritative unit tests for MembershipStatusManager covering Scenarios A through I:
 *
 * - Scenario A: Membership expired yesterday -> EXPIRED, check-in rejected.
 * - Scenario B: Membership expires today -> ACTIVE through end of today, check-in allowed.
 * - Scenario C: Membership starts tomorrow -> UPCOMING, check-in rejected.
 * - Scenario D: Active membership within valid date range -> ACTIVE, check-in allowed.
 * - Scenario E: Stored database status is ACTIVE but expiry is in the past -> EXPIRED, check-in rejected, flagged as stale.
 * - Scenario F: Frozen membership with default policy -> FROZEN, check-in rejected.
 * - Scenario G: Frozen membership with custom policy allowing access -> FROZEN, check-in allowed.
 * - Scenario H: Revoked or deleted member -> SUSPENDED, check-in rejected.
 * - Scenario I: Timezone boundary testing: Expiration occurs strictly after 23:59:59.999 in the gym's timezone.
 */
class MembershipStatusManagerTest {

    private val kolkataTz: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
    private val newYorkTz: TimeZone = TimeZone.getTimeZone("America/New_York")

    private fun createSampleMember(
        id: String = "mem_test",
        memberCode: String = "INF-T001",
        fullName: String = "Vikram Sharma",
        storedStatus: MembershipStatus = MembershipStatus.ACTIVE,
        startDate: String = "2026-01-01",
        expiryDate: String = "2026-12-31",
        balanceDue: Double = 0.0
    ): Member {
        return Member(
            id = id,
            orgId = "org_titan",
            branchId = "br_titan_downtown",
            memberCode = memberCode,
            fullName = fullName,
            phone = "+91 98765 43210",
            email = "vikram@example.com",
            joinDate = "2026-01-01",
            planId = "plan_platinum",
            planName = "Platinum Annual",
            storedStatus = storedStatus,
            startDate = startDate,
            expiryDate = expiryDate,
            balanceDue = balanceDue
        )
    }

    private fun getDateFormat(tz: TimeZone): SimpleDateFormat {
        return SimpleDateFormat(MembershipStatusManager.DATE_FORMAT, Locale.US).apply {
            timeZone = tz
        }
    }

    @Test
    fun testScenarioA_MembershipExpiresYesterday_EvaluatesToExpiredAndRejectsCheckIn() {
        val sdf = getDateFormat(kolkataTz)
        val cal = Calendar.getInstance(kolkataTz).apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayStr = sdf.format(cal.time)

        val status = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2025-01-01",
            expiryDate = yesterdayStr,
            timeZone = kolkataTz
        )
        assertEquals(MembershipStatus.EXPIRED, status)

        val member = createSampleMember(expiryDate = yesterdayStr)
        val access = MembershipStatusManager.evaluateCheckInAccess(member, timeZone = kolkataTz)
        assertFalse("Check-in must be rejected for expired member", access.isAllowed)
        assertEquals(MembershipStatus.EXPIRED, access.effectiveStatus)
        assertTrue(access.reason.contains("EXPIRED"))
        assertTrue(access.reason.contains("ACCESS DENIED"))
    }

    @Test
    fun testScenarioB_MembershipExpiresToday_RemainsActiveThroughEndOfDayAndAllowsCheckIn() {
        val sdf = getDateFormat(kolkataTz)
        val todayStr = sdf.format(Calendar.getInstance(kolkataTz).time)

        val status = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2025-01-01",
            expiryDate = todayStr,
            timeZone = kolkataTz
        )
        assertEquals("Membership expiring today must remain ACTIVE through end of today", MembershipStatus.ACTIVE, status)

        val member = createSampleMember(expiryDate = todayStr, balanceDue = 0.0)
        val access = MembershipStatusManager.evaluateCheckInAccess(member, timeZone = kolkataTz)
        assertTrue("Check-in must be allowed on the day of expiry", access.isAllowed)
        assertEquals(MembershipStatus.ACTIVE, access.effectiveStatus)
        assertTrue(access.reason.contains("ACCESS GRANTED"))
    }

    @Test
    fun testScenarioC_MembershipStartsTomorrow_EvaluatesToUpcomingAndRejectsCheckIn() {
        val sdf = getDateFormat(kolkataTz)
        val tomorrowCal = Calendar.getInstance(kolkataTz).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrowStr = sdf.format(tomorrowCal.time)
        val nextYearCal = Calendar.getInstance(kolkataTz).apply {
            add(Calendar.YEAR, 1)
        }
        val nextYearStr = sdf.format(nextYearCal.time)

        val status = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = tomorrowStr,
            expiryDate = nextYearStr,
            timeZone = kolkataTz
        )
        assertEquals("Future start date must evaluate to UPCOMING", MembershipStatus.UPCOMING, status)

        val member = createSampleMember(startDate = tomorrowStr, expiryDate = nextYearStr)
        val access = MembershipStatusManager.evaluateCheckInAccess(member, timeZone = kolkataTz)
        assertFalse("Check-in must be denied for upcoming memberships", access.isAllowed)
        assertEquals(MembershipStatus.UPCOMING, access.effectiveStatus)
        assertTrue(access.reason.contains("not started yet"))
        assertTrue(access.reason.contains("ACCESS DENIED"))
    }

    @Test
    fun testScenarioD_MembershipActiveWithinValidityPeriod_AllowsCheckIn() {
        val sdf = getDateFormat(kolkataTz)
        val yesterdayCal = Calendar.getInstance(kolkataTz).apply { add(Calendar.DAY_OF_YEAR, -5) }
        val tomorrowCal = Calendar.getInstance(kolkataTz).apply { add(Calendar.DAY_OF_YEAR, 30) }

        val status = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = sdf.format(yesterdayCal.time),
            expiryDate = sdf.format(tomorrowCal.time),
            timeZone = kolkataTz
        )
        assertEquals(MembershipStatus.ACTIVE, status)

        val member = createSampleMember(
            startDate = sdf.format(yesterdayCal.time),
            expiryDate = sdf.format(tomorrowCal.time),
            balanceDue = 0.0
        )
        val access = MembershipStatusManager.evaluateCheckInAccess(member, timeZone = kolkataTz)
        assertTrue(access.isAllowed)
        assertEquals(MembershipStatus.ACTIVE, access.effectiveStatus)
        assertTrue(access.reason.contains("ACCESS GRANTED"))
    }

    @Test
    fun testScenarioE_StoredActiveWithPastExpiry_AuthoritativelyEvaluatesToExpiredAndStaleReconciliation() {
        // Legacy dirty record: storedStatus is explicitly ACTIVE in database, but expiry date is long past
        val legacyMember = createSampleMember(
            memberCode = "INF-LEGACY-01",
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2024-01-01",
            expiryDate = "2024-06-01"
        )

        val authoritativeStatus = MembershipStatusManager.calculateStatus(
            storedStatus = legacyMember.storedStatus,
            startDate = legacyMember.startDate,
            expiryDate = legacyMember.expiryDate,
            timeZone = kolkataTz
        )
        assertEquals(
            "Authoritative calculation must return EXPIRED even when stored status is ACTIVE",
            MembershipStatus.EXPIRED,
            authoritativeStatus
        )

        val access = MembershipStatusManager.evaluateCheckInAccess(legacyMember, timeZone = kolkataTz)
        assertFalse("Check-in must be rejected for past expiry despite stored ACTIVE", access.isAllowed)
        assertTrue(access.reason.contains("EXPIRED"))

        // Verify stale status reconciliation flags this member
        val staleMembers = MembershipStatusManager.findStaleStatusMembers(listOf(legacyMember))
        assertEquals(1, staleMembers.size)
        assertEquals("INF-LEGACY-01", staleMembers[0].memberCode)
    }

    @Test
    fun testScenarioF_FrozenMembershipDefaultPolicy_RejectsCheckIn() {
        val sdf = getDateFormat(kolkataTz)
        val futureCal = Calendar.getInstance(kolkataTz).apply { add(Calendar.DAY_OF_YEAR, 45) }

        val status = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.FROZEN,
            startDate = "2025-01-01",
            expiryDate = sdf.format(futureCal.time),
            timeZone = kolkataTz
        )
        assertEquals(MembershipStatus.FROZEN, status)

        val frozenMember = createSampleMember(
            storedStatus = MembershipStatus.FROZEN,
            expiryDate = sdf.format(futureCal.time)
        )
        val defaultPolicy = FreezePolicy(allowAccessDuringFreeze = false)
        val access = MembershipStatusManager.evaluateCheckInAccess(
            member = frozenMember,
            timeZone = kolkataTz,
            freezePolicy = defaultPolicy
        )
        assertFalse("Frozen member must be denied entry under default policy", access.isAllowed)
        assertEquals(MembershipStatus.FROZEN, access.effectiveStatus)
        assertTrue(access.reason.contains("FROZEN"))
        assertTrue(access.reason.contains("ACCESS DENIED"))
    }

    @Test
    fun testScenarioG_FrozenMembershipWithAccessPolicy_PermitsCheckIn() {
        val sdf = getDateFormat(kolkataTz)
        val futureCal = Calendar.getInstance(kolkataTz).apply { add(Calendar.DAY_OF_YEAR, 60) }

        val frozenMember = createSampleMember(
            storedStatus = MembershipStatus.FROZEN,
            expiryDate = sdf.format(futureCal.time)
        )
        val passThroughPolicy = FreezePolicy(allowAccessDuringFreeze = true)
        val access = MembershipStatusManager.evaluateCheckInAccess(
            member = frozenMember,
            timeZone = kolkataTz,
            freezePolicy = passThroughPolicy
        )
        assertTrue("Frozen member must be granted entry under permissive freeze policy", access.isAllowed)
        assertEquals(MembershipStatus.FROZEN, access.effectiveStatus)
        assertTrue(access.reason.contains("Frozen Pass Policy"))
        assertTrue(access.reason.contains("Welcome"))
    }

    @Test
    fun testScenarioH_MembershipRevokedOrDeleted_EvaluatesToSuspendedAndRejectsCheckIn() {
        val sdf = getDateFormat(kolkataTz)
        val futureCal = Calendar.getInstance(kolkataTz).apply { add(Calendar.DAY_OF_YEAR, 90) }

        // Test explicit isRevokedOrDeleted = true
        val statusRevoked = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2025-01-01",
            expiryDate = sdf.format(futureCal.time),
            isRevokedOrDeleted = true,
            timeZone = kolkataTz
        )
        assertEquals(MembershipStatus.SUSPENDED, statusRevoked)

        // Test storedStatus == SUSPENDED
        val suspendedMember = createSampleMember(
            storedStatus = MembershipStatus.SUSPENDED,
            expiryDate = sdf.format(futureCal.time)
        )
        val access = MembershipStatusManager.evaluateCheckInAccess(suspendedMember, timeZone = kolkataTz)
        assertFalse("Suspended member must be rejected", access.isAllowed)
        assertEquals(MembershipStatus.SUSPENDED, access.effectiveStatus)
        assertTrue(access.reason.contains("SUSPENDED"))
    }

    @Test
    fun testScenarioI_TimezoneBoundary_ExpiresOnlyAfterEndOfCalendarDayInGymTimezone() {
        // Expiry Date: 2026-05-15
        val expiryDateStr = "2026-05-15"

        // Construct 2026-05-15 23:59:59.000 in Asia/Kolkata
        val calEndTodayKolkata = Calendar.getInstance(kolkataTz).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.MAY)
            set(Calendar.DAY_OF_MONTH, 15)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 0)
        }
        val dateBeforeMidnight = calEndTodayKolkata.time

        // In Asia/Kolkata timezone at 23:59:59 of May 15, it is STILL May 15 -> ACTIVE
        val statusAt235959 = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2026-01-01",
            expiryDate = expiryDateStr,
            referenceDate = dateBeforeMidnight,
            timeZone = kolkataTz
        )
        assertEquals(
            "Membership must remain ACTIVE at 23:59:59 on the expiry date in gym's timezone",
            MembershipStatus.ACTIVE,
            statusAt235959
        )
        assertFalse(
            "isExpired must be false before midnight on the expiry date",
            MembershipStatusManager.isExpired(expiryDateStr, referenceDate = dateBeforeMidnight, timeZone = kolkataTz)
        )

        // Construct 2026-05-16 00:00:01.000 in Asia/Kolkata (just after midnight)
        val calNextDayKolkata = Calendar.getInstance(kolkataTz).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.MAY)
            set(Calendar.DAY_OF_MONTH, 16)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 1)
            set(Calendar.MILLISECOND, 0)
        }
        val dateAfterMidnight = calNextDayKolkata.time

        // In Asia/Kolkata at 00:00:01 of May 16, it is now May 16 -> EXPIRED
        val statusAt000001 = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2026-01-01",
            expiryDate = expiryDateStr,
            referenceDate = dateAfterMidnight,
            timeZone = kolkataTz
        )
        assertEquals(
            "Membership must be EXPIRED immediately after midnight on the following day",
            MembershipStatus.EXPIRED,
            statusAt000001
        )
        assertTrue(
            "isExpired must be true after midnight of the expiry date",
            MembershipStatusManager.isExpired(expiryDateStr, referenceDate = dateAfterMidnight, timeZone = kolkataTz)
        )

        // Verify across another timezone (America/New_York)
        // When it is 2026-05-15 22:00 in New York, it is already 2026-05-16 07:30 in Kolkata.
        // In New York gym, 2026-05-15 22:00 is STILL May 15 -> ACTIVE.
        val calNewYork = Calendar.getInstance(newYorkTz).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.MAY)
            set(Calendar.DAY_OF_MONTH, 15)
            set(Calendar.HOUR_OF_DAY, 22)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        val statusNewYork = MembershipStatusManager.calculateStatus(
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2026-01-01",
            expiryDate = expiryDateStr,
            referenceDate = calNewYork.time,
            timeZone = newYorkTz
        )
        assertEquals(
            "New York gym membership must be ACTIVE according to America/New_York calendar day",
            MembershipStatus.ACTIVE,
            statusNewYork
        )
    }

    @Test
    fun testFinancialDuesBlockCheckInEvenForActiveMember() {
        val sdf = getDateFormat(kolkataTz)
        val futureCal = Calendar.getInstance(kolkataTz).apply { add(Calendar.DAY_OF_YEAR, 30) }

        val activeMemberWithDues = createSampleMember(
            expiryDate = sdf.format(futureCal.time),
            balanceDue = 1500.0
        )

        val access = MembershipStatusManager.evaluateCheckInAccess(activeMemberWithDues, timeZone = kolkataTz)
        assertFalse("Active member with outstanding balance must be denied check-in", access.isAllowed)
        assertEquals(MembershipStatus.ACTIVE, access.effectiveStatus)
        assertTrue(access.reason.contains("Outstanding dues"))
        assertTrue(access.reason.contains("1500"))
    }

    @Test
    fun testDaysUntilExpiryCalculation() {
        val sdf = getDateFormat(kolkataTz)

        // Expiry in 5 days
        val in5DaysCal = Calendar.getInstance(kolkataTz).apply { add(Calendar.DAY_OF_YEAR, 5) }
        val in5DaysStr = sdf.format(in5DaysCal.time)
        val daysRemaining = MembershipStatusManager.daysUntilExpiry(in5DaysStr, timeZone = kolkataTz)
        assertEquals(5L, daysRemaining)

        // Expiry today
        val todayStr = sdf.format(Calendar.getInstance(kolkataTz).time)
        val daysToday = MembershipStatusManager.daysUntilExpiry(todayStr, timeZone = kolkataTz)
        assertEquals(0L, daysToday)

        // Expired 3 days ago
        val ago3DaysCal = Calendar.getInstance(kolkataTz).apply { add(Calendar.DAY_OF_YEAR, -3) }
        val ago3DaysStr = sdf.format(ago3DaysCal.time)
        val daysAgo = MembershipStatusManager.daysUntilExpiry(ago3DaysStr, timeZone = kolkataTz)
        assertEquals(-3L, daysAgo)
    }
}
