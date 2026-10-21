package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class UserRole(val label: String) {
    SUPER_ADMIN("Platform Super Admin"),
    GYM_OWNER("Gym Owner"),
    BRANCH_MANAGER("Branch Manager"),
    RECEPTIONIST("Receptionist"),
    TRAINER("Fitness Trainer"),
    ACCOUNTANT("Accountant"),
    MEMBER("Gym Member")
}

data class CurrentUser(
    val id: String,
    val name: String,
    val email: String,
    val role: UserRole,
    val orgId: String,
    val branchId: String? = null,
    val memberId: String? = null
)

enum class SubscriptionStatus(val displayName: String) {
    ACTIVE("Active"),
    TRIAL("Trial"),
    EXPIRED("Expired"),
    CANCELLED("Cancelled"),
    PENDING_PAYMENT("Payment Pending"),
    ONBOARDING_INCOMPLETE("Onboarding Incomplete"),
    PAST_DUE("Past Due"),
    SUSPENDED("Suspended")
}

enum class SaaSFeature(val displayName: String) {
    MEMBER_MANAGEMENT("Member Management"),
    QR_CHECKIN("QR Check-In"),
    BASIC_DASHBOARD("Basic Dashboard"),
    WORKOUT_MANAGEMENT("Workout Management"),
    SALES_CRM("Sales CRM & Leads"),
    ADVANCED_REPORTS("Advanced Reports"),
    AI_ADVISOR("AI Business Advisor"),
    MULTI_BRANCH("Multiple Branches"),
    PRIORITY_SUPPORT("Priority Support")
}

data class SaasSubscriptionPlan(
    val id: String,
    val name: String,
    val priceMonthly: Double,
    val priceYearly: Double,
    val maxBranches: Int,
    val maxMembers: Int,
    val maxStaff: Int,
    val aiMonthlyQuota: Int,
    val features: List<String>,
    val trialDays: Int = 14,
    val isEnabled: Boolean = true
)

data class GymSubscription(
    val id: String,
    val orgId: String,
    val planId: String,
    val planName: String,
    val status: SubscriptionStatus,
    val billingInterval: String = "Monthly", // "Monthly" or "Yearly"
    val startDate: String,
    val nextBillingDate: String,
    val amountPaid: Double,
    val paymentProvider: String = "Razorpay Subscriptions",
    val transactionRef: String = "TXN-" + UUID.randomUUID().toString().take(8),
    val aiQuotaUsed: Int = 0,
    val providerCustomerId: String? = "cust_" + UUID.randomUUID().toString().take(8),
    val providerSubscriptionId: String? = "sub_" + UUID.randomUUID().toString().take(8),
    val trialEndsAt: String? = null,
    val gracePeriodEndsAt: String? = null,
    val cancelAtPeriodEnd: Boolean = false,
    val cancelledAt: String? = null
)

data class Organization(
    val id: String,
    val name: String,
    val slug: String,
    val planId: String = "saas_pro",
    val planName: String = "Professional",
    val subscription: GymSubscription? = null,
    val currency: String = "INR",
    val phone: String,
    val email: String,
    val address: String,
    val activeMembers: Int,
    val maxMembers: Int,
    val status: String = "Active",
    val ownerUserId: String = "usr_owner_1",
    val city: String = "Mumbai",
    val state: String = "Maharashtra",
    val pinCode: String = "400001",
    val gstin: String? = null,
    val logoUrl: String? = null,
    val onboardingStatus: String = "ACTIVE", // "ONBOARDING_INCOMPLETE", "ACTIVE", "SUSPENDED"
    val currentOnboardingStep: Int = 0, // 0: Account, 1: Verify, 2: Business, 3: Branch, 4: Plans, 5: Pay
    val manualApprovalStatus: String = "APPROVED" // "PENDING_APPROVAL", "APPROVED", "REJECTED"
)

data class SaaSUser(
    val id: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val role: UserRole = UserRole.GYM_OWNER,
    val emailVerifiedAt: String? = null,
    val phoneVerifiedAt: String? = null,
    val orgId: String,
    val createdAt: String
)

