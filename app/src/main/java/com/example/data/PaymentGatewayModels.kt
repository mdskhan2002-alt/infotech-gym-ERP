package com.example.data

import java.io.Serializable

enum class PaymentCollectionMode(val label: String, val description: String) {
    DIRECT_GATEWAY(
        "Direct Gym Gateway",
        "Payments settle directly into the gym's connected gateway account (Razorpay, Cashfree). Gym is merchant of record."
    ),
    CENTRALIZED_COLLECTION(
        "Infotech Centralized Collection",
        "Operates through provider-approved marketplace/connected account model. Includes automated platform fee splitting and consolidated settlements."
    )
}

enum class GatewayProvider(val displayName: String) {
    RAZORPAY("Razorpay"),
    CASHFREE("Cashfree Payments"),
    CUSTOM_MODULAR("Custom Modular Gateway")
}

enum class SettlementStatus(val label: String) {
    PENDING_SETTLEMENT("Pending Settlement"),
    SETTLED("Settled to Bank"),
    ON_HOLD("On Hold (Review)"),
    DISPUTED("Disputed / Chargeback"),
    REVERSED("Reversed")
}

enum class PaymentTransactionStatus(val label: String) {
    PENDING("Pending Authorization"),
    SUCCESS("Payment Captured"),
    FAILED("Payment Failed"),
    REFUNDED("Fully Refunded"),
    PARTIALLY_REFUNDED("Partially Refunded")
}

enum class MandateStatus(val label: String) {
    PENDING_AUTH("Pending Member Authorization"),
    ACTIVE("Active & Auto-Debit Ready"),
    FAILED("Authorization Failed"),
    CANCELLED("Cancelled by Member/Staff"),
    EXPIRED("Expired")
}

data class PaymentGatewayAccount(
    val id: String,
    val orgId: String,
    val provider: GatewayProvider,
    val merchantId: String,
    val keyId: String,
    val keySecretMasked: String,
    val webhookSecret: String,
    val isLiveMode: Boolean = false,
    val isConnected: Boolean = true,
    val connectedAt: String,
    val bankAccountLast4: String = "4812"
) : Serializable

data class PaymentModelSettings(
    val orgId: String,
    val selectedMode: PaymentCollectionMode = PaymentCollectionMode.DIRECT_GATEWAY,
    val isCentralizedEligible: Boolean = false,
    val kycVerified: Boolean = false,
    val kycDocumentsSubmitted: Boolean = false,
    val connectedAccountId: String? = null,
    val directGatewayProvider: GatewayProvider = GatewayProvider.RAZORPAY,
    val activePaymentInProgress: Boolean = false,
    val notes: String = "Direct gateway configured. Centralized collection requires platform admin approval."
) : Serializable

data class PlatformFeeConfig(
    val fixedFeePerTxn: Double = 5.0, // ₹5 flat platform maintenance fee
    val percentageFee: Double = 1.5,   // 1.5% platform facilitation fee
    val taxRateOnFee: Double = 0.18,   // 18% GST on platform service fees
    val isFeeDeductedAtSource: Boolean = true
) : Serializable

data class PlatformFeeCalculation(
    val grossAmount: Double,
    val fixedFee: Double,
    val percentageFeeAmount: Double,
    val totalPlatformFee: Double,
    val taxOnPlatformFee: Double,
    val netPlatformFeeWithTax: Double,
    val providerEstimatedCharge: Double,
    val gymPayableAmount: Double
) : Serializable

data class PaymentAttempt(
    val attemptId: String,
    val idempotencyKey: String,
    val orgId: String,
    val invoiceId: String,
    val invoiceNumber: String,
    val memberId: String,
    val memberName: String,
    val amount: Double,
    val currency: String = "INR",
    val collectionMode: PaymentCollectionMode,
    val provider: GatewayProvider,
    val status: PaymentTransactionStatus,
    val providerOrderId: String? = null,
    val providerPaymentId: String? = null,
    val createdAt: String,
    val completedAt: String? = null,
    val errorMessage: String? = null
) : Serializable

data class PaymentTransaction(
    val transactionId: String,
    val idempotencyKey: String,
    val orgId: String,
    val branchId: String,
    val invoiceId: String,
    val invoiceNumber: String,
    val memberId: String,
    val memberName: String,
    val amount: Double,
    val currency: String = "INR",
    val collectionMode: PaymentCollectionMode,
    val provider: GatewayProvider,
    val providerPaymentId: String,
    val providerOrderId: String,
    val status: PaymentTransactionStatus,
    val platformFee: PlatformFeeCalculation?,
    val settlementStatus: SettlementStatus,
    val settlementBatchId: String? = null,
    val settledAt: String? = null,
    val paidAt: String,
    val paymentMethod: String = "UPI / Netbanking",
    val receiptNumber: String? = null,
    val whatsappSent: Boolean = false,
    val refundedAmount: Double = 0.0
) : Serializable

data class RefundRecord(
    val refundId: String,
    val transactionId: String,
    val orgId: String,
    val invoiceNumber: String,
    val refundAmount: Double,
    val reason: String,
    val status: String = "SUCCESS",
    val providerRefundId: String,
    val initiatedBy: String,
    val timestamp: String,
    val feeAdjusted: Double = 0.0
) : Serializable

data class SettlementRecord(
    val settlementId: String,
    val orgId: String,
    val collectionMode: PaymentCollectionMode,
    val batchReference: String,
    val grossCollected: Double,
    val totalPlatformFees: Double,
    val totalRefundsDeducted: Double,
    val netSettlementAmount: Double,
    val destinationAccount: String,
    val status: SettlementStatus,
    val initiatedAt: String,
    val settledAt: String? = null,
    val utrNumber: String? = null
) : Serializable

data class ReconciliationEntry(
    val entryId: String,
    val orgId: String,
    val invoiceNumber: String,
    val internalAmount: Double,
    val gatewayReportedAmount: Double,
    val discrepancy: Double,
    val isMatched: Boolean,
    val notes: String,
    val verifiedAt: String
) : Serializable

data class RecurringMandate(
    val mandateId: String,
    val orgId: String,
    val memberId: String,
    val memberName: String,
    val planName: String,
    val collectionMode: PaymentCollectionMode,
    val provider: GatewayProvider,
    val providerMandateId: String,
    val maxAmount: Double,
    val billingFrequency: String = "MONTHLY",
    val status: MandateStatus,
    val authMethod: String = "UPI_AUTOPAY",
    val nextBillingDate: String,
    val createdAt: String,
    val lastChargedAt: String? = null,
    val totalChargesCount: Int = 0
) : Serializable

data class PaymentWebhookEvent(
    val eventId: String,
    val provider: GatewayProvider,
    val eventType: String,
    val payloadJson: String,
    val signature: String,
    val isSignatureValid: Boolean,
    val processed: Boolean,
    val processedAt: String? = null,
    val errorMessage: String? = null
) : Serializable

data class PaymentAuditLog(
    val logId: String,
    val orgId: String,
    val userId: String,
    val action: String,
    val details: String,
    val timestamp: String,
    val ipAddress: String = "127.0.0.1"
) : Serializable
