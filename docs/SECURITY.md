# Security Specification

## 1. Authentication & Passwords
- Passwords hashed with `BCryptPasswordEncoder` (strength 12 in prod, configurable for tests). Never stored or logged in plaintext.
- Login endpoint (`POST /api/v1/auth/login`) returns a generic `401 Unauthorized` message (`"Invalid institutional credentials or inactive account"`) for unknown emails, wrong passwords, or deactivated accounts (`FR-AUTH-01`, Sec 10).
- Access tokens: Signed HMAC-SHA256 JWT (`typ=access`, claims: `sub` userId, `tenantId` institutionId, `role`, `companyId`, `jti`, `iat`, `exp`), default TTL 15 minutes (or tenant `sessionTimeoutMinutes`).
- Refresh tokens: Opaque/JWT cryptographically random token stored hashed (SHA-256) with rotation on use (`7 days` TTL). Reuse of a rotated/revoked refresh token revokes the token family.
- Password reset: Single-use time-bound reset tokens stored as SHA-256 hashes (15 min TTL).
- Deactivating a user or changing their role immediately adds active token `jti` / user cutoff timestamp to `TokenBlocklistStore` so existing tokens fail authentication immediately.

## 2. Authorization (RBAC + ABAC)
- Spring Security filter chain protects all `/api/v1/**` routes except `/api/v1/auth/login`, `/api/v1/auth/refresh`, `/api/v1/auth/password-reset/**`, `/api/v1/companies/register` (public company onboarding submission), and `/actuator/health` / `/api/v1/health`.
- Method-level `@PreAuthorize` enforces role permissions per endpoint.
- Service layer enforces **ABAC**:
  - `institution_id` always taken from `TenantContext.getInstitutionId()` (never request body).
  - `student_id` on student self-service actions derived from authenticated user.
  - `company_id` on recruiter actions derived from authenticated user's `companyId`.

## 3. Input Validation, Injection & File Upload Security
- All requests validated via Jakarta Bean Validation (`@Valid`) and strict enum/range checks.
- All database access via parameterized JPA/Hibernate queries (no string-concatenated SQL).
- Resume uploads (`FR-STU-04`, `NFR-SEC-04`):
  - Enforces `.pdf` extension, `application/pdf` MIME type, `%PDF-` magic-byte signature verification, and `<= 2 MB` size limit.
  - Filename sanitized (`UUID` storage key; original filename sanitized for metadata/Content-Disposition).
  - Stored outside public web root (`./storage/resumes/t-{tenantId}/s-{studentId}/{uuid}.pdf` locally, private S3 in prod).
  - Download endpoint enforces strict role + ownership authorization and sets `X-Content-Type-Options: nosniff` and `Content-Disposition: attachment`.

## 4. Transport, Headers, CORS & Rate Limiting
- Security headers: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Cache-Control: no-store` on auth/sensitive responses.
- CORS configured via explicit `APP_CORS_ALLOWED_ORIGINS` env var (defaults to `http://localhost:3000,http://localhost:5173` in dev).
- Sliding-window rate limiting on `/api/v1/auth/**` and `/api/v1/companies/register` (configurable per IP + tenant).
- Secrets (`JWT_SECRET`, DB password, mail keys) loaded exclusively from environment variables; no secrets in logs, error payloads, or committed files.
