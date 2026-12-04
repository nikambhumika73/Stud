# Testing Strategy

Derived from PRD Appendix A (`TC-01`..`TC-15`) and Prompt Section 14.

## Test Layers
1. **Unit Tests (`backend/src/test/java/.../unit/`):**
   - `EligibilityServiceTest`: verified vs unverified student, CGPA threshold, max backlogs, branch matching (`All Branches` vs specific), expired deadline, closed job (`TC-07`).
2. **Integration & API Security Tests (`backend/src/test/java/.../integration/`):**
   - Using `@SpringBootTest` + `MockMvc` against H2 (`MYSQL` mode) with full Spring Security filter chain enabled:
   - **Auth & Session (`TC-01`, `TC-15`):** valid login, deactivated user rejection, invalid credentials generic error, expired/revoked token rejection, refresh token rotation.
   - **RBAC & Tenant/Company Isolation (`TC-01`, `TC-10`, `TC-12`):** student blocked from officer/admin endpoints; student cannot change final `Selected` outcome; recruiter blocked from other companies' jobs/applicants; recruiter cannot publish before company `Approved` (`TC-05`); cross-tenant access denied.
   - **Student & Resume (`TC-02`, `TC-03`, `TC-04`):** duplicate `rollNo` rejected (`409`); valid PDF upload + download works; non-PDF / oversized (>2 MB) rejected; locked verified academic fields cannot be edited by student.
   - **Applications & Deduplication (`TC-08`, `TC-09`):** eligible application succeeds + notification + audit; duplicate application returns `409`; expired deadline rejected (`422`); withdrawal respects `allowApplicationWithdrawal` and `Applied` stage.
   - **Status Progression, Placement Records, Dashboard & Exports (`TC-11`, `TC-13`, `TC-14`):** officer marks `Selected` -> `PlacementRecord` + `ApplicationStatusHistory` + `AuditEvent` created; recruiter blocked from marking `Selected`; empty cycle returns empty metrics without fake zero averages; CSV export permission-checked and audit-logged.
