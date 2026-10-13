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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

import com.example.data.local.LocalMembershipRepository
import com.example.data.local.MembershipEntity
import com.example.data.local.toDomainModel
import com.example.data.local.toEntity

enum class GymNavDestination(val title: String) {
    DASHBOARD("Dashboard"),
    MEMBERS("Members"),
    ATTENDANCE("Check-In"),
    CRM_LEADS("Sales CRM"),
    BILLING("Billing & Dues"),
    CLASSES("Classes & PT"),
    OPERATIONS("Operations"),
    AI_ADVISOR("AI Business Advisor"),
    AUDIO_TRANSCRIBE("Transcribe Audio"),
    MEMBER_PORTAL("My Member Portal"),
    SAAS_ADMIN("SaaS Super Admin"),
    SAAS_BILLING("SaaS Subscription"),
    ONBOARDING("Gym Setup & Onboarding")
}

class GymViewModel(
    val repository: GymRepository = GymRepository(),
    val localMembershipRepository: LocalMembershipRepository? = null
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

    private val _currentNav = MutableStateFlow(GymNavDestination.DASHBOARD)
    val currentNav: StateFlow<GymNavDestination> = _currentNav.asStateFlow()

    private val _selectedBranchId = MutableStateFlow<String?>(null)
    val selectedBranchId: StateFlow<String?> = _selectedBranchId.asStateFlow()

    private val _userNotification = MutableStateFlow<String?>(null)
    val userNotification: StateFlow<String?> = _userNotification.asStateFlow()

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

    fun switchRole(user: CurrentUser) {
        repository.switchUser(user)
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

    fun addNewMember(
        name: String,
        phone: String,
        email: String,
        plan: MembershipPlan,
        branchId: String,
        gender: String
    ) {
        val res = repository.addMember(name, phone, email, plan, branchId, gender)
        if (res.first) {
            localMembershipRepository?.let { localRepo ->
                viewModelScope.launch {
                    repository.members.value.lastOrNull()?.let { newMember ->
                        localRepo.insertMember(newMember)
                    }
                }
            }
        }
        showNotification(res.second)
    }

    fun addNewLead(name: String, phone: String, email: String, source: String, plan: String, notes: String) {
        repository.addLead(name, phone, email, source, plan, notes)
        showNotification("New sales lead recorded for $name!")
    }

    fun updateLead(leadId: String, stage: LeadStage) {
        repository.updateLeadStage(leadId, stage)
        showNotification("Lead stage moved to ${stage.label}")
    }

    fun bookClass(classId: String, memberName: String) {
        val res = repository.bookClass(classId, memberName)
        showNotification(res.second)
    }

    fun addExpense(category: String, desc: String, amt: Double, paidTo: String) {
        repository.addExpense(category, desc, amt, paidTo)
        showNotification("Expense of ₹$amt recorded under $category")
    }

    /**
     * Authoritatively calculates the current membership status based on business rules
     * before any UI interaction.
     * Business Rules:
     * 1. SUSPENDED, FROZEN, PENDING states always take precedence.
     * 2. If stored status is ACTIVE, check expiryDate against reference date.
     * 3. An expired membership must NEVER be treated as ACTIVE even if storedStatus says ACTIVE.
     */
    fun calculateMembershipStatus(
        storedStatus: MembershipStatus,
        expiryDate: String,
        referenceDate: Date = Date()
    ): MembershipStatus {
        if (storedStatus == MembershipStatus.SUSPENDED) return MembershipStatus.SUSPENDED
        if (storedStatus == MembershipStatus.FROZEN) return MembershipStatus.FROZEN
        if (storedStatus == MembershipStatus.PENDING) return MembershipStatus.PENDING

        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val todayStr = sdf.format(referenceDate)
            val today = sdf.parse(todayStr)
            val expiry = sdf.parse(expiryDate)

            if (today != null && expiry != null && today.after(expiry)) {
                return MembershipStatus.EXPIRED
            }
        } catch (e: Exception) {
            // In case of parsing error, return stored status
        }
        return storedStatus
    }

    /**
     * Evaluates access permissions on the backend prior to granting admission.
     * Rejects check-in if membership is EXPIRED, FROZEN, SUSPENDED, or has unpaid balance.
     */
    fun evaluateMembershipAccess(member: Member, referenceDate: Date = Date()): Pair<Boolean, String> {
        val calculatedStatus = calculateMembershipStatus(member.storedStatus, member.expiryDate, referenceDate)
        if (calculatedStatus == MembershipStatus.EXPIRED) {
            return Pair(false, "ACCESS DENIED: Membership for ${member.fullName} is EXPIRED (Expiry: ${member.expiryDate}). Please renew.")
        }
        if (calculatedStatus == MembershipStatus.FROZEN) {
            return Pair(false, "ACCESS DENIED: Membership for ${member.fullName} is currently FROZEN.")
        }
        if (calculatedStatus == MembershipStatus.SUSPENDED) {
            return Pair(false, "ACCESS DENIED: Account for ${member.fullName} is SUSPENDED.")
        }
        if (calculatedStatus == MembershipStatus.PENDING) {
            return Pair(false, "ACCESS DENIED: Membership for ${member.fullName} is PENDING activation.")
        }
        if (member.balanceDue > 0.0) {
            return Pair(false, "ACCESS DENIED: Outstanding dues of ₹${String.format(Locale.getDefault(), "%.0f", member.balanceDue)}. Please clear balance at reception.")
        }
        return Pair(true, "ACCESS GRANTED: Welcome, ${member.fullName}!")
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
}

