# PROJECT MEMORY

## Current State
- Current backend status: Production-ready MVP backend implemented, packaged (`studenthelp-backend-0.1.0-SNAPSHOT.jar`), tested (13/13 unit + integration tests passing), and verified live against HTTP endpoints.
- Current module: Complete (Phase 1 MVP Pilot).
- Current implementation phase: Phase 1 — MVP Pilot (Single-Institution Pilot on Multi-Tenant Schema).

## Completed
- `/docs` AI persistent context system (`CONTEXT.md`, `REQUIREMENTS.md`, `ARCHITECTURE.md`, `API_CONTRACT.md`, `DATABASE.md`, `DECISIONS.md`, `BUSINESS_RULES.md`, `SECURITY.md`, `ERROR_HANDLING.md`, `VALIDATION.md`, `TESTING.md`, `DEPLOYMENT.md`, `CHANGELOG.md`, `TODO.md`, `MEMORY.md`).
- `config`, `common`, `security`, `tenant`: `AppProperties`, `JwtStartupValidator`, `SecurityConfig`, `GlobalExceptionHandler`, `RequestTraceFilter`, `HealthController` (DB check), `JwtService` (HS256), `JwtAuthenticationFilter`, `RateLimitFilter`, `InMemoryTokenBlocklistStore`, `InMemoryRateLimiter`, `TenantContext`, `Institution`, `InstitutionSettings`, `PlacementCycle`, `TenantService`, `InstitutionController`, `DemoSeedRunner`.
- `iam`: `AppUser`, `RefreshToken`, `PasswordResetToken`, `AuthService` (with `noRollbackFor = DomainException.class` on `login`/`refresh` for audit & reuse family revocation), `AuthController`, `UserAdminService`, `UserAdminController`.
- `student`: `StudentProfile`, `Resume`, `ResumeStoragePort`, `LocalDiskResumeStorageAdapter`, `StudentService`, `StudentController`.
- `company`, `job`, `eligibility`: `Company`, `CompanyService`, `CompanyController`, `JobPosting`, `JobService`, `JobController`, `EligibilityService`.
- `application`, `placement`, `notification`, `audit`: `Application`, `ApplicationStatusHistory`, `ApplicationService`, `ApplicationController`, `PlacementRecord`, `PlacementService`, `PlacementController`, `PlacementNotification`, `Announcement`, `OutboxEvent`, `OutboxRelayJob` (`@Scheduled`), `NotificationService`, `NotificationController`, `AuditEvent`, `AuditService`, `AuditController`.
- Vite `/api` dev proxy in `vite.config.ts` targeting `http://localhost:8080`.
- Tests: `EligibilityServiceTest` (7 unit tests) + `StudentHelpIntegrationTest` (6 integration tests) + live JAR boot probe verified.

## In Progress
- None (all known MVP backend requirements completed).

## Important Decisions
- `DEC-001`: Java 21 + Spring Boot 4.2.0 Modular Monolith in `backend/` (Spring Boot 4.2.0 uses `tools.jackson.databind.ObjectMapper` and `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`).
- `DEC-002`: MySQL 8.0 target dialect with embedded H2 (`MODE=MySQL`) for `dev`/`test` and local non-public disk/in-memory adapters for S3/Redis.
- `DEC-003`: Shared schema multi-tenancy (`institution_id`, default `t-101`).
- `DEC-004`: Stateless HS256 JWT access tokens + rotating refresh tokens + revocation blocklist + BCrypt.
- `DEC-005`: Only `OFFICER`/`ADMIN` can mark `Selected`; `RECRUITER` limited to own company `Shortlisted`/`Rejected`.

## Important Constraints
- Never trust client-supplied `userId`, `role`, `institutionId`, or `companyId` on protected routes.
- `JWT_SECRET` must be >= 32 bytes and explicitly set outside `dev`/`test` profiles (`JwtStartupValidator`).
- Maven wrapper (`./mvnw.cmd`) requires `BypassSandbox: true` on Windows because `.m2/repository/.locks` is outside workspace.
- `d:\workshop\workshop-api` is an unrelated Spring Boot Events demo; StudentHelp backend is exclusively in `d:\workshop\backend`.

## Known Issues
- External email/SMS provider is TBD (PRD Sec 16); `OutboxRelayJob` marks pending outbox events `SENT` locally without external credentials.

## Next Actions
- Wire `src/context/PlacementContext.tsx` to `/api/v1/**` if switching frontend from `localStorage` demo mode to live backend mode.
- Provision MySQL 8.0, Redis 7, Private S3, and Flyway migrations before production deployment.

## Important Files
- `backend/pom.xml` — Maven build (Spring Boot 4.2.0, Java 21)
- `backend/src/main/java/com/studenthelp/backend/config/SecurityConfig.java` — Security filter chain & CORS
- `backend/src/main/java/com/studenthelp/backend/iam/AuthService.java` — JWT login, refresh reuse detection, reauth, password reset
- `backend/src/main/java/com/studenthelp/backend/eligibility/EligibilityService.java` — Deterministic eligibility engine
- `backend/src/main/java/com/studenthelp/backend/application/ApplicationService.java` — Deduplicated applications & stage transitions
- `backend/src/main/java/com/studenthelp/backend/placement/PlacementService.java` — Cycle analytics & CSV exports
- `backend/src/main/java/com/studenthelp/backend/notification/OutboxRelayJob.java` — Scheduled outbox processor
- `backend/src/test/java/com/studenthelp/backend/integration/StudentHelpIntegrationTest.java` — End-to-end API security & workflow tests
