package com.mahayatra.exception;

/**
 * Thrown when a requested entity (destination, package, booking, etc.) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
