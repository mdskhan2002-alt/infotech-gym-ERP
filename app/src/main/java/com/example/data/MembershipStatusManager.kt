package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Result data class for check-in and access evaluation.
 */
data class AccessValidationResult(
    val isAllowed: Boolean,
    val reason: String,
    val effectiveStatus: MembershipStatus,
    val memberCode: String = "",
    val memberName: String = "",
    val expiryDate: String = "",
    val balanceDue: Double = 0.0
)

/**
 * Freeze policy configuration for gym branches.
 */
data class FreezePolicy(
    val allowedMaxDays: Int = 30,
    val allowAccessDuringFreeze: Boolean = false,
    val requireManagerOverride: Boolean = true
)

/**
 * Centralized, authoritative MembershipStatusManager utility.
 *
 * Implements authoritative business rules to determine member status based on:
 * - Authoritative start and expiry dates
 * - Stored statuses (SUSPENDED, FROZEN, PENDING, ACTIVE, etc.)
 * - Gym's configured timezone (default Asia/Kolkata for Infotech Gym ERP)
 * - Freeze policies and outstanding dues
 *
 * Guarantees that:
 * 1. An expired membership is NEVER treated as Active, regardless of storedStatus.
 * 2. Date-only memberships (yyyy-MM-dd) remain valid through 23:59:59.999 of the expiry date
 *    in the gym's configured timezone, and become EXPIRED from the start of the next calendar day.
 * 3. Memberships with start dates in the future evaluate to UPCOMING.
 * 4. Suspended, Frozen, and Pending statuses are respected authoritatively.
 */
object MembershipStatusManager {

    val DEFAULT_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
    const val DATE_FORMAT = "yyyy-MM-dd"

    /**
     * Determines authoritative membership status using start/expiry dates,
     * stored status, and configured timezone.
     */
    fun calculateStatus(
        storedStatus: MembershipStatus,
        startDate: String,
        expiryDate: String,
        referenceDate: Date = Date(),
        timeZone: TimeZone = DEFAULT_TIME_ZONE,
        isRevokedOrDeleted: Boolean = false
    ): MembershipStatus {
        if (isRevokedOrDeleted || storedStatus == MembershipStatus.SUSPENDED) {
            return MembershipStatus.SUSPENDED
        }
        if (storedStatus == MembershipStatus.FROZEN) {
            return MembershipStatus.FROZEN
        }
        if (storedStatus == MembershipStatus.PENDING) {
            return MembershipStatus.PENDING
        }

        if (expiryDate.isBlank()) {
            return MembershipStatus.EXPIRED
        }

        try {
            val calendar = Calendar.getInstance(timeZone)
            calendar.time = referenceDate

            // Strip time components for pure calendar-day comparison
            val refYear = calendar.get(Calendar.YEAR)
            val refMonth = calendar.get(Calendar.MONTH)
            val refDay = calendar.get(Calendar.DAY_OF_MONTH)

            val expiryCal = parseToCalendar(expiryDate, timeZone) ?: return storedStatus

            // Expiry calendar day end: valid through 23:59:59.999 of that calendar day.
            // If reference calendar date is strictly after expiry calendar date, it is EXPIRED.
            if (isCalendarAfter(refYear, refMonth, refDay, expiryCal)) {
                return MembershipStatus.EXPIRED
            }

            // Start date verification (if provided)
            if (startDate.isNotBlank()) {
                val startCal = parseToCalendar(startDate, timeZone)
                if (startCal != null && isCalendarBefore(refYear, refMonth, refDay, startCal)) {
                    return MembershipStatus.UPCOMING
                }
            }

            return MembershipStatus.ACTIVE
        } catch (e: Exception) {
            return storedStatus
        }
    }

