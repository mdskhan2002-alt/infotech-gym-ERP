# INFOTECH GYM ERP — TEST PLAN & QUALITY ASSURANCE

## 1. Automated Test Suites
- **Unit & Business Logic Tests** (`GymErpUnitTest.kt`, `AuthUnitTest.kt`):
  - Multi-tenant model initialization and branch partitioning.
  - Member creation with automated GST invoice generation.
  - Access control rules (Active = Granted, Expired = Denied, Frozen = Denied).
  - Sales CRM stage transitions and class booking capacity validation.
  - Auth UI state machine validation.

## 2. Acceptance Scenarios
1. **Scenario: Access Control Verification**:
   - Member with code `INF-1001` (Active) scans QR -> Access Granted.
   - Member with code `INF-1003` (Expired) scans QR -> Access Denied (Membership Expired).
2. **Scenario: Lead to Member Conversion**:
   - Create lead -> Move through pipeline -> Add Member -> Auto Invoice generated.
3. **Scenario: AI Advisor Integrity**:
   - Querying performance summary reflects exact member counts and invoice totals.
