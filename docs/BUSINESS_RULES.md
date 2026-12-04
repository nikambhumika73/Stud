# Business Rules

All business rules below are enforced server-side in Spring Boot Services (never relying solely on frontend checks).

- **BR-001 (Active User & Tenant Sign-In):** Deactivated users (`active = false`) cannot sign in and receive a generic authentication failure without leaking account existence. Existing tokens for a deactivated user are immediately rejected via the revocation blocklist.
- **BR-002 (Role & Tenant Scoping):** Every authenticated request is scoped to the `institution_id` from the verified JWT principal. Users cannot read or mutate records in another institution.
- **BR-003 (Academic Verification Lock):** When `institution_settings.lockVerifiedAcademics = true` and `student_profile.verified = true`, a student cannot modify `cgpa`, `activeBacklogs`, `branch`, or `rollNo`; only a `placement_officer` or `admin` may verify or update academic records (emitting `VERIFY_STUDENT`).
- **BR-004 (Unique Student Institutional ID):** Within an `institution_id`, `rollNo` and `email` must be unique across student profiles and users. Duplicate creation attempts return `409 Conflict` without overwriting existing records.
- **BR-005 (Resume File Policy):** Resumes must be PDF (`application/pdf` content type + `%PDF-` magic header) and `<= 2 MB` (2,097,152 bytes). Files are stored in non-public storage; only the owning student, placement officers, admins, and recruiters whose company owns an active application from that student may download the resume.
- **BR-006 (Company Approval Gate):** New company registrations start as `Pending`. Only `admin` or `officer` can approve/reject a company (`APPROVE_COMPANY` / `REJECT_COMPANY`). Only `Approved` companies may publish jobs.
- **BR-007 (Company Ownership Isolation):** A `recruiter` is bound to `company_id` from the authenticated principal and can only view/edit their own company, create/update/close their own company's jobs, and view/progress applicants for their own company's jobs (`403 Forbidden` otherwise).
- **BR-008 (Deterministic Eligibility Check):** A student is eligible to apply for a job if and only if:
  1. `job.status == 'Published'` AND current server time `<=` end-of-day of `job.deadline`
  2. `student.verified == true`
  3. `job.eligibleBranches` contains `'All Branches'` OR `student.branch` (case-insensitive)
  4. `student.cgpa >= job.minCgpa`
  5. `student.activeBacklogs <= job.maxBacklogs`
  If any check fails, eligibility returns `eligible = false` with explicit unmet criteria and application creation is rejected (`422 Unprocessable Entity`).
- **BR-009 (Duplicate Application & Deadline Protection):** A student may apply at most once per `(institution_id, student_id, job_id)`. Deadline and eligibility are re-evaluated inside the write transaction.
- **BR-010 (Application Stage Progression & Final Lock):**
  - Students cannot alter application stage (`403 Forbidden`).
  - Students may withdraw an application (`DELETE` / `/withdraw`) only if `institution_settings.allowApplicationWithdrawal = true` AND `stage == 'Applied'`.
  - Recruiters can update stages for their own company's applicants to `Shortlisted` or `Rejected`, cannot mark `Selected`, and cannot modify an already `Selected` application.
  - Placement Officers (and Admins) can transition applications to any stage including `Selected`.
  - Transitioning to `Selected` creates/verifies a `PlacementRecord` in the corresponding `PlacementCycle`.
  - Every stage change appends an immutable `ApplicationStatusHistory` entry and an `AuditEvent`.
- **BR-011 (Cycle Analytics & Empty States):** Dashboard metrics compute counts for the requested `cycle` within `institution_id`. Average and highest packages ignore `null` / non-positive package values; when no valid packages or placement data exist for a cycle, metrics return empty/null-safe indicators rather than fabricated zero averages.
- **BR-012 (Audit Immutability):** Sensitive actions (`USER_ADMIN`, `APPROVE_COMPANY`, `REJECT_COMPANY`, `VERIFY_STUDENT`, `PUBLISH_JOB`, `CLOSE_JOB`, `SUBMIT_APPLICATION`, `WITHDRAW_APPLICATION`, `UPDATE_STATUS`, `UPLOAD_RESUME`, `EXPORT_REPORT`, `POLICY_UPDATE`) always write an append-only `audit_events` row with actor, action, server timestamp, target record, and details.
