# Database Design

Target Dialect: **MySQL 8.0** (with H2 `MODE=MySQL` for local `dev`/`test` profile).
Multi-Tenancy: **Shared Schema Pool Model** — every tenant-scoped table carries `institution_id VARCHAR(36) NOT NULL`.

## Platform-Level Tables
1. **`institutions`**
   - `id` (`VARCHAR(36)` PK, e.g. `t-101`), `slug` (`VARCHAR(64)` UNIQUE), `name` (`VARCHAR(200)` NOT NULL), `plan_tier` (`VARCHAR(40)`), `status` (`ACTIVE`/`SUSPENDED`), `timezone` (`VARCHAR(64)`), `created_at`

## Tenant-Scoped Tables
2. **`institution_settings`**
   - `institution_id` (`VARCHAR(36)` PK), `lock_verified_academics` (`BOOLEAN`), `allow_application_withdrawal` (`BOOLEAN`), `session_timeout_minutes` (`INT`), `placement_denominator_rule` (`VARCHAR(255)`), `updated_at`
3. **`users`**
   - `id` (`VARCHAR(36)` PK), `institution_id` (`VARCHAR(36)` NOT NULL), `name` (`VARCHAR(150)`), `email` (`VARCHAR(180)` NOT NULL), `password_hash` (`VARCHAR(255)` NOT NULL), `role` (`STUDENT`/`OFFICER`/`RECRUITER`/`ADMIN`), `active` (`BOOLEAN` NOT NULL), `company_id` (`VARCHAR(36)` NULL), `roll_no` (`VARCHAR(50)` NULL), `created_at`, `updated_at`
   - Constraints: `UNIQUE(institution_id, email)`, `UNIQUE(institution_id, roll_no)`
   - Indexes: `(institution_id, role, active)`
4. **`refresh_tokens`** & **`password_reset_tokens`**
   - `id` PK, `institution_id`, `user_id`, `token_hash` (`VARCHAR(128)` UNIQUE), `family_id`, `expires_at`, `revoked_at`, `created_at`
5. **`student_profiles`**
   - `id` (`VARCHAR(36)` PK), `institution_id`, `user_id` (`VARCHAR(36)` UNIQUE per tenant), `roll_no` (`VARCHAR(50)` NOT NULL), `full_name`, `email`, `phone`, `branch` (`VARCHAR(30)`), `branch_full`, `cgpa` (`DECIMAL(4,2)`), `active_backlogs` (`INT`), `graduation_year` (`VARCHAR(10)`), `verified` (`BOOLEAN`), `verified_by`, `skills_json` (`TEXT` / JSON), `certifications_json` (`TEXT` / JSON), `updated_at`
   - Constraints: `UNIQUE(institution_id, roll_no)`, `UNIQUE(institution_id, user_id)`
6. **`resumes`**
   - `id` PK, `institution_id`, `student_id`, `file_name`, `storage_key` (`VARCHAR(512)`), `content_type`, `size_bytes`, `scan_status` (`ACTIVE`/`PENDING_SCAN`/`QUARANTINED`), `uploaded_at`, `active` (`BOOLEAN`)
   - Indexes: `(institution_id, student_id, active)`
7. **`companies`**
   - `id` PK, `institution_id`, `name`, `short_code` (`VARCHAR(10)`), `industry`, `headquarters`, `primary_recruiter`, `recruiter_email`, `approval_status` (`PENDING`/`APPROVED`/`REJECTED`), `approval_note`, `decided_by`, `submitted_at`, `updated_at`
   - Indexes: `(institution_id, approval_status)`
8. **`placement_cycles`**
   - `id` PK, `institution_id`, `cycle_name` (`VARCHAR(30)`, e.g. `2026–27`), `eligible_students` (`INT`), `status` (`CONFIGURED`/`ACTIVE`/`CLOSED`), `created_at`
   - Constraints: `UNIQUE(institution_id, cycle_name)`
9. **`jobs`**
   - `id` PK, `institution_id`, `company_id`, `company_name`, `company_code`, `title`, `location`, `employment_type`, `package_lpa` (`DECIMAL(8,2)` NULL), `min_cgpa` (`DECIMAL(4,2)`), `max_backlogs` (`INT`), `eligible_branches` (`VARCHAR(500)`), `deadline` (`DATE`), `status` (`PUBLISHED`/`CLOSED`/`ARCHIVED`), `description` (`TEXT`), `cycle_name`, `created_at`, `updated_at`
   - Indexes: `(institution_id, cycle_name, status)`, `(institution_id, company_id)`
10. **`applications`**
    - `id` PK, `institution_id`, `job_id`, `student_id`, `company_id`, `resume_id`, `resume_file_name`, `student_name`, `student_roll_no`, `student_cgpa`, `student_branch`, `company_name`, `job_title`, `location`, `package_lpa`, `cycle_name`, `stage` (`APPLIED`/`SHORTLISTED`/`SELECTED`/`REJECTED`), `status_note`, `applied_at`, `updated_at`
    - Constraints: **`UNIQUE(institution_id, student_id, job_id)`** (database-level duplicate protection)
    - Indexes: `(institution_id, company_id, stage)`, `(institution_id, student_id)`
11. **`application_status_history`** (append-only)
    - `id` PK, `institution_id`, `application_id`, `stage`, `actor`, `note`, `changed_at`
12. **`placement_records`**
    - `id` PK, `institution_id`, `cycle_name`, `student_id`, `student_name`, `branch`, `company_id`, `company_name`, `job_id`, `job_title`, `package_lpa`, `outcome`, `verified_by`, `verified_at`
    - Constraints: `UNIQUE(institution_id, student_id, job_id)`
13. **`notifications`** & **`announcements`** & **`outbox_events`**
    - `notifications`: `id` PK, `institution_id`, `user_id`, `title`, `message`, `target_screen`, `unread`, `created_at`
    - `announcements`: `id` PK, `institution_id`, `title`, `body`, `posted_by`, `active`, `posted_at`
    - `outbox_events`: `id` PK, `institution_id`, `event_type`, `payload_json`, `status` (`PENDING`/`SENT`/`FAILED`), `retry_count`, `created_at`
14. **`audit_events`** (immutable, append-only)
    - `id` PK, `institution_id`, `actor_user_id`, `actor_label`, `action`, `target_record`, `details`, `result`, `created_at`
    - Indexes: `(institution_id, action, created_at)`
