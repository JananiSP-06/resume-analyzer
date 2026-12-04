package com.resumeanalyzer.backend.exception;

/** Gemini answered with a transient server-side error (500/502/503/504) even after retrying. */
public class GeminiUnavailableException extends GeminiApiException {
    public GeminiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}