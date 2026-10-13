# ARCHITECTURAL DECISION RECORDS (ADR)

### ADR 001: Mobile-First Jetpack Compose Architecture
- **Status**: Accepted
- **Context**: Gym owners, floor trainers, reception staff, and gym members operate primarily on mobile and tablet devices.
- **Decision**: Native Android UI using Jetpack Compose with Material Design 3 and canonical adaptive layouts.

### ADR 002: Multi-Tenancy Scoping at Domain Level
- **Status**: Accepted
- **Context**: Independent gyms require strict operational and financial isolation.
- **Decision**: Every model (Member, Invoice, Lead, Attendance) strictly binds to `orgId` and `branchId`.

### ADR 003: Integrated AI Business Advisor
- **Status**: Accepted
- **Context**: Gym owners need rapid actionable insights into churn risk, collections, and lead conversion.
- **Decision**: Provide `AiAdvisorScreen` and `AiGymAssistant` grounded in real ERP numbers to deliver verified summaries without hallucination.
