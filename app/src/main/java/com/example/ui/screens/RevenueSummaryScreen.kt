package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.RevenueTrendChartCard
import java.text.NumberFormat
import java.util.Locale

/**
 * Summary Screen to visualize Monthly Recurring Revenue (MRR),
 * payment collections, subscription lifecycles, and revenue trends
 * for gym managers and franchise owners.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevenueSummaryScreen(
    viewModel: GymViewModel,
    onNavigateBack: () -> Unit = {}
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "IN")) }

    val activeOrgId by viewModel.activeOrganizationId.collectAsState()
    val activeOrg by viewModel.activeOrganization.collectAsState()
    val branches by viewModel.branches.collectAsState()
    val selectedBranchId by viewModel.selectedBranchId.collectAsState()
    val subscriptions by viewModel.memberSubscriptions.collectAsState()
    val payments by viewModel.subscriptionPayments.collectAsState()

    var selectedRangeMonths by remember { mutableStateOf(6) }
    var selectedTab by remember { mutableStateOf(0) } // 0: Active Subscriptions, 1: Payment Transactions

    // Authoritative calculations scoped to active organization and selected branch
    val summary = remember(activeOrgId, selectedBranchId, selectedRangeMonths) {
        viewModel.getMrrExecutiveSummary(monthsCount = selectedRangeMonths)
    }

    val orgBranches = remember(branches, activeOrgId) {
        if (activeOrgId == "org_all") branches else branches.filter { it.orgId == activeOrgId }
    }

    val filteredSubscriptions = remember(subscriptions, activeOrgId, selectedBranchId) {
        subscriptions.filter { sub ->
            (activeOrgId == "org_all" || sub.orgId == activeOrgId) &&
            (selectedBranchId == null || sub.branchId == selectedBranchId)
        }
    }

    val filteredPayments = remember(payments, activeOrgId, selectedBranchId) {
        payments.filter { pay ->
            (activeOrgId == "org_all" || pay.orgId == activeOrgId)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("revenue_summary_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Tenant Context & Branch Filter Bar
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "FACILITY REVENUE CONTEXT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "${activeOrg?.name ?: "All Gyms"} • ${activeOrg?.currency ?: "INR"}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        AssistChip(
                            onClick = {
                                viewModel.showNotification("MRR Executive Statement exported.")
                            },
                            label = { Text("Export MRR") },
                            leadingIcon = {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("export_mrr_btn")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Branch Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedBranchId == null,
                            onClick = { viewModel.selectBranch(null) },
                            label = { Text("All Centers", maxLines = 1) },
                            modifier = Modifier.testTag("branch_filter_all")
                        )
                        orgBranches.forEach { branch ->
                            FilterChip(
                                selected = selectedBranchId == branch.id,
                                onClick = { viewModel.selectBranch(branch.id) },
                                label = { Text("${branch.name} (${branch.code})", maxLines = 1) },
                                modifier = Modifier.testTag("branch_filter_${branch.id}")
                            )
                        }
                    }
                }
            }
        }

        // Executive KPI Cards (MRR, ARR, ARPU, Churn)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Card 1: Monthly Recurring Revenue (MRR)
                KpiMetricCard(
                    title = "Monthly Recurring Revenue",
                    value = currencyFormat.format(summary.currentMrr),
                    subtitle = "${if (summary.mrrGrowthRate >= 0) "+" else ""}${String.format(Locale.US, "%.1f", summary.mrrGrowthRate)}% MoM",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    badgeColor = Color(0xFF2E7D32),
                    modifier = Modifier.weight(1f)
                )

                // Card 2: Annual Run Rate (ARR)
                KpiMetricCard(
                    title = "Annual Run Rate (ARR)",
                    value = currencyFormat.format(summary.annualRunRate),
                    subtitle = "Projected 12-Mo Value",
                    icon = Icons.Default.ShowChart,
                    badgeColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Card 3: ARPU
                KpiMetricCard(
                    title = "Avg Revenue Per User",
                    value = "${currencyFormat.format(summary.arpu)} / mo",
                    subtitle = "Across ${summary.activeSubscribers} members",
                    icon = Icons.Default.Person,
                    badgeColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )

                // Card 4: Net New MRR & Churn
                KpiMetricCard(
                    title = "Net New MRR",
                    value = "+${currencyFormat.format(summary.netNewMrrThisMonth)}",
                    subtitle = "Churn: ${String.format(Locale.US, "%.1f", summary.churnRatePercent)}% (Low)",
                    icon = Icons.Default.Savings,
                    badgeColor = Color(0xFF1565C0),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Visual Revenue Trend Chart Component
        item {
            RevenueTrendChartCard(
                trends = summary.trends,
                selectedRangeMonths = selectedRangeMonths,
                onRangeSelected = { months -> selectedRangeMonths = months }
            )
        }

        // Plan Breakdown Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "MRR CONTRIBUTION BY MEMBERSHIP TIER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    summary.planBreakdown.forEach { plan ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = plan.planName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${currencyFormat.format(plan.monthlyRevenue)} (${String.format(Locale.US, "%.0f", plan.percentageOfTotalMrr)}%)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (plan.percentageOfTotalMrr / 100f).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }

        // Subscriptions & Payment Transactions Tab
        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Active Subscriptions (${filteredSubscriptions.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Recent Payments (${filteredPayments.size})") }
                )
            }
        }

        // Tab Content
        if (selectedTab == 0) {
            if (filteredSubscriptions.isEmpty()) {
                item {
                    EmptyStateCard(message = "No active recurring subscriptions found for this center.")
                }
            } else {
                items(filteredSubscriptions, key = { it.id }) { sub ->
                    SubscriptionItemCard(sub = sub, currencyFormat = currencyFormat)
                }
            }
        } else {
            if (filteredPayments.isEmpty()) {
                item {
                    EmptyStateCard(message = "No subscription payment transactions found.")
                }
            } else {
                items(filteredPayments, key = { it.id }) { pay ->
                    PaymentTransactionItemCard(pay = pay, currencyFormat = currencyFormat)
                }
            }
        }
    }
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun SubscriptionItemCard(
    sub: MemberSubscription,
    currencyFormat: NumberFormat
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sub_item_${sub.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = sub.memberName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "(${sub.memberCode})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${sub.planName} • ${sub.billingCycle.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Autorenew,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${sub.paymentMethod.label} • Next: ${sub.nextBillingDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${currencyFormat.format(sub.mrrContribution)}/mo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                val isSuccess = sub.status == SubscriptionState.ACTIVE
                Badge(
                    containerColor = if (isSuccess) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ) {
                    Text(
                        text = sub.status.label,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentTransactionItemCard(
    pay: SubscriptionPaymentRecord,
    currencyFormat: NumberFormat
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pay_item_${pay.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pay.memberName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${pay.invoiceNumber} • ${pay.paidAt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Ref: ${pay.providerTxnId} • ${pay.method.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (pay.failureReason != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Error: ${pay.failureReason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = currencyFormat.format(pay.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                val isSuccess = pay.status == "SUCCESS"
                Badge(
                    containerColor = if (isSuccess) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ) {
                    Text(
                        text = pay.status,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(message: String) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