    /**
     * Overload accepting String stored status (e.g. from Room DB).
     */
    fun calculateStatus(
        storedStatusStr: String,
        startDate: String,
        expiryDate: String,
        referenceDate: Date = Date(),
        timeZone: TimeZone = DEFAULT_TIME_ZONE
    ): MembershipStatus {
        val parsedStored = try {
            MembershipStatus.valueOf(storedStatusStr.trim().uppercase(Locale.getDefault()))
        } catch (e: Exception) {
            MembershipStatus.ACTIVE
        }
        return calculateStatus(
            storedStatus = parsedStored,
            startDate = startDate,
            expiryDate = expiryDate,
            referenceDate = referenceDate,
            timeZone = timeZone
        )
    }

    /**
     * Authoritative access check for gym check-in (QR or manual).
     * Enforces:
     * 1. Effective membership status must be ACTIVE.
     * 2. Rejection with specific message if EXPIRED, FROZEN, SUSPENDED, UPCOMING, or PENDING.
     * 3. Financial dues guard (balanceDue <= 0.0).
     */
    fun evaluateCheckInAccess(
        member: Member,
        referenceDate: Date = Date(),
        timeZone: TimeZone = DEFAULT_TIME_ZONE,
        freezePolicy: FreezePolicy = FreezePolicy()
    ): AccessValidationResult {
        val effective = calculateStatus(
            storedStatus = member.storedStatus,
            startDate = member.startDate,
            expiryDate = member.expiryDate,
            referenceDate = referenceDate,
            timeZone = timeZone
        )

        return when (effective) {
            MembershipStatus.EXPIRED -> AccessValidationResult(
                isAllowed = false,
                reason = "ACCESS DENIED: Membership for ${member.fullName} is EXPIRED (Expiry: ${member.expiryDate}). Please renew.",
                effectiveStatus = effective,
                memberCode = member.memberCode,
                memberName = member.fullName,
                expiryDate = member.expiryDate,
                balanceDue = member.balanceDue
            )
            MembershipStatus.FROZEN -> {
                if (freezePolicy.allowAccessDuringFreeze) {
                    AccessValidationResult(
                        isAllowed = true,
                        reason = "ACCESS GRANTED (Frozen Pass Policy): Welcome, ${member.fullName}!",
                        effectiveStatus = effective,
                        memberCode = member.memberCode,
                        memberName = member.fullName,
                        expiryDate = member.expiryDate,
                        balanceDue = member.balanceDue
                    )
                } else {
                    AccessValidationResult(
                        isAllowed = false,
                        reason = "ACCESS DENIED: Membership for ${member.fullName} is currently FROZEN.",
                        effectiveStatus = effective,
                        memberCode = member.memberCode,
                        memberName = member.fullName,
                        expiryDate = member.expiryDate,
                        balanceDue = member.balanceDue
                    )
                }
            }
            MembershipStatus.SUSPENDED -> AccessValidationResult(
                isAllowed = false,
                reason = "ACCESS DENIED: Account for ${member.fullName} is SUSPENDED.",
                effectiveStatus = effective,
                memberCode = member.memberCode,
                memberName = member.fullName,
                expiryDate = member.expiryDate,
                balanceDue = member.balanceDue
            )
            MembershipStatus.UPCOMING -> AccessValidationResult(
                isAllowed = false,
                reason = "ACCESS DENIED: Membership for ${member.fullName} has not started yet (Starts: ${member.startDate}).",
                effectiveStatus = effective,
                memberCode = member.memberCode,
                memberName = member.fullName,
                expiryDate = member.expiryDate,
                balanceDue = member.balanceDue
            )
            MembershipStatus.PENDING -> AccessValidationResult(
                isAllowed = false,
                reason = "ACCESS DENIED: Membership for ${member.fullName} is pending activation.",
                effectiveStatus = effective,
                memberCode = member.memberCode,
                memberName = member.fullName,
                expiryDate = member.expiryDate,
                balanceDue = member.balanceDue
            )
            MembershipStatus.ACTIVE -> {
                if (member.balanceDue > 0.0) {
                    AccessValidationResult(
                        isAllowed = false,
                        reason = "ACCESS DENIED: Outstanding dues of ₹${String.format(Locale.US, "%.0f", member.balanceDue)}. Please clear balance at reception.",
                        effectiveStatus = effective,
                        memberCode = member.memberCode,
                        memberName = member.fullName,
                        expiryDate = member.expiryDate,
                        balanceDue = member.balanceDue
                    )
                } else {
                    AccessValidationResult(
                        isAllowed = true,
                        reason = "ACCESS GRANTED: Welcome, ${member.fullName}!",
                        effectiveStatus = effective,
                        memberCode = member.memberCode,
                        memberName = member.fullName,
                        expiryDate = member.expiryDate,
                        balanceDue = member.balanceDue
                    )
                }
            }
        }
    }

