package com.example.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.Lead
import com.example.data.LeadStage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit and Robolectric tests for [LeadEntity] and [LeadDao].
 * Verifies tenant isolation, status queries ('Follow-up', 'Converted'),
 * conversion workflows, and bidirectional domain mapping.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LeadDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var leadDao: LeadDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = AppDatabase.createInMemoryDatabase(context)
        leadDao = database.leadDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testInsertAndGetLeadsByOrganization() = runBlocking {
        val lead1 = LeadEntity(
            id = "lead_test_1",
            organizationId = "org_titan",
            branchId = "br_titan_downtown",
            fullName = "Ananya Sharma",
            phone = "+91 98765 43210",
            email = "ananya@gmail.com",
            source = "Instagram Ad",
            status = "Follow-up",
            interestedPlan = "Annual Platinum",
            nextFollowUp = "Tomorrow 11:00 AM",
            notes = "Interested in morning personal training"
        )

        val lead2 = LeadEntity(
            id = "lead_test_2",
            organizationId = "org_titan",
            branchId = "br_titan_downtown",
            fullName = "Vikram Malhotra",
            phone = "+91 98111 22334",
            email = "vikram@yahoo.com",
            source = "Walk-in",
            status = "Converted",
            interestedPlan = "Quarterly Pass",
            nextFollowUp = "",
            notes = "Joined today"
        )

        val otherOrgLead = LeadEntity(
            id = "lead_test_other",
            organizationId = "org_iron",
            branchId = "br_iron_crossfit",
            fullName = "Other Gym Lead",
            phone = "+91 90000 00000",
            email = "other@iron.in",
            source = "Referral",
            status = "Follow-up",
            interestedPlan = "CrossFit Month",
            nextFollowUp = "Next Week",
            notes = "Other gym"
        )

        leadDao.insert(lead1)
        leadDao.insert(lead2)
        leadDao.insert(otherOrgLead)

        // Strict multi-tenant verification
        val titanLeads = leadDao.getLeadsByOrganization("org_titan").first()
        assertEquals(2, titanLeads.size)
        assertTrue(titanLeads.any { it.id == "lead_test_1" })
        assertTrue(titanLeads.any { it.id == "lead_test_2" })
        assertFalse(titanLeads.any { it.id == "lead_test_other" })

        val ironLeads = leadDao.getLeadsByOrganization("org_iron").first()
        assertEquals(1, ironLeads.size)
        assertEquals("lead_test_other", ironLeads.first().id)
    }

    @Test
    fun testStatusFiltering_FollowUpAndConverted() = runBlocking {
        val followUpLead = LeadEntity(
            id = "lead_followup_1",
            organizationId = "org_titan",
            branchId = "br_titan_downtown",
            fullName = "Deepak Verma",
            phone = "+91 97777 88888",
            email = "deepak@gmail.com",
            source = "Website",
            status = "Follow-up",
            interestedPlan = "Monthly Plan",
            nextFollowUp = "Tomorrow 5:00 PM",
            notes = "Needs discount confirmation"
        )

        val convertedLead = LeadEntity(
            id = "lead_converted_1",
            organizationId = "org_titan",
            branchId = "br_titan_downtown",
            fullName = "Pooja Nair",
            phone = "+91 96666 55555",
            email = "pooja@nair.com",
            source = "Referral",
            status = "Converted",
            interestedPlan = "Annual Pass",
            nextFollowUp = "",
            notes = "Enrolled with full payment"
        )

        leadDao.insert(followUpLead)
        leadDao.insert(convertedLead)

        val followUps = leadDao.getFollowUpLeads("org_titan").first()
        assertEquals(1, followUps.size)
        assertEquals("lead_followup_1", followUps.first().id)

        val converted = leadDao.getConvertedLeads("org_titan").first()
        assertEquals(1, converted.size)
        assertEquals("lead_converted_1", converted.first().id)

        assertEquals(1, leadDao.countFollowUpLeads("org_titan"))
        assertEquals(1, leadDao.countConvertedLeads("org_titan"))
    }

    @Test
    fun testUpdateFollowUpAndMarkConverted() = runBlocking {
        val lead = LeadEntity(
            id = "lead_update_test",
            organizationId = "org_titan",
            branchId = "br_titan_downtown",
            fullName = "Siddharth Rao",
            phone = "+91 95555 44444",
            email = "sid@gmail.com",
            source = "Walk-in",
            status = "New Lead",
            interestedPlan = "Trial Pass",
            nextFollowUp = "In 3 Days",
            notes = "First visit"
        )
        leadDao.insert(lead)

        // Update follow-up
        leadDao.updateFollowUp("org_titan", "lead_update_test", "Follow-up", "Monday 10:00 AM", "Confirmed trial slot")
        val updatedLead = leadDao.getLeadDirect("org_titan", "lead_update_test")
        assertNotNull(updatedLead)
        assertEquals("Follow-up", updatedLead?.status)
        assertEquals("Monday 10:00 AM", updatedLead?.nextFollowUp)
        assertEquals("Confirmed trial slot", updatedLead?.notes)

        // Mark converted
        leadDao.markConverted("org_titan", "lead_update_test", "mem_new_123")
        val convertedLead = leadDao.getLeadDirect("org_titan", "lead_update_test")
        assertNotNull(convertedLead)
        assertEquals("Converted", convertedLead?.status)
        assertEquals("mem_new_123", convertedLead?.convertedMemberId)
    }

    @Test
    fun testSearchLeads() = runBlocking {
        val lead = LeadEntity(
            id = "lead_search_test",
            organizationId = "org_titan",
            branchId = "br_titan_downtown",
            fullName = "Sunita Rao",
            phone = "+91 94444 33333",
            email = "sunita.rao@outlook.com",
            source = "Google Maps",
            status = "Follow-up",
            interestedPlan = "Yoga Mornings",
            nextFollowUp = "In 2 days",
            notes = "Prefers female trainer"
        )
        leadDao.insert(lead)

        val byName = leadDao.searchLeads("org_titan", "Sunita").first()
        assertEquals(1, byName.size)

        val byPhone = leadDao.searchLeads("org_titan", "94444").first()
        assertEquals(1, byPhone.size)

        val bySource = leadDao.searchLeads("org_titan", "Google").first()
        assertEquals(1, bySource.size)
    }

    @Test
    fun testDomainMapping() {
        val domainLead = Lead(
            id = "domain_lead_1",
            orgId = "org_titan",
            branchId = "br_titan_downtown",
            fullName = "Raghav Jha",
            phone = "+91 93333 22222",
            email = "raghav@jha.in",
            source = "Instagram Ad",
            stage = LeadStage.FOLLOW_UP,
            interestedPlan = "All Access",
            nextFollowUp = "Tomorrow",
            notes = "Test"
        )

        val entity = domainLead.toEntity()
        assertEquals("Follow-up", entity.status)
        assertEquals("Raghav Jha", entity.fullName)

        val mappedBack = entity.toDomainModel()
        assertEquals(LeadStage.FOLLOW_UP, mappedBack.stage)
        assertEquals(domainLead.fullName, mappedBack.fullName)
    }
}
