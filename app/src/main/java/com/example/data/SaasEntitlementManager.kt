package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EntitlementCheckResult(
    val isAllowed: Boolean,
    val reason: String? = null,
    val requiresUpgrade: Boolean = false,
    val requiresRenewal: Boolean = false,
    val requiresOnboarding: Boolean = false
)

object SaasEntitlementManager {

    /**
     * Determines authoritative subscription status based on current date,
     * period boundaries, and grace period settings.
     */
    fun evaluateAuthoritativeStatus(subscription: GymSubscription?): SubscriptionStatus {
        if (subscription == null) return SubscriptionStatus.ONBOARDING_INCOMPLETE

        if (subscription.status == SubscriptionStatus.SUSPENDED) {
            return SubscriptionStatus.SUSPENDED
        }

        if (subscription.status == SubscriptionStatus.ONBOARDING_INCOMPLETE) {
            return SubscriptionStatus.ONBOARDING_INCOMPLETE
        }

        if (subscription.status == SubscriptionStatus.PENDING_PAYMENT) {
            return SubscriptionStatus.PENDING_PAYMENT
        }

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val todayStr = sdf.format(Date())

        try {
            val today = sdf.parse(todayStr) ?: return subscription.status

            // Trial Evaluation
            if (subscription.status == SubscriptionStatus.TRIAL) {
                subscription.trialEndsAt?.let { trialEndStr ->
                    val trialEnd = sdf.parse(trialEndStr)
                    if (trialEnd != null && today.after(trialEnd)) {
                        return SubscriptionStatus.EXPIRED
                    }
                }
                return SubscriptionStatus.TRIAL
            }

            // Active / Paid Period Evaluation
            val nextBilling = sdf.parse(subscription.nextBillingDate)
            if (nextBilling != null && today.after(nextBilling)) {
                // Check if within 3-day grace period
                val gracePeriodEnd = subscription.gracePeriodEndsAt?.let { sdf.parse(it) }
                    ?: Date(nextBilling.time + (3L * 24 * 60 * 60 * 1000))

                return if (today.after(gracePeriodEnd)) {
                    SubscriptionStatus.EXPIRED
                } else {
                    SubscriptionStatus.PAST_DUE
                }
            }
        } catch (_: Exception) {
            // In case of unparseable date, fallback to stored status
        }

        return subscription.status
    }

    /**
     * Verifies if an organization is entitled to use general gym ERP operations.
     */
    fun canAccessGymOperations(organization: Organization): EntitlementCheckResult {
        if (organization.onboardingStatus == "ONBOARDING_INCOMPLETE") {
            return EntitlementCheckResult(
                isAllowed = false,
                reason = "Onboarding is incomplete. Please finish setting up your gym profile and subscription plan.",
                requiresOnboarding = true
            )
        }

        if (organization.manualApprovalStatus == "PENDING_APPROVAL") {
            return EntitlementCheckResult(
                isAllowed = false,
                reason = "Your gym account is pending platform Super Admin approval."
            )
        }

        val effectiveSubStatus = evaluateAuthoritativeStatus(organization.subscription)
        return when (effectiveSubStatus) {
            SubscriptionStatus.ACTIVE, SubscriptionStatus.TRIAL -> {
                EntitlementCheckResult(isAllowed = true)
            }
            SubscriptionStatus.PAST_DUE -> {
                EntitlementCheckResult(
                    isAllowed = true,
                    reason = "Notice: Your SaaS subscription payment is past due. Grace period active. Please renew soon to avoid service interruption."
                )
            }
            SubscriptionStatus.EXPIRED -> {
                EntitlementCheckResult(
                    isAllowed = false,
                    reason = "Your gym's SaaS subscription has EXPIRED. Please renew your plan to continue managing members, classes, and facilities.",
                    requiresRenewal = true
                )
            }
            SubscriptionStatus.SUSPENDED -> {
                EntitlementCheckResult(
                    isAllowed = false,
                    reason = "This gym organization has been suspended by the platform administrator. Please contact billing support."
                )
            }
            SubscriptionStatus.PENDING_PAYMENT -> {
                EntitlementCheckResult(
                    isAllowed = false,
                    reason = "Payment verification pending. Complete your subscription checkout to unlock access."
                )
            }
            SubscriptionStatus.ONBOARDING_INCOMPLETE -> {
                EntitlementCheckResult(
                    isAllowed = false,
                    reason = "Onboarding incomplete. Select and activate your SaaS plan.",
                    requiresOnboarding = true
                )
            }
            SubscriptionStatus.CANCELLED -> {
                EntitlementCheckResult(
                    isAllowed = false,
                    reason = "Subscription cancelled. Reactivate your plan to restore full operations.",
                    requiresRenewal = true
                )
            }
        }
    }

