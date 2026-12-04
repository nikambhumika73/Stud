# StudentHelp — Technical Architecture

Derived from `StudentHelp___Production-Grade_Multi-Tenant_SaaS_Architecture_ad43c0d4.pdf` and PRD v1.0.

## System Topology

1. **Client Layer:** Responsive React 19 + TypeScript SPA (`src/`) communicating over REST JSON (`/api/v1/**`) with JWT Bearer tokens.
2. **Security & Tenant Pipeline (Spring Security Filter Chain):**
   - `RateLimitFilter` (configurable sliding-window limits on auth and sensitive endpoints)
   - `JwtAuthenticationFilter` (validates HMAC-SHA256 JWT access token + checks token revocation blocklist + enforces user active status)
   - `TenantContextFilter` (binds `institution_id`, `user_id`, `role`, `company_id` from verified principal / `X-Tenant-ID` and clears `TenantContext` in `finally`)
   - Method-level RBAC (`@PreAuthorize`) + Service-level ABAC (`institution_id`, `student_id`, `company_id` ownership checks)
   - Jakarta Bean Validation (`@Valid`) on request DTOs
3. **Spring Boot Modular Monolith (`backend/src/main/java/com/studenthelp/backend/`):**
   - `iam`: Authentication, token refresh/revocation, password reset, user/role administration
   - `tenant`: Institutions, `institution_settings` policy engine, `placement_cycles`
   - `student`: Student profiles, academic verification, resume metadata & `ResumeStoragePort`
   - `company`: Company registration, approval workflow, company-scoped updates
   - `job`: Job postings, criteria, lifecycle (`Published` / `Closed`), search/filters
   - `eligibility`: Deterministic `EligibilityService` (shared by job listing & application submission)
   - `application`: Application submission (idempotent/deduped), stage transitions, append-only status history
   - `placement`: Placement records, cycle KPI rollups, department/company/year analytics, CSV exports
   - `notification`: In-app notifications, institutional announcements, transactional outbox relay
   - `audit`: Immutable `audit_events` writer & query API
4. **Data Flow:**
```text
React SPA
   ↓ REST JSON + Bearer JWT
Security Filter Chain (Rate Limit → JWT Verify → TenantContext Bind → RBAC)
   ↓
Controller (HTTP mapping, @Valid DTOs, Principal extraction)
   ↓
Service (Business rules, transactions, ABAC ownership checks, Audit + Outbox)
   ↓
Repository (Spring Data JPA, mandatory institution_id scoping)
   ↓
Database (MySQL 8.0 / H2 MYSQL mode) + Storage Adapter (S3 / Local Disk)
```

## Multi-Tenancy Strategy
- **Pool Model (Shared DB / Shared Schema):** Every tenant-scoped entity carries `institution_id` (`t-101` default pilot tenant).
- **Defense-in-Depth:** `TenantContext` is populated solely from the verified JWT principal on authenticated requests (and validated `X-Tenant-ID` / subdomain on login), never from request bodies. Every repository query filters explicitly by `institution_id`.
- **Storage Isolation:** Resume objects use tenant-prefixed non-public keys `t-{institutionId}/s-{studentId}/{uuid}.pdf`.

## Environment Profiles
- `dev` / `test`: Embedded H2 in `MYSQL` compatibility mode, in-memory revocation/rate-limit store, local non-public `./storage/resumes` adapter.
- `prod`: MySQL 8.0 (`HikariCP`), Redis 7 cache/revocation/rate-limiter, Private S3 bucket with SSE-KMS & pre-signed URLs.
