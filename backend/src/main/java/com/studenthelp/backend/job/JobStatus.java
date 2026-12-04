package com.studenthelp.backend.job;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum JobStatus {
    PUBLISHED("Published"),
    CLOSED("Closed"),
    ARCHIVED("Archived");

    private final String wireValue;

    JobStatus(String wireValue) {
        this.wireValue = wireValue;
    }

    @JsonValue
    public String getWireValue() {
        return wireValue;
    }

    @JsonCreator
    public static JobStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        String norm = value.trim();
        for (JobStatus status : values()) {
            if (status.wireValue.equalsIgnoreCase(norm) || status.name().equalsIgnoreCase(norm)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unsupported job status: " + value);
    }
}
