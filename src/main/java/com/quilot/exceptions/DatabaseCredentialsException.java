package com.quilot.exceptions;

import java.sql.SQLException;

/**
 * A specific exception thrown when database credentials are not set, are corrupt,
 * or fail to decrypt. This allows the UI to distinguish this specific failure
 * from general SQL errors and guide the user appropriately.
 */
public class DatabaseCredentialsException extends SQLException {
    public DatabaseCredentialsException(String reason) {
        super(reason);
    }
}
