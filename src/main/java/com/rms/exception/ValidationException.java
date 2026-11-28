package com.rms.exception;

import java.util.List;

/** Thrown when user input breaks a validation or business rule; carries user-friendly messages. */
public class ValidationException extends RuntimeException {

    private final List<String> errors;

    public ValidationException(String error) {
        this(List.of(error));
    }

    public ValidationException(List<String> errors) {
        super(String.join("; ", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> getErrors() {
        return errors;
    }
}
