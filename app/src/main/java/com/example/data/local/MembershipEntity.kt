package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.MembershipStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Room Entity representing a gym membership record in local persistent storage.
 * Includes stored status tracking (ACTIVE, EXPIRED, FROZEN, SUSPENDED, PENDING),
 * authoritative start/expiry dates, and financial balance due.
 */
@Entity(tableName = "memberships")
data class MembershipEntity(
    @PrimaryKey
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
    val storedStatus: String, // "ACTIVE", "EXPIRED", "FROZEN", "SUSPENDED", "PENDING"
    val startDate: String,    // ISO format: yyyy-MM-dd
    val expiryDate: String,   // ISO format: yyyy-MM-dd
    val balanceDue: Double,
    val assignedTrainerId: String? = null,
    val assignedTrainerName: String? = null,
    val gender: String = "Male",
    val emergencyContact: String = "",
    val qrToken: String = ""
) {
    /**
     * Authoritatively calculates the effective membership status via MembershipStatusManager.
     */
    fun calculateEffectiveStatus(referenceDate: Date = Date()): MembershipStatus {
        return com.example.data.MembershipStatusManager.calculateStatus(
            storedStatusStr = storedStatus,
            startDate = startDate,
            expiryDate = expiryDate,
            referenceDate = referenceDate
        )
    }

    /**
     * Evaluates access check-in eligibility:
     * Requires effective status to be ACTIVE and zero outstanding balance due.
     */
    fun isEligibleForCheckIn(referenceDate: Date = Date()): Boolean {
        return calculateEffectiveStatus(referenceDate) == MembershipStatus.ACTIVE && balanceDue <= 0.0
    }
}
