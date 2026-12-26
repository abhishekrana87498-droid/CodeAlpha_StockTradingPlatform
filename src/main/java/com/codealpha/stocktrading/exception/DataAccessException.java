package com.codealpha.stocktrading.exception;

/**
 * Thrown when reading from or writing to the data file fails (disk full, no permission ...).
 * Unchecked, because the UI layer handles it in one central place.
 */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
