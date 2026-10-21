package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Lead
import com.example.data.LeadStage
import com.example.data.MembershipPlan
import com.example.ui.theme.*

/**
 * Screen to manage prospective members and sales CRM leads.
 * Supports status tracking for 'Follow-up', 'Converted', 'New', and other funnel stages,
 * with follow-up scheduling, direct conversion to active membership, and Room persistence.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrmLeadsScreen(viewModel: GymViewModel) {
    val context = LocalContext.current
    val leads by viewModel.leads.collectAsState()
    val activeOrgId by viewModel.activeOrganizationId.collectAsState()
    val activeOrg by viewModel.activeOrganization.collectAsState()
    val branches by viewModel.branches.collectAsState()
    val selectedBranchId by viewModel.selectedBranchId.collectAsState()
    val membershipPlans by viewModel.membershipPlans.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf("ALL") }

    var showAddLeadDialog by remember { mutableStateOf(false) }
    var leadToFollowUp by remember { mutableStateOf<Lead?>(null) }
    var leadToConvert by remember { mutableStateOf<Lead?>(null) }
    var selectedLeadDetail by remember { mutableStateOf<Lead?>(null) }

    // Scoped leads based on active organization and optional branch
    val scopedLeads = remember(leads, activeOrgId, selectedBranchId) {
        leads.filter { lead ->
            (activeOrgId == "org_all" || lead.orgId == activeOrgId) &&
            (selectedBranchId == null || lead.branchId == selectedBranchId)
        }
    }

    // Filtered by search query and status tab
    val displayedLeads = remember(scopedLeads, searchQuery, selectedStatusFilter) {
        scopedLeads.filter { lead ->
            val matchesSearch = searchQuery.isBlank() ||
                lead.fullName.contains(searchQuery, ignoreCase = true) ||
                lead.phone.contains(searchQuery, ignoreCase = true) ||
                lead.email.contains(searchQuery, ignoreCase = true) ||
                lead.source.contains(searchQuery, ignoreCase = true)

            val matchesStatus = when (selectedStatusFilter) {
                "ALL" -> true
                "FOLLOW_UP" -> lead.stage == LeadStage.FOLLOW_UP
                "CONVERTED" -> lead.stage == LeadStage.CONVERTED
                "TRIAL_BOOKED" -> lead.stage == LeadStage.TRIAL_BOOKED
                "NEW" -> lead.stage == LeadStage.NEW
                "CONTACTED" -> lead.stage == LeadStage.CONTACTED
                "LOST" -> lead.stage == LeadStage.LOST
                else -> true
            }
            matchesSearch && matchesStatus
        }
    }

    // Pipeline metrics
    val totalCount = scopedLeads.size
    val followUpCount = scopedLeads.count { it.stage == LeadStage.FOLLOW_UP }
    val convertedCount = scopedLeads.count { it.stage == LeadStage.CONVERTED }
    val trialCount = scopedLeads.count { it.stage == LeadStage.TRIAL_BOOKED }
    val conversionRate = if (totalCount > 0) (convertedCount * 100.0 / totalCount) else 0.0

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddLeadDialog = true },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("New Lead / Enquiry") },
                modifier = Modifier.testTag("add_lead_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("crm_leads_screen")
        ) {
            // Context Header
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SALES CRM & PROSPECTS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = activeOrg?.name ?: "All Locations",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "$totalCount Total Prospects",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pipeline KPI Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeadMetricCard(
                    title = "Follow-ups",
                    count = followUpCount.toString(),
                    color = Amber600,
                    icon = Icons.Default.Schedule,
                    modifier = Modifier.weight(1f),
                    isSelected = selectedStatusFilter == "FOLLOW_UP",
                    onClick = {
                        selectedStatusFilter = if (selectedStatusFilter == "FOLLOW_UP") "ALL" else "FOLLOW_UP"
                    }
                )
                LeadMetricCard(
                    title = "Converted",
                    count = convertedCount.toString(),
                    color = Emerald500,
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.weight(1f),
                    isSelected = selectedStatusFilter == "CONVERTED",
                    onClick = {
                        selectedStatusFilter = if (selectedStatusFilter == "CONVERTED") "ALL" else "CONVERTED"
                    }
                )
                LeadMetricCard(
                    title = "Trials",
                    count = trialCount.toString(),
                    color = Blue500,
                    icon = Icons.Default.Event,
                    modifier = Modifier.weight(1f),
                    isSelected = selectedStatusFilter == "TRIAL_BOOKED",
                    onClick = {
                        selectedStatusFilter = if (selectedStatusFilter == "TRIAL_BOOKED") "ALL" else "TRIAL_BOOKED"
                    }
                )
                LeadMetricCard(
                    title = "Win Rate",
                    count = "%.0f%%".format(conversionRate),
                    color = Teal600,
                    icon = Icons.Default.TrendingUp,
                    modifier = Modifier.weight(1f),
                    isSelected = false,
                    onClick = { }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by prospect name, phone, source...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search leads") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lead_search_input"),
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Filter Chips (including Follow-up & Converted)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusFilterChip("ALL", "All (${scopedLeads.size})", selectedStatusFilter) { selectedStatusFilter = it }
                StatusFilterChip("FOLLOW_UP", "Follow-up ($followUpCount)", selectedStatusFilter) { selectedStatusFilter = it }
                StatusFilterChip("CONVERTED", "Converted ($convertedCount)", selectedStatusFilter) { selectedStatusFilter = it }
                StatusFilterChip("TRIAL_BOOKED", "Trial Booked ($trialCount)", selectedStatusFilter) { selectedStatusFilter = it }
                StatusFilterChip("NEW", "New Leads", selectedStatusFilter) { selectedStatusFilter = it }
                StatusFilterChip("CONTACTED", "Contacted", selectedStatusFilter) { selectedStatusFilter = it }
                StatusFilterChip("LOST", "Lost", selectedStatusFilter) { selectedStatusFilter = it }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Leads List
            if (displayedLeads.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PeopleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isNotBlank() || selectedStatusFilter != "ALL")
                                "No leads matching this filter"
                            else
                                "No sales enquiries recorded yet",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { showAddLeadDialog = true },
                            modifier = Modifier.testTag("empty_add_lead_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Create First Lead")
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("leads_list")
                ) {
                    items(displayedLeads, key = { it.id }) { lead ->
                        LeadCard(
                            lead = lead,
                            onClick = { selectedLeadDetail = lead },
                            onFollowUp = { leadToFollowUp = lead },
                            onConvert = { leadToConvert = lead },
                            onCall = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${lead.phone}"))
                                context.startActivity(intent)
                            }
                        )
                    }
                }
            }
        }
    }

    // Dialog: Add New Enquiry / Lead
    if (showAddLeadDialog) {
        AddLeadDialog(
            branches = branches.filter { activeOrgId == "org_all" || it.orgId == activeOrgId },
            plans = membershipPlans.filter { activeOrgId == "org_all" || it.orgId == activeOrgId },
            onDismiss = { showAddLeadDialog = false },
            onSave = { name, phone, email, source, plan, notes, branchId, initialStatus ->
                viewModel.addNewLead(
                    name = name,
                    phone = phone,
                    email = email,
                    source = source,
                    plan = plan,
                    notes = notes,
                    branchId = branchId,
                    initialStatus = initialStatus
                )
                showAddLeadDialog = false
            }
        )
    }

    // Dialog: Schedule / Update Follow-up
    leadToFollowUp?.let { lead ->
        ScheduleFollowUpDialog(
            lead = lead,
            onDismiss = { leadToFollowUp = null },
            onSchedule = { nextDate, notes ->
                viewModel.scheduleLeadFollowUp(lead.id, nextDate, notes)
                leadToFollowUp = null
            }
        )
    }

    // Dialog: Convert Lead to Member
    leadToConvert?.let { lead ->
        ConvertLeadDialog(
            lead = lead,
            plans = membershipPlans.filter { activeOrgId == "org_all" || it.orgId == activeOrgId },
            branches = branches.filter { activeOrgId == "org_all" || it.orgId == activeOrgId },
            onDismiss = { leadToConvert = null },
            onConfirmConvert = { plan, branchId ->
                viewModel.convertLeadToMember(lead.id, plan, branchId)
                leadToConvert = null
            }
        )
    }

    // Dialog: Lead Detail & Quick Stage Switcher
    selectedLeadDetail?.let { lead ->
        LeadDetailDialog(
            lead = lead,
            onDismiss = { selectedLeadDetail = null },
            onUpdateStage = { stage ->
                viewModel.updateLead(lead.id, stage)
                selectedLeadDetail = null
            },
            onDelete = {
                viewModel.deleteLead(lead.id)
                selectedLeadDetail = null
            },
            onScheduleFollowUp = {
                val target = lead
                selectedLeadDetail = null
                leadToFollowUp = target
            },
            onConvert = {
                val target = lead
                selectedLeadDetail = null
                leadToConvert = target
            }
        )
    }
}

// -------------------------------------------------------------
// UI Subcomponents
// -------------------------------------------------------------

@Composable
private fun StatusFilterChip(
    tag: String,
    label: String,
    selectedFilter: String,
    onSelect: (String) -> Unit
) {
    FilterChip(
        selected = selectedFilter == tag,
        onClick = { onSelect(tag) },
        label = { Text(label, fontSize = 12.sp) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.testTag("filter_chip_$tag")
    )
}

@Composable
private fun LeadMetricCard(
    title: String,
    count: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("lead_metric_${title.lowercase()}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(if (isSelected) 3.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = count,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun LeadCard(
    lead: Lead,
    onClick: () -> Unit,
    onFollowUp: () -> Unit,
    onConvert: () -> Unit,
    onCall: () -> Unit
) {
    val stageColor = when (lead.stage) {
        LeadStage.FOLLOW_UP -> Amber600
        LeadStage.CONVERTED -> Emerald500
        LeadStage.TRIAL_BOOKED -> Blue500
        LeadStage.TRIAL_COMPLETED -> Teal600
        LeadStage.CONTACTED -> Purple500
        LeadStage.LOST -> Rose500
        LeadStage.NEW -> MaterialTheme.colorScheme.primary
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("lead_card_${lead.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Prospect Name, Source & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(stageColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lead.fullName.take(2).uppercase(),
                            fontWeight = FontWeight.Bold,
                            color = stageColor,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = lead.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Source: ${lead.source}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Status Badge (Follow-up, Converted, etc.)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = stageColor.copy(alpha = 0.12f),
                    modifier = Modifier.testTag("lead_status_badge_${lead.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(stageColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lead.stage.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = stageColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Prospect Contact & Interested Plan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lead.phone,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = lead.interestedPlan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Next Follow-Up Schedule info
            if (lead.nextFollowUp.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Amber500.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = "Next Follow-up",
                        modifier = Modifier.size(13.dp),
                        tint = Amber600
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Next Follow-up: ${lead.nextFollowUp}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = Amber600
                    )
                }
            }

            // Notes preview
            if (lead.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "“${lead.notes}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(8.dp))

            // Action Buttons Row: Call, Follow-up, Convert
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCall,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("lead_call_button_${lead.id}")
                ) {
                    Icon(Icons.Default.Call, contentDescription = "Call", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Call", fontSize = 11.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = onFollowUp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Amber500.copy(alpha = 0.15f),
                            contentColor = Amber600
                        ),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("lead_followup_button_${lead.id}")
                    ) {
                        Icon(Icons.Default.EventRepeat, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Follow-up", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    if (lead.stage != LeadStage.CONVERTED) {
                        Button(
                            onClick = onConvert,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("lead_convert_button_${lead.id}")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Convert", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Emerald500.copy(alpha = 0.15f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = Emerald500, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Member", style = MaterialTheme.typography.labelSmall, color = Emerald500, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Interactive Dialogs
// -------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddLeadDialog(
    branches: List<com.example.data.Branch>,
    plans: List<MembershipPlan>,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, email: String, source: String, plan: String, notes: String, branchId: String?, initialStatus: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("Walk-in") }
    var selectedPlan by remember { mutableStateOf(plans.firstOrNull()?.name ?: "Annual All-Access Platinum") }
    var selectedBranchId by remember { mutableStateOf(branches.firstOrNull()?.id ?: "") }
    var statusChoice by remember { mutableStateOf("Follow-up") }
    var notes by remember { mutableStateOf("") }

    val sources = listOf("Walk-in", "Instagram Ad", "Google Maps", "Referral", "Website", "Gym Reception", "Flyer")
    val statuses = listOf("New Lead", "Follow-up", "Trial Booked", "Converted")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Sales Prospect / Enquiry") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lead_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Phone *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lead_phone_input")
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Source Dropdown or chips
                Text("Lead Source:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    sources.forEach { s ->
                        FilterChip(
                            selected = source == s,
                            onClick = { source = s },
                            label = { Text(s, fontSize = 11.sp) }
                        )
                    }
                }

                // Initial Status Selection (Includes 'Follow-up' and 'Converted')
                Text("Initial Status:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    statuses.forEach { st ->
                        FilterChip(
                            selected = statusChoice == st,
                            onClick = { statusChoice = st },
                            label = { Text(st, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (st == "Converted") Emerald500.copy(alpha = 0.2f)
                                else if (st == "Follow-up") Amber500.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Goal / Fitness Notes") },
                    placeholder = { Text("E.g. Weight loss, strength training, morning hours") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        onSave(name, phone, email, source, selectedPlan, notes, selectedBranchId.ifBlank { null }, statusChoice)
                    }
                },
                modifier = Modifier.testTag("save_lead_button")
            ) {
                Text("Save Prospect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ScheduleFollowUpDialog(
    lead: Lead,
    onDismiss: () -> Unit,
    onSchedule: (nextDate: String, notes: String) -> Unit
) {
    var quickChoice by remember { mutableStateOf("Tomorrow 11:00 AM") }
    var notes by remember { mutableStateOf(lead.notes) }

    val options = listOf("Tomorrow 11:00 AM", "Tomorrow 5:00 PM", "In 2 Days", "This Weekend", "Next Monday")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EventRepeat, contentDescription = null, tint = Amber600)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Schedule Follow-up")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Lead: ${lead.fullName} (${lead.phone})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "When should the sales desk follow up?",
                    style = MaterialTheme.typography.labelMedium
                )

                options.forEach { opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { quickChoice = opt }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = quickChoice == opt, onClick = { quickChoice = opt })
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(opt, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Call Agenda / Reminder Notes") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("followup_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSchedule(quickChoice, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = Amber600),
                modifier = Modifier.testTag("confirm_schedule_followup_button")
            ) {
                Text("Set Follow-up")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ConvertLeadDialog(
    lead: Lead,
    plans: List<MembershipPlan>,
    branches: List<com.example.data.Branch>,
    onDismiss: () -> Unit,
    onConfirmConvert: (plan: MembershipPlan, branchId: String) -> Unit
) {
    var selectedPlan by remember {
        mutableStateOf(plans.find { it.name.contains(lead.interestedPlan, ignoreCase = true) } ?: plans.firstOrNull())
    }
    var selectedBranch by remember {
        mutableStateOf(branches.find { it.id == lead.branchId } ?: branches.firstOrNull())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = Emerald500)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Convert to Gym Member")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Promote ${lead.fullName} to an active member with membership pass and instant QR pass.",
                    style = MaterialTheme.typography.bodySmall
                )

                Text("Select Membership Plan:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    plans.take(4).forEach { plan ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedPlan = plan }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedPlan?.id == plan.id, onClick = { selectedPlan = plan })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${plan.name} (₹${plan.price.toInt()})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (branches.isNotEmpty()) {
                    Text("Select Branch Facility:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    branches.forEach { br ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedBranch = br }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedBranch?.id == br.id, onClick = { selectedBranch = br })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(br.name, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = selectedPlan
                    val b = selectedBranch?.id ?: lead.branchId
                    if (p != null) {
                        onConfirmConvert(p, b)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                modifier = Modifier.testTag("confirm_convert_lead_button")
            ) {
                Text("Complete Conversion")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun LeadDetailDialog(
    lead: Lead,
    onDismiss: () -> Unit,
    onUpdateStage: (LeadStage) -> Unit,
    onDelete: () -> Unit,
    onScheduleFollowUp: () -> Unit,
    onConvert: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(lead.fullName)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete lead", tint = MaterialTheme.colorScheme.error)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Phone: ${lead.phone}", fontWeight = FontWeight.Medium)
                if (lead.email.isNotBlank()) Text("Email: ${lead.email}")
                Text("Lead Source: ${lead.source}")
                Text("Interested Plan: ${lead.interestedPlan}")
                if (lead.nextFollowUp.isNotBlank()) Text("Next Follow-up: ${lead.nextFollowUp}", color = Amber600, fontWeight = FontWeight.Bold)
                if (lead.notes.isNotBlank()) Text("Notes: ${lead.notes}")

                Spacer(modifier = Modifier.height(10.dp))
                Text("Move Lead Stage:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)

                LeadStage.entries.forEach { stage ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateStage(stage) }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(selected = lead.stage == stage, onClick = { onUpdateStage(stage) })
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stage.label)
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onScheduleFollowUp) {
                    Text("Follow-up")
                }
                if (lead.stage != LeadStage.CONVERTED) {
                    Button(
                        onClick = onConvert,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500)
                    ) {
                        Text("Convert")
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text("Done")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
