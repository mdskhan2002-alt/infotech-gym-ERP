package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object (DAO) for Gym Leads and prospective members.
 * Enforces strict multi-tenant isolation by requiring organizationId across queries.
 * Provides specialized queries for tracking statuses like 'Follow-up' and 'Converted'.
 */
@Dao
interface LeadDao {

    @Query("SELECT * FROM leads WHERE organizationId = :organizationId ORDER BY updatedAt DESC")
    fun getLeadsByOrganization(organizationId: String): Flow<List<LeadEntity>>

    @Query("SELECT * FROM leads WHERE organizationId = :organizationId AND branchId = :branchId ORDER BY updatedAt DESC")
    fun getLeadsByBranch(organizationId: String, branchId: String): Flow<List<LeadEntity>>

    @Query("SELECT * FROM leads WHERE organizationId = :organizationId AND id = :leadId LIMIT 1")
    fun getLeadById(organizationId: String, leadId: String): Flow<LeadEntity?>

    @Query("SELECT * FROM leads WHERE organizationId = :organizationId AND id = :leadId LIMIT 1")
    suspend fun getLeadDirect(organizationId: String, leadId: String): LeadEntity?

    @Query("SELECT * FROM leads WHERE organizationId = :organizationId AND (status = :status OR UPPER(status) = UPPER(:status)) ORDER BY nextFollowUp ASC")
    fun getLeadsByStatus(organizationId: String, status: String): Flow<List<LeadEntity>>

    @Query("SELECT * FROM leads WHERE organizationId = :organizationId AND (status = 'Follow-up' OR status = 'Follow Up' OR status = 'FOLLOW_UP') ORDER BY nextFollowUp ASC")
    fun getFollowUpLeads(organizationId: String): Flow<List<LeadEntity>>

    @Query("SELECT * FROM leads WHERE organizationId = :organizationId AND (status = 'Converted' OR status = 'CONVERTED') ORDER BY updatedAt DESC")
    fun getConvertedLeads(organizationId: String): Flow<List<LeadEntity>>

    @Query("""
        SELECT * FROM leads 
        WHERE organizationId = :organizationId 
          AND (fullName LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%' OR source LIKE '%' || :query || '%')
        ORDER BY updatedAt DESC
    """)
    fun searchLeads(organizationId: String, query: String): Flow<List<LeadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(lead: LeadEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(leads: List<LeadEntity>)

    @Update
    suspend fun update(lead: LeadEntity)

    @Query("UPDATE leads SET status = :status, nextFollowUp = :nextFollowUp, notes = :notes, updatedAt = :updatedAt WHERE organizationId = :organizationId AND id = :leadId")
    suspend fun updateFollowUp(
        organizationId: String,
        leadId: String,
        status: String = "Follow-up",
        nextFollowUp: String,
        notes: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE leads SET status = :status, updatedAt = :updatedAt WHERE organizationId = :organizationId AND id = :leadId")
    suspend fun updateStatus(
        organizationId: String,
        leadId: String,
        status: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE leads SET status = 'Converted', convertedMemberId = :convertedMemberId, updatedAt = :updatedAt WHERE organizationId = :organizationId AND id = :leadId")
    suspend fun markConverted(
        organizationId: String,
        leadId: String,
        convertedMemberId: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Delete
    suspend fun delete(lead: LeadEntity)

    @Query("DELETE FROM leads WHERE organizationId = :organizationId AND id = :leadId")
    suspend fun deleteById(organizationId: String, leadId: String)

    @Query("SELECT COUNT(*) FROM leads WHERE organizationId = :organizationId")
    suspend fun countLeads(organizationId: String): Int

    @Query("SELECT COUNT(*) FROM leads WHERE organizationId = :organizationId AND (status = :status OR UPPER(status) = UPPER(:status))")
    suspend fun countByStatus(organizationId: String, status: String): Int

    @Query("SELECT COUNT(*) FROM leads WHERE organizationId = :organizationId AND (status = 'Follow-up' OR status = 'Follow Up' OR status = 'FOLLOW_UP')")
    suspend fun countFollowUpLeads(organizationId: String): Int

    @Query("SELECT COUNT(*) FROM leads WHERE organizationId = :organizationId AND (status = 'Converted' OR status = 'CONVERTED')")
    suspend fun countConvertedLeads(organizationId: String): Int
}
