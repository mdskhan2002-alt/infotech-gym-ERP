package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SaasSubscriptionPlan
import com.example.data.SubscriptionOrder
import com.example.data.SubscriptionStatus
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Teal600

@Composable
fun GymOwnerOnboardingScreen(
    viewModel: GymViewModel,
    onOnboardingCompleted: () -> Unit = {}
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val orgs by viewModel.organizations.collectAsState()
    val saasPlans by viewModel.saasPlans.collectAsState()

    val currentOrg = orgs.find { it.id == currentUser.orgId }
    var currentStep by remember { mutableIntStateOf(currentOrg?.currentOnboardingStep ?: 0) }

    // Synchronize step with repository organization state
    LaunchedEffect(currentOrg?.currentOnboardingStep) {
        currentOrg?.currentOnboardingStep?.let { step ->
            if (step > currentStep) {
                currentStep = step
            }
        }
    }

    // Step 0 Form State
    var ownerName by remember { mutableStateOf(currentUser.name.ifBlank { "" }) }
    var gymName by remember { mutableStateOf(currentOrg?.name ?: "") }
    var businessEmail by remember { mutableStateOf(currentUser.email.ifBlank { "" }) }
    var mobileNumber by remember { mutableStateOf(currentOrg?.phone?.replace("+91 ", "") ?: "") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(currentOrg?.address ?: "") }
    var city by remember { mutableStateOf(currentOrg?.city ?: "Mumbai") }
    var state by remember { mutableStateOf(currentOrg?.state ?: "Maharashtra") }
    var pinCode by remember { mutableStateOf(currentOrg?.pinCode ?: "400001") }
    var branchCount by remember { mutableIntStateOf(1) }
    var acceptTerms by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    // Step 1 OTP State
    var otpCode by remember { mutableStateOf("849201") }

    // Step 2 Business Info State
    var gstin by remember { mutableStateOf(currentOrg?.gstin ?: "") }
    var operatingHours by remember { mutableStateOf("06:00 AM - 10:00 PM") }

    // Step 3 Branch Setup State
    var branchName by remember { mutableStateOf(if (gymName.isNotBlank()) "$gymName Main Club" else "Main Center") }
    var branchAddress by remember { mutableStateOf(address) }
    var branchPhone by remember { mutableStateOf(mobileNumber) }

    // Step 4 Gym Operations State
    var primaryPlanName by remember { mutableStateOf("Monthly All-Access") }
    var primaryPlanPrice by remember { mutableStateOf("2499") }
    var trainerName by remember { mutableStateOf("Vikram Singh") }
    var trainerSpec by remember { mutableStateOf("Strength & Conditioning") }

    // Step 5 Subscription Selection State
    var selectedPlanId by remember { mutableStateOf("saas_pro") }
    var billingInterval by remember { mutableStateOf("Monthly") } // "Monthly" or "Yearly"
    var isCheckingOut by remember { mutableStateOf(false) }
    var activeOrder by remember { mutableStateOf<SubscriptionOrder?>(null) }
    var razorpayPaymentId by remember { mutableStateOf("") }

    val selectedPlan = saasPlans.find { it.id == selectedPlanId } ?: saasPlans.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("gym_onboarding_screen")
    ) {
        // Wizard Header with Step Progress Bar
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "GYM OWNER ONBOARDING",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = when (currentStep) {
                                0 -> "Step 1: Gym Owner Registration"
                                1 -> "Step 2: Verify Credentials (OTP)"
                                2 -> "Step 3: Business Information & GSTIN"
                                3 -> "Step 4: Branch Configuration"
                                4 -> "Step 5: Membership & Operations Setup"
                                5 -> "Step 6: SaaS Subscription & Billing"
                                else -> "Onboarding Complete!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = if (currentStep >= 6) "Completed" else "${currentStep + 1} of 6",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { (currentStep / 6f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Step Content Carousel / LazyColumn
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (currentStep) {
                0 -> {
                    // STEP 0: Owner & Gym Registration
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Account & Facility Details",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Create your gym owner credentials and register your fitness facility.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = ownerName,
                                    onValueChange = { ownerName = it; formError = null },
                                    label = { Text("Owner Full Name *") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboard_owner_name_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = gymName,
                                    onValueChange = { gymName = it; formError = null },
                                    label = { Text("Gym / Organization Name *") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboard_gym_name_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = businessEmail,
                                    onValueChange = { businessEmail = it; formError = null },
                                    label = { Text("Business Email *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboard_email_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = mobileNumber,
                                    onValueChange = { mobileNumber = it; formError = null },
                                    label = { Text("Indian Mobile Number (10 digits) *") },
                                    leadingIcon = { Text("+91 ", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboard_phone_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it; formError = null },
                                        label = { Text("Password *") },
                                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                Icon(if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null)
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboard_password_input")
                                    )

                                    OutlinedTextField(
                                        value = confirmPassword,
                                        onValueChange = { confirmPassword = it; formError = null },
                                        label = { Text("Confirm *") },
                                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboard_confirm_password_input")
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = address,
                                    onValueChange = { address = it; formError = null },
                                    label = { Text("Gym Street Address *") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = city,
                                        onValueChange = { city = it },
                                        label = { Text("City *") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )

                                    OutlinedTextField(
                                        value = state,
                                        onValueChange = { state = it },
                                        label = { Text("State *") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )

                                    OutlinedTextField(
                                        value = pinCode,
                                        onValueChange = { pinCode = it },
                                        label = { Text("PIN Code *") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = acceptTerms,
                                        onCheckedChange = { acceptTerms = it; formError = null },
                                        modifier = Modifier.testTag("accept_terms_checkbox")
                                    )
                                    Text(
                                        text = "I accept the Infotech Gym ERP SaaS Terms of Service & Privacy Policy.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                formError?.let { err ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        val regResult = viewModel.registerGymOwnerOnboarding(
                                            ownerFullName = ownerName,
                                            gymName = gymName,
                                            businessEmail = businessEmail,
                                            mobileNumber = mobileNumber,
                                            password = password,
                                            confirmPassword = confirmPassword,
                                            address = address,
                                            city = city,
                                            state = state,
                                            pinCode = pinCode,
                                            branchCount = branchCount,
                                            acceptTerms = acceptTerms
                                        )

                                        if (regResult.isSuccess) {
                                            currentStep = 1 // Move to OTP
                                        } else {
                                            formError = regResult.exceptionOrNull()?.message ?: "Registration failed"
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("submit_registration_btn")
                                ) {
                                    Text("Create Gym Owner Account")
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.Default.ArrowForward, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // STEP 1: OTP Credentials Verification
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MarkEmailRead,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "Verify Your Credentials",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = "A 6-digit verification code has been dispatched to $businessEmail and +91 $mobileNumber.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "Verification Code: 849201",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                OutlinedTextField(
                                    value = otpCode,
                                    onValueChange = { if (it.length <= 6) otpCode = it },
                                    label = { Text("Enter 6-Digit OTP") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
                                    modifier = Modifier
                                        .width(220.dp)
                                        .testTag("otp_code_input")
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = {
                                        val res = viewModel.verifyOwnerOtp(otpCode)
                                        if (res.first) {
                                            currentStep = 2 // Move to Business Profile
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("verify_otp_btn")
                                ) {
                                    Icon(Icons.Default.Verified, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Verify & Continue")
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // STEP 2: Business Profile & GSTIN
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Business Profile & Taxation",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Set your business hours and tax information for automated GST invoices.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = gstin,
                                    onValueChange = { gstin = it.uppercase() },
                                    label = { Text("GSTIN Tax ID (Optional, 15 characters)") },
                                    placeholder = { Text("27AAAAA0000A1Z5") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboard_gstin_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = operatingHours,
                                    onValueChange = { operatingHours = it },
                                    label = { Text("Facility Operating Hours") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { currentStep = 3 },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Skip for Now")
                                    }

                                    Button(
                                        onClick = {
                                            val res = viewModel.updateOnboardingBusinessProfile(
                                                businessAddress = address,
                                                city = city,
                                                state = state,
                                                pinCode = pinCode,
                                                gstin = gstin,
                                                operatingHours = operatingHours
                                            )
                                            if (res.first) {
                                                currentStep = 3 // Move to branch setup
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("save_business_profile_btn")
                                    ) {
                                        Text("Save & Next")
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // STEP 3: Branch Configuration
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Branch Configuration",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Set up your initial gym branch center.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = branchName,
                                    onValueChange = { branchName = it },
                                    label = { Text("Primary Branch Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboard_branch_name_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = branchAddress,
                                    onValueChange = { branchAddress = it },
                                    label = { Text("Branch Address") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = branchPhone,
                                    onValueChange = { branchPhone = it },
                                    label = { Text("Branch Phone") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = {
                                        val res = viewModel.updateOnboardingBranch(
                                            branchName = branchName,
                                            address = branchAddress,
                                            phone = branchPhone,
                                            operatingHours = operatingHours
                                        )
                                        if (res.first) {
                                            currentStep = 4 // Move to gym operations setup
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_branch_btn")
                                ) {
                                    Text("Configure Operations")
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.Default.ArrowForward, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                4 -> {
                    // STEP 4: Gym Operations Setup (Plans & Trainers)
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Membership Plans & Staff Setup",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Configure your starter membership tier and head fitness coach.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = primaryPlanName,
                                        onValueChange = { primaryPlanName = it },
                                        label = { Text("Intro Plan Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.5f)
                                    )

                                    OutlinedTextField(
                                        value = primaryPlanPrice,
                                        onValueChange = { primaryPlanPrice = it },
                                        label = { Text("Fee (₹)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = trainerName,
                                    onValueChange = { trainerName = it },
                                    label = { Text("Head Trainer / Coach Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = trainerSpec,
                                    onValueChange = { trainerSpec = it },
                                    label = { Text("Specialization") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = {
                                        val priceVal = primaryPlanPrice.toDoubleOrNull() ?: 2499.0
                                        viewModel.updateOnboardingGymConfig(
                                            primaryPlanName = primaryPlanName,
                                            primaryPlanPrice = priceVal,
                                            trainerName = trainerName,
                                            trainerSpecialization = trainerSpec
                                        )
                                        currentStep = 5 // Move to SaaS Plan selection
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_operations_btn")
                                ) {
                                    Text("Proceed to SaaS Subscription")
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.Default.ArrowForward, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                5 -> {
                    // STEP 5: SaaS Subscription Plan Selection & Checkout
                    item {
                        // Billing Interval Switcher
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                FilterChip(
                                    selected = billingInterval == "Monthly",
                                    onClick = { billingInterval = "Monthly" },
                                    label = { Text("Monthly Billing") }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                FilterChip(
                                    selected = billingInterval == "Yearly",
                                    onClick = { billingInterval = "Yearly" },
                                    label = { Text("Annual (Save 17%)") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Discount, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                        }
                    }

                    // Plan Cards
                    items(saasPlans.size) { idx ->
                        val plan = saasPlans[idx]
                        val isSelected = plan.id == selectedPlanId
                        val price = if (billingInterval == "Yearly") plan.priceYearly else plan.priceMonthly
                        val intervalText = if (billingInterval == "Yearly") "per year" else "per month"

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            ),
                            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else CardDefaults.outlinedCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPlanId = plan.id }
                                .testTag("plan_card_${plan.id}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = plan.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Up to ${plan.maxMembers} members • ${plan.maxBranches} branch${if (plan.maxBranches > 1) "es" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "₹${price.toInt()}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = intervalText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider()
                                Spacer(modifier = Modifier.height(8.dp))

                                plan.features.take(4).forEach { feat ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Emerald500,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = feat, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    // Price Breakdown & Terms Transparency Card
                    item {
                        val basePrice = if (billingInterval == "Yearly") selectedPlan.priceYearly else selectedPlan.priceMonthly
                        val gst = basePrice * 0.18
                        val total = basePrice + gst

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Order Summary & Terms",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Plan Base Price (${selectedPlan.name}):", style = MaterialTheme.typography.bodySmall)
                                    Text("₹${String.format("%.2f", basePrice)}", style = MaterialTheme.typography.bodySmall)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("GST (18% Input Tax Credit):", style = MaterialTheme.typography.bodySmall)
                                    Text("₹${String.format("%.2f", gst)}", style = MaterialTheme.typography.bodySmall)
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Total Amount Payable:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text("₹${String.format("%.2f", total)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "• Recurring interval: $billingInterval automatically renews via Razorpay.\n• Cancellation: Cancel anytime; paid access remains active through billing period.\n• Includes ${selectedPlan.trialDays}-day free trial if selected below.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    // Checkout Actions
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Option A: Start 14-Day Free Trial
                            OutlinedButton(
                                onClick = {
                                    val res = viewModel.activateTrialSubscription(selectedPlan.id)
                                    if (res.first) {
                                        currentStep = 6
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("start_free_trial_btn")
                            ) {
                                Icon(Icons.Default.Celebration, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start ${selectedPlan.trialDays}-Day Free Trial (No Card Required)")
                            }

                            // Option B: Subscribe via Razorpay
                            Button(
                                onClick = {
                                    val orderRes = viewModel.createSaasSubscriptionOrder(selectedPlan.id, billingInterval)
                                    if (orderRes.isSuccess) {
                                        activeOrder = orderRes.getOrThrow()
                                        isCheckingOut = true
                                    } else {
                                        Toast.makeText(context, "Order creation failed", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pay_razorpay_btn")
                            ) {
                                Icon(Icons.Default.Payment, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Subscribe via Razorpay Subscriptions")
                            }
                        }
                    }
                }

                6 -> {
                    // STEP 6: Activation Success
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(2.dp, Emerald500),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(70.dp)
                                        .clip(CircleShape)
                                        .background(Emerald500.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Emerald500,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "Onboarding Complete!",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = "Your gym '${currentOrg?.name}' is now fully activated on the ${currentOrg?.planName} SaaS Plan.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Subscription Ref: ${currentOrg?.subscription?.transactionRef ?: "TXN-VERIFIED"}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text("Status: ${currentOrg?.subscription?.status?.displayName ?: "Active"}", style = MaterialTheme.typography.bodySmall, color = Emerald500)
                                        Text("Next Billing Date: ${currentOrg?.subscription?.nextBillingDate ?: "Next Month"}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = {
                                        viewModel.navigateTo(GymNavDestination.DASHBOARD)
                                        onOnboardingCompleted()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("launch_dashboard_btn")
                                ) {
                                    Icon(Icons.Default.Dashboard, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Launch Gym ERP Dashboard")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Razorpay Secure Simulation Checkout Modal
    if (isCheckingOut && activeOrder != null) {
        val order = activeOrder!!
        AlertDialog(
            onDismissRequest = { isCheckingOut = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Razorpay Secure Checkout", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text("Merchant: Infotech Gym ERP SaaS Platform", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("Order ID: ${order.orderId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Subscription: ${order.planName} (${order.billingInterval})", style = MaterialTheme.typography.bodySmall)
                    Text("Total: ₹${String.format("%.2f", order.totalAmount)} (incl. 18% GST)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Select Payment Method:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = true, onClick = {})
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("UPI AutoPay / e-Mandate (Recommended)")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val paymentId = "pay_rzp_" + (100000 + (System.currentTimeMillis() % 900000))
                        // Generate authentic HMAC-SHA256 signature for server verification
                        val signature = viewModel.repository.razorpayGateway.calculateHmacSha256(
                            "${order.orderId}|$paymentId",
                            "infotech_secret_key_8492"
                        )

                        val verifyResult = viewModel.verifyAndActivateSubscription(order, paymentId, signature)
                        isCheckingOut = false
                        if (verifyResult.first) {
                            currentStep = 6 // Move to complete!
                        } else {
                            Toast.makeText(context, verifyResult.second, Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.testTag("confirm_razorpay_payment_btn")
                ) {
                    Text("Authorize & Pay ₹${order.totalAmount.toInt()}")
                }
            },
            dismissButton = {
                TextButton(onClick = { isCheckingOut = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
