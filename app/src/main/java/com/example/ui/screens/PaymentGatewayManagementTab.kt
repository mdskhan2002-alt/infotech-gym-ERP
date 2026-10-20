package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentGatewayManagementTab(viewModel: GymViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val paymentModelSettings by viewModel.paymentModelSettings.collectAsState()
    val gatewayAccounts by viewModel.gatewayAccounts.collectAsState()
    val transactions by viewModel.paymentTransactions.collectAsState()
    val settlements by viewModel.settlementRecords.collectAsState()
    val mandates by viewModel.recurringMandates.collectAsState()
    val reconciliationEntries by viewModel.reconciliationEntries.collectAsState()
    val auditLogs by viewModel.paymentAuditLogs.collectAsState()

    val currentSettings = paymentModelSettings[currentUser.orgId]
        ?: PaymentModelSettings(orgId = currentUser.orgId)
    val currentGateway = gatewayAccounts.find { it.orgId == currentUser.orgId }

    var showConnectDialog by remember { mutableStateOf(false) }
    var showRefundDialog by remember { mutableStateOf<PaymentTransaction?>(null) }
    var showMandateDialog by remember { mutableStateOf(false) }
    var showSettlementDialog by remember { mutableStateOf(false) }

    val currencyFormat = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
            .testTag("payment_gateway_management_tab")
    ) {
        // Section 1: Payment Collection Architecture Header & Mode Switcher
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Payment Collection Architecture",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Configure whether membership dues and bills settle directly into your gym's gateway or through Infotech's centralized platform marketplace.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Mode Selection Radio Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Option A: Direct Gym Gateway
                    OutlinedCard(
                        onClick = {
                            viewModel.updatePaymentModelMode(PaymentCollectionMode.DIRECT_GATEWAY)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = if (currentSettings.selectedMode == PaymentCollectionMode.DIRECT_GATEWAY)
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = if (currentSettings.selectedMode == PaymentCollectionMode.DIRECT_GATEWAY)
                            CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary))
                        else CardDefaults.outlinedCardBorder(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("select_mode_direct_gateway")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = currentSettings.selectedMode == PaymentCollectionMode.DIRECT_GATEWAY,
                                    onClick = {
                                        viewModel.updatePaymentModelMode(PaymentCollectionMode.DIRECT_GATEWAY)
                                    }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Model A: Direct Gateway",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Direct settlement to gym's Razorpay/Cashfree MID. Gym is merchant of record.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Option B: Centralized Collection
                    OutlinedCard(
                        onClick = {
                            viewModel.updatePaymentModelMode(PaymentCollectionMode.CENTRALIZED_COLLECTION)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = if (currentSettings.selectedMode == PaymentCollectionMode.CENTRALIZED_COLLECTION)
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = if (currentSettings.selectedMode == PaymentCollectionMode.CENTRALIZED_COLLECTION)
                            CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary))
                        else CardDefaults.outlinedCardBorder(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("select_mode_centralized")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = currentSettings.selectedMode == PaymentCollectionMode.CENTRALIZED_COLLECTION,
                                    onClick = {
                                        viewModel.updatePaymentModelMode(PaymentCollectionMode.CENTRALIZED_COLLECTION)
                                    }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Model B: Centralized",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Marketplace connected account. Automated platform fee splits & batch payouts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!currentSettings.kycVerified) {
                                Text(
                                    text = "⚠️ KYC Verification Required",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Rose500,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Section 2: Active Gateway Connection Details
        Card(
            shape = RoundedCornerShape(16.dp),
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
                            text = "Connected Payment Gateway",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (currentGateway != null) "Provider: ${currentGateway.provider.displayName}" else "No gateway connected",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showConnectDialog = true },
                        modifier = Modifier.testTag("connect_gateway_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (currentGateway != null) "Manage Gateway" else "Connect Gateway")
                    }
                }

                if (currentGateway != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Merchant ID:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(currentGateway.merchantId, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("API Key ID:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(currentGateway.keyId, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("API Secret:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(currentGateway.keySecretMasked, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Webhook Secret:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(currentGateway.webhookSecret.take(8) + "••••", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Settlement Bank Account:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("•••• ${currentGateway.bankAccountLast4}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Section 3: Summary Financial Metrics
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val totalTransactions = transactions.filter { it.orgId == currentUser.orgId }
            val grossCollected = totalTransactions.sumOf { it.amount }
            val totalRefunds = totalTransactions.sumOf { it.refundedAmount }
            val pendingSettlement = totalTransactions.filter { it.settlementStatus == SettlementStatus.PENDING_SETTLEMENT }.sumOf { it.amount }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Emerald500.copy(alpha = 0.12f),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Total Collected", style = MaterialTheme.typography.labelSmall, color = Emerald500)
                    Text("₹${currencyFormat.format(grossCollected)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Emerald500)
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Teal600.copy(alpha = 0.12f),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Pending Payout", style = MaterialTheme.typography.labelSmall, color = Teal600)
                    Text("₹${currencyFormat.format(pendingSettlement)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Teal600)
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Rose500.copy(alpha = 0.12f),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Total Refunds", style = MaterialTheme.typography.labelSmall, color = Rose500)
                    Text("₹${currencyFormat.format(totalRefunds)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Rose500)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Section 4: Settlement & Reconciliation Operations Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    viewModel.runReconciliationAudit(currentUser.orgId)
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("run_reconciliation_button")
            ) {
                Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reconcile Ledger")
            }

            Button(
                onClick = { showSettlementDialog = true },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("trigger_settlement_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Teal600)
            ) {
                Icon(Icons.Default.SendToMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Trigger Payout")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section 5: Recent Payment Transactions & Invoices
        Text(
            text = "Payment Transactions & Settlement Ledger (${transactions.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (transactions.isEmpty()) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No payment transactions recorded yet. Payments processed from the Invoices tab will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            transactions.forEach { txn ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("txn_card_${txn.transactionId}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = txn.invoiceNumber,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${txn.memberName} • ${txn.paymentMethod}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "₹${currencyFormat.format(txn.amount)}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = txn.status.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (txn.status == PaymentTransactionStatus.SUCCESS) Emerald500 else Rose500,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (txn.collectionMode == PaymentCollectionMode.DIRECT_GATEWAY) Teal600.copy(alpha = 0.15f) else Purple500.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = txn.collectionMode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (txn.collectionMode == PaymentCollectionMode.DIRECT_GATEWAY) Teal600 else Purple500,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = txn.settlementStatus.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (txn.status == PaymentTransactionStatus.SUCCESS && txn.refundedAmount < txn.amount) {
                                TextButton(
                                    onClick = { showRefundDialog = txn },
                                    modifier = Modifier.testTag("refund_btn_${txn.transactionId}")
                                ) {
                                    Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Issue Refund")
                                }
                            }
                        }

                        if (txn.platformFee != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Platform Fee: ₹${currencyFormat.format(txn.platformFee.netPlatformFeeWithTax)} (Net Gym: ₹${currencyFormat.format(txn.platformFee.gymPayableAmount)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section 6: Recurring Mandates
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Active Recurring Mandates (${mandates.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            TextButton(
                onClick = { showMandateDialog = true },
                modifier = Modifier.testTag("create_mandate_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Mandate")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        mandates.forEach { mandate ->
            Card(
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(mandate.memberName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text("${mandate.planName} • ${mandate.authMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Next billing: ${mandate.nextBillingDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Max ₹${currencyFormat.format(mandate.maxAmount)}", fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Emerald500.copy(alpha = 0.15f)
                        ) {
                            Text(
                                mandate.status.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald500,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Connect Gateway Dialog
    if (showConnectDialog) {
        var selectedProvider by remember { mutableStateOf(currentGateway?.provider ?: GatewayProvider.RAZORPAY) }
        var merchantId by remember { mutableStateOf(currentGateway?.merchantId ?: "MID_TITAN_7788") }
        var keyId by remember { mutableStateOf(currentGateway?.keyId ?: "rzp_live_TitanFitnessClub920") }
        var keySecret by remember { mutableStateOf("sec_titan_key_8492") }
        var webhookSecret by remember { mutableStateOf(currentGateway?.webhookSecret ?: "whsec_titan_live_9941") }
        var bankLast4 by remember { mutableStateOf(currentGateway?.bankAccountLast4 ?: "4812") }
        var isLive by remember { mutableStateOf(currentGateway?.isLiveMode ?: true) }

        AlertDialog(
            onDismissRequest = { showConnectDialog = false },
            title = { Text("Connect Payment Gateway", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Configure direct payment gateway credentials for your gym. Sensitive secrets are securely masked and isolated per tenant.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Provider", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedProvider == GatewayProvider.RAZORPAY,
                            onClick = { selectedProvider = GatewayProvider.RAZORPAY },
                            label = { Text("Razorpay") }
                        )
                        FilterChip(
                            selected = selectedProvider == GatewayProvider.CASHFREE,
                            onClick = { selectedProvider = GatewayProvider.CASHFREE },
                            label = { Text("Cashfree") }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = merchantId,
                        onValueChange = { merchantId = it },
                        label = { Text("Merchant ID (MID)") },
                        modifier = Modifier.fillMaxWidth().testTag("gw_merchant_id_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = keyId,
                        onValueChange = { keyId = it },
                        label = { Text("API Key ID") },
                        modifier = Modifier.fillMaxWidth().testTag("gw_key_id_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = keySecret,
                        onValueChange = { keySecret = it },
                        label = { Text("API Key Secret") },
                        modifier = Modifier.fillMaxWidth().testTag("gw_key_secret_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = webhookSecret,
                        onValueChange = { webhookSecret = it },
                        label = { Text("Webhook Secret") },
                        modifier = Modifier.fillMaxWidth().testTag("gw_webhook_secret_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bankLast4,
                        onValueChange = { bankLast4 = it.take(4) },
                        label = { Text("Settlement Bank Account Last 4 Digits") },
                        modifier = Modifier.fillMaxWidth().testTag("gw_bank_last4_input"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val acct = PaymentGatewayAccount(
                            id = "gw_${currentUser.orgId}_${selectedProvider.name.lowercase()}",
                            orgId = currentUser.orgId,
                            provider = selectedProvider,
                            merchantId = merchantId,
                            keyId = keyId,
                            keySecretMasked = "••••••••••••" + keySecret.takeLast(4),
                            webhookSecret = webhookSecret,
                            isLiveMode = isLive,
                            isConnected = true,
                            connectedAt = "Today",
                            bankAccountLast4 = bankLast4
                        )
                        viewModel.connectGatewayAccount(acct)
                        showConnectDialog = false
                    },
                    modifier = Modifier.testTag("save_gateway_account_btn")
                ) {
                    Text("Save & Connect")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConnectDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Refund Dialog
    showRefundDialog?.let { txn ->
        var refundAmtText by remember { mutableStateOf((txn.amount - txn.refundedAmount).toString()) }
        var refundReason by remember { mutableStateOf("Member requested cancellation during trial") }

        AlertDialog(
            onDismissRequest = { showRefundDialog = null },
            title = { Text("Process Payment Refund", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Issue a verified refund for invoice ${txn.invoiceNumber} (Member: ${txn.memberName}).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = refundAmtText,
                        onValueChange = { refundAmtText = it },
                        label = { Text("Refund Amount (₹)") },
                        modifier = Modifier.fillMaxWidth().testTag("refund_amount_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = refundReason,
                        onValueChange = { refundReason = it },
                        label = { Text("Refund Reason") },
                        modifier = Modifier.fillMaxWidth().testTag("refund_reason_input"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = refundAmtText.toDoubleOrNull() ?: 0.0
                        viewModel.processRefundViaRouter(txn.transactionId, amt, refundReason)
                        showRefundDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500),
                    modifier = Modifier.testTag("confirm_refund_btn")
                ) {
                    Text("Confirm Refund")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRefundDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Settlement Payout Dialog
    if (showSettlementDialog) {
        var batchRef by remember { mutableStateOf("BATCH-2026-TITAN-02") }

        AlertDialog(
            onDismissRequest = { showSettlementDialog = false },
            title = { Text("Execute Bank Payout", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Transfer all pending collected funds to your gym's verified bank account after adjusting platform fees and refund reserves.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = batchRef,
                        onValueChange = { batchRef = it },
                        label = { Text("Batch Payout Reference") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.triggerSettlement(currentUser.orgId, batchRef)
                        showSettlementDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                    modifier = Modifier.testTag("confirm_settlement_btn")
                ) {
                    Text("Transfer to Bank")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettlementDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Create Mandate Dialog
    if (showMandateDialog) {
        val members by viewModel.members.collectAsState()
        val plans by viewModel.membershipPlans.collectAsState()

        var selectedMemberId by remember { mutableStateOf(members.firstOrNull()?.id ?: "") }
        var selectedPlanId by remember { mutableStateOf(plans.firstOrNull()?.id ?: "") }
        var authMethod by remember { mutableStateOf("UPI_AUTOPAY") }

        AlertDialog(
            onDismissRequest = { showMandateDialog = false },
            title = { Text("Authorize Recurring Mandate", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Select member and membership plan to set up automatic monthly billing.", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Member", style = MaterialTheme.typography.labelSmall)
                    members.forEach { m ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = selectedMemberId == m.id,
                                onClick = { selectedMemberId = m.id }
                            )
                            Text(m.fullName, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Plan", style = MaterialTheme.typography.labelSmall)
                    plans.forEach { p ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = selectedPlanId == p.id,
                                onClick = { selectedPlanId = p.id }
                            )
                            Text("${p.name} (₹${currencyFormat.format(p.price)})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createMemberMandate(selectedMemberId, selectedPlanId, authMethod)
                        showMandateDialog = false
                    },
                    modifier = Modifier.testTag("save_mandate_btn")
                ) {
                    Text("Authorize Mandate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMandateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
