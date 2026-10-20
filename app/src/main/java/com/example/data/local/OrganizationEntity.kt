package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.Organization

/**
 * Room Entity representing a Gym Organization in local storage.
 * Enforces strict multi-tenancy with an organizationId field and performance indices.
 */
@Entity(
    tableName = "organizations",
    indices = [
        Index(value = ["organizationId"]),
        Index(value = ["slug"], unique = true)
    ]
)
data class OrganizationEntity(
    @PrimaryKey
    val id: String,
    val organizationId: String,
    val name: String,
    val slug: String,
    val phone: String,
    val email: String,
    val address: String,
    val city: String = "Mumbai",
    val state: String = "Maharashtra",
    val pinCode: String = "400001",
    val gstin: String? = null,
    val status: String = "Active",
    val activeMembers: Int = 0,
    val maxMembers: Int = 500,
    val createdAt: Long = System.currentTimeMillis()
)

fun Organization.toEntity(): OrganizationEntity = OrganizationEntity(
    id = this.id,
    organizationId = this.id,
    name = this.name,
    slug = this.slug,
    phone = this.phone,
    email = this.email,
    address = this.address,
    city = this.city,
    state = this.state,
    pinCode = this.pinCode,
    gstin = this.gstin,
    status = this.status,
    activeMembers = this.activeMembers,
    maxMembers = this.maxMembers
)

fun OrganizationEntity.toDomainModel(): Organization = Organization(
    id = this.id,
    name = this.name,
    slug = this.slug,
    phone = this.phone,
    email = this.email,
    address = this.address,
    city = this.city,
    state = this.state,
    pinCode = this.pinCode,
    gstin = this.gstin,
    status = this.status,
    activeMembers = this.activeMembers,
    maxMembers = this.maxMembers
)
