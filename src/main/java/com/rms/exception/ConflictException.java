package com.rms.exception;

/**
 * Thrown when a reservation (or maintenance window) would overlap an existing
 * booking or maintenance period. Being a {@link ValidationException} the
 * message is shown to the user, and the surrounding transaction is rolled back.
 */
public class ConflictException extends ValidationException {

    public ConflictException(String message) {
        super(message);
    }
}
