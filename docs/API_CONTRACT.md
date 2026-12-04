# API Contract (`/api/v1`)

All responses use standard JSON envelope `{ success: true, data, message }` or error envelope `{ success: false, message, code, errors }`.
Header `X-Tenant-ID` is optional on public auth/registration routes (defaults to `t-101`); authenticated endpoints always bind `institution_id` from the JWT principal.

## 1. Health
- `GET /api/v1/health` (Public) → `{ status: "UP", service: "studenthelp-backend" }`

## 2. Authentication & Session (`iam`)
- `POST /api/v1/auth/login` (Public)
  - Req: `{ email, password, role? }`
  - Res (`200`): `{ accessToken, refreshToken, expiresInSeconds, user: { id, name, email, role, companyId, rollNo, institutionId } }`
  - Errors: `401` generic error for bad credentials or inactive user
- `POST /api/v1/auth/refresh` (Public)
  - Req: `{ refreshToken }` → Res (`200`): `{ accessToken, refreshToken, expiresInSeconds }`
- `POST /api/v1/auth/reauth` (Authenticated)
  - Req: `{ password }` → Res (`200`): `{ accessToken, expiresInSeconds }`
- `POST /api/v1/auth/logout` (Authenticated)
  - Revokes current access & refresh tokens (`200`)
- `POST /api/v1/auth/password-reset/request` (Public) & `POST /api/v1/auth/password-reset/confirm` (Public)
- `GET /api/v1/auth/me` (Authenticated) → current user profile & institution settings summary

## 3. Users, Roles & Institution Policy (`iam`, `tenant`)
- `GET /api/v1/users` (`ADMIN`, `OFFICER`)
- `POST /api/v1/users` (`ADMIN`, `OFFICER`)
  - Req: `{ name, email, password?, role, rollNo?, companyId? }` → `201` (rejects duplicate email/rollNo with `409`)
- `PATCH /api/v1/users/{id}/status` (`ADMIN`, `OFFICER`) — toggles/sets `active`; revokes active tokens if deactivated
- `PATCH /api/v1/users/{id}/role` (`ADMIN`) — updates role + `USER_ADMIN` audit
- `GET /api/v1/institution/settings` (Authenticated)
- `PUT /api/v1/institution/settings` (`ADMIN`, `OFFICER`) — updates `lockVerifiedAcademics`, `allowApplicationWithdrawal`, `sessionTimeoutMinutes`, `placementDenominatorRule` + `POLICY_UPDATE` audit

## 4. Student Profile & Resume (`student`)
- `GET /api/v1/students/me` (`STUDENT`) → own `StudentProfile` + active `ResumeRecord`
- `PUT /api/v1/students/me` (`STUDENT`) → updates `fullName`, `email`, `phone`, `skills` (academic fields blocked if `lockVerifiedAcademics && verified`)
- `GET /api/v1/students` (`OFFICER`, `ADMIN`) → list students in tenant (supports `?search=&branch=&verified=`)
- `GET /api/v1/students/{id}` (`OFFICER`, `ADMIN`, or own `STUDENT`)
- `PATCH /api/v1/students/{id}/verify` (`OFFICER`, `ADMIN`)
  - Req: `{ cgpa, activeBacklogs, branch, verified }` → updates + `VERIFY_STUDENT` audit
- `POST /api/v1/students/me/resume` (`STUDENT`, `multipart/form-data` `file`) → PDF `<= 2MB`, magic-byte check, stores non-publicly + `UPLOAD_RESUME` audit
- `GET /api/v1/students/{studentId}/resume` (`STUDENT` own, `OFFICER`, `ADMIN`, or `RECRUITER` with applicant for own company) → streams PDF (`application/pdf`)

