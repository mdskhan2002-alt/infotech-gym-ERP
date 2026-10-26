package com.example.data

import com.example.ui.screens.GymNavDestination
import com.example.ui.screens.GymViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit tests for Payment and Subscription models,
 * Monthly Recurring Revenue (MRR) normalization, and revenue trends calculations.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RevenueSubscriptionTest {

    private lateinit var viewModel: GymViewModel

    @Before
    fun setup() {
        viewModel = GymViewModel()
    }

    @Test
    fun testBillingCycle_Months() {
        assertEquals(1, BillingCycle.MONTHLY.months)
        assertEquals(3, BillingCycle.QUARTERLY.months)
        assertEquals(6, BillingCycle.HALF_YEARLY.months)
        assertEquals(12, BillingCycle.ANNUAL.months)
    }

    @Test
    fun testMemberSubscription_MrrContributionCalculation() {
        // Monthly ₹2,500 contributes ₹2,500/month
        val monthlySub = MemberSubscription(
            id = "sub_test_1",
            orgId = "org_titan",
            branchId = "br_titan_downtown",
            memberId = "mem_1",
            memberName = "Test Member 1",
            memberCode = "TM-001",
            planId = "plan_1",
            planName = "Monthly Strength",
            billingCycle = BillingCycle.MONTHLY,
            cycleAmount = 2500.0,
            startDate = "2026-01-01",
            nextBillingDate = "2026-02-01"
        )
        assertEquals(2500.0, monthlySub.mrrContribution, 0.01)

        // Annual ₹24,000 contributes ₹2,000/month
        val annualSub = MemberSubscription(
            id = "sub_test_2",
            orgId = "org_titan",
            branchId = "br_titan_downtown",
            memberId = "mem_2",
            memberName = "Test Member 2",
            memberCode = "TM-002",
            planId = "plan_2",
            planName = "Annual Elite",
            billingCycle = BillingCycle.ANNUAL,
            cycleAmount = 24000.0,
            startDate = "2026-01-01",
            nextBillingDate = "2027-01-01"
        )
        assertEquals(2000.0, annualSub.mrrContribution, 0.01)

        // Quarterly ₹6,000 contributes ₹2,000/month
        val quarterlySub = monthlySub.copy(
            id = "sub_test_3",
            billingCycle = BillingCycle.QUARTERLY,
            cycleAmount = 6000.0
        )
        assertEquals(2000.0, quarterlySub.mrrContribution, 0.01)

        // Half-Yearly ₹12,000 contributes ₹2,000/month
        val halfYearlySub = monthlySub.copy(
            id = "sub_test_4",
            billingCycle = BillingCycle.HALF_YEARLY,
            cycleAmount = 12000.0
        )
        assertEquals(2000.0, halfYearlySub.mrrContribution, 0.01)
    }

    @Test
    fun testMrrExecutiveSummary_ScopedToActiveOrganization() {
        // Titan organization default
        viewModel.selectOrganization("org_titan")
        val titanSummary = viewModel.getMrrExecutiveSummary(monthsCount = 6)

        assertTrue("Titan total MRR should be positive", titanSummary.currentMrr > 0)
        assertTrue("Active subscription count should be > 0", titanSummary.activeSubscribers > 0)
        assertTrue("Projected annual ARR should equal 12x MRR", titanSummary.annualRunRate >= titanSummary.currentMrr * 12 - 1.0)
        assertFalse("Monthly trends list should not be empty", titanSummary.trends.isEmpty())

        // Switch to Iron organization
        viewModel.selectOrganization("org_iron")
        val ironSummary = viewModel.getMrrExecutiveSummary(monthsCount = 6)

        assertTrue("Iron summary should compute MRR for Iron", ironSummary.currentMrr >= 0)
    }

    @Test
    fun testMrrExecutiveSummary_BranchFiltering() {
        viewModel.selectOrganization("org_titan")
        val fullOrgSummary = viewModel.getMrrExecutiveSummary(monthsCount = 6)

        // Filter to downtown branch
        viewModel.selectBranch("br_titan_downtown")
        val downtownSummary = viewModel.getMrrExecutiveSummary(monthsCount = 6)

        assertTrue("Filtered branch MRR should be <= full org MRR", downtownSummary.currentMrr <= fullOrgSummary.currentMrr)
        assertTrue("Active subscriptions for single branch should be <= full org count",
            downtownSummary.activeSubscribers <= fullOrgSummary.activeSubscribers)
    }

    @Test
    fun testRevenueNavDestination_Route() {
        assertEquals(GymNavDestination.REVENUE, GymNavDestination.fromRoute("revenue"))
        assertEquals("Revenue & MRR", GymNavDestination.REVENUE.title)
    }

    @Test
    fun testMrrExecutiveSummary_RangeMonthsFiltering() {
        viewModel.selectOrganization("org_titan")

        val summary3M = viewModel.getMrrExecutiveSummary(monthsCount = 3)
        val summary6M = viewModel.getMrrExecutiveSummary(monthsCount = 6)
        val summary12M = viewModel.getMrrExecutiveSummary(monthsCount = 12)

        assertEquals(3, summary3M.trends.size)
        assertEquals(6, summary6M.trends.size)
        assertEquals(12, summary12M.trends.size)

        // Verify total revenue equals MRR + OneTime
        summary6M.trends.forEach { trend ->
            assertEquals(
                "Total revenue must equal MRR + One-time revenue",
                trend.mrr + trend.oneTimeRevenue,
                trend.totalRevenue,
                0.01
            )
            assertTrue("MRR should be >= 0", trend.mrr >= 0.0)
            assertTrue("One-time revenue should be >= 0", trend.oneTimeRevenue >= 0.0)
            assertTrue("Month label should not be blank", trend.monthLabel.isNotBlank())
        }

        // Verify ARPU calculation
        if (summary6M.activeSubscribers > 0) {
            assertTrue("ARPU should be positive", summary6M.arpu > 0)
        }
    }
}
