package com.aemcc.core.services;

/**
 * Exception thrown when URL content fetching or parsing fails.
 */
public class UrlContentException extends Exception {

    public UrlContentException(String message) {
        super(message);
    }

    public UrlContentException(String message, Throwable cause) {
        super(message, cause);
    }
}
