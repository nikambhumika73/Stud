package com.studenthelp.backend.application;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum ApplicationStage {
    APPLIED("Applied"),
    SHORTLISTED("Shortlisted"),
    SELECTED("Selected"),
    REJECTED("Rejected");

    private final String wireValue;

    ApplicationStage(String wireValue) {
        this.wireValue = wireValue;
    }

    @JsonValue
    public String getWireValue() {
        return wireValue;
    }

    @JsonCreator
    public static ApplicationStage fromString(String value) {
        if (value == null) {
            return null;
        }
        String norm = value.trim();
        for (ApplicationStage stage : values()) {
            if (stage.wireValue.equalsIgnoreCase(norm) || stage.name().equalsIgnoreCase(norm)) {
                return stage;
            }
        }
        throw new IllegalArgumentException("Unsupported application stage: " + value);
    }
}
