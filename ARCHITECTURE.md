# INFOTECH GYM ERP — SYSTEM ARCHITECTURE & DOMAIN DESIGN

## 1. Architectural Overview
Infotech Gym ERP follows Clean Architecture principles and MVVM (Model-View-ViewModel) within a reactive Kotlin Coroutines & Flow data stream.

```
┌─────────────────────────────────────────────────────────────┐
│                       UI / View Layer                       │
│    (Jetpack Compose, Material Design 3, Adaptive Layouts)   │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                      ViewModel Layer                        │
│   (GymViewModel, AuthViewModel, StateFlow, CoroutineScope)  │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                     Domain & Repository                     │
│  (GymRepository, AuthenticationRepository, AiGymAssistant)  │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                    Data & Platform Services                 │
│      (Firebase Auth, In-Memory Models, Future PostgreSQL)   │
└─────────────────────────────────────────────────────────────┘
```

---

## 2. Multi-Tenant Isolation Model
Every database record and persistent model includes an `orgId` (organization tenant key) and an optional `branchId` (physical location key).

### Tenancy Scoping Rules:
1. **Platform Super Admin (`SUPER_ADMIN`)**:
   - Oversees global organizations, SaaS plan provisioning, platform health, and billing.
   - Organization data access strictly audited.
2. **Gym Owner (`GYM_OWNER`)**:
   - Full read/write access scoped exclusively to their own `orgId`.
   - Access to all branch sub-units, financial statements, and employee payroll.
3. **Branch Manager (`BRANCH_MANAGER`)**:
   - Scoped strictly to assigned `branchId` within the parent `orgId`.
4. **Staff (Receptionist, Trainer, Accountant)**:
   - Least-privilege access restricted by role capabilities (e.g. receptionists cannot view staff payroll; trainers view only assigned clients).
5. **Member (`MEMBER`)**:
   - Scoped exclusively to their personal profile, assigned workout routines, and digital pass.

---

## 3. Core Modules
- **Identity & Authentication**: Firebase Authentication with Email/Password & Google Sign-In.
- **Member Lifecycle**: Enforces transition rules (`Pending` -> `Active` -> `Expired` / `Frozen`).
- **Access Control & Turnstiles**: Unique QR token validation with instant expiration detection.
- **Invoicing & Payments**: Tax invoice generation (18% GST), Razorpay recurring mandates.
- **AI Advisor**: Context-aware natural-language assistant grounded in live metrics.
