# StudentHelp — Project Context

- **Project name:** StudentHelp (Student Placement Management System)
- **Project purpose:** Centralized campus placement platform connecting students, placement officers, administrators, and approved company recruiters for profile/resume management, eligibility-gated job discovery, applications, placement outcomes, reporting, notifications, and audit logging.
- **Target users:** Students (`student`), Placement Officers (`officer`), Company Recruiters (`recruiter`), Institutional Administrators (`admin`).
- **Core modules:**
  1. Identity, Tenant & Policy (`auth`, `users`, `institution_settings`, `placement_cycles`)
  2. Student Profile & Resume (`student_profiles`, `resumes`)
  3. Company & Job Management (`companies`, `jobs`, `eligibility_criteria`)
  4. Eligibility Engine (deterministic evaluation of verification, branch, CGPA, backlogs, deadline)
  5. Applications & ATS (`applications`, `application_status_history`)
  6. Placement Records, Dashboard & Reports (`placement_records`, metrics, CSV exports)
  7. Notifications, Announcements & Audit (`notifications`, `announcements`, `audit_events`)
- **Technology stack:**
  - Frontend: React 19 + TypeScript + Vite SPA (`src/`)
  - Backend: Java 21 + Spring Boot 4.2.0 Modular Monolith (`backend/`)
  - Database: MySQL 8.0 target dialect (embedded H2 in `MYSQL` mode for local `dev`/`test`)
  - Storage: Private S3-compatible interface (`ResumeStoragePort`) with local non-public disk adapter for local dev
  - Cache/Rate Limit: Redis-compatible abstraction with in-memory fallback for local dev
- **Backend architecture:** Layered Modular Monolith (`Controller → Service → Repository → Model`) with strict `institution_id` multi-tenant row isolation (`TenantContext` + explicit tenant-scoped queries) and company-level ABAC for recruiters.
- **Database:** Shared Schema / Pool Model with mandatory `institution_id` discriminator on all tenant-scoped tables and composite unique constraints for student roll numbers and job applications.
- **Authentication strategy:** Stateless JWT access tokens (`Authorization: Bearer <token>`) + rotating refresh tokens + server-side token revocation blocklist + BCrypt/Argon2 password hashing + idle session timeout enforcement.
- **Authorization strategy:** Dual-layer RBAC (`@PreAuthorize` / role guards) + ABAC ownership scoping (`institution_id`, `own user_id`, `own company_id`).
- **Important integrations:** Non-public resume storage adapter; optional Email/SMS notification relay via Transactional Outbox pattern with graceful degradation to in-app notifications.
- **Current implementation status:** `/docs` context complete; `/backend` Java 21 + Spring Boot 4.2.0 modular monolith implemented and verified (12/12 unit & integration tests passing). Frontend (`src/`) still uses localStorage state pending API wiring.
- **Current development phase:** Phase 1 — MVP Pilot (Single-Institution Pilot on Multi-Tenant Schema).
- **Important constraints:**
  - Never trust client-supplied `userId`, `role`, `institutionId`, or `companyId` on protected endpoints; derive from authenticated security principal.
  - Prevent duplicate student roll numbers (`UNIQUE(institution_id, roll_no)`) and duplicate applications (`UNIQUE(institution_id, student_id, job_id)`).
  - Unverified student academic records cannot pass eligibility checks.
  - Only approved companies can publish jobs; recruiters cannot view/modify other companies' jobs or applicants and cannot set final `Selected` outcomes.
  - Sensitive actions must write immutable `audit_events` without logging secrets or resume contents.
