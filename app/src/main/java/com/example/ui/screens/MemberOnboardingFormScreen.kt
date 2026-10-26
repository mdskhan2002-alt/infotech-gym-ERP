package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Branch
import com.example.data.Member
import com.example.data.MembershipPlan
import com.example.data.Trainer
import com.example.ui.theme.Amber500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Teal600
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * High-fidelity Data Entry Form for Onboarding New Gym Members.
 * Includes comprehensive sections for:
 * 1. Contact Information & Personal Profile
 * 2. Emergency Contacts (Safety, Relationship & Phone)
 * 3. Branch & Facility Assignment
 * 4. Membership Plan Selection & Benefit Breakdown
 * 5. Optional Coach / Personal Trainer Assignment
 * 6. Billing Preview & Instant QR Token Provisioning
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberOnboardingFormScreen(
    viewModel: GymViewModel,
    onNavigateBack: () -> Unit = {},
    onOnboardingComplete: (Member) -> Unit = {}
) {
    BackHandler { onNavigateBack() }

    val activeOrgId by viewModel.activeOrganizationId.collectAsState()
    val activeOrg by viewModel.activeOrganization.collectAsState()
    val branches by viewModel.branches.collectAsState()
    val plans by viewModel.membershipPlans.collectAsState()
    val trainers by viewModel.trainers.collectAsState()

    // Scoped entities for active organization
    val orgBranches = remember(branches, activeOrgId) {
        val filtered = branches.filter { it.orgId == activeOrgId }
        if (filtered.isEmpty()) branches else filtered
    }

    val orgPlans = remember(plans, activeOrgId) {
        val filtered = plans.filter { it.orgId == activeOrgId }
        if (filtered.isEmpty()) plans else filtered
    }

    // ==========================================
    // FORM STATE
    // ==========================================
    // 1. Contact Info
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var cityAddress by remember { mutableStateOf("") }
    var whatsappConsent by remember { mutableStateOf(true) }

    // 2. Emergency Contact Info
    var emergencyName by remember { mutableStateOf("") }
    var emergencyPhone by remember { mutableStateOf("") }
    var emergencyRelation by remember { mutableStateOf("Spouse") }

    // 3. Branch & Plan Selection
    var selectedBranchId by remember {
        mutableStateOf(orgBranches.firstOrNull()?.id ?: "br_titan_downtown")
    }
    var selectedPlan by remember {
        mutableStateOf(orgPlans.firstOrNull() ?: MembershipPlan("p_std", activeOrgId, "Standard Gym Pass", 30, 2500.0, 0.0, "Standard monthly access"))
    }
    var startDateString by remember {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        mutableStateOf(sdf.format(Date()))
    }

    // 4. Optional Trainer Assignment
    val branchTrainers = remember(trainers, selectedBranchId, activeOrgId) {
        trainers.filter { it.orgId == activeOrgId && (it.branchId == selectedBranchId || it.branchId.isBlank()) }
    }
    var selectedTrainerId by remember { mutableStateOf<String?>(null) }
    var paymentMethod by remember { mutableStateOf("UPI Instant / Razorpay") }

    // Validation State
    var showValidationErrors by remember { mutableStateOf(false) }
    var createdMemberResult by remember { mutableStateOf<Member?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Derived expiry calculation
    val calculatedExpiryDate = remember(startDateString, selectedPlan) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        try {
            val cal = Calendar.getInstance()
            val parsed = sdf.parse(startDateString)
            if (parsed != null) cal.time = parsed
            cal.add(Calendar.DAY_OF_YEAR, selectedPlan.durationDays)
            sdf.format(cal.time)
        } catch (e: Exception) {
            "30 days from start"
        }
    }

    // Validation checks
    val isNameValid = fullName.trim().length >= 2
    val isPhoneValid = phone.trim().length >= 10
    val isEmergencyNameValid = emergencyName.trim().isNotBlank()
    val isEmergencyPhoneValid = emergencyPhone.trim().length >= 10
    val isFormValid = isNameValid && isPhoneValid && isEmergencyNameValid && isEmergencyPhoneValid

    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "IN")) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("member_onboarding_form_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "New Member Onboarding",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${activeOrg?.name ?: "Gym ERP"} • Registration Form",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            fullName = ""
                            phone = ""
                            email = ""
                            emergencyName = ""
                            emergencyPhone = ""
                            cityAddress = ""
                            showValidationErrors = false
                        },
                        modifier = Modifier.testTag("reset_onboarding_form_btn")
                    ) {
                        Text("Reset")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Total Payable Today",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "₹${(selectedPlan.price * 1.18).toInt()}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Incl. 18% GST (₹${(selectedPlan.price * 0.18).toInt()})",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            if (!isFormValid) {
                                showValidationErrors = true
                            } else {
                                val trainer = branchTrainers.find { it.id == selectedTrainerId }
                                val result = viewModel.onboardNewMember(
                                    fullName = fullName.trim(),
                                    phone = phone.trim(),
                                    email = if (email.isNotBlank()) email.trim() else "member_${phone.takeLast(4)}@gym.local",
                                    plan = selectedPlan,
                                    branchId = selectedBranchId,
                                    gender = gender,
                                    emergencyContactName = emergencyName.trim(),
                                    emergencyContactPhone = emergencyPhone.trim(),
                                    emergencyRelationship = emergencyRelation,
                                    whatsappConsent = whatsappConsent,
                                    assignedTrainerId = trainer?.id,
                                    assignedTrainerName = trainer?.name,
                                    startDate = startDateString
                                )

                                if (result.first && result.second != null) {
                                    createdMemberResult = result.second
                                    showSuccessDialog = true
                                }
                            }
                        },
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("submit_member_onboarding_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Complete Onboarding",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Form Progress Header Banner
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AppRegistration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Member Registration & Induction",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Fill all required contact details, emergency safety protocol & plan selection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ==========================================
            // SECTION 1: CONTACT INFORMATION
            // ==========================================
            OnboardingSectionCard(
                title = "1. Member Contact & Profile",
                subtitle = "Primary personal and identification details",
                icon = Icons.Default.Person
            ) {
                // Full Name
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    placeholder = { Text("e.g. Rahul Malhotra") },
                    leadingIcon = {
                        Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    isError = showValidationErrors && !isNameValid,
                    supportingText = {
                        if (showValidationErrors && !isNameValid) {
                            Text("Please enter a valid member name", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_member_full_name")
                )

                // Mobile Phone
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Phone Number *") },
                    placeholder = { Text("+91 98765 43210") },
                    leadingIcon = {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    isError = showValidationErrors && !isPhoneValid,
                    supportingText = {
                        if (showValidationErrors && !isPhoneValid) {
                            Text("Please enter a 10-digit mobile number", color = MaterialTheme.colorScheme.error)
                        } else {
                            Text("Used for self-service QR check-in & OTP receipts")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_member_phone")
                )

                // Email Address
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address (Optional)") },
                    placeholder = { Text("rahul.malhotra@example.com") },
                    leadingIcon = {
                        Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    supportingText = { Text("Automated invoice PDF will be sent to this email") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_member_email")
                )

                // Gender Selection
                Text(
                    text = "Gender Identity",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Male", "Female", "Other").forEach { g ->
                        val isSelected = gender == g
                        FilterChip(
                            selected = isSelected,
                            onClick = { gender = g },
                            label = { Text(g) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gender_chip_$g")
                        )
                    }
                }

                // City / Residential Address
                OutlinedTextField(
                    value = cityAddress,
                    onValueChange = { cityAddress = it },
                    label = { Text("Residential Address / Locality (Optional)") },
                    placeholder = { Text("Bandra West, Mumbai") },
                    leadingIcon = {
                        Icon(Icons.Default.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // WhatsApp Consent Switch
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = null,
                                tint = Emerald500,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "WhatsApp Alerts Consent",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Receive fee receipts, renewal reminders, and diet updates via WhatsApp",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = whatsappConsent,
                            onCheckedChange = { whatsappConsent = it },
                            modifier = Modifier.testTag("whatsapp_consent_switch")
                        )
                    }
                }
            }

            // ==========================================
            // SECTION 2: EMERGENCY CONTACT (MANDATORY)
            // ==========================================
            OnboardingSectionCard(
                title = "2. Emergency Contact (Gym Safety)",
                subtitle = "Required for safety protocol, injury response, or medical alerts",
                icon = Icons.Default.HealthAndSafety
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Amber500.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Amber500,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Gym floor safety regulations require verified emergency contacts for all members.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Emergency Contact Name
                OutlinedTextField(
                    value = emergencyName,
                    onValueChange = { emergencyName = it },
                    label = { Text("Emergency Contact Full Name *") },
                    placeholder = { Text("e.g. Sunita Malhotra") },
                    leadingIcon = {
                        Icon(Icons.Default.ContactPhone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    isError = showValidationErrors && !isEmergencyNameValid,
                    supportingText = {
                        if (showValidationErrors && !isEmergencyNameValid) {
                            Text("Emergency contact name is required", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_emergency_name")
                )

                // Relationship Chips
                Text(
                    text = "Relationship to Member",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                val relations = listOf("Spouse", "Parent", "Sibling", "Friend", "Guardian", "Colleague")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    relations.chunked(3).forEach { rowRelations ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowRelations.forEach { rel ->
                                FilterChip(
                                    selected = emergencyRelation == rel,
                                    onClick = { emergencyRelation = rel },
                                    label = { Text(rel, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("emergency_rel_$rel")
                                )
                            }
                        }
                    }
                }

                // Emergency Contact Phone
                OutlinedTextField(
                    value = emergencyPhone,
                    onValueChange = { emergencyPhone = it },
                    label = { Text("Emergency Mobile Phone Number *") },
                    placeholder = { Text("+91 98201 99999") },
                    leadingIcon = {
                        Icon(Icons.Default.PhoneCallback, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    isError = showValidationErrors && !isEmergencyPhoneValid,
                    supportingText = {
                        if (showValidationErrors && !isEmergencyPhoneValid) {
                            Text("Please enter a valid 10-digit emergency phone", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_emergency_phone")
                )
            }

            // ==========================================
            // SECTION 3: BRANCH & FACILITY ASSIGNMENT
            // ==========================================
            OnboardingSectionCard(
                title = "3. Branch & Facility Context",
                subtitle = "Select home gym location and access zone",
                icon = Icons.Default.Place
            ) {
                Text(
                    text = "Home Branch Facility *",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    orgBranches.forEach { branch ->
                        val isSelected = selectedBranchId == branch.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedBranchId = branch.id },
                            leadingIcon = {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(branch.name) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboard_branch_${branch.id}")
                        )
                    }
                }
            }

            // ==========================================
            // SECTION 4: MEMBERSHIP PLAN SELECTION
            // ==========================================
            OnboardingSectionCard(
                title = "4. Membership Plan & Benefits",
                subtitle = "Select subscription package, duration, and access tier",
                icon = Icons.Default.CardMembership
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    orgPlans.forEach { plan ->
                        val isSelected = selectedPlan.id == plan.id
                        MembershipPlanSelectionCard(
                            plan = plan,
                            isSelected = isSelected,
                            onClick = { selectedPlan = plan }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Start Date & Expiry Preview
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Start Date: Today ($startDateString)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Valid Until: $calculatedExpiryDate (${selectedPlan.durationDays} days)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Emerald500.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "Active on Sign-up",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Emerald500
                            )
                        }
                    }
                }
            }

            // ==========================================
            // SECTION 5: OPTIONAL TRAINER ASSIGNMENT
            // ==========================================
            OnboardingSectionCard(
                title = "5. Personal Coach (Optional)",
                subtitle = "Assign a dedicated floor trainer or choose self workout",
                icon = Icons.Default.SportsGymnastics
            ) {
                Text(
                    text = "Assign Personal Trainer",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTrainerId == null,
                        onClick = { selectedTrainerId = null },
                        label = { Text("Self Workout / General Floor") },
                        modifier = Modifier.testTag("trainer_chip_self")
                    )
                }

                if (branchTrainers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        branchTrainers.forEach { trainer ->
                            val isSelected = selectedTrainerId == trainer.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedTrainerId = trainer.id }
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .testTag("onboard_trainer_${trainer.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { selectedTrainerId = trainer.id }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = trainer.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = trainer.specialization,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${trainer.assignedMembersCount} clients",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // SECTION 6: BILLING & PAYMENT MODE
            // ==========================================
            OnboardingSectionCard(
                title = "6. Payment Mode & Billing",
                subtitle = "Select initial payment channel",
                icon = Icons.Default.ReceiptLong
            ) {
                val paymentModes = listOf(
                    "UPI Instant / Razorpay",
                    "Cash at Reception",
                    "Credit / Debit Card POS",
                    "AutoPay Mandate"
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    paymentModes.forEach { mode ->
                        val isSelected = paymentMethod == mode
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { paymentMethod = mode }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { paymentMethod = mode }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = mode,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // ==========================================
    // ONBOARDING SUCCESS DIALOG
    // ==========================================
    createdMemberResult?.let { newMember ->
        if (showSuccessDialog) {
            AlertDialog(
                onDismissRequest = {
                    showSuccessDialog = false
                    onOnboardingComplete(newMember)
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Emerald500,
                        modifier = Modifier.size(48.dp)
                    )
                },
                title = {
                    Text(
                        text = "Member Onboarded Successfully!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "New member profile and active membership plan have been provisioned in the database.",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = newMember.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Member ID: ${newMember.memberCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Plan: ${newMember.planName} (${newMember.startDate} to ${newMember.expiryDate})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Emergency Contact: ${newMember.emergencyContact}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!newMember.assignedTrainerName.isNullOrBlank()) {
                                    Text(
                                        text = "Personal Coach: ${newMember.assignedTrainerName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Emerald500,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "QR Self Check-In token activated.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showSuccessDialog = false
                            onOnboardingComplete(newMember)
                        },
                        modifier = Modifier.testTag("onboarding_success_confirm_btn")
                    ) {
                        Text("View in Members CRM")
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = {
                            showSuccessDialog = false
                            // Reset form to onboard another member
                            fullName = ""
                            phone = ""
                            email = ""
                            emergencyName = ""
                            emergencyPhone = ""
                            showValidationErrors = false
                            createdMemberResult = null
                        },
                        modifier = Modifier.testTag("onboard_another_member_btn")
                    ) {
                        Text("Onboard Another")
                    }
                }
            )
        }
    }
}

// ==========================================
// COMPONENT: ONBOARDING SECTION CARD WRAPPER
// ==========================================
@Composable
private fun OnboardingSectionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

            content()
        }
    }
}

// ==========================================
// COMPONENT: PLAN SELECTION CARD
// ==========================================
@Composable
private fun MembershipPlanSelectionCard(
    plan: MembershipPlan,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .border(
                width = if (isSelected) 2.dp else 0.5.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("plan_card_${plan.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = isSelected,
                        onClick = onClick
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = plan.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${plan.durationDays} Days Duration",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${plan.price.toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "₹${(plan.price / (plan.durationDays / 30).coerceAtLeast(1)).toInt()}/mo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Benefit Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (plan.includesPersonalTraining) {
                    BenefitChip(text = "Personal Training", color = Teal600)
                }
                if (plan.includesGroupClasses) {
                    BenefitChip(text = "Group Classes", color = MaterialTheme.colorScheme.primary)
                }
                BenefitChip(text = "${plan.freezeAllowedDays}d Freeze", color = Amber500)
            }
        }
    }
}

@Composable
private fun BenefitChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = "✓ $text",
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
