package com.example.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.MembershipStatus
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date
import java.util.UUID

/**
 * Unit and Robolectric tests for [AppDatabase] and [AppTypeConverters].
 * Verifies in-memory and singleton initialization, DAO retrieval,
 * and bidirectional type conversion for Date, UUID, List<String>, and MembershipStatus.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDatabaseTest {

    private lateinit var database: AppDatabase
    private lateinit var typeConverters: AppTypeConverters

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = AppDatabase.createInMemoryDatabase(context)
        typeConverters = AppTypeConverters()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun testDatabaseInitialization_AllDaosAreAccessible() {
        assertNotNull("OrganizationDao should not be null", database.organizationDao())
        assertNotNull("MemberDao should not be null", database.memberDao())
        assertNotNull("BranchDao should not be null", database.branchDao())
        assertNotNull("MembershipPlanDao should not be null", database.membershipPlanDao())
        assertNotNull("MembershipDao should not be null", database.membershipDao())
        assertNotNull("AttendanceDao should not be null", database.attendanceDao())
        assertNotNull("BackupDao should not be null", database.backupDao())
        assertNotNull("LeadDao should not be null", database.leadDao())
    }

    @Test
    fun testSingleton_ReturnsNonNullInstance() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val instance1 = AppDatabase.getDatabase(context)
        val instance2 = AppDatabase.getDatabase(context)
        assertSame("AppDatabase.getDatabase should return the same singleton instance", instance1, instance2)
    }

    @Test
    fun testTypeConverter_DateConversion() {
        val now = Date()
        val timestamp = typeConverters.dateToTimestamp(now)
        assertNotNull(timestamp)
        val convertedDate = typeConverters.fromTimestamp(timestamp)
        assertEquals(now.time, convertedDate?.time)

        assertNull(typeConverters.dateToTimestamp(null))
        assertNull(typeConverters.fromTimestamp(null))
    }

    @Test
    fun testTypeConverter_UuidConversion() {
        val originalUuid = UUID.randomUUID()
        val uuidString = typeConverters.fromUuid(originalUuid)
        assertEquals(originalUuid.toString(), uuidString)
        val convertedUuid = typeConverters.toUuid(uuidString)
        assertEquals(originalUuid, convertedUuid)

        assertNull(typeConverters.fromUuid(null))
        assertNull(typeConverters.toUuid(null))
        assertNull(typeConverters.toUuid("invalid-uuid-string"))
    }

    @Test
    fun testTypeConverter_MembershipStatusConversion() {
        for (status in MembershipStatus.values()) {
            val statusString = typeConverters.fromMembershipStatus(status)
            assertEquals(status.name, statusString)
            val convertedStatus = typeConverters.toMembershipStatus(statusString)
            assertEquals(status, convertedStatus)
        }

        assertNull(typeConverters.fromMembershipStatus(null))
        assertNull(typeConverters.toMembershipStatus(null))
        assertEquals(MembershipStatus.ACTIVE, typeConverters.toMembershipStatus("UNKNOWN_NONEXISTENT_STATUS"))
    }

    @Test
    fun testTypeConverter_StringListConversion() {
        val tags = listOf("CrossFit", "Cardio", "Strength", "HIIT")
        val joined = typeConverters.fromStringList(tags)
        assertEquals("CrossFit,Cardio,Strength,HIIT", joined)
        val parsed = typeConverters.toStringList(joined)
        assertEquals(tags, parsed)

        assertNull(typeConverters.fromStringList(null))
        assertNull(typeConverters.toStringList(null))
        assertEquals(emptyList<String>(), typeConverters.toStringList(""))
        assertEquals(emptyList<String>(), typeConverters.toStringList("   "))
    }
}
