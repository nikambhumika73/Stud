# Deployment & Environment Guide

## Environment Variables
See `.env.example` and `backend/.env.example`:
- `SPRING_PROFILES_ACTIVE`: `dev` (local H2 MYSQL mode) or `prod` (MySQL 8.0 + Redis + S3)
- `SERVER_PORT`: Backend HTTP port (default `8080`)
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`: MySQL 8.0 JDBC connection (used in `prod`)
- `JWT_SECRET`: Base64/UTF-8 secret >= 32 bytes (required in `prod`; dev uses local fallback only in `dev` profile)
- `JWT_ACCESS_EXPIRATION_SECONDS`: Default `900` (15 min)
- `JWT_REFRESH_EXPIRATION_SECONDS`: Default `604800` (7 days)
- `APP_CORS_ALLOWED_ORIGINS`: Comma-separated origins (e.g. `http://localhost:3000,http://localhost:5173`)
- `APP_STORAGE_RESUME_DIR`: Local non-public resume directory (default `./storage/resumes`)
- `APP_SEED_DEMO_DATA`: `true` in `dev` to pre-populate PRD/frontend baseline records; `false` in `prod`

## Build & Run Locally (`backend/`)
```powershell
cd d:\workshop\backend
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```
API base URL: `http://localhost:8080/api/v1`
Health check: `GET http://localhost:8080/api/v1/health`

## Production Target Topology
- Stateless Spring Boot containers behind TLS-terminating ALB
- Managed Multi-AZ MySQL 8.0 primary + read replica for CSV/reporting
- Redis 7 for JWT revocation blocklists, tenant settings cache, and rate limiting
- Private S3 bucket (`SSE-KMS`) for resumes (`/{tenantId}/{studentId}/{uuid}.pdf`)
- Structured JSON logs (`traceId`, `institutionId`, `role`) with PII/token/resume redaction