data class SaasPaymentRecord(
    val id: String,
    val subscriptionId: String,
    val orgId: String,
    val gymName: String,
    val providerPaymentId: String,
    val amount: Double,
    val currency: String = "INR",
    val status: String, // "SUCCESS", "FAILED", "PENDING", "REFUNDED"
    val paidAt: String,
    val failureReason: String? = null,
    val method: String = "UPI / Card"
)

data class SaasInvoice(
    val id: String,
    val orgId: String,
    val gymName: String,
    val subscriptionId: String,
    val invoiceNumber: String,
    val amount: Double,
    val taxAmount: Double, // 18% GST
    val totalAmount: Double,
    val currency: String = "INR",
    val status: String, // "Paid", "Pending", "Void"
    val issuedAt: String,
    val billingInterval: String,
    val planName: String,
    val invoiceUrl: String? = null
)

data class SaasWebhookEvent(
    val id: String,
    val provider: String = "Razorpay",
    val eventId: String,
    val eventType: String,
    val processingStatus: String, // "PROCESSED", "IGNORED_DUPLICATE", "FAILED"
    val receivedAt: String,
    val payloadSummary: String
)

data class Branch(
    val id: String,
    val orgId: String,
    val name: String,
    val code: String,
    val phone: String,
    val address: String,
    val operatingHours: String,
    val managerName: String,
    val memberCount: Int
)

enum class MembershipStatus(val displayName: String) {
    ACTIVE("Active"),
    PENDING("Pending"),
    EXPIRED("Expired"),
    FROZEN("Frozen"),
    SUSPENDED("Suspended"),
    UPCOMING("Upcoming")
}

data class MembershipPlan(
    val id: String,
    val orgId: String,
    val name: String,
    val durationDays: Int,
    val price: Double,
    val registrationFee: Double = 0.0,
    val description: String,
    val includesPersonalTraining: Boolean = false,
    val includesGroupClasses: Boolean = true,
    val freezeAllowedDays: Int = 15
)

data class Member(
    val id: String,
    val orgId: String,
    val branchId: String,
    val memberCode: String,
    val fullName: String,
    val phone: String,
    val email: String,
    val joinDate: String,
    val planId: String,
    val planName: String,
    val storedStatus: MembershipStatus,
    val startDate: String,
    val expiryDate: String, // ISO format: yyyy-MM-dd
    val balanceDue: Double,
    val assignedTrainerId: String? = null,
    val assignedTrainerName: String? = null,
    val gender: String = "Male",
    val emergencyContact: String = "",
    val qrToken: String = UUID.randomUUID().toString(),
    val whatsappConsent: Boolean = true
) {
    val effectiveStatus: MembershipStatus
        get() = MembershipStatusManager.calculateStatus(
            storedStatus = storedStatus,
            startDate = startDate,
            expiryDate = expiryDate
        )

    val isEligibleForAccess: Boolean
        get() = MembershipStatusManager.evaluateCheckInAccess(this).isAllowed
}

data class AttendanceRecord(
    val id: String,
    val orgId: String,
    val branchId: String,
    val memberId: String,
    val memberName: String,
    val memberCode: String,
    val checkInTimestampMillis: Long,
    val checkInTime: String,
    val checkOutTime: String? = null,
    val method: String = "QR Scan",
    val status: String = "Valid"
)

enum class LeadStage(val label: String) {
    NEW("New Lead"),
    CONTACTED("Contacted"),
    TRIAL_BOOKED("Trial Booked"),
    TRIAL_COMPLETED("Trial Completed"),
    FOLLOW_UP("Follow Up"),
    CONVERTED("Converted"),
    LOST("Lost")
}

data class Lead(
    val id: String,
    val orgId: String,
    val branchId: String,
    val fullName: String,
    val phone: String,
    val email: String,
    val source: String,
    val stage: LeadStage,
    val interestedPlan: String,
    val nextFollowUp: String,
    val notes: String,
    val trialDate: String? = null
)