## 5. Companies (`company`)
- `POST /api/v1/companies/register` (Public) → creates `Pending` company registration
- `GET /api/v1/companies` (Authenticated; `RECRUITER` sees own company, `OFFICER`/`ADMIN`/`STUDENT` see tenant companies)
- `PUT /api/v1/companies/{id}` (`RECRUITER` own `companyId`, `OFFICER`, `ADMIN`)
- `PATCH /api/v1/companies/{id}/approval` (`ADMIN`, `OFFICER`)
  - Req: `{ approvalStatus: "Approved" | "Rejected", note? }` → `APPROVE_COMPANY` / `REJECT_COMPANY` audit
- `GET /api/v1/companies/{id}/history` (`OFFICER`, `ADMIN`, or `RECRUITER` own `companyId`) → past jobs & outcomes

## 6. Jobs & Eligibility (`job`, `eligibility`)
- `GET /api/v1/jobs` (Authenticated; supports `?search=&status=&branch=&cycle=&companyId=`)
  - For `STUDENT`, includes computed `eligibility: { eligible, badgeLabel, reason, tone }`
- `GET /api/v1/jobs/{id}` (Authenticated)
- `GET /api/v1/jobs/{id}/eligibility` (`STUDENT`)
- `POST /api/v1/jobs` (`RECRUITER` of `Approved` company, `OFFICER`, `ADMIN`)
- `PUT /api/v1/jobs/{id}` (`RECRUITER` own company, `OFFICER`, `ADMIN`)
- `PATCH /api/v1/jobs/{id}/status` (`RECRUITER` own company, `OFFICER`, `ADMIN`) — `Published` ↔ `Closed`

## 7. Applications & ATS (`application`)
- `POST /api/v1/applications` (`STUDENT`)
  - Req: `{ jobId }` → rechecks eligibility + deadline + uniqueness (`409` duplicate, `422` ineligible/expired) → `201` + `SUBMIT_APPLICATION` audit + notification
- `GET /api/v1/applications/me` (`STUDENT`) → own applications + status history
- `DELETE /api/v1/applications/{id}` (`STUDENT`) → withdrawal if `allowApplicationWithdrawal && stage == APPLIED` (`422` otherwise)
- `GET /api/v1/applications` (`RECRUITER` scoped to own `companyId`, `OFFICER`, `ADMIN`; supports `?jobId=&stage=&branch=`)
- `PATCH /api/v1/applications/{id}/stage` (`RECRUITER` own company for `Shortlisted`/`Rejected`; `OFFICER`/`ADMIN` for all stages including `Selected`)
  - Req: `{ stage, note? }` → appends `ApplicationStatusHistory`, creates `PlacementRecord` if `Selected`, creates notification, writes `UPDATE_STATUS` audit

## 8. Placement Cycles, Analytics & Reports (`placement`)
- `GET /api/v1/placements/cycles` (Authenticated)
- `POST /api/v1/placements/cycles` (`OFFICER`, `ADMIN`)
- `GET /api/v1/placements/dashboard?cycle=...` (`OFFICER`, `ADMIN`) → counts, placement %, department/company/year breakdown, highest/avg valid package (empty-state safe)
- `GET /api/v1/placements/records?cycle=...&branch=...` (`OFFICER`, `ADMIN`)
- `GET /api/v1/placements/reports/summary.csv?cycle=...&branch=...` (`OFFICER`, `ADMIN`) → CSV download + `EXPORT_REPORT` audit
- `GET /api/v1/placements/reports/shortlist.csv?jobId=...` (`RECRUITER` own company, `OFFICER`, `ADMIN`) → CSV download + `EXPORT_REPORT` audit

## 9. Notifications, Announcements & Audit (`notification`, `audit`)
- `GET /api/v1/notifications` (Authenticated) → own notifications
- `PATCH /api/v1/notifications/{id}/read` & `PATCH /api/v1/notifications/read-all` (Authenticated)
- `GET /api/v1/announcements` (Authenticated)
- `POST /api/v1/announcements` (`OFFICER`, `ADMIN`)
- `GET /api/v1/audit-events` (`ADMIN`, `OFFICER`) → supports `?action=&search=`
