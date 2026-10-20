package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Gym Branches.
 * Strictly enforces tenant isolation by scoping all queries to organizationId.
 */
@Dao
interface BranchDao {

    @Query("SELECT * FROM branches WHERE organizationId = :organizationId ORDER BY name ASC")
    fun getBranchesByOrganization(organizationId: String): Flow<List<BranchEntity>>

    @Query("SELECT * FROM branches WHERE organizationId = :organizationId AND id = :branchId LIMIT 1")
    fun getBranchById(organizationId: String, branchId: String): Flow<BranchEntity?>

    @Query("SELECT * FROM branches WHERE organizationId = :organizationId AND id = :branchId LIMIT 1")
    suspend fun getBranchDirect(organizationId: String, branchId: String): BranchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(branch: BranchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(branches: List<BranchEntity>)

    @Update
    suspend fun update(branch: BranchEntity)

    @Delete
    suspend fun delete(branch: BranchEntity)

    @Query("DELETE FROM branches WHERE organizationId = :organizationId AND id = :branchId")
    suspend fun deleteById(organizationId: String, branchId: String)

    @Query("SELECT COUNT(*) FROM branches WHERE organizationId = :organizationId")
    suspend fun countBranches(organizationId: String): Int
}
