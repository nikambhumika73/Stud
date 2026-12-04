package com.studenthelp.backend.common;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(
        boolean success,
        String message,
        String code,
        List<FieldErrorDetail> errors,
        Instant timestamp,
        String traceId
) {
    public record FieldErrorDetail(String field, String message) {
    }

    public static ApiErrorResponse of(String message, String code, List<FieldErrorDetail> errors, String traceId) {
        return new ApiErrorResponse(false, message, code, errors == null ? List.of() : errors, Instant.now(), traceId);
    }
}
