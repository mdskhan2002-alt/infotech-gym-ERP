# INFOTECH GYM ERP — MULTI-TENANT SAAS

## Overview
**Infotech Gym ERP** is a modern, modular, enterprise-grade Gym Management CRM & ERP SaaS built for fitness clubs, franchise chains, and boutique fitness studios. It is engineered with a strict phased development roadmap (P0–P5), zero-trust multi-tenant isolation, role-based access control (RBAC), Jetpack Compose Material 3 UI, and offline-first local persistence with cloud-ready architecture.

---

## Key Features

### 1. Automatic WhatsApp Bill Delivery (P1 Payment & Billing Automation)
- **Verified Dual-Format Invoicing**: Generates both an exact-matching plain-text WhatsApp notification and an official, byte-verifiable PDF invoice document (PDF 1.4 standard) from the same verified record.
- **Official WhatsApp Business Platform (Cloud API)**:
  - Dispatches bills and receipts directly to member phone numbers.
  - Sends the text invoice body and attaches the genuine `.pdf` document file.
  - Tracks the complete message lifecycle: `PENDING` ➔ `SENT` (with official provider `wamid` ID) ➔ `DELIVERED` ➔ `READ` / `FAILED`.
- **Strict Delivery Confirmation**: The dashboard never assumes or claims successful delivery without provider delivery confirmation via webhook callbacks.
- **Accidental Duplicate Invoice Prevention**: Enforces idempotency and active billing-cycle checks preventing double billing for the same member, plan, and billing date.
- **Payment Receipts Compliance**: Strictly enforces the rule: *Never send an unpaid invoice as a payment receipt*. Unpaid and partial invoices cannot be issued as receipts until balance due is zero.
- **Staff Resend Capabilities**: Authorized staff (Owners, Managers, Accountants, Receptionists) can resend failed messages with automated retry counting.
- **Member Consent & Communication Preferences**: Validates member opt-in consent before dispatching WhatsApp notifications.
- **Dashboard Action Center**:
  - `[Preview Bill]`: Live dual-pane preview of the PDF layout and WhatsApp chat message.
  - `[Download PDF]`: Exports genuine `.pdf` documents to local storage.
  - `[Send Text + PDF on WhatsApp]`: Dispatches real-time bill notifications with attachment.
  - `[Send Email]`: Dispatches email notifications with attached PDF.
  - `[Record Payment]`: Records partial or full payments (UPI, Card, Netbanking, Cash).
  - `[Generate Receipt]`: Issues official payment receipt once an invoice is fully cleared.

### 2. P0 Foundation & MVP Core
- **Multi-Tenant Isolation**: Strict organization scoping (`orgId`) across all members, leads, turnstile attendance records, invoices, and audit logs.
- **Role-Based Access Control (RBAC)**: Centralized authorization matrix (`RolePermissionManager`) defining least-privilege permissions for Super Admin, Gym Owner, Branch Manager, Receptionist, Trainer, Accountant, and Member.
- **Turnstile Physical Access & Check-In**: Member pass evaluation (`MembershipStatusManager`) with instant QR token check-in.
- **Local Room Database with Encrypted Backup & Disaster Recovery**: Cryptographic SHA-256 backup generation with cross-tenant restore rejection.

### 3. P2 Customer Experience & Member Portal
- Self-service member portal with secure HMAC-authenticated API service (`MemberPortalApiService`).
- Individual membership status, check-in history, digital QR pass, and billing records.

---

## WhatsApp Message Template

```
🏋️ INFOTECH FITNESS CLUB
Your Gym Membership Bill

Invoice No: GYM-INV-2026-0001
Member: Rahul Kumar
Membership: Monthly Plan
Invoice Date: 19 October 2026

Membership Fee: ₹1,500
Discount: ₹100
Total Amount: ₹1,400
Paid Amount: ₹0
Balance Due: ₹1,400

Payment Status: UNPAID

Your detailed invoice is attached as a PDF.

Thank you for choosing our gym!
```

---

## Testing & Quality Assurance
Run all automated unit, security, and Robolectric JVM tests via Gradle:
```bash
gradle :app:testDebugUnitTest
```
Test suites include:
- `WhatsAppBillingTest`: Validates PDF generation, WhatsApp text formatting, duplicate prevention, delivery tracking, receipt rules, and consent verification.
- `P0FoundationTest`: Validates multi-tenant isolation, RBAC matrix, and database backup/restore procedures.
- `GymErpUnitTest` & `AuthUnitTest`: Validates member lifecycle and state machines.
