package com.penultimate.sysops.shared;

/** Raised when a requested entity does not exist. Mapped to HTTP 404 by the web module. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
