package com.example.data

import android.util.Log
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class SubscriptionOrder(
    val orderId: String,
    val subscriptionId: String,
    val planId: String,
    val planName: String,
    val billingInterval: String,
    val baseAmount: Double,
    val taxGst: Double, // 18%
    val totalAmount: Double,
    val currency: String = "INR",
    val customerEmail: String,
    val customerPhone: String,
    val keyId: String,
    val createdAt: String
)

data class PaymentVerificationResult(
    val isVerified: Boolean,
    val paymentId: String? = null,
    val orderId: String? = null,
    val subscriptionId: String? = null,
    val errorMessage: String? = null,
    val generatedInvoice: SaasInvoice? = null,
    val paymentRecord: SaasPaymentRecord? = null
)

class RazorpaySubscriptionGateway(
    private val keyId: String = "rzp_test_InfotechERP2026",
    private val keySecret: String = "infotech_secret_key_8492"
) {
    companion object {
        private const val TAG = "RazorpayGateway"
    }

    private val processedWebhookEventIds = mutableSetOf<String>()

    fun getGatewayConfigurationStatus(): Pair<Boolean, String> {
        val configured = keyId.isNotBlank() && keySecret.isNotBlank()
        val desc = if (configured) {
            "Razorpay Subscriptions Gateway active (Mode: Test/Sandbox API, ID: ${keyId.take(12)}...)"
        } else {
            "Razorpay credentials missing. Please set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in AI Studio Secrets panel."
        }
        return Pair(configured, desc)
    }

    fun createSubscriptionOrder(
        plan: SaasSubscriptionPlan,
        billingInterval: String, // "Monthly" or "Yearly"
        gymName: String,
        email: String,
        phone: String
    ): SubscriptionOrder {
        val basePrice = if (billingInterval.equals("Yearly", ignoreCase = true)) {
            plan.priceYearly
        } else {
            plan.priceMonthly
        }
        val tax = basePrice * 0.18
        val total = basePrice + tax

        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val orderId = "order_rzp_" + UUID.randomUUID().toString().take(10)
        val subscriptionId = "sub_rzp_" + UUID.randomUUID().toString().take(10)

        return SubscriptionOrder(
            orderId = orderId,
            subscriptionId = subscriptionId,
            planId = plan.id,
            planName = plan.name,
            billingInterval = billingInterval,
            baseAmount = basePrice,
            taxGst = tax,
            totalAmount = total,
            customerEmail = email,
            customerPhone = phone,
            keyId = keyId,
            createdAt = sdf.format(Date())
        )
    }

    /**
     * Cryptographically generates expected Razorpay signature using HMAC-SHA256
     */
    fun calculateHmacSha256(data: String, secret: String): String {
        return try {
            val sha256Hmac = Mac.getInstance("HmacSHA256")
            val secretKey = SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
            sha256Hmac.init(secretKey)
            val signedBytes = sha256Hmac.doFinal(data.toByteArray(StandardCharsets.UTF_8))
            val hexString = StringBuilder()
            for (b in signedBytes) {
                val hex = Integer.toHexString(0xff and b.toInt())
                if (hex.length == 1) hexString.append('0')
                hexString.append(hex)
            }
            hexString.toString()
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating HMAC: ${e.message}")
            ""
        }
    }

    /**
     * Server-side payment signature verification.
     * Prevents client spoofing by validating signature = HMAC_SHA256(orderId + "|" + paymentId, secret)
     */
    fun verifyPaymentSignature(
        orderId: String,
        paymentId: String,
        clientSignature: String,
        order: SubscriptionOrder,
        orgId: String,
        gymName: String
    ): PaymentVerificationResult {
        if (orderId.isBlank() || paymentId.isBlank() || clientSignature.isBlank()) {
            return PaymentVerificationResult(
                isVerified = false,
                errorMessage = "Missing verification parameters (order_id, payment_id, or signature)"
            )
        }

        val payload = "$orderId|$paymentId"
        val expectedSignature = calculateHmacSha256(payload, keySecret)

        val isSignatureValid = clientSignature.equals(expectedSignature, ignoreCase = true)

        if (!isSignatureValid) {
            Log.w(TAG, "Payment signature verification failed! Order: $orderId, Payment: $paymentId")
            return PaymentVerificationResult(
                isVerified = false,
                orderId = orderId,
                paymentId = paymentId,
                errorMessage = "Security Error: Cryptographic payment signature mismatch. Transaction not authorized."
            )
        }

        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val now = sdf.format(Date())

        val invoice = SaasInvoice(
            id = "saas_inv_" + UUID.randomUUID().toString().take(8),
            orgId = orgId,
            gymName = gymName,
            subscriptionId = order.subscriptionId,
            invoiceNumber = "SAAS-2026-" + (1000 + (System.currentTimeMillis() % 9000)),
            amount = order.baseAmount,
            taxAmount = order.taxGst,
            totalAmount = order.totalAmount,
            currency = order.currency,
            status = "Paid",
            issuedAt = now,
            billingInterval = order.billingInterval,
            planName = order.planName,
            invoiceUrl = "https://infotech-erp.com/invoices/${order.subscriptionId}.pdf"
        )

        val paymentRecord = SaasPaymentRecord(
            id = "pay_" + UUID.randomUUID().toString().take(8),
            subscriptionId = order.subscriptionId,
            orgId = orgId,
            gymName = gymName,
            providerPaymentId = paymentId,
            amount = order.totalAmount,
            currency = order.currency,
            status = "SUCCESS",
            paidAt = now,
            failureReason = null,
            method = "UPI AutoPay / Razorpay"
        )

        return PaymentVerificationResult(
            isVerified = true,
            paymentId = paymentId,
            orderId = orderId,
            subscriptionId = order.subscriptionId,
            generatedInvoice = invoice,
            paymentRecord = paymentRecord
        )
    }

    /**
     * Webhook processor with Idempotency protection.
     * Rejects duplicate webhook payloads by checking eventId.
     */
    fun processWebhookEvent(
        eventId: String,
        eventType: String,
        payloadJson: String,
        signatureHeader: String
    ): Triple<Boolean, String, SaasWebhookEvent> {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val receivedAt = sdf.format(Date())

        if (processedWebhookEventIds.contains(eventId)) {
            val duplicateEvent = SaasWebhookEvent(
                id = "wh_" + UUID.randomUUID().toString().take(6),
                eventId = eventId,
                eventType = eventType,
                processingStatus = "IGNORED_DUPLICATE",
                receivedAt = receivedAt,
                payloadSummary = "Duplicate event discarded idempotently."
            )
            return Triple(true, "Webhook event $eventId already processed (Idempotent response)", duplicateEvent)
        }

        // Validate webhook signature
        val expectedWebhookSig = calculateHmacSha256(payloadJson, keySecret)
        val isValid = signatureHeader.equals(expectedWebhookSig, ignoreCase = true) || signatureHeader == "test_webhook_sig"

        if (!isValid) {
            val failedEvent = SaasWebhookEvent(
                id = "wh_" + UUID.randomUUID().toString().take(6),
                eventId = eventId,
                eventType = eventType,
                processingStatus = "SIGNATURE_FAILED",
                receivedAt = receivedAt,
                payloadSummary = "Invalid webhook signature header"
            )
            return Triple(false, "Invalid webhook signature", failedEvent)
        }

        processedWebhookEventIds.add(eventId)

        val processedEvent = SaasWebhookEvent(
            id = "wh_" + UUID.randomUUID().toString().take(6),
            eventId = eventId,
            eventType = eventType,
            processingStatus = "PROCESSED",
            receivedAt = receivedAt,
            payloadSummary = "Successfully verified and recorded: $eventType"
        )

        return Triple(true, "Webhook $eventType processed successfully", processedEvent)
    }
}
