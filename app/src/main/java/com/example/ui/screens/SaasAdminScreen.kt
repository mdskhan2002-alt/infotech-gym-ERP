package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Organization
import com.example.data.SaasSubscriptionPlan
import com.example.data.SubscriptionStatus
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Purple500
import com.example.ui.theme.Rose500

@Composable
fun SaasAdminScreen(viewModel: GymViewModel) {
    val orgs by viewModel.organizations.collectAsState()
    val plans by viewModel.saasPlans.collectAsState()
    val saasInvoices by viewModel.saasInvoices.collectAsState()
    val saasPayments by viewModel.saasPayments.collectAsState()
    val saasWebhooks by viewModel.saasWebhooks.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    // Dialog state for editing plan pricing
    var editingPlan by remember { mutableStateOf<SaasSubscriptionPlan?>(null) }
    var editMonthlyPrice by remember { mutableStateOf("") }
    var editYearlyPrice by remember { mutableStateOf("") }
    var editMemberLimit by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
            .testTag("saas_admin_screen")
    ) {
        // Super Admin Header Banner
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Purple500.copy(alpha = 0.15f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Purple500)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Infotech SaaS Platform Command",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Purple500
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Platform administration: manage gym organizations, verified subscriptions, plan pricing, and MRR metrics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Navigation Tabs
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Gyms (${orgs.size})", maxLines = 1) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("SaaS Metrics", maxLines = 1) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Plans (${plans.size})", maxLines = 1) }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Billing & Invoices", maxLines = 1) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> {
                // Tab 0: Registered Gyms & Onboarding Progress
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search gyms by name, email, or city...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_search_gyms_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Status Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == "ALL",
                        onClick = { statusFilter = "ALL" },
                        label = { Text("All (${orgs.size})") }
                    )
                    FilterChip(
                        selected = statusFilter == "ACTIVE",
                        onClick = { statusFilter = "ACTIVE" },
                        label = { Text("Active") }
                    )
                    FilterChip(
                        selected = statusFilter == "TRIAL",
                        onClick = { statusFilter = "TRIAL" },
                        label = { Text("Trial") }
                    )
                    FilterChip(
                        selected = statusFilter == "INCOMPLETE",
                        onClick = { statusFilter = "INCOMPLETE" },
                        label = { Text("Incomplete") }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val filteredOrgs = orgs.filter { org ->
                    val matchesQuery = org.name.contains(searchQuery, ignoreCase = true) ||
                            org.email.contains(searchQuery, ignoreCase = true) ||
                            org.city.contains(searchQuery, ignoreCase = true)

                    val matchesStatus = when (statusFilter) {
                        "ACTIVE" -> org.subscription?.status == SubscriptionStatus.ACTIVE
                        "TRIAL" -> org.subscription?.status == SubscriptionStatus.TRIAL
                        "INCOMPLETE" -> org.onboardingStatus == "ONBOARDING_INCOMPLETE"
                        else -> true
                    }
                    matchesQuery && matchesStatus
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredOrgs, key = { it.id }) { org ->
                        AdminOrgCardItem(
                            org = org,
                            onSuspend = { viewModel.suspendTenant(org.id, "Violation of platform policies") },
                            onReactivate = { viewModel.reactivateTenant(org.id) },
                            onApprove = { viewModel.approveTenant(org.id) }
                        )
                    }
                }
            }

            1 -> {
                // Tab 1: Platform SaaS Metrics
                val activePaidCount = orgs.count { it.subscription?.status == SubscriptionStatus.ACTIVE }
                val trialCount = orgs.count { it.subscription?.status == SubscriptionStatus.TRIAL }
                val mrr = orgs.filter { it.subscription?.status == SubscriptionStatus.ACTIVE }
                    .sumOf { it.subscription?.amountPaid ?: 0.0 }
                val arr = mrr * 12.0

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "MONTHLY RECURRING REVENUE (MRR)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "₹${String.format("%,.0f", mrr)}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Projected ARR: ₹${String.format("%,.0f", arr)} across $activePaidCount active paid gym tenants",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Active Paid Gyms", style = MaterialTheme.typography.labelSmall)
                                    Text("$activePaidCount", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Emerald500)
                                }
                            }

                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Active Free Trials", style = MaterialTheme.typography.labelSmall)
                                    Text("$trialCount", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Payment Gateway Health", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                val (isConfigured, desc) = viewModel.repository.razorpayGateway.getGatewayConfigurationStatus()
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = if (isConfigured) Emerald500 else Rose500)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("• Webhooks Processed: ${saasWebhooks.size} events logged", style = MaterialTheme.typography.bodySmall)
                                Text("• Invoices Dispatched: ${saasInvoices.size} GST invoices generated", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            2 -> {
                // Tab 2: SaaS Pricing Tiers & Config
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(plans, key = { it.id }) { plan ->
                        AdminPlanCardItem(
                            plan = plan,
                            onEdit = {
                                editingPlan = plan
                                editMonthlyPrice = plan.priceMonthly.toInt().toString()
                                editYearlyPrice = plan.priceYearly.toInt().toString()
                                editMemberLimit = plan.maxMembers.toString()
                            }
                        )
                    }
                }
            }

            3 -> {
                // Tab 3: Verified Billing Transactions & Invoices
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text(
                            text = "VERIFIED RAZORPAY INVOICES",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (saasInvoices.isEmpty()) {
                        item {
                            Text("No SaaS invoices generated yet.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(saasInvoices, key = { it.id }) { inv ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = CardDefaults.outlinedCardBorder(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(inv.invoiceNumber, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        Text("₹${String.format("%.2f", inv.totalAmount)}", fontWeight = FontWeight.Bold, color = Emerald500)
                                    }
                                    Text("Gym: ${inv.gymName} • Plan: ${inv.planName}", style = MaterialTheme.typography.bodySmall)
                                    Text("Issued: ${inv.issuedAt} • Tax: ₹${String.format("%.2f", inv.taxAmount)} (18% GST)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "WEBHOOK AUDIT TRAIL (IDEMPOTENT LOG)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    items(saasWebhooks, key = { it.id }) { wh ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(wh.eventType, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    Text(wh.processingStatus, color = Emerald500, style = MaterialTheme.typography.labelSmall)
                                }
                                Text("Event ID: ${wh.eventId} • ${wh.receivedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(wh.payloadSummary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    // Plan Price Edit Dialog
    editingPlan?.let { plan ->
        AlertDialog(
            onDismissRequest = { editingPlan = null },
            title = { Text("Edit ${plan.name} Pricing & Quotas") },
            text = {
                Column {
                    OutlinedTextField(
                        value = editMonthlyPrice,
                        onValueChange = { editMonthlyPrice = it },
                        label = { Text("Monthly Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editYearlyPrice,
                        onValueChange = { editYearlyPrice = it },
                        label = { Text("Yearly Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editMemberLimit,
                        onValueChange = { editMemberLimit = it },
                        label = { Text("Member Quota Limit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val mPrice = editMonthlyPrice.toDoubleOrNull() ?: plan.priceMonthly
                        val yPrice = editYearlyPrice.toDoubleOrNull() ?: plan.priceYearly
                        val mLimit = editMemberLimit.toIntOrNull() ?: plan.maxMembers

                        viewModel.updatePlatformPlanPrice(plan.id, mPrice, yPrice, mLimit)
                        editingPlan = null
                    }
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPlan = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AdminOrgCardItem(
    org: Organization,
    onSuspend: () -> Unit,
    onReactivate: () -> Unit,
    onApprove: () -> Unit
) {
    val subStatus = org.subscription?.status ?: SubscriptionStatus.ONBOARDING_INCOMPLETE
    val isSuspended = subStatus == SubscriptionStatus.SUSPENDED

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = org.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${org.city}, ${org.state} • ${org.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (subStatus) {
                        SubscriptionStatus.ACTIVE -> Emerald500.copy(alpha = 0.15f)
                        SubscriptionStatus.TRIAL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        SubscriptionStatus.SUSPENDED, SubscriptionStatus.EXPIRED -> Rose500.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = subStatus.displayName,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (subStatus) {
                            SubscriptionStatus.ACTIVE -> Emerald500
                            SubscriptionStatus.TRIAL -> MaterialTheme.colorScheme.primary
                            SubscriptionStatus.SUSPENDED, SubscriptionStatus.EXPIRED -> Rose500
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Plan: ${org.planName} • Members: ${org.activeMembers} / ${org.maxMembers} enrolled",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )

            if (org.onboardingStatus == "ONBOARDING_INCOMPLETE") {
                Text(
                    text = "Onboarding: Step ${org.currentOnboardingStep} of 6 (Incomplete)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "Next Billing: ${org.subscription?.nextBillingDate ?: "N/A"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Admin Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (org.manualApprovalStatus == "PENDING_APPROVAL") {
                    FilledTonalButton(
                        onClick = onApprove,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Approve Gym")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                if (isSuspended) {
                    Button(
                        onClick = onReactivate,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Reactivate")
                    }
                } else {
                    OutlinedButton(
                        onClick = onSuspend,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose500),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Suspend")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPlanCardItem(
    plan: SaasSubscriptionPlan,
    onEdit: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                        text = "Max: ${plan.maxMembers} members • ${plan.maxBranches} branches • ${plan.trialDays} trial days",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${plan.priceMonthly.toInt()} /mo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "₹${plan.priceYearly.toInt()} /yr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AI Quota: ${plan.aiMonthlyQuota} queries/mo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Pricing")
                }
            }
        }
    }
}
