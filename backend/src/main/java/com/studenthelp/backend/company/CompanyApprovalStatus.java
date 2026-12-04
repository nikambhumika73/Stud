package com.studenthelp.backend.company;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum CompanyApprovalStatus {
    APPROVED("Approved"),
    PENDING("Pending"),
    REJECTED("Rejected");

    private final String wireValue;

    CompanyApprovalStatus(String wireValue) {
        this.wireValue = wireValue;
    }

    @JsonValue
    public String getWireValue() {
        return wireValue;
    }

    @JsonCreator
    public static CompanyApprovalStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        String norm = value.trim();
        for (CompanyApprovalStatus status : values()) {
            if (status.wireValue.equalsIgnoreCase(norm) || status.name().equalsIgnoreCase(norm)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unsupported approval status: " + value);
    }
}
