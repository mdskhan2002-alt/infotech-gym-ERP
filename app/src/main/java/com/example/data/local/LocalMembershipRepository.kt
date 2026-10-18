package com.example.data.local

import com.example.data.Member
import com.example.data.MembershipPlan
import com.example.data.MembershipStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Repository layer connecting Room DAO with clean domain models.
 * Calculates and synchronizes authoritative status calculations.
 */
class LocalMembershipRepository(private val membershipDao: MembershipDao) {

    val allMembers: Flow<List<Member>> = membershipDao.getAllMemberships().map { entities ->
        entities.map { it.toDomainModel() }
    }

    fun getMembersByOrg(orgId: String): Flow<List<Member>> {
        return membershipDao.getMembershipsByOrg(orgId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    fun getMembersByBranch(orgId: String, branchId: String): Flow<List<Member>> {
        return membershipDao.getMembershipsByBranch(orgId, branchId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    suspend fun getMemberById(id: String): Member? {
        return membershipDao.getMembershipById(id)?.toDomainModel()
    }

    suspend fun getMemberByIdAndOrg(orgId: String, id: String): Member? {
        return membershipDao.getMembershipByIdAndOrg(orgId, id)?.toDomainModel()
    }

    suspend fun getMemberByCode(code: String): Member? {
        return membershipDao.getMembershipByCode(code)?.toDomainModel()
    }

    suspend fun findForCheckIn(query: String): Member? {
        return membershipDao.findMembershipForCheckIn(query.trim())?.toDomainModel()
    }

    suspend fun findForCheckInByOrg(orgId: String, query: String): Member? {
        return membershipDao.findMembershipForCheckInByOrg(orgId, query.trim())?.toDomainModel()
    }

    suspend fun insertMember(member: Member) {
        membershipDao.insertMembership(member.toEntity())
    }

    suspend fun insertAll(members: List<Member>) {
        membershipDao.insertMemberships(members.map { it.toEntity() })
    }

    suspend fun updateMember(member: Member) {
        membershipDao.updateMembership(member.toEntity())
    }

    suspend fun updateStatus(id: String, status: MembershipStatus) {
        membershipDao.updateStatus(id, status.name)
    }

    suspend fun deleteMember(id: String) {
        membershipDao.deleteById(id)
    }

    /**
     * Seed initial default members into Room DB if empty.
     */
    suspend fun seedInitialDataIfEmpty(initialMembers: List<Member>) {
        val existing = membershipDao.getMembershipById("mem_101")
        if (existing == null) {
            membershipDao.insertMemberships(initialMembers.map { it.toEntity() })
        }
    }
}

// Extension mappers
fun MembershipEntity.toDomainModel(): Member {
    val effectiveEnum = calculateEffectiveStatus()
    return Member(
        id = id,
        orgId = orgId,
        branchId = branchId,
        memberCode = memberCode,
        fullName = fullName,
        phone = phone,
        email = email,
        joinDate = joinDate,
        planId = planId,
        planName = planName,
        storedStatus = try {
            MembershipStatus.valueOf(storedStatus.uppercase(Locale.getDefault()))
        } catch (e: Exception) {
            MembershipStatus.ACTIVE
        },
        startDate = startDate,
        expiryDate = expiryDate,
        balanceDue = balanceDue,
        assignedTrainerId = assignedTrainerId,
        assignedTrainerName = assignedTrainerName,
        gender = gender,
        emergencyContact = emergencyContact,
        qrToken = qrToken.ifBlank { UUID.randomUUID().toString() }
    )
}

fun Member.toEntity(): MembershipEntity {
    return MembershipEntity(
        id = id,
        orgId = orgId,
        branchId = branchId,
        memberCode = memberCode,
        fullName = fullName,
        phone = phone,
        email = email,
        joinDate = joinDate,
        planId = planId,
        planName = planName,
        storedStatus = storedStatus.name,
        startDate = startDate,
        expiryDate = expiryDate,
        balanceDue = balanceDue,
        assignedTrainerId = assignedTrainerId,
        assignedTrainerName = assignedTrainerName,
        gender = gender,
        emergencyContact = emergencyContact,
        qrToken = qrToken
    )
}
