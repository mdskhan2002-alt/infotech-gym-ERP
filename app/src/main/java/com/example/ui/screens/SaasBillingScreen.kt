package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.data.SaasSubscriptionPlan
import com.example.data.SubscriptionStatus
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Rose500
import com.example.ui.theme.Teal600

@Composable
fun SaasBillingScreen(viewModel: GymViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val orgs by viewModel.organizations.collectAsState()
    val plans by viewModel.saasPlans.collectAsState()
    val auditLogs by viewModel.subscriptionAuditLogs.collectAsState()

    val currentOrg = orgs.find { it.id == currentUser.orgId }
    val currentSub = currentOrg?.subscription
    val activePlan = plans.find { it.id == (currentOrg?.planId ?: "saas_pro") } ?: plans.first()

    var showUpgradeDialog by remember { mutableStateOf<SaasSubscriptionPlan?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("saas_billing_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Current SaaS Subscription Card
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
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
                                text = "CURRENT SAAS SUBSCRIPTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "${currentOrg?.name ?: "Gym Organization"}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when (currentSub?.status) {
                                SubscriptionStatus.ACTIVE -> Emerald500.copy(alpha = 0.2f)
                                SubscriptionStatus.EXPIRED -> Rose500.copy(alpha = 0.2f)
                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            }
                        ) {
                            Text(
                                text = currentSub?.status?.displayName ?: "Active",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                color = when (currentSub?.status) {
                                    SubscriptionStatus.ACTIVE -> Emerald500
                                    SubscriptionStatus.EXPIRED -> Rose500
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Plan: ${activePlan.name} Tier (₹${activePlan.priceMonthly.toInt()} / month)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Next Auto-Debit: ${currentSub?.nextBillingDate ?: "2026-11-01"} • Provider: ${currentSub?.paymentProvider ?: "Razorpay AutoPay"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Reference: ${currentSub?.transactionRef ?: "TXN-VERIFIED-7718"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(8.dp))

                    // Quota usage indicators
                    val members = viewModel.members.collectAsState().value.count { it.orgId == currentUser.orgId }
                    Text(
                        text = "Member Quota: $members / ${activePlan.maxMembers} enrolled",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    LinearProgressIndicator(
                        progress = { (members.toFloat() / activePlan.maxMembers.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Teal600
                    )
                }
            }
        }

        // Available Subscription Plans
        item {
            Text(
                text = "AVAILABLE TIERS & UPGRADES",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp
            )
        }

        items(plans, key = { it.id }) { plan ->
            val isCurrent = plan.id == currentOrg?.planId
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isCurrent) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(1.dp),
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
                                text = "Up to ${plan.maxMembers} Members • ${plan.maxBranches} Branches • ${plan.maxStaff} Staff",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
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
                                text = "₹${plan.priceYearly.toInt()}/yr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    plan.features.forEach { feat ->
                        Text(
                            text = "• $feat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (isCurrent) {
                            OutlinedButton(
                                onClick = { viewModel.changeSaaSSubscription(plan.id) },
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Current Plan", style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            Button(
                                onClick = { showUpgradeDialog = plan },
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Switch to ${plan.name}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Audit Logs & Billing History
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "SUBSCRIPTION AUDIT & BILLING TRAIL",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp
            )
        }

        items(auditLogs.filter { it.orgId == currentUser.orgId || currentUser.role == com.example.data.UserRole.SUPER_ADMIN }, key = { it.id }) { log ->
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(log.action, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(log.timestamp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    }
                    Text(log.details, style = MaterialTheme.typography.bodySmall, fontSize = 12.sp)
                    Text("By: ${log.performedBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
            }
        }
    }

    // Checkout / Switch Dialog
    showUpgradeDialog?.let { targetPlan ->
        AlertDialog(
            onDismissRequest = { showUpgradeDialog = null },
            title = { Text("Confirm Subscription Checkout") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Switch to ${targetPlan.name} Plan")
                    Text("Authoritative Price: ₹${targetPlan.priceMonthly.toInt()} + 18% GST = ₹${(targetPlan.priceMonthly * 1.18).toInt()} / month", fontWeight = FontWeight.Bold)
                    Text("Member Quota: Up to ${targetPlan.maxMembers} members")
                    Text("Branches Allowed: ${targetPlan.maxBranches}")
                    Text("Gateway: Razorpay Recurring UPI AutoPay / Card Mandate")
                    Text("Cancellation Terms: Cancel anytime. Active access continues until end of billing cycle.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.changeSaaSSubscription(targetPlan.id)
                        showUpgradeDialog = null
                    }
                ) {
                    Text("Authorize & Activate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpgradeDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
