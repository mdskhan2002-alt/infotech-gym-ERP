package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Room Membership table.
 * Adheres to reactive Flow returns for observing data and suspend functions for writes.
 */
@Dao
interface MembershipDao {

    @Query("SELECT * FROM memberships ORDER BY fullName ASC")
    fun getAllMemberships(): Flow<List<MembershipEntity>>

    @Query("SELECT * FROM memberships WHERE orgId = :orgId ORDER BY fullName ASC")
    fun getMembershipsByOrg(orgId: String): Flow<List<MembershipEntity>>

    @Query("SELECT * FROM memberships WHERE orgId = :orgId AND branchId = :branchId ORDER BY fullName ASC")
    fun getMembershipsByBranch(orgId: String, branchId: String): Flow<List<MembershipEntity>>

    @Query("SELECT * FROM memberships WHERE id = :id LIMIT 1")
    suspend fun getMembershipById(id: String): MembershipEntity?

    @Query("SELECT * FROM memberships WHERE memberCode = :memberCode LIMIT 1")
    suspend fun getMembershipByCode(memberCode: String): MembershipEntity?

    @Query("SELECT * FROM memberships WHERE memberCode = :query OR id = :query OR phone = :query LIMIT 1")
    suspend fun findMembershipForCheckIn(query: String): MembershipEntity?

    @Query("SELECT * FROM memberships WHERE orgId = :orgId AND (memberCode = :query OR id = :query OR phone = :query) LIMIT 1")
    suspend fun findMembershipForCheckInByOrg(orgId: String, query: String): MembershipEntity?

    @Query("SELECT * FROM memberships WHERE orgId = :orgId AND id = :id LIMIT 1")
    suspend fun getMembershipByIdAndOrg(orgId: String, id: String): MembershipEntity?

    @Query("SELECT * FROM memberships WHERE orgId = :orgId ORDER BY fullName ASC")
    suspend fun getMembershipsListByOrg(orgId: String): List<MembershipEntity>

    @Query("DELETE FROM memberships WHERE orgId = :orgId")
    suspend fun clearByOrg(orgId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembership(membership: MembershipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemberships(memberships: List<MembershipEntity>)

    @Update
    suspend fun updateMembership(membership: MembershipEntity)

    @Query("UPDATE memberships SET storedStatus = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("UPDATE memberships SET balanceDue = :newBalance WHERE id = :id")
    suspend fun updateBalance(id: String, newBalance: Double)

    @Delete
    suspend fun deleteMembership(membership: MembershipEntity)

    @Query("DELETE FROM memberships WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM memberships")
    suspend fun clearAll()
}