    /**
     * Checks feature-level permission according to plan tier.
     */
    fun checkFeatureAccess(
        organization: Organization,
        plan: SaasSubscriptionPlan?,
        feature: SaaSFeature
    ): EntitlementCheckResult {
        val baseCheck = canAccessGymOperations(organization)
        if (!baseCheck.isAllowed) return baseCheck

        val currentPlan = plan ?: return EntitlementCheckResult(
            isAllowed = false,
            reason = "Subscription plan configuration not found."
        )

        return when (feature) {
            SaaSFeature.MEMBER_MANAGEMENT,
            SaaSFeature.QR_CHECKIN,
            SaaSFeature.BASIC_DASHBOARD,
            SaaSFeature.WORKOUT_MANAGEMENT -> {
                EntitlementCheckResult(isAllowed = true)
            }

            SaaSFeature.SALES_CRM -> {
                if (currentPlan.id == "saas_starter") {
                    EntitlementCheckResult(
                        isAllowed = false,
                        reason = "Sales CRM & Leads pipeline is available on the Professional and Enterprise plans.",
                        requiresUpgrade = true
                    )
                } else {
                    EntitlementCheckResult(isAllowed = true)
                }
            }

            SaaSFeature.ADVANCED_REPORTS -> {
                if (currentPlan.id == "saas_starter") {
                    EntitlementCheckResult(
                        isAllowed = false,
                        reason = "Advanced P&L, Attendance, and Churn reports require Professional or Enterprise plan.",
                        requiresUpgrade = true
                    )
                } else {
                    EntitlementCheckResult(isAllowed = true)
                }
            }

            SaaSFeature.AI_ADVISOR -> {
                if (currentPlan.aiMonthlyQuota <= 0) {
                    EntitlementCheckResult(
                        isAllowed = false,
                        reason = "AI Business Advisor is not included in the Starter plan. Upgrade to Professional for 50 queries/mo.",
                        requiresUpgrade = true
                    )
                } else {
                    val used = organization.subscription?.aiQuotaUsed ?: 0
                    if (used >= currentPlan.aiMonthlyQuota) {
                        EntitlementCheckResult(
                            isAllowed = false,
                            reason = "Monthly AI Advisor query quota reached ($used/${currentPlan.aiMonthlyQuota}). Upgrade to Enterprise for 500 queries/mo.",
                            requiresUpgrade = true
                        )
                    } else {
                        EntitlementCheckResult(isAllowed = true)
                    }
                }
            }

            SaaSFeature.MULTI_BRANCH -> {
                if (currentPlan.maxBranches <= 1) {
                    EntitlementCheckResult(
                        isAllowed = false,
                        reason = "Multi-branch support is available on Professional (up to 2 branches) and Enterprise (up to 10 branches).",
                        requiresUpgrade = true
                    )
                } else {
                    EntitlementCheckResult(isAllowed = true)
                }
            }

            SaaSFeature.PRIORITY_SUPPORT -> {
                if (currentPlan.id != "saas_enterprise") {
                    EntitlementCheckResult(
                        isAllowed = false,
                        reason = "Priority 24/7 SLA support is exclusive to Enterprise subscribers.",
                        requiresUpgrade = true
                    )
                } else {
                    EntitlementCheckResult(isAllowed = true)
                }
            }
        }
    }

    fun checkMemberLimit(organization: Organization, currentCount: Int, maxAllowed: Int): EntitlementCheckResult {
        val baseCheck = canAccessGymOperations(organization)
        if (!baseCheck.isAllowed) return baseCheck

        return if (currentCount >= maxAllowed) {
            EntitlementCheckResult(
                isAllowed = false,
                reason = "Active member quota limit reached ($currentCount/$maxAllowed). Upgrade your SaaS plan to register more members.",
                requiresUpgrade = true
            )
        } else {
            EntitlementCheckResult(isAllowed = true)
        }
    }

    fun checkBranchLimit(organization: Organization, currentCount: Int, maxAllowed: Int): EntitlementCheckResult {
        val baseCheck = canAccessGymOperations(organization)
        if (!baseCheck.isAllowed) return baseCheck

        return if (currentCount >= maxAllowed) {
            EntitlementCheckResult(
                isAllowed = false,
                reason = "Branch limit reached ($currentCount/$maxAllowed). Upgrade your SaaS tier to configure additional branches.",
                requiresUpgrade = true
            )
        } else {
            EntitlementCheckResult(isAllowed = true)
        }
    }
}
