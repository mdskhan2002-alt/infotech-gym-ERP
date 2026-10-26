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
import com.example.data.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersScreen(viewModel: GymViewModel) {
    val members by viewModel.members.collectAsState()
    val plans by viewModel.membershipPlans.collectAsState()
    val branches by viewModel.branches.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedMemberForDetail by remember { mutableStateOf<Member?>(null) }

    val filteredList = members.filter { m ->
        val matchesSearch = m.fullName.contains(searchQuery, ignoreCase = true) ||
                m.memberCode.contains(searchQuery, ignoreCase = true) ||
                m.phone.contains(searchQuery)
        val matchesFilter = when (selectedFilter) {
            "ACTIVE" -> m.effectiveStatus == MembershipStatus.ACTIVE
            "EXPIRED" -> m.effectiveStatus == MembershipStatus.EXPIRED
            "FROZEN" -> m.effectiveStatus == MembershipStatus.FROZEN
            else -> true
        }
        matchesSearch && matchesFilter
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.navigateTo(GymNavDestination.MEMBER_ONBOARDING) },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("Add Member") },
                modifier = Modifier.testTag("add_member_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_search_input"),
                placeholder = { Text("Search by name, phone, code (e.g. INF-1001)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Horizontally scrollable filter chips with Authoritative counts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == "ALL",
                    onClick = { selectedFilter = "ALL" },
                    label = { Text("All (${members.size})", maxLines = 1) }
                )
                FilterChip(
                    selected = selectedFilter == "ACTIVE",
                    onClick = { selectedFilter = "ACTIVE" },
                    label = { Text("Active (${members.count { it.effectiveStatus == MembershipStatus.ACTIVE }})", maxLines = 1) }
                )
                FilterChip(
                    selected = selectedFilter == "EXPIRED",
                    onClick = { selectedFilter = "EXPIRED" },
                    label = { Text("Expired (${members.count { it.effectiveStatus == MembershipStatus.EXPIRED }})", maxLines = 1) }
                )
                FilterChip(
                    selected = selectedFilter == "FROZEN",
                    onClick = { selectedFilter = "FROZEN" },
                    label = { Text("Frozen (${members.count { it.effectiveStatus == MembershipStatus.FROZEN }})", maxLines = 1) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Member List
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredList, key = { it.id }) { member ->
                    MemberCardItem(
                        member = member,
                        onClick = { selectedMemberForDetail = member }
                    )
                }
            }
        }
    }

    // Detail / Action Dialog
    selectedMemberForDetail?.let { member ->
        AlertDialog(
            onDismissRequest = { selectedMemberForDetail = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(member.fullName.take(1), fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(member.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(member.memberCode, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Plan: ${member.planName}", style = MaterialTheme.typography.bodyMedium)
                    Text("Valid: ${member.startDate} to ${member.expiryDate}", style = MaterialTheme.typography.bodySmall)
                    Text("Phone: ${member.phone}", style = MaterialTheme.typography.bodySmall)
                    Text("Email: ${member.email}", style = MaterialTheme.typography.bodySmall)
                    Text("Trainer: ${member.assignedTrainerName ?: "Self Workout"}", style = MaterialTheme.typography.bodySmall)
                    Text("Effective Status: ${member.effectiveStatus.displayName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text("Outstanding Balance: ₹${member.balanceDue}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Quick Actions:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.quickCheckIn(member.memberCode)
                                selectedMemberForDetail = null
                            }
                        ) {
                            Text("Check-In")
                        }
                        OutlinedButton(
                            onClick = {
                                val plan = plans.firstOrNull { it.id == member.planId } ?: plans.first()
                                viewModel.renewMember(member.id, plan)
                                selectedMemberForDetail = null
                            }
                        ) {
                            Text("Renew")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMemberForDetail = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Add Member Dialog
    if (showAddDialog) {
        var newName by remember { mutableStateOf("") }
        var newPhone by remember { mutableStateOf("") }
        var newEmail by remember { mutableStateOf("") }
        var selectedPlan by remember { mutableStateOf(plans.firstOrNull() ?: MembershipPlan("p1", "org", "Standard", 30, 2000.0, 0.0, "Desc")) }
        var selectedBranch by remember { mutableStateOf(branches.firstOrNull()?.id ?: "br_titan_downtown") }
        var selectedGender by remember { mutableStateOf("Male") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Register New Gym Member") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_member_name")
                    )
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it },
                        label = { Text("Mobile Phone Number *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_member_phone")
                    )
                    OutlinedTextField(
                        value = newEmail,
                        onValueChange = { newEmail = it },
                        label = { Text("Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Membership Package:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    plans.forEach { plan ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPlan = plan }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = selectedPlan.id == plan.id,
                                onClick = { selectedPlan = plan }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${plan.name} (₹${plan.price})",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank() && newPhone.isNotBlank()) {
                            viewModel.addNewMember(
                                name = newName,
                                phone = newPhone,
                                email = newEmail,
                                plan = selectedPlan,
                                branchId = selectedBranch,
                                gender = selectedGender
                            )
                            showAddDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_add_member_btn")
                ) {
                    Text("Register")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MemberCardItem(
    member: Member,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        when (member.effectiveStatus) {
                            MembershipStatus.ACTIVE -> Emerald500.copy(alpha = 0.2f)
                            MembershipStatus.EXPIRED -> Rose500.copy(alpha = 0.2f)
                            MembershipStatus.FROZEN -> Amber500.copy(alpha = 0.2f)
                            else -> Slate500.copy(alpha = 0.2f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = member.fullName.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = when (member.effectiveStatus) {
                        MembershipStatus.ACTIVE -> Emerald500
                        MembershipStatus.EXPIRED -> Rose500
                        MembershipStatus.FROZEN -> Amber600
                        else -> Slate700
                    }
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = member.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = member.memberCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = member.planName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Valid: ${member.expiryDate} • ${member.phone}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Authoritative Status Badge
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = when (member.effectiveStatus) {
                    MembershipStatus.ACTIVE -> Emerald500.copy(alpha = 0.15f)
                    MembershipStatus.EXPIRED -> Rose500.copy(alpha = 0.15f)
                    MembershipStatus.FROZEN -> Amber500.copy(alpha = 0.15f)
                    else -> Slate500.copy(alpha = 0.15f)
                }
            ) {
                Text(
                    text = member.effectiveStatus.displayName,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    color = when (member.effectiveStatus) {
                        MembershipStatus.ACTIVE -> Emerald500
                        MembershipStatus.EXPIRED -> Rose500
                        MembershipStatus.FROZEN -> Amber600
                        else -> Slate700
                    }
                )
            }
        }
    }
}