data class Invoice(
    val id: String,
    val orgId: String,
    val branchId: String,
    val invoiceNumber: String,
    val memberId: String,
    val memberName: String,
    val date: String,
    val planName: String,
    val amount: Double,
    val tax: Double,
    val totalAmount: Double,
    val paidAmount: Double,
    val status: String,
    val paymentMode: String = "UPI / Razorpay",
    val membershipFee: Double = amount,
    val discount: Double = 0.0,
    val balanceDue: Double = (totalAmount - paidAmount).coerceAtLeast(0.0),
    val recipientPhone: String = "",
    val recipientEmail: String = "",
    val pdfFilePath: String? = null,
    val pdfFileName: String? = null,
    val idempotencyKey: String = "",
    val isReceipt: Boolean = false,
    val receiptNumber: String? = null
)

enum class WhatsAppDeliveryStatus(val displayName: String) {
    PENDING("Pending"),
    SENT("Sent to Provider"),
    DELIVERED("Delivered"),
    READ("Read"),
    FAILED("Failed")
}

data class WhatsAppDeliveryRecord(
    val id: String,
    val orgId: String,
    val branchId: String,
    val invoiceId: String,
    val invoiceNumber: String,
    val memberId: String,
    val memberName: String,
    val recipientPhone: String,
    val messageText: String,
    val pdfFileName: String,
    val pdfFilePath: String,
    val pdfFileSizeBytes: Long,
    val provider: String = "WhatsApp Business Cloud API",
    val providerMessageId: String,
    val status: WhatsAppDeliveryStatus,
    val sentTimestamp: Long = System.currentTimeMillis(),
    val deliveredTimestamp: Long? = null,
    val readTimestamp: Long? = null,
    val failureReason: String? = null,
    val retryCount: Int = 0,
    val isReceipt: Boolean = false
)

data class PaymentMandate(
    val id: String,
    val orgId: String,
    val memberId: String,
    val memberName: String,
    val amount: Double,
    val billingCycle: String,
    val nextChargeDate: String,
    val provider: String = "Razorpay Mandate (UPI/Card)",
    val status: String = "Active"
)

data class Trainer(
    val id: String,
    val orgId: String,
    val branchId: String,
    val name: String,
    val specialization: String,
    val phone: String,
    val assignedMembersCount: Int,
    val rating: Double,
    val monthlySalary: Double,
    val commissionPercent: Double
)

/**
 * Domain relationship model representing an active pairing between a Trainer and a Gym Member.
 * Enforces branch and organization isolation.
 */
data class TrainerMemberRelationship(
    val memberId: String,
    val memberName: String,
    val memberCode: String,
    val memberPhone: String,
    val memberPlanName: String,
    val memberStatus: MembershipStatus,
    val branchId: String,
    val branchName: String,
    val trainerId: String,
    val trainerName: String,
    val trainerSpecialization: String,
    val trainerPhone: String,
    val assignedDate: String = "Active",
    val ptFocusGoal: String = "Strength & Conditioning"
)

data class GroupClass(
    val id: String,
    val orgId: String,
    val branchId: String,
    val title: String,
    val trainerName: String,
    val timeSlot: String,
    val room: String,
    val capacity: Int,
    val bookedCount: Int,
    val category: String
)

data class WorkoutPlan(
    val id: String,
    val title: String,
    val memberId: String,
    val trainerName: String,
    val targetGoal: String,
    val exercises: List<ExerciseItem>
)

data class ExerciseItem(
    val name: String,
    val category: String,
    val sets: Int,
    val reps: String,
    val restSec: Int
)

data class ExpenseItem(
    val id: String,
    val orgId: String,
    val branchId: String,
    val category: String,
    val description: String,
    val amount: Double,
    val date: String,
    val paidTo: String
)

data class InventoryProduct(
    val id: String,
    val orgId: String,
    val branchId: String,
    val name: String,
    val sku: String,
    val stockQty: Int,
    val minThreshold: Int,
    val sellingPrice: Double,
    val costPrice: Double
)

data class SubscriptionAuditLog(
    val id: String,
    val orgId: String,
    val timestamp: String,
    val action: String,
    val details: String,
    val performedBy: String
)

/**
 * Data model for monthly membership trends and churn rate visualization.
 */
data class MonthlyMembershipTrend(
    val monthKey: String,
    val monthLabel: String,
    val fullLabel: String,
    val newMembers: Int,
    val activeMembers: Int,
    val churnedMembers: Int,
    val churnRate: Double,
    val retentionRate: Double,
    val netGrowth: Int
)

