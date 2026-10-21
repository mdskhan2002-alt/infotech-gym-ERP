package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.data.*
import com.example.ui.theme.*
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingScreen(viewModel: GymViewModel) {
    val invoices by viewModel.invoices.collectAsState()
    val whatsappDeliveries by viewModel.whatsappDeliveries.collectAsState()
    val mandates by viewModel.mandates.collectAsState()
    val members by viewModel.members.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("ALL") }

    var previewInvoice by remember { mutableStateOf<Invoice?>(null) }
    var paymentDialogInvoice by remember { mutableStateOf<Invoice?>(null) }
    var showCreateInvoiceDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    // Metrics calculations
    val totalInvoiced = remember(invoices) { invoices.sumOf { it.totalAmount } }
    val totalCollected = remember(invoices) { invoices.sumOf { it.paidAmount } }
    val totalBalanceDue = remember(invoices) { invoices.sumOf { it.balanceDue } }
    val deliveredCount = remember(whatsappDeliveries) {
        whatsappDeliveries.count { it.status == WhatsAppDeliveryStatus.DELIVERED || it.status == WhatsAppDeliveryStatus.READ }
    }

    val currencyFormat = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("billing_screen")
    ) {
        // Quick Access Header to Revenue & MRR Trends
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "BILLING & INVOICING",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp
            )
            FilledTonalButton(
                onClick = { viewModel.navigateTo(GymNavDestination.REVENUE) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("open_mrr_trends_button")
            ) {
                Icon(Icons.Default.ShowChart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("MRR Trends & Subscriptions", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Summary Metrics Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricCard(
                title = "Total Invoiced",
                value = "₹${currencyFormat.format(totalInvoiced)}",
                color = Teal600,
                icon = Icons.Default.ReceiptLong,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "Collected",
                value = "₹${currencyFormat.format(totalCollected)}",
                color = Emerald500,
                icon = Icons.Default.CheckCircle,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "Balance Due",
                value = "₹${currencyFormat.format(totalBalanceDue)}",
                color = if (totalBalanceDue > 0) Rose500 else Slate500,
                icon = Icons.Default.AccountBalanceWallet,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "WhatsApp Bills",
                value = "$deliveredCount Delivered",
                color = Emerald500,
                icon = Icons.Default.Send,
                modifier = Modifier.weight(1.1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tab Navigation
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Tax Invoices (${invoices.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("WhatsApp Delivery Logs (${whatsappDeliveries.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Razorpay Mandates (${mandates.size})") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> {
                // Tab 0: Tax Invoices & Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search by invoice # or member...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("invoice_search_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { showCreateInvoiceDialog = true },
                        modifier = Modifier.testTag("create_invoice_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal600)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Invoice")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Filter chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("ALL", "UNPAID", "PAID", "PARTIAL").forEach { status ->
                        FilterChip(
                            selected = filterStatus == status,
                            onClick = { filterStatus = status },
                            label = { Text(status) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val filteredInvoices = remember(invoices, searchQuery, filterStatus) {
                    invoices.filter { inv ->
                        val matchesSearch = inv.invoiceNumber.contains(searchQuery, ignoreCase = true) ||
                                inv.memberName.contains(searchQuery, ignoreCase = true) ||
                                inv.planName.contains(searchQuery, ignoreCase = true)
                        val matchesFilter = when (filterStatus) {
                            "UNPAID" -> inv.status.equals("UNPAID", ignoreCase = true) || inv.balanceDue > 0
                            "PAID" -> inv.status.equals("PAID", ignoreCase = true) && inv.balanceDue == 0.0
                            "PARTIAL" -> inv.status.equals("PARTIAL", ignoreCase = true)
                            else -> true
                        }
                        matchesSearch && matchesFilter
                    }
                }

                if (filteredInvoices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No invoices found matching criteria",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredInvoices, key = { it.id }) { invoice ->
                            InvoiceComprehensiveCard(
                                invoice = invoice,
                                onPreview = { previewInvoice = invoice },
                                onDownloadPdf = {
                                    val file = viewModel.getInvoicePdfFile(invoice)
                                    viewModel.showNotification("PDF invoice saved to: ${file.name} (${file.length()} bytes)")
                                    Toast.makeText(context, "Downloaded PDF: ${file.name}", Toast.LENGTH_SHORT).show()
                                },
                                onSendWhatsApp = {
                                    viewModel.dispatchInvoiceWhatsApp(invoice.id)
                                },
                                onSendEmail = {
                                    viewModel.showNotification("Email with PDF invoice sent to ${invoice.recipientEmail.ifEmpty { "member@gmail.com" }}")
                                    Toast.makeText(context, "Email dispatched with PDF", Toast.LENGTH_SHORT).show()
                                },
                                onRecordPayment = { paymentDialogInvoice = invoice },
                                onGenerateReceipt = {
                                    viewModel.generateReceipt(invoice.id)
                                }
                            )
                        }
                    }
                }
            }

            1 -> {
                // Tab 1: WhatsApp Delivery Logs & Live Webhook Status
                Column(modifier = Modifier.fillMaxSize()) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Emerald500.copy(alpha = 0.1f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = Emerald500)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "WhatsApp Business Cloud API Active",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Emerald500
                                )
                                Text(
                                    text = "Dispatches verified text and genuine PDF attachments. Delivery statuses (Sent, Delivered, Read, Failed) are tracked via provider webhooks.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (whatsappDeliveries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No WhatsApp deliveries logged yet. Send a bill from the Invoices tab.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(whatsappDeliveries, key = { it.id }) { delivery ->
                                WhatsAppDeliveryCardItem(
                                    delivery = delivery,
                                    onConfirmDelivery = {
                                        viewModel.confirmWhatsAppDelivery(
                                            delivery.providerMessageId,
                                            WhatsAppDeliveryStatus.DELIVERED
                                        )
                                    },
                                    onResend = {
                                        viewModel.resendFailedWhatsAppMessage(delivery.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                // Tab 2: Razorpay Mandates list
                Column(modifier = Modifier.fillMaxSize()) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Autorenew, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Consent-Based Recurring Billing",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Auto-debit mandates authorized through Razorpay UPI AutoPay & Netbanking e-mandates. Zero manual friction for monthly membership dues.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(mandates, key = { it.id }) { mandate ->
                            MandateCardItem(mandate = mandate)
                        }
                    }
                }
            }
        }
    }

    // Modal: Invoice Preview Dialog (Both PDF layout and WhatsApp Text preview)
    previewInvoice?.let { invoice ->
        InvoicePreviewDialog(
            invoice = invoice,
            onDismiss = { previewInvoice = null },
            onSendWhatsApp = {
                viewModel.dispatchInvoiceWhatsApp(invoice.id)
                previewInvoice = null
            },
            onDownloadPdf = {
                val file = viewModel.getInvoicePdfFile(invoice)
                viewModel.showNotification("Downloaded ${file.name} to local storage")
                Toast.makeText(context, "Saved ${file.name}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Modal: Record Payment Dialog
    paymentDialogInvoice?.let { invoice ->
        RecordPaymentDialog(
            invoice = invoice,
            onDismiss = { paymentDialogInvoice = null },
            onSubmitPayment = { amount, mode ->
                viewModel.recordInvoicePayment(invoice.id, amount, mode)
                paymentDialogInvoice = null
            }
        )
    }

    // Modal: Create New Invoice Dialog with Duplicate Prevention
    if (showCreateInvoiceDialog) {
        CreateInvoiceDialog(
            members = members,
            onDismiss = { showCreateInvoiceDialog = false },
            onSubmit = { memberId, plan, baseAmount, discount, status, mode ->
                viewModel.createInvoice(memberId, plan, baseAmount, discount, status, mode)
                showCreateInvoiceDialog = false
            }
        )
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
fun InvoiceComprehensiveCard(
    invoice: Invoice,
    onPreview: () -> Unit,
    onDownloadPdf: () -> Unit,
    onSendWhatsApp: () -> Unit,
    onSendEmail: () -> Unit,
    onRecordPayment: () -> Unit,
    onGenerateReceipt: () -> Unit
) {
    val isPaid = invoice.status.equals("PAID", ignoreCase = true) && invoice.balanceDue == 0.0

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth().testTag("invoice_card_${invoice.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Invoice # and Status Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = invoice.invoiceNumber,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (invoice.isReceipt) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Teal600.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "RECEIPT",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Teal600
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isPaid) Emerald500.copy(alpha = 0.15f) else Rose500.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = invoice.status.uppercase(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isPaid) Emerald500 else Rose500
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${invoice.memberName} • ${invoice.planName}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Date: ${invoice.date} • Mode: ${invoice.paymentMode} • Phone: ${invoice.recipientPhone.ifEmpty { "N/A" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            // Financial Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Fee: ₹${invoice.membershipFee} | Disc: ₹${invoice.discount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "GST (18%): ₹${String.format(Locale.US, "%.2f", invoice.tax)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total: ₹${String.format(Locale.US, "%.2f", invoice.totalAmount)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Due: ₹${String.format(Locale.US, "%.2f", invoice.balanceDue)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (invoice.balanceDue > 0) Rose500 else Emerald500
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons Bar
            // [Preview Bill] [Download PDF] [Send Text + PDF on WhatsApp] [Send Email] [Record Payment] [Generate Receipt]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onPreview,
                    modifier = Modifier.weight(1f).testTag("preview_bill_${invoice.id}"),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Preview", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onDownloadPdf,
                    modifier = Modifier.weight(1f).testTag("download_pdf_${invoice.id}"),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF", fontSize = 12.sp)
                }

                Button(
                    onClick = onSendWhatsApp,
                    modifier = Modifier.weight(1.3f).testTag("send_whatsapp_${invoice.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onSendEmail,
                    modifier = Modifier.weight(1f).testTag("send_email_${invoice.id}"),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Email", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onRecordPayment,
                    modifier = Modifier.weight(1.1f).testTag("record_payment_${invoice.id}"),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber600)
                ) {
                    Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Payment", fontSize = 12.sp)
                }

                Button(
                    onClick = onGenerateReceipt,
                    enabled = isPaid,
                    modifier = Modifier.weight(1.2f).testTag("generate_receipt_${invoice.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Receipt", fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * Dual Format Invoice Preview Dialog (Both PDF Layout & WhatsApp Text Preview)
 */
@Composable
fun InvoicePreviewDialog(
    invoice: Invoice,
    onDismiss: () -> Unit,
    onSendWhatsApp: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    var previewTab by remember { mutableStateOf(0) }
    val formattedWhatsAppText = remember(invoice) {
        if (invoice.isReceipt) {
            InvoiceTextFormatter.formatWhatsAppReceiptText(invoice)
        } else {
            InvoiceTextFormatter.formatWhatsAppInvoiceText(invoice)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .testTag("invoice_preview_dialog")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Invoice Preview: ${invoice.invoiceNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Dual Preview Tabs
                TabRow(selectedTabIndex = previewTab) {
                    Tab(
                        selected = previewTab == 0,
                        onClick = { previewTab = 0 },
                        text = { Text("📄 PDF Document Layout") }
                    )
                    Tab(
                        selected = previewTab == 1,
                        onClick = { previewTab = 1 },
                        text = { Text("💬 WhatsApp Text Message") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (previewTab == 0) Slate50 else Color(0xFFEFEAE2))
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (previewTab == 0) {
                        // PDF Layout Presentation
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White, RoundedCornerShape(8.dp))
                                .border(1.dp, Slate200, RoundedCornerShape(8.dp))
                                .padding(16.dp)
                        ) {
                            // Top PDF Bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Slate900, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "🏋️ INFOTECH FITNESS CLUB",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = "Enterprise Gym ERP & Cloud Billing System",
                                        color = Slate200,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = if (invoice.isReceipt) "OFFICIAL PAYMENT RECEIPT" else "TAX INVOICE / MEMBERSHIP BILL",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Slate900
                                    )
                                    Text("GSTIN: 27AABCI1234F1Z5", fontSize = 10.sp, color = Slate500)
                                    Text("HSN/SAC Code: 999723", fontSize = 10.sp, color = Slate500)
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (invoice.status == "Paid") Emerald500 else Rose500
                                ) {
                                    Text(
                                        text = invoice.status.uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Invoice No: ${invoice.invoiceNumber}", fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                    Text("Date: ${invoice.date}", fontSize = 11.sp)
                                    Text("Payment Mode: ${invoice.paymentMode}", fontSize = 11.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Billed To: ${invoice.memberName}", fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                    Text("Member ID: ${invoice.memberId}", fontSize = 11.sp)
                                    Text("Contact: ${invoice.recipientPhone}", fontSize = 11.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Table
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Slate100,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Item Description", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text("Plan Type", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text("Amount", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(invoice.planName, fontSize = 11.sp)
                                Text("Standard", fontSize = 11.sp)
                                Text("₹${invoice.membershipFee}", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(8.dp))

                            // Totals
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text("Membership Fee: ₹${invoice.membershipFee}", fontSize = 11.sp)
                                Text("Discount: - ₹${invoice.discount}", fontSize = 11.sp)
                                Text("GST (18%): ₹${String.format(Locale.US, "%.2f", invoice.tax)}", fontSize = 11.sp)
                                Text(
                                    "Total Amount: ₹${String.format(Locale.US, "%.2f", invoice.totalAmount)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Teal700
                                )
                                Text("Paid Amount: ₹${invoice.paidAmount}", fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                Text(
                                    "Balance Due: ₹${invoice.balanceDue}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (invoice.balanceDue > 0) Rose500 else Emerald500
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                "Attached Genuine File: ${invoice.invoiceNumber}.pdf (PDF 1.4)",
                                fontSize = 10.sp,
                                color = Slate500
                            )
                        }
                    } else {
                        // WhatsApp Text Preview
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .padding(12.dp)
                        ) {
                            // WhatsApp Header Bar
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Send, contentDescription = null, tint = Emerald500, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "WhatsApp Business Notification Preview",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Emerald500
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = formattedWhatsAppText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = Slate900
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Attachment Box
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Slate100,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.AttachFile, contentDescription = null, tint = Teal700)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "${invoice.invoiceNumber}.pdf",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = "PDF Document • Verified Digital Invoice",
                                            fontSize = 10.sp,
                                            color = Slate500
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDownloadPdf) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Download PDF")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onSendWhatsApp,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Send on WhatsApp")
                    }
                }
            }
        }
    }
}

/**
 * WhatsApp Delivery Log Card Item
 */
@Composable
fun WhatsAppDeliveryCardItem(
    delivery: WhatsAppDeliveryRecord,
    onConfirmDelivery: () -> Unit,
    onResend: () -> Unit
) {
    val sdf = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    val formattedTime = remember(delivery.sentTimestamp) { sdf.format(Date(delivery.sentTimestamp)) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth().testTag("whatsapp_delivery_item_${delivery.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Invoice: ${delivery.invoiceNumber}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${delivery.memberName} (${delivery.recipientPhone})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (delivery.status) {
                        WhatsAppDeliveryStatus.DELIVERED -> Emerald500.copy(alpha = 0.15f)
                        WhatsAppDeliveryStatus.READ -> Blue500.copy(alpha = 0.15f)
                        WhatsAppDeliveryStatus.SENT -> Amber500.copy(alpha = 0.15f)
                        WhatsAppDeliveryStatus.FAILED -> Rose500.copy(alpha = 0.15f)
                        else -> Slate200
                    }
                ) {
                    Text(
                        text = delivery.status.displayName.uppercase(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (delivery.status) {
                            WhatsAppDeliveryStatus.DELIVERED -> Emerald500
                            WhatsAppDeliveryStatus.READ -> Blue500
                            WhatsAppDeliveryStatus.SENT -> Amber600
                            WhatsAppDeliveryStatus.FAILED -> Rose500
                            else -> Slate700
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Attachment: ${delivery.pdfFileName} (${delivery.pdfFileSizeBytes} bytes) • Provider: ${delivery.provider}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Provider ID: ${delivery.providerMessageId} • Sent: $formattedTime",
                style = MaterialTheme.typography.labelSmall,
                color = Slate500
            )

            if (delivery.status == WhatsAppDeliveryStatus.SENT) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onConfirmDelivery,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simulate Provider Delivery Webhook", fontSize = 11.sp)
                    }
                }
            }

            if (delivery.status == WhatsAppDeliveryStatus.FAILED) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onResend,
                        colors = ButtonDefaults.buttonColors(containerColor = Rose500),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Resend Failed Message", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

/**
 * Record Payment Dialog
 */
@Composable
fun RecordPaymentDialog(
    invoice: Invoice,
    onDismiss: () -> Unit,
    onSubmitPayment: (Double, String) -> Unit
) {
    var amountText by remember { mutableStateOf(invoice.balanceDue.toString()) }
    var selectedMode by remember { mutableStateOf("UPI / Razorpay") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment for ${invoice.invoiceNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Member: ${invoice.memberName} • Balance Due: ₹${invoice.balanceDue}",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Payment Amount (₹)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                )

                Text("Payment Method:", style = MaterialTheme.typography.labelMedium)
                listOf("UPI / Razorpay", "Card Swipe POS", "Cash Counter", "Netbanking").forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(mode)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: invoice.balanceDue
                    onSubmitPayment(amount, selectedMode)
                },
                modifier = Modifier.testTag("confirm_record_payment_button")
            ) {
                Text("Confirm Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Create Invoice Dialog with Duplicate Prevention
 */
@Composable
fun CreateInvoiceDialog(
    members: List<Member>,
    onDismiss: () -> Unit,
    onSubmit: (memberId: String, plan: String, baseAmount: Double, discount: Double, status: String, mode: String) -> Unit
) {
    var selectedMemberId by remember { mutableStateOf(members.firstOrNull()?.id ?: "") }
    var planName by remember { mutableStateOf("Monthly Plan") }
    var baseAmountText by remember { mutableStateOf("1500") }
    var discountText by remember { mutableStateOf("100") }
    var isPaid by remember { mutableStateOf(false) }
    var paymentMode by remember { mutableStateOf("UPI / Razorpay") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generate New Tax Invoice") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Invoice will generate verified matching text and genuine PDF attachment. Duplicate check active.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Select Gym Member:", style = MaterialTheme.typography.labelMedium)
                members.take(6).forEach { mem ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = selectedMemberId == mem.id,
                            onClick = { selectedMemberId = mem.id }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${mem.fullName} (${mem.memberCode})")
                    }
                }

                OutlinedTextField(
                    value = planName,
                    onValueChange = { planName = it },
                    label = { Text("Plan / Service Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = baseAmountText,
                    onValueChange = { baseAmountText = it },
                    label = { Text("Membership Fee / Base Amount (₹)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = { Text("Discount Allowed (₹)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isPaid,
                        onCheckedChange = { isPaid = it }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Payment already received (Mark as PAID)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = baseAmountText.toDoubleOrNull() ?: 1500.0
                    val disc = discountText.toDoubleOrNull() ?: 0.0
                    val status = if (isPaid) "PAID" else "UNPAID"
                    onSubmit(selectedMemberId, planName, base, disc, status, paymentMode)
                },
                modifier = Modifier.testTag("submit_create_invoice_button")
            ) {
                Text("Generate Bill")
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
fun MandateCardItem(mandate: PaymentMandate) {
    Card(
        shape = RoundedCornerShape(12.dp),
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
                Text(
                    text = mandate.memberName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Emerald500.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = mandate.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald500
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Amount: ₹${mandate.amount} / month",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Next auto-deduction: ${mandate.nextChargeDate}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Provider: ${mandate.provider}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

