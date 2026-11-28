package com.rms.exception;

/** Login failed (wrong credentials or blocked account). */
public class AuthenticationException extends RuntimeException {

    public AuthenticationException(String message) {
        super(message);
    }
}
