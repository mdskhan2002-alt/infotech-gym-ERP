package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import com.example.ui.components.RechartsMembershipTrendsCard
import com.example.ui.components.RechartsMrrTrendsDashboardCard
import com.example.ui.theme.*

@Composable
fun DashboardScreen(
    viewModel: GymViewModel,
    onNavigate: (GymNavDestination) -> Unit
) {
    val members by viewModel.members.collectAsState()
    val attendance by viewModel.attendance.collectAsState()
    val invoices by viewModel.invoices.collectAsState()
    val branches by viewModel.branches.collectAsState()
    val selectedBranchId by viewModel.selectedBranchId.collectAsState()
    val activeOrgId by viewModel.activeOrganizationId.collectAsState()
    val activeOrg by viewModel.activeOrganization.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    // Multi-tenant scoping: filter records by active organization first
    val isSuperAdminGlobal = currentUser.role == UserRole.SUPER_ADMIN && activeOrgId == "org_all"
    val orgBranches = if (isSuperAdminGlobal) branches else branches.filter { it.orgId == activeOrgId }
    val orgMembers = if (isSuperAdminGlobal) members else members.filter { it.orgId == activeOrgId }
    val orgInvoices = if (isSuperAdminGlobal) invoices else invoices.filter { it.orgId == activeOrgId }
    val orgAttendance = if (isSuperAdminGlobal) attendance else attendance.filter { it.orgId == activeOrgId }

    // Authoritative calculations scoped to branch within active organization
    val filteredMembers = if (selectedBranchId == null) orgMembers else orgMembers.filter { it.branchId == selectedBranchId }
    val filteredInvoices = if (selectedBranchId == null) orgInvoices else orgInvoices.filter { it.branchId == selectedBranchId }
    val filteredAttendance = if (selectedBranchId == null) orgAttendance else orgAttendance.filter { it.branchId == selectedBranchId }

    val totalRevenue = filteredInvoices.filter { it.status == "Paid" || it.status == "Partial" }.sumOf { it.paidAmount }
    val pendingDues = filteredMembers.sumOf { it.balanceDue }
    val activeMembers = filteredMembers.count { it.effectiveStatus == MembershipStatus.ACTIVE }
    val expiredMembers = filteredMembers.count { it.effectiveStatus == MembershipStatus.EXPIRED }
    val frozenMembers = filteredMembers.count { it.effectiveStatus == MembershipStatus.FROZEN }

    val memberSubscriptions by viewModel.memberSubscriptions.collectAsState()
    val subscriptionPayments by viewModel.subscriptionPayments.collectAsState()

    var quickCheckInQuery by remember { mutableStateOf("") }
    var trendRangeMonths by remember { mutableStateOf(6) }
    var activeChartTab by remember { mutableStateOf(0) } // 0: Financial MRR Trends, 1: Membership & Churn Trends

    val membershipTrends = remember(selectedBranchId, members, trendRangeMonths) {
        viewModel.getMonthlyMembershipTrends(selectedBranchId, trendRangeMonths)
    }

    val mrrSummary = remember(selectedBranchId, activeOrgId, trendRangeMonths, memberSubscriptions, subscriptionPayments, members) {
        viewModel.getMrrExecutiveSummary(trendRangeMonths)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick Action & Branch Filter Bar
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "BRANCH CONTEXT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (selectedBranchId == null) "${activeOrg?.name ?: "All Gyms"} • All Centers" else orgBranches.find { it.id == selectedBranchId }?.name ?: "All Branches",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Horizontally scrollable chips preventing word clipping on small screens
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedBranchId == null,
                            onClick = { viewModel.selectBranch(null) },
                            label = { Text("All Centers", maxLines = 1) }
                        )
                        orgBranches.forEach { branch ->
                            FilterChip(
                                selected = selectedBranchId == branch.id,
                                onClick = { viewModel.selectBranch(branch.id) },
                                label = { Text("${branch.name} (${branch.code})", maxLines = 1) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(10.dp))

                    // Front desk Rapid Check-In
                    Text(
                        text = "Instant Check-In Desk",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickCheckInQuery,
                            onValueChange = { quickCheckInQuery = it },
                            placeholder = { Text("Code / Phone / ID", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_checkin_input"),
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                        )
                        Button(
                            onClick = {
                                if (quickCheckInQuery.isNotBlank()) {
                                    viewModel.quickCheckIn(quickCheckInQuery)
                                    quickCheckInQuery = ""
                                }
                            },
                            modifier = Modifier.testTag("quick_checkin_btn"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text("Verify", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Metrics Grid (Row 1)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    title = "Active Members",
                    value = activeMembers.toString(),
                    subtitle = "$expiredMembers Expired | $frozenMembers Frozen",
                    icon = Icons.Default.Groups,
                    color = Emerald500,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GymNavDestination.MEMBERS) }
                )
                MetricStatCard(
                    title = "Today's Check-Ins",
                    value = filteredAttendance.size.toString(),
                    subtitle = "Real-time turnstile sync",
                    icon = Icons.Default.HowToReg,
                    color = Blue500,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GymNavDestination.ATTENDANCE) }
                )
            }
        }

        // Metrics Grid (Row 2)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    title = "Collected Revenue",
                    value = "₹" + String.format("%.0f", totalRevenue),
                    subtitle = "MRR & Trends →",
                    icon = Icons.Default.CurrencyRupee,
                    color = Teal600,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GymNavDestination.REVENUE) }
                )
                MetricStatCard(
                    title = "Pending Dues",
                    value = "₹" + String.format("%.0f", pendingDues),
                    subtitle = "Auto WhatsApp active",
                    icon = Icons.Default.PendingActions,
                    color = Rose500,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GymNavDestination.BILLING) }
                )
            }
        }

        // Data Visualization: Recharts MRR & Membership Trends
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TabRow(
                    selectedTabIndex = activeChartTab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = activeChartTab == 0,
                        onClick = { activeChartTab = 0 },
                        text = { Text("MRR Revenue Trends (Recharts)", maxLines = 1) },
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("tab_dashboard_mrr_trends")
                    )
                    Tab(
                        selected = activeChartTab == 1,
                        onClick = { activeChartTab = 1 },
                        text = { Text("Member Flow & Churn", maxLines = 1) },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("tab_dashboard_member_trends")
                    )
                }

                if (activeChartTab == 0) {
                    RechartsMrrTrendsDashboardCard(
                        summary = mrrSummary,
                        selectedRangeMonths = trendRangeMonths,
                        onRangeSelected = { trendRangeMonths = it },
                        onNavigateToRevenue = { onNavigate(GymNavDestination.REVENUE) }
                    )
                } else {
                    RechartsMembershipTrendsCard(
                        trends = membershipTrends,
                        selectedRangeMonths = trendRangeMonths,
                        onRangeSelected = { trendRangeMonths = it }
                    )
                }
            }
        }

        // Quick Navigation Launchpad
        item {
            Text(
                text = "OPERATIONAL MODULES",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModuleQuickButton(
                    label = "New Member",
                    icon = Icons.Default.PersonAdd,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GymNavDestination.MEMBER_ONBOARDING) }
                )
                ModuleQuickButton(
                    label = "Sales Pipeline",
                    icon = Icons.Default.TrendingUp,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GymNavDestination.CRM_LEADS) }
                )
                ModuleQuickButton(
                    label = "Book Class",
                    icon = Icons.Default.Event,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GymNavDestination.CLASSES) }
                )
                ModuleQuickButton(
                    label = "Expenses",
                    icon = Icons.Default.Receipt,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GymNavDestination.OPERATIONS) }
                )
            }
        }

        // Recent Activity Feed & Realtime Attendance
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Facility Check-Ins",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = { onNavigate(GymNavDestination.ATTENDANCE) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("View All", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (filteredAttendance.isEmpty()) {
                        Text(
                            text = "No check-ins yet today for selected branch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        filteredAttendance.take(4).forEachIndexed { index, item ->
                            if (index > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.memberName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.memberCode} • ${item.status}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.checkInTime,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetricStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ModuleQuickButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
