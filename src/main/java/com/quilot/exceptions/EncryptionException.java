package com.quilot.exceptions;

/**
 * An unchecked exception thrown for errors during encryption or decryption operations.
 */
public class EncryptionException extends RuntimeException {
    public EncryptionException(String message, Throwable cause) {
        super(message, cause);
    }
}
