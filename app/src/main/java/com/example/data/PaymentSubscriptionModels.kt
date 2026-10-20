package com.example.data

import java.io.Serializable

/**
 * Standard billing intervals supported for gym memberships.
 */
enum class BillingCycle(val label: String, val months: Int) {
    MONTHLY("Monthly", 1),
    QUARTERLY("Quarterly (3 Mos)", 3),
    HALF_YEARLY("Half-Yearly (6 Mos)", 6),
    ANNUAL("Annual (12 Mos)", 12)
}

/**
 * Lifecycle status for recurring subscriptions.
 */
enum class SubscriptionState(val label: String) {
    ACTIVE("Active"),
    TRIAL("Trial Period"),
    PAST_DUE("Past Due / Retrying"),
    PAUSED("Paused / Frozen"),
    CANCELLED("Cancelled"),
    EXPIRED("Expired")
}

/**
 * Supported payment channels for subscription auto-debit and upfront billing.
 */
enum class PaymentMethodCategory(val label: String, val isAutoDebit: Boolean) {
    UPI_AUTOPAY("UPI AutoPay", true),
    CREDIT_CARD("Credit Card Recurring", true),
    DEBIT_CARD_NACH("e-NACH Debit", true),
    NET_BANKING("Net Banking", false),
    CASH_DESK("Cash / POS Desk", false)
}

/**
 * Comprehensive Subscription Data Model representing a recurring gym membership agreement.
 * Enforces multi-tenancy via [orgId] and [branchId], tracking normalized MRR contribution.
 */
data class MemberSubscription(
    val id: String,
    val orgId: String,
    val branchId: String,
    val memberId: String,
    val memberName: String,
    val memberCode: String,
    val planId: String,
    val planName: String,
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val cycleAmount: Double,
    val currency: String = "INR",
    val status: SubscriptionState = SubscriptionState.ACTIVE,
    val startDate: String,
    val nextBillingDate: String,
    val lastBilledDate: String? = null,
    val paymentMethod: PaymentMethodCategory = PaymentMethodCategory.UPI_AUTOPAY,
    val mandateReference: String? = null,
    val autoRenew: Boolean = true,
    val paymentAttemptsCount: Int = 1
) : Serializable {
    /**
     * Normalized Monthly Recurring Revenue (MRR) contribution.
     * For example, a ₹18,000 annual membership contributes ₹1,500/month to MRR.
     */
    val mrrContribution: Double
        get() = cycleAmount / billingCycle.months.coerceAtLeast(1)
}

/**
 * Transaction record for subscription debits and payments.
 */
data class SubscriptionPaymentRecord(
    val id: String,
    val orgId: String,
    val subscriptionId: String,
    val invoiceId: String,
    val invoiceNumber: String,
    val memberId: String,
    val memberName: String,
    val amount: Double,
    val currency: String = "INR",
    val paidAt: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val status: String = "SUCCESS", // "SUCCESS", "PENDING", "FAILED", "REFUNDED"
    val method: PaymentMethodCategory = PaymentMethodCategory.UPI_AUTOPAY,
    val providerTxnId: String,
    val isRecurringAutoDebit: Boolean = true,
    val failureReason: String? = null
) : Serializable

/**
 * Data point for monthly revenue trend charting and MRR analysis.
 */
data class MonthlyRevenueTrend(
    val monthLabel: String,     // e.g. "May", "Jun", "Jul"
    val yearMonth: String,      // e.g. "2026-05"
    val mrr: Double,            // Recurring subscription revenue
    val oneTimeRevenue: Double, // Registration, walk-ins, merchandise, personal training packages
    val activeSubscriptions: Int,
    val newSubscriptions: Int,
    val churnedSubscriptions: Int,
    val netNewMrr: Double,
    val growthRatePercent: Double
) : Serializable {
    val totalRevenue: Double
        get() = mrr + oneTimeRevenue
}

/**
 * Breakdown of MRR by Membership Tier.
 */
data class PlanRevenueContribution(
    val planId: String,
    val planName: String,
    val subscriberCount: Int,
    val monthlyRevenue: Double,
    val percentageOfTotalMrr: Double
) : Serializable

/**
 * Executive Summary metrics for Monthly Recurring Revenue (MRR) tracking.
 */
data class MrrExecutiveSummary(
    val currentMrr: Double,
    val previousMrr: Double,
    val mrrGrowthRate: Double,
    val annualRunRate: Double,
    val arpu: Double,
    val activeSubscribers: Int,
    val netNewMrrThisMonth: Double,
    val churnRatePercent: Double,
    val trends: List<MonthlyRevenueTrend>,
    val planBreakdown: List<PlanRevenueContribution>
) : Serializable
