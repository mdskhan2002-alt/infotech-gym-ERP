# INFOTECH GYM ERP — VERSIONED REST & WEBHOOK API SPECIFICATION

## 1. Overview & Conventions
- Base Path: `/api/v1`
- Content Type: `application/json`
- Authentication: Bearer JWT (Firebase Auth / Custom API Key for Turnstiles)
- Multi-Tenancy: Extracted via verified JWT claims (`tenant_id`, `branch_id`).

---

## 2. Endpoints

### 2.1 Members
- `GET /api/v1/members`: List members with status and branch filter.
- `POST /api/v1/members`: Register a member and generate initial invoice.
- `GET /api/v1/members/{id}`: Detailed member profile with attendance history.
- `POST /api/v1/members/{id}/renew`: Extend membership with selected plan.

### 2.2 Turnstiles & Access Verification
- `POST /api/v1/turnstile/verify`:
  - Request: `{ "qr_token": "string", "turnstile_id": "string", "branch_id": "string" }`
  - Response: `{ "access_granted": boolean, "member_name": "string", "status": "ACTIVE|EXPIRED|FROZEN", "reason": "string" }`

### 2.3 Sales CRM & Leads
- `GET /api/v1/leads`: Retrieve sales pipeline leads.
- `POST /api/v1/leads`: Ingest new enquiry (walk-in, website, social).
- `PATCH /api/v1/leads/{id}/stage`: Transition stage (`TRIAL_BOOKED`, `CONVERTED`, etc.).

### 2.4 Billing & Payments
- `GET /api/v1/invoices`: Retrieve tenant tax invoices.
- `POST /api/v1/mandates`: Register Razorpay UPI AutoPay mandate.
- `POST /api/v1/webhooks/razorpay`: Idempotent payment webhook receiver.

### 2.5 AI Advisor
- `POST /api/v1/ai/query`:
  - Request: `{ "prompt": "string", "scope": "BRANCH|ORGANIZATION" }`
  - Response: `{ "summary": "string", "recommendations": [ "string" ], "confidence": 0.95 }`
