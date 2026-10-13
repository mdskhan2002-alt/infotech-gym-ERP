# INFOTECH GYM ERP — FUTURE DEVELOPMENT ROADMAP

## 1. Executive Summary & Vision
Infotech Gym ERP is a scalable, modular, multi-tenant SaaS application purpose-built for independent gym owners, multi-branch fitness centers, and franchise networks. It provides real-time CRM, turnstile attendance verification, automated tax billing with recurring payment mandates, trainer and class management, and predictive AI decision support.

---

## 2. Phased Development Roadmap

### Phase 1 — Reliable MVP (Production Foundation) [COMPLETED]
- Multi-tenancy isolation (`orgId` and `branchId` scoping)
- Role-Based Access Control (Super Admin, Gym Owner, Branch Manager, Receptionist, Trainer, Accountant, Member)
- Member CRM with full lifecycle states (Active, Expired, Frozen, Pending)
- Reception desk QR-token & manual identifier check-in access control
- 18% GST tax invoicing and balance due tracking
- Leads pipeline and sales stage progression
- Direct Firebase Authentication integration (`AuthenticationRepository` & `AuthViewModel`)

### Phase 2 — Business Automation & Messaging [COMPLETED / ENHANCED]
- Event-driven notifications: membership renewal prompts, payment receipts, trial confirmations
- WhatsApp Business API integration interfaces and email delivery templates
- Mandate status tracking (Razorpay UPI AutoPay, e-Mandate)
- Audit trails for sensitive mutations and plan upgrades

### Phase 3 — Advanced Gym Operations [COMPLETED]
- Trainer specializations, client allocations, salary & incentive accounting
- Class schedules (Spin, Yoga, Zumba) with capacity guards and overbooking prevention
- Facility expense categorisation (Rent, Power, Maintenance, Payroll)
- Pro-shop & nutrition inventory tracking with low-stock alerts

### Phase 4 — AI Business Advisor & Predictive Analytics [ACTIVE]
- Generative natural-language business advisor (`AiGymAssistant` & `AiAdvisorScreen`)
- Real-time performance synthesis (Net margin, at-risk members, conversion rates)
- Churn-risk identification and personalized recovery campaigns
- Confidence-scored forecasting for attendance peaks and renewal rates

### Phase 5 — Connected Gym & Hardware Integration [PLANNED]
- Smart turnstile controllers (Wiegand, OSDP, MQTT relays)
- Biometric and RFID card reader integration with offline fallback
- Bluetooth Low Energy (BLE) beacon detection for touchless check-ins
- Wearable integration (Google Health Connect, heart rate zone boards)

### Phase 6 — Enterprise Franchise & Platform Ecosystem [PLANNED]
- Franchise hierarchy with cross-branch roving memberships and revenue splits
- Public versioned REST APIs & developer webhook subscriptions
- Multi-currency SaaS billing for global enterprise gym chains
- Third-party app marketplace (Xero, QuickBooks, WhatsApp Cloud API)
