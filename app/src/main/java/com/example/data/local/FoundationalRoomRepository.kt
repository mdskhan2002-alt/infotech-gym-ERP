package com.example.data.local

import com.example.data.Branch
import com.example.data.Member
import com.example.data.MembershipPlan
import com.example.data.Organization
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Clean Architecture Repository providing multi-tenant local data persistence
 * for foundational entities (Organizations, Members, Branches, and MembershipPlans).
 * Guarantees strict organizationId isolation across all operations.
 */
class FoundationalRoomRepository(
    private val organizationDao: OrganizationDao,
    private val memberDao: MemberDao,
    private val branchDao: BranchDao,
    private val membershipPlanDao: MembershipPlanDao
) {
    // ==========================================
    // ORGANIZATIONS
    // ==========================================

    fun getAllOrganizations(): Flow<List<Organization>> =
        organizationDao.getAllOrganizations().map { list -> list.map { it.toDomainModel() } }

    fun getOrganization(organizationId: String): Flow<Organization?> =
        organizationDao.getOrganizationById(organizationId).map { it?.toDomainModel() }

    suspend fun saveOrganization(organization: Organization) {
        organizationDao.insert(organization.toEntity())
    }

    suspend fun deleteOrganization(organizationId: String) {
        organizationDao.deleteById(organizationId)
    }

    // ==========================================
    // MEMBERS (Tenant-isolated)
    // ==========================================

    fun getMembersByOrganization(organizationId: String): Flow<List<Member>> =
        memberDao.getMembersByOrganization(organizationId).map { list -> list.map { it.toDomainModel() } }

    fun getMemberById(organizationId: String, memberId: String): Flow<Member?> =
        memberDao.getMemberById(organizationId, memberId).map { it?.toDomainModel() }

    fun getMembersByBranch(organizationId: String, branchId: String): Flow<List<Member>> =
        memberDao.getMembersByBranch(organizationId, branchId).map { list -> list.map { it.toDomainModel() } }

    fun searchMembers(organizationId: String, query: String): Flow<List<Member>> =
        memberDao.searchMembers(organizationId, query).map { list -> list.map { it.toDomainModel() } }

    suspend fun saveMember(member: Member) {
        memberDao.insert(member.toMemberEntity())
    }

    suspend fun saveMembers(members: List<Member>) {
        memberDao.insertAll(members.map { it.toMemberEntity() })
    }

    suspend fun deleteMember(organizationId: String, memberId: String) {
        memberDao.deleteById(organizationId, memberId)
    }

    // ==========================================
    // BRANCHES (Tenant-isolated)
    // ==========================================

    fun getBranchesByOrganization(organizationId: String): Flow<List<Branch>> =
        branchDao.getBranchesByOrganization(organizationId).map { list -> list.map { it.toDomainModel() } }

    fun getBranchById(organizationId: String, branchId: String): Flow<Branch?> =
        branchDao.getBranchById(organizationId, branchId).map { it?.toDomainModel() }

    suspend fun saveBranch(branch: Branch) {
        branchDao.insert(branch.toEntity())
    }

    suspend fun saveBranches(branches: List<Branch>) {
        branchDao.insertAll(branches.map { it.toEntity() })
    }

    suspend fun deleteBranch(organizationId: String, branchId: String) {
        branchDao.deleteById(organizationId, branchId)
    }

    // ==========================================
    // MEMBERSHIP PLANS (Tenant-isolated)
    // ==========================================

    fun getPlansByOrganization(organizationId: String): Flow<List<MembershipPlan>> =
        membershipPlanDao.getPlansByOrganization(organizationId).map { list -> list.map { it.toDomainModel() } }

    fun getPlanById(organizationId: String, planId: String): Flow<MembershipPlan?> =
        membershipPlanDao.getPlanById(organizationId, planId).map { it?.toDomainModel() }

    suspend fun savePlan(plan: MembershipPlan) {
        membershipPlanDao.insert(plan.toEntity())
    }

    suspend fun savePlans(plans: List<MembershipPlan>) {
        membershipPlanDao.insertAll(plans.map { it.toEntity() })
    }

    suspend fun deletePlan(organizationId: String, planId: String) {
        membershipPlanDao.deleteById(organizationId, planId)
    }

    /**
     * Seeds initial foundational entities into the local database if unpopulated.
     */
    suspend fun seedFoundationalDataIfEmpty(
        organization: Organization,
        branches: List<Branch>,
        plans: List<MembershipPlan>,
        members: List<Member>
    ) {
        val existingOrg = organizationDao.getOrganizationDirect(organization.id)
        if (existingOrg == null) {
            organizationDao.insert(organization.toEntity())
            branchDao.insertAll(branches.map { it.toEntity() })
            membershipPlanDao.insertAll(plans.map { it.toEntity() })
            memberDao.insertAll(members.map { it.toMemberEntity() })
        }
    }
}
