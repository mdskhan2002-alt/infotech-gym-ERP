package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Membership Plans.
 * Strictly enforces tenant isolation by scoping all queries to organizationId.
 */
@Dao
interface MembershipPlanDao {

    @Query("SELECT * FROM membership_plans WHERE organizationId = :organizationId ORDER BY price ASC")
    fun getPlansByOrganization(organizationId: String): Flow<List<MembershipPlanEntity>>

    @Query("SELECT * FROM membership_plans WHERE organizationId = :organizationId AND id = :planId LIMIT 1")
    fun getPlanById(organizationId: String, planId: String): Flow<MembershipPlanEntity?>

    @Query("SELECT * FROM membership_plans WHERE organizationId = :organizationId AND id = :planId LIMIT 1")
    suspend fun getPlanDirect(organizationId: String, planId: String): MembershipPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(plan: MembershipPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(plans: List<MembershipPlanEntity>)

    @Update
    suspend fun update(plan: MembershipPlanEntity)

    @Delete
    suspend fun delete(plan: MembershipPlanEntity)

    @Query("DELETE FROM membership_plans WHERE organizationId = :organizationId AND id = :planId")
    suspend fun deleteById(organizationId: String, planId: String)
}
