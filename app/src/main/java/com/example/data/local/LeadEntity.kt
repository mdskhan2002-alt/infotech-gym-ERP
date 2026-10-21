package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.Lead
import com.example.data.LeadStage

/**
 * Room Entity representing a Gym Lead / Prospective Member.
 * Strictly enforces tenant isolation via [organizationId] and [branchId].
 * Includes status tracking with explicit support for 'Follow-up' and 'Converted' states.
 */
@Entity(
    tableName = "leads",
    indices = [
        Index(value = ["organizationId"]),
        Index(value = ["organizationId", "branchId"]),
        Index(value = ["organizationId", "status"]),
        Index(value = ["organizationId", "phone"]),
        Index(value = ["organizationId", "fullName"]),
        Index(value = ["organizationId", "nextFollowUp"])
    ]
)
data class LeadEntity(
    @PrimaryKey
    val id: String,
    val organizationId: String,
    val branchId: String,
    val fullName: String,
    val phone: String,
    val email: String,
    val source: String,
    val status: String, // E.g., "Follow-up", "Converted", "New", "Contacted", "Trial Booked", "Trial Completed", "Lost"
    val interestedPlan: String,
    val nextFollowUp: String,
    val notes: String,
    val trialDate: String? = null,
    val estimatedBudget: Double = 0.0,
    val convertedMemberId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Maps domain [Lead] model to [LeadEntity] for Room persistence.
 */
fun Lead.toEntity(): LeadEntity = LeadEntity(
    id = this.id,
    organizationId = this.orgId,
    branchId = this.branchId,
    fullName = this.fullName,
    phone = this.phone,
    email = this.email,
    source = this.source,
    status = when (this.stage) {
        LeadStage.FOLLOW_UP -> "Follow-up"
        LeadStage.CONVERTED -> "Converted"
        LeadStage.NEW -> "New Lead"
        LeadStage.CONTACTED -> "Contacted"
        LeadStage.TRIAL_BOOKED -> "Trial Booked"
        LeadStage.TRIAL_COMPLETED -> "Trial Completed"
        LeadStage.LOST -> "Lost"
    },
    interestedPlan = this.interestedPlan,
    nextFollowUp = this.nextFollowUp,
    notes = this.notes,
    trialDate = this.trialDate,
    estimatedBudget = 0.0,
    convertedMemberId = null,
    createdAt = System.currentTimeMillis(),
    updatedAt = System.currentTimeMillis()
)

/**
 * Maps [LeadEntity] back to domain [Lead] model.
 */
fun LeadEntity.toDomainModel(): Lead {
    val stageEnum = when (this.status.trim().lowercase()) {
        "follow-up", "follow up", "follow_up" -> LeadStage.FOLLOW_UP
        "converted" -> LeadStage.CONVERTED
        "trial booked", "trial_booked" -> LeadStage.TRIAL_BOOKED
        "trial completed", "trial_completed" -> LeadStage.TRIAL_COMPLETED
        "contacted" -> LeadStage.CONTACTED
        "lost" -> LeadStage.LOST
        else -> LeadStage.NEW
    }
    return Lead(
        id = this.id,
        orgId = this.organizationId,
        branchId = this.branchId,
        fullName = this.fullName,
        phone = this.phone,
        email = this.email,
        source = this.source,
        stage = stageEnum,
        interestedPlan = this.interestedPlan,
        nextFollowUp = this.nextFollowUp,
        notes = this.notes,
        trialDate = this.trialDate
    )
}
