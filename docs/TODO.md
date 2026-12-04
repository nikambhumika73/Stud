# Backend Implementation TODO

- [x] Inspect PRD, Architecture Blueprint, and React frontend (`src/`)
- [x] Create `/docs` AI persistent context system
- [x] Scaffold `/backend` Java 21 + Spring Boot 4.2.0 Maven project
- [x] Core config, `TenantContext`, security filter chain (JWT, blocklist, rate limiter, CORS), centralized `GlobalExceptionHandler`
- [x] `audit` & `tenant` modules (`Institution`, `InstitutionSettings`, `PlacementCycle`, `AuditEvent`)
- [x] `iam` module (Auth login/refresh/reauth/logout/password reset, `User` admin CRUD & role management)
- [x] `student` module (`StudentProfile`, academic verification lock, PDF `Resume` upload/download via `ResumeStoragePort`)
- [x] `company`, `job`, and `eligibility` modules (company registration/approval, job lifecycle, deterministic eligibility evaluator)
- [x] `application`, `placement`, and `notification` modules (deduped applications, stage state machine, placement records, dashboard metrics, CSV exports, in-app notifications, announcements, outbox)
- [x] Unit + integration test suite covering `TC-01`..`TC-15` (`EligibilityServiceTest`, `StudentHelpIntegrationTest`)
- [x] Live Spring Boot boot, DB health probe, `OutboxRelayJob`, `JwtStartupValidator`, and Vite `/api` proxy
- [ ] Connect React frontend (`src/context/PlacementContext.tsx`) HTTP client to `/api/v1/**` (optional next phase)
- [ ] Provision production MySQL 8.0, Redis 7, and Private S3 adapters/migrations (`Flyway`) before production launch
