package com.khantrader.erp.gl.exception;

/**
 * Thrown when a requested GL resource (account, journal, etc.) cannot be found.
 */
public class GlResourceNotFoundException extends GlException {

    public GlResourceNotFoundException(String resourceType, Long id) {
        super(resourceType + " with ID " + id + " not found.");
    }

    public GlResourceNotFoundException(String message) {
        super(message);
    }
}
