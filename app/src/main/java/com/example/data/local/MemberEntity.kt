package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.Member
import com.example.data.MembershipStatus
import java.util.UUID

/**
 * Room Entity representing a Gym Member in local storage.
 * Enforces strict multi-tenancy with an organizationId field and performance indices.
 */
@Entity(
    tableName = "members",
    indices = [
        Index(value = ["organizationId"]),
        Index(value = ["organizationId", "branchId"]),
        Index(value = ["organizationId", "memberCode"], unique = true),
        Index(value = ["organizationId", "phone"]),
        Index(value = ["organizationId", "email"])
    ]
)
data class MemberEntity(
    @PrimaryKey
    val id: String,
    val organizationId: String,
    val branchId: String,
    val memberCode: String,
    val fullName: String,
    val phone: String,
    val email: String,
    val joinDate: String,
    val planId: String,
    val planName: String,
    val storedStatus: String = "ACTIVE",
    val startDate: String,
    val expiryDate: String,
    val balanceDue: Double = 0.0,
    val assignedTrainerId: String? = null,
    val assignedTrainerName: String? = null,
    val gender: String = "Male",
    val emergencyContact: String = "",
    val qrToken: String = UUID.randomUUID().toString(),
    val whatsappConsent: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

fun Member.toMemberEntity(): MemberEntity = MemberEntity(
    id = this.id,
    organizationId = this.orgId,
    branchId = this.branchId,
    memberCode = this.memberCode,
    fullName = this.fullName,
    phone = this.phone,
    email = this.email,
    joinDate = this.joinDate,
    planId = this.planId,
    planName = this.planName,
    storedStatus = this.storedStatus.name,
    startDate = this.startDate,
    expiryDate = this.expiryDate,
    balanceDue = this.balanceDue,
    assignedTrainerId = this.assignedTrainerId,
    assignedTrainerName = this.assignedTrainerName,
    gender = this.gender,
    emergencyContact = this.emergencyContact,
    qrToken = this.qrToken,
    whatsappConsent = this.whatsappConsent
)

fun MemberEntity.toDomainModel(): Member = Member(
    id = this.id,
    orgId = this.organizationId,
    branchId = this.branchId,
    memberCode = this.memberCode,
    fullName = this.fullName,
    phone = this.phone,
    email = this.email,
    joinDate = this.joinDate,
    planId = this.planId,
    planName = this.planName,
    storedStatus = try {
        MembershipStatus.valueOf(this.storedStatus)
    } catch (e: Exception) {
        MembershipStatus.ACTIVE
    },
    startDate = this.startDate,
    expiryDate = this.expiryDate,
    balanceDue = this.balanceDue,
    assignedTrainerId = this.assignedTrainerId,
    assignedTrainerName = this.assignedTrainerName,
    gender = this.gender,
    emergencyContact = this.emergencyContact,
    qrToken = this.qrToken,
    whatsappConsent = this.whatsappConsent
)

/**
 * Type alias for Room Member entity naming convention.
 */
typealias MemberRoomEntity = MemberEntity
