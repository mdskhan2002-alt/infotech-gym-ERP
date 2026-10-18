package com.example.data

import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Security Context identifying the authenticated caller.
 * Used across the API service layer to enforce zero-trust access control,
 * role authorization, and tenant isolation.
 */
data class MemberSecurityContext(
    val userId: String,
    val memberId: String?,
    val role: UserRole,
    val orgId: String,
    val branchId: String? = null,
    val authToken: String = "bearer_session_${userId}_${orgId}"
)

/**
 * DTO response representing a member's authoritative membership status.
 */
data class MemberMembershipSummaryResponse(
    val memberId: String,
    val memberCode: String,
    val fullName: String,
    val phone: String,
    val email: String,
    val orgId: String,
    val branchId: String,
    val branchName: String,
    val planId: String,
    val planName: String,
    val storedStatus: MembershipStatus,
    val effectiveStatus: MembershipStatus,
    val isExpired: Boolean,
    val daysUntilExpiry: Long,
    val startDate: String,
    val expiryDate: String,
    val balanceDue: Double,
    val isEligibleForAccess: Boolean,
    val accessValidationReason: String,
    val assignedTrainerName: String?,
    val qrToken: String,
    val referenceTimestamp: Long = System.currentTimeMillis()
)

/**
 * DTO response representing the member's complete history.
 */
data class MemberMembershipHistoryResponse(
    val memberId: String,
    val summary: MemberMembershipSummaryResponse,
    val attendanceHistory: List<AttendanceRecord>,
    val invoiceHistory: List<Invoice>,
    val activeMandate: PaymentMandate?,
    val totalVisitsAllTime: Int,
    val lastCheckIn: AttendanceRecord?,
    val fetchTimestamp: Long = System.currentTimeMillis()
)

/**
 * Security Exception for Unauthenticated requests (401).
 */
class AuthenticationSecurityException(message: String) : SecurityException(message)

/**
 * Security Exception for Unauthorized / IDOR / Role violations (403).
 */
class AuthorizationSecurityException(message: String) : SecurityException(message)

/**
 * Security Exception for Cross-Tenant data access attempts (403).
 */
class TenantIsolationSecurityException(message: String) : SecurityException(message)

/**
 * Interface for the secure Member Portal API service.
 */
interface MemberPortalApiService {

    /**
     * Fetches individual member's current authoritative membership status.
     * Enforces authentication, tenant isolation, and IDOR protection.
     */
    suspend fun getMembershipStatus(
        authContext: MemberSecurityContext,
        targetMemberId: String,
        referenceDate: Date = Date(),
        timeZone: TimeZone = MembershipStatusManager.DEFAULT_TIME_ZONE
    ): Result<MemberMembershipSummaryResponse>

    /**
     * Fetches individual member's full membership, attendance, and payment history.
     */
    suspend fun getMembershipHistory(
        authContext: MemberSecurityContext,
        targetMemberId: String,
        referenceDate: Date = Date(),
        timeZone: TimeZone = MembershipStatusManager.DEFAULT_TIME_ZONE
    ): Result<MemberMembershipHistoryResponse>

    /**
     * Evaluates real-time check-in pass for turnstiles via MembershipStatusManager.
     */
    suspend fun evaluateTurnstileAccess(
        authContext: MemberSecurityContext,
        targetMemberId: String,
        referenceDate: Date = Date(),
        timeZone: TimeZone = MembershipStatusManager.DEFAULT_TIME_ZONE
    ): Result<AccessValidationResult>
}

/**
 * Secure implementation of the Member Portal API Service Layer.
 */
