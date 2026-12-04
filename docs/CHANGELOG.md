# Changelog

## [2026-12-04]

### Added
- Created `/docs` AI context system including `MEMORY.md` and all 14 project architecture/spec documents.
- Implemented Java 21 + Spring Boot 4.2.0 Modular Monolith backend in `/backend` covering `iam`, `tenant`, `student`, `company`, `job`, `eligibility`, `application`, `placement`, `notification`, and `audit` modules with row-level `institution_id` scoping.
- Added `OutboxRelayJob` (`@Scheduled` outbox poller), `JwtStartupValidator` (non-dev `JWT_SECRET` enforcement), DB-backed `HealthController`, and Vite `/api` proxy in `vite.config.ts`.
- Added `EligibilityServiceTest` (7 unit tests) and `StudentHelpIntegrationTest` (6 end-to-end integration test suites covering `TC-01`..`TC-15`, refresh reuse detection, validation, outbox, and announcements).

### Fixed
- Added `noRollbackFor = DomainException.class` on `AuthService.login` and `AuthService.refresh` so failed login audit events and refresh-token family revocations commit rather than rolling back.
