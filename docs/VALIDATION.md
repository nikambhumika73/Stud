# Input Validation Specification

All untrusted payloads are validated via Jakarta Validation (`@Valid`) in controllers plus explicit domain validation in services:

- **Auth & Users:**
  - `email`: required, valid email format, max 180 chars, normalized lowercase
  - `password`: required on login; min 8 chars on creation/reset
  - `name`: required, non-blank, 2–150 chars
  - `role`: enum (`student`, `officer`, `recruiter`, `admin`)
  - `rollNo`: required for students when creating student profiles, alphanumeric/institutional code, max 50 chars, unique per institution
- **Student Profile & Verification:**
  - `fullName`: required, 2–150 chars
  - `phone`: max 30 chars
  - `cgpa`: `0.00 <= cgpa <= 10.00`
  - `activeBacklogs`: `0 <= activeBacklogs <= 50`
  - `branch`: required non-blank (`CSE`, `ISE`, `ECE`, `EEE`, `ME`, etc.)
  - `skills`: list of non-blank strings (max 30 items, each <= 80 chars)
- **Resume Upload:**
  - Multipart file non-empty, `.pdf` extension, `application/pdf` content type, `%PDF-` header bytes, max size `2,097,152` bytes (2 MB)
- **Company:**
  - `name`: required, 2–180 chars; `shortCode`: 2–10 chars; `recruiterEmail`: valid email; `approvalStatus`: `Approved` / `Rejected` / `Pending`
- **Job Posting:**
  - `title`: required, 2–180 chars; `companyId`: required; `minCgpa`: `0.0..10.0`; `maxBacklogs`: `0..50`
  - `packageLpa`: optional (`null` or `> 0`)
  - `eligibleBranches`: non-empty list
  - `deadline`: valid date (`YYYY-MM-DD` or `dd MMM yyyy`), must not be empty
  - `description`: required, max 4000 chars
- **Applications & Settings:**
  - `jobId`: required non-blank
  - `stage`: enum (`Applied`, `Shortlisted`, `Selected`, `Rejected`)
  - `sessionTimeoutMinutes`: `1 <= sessionTimeoutMinutes <= 1440`
