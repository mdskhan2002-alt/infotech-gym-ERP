package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Organizations.
 */
@Dao
interface OrganizationDao {

    @Query("SELECT * FROM organizations ORDER BY name ASC")
    fun getAllOrganizations(): Flow<List<OrganizationEntity>>

    @Query("SELECT * FROM organizations WHERE organizationId = :organizationId LIMIT 1")
    fun getOrganizationById(organizationId: String): Flow<OrganizationEntity?>

    @Query("SELECT * FROM organizations WHERE organizationId = :organizationId LIMIT 1")
    suspend fun getOrganizationDirect(organizationId: String): OrganizationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(organization: OrganizationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(organizations: List<OrganizationEntity>)

    @Update
    suspend fun update(organization: OrganizationEntity)

    @Delete
    suspend fun delete(organization: OrganizationEntity)

    @Query("DELETE FROM organizations WHERE organizationId = :organizationId")
    suspend fun deleteById(organizationId: String)
}