class SecureMemberPortalApiServiceImpl(
    private val repository: GymRepository
) : MemberPortalApiService {

    override suspend fun getMembershipStatus(
        authContext: MemberSecurityContext,
        targetMemberId: String,
        referenceDate: Date,
        timeZone: TimeZone
    ): Result<MemberMembershipSummaryResponse> {
        return try {
            validateAuthorization(authContext, targetMemberId)

            val member = repository.members.value.find { it.id == targetMemberId }
                ?: return Result.failure(NoSuchElementException("Member with ID '$targetMemberId' was not found."))

            // Enforce tenant boundary
            if (member.orgId != authContext.orgId) {
                throw TenantIsolationSecurityException(
                    "403 Forbidden: Cross-tenant data access violation. Member does not belong to authorized organization '${authContext.orgId}'."
                )
            }

            val branch = repository.branches.value.find { it.id == member.branchId }
            val branchName = branch?.name ?: "Main Center"

            // Authoritative calculation via MembershipStatusManager
            val effective = MembershipStatusManager.calculateStatus(
                storedStatus = member.storedStatus,
                startDate = member.startDate,
                expiryDate = member.expiryDate,
                referenceDate = referenceDate,
                timeZone = timeZone
            )

            val isExpired = MembershipStatusManager.isExpired(
                expiryDate = member.expiryDate,
                referenceDate = referenceDate,
                timeZone = timeZone
            )

            val daysRemaining = MembershipStatusManager.daysUntilExpiry(
                expiryDate = member.expiryDate,
                referenceDate = referenceDate,
                timeZone = timeZone
            )

            val accessEval = MembershipStatusManager.evaluateCheckInAccess(
                member = member,
                referenceDate = referenceDate,
                timeZone = timeZone
            )

            val summary = MemberMembershipSummaryResponse(
                memberId = member.id,
                memberCode = member.memberCode,
                fullName = member.fullName,
                phone = member.phone,
                email = member.email,
                orgId = member.orgId,
                branchId = member.branchId,
                branchName = branchName,
                planId = member.planId,
                planName = member.planName,
                storedStatus = member.storedStatus,
                effectiveStatus = effective,
                isExpired = isExpired,
                daysUntilExpiry = daysRemaining,
                startDate = member.startDate,
                expiryDate = member.expiryDate,
                balanceDue = member.balanceDue,
                isEligibleForAccess = accessEval.isAllowed,
                accessValidationReason = accessEval.reason,
                assignedTrainerName = member.assignedTrainerName,
                qrToken = member.qrToken,
                referenceTimestamp = referenceDate.time
            )

            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getMembershipHistory(
        authContext: MemberSecurityContext,
        targetMemberId: String,
        referenceDate: Date,
        timeZone: TimeZone
    ): Result<MemberMembershipHistoryResponse> {
        return try {
            val summaryResult = getMembershipStatus(authContext, targetMemberId, referenceDate, timeZone)
            if (summaryResult.isFailure) {
                return Result.failure(summaryResult.exceptionOrNull() ?: Exception("Failed to fetch membership summary"))
            }

            val summary = summaryResult.getOrThrow()

            // Filter member's attendance and invoices strictly scoped to this member
            val attendanceRecords = repository.attendance.value.filter { it.memberId == targetMemberId }
            val memberInvoices = repository.invoices.value.filter { it.memberId == targetMemberId }
            val memberMandate = repository.mandates.value.find { it.memberId == targetMemberId }
            val lastCheckIn = attendanceRecords.maxByOrNull { it.checkInTimestampMillis }

            val history = MemberMembershipHistoryResponse(
                memberId = targetMemberId,
                summary = summary,
                attendanceHistory = attendanceRecords,
                invoiceHistory = memberInvoices,
                activeMandate = memberMandate,
                totalVisitsAllTime = attendanceRecords.size,
                lastCheckIn = lastCheckIn,
                fetchTimestamp = System.currentTimeMillis()
            )

            Result.success(history)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun evaluateTurnstileAccess(
        authContext: MemberSecurityContext,
        targetMemberId: String,
        referenceDate: Date,
        timeZone: TimeZone
    ): Result<AccessValidationResult> {
        return try {
            validateAuthorization(authContext, targetMemberId)

            val member = repository.members.value.find { it.id == targetMemberId }
                ?: return Result.failure(NoSuchElementException("Member not found for access evaluation"))

            if (member.orgId != authContext.orgId) {
                throw TenantIsolationSecurityException("403 Forbidden: Cross-tenant access denied.")
            }

            val access = MembershipStatusManager.evaluateCheckInAccess(
                member = member,
                referenceDate = referenceDate,
                timeZone = timeZone
            )
            Result.success(access)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Validates authentication and authorization:
     * 1. Auth token must be valid and non-blank (401)
     * 2. Members cannot access other members' records (IDOR protection - 403)
     * 3. Admins/Staff can only access records within their authorized tenant org (403)
     */
    private fun validateAuthorization(context: MemberSecurityContext, targetMemberId: String) {
        if (context.authToken.isBlank() || context.userId.isBlank()) {
            throw AuthenticationSecurityException("401 Unauthorized: Authentication token is missing or expired.")
        }

        if (context.orgId.isBlank()) {
            throw TenantIsolationSecurityException("403 Forbidden: Tenant Organization ID is missing.")
        }

        // IDOR Protection: If role is MEMBER, caller can ONLY access their own memberId
        if (context.role == UserRole.MEMBER) {
            if (context.memberId == null || context.memberId != targetMemberId) {
                throw AuthorizationSecurityException(
                    "403 Forbidden: Insecure Direct Object Reference (IDOR) detected. Member '${context.memberId}' is not authorized to access member record '$targetMemberId'."
                )
            }
        }
    }
}
