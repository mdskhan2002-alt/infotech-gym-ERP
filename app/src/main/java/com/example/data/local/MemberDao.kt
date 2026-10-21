package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Gym Members.
 * Strictly enforces tenant isolation by scoping all queries to organizationId.
 */
@Dao
interface MemberDao {

    @Query("SELECT * FROM members WHERE organizationId = :organizationId ORDER BY fullName ASC")
    fun getMembersByOrganization(organizationId: String): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE organizationId = :organizationId AND id = :memberId LIMIT 1")
    fun getMemberById(organizationId: String, memberId: String): Flow<MemberEntity?>

    @Query("SELECT * FROM members WHERE organizationId = :organizationId AND id = :memberId LIMIT 1")
    suspend fun getMemberDirect(organizationId: String, memberId: String): MemberEntity?

    @Query("SELECT * FROM members WHERE organizationId = :organizationId AND branchId = :branchId ORDER BY fullName ASC")
    fun getMembersByBranch(organizationId: String, branchId: String): Flow<List<MemberEntity>>

    @Query("""
        SELECT * FROM members 
        WHERE organizationId = :organizationId 
          AND (fullName LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%' OR memberCode LIKE '%' || :query || '%')
        ORDER BY fullName ASC
    """)
    fun searchMembers(organizationId: String, query: String): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE organizationId = :organizationId AND balanceDue > 0.0 ORDER BY balanceDue DESC")
    fun getMembersWithBalanceDue(organizationId: String): Flow<List<MemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(member: MemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(members: List<MemberEntity>)

    @Update
    suspend fun update(member: MemberEntity)

    @Delete
    suspend fun delete(member: MemberEntity)

    @Query("DELETE FROM members WHERE organizationId = :organizationId AND id = :memberId")
    suspend fun deleteById(organizationId: String, memberId: String)

    @Query("SELECT COUNT(*) FROM members WHERE organizationId = :organizationId")
    suspend fun countMembers(organizationId: String): Int

    @Query("UPDATE members SET assignedTrainerId = :trainerId, assignedTrainerName = :trainerName WHERE organizationId = :organizationId AND id = :memberId")
    suspend fun updateTrainerAssignment(organizationId: String, memberId: String, trainerId: String?, trainerName: String?)

    @Query("SELECT * FROM members WHERE organizationId = :organizationId AND assignedTrainerId IS NOT NULL AND assignedTrainerId != '' ORDER BY fullName ASC")
    fun getMembersWithTrainer(organizationId: String): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE organizationId = :organizationId AND branchId = :branchId AND assignedTrainerId IS NOT NULL AND assignedTrainerId != '' ORDER BY fullName ASC")
    fun getMembersWithTrainerByBranch(organizationId: String, branchId: String): Flow<List<MemberEntity>>
}
