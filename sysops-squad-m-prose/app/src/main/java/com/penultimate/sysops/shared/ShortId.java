package com.penultimate.sysops.shared;

import java.util.UUID;

/** Generates short identifiers: the first 8 hex characters of a random UUID. */
public final class ShortId {

    public static final int LENGTH = 8;

    private ShortId() {
    }

    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, LENGTH);
    }
}
