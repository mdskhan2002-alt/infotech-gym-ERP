package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Branch
import com.example.data.Member
import com.example.data.MembershipStatus
import com.example.data.Trainer
import com.example.data.TrainerMemberRelationship
import com.example.ui.theme.Amber500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Teal600

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainerAssignmentScreen(
    viewModel: GymViewModel,
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    BackHandler { onNavigateBack() }

    val activeOrgId by viewModel.activeOrganizationId.collectAsState()
    val activeOrg by viewModel.activeOrganization.collectAsState()
    val branches by viewModel.branches.collectAsState()
    val trainers by viewModel.trainers.collectAsState()
    val members by viewModel.members.collectAsState()

    // Scoped branches for active organization
    val orgBranches = remember(branches, activeOrgId) {
        branches.filter { it.orgId == activeOrgId }
    }

    // Branch filter: null means "All Branches"
    var selectedBranchId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTabIndex by remember { mutableStateOf(0) } // 0: Active Pairings, 1: Unassigned Members, 2: Coach Roster

    // Dialog state for assigning / reassigning
    var showAssignDialog by remember { mutableStateOf(false) }
    var preselectedMemberForAssignment by remember { mutableStateOf<Member?>(null) }
    var memberToUnassign by remember { mutableStateOf<TrainerMemberRelationship?>(null) }

    // Derived active relationships
    val allRelationships = remember(members, trainers, branches, activeOrgId, selectedBranchId) {
        viewModel.getTrainerMemberRelationships(selectedBranchId)
    }

    // Filtered relationships based on search
    val filteredRelationships = remember(allRelationships, searchQuery) {
        if (searchQuery.isBlank()) {
            allRelationships
        } else {
            val q = searchQuery.trim().lowercase()
            allRelationships.filter {
                it.memberName.lowercase().contains(q) ||
                it.memberCode.lowercase().contains(q) ||
                it.trainerName.lowercase().contains(q) ||
                it.trainerSpecialization.lowercase().contains(q) ||
                it.ptFocusGoal.lowercase().contains(q) ||
                it.branchName.lowercase().contains(q)
            }
        }
    }

    // Unassigned members in selected branch/org
    val unassignedMembers = remember(members, activeOrgId, selectedBranchId, searchQuery) {
        val list = viewModel.getUnassignedMembers(selectedBranchId)
        if (searchQuery.isBlank()) list else {
            val q = searchQuery.trim().lowercase()
            list.filter {
                it.fullName.lowercase().contains(q) ||
                it.memberCode.lowercase().contains(q) ||
                it.phone.contains(q)
            }
        }
    }

    // Active trainers in selected branch/org
    val branchTrainers = remember(trainers, activeOrgId, selectedBranchId) {
        viewModel.getTrainersForBranch(selectedBranchId)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("trainer_assignment_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Trainer Assignments",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activeOrg?.name ?: "Multi-Branch Gym",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("trainer_assignment_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            preselectedMemberForAssignment = null
                            showAssignDialog = true
                        },
                        modifier = Modifier.testTag("top_bar_assign_trainer_action")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = "Assign Trainer",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    preselectedMemberForAssignment = null
                    showAssignDialog = true
                },
                icon = { Icon(Icons.Default.AssignmentInd, contentDescription = null) },
                text = { Text("Assign Trainer") },
                modifier = Modifier.testTag("assign_trainer_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ==========================================
            // BRANCH FILTER ROW (Horizontal Chips)
            // ==========================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedBranchId == null,
                    onClick = { selectedBranchId = null },
                    label = { Text("All Branches (${allRelationships.size})") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Apartment,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("branch_filter_chip_all")
                )

                orgBranches.forEach { branch ->
                    val branchPairingsCount = remember(allRelationships, branch.id) {
                        viewModel.getTrainerMemberRelationships(branch.id).size
                    }
                    FilterChip(
                        selected = selectedBranchId == branch.id,
                        onClick = { selectedBranchId = branch.id },
                        label = { Text("${branch.name} ($branchPairingsCount)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("branch_filter_chip_${branch.id}")
                    )
                }
            }

            // ==========================================
            // KPI SUMMARY CARDS
            // ==========================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrainerKpiMetricCard(
                    title = "Active Pairings",
                    value = "${allRelationships.size}",
                    subtitle = "Clients Assigned",
                    icon = Icons.Default.Link,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                TrainerKpiMetricCard(
                    title = "Trainers on Duty",
                    value = "${branchTrainers.size}",
                    subtitle = "Branch Staff",
                    icon = Icons.Default.FitnessCenter,
                    color = Teal600,
                    modifier = Modifier.weight(1f)
                )
                TrainerKpiMetricCard(
                    title = "Unassigned",
                    value = "${unassignedMembers.size}",
                    subtitle = "Needs Coach",
                    icon = Icons.Default.PersonOutline,
                    color = if (unassignedMembers.isNotEmpty()) Amber500 else Emerald500,
                    modifier = Modifier.weight(1f)
                )
            }

            // ==========================================
            // SEARCH BAR
            // ==========================================
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("search_relationships_input"),
                placeholder = { Text("Search by member, trainer, code, or goal...") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Search")
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // ==========================================
            // TABS (Active, Unassigned, Coach Roster)
            // ==========================================
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Active Pairings (${filteredRelationships.size})") },
                    icon = { Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_active_pairings")
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Unassigned (${unassignedMembers.size})") },
                    icon = { Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_unassigned_members")
                )
                Tab(
                    selected = selectedTabIndex == 2,
                    onClick = { selectedTabIndex = 2 },
                    text = { Text("Coach Roster (${branchTrainers.size})") },
                    icon = { Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_coach_workload")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ==========================================
            // TAB CONTENT
            // ==========================================
            when (selectedTabIndex) {
                0 -> {
                    // Active Relationships
                    if (filteredRelationships.isEmpty()) {
                        EmptyRelationshipState(
                            message = if (searchQuery.isBlank()) {
                                "No active trainer-member relationships in this branch."
                            } else {
                                "No assignments match '$searchQuery'."
                            },
                            actionLabel = "Assign a Trainer Now",
                            onAction = {
                                preselectedMemberForAssignment = null
                                showAssignDialog = true
                            }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                        ) {
                            items(filteredRelationships, key = { it.memberId }) { relationship ->
                                TrainerMemberRelationshipCard(
                                    relationship = relationship,
                                    onReassign = {
                                        preselectedMemberForAssignment = members.find { it.id == relationship.memberId }
                                        showAssignDialog = true
                                    },
                                    onUnassign = {
                                        memberToUnassign = relationship
                                    },
                                    onContactTrainer = {
                                        try {
                                            val uri = Uri.parse("tel:${relationship.trainerPhone}")
                                            context.startActivity(Intent(Intent.ACTION_DIAL, uri))
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Coach: ${relationship.trainerPhone}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onContactMember = {
                                        try {
                                            val uri = Uri.parse("tel:${relationship.memberPhone}")
                                            context.startActivity(Intent(Intent.ACTION_DIAL, uri))
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Member: ${relationship.memberPhone}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    // Unassigned Members
                    if (unassignedMembers.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Emerald500,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "All Members Have Trainers!",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Every active member in this branch is currently paired with a trainer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                        ) {
                            items(unassignedMembers, key = { it.id }) { member ->
                                UnassignedMemberCard(
                                    member = member,
                                    onAssignTrainer = {
                                        preselectedMemberForAssignment = member
                                        showAssignDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
                2 -> {
                    // Coach Roster & Workload
                    if (branchTrainers.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No trainers found for this branch.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                        ) {
                            items(branchTrainers, key = { it.id }) { trainer ->
                                val assignedToTrainer = remember(allRelationships, trainer.id) {
                                    allRelationships.filter { it.trainerId == trainer.id }
                                }
                                CoachWorkloadCard(
                                    trainer = trainer,
                                    assignedClients = assignedToTrainer,
                                    onAssignNewClient = {
                                        preselectedMemberForAssignment = null
                                        showAssignDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ==========================================
    // ASSIGN TRAINER DIALOG
    // ==========================================
    if (showAssignDialog) {
        AssignTrainerDialog(
            preselectedMember = preselectedMemberForAssignment,
            availableMembers = members.filter { it.orgId == activeOrgId },
            availableTrainers = branchTrainers.ifEmpty { trainers.filter { it.orgId == activeOrgId } },
            onDismiss = {
                showAssignDialog = false
                preselectedMemberForAssignment = null
            },
            onConfirm = { memberId, trainerId, trainerName, goal ->
                viewModel.assignTrainerToMember(memberId, trainerId, trainerName, goal)
                showAssignDialog = false
                preselectedMemberForAssignment = null
            }
        )
    }

    // ==========================================
    // UNASSIGN CONFIRMATION DIALOG
    // ==========================================
    memberToUnassign?.let { relationship ->
        AlertDialog(
            onDismissRequest = { memberToUnassign = null },
            icon = {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Remove Trainer Assignment?") },
            text = {
                Text("Are you sure you want to unassign coach ${relationship.trainerName} from ${relationship.memberName} (${relationship.memberCode})? The member will revert to self-workout status.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.assignTrainerToMember(relationship.memberId, null, null)
                        memberToUnassign = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_unassign_button")
                ) {
                    Text("Confirm Unassign")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { memberToUnassign = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// ==========================================
// COMPONENT: KPI METRIC CARD
// ==========================================
@Composable
private fun TrainerKpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ==========================================
// COMPONENT: RELATIONSHIP CARD
// ==========================================
@Composable
private fun TrainerMemberRelationshipCard(
    relationship: TrainerMemberRelationship,
    onReassign: () -> Unit,
    onUnassign: () -> Unit,
    onContactTrainer: () -> Unit,
    onContactMember: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("relationship_card_${relationship.memberId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Branch & Focus Goal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = relationship.branchName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = relationship.ptFocusGoal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Body: Side-by-side Trainer and Member
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Coach Column
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = relationship.trainerName.take(1),
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = relationship.trainerName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Personal Coach",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = relationship.trainerSpecialization,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Linking Icon
                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Assigned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Member Column
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = relationship.memberName.take(1),
                                color = MaterialTheme.colorScheme.onSecondary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = relationship.memberName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = relationship.memberCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = relationship.memberPlanName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))

            // Footer Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onContactTrainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Call Trainer",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onContactMember,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "Message Member",
                            tint = Emerald500,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = onUnassign,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("unassign_button_${relationship.memberId}")
                    ) {
                        Text("Unassign", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = onReassign,
                        modifier = Modifier.testTag("reassign_button_${relationship.memberId}")
                    ) {
                        Text("Change Coach", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

// ==========================================
// COMPONENT: UNASSIGNED MEMBER CARD
// ==========================================
@Composable
private fun UnassignedMemberCard(
    member: Member,
    onAssignTrainer: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unassigned_member_card_${member.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = member.fullName.take(1),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = member.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${member.memberCode} • ${member.planName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Phone: ${member.phone}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onAssignTrainer,
                modifier = Modifier.testTag("assign_button_${member.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Assign Coach")
            }
        }
    }
}

// ==========================================
// COMPONENT: COACH WORKLOAD CARD
// ==========================================
@Composable
private fun CoachWorkloadCard(
    trainer: Trainer,
    assignedClients: List<TrainerMemberRelationship>,
    onAssignNewClient: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = trainer.name.take(1),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = trainer.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = trainer.specialization,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "${assignedClients.size} Active Clients",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Expandable clients list
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (expanded) "Hide Assigned Clients" else "View Assigned Clients (${assignedClients.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (assignedClients.isEmpty()) {
                        Text(
                            text = "No clients currently assigned to this coach.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        assignedClients.forEach { client ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${client.memberName} (${client.memberCode})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${client.memberPlanName} • ${client.ptFocusGoal}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = client.memberStatus.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (client.memberStatus == MembershipStatus.ACTIVE) Emerald500 else Amber500,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// COMPONENT: EMPTY STATE
// ==========================================
@Composable
private fun EmptyRelationshipState(
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = "No Trainer Relationships",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onAction,
                modifier = Modifier.testTag("empty_state_action_button")
            ) {
                Text(actionLabel)
            }
        }
    }
}

// ==========================================
// COMPONENT: ASSIGN TRAINER DIALOG
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignTrainerDialog(
    preselectedMember: Member?,
    availableMembers: List<Member>,
    availableTrainers: List<Trainer>,
    onDismiss: () -> Unit,
    onConfirm: (memberId: String, trainerId: String, trainerName: String, goal: String) -> Unit
) {
    var selectedMemberId by remember { mutableStateOf(preselectedMember?.id ?: availableMembers.firstOrNull()?.id ?: "") }
    var selectedTrainerId by remember { mutableStateOf(availableTrainers.firstOrNull()?.id ?: "") }
    var selectedGoal by remember { mutableStateOf("Strength & Conditioning") }
    var memberExpanded by remember { mutableStateOf(false) }
    var trainerExpanded by remember { mutableStateOf(false) }

    val ptGoals = listOf(
        "Strength & Conditioning",
        "Hypertrophy & Bodybuilding",
        "Fat Loss & HIIT",
        "Injury Rehab & Posture",
        "Mobility & Yoga",
        "Athletic & Olympic Power"
    )

    val currentSelectedMember = availableMembers.find { it.id == selectedMemberId }
    val currentSelectedTrainer = availableTrainers.find { it.id == selectedTrainerId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (preselectedMember != null) "Assign Trainer to ${preselectedMember.fullName}" else "Assign Trainer to Member",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Member Selector (if not preselected)
                if (preselectedMember == null) {
                    Text(
                        text = "Select Member",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    ExposedDropdownMenuBox(
                        expanded = memberExpanded,
                        onExpandedChange = { memberExpanded = !memberExpanded }
                    ) {
                        OutlinedTextField(
                            value = currentSelectedMember?.let { "${it.fullName} (${it.memberCode})" } ?: "Select Member",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = memberExpanded,
                            onDismissRequest = { memberExpanded = false }
                        ) {
                            availableMembers.forEach { member ->
                                val hasTrainer = !member.assignedTrainerId.isNullOrBlank()
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("${member.fullName} (${member.memberCode})", fontWeight = FontWeight.Bold)
                                            Text(
                                                if (hasTrainer) "Current: ${member.assignedTrainerName}" else "Unassigned",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (hasTrainer) MaterialTheme.colorScheme.primary else Amber500
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedMemberId = member.id
                                        memberExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Member: ${preselectedMember.fullName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Code: ${preselectedMember.memberCode} • Plan: ${preselectedMember.planName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 2. Trainer Selector
                Text(
                    text = "Select Trainer",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                ExposedDropdownMenuBox(
                    expanded = trainerExpanded,
                    onExpandedChange = { trainerExpanded = !trainerExpanded }
                ) {
                    OutlinedTextField(
                        value = currentSelectedTrainer?.let { "${it.name} (${it.specialization})" } ?: "Select Trainer",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = trainerExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = trainerExpanded,
                        onDismissRequest = { trainerExpanded = false }
                    ) {
                        availableTrainers.forEach { trainer ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(trainer.name, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${trainer.specialization} • ${trainer.assignedMembersCount} clients",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                onClick = {
                                    selectedTrainerId = trainer.id
                                    trainerExpanded = false
                                }
                            )
                        }
                    }
                }

                // 3. Training Goal Selector Chips
                Text(
                    text = "Personal Training Focus / Goal",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ptGoals.chunked(2).forEach { rowGoals ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowGoals.forEach { goal ->
                                FilterChip(
                                    selected = selectedGoal == goal,
                                    onClick = { selectedGoal = goal },
                                    label = { Text(goal, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowGoals.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trainer = availableTrainers.find { it.id == selectedTrainerId }
                    if (selectedMemberId.isNotBlank() && trainer != null) {
                        onConfirm(selectedMemberId, trainer.id, trainer.name, selectedGoal)
                    }
                },
                enabled = selectedMemberId.isNotBlank() && selectedTrainerId.isNotBlank(),
                modifier = Modifier.testTag("confirm_assignment_button")
            ) {
                Text("Confirm Assignment")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