    /**
     * Checks if a membership is expired relative to reference date and timezone.
     */
    fun isExpired(
        expiryDate: String,
        referenceDate: Date = Date(),
        timeZone: TimeZone = DEFAULT_TIME_ZONE
    ): Boolean {
        val expiryCal = parseToCalendar(expiryDate, timeZone) ?: return false
        val refCal = Calendar.getInstance(timeZone).apply { time = referenceDate }
        return isCalendarAfter(
            refCal.get(Calendar.YEAR),
            refCal.get(Calendar.MONTH),
            refCal.get(Calendar.DAY_OF_MONTH),
            expiryCal
        )
    }

    /**
     * Calculates days remaining until membership expires.
     * Returns negative number if already expired.
     */
    fun daysUntilExpiry(
        expiryDate: String,
        referenceDate: Date = Date(),
        timeZone: TimeZone = DEFAULT_TIME_ZONE
    ): Long {
        val expiryCal = parseToCalendar(expiryDate, timeZone) ?: return 0
        val refCal = Calendar.getInstance(timeZone).apply {
            time = referenceDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val expZeroCal = Calendar.getInstance(timeZone).apply {
            time = expiryCal.time
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMillis = expZeroCal.timeInMillis - refCal.timeInMillis
        return diffMillis / (24 * 60 * 60 * 1000)
    }

    /**
     * Reconciles a list of members, returning any that need database status updates.
     */
    fun findStaleStatusMembers(members: List<Member>): List<Member> {
        return members.filter { member ->
            val effective = calculateStatus(
                storedStatus = member.storedStatus,
                startDate = member.startDate,
                expiryDate = member.expiryDate
            )
            member.storedStatus != effective
        }
    }

    // Helper: Parse yyyy-MM-dd into Calendar with specified TimeZone
    private fun parseToCalendar(dateStr: String, timeZone: TimeZone): Calendar? {
        return try {
            val sdf = SimpleDateFormat(DATE_FORMAT, Locale.US)
            sdf.timeZone = timeZone
            val parsed = sdf.parse(dateStr.trim()) ?: return null
            Calendar.getInstance(timeZone).apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (e: Exception) {
            null
        }
    }

    // Returns true if (year, month, day) is strictly after targetCal (which is normalized to 00:00:00)
    private fun isCalendarAfter(year: Int, month: Int, day: Int, targetCal: Calendar): Boolean {
        val targetYear = targetCal.get(Calendar.YEAR)
        if (year > targetYear) return true
        if (year < targetYear) return false

        val targetMonth = targetCal.get(Calendar.MONTH)
        if (month > targetMonth) return true
        if (month < targetMonth) return false

        val targetDay = targetCal.get(Calendar.DAY_OF_MONTH)
        return day > targetDay
    }

    // Returns true if (year, month, day) is strictly before targetCal
    private fun isCalendarBefore(year: Int, month: Int, day: Int, targetCal: Calendar): Boolean {
        val targetYear = targetCal.get(Calendar.YEAR)
        if (year < targetYear) return true
        if (year > targetYear) return false

        val targetMonth = targetCal.get(Calendar.MONTH)
        if (month < targetMonth) return true
        if (month > targetMonth) return false

        val targetDay = targetCal.get(Calendar.DAY_OF_MONTH)
        return day < targetDay
    }
}
