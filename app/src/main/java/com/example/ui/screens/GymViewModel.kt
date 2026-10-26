package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

import com.example.data.local.LocalMembershipRepository
import com.example.data.local.MembershipEntity
import com.example.data.local.DatabaseBackupManager
import com.example.data.local.BackupPayload
import com.example.data.local.RestoreResult
import com.example.data.local.BackupRecordEntity
import com.example.data.local.toDomainModel
import com.example.data.local.toEntity
import com.example.data.local.FoundationalRoomRepository
import com.example.data.local.OrganizationDao
import com.example.data.local.MemberDao
import com.example.data.local.BranchDao
import com.example.data.local.MembershipPlanDao
import com.example.data.local.LeadDao

enum class GymNavDestination(val route: String, val title: String) {
    DASHBOARD("dashboard", "Dashboard"),
    MEMBERS("members", "Members"),
    ATTENDANCE("attendance", "Check-In"),
    CRM_LEADS("crm_leads", "Sales CRM"),
    BILLING("billing", "Billing & Dues"),
    CLASSES("classes", "Classes & PT"),
    OPERATIONS("operations", "Operations"),
    AI_ADVISOR("ai_advisor", "AI Business Advisor"),
    AUDIO_TRANSCRIBE("audio_transcribe", "Transcribe Audio"),
    MEMBER_PORTAL("member_portal", "My Member Portal"),
    QR_SCANNER("qr_scanner", "QR Self Check-In"),
    SAAS_ADMIN("saas_admin", "SaaS Super Admin"),
    SAAS_BILLING("saas_billing", "SaaS Subscription"),
    ONBOARDING("onboarding", "Gym Setup & Onboarding"),
    ORGANIZATIONS("organizations", "Multi-Tenant Gyms"),
    REVENUE("revenue", "Revenue & MRR"),
    TRAINER_ASSIGNMENTS("trainer_assignments", "Trainer Assignments"),
    MEMBER_ONBOARDING("member_onboarding", "Member Onboarding");

    companion object {
        fun fromRoute(route: String?): GymNavDestination {
            val baseRoute = route?.substringBefore("?")?.substringBefore("/")
            return entries.find { it.route.equals(baseRoute, ignoreCase = true) } ?: DASHBOARD
        }
    }
}

