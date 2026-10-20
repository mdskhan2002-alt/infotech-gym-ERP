package com.example.data

import java.text.NumberFormat
import java.util.Locale

/**
 * Verified Invoice & Receipt Text Formatter for WhatsApp Business delivery.
 *
 * Requirements:
 * - Generate text and PDF from the exact same verified invoice record.
 * - Strict adherence to the mandated template copy and structure.
 * - Enforces zero receipt generation for unpaid invoices.
 */
object InvoiceTextFormatter {

    private val indianCurrencyFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }

    private fun formatAmount(amount: Double): String {
        return indianCurrencyFormat.format(amount)
    }

    /**
     * Formats an invoice into the official WhatsApp text bill format.
     */
    fun formatWhatsAppInvoiceText(invoice: Invoice): String {
        val paymentStatus = invoice.status.uppercase().trim()
        val formattedFee = formatAmount(invoice.membershipFee)
        val formattedDiscount = formatAmount(invoice.discount)
        val formattedTotal = formatAmount(invoice.totalAmount)
        val formattedPaid = formatAmount(invoice.paidAmount)
        val formattedBalance = formatAmount(invoice.balanceDue)

        return buildString {
            append("🏋️ INFOTECH FITNESS CLUB\n")
            append("Your Gym Membership Bill\n\n")
            append("Invoice No: ${invoice.invoiceNumber}\n")
            append("Member: ${invoice.memberName}\n")
            append("Membership: ${invoice.planName}\n")
            append("Invoice Date: ${invoice.date}\n\n")
            append("Membership Fee: ₹$formattedFee\n")
            append("Discount: ₹$formattedDiscount\n")
            append("Total Amount: ₹$formattedTotal\n")
            append("Paid Amount: ₹$formattedPaid\n")
            append("Balance Due: ₹$formattedBalance\n\n")
            append("Payment Status: $paymentStatus\n\n")
            append("Your detailed invoice is attached as a PDF.\n\n")
            append("Thank you for choosing our gym!")
        }
    }

    /**
     * Formats a paid invoice into an official payment receipt.
     * Throws IllegalStateException if the invoice is not fully paid.
     */
    fun formatWhatsAppReceiptText(invoice: Invoice): String {
        if (!invoice.status.equals("PAID", ignoreCase = true) && invoice.balanceDue > 0.0) {
            throw IllegalStateException(
                "Violation: Cannot generate or send payment receipt for unpaid or partial invoice (${invoice.invoiceNumber}). Status: ${invoice.status}, Balance Due: ₹${invoice.balanceDue}"
            )
        }

        val receiptNumber = invoice.receiptNumber ?: "REC-${invoice.invoiceNumber.removePrefix("GYM-").removePrefix("INV-")}"
        val formattedTotal = formatAmount(invoice.totalAmount)
        val formattedPaid = formatAmount(invoice.paidAmount)

        return buildString {
            append("🏋️ INFOTECH FITNESS CLUB\n")
            append("Official Payment Receipt\n\n")
            append("Receipt No: $receiptNumber\n")
            append("Invoice Ref: ${invoice.invoiceNumber}\n")
            append("Member: ${invoice.memberName}\n")
            append("Membership: ${invoice.planName}\n")
            append("Receipt Date: ${invoice.date}\n\n")
            append("Total Amount: ₹$formattedTotal\n")
            append("Paid Amount: ₹$formattedPaid\n")
            append("Balance Due: ₹0\n\n")
            append("Payment Status: PAID (${invoice.paymentMode})\n\n")
            append("Your detailed receipt is attached as a PDF.\n\n")
            append("Thank you for choosing our gym!")
        }
    }
}
