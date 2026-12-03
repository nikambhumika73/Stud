package com.workshop.workshop_api.exception;

public class EventFullException extends RuntimeException {

    public EventFullException(String message) {
        super(message);
    }
}
