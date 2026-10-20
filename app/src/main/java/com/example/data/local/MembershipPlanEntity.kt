package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.MembershipPlan

/**
 * Room Entity representing a Membership Plan in local storage.
 * Enforces strict multi-tenancy with an organizationId field and performance indices.
 */
@Entity(
    tableName = "membership_plans",
    indices = [
        Index(value = ["organizationId"]),
        Index(value = ["organizationId", "name"])
    ]
)
data class MembershipPlanEntity(
    @PrimaryKey
    val id: String,
    val organizationId: String,
    val name: String,
    val durationDays: Int,
    val price: Double,
    val registrationFee: Double = 0.0,
    val description: String = "",
    val includesPersonalTraining: Boolean = false,
    val includesGroupClasses: Boolean = true,
    val freezeAllowedDays: Int = 15,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

fun MembershipPlan.toEntity(): MembershipPlanEntity = MembershipPlanEntity(
    id = this.id,
    organizationId = this.orgId,
    name = this.name,
    durationDays = this.durationDays,
    price = this.price,
    registrationFee = this.registrationFee,
    description = this.description,
    includesPersonalTraining = this.includesPersonalTraining,
    includesGroupClasses = this.includesGroupClasses,
    freezeAllowedDays = this.freezeAllowedDays,
    isActive = true
)

fun MembershipPlanEntity.toDomainModel(): MembershipPlan = MembershipPlan(
    id = this.id,
    orgId = this.organizationId,
    name = this.name,
    durationDays = this.durationDays,
    price = this.price,
    registrationFee = this.registrationFee,
    description = this.description,
    includesPersonalTraining = this.includesPersonalTraining,
    includesGroupClasses = this.includesGroupClasses,
    freezeAllowedDays = this.freezeAllowedDays
)

/**
 * Type alias for Room MembershipPlan entity naming convention.
 */
typealias MembershipPlanRoomEntity = MembershipPlanEntity