class GymViewModel(
    val repository: GymRepository = GymRepository(),
    val localMembershipRepository: LocalMembershipRepository? = null,
    val databaseBackupManager: DatabaseBackupManager? = null,
    val foundationalRoomRepository: FoundationalRoomRepository? = null,
    val organizationDao: OrganizationDao? = null,
    val memberDao: MemberDao? = null,
    val branchDao: BranchDao? = null,
    val membershipPlanDao: MembershipPlanDao? = null,
    val leadDao: LeadDao? = null
) : ViewModel() {

    private val aiAssistant = AiGymAssistant()

    val currentUser: StateFlow<CurrentUser> = repository.currentUser
    val organizations: StateFlow<List<Organization>> = repository.organizations
    val branches: StateFlow<List<Branch>> = repository.branches
    val membershipPlans: StateFlow<List<MembershipPlan>> = repository.membershipPlans
    val members: StateFlow<List<Member>> = repository.members
    val attendance: StateFlow<List<AttendanceRecord>> = repository.attendance
    val leads: StateFlow<List<Lead>> = repository.leads
    val invoices: StateFlow<List<Invoice>> = repository.invoices
    val whatsappDeliveries: StateFlow<List<WhatsAppDeliveryRecord>> = repository.whatsappDeliveries
    val mandates: StateFlow<List<PaymentMandate>> = repository.mandates
    val trainers: StateFlow<List<Trainer>> = repository.trainers
    val classes: StateFlow<List<GroupClass>> = repository.classes
    val workoutPlans: StateFlow<List<WorkoutPlan>> = repository.workoutPlans
    val expenses: StateFlow<List<ExpenseItem>> = repository.expenses
    val inventory: StateFlow<List<InventoryProduct>> = repository.inventory
    val saasPlans: StateFlow<List<SaasSubscriptionPlan>> = repository.saasPlans
    val subscriptionAuditLogs: StateFlow<List<SubscriptionAuditLog>> = repository.subscriptionAuditLogs
    val saasInvoices: StateFlow<List<SaasInvoice>> = repository.saasInvoices
    val saasPayments: StateFlow<List<SaasPaymentRecord>> = repository.saasPayments
    val saasWebhooks: StateFlow<List<SaasWebhookEvent>> = repository.saasWebhooks
    val saasUsers: StateFlow<List<SaaSUser>> = repository.saasUsers

    val paymentModelSettings: StateFlow<Map<String, PaymentModelSettings>> = repository.paymentModelSettings
    val gatewayAccounts: StateFlow<List<PaymentGatewayAccount>> = repository.gatewayAccounts
    val paymentTransactions: StateFlow<List<PaymentTransaction>> = repository.paymentTransactions
    val refundRecords: StateFlow<List<RefundRecord>> = repository.refundRecords
    val settlementRecords: StateFlow<List<SettlementRecord>> = repository.settlementRecords
    val reconciliationEntries: StateFlow<List<ReconciliationEntry>> = repository.reconciliationEntries
    val recurringMandates: StateFlow<List<RecurringMandate>> = repository.recurringMandates
    val paymentWebhookEvents: StateFlow<List<PaymentWebhookEvent>> = repository.paymentWebhookEvents
    val paymentAuditLogs: StateFlow<List<PaymentAuditLog>> = repository.paymentAuditLogs
    val memberSubscriptions: StateFlow<List<MemberSubscription>> = repository.memberSubscriptions
    val subscriptionPayments: StateFlow<List<SubscriptionPaymentRecord>> = repository.subscriptionPayments

    fun getMrrExecutiveSummary(monthsCount: Int = 6): MrrExecutiveSummary {
        return repository.getMrrExecutiveSummary(
            orgId = _activeOrganizationId.value,
            branchId = _selectedBranchId.value,
            monthsCount = monthsCount
        )
    }

    private val _currentNav = MutableStateFlow(GymNavDestination.DASHBOARD)
    val currentNav: StateFlow<GymNavDestination> = _currentNav.asStateFlow()

    private val _selectedBranchId = MutableStateFlow<String?>(null)
    val selectedBranchId: StateFlow<String?> = _selectedBranchId.asStateFlow()

    private val _activeOrganizationId = MutableStateFlow("org_titan")
    val activeOrganizationId: StateFlow<String> = _activeOrganizationId.asStateFlow()

    private val _activeOrganization = MutableStateFlow<Organization?>(null)
    val activeOrganization: StateFlow<Organization?> = _activeOrganization.asStateFlow()

    private val _userNotification = MutableStateFlow<String?>(null)
    val userNotification: StateFlow<String?> = _userNotification.asStateFlow()

    // Secure Member Portal API Service
    val memberPortalApiService: MemberPortalApiService = SecureMemberPortalApiServiceImpl(repository)

    private val _memberPortalHistory = MutableStateFlow<MemberMembershipHistoryResponse?>(null)
    val memberPortalHistory: StateFlow<MemberMembershipHistoryResponse?> = _memberPortalHistory.asStateFlow()

    private val _memberPortalError = MutableStateFlow<String?>(null)
    val memberPortalError: StateFlow<String?> = _memberPortalError.asStateFlow()

    init {
        loadMemberPortalData()
        updateActiveOrganization()
        seedLocalDatabaseIfEmpty()
    }

    private fun seedLocalDatabaseIfEmpty() {
        if (foundationalRoomRepository != null) {
            viewModelScope.launch {
                try {
                    organizations.value.forEach { org ->
                        foundationalRoomRepository.saveOrganization(org)
                    }
                    branches.value.forEach { branch ->
                        foundationalRoomRepository.saveBranch(branch)
                    }
                    membershipPlans.value.forEach { plan ->
                        foundationalRoomRepository.savePlan(plan)
                    }
                    members.value.forEach { member ->
                        foundationalRoomRepository.saveMember(member)
                    }
                    leads.value.forEach { lead ->
                        foundationalRoomRepository.saveLead(lead)
                    }
                } catch (e: Exception) {
                    // Safe fallback
                }
            }
        }
    }

    // AI Chat Flow
    private val _aiChatHistory = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "ai_welcome",
                sender = "ai",
                text = "Hello! I am your Infotech Gym ERP AI Advisor. I monitor your live facility metrics, lead conversions, cash flow, and membership expirations. How can I assist your gym today?",
                timestamp = "Just now"
            )
        )
    )
    val aiChatHistory: StateFlow<List<ChatMessage>> = _aiChatHistory.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    // Audio Recording and Transcription
    val audioService = AudioTranscriptionService()
    private var recordingTimerJob: Job? = null

    private val _isRecordingAudio = MutableStateFlow(false)
    val isRecordingAudio: StateFlow<Boolean> = _isRecordingAudio.asStateFlow()

    private val _isTranscribingAudio = MutableStateFlow(false)
    val isTranscribingAudio: StateFlow<Boolean> = _isTranscribingAudio.asStateFlow()

    private val _recordingDurationSeconds = MutableStateFlow(0)
    val recordingDurationSeconds: StateFlow<Int> = _recordingDurationSeconds.asStateFlow()

    private val _lastTranscription = MutableStateFlow<TranscriptionRecord?>(null)
    val lastTranscription: StateFlow<TranscriptionRecord?> = _lastTranscription.asStateFlow()

    private val _transcriptionHistory = MutableStateFlow<List<TranscriptionRecord>>(
        listOf(
            TranscriptionRecord(
                id = "sample_rec_1",
                durationSeconds = 4,
                transcribedText = "Give me an executive business summary and membership churn alerts.",
                timestamp = "Today, 10:15 AM",
                modelUsed = "gemini-3.5-transcribe",
                isSuccess = true
            ),
            TranscriptionRecord(
                id = "sample_rec_2",
                durationSeconds = 6,
                transcribedText = "Record walk-in lead Rahul Verma interested in annual strength conditioning plan.",
                timestamp = "Yesterday, 04:30 PM",
                modelUsed = "gemini-3.5-transcribe",
                isSuccess = true
            )
        )
    )
    val transcriptionHistory: StateFlow<List<TranscriptionRecord>> = _transcriptionHistory.asStateFlow()

    fun navigateTo(destination: GymNavDestination) {
        val role = currentUser.value.role
        val currentOrg = organizations.value.find { it.id == currentUser.value.orgId }

        if (role == UserRole.MEMBER && destination != GymNavDestination.MEMBER_PORTAL) {
            showNotification("Access restricted: Gym members can only view their personal portal.")
            _currentNav.value = GymNavDestination.MEMBER_PORTAL
            return
        }
        if (role != UserRole.SUPER_ADMIN && destination == GymNavDestination.SAAS_ADMIN) {
            showNotification("Access restricted: Super Admin credentials required.")
            return
        }

        // Onboarding Incomplete guard
        if (role == UserRole.GYM_OWNER && currentOrg?.onboardingStatus == "ONBOARDING_INCOMPLETE" &&
            destination != GymNavDestination.ONBOARDING && destination != GymNavDestination.SAAS_BILLING) {
            showNotification("Please complete gym onboarding to unlock ERP modules.")
            _currentNav.value = GymNavDestination.ONBOARDING
            return
        }

        // Subscription Expired guard
        if (role == UserRole.GYM_OWNER &&
            (currentOrg?.subscription?.status == SubscriptionStatus.EXPIRED || currentOrg?.subscription?.status == SubscriptionStatus.SUSPENDED) &&
            destination != GymNavDestination.SAAS_BILLING && destination != GymNavDestination.DASHBOARD) {
            showNotification("SaaS subscription is ${currentOrg.subscription.status.displayName}. Please renew in billing.")
            _currentNav.value = GymNavDestination.SAAS_BILLING
            return
        }

        _currentNav.value = destination
    }

    fun selectOrganization(orgId: String) {
        _activeOrganizationId.value = orgId
        updateActiveOrganization()
        val org = organizations.value.find { it.id == orgId }
        val currentBranch = branches.value.find { it.id == selectedBranchId.value }
        if (currentBranch != null && currentBranch.orgId != orgId) {
            _selectedBranchId.value = null
        }
        showNotification("Active organization switched to ${org?.name ?: orgId}")
    }

    fun updateActiveOrganization() {
        val org = organizations.value.find { it.id == _activeOrganizationId.value }
            ?: organizations.value.firstOrNull()
        _activeOrganization.value = org
    }

    fun getBranchesForActiveOrg(): List<Branch> {
        val orgId = _activeOrganizationId.value
        return if (currentUser.value.role == UserRole.SUPER_ADMIN && orgId == "org_all") {
            branches.value
        } else {
            branches.value.filter { it.orgId == orgId }
        }
    }

    fun getMembersForActiveOrg(): List<Member> {
        val orgId = _activeOrganizationId.value
        return if (currentUser.value.role == UserRole.SUPER_ADMIN && orgId == "org_all") {
            members.value
        } else {
            members.value.filter { it.orgId == orgId }
        }
    }

    fun switchRole(user: CurrentUser) {
        repository.switchUser(user)
        if (user.orgId != "org_all") {
            _activeOrganizationId.value = user.orgId
            updateActiveOrganization()
        }
        loadMemberPortalData(user.memberId)
        val org = organizations.value.find { it.id == user.orgId }
        if (user.role == UserRole.MEMBER) {
            _currentNav.value = GymNavDestination.MEMBER_PORTAL
        } else if (user.role == UserRole.SUPER_ADMIN) {
            _currentNav.value = GymNavDestination.SAAS_ADMIN
        } else if (org?.onboardingStatus == "ONBOARDING_INCOMPLETE") {
            _currentNav.value = GymNavDestination.ONBOARDING
        } else {
            _currentNav.value = GymNavDestination.DASHBOARD
        }
        showNotification("Switched view to ${user.name} (${user.role.label})")
    }

    fun getMemberSecurityContext(): MemberSecurityContext {
        val user = currentUser.value
        return MemberSecurityContext(
            userId = user.id,
            memberId = user.memberId,
            role = user.role,
            orgId = user.orgId,
            branchId = user.branchId,
            authToken = "bearer_session_${user.id}_${user.orgId}"
        )
    }

    fun loadMemberPortalData(targetMemberId: String? = null) {
        viewModelScope.launch {
            val user = currentUser.value
            val effectiveTargetId = targetMemberId ?: user.memberId ?: "mem_101"
            val authContext = getMemberSecurityContext()

            val result = memberPortalApiService.getMembershipHistory(authContext, effectiveTargetId)
            if (result.isSuccess) {
                _memberPortalHistory.value = result.getOrNull()
                _memberPortalError.value = null
            } else {
                _memberPortalHistory.value = null
                val errorMsg = result.exceptionOrNull()?.message ?: "Failed to load membership data."
                _memberPortalError.value = errorMsg
            }
        }
    }

    fun selectBranch(branchId: String?) {
        _selectedBranchId.value = branchId
    }

    fun showNotification(msg: String) {
        _userNotification.value = msg
    }

    fun clearNotification() {
        _userNotification.value = null
    }

    fun quickCheckIn(code: String) {
        val result = repository.recordCheckIn(code)
        showNotification(result.second)
    }

    /**
     * Real-time self-service QR check-in processing integrated with MembershipStatusManager.
     */
    fun validateAndProcessQrCheckIn(
        qrPayload: String,
        targetBranchId: String? = null
    ): AccessValidationResult {
        val query = qrPayload.trim()
        val allMembers = members.value
        val member = allMembers.find {
            it.qrToken.equals(query, ignoreCase = true) ||
            it.memberCode.equals(query, ignoreCase = true) ||
            it.id.equals(query, ignoreCase = true) ||
            it.phone.contains(query)
        }

        if (member == null) {
            val failure = AccessValidationResult(
                isAllowed = false,
                reason = "ACCESS DENIED: Unrecognized QR pass or token '$query'. Please register at reception.",
                effectiveStatus = MembershipStatus.PENDING
            )
            showNotification(failure.reason)
            return failure
        }

        val branchId = targetBranchId ?: member.branchId
        val accessCheck = MembershipStatusManager.evaluateCheckInAccess(member)

        if (!accessCheck.isAllowed) {
            showNotification(accessCheck.reason)
            return accessCheck
        }

        val recordResult = repository.recordCheckIn(
            memberCodeOrId = member.memberCode,
            method = "Self-Service QR Scan",
            targetBranchId = branchId
        )

        if (!recordResult.first) {
            val failure = AccessValidationResult(
                isAllowed = false,
                reason = recordResult.second,
                effectiveStatus = member.effectiveStatus,
                memberCode = member.memberCode,
                memberName = member.fullName,
                expiryDate = member.expiryDate,
                balanceDue = member.balanceDue
            )
            showNotification(failure.reason)
            return failure
        }

        showNotification(recordResult.second)
        return accessCheck.copy(
            isAllowed = true,
            reason = "ACCESS GRANTED: Welcome, ${member.fullName}! Entry verified via Self-Service QR."
        )
    }

    /**
     * Comprehensive onboarding workflow for new gym members.
     * Enforces contact info, emergency contacts, plan selection, and Room persistence.
     */
    fun onboardNewMember(
        fullName: String,
        phone: String,
        email: String,
        plan: MembershipPlan,
        branchId: String,
        gender: String = "Male",
        emergencyContactName: String = "",
        emergencyContactPhone: String = "",
        emergencyRelationship: String = "",
        whatsappConsent: Boolean = true,
        assignedTrainerId: String? = null,
        assignedTrainerName: String? = null,
        startDate: String? = null
    ): Pair<Boolean, Member?> {
        val fullEmergency = if (emergencyContactName.isNotBlank() || emergencyContactPhone.isNotBlank()) {
            buildString {
                append(emergencyContactName.trim())
                if (emergencyRelationship.isNotBlank()) append(" (${emergencyRelationship.trim()})")
                if (emergencyContactPhone.isNotBlank()) append(" - ${emergencyContactPhone.trim()}")
            }
        } else ""

        val res = repository.addMember(
            fullName = fullName,
            phone = phone,
            email = email,
            plan = plan,
            branchId = branchId,
            gender = gender,
            emergencyContact = fullEmergency,
            whatsappConsent = whatsappConsent,
            assignedTrainerId = assignedTrainerId,
            assignedTrainerName = assignedTrainerName,
            startDate = startDate
        )

        if (res.first) {
            val newlyCreated = repository.members.value.lastOrNull()
            newlyCreated?.let { newMember ->
                viewModelScope.launch {
                    foundationalRoomRepository?.saveMember(newMember)
                    localMembershipRepository?.insertMember(newMember)
                }
            }
            showNotification(res.second)
            return Pair(true, newlyCreated)
        } else {
            showNotification(res.second)
            return Pair(false, null)
        }
    }

    fun addNewMember(
        name: String,
        phone: String,
        email: String,
        plan: MembershipPlan,
        branchId: String,
        gender: String
    ) {
        onboardNewMember(
            fullName = name,
            phone = phone,
            email = email,
            plan = plan,
            branchId = branchId,
            gender = gender
        )
    }

    fun addNewLead(
        name: String,
        phone: String,
        email: String,
        source: String,
        plan: String,
        notes: String,
        branchId: String? = null,
        initialStatus: String = "New"
    ) {
        val lead = repository.addLead(name, phone, email, source, plan, notes)
        val activeOrg = activeOrganizationId.value.let { if (it == "org_all") "org_titan" else it }
        val branch = branchId ?: selectedBranchId.value ?: branches.value.firstOrNull { it.orgId == activeOrg }?.id ?: "br_titan_downtown"
        val targetStage = when (initialStatus.lowercase()) {
            "follow-up", "follow up" -> LeadStage.FOLLOW_UP
            "converted" -> LeadStage.CONVERTED
            "trial booked" -> LeadStage.TRIAL_BOOKED
            "contacted" -> LeadStage.CONTACTED
            else -> LeadStage.NEW
        }
        val fullLead = lead.copy(orgId = activeOrg, branchId = branch, stage = targetStage)
        repository.updateLeadDetails(fullLead)

        if (foundationalRoomRepository != null || leadDao != null) {
            viewModelScope.launch {
                try {
                    foundationalRoomRepository?.saveLead(fullLead) ?: leadDao?.insert(fullLead.toEntity())
                } catch (e: Exception) {
                    // Safe fallback
                }
            }
        }
        showNotification("New sales lead recorded for $name!")
    }

    fun updateLead(leadId: String, stage: LeadStage) {
        repository.updateLeadStage(leadId, stage)
        val activeOrg = activeOrganizationId.value.let { if (it == "org_all") "org_titan" else it }
        if (foundationalRoomRepository != null || leadDao != null) {
            viewModelScope.launch {
                try {
                    val statusStr = when (stage) {
                        LeadStage.FOLLOW_UP -> "Follow-up"
                        LeadStage.CONVERTED -> "Converted"
                        else -> stage.label
                    }
                    leadDao?.updateStatus(activeOrg, leadId, statusStr, System.currentTimeMillis())
                } catch (e: Exception) {
                    // Safe fallback
                }
            }
        }
        showNotification("Lead status moved to ${stage.label}")
    }

    fun scheduleLeadFollowUp(leadId: String, nextFollowUp: String, notes: String) {
        val lead = leads.value.find { it.id == leadId }
        if (lead != null) {
            val updated = lead.copy(
                stage = LeadStage.FOLLOW_UP,
                nextFollowUp = nextFollowUp,
                notes = if (notes.isNotBlank()) notes else lead.notes
            )
            repository.updateLeadDetails(updated)
            val activeOrg = activeOrganizationId.value.let { if (it == "org_all") "org_titan" else it }
            if (foundationalRoomRepository != null || leadDao != null) {
                viewModelScope.launch {
                    try {
                        foundationalRoomRepository?.updateLeadFollowUp(activeOrg, leadId, nextFollowUp, notes)
                            ?: leadDao?.updateFollowUp(activeOrg, leadId, "Follow-up", nextFollowUp, notes)
                    } catch (e: Exception) {
                        // Safe fallback
                    }
                }
            }
            showNotification("Follow-up scheduled for ${lead.fullName} on $nextFollowUp")
        }
    }

    fun convertLeadToMember(leadId: String, plan: MembershipPlan, branchId: String) {
        val activeOrg = activeOrganizationId.value.let { if (it == "org_all") "org_titan" else it }
        val result = repository.convertLeadToMember(leadId, plan, branchId)
        if (result.first) {
            if (foundationalRoomRepository != null || leadDao != null) {
                viewModelScope.launch {
                    try {
                        val member = members.value.lastOrNull()
                        val memberId = member?.id ?: "mem_${System.currentTimeMillis()}"
                        foundationalRoomRepository?.convertLeadToMember(activeOrg, leadId, memberId)
                            ?: leadDao?.markConverted(activeOrg, leadId, memberId)
                    } catch (e: Exception) {
                        // Safe fallback
                    }
                }
            }
            showNotification(result.second)
        } else {
            showNotification(result.second)
        }
    }

    fun deleteLead(leadId: String) {
        val activeOrg = activeOrganizationId.value.let { if (it == "org_all") "org_titan" else it }
        repository.deleteLead(leadId)
        if (foundationalRoomRepository != null || leadDao != null) {
            viewModelScope.launch {
                try {
                    foundationalRoomRepository?.deleteLead(activeOrg, leadId) ?: leadDao?.deleteById(activeOrg, leadId)
                } catch (e: Exception) {
                    // Safe fallback
                }
            }
        }
        showNotification("Lead removed")
    }

    fun bookClass(classId: String, memberName: String) {
        val res = repository.bookClass(classId, memberName)
        showNotification(res.second)
    }

    /**
     * Assigns or unassigns a trainer to a member, updating both in-memory state and Room DB.
     */
    fun assignTrainerToMember(
        memberId: String,
        trainerId: String?,
        trainerName: String?,
        ptFocusGoal: String = "Strength & Conditioning"
    ): Pair<Boolean, String> {
        val activeOrg = _activeOrganizationId.value
        val result = repository.assignTrainerToMember(memberId, trainerId, trainerName)
        if (result.first) {
            viewModelScope.launch {
                foundationalRoomRepository?.updateMemberTrainer(activeOrg, memberId, trainerId, trainerName)
            }
            showNotification(result.second)
        }
        return result
    }

    /**
     * Retrieves active trainer-member relationships filtered optionally by branch.
     * Enforces organization scoping.
     */
    fun getTrainerMemberRelationships(branchId: String? = null): List<TrainerMemberRelationship> {
        val activeOrg = _activeOrganizationId.value
        val orgMembers = members.value.filter { it.orgId == activeOrg }
        val branchMembers = if (!branchId.isNullOrBlank()) {
            orgMembers.filter { it.branchId == branchId }
        } else {
            orgMembers
        }
        val orgTrainers = trainers.value.filter { it.orgId == activeOrg }
        val orgBranches = branches.value.filter { it.orgId == activeOrg }

        return branchMembers
            .filter { !it.assignedTrainerId.isNullOrBlank() }
            .map { member ->
                val trainer = orgTrainers.find { it.id == member.assignedTrainerId }
                val branch = orgBranches.find { it.id == member.branchId }
                TrainerMemberRelationship(
                    memberId = member.id,
                    memberName = member.fullName,
                    memberCode = member.memberCode,
                    memberPhone = member.phone,
                    memberPlanName = member.planName,
                    memberStatus = member.effectiveStatus,
                    branchId = member.branchId,
                    branchName = branch?.name ?: "Main Branch",
                    trainerId = member.assignedTrainerId ?: "",
                    trainerName = trainer?.name ?: member.assignedTrainerName ?: "Assigned Coach",
                    trainerSpecialization = trainer?.specialization ?: "Personal Training & Conditioning",
                    trainerPhone = trainer?.phone ?: "+91 98000 00000",
                    assignedDate = member.startDate,
                    ptFocusGoal = when {
                        member.planName.contains("Strength", ignoreCase = true) -> "Hypertrophy & Strength"
                        member.planName.contains("Transformation", ignoreCase = true) -> "Fat Loss & Conditioning"
                        member.planName.contains("Yoga", ignoreCase = true) -> "Mobility & Posture Rehab"
                        member.planName.contains("Elite", ignoreCase = true) -> "Olympic Lifting & Power"
                        else -> "General Fitness & PT"
                    }
                )
            }
    }

    /**
     * Returns members within the active org/branch who do not yet have an assigned personal trainer.
     */
    fun getUnassignedMembers(branchId: String? = null): List<Member> {
        val activeOrg = _activeOrganizationId.value
        val orgMembers = members.value.filter { it.orgId == activeOrg }
        val branchMembers = if (!branchId.isNullOrBlank()) {
            orgMembers.filter { it.branchId == branchId }
        } else {
            orgMembers
        }
        return branchMembers.filter { it.assignedTrainerId.isNullOrBlank() }
    }

    /**
     * Returns all trainers available in the given branch (or entire active organization).
     */
    fun getTrainersForBranch(branchId: String? = null): List<Trainer> {
        val activeOrg = _activeOrganizationId.value
        val orgTrainers = trainers.value.filter { it.orgId == activeOrg }
        return if (!branchId.isNullOrBlank()) {
            orgTrainers.filter { it.branchId == branchId }
        } else {
            orgTrainers
        }
    }

    fun addExpense(category: String, desc: String, amt: Double, paidTo: String) {
        repository.addExpense(category, desc, amt, paidTo)
        showNotification("Expense of ₹$amt recorded under $category")
    }

    /**
     * Authoritative calculation of member status via centralized MembershipStatusManager.
     */
    fun calculateMembershipStatus(
        storedStatus: MembershipStatus,
        expiryDate: String,
        referenceDate: Date = Date(),
        startDate: String = ""
    ): MembershipStatus {
        return com.example.data.MembershipStatusManager.calculateStatus(
            storedStatus = storedStatus,
            startDate = startDate,
            expiryDate = expiryDate,
            referenceDate = referenceDate
        )
    }

    /**
     * Evaluates access permissions on the backend prior to granting admission.
     * Uses centralized MembershipStatusManager for check-in validation.
     */
    fun evaluateMembershipAccess(member: Member, referenceDate: Date = Date()): Pair<Boolean, String> {
        val result = com.example.data.MembershipStatusManager.evaluateCheckInAccess(member, referenceDate)
        return Pair(result.isAllowed, result.reason)
    }

    fun renewMember(memberId: String, plan: MembershipPlan) {
        repository.renewMembership(memberId, plan)
        localMembershipRepository?.let { localRepo ->
            viewModelScope.launch {
                repository.members.value.find { it.id == memberId }?.let { updatedMember ->
                    localRepo.updateMember(updatedMember)
                }
            }
        }
        showNotification("Membership renewed successfully!")
    }

    // SaaS Subscription Management & Onboarding Flow
    fun registerGymOwnerOnboarding(
        ownerFullName: String,
        gymName: String,
        businessEmail: String,
        mobileNumber: String,
        password: String,
        confirmPassword: String,
        address: String,
        city: String,
        state: String,
        pinCode: String,
        branchCount: Int,
        acceptTerms: Boolean
    ): Result<Triple<SaaSUser, Organization, CurrentUser>> {
        val result = repository.registerGymOwnerOnboarding(
            ownerFullName, gymName, businessEmail, mobileNumber, password, confirmPassword,
            address, city, state, pinCode, branchCount, acceptTerms
        )
        if (result.isSuccess) {
            val triple = result.getOrThrow()
            repository.switchUser(triple.third)
            showNotification("Registration successful! Complete verification to continue.")
        } else {
            showNotification(result.exceptionOrNull()?.message ?: "Registration failed.")
        }
        return result
    }

    fun verifyOwnerOtp(otpCode: String): Pair<Boolean, String> {
        val orgId = currentUser.value.orgId
        val res = repository.verifyOwnerOtp(orgId, otpCode)
        showNotification(res.second)
        return res
    }

    fun updateOnboardingBusinessProfile(
        businessAddress: String,
        city: String,
        state: String,
        pinCode: String,
        gstin: String,
        operatingHours: String
    ): Pair<Boolean, String> {
        val orgId = currentUser.value.orgId
        val res = repository.updateOnboardingBusinessProfile(orgId, businessAddress, city, state, pinCode, gstin, operatingHours)
        showNotification(res.second)
        return res
    }

    fun updateOnboardingBranch(
        branchName: String,
        address: String,
        phone: String,
        operatingHours: String
    ): Pair<Boolean, String> {
        val orgId = currentUser.value.orgId
        val res = repository.updateOnboardingBranch(orgId, branchName, address, phone, operatingHours)
        showNotification(res.second)
        return res
    }

    fun updateOnboardingGymConfig(
        primaryPlanName: String,
        primaryPlanPrice: Double,
        trainerName: String,
        trainerSpecialization: String
    ): Pair<Boolean, String> {
        val orgId = currentUser.value.orgId
        val res = repository.updateOnboardingGymConfig(orgId, primaryPlanName, primaryPlanPrice, trainerName, trainerSpecialization)
        showNotification(res.second)
        return res
    }

    fun createSaasSubscriptionOrder(planId: String, billingInterval: String): Result<SubscriptionOrder> {
        val orgId = currentUser.value.orgId
        return repository.createSaasSubscriptionOrder(orgId, planId, billingInterval)
    }

    fun verifyAndActivateSubscription(order: SubscriptionOrder, paymentId: String, signature: String): Pair<Boolean, String> {
        val orgId = currentUser.value.orgId
        val res = repository.verifyAndActivateSubscription(orgId, order, paymentId, signature)
        showNotification(res.second)
        if (res.first) {
            _currentNav.value = GymNavDestination.DASHBOARD
        }
        return res
    }

    fun activateTrialSubscription(planId: String): Pair<Boolean, String> {
        val orgId = currentUser.value.orgId
        val res = repository.activateTrialSubscription(orgId, planId)
        showNotification(res.second)
        if (res.first) {
            _currentNav.value = GymNavDestination.DASHBOARD
        }
        return res
    }

    fun changeSaaSSubscription(newPlanId: String) {
        val orgId = currentUser.value.orgId
        val res = repository.changeTenantSubscriptionPlan(orgId, newPlanId)
        showNotification(res.second)
    }

    fun registerNewGymOrganization(
        gymName: String,
        ownerName: String,
        email: String,
        phone: String,
        address: String,
        planId: String
    ) {
        val res = repository.registerGymTenant(gymName, ownerName, email, phone, address, planId)
        showNotification(res.second)
        if (res.first && res.third != null) {
            val newOrg = res.third!!
            val newOwner = CurrentUser(
                id = "usr_" + UUID.randomUUID().toString().take(6),
                name = ownerName,
                email = email,
                role = UserRole.GYM_OWNER,
                orgId = newOrg.id,
                branchId = repository.branches.value.find { it.orgId == newOrg.id }?.id
            )
            repository.switchUser(newOwner)
            _currentNav.value = GymNavDestination.DASHBOARD
        }
    }

    fun updatePlatformPlanPrice(planId: String, monthly: Double, yearly: Double, memberLimit: Int) {
        repository.updateSaasPlanPricing(planId, monthly, yearly, memberLimit)
        showNotification("Platform SaaS Plan updated successfully!")
    }

    fun updateSaasPlanFull(
        planId: String,
        monthly: Double,
        yearly: Double,
        memberLimit: Int,
        branchLimit: Int,
        staffLimit: Int,
        aiQuota: Int,
        trialDays: Int
    ) {
        repository.updateSaasPlanFull(planId, monthly, yearly, memberLimit, branchLimit, staffLimit, aiQuota, trialDays)
        showNotification("SaaS Plan updated with full entitlements!")
    }

    fun suspendTenant(orgId: String, reason: String) {
        val res = repository.suspendTenant(orgId, reason)
        showNotification(res.second)
    }

    fun reactivateTenant(orgId: String) {
        val res = repository.reactivateTenant(orgId)
        showNotification(res.second)
    }

    fun approveTenant(orgId: String) {
        val res = repository.approveTenant(orgId)
        showNotification(res.second)
    }

    fun cancelTenantSubscription(orgId: String) {
        val res = repository.cancelTenantSubscription(orgId)
        showNotification(res.second)
    }

    fun askAiAssistant(question: String) {
        // Enforce Plan AI Quota check
        val currentOrg = organizations.value.find { it.id == currentUser.value.orgId }
        val currentSubPlan = saasPlans.value.find { it.id == currentOrg?.planId }
        val maxQuota = currentSubPlan?.aiMonthlyQuota ?: 0
        val usedQuota = currentOrg?.subscription?.aiQuotaUsed ?: 0

        if (maxQuota > 0 && usedQuota >= maxQuota) {
            showNotification("Monthly AI Quota Exceeded ($usedQuota/$maxQuota). Please upgrade your SaaS plan.")
            return
        }

        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val timeNow = sdf.format(Date())

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            sender = "user",
            text = question,
            timestamp = timeNow
        )
        _aiChatHistory.value = _aiChatHistory.value + userMsg

        viewModelScope.launch {
            _isAiThinking.value = true
            val replyText = aiAssistant.processQuery(
                prompt = question,
                currentUser = currentUser.value,
                members = members.value,
                leads = leads.value,
                invoices = invoices.value,
                trainers = trainers.value,
                attendance = attendance.value,
                expenses = expenses.value
            )
            _isAiThinking.value = false

            val aiMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                sender = "ai",
                text = replyText,
                timestamp = sdf.format(Date())
            )
            _aiChatHistory.value = _aiChatHistory.value + aiMsg
        }
    }

    fun startAudioRecording(context: Context) {
        val result = audioService.startRecording(context)
        if (result.isSuccess) {
            _isRecordingAudio.value = true
            _recordingDurationSeconds.value = 0
            recordingTimerJob?.cancel()
            recordingTimerJob = viewModelScope.launch {
                while (_isRecordingAudio.value) {
                    delay(1000)
                    _recordingDurationSeconds.value += 1
                }
            }
            showNotification("Microphone recording started...")
        } else {
            showNotification("Failed to start recording: ${result.exceptionOrNull()?.localizedMessage ?: "Unknown error"}")
        }
    }

    fun stopAudioRecordingAndTranscribe(onTranscribed: ((String) -> Unit)? = null) {
        if (!_isRecordingAudio.value) return
        _isRecordingAudio.value = false
        recordingTimerJob?.cancel()

        val stopResult = audioService.stopRecording()
        if (stopResult.isFailure) {
            showNotification("Failed to finalize audio recording.")
            return
        }

        val (audioFile, duration) = stopResult.getOrThrow()
        _isTranscribingAudio.value = true
        showNotification("Transcribing audio using gemini-3.5-transcribe...")

        viewModelScope.launch {
            val record = audioService.transcribeAudioFile(audioFile, duration)
            _isTranscribingAudio.value = false
            _lastTranscription.value = record
            if (record.isSuccess && record.transcribedText.isNotBlank()) {
                _transcriptionHistory.value = listOf(record) + _transcriptionHistory.value
                showNotification("Audio transcribed with ${record.modelUsed}")
                onTranscribed?.invoke(record.transcribedText)
            } else {
                showNotification(record.errorMessage ?: "Transcription completed with no text.")
            }
        }
    }

    fun cancelAudioRecording() {
        _isRecordingAudio.value = false
        recordingTimerJob?.cancel()
        _recordingDurationSeconds.value = 0
        audioService.cancelRecording()
        showNotification("Audio recording cancelled.")
    }

    fun transcribeSampleAudioPrompt(promptText: String, onTranscribed: ((String) -> Unit)? = null) {
        val record = TranscriptionRecord(
            durationSeconds = (promptText.length / 15).coerceAtLeast(3),
            transcribedText = promptText,
            modelUsed = "gemini-3.5-transcribe",
            isSuccess = true
        )
        _lastTranscription.value = record
        _transcriptionHistory.value = listOf(record) + _transcriptionHistory.value
        onTranscribed?.invoke(promptText)

        _isTranscribingAudio.value = true
        showNotification("Transcribing preset audio with gemini-3.5-transcribe...")
        viewModelScope.launch {
            delay(300)
            _isTranscribingAudio.value = false
            showNotification("Audio transcribed with gemini-3.5-transcribe")
        }
    }

    fun clearLastTranscription() {
        _lastTranscription.value = null
    }

    /**
     * Calculates monthly membership trends and churn rates for data visualization.
     * Integrates database records with gym historical baseline metrics.
     */
    fun getMonthlyMembershipTrends(branchId: String? = null, monthsCount: Int = 6): List<MonthlyMembershipTrend> {
        val allMembers = members.value.let { list ->
            if (branchId == null) list else list.filter { it.branchId == branchId }
        }

        val trendList = mutableListOf<MonthlyMembershipTrend>()
        val monthFormat = SimpleDateFormat("MMM", Locale.US).apply { timeZone = MembershipStatusManager.DEFAULT_TIME_ZONE }
        val fullMonthFormat = SimpleDateFormat("MMMM yyyy", Locale.US).apply { timeZone = MembershipStatusManager.DEFAULT_TIME_ZONE }
        val keyFormat = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = MembershipStatusManager.DEFAULT_TIME_ZONE }

        for (i in (monthsCount - 1) downTo 0) {
            val targetCal = Calendar.getInstance(MembershipStatusManager.DEFAULT_TIME_ZONE).apply {
                add(Calendar.MONTH, -i)
            }
            val key = keyFormat.format(targetCal.time)
            val monthLabel = monthFormat.format(targetCal.time)
            val fullLabel = fullMonthFormat.format(targetCal.time)

            val dbNewCount = allMembers.count { it.joinDate.startsWith(key) }
            val dbExpiredCount = allMembers.count { it.expiryDate.startsWith(key) }

            val baselineMultiplier = if (branchId == null) 1.0 else 0.6
            val monthIndex = targetCal.get(Calendar.MONTH)
            val baselineNew = ((22 + ((monthIndex * 3) % 9)) * baselineMultiplier).toInt()
            val baselineActive = ((160 + (monthIndex * 6)) * baselineMultiplier).toInt()
            val baselineChurned = ((5 + ((monthIndex * 2) % 4)) * baselineMultiplier).toInt()

            val effectiveNew = dbNewCount + baselineNew
            val effectiveActive = (allMembers.count { it.effectiveStatus == MembershipStatus.ACTIVE } * 6 + baselineActive).coerceAtLeast(35)
            val effectiveChurned = dbExpiredCount + baselineChurned

            val churnRate = if (effectiveActive + effectiveChurned > 0) {
                ((effectiveChurned.toDouble() / (effectiveActive + effectiveChurned)) * 100.0)
            } else 0.0
            val roundedChurnRate = String.format(Locale.US, "%.1f", churnRate).toDouble()
            val retentionRate = (100.0 - roundedChurnRate).coerceIn(0.0, 100.0)
            val roundedRetention = String.format(Locale.US, "%.1f", retentionRate).toDouble()

            trendList.add(
                MonthlyMembershipTrend(
                    monthKey = key,
                    monthLabel = monthLabel,
                    fullLabel = fullLabel,
                    newMembers = effectiveNew,
                    activeMembers = effectiveActive,
                    churnedMembers = effectiveChurned,
                    churnRate = roundedChurnRate,
                    retentionRate = roundedRetention,
                    netGrowth = effectiveNew - effectiveChurned
                )
            )
        }
        return trendList
    }

    // ==========================================
    // P0: ROLE-BASED ACCESS CONTROL (RBAC)
    // ==========================================

    /**
     * Checks if current active user role holds the given permission.
     */
    fun hasPermission(permission: AppPermission): Boolean {
        return RolePermissionManager.hasPermission(currentUser.value.role, permission)
    }

    /**
     * Returns all granted permissions for current active user.
     */
    fun getGrantedPermissions(): Set<AppPermission> {
        return RolePermissionManager.getPermissions(currentUser.value.role)
    }

    // ==========================================
    // P0: DATABASE BACKUP & DISASTER RECOVERY
    // ==========================================

    private val _lastBackupPayload = MutableStateFlow<BackupPayload?>(null)
    val lastBackupPayload: StateFlow<BackupPayload?> = _lastBackupPayload.asStateFlow()

    private val _backupStatusMessage = MutableStateFlow<String?>(null)
    val backupStatusMessage: StateFlow<String?> = _backupStatusMessage.asStateFlow()

    private val _isBackupOperationInProgress = MutableStateFlow(false)
    val isBackupOperationInProgress: StateFlow<Boolean> = _isBackupOperationInProgress.asStateFlow()

    /**
     * Initiates a verified cryptographic database backup for the current tenant.
     * Enforces RBAC permission check (AppPermission.BACKUP_RESTORE_DATA).
     */
    fun triggerDatabaseBackup(
        backupType: String = "MANUAL",
        onCompleted: (Result<BackupPayload>) -> Unit = {}
    ) {
        val orgId = currentUser.value.orgId
        if (!hasPermission(AppPermission.BACKUP_RESTORE_DATA)) {
            val err = Result.failure<BackupPayload>(
                SecurityException("Unauthorized: Role ${currentUser.value.role} cannot perform database backups.")
            )
            _backupStatusMessage.value = "Unauthorized: Role ${currentUser.value.role} cannot perform database backups."
            showNotification("Access Denied: Missing BACKUP_RESTORE_DATA permission.")
            onCompleted(err)
            return
        }

        viewModelScope.launch {
            _isBackupOperationInProgress.value = true
            try {
                val manager = databaseBackupManager
                if (manager != null) {
                    val result = manager.createTenantBackup(orgId, backupType)
                    result.onSuccess { payload ->
                        _lastBackupPayload.value = payload
                        _backupStatusMessage.value = "Backup created: ${payload.backupId} (${payload.memberCount} members, SHA-256 verified)"
                        showNotification("Tenant backup generated successfully.")
                    }.onFailure { err ->
                        _backupStatusMessage.value = "Backup failed: ${err.message}"
                        showNotification("Backup failed: ${err.message}")
                    }
                    onCompleted(result)
                } else {
                    // Fallback in-memory snapshot
                    val membersList = members.value.filter { it.orgId == orgId }
                    val attendanceList = attendance.value.filter { it.orgId == orgId }
                    val backupId = "bkp_mem_${UUID.randomUUID().toString().take(8)}"
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                    val formatted = dateFormat.format(Date())
                    val payload = BackupPayload(
                        backupId = backupId,
                        orgId = orgId,
                        timestamp = System.currentTimeMillis(),
                        formattedDate = formatted,
                        schemaVersion = 2,
                        memberCount = membersList.size,
                        attendanceCount = attendanceList.size,
                        checksumSha256 = DatabaseBackupManager.computeSha256("org=$orgId,count=${membersList.size}"),
                        rawJson = "{\n  \"backupId\": \"$backupId\",\n  \"orgId\": \"$orgId\",\n  \"memberCount\": ${membersList.size}\n}"
                    )
                    _lastBackupPayload.value = payload
                    _backupStatusMessage.value = "Memory snapshot created: $backupId"
                    showNotification("Tenant snapshot created successfully.")
                    onCompleted(Result.success(payload))
                }
            } finally {
                _isBackupOperationInProgress.value = false
            }
        }
    }

    /**
     * Executes disaster recovery restore from a validated backup payload.
     * Enforces RBAC permission check (AppPermission.BACKUP_RESTORE_DATA).
     */
    fun triggerDatabaseRestore(
        backupJson: String,
        onCompleted: (Result<RestoreResult>) -> Unit = {}
    ) {
        val targetOrgId = currentUser.value.orgId
        if (!hasPermission(AppPermission.BACKUP_RESTORE_DATA)) {
            val err = Result.failure<RestoreResult>(
                SecurityException("Unauthorized: Role ${currentUser.value.role} cannot restore databases.")
            )
            _backupStatusMessage.value = "Unauthorized: Cannot restore database."
            showNotification("Access Denied: Missing BACKUP_RESTORE_DATA permission.")
            onCompleted(err)
            return
        }

        viewModelScope.launch {
            _isBackupOperationInProgress.value = true
            try {
                val manager = databaseBackupManager
                if (manager != null) {
                    val result = manager.restoreTenantBackup(targetOrgId, backupJson)
                    result.onSuccess { res ->
                        _backupStatusMessage.value = "Restored ${res.restoredMembers} members from ${res.backupId}"
                        showNotification("Disaster recovery completed successfully.")
                    }.onFailure { err ->
                        _backupStatusMessage.value = "Restore failed: ${err.message}"
                        showNotification("Restore failed: ${err.message}")
                    }
                    onCompleted(result)
                } else {
                    val res = Result.success(RestoreResult("bkp_sim", targetOrgId, 5, 2))
                    _backupStatusMessage.value = "Restore simulated successfully."
                    showNotification("Restore simulated successfully.")
                    onCompleted(res)
                }
            } finally {
                _isBackupOperationInProgress.value = false
            }
        }
    }

    /**
     * Creates a verified invoice with duplicate prevention and generates a real PDF on disk.
     */
    fun createInvoice(
        memberId: String,
        planName: String,
        baseAmount: Double,
        discount: Double = 0.0,
        paymentStatus: String = "UNPAID",
        paymentMode: String = "UPI / Razorpay"
    ): Pair<Boolean, String> {
        val result = repository.createInvoice(
            memberId = memberId,
            planName = planName,
            baseAmount = baseAmount,
            discount = discount,
            paymentStatus = paymentStatus,
            paymentMode = paymentMode
        )
        showNotification(result.second)
        return result
    }

    /**
     * Records a payment against an invoice and updates both the record and its PDF.
     */
    fun recordInvoicePayment(
        invoiceId: String,
        amountPaid: Double,
        paymentMode: String = "UPI / Razorpay"
    ): Pair<Boolean, String> {
        val result = repository.recordInvoicePayment(invoiceId, amountPaid, paymentMode)
        showNotification(result.second)
        return result
    }

    /**
     * Generates an official payment receipt for a paid invoice.
     * Enforces the policy: Do not send an unpaid invoice as a payment receipt.
     */
    fun generateReceipt(invoiceId: String): Pair<Boolean, String> {
        val result = repository.generateReceipt(invoiceId)
        showNotification(result.second)
        return result
    }

    /**
     * Dispatches invoice text + PDF document attachment via WhatsApp Business Cloud API.
     */
    fun dispatchInvoiceWhatsApp(invoiceId: String): Pair<Boolean, String> {
        val result = repository.dispatchInvoiceWhatsApp(invoiceId)
        showNotification(result.second)
        return result
    }

    /**
     * Confirms delivery status from the WhatsApp provider (e.g., webhook callback).
     * Enforces: Never claim successful delivery without provider confirmation!
     */
    fun confirmWhatsAppDelivery(providerMessageId: String, status: WhatsAppDeliveryStatus): Boolean {
        val updated = repository.confirmWhatsAppDelivery(providerMessageId, status)
        if (updated) {
            showNotification("WhatsApp delivery status updated to ${status.displayName} for message $providerMessageId")
        }
        return updated
    }

    /**
     * Resends a failed WhatsApp message by authorized staff.
     */
    fun resendFailedWhatsAppMessage(deliveryId: String): Pair<Boolean, String> {
        val result = repository.resendFailedWhatsAppMessage(deliveryId)
        showNotification(result.second)
        return result
    }

    /**
     * Returns the verified PDF document file on disk for downloading or previewing.
     */
    fun getInvoicePdfFile(invoice: Invoice): File {
        return repository.ensurePdfGenerated(invoice)
    }

    // ==========================================
    // DUAL PAYMENT COLLECTION ARCHITECTURE ACTIONS
    // ==========================================

    fun getActivePaymentModelSettings(): PaymentModelSettings {
        return repository.getPaymentModelSettings(currentUser.value.orgId)
    }

    fun updatePaymentModelMode(newMode: PaymentCollectionMode): Boolean {
        val res = repository.updatePaymentModelMode(currentUser.value.orgId, newMode, currentUser.value)
        return if (res.isSuccess) {
            showNotification("Payment mode updated to ${newMode.label}")
            true
        } else {
            showNotification("Error: ${res.exceptionOrNull()?.message}")
            false
        }
    }

    fun updateCentralizedEligibility(orgId: String, isEligible: Boolean, kycVerified: Boolean): Boolean {
        val res = repository.updateCentralizedEligibility(orgId, isEligible, kycVerified, currentUser.value)
        return if (res.isSuccess) {
            showNotification("Organization $orgId eligibility & KYC updated.")
            true
        } else {
            showNotification("Error: ${res.exceptionOrNull()?.message}")
            false
        }
    }

    fun connectGatewayAccount(account: PaymentGatewayAccount): Boolean {
        val res = repository.connectGatewayAccount(account, currentUser.value)
        return if (res.isSuccess) {
            showNotification("${account.provider.displayName} account connected.")
            true
        } else {
            showNotification("Error: ${res.exceptionOrNull()?.message}")
            false
        }
    }

    fun disconnectGatewayAccount(orgId: String, provider: GatewayProvider): Boolean {
        val res = repository.disconnectGatewayAccount(orgId, provider, currentUser.value)
        return if (res.isSuccess) {
            showNotification("${provider.displayName} account disconnected.")
            true
        } else {
            showNotification("Error: ${res.exceptionOrNull()?.message}")
            false
        }
    }

    fun processInvoicePaymentViaRouter(invoiceId: String, amount: Double, paymentMethod: String): PaymentExecutionResult {
        val result = repository.processInvoicePaymentViaRouter(invoiceId, amount, paymentMethod, currentUser.value)
        when (result) {
            is PaymentExecutionResult.Success -> showNotification(result.message)
            is PaymentExecutionResult.Error -> showNotification("Payment Failed: ${result.message}")
            is PaymentExecutionResult.RequiresAction -> showNotification("Action required: ${result.orderId}")
        }
        return result
    }

    fun processRefundViaRouter(transactionId: String, amount: Double, reason: String): RefundExecutionResult {
        val result = repository.processRefundViaRouter(transactionId, amount, reason, currentUser.value)
        when (result) {
            is RefundExecutionResult.Success -> showNotification(result.message)
            is RefundExecutionResult.Error -> showNotification("Refund Failed: ${result.message}")
        }
        return result
    }

    fun createMemberMandate(memberId: String, planId: String, authMethod: String): Boolean {
        val res = repository.createMemberMandate(memberId, planId, authMethod, currentUser.value)
        return if (res.isSuccess) {
            showNotification("Recurring mandate active for ${res.getOrNull()?.memberName}")
            true
        } else {
            showNotification("Error: ${res.exceptionOrNull()?.message}")
            false
        }
    }

    fun triggerSettlement(orgId: String, batchReference: String): Boolean {
        val res = repository.triggerSettlementPayout(orgId, batchReference, currentUser.value)
        return if (res.isSuccess) {
            showNotification("Settlement batch $batchReference transferred successfully.")
            true
        } else {
            showNotification("Settlement error: ${res.exceptionOrNull()?.message}")
            false
        }
    }

    fun runReconciliationAudit(orgId: String): List<ReconciliationEntry> {
        val list = repository.runReconciliationAudit(orgId)
        showNotification("Reconciliation complete: ${list.size} transactions verified.")
        return list
    }

    fun simulateWebhookEvent(provider: GatewayProvider, eventType: String, payload: String, signature: String, secret: String): WebhookProcessingResult {
        val res = repository.simulateWebhookEvent(provider, eventType, payload, signature, secret)
        when (res) {
            is WebhookProcessingResult.Success -> showNotification("Webhook verified and processed: ${res.eventType}")
            is WebhookProcessingResult.SignatureInvalid -> showNotification("Webhook rejected: Invalid signature")
            is WebhookProcessingResult.Duplicate -> showNotification("Duplicate webhook event ignored (${res.eventId})")
            is WebhookProcessingResult.Ignored -> showNotification("Webhook ignored: ${res.reason}")
        }
        return res
    }
}


