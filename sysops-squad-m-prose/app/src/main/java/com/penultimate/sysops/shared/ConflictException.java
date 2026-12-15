package com.penultimate.sysops.shared;

/** Raised when a request is valid but conflicts with current state. Mapped to HTTP 409 by the web module. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
