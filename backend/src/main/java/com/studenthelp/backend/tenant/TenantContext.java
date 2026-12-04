package com.studenthelp.backend.tenant;

import java.util.Optional;

public final class TenantContext {

    public static final String DEFAULT_TENANT_ID = "t-101";

    private static final ThreadLocal<String> INSTITUTION_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setInstitutionId(String institutionId) {
        if (institutionId != null && !institutionId.isBlank()) {
            INSTITUTION_ID.set(institutionId.trim());
        }
    }

    public static String getInstitutionId() {
        return Optional.ofNullable(INSTITUTION_ID.get()).orElse(DEFAULT_TENANT_ID);
    }

    public static String requireInstitutionId() {
        String id = INSTITUTION_ID.get();
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("TenantContext institutionId is not bound");
        }
        return id;
    }

    public static void clear() {
        INSTITUTION_ID.remove();
    }
}
