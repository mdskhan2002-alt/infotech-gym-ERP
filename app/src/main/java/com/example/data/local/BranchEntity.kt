package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.Branch

/**
 * Room Entity representing a Gym Branch in local storage.
 * Enforces strict multi-tenancy with an organizationId field and performance indices.
 */
@Entity(
    tableName = "branches",
    indices = [
        Index(value = ["organizationId"]),
        Index(value = ["organizationId", "code"], unique = true)
    ]
)
data class BranchEntity(
    @PrimaryKey
    val id: String,
    val organizationId: String,
    val name: String,
    val code: String,
    val phone: String,
    val address: String,
    val operatingHours: String = "06:00 AM - 10:00 PM",
    val managerName: String = "",
    val memberCount: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

fun Branch.toEntity(): BranchEntity = BranchEntity(
    id = this.id,
    organizationId = this.orgId,
    name = this.name,
    code = this.code,
    phone = this.phone,
    address = this.address,
    operatingHours = this.operatingHours,
    managerName = this.managerName,
    memberCount = this.memberCount,
    isActive = true
)

fun BranchEntity.toDomainModel(): Branch = Branch(
    id = this.id,
    orgId = this.organizationId,
    name = this.name,
    code = this.code,
    phone = this.phone,
    address = this.address,
    operatingHours = this.operatingHours,
    managerName = this.managerName,
    memberCount = this.memberCount
)

/**
 * Type alias for Room Branch entity naming convention.
 */
typealias BranchRoomEntity = BranchEntity
