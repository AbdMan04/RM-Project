package com.rms.exception;

/** The current user is not allowed to perform the action (role-based or ownership check failed). */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
