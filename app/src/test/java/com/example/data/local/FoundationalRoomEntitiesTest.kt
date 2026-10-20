package com.example.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.Branch
import com.example.data.Member
import com.example.data.MembershipPlan
import com.example.data.MembershipStatus
import com.example.data.Organization
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FoundationalRoomEntitiesTest {

    private lateinit var database: GymAppDatabase
    private lateinit var organizationDao: OrganizationDao
    private lateinit var memberDao: MemberDao
    private lateinit var branchDao: BranchDao
    private lateinit var membershipPlanDao: MembershipPlanDao
    private lateinit var repository: FoundationalRoomRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GymAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        organizationDao = database.organizationDao()
        memberDao = database.memberDao()
        branchDao = database.branchDao()
        membershipPlanDao = database.membershipPlanDao()

        repository = FoundationalRoomRepository(
            organizationDao = organizationDao,
            memberDao = memberDao,
            branchDao = branchDao,
            membershipPlanDao = membershipPlanDao
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun testOrganizationEntity_InsertAndQueryWithTenantIsolation() = runBlocking {
        val org1 = Organization(
            id = "org_titan",
            name = "Titan Fitness Club",
            slug = "titan-fitness",
            phone = "+91 98200 11223",
            email = "contact@titanfitness.com",
            address = "Downtown Sports Hub, Andheri West",
            city = "Mumbai",
            activeMembers = 150,
            maxMembers = 500
        )
        val org2 = Organization(
            id = "org_apex",
            name = "Apex Gym & Wellness",
            slug = "apex-wellness",
            phone = "+91 98200 44556",
            email = "info@apexgym.com",
            address = "Koramangala 4th Block",
            city = "Bengaluru",
            activeMembers = 80,
            maxMembers = 300
        )

        repository.saveOrganization(org1)
        repository.saveOrganization(org2)

        val retrievedOrg1 = repository.getOrganization("org_titan").first()
        val retrievedOrg2 = repository.getOrganization("org_apex").first()

        assertNotNull(retrievedOrg1)
        assertEquals("Titan Fitness Club", retrievedOrg1?.name)
        assertEquals("org_titan", retrievedOrg1?.id)

        assertNotNull(retrievedOrg2)
        assertEquals("Apex Gym & Wellness", retrievedOrg2?.name)
        assertEquals("org_apex", retrievedOrg2?.id)

        val allOrgs = repository.getAllOrganizations().first()
        assertEquals(2, allOrgs.size)
    }

    @Test
    fun testMemberEntity_StrictTenantIsolationBetweenOrganizations() = runBlocking {
        val memberOrg1 = Member(
            id = "mem_101",
            orgId = "org_titan",
            branchId = "br_titan_1",
            memberCode = "TITAN-001",
            fullName = "Rahul Kumar",
            phone = "+91 98765 43210",
            email = "rahul.kumar@gmail.com",
            joinDate = "2026-01-10",
            planId = "plan_monthly",
            planName = "Monthly Plan",
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2026-01-10",
            expiryDate = "2026-02-10",
            balanceDue = 0.0
        )

        val memberOrg2 = Member(
            id = "mem_201",
            orgId = "org_apex",
            branchId = "br_apex_1",
            memberCode = "APEX-001",
            fullName = "Vikram Malhotra",
            phone = "+91 98111 22334",
            email = "vikram.m@gmail.com",
            joinDate = "2026-02-01",
            planId = "plan_annual",
            planName = "Annual Plan",
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2026-02-01",
            expiryDate = "2027-02-01",
            balanceDue = 500.0
        )

        repository.saveMember(memberOrg1)
        repository.saveMember(memberOrg2)

        // Querying org_titan must return ONLY org_titan members
        val titanMembers = repository.getMembersByOrganization("org_titan").first()
        assertEquals(1, titanMembers.size)
        assertEquals("Rahul Kumar", titanMembers[0].fullName)
        assertEquals("org_titan", titanMembers[0].orgId)

        // Querying org_apex must return ONLY org_apex members
        val apexMembers = repository.getMembersByOrganization("org_apex").first()
        assertEquals(1, apexMembers.size)
        assertEquals("Vikram Malhotra", apexMembers[0].fullName)
        assertEquals("org_apex", apexMembers[0].orgId)

        // Querying member of org_titan with org_apex id must return null (strict isolation)
        val crossTenantQuery = repository.getMemberById("org_apex", "mem_101").first()
        assertNull("Cross-tenant access must be rejected and return null", crossTenantQuery)
    }

    @Test
    fun testBranchEntity_MultiTenancyAndIndices() = runBlocking {
        val branchTitanDowntown = Branch(
            id = "br_titan_1",
            orgId = "org_titan",
            name = "Titan Downtown Hub",
            code = "TITAN-DWTN",
            phone = "+91 98201 11000",
            address = "Linking Road, Bandra West",
            operatingHours = "05:30 AM - 11:00 PM",
            managerName = "Rohit Verma",
            memberCount = 120
        )

        val branchApexCentral = Branch(
            id = "br_apex_1",
            orgId = "org_apex",
            name = "Apex Central",
            code = "APEX-CNTRL",
            phone = "+91 98202 22000",
            address = "MG Road, Bengaluru",
            operatingHours = "06:00 AM - 10:00 PM",
            managerName = "Anjali Nair",
            memberCount = 80
        )

        repository.saveBranch(branchTitanDowntown)
        repository.saveBranch(branchApexCentral)

        val titanBranches = repository.getBranchesByOrganization("org_titan").first()
        assertEquals(1, titanBranches.size)
        assertEquals("TITAN-DWTN", titanBranches[0].code)

        val apexBranches = repository.getBranchesByOrganization("org_apex").first()
        assertEquals(1, apexBranches.size)
        assertEquals("APEX-CNTRL", apexBranches[0].code)
    }

    @Test
    fun testMembershipPlanEntity_MultiTenancy() = runBlocking {
        val planTitanMonthly = MembershipPlan(
            id = "plan_titan_m",
            orgId = "org_titan",
            name = "Titan Monthly Strength",
            durationDays = 30,
            price = 1500.0,
            registrationFee = 200.0,
            description = "Unlimited gym access + cardio zone"
        )

        val planApexAnnual = MembershipPlan(
            id = "plan_apex_a",
            orgId = "org_apex",
            name = "Apex 365 All Access",
            durationDays = 365,
            price = 18000.0,
            registrationFee = 0.0,
            description = "Annual membership including sauna and yoga"
        )

        repository.savePlan(planTitanMonthly)
        repository.savePlan(planApexAnnual)

        val titanPlans = repository.getPlansByOrganization("org_titan").first()
        assertEquals(1, titanPlans.size)
        assertEquals(1500.0, titanPlans[0].price, 0.01)

        val apexPlans = repository.getPlansByOrganization("org_apex").first()
        assertEquals(1, apexPlans.size)
        assertEquals(18000.0, apexPlans[0].price, 0.01)
    }

    @Test
    fun testMemberSearchAndBalanceDueQueries() = runBlocking {
        val member1 = Member(
            id = "mem_1",
            orgId = "org_titan",
            branchId = "br_titan_1",
            memberCode = "TITAN-001",
            fullName = "Rahul Sharma",
            phone = "+91 98765 11111",
            email = "rahul.s@gmail.com",
            joinDate = "2026-01-01",
            planId = "plan_1",
            planName = "Pro",
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2026-01-01",
            expiryDate = "2026-02-01",
            balanceDue = 1400.0
        )

        val member2 = Member(
            id = "mem_2",
            orgId = "org_titan",
            branchId = "br_titan_1",
            memberCode = "TITAN-002",
            fullName = "Priya Sen",
            phone = "+91 98765 22222",
            email = "priya.sen@gmail.com",
            joinDate = "2026-01-05",
            planId = "plan_1",
            planName = "Pro",
            storedStatus = MembershipStatus.ACTIVE,
            startDate = "2026-01-05",
            expiryDate = "2026-02-05",
            balanceDue = 0.0
        )

        repository.saveMember(member1)
        repository.saveMember(member2)

        // Search by name
        val searchByName = repository.searchMembers("org_titan", "Rahul").first()
        assertEquals(1, searchByName.size)
        assertEquals("Rahul Sharma", searchByName[0].fullName)

        // Search by phone
        val searchByPhone = repository.searchMembers("org_titan", "22222").first()
        assertEquals(1, searchByPhone.size)
        assertEquals("Priya Sen", searchByPhone[0].fullName)

        // Query with balance due
        val membersWithDues = memberDao.getMembersWithBalanceDue("org_titan").first()
        assertEquals(1, membersWithDues.size)
        assertEquals(1400.0, membersWithDues[0].balanceDue, 0.01)
    }
}
