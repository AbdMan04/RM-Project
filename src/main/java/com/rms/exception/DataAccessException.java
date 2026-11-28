package com.rms.exception;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/** Unchecked wrapper for {@link SQLException} so services are not cluttered with checked exceptions. */
public class DataAccessException extends RuntimeException {

    public DataAccessException(SQLException cause) {
        super(cause.getMessage(), cause);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    /** True when the failure was a UNIQUE / FOREIGN KEY / CHECK constraint violation. */
    public boolean isConstraintViolation() {
        Throwable c = getCause();
        while (c != null) {
            if (c instanceof SQLIntegrityConstraintViolationException) {
                return true;
            }
            if (c instanceof SQLException sql && sql.getSQLState() != null && sql.getSQLState().startsWith("23")) {
                return true;
            }
            c = c.getCause();
        }
        return false;
    }
}
