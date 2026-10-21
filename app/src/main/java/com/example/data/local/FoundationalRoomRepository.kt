package com.example.data.local

import com.example.data.Branch
import com.example.data.Lead
import com.example.data.Member
import com.example.data.MembershipPlan
import com.example.data.Organization
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Clean Architecture Repository providing multi-tenant local data persistence
 * for foundational entities (Organizations, Members, Branches, MembershipPlans, and Leads).
 * Guarantees strict organizationId isolation across all operations.
 */
class FoundationalRoomRepository(
    private val organizationDao: OrganizationDao,
    private val memberDao: MemberDao,
    private val branchDao: BranchDao,
    private val membershipPlanDao: MembershipPlanDao,
    private val leadDao: LeadDao? = null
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

    suspend fun updateMemberTrainer(organizationId: String, memberId: String, trainerId: String?, trainerName: String?) {
        memberDao.updateTrainerAssignment(organizationId, memberId, trainerId, trainerName)
    }

    fun getMembersWithTrainer(organizationId: String): Flow<List<Member>> =
        memberDao.getMembersWithTrainer(organizationId).map { list -> list.map { it.toDomainModel() } }

    fun getMembersWithTrainerByBranch(organizationId: String, branchId: String): Flow<List<Member>> =
        memberDao.getMembersWithTrainerByBranch(organizationId, branchId).map { list -> list.map { it.toDomainModel() } }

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

    // ==========================================
    // LEADS & PROSPECTS (Tenant-isolated)
    // ==========================================

    fun getLeadsByOrganization(organizationId: String): Flow<List<Lead>> =
        leadDao?.getLeadsByOrganization(organizationId)?.map { list -> list.map { it.toDomainModel() } }
            ?: flowOf(emptyList())

    fun getFollowUpLeads(organizationId: String): Flow<List<Lead>> =
        leadDao?.getFollowUpLeads(organizationId)?.map { list -> list.map { it.toDomainModel() } }
            ?: flowOf(emptyList())

    fun getConvertedLeads(organizationId: String): Flow<List<Lead>> =
        leadDao?.getConvertedLeads(organizationId)?.map { list -> list.map { it.toDomainModel() } }
            ?: flowOf(emptyList())

    fun searchLeads(organizationId: String, query: String): Flow<List<Lead>> =
        leadDao?.searchLeads(organizationId, query)?.map { list -> list.map { it.toDomainModel() } }
            ?: flowOf(emptyList())

    suspend fun saveLead(lead: Lead) {
        leadDao?.insert(lead.toEntity())
    }

    suspend fun saveLeads(leads: List<Lead>) {
        leadDao?.insertAll(leads.map { it.toEntity() })
    }

    suspend fun updateLeadFollowUp(organizationId: String, leadId: String, nextFollowUp: String, notes: String) {
        leadDao?.updateFollowUp(organizationId, leadId, "Follow-up", nextFollowUp, notes)
    }

    suspend fun convertLeadToMember(organizationId: String, leadId: String, memberId: String) {
        leadDao?.markConverted(organizationId, leadId, memberId)
    }

    suspend fun deleteLead(organizationId: String, leadId: String) {
        leadDao?.deleteById(organizationId, leadId)
    }

    /**
     * Seeds initial foundational entities into the local database if unpopulated.
     */
    suspend fun seedFoundationalDataIfEmpty(
        organization: Organization,
        branches: List<Branch>,
        plans: List<MembershipPlan>,
        members: List<Member>,
        leads: List<Lead> = emptyList()
    ) {
        val existingOrg = organizationDao.getOrganizationDirect(organization.id)
        if (existingOrg == null) {
            organizationDao.insert(organization.toEntity())
            branchDao.insertAll(branches.map { it.toEntity() })
            membershipPlanDao.insertAll(plans.map { it.toEntity() })
            memberDao.insertAll(members.map { it.toMemberEntity() })
            if (leads.isNotEmpty()) {
                leadDao?.insertAll(leads.map { it.toEntity() })
            }
        }
    }
}
