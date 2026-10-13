# INFOTECH GYM ERP — SECURITY & COMPLIANCE

## 1. Zero-Trust Multi-Tenant Isolation
- Never rely on client-supplied `orgId` parameters without server-side validation against verified session claims.
- Organization data boundaries enforced at every query level.

## 2. Authentication & Authorization
- Identity powered by Firebase Authentication with Google Identity / Credential Manager.
- Role-Based Access Control (RBAC) enforced on both client screens and backend APIs.

## 3. Financial Data & Payment Integrity
- Sensitive banking credentials (card CVVs, UPI PINs, bank passwords) are never stored or logged.
- Webhooks must verify cryptographic signatures before mutating payment records.
- All payment mutations use idempotency keys to prevent duplicate transactions.

## 4. Physical Access & QR Token Security
- QR codes generated for facility access carry revocable tokens, not plain-text personal credentials or passwords.
- Real-time validity verification prevents expired or suspended members from entry.
