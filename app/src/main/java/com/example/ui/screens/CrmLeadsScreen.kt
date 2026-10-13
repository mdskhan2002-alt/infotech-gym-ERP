package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Lead
import com.example.data.LeadStage
import com.example.ui.theme.*

@Composable
fun CrmLeadsScreen(viewModel: GymViewModel) {
    val leads by viewModel.leads.collectAsState()
    var showAddLeadDialog by remember { mutableStateOf(false) }
    var selectedLeadForUpdate by remember { mutableStateOf<Lead?>(null) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddLeadDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Enquiry / Lead") },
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
                .padding(16.dp)
                .testTag("crm_leads_screen")
        ) {
            // Summary Pipeline Bar
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    PipelineSummaryItem("Enquiries", leads.size.toString())
                    PipelineSummaryItem("Trials Booked", leads.count { it.stage == LeadStage.TRIAL_BOOKED }.toString())
                    PipelineSummaryItem("Converted", leads.count { it.stage == LeadStage.CONVERTED }.toString())
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Sales Funnel & Follow-Up Tasks",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(leads, key = { it.id }) { lead ->
                    LeadCardItem(
                        lead = lead,
                        onClick = { selectedLeadForUpdate = lead }
                    )
                }
            }
        }
    }

    // Lead stage update dialog
    selectedLeadForUpdate?.let { lead ->
        AlertDialog(
            onDismissRequest = { selectedLeadForUpdate = null },
            title = { Text("Lead: ${lead.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Phone: ${lead.phone}")
                    Text("Source: ${lead.source}")
                    Text("Interested: ${lead.interestedPlan}")
                    Text("Notes: ${lead.notes}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Move Stage:", fontWeight = FontWeight.Bold)

                    LeadStage.values().forEach { stage ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateLead(lead.id, stage)
                                    selectedLeadForUpdate = null
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = lead.stage == stage,
                                onClick = {
                                    viewModel.updateLead(lead.id, stage)
                                    selectedLeadForUpdate = null
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stage.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedLeadForUpdate = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Add Lead Dialog
    if (showAddLeadDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var source by remember { mutableStateOf("Walk-in") }
        var plan by remember { mutableStateOf("Annual All-Access Platinum") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddLeadDialog = false },
            title = { Text("Add Sales Enquiry / Prospect") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Prospect Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Mobile Phone *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = source,
                        onValueChange = { source = it },
                        label = { Text("Source (e.g. Website, Instagram, Walk-in)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Preferences & Health Goals") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && phone.isNotBlank()) {
                            viewModel.addNewLead(name, phone, email, source, plan, notes)
                            showAddLeadDialog = false
                        }
                    }
                ) {
                    Text("Save Lead")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddLeadDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun PipelineSummaryItem(label: String, count: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun LeadCardItem(lead: Lead, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lead.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (lead.stage) {
                        LeadStage.CONVERTED -> Emerald500.copy(alpha = 0.15f)
                        LeadStage.TRIAL_BOOKED -> Blue500.copy(alpha = 0.15f)
                        LeadStage.LOST -> Rose500.copy(alpha = 0.15f)
                        else -> Amber500.copy(alpha = 0.15f)
                    }
                ) {
                    Text(
                        text = lead.stage.label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (lead.stage) {
                            LeadStage.CONVERTED -> Emerald500
                            LeadStage.TRIAL_BOOKED -> Blue500
                            LeadStage.LOST -> Rose500
                            else -> Amber600
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${lead.phone} • Source: ${lead.source}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Interested in: ${lead.interestedPlan}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )

            if (lead.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "“${lead.notes}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
