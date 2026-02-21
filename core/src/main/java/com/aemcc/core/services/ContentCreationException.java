package com.aemcc.core.services;

/**
 * Exception thrown when AEM content creation fails.
 */
public class ContentCreationException extends Exception {

    public ContentCreationException(String message) {
        super(message);
    }

    public ContentCreationException(String message, Throwable cause) {
        super(message, cause);
    }
}
