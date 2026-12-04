# Error Handling Specification

## Standard Error Envelope
All error responses across the backend are produced by a centralized `@RestControllerAdvice` (`GlobalExceptionHandler`) and conform to:

```json
{
  "success": false,
  "message": "Human-readable safe summary",
  "code": "VALIDATION_ERROR",
  "errors": [
    {
      "field": "cgpa",
      "message": "must be between 0.0 and 10.0"
    }
  ],
  "timestamp": "2026-12-04T10:30:00Z",
  "traceId": "a1b2c3d4"
}
```

## Standard Success Envelope
All JSON API responses return:
```json
{
  "success": true,
  "data": {},
  "message": "Optional status message"
}
```

## Error Codes & HTTP Status Mapping
| Code | HTTP Status | Usage |
|---|---|---|
| `VALIDATION_ERROR` | `400` | Bean validation failures, malformed JSON, invalid query params |
| `UNAUTHORIZED` | `401` | Missing/expired/revoked JWT or invalid login credentials |
| `FORBIDDEN` | `403` | Role mismatch, cross-tenant attempt, cross-company access, locked academic edit |
| `NOT_FOUND` | `404` | Resource missing within the caller's `institution_id` |
| `CONFLICT` | `409` | Duplicate email, duplicate `rollNo`, duplicate job application |
| `POLICY_VIOLATION` / `ELIGIBILITY_FAILED` | `422` | Unapproved company publishing job, unmet job eligibility, expired deadline, withdrawal disallowed |
| `PAYLOAD_TOO_LARGE` | `413` | Uploaded resume exceeds 2 MB |
| `UNSUPPORTED_MEDIA_TYPE` | `415` | Uploaded file is not a valid PDF |
| `RATE_LIMITED` | `429` | Rate limit exceeded on auth or sensitive endpoints |
| `INTERNAL_ERROR` | `500` | Unhandled server exception (logged with `traceId`; never leaks stack trace or SQL) |
